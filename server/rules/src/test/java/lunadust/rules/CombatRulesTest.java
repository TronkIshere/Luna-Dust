package lunadust.rules;

import lunadust.content.ContentCatalog;
import lunadust.content.ContentCatalog.Skill;
import lunadust.content.ContentCatalog.Unit;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public final class CombatRulesTest {
    private static final String VICTORY = "2f64a8010eb6a2dfb608f321f97207050d5f36a701a00e9cb00612d939da2b20";
    private static final String DEFEAT = "9d84740c17cc81992c82473af31b51df3b5b4baea1375ab746b3a950b1c898c6";

    public static void main(String[] args) throws Exception {
        var content = ContentCatalog.load(Path.of(args[0]));
        var battle = new Battle(content, 0);
        formulas(content);
        var opening = battle.begin(2, 0, "crypt_foe", "foe").state();
        var preview = battle.preview(opening, "strike", "foe");
        require(preview != null && preview.hitPercent() == 78, "Preview must equal ACC − dodge");
        require(opening.party().rank() == 1 && opening.enemy().rank() == 1, "Both fighters start in rank one");
        var invalid = (Battle.Rejected) battle.useSkill(opening, "strike", "scout");
        require(invalid.state() == opening && !invalid.retryable() && invalid.code().equals("invalid_command"),
                "Invalid attack changed state or did not return contract error");
        require(battle.preview(opening, "strike", "scout") == null, "Invalid target received a preview");

        var firstRoll = new CommandRandom(opening.seed(), opening.sequence() + 1).below(100) + 1;
        var attack = (Battle.Accepted) battle.useSkill(opening, "strike", "foe");
        var firstEvent = attack.events().getFirst();
        require(firstEvent.get("type").equals("action_resolved") &&
                firstEvent.get("result").equals("miss") == (firstRoll > preview.hitPercent()),
                "Attack did not use the shown hit probability");

        var fight = replay(battle, 1, true);
        var pass = replay(battle, 1, false);
        require(fight.state().outcome().equals("victory") && fight.hash().equals(VICTORY), "Victory trace changed");
        require(pass.state().outcome().equals("defeat") && pass.hash().equals(DEFEAT), "Defeat trace changed");
        require(fight.equals(replay(battle, 1, true)) && pass.equals(replay(battle, 1, false)),
                "Repeated combat trace differs");
        require(battle.pass(fight.state()) instanceof Battle.Rejected, "A finished battle accepted a command");
        System.out.println("PASS combat formula ordering, clamping, preview and invalid command");
        System.out.println("PASS victory golden " + fight.hash());
        System.out.println("PASS defeat golden " + pass.hash());
    }

    private static Replay replay(Battle battle, int seed, boolean useSkill) throws Exception {
        var start = battle.begin(seed, 0, "crypt_foe", "foe");
        var events = new ArrayList<>(start.events());
        Battle.State state = start.state();
        var commands = new ArrayList<String>();
        commands.add("engage:crypt_foe");
        for (int guard = 0; !state.finished() && guard < 50; guard++) {
            require(state.actor().equals("scout"), "Authority should stop only at the player");
            var intent = battle.enemyIntent(state);
            if (intent != null) {
                require(intent.equals(new Battle.Intent("foe", "claw", "scout")), "Unexpected enemy intent");
            }
            var step = (Battle.Accepted) (useSkill
                    ? battle.useSkill(state, "strike", "foe")
                    : battle.pass(state));
            commands.add(useSkill ? "use_skill:strike:foe" : "pass_turn");
            state = step.state();
            events.addAll(step.events());
        }
        require(state.finished(), "Combat did not finish");
        require(events.stream().anyMatch(e -> e.get("type").equals("last_breath")), "Missing Last Breath");
        require(events.stream().filter(e -> e.get("type").equals("unit_died")).count() == 1, "Expected exactly one death");
        require(events.getLast().get("type").equals("battle_ended"), "Missing final outcome event");
        var canonical = new StringBuilder(state.hash()).append('\n');
        for (String command : commands) {
            canonical.append(command).append('\n');
        }
        for (var event : events) {
            canonical.append(new TreeMap<>(event)).append('\n');
        }
        var digest = MessageDigest.getInstance("SHA-256").digest(canonical.toString().getBytes(StandardCharsets.UTF_8));
        return new Replay(state, commands, events, HexFormat.of().formatHex(digest));
    }

    private static void formulas(ContentCatalog content) {
        Unit actor = content.characters.get("scout");
        Unit target = content.enemies.get("foe");
        Skill strike = content.skills.get("strike");
        require(CombatMath.hitPercent(actor, strike, target, 0, 0) == 78, "Base hit");
        require(CombatMath.hitPercent(actor, strike, target, 0, -90) == 5, "Hit lower clamp");
        require(CombatMath.hitPercent(actor, strike, target, 0, 90) == 95, "Hit upper clamp");
        require(CombatMath.critPercent(actor, strike, -3, 0) == 6, "Negative luck truncation");
        require(CombatMath.critPercent(actor, strike, 0, 100) == 40, "Crit upper clamp");
        require(CombatMath.critPercent(actor, strike, 0, -100) == 0, "Crit lower clamp");
        require(CombatMath.damage(7, 80, 12, true, 31) == 5, "Damage truncates, then crit truncates, then PROT rounds up");
        require(CombatMath.damage(5, 100, 10, false, 75) == 2, "PROT upper clamp");
        require(CombatMath.damage(5, 100, 10, false, -20) == 5, "PROT lower clamp");
        require(CombatMath.damage(0, 0, 1, false, 60) == 1, "Damage lower clamp");
        require(CombatMath.survivesDeathblow(30, target) && !CombatMath.survivesDeathblow(31, target),
                "Deathblow inclusive threshold");
        var weak = new Unit(1, 0, 0, 0, 0, 0, 0, 0, List.of("claw"));
        var strong = new Unit(1, 0, 0, 0, 0, 100, 0, 0, List.of("claw"));
        require(CombatMath.deathblowResistance(weak) == 10 && CombatMath.deathblowResistance(strong) == 60,
                "Deathblow clamps");
    }

    private static void require(boolean checked, String failure) {
        if (!checked) {
            throw new AssertionError(failure);
        }
    }

    private record Replay(Battle.State state, List<String> commands, List<Map<String, Object>> events, String hash) {}
}
