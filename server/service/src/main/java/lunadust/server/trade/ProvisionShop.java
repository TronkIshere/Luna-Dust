package lunadust.server.trade;

import java.util.LinkedHashMap;
import java.util.Map;
import lunadust.content.ContentJson;
import lunadust.runtime.TradeInventory;
import lunadust.server.economy.Ledger;
import lunadust.server.expeditions.Expeditions;
import lunadust.server.persistence.SequencedCommands;
import lunadust.server.web.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

@Service
public class ProvisionShop {
    public static final Map<String, Integer> PRICES = Map.of("ration", 10, "bandage", 15, "lantern_oil", 20);
    private final JdbcClient jdbc;
    private final Ledger ledger;
    private final Expeditions expeditions;
    private final SequencedCommands commands;

    public ProvisionShop(JdbcClient jdbc, Ledger ledger, Expeditions expeditions, SequencedCommands commands) {
        this.jdbc = jdbc;
        this.ledger = ledger;
        this.expeditions = expeditions;
        this.commands = commands;
    }

    public Map<String, Object> catalog(long account) {
        return commands.withLockedAccount("expedition", account, seq -> {
            var inventory = expeditions.detachedCompany(account, seq).tradeCompany(account).inventory();
            long gold = ledger.open("player:gold:" + account, "player", account, "gold");
            var packed = new LinkedHashMap<String, Integer>();
            inventory.supplies().forEach((id, count) -> {
                if (lunadust.rules.ForgeSupplies.carryable(id)) packed.put(id, count);
            });
            return Map.of("prices", PRICES, "stock", packed, "gold", ledger.balance(gold));
        });
    }

    public Map<String, Object> buy(long account, String key, String item, int quantity) {
        Integer price = item == null ? null : PRICES.get(item);
        if (account <= 0 || key == null || key.isBlank() || key.length() > 128 || price == null || quantity < 1 || quantity > 99) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "invalid_request", "Invalid provision purchase.");
        }
        return commands.withLockedAccount("expedition", account, seq -> {
            record Purchase(long id, String item, int quantity, long total) {}
            var prior = jdbc.sql("SELECT id, item_id, quantity, total FROM provision_purchases WHERE account_id = ? AND request_key = ?")
                    .params(account, key).query((row, n) -> new Purchase(row.getLong(1), row.getString(2), row.getInt(3), row.getLong(4))).optional();
            if (prior.isPresent()) {
                var purchase = prior.get();
                if (!purchase.item().equals(item) || purchase.quantity() != quantity) throw conflict("idempotency_key_reused");
                return Map.of("purchase_id", purchase.id(), "item", item, "quantity", quantity, "total", purchase.total());
            }
            var present = jdbc.sql("""
                    SELECT account_id FROM sanctuary_presence WHERE account_id = ?
                    AND seen_at > clock_timestamp() - interval '15 seconds' FOR UPDATE""")
                    .param(account).query(Long.class).optional();
            if (present.isEmpty()) throw conflict("sanctuary_presence_required");
            var company = expeditions.detachedCompany(account, seq).tradeCompany(account);
            if (company.inExpedition() || expeditions.cooperativeActive(account)) throw conflict("expedition_active");
            var inventory = company.inventory();
            long occupied = inventory.gear().values().stream().filter(gear -> gear.equippedMember() == null).count()
                    + inventory.supplies().size();
            if (!inventory.supplies().containsKey(item) && occupied >= company.packSlots()) throw conflict("insufficient_capacity");
            var stock = new LinkedHashMap<>(inventory.supplies());
            try {
                stock.merge(item, quantity, Math::addExact);
            } catch (ArithmeticException overflow) {
                throw conflict("insufficient_capacity");
            }
            var updated = new TradeInventory(inventory.gear(), stock, inventory.issuedRoster(), inventory.observedSettlements());
            long total = (long) price * quantity;
            String effect = ContentJson.write(Map.of("inventory", updated.snapshot(), "dust_delta", 0));
            long id = jdbc.sql("""
                    INSERT INTO provision_purchases (account_id, after_seq, request_key, item_id, quantity, total, effect)
                    VALUES (?, ?, ?, ?, ?, ?, ?::jsonb) RETURNING id""")
                    .params(account, seq, key, item, quantity, total, effect).query(Long.class).single();
            long player = ledger.open("player:gold:" + account, "player", account, "gold");
            long sink = ledger.open("system:gold-sink", "system", null, "gold");
            ledger.post("gold:provision:" + id, "provision purchase", java.util.List.of(new Ledger.Leg(player, -total), new Ledger.Leg(sink, total)));
            return Map.of("purchase_id", id, "item", item, "quantity", quantity, "total", total);
        });
    }

    private static ApiException conflict(String code) {
        return new ApiException(HttpStatus.CONFLICT, code, "The provision purchase cannot be completed.");
    }
}
