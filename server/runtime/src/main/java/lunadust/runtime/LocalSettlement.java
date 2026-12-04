package lunadust.runtime;

import lunadust.content.ContentJson;
import lunadust.rules.StressMind;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import lunadust.content.ContentText;

/**
 * Durable local receipts and the Sanctuary company. An expedition ID is settled at most once, including after a
 * restart, and its roster consequences are written in the same atomic save as its receipt.
 */
final class LocalSettlement {
    static final String PRIESTESS = "priestess";
    static final List<String> CLASSES = List.of("knight", "rogue", "barber_surgeon", "dustreader");
    static final int REST_COST = 10;
    static final int REST_RELIEF = 50;
    static final int WEEK_RELIEF = 10;
    static final int ROSTER_LIMIT = 8;
    static final int RECRUITS_PER_WEEK = 4;
    static final int MAX_LEVEL = lunadust.rules.CharacterRules.MAX_LEVEL;
    private static final int[] FOUNDER_SEEDS = {1_103_515_245, 12_345, 2_147_483_029, 65_521};

    /** A persistent company member. Stress state, level and experience carry between expeditions. */
    record Character(String id, String role, int seed, StressMind.State mind, long restingUntil, int level, long xp) {
        Character(String id, String role, int seed, StressMind.State mind, long restingUntil) {
            this(id, role, seed, mind, restingUntil, 1, 0);
        }

        Character with(StressMind.State next, long resting) { return new Character(id, role, seed, next, resting, level, xp); }

        /** Adds tier experience: reaching level L + 1 costs 2 x L, up to the level cap (#235). */
        Character gain(int earned) {
            int nextLevel = level;
            long banked = xp + earned;
            while (nextLevel < MAX_LEVEL && banked >= toNext(nextLevel)) banked -= toNext(nextLevel++);
            return new Character(id, role, seed, mind, restingUntil, nextLevel, nextLevel == MAX_LEVEL ? 0 : banked);
        }

        static long toNext(int level) { return level >= MAX_LEVEL ? 0 : 2L * level; }

        Map<String, Object> stored() {
            var row = new TreeMap<String, Object>(Map.of("id", id, "role", role, "seed", (long) seed,
                    "stress", (long) mind.stress(), "collapsed", mind.collapsed(), "resting_until", restingUntil,
                    "level", (long) level, "xp", xp));
            if (mind.affliction() != null) row.put("affliction", token(mind.affliction()));
            if (mind.clarity() != null) row.put("clarity", token(mind.clarity()));
            if (mind.breakSource() != null) row.put("break_source", token(mind.breakSource()));
            return row;
        }

        static Character parse(Object value) {
            if (!(value instanceof Map<?, ?> row) || !(row.get("id") instanceof String id) || !(CLASSES.contains(row.get("role")) || PRIESTESS.equals(row.get("role")))
                    || !(row.get("seed") instanceof Long seed) || seed.intValue() != seed
                    || !(row.get("stress") instanceof Long stress) || !(row.get("collapsed") instanceof Boolean collapsed)
                    || !(row.get("resting_until") instanceof Long resting) || resting < 0) {
                throw new IllegalArgumentException("Invalid Sanctuary character");
            }
            // Rows saved before #235 have no level or experience. They open at level 1.
            long level = row.get("level") instanceof Long stored ? stored : row.containsKey("level") ? -1 : 1;
            long xp = row.get("xp") instanceof Long stored ? stored : row.containsKey("xp") ? -1 : 0;
            if (level < 1 || level > MAX_LEVEL || xp < 0 || xp >= Math.max(1, toNext((int) level))) {
                throw new IllegalArgumentException("Invalid Sanctuary character level");
            }
            var mind = new StressMind.State(Math.toIntExact(stress),
                    row.get("affliction") == null ? null : StressMind.Affliction.valueOf(upper(row.get("affliction"))),
                    row.get("clarity") == null ? null : StressMind.Clarity.valueOf(upper(row.get("clarity"))),
                    row.get("break_source") == null ? null : StressMind.Source.valueOf(upper(row.get("break_source"))),
                    collapsed);
            return new Character(id, (String) row.get("role"), seed.intValue(), mind, resting, (int) level, xp);
        }
    }

