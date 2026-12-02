package lunadust.server.forge;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lunadust.content.ContentJson;
import lunadust.server.chain.BlockchainPort;
import lunadust.server.chain.ChainOutbox;
import lunadust.server.chain.MarketDustChain;
import lunadust.server.economy.Ledger;
import lunadust.server.persistence.Idempotency;
import lunadust.server.persistence.SequencedCommands;
import lunadust.server.persistence.StoredResponse;
import lunadust.server.wallet.Wallets;
import lunadust.server.web.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

/** Opt-in bridge for the isolated market pilot. The game ledger still owns marketplace settlement. */
@Service
@ConditionalOnProperty(name = "luna.market.bridge-enabled", havingValue = "true")
class MarketDustBridge {
    private static final String CLEARING = "system:market-bridge-clearing";
    private static final String HOLD = "system:market-bridge-hold";
    private static final long MAX_PENDING_PER_PLAYER = 1;

    private final JdbcClient jdbc;
    private final Ledger ledger;
    private final Wallets wallets;
    private final MarketDustChain chain;
    private final ChainOutbox outbox;
    private final SequencedCommands commands;
    private final Idempotency idempotency;
    private final Forge forge;

    MarketDustBridge(JdbcClient jdbc, Ledger ledger, Wallets wallets, MarketDustChain chain, ChainOutbox outbox,
                     SequencedCommands commands, Idempotency idempotency, Forge forge,
                     @Value("${luna.market.enabled:false}") boolean marketEnabled,
                     @Value("${luna.market.bridge-isolated:false}") boolean isolated) {
        if (!marketEnabled || !isolated || !outbox.enabled()) {
            throw new IllegalStateException("Enable the market and outbox in a dedicated test environment before enabling its bridge.");
        }
        this.jdbc = jdbc;
        this.ledger = ledger;
        this.wallets = wallets;
        this.chain = chain;
        this.outbox = outbox;
        this.commands = commands;
        this.idempotency = idempotency;
        this.forge = forge;
    }

    Map<String, Object> reserveReport() {
        chain.verifyMarketMint();
        long reserve = chain.balance(chain.treasury());
        var exposure = jdbc.sql("""
                SELECT coalesce(sum(balance), 0) FROM ledger_accounts
                WHERE currency = 'luna_dust' AND (kind = 'player' OR code IN (?, 'system:materials-market-fees', ?))""")
                .params(HOLD, CraftingOrders.ESCROW).query(BigDecimal.class).single().movePointRight(6);
        return Map.of("reserve_minor", reserve, "liability_minor", exposure.toPlainString(),
                "surplus_minor", BigDecimal.valueOf(reserve).subtract(exposure).toPlainString(),
                "balanced", BigDecimal.valueOf(reserve).compareTo(exposure) >= 0);
    }

    Map<String, Object> history(long account) {
        requireWallet(account);
        return Map.of("transfers", jdbc.sql("""
                SELECT * FROM market_dust_bridge_intents WHERE account_id = ? ORDER BY created_at DESC, id DESC LIMIT 30""")
                .param(account).query(MarketDustBridge::intent).list().stream().map(Intent::view).toList());
    }

    StoredResponse quote(long account, long amount, String key) {
        return idempotency.execute(account, "market-bridge-quote", key, Long.toString(amount), () -> {
            String wallet = requireWallet(account);
            lockReserve();
            if (!Boolean.TRUE.equals(reserveReport().get("balanced"))) throw unbacked();
            long open = jdbc.sql("""
                    SELECT count(*) FROM market_dust_bridge_intents WHERE account_id = ? AND state = 'quoted'
                    AND created_at > clock_timestamp() - interval '1 hour'""").param(account).query(Long.class).single();
            if (open >= 10) throw conflict("market_bridge_quote_limit", "Too many recent quotes.");
            UUID id = UUID.randomUUID();
            var steps = chain.marketDeposit(wallet, amount, depositMemo(id));
            var row = insert(id, account, wallet, "deposit", amount, "quoted", null);
            var view = new LinkedHashMap<>(row.view());
            view.put("instructions", steps.stream().map(step -> Map.of("program", step.program(), "data", step.data(), "accounts",
                    step.accounts().stream().map(meta -> Map.of("address", meta.address(), "signer", meta.signer(),
                            "writable", meta.writable())).toList())).toList());
            return new StoredResponse(201, ContentJson.write(view));
        });
    }

    MarketDustChain.DepositTransaction prepareDeposit(long account, UUID id) {
        Intent row = deposit(account, id);
        if (!row.state().equals("quoted") || row.signature() != null) throw proofUsed();
        return chain.prepareMarketDeposit(row.wallet(), row.amount(), depositMemo(id));
    }

