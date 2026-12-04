package lunadust.rules;

import lunadust.content.ContentJson;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;

import static lunadust.rules.RankedBattle.*;
import lunadust.content.ContentText;

/** Prototype recruit generation, a private service model, and immutable pre-Embark combat loadouts. */
public final class CharacterRules {
    public enum ClassId { KNIGHT, ROGUE, BARBER_SURGEON, DUSTREADER, PRIESTESS }
    private static final Set<ClassId> PROTOTYPE = Set.of(ClassId.KNIGHT, ClassId.ROGUE, ClassId.BARBER_SURGEON,
        ClassId.DUSTREADER);
    public enum Attribute { STR, VIT, DEX, INT, WIS, LCK }
    public enum Temperament { FIGHT, FLIGHT, FREEZE, FAWN }
    public enum Visibility { POSITIVE, NEGATIVE, HIDDEN }
    public enum Reveal { FIRST_BREAK, LAST_BREATH, DARK_ROOM }
    public enum Slot { WEAPON, ARMOR, TRINKET }
    public enum Milestone { RECRUITED, EXPEDITION_SURVIVED, BOSS_DEFEATED, LAST_BREATH, BREAK, DEATH_WITNESSED }

    public record Attributes(List<Integer> values) {
        public Attributes {
            values = List.copyOf(values);
            if (values.size() != Attribute.values().length) throw new IllegalArgumentException("Expected six attributes");
            values.forEach(value -> bounded(value, 1, 20, "attribute"));
        }
        public int get(Attribute key) { return values.get(key.ordinal()); }
        Attributes raise(Attribute key) {
            var updated = new ArrayList<>(values);
            updated.set(key.ordinal(), get(key) + 1);
            return new Attributes(updated);
        }
    }

    public record Modifiers(int accuracy, int crit, int protection, int dodge, int speed, int deathblow,
                            int stressPercent) {
        static final Modifiers ZERO = new Modifiers(0, 0, 0, 0, 0, 0, 0);
        Modifiers plus(Modifiers next) {
            return new Modifiers(accuracy + next.accuracy, crit + next.crit, protection + next.protection,
                dodge + next.dodge, speed + next.speed, deathblow + next.deathblow, stressPercent + next.stressPercent);
        }
    }

    public record ClassDefinition(ClassId id, String name, Attributes birthStats, List<Integer> temperamentWeights,
                                  int classHp, int speed, int dodge, String weapon, String armor, List<String> skills) {
        public ClassDefinition {
            temperamentWeights = List.copyOf(temperamentWeights);
            skills = List.copyOf(skills);
        }
    }

    public record Gear(String id, Slot slot, Set<ClassId> allowedClasses, int minDamage, int maxDamage,
                       Modifiers modifiers) {
        public Gear { allowedClasses = Set.copyOf(allowedClasses); }
    }

    private record Trait(String id, Visibility visibility, Modifiers modifiers, List<Integer> temperModifier, Reveal reveal) {}
    private record Background(String id, String history, List<Integer> temperModifier) {}
    public record TraitState(String id, boolean revealed) {}
    public record ChronicleEntry(Milestone event, int week, String subject) {
        public ChronicleEntry {
            Objects.requireNonNull(event);
            bounded(week, 0, Integer.MAX_VALUE, "chronicle week");
            identifier(subject);
        }
    }

    public record Recruit(String catalogRevision, String id, int birthSeed, ClassId role, Attributes attributes,
                          int level, int skillRankPoints, List<TraitState> traits, Temperament temperament,
                          boolean temperamentRevealed, String background, String history, List<ChronicleEntry> chronicle) {
        public Recruit {
            traits = List.copyOf(traits);
            chronicle = List.copyOf(chronicle);
        }
    }

    public record RecruitView(String id, ClassId role, Attributes attributes, int level, int skillRankPoints,
                              List<String> traits, Temperament revealedTemperament, String background, String history,
                              List<ChronicleEntry> chronicle) {}

