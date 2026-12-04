package lunadust.rules;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Pattern;
import lunadust.content.ContentText;

/** Pure settlement policy. The local authority persists the returned receipt once per expedition. */
public final class ExpeditionConsequences {
    public static final int RECOVERY_STRESS = 5;
    private static final Pattern ID = Pattern.compile("[A-Za-z0-9][A-Za-z0-9_.:/-]{0,127}");

    private ExpeditionConsequences() {}

    public enum GearKind { WEAPON, ARMOR, TRINKET }
    public enum BurnSource { FALLEN, PACK_WIPE, RECOVERED_WIPE }

    public record Gear(String id, String templateId, GearKind kind) {
        public Gear {
            identifier(id);
            identifier(templateId);
            Objects.requireNonNull(kind, "gear kind");
        }
    }

    public record Member(String id, String name, String portrait, String history, List<Gear> loadout) {
        public Member {
            identifier(id);
            description(name, 100);
            identifier(portrait);
            description(history, 1000);
            loadout = List.copyOf(loadout);
            var counts = new EnumMap<GearKind, Integer>(GearKind.class);
            var ids = new HashSet<String>();
            for (Gear gear : loadout) {
                int limit = gear.kind() == GearKind.TRINKET ? 2 : 1;
                if (!ids.add(gear.id()) || counts.merge(gear.kind(), 1, Integer::sum) > limit) {
                    throw error("invalid_loadout");
                }
            }
        }
    }

    public record Memorial(String memberId, String name, String portrait, String history, String cause, String roomId,
                           String epitaph) {}
    public record Fallen(String memberId, Gear gear, String roomId, String battleId) {}
    public record Tombstone(String expeditionId, String itemId, String templateId, String memberId, BurnSource source,
                            int quantity) {}

    public record Scar(String memberId, String id) {
        public Scar { identifier(memberId); identifier(id); }
    }

    public record Death(Memorial memorial, String battleId) {}

    public record Run(String expeditionId, List<Member> party, Map<String, Death> deaths, Set<String> victories,
                      Map<String, String> recovered) {
        public Run {
            identifier(expeditionId);
            party = List.copyOf(party);
            deaths = ordered(deaths);
            victories = Collections.unmodifiableSet(new TreeSet<>(victories));
            recovered = ordered(recovered);
        }
    }

    public record Recovery(Run run, List<Exploration.PackItem> pack, int stressCost) {
        public Recovery { pack = List.copyOf(pack); }
    }

    public record Receipt(String expeditionId, Exploration.Ending ending, int week, int lunaDustGained, int lunaDust,
                          List<Member> survivors, List<Gear> recoveredGear, List<Exploration.PackItem> returnedPack,
                          List<Exploration.PackItem> securedLoot, List<Exploration.PackItem> forfeitedLoot,
                          List<Memorial> memorials, List<Tombstone> tombstones, List<Scar> scars, String signature) {
        public Receipt {
            survivors = List.copyOf(survivors);
            recoveredGear = List.copyOf(recoveredGear);
            returnedPack = List.copyOf(returnedPack);
            securedLoot = List.copyOf(securedLoot);
            forfeitedLoot = List.copyOf(forfeitedLoot);
            memorials = List.copyOf(memorials);
            tombstones = List.copyOf(tombstones);
            scars = List.copyOf(scars);
        }
    }

    public record Home(int week, int lunaDust, List<Gear> storedGear, List<Exploration.PackItem> storedPack,
                       List<Memorial> memorials, List<Tombstone> tombstones, List<Scar> scars,
                       Map<String, Receipt> settlements) {
        public Home {
            if (week < 0 || lunaDust < 0) throw new IllegalArgumentException("Negative Sanctuary balance or Week");
            storedGear = List.copyOf(storedGear);
            storedPack = List.copyOf(storedPack);
            memorials = List.copyOf(memorials);
            tombstones = List.copyOf(tombstones);
            scars = List.copyOf(scars);
            settlements = ordered(settlements);
        }

        public static Home empty() { return open(0, 0); }
        public static Home open(int week, int lunaDust) {
            return new Home(week, lunaDust, List.of(), List.of(), List.of(), List.of(), List.of(), Map.of());
        }
    }

    public record Settled(Home home, Receipt receipt, boolean applied) {}

    public static final class RuleError extends IllegalArgumentException {
        private final String code;

        private RuleError(String code) {
            super(code);
            this.code = code;
        }

        public String code() { return code; }
    }

    public static Run embark(String expeditionId, List<Member> party) {
        return embark(Home.empty(), expeditionId, party);
    }

