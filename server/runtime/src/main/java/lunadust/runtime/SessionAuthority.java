package lunadust.runtime;

import lunadust.content.ContentCatalog;
import lunadust.content.ContentJson;
import lunadust.rules.Battle;
import lunadust.rules.Expedition;
import lunadust.wire.WireContract;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.IntSupplier;

final class SessionAuthority {
    static final String RULES_VERSION = "p2-rules-v1";
    private final ContentCatalog content;
    private final WireContract wire;
    private final Expedition expedition;
    private final Battle battle;
    private final ModifierSource modifiers;
    private final IntSupplier seedSource;
    private final Consumer<Map<String, Object>> trace;
    private final Map<String, Run> runs = new HashMap<>();

    SessionAuthority(ContentCatalog content, WireContract wire, ModifierSource modifiers,
                     IntSupplier seedSource, Consumer<Map<String, Object>> trace) {
        this.content = content;
        this.wire = wire;
        this.modifiers = modifiers;
        this.seedSource = seedSource;
        this.trace = trace;
        var rooms = new HashMap<String, Map<String, String>>();
        content.rooms.forEach((id, room) -> rooms.put(id, room.exits()));
        expedition = new Expedition(rooms);
        // The P2 room light is public. Fractured-frame accuracy belongs to the next slice.
        battle = new Battle(content, 0);
    }

    synchronized Map<String, Object> reply(Object payload) {
        if (!wire.validRequest(payload)) {
            return error(requestId(payload), "invalid_message", false);
        }
        var request = (Map<?, ?>) payload;
        String requestId = (String) request.get("request_id");
        if (!versions().equals(request.get("versions"))) {
            return error(requestId, "unsupported_version", false);
        }
        String sessionId = (String) request.get("session_id");
        Run run = runs.get(sessionId);
        if ("query_request".equals(request.get("type"))) {
            if (run == null) {
                return error(requestId, "unknown_session", false);
            }
            return query(requestId, sessionId, run, (Map<?, ?>) request.get("query"));
        }
        return command(request, sessionId, run);
    }

    Map<String, String> versions() {
        return Map.of("contract", "v1", "rules", RULES_VERSION, "content", content.hash);
    }

    private Map<String, Object> command(Map<?, ?> request, String sessionId, Run run) {
        String requestId = (String) request.get("request_id");
        String key = (String) request.get("idempotency_key");
        long expected = ((Number) request.get("expected_revision")).longValue();
        var action = (Map<?, ?>) request.get("command");
        if (run != null && run.receipts.containsKey(key)) {
            var duplicate = run.receipts.get(key);
            if (duplicate.expected() != expected || !duplicate.action().equals(action)) {
                return error(requestId, "idempotency_conflict", false);
            }
            var original = new LinkedHashMap<>(duplicate.response());
            original.put("request_id", requestId);
            return original;
        }
        if (expected != (run == null ? 0 : run.revision)) {
            return error(requestId, "stale_revision", true);
        }
        String kind = (String) action.get("type");
        var events = new ArrayList<Map<String, Object>>();
        if (kind.equals("start_run")) {
            if (run != null || !"slice".equals(action.get("scenario_id"))) {
                return error(requestId, "invalid_command", false);
            }
            try {
                var pinned = modifiers.load();
                var state = expedition.start(seedSource.getAsInt(), content.entryRoom);
                run = new Run(state, pinned);
            } catch (IOException | IllegalArgumentException invalidModifier) {
                return error(requestId, "temporarily_unavailable", true);
            }
            runs.put(sessionId, run);
            events.add(Map.of("type", "run_started", "room_id", content.entryRoom));
        } else if (run == null) {
            return error(requestId, "unknown_session", false);
        } else if (!apply(run, kind, action, events)) {
            return error(requestId, "invalid_command", false);
        }

        run.revision++;
        run.actions.add(action);
        run.events.addAll(events);
        var reply = envelope("command_result", requestId, sessionId, run);
        reply.put("view", view(run));
        reply.put("events", List.copyOf(events));
        run.receipts.put(key, new Receipt(expected, action, Map.copyOf(reply)));
        if (run.combat != null && run.combat.finished()) {
            trace.accept(record(run));
        }
        return reply;
    }

    private boolean apply(Run run, String kind, Map<?, ?> action, List<Map<String, Object>> events) {
        if (run.combat == null) {
            if (kind.equals("move")) {
                var step = expedition.apply(run.walking, new Expedition.Move((String) action.get("exit_id")));
                if (!(step instanceof Expedition.Accepted accepted)) {
                    return false;
                }
                run.walking = accepted.state();
                run.light = Math.max(0, run.light - run.modifier.decay());
                for (var event : accepted.events()) {
                    events.add(Map.of("type", "room_entered", "room_id", event.roomId()));
                }
                return true;
            }
            if (kind.equals("engage")) {
                String encounter = (String) action.get("encounter_id");
                for (String foe : room(run).enemyIds()) {
                    if (encounter.equals(foe) && !foe.equals(content.partyMember)) {
                        var step = battle.begin(run.walking.seed(), run.walking.acceptedSequence(), encounter, foe);
                        run.combat = step.state();
                        events.addAll(step.events());
                        return true;
                    }
                }
            }
            return false;
        }

        Battle.Result step = switch (kind) {
            case "use_skill" -> battle.useSkill(run.combat, (String) action.get("skill_id"),
                    (String) action.get("target_id"));
            case "pass_turn" -> battle.pass(run.combat);
            default -> null;
        };
        if (!(step instanceof Battle.Accepted accepted)) {
            return false;
        }
        run.combat = accepted.state();
        events.addAll(accepted.events());
        if (run.combat.finished()) {
            events.add(Map.of("type", "run_ended", "outcome", run.combat.outcome()));
        }
        return true;
    }

