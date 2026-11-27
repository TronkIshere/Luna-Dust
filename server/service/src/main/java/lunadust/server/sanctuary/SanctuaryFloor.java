package lunadust.server.sanctuary;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import lunadust.content.ContentJson;

/** Authoritative walk surface shared with Godot's Guild Hall. Coordinates are world pixels. */
final class SanctuaryFloor {
    private static final int TILE = 32;
    private static final int[][] FEET = {{0, 0}, {-6, 0}, {6, 0}, {0, -4}, {0, 4}};
    static final String MAP = "z5_guild_hall";

    private final List<String> rows;
    private final List<int[]> obstacles;
    private final int x;
    private final int y;

    SanctuaryFloor(Path contentRoot) throws IOException {
        Path maps = contentRoot.resolve("content/cantos/canto_01/maps");
        var layout = (Map<?, ?>) ContentJson.read(Files.readString(maps.resolve(MAP + ".json")));
        rows = ((List<?>) layout.get("rows")).stream().map(String.class::cast).toList();
        obstacles = ((List<?>) layout.get("collision")).stream().map(SanctuaryFloor::coordinates).toList();
        int[] spawn = coordinates(layout.get("shared_spawn"));
        x = spawn[0];
        y = spawn[1];
        if (rows.size() * TILE != Sanctuary.HEIGHT || rows.stream().anyMatch(row -> row.length() * TILE != Sanctuary.WIDTH)
                || obstacles.stream().anyMatch(rect -> rect.length != 4 || rect[2] <= 0 || rect[3] <= 0)) {
            throw new IllegalArgumentException("Invalid Guild Hall bounds or colliders");
        }
        for (int slot = 0; slot < 7; slot++) {
            int[] at = spawn(slot);
            if (!canStand(at[0], at[1])) throw new IllegalArgumentException("Blocked Guild Hall spawn " + slot);
        }
    }

    int[] spawn(long account) {
        return new int[] {x + ((int) (account % 7) - 3) * 24, y};
    }

    boolean canStand(int x, int y) {
        for (int[] offset : FEET) {
            if (!canWalk(x + offset[0], y + offset[1])) return false;
        }
        return true;
    }

    private boolean canWalk(int x, int y) {
        if (x < 0 || x >= Sanctuary.WIDTH || y < 0 || y >= Sanctuary.HEIGHT
                || ".,;+".indexOf(rows.get(y / TILE).charAt(x / TILE)) < 0) return false;
        for (int[] rect : obstacles) {
            if (x >= rect[0] && x < rect[0] + rect[2] && y >= rect[1] && y < rect[1] + rect[3]) return false;
        }
        return true;
    }

    /** Sweep in one-pixel steps so a legal endpoint cannot skip a wall or a narrow prop. */
    int[] traverse(int x, int y, int[] target) {
        int dx = target[0] - x;
        int dy = target[1] - y;
        int steps = Math.max(Math.abs(dx), Math.abs(dy));
        int[] last = {x, y};
        for (int i = 1; i <= steps; i++) {
            int stepX = x + (int) Math.round((double) dx * i / steps);
            int stepY = y + (int) Math.round((double) dy * i / steps);
            if (!canStand(stepX, stepY)) break;
            last[0] = stepX;
            last[1] = stepY;
        }
        return last;
    }

    private static int[] coordinates(Object value) {
        return ((List<?>) value).stream().mapToInt(n -> ((Number) n).intValue()).toArray();
    }
}
