// E-05 disposable prototype (#20). Not production code, not a contract.
// Server-side producer: it holds the true state and the true enemy intents, and writes two streams per seed:
//   seed_NNNN.client.jsonl  every payload the client may see (presented intents, projected statuses)
//   seed_NNNN.truth.jsonl   server-only records the scan uses to look for leaks (never sent to the client)
// Usage: java E05Producer --seeds=1..200 --out=DIR [--distortion=on|off] [--leak=none|field|per_viewer]
// --leak is a negative control: it seeds a known leak so the scan can prove it detects one.
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;

public class E05Producer {
    record StatusDef(String id, String stackPolicy, int maxStacks, int duration, List<String> visibility) {}
    record SkillDef(String id, String intentType, int dmgMin, int dmgMax, String statusId) {}
    record Intent(String enemyId, SkillDef skill, String targetId) {}

    // StatusDef.visibility (R-2 §3): the only status-instance fields the client may see.
    static final Map<String, StatusDef> STATUSES = Map.of(
            "core:status.bleed", new StatusDef("core:status.bleed", "intensity", 3, 3, List.of("status_id", "stacks", "remaining")),
            "core:status.stun", new StatusDef("core:status.stun", "refresh", 1, 1, List.of("status_id", "remaining")),
            "core:status.mark", new StatusDef("core:status.mark", "refresh", 1, 2, List.of("status_id", "remaining")));
    static final List<SkillDef> ENEMY_SKILLS = List.of(
            new SkillDef("core:skill.rend", "attack", 2, 4, "core:status.bleed"),
            new SkillDef("core:skill.daze", "debuff", 0, 0, "core:status.stun"),
            new SkillDef("core:skill.brand", "debuff", 0, 0, "core:status.mark"));
    static final SkillDef STRIKE = new SkillDef("core:skill.strike", "attack", 2, 4, null);

    static final class StatusInst {
        int instanceId, remaining, stacks;
        String statusId, sourceId, targetId;
        long appliedSeq;
    }

    static final class Unit {
        String id, side;
        int hp, maxHp, stress;
        boolean lastBreath, dead;
        List<StatusInst> statuses = new ArrayList<>();
    }

    final Random rules, pres;
    final boolean distortion;
    final String leak;
    final List<Unit> units = new ArrayList<>();
    final List<String> client = new ArrayList<>(), truth = new ArrayList<>();
    int round, nextInstance = 1;
    long seq;

    E05Producer(long seed, boolean distortion, String leak) {
        rules = new Random(seed);
        pres = new Random(seed * 31 + 7); // separate stream: presentation never changes outcomes
        this.distortion = distortion;
        this.leak = leak;
        for (int i = 1; i <= 4; i++) units.add(unit("p" + i, "party", 12, 50 + rules.nextInt(46)));
        for (int i = 1; i <= 3; i++) units.add(unit("e" + i, "enemy", 14, 0));
    }

    static Unit unit(String id, String side, int hp, int stress) {
        Unit u = new Unit();
        u.id = id; u.side = side; u.hp = hp; u.maxHp = hp; u.stress = stress;
        return u;
    }

    List<Unit> living(String side) {
        return units.stream().filter(u -> !u.dead && u.side.equals(side)).toList();
    }

    Unit byId(String id) {
        return units.stream().filter(u -> u.id.equals(id)).findFirst().orElseThrow();
    }

    boolean lethal(SkillDef s, String targetId) {
        return s.intentType().equals("attack") && byId(targetId).lastBreath;
    }

    void emit(Map<String, Object> m) { client.add(json(m)); }