    public record Loadout(List<String> skills, String weapon, String armor, List<String> trinkets) {
        public Loadout {
            skills = List.copyOf(skills);
            trinkets = List.copyOf(trinkets);
            if (skills.size() != 4 || new HashSet<>(skills).size() != 4) {
                throw new IllegalArgumentException("Equip exactly four distinct skills");
            }
            if (trinkets.size() > 2 || new HashSet<>(trinkets).size() != trinkets.size()) {
                throw new IllegalArgumentException("Equip at most two distinct trinkets");
            }
        }
    }

    public record Prepared(Unit unit, CharacterCombat.Perks perks, int stressPercent, Loadout loadout) {}

    /** A fixed prologue kit (D-38, D-41; Lore XIII-F, XVIII §6): the Awakened and the guests Julian and Alice. */
    public record Kit(String id, String name, int rank, List<Integer> fights, int fallFight, int fallRound, Unit unit) {
        public Kit { fights = List.copyOf(fights); }
    }

    private final String revision;
    private final Map<ClassId, ClassDefinition> classes;
    private final Map<String, Skill> skills;
    private final Map<String, CharacterCombat.SkillRules> skillRules;
    private final Map<String, Gear> gear;
    private final Map<String, Trait> traits;
    private final Map<String, Background> backgrounds;
    private final List<Kit> kits;

    CharacterRules(String document) { this(document, null); }

