package lunadust.runtime;

import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class HostedBountyDuelTest {
    private static final int SEED = 417;
    private static final List<String> ROSTER = List.of("knight_1", "rogue_2");
    private static final long HUNTER = 51;
    private static final long WANTED = 52;
    private static final Map<String, String> PASS = Map.of("type", "pass_turn");

    public static void main(String[] args) throws Exception {
        var content = HostedAuthority.Content.load(Path.of(args[0]));
        var hunter = new HostedAuthority(content, () -> SEED);
        var wanted = new HostedAuthority(content, () -> SEED);
        var one = new HostedCoopExpedition.Company(HUNTER, hunter, ROSTER);
        var two = new HostedCoopExpedition.Company(WANTED, wanted, ROSTER);
        var before = List.of(hunter.tradeCompany(HUNTER), wanted.tradeCompany(WANTED));
        var duel = new HostedBountyDuel("hunt-1", SEED, one, two);
        var replay = new HostedBountyDuel("hunt-1", SEED, one, two);
        var owners = new HashSet<Long>();
        for (int i = 0; i < 80 && duel.outcome().equals("active"); i++) {
            long active = duel.owner();
            owners.add(active);
            long spectator = active == HUNTER ? WANTED : HUNTER;
            require(((List<?>) duel.view(spectator).get("actions")).isEmpty(), "Spectators do not get legal actions");
            try {
                duel.decide(spectator, PASS);
                throw new AssertionError("An unowned decision was accepted");
            } catch (HostedCoopExpedition.Refused correct) {
                require(correct.getMessage().equals("hunt_turn_unavailable"), "Wrong-account failure must stay stable");
            }
            duel.decide(active, PASS);
            replay.decide(active, PASS);
            require(duel.view(HUNTER).equals(replay.view(HUNTER)), "Replay must reconstruct the exact hunter view");
            require(duel.view(WANTED).equals(replay.view(WANTED)), "Replay must reconstruct the wanted view");
        }
        require(owners.equals(Set.of(HUNTER, WANTED)), "Each account controls only its own turns");
        require(duel.outcome().equals("expired"), "Unresolved hunts stop at the bounded decision count");
        require(List.of(hunter.tradeCompany(HUNTER), wanted.tradeCompany(WANTED)).equals(before), "A hunt does not change either company");
        System.out.println("PASS hosted hunt: two owned views, cold replay, bounded turns and unchanged real companies");
    }

    private static void require(boolean result, String detail) {
        if (!result) throw new AssertionError(detail);
    }
}
