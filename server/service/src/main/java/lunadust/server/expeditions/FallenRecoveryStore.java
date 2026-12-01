package lunadust.server.expeditions;

import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lunadust.content.ContentJson;
import lunadust.runtime.FallenGear;
import lunadust.runtime.ForgeWear;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import lunadust.server.web.ApiException;

/** All state transitions and their accounting evidence share the origin or claim transaction. */
@Component
public class FallenRecoveryStore {
    record Contract(long id, String expedition, int version, int seed, String scenario, String difficulty,
                    Map<?, ?> layout, OffsetDateTime expiry, String room) {}
    record Item(String id, String template, String kind, String member, String room, String state, ForgeWear wear) {
        Item(String id, String template, String kind, String member, String room, String state) {
            this(id, template, kind, member, room, state, null);
        }
    }
    private record Burn(long contract, long account, String expedition, String id, String template, String member) {}

    private final JdbcClient jdbc;

    FallenRecoveryStore(JdbcClient jdbc) { this.jdbc = jdbc; }

    public long open(long account, String expedition, Long coop, int version, FallenGear.Origin origin) {
        long contract = jdbc.sql("""
                INSERT INTO fallen_recovery_contracts
                    (account_id, expedition_id, coop_expedition_id, pack_version, seed, scenario, difficulty, modifier, layout, expires_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?::jsonb, ?::jsonb,
                    CASE WHEN ?::bigint IS NULL THEN clock_timestamp() + interval '60 minutes' ELSE NULL END)
                ON CONFLICT (account_id, expedition_id, coop_expedition_id) DO UPDATE SET layout = excluded.layout RETURNING id""")
                .param(account).param(expedition).param(coop).param(version).param(origin.seed()).param(origin.scenario())
                .param(origin.difficulty()).param(ContentJson.write(origin.modifier())).param(ContentJson.write(origin.layout()))
                .param(coop).query(Long.class).single();
        for (var item : origin.items()) {
            int inserted = jdbc.sql("""
                    INSERT INTO fallen_recovery_items (contract_id, item_id, template_id, kind, member_id, room_id, gear_condition)
                    VALUES (?, ?, ?, ?, ?, ?, ?::jsonb) ON CONFLICT DO NOTHING""")
                    .params(contract, item.id(), item.template(), item.kind().name(), item.member(), item.room(),
                            ContentJson.write(item.wear() == null ? null : item.wear().snapshot())).update();
            if (inserted == 1) event(contract, item.id(), "fallen", account);
        }
        return contract;
    }

    public void startCoopWindows(long coop) {
        jdbc.sql("""
                UPDATE fallen_recovery_contracts SET expires_at = statement_timestamp() + interval '60 minutes'
                WHERE coop_expedition_id = ? AND expires_at IS NULL""").param(coop).update();
    }

    public void loot(long coop, String expedition, int version, FallenGear.Transfer transfer) {
        long contract = open(transfer.owner(), expedition, coop, version, transfer.origin());
        String item = transfer.item().id();
        if (jdbc.sql("""
                UPDATE fallen_recovery_items SET state = 'looted' WHERE contract_id = ? AND item_id = ? AND state = 'fallen'""")
                .params(contract, item).update() != 1) throw conflict("fallen_gear_unavailable");
        event(contract, item, "looted", transfer.recipient());
    }