    Map<String, Object> submitDeposit(long account, UUID id, String blockhash, String transaction) {
        Intent bound = commands.withLockedAccount("expedition", account, seq -> {
            Intent row = deposit(account, id);
            requireSanctuary(account, seq);
            String signature;
            try {
                signature = chain.marketDepositSignature(row.wallet(), row.amount(), depositMemo(id), blockhash, transaction);
            } catch (IllegalArgumentException invalid) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "invalid_signature", "The signed transaction does not match this deposit.");
            }
            if (row.signature() != null) {
                if (!row.signature().equals(signature)) throw proofUsed();
                return row;
            }
            return state(id, "quoted", signature);
        });
        if (bound.state().equals("quoted")) chain.broadcastMarketDeposit(transaction, bound.signature());
        return bound.view();
    }

    StoredResponse confirm(long account, UUID id, String signature, String key) {
        return idempotency.execute(account, "market-bridge-deposit", key, id + "/" + signature,
                () -> commands.withLockedAccount("expedition", account, seq -> {
                    String wallet = requireWallet(account);
                    lockReserve();
                    var row = get(account, id);
                    if (!row.direction().equals("deposit") || !row.wallet().equals(wallet)) throw missing();
                    if (row.state().equals("credited") && signature.equals(row.signature())) return saved(row, 200);
                    if (!row.state().equals("quoted") || (row.signature() != null && !signature.equals(row.signature()))) throw proofUsed();
                    requireSanctuary(account, seq);
                    if (jdbc.sql("SELECT EXISTS (SELECT 1 FROM market_dust_bridge_intents WHERE signature = ? AND id <> ?)")
                            .params(signature, id).query(Boolean.class).single()) {
                        throw proofUsed();
                    }
                    if (!chain.marketDepositFinalized(signature, wallet, row.amount(), depositMemo(id))) {
                        throw conflict("market_bridge_unconfirmed", "A matching finalized transfer is required.");
                    }
                    var report = reserveReport();
                    var exposure = new BigDecimal((String) report.get("liability_minor"));
                    if (BigDecimal.valueOf((long) report.get("reserve_minor")).compareTo(exposure.add(BigDecimal.valueOf(row.amount()))) < 0)
                        throw unbacked();
                    move(account, seq, id + ":deposit", clearing(), row.amount());
                    return saved(state(id, "credited", signature), 200);
                }));
    }

    StoredResponse withdraw(long account, long amount, String key) {
        return idempotency.execute(account, "market-bridge-withdraw", key, Long.toString(amount),
                () -> commands.withLockedAccount("expedition", account, seq -> {
                    String wallet = requireWallet(account);
                    requireSanctuary(account, seq);
                    lockReserve();
                    if (!Boolean.TRUE.equals(reserveReport().get("balanced"))) throw unbacked();
                    long pending = jdbc.sql("""
                            SELECT count(*) FROM market_dust_bridge_intents WHERE account_id = ? AND state = 'held'""")
                            .param(account).query(Long.class).single();
                    if (pending >= MAX_PENDING_PER_PLAYER) throw conflict("market_bridge_pending", "A withdrawal is already pending.");
                    UUID id = UUID.randomUUID();
                    move(account, seq, id + ":hold", held(), -amount);
                    String out = "market-ld:" + id;
                    if (!outbox.enqueue(out, BlockchainPort.Kind.TRANSFER, Map.of("to", wallet, "amount", amount))) {
                        throw new IllegalStateException("Market withdrawal outbox key already exists or is disabled.");
                    }
                    return saved(insert(id, account, wallet, "withdraw", amount, "held", out), 202);
                }));
    }

    @Scheduled(fixedDelayString = "${luna.market.bridge-settle-ms:5000}", initialDelayString = "${luna.market.bridge-settle-ms:5000}")
    void settleWithdrawals() {
        var ready = jdbc.sql("""
                SELECT intent.* FROM market_dust_bridge_intents intent JOIN chain_outbox outbox ON intent.outbox_key = outbox.intent_key
                WHERE intent.state = 'held' AND outbox.status IN ('finalized', 'failed', 'expired')
                ORDER BY intent.created_at LIMIT 100""")
                .query(MarketDustBridge::intent).list();
        for (var pending : ready) {
            commands.withLockedAccount("expedition", pending.account(), seq -> {
                lockReserve();
                var row = get(pending.account(), pending.id());
                if (!row.state().equals("held")) return null;
                var observed = jdbc.sql("SELECT status, attempt_id FROM chain_outbox WHERE intent_key = ?")
                        .param(row.outbox()).query((rs, index) -> new Outcome(rs.getString(1), rs.getString(2))).single();
                if (observed.status().equals("finalized")) {
                    ledger.postMinorDust("market-bridge:" + row.id() + ":paid", "Market test withdrawal finalized",
                            List.of(new Ledger.Leg(held(), -row.amount()), new Ledger.Leg(clearing(), row.amount())));
                    state(row.id(), "paid", observed.signature());
                } else if (List.of("failed", "expired").contains(observed.status()) && forge.marketAvailable(row.account(), seq)) {
                    move(row.account(), seq, row.id() + ":refund", held(), row.amount());
                    state(row.id(), "refunded", null);
                }
                return null;
            });
        }
    }

    private void move(long account, long seq, String event, long counterparty, long amount) {
        long player = ledger.open("player:" + account, "player", account);
        long before = ledger.balance(player);
        ledger.postMinorDust("market-bridge:" + event, "Market test LD transfer",
                List.of(new Ledger.Leg(player, amount), new Ledger.Leg(counterparty, -amount)));
        forge.bridgeDust(account, seq, event, ledger.balance(player) - before);
    }

    private String requireWallet(long account) {
        boolean invited = jdbc.sql("SELECT EXISTS (SELECT 1 FROM market_dust_bridge_accounts WHERE account_id = ?)")
                .param(account).query(Boolean.class).single();
        if (!invited) throw missing();
        return wallets.active(account).filter(address -> !address.equals(chain.treasury()))
                .orElseThrow(() -> conflict("market_bridge_wallet_required", "Link a test wallet first."));
    }

    private void requireSanctuary(long account, long seq) {
        if (!forge.marketAvailable(account, seq)) throw conflict("expedition_active", "Return to Sanctuary first.");
    }

    private void lockReserve() {
        jdbc.sql("SELECT id FROM market_dust_bridge_control FOR UPDATE").query(Boolean.class).single();
    }

    private long held() { return ledger.open(HOLD, "system", null); }
    private long clearing() { return ledger.open(CLEARING, "system", null); }

    private Intent insert(UUID id, long account, String wallet, String direction, long amount, String state, String out) {
        return jdbc.sql("""
                INSERT INTO market_dust_bridge_intents (id, account_id, wallet, direction, amount_minor, state, outbox_key)
                VALUES (?, ?, ?, ?, ?, ?, ?) RETURNING *""")
                .params(id, account, wallet, direction, amount, state, out).query(MarketDustBridge::intent).single();
    }

    private Intent get(long account, UUID id) {
        return jdbc.sql("SELECT * FROM market_dust_bridge_intents WHERE account_id = ? AND id = ?")
                .params(account, id).query(MarketDustBridge::intent).optional().orElseThrow(MarketDustBridge::missing);
    }

    private Intent deposit(long account, UUID id) {
        String wallet = requireWallet(account);
        Intent row = get(account, id);
        if (!row.direction().equals("deposit") || !row.wallet().equals(wallet)) throw missing();
        return row;
    }

    private Intent state(UUID id, String state, String signature) {
        return jdbc.sql("UPDATE market_dust_bridge_intents SET state = ?, signature = ? WHERE id = ? RETURNING *")
                .params(state, signature, id).query(MarketDustBridge::intent).single();
    }

    private static Intent intent(ResultSet row, int ignored) throws SQLException {
        return new Intent(row.getObject("id", UUID.class), row.getLong("account_id"), row.getString("wallet"),
                row.getString("direction"), row.getLong("amount_minor"), row.getString("state"), row.getString("signature"),
                row.getString("outbox_key"));
    }

    private static StoredResponse saved(Intent row, int status) { return new StoredResponse(status, ContentJson.write(row.view())); }
    private static ApiException unbacked() { return conflict("market_bridge_reconciliation", "The test reserve is below its recorded obligations."); }
    private static ApiException missing() { return new ApiException(HttpStatus.NOT_FOUND, "market_bridge_missing", "No such test transfer or access."); }
    private static ApiException proofUsed() { return conflict("market_bridge_proof_used", "A signature is already recorded for this deposit."); }
    private static String depositMemo(UUID id) { return "LunaDust/market/deposit/" + id; }
    private static ApiException conflict(String code, String text) { return new ApiException(HttpStatus.CONFLICT, code, text); }

    private record Outcome(String status, String signature) {}
    private record Intent(UUID id, long account, String wallet, String direction, long amount, String state, String signature, String outbox) {
        Map<String, Object> view() {
            var result = new LinkedHashMap<String, Object>(Map.of("id", id.toString(), "direction", direction,
                    "wallet", wallet, "amount_minor", amount, "state", state));
            if (signature != null) result.put("signature", signature);
            return result;
        }
    }
}
