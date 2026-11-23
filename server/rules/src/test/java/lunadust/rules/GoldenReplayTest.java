package lunadust.rules;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class GoldenReplayTest {
    private static final String EXPECTED_HASH = "85ef60cd81cabcf9249a8cf3ea45ef4ffc1cedf223cbd6f358602d94f8e9226d";

    public static void main(String[] args) {
        var expedition = new Expedition(Map.of(
                "gate", Map.of("east", "hall"),
                "hall", Map.of("west", "gate", "east", "crypt"),
                "crypt", Map.of("west", "hall")));
        var moves = List.of(
                new Expedition.Move("east"),
                new Expedition.Move("east"),
                new Expedition.Move("west"));
        var expected = List.of(
                new Expedition.RoomEntered("hall"),
                new Expedition.RoomEntered("crypt"),
                new Expedition.RoomEntered("hall"));

        var first = replay(expedition, 2, moves);
        var second = replay(expedition, 2, moves);
        require(first.equals(second), "A second replay must reproduce ordered commands and events");
        require(first.hash().equals(EXPECTED_HASH), "Unexpected hash: " + first.hash());
        require(first.events().equals(expected), "Room events differ from the golden order");
        require(!replay(expedition, 3, moves).hash().equals(first.hash()), "A different seed must change the hash");
        var alternate = replay(expedition, 2, List.of(
                new Expedition.Move("east"), new Expedition.Move("west"), new Expedition.Move("east")));
        require(alternate.hash().equals(first.hash()), "Negative control must end at the same state");
        require(!alternate.equals(first), "Golden trace must distinguish paths that end at the same state");

        var state = expedition.start(2, "gate");
        var rejected = (Expedition.Rejected) expedition.apply(state, new Expedition.Move("west"));
        require(rejected.code().equals("invalid_command") && !rejected.retryable(), "Invalid move needs the contract error");
        require(rejected.state() == state && state.acceptedSequence() == 0, "Rejection changed state or sequence");

        var random = new CommandRandom(2, 1);
        require(random.below(100) + 1 == 54 && random.below(100) + 1 == 67, "ADR-07 reference d100 rolls changed");
        System.out.println("PASS rules golden replay " + first.hash());
        System.out.println("PASS ordered trace, alternate-route control, invalid command and ADR-07 rolls");
    }

    private static Trace replay(Expedition expedition, int seed, List<Expedition.Move> moves) {
        var state = expedition.start(seed, "gate");
        var events = new ArrayList<Expedition.RoomEntered>();
        for (var move : moves) {
            var step = (Expedition.Accepted) expedition.apply(state, move);
            state = step.state();
            events.addAll(step.events());
        }
        return new Trace(moves, List.copyOf(events), state.hash());
    }

    private static void require(boolean checked, String message) {
        if (!checked) {
            throw new AssertionError(message);
        }
    }

    private record Trace(List<Expedition.Move> commands, List<Expedition.RoomEntered> events, String hash) {}
}
