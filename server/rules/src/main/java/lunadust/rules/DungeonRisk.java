package lunadust.rules;

/** Playtest targets for expeditions with permanent casualties, expressed per completed run. */
public final class DungeonRisk {
    private DungeonRisk() { }

    public static int target(String tier) {
        return switch (tier) {
            case "easy" -> 15;
            case "medium" -> 40;
            case "hard" -> 65;
            case "hell" -> 80;
            default -> throw new IllegalArgumentException("Unknown dungeon difficulty: " + tier);
        };
    }
}