    /**
     * {@code canto} (format canto1-classes-v1, #105) replaces the prototype classes with the Canto I classes and adds
     * the prologue kits; gear, traits and backgrounds still come from {@code document}. Starter gear is named
     * {@code core:<id>}, and a class may always wear the starter gear it names.
     */
    CharacterRules(String document, String canto) {
        var root = object(ContentJson.read(document), "character content");
        fields(root, Set.of("format", "classes", "gear", "traits", "backgrounds"), Set.of());
        if (!"p3-characters-v1".equals(root.get("format"))) throw new IllegalArgumentException("Unknown character format");
        Map<?, ?> cantoRoot = canto == null ? null : object(ContentJson.read(canto), "canto class content");
        if (cantoRoot != null) {
            fields(cantoRoot, Set.of("format", "classes", "prologue"), Set.of());
            if (!"canto1-classes-v1".equals(cantoRoot.get("format"))) throw new IllegalArgumentException("Unknown canto class format");
        }
        revision = canto == null ? digest(document) : digest(document + "\n" + canto);
        var classSet = new EnumMap<ClassId, ClassDefinition>(ClassId.class);
        var battleSkills = new TreeMap<String, Skill>();
        var extras = new TreeMap<String, CharacterCombat.SkillRules>();
        for (var classData : array((cantoRoot == null ? root : cantoRoot).get("classes"), "classes")) {
            var value = object(classData, "class");
            fields(value, Set.of("id", "name", "attributes", "temperament_weights", "class_hp", "speed", "dodge",
                "starter_weapon", "starter_armor", "skills"), Set.of());
            ClassId id = token(ClassId.class, local(value.get("id")));
            var articles = new ArrayList<String>();
            for (var skill : array(value.get("skills"), "skills")) {
                Skill parsed = readSkill(object(skill, "skill"), extras);
                putUnique(battleSkills, parsed.id(), parsed);
                articles.add(parsed.id());
            }
            if (articles.size() < 6 || articles.size() > 7) {
                throw new IllegalArgumentException("Each prototype class needs six or seven skills");
            }
            var temper = vector(value.get("temperament_weights"), 4, 0, 100);
            if (temper.stream().mapToInt(Integer::intValue).sum() == 0) {
                throw new IllegalArgumentException("Class temperament weights are all zero");
            }
            var data = new ClassDefinition(id, string(value.get("name"), "class name"),
                new Attributes(vector(value.get("attributes"), 6, 3, 18)), temper,
                integer(value.get("class_hp"), 1, 1000), integer(value.get("speed"), 1, 100),
                integer(value.get("dodge"), 0, 100), local(value.get("starter_weapon")),
                local(value.get("starter_armor")), articles);
            putUnique(classSet, id, data);
        }
        if (!classSet.keySet().equals(cantoRoot == null ? PROTOTYPE : Set.of(ClassId.values()))) {
            throw new IllegalArgumentException(cantoRoot == null ? "The four prototype classes are required"
                : "The five Canto I classes are required");
        }
        kits = cantoRoot == null ? List.of() : readKits(object(cantoRoot.get("prologue"), "prologue"), battleSkills, extras);
        classes = Collections.unmodifiableMap(classSet);
        skills = Collections.unmodifiableMap(battleSkills);
        skillRules = Collections.unmodifiableMap(extras);

        var gearSet = new TreeMap<String, Gear>();
        for (var gearData : array(root.get("gear"), "gear")) {
            var value = object(gearData, "gear entry");
            fields(value, Set.of("id", "slot", "classes"), withModifiers(Set.of("damage")));
            Slot slot = token(Slot.class, value.get("slot"));
            if ((slot == Slot.WEAPON) != value.containsKey("damage")) {
                throw new IllegalArgumentException("Only weapon gear needs a damage range");
            }
            var allowed = array(value.get("classes"), "gear classes").stream()
                .map(item -> token(ClassId.class, item)).toList();
            if (new HashSet<>(allowed).size() != allowed.size()) throw new IllegalArgumentException("Duplicate gear class");
            var damage = slot == Slot.WEAPON ? vector(value.get("damage"), 2, 1, 1000) : List.of(0, 0);
            if (damage.getFirst() > damage.getLast()) throw new IllegalArgumentException("Weapon damage range reversed");
            String id = identifier(value.get("id"));
            putUnique(gearSet, id, new Gear(id, slot, Set.copyOf(allowed), damage.getFirst(), damage.getLast(), modifiers(value)));
        }
        gear = Collections.unmodifiableMap(gearSet);
        for (ClassDefinition value : classes.values()) {
            gear(value.weapon(), Slot.WEAPON, value.id());
            gear(value.armor(), Slot.ARMOR, value.id());
        }

        var traitSet = new TreeMap<String, Trait>();
        for (var traitData : array(root.get("traits"), "traits")) {
            var value = object(traitData, "trait");
            fields(value, Set.of("id", "visibility"), withModifiers(Set.of("temperament_weights", "reveal")));
            Visibility visibility = token(Visibility.class, value.get("visibility"));
            if ((visibility == Visibility.HIDDEN) != value.containsKey("reveal")) {
                throw new IllegalArgumentException("Only hidden traits must have a reveal trigger");
            }
            var reveal = visibility == Visibility.HIDDEN ? token(Reveal.class, value.get("reveal")) : null;
            String id = identifier(value.get("id"));
            putUnique(traitSet, id, new Trait(id, visibility, modifiers(value), temperModifier(value), reveal));
        }
        for (Visibility visibility : Visibility.values()) {
            if (traitSet.values().stream().noneMatch(trait -> trait.visibility() == visibility)) {
                throw new IllegalArgumentException("Missing trait type " + visibility);
            }
        }
        traits = Collections.unmodifiableMap(traitSet);

        var backgroundSet = new TreeMap<String, Background>();
        for (var backgroundData : array(root.get("backgrounds"), "backgrounds")) {
            var value = object(backgroundData, "background");
            fields(value, Set.of("id", "history"), Set.of("temperament_weights"));
            String id = identifier(value.get("id"));
            putUnique(backgroundSet, id, new Background(id, string(value.get("history"), "history text"), temperModifier(value)));
        }
        if (backgroundSet.isEmpty()) throw new IllegalArgumentException("At least one background is required");
        backgrounds = Collections.unmodifiableMap(backgroundSet);
    }

    public static CharacterRules load(Path path) throws IOException { return new CharacterRules(ContentText.read(path)); }

    /** The Canto I classes and prologue kits ({@code cantoClasses}) on the gear, traits and backgrounds of {@code path}. */
    public static CharacterRules load(Path path, Path cantoClasses) throws IOException {
        return new CharacterRules(ContentText.read(path), ContentText.read(cantoClasses));
    }

    public String revision() { return revision; }
    public Set<ClassId> classIds() { return classes.keySet(); }
    public ClassDefinition definition(ClassId id) { return classes.get(id); }
    public List<Kit> kits() { return kits; }

    /** Number of prologue fights; zero without canto classes. */
    public int prologueFights() {
        return kits.stream().flatMap(kit -> kit.fights().stream()).mapToInt(Integer::intValue).max().orElse(0);
    }

