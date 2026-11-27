package lunadust.server.trade;

import java.util.Optional;
import java.util.function.Predicate;
import java.util.function.Supplier;

/** Called inside the paired account and trade-row transaction. Applies no I/O before a second confirmation is valid. */
final class TradeConfirmation {
    record Offer(TradeOffer status, TradeExchange.Contribution sender, TradeExchange.Contribution recipient) {}
    record Parties(boolean bothPresent, TradeExchange.Company sender, TradeExchange.Company recipient) {}
    record Result(TradeOffer status, Optional<TradeExchange.Outcome> exchange) {}

    static Result confirm(Offer offer, long account, long revision, Supplier<Parties> lockedParties,
                          Predicate<String> tradeable) {
        TradeOffer confirmed = offer.status().confirm(account, revision);
        if (!confirmed.requiresFinalCheck()) return new Result(confirmed, Optional.empty());
        Parties parties = lockedParties.get();
        if (!parties.bothPresent()) return rejected(confirmed, TradeOffer.InvalidReason.PRESENCE_LOST);
        try {
            TradeExchange.Outcome exchange = TradeExchange.exchange(parties.sender(), offer.sender(),
                    parties.recipient(), offer.recipient(), tradeable);
            return new Result(confirmed.commit(), Optional.of(exchange));
        } catch (TradeExchange.Rejected failure) {
            return rejected(confirmed, TradeOffer.InvalidReason.valueOf(failure.reason.name()));
        }
    }

    private static Result rejected(TradeOffer confirmed, TradeOffer.InvalidReason reason) {
        return new Result(confirmed.invalidate(reason), Optional.empty());
    }
}
