package lunadust.server.trade;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;
import lunadust.content.ContentJson;
import lunadust.server.economy.Ledger;
import lunadust.server.persistence.Idempotency;
import lunadust.server.persistence.SequencedCommands;
import lunadust.server.persistence.StoredResponse;
import lunadust.server.sanctuary.Sanctuary;
import lunadust.server.web.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/sanctuary/trades/v1")
final class TradeController {
    private final TradeOffers offers;
    private final TradeCompanies companies;
    private final TradeCatalogue catalogue;
    private final TradeFinalizer finalizer;
    private final Sanctuary sanctuary;
    private final Idempotency idempotency;

    TradeController(TradeOffers offers, TradeCompanies companies, TradeCatalogue catalogue, Sanctuary sanctuary,
                    SequencedCommands commands, Ledger ledger, Idempotency idempotency) {
        this.offers = offers;
        this.companies = companies;
        this.catalogue = catalogue;
        this.finalizer = new TradeFinalizer(offers, commands, ledger, companies, catalogue::tradeable);
        this.sanctuary = sanctuary;
        this.idempotency = idempotency;
    }

    @GetMapping
    Map<String, Object> active(@AuthenticationPrincipal Jwt token) {
        long actor = account(token);
        return Map.of("offers", offers.active(actor).stream().map(TradeController::view).toList(),
                "recent", offers.recent(actor).stream().map(TradeController::view).toList());
    }

    @GetMapping("/{id}")
    Map<String, Object> current(@PathVariable long id, @AuthenticationPrincipal Jwt token) {
        return view(offers.current(id, account(token)).orElseThrow(TradeController::missing));
    }

    @GetMapping("/inventory")
    Map<String, Object> inventory(@AuthenticationPrincipal Jwt token) {
        var company = companies.inventory(account(token));
        var gear = company.gear().entrySet().stream().filter(entry -> canOffer(entry.getValue()))
                .sorted(Map.Entry.comparingByKey()).map(entry -> {
                    var item = entry.getValue();
                    var row = new HashMap<String, Object>(Map.of("id", entry.getKey(), "template_id", item.template()));
                    if (item.equippedMember() != null) row.put("equipped_member", item.equippedMember());
                    return row;
                }).toList();
        var supplies = company.supplies().entrySet().stream().filter(entry -> catalogue.tradeable(entry.getKey()))
                .sorted(Map.Entry.comparingByKey()).map(entry -> Map.of("item_id", entry.getKey(), "quantity", entry.getValue())).toList();
        return Map.of("gear", gear, "supplies", supplies, "ld", company.dust(),
                "pack_slots", company.packSlots(), "occupied_slots", company.packUsed());
    }

    @PostMapping
    ResponseEntity<String> invite(@AuthenticationPrincipal Jwt token, @RequestBody String body,
                                  @RequestHeader(value = "Idempotency-Key", required = false) String key) {
        long sender = account(token);
        return once(sender, "invite", 0, body, key, 201, () -> {
            long recipient = TradeWire.invite(body);
            if (sender == recipient) throw new TradeWire.InvalidRequest("to");
            var presence = sanctuary.lockTradePresence(sender, recipient).orElseThrow(() ->
                    new ApiException(HttpStatus.CONFLICT, "trade_presence_lost", "Both players need to be present in Sanctuary."));
            return view(offers.current(offers.invite(sender, recipient, presence), sender).orElseThrow());
        });
    }

    @PostMapping("/{id}/{action}")
    ResponseEntity<String> act(@PathVariable long id, @PathVariable String action, @AuthenticationPrincipal Jwt token,
                               @RequestBody String body, @RequestHeader(value = "Idempotency-Key", required = false) String key) {
        long actor = account(token);
        if (!java.util.Set.of("accept", "edit", "confirm", "cancel").contains(action)) throw missing();
        return once(actor, action, id, body, key, 200, () -> {
            if (action.equals("confirm")) return view(finalizer.confirm(id, actor, TradeWire.expectRevision(body)));
            var entry = offers.lock(id, actor).orElseThrow(TradeController::missing);
            var current = entry.offer();
            var status = current.status();
            var sender = current.sender();
            var recipient = current.recipient();
            if (action.equals("edit")) {
                var request = TradeWire.edit(body);
                status = status.edit(actor, request.revision());
                if (actor == status.sender()) sender = request.contribution();
                else recipient = request.contribution();
            } else {
                long revision = TradeWire.expectRevision(body);
                status = action.equals("accept") ? status.accept(actor, revision) : status.cancel(actor, revision);
            }
            var next = new TradeConfirmation.Offer(status, sender, recipient);
            offers.update(entry, next);
            return view(entry.withOffer(next));
        });
    }

    private boolean canOffer(TradeExchange.Gear item) {
        return !item.bound() && !item.away() && item.lockedBy() == null && catalogue.tradeable(item.template());
    }

    private ResponseEntity<String> once(long actor, String action, long offer, String body, String key, int status,
                                        Supplier<Map<String, Object>> run) {
        try {
            StoredResponse response = idempotency.execute(actor, "sanctuary.trade." + action, key, hash(offer + ":" + body),
                    () -> new StoredResponse(status, ContentJson.write(run.get())));
            return ResponseEntity.status(response.status()).contentType(MediaType.APPLICATION_JSON).body(response.body());
        } catch (TradeWire.InvalidRequest invalid) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "trade_invalid_request", "Invalid trade field: " + invalid.getMessage());
        } catch (TradeFinalizer.MissingOffer hidden) {
            throw missing();
        } catch (TradeOffer.Rejected invalid) {
            if (invalid.reason == TradeOffer.Rejection.NOT_PARTICIPANT) throw missing();
            throw new ApiException(HttpStatus.CONFLICT, "trade_" + token(invalid.reason), "The trade state has changed or the operation is unavailable.");
        }
    }

    private static Map<String, Object> view(TradeOffers.Entry entry) {
        var offer = entry.offer();
        var status = offer.status();
        var view = new HashMap<String, Object>(Map.of("id", Long.toString(entry.id()), "sender", Long.toString(status.sender()),
                "recipient", Long.toString(status.recipient()), "revision", status.revision(), "status", token(status.status()),
                "sender_confirmed", status.senderConfirmed(), "recipient_confirmed", status.recipientConfirmed(),
                "sender_offer", lines(offer.sender()), "recipient_offer", lines(offer.recipient())));
        if (status.invalidReason() != null) view.put("reason", token(status.invalidReason()));
        if (status.status() == TradeOffer.Status.COMMITTED) view.put("receipt", "trade:" + entry.id());
        return view;
    }

    private static Map<String, Object> lines(TradeExchange.Contribution offer) {
        var supplies = offer.supplies().entrySet().stream().sorted(Map.Entry.comparingByKey())
                .map(line -> Map.of("item_id", line.getKey(), "quantity", line.getValue())).toList();
        return Map.of("gear", offer.gear().stream().sorted().toList(), "supplies", supplies, "ld", offer.dust());
    }

    private static ApiException missing() {
        return new ApiException(HttpStatus.NOT_FOUND, "trade_not_found", "No trade is available for this account.");
    }

    private static String token(Enum<?> value) { return value.name().toLowerCase(Locale.ROOT); }

    private static long account(Jwt token) { return Long.parseLong(token.getSubject()); }

    private static String hash(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }
}