    /** Thrown for an accepted request shape that the current company state rejects. */
    static final class Refused extends Exception {
        final String reason;

        Refused(String reason) {
            super(reason);
            this.reason = reason;
        }
    }

    private record Company(long next, long spent, long revision, List<Character> roster, List<String> recruited) {
        static Company founded() {
            var roster = new ArrayList<Character>();
            for (int index = 0; index < CLASSES.size(); index++) {
                roster.add(new Character(CLASSES.get(index) + "_" + (index + 1), CLASSES.get(index), FOUNDER_SEEDS[index],
                        StressMind.initial(0), 0));
            }
            return new Company(CLASSES.size() + 1, 0, 0, List.copyOf(roster), List.of());
        }

        Map<String, Object> stored() {
            return Map.of("next", next, "spent", spent, "revision", revision,
                    "roster", roster.stream().map(Character::stored).toList(), "recruited", recruited);
        }
    }

    private static final class Document {
        final Map<String, Map<String, Object>> receipts = new LinkedHashMap<>();
        final Map<String, Set<String>> deferredFallen = new LinkedHashMap<>();
        Company company = Company.founded();
        TradeInventory tradedInventory;
        long tradeDust;
    }

    private final Path file;
    private final Document memory = new Document();

    LocalSettlement(Path file) { this.file = file; }

    /** An in-memory company holding exactly the given members, used to replay one expedition trace. */
    static LocalSettlement replaying(List<?> embarked) {
        var settlement = new LocalSettlement(null);
        var roster = embarked.stream().map(Character::parse).toList();
        settlement.memory.company = new Company(Long.MAX_VALUE / 2, 0, 0, roster, List.of());
        return settlement;
    }

    synchronized Map<String, Object> sanctuary(Set<String> away) throws IOException {
        return sanctuary(away, false);
    }

    synchronized Map<String, Object> sanctuary(Set<String> away, boolean priestessEnabled) throws IOException {
        return query(document -> projection(document, away, priestessEnabled));
    }

    synchronized long revision() throws IOException {
        return query(document -> document.company.revision);
    }

    synchronized TradeInventory tradedInventory() {
        return memory.tradedInventory;
    }

    record TradeBasis(List<Character> roster, List<Map<String, Object>> receipts, long dust, TradeInventory inventory) {}

    synchronized TradeBasis tradeBasis() {
        return new TradeBasis(memory.company.roster, List.copyOf(memory.receipts.values()), dust(memory), memory.tradedInventory);
    }

    synchronized void restoreTrade(TradeInventory inventory, long dustDelta) {
        if (file != null) throw new IllegalStateException("Trade effects belong to hosted company replay");
        long nextDust = Math.addExact(dust(memory), dustDelta);
        if (nextDust < 0) throw new IllegalArgumentException("Trade journal would overdraw the company");
        long tradeDust = Math.addExact(memory.tradeDust, dustDelta);
        var company = memory.company;
        long revision = Math.incrementExact(company.revision);
        memory.tradedInventory = inventory;
        memory.tradeDust = tradeDust;
        memory.company = new Company(company.next, company.spent, revision, company.roster, company.recruited);
    }

    synchronized boolean contains(String expedition) throws IOException {
        return query(document -> document.receipts.containsKey(expedition));
    }

    /** Validates an Embark party from the roster, in rank order. */
    synchronized List<Character> embark(List<?> ids, Set<String> away) throws IOException, Refused {
        return withDocument(document -> {
            var week = week(document);
            var chosen = new ArrayList<Character>();
            var unique = new HashSet<Object>(ids);
            if (ids.isEmpty() || ids.size() > 4 || unique.size() != ids.size()) throw new Refused("invalid_party");
            for (Object id : ids) {
                var member = document.company.roster.stream().filter(character -> character.id.equals(id)).findFirst()
                        .orElseThrow(() -> new Refused("member_unavailable"));
                if (member.restingUntil > week || away.contains(member.id)) throw new Refused("member_unavailable");
                chosen.add(member);
            }
            return List.copyOf(chosen);
        });
    }

