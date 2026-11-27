package lunadust.runtime;

import java.util.Map;
import java.util.regex.Pattern;
import lunadust.rules.RankedBattle;

/** The action recorded in a co-op decision can be submitted by a client or selected by the server. */
final class CoopDecisionAction {
    private static final Pattern ID = Pattern.compile("[A-Za-z0-9][A-Za-z0-9_.:/-]{0,127}");

    private CoopDecisionAction() {}

    static Map<String, Object> write(RankedBattle.Action action) {
        return switch (action) {
            case RankedBattle.UseSkill use -> Map.of("type", "use_skill", "skill_id", use.skillId(), "target_id", use.targetId());
            case RankedBattle.UseItem use -> Map.of("type", "use_item", "item_id", use.itemId(), "target_id", use.targetId());
            case RankedBattle.Move move -> Map.of("type", "move_rank", "target_id", move.targetId());
            case RankedBattle.Pass ignored -> Map.of("type", "pass_turn");
            case RankedBattle.Retreat ignored -> Map.of("type", "retreat");
        };
    }

    static RankedBattle.Action read(Object input) {
        if (!(input instanceof Map<?, ?> action) || !(action.get("type") instanceof String kind)) {
            throw new IllegalArgumentException("Invalid co-op action");
        }
        var parsed = switch (kind) {
            case "use_skill" -> new RankedBattle.UseSkill(id(action.get("skill_id")), id(action.get("target_id")));
            case "use_item" -> new RankedBattle.UseItem(id(action.get("item_id")), id(action.get("target_id")));
            case "move_rank" -> new RankedBattle.Move(id(action.get("target_id")));
            case "pass_turn", "retreat" -> RankedSessions.action(kind, Map.of());
            default -> throw new IllegalArgumentException("Invalid co-op action type");
        };
        if (!write(parsed).equals(action)) throw new IllegalArgumentException("Unknown co-op action fields");
        return parsed;
    }

    private static String id(Object value) {
        if (value instanceof String id && ID.matcher(id).matches()) return id;
        throw new IllegalArgumentException("Invalid co-op action identifier");
    }
}