    public static Run embark(Home home, String expeditionId, List<Member> party) {
        if (party.isEmpty() || party.size() > 4) throw error("invalid_loadout");
        var memberIds = new HashSet<String>();
        var equippedIds = new HashSet<String>();
        var dead = new HashSet<String>();
        var unavailableGear = new HashSet<String>();
        home.memorials().forEach(memorial -> dead.add(memorial.memberId()));
        home.storedGear().forEach(gear -> unavailableGear.add(gear.id()));
        home.tombstones().stream().filter(item -> item.source() != BurnSource.PACK_WIPE)
                .forEach(item -> unavailableGear.add(item.itemId()));
        for (Member member : party) {
            if (!memberIds.add(member.id())) throw error("invalid_loadout");
            if (dead.contains(member.id())) throw error("member_unavailable");
            for (Gear gear : member.loadout()) {
                if (!equippedIds.add(gear.id()) || unavailableGear.contains(gear.id())) throw error("invalid_loadout");
            }
        }
        return new Run(expeditionId, party, Map.of(), Set.of(), Map.of());
    }

    public static void verifyLoadout(Run run, String memberId, List<Gear> expected) {
        var member = member(run, memberId);
        if (!member.loadout().equals(expected)) throw error("invalid_loadout");
    }

    public static Run recordDeath(Run run, String memberId, String cause, String roomId, String battleId) {
        var member = member(run, memberId);
        identifier(cause);
        identifier(roomId);
        if (battleId != null) identifier(battleId);
        String epitaph = member.name() + " fell in " + roomId + ". The Company remembers.";
        var memorial = new Memorial(memberId, member.name(), member.portrait(), member.history(), cause, roomId, epitaph);
        var death = new Death(memorial, battleId);
        var deaths = new TreeMap<>(run.deaths());
        var previous = deaths.putIfAbsent(memberId, death);
        if (death.equals(previous)) return run;
        if (previous != null) throw error("death_conflict");
        return new Run(run.expeditionId(), run.party(), deaths, run.victories(), run.recovered());
    }

    public static Run recordVictory(Run run, String battleId) {
        identifier(battleId);
        var victories = new TreeSet<>(run.victories());
        if (!victories.add(battleId)) return run;
        return new Run(run.expeditionId(), run.party(), run.deaths(), victories, run.recovered());
    }

    public static List<Fallen> recoverable(Run run, String roomId) {
        return fallenInRoom(run, roomId).stream().filter(item -> item.battleId() != null
                && run.victories().contains(item.battleId())).toList();
    }

    public static List<Fallen> fallenInRoom(Run run, String roomId) {
        identifier(roomId);
        var available = new ArrayList<Fallen>();
        for (Member member : run.party()) {
            var death = run.deaths().get(member.id());
            if (death == null || !roomId.equals(death.memorial().roomId())) continue;
            for (Gear gear : member.loadout()) {
                if (!run.recovered().containsKey(gear.id())) available.add(new Fallen(member.id(), gear, roomId, death.battleId()));
            }
        }
        return List.copyOf(available);
    }

    public static Recovery recover(Run run, String roomId, String memberId, String gearId, List<Exploration.PackItem> pack) {
        identifier(gearId);
        validatePack(run, pack);
        if (run.party().stream().noneMatch(member -> member.id().equals(memberId)) || run.deaths().containsKey(memberId)) {
            throw error("member_unavailable");
        }
        if (recoverable(run, roomId).stream().noneMatch(item -> item.gear().id().equals(gearId))) throw error("gear_unavailable");
        if (pack.size() == Exploration.MAX_PACK_SLOTS) throw error("pack_full");
        var recovered = new TreeMap<>(run.recovered());
        recovered.put(gearId, memberId);
        var packed = new ArrayList<>(pack);
        packed.add(new Exploration.PackItem(gearId, Exploration.ItemKind.RECOVERED_GEAR));
        var next = new Run(run.expeditionId(), run.party(), run.deaths(), run.victories(), recovered);
        return new Recovery(next, packed, RECOVERY_STRESS);
    }

    public static Settled settle(Home home, Run run, Exploration.Ending ending, List<Exploration.PackItem> remainingPack,
                                 List<Scar> scars) {
        return settle(home, run, ending, remainingPack, scars, 0);
    }