    private Map<String, Object> query(String requestId, String sessionId, Run run, Map<?, ?> query) {
        if ("get_view".equals(query.get("type"))) {
            var reply = envelope("view_result", requestId, sessionId, run);
            reply.put("view", view(run));
            return reply;
        }
        if (run.combat == null) {
            return error(requestId, "invalid_command", false);
        }
        var preview = battle.preview(run.combat, (String) query.get("skill_id"), (String) query.get("target_id"));
        if (preview == null) {
            return error(requestId, "invalid_command", false);
        }
        var reply = envelope("preview_result", requestId, sessionId, run);
        reply.put("preview", Map.of("frame", "normal", "skill_id", preview.skillId(),
                "target_id", preview.targetId(), "hit_percent", preview.hitPercent()));
        return reply;
    }

    private Map<String, Object> view(Run run) {
        if (run.combat == null) {
            return Map.of("type", "exploration", "room_id", run.walking.roomId(), "light", run.light,
                    "exits", room(run).exits().keySet().stream().sorted().toList(),
                    "encounters", room(run).enemyIds());
        }
        Battle.State state = run.combat;
        if (state.finished()) {
            return Map.of("type", "complete", "outcome", state.outcome());
        }
        var intent = battle.enemyIntent(state);
        var intents = intent == null ? List.of() : List.of(Map.of("intent_type", "attack",
                "enemy_id", intent.enemyId(), "skill_id", intent.skillId(), "target_id", intent.targetId()));
        var actions = battle.playerSkills(state).stream().map(skill ->
                Map.of("skill_id", skill, "target_ids", List.of(state.enemy().id()))).toList();
        return Map.of("type", "combat", "frame", "normal", "round", state.round(),
                "active_actor_id", state.actor(), "turn_order", state.order(), "light", run.light,
                "intents", intents, "actions", actions,
                "combatants", List.of(unit(state.party(), content.characters.get(state.party().id()), "party"),
                        unit(state.enemy(), content.enemies.get(state.enemy().id()), "enemy")));
    }

    private static Map<String, Object> unit(Battle.Fighter fighter, ContentCatalog.Unit definition, String side) {
        return Map.of("id", fighter.id(), "side", side, "hp", fighter.hp(), "max_hp", definition.maxHp(),
                "last_breath", fighter.lastBreath(), "dead", fighter.dead(), "stress", 0, "statuses", List.of());
    }

    private ContentCatalog.Room room(Run run) {
        return content.rooms.get(run.walking.roomId());
    }

    private Map<String, Object> envelope(String type, String id, String sessionId, Run run) {
        return new HashMap<>(Map.of("type", type, "request_id", id, "session_id", sessionId,
                "versions", versions(), "revision", run.revision));
    }

    static Map<String, Object> error(String id, String code, boolean retryable) {
        return Map.of("type", "error", "request_id", id, "error", Map.of("code", code, "retryable", retryable));
    }

    private static String requestId(Object payload) {
        return payload instanceof Map<?, ?> message && message.get("request_id") instanceof String id
                && id.matches("[A-Za-z0-9][A-Za-z0-9_.:/-]{0,127}") ? id : "invalid";
    }

    private Map<String, Object> record(Run run) {
        var pinned = run.modifier.snapshot();
        String canonical = ContentJson.write(List.of(run.walking.hash(), run.combat.hash(), run.light, pinned));
        return Map.of("seed", run.walking.seed(), "modifier", pinned, "light", run.light,
                "commands", List.copyOf(run.actions), "events", List.copyOf(run.events),
                "outcome", run.combat.outcome(), "content_hash", content.hash, "state_hash", digest(canonical));
    }

    private static String digest(String text) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(text.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("Required SHA-256 implementation missing", impossible);
        }
    }

    @FunctionalInterface
    interface ModifierSource {
        WorldModifier load() throws IOException;
    }

    private record Receipt(long expected, Map<?, ?> action, Map<String, Object> response) {}

    private static final class Run {
        private Expedition.State walking;
        private Battle.State combat;
        private int light = 100;
        private long revision;
        private final WorldModifier modifier;
        private final Map<String, Receipt> receipts = new HashMap<>();
        private final List<Map<?, ?>> actions = new ArrayList<>();
        private final List<Map<String, Object>> events = new ArrayList<>();

        private Run(Expedition.State walking, WorldModifier modifier) {
            this.walking = walking;
            this.modifier = modifier;
        }
    }
}