    // ---- presented views ----
    Map<String, Object> project(StatusInst s) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (String f : STATUSES.get(s.statusId).visibility())
            m.put(f, switch (f) { case "status_id" -> s.statusId; case "stacks" -> s.stacks; case "remaining" -> s.remaining; default -> throw new IllegalStateException(f); });
        return m;
    }

    List<Object> combatants() {
        List<Object> out = new ArrayList<>();
        for (Unit u : units) if (!u.dead)
            out.add(m("id", u.id, "side", u.side, "hp", u.hp, "max_hp", u.maxHp, "stress", u.stress, "last_breath", u.lastBreath,
                    "statuses", u.statuses.stream().map(s -> (Object) project(s)).toList()));
        return out;
    }

    Map<String, Object> intentView(Intent i) {
        return m("enemy_id", i.enemyId(), "intent_type", i.skill().intentType(), "skill_id", i.skill().id(), "target_id", i.targetId());
    }

    void roundView(Unit viewer, boolean affected, List<Intent> intents, List<String> order) {
        emit(m("msg", "round_view", "round", round, "viewer_id", viewer.id, "frame", affected ? "fractured" : "normal",
                "turn_order", order, "combatants", combatants(), "intents", intents.stream().map(i -> (Object) intentView(i)).toList()));
    }

    // ---- rules ----
    void damage(Unit u, int d) {
        if (u.lastBreath) { u.dead = true; u.hp = 0; } // shortcut: no Deathblow roll (GDD §6.4), enough for E-05
        else { u.hp -= d; if (u.hp <= 0) { u.hp = 0; if (u.side.equals("party")) u.lastBreath = true; else u.dead = true; } }
        emit(m("msg", "hp_changed", "round", round, "unit_id", u.id, "hp", u.hp, "last_breath", u.lastBreath));
        if (u.dead) emit(m("msg", "unit_died", "round", round, "unit_id", u.id));
    }

    void applyStatus(Unit src, Unit tgt, StatusDef def) {
        StatusInst s = tgt.statuses.stream().filter(x -> x.statusId.equals(def.id())).findFirst().orElse(null);
        if (s == null) {
            s = new StatusInst();
            s.instanceId = nextInstance++; s.statusId = def.id(); s.sourceId = src.id; s.targetId = tgt.id; s.appliedSeq = seq++; s.stacks = 1;
            tgt.statuses.add(s);
        } else if (def.stackPolicy().equals("intensity")) s.stacks = Math.min(def.maxStacks(), s.stacks + 1);
        s.remaining = def.duration();
        emit(m("msg", "status_applied", "round", round, "target_id", tgt.id, "status", project(s)));
    }

    void resolve(Unit actor, SkillDef skill, Unit tgt) {
        boolean marked = tgt.statuses.stream().anyMatch(s -> s.statusId.equals("core:status.mark"));
        int dmg = skill.dmgMax() == 0 ? 0 : skill.dmgMin() + rules.nextInt(skill.dmgMax() - skill.dmgMin() + 1) + (marked ? 2 : 0);
        emit(m("msg", "action_resolved", "round", round, "actor_id", actor.id, "skill_id", skill.id(), "target_id", tgt.id, "hp_delta", -dmg));
        if (dmg > 0) damage(tgt, dmg);
        if (skill.statusId() != null && !tgt.dead) applyStatus(actor, tgt, STATUSES.get(skill.statusId()));
        if (actor.side.equals("enemy")) tgt.stress = Math.min(99, tgt.stress + 4);
    }

    void expire(Unit u, StatusInst s) {
        u.statuses.remove(s);
        emit(m("msg", "status_expired", "round", round, "unit_id", u.id, "status_id", s.statusId));
    }

    /** Owner-turn-start ticks in applied_seq order. Returns true when the turn is skipped. */
    boolean tickTurnStart(Unit u) {
        boolean skip = false;
        for (StatusInst s : u.statuses.stream().sorted(Comparator.comparingLong(x -> x.appliedSeq)).toList()) {
            if (u.dead) break;
            if (s.statusId.equals("core:status.mark")) continue; // mark counts down at round end
            if (s.statusId.equals("core:status.bleed")) {
                emit(m("msg", "status_tick", "round", round, "unit_id", u.id, "status_id", s.statusId, "hp_delta", -s.stacks));
                damage(u, s.stacks);
            } else { skip = true; emit(m("msg", "turn_skipped", "round", round, "unit_id", u.id)); }
            if (--s.remaining <= 0) expire(u, s);
        }
        return skip || u.dead;
    }

    void playRound() {
        for (Unit p : living("party")) p.stress = Math.min(99, p.stress + rules.nextInt(6));
        Map<Unit, Integer> roll = new HashMap<>();
        for (Unit u : units) if (!u.dead) roll.put(u, rules.nextInt(8) + 1);
        List<Unit> order = roll.keySet().stream().sorted(Comparator.comparing((Unit u) -> -roll.get(u)).thenComparing(u -> u.id)).toList();
        List<String> orderIds = order.stream().map(u -> u.id).toList();

        // Enemies commit true intents; one presented intent per enemy per round, shared by every view of the round.
        List<Unit> party = living("party");
        Unit selected = order.stream().filter(u -> u.side.equals("party")).findFirst().orElseThrow();
        boolean affected = distortion && selected.stress >= 75; // GDD §8.4 Fraying trigger only
        List<Intent> trueIntents = new ArrayList<>(), shown = new ArrayList<>();
        for (Unit e : living("enemy")) {
            Intent t = new Intent(e.id, ENEMY_SKILLS.get(rules.nextInt(ENEMY_SKILLS.size())), party.get(rules.nextInt(party.size())).id);
            boolean guard = lethal(t.skill(), t.targetId());
            List<Intent> alts = new ArrayList<>();
            for (SkillDef s : ENEMY_SKILLS) for (Unit p : party)
                if (!(s == t.skill() && p.id.equals(t.targetId())) && !lethal(s, p.id)) alts.add(new Intent(e.id, s, p.id));
            boolean distort = affected && !guard && !alts.isEmpty() && pres.nextInt(100) < 50;
            Intent p = distort ? alts.get(pres.nextInt(alts.size())) : t;
            trueIntents.add(t);
            shown.add(p);
            truth.add(json(m("rec", "intent", "round", round, "enemy_id", e.id, "true_intent_type", t.skill().intentType(), "true_skill_id", t.skill().id(),
                    "true_target_id", t.targetId(), "presented_skill_id", p.skill().id(), "presented_target_id", p.targetId(),
                    "distorted", distort, "lethal_guard", guard, "affected", affected, "commit_seq", client.size())));
        }
        roundView(selected, affected, shown, orderIds);
        if (leak.equals("field")) // negative control: a truth field added to the presented payload
            client.set(client.size() - 1, client.getLast().replace("\"target_id\":", "\"true_target_id\":\"" + trueIntents.getFirst().targetId() + "\",\"target_id\":"));

        Set<String> acted = new HashSet<>();
        for (Unit u : order) {
            if (u.dead || living("party").isEmpty() || living("enemy").isEmpty()) continue;
            if (leak.equals("per_viewer") && u.side.equals("party")) { // negative control: views built per viewer, calm viewers see the truth
                boolean a = distortion && u.stress >= 75;
                List<Intent> v = new ArrayList<>();
                for (int i = 0; i < shown.size(); i++)
                    if (!acted.contains(shown.get(i).enemyId()) && !byId(shown.get(i).enemyId()).dead) v.add(a ? shown.get(i) : trueIntents.get(i));
                roundView(u, a, v, orderIds);
            }
            emit(m("msg", "turn_start", "round", round, "unit_id", u.id));
            if (tickTurnStart(u)) continue;
            if (u.side.equals("enemy")) {
                Intent t = trueIntents.stream().filter(i -> i.enemyId().equals(u.id)).findFirst().orElseThrow();
                Unit tgt = byId(t.targetId());
                List<Unit> alive = living("party");
                if (tgt.dead) tgt = alive.get(rules.nextInt(alive.size())); // GDD §6.6: re-pick within the same action type
                truth.add(json(m("rec", "resolved", "round", round, "enemy_id", u.id, "client_seq", client.size())));
                acted.add(u.id);
                resolve(u, t.skill(), tgt);
            } else {
                List<Unit> foes = living("enemy");
                resolve(u, STRIKE, foes.get(rules.nextInt(foes.size())));
            }
        }
        for (Unit u : units) if (!u.dead)
            for (StatusInst s : List.copyOf(u.statuses)) if (s.statusId.equals("core:status.mark") && --s.remaining <= 0) expire(u, s);
        truth.add(json(m("rec", "round_end", "round", round, "client_seq", client.size())));
        emit(m("msg", "round_end", "round", round));
    }

    String stateHash() throws Exception {
        StringBuilder sb = new StringBuilder("rounds=" + round);
        for (Unit u : units) {
            sb.append('|').append(u.id).append(',').append(u.hp).append(',').append(u.dead).append(',').append(u.lastBreath).append(',').append(u.stress);
            for (StatusInst s : u.statuses) sb.append(',').append(s.statusId).append(':').append(s.stacks).append(':').append(s.remaining);
        }
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(sb.toString().getBytes()));
    }

    void play() throws Exception {
        for (round = 1; round <= 10 && !living("party").isEmpty() && !living("enemy").isEmpty(); round++) playRound();
        round--;
        emit(m("msg", "battle_end", "rounds", round));
        truth.add(json(m("rec", "final", "rounds", round, "state_hash", stateHash())));
    }

    // ---- tiny JSON writer (JDK has none); keys keep insertion order ----
    static Map<String, Object> m(Object... kv) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) m.put((String) kv[i], kv[i + 1]);
        return m;
    }

    static String json(Object o) {
        if (o instanceof Map<?, ?> mp) {
            StringJoiner j = new StringJoiner(",", "{", "}");
            mp.forEach((k, v) -> j.add(json(k) + ":" + json(v)));
            return j.toString();
        }
        if (o instanceof List<?> l) {
            StringJoiner j = new StringJoiner(",", "[", "]");
            l.forEach(v -> j.add(json(v)));
            return j.toString();
        }
        if (o instanceof String s) return "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"") + "\""; // ids only, no control chars
        return String.valueOf(o);
    }

    public static void main(String[] args) throws Exception {
        Map<String, String> a = new HashMap<>(Map.of("--seeds", "1..200", "--distortion", "on", "--leak", "none"));
        for (String s : args) { String[] kv = s.split("=", 2); a.put(kv[0], kv[1]); }
        if (!a.containsKey("--out")) throw new IllegalArgumentException("--out=DIR is required");
        if (!Set.of("none", "field", "per_viewer").contains(a.get("--leak"))) throw new IllegalArgumentException("bad --leak");
        String[] r = a.get("--seeds").split("\\.\\.");
        Path out = Files.createDirectories(Path.of(a.get("--out")));
        int payloads = 0;
        for (long seed = Long.parseLong(r[0]); seed <= Long.parseLong(r[1]); seed++) {
            E05Producer p = new E05Producer(seed, a.get("--distortion").equals("on"), a.get("--leak"));
            p.play();
            Files.write(out.resolve(String.format("seed_%04d.client.jsonl", seed)), p.client);
            Files.write(out.resolve(String.format("seed_%04d.truth.jsonl", seed)), p.truth);
            payloads += p.client.size();
        }
        System.out.println("E05 PRODUCED seeds=" + a.get("--seeds") + " distortion=" + a.get("--distortion") + " leak=" + a.get("--leak") + " client_payloads=" + payloads
                + " java=" + System.getProperty("java.runtime.version"));
    }
}
