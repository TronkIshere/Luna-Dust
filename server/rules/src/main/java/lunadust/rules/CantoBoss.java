package lunadust.rules;

import java.util.ArrayList;
import java.util.List;

final class CantoBoss {
    static final String SHUTTER = "canto1:close_shutter";
    static final String SLUICE = "canto1:open_sluice";
    static final String BURN = "canto1:burn_root_bed";
    static final String OIL = "lantern_oil";

    enum Kind {
        ROOT("root_mother"), MOON("moonwatch_beast"), MATRIARCH("tide_eye_matriarch"), WARDEN("tidewarden");
        final String key;
        Kind(String key) { this.key = key; }
        String skill(String suffix) { return "canto1:" + key + "_" + suffix; }
    }

    static Kind kind(String id) {
        for (var kind : Kind.values()) {
            if (id.equals("foe_canto1:" + kind.key) || id.startsWith("foe_canto1:" + kind.key + "_")
                    || id.equals("canto1:" + kind.key)) return kind;
        }
        return null;
    }

    record Pending(String skill, List<Integer> ranks, List<String> targets, List<Integer> originalRanks,
                   List<String> awaiting, int damage, int threshold) {
        Pending {
            ranks = List.copyOf(ranks);
            targets = List.copyOf(targets);
            originalRanks = List.copyOf(originalRanks);
            awaiting = List.copyOf(awaiting);
        }
        Pending afterTurn(String unit) {
            return new Pending(skill, ranks, targets, originalRanks, awaiting.stream().filter(id -> !unit.equals(id)).toList(),
                    damage, threshold);
        }
        Pending hit(int amount) {
            return new Pending(skill, ranks, targets, originalRanks, awaiting, damage + amount, threshold);
        }
    }

    record Mark(String skill, String target, int expires) {}
    record Progress(int step, int ordinary, int alternation, int tide, int shutter, int burned, int interactionRound,
                    int quiet, int lastQuiet, int vulnerability, boolean recovering, Pending pending, Mark mark) {}

    static final class Turn {
        int step, ordinary, alternation, tide, shutter, burned, interactionRound, quiet, vulnerability;
        int lastQuiet = -10;
        boolean recovering;
        Pending pending;
        Mark mark;

        Turn(Progress saved) {
            if (saved == null) return;
            step = saved.step(); ordinary = saved.ordinary(); alternation = saved.alternation();
            tide = saved.tide(); shutter = saved.shutter(); burned = saved.burned();
            interactionRound = saved.interactionRound(); quiet = saved.quiet(); lastQuiet = saved.lastQuiet();
            vulnerability = saved.vulnerability(); recovering = saved.recovering();
            pending = saved.pending(); mark = saved.mark();
        }

        Progress snapshot() {
            return new Progress(step, ordinary, alternation, tide, shutter, burned, interactionRound, quiet, lastQuiet,
                    vulnerability, recovering, pending, mark);
        }

        void changePhase() {
            step = ordinary = alternation = tide = quiet = vulnerability = 0;
            lastQuiet = -10;
            recovering = false;
            pending = null;
            mark = null;
        }
    }

    static String rotation(Kind kind, int phase, int step, int highestStress, Turn turn, boolean stilling) {
        if (turn.pending != null) return turn.pending.skill();
        if (turn.recovering) return "";
        return switch (kind) {
            case ROOT -> switch (phase) {
                case 0 -> pick(step, "entangle", "sprout", "entangle", "feed");
                case 1 -> pick(step, "corpse_pull", "rest", "lash", "feed_remnants", "lash");
                default -> pick(step, "call_name", "canopy", "rest", "deep_root");
            };
            case MOON -> switch (phase) {
                case 0 -> pick(step, "maul_chained", "howl", "maul_chained", "chain_sweep");
                case 1 -> pick(step, "pounce", "rest", "maul", "moon_mark", "maul");
                default -> pick(step, "crescent", "rest", "hook", "lost_howl");
            };
            case MATRIARCH -> switch (phase) {
                case 0 -> pick(step, "bite", "brood_call", "bite");
                case 1 -> pick(step, "gaze", "fin", "fin");
                default -> pick(step, "shell_ram", "trace", "shell_ram");
            };
            case WARDEN -> switch (phase) {
                case 0 -> {
                    String skill = pick(Math.min(3, highestStress / 25), "still", "undertow", "crush", "murmur");
                    yield List.of("still", "murmur").contains(skill) && turn.ordinary - turn.lastQuiet <= 2
                            ? "undertow" : skill;
                }
                case 1 -> pick(step, "current", "shell_wave", "current", highestStress >= 75 ? "mute" : "current");
                // The first Calm round opens the heart. The second one in a row ends the fight (RankedBattle.still).
                default -> stilling ? highestStress < 25 ? "quiet_heart" : pick(step, "judgment", "anchor")
                        : turn.quiet >= 2 && turn.ordinary - turn.lastQuiet > 3 ? "quiet_heart"
                        : pick(step, "judgment", "anchor");
            };
        };
    }

    private static String pick(int turn, String... skills) { return skills[turn % skills.length]; }

    static List<Integer> paired(List<RankedBattle.Fighter> party, List<List<Integer>> pairs, int alternation) {
        var best = new ArrayList<List<Integer>>();
        int max = -1;
        for (var pair : pairs) {
            int occupied = (int) pair.stream().filter(rank -> party.stream().anyMatch(fighter -> covers(fighter, rank))).count();
            if (occupied > max) { max = occupied; best.clear(); }
            if (occupied == max) best.add(pair);
        }
        return best.get(alternation % best.size());
    }

    static boolean covers(RankedBattle.Fighter unit, int rank) {
        return unit.rank() <= rank && rank < unit.rank() + unit.size();
    }
}
