package lunadust.runtime;

import lunadust.content.ContentJson;
import lunadust.rules.Exploration;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

public final class MineralDepositsTest {
    private static final String IRON = "canto1:mineral_iron_ore";

    public static void main(String[] args) throws Exception {
        Path root = Path.of(args[0]);
        var catalogue = MineralDeposits.load(root.resolve("content/cantos/canto_01/minerals.json"));
        int placements = 0, rooms = 0;
        var kinds = new HashSet<String>();
        for (String file : List.of("ossuary_well", "moonwatch_temple", "riptide_caverns", "tidewarden_grotto")) {
            var map = (Map<?, ?>) ContentJson.read(Files.readString(root.resolve("game/assets/maps/" + file + ".json")));
            var common = new HashSet<String>();
            for (Object id : map.keySet()) {
                var deposits = catalogue.available((String) id, "hard", 417, true);
                if (!deposits.isEmpty()) rooms++;
                placements += deposits.size();
                deposits.forEach(node -> {
                    kinds.add(node.mineral());
                    common.add(node.mineral());
                });
                check(deposits.equals(catalogue.available((String) id, "hell", 417, true)), deposits);
            }
            check(common.containsAll(List.of(IRON, "canto1:mineral_copper_ore", "canto1:mineral_coal")), file);
        }
        check(kinds.size() == 20 && placements == 46 && rooms == 26, List.of(kinds.size(), placements, rooms));
        for (String tier : List.of("easy", "medium", "hard", "hell")) {
            check(catalogue.available("canto1:ossuary.x1", tier, 417, false).isEmpty(), tier);
            check(catalogue.available("canto1:ossuary.x1", tier, 417, true).size() == (tier.equals("hard") || tier.equals("hell") ? 1 : 0), tier);
        }

        var deposit = new MineralDeposits.Deposit("vein", IRON, 5);
        check(MineralDeposits.collect(deposit, null, 1, Map.of(1L, 0, 2L, 0), 1L) == null, "Both packs full");
        var first = MineralDeposits.collect(deposit, null, 2, Map.of(1L, 1, 2L, 10), 1L);
        check(first.collected().equals(Map.of(1L, 1, 2L, 2)) && first.claim().remaining().equals(Map.of(1L, 2))
                && first.nextOddRecipient() == 2, first);
        check(MineralDeposits.collect(deposit, first.claim(), 2, Map.of(2L, 10), null) == null, "No pickup of someone else's remainder");
        var topUp = MineralDeposits.collect(deposit, first.claim(), 1, Map.of(1L, 10), first.nextOddRecipient());
        check(topUp.collected().equals(Map.of(1L, 2)) && topUp.claim().remaining().isEmpty()
                && topUp.nextOddRecipient() == null, topUp);
        var second = MineralDeposits.collect(deposit, null, 1, Map.of(1L, 10, 2L, 10), first.nextOddRecipient());
        check(second.collected().equals(Map.of(1L, 2, 2L, 3)) && second.nextOddRecipient() == 1, second);
        var solo = MineralDeposits.collect(deposit, null, 2, Map.of(2L, 10), 1L);
        check(solo.collected().equals(Map.of(2L, 5)) && solo.nextOddRecipient() == null, solo);

        var bag = new ArrayList<Exploration.PackItem>();
        for (int i = 0; i < 15; i++) bag.add(new Exploration.PackItem("ration", Exploration.ItemKind.SUPPLY));
        bag.add(new Exploration.PackItem(IRON, Exploration.ItemKind.MINERAL, 9));
        check(Exploration.mineralCapacity(bag, IRON) == 1 && Exploration.mineralCapacity(bag, "tin") == 0, bag);
        var stash = MineralDeposits.stash(java.util.Collections.nCopies(11,
                Map.of("returned_pack", List.of(Map.of("id", IRON, "kind", "mineral", "quantity", 10)))));
        check(stash.equals(List.of(Map.of("id", IRON, "quantity", 99L), Map.of("id", IRON, "quantity", 11L))), stash);

        System.out.println("MINERALS PASS 20 types, 46 anchors, evidence/tier gates, alternating and reserved shares, pack slots and stash stacks");
    }

    private static void check(boolean valid, Object detail) {
        if (!valid) throw new AssertionError(detail);
    }
}