    /** The prologue party of one fight in rank order, each at full HP: guests join and leave by their kit's fights. */
    public List<Unit> prologueParty(int fight) {
        bounded(fight, 1, prologueFights(), "prologue fight");
        return kits.stream().filter(kit -> kit.fights().contains(fight))
            .sorted(java.util.Comparator.comparingInt(Kit::rank)).map(Kit::unit).toList();
    }

    /** The battle under prologue rules for one fight: nobody dies, and the kits' scripted falls (Lore XVIII §6). */
    public RankedBattle prologueBattle(RankedBattle battle, int fight) {
        bounded(fight, 1, prologueFights(), "prologue fight");
        var falls = new TreeMap<String, Integer>();
        for (Kit kit : kits) if (kit.fallFight() == fight) falls.put(kit.id(), kit.fallRound());
        return battle.prologue(falls);
    }
    public List<Skill> combatSkills() { return List.copyOf(skills.values()); }

    public Recruit recruit(ClassId role, String id, int seed) {
        identifier(id);
        ClassDefinition definition = classes.get(Objects.requireNonNull(role));
        if (definition == null) throw new IllegalArgumentException("Class not in this catalog: " + role);
        var random = new CommandRandom(seed, 1);
        Attributes attributes = birthAttributes(definition.birthStats(), random);
        var selected = new ArrayList<Trait>();
        selected.add(selectTrait(Visibility.POSITIVE, random));
        selected.add(selectTrait(Visibility.NEGATIVE, random));
        if (random.below(100) < 40) selected.add(selectTrait(Visibility.HIDDEN, random));
        var background = choose(List.copyOf(backgrounds.values()), random);
        var temper = temperament(definition, selected, background, random);
        var visible = selected.stream().map(trait -> new TraitState(trait.id(), trait.visibility() != Visibility.HIDDEN)).toList();
        return new Recruit(revision, id, seed, role, attributes, 1, 0, visible, temper, false, background.id(),
            background.history(), List.of(new ChronicleEntry(Milestone.RECRUITED, 0, background.id())));
    }

    public Recruit reveal(Recruit recruit, Reveal trigger) {
        requireOwn(recruit);
        Objects.requireNonNull(trigger);
        var revealed = recruit.traits().stream().map(state -> {
            Trait trait = traits.get(state.id());
            return trait.reveal() == trigger && !state.revealed() ? new TraitState(state.id(), true) : state;
        }).toList();
        return changed(recruit, recruit.attributes(), recruit.level(), recruit.skillRankPoints(), revealed,
            recruit.temperamentRevealed() || trigger == Reveal.FIRST_BREAK, recruit.chronicle());
    }

    /** Canto I level cap (owner direction on #235; GDD §7.3). */
    public static final int MAX_LEVEL = 10;

    public Recruit levelUp(Recruit recruit, Attribute raise) {
        requireOwn(recruit);
        int next = recruit.level() + 1;
        if (next > MAX_LEVEL) throw new IllegalArgumentException("Level cap is ten");
        boolean gainsAttribute = next % 2 == 1;
        if (gainsAttribute != (raise != null)) {
            throw new IllegalArgumentException("Choose an attribute only at levels 3, 5, 7, and 9");
        }
        var attributes = gainsAttribute ? recruit.attributes().raise(raise) : recruit.attributes();
        int points = recruit.skillRankPoints() + (next % 2 == 0 ? 1 : 0);
        return changed(recruit, attributes, next, points, recruit.traits(), recruit.temperamentRevealed(), recruit.chronicle());
    }

    public Recruit record(Recruit recruit, ChronicleEntry entry) {
        requireOwn(recruit);
        var chronicle = new ArrayList<>(recruit.chronicle());
        chronicle.add(entry);
        return changed(recruit, recruit.attributes(), recruit.level(), recruit.skillRankPoints(), recruit.traits(),
            recruit.temperamentRevealed(), chronicle);
    }

    public RecruitView visible(Recruit recruit) {
        requireOwn(recruit);
        var visible = recruit.traits().stream().filter(TraitState::revealed).map(TraitState::id).toList();
        return new RecruitView(recruit.id(), recruit.role(), recruit.attributes(), recruit.level(), recruit.skillRankPoints(),
            visible, recruit.temperamentRevealed() ? recruit.temperament() : null, recruit.background(), recruit.history(),
            recruit.chronicle());
    }

