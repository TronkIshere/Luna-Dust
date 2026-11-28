package lunadust.server.trade;

import java.util.LinkedHashMap;
import java.util.Map;
import lunadust.content.ContentJson;
import lunadust.runtime.TradeInventory;
import lunadust.server.expeditions.Expeditions;
import lunadust.server.persistence.SequencedCommands;
import lunadust.server.web.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

/** Serializes bridge custody changes with expedition commands and Sanctuary trades. */
@Service
public class ItemLocks {
    private final JdbcClient jdbc;
    private final SequencedCommands commands;
    private final Expeditions expeditions;
    private final TradeCatalogue catalogue;

    public ItemLocks(JdbcClient jdbc, SequencedCommands commands, Expeditions expeditions, TradeCatalogue catalogue) {
        this.catalogue = catalogue;
        this.jdbc = jdbc;
        this.commands = commands;
        this.expeditions = expeditions;
    }

    public void lock(long account, String itemId, String operationId) {
        change(account, itemId, operationId, true);
    }

    public void unlock(long account, String itemId, String operationId) {
        change(account, itemId, operationId, false);
    }

    private void change(long account, String itemId, String operationId, boolean locking) {
        if (account <= 0 || itemId == null || itemId.isBlank() || itemId.length() > 256
                || operationId == null || operationId.isBlank() || operationId.length() > 128) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "invalid_request", "Invalid item lock request.");
        }
        String action = locking ? "lock" : "unlock";
        commands.withLockedAccount("expedition", account, seq -> {
            var prior = jdbc.sql("SELECT item_id FROM item_lock_events WHERE account_id = ? AND operation_id = ? AND action = ?")
                    .params(account, operationId, action).query(String.class).optional();
            if (prior.isPresent()) {
                if (!prior.get().equals(itemId)) throw conflict("item_lock_key_conflict");
                return null;
            }
            var company = expeditions.detachedCompany(account, seq).tradeCompany(account);
            if (company.inExpedition() || expeditions.cooperativeActive(account) || expeditions.huntActive(account)) throw conflict("expedition_active");
            var inventory = company.inventory();
            var item = inventory.gear().get(itemId);
            if (item == null) throw conflict("item_not_owned");
            if (locking && item.bound()) throw conflict("item_ineligible");
            if (locking ? item.lockedBy() != null : !operationId.equals(item.lockedBy())) {
                throw conflict("item_lock_conflict");
            }
            long occupied = inventory.gear().values().stream().filter(gearItem -> gearItem.equippedMember() == null).count()
                    + inventory.supplies().size();
            if (locking && item.equippedMember() != null && occupied >= company.packSlots()) {
                throw conflict("insufficient_capacity");
            }
            var gear = new LinkedHashMap<>(inventory.gear());
            gear.put(itemId, new TradeInventory.Item(item.template(), item.kind(),
                    locking ? null : item.equippedMember(), item.bound(), locking ? operationId : null));
            append(account, seq, operationId, itemId, action, inventory, gear);
            return null;
        });
    }

    private void append(long account, long seq, String operationId, String itemId, String action,
                        TradeInventory inventory, Map<String,TradeInventory.Item> gear) {
        var updated = new TradeInventory(gear, inventory.supplies(), inventory.issuedRoster(), inventory.observedSettlements());
        String effect = ContentJson.write(Map.of("inventory", updated.snapshot(), "dust_delta", 0));
        jdbc.sql("""
                INSERT INTO item_lock_events (account_id, after_seq, operation_id, item_id, action, effect)
                VALUES (?, ?, ?, ?, ?, ?::jsonb)""")
                .params(account, seq, operationId, itemId, action, effect).update();
    }

    public void redeem(long original, long recipient, String itemId, String lockId) {
        if (original == recipient) {
            unlock(original, itemId, lockId);
            return;
        }
        commands.withLockedAccounts("expedition", original, recipient, (fromSeq, toSeq) -> {
            var from = available(original, fromSeq);
            var to = available(recipient, toSeq);
            var item = from.gear().get(itemId);
            if (item == null || !lockId.equals(item.lockedBy()) || to.gear().containsKey(itemId)) throw conflict("item_lock_conflict");
            long slots = to.gear().values().stream().filter(i -> i.equippedMember() == null).count() + to.supplies().size();
            if (slots >= lunadust.rules.Exploration.MAX_PACK_SLOTS) throw conflict("insufficient_capacity");
            var sent = new LinkedHashMap<>(from.gear());
            sent.remove(itemId);
            append(original,fromSeq,lockId,itemId,"send",from,sent);
            var received = new LinkedHashMap<>(to.gear());
            received.put(itemId,new TradeInventory.Item(item.template(), item.kind(), null, item.bound()));
            append(recipient,toSeq,lockId,itemId,"receive",to,received);
            return null;
        });
    }

    private TradeInventory available(long account, long seq) {
        var company = expeditions.detachedCompany(account, seq).tradeCompany(account);
        if (company.inExpedition() || expeditions.cooperativeActive(account) || expeditions.huntActive(account)) throw conflict("expedition_active");
        return company.inventory();
    }

    public void equip(long account, String itemId, String member) {
        commands.withLockedAccount("expedition", account, seq -> {
            var inventory = available(account,seq);
            var item = inventory.gear().get(itemId);
            if (item == null || item.lockedBy() != null) throw conflict("item_unavailable");
            String role = expeditions.detachedCompany(account,seq).rosterRole(member);
            var spec = catalogue.weapon(item.template());
            if (role == null || spec == null || !((java.util.List<?>) spec.get("classes")).contains("canto1:" + role)) {
                throw conflict("incompatible_weapon");
            }
            if (member.equals(item.equippedMember())) return null;
            var gear = new LinkedHashMap<>(inventory.gear());
            gear.replaceAll((id, old) -> member.equals(old.equippedMember()) && old.kind() == item.kind()
                    ? new TradeInventory.Item(old.template(),old.kind(),null,old.bound()) : old);
            gear.put(itemId, new TradeInventory.Item(item.template(), item.kind(), member, item.bound()));
            long slots = gear.values().stream().filter(i -> i.equippedMember() == null).count() + inventory.supplies().size();
            if (slots > lunadust.rules.Exploration.MAX_PACK_SLOTS) throw conflict("insufficient_capacity");
            append(account, seq, java.util.UUID.randomUUID().toString(), itemId, "equip", inventory, gear);
            return null;
        });
    }

    private static ApiException conflict(String code) {
        return new ApiException(HttpStatus.CONFLICT, code, "Item custody cannot be changed.");
    }
}
