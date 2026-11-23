package lunadust.rules;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/** Deterministic expedition transitions for the exploration skeleton. */
public final class Expedition {
    private static final Pattern ID = Pattern.compile("[A-Za-z0-9][A-Za-z0-9_.:/-]{0,127}");
    private final Map<String, Map<String, String>> rooms;

    public Expedition(Map<String, Map<String, String>> rooms) {
        var checked = new LinkedHashMap<String, Map<String, String>>();
        for (var room : rooms.entrySet()) {
            requireId(room.getKey());
            for (var exit : room.getValue().entrySet()) {
                requireId(exit.getKey());
                if (!rooms.containsKey(exit.getValue())) {
                    throw new IllegalArgumentException("Unknown destination for exit " + exit.getKey());
                }
            }
            checked.put(room.getKey(), Map.copyOf(room.getValue()));
        }
        this.rooms = Map.copyOf(checked);
    }

    public State start(int seed, String firstRoom) {
        if (firstRoom == null || !rooms.containsKey(firstRoom)) {
            throw new IllegalArgumentException("Unknown starting room");
        }
        return new State(seed, 0, firstRoom);
    }

    public Result apply(State state, Move command) {
        var exits = rooms.get(state.roomId());
        String destination = exits == null || command.exitId() == null ? null : exits.get(command.exitId());
        if (destination == null) {
            return new Rejected(state, "invalid_command", false);
        }
        var next = new State(state.seed(), Math.incrementExact(state.acceptedSequence()), destination);
        return new Accepted(next, List.of(new RoomEntered(destination)));
    }

    private static void requireId(String value) {
        if (value == null || !ID.matcher(value).matches()) {
            throw new IllegalArgumentException("Invalid room or exit ID");
        }
    }

    public record State(int seed, long acceptedSequence, String roomId) {
        public State {
            requireId(roomId);
            if (acceptedSequence < 0) {
                throw new IllegalArgumentException("Accepted sequence must be nonnegative");
            }
        }

        public String hash() {
            String canonical = seed + "\n" + acceptedSequence + "\n" + roomId + "\n";
            try {
                byte[] digest = MessageDigest.getInstance("SHA-256")
                        .digest(canonical.getBytes(StandardCharsets.UTF_8));
                return HexFormat.of().formatHex(digest);
            } catch (NoSuchAlgorithmException impossible) {
                throw new IllegalStateException("Required SHA-256 implementation missing", impossible);
            }
        }
    }

    public record Move(String exitId) {}
    public record RoomEntered(String roomId) {}

    public sealed interface Result permits Accepted, Rejected {
        State state();
    }

    public record Accepted(State state, List<RoomEntered> events) implements Result {
        public Accepted {
            events = List.copyOf(events);
        }
    }

    public record Rejected(State state, String code, boolean retryable) implements Result {}
}
