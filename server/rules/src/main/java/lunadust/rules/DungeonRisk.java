package lunadust.rules;

/** Playtest targets for expeditions with permanent casualties, expressed per completed run. */
public final class DungeonRisk {
    private DungeonRisk() { }

    public static int target(String tier) {
        return switch (tier) {
            case "easy" -> 10;
            case "medium" -> 20;
            case "hard" -> 45;
            case "hell" -> 65;
            default -> throw new IllegalArgumentException("Unknown dungeon difficulty: " + tier);
        };
    }
}
