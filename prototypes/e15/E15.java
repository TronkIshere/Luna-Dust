package lunadust.content;

import lunadust.rules.CommandRandom;
import lunadust.rules.Expedition;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

public final class E15 {
    private static final List<String> COMMANDS = List.of("east", "east");
    private static final Expedition ROOMS = new Expedition(Map.of(
            "gate", Map.of("east", "hall"), "hall", Map.of("east", "crypt"), "crypt", Map.of()));

    public static void main(String[] args) throws Exception {
        String baseline = Files.readString(Path.of(args[0])).strip();
        String modified = Files.readString(Path.of(args[1])).strip();
        int baseFoes = 0;
        int changedFoes = 0;
        Outcome sampleBase = null;
        Outcome sampleModified = null;
        for (int seed = 1; seed <= 1000; seed++) {
            var normal = run(seed, () -> baseline, () -> {});
            var changed = run(seed, () -> modified, () -> {});
            var current = new AtomicReference<>(baseline);
            var reloaded = run(seed, current::get, () -> current.set(modified));
            require(normal.equals(reloaded), "Late activation changed an active expedition");
            require(changed.equals(resolve(changed.saved(), () -> {})), "Pinned replay differed");
            require(normal.light() == 92 && changed.light() == 78, "Unexpected light decay");
            baseFoes += normal.opponent().equals("foe") ? 1 : 0;
            changedFoes += changed.opponent().equals("foe") ? 1 : 0;
            if (seed == 1) {
                sampleBase = normal;
                sampleModified = changed;
            }
        }
        require(changedFoes > baseFoes, "The authored weight did not change selection");
        System.out.println("PASS data-only light (1000 runs each): base=" + sampleBase.light()
                + " modified=" + sampleModified.light());
        System.out.println("PASS data-only weights (1000 runs each): baseline foe=" + baseFoes
                + " modified foe=" + changedFoes);
        System.out.println("PASS late activation unchanged: 1000/1000");
        System.out.println("PASS pinned replay identity: 1000/1000");
        System.out.println("seed 1 baseline: " + sampleBase.hash());
        System.out.println("seed 1 modified: " + sampleModified.hash());
    }

    private static Outcome run(int seed, Supplier<String> activeSettings, Runnable afterFirstMove) throws Exception {
        return resolve(new Saved(seed, activeSettings.get(), COMMANDS), afterFirstMove);
    }

    private static Outcome resolve(Saved saved, Runnable afterFirstMove) throws Exception {
        var settings = (Map<?, ?>) ContentJson.read(saved.settingsJson());
        int decay = ((Long) settings.get("decay_per_move")).intValue();
        var weights = new TreeMap<String, Integer>();
        ((Map<?, ?>) settings.get("enemy_weights")).forEach((key, value) ->
                weights.put((String) key, ((Long) value).intValue()));
        require(decay >= 1 && decay <= 100 && weights.values().stream().allMatch(weight -> weight > 0),
                "Invalid prototype modifier");
        var stepState = ROOMS.start(saved.seed(), "gate");
        int light = 100;
        for (String exit : saved.commands()) {
            var step = (Expedition.Accepted) ROOMS.apply(stepState, new Expedition.Move(exit));
            stepState = step.state();
            light = Math.max(0, light - decay);
            if (stepState.acceptedSequence() == 1) {
                afterFirstMove.run();
            }
        }
        int roll = new CommandRandom(saved.seed(), stepState.acceptedSequence())
                .below(weights.values().stream().mapToInt(Integer::intValue).sum());
        String opponent = select(weights, roll);
        String canonical = stepState.hash() + "\n" + light + "\n" + opponent + "\n" + saved.settingsJson();
        byte[] digest = MessageDigest.getInstance("SHA-256").digest(canonical.getBytes(StandardCharsets.UTF_8));
        return new Outcome(saved, light, opponent, HexFormat.of().formatHex(digest));
    }

    private static String select(Map<String, Integer> weights, int roll) {
        for (var candidate : weights.entrySet()) {
            roll -= candidate.getValue();
            if (roll < 0) {
                return candidate.getKey();
            }
        }
        throw new IllegalStateException("No candidate");
    }

    private static void require(boolean result, String message) {
        if (!result) {
            throw new AssertionError(message);
        }
    }

    private record Saved(int seed, String settingsJson, List<String> commands) {}
    private record Outcome(Saved saved, int light, String opponent, String hash) {}
}