    /** Applies one Sanctuary service. The caller has already checked the expected revision. */
    synchronized void act(String kind, String target, int seed, Set<String> away) throws IOException, Refused {
        act(kind, target, seed, away, false);
    }

    synchronized void act(String kind, String target, int seed, Set<String> away, boolean goldService) throws IOException, Refused {
        act(kind, target, seed, away, goldService, false);
    }

    synchronized void act(String kind, String target, int seed, Set<String> away, boolean goldService, boolean priestessEnabled)
            throws IOException, Refused {
        withDocument(document -> {
            var company = document.company;
            long week = week(document);
            var roster = new ArrayList<>(company.roster);
            var recruited = new ArrayList<>(company.recruited);
            long next = company.next;
            long spent = company.spent;
            if (kind.equals("recruit") || kind.equals("dismiss")) {
                var offer = offers(document, priestessEnabled).stream().filter(row -> row.get("id").equals(target)).findFirst()
                        .orElseThrow(() -> new Refused("recruit_unavailable"));
                if (kind.equals("recruit") && roster.size() >= ROSTER_LIMIT) throw new Refused("roster_full");
                String role = (String) offer.get("role");
                recruited.add(target);
                if (kind.equals("recruit")) {
                    roster.add(new Character(role + "_" + next, role, seed, StressMind.initial(0), 0));
                    next++;
                }
            } else {
                int index = indexOf(roster, target);
                if (index < 0) throw new Refused("member_unavailable");
                var member = roster.get(index);
                if (member.restingUntil > week || away.contains(member.id)) throw new Refused("member_unavailable");
                if (!goldService && dust(document) < REST_COST) throw new Refused("insufficient_dust");
                long ready = roster.stream().filter(other -> other.restingUntil <= week && !away.contains(other.id)).count();
                // Weeks pass only through expeditions, so the last ready character cannot be benched.
                if (ready <= 1) throw new Refused("no_ready_party");
                var mind = member.mind;
                roster.set(index, member.with(StressMind.initial(Math.max(0, mind.stress() - REST_RELIEF)), week + 1));
                if (!goldService) spent += REST_COST;
            }
            document.company = new Company(next, spent, company.revision + 1, List.copyOf(roster), List.copyOf(recruited));
            save(document);
            return null;
        });
    }

    synchronized void settle(String expedition, Map<String, Object> result) throws IOException {
        settle(expedition, result, null, 0);
    }

    synchronized void settle(String expedition, Map<String, Object> result, Map<String, StressMind.State> party)
            throws IOException {
        settle(expedition, result, party, 0);
    }

    /**
     * Stores a receipt. With a roster party, the dead leave the company, survivors keep their final mind and gain
     * the tier's experience, and benched members recover a little for the Week.
     */
    synchronized void settle(String expedition, Map<String, Object> result, Map<String, StressMind.State> party,
                             int experience) throws IOException {
        settle(expedition, result, party, experience, Set.of());
    }

    synchronized void settle(String expedition, Map<String, Object> result, Map<String, StressMind.State> party,
                             int experience, Set<String> deferred) throws IOException {
        if (!deferred.isEmpty() && file != null) throw new IllegalStateException("Deferred recovery requires the hosted journal");
        query(document -> {
            var existing = document.receipts.get(expedition);
            if (existing != null) {
                if (!ContentJson.write(existing).equals(ContentJson.write(result))
                        || !document.deferredFallen.getOrDefault(expedition, Set.of()).equals(deferred)) {
                    throw new IOException("Conflicting settlement receipt for expedition");
                }
                return null;
            }
            document.receipts.put(expedition, Map.copyOf(result));
            if (!deferred.isEmpty()) document.deferredFallen.put(expedition, Set.copyOf(deferred));
            if (party != null) {
                var survivors = new HashSet<Object>((List<?>) result.get("survivors"));
                var company = document.company;
                var roster = new ArrayList<Character>();
                for (var member : company.roster) {
                    if (!party.containsKey(member.id)) {
                        var mind = member.mind;
                        roster.add(member.with(new StressMind.State(
                                Math.max(0, mind.stress() - WEEK_RELIEF), mind.affliction(), mind.clarity(),
                                mind.breakSource(), false),
                                member.restingUntil));
                    } else if (survivors.contains(member.id)) {
                        roster.add(member.with(party.get(member.id), member.restingUntil).gain(experience));
                    }
                }
                document.company = new Company(company.next, company.spent, company.revision + 1, List.copyOf(roster),
                        company.recruited);
            }
            save(document);
            return null;
        });
    }

