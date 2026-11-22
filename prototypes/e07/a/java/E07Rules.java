import java.util.*;

/** E-07 rules per shared/SPEC.md. Pure: no I/O, no clock. Disposable prototype. */
public final class E07Rules {
    static final long M = 0xFFFFFFFFL;

    static final class Rng {
        long x;
        Rng(long seed, long seq) {
            x = (seed ^ (seq * 0x9E3779B1L)) & M;
            x ^= x >>> 16; x = (x * 0x045D9F3BL) & M; x ^= x >>> 16;
            if (x == 0) x = 0x6D2B79F5L;
        }
        long next() { x ^= (x << 13) & M; x ^= x >>> 17; x ^= (x << 5) & M; return x; }
        int d100() { return (int) (next() % 100) + 1; }
        int below(int n) { return (int) (next() % n); }
    }

    static final class Status { String id; int stacks, turns; Status(String i, int s, int t) { id = i; stacks = s; turns = t; } }

    static final class Unit {
        String id, weapon; int side, hp, maxHp, str, dex, lck, vit, prot, dodge, resist; boolean lastBreath, dead;
        List<Status> statuses = new ArrayList<>();
        Status get(String sid) { for (Status s : statuses) if (s.id.equals(sid)) return s; return null; }
    }

    static final class State { List<Unit> units = new ArrayList<>(); long seed; int turn, seq, light; boolean over; }

    final Map<String, Object> weapons, skills, statuses;

    @SuppressWarnings("unchecked")
    public E07Rules(Map<String, Object> content) {
        weapons = (Map<String, Object>) content.get("weapons");
        skills = (Map<String, Object>) content.get("skills");
        statuses = (Map<String, Object>) content.get("statuses");
    }

    static int i(Object m, String k) { return ((Number) ((Map<?, ?>) m).get(k)).intValue(); }
    static int clamp(int v, int lo, int hi) { return Math.max(lo, Math.min(hi, v)); }
    static int mod(int x) { return x - 10; }

    @SuppressWarnings("unchecked")
    public State create(Map<String, Object> setup) {
        State s = new State();
        s.seed = ((Number) setup.get("seed")).longValue();
        s.light = setup.containsKey("light") ? i(setup, "light") : 0;
        for (Object o : (List<Object>) setup.get("units")) {
            Map<String, Object> m = (Map<String, Object>) o;
            Unit u = new Unit();
            u.id = (String) m.get("id"); u.weapon = (String) m.get("weapon");
            u.side = i(m, "side"); u.maxHp = i(m, "hp"); u.hp = m.containsKey("cur_hp") ? i(m, "cur_hp") : u.maxHp;
            u.str = i(m, "str"); u.dex = i(m, "dex"); u.lck = i(m, "lck"); u.vit = i(m, "vit");
            u.prot = i(m, "prot"); u.dodge = i(m, "dodge"); u.resist = i(m, "resist");
            u.lastBreath = u.hp == 0;
            if (m.containsKey("statuses")) for (Object so : (List<Object>) m.get("statuses")) {
                Map<String, Object> sm = (Map<String, Object>) so;
                u.statuses.add(new Status((String) sm.get("id"), i(sm, "stacks"), i(sm, "turns")));
            }
            s.units.add(u);
        }
        return s;
    }

    String kind(String sid) { return (String) ((Map<?, ?>) statuses.get(sid)).get("kind"); }