    public String barkKey(Recruit recruit, int tier) {
        requireOwn(recruit);
        bounded(tier, 0, 4, "stress bark tier");
        return recruit.background() + "/" + recruit.temperament().name().toLowerCase(Locale.ROOT) + "/" + tier;
    }

    public Loadout starterLoadout(ClassId role) {
        var value = definition(role);
        return new Loadout(value.skills().subList(0, 4), value.weapon(), value.armor(), List.of());
    }

    public Slot equipmentSlot(String template) {
        Gear item = gear.get(template);
        return item == null ? null : item.slot();
    }

    public Prepared prepare(Recruit recruit, Loadout loadout, String wardId) {
        return prepare(recruit, loadout, wardId, false);
    }

    /** A traded weapon or armour leaves an empty slot. Its equipment modifiers do not follow the old owner. */
    public Prepared prepareWithEmptySlots(Recruit recruit, Loadout loadout, String wardId) {
        return prepare(recruit, loadout, wardId, true);
    }

    private Prepared prepare(Recruit recruit, Loadout loadout, String wardId, boolean emptySlots) {
        requireOwn(recruit);
        var definition = definition(recruit.role());
        if (!definition.skills().containsAll(loadout.skills())) throw new IllegalArgumentException("Skill belongs to another class");
        if (!wardId.isEmpty() && (recruit.role() != ClassId.KNIGHT || recruit.id().equals(wardId))) {
            throw new IllegalArgumentException("Only a Knight can bind another recruit as a ward");
        }
        Gear weapon = emptySlots && loadout.weapon() == null ? null : gear(loadout.weapon(), Slot.WEAPON, recruit.role());
        Gear armor = emptySlots && loadout.armor() == null ? null : gear(loadout.armor(), Slot.ARMOR, recruit.role());
        Modifiers mods = (weapon == null ? Modifiers.ZERO : weapon.modifiers()).plus(armor == null ? Modifiers.ZERO : armor.modifiers());
        for (String trinket : loadout.trinkets()) mods = mods.plus(gear(trinket, Slot.TRINKET, recruit.role()).modifiers());
        for (TraitState state : recruit.traits()) mods = mods.plus(traits.get(state.id()).modifiers());

        var a = recruit.attributes();
        int vit = a.get(Attribute.VIT), dex = a.get(Attribute.DEX), wisdom = a.get(Attribute.WIS);
        var resist = new EnumMap<Status, Integer>(Status.class);
        for (Status body : List.of(Status.BLEED, Status.BLIGHT, Status.STUN)) resist.put(body, 2 * (vit - 10));
        for (Status mental : List.of(Status.MARK, Status.WEAKEN, Status.BLIND)) resist.put(mental, 2 * (wisdom - 10));
        var stats = new Stats(definition.classHp(), recruit.level(), vit, a.get(Attribute.STR), dex,
            a.get(Attribute.INT), wisdom, a.get(Attribute.LCK),
            Math.max(0, definition.speed() + dex - 10 + mods.speed()), mods.accuracy(), mods.crit(),
            Math.max(0, definition.dodge() + dex - 10 + mods.dodge()), Math.clamp(mods.protection(), 0, 60),
            mods.deathblow(), resist);
        var unit = new Unit(recruit.id(), 1, stats, weapon == null ? 1 : weapon.minDamage(), weapon == null ? 1 : weapon.maxDamage(),
                loadout.skills(), stats.maxHp(), List.of());
        var perks = new CharacterCombat.Perks(recruit.role() == ClassId.ROGUE, recruit.role() == ClassId.BARBER_SURGEON,
            wardId);
        return new Prepared(unit, perks, stats.stressPercent(mods.stressPercent()), loadout);
    }

    public CharacterCombat combatFeatures(List<Prepared> party) {
        var perks = new TreeMap<String, CharacterCombat.Perks>();
        for (Prepared member : party) putUnique(perks, member.unit().id(), member.perks());
        return new CharacterCombat(perks, skillRules);
    }

