package lunadust.runtime;

import java.util.List;
import java.util.Map;
import lunadust.rules.RankedBattle;
import lunadust.rules.RankedBattle.Fighter;
import lunadust.rules.RankedBattle.State;

/** One shared boss per expedition. Turns from both fronts enter the same ordered expedition log. */
final class CoopBossRaid {
    static int hpPercent(int accounts) {
        return switch (accounts) {
            case 1 -> 100;
            case 2 -> 125;
            case 3 -> 150;
            case 4 -> 180;
            case 5, 6 -> 260;
            case 7, 8 -> 350;
            default -> throw new IllegalArgumentException("Invalid raid size");
        };
    }

    static RankedBattle.Unit scale(RankedBattle.Unit unit, String encounter, int accounts) {
        if (!unit.id().equals("foe_" + encounter)) return unit;
        return DungeonTier.resize(unit, hpPercent(accounts), 0);
    }

    final long a;
    final long b;
    private final String encounter;
    private final String bossId;
    private int phase;
    private int hp;
    private int auxiliaryHp;
    private String bound = "";
    private int releases;
    private int transitions;
    private boolean calmA;
    private boolean calmB;

    CoopBossRaid(long a, long b, RankedBattle engine, State initial) {
        this.a = a;
        this.b = b;
        encounter = initial.encounterId();
        var body = initial.living(RankedBattle.Side.ENEMY).stream()
                .filter(f -> engine.bossPhase(f) > 0).findFirst().orElseThrow();
        bossId = body.id();
        hp = body.hp();
        phase = engine.bossPhase(body);
        auxiliaryHp = maximum();
    }

    long other(long id) { return id == a ? b : a; }
    private String objective() {
        return switch (encounter) {
            case OssuaryDungeon.BOSS -> List.of("leech_roots", "binding_root", "brood").get(phase - 1);
            case MoonwatchDungeon.BOSS -> "moon_double";
            case RiptideDungeon.BOSS -> "side_eye";
            case TidewardenDungeon.BOSS -> "anchor";
            default -> throw new IllegalStateException("Unknown raid");
        };
    }

    private int maximum() { return objective().equals("binding_root") ? 1 : 2; }
    private String target() { return "raid:" + objective() + ":" + phase; }

    RankedBattle.RaidTurn turn(long fight) {
        return new RankedBattle.RaidTurn(fight == b ? target() : "", auxiliaryHp, fight == a ? bound : "", fight == a ? calmB : calmA);
    }

    Map<String,Object> view(long fight) {
        return Map.of("front", fight == a ? "A" : "B", "boss", encounter, "hp", hp, "phase", phase,
                "target", target(), "objective", objective(), "remaining", auxiliaryHp, "max", maximum(),
                "bound", bound, "transitions", transitions);
    }

    /** Apply an accepted command once. Never subtract a hit from both the body and its secondary target. */
    Fighter accept(long fight, RankedBattle engine, State result, State main, RankedBattle.Action action) {
        var body = result.fighter(bossId);
        if (fight == a) calmA = engine.calm(result, bossId);
        else calmB = engine.calm(result, bossId);
        if (turn(fight).cuts(action) && --auxiliaryHp == 0 && !bound.isEmpty()) {
            releases++;
            bound = "";
        }
        int next = engine.bossPhase(body);
        if (next != phase) {
            if (next != phase + 1) throw new IllegalStateException("Invalid raid phase");
            phase = next;
            transitions++;
            auxiliaryHp = maximum();
            bound = "";
            if (objective().equals("binding_root")) {
                var line = main.living(RankedBattle.Side.PARTY);
                bound = line.stream().filter(f -> f.id().contains(":knight_")).findFirst()
                        .or(() -> line.stream().findFirst()).map(Fighter::id).orElse("");
            }
        }
        hp = body.hp();
        return body;
    }

    int releases() { return releases; }
}