    /** Applies one command; returns the domain events. */
    public List<String> apply(State s, String skillId, int target) {
        List<String> ev = new ArrayList<>();
        Unit a = s.units.get(s.turn);
        Object skill = skills.get(skillId);
        if (s.over) { ev.add("reject:over"); return ev; }
        if (skill == null) { ev.add("reject:skill"); return ev; }
        if (target < 0 || target >= s.units.size()) { ev.add("reject:target"); return ev; }
        Unit t = s.units.get(target);
        if (t.dead) { ev.add("reject:dead"); return ev; }
        if (t.side == a.side) { ev.add("reject:side"); return ev; }
        s.seq += 1;
        Rng r = new Rng(s.seed, s.seq);
        // start of turn: dot statuses tick, then skip statuses
        for (Status st : new ArrayList<>(a.statuses)) {
            if (!kind(st.id).equals("dot")) continue;
            ev.add("tick:" + a.id + ":" + st.stacks);
            boolean pending = damage(a, st.stacks, ev);
            if (--st.turns <= 0) { a.statuses.remove(st); ev.add("expire:" + a.id + ":" + st.id); }
            if (pending) deathCheck(a, r, ev);
            if (a.dead) { advance(s, ev); return ev; }
        }
        for (Status st : new ArrayList<>(a.statuses)) {
            if (!kind(st.id).equals("skip")) continue;
            ev.add("skip:" + a.id);
            a.statuses.remove(st); ev.add("expire:" + a.id + ":" + st.id);
            advance(s, ev); return ev;
        }
        Object w = weapons.get(a.weapon);
        int hit = clamp(i(skill, "acc") + i(w, "acc") + mod(a.dex) + s.light - t.dodge, 5, 95);
        if (r.d100() > hit) { ev.add("miss:" + a.id + ":" + t.id); advance(s, ev); return ev; }
        int critPct = clamp(i(w, "crit") + i(skill, "crit") + mod(a.lck) / 2 + s.light, 0, 40);
        boolean crit = r.d100() <= critPct;
        int roll = i(w, "min") + r.below(i(w, "max") - i(w, "min") + 1);
        int dmg = Math.max(1, roll * i(skill, "pct") * (100 + 3 * mod(a.str)) / 10000);
        if (crit) dmg = dmg * 3 / 2;
        Status wk = a.get("weaken"); // Weaken: -25 % per stack after crit, before PROT; one turn per hit
        boolean wkExpired = false;
        if (wk != null) { dmg = Math.max(1, dmg * (100 - 25 * wk.stacks) / 100); if (--wk.turns <= 0) { a.statuses.remove(wk); wkExpired = true; } }
        int p = clamp(t.prot, 0, 60);
        dmg = (dmg * (100 - p) + 99) / 100;
        ev.add("hit:" + a.id + ":" + t.id + ":" + dmg + ":" + (crit ? 1 : 0));
        if (wkExpired) ev.add("expire:" + a.id + ":weaken");
        boolean pending = damage(t, dmg, ev);
        for (Object eo : (List<?>) ((Map<?, ?>) skill).get("effects")) {
            if (t.dead) break;
            String sid = (String) ((Map<?, ?>) eo).get("status");
            int land = clamp(i(eo, "chance") - t.resist, 5, 95);
            if (r.d100() <= land) {
                Object def = statuses.get(sid);
                Status st = t.get(sid);
                if (st == null) { st = new Status(sid, 1, i(def, "turns")); t.statuses.add(st); }
                else { st.stacks = Math.min(i(def, "max_stacks"), st.stacks + 1); st.turns = i(def, "turns"); }
                ev.add("status:" + t.id + ":" + sid + ":" + st.stacks);
            }
        }
        if (pending) deathCheck(t, r, ev);
        advance(s, ev);
        return ev;
    }

    /** Returns true when a deathblow check is pending (unit was already in Last Breath). */
    static boolean damage(Unit u, int dmg, List<String> ev) {
        if (u.lastBreath) return true;
        u.hp = Math.max(0, u.hp - dmg);
        if (u.hp == 0) { u.lastBreath = true; ev.add("lastbreath:" + u.id); }
        return false;
    }

    static void deathCheck(Unit u, Rng r, List<String> ev) {
        int resist = clamp(30 + 2 * mod(u.vit), 10, 60);
        if (r.d100() <= resist) ev.add("survive:" + u.id);
        else { u.dead = true; u.statuses.clear(); ev.add("death:" + u.id); }
    }

    static void advance(State s, List<String> ev) {
        boolean[] alive = new boolean[2];
        for (Unit u : s.units) if (!u.dead) alive[u.side] = true;
        if (!alive[0] || !alive[1]) { s.over = true; ev.add("over:" + (alive[0] ? 0 : 1)); return; }
        int n = s.units.size();
        for (int k = 1; k <= n; k++) { int j = (s.turn + k) % n; if (!s.units.get(j).dead) { s.turn = j; return; } }
    }

    public static String canonical(State s) {
        StringBuilder b = new StringBuilder();
        for (Unit u : s.units) {
            b.append(u.id).append(',').append(u.hp).append(',').append(u.lastBreath ? 1 : 0).append(',').append(u.dead ? 1 : 0).append(",[");
            for (Status st : u.statuses) b.append(st.id).append(':').append(st.stacks).append(':').append(st.turns).append(';');
            b.append("]|");
        }
        return b.append('t').append(s.turn).append("|s").append(s.seq).append("|o").append(s.over ? 1 : 0).toString();
    }

    public static String hash(State s) {
        long h = 2166136261L;
        for (char c : canonical(s).toCharArray()) { h ^= c; h = (h * 16777619L) & M; }
        return String.format("%08x", h);
    }
}