    private static int indexOf(List<Character> roster, String id) {
        for (int index = 0; index < roster.size(); index++) if (roster.get(index).id.equals(id)) return index;
        return -1;
    }

    private static long week(Document document) { return 1L + document.receipts.size(); }

    private static long dust(Document document) {
        long awarded = 0;
        for (var receipt : document.receipts.values()) awarded = Math.addExact(awarded, ((Number) receipt.get("dust_awarded")).longValue());
        return Math.addExact(awarded - document.company.spent, document.tradeDust);
    }

    /** Four free level 1 Wayfarers per Week (#235), each of a random prototype class fixed for that Week and slot. */
    private static List<Map<String, Object>> offers(Document document, boolean priestessEnabled) {
        long week = week(document);
        var offers = new ArrayList<Map<String, Object>>();
        for (int slot = 0; slot < RECRUITS_PER_WEEK; slot++) {
            String id = "wayfarer-" + week + "-" + slot;
            if (!document.company.recruited.contains(id)) {
                long mixed = (week * RECRUITS_PER_WEEK + slot + 1) * 0x9E3779B97F4A7C15L;
                mixed = (mixed ^ (mixed >>> 31)) * 0xBF58476D1CE4E5B9L;
                offers.add(Map.of("id", id, "role", CLASSES.get((int) Math.floorMod(mixed >>> 33, (long) CLASSES.size()))));
            }
        }
        String priestessOffer = "priestess-wayfarer-" + week;
        if (priestessEnabled && !document.company.recruited.contains(priestessOffer)) {
            offers.add(Map.of("id", priestessOffer, "role", PRIESTESS));
        }
        return offers;
    }

    private <T> T withDocument(Operation<T> operation) throws IOException, Refused {
        if (file == null) return operation.apply(memory);
        var lock = file.resolveSibling(file.getFileName() + ".lock");
        try (var channel = FileChannel.open(lock, StandardOpenOption.CREATE, StandardOpenOption.WRITE);
             var locked = channel.lock()) {
            return operation.apply(read());
        } catch (java.nio.channels.OverlappingFileLockException busy) {
            throw new IOException("Local settlement is in use", busy);
        }
    }