    public void settleLoot(long coop, String expedition, long sequence, FallenGear.Transfer transfer, boolean arrived) {
        long contract = jdbc.sql("""
                SELECT id FROM fallen_recovery_contracts WHERE account_id = ? AND expedition_id = ? AND coop_expedition_id = ?""")
                .params(transfer.owner(), expedition, coop).query(Long.class).single();
        var cargo = transfer.item();
        String outcome = arrived ? "recovered" : "burned";
        if (jdbc.sql("UPDATE fallen_recovery_items SET state = ? WHERE contract_id = ? AND item_id = ? AND state = 'looted'")
                .params(outcome, contract, cargo.id()).update() != 1) throw new IllegalStateException("Co-op loot left custody before settlement");
        event(contract, cargo.id(), outcome, transfer.recipient());
        if (arrived) {
            var item = new Item(cargo.id(), cargo.template(), cargo.kind().name(), cargo.member(), cargo.room(), outcome, cargo.wear());
            effect(contract, item, transfer.owner(), transfer.recipient(), sequence);
        } else {
            jdbc.sql("""
                    INSERT INTO item_burns (account_id, expedition_id, item_id, template_id, source, quantity, member_id)
                    VALUES (?, ?, ?, ?, 'recovered_wipe', 1, ?)""").params(transfer.recipient(), expedition,
                            FallenGear.inventoryId(transfer.owner(), cargo.id()), cargo.template(), cargo.member()).update();
        }
    }

    List<Long> available(long account) {
        return jdbc.sql("""
                SELECT c.id FROM fallen_recovery_contracts c WHERE c.account_id = ? AND c.expires_at > clock_timestamp()
                    AND EXISTS (SELECT 1 FROM fallen_recovery_items i WHERE i.contract_id = c.id AND i.state = 'fallen')
                ORDER BY c.expires_at, c.id""").param(account).query(Long.class).list();
    }

    Contract contract(long account, long id, boolean lock) {
        return jdbc.sql("""
                SELECT id, expedition_id, pack_version, seed, scenario, difficulty, layout::text, expires_at, room_id
                FROM fallen_recovery_contracts WHERE account_id = ? AND id = ? AND expires_at IS NOT NULL"""
                + (lock ? " FOR UPDATE" : "")).params(account, id)
                .query((rs, row) -> new Contract(rs.getLong(1), rs.getString(2), rs.getInt(3), rs.getInt(4), rs.getString(5),
                        rs.getString(6), (Map<?, ?>) ContentJson.read(rs.getString(7)), rs.getObject(8, OffsetDateTime.class),
                        rs.getString(9))).optional().orElseThrow(FallenRecoveryStore::missing);
    }

    List<Item> items(long contract) {
        return jdbc.sql("""
                SELECT item_id, template_id, kind, member_id, room_id, state, coalesce(gear_condition::text, 'null') FROM fallen_recovery_items
                WHERE contract_id = ? ORDER BY item_id""").param(contract).query((rs, row) -> new Item(rs.getString(1),
                rs.getString(2), rs.getString(3), rs.getString(4), rs.getString(5), rs.getString(6), ForgeWear.read(ContentJson.read(rs.getString(7))))).list();
    }

    long remaining(long id) {
        return jdbc.sql("""
                SELECT greatest(0, ceil(extract(epoch FROM expires_at - clock_timestamp()) * 1000)::bigint)
                FROM fallen_recovery_contracts WHERE id = ?""").param(id).query(Long.class).single();
    }

    void enter(long id, String room) {
        int updated = jdbc.sql("""
                UPDATE fallen_recovery_contracts SET room_id = ? WHERE id = ? AND expires_at > clock_timestamp()""")
                .params(room, id).update();
        if (updated != 1) throw conflict("recovery_expired");
    }

    Item recover(Contract contract, long account, long sequence, String id) {
        var item = lockItem(contract.id(), id);
        var now = jdbc.sql("SELECT clock_timestamp()").query(OffsetDateTime.class).single();
        return recover(contract, account, sequence, item, now);
    }

    Item recover(Contract contract, long account, long sequence, String id, OffsetDateTime now) {
        return recover(contract, account, sequence, lockItem(contract.id(), id), now);
    }

    private Item lockItem(long contract, String id) {
        return jdbc.sql("""
                SELECT item_id, template_id, kind, member_id, room_id, state, coalesce(gear_condition::text, 'null') FROM fallen_recovery_items
                WHERE contract_id = ? AND item_id = ? FOR UPDATE""").params(contract, id).query((rs, row) -> new Item(rs.getString(1),
                rs.getString(2), rs.getString(3), rs.getString(4), rs.getString(5), rs.getString(6), ForgeWear.read(ContentJson.read(rs.getString(7)))))
                .optional().orElseThrow(FallenRecoveryStore::missing);
    }