    public static Settled settle(Home home, Run run, Exploration.Ending ending, List<Exploration.PackItem> remainingPack,
                                 List<Scar> scars, int carriedDust) {
        Objects.requireNonNull(ending, "ending");
        if (carriedDust < 0) throw error("invalid_dust");
        remainingPack = List.copyOf(remainingPack);
        scars = List.copyOf(scars);
        String signature = digest(run + "\n" + ending + "\n" + remainingPack + "\n" + scars + "\n" + carriedDust);
        var previous = home.settlements().get(run.expeditionId());
        if (previous != null) {
            if (!previous.signature().equals(signature)) throw error("settlement_conflict");
            return new Settled(home, previous, false);
        }

        validatePack(run, remainingPack);
        var survivors = run.party().stream().filter(member -> !run.deaths().containsKey(member.id())).toList();
        boolean wipe = ending == Exploration.Ending.PARTY_WIPE;
        if (wipe != survivors.isEmpty()) throw error("invalid_ending");
        var survivorIds = new HashSet<>(survivors.stream().map(Member::id).toList());
        if (new HashSet<>(scars).size() != scars.size() || scars.stream().anyMatch(scar -> !survivorIds.contains(scar.memberId()))) {
            throw error("invalid_scar");
        }

        var found = remainingPack.stream().filter(item -> item.kind() == Exploration.ItemKind.FOUND_LOOT).toList();
        var secured = ending.securesLoot() ? found : List.<Exploration.PackItem>of();
        var forfeited = ending.securesLoot() ? List.<Exploration.PackItem>of() : found;
        var returned = wipe ? List.<Exploration.PackItem>of() : remainingPack.stream()
                .filter(item -> ending.securesLoot() || (item.kind() != Exploration.ItemKind.FOUND_LOOT
                        && item.kind() != Exploration.ItemKind.MINERAL)).toList();
        var carriedGear = new HashSet<String>();
        remainingPack.stream().filter(item -> item.kind() == Exploration.ItemKind.RECOVERED_GEAR)
                .forEach(item -> carriedGear.add(item.id()));
        var recoveredGear = new ArrayList<Gear>();
        var tombstones = new ArrayList<Tombstone>();
        var memorials = new ArrayList<Memorial>();
        for (Member member : run.party()) {
            var death = run.deaths().get(member.id());
            if (death == null) continue;
            memorials.add(death.memorial());
            for (Gear gear : member.loadout()) {
                boolean carried = carriedGear.contains(gear.id());
                if (carried && !wipe) recoveredGear.add(gear);
                else tombstones.add(new Tombstone(run.expeditionId(), gear.id(), gear.templateId(), member.id(),
                        carried ? BurnSource.RECOVERED_WIPE : BurnSource.FALLEN, 1));
            }
        }
        if (wipe) {
            var supplies = new TreeMap<String, Integer>();
            remainingPack.stream().filter(item -> item.kind() == Exploration.ItemKind.SUPPLY)
                    .forEach(item -> supplies.merge(item.id(), 1, Integer::sum));
            supplies.forEach((id, quantity) -> tombstones.add(new Tombstone(run.expeditionId(), id, id, null,
                    BurnSource.PACK_WIPE, quantity)));
        }

        int gained = ending.securesLoot() ? carriedDust : 0;
        int week = Math.incrementExact(home.week());
        int balance = Math.addExact(home.lunaDust(), gained);
        var receipt = new Receipt(run.expeditionId(), ending, week, gained, balance, survivors, recoveredGear, returned,
                secured, forfeited, memorials, tombstones, scars, signature);
        var ledger = new TreeMap<>(home.settlements());
        ledger.put(run.expeditionId(), receipt);
        var stocked = returned.stream().filter(item -> item.kind() != Exploration.ItemKind.RECOVERED_GEAR).toList();
        var settledHome = new Home(week, balance, added(home.storedGear(), recoveredGear), added(home.storedPack(), stocked),
                added(home.memorials(), memorials), added(home.tombstones(), tombstones), added(home.scars(), scars), ledger);
        return new Settled(settledHome, receipt, true);
    }

    private static void validatePack(Run run, List<Exploration.PackItem> pack) {
        if (pack.size() > Exploration.MAX_PACK_SLOTS) throw error("invalid_pack");
        var recovered = new HashSet<String>();
        for (var item : pack) {
            if (item.kind() == Exploration.ItemKind.RECOVERED_GEAR
                    && (!run.recovered().containsKey(item.id()) || !recovered.add(item.id()))) throw error("invalid_pack");
        }
    }

    private static Member member(Run run, String memberId) {
        return run.party().stream().filter(member -> member.id().equals(memberId)).findFirst()
                .orElseThrow(() -> error("unknown_member"));
    }

    private static <T> List<T> added(List<T> previous, List<T> next) {
        var all = new ArrayList<>(previous);
        all.addAll(next);
        return all;
    }

    private static <T> Map<String, T> ordered(Map<String, T> values) {
        return Collections.unmodifiableMap(new TreeMap<>(values));
    }

    private static void identifier(String id) {
        if (id == null || !ID.matcher(id).matches()) throw new IllegalArgumentException("Invalid settlement identifier");
    }

    private static void description(String value, int limit) {
        if (value == null || value.isBlank() || value.length() > limit) throw new IllegalArgumentException("Invalid memorial text");
    }

    private static RuleError error(String code) { return new RuleError(code); }

    private static String digest(String content) {
        try {
            return ContentText.hex(MessageDigest.getInstance("SHA-256").digest(content.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("Required SHA-256 implementation missing", impossible);
        }
    }
}