    private <T> T query(Reader<T> reader) throws IOException {
        try {
            return withDocument((Operation<T>) reader::apply);
        } catch (Refused impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    private Document read() throws IOException {
        var document = new Document();
        if (Files.notExists(file)) return document;
        try {
            if (!(ContentJson.read(ContentText.read(file)) instanceof Map<?, ?> stored)
                    || !"p3-local-settlement-v1".equals(stored.get("format"))
                    || !(stored.get("receipts") instanceof List<?> receipts)) {
                throw new IllegalArgumentException("Invalid local settlement format");
            }
            for (var entry : receipts) {
                if (!(entry instanceof Map<?, ?> record) || !(record.get("id") instanceof String id)
                        || !(record.get("result") instanceof Map<?, ?> receipt)
                        || !(receipt.get("dust_awarded") instanceof Long dust) || dust < 0
                        || dust > DustVeins.MAX_DUST
                        || receipt.containsKey("gold_awarded")
                        && (!(receipt.get("gold_awarded") instanceof Long gold) || gold < 0)
                        || document.receipts.containsKey(id)) {
                    throw new IllegalArgumentException("Invalid local settlement receipt");
                }
                var row = new TreeMap<String, Object>();
                receipt.forEach((key, value) -> row.put((String) key, value));
                document.receipts.put(id, Map.copyOf(row));
            }
            // Files written before #70 have receipts only. They open with the founding company.
            if (stored.get("company") instanceof Map<?, ?> company) {
                if (!(company.get("next") instanceof Long next) || !(company.get("spent") instanceof Long spent)
                        || !(company.get("revision") instanceof Long revision) || !(company.get("roster") instanceof List<?> roster)
                        || !(company.get("recruited") instanceof List<?> recruited)
                        || recruited.stream().anyMatch(id -> !(id instanceof String))) {
                    throw new IllegalArgumentException("Invalid Sanctuary company");
                }
                document.company = new Company(next, spent, revision, roster.stream().map(Character::parse).toList(),
                        recruited.stream().map(String.class::cast).toList());
            } else if (stored.containsKey("company")) {
                throw new IllegalArgumentException("Invalid Sanctuary company");
            }
            if (dust(document) < 0) throw new IllegalArgumentException("Negative Sanctuary balance");
            return document;
        } catch (RuntimeException invalid) {
            throw new IOException("Invalid local settlement file", invalid);
        }
    }

    private void save(Document document) throws IOException {
        if (file == null) return;
        Path staged = Files.createTempFile(file.toAbsolutePath().getParent(), "settlement-", ".tmp");
        try {
            var ordered = document.receipts.entrySet().stream().map(entry ->
                    Map.of("id", entry.getKey(), "result", entry.getValue())).toList();
            byte[] bytes = ContentJson.write(Map.of("format", "p3-local-settlement-v1", "receipts", ordered,
                    "company", document.company.stored())).getBytes(StandardCharsets.UTF_8);
            try (var output = FileChannel.open(staged, StandardOpenOption.WRITE)) {
                var data = ByteBuffer.wrap(bytes);
                while (data.hasRemaining()) output.write(data);
                output.force(true);
            }
            Files.move(staged, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(staged);
        }
    }

    private static Map<String, Object> projection(Document document, Set<String> away, boolean priestessEnabled) {
        var history = new ArrayList<Map<String, Object>>();
        for (var entry : document.receipts.entrySet()) {
            var receipt = FallenGear.deferredReceipt(entry.getValue(), document.deferredFallen.getOrDefault(entry.getKey(), Set.of()));
            var row = new TreeMap<>(receipt);
            row.put("expedition_id", entry.getKey());
            row.put("week", 2 + history.size());
            history.add(Map.copyOf(row));
        }
        long week = week(document);
        var roster = document.company.roster.stream().map(member -> {
            var mind = member.mind;
            String state = mind.affliction() != null ? token(mind.affliction()) : mind.clarity() != null
                    ? token(mind.clarity()) : "steady";
            String status = away.contains(member.id) ? "away" : member.restingUntil > week ? "resting" : "ready";
            return Map.<String, Object>of("id", member.id, "role", member.role, "stress", (long) mind.stress(),
                    "mind", state, "status", status, "level", (long) member.level, "xp", member.xp,
                    "xp_next", Character.toNext(member.level));
        }).toList();
        var view = new TreeMap<String, Object>(Map.of("type", "sanctuary", "week", week, "dust", dust(document), "settlements", history,
                "roster", roster, "recruits", offers(document, priestessEnabled), "rest_cost", (long) REST_COST,
                "roster_limit", (long) ROSTER_LIMIT));
        view.put("gold", document.receipts.values().stream()
                .mapToLong(receipt -> ((Number) receipt.getOrDefault("gold_awarded", 0)).longValue()).sum());
        var minerals = MineralDeposits.stash(document.receipts.values());
        if (!minerals.isEmpty()) view.put("mineral_stash", minerals);
        return Map.copyOf(view);
    }

    private static String token(Enum<?> value) { return value.name().toLowerCase(Locale.ROOT); }
    private static String upper(Object value) { return ((String) value).toUpperCase(Locale.ROOT); }

    @FunctionalInterface
    private interface Operation<T> {
        T apply(Document document) throws IOException, Refused;
    }

    @FunctionalInterface
    private interface Reader<T> {
        T apply(Document document) throws IOException;
    }
}
