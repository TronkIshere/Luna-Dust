package lunadust.runtime;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** One ballot per expedition, reconstructed from the pinned drop and ordered exploration events. */
final class CoopBossLoot {
    private final Map<?, ?> prize;
    private final Map<Long,Boolean> eligible;
    private final Instant deadline;
    private final Map<Long,String> votes = new TreeMap<>();
    private final Map<Long,Integer> dice = new TreeMap<>();
    private final List<Long> tieOrder;

    CoopBossLoot(Map<?,?> prize, Map<Long,Boolean> eligible, Instant at) {
        this.prize = prize;
        this.eligible = Map.copyOf(eligible);
        deadline = at.plusSeconds(60);
        // Secret server seed is pinned at embark. Never reroll on reconnect or depend on vote order.
        var random = new java.util.Random(((Number)prize.get("seed")).longValue());
        tieOrder = new ArrayList<>(new java.util.TreeSet<>(eligible.keySet()));
        for (long id : tieOrder) dice.put(id, 1 + random.nextInt(100));
        java.util.Collections.shuffle(tieOrder, random);
    }

    boolean open(Instant at) { return votes.size() < eligible.size() && at.isBefore(deadline); }

    void vote(long account, Object choice, Instant at) {
        if (!open(at) || !eligible.containsKey(account) || votes.containsKey(account))
            throw new HostedCoopExpedition.Refused("loot_closed");
        if (!(choice instanceof String pick) || !List.of("need","greed","pass").contains(pick)
                || pick.equals("need") && !eligible.get(account))
            throw new HostedCoopExpedition.Refused("loot_ineligible");
        votes.put(account, pick);
    }

    void leave(long account, Instant at) {
        if (open(at) && eligible.containsKey(account)) votes.put(account, "pass");
    }

    private long winner() {
        return tieOrder.stream().filter(id -> !votes.getOrDefault(id,"pass").equals("pass"))
                .max(Comparator.<Long>comparingInt(id -> votes.get(id).equals("need") ? 1 : 0)
                        .thenComparingInt(dice::get).thenComparingInt(tieOrder::indexOf)).orElse(0L);
    }

    Map<String,Object> view(long account, Instant now) {
        boolean pending = open(now);
        long winner = pending ? 0 : winner();
        var data = new TreeMap<String,Object>();
        for (String key : List.of("name_en","name_vi","role","template")) data.put(key, prize.get(key));
        data.put("open", pending);
        data.put("can_need", eligible.getOrDefault(account,false));
        data.put("choice", votes.getOrDefault(account,pending ? "" : "pass"));
        data.put("seconds", pending ? (Duration.between(now,deadline).toMillis()+999)/1000 : 0L);
        data.put("voted", votes.size());
        data.put("total", eligible.size());
        if (!pending) {
            data.put("winner", Long.toString(winner));
            data.put("won", winner == account);
            if (winner != 0) {
                data.put("roll",dice.get(winner));
                data.put("winning_choice",votes.get(winner));
            }
        }
        return Map.copyOf(data);
    }

    // Safe extraction is blocked while the vote is open. A wipe or desperate retreat never banks the prize.
    void award(String session, long account, Map<String,Object> receipt) {
        if (winner() != account) return;
        String id = FallenGear.inventoryId(account, "forge:boss:" + session);
        var item = Map.of("id",id,"template_id",prize.get("template"));
        var gear = new ArrayList<Object>((List<?>)receipt.get("recovered_gear"));
        gear.add(item);
        var conditions = new TreeMap<String,Object>();
        if (receipt.get("gear_wear") instanceof Map<?,?> wear)
            wear.forEach((key,value) -> conditions.put((String)key,value));
        conditions.put(id,prize.get("wear"));
        receipt.put("recovered_gear",List.copyOf(gear));
        receipt.put("gear_wear",Map.copyOf(conditions));
        receipt.put("boss_loot",item);
    }
}