    private Gear gear(String id, Slot slot, ClassId role) {
        Gear result = gear.get(id);
        var starter = classes.get(role);
        boolean allowed = result != null && (result.allowedClasses().isEmpty() || result.allowedClasses().contains(role)
            || id.equals(starter.weapon()) || id.equals(starter.armor()));
        if (result == null || result.slot() != slot || !allowed) {
            throw new IllegalArgumentException("Invalid " + slot + " for " + role + ": " + id);
        }
        return result;
    }

    private void requireOwn(Recruit recruit) {
        if (!revision.equals(recruit.catalogRevision())) throw new IllegalArgumentException("Recruit content revision mismatch");
    }

    private static Recruit changed(Recruit from, Attributes stats, int level, int points,
                                   List<TraitState> traits, boolean temperRevealed, List<ChronicleEntry> chronicle) {
        return new Recruit(from.catalogRevision(), from.id(), from.birthSeed(), from.role(), stats, level, points, traits,
            from.temperament(), temperRevealed, from.background(), from.history(), chronicle);
    }

    private Trait selectTrait(Visibility visibility, CommandRandom random) {
        return choose(traits.values().stream().filter(value -> value.visibility() == visibility).toList(), random);
    }

    private static <T> T choose(List<T> choices, CommandRandom random) { return choices.get(random.below(choices.size())); }

    private static Attributes birthAttributes(Attributes base, CommandRandom random) {
        while (true) {
            var rolled = new ArrayList<Integer>(6);
            int total = 0;
            for (int value : base.values()) {
                int offset = (random.below(6) + random.below(6) - 5) / 2;
                total += offset;
                rolled.add(value + offset);
            }
            if (total >= -3 && total <= 5) return new Attributes(rolled);
        }
    }

    private static Temperament temperament(ClassDefinition role, List<Trait> traits, Background background, CommandRandom random) {
        var weights = new int[Temperament.values().length];
        for (int i = 0; i < weights.length; i++) {
            int weight = role.temperamentWeights().get(i) + background.temperModifier().get(i);
            for (Trait trait : traits) weight += trait.temperModifier().get(i);
            weights[i] = Math.max(0, weight);
        }
        int total = java.util.Arrays.stream(weights).sum();
        if (total == 0) throw new IllegalArgumentException("Trait and background modifiers erased all temperament weights");
        int roll = random.below(total);
        for (int i = 0; i < weights.length; i++) {
            if (roll < weights[i]) return Temperament.values()[i];
            roll -= weights[i];
        }
        throw new IllegalStateException("Temperament roll exceeded weights");
    }

    private static List<Kit> readKits(Map<?, ?> prologue, Map<String, Skill> battleSkills,
                                      Map<String, CharacterCombat.SkillRules> extras) {
        fields(prologue, Set.of("kits"), Set.of());
        var result = new ArrayList<Kit>();
        var ids = new HashSet<String>();
        for (var raw : array(prologue.get("kits"), "prologue kits")) {
            var value = object(raw, "prologue kit");
            fields(value, Set.of("id", "name", "hp", "speed", "dodge", "protection", "rank", "damage", "fights", "skills"),
                Set.of("scripted_fall"));
            String id = identifier(value.get("id"));
            if (!ids.add(id)) throw new IllegalArgumentException("Duplicate character data ID " + id);
            var skillIds = new ArrayList<String>();
            for (var skill : array(value.get("skills"), "kit skills")) {
                Skill parsed = readSkill(object(skill, "skill"), extras);
                putUnique(battleSkills, parsed.id(), parsed);
                skillIds.add(parsed.id());
            }
            if (skillIds.size() != 4) throw new IllegalArgumentException("A prologue kit has four skills: " + id);
            var fights = array(value.get("fights"), "kit fights").stream().map(item -> integer(item, 1, 10)).toList();
            if (fights.isEmpty() || !fights.equals(fights.stream().sorted().distinct().toList())) {
                throw new IllegalArgumentException("Kit fights must be ascending and distinct: " + id);
            }
            int fallFight = 0;
            int fallRound = 0;
            if (value.containsKey("scripted_fall")) {
                var fall = object(value.get("scripted_fall"), "scripted fall");
                fields(fall, Set.of("fight", "round"), Set.of());
                fallFight = integer(fall.get("fight"), 1, 10);
                fallRound = integer(fall.get("round"), 1, 100);
                if (!fights.contains(fallFight)) throw new IllegalArgumentException("Scripted fall outside the kit's fights: " + id);
            }
            int hp = integer(value.get("hp"), 11, 1000);
            var damage = vector(value.get("damage"), 2, 1, 1000);
            if (damage.getFirst() > damage.getLast()) throw new IllegalArgumentException("Kit damage range reversed");
            // Neutral attributes (10) at level 1: max HP is class HP + 10, so the kit's HP is exact.
            var stats = new Stats(hp - 10, 1, 10, 10, 10, 10, 10, 10, integer(value.get("speed"), 1, 100), 0, 0,
                integer(value.get("dodge"), 0, 100), integer(value.get("protection"), 0, 60), 0, Map.of());
            var unit = new Unit(id, 1, stats, damage.getFirst(), damage.getLast(), skillIds, stats.maxHp(), List.of());
            result.add(new Kit(id, string(value.get("name"), "kit name"), integer(value.get("rank"), 1, 4), fights,
                fallFight, fallRound, unit));
        }
        int last = result.stream().flatMap(kit -> kit.fights().stream()).mapToInt(Integer::intValue).max().orElse(0);
        for (int fight = 1; fight <= last; fight++) {
            int at = fight;
            var party = result.stream().filter(kit -> kit.fights().contains(at)).toList();
            if (party.isEmpty() || party.size() > 4 || party.stream().map(Kit::rank).distinct().count() != party.size()) {
                throw new IllegalArgumentException("Prologue fight " + fight + " needs one to four kits on distinct ranks");
            }
        }
        return List.copyOf(result);
    }

