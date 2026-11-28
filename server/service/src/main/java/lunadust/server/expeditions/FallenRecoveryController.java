package lunadust.server.expeditions;

import java.util.Map;
import lunadust.server.persistence.SequencedCommands;
import lunadust.server.web.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/recovery/v1/contracts")
final class FallenRecoveryController {
    private final FallenRecoveryStore store;
    private final SequencedCommands commands;
    private final Expeditions expeditions;

    FallenRecoveryController(FallenRecoveryStore store, SequencedCommands commands, Expeditions expeditions) {
        this.store = store;
        this.commands = commands;
        this.expeditions = expeditions;
    }

    @GetMapping
    Map<String, Object> available(@AuthenticationPrincipal Jwt token) {
        long account = account(token);
        return Map.of("contracts", store.available(account).stream().map(id -> view(store.contract(account, id, false))).toList());
    }

    @GetMapping("/{id}")
    Map<String, Object> current(@AuthenticationPrincipal Jwt token, @PathVariable long id) {
        return view(store.contract(account(token), id, false));
    }

    @PostMapping("/{id}/start")
    Map<String, Object> start(@AuthenticationPrincipal Jwt token, @PathVariable long id) {
        long account = account(token);
        return commands.withLockedAccount("expedition", account, seq -> {
            var contract = store.contract(account, id, true);
            if (store.remaining(id) == 0) throw FallenRecoveryStore.conflict("recovery_expired");
            requireHome(account, seq);
            if (contract.room() == null) store.enter(id, (String) contract.layout().get("entry"));
            return view(store.contract(account, id, false));
        });
    }

    @PostMapping("/{id}/move")
    Map<String, Object> move(@AuthenticationPrincipal Jwt token, @PathVariable long id, @RequestBody Map<String, Object> body) {
        long account = account(token);
        String from = field(body, "from");
        String destination = field(body, "room_id");
        return commands.withLockedAccount("expedition", account, seq -> {
            var contract = store.contract(account, id, true);
            if (store.remaining(id) == 0) throw FallenRecoveryStore.conflict("recovery_expired");
            requireHome(account, seq);
            if (destination.equals(contract.room())) return view(contract);
            if (!from.equals(contract.room()) || !exits(contract).containsValue(destination)) {
                throw FallenRecoveryStore.conflict("recovery_wrong_room");
            }
            store.enter(id, destination);
            return view(store.contract(account, id, false));
        });
    }

    @PostMapping("/{id}/claim")
    Map<String, Object> claim(@AuthenticationPrincipal Jwt token, @PathVariable long id, @RequestBody Map<String, Object> body) {
        long account = account(token);
        String item = field(body, "item_id");
        return commands.withLockedAccount("expedition", account, seq -> {
            var contract = store.contract(account, id, true);
            requireHome(account, seq);
            var recovered = store.recover(contract, account, seq, item);
            return Map.of("contract", view(contract), "item_id", recovered.id(), "state", "recovered");
        });
    }

    private void requireHome(long account, long sequence) {
        if (expeditions.cooperativeActive(account) || expeditions.huntActive(account) || expeditions.detachedCompany(account, sequence).hasActiveRun()) {
            throw FallenRecoveryStore.conflict("expedition_active");
        }
    }

    private Map<String, Object> view(FallenRecoveryStore.Contract contract) {
        return Map.ofEntries(Map.entry("id", Long.toString(contract.id())), Map.entry("expedition_id", contract.expedition()),
                Map.entry("pack_version", contract.version()), Map.entry("seed", contract.seed()), Map.entry("scenario", contract.scenario()),
                Map.entry("difficulty", contract.difficulty()), Map.entry("expires_at", contract.expiry().toInstant().toString()),
                Map.entry("remaining_ms", store.remaining(contract.id())), Map.entry("room_id", contract.room() == null ? "" : contract.room()),
                Map.entry("exits", exits(contract)), Map.entry("map", contract.layout()),
                Map.entry("items", store.items(contract.id()).stream().map(FallenRecoveryStore::showItem).toList()));
    }

    private static Map<?, ?> exits(FallenRecoveryStore.Contract contract) {
        if (contract.room() == null) return Map.of();
        var rooms = (Map<?, ?>) contract.layout().get("rooms");
        var room = (Map<?, ?>) rooms.get(contract.room());
        return (Map<?, ?>) room.get("exits");
    }

    private static long account(Jwt token) { return Long.parseLong(token.getSubject()); }

    private static String field(Map<String, Object> body, String key) {
        if (body.get(key) instanceof String value && !value.isEmpty() && value.length() <= 128) return value;
        throw new ApiException(HttpStatus.BAD_REQUEST, "invalid_request", "Recovery requires a valid " + key + ".");
    }
}
