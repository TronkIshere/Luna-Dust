package lunadust.server.trade;

import java.util.List;
import java.util.function.Predicate;
import lunadust.server.economy.Ledger;
import lunadust.server.persistence.SequencedCommands;
import lunadust.server.sanctuary.Sanctuary.TradePresence;

/** Joins the offer terminal result, both company changes and the LD legs to one JDBC transaction. */
final class TradeFinalizer {
    interface CompanyAuthority {
        TradeConfirmation.Parties snapshot(long sender, long recipient, long senderSequence, long recipientSequence,
                                           TradePresence presence);

        // Persist server-owned deltas at the locked client sequence boundaries without consuming a client sequence.
        void write(long trade, long sender, long recipient, long senderAfterSequence, long recipientAfterSequence,
                   TradeExchange.Outcome result);
    }

    static final class MissingOffer extends RuntimeException {}

    private final TradeOffers offers;
    private final SequencedCommands commands;
    private final Ledger ledger;
    private final CompanyAuthority companies;
    private final Predicate<String> tradeable;

    TradeFinalizer(TradeOffers offers, SequencedCommands commands, Ledger ledger, CompanyAuthority companies,
                   Predicate<String> tradeable) {
        this.offers = offers;
        this.commands = commands;
        this.ledger = ledger;
        this.companies = companies;
        this.tradeable = tradeable;
    }

    TradeOffers.Entry confirm(long id, long actor, long revision) {
        TradeOffer identity = offers.current(id, actor).orElseThrow(MissingOffer::new).offer().status();
        long sender = identity.sender();
        long recipient = identity.recipient();
        return commands.withLockedAccounts("expedition", sender, recipient, (senderSeq, recipientSeq) -> {
            TradeOffers.Entry locked = offers.lock(id, actor).orElseThrow(MissingOffer::new);
            TradeConfirmation.Offer offer = locked.offer();
            TradeConfirmation.Result result = TradeConfirmation.confirm(offer, actor, revision,
                    () -> companies.snapshot(sender, recipient, senderSeq, recipientSeq, locked.presence()), tradeable);
            if (result.exchange().isPresent()) {
                TradeExchange.Outcome outcome = result.exchange().orElseThrow();
                companies.write(id, sender, recipient, senderSeq, recipientSeq, outcome);
                postDust(id, sender, recipient, outcome.firstDustChange());
            }
            var updated = new TradeConfirmation.Offer(result.status(), offer.sender(), offer.recipient());
            offers.update(locked, updated);
            return locked.withOffer(updated);
        });
    }

    private void postDust(long trade, long sender, long recipient, long delta) {
        if (delta == 0) return;
        long first = ledger.open("player:" + sender, "player", sender);
        long second = ledger.open("player:" + recipient, "player", recipient);
        ledger.post("trade:" + trade, "Sanctuary trade", List.of(new Ledger.Leg(first, delta), new Ledger.Leg(second, -delta)));
    }
}
