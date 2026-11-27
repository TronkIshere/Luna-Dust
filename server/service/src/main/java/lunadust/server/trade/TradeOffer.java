package lunadust.server.trade;

import java.util.Objects;

/** Trade state transitions check the revision held under the transaction lock. */
record TradeOffer(long sender, long recipient, long revision, Status status, boolean senderConfirmed,
                  boolean recipientConfirmed, InvalidReason invalidReason) {
    enum Status { INVITED, OPEN, CANCELLED, COMMITTED, INVALIDATED }
    enum InvalidReason { STALE_OWNERSHIP, INELIGIBLE_ITEM, INSUFFICIENT_CAPACITY, INSUFFICIENT_BALANCE, EMPTY_TRADE, PRESENCE_LOST }
    enum Rejection { NOT_PARTICIPANT, NOT_RECIPIENT, STALE_REVISION, NOT_OPEN, NOT_INVITED, FINAL_CHECK_NOT_DUE }

    static final class Rejected extends RuntimeException {
        final Rejection reason;

        Rejected(Rejection reason) {
            super(reason.name());
            this.reason = reason;
        }
    }

    static TradeOffer invite(long sender, long recipient) {
        if (sender <= 0 || recipient <= 0 || sender == recipient) {
            throw new IllegalArgumentException("Trade needs two distinct accounts");
        }
        return new TradeOffer(sender, recipient, 0, Status.INVITED, false, false, null);
    }

    TradeOffer accept(long account, long expected) {
        checkParticipantAndRevision(account, expected);
        if (account != recipient) throw new Rejected(Rejection.NOT_RECIPIENT);
        if (status != Status.INVITED) throw new Rejected(Rejection.NOT_INVITED);
        return new TradeOffer(sender, recipient, revision, Status.OPEN, false, false, null);
    }

    TradeOffer edit(long account, long expected) {
        checkOpen(account, expected);
        return new TradeOffer(sender, recipient, Math.incrementExact(revision), Status.OPEN, false, false, null);
    }

    TradeOffer confirm(long account, long expected) {
        checkOpen(account, expected);
        return new TradeOffer(sender, recipient, revision, Status.OPEN,
                senderConfirmed || account == sender, recipientConfirmed || account == recipient, null);
    }

    boolean requiresFinalCheck() {
        return status == Status.OPEN && senderConfirmed && recipientConfirmed;
    }

    // Persist this result with both inventory events, the ledger postings and the idempotency response.
    TradeOffer commit() {
        requireFinalCheck();
        return new TradeOffer(sender, recipient, revision, Status.COMMITTED, true, true, null);
    }

    TradeOffer invalidate(InvalidReason reason) {
        requireFinalCheck();
        return new TradeOffer(sender, recipient, revision, Status.INVALIDATED, false, false, Objects.requireNonNull(reason));
    }

    TradeOffer cancel(long account, long expected) {
        checkParticipantAndRevision(account, expected);
        if (status != Status.OPEN && status != Status.INVITED) throw new Rejected(Rejection.NOT_OPEN);
        return new TradeOffer(sender, recipient, revision, Status.CANCELLED, false, false, null);
    }

    private void requireFinalCheck() {
        if (!requiresFinalCheck()) throw new Rejected(Rejection.FINAL_CHECK_NOT_DUE);
    }

    private void checkOpen(long account, long expected) {
        checkParticipantAndRevision(account, expected);
        if (status != Status.OPEN) throw new Rejected(Rejection.NOT_OPEN);
    }

    private void checkParticipantAndRevision(long account, long expected) {
        if (account != sender && account != recipient) throw new Rejected(Rejection.NOT_PARTICIPANT);
        if (expected != revision) throw new Rejected(Rejection.STALE_REVISION);
    }
}
