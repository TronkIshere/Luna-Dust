package lunadust.runtime;

import java.util.List;
import java.util.Map;
import lunadust.rules.ExpeditionConsequences.GearKind;
import lunadust.rules.RankedBattle;

/** Durable condition of a particular gear instance. Recipe inputs remain in the forge catalogue. */
public record ForgeWear(String recipe, int maximum, int durability, int patchLimit, int patches,
                        int overhauls, String kit) {
    private static final Map<String, String> STARTERS = Map.of(
            "canto1:knight_longsword", "V01", "knight_sword", "V01",
            "canto1:rogue_paired_knives", "V02", "rogue_daggers", "V02",
            "canto1:barber_bone_saw", "V03", "barber_saw", "V03",
            "canto1:dustreader_dust_lens", "V04", "dust_censer", "V04",
            "canto1:priestess_holy_rod", "V05", "measured_edge", "V05");

    public ForgeWear {
        if (maximum <= 0 || durability < 0 || durability > maximum || patchLimit <= 0
                || patches < 0 || patches > patchLimit || overhauls < -1
                || !recipe.matches("[VT][0-9]{2}") || !kit.matches("S0[1-5]")) {
            throw new IllegalArgumentException("Invalid forged gear condition");
        }
    }

    public static ForgeWear starter(String template) {
        String code = STARTERS.get(template);
        return code == null ? null : new ForgeWear(code, 30, 30, 3, 3, -1,
                code.equals("V04") || code.equals("V05") ? "S02" : "S01");
    }

    public boolean broken() { return durability == 0 && overhauls == 0; }

    public ForgeWear lose(int amount) {
        return new ForgeWear(recipe, maximum, Math.max(0, durability - amount), patchLimit, patches, overhauls, kit);
    }

    public ForgeWear recovered() { return lose(durability / 4); }

    public ForgeWear patch(GearKind kind) {
        if (broken() || durability == maximum || patches == 0) throw new IllegalStateException("forge_cannot_patch");
        int gain = kind == GearKind.TRINKET ? 4 : 15;
        return new ForgeWear(recipe, maximum, Math.min(maximum, durability + gain), patchLimit, patches - 1, overhauls, kit);
    }

    public ForgeWear overhaul() {
        if (broken() || overhauls == 0 || durability == maximum && patches == patchLimit)
            throw new IllegalStateException("forge_cannot_overhaul");
        return new ForgeWear(recipe, maximum, maximum, patchLimit, patchLimit, overhauls < 0 ? -1 : overhauls - 1, kit);
    }

    public Map<String, Object> snapshot() {
        return Map.of("recipe", recipe, "maximum", maximum, "durability", durability, "patch_limit", patchLimit,
                "patches", patches, "overhauls", overhauls, "kit", kit, "broken", broken());
    }

    public static ForgeWear read(Object value) {
        if (!(value instanceof Map<?, ?> map)) return null;
        return new ForgeWear((String) map.get("recipe"), number(map, "maximum"), number(map, "durability"),
                number(map, "patch_limit"), number(map, "patches"), number(map, "overhauls"), (String) map.get("kit"));
    }

    private static int number(Map<?, ?> map, String key) { return ((Number) map.get(key)).intValue(); }

    /** The starter skill kit stays with the class. Forged pieces modify its fight stats. */
    static RankedBattle.Unit tune(RankedBattle.Unit unit, List<ForgeWear> worn, int light) {
        var s = unit.stats();
        int speed = s.speed(), accuracy = s.weaponAccuracy(), crit = s.weaponCrit(), protection = s.protection();
        int dodge = s.dodge(), wisdom = s.wisdom(), intelligence = s.intelligence();
        boolean chipped = false;
        var resist = new java.util.EnumMap<RankedBattle.Status, Integer>(RankedBattle.Status.class);
        resist.putAll(s.resistance());
        var conditions = new java.util.ArrayList<>(unit.conditions());
        for (var wear : worn) {
            if (wear.durability == 0) {
                chipped |= wear.recipe.startsWith("V");
                continue;
            }
            int code = Integer.parseInt(wear.recipe.substring(1));
            var marker = wear.recipe.startsWith("V") ? RankedBattle.Status.FORGED_WEAPON
                    : List.of("T01", "T03", "T05", "T06").contains(wear.recipe) ? RankedBattle.Status.FORGED_ARMOR
                    : RankedBattle.Status.FORGED_TRINKET;
            conditions.add(new RankedBattle.Condition(marker, unit.id(), 1, code, 1));
            switch (wear.recipe) {
                case "V06" -> { speed--; crit -= 3; accuracy += 4; }
                case "V07" -> { accuracy += 6; crit -= 4; }
                case "V08" -> { resist.merge(RankedBattle.Status.BLEED, 8, Integer::sum); accuracy += 3; crit -= 3; }
                case "V09" -> { accuracy += 5; crit -= 2; }
                case "V10" -> { protection += 3; wisdom--; }
                case "V11" -> { accuracy += 4; dodge += 3; crit -= 3; }
                case "V12" -> { resist.merge(RankedBattle.Status.STUN, 8, Integer::sum); intelligence--; }
                case "V13" -> { crit += 6; accuracy -= 4; }
                case "V14" -> { speed++; wisdom--; }
                case "V15" -> { accuracy += 6; speed--; }
                case "V16" -> { dodge += 4; wisdom--; }
                case "V17" -> { protection += 4; crit -= 3; }
                case "V18" -> accuracy += light < 50 ? 8 : -4;
                case "V19" -> { accuracy += 4; speed++; crit -= 4; }
                case "V20" -> { wisdom++; speed--; }
                case "T01" -> { protection += 5; speed--; }
                case "T02" -> { protection += 2; dodge -= 3; }
                case "T03" -> { protection += 3; dodge += 2; }
                case "T04" -> { resist.merge(RankedBattle.Status.STUN, 8, Integer::sum); speed--; }
                case "T05" -> { dodge += 4; protection -= 2; }
                case "T06" -> { resist.merge(RankedBattle.Status.BLIGHT, 6, Integer::sum); protection -= 2; }
                case "T07" -> { accuracy += light < 50 ? 4 : 0; crit -= 2; }
                case "T08" -> { resist.merge(RankedBattle.Status.BLEED, 10, Integer::sum); wisdom--; }
                default -> { }
            }
        }
        if (chipped) conditions.add(new RankedBattle.Condition(RankedBattle.Status.DULL, unit.id(), 1, 30, 1));
        var stats = new RankedBattle.Stats(s.classHp(), s.level(), s.vitality(), s.strength(), s.dexterity(),
                Math.max(0, intelligence), Math.max(0, wisdom), s.luck(), Math.max(0,speed), accuracy, crit,
                dodge, protection, s.deathblowBonus(), resist);
        return new RankedBattle.Unit(unit.id(), unit.size(), stats, unit.weaponMin(), unit.weaponMax(), unit.skills(),
                unit.hp(), conditions);
    }
}
