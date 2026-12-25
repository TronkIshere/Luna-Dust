package lunadust.runtime;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Fixed, reachable mining positions for both explorers. Coordinates are world pixels, never camera pixels. */
final class WellFloor {
    private record Tile(int x, int y) {
        int px() { return x * 32 + 16; }
        int py() { return y * 32 + 16; }
        static Tile at(List<?> pair, int offset) {
            return new Tile(((Number) pair.get(offset)).intValue(), ((Number) pair.get(offset + 1)).intValue());
        }
    }

    private final Set<Tile> reachable = new HashSet<>();
    private final Map<String, Tile> sites = new HashMap<>();

    WellFloor(Map<?, ?> plan, List<Map<String, Object>> veins) {
        var rows = (List<?>) plan.get("rows");
        var spawn = Tile.at((List<?>) plan.get("spawn"), 0);
        var reserved = new ArrayList<Tile>();
        var blocked = new HashSet<Tile>();
        reserved.add(spawn);
        if (plan.get("foe") instanceof List<?> foe) reserved.add(Tile.at(foe, 0));
        if (plan.get("doors") instanceof Map<?, ?> doors)
            for (var d : doors.values()) reserved.add(Tile.at((List<?>) d, 0));
        if (plan.get("props") instanceof List<?> props) {
            for (Object item : props) {
                var prop = (List<?>) item;
                var tile = Tile.at(prop, 1);
                if ("block".equals(prop.get(3))) blocked.add(tile);
                if (!"decal".equals(prop.get(3))) reserved.add(tile);
            }
        }
        var queue = new ArrayList<Tile>();
        reachable.add(spawn);
        queue.add(spawn);
        for (int i = 0; i < queue.size(); i++) {
            Tile p = queue.get(i);
            for (Tile n : List.of(new Tile(p.x + 1, p.y), new Tile(p.x - 1, p.y),
                    new Tile(p.x, p.y + 1), new Tile(p.x, p.y - 1))) {
                if (n.y < 0 || n.y >= rows.size() || blocked.contains(n)) continue;
                String row = (String) rows.get(n.y);
                if (n.x >= 0 && n.x < row.length() && ".+".indexOf(row.charAt(n.x)) >= 0 && reachable.add(n)) queue.add(n);
            }
        }
        for (var vein : veins) {
            String id = (String) vein.get("id");
            Tile best = null;
            double gap = -1;
            for (var tile : queue) {
                double nearest = Double.MAX_VALUE;
                for (var p : reserved) nearest = Math.min(nearest, Math.hypot(p.x - tile.x, p.y - tile.y));
                if (nearest > gap) {
                    gap = nearest;
                    best = tile;
                }
            }
            reserved.add(best);
            sites.put(id, best);
        }
    }

    List<Map<String, Object>> locate(List<Map<String, Object>> veins) {
        return veins.stream().map(v -> {
            Tile tile = sites.get(v.get("id"));
            return Map.<String, Object>of("id", v.get("id"), "strikes", v.get("strikes"), "x", tile.px(), "y", tile.py());
        }).toList();
    }

    private boolean stand(double x, double y) {
        for (int dx : new int[]{-6, 6}) for (int dy : new int[]{-4, 4})
            if (!reachable.contains(new Tile((int) Math.floor((x + dx) / 32), (int) Math.floor((y + dy) / 32)))) return false;
        return true;
    }

    boolean inReach(Map<?, ?> command) {
        var site = sites.get(command.get("deposit_id"));
        if (site == null || !(command.get("x") instanceof Number x) || !(command.get("y") instanceof Number y)) return false;
        double dx = x.doubleValue() - site.px(), dy = y.doubleValue() - site.py();
        if (!(Math.hypot(dx, dy) < 44)) return false;
        for (int i = 1; i <= 44; i++) if (!stand(site.px() + dx * i / 44, site.py() + dy * i / 44)) return false;
        return true;
    }
}
