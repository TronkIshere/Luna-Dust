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
                var deposits = catalogue.available((String) id, "hard", 417, true, 49);
                if (!deposits.isEmpty()) rooms++;
                placements += deposits.size();
                deposits.forEach(node -> {
                    kinds.add(node.mineral());
                    common.add(node.mineral());
                });
                check(deposits.equals(catalogue.available((String) id, "hell", 417, true, 49)), deposits);
            }
            check(common.containsAll(List.of(IRON, "canto1:mineral_copper_ore", "canto1:mineral_coal")), file);
        }
        check(kinds.size() == 21 && placements == 50 && rooms == 26, List.of(kinds.size(), placements, rooms));
        for (String tier : List.of("easy", "medium", "hard", "hell")) {
            check(catalogue.available("canto1:ossuary.x1", tier, 417, false, 49).isEmpty(), tier);
            check(catalogue.available("canto1:ossuary.x1", tier, 417, true, 49).size() == (tier.equals("hard") || tier.equals("hell") ? 1 : 0), tier);
        }

        var moon = "canto1:mineral_moondew_stone";
        for (String room : List.of("canto1:ossuary.p4", "canto1:moonwatch.p3", "canto1:riptide.p3", "canto1:warden_grotto.p4")) {
            var dark = catalogue.available(room, "easy", 417, false, 49);
            var vein = dark.stream().filter(node -> node.mineral().equals(moon)).findFirst().orElseThrow();
            check(vein.quantity() >= 1 && vein.quantity() <= 3, vein);
            check(catalogue.available(room, "easy", 417, false, 50).stream().noneMatch(node -> node.mineral().equals(moon)), room);
            check(catalogue.available(room, "easy", 417, false, 0).contains(vein), vein);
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

        var moonReceipt = Map.of("returned_pack", List.of(Map.of("id", moon, "kind", "mineral", "quantity", 2)));
        var openingStash = MineralDeposits.stash(List.of(moonReceipt));
        check(openingStash.equals(List.of(Map.of("id", moon, "quantity", 2L, "expires_in_runs", 3L))), openingStash);
        var mixed = MineralDeposits.stash(List.of(moonReceipt, Map.of(), moonReceipt));
        check(mixed.equals(List.of(Map.of("id", moon, "quantity", 2L, "expires_in_runs", 1L),
                Map.of("id", moon, "quantity", 2L, "expires_in_runs", 3L))), mixed);
        check(MineralDeposits.stash(List.of(moonReceipt, Map.of(), Map.of(), Map.of())).isEmpty(), "Expires exactly after three subsequent runs");

        System.out.println("MINERALS PASS 21 types, 50 anchors, light gate, evidence/tier gates, alternating and reserved shares, pack slots and stash stacks");
    }

    private static void check(boolean valid, Object detail) {
        if (!valid) throw new AssertionError(detail);
    }
}