    private Item recover(Contract contract, long account, long sequence, Item item, OffsetDateTime now) {
        if (item.state().equals("recovered")) {
            boolean mine = jdbc.sql("""
                    SELECT EXISTS (SELECT 1 FROM fallen_recovery_effects WHERE contract_id = ? AND item_id = ? AND account_id = ?)""")
                    .params(contract.id(), item.id(), account).query(Boolean.class).single();
            if (mine) return item;
            throw conflict("fallen_gear_unavailable");
        }
        if (!item.room().equals(contract.room())) throw conflict("recovery_wrong_room");
        int updated = jdbc.sql("""
                UPDATE fallen_recovery_items i SET state = 'recovered'
                FROM fallen_recovery_contracts c WHERE i.contract_id = c.id AND i.contract_id = ? AND i.item_id = ?
                    AND i.state = 'fallen' AND c.expires_at > ?""").params(contract.id(), item.id(), now).update();
        if (updated != 1) throw conflict(!now.isBefore(contract.expiry()) ? "recovery_expired" : "fallen_gear_unavailable");
        event(contract.id(), item.id(), "recovered", account);
        effect(contract.id(), item, account, account, sequence);
        return item;
    }

    private void event(long contract, String item, String state, Long account) {
        jdbc.sql("INSERT INTO fallen_recovery_events (contract_id, item_id, state, account_id) VALUES (?, ?, ?, ?)")
                .param(contract).param(item).param(state).param(account).update();
    }

    private void effect(long contract, Item item, long owner, long recipient, long sequence) {
        String inventoryId = FallenGear.inventoryId(owner, item.id());
        var effect = new java.util.HashMap<String, Object>(Map.of("id", inventoryId, "template", item.template(), "kind", item.kind()));
        if (item.wear() != null) effect.put("wear", item.wear().recovered().snapshot());
        jdbc.sql("""
                INSERT INTO fallen_recovery_effects (contract_id, item_id, account_id, after_seq, effect)
                VALUES (?, ?, ?, ?, ?::jsonb)""").params(contract, item.id(), recipient, sequence, ContentJson.write(effect)).update();
    }

    @Scheduled(fixedDelay = 5000)
    @Transactional
    public void expireDue() {
        var burns = jdbc.sql("""
                UPDATE fallen_recovery_items i SET state = 'burned' FROM fallen_recovery_contracts c
                WHERE i.contract_id = c.id AND i.state = 'fallen' AND c.expires_at <= clock_timestamp()
                RETURNING c.id, c.account_id, c.expedition_id, i.item_id, i.template_id, i.member_id""")
                .query((rs, row) -> new Burn(rs.getLong(1), rs.getLong(2), rs.getString(3), rs.getString(4), rs.getString(5), rs.getString(6))).list();
        for (var burn : burns) {
            jdbc.sql("""
                    INSERT INTO item_burns (account_id, expedition_id, item_id, template_id, source, quantity, member_id)
                    VALUES (?, ?, ?, ?, 'fallen', 1, ?)""").params(burn.account(), burn.expedition(), burn.id(), burn.template(), burn.member()).update();
            event(burn.contract(), burn.id(), "burned", null);
        }
    }

    static Map<String, Object> showItem(Item item) {
        var view = new LinkedHashMap<String, Object>();
        view.put("id", item.id());
        view.put("template_id", item.template());
        view.put("member_id", item.member());
        view.put("room_id", item.room());
        view.put("state", item.state());
        return Map.copyOf(view);
    }

    static ApiException conflict(String code) {
        return new ApiException(HttpStatus.CONFLICT, code, "The recovery action is unavailable.");
    }

    static ApiException missing() {
        return new ApiException(HttpStatus.NOT_FOUND, "recovery_unavailable", "The recovery contract or item is unavailable.");
    }
}