    /** A namespaced class or core gear reference (canto1:knight, core:knight_sword) as its prototype ID. */
    private static String local(Object raw) {
        String value = identifier(raw);
        for (String prefix : List.of("canto1:", "core:")) if (value.startsWith(prefix)) return value.substring(prefix.length());
        return value;
    }

    /** One combat skill row in the characters.json format; Canto I enemy skills reuse it (#288). */
    public static Skill readSkill(Map<?, ?> data, Map<String, CharacterCombat.SkillRules> extras) {
        fields(data, Set.of("id", "kind", "target", "actor_ranks", "target_ranks", "accuracy", "crit", "percent", "roll"),
            Set.of("marked_bonus", "effects", "displacement", "clears", "requirement", "heal_percent", "hooks"));
        String id = identifier(data.get("id"));
        var statuses = new ArrayList<RankedBattle.Effect>();
        for (var entry : optionalArray(data, "effects")) {
            var item = object(entry, "skill effect");
            fields(item, Set.of("status_id", "chance", "duration", "power"), Set.of());
            statuses.add(new RankedBattle.Effect(token(Status.class, item.get("status_id")),
                integer(item.get("chance"), 0, 100), integer(item.get("duration"), 1, 20), integer(item.get("power"), 0, 100)));
        }
        var hooks = new ArrayList<CharacterCombat.Effect>();
        for (var entry : optionalArray(data, "hooks")) {
            var item = object(entry, "character hook");
            fields(item, Set.of("kind", "amount"), Set.of());
            hooks.add(new CharacterCombat.Effect(token(CharacterCombat.Hook.class, item.get("kind")),
                integer(item.get("amount"), -100, 100)));
        }
        var requirement = data.containsKey("requirement") ? token(CharacterCombat.Requirement.class, data.get("requirement"))
            : CharacterCombat.Requirement.ANY;
        var clears = optionalArray(data, "clears").stream().map(item -> token(Status.class, item)).toList();
        var bonus = new CharacterCombat.SkillRules(requirement, clears, optionalInt(data, "heal_percent", 0, 100), hooks);
        if (!bonus.equals(CharacterCombat.NO_RULES)) putUnique(extras, id, bonus);

        var roll = vector(data.get("roll"), 2, 0, 1000);
        Kind kind = token(Kind.class, data.get("kind"));
        if (kind != Kind.HEAL && bonus.healPercent() > 0) throw new IllegalArgumentException("Only healing can restore a percentage");
        var displacement = data.containsKey("displacement") ? token(Displacement.class, data.get("displacement")) : Displacement.NONE;
        return new Skill(id, kind, token(Target.class, data.get("target")), ranks(data.get("actor_ranks")),
            ranks(data.get("target_ranks")), integer(data.get("accuracy"), -1000, 1000), integer(data.get("crit"), -1000, 1000),
            integer(data.get("percent"), 0, 1000), roll.getFirst(), roll.getLast(), optionalInt(data, "marked_bonus", 0, 1000),
            statuses, displacement);
    }

