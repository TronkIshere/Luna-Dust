package lunadust.server.trade;

import java.util.LinkedHashMap;
import java.util.Map;
import lunadust.content.ContentJson;
import lunadust.runtime.HostedAuthority;
import lunadust.server.expeditions.Expeditions;
import lunadust.server.sanctuary.Sanctuary;
import org.springframework.stereotype.Component;

/** The hosted company adapter for the two-account transaction. */
@Component
final class TradeCompanies implements TradeFinalizer.CompanyAuthority {
    private final Expeditions expeditions;
    private final Sanctuary sanctuary;
    private final TradeJournal journal;

    TradeCompanies(Expeditions expeditions, Sanctuary sanctuary, TradeJournal journal) {
        this.expeditions = expeditions;
        this.sanctuary = sanctuary;
        this.journal = journal;
    }

    @Override
    public TradeConfirmation.Parties snapshot(long sender, long recipient, long senderSequence, long recipientSequence,
                                              Sanctuary.TradePresence presence) {
        if (expeditions.cooperativeActive(sender) || expeditions.cooperativeActive(recipient)) {
            return new TradeConfirmation.Parties(false, null, null);
        }
        var first = expeditions.detachedCompany(sender, senderSequence).tradeCompany(sender);
        var second = expeditions.detachedCompany(recipient, recipientSequence).tradeCompany(recipient);
        if (first.inExpedition() || second.inExpedition() || sanctuary.lockTradePresence(sender, recipient).filter(presence::equals).isEmpty()) {
            return new TradeConfirmation.Parties(false, null, null);
        }
        return new TradeConfirmation.Parties(true, from(first), from(second));
    }

    public TradeExchange.Company inventory(long account) {
        var company = expeditions.detachedCompany(account, expeditions.lastSeq(account)).tradeCompany(account);
        if (expeditions.cooperativeActive(account)) {
            company = new HostedAuthority.TradeCompany(company.inventory(), company.dust(), company.packSlots(), true);
        }
        return from(company);
    }

    @Override
    public void write(long trade, long sender, long recipient, long senderAfterSequence, long recipientAfterSequence,
                      TradeExchange.Outcome result) {
        journal.append(sender, trade, senderAfterSequence, effect(result.first(), result.firstDustChange()));
        journal.append(recipient, trade, recipientAfterSequence, effect(result.second(), -result.firstDustChange()));
    }

    private static TradeExchange.Company from(HostedAuthority.TradeCompany company) {
        var inventory = company.inventory();
        var gear = new LinkedHashMap<String, TradeExchange.Gear>();
        inventory.gear().forEach((id, item) -> gear.put(id, new TradeExchange.Gear(item.template(), item.kind(),
                item.equippedMember(), item.bound(), company.inExpedition(), item.lockedBy(), item.wear())));
        return new TradeExchange.Company(gear, inventory.supplies(), company.dust(), company.packSlots(),
                inventory.issuedRoster(), inventory.observedSettlements());
    }

    private static String effect(TradeExchange.Company inventory, long dustDelta) {
        return ContentJson.write(Map.of("inventory", inventory.inventory().snapshot(), "dust_delta", dustDelta));
    }
}
