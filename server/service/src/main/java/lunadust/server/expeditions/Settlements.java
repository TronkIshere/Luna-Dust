package lunadust.server.expeditions;

import io.micrometer.core.instrument.LongTaskTimer;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import lunadust.content.ContentJson;
import lunadust.runtime.HostedCoopExpedition.MineralSource;
import lunadust.server.audit.AuditLog;
import lunadust.server.chain.BlockchainPort;
import lunadust.server.chain.ChainOutbox;
import lunadust.server.economy.Ledger;
import lunadust.server.forge.MaterialLots;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Projects an authoritative expedition receipt (GDD §9, computed by the rules) into persistent records (#91):
 * the settlement row, Luna Dust through the ledger, Chronicle death entries and item burns. It runs inside the
 * transaction of the command that ended the run, so a crash at any step rolls back every step and the retry of the
 * same seq produces the same final state. Each record is keyed by (account, expedition), so it is written at most once.
 */
@Service
public class Settlements {

    /** Test hook for failure injection: throws after the named step. Production leaves it null. */
    interface Faults {
        void after(String step);
    }

    static final List<String> STEPS = List.of("ledger", "chain", "chronicle", "burns", "settlement", "audit");
    static final String EMISSION = "system:luna-dust-emission";
    static final String SINK = "system:luna-dust-sink";

    private final JdbcClient jdbc;
    private final Ledger ledger;
    private final AuditLog audit;
    private final ChainOutbox chain;
    private final MaterialLots materialLots;
    private final CharacterLegacy legacy;
    private final lunadust.server.sanctuary.QuestContracts contracts;
    private final boolean marketBridge;
    private final LongTaskTimer pending;
    Faults faults = step -> { };

    public Settlements(JdbcClient jdbc, Ledger ledger, AuditLog audit, ChainOutbox chain, MeterRegistry meters,
                       MaterialLots materialLots, CharacterLegacy legacy, lunadust.server.sanctuary.QuestContracts contracts, @Value("${luna.market.bridge-enabled:false}") boolean marketBridge) {
        this.jdbc = jdbc;
        this.ledger = ledger;
        this.audit = audit;
        this.chain = chain;
        this.materialLots = materialLots;
        this.legacy = legacy;
        this.contracts = contracts;
        this.marketBridge = marketBridge;
        this.pending = meters.more().longTaskTimer("luna.settlement.pending");
    }

    /**
     * Keeps the ledger equal to the authority's Sanctuary balance: when a command reply shows the company's dust, the
     * difference from the player's ledger balance is posted against the emission or sink account, keyed by seq.
     * Settlement awards are posted first (keyed by expedition), so a Sanctuary view after them shows no difference.
     * Returns the change posted (0 when there was none).
     */
    public long mirrorDust(long account, long seq, Map<?, ?> reply) {
        if (!(reply.get("view") instanceof Map<?, ?> view) || !"sanctuary".equals(view.get("type"))
                || !(view.get("dust") instanceof Number dust)) {
            return 0;
        }
        long player = ledger.open("player:" + account, "player", account);
        long delta = dust.longValue() - ledger.balance(player);
        if (delta != 0) {
            long system = ledger.open(delta > 0 ? EMISSION : SINK, "system", null);
            ledger.post("dust:" + account + ":" + seq, "sanctuary balance change",
                    List.of(new Ledger.Leg(system, -delta), new Ledger.Leg(player, delta)));
        }
        return delta;
    }

    public void chargeRest(long account, Map<?, ?> request, Map<?, ?> reply) {
        if (!(request.get("command") instanceof Map<?, ?> command) || !"rest".equals(command.get("type"))
                || !"command_result".equals(reply.get("type")) || !(reply.get("view") instanceof Map<?, ?> view)
                || !"gold".equals(view.get("rest_currency"))) return;
        long price = ((Number) view.get("rest_cost")).longValue();
        long player = ledger.open("player:gold:" + account, "player", account, "gold");
        long sink = ledger.open("system:gold-sink", "system", null, "gold");
        ledger.post("gold:rest:" + account + ":" + reply.get("revision"), "Sanctuary rest",
                List.of(new Ledger.Leg(player,-price),new Ledger.Leg(sink,price)));
    }

    /** Settles if {@code reply} ends an expedition (its view carries a settlement receipt); otherwise does nothing. */
    public void project(long account, Map<?, ?> reply) {
        project(account, reply, null, List.of());
    }

    public void project(long account, Map<?, ?> reply, Long coopRun, List<MineralSource> sources) {
        project(account,reply,coopRun,sources,List.of());
    }

    public void project(long account, Map<?, ?> reply, Long coopRun, List<MineralSource> sources,
                        List<lunadust.runtime.CharacterJourney> journeys) {
        project(account,reply,coopRun,sources,journeys,null);
    }

    /** {@code bossAt}: when the run's boss fell, or null. */
    public void project(long account, Map<?, ?> reply, Long coopRun, List<MineralSource> sources,
                        List<lunadust.runtime.CharacterJourney> journeys, java.time.Instant bossAt) {
        if (!(reply.get("view") instanceof Map<?, ?> view) || !(view.get("settlement") instanceof Map<?, ?> receipt)) {
            return;
        }
        if (!TransactionSynchronizationManager.isActualTransactionActive()) {
            throw new IllegalStateException("Settlement requires an active transaction");
        }
        LongTaskTimer.Sample sample = pending.start();
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                sample.stop();
            }
        });
        String expedition = Objects.toString(reply.get("session_id"));
        long dust = ((Number) receipt.get("dust_awarded")).longValue();
        Long tx = null;
        if (dust > 0) {
            long emission = ledger.open(EMISSION, "system", null);
            long player = ledger.open("player:" + account, "player", account);
            tx = ledger.post("settlement:" + account + ":" + expedition, "expedition settlement",
                    List.of(new Ledger.Leg(emission, -dust), new Ledger.Leg(player, dust)));
        }
        faults.after("ledger");
        if (dust > 0 && chain.enabled() && !marketBridge) {
            // ADR-10: the award is mirrored to the linked wallet later; the intent commits with the settlement.
            // Without a linked wallet the award stays in game only.
            jdbc.sql("SELECT address FROM wallet_links WHERE account_id = ? AND unlinked_at IS NULL").param(account)
                    .query(String.class).optional().ifPresent(owner -> chain.enqueue("mint:settlement:" + account + ":" + expedition,
                            BlockchainPort.Kind.MINT, Map.of("account", Long.toString(account), "owner", owner, "amount", dust,
                                    "event", "settlement:" + account + ":" + expedition)));
        }
        faults.after("chain");
        for (Object death : (List<?>) receipt.get("deaths")) {
            Map<?, ?> row = (Map<?, ?>) death;
            jdbc.sql("""
                    INSERT INTO chronicle_entries (account_id, expedition_id, member_id, kind, entry)
                    VALUES (?, ?, ?, 'death', ?::jsonb) ON CONFLICT DO NOTHING""")
                    .params(account, expedition, row.get("member_id"), ContentJson.write(row)).update();
        }
        faults.after("chronicle");
        for (Object burn : (List<?>) receipt.get("burns")) {
            Map<?, ?> row = (Map<?, ?>) burn;
            jdbc.sql("""
                    INSERT INTO item_burns (account_id, expedition_id, item_id, template_id, source, quantity, member_id)
                    VALUES (?, ?, ?, ?, ?, ?, ?) ON CONFLICT DO NOTHING""")
                    .params(account, expedition, row.get("item_id"), row.get("item"), row.get("source"),
                            ((Number) row.get("quantity")).intValue(), row.get("member_id")).update();
        }
        faults.after("burns");
        var inserted = jdbc.sql("""
                INSERT INTO settlements (account_id, expedition_id, ending, dust_awarded, ledger_tx, receipt, settled_at)
                VALUES (?, ?, ?, ?, ?, ?::jsonb, clock_timestamp()) ON CONFLICT DO NOTHING RETURNING settled_at""")
                .params(account, expedition, receipt.get("ending"), dust, tx, ContentJson.write(receipt))
                .query(OffsetDateTime.class).optional();
        if (inserted.isPresent()) {
            legacy.record(account, expedition, journeys);
            if (List.of("full_extraction", "partial_extraction").contains(receipt.get("ending"))
                    && receipt.get("returned_pack") instanceof List<?> pack) {
                materialLots.extracted(account, expedition, inserted.get(), pack, coopRun, sources);
            }
            long gold = receipt.get("gold_awarded") instanceof Number award ? award.longValue() : switch (Objects.toString(receipt.get("ending"))) {
                case "full_extraction" -> 100;
                case "partial_extraction" -> 40;
                default -> 0;
            };
            gold += contracts.resolve(account,expedition,Objects.toString(receipt.get("ending")),journeys);
            if ("full_extraction".equals(receipt.get("ending"))) gold += contracts.outbreakBonus(account,expedition,bossAt);
            if (gold > 0) {
                long source = ledger.open("system:gold-emission", "system", null, "gold");
                long player = ledger.open("player:gold:" + account, "player", account, "gold");
                long goldTx = ledger.post("gold:settlement:" + account + ":" + expedition, "expedition gold reward",
                        List.of(new Ledger.Leg(source, -gold), new Ledger.Leg(player, gold)));
                jdbc.sql("INSERT INTO gold_expedition_awards (account_id, expedition_id, amount, ledger_tx) VALUES (?, ?, ?, ?)")
                        .params(account, expedition, gold, goldTx).update();
            }
        }
        faults.after("settlement");
        if (inserted.isPresent()) {
            audit.record(account, "expedition.settled", "expedition:" + expedition,
                    "{\"ending\":\"" + receipt.get("ending") + "\",\"dust\":" + dust + "}");
        }
        faults.after("audit");
    }
}