    static Modifiers modifiers(Map<?, ?> value) {
        return new Modifiers(optionalInt(value, "accuracy", -100, 100), optionalInt(value, "crit", -100, 100),
            optionalInt(value, "protection", -100, 100), optionalInt(value, "dodge", -100, 100),
            optionalInt(value, "speed", -100, 100), optionalInt(value, "deathblow", -100, 100),
            optionalInt(value, "stress_percent", -100, 100));
    }

    static Set<String> withModifiers(Set<String> more) {
        var combined = new HashSet<>(Set.of("accuracy", "crit", "protection", "dodge", "speed", "deathblow", "stress_percent"));
        combined.addAll(more);
        return combined;
    }

    private static List<Integer> temperModifier(Map<?, ?> value) {
        return value.containsKey("temperament_weights") ? vector(value.get("temperament_weights"), 4, -100, 100) : List.of(0, 0, 0, 0);
    }

    private static Set<Integer> ranks(Object value) {
        var list = array(value, "ranks").stream().map(item -> integer(item, 1, 4)).toList();
        var ranks = Set.copyOf(list);
        if (ranks.size() != list.size()) throw new IllegalArgumentException("Duplicate ranks");
        return ranks;
    }

    private static List<Integer> vector(Object value, int size, int low, int high) {
        var values = array(value, "integer vector");
        if (values.size() != size) throw new IllegalArgumentException("Wrong vector length, expected " + size);
        return values.stream().map(item -> integer(item, low, high)).toList();
    }

    private static <T extends Enum<T>> T token(Class<T> type, Object raw) {
        return Enum.valueOf(type, identifier(raw).toUpperCase(Locale.ROOT));
    }

    private static List<?> optionalArray(Map<?, ?> object, String key) {
        return object.containsKey(key) ? array(object.get(key), key) : List.of();
    }

    private static int optionalInt(Map<?, ?> object, String key, int low, int high) {
        return object.containsKey(key) ? integer(object.get(key), low, high) : 0;
    }

    private static int integer(Object raw, int low, int high) {
        if (!(raw instanceof Long value) || value < low || value > high) {
            throw new IllegalArgumentException("Expected an integer between " + low + " and " + high);
        }
        return value.intValue();
    }

    private static void bounded(int value, int low, int high, String name) {
        if (value < low || value > high) throw new IllegalArgumentException(name + " outside " + low + ".." + high);
    }

    private static void fields(Map<?, ?> data, Set<String> required, Set<String> optional) {
        if (!data.keySet().containsAll(required) || data.keySet().stream().anyMatch(key -> !required.contains(key) && !optional.contains(key))) {
            throw new IllegalArgumentException("Missing or unexpected character data fields in " + data.keySet());
        }
    }

    private static Map<?, ?> object(Object raw, String field) {
        if (raw instanceof Map<?, ?> map) return map;
        throw new IllegalArgumentException("Expected object for " + field);
    }

    private static List<?> array(Object raw, String field) {
        if (raw instanceof List<?> list) return list;
        throw new IllegalArgumentException("Expected array for " + field);
    }

    private static String string(Object raw, String field) {
        if (raw instanceof String text && !text.isBlank()) return text;
        throw new IllegalArgumentException("Expected text for " + field);
    }

    private static String identifier(Object raw) {
        String value = string(raw, "identifier");
        if (!value.matches("[A-Za-z0-9][A-Za-z0-9_.:/-]{0,127}")) throw new IllegalArgumentException("Invalid character identifier");
        return value;
    }

    private static <K, V> void putUnique(Map<K, V> map, K key, V value) {
        if (map.putIfAbsent(key, value) != null) throw new IllegalArgumentException("Duplicate character data ID " + key);
    }
}
