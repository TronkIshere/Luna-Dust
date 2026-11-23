package lunadust.content;

import java.nio.file.Path;

public final class ContentCatalogTest {
    public static void main(String[] args) throws Exception {
        var baseline = ContentCatalog.load(Path.of(args[0]));
        var extended = ContentCatalog.load(Path.of(args[1]));
        require(baseline.hash.equals(args[4]), "Baseline content hash");
        require(extended.hash.equals(args[5]), "Extension content hash");
        require(baseline.entryRoom.equals("gate") && !baseline.enemies.containsKey("data_foe"), "Baseline IDs");
        require(extended.rooms.get("crypt").enemyIds().contains("data_foe"), "Room uses new data-only enemy");
        require(extended.enemies.get("data_foe").skillIds().contains("data_strike"), "Enemy uses new skill");
        require(extended.skills.get("data_strike").damagePercent() == 85, "Authoritative skill value");
        reject(args[2], "Missing content ID");
        reject(args[3], "Orphan enemy IDs");
        try {
            ContentJson.read("{\"duplicate\":null,\"duplicate\":1}");
            throw new AssertionError("Accepted duplicate JSON key");
        } catch (IllegalArgumentException expected) {
            require(expected.getMessage().contains("Duplicate field"), "Wrong duplicate-key diagnostic");
        }
        System.out.println("PASS Java content hash " + baseline.hash);
        System.out.println("PASS Java data-only extension " + extended.hash);
        System.out.println("PASS missing, orphan and duplicate IDs reject in Java");
    }

    private static void reject(String file, String reason) throws Exception {
        try {
            ContentCatalog.load(Path.of(file));
            throw new AssertionError("Unexpectedly loaded bad content " + file);
        } catch (IllegalArgumentException expected) {
            require(expected.getMessage().contains(reason), "Wrong failure: " + expected.getMessage());
        }
    }

    private static void require(boolean checked, String failure) {
        if (!checked) {
            throw new AssertionError(failure);
        }
    }
}
