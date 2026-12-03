package lunadust.server.trade;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lunadust.content.ContentJson;
import lunadust.server.chain.BlockchainPort;
import lunadust.server.chain.ChainOutbox;
import lunadust.server.chain.WeaponChain;
import lunadust.server.expeditions.Expeditions;
import lunadust.server.persistence.SequencedCommands;
import lunadust.server.wallet.Wallets;
import lunadust.server.web.ApiException;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
@ConditionalOnProperty(name = "luna.chain.enabled", havingValue = "true")
@ConditionalOnProperty(name = "luna.chain.adapter", havingValue = "solana")
@ConditionalOnProperty(name = "luna.market.bridge-enabled", havingValue = "false", matchIfMissing = true)
public class WeaponBridge {
    record Weapon(UUID id, long account, String item, String asset, String issuer, String owner, Long depositedTo) {}
    record Listing(UUID id, UUID withdrawal, String seller, long price, String buyer, String signature, boolean cancelled) {}
    private final JdbcClient db;
    private final TransactionTemplate tx;
    private final SequencedCommands commands;
    private final Expeditions expeditions;
    private final Wallets wallets;
    private final ItemLocks locks;
    private final TradeCatalogue catalogue;
    private final ChainOutbox outbox;
    private final WeaponChain chain;

    WeaponBridge(JdbcClient db, TransactionTemplate tx, SequencedCommands commands, Expeditions expeditions,
                 Wallets wallets, ItemLocks locks, TradeCatalogue catalogue, ChainOutbox outbox, WeaponChain chain) {
        this.db = db;
        this.tx = tx;
        this.commands = commands;
        this.expeditions = expeditions;
        this.wallets = wallets;
        this.locks = locks;
        this.catalogue = catalogue;
        this.outbox = outbox;
        this.chain = chain;
    }

    /** P14 MIG-01 cutover: false freezes new legacy writes; finalized deposits, sales and conversions stay recoverable. */
    @org.springframework.beans.factory.annotation.Value("${luna.chain.legacy-writes:true}")
    boolean legacyWrites = true;

    private void requireLegacyWrites() { if (!legacyWrites) throw conflict("bridge_migrating"); }

    Map<String,Object> withdraw(long account, String key, String itemId) {
        if (!outbox.enabled()) throw conflict("simulation_disabled");
        requireLegacyWrites();
        if (key == null || key.isBlank() || key.length() > 128 || itemId == null || itemId.length() > 256) throw conflict("invalid_request");
        return commands.withLockedAccount("expedition",account, seq -> {
            var previous = db.sql("SELECT id FROM weapon_withdrawals WHERE account_id=? AND request_key=?")
                    .params(account,key).query(UUID.class).optional();
            if (previous.isPresent()) {
                var existing = weapon(previous.get(),false);
                if (!existing.item().equals(itemId)) throw conflict("idempotency_key_reused");
                db.sql("""
                        UPDATE chain_outbox SET status='created',attempt_id=NULL,signed_wire=NULL,last_valid_height=NULL,last_error=NULL,updated_at=now()
                        WHERE intent_key=? AND status IN ('failed','expired')""").param("weapon:" + existing.id()).update();
                return withdrawal(existing);
            }
            requireReconciled();
            String wallet = wallet(account);
            var item = expeditions.detachedCompany(account,seq).tradeCompany(account).inventory().gear().get(itemId);
            var spec = item == null ? null : catalogue.weapon(item.template());
            if (spec == null) throw conflict("ineligible_weapon");
            var id = UUID.randomUUID();
            String intent = "weapon:" + id;
            locks.lock(account,itemId,id.toString());
            String asset = chain.assetAddress(intent);
            var attrs = new LinkedHashMap<String,String>();
            for (String stat : List.of("id","slot","rarity","damage","crit","accuracy","speed","classes")) {
                if (spec.containsKey(stat)) attrs.put(stat, spec.get(stat) instanceof String str ? str : ContentJson.write(spec.get(stat)));
            }
            int prior = db.sql("SELECT count(*) FROM weapon_withdrawals WHERE item_id=?").param(itemId).query(Integer.class).single();
            attrs.put("instance",itemId);
            attrs.put("history","withdrawal " + (prior + 1) + " / " + id);
            db.sql("INSERT INTO weapon_withdrawals (id,account_id,request_key,item_id,asset,issuer,expected_owner) VALUES (?,?,?,?,?,?,?)")
                    .params(id,account,key,itemId,asset,wallet,wallet).update();
            outbox.enqueue(intent,BlockchainPort.Kind.WEAPON_MINT,Map.of("asset",asset,"owner",wallet,"template",item.template(),
                    "metadata", ((String) spec.get("id")).substring("canto1:".length()), "attributes",attrs));
            return withdrawal(weapon(id,false));
        });
    }

    Map<String,Object> withdrawal(Weapon weapon) {
        var intent = db.sql("SELECT status,coalesce(attempt_id,'') AS signature FROM chain_outbox WHERE intent_key=?")
                .param("weapon:" + weapon.id()).query().singleRow();
        return Map.of("withdrawal",weapon.id(),"asset",weapon.asset(),"owner",weapon.owner(),"item",weapon.item(),
                "deposited",weapon.depositedTo() != null,"mint",intent);
    }

    List<WeaponChain.Instruction> prepareDeposit(long account, UUID id) {
        requireLegacyWrites();
        var w = weapon(id,false);
        String wallet = wallet(account);
        if (w.depositedTo() != null || !wallet.equals(chain.assetOwner(w.asset()))) throw conflict("wallet_not_holder");
        return chain.depositInstructions(w.asset(),wallet);
    }

    Map<String,Object> deposit(long account, UUID id, String proof) {
        requireSignature(proof);
        requireReconciled();
        String wallet = wallet(account);
        var prior = weapon(id,false);
        if (prior.depositedTo() == null && (!chain.finalized(proof,chain.depositInstructions(prior.asset(),wallet))
                || !chain.depositAddress(prior.asset(),wallet).equals(chain.assetOwner(prior.asset())))) throw conflict("deposit_not_finalized");
        return tx.execute(status -> {
            var w = weapon(id,true);
            if (w.depositedTo() != null) {
                if (w.depositedTo() != account) throw conflict("already_deposited");
                return withdrawal(w);
            }
            locks.redeem(w.account(),account,w.item(),id.toString());
            db.sql("UPDATE weapon_withdrawals SET deposited_to=?, expected_owner=? WHERE id=?")
                    .params(account,chain.depositAddress(w.asset(),wallet),id).update();
            db.sql("UPDATE weapon_listings SET cancelled=true WHERE withdrawal=? AND buyer IS NULL").param(id).update();
            // MIG-01: an imported asset deposited the legacy way is parked for good; its record cannot be released again.
            db.sql("UPDATE chain_assets SET state='quarantine', updated_at=now() WHERE item_id=? AND asset=?").params(w.item(), w.asset()).update();
            return withdrawal(weapon(id,false));
        });
    }

    Listing list(long account, UUID id, long price) {
        requireLegacyWrites();
        checkPrice(price);
        requireReconciled();
        String wallet = wallet(account);
        return tx.execute(status -> {
            var w = weapon(id,true);
            if (w.depositedTo() != null || !wallet.equals(chain.assetOwner(w.asset()))) throw conflict("wallet_not_holder");
            var previous = db.sql("SELECT id FROM weapon_listings WHERE withdrawal=? AND buyer IS NULL AND NOT cancelled")
                    .param(id).query(UUID.class).optional();
            if (previous.isPresent()) {
                var open = listing(previous.get(),false);
                if (open.seller().equals(wallet) && open.price() == price) return open;
                if (open.seller().equals(wallet)) throw conflict("already_listed");
                db.sql("UPDATE weapon_listings SET cancelled=true WHERE id=?").param(open.id()).update();
            }
            UUID market = UUID.randomUUID();
            db.sql("INSERT INTO weapon_listings (id,withdrawal,seller,price) VALUES (?,?,?,?)").params(market,id,wallet,price).update();
            return listing(market,false);
        });
    }

    List<Map<String,Object>> listings() {
        return db.sql("""
                SELECT l.id,l.price,l.seller,w.asset,w.item_id FROM weapon_listings l JOIN weapon_withdrawals w ON w.id=l.withdrawal
                WHERE NOT l.cancelled AND l.buyer IS NULL ORDER BY l.id""").query().listOfRows();
    }

    void cancel(long account, UUID id) {
        if (db.sql("UPDATE weapon_listings SET cancelled=true WHERE id=? AND seller=? AND buyer IS NULL")
                .params(id,wallet(account)).update() == 0) throw conflict("listing_unavailable");
    }

    List<WeaponChain.Instruction> prepareBuy(long account, UUID id) {
        requireLegacyWrites();
        var l = listing(id,false);
        var w = weapon(l.withdrawal(),false);
        if (l.cancelled() || l.buyer() != null || !l.seller().equals(chain.assetOwner(w.asset()))) throw conflict("listing_unavailable");
        return chain.saleInstructions(sale(l,w,wallet(account)));
    }

    Listing confirmBuy(long account, UUID id, String signature) {
        requireSignature(signature);
        String buyer = wallet(account);
        var listed = listing(id,false);
        var w = weapon(listed.withdrawal(),false);
        var sale = sale(listed,w,buyer);
        if (!chain.finalized(signature,chain.saleInstructions(sale))) throw conflict("sale_not_finalized");
        return tx.execute(status -> {
            var current = weapon(listed.withdrawal(),true);
            var l = listing(id,true);
            if (l.buyer() != null) {
                if (!buyer.equals(l.buyer()) || !signature.equals(l.signature())) throw conflict("already_sold");
                return l;
            }
            db.sql("UPDATE weapon_listings SET buyer=?,signature=? WHERE id=?").params(buyer,signature,id).update();
            if (current.depositedTo() == null && buyer.equals(chain.assetOwner(w.asset()))) {
                db.sql("UPDATE weapon_withdrawals SET expected_owner=? WHERE id=?").params(buyer,w.id()).update();
            }
            return listing(id,false);
        });
    }

    private WeaponChain.Sale sale(Listing l, Weapon w, String buyer) {
        if (buyer.equals(l.seller())) throw conflict("self_purchase");
        return new WeaponChain.Sale(l.id().toString(),w.asset(),l.seller(),buyer,w.issuer(),l.price());
    }

    List<WeaponChain.Instruction> prepareConversion(long account,long tld) {
        conversionAmount(tld);
        return chain.conversionInstructions(wallet(account),tld);
    }

    Map<String,Object> convert(long account,long tld,String signature) {
        requireSignature(signature);
        long lamports = conversionAmount(tld);
        String wallet = wallet(account);
        if (!chain.finalized(signature,chain.conversionInstructions(wallet,tld))) throw conflict("burn_not_finalized");
        return tx.execute(status -> {
            int inserted = db.sql("""
                    INSERT INTO devnet_conversions(signature,account_id,wallet,tld,lamports) VALUES (?,?,?,?,?)
                    ON CONFLICT DO NOTHING""").params(signature,account,wallet,tld,lamports).update();
            String intent = "convert:" + signature;
            if (inserted == 1) {
                if (!outbox.enqueue(intent,BlockchainPort.Kind.DEVNET_SOL,Map.of("to",wallet,"amount",lamports))) throw conflict("simulation_disabled");
            }
            if (inserted == 0) {
                db.sql("""
                        UPDATE chain_outbox SET status='created',attempt_id=NULL,signed_wire=NULL,last_valid_height=NULL,last_error=NULL,updated_at=now()
                        WHERE intent_key=? AND status IN ('failed','expired')""").param(intent).update();
            }
            return Map.of("tld",tld,"lamports",lamports,"payout", db.sql("SELECT status,coalesce(attempt_id,'') AS signature FROM chain_outbox WHERE intent_key=?")
                    .param(intent).query().singleRow());
        });
    }

    private static long conversionAmount(long tld) {
        if (tld < 1 || tld > Long.MAX_VALUE / 100000) throw conflict("invalid_amount");
        return tld * 100000;
    }

    /** An open reconciliation problem freezes custody changes until an operator resolves it (P13 §6.1). */
    private void requireReconciled() {
        int open = db.sql("SELECT mismatches FROM chain_reconciliations ORDER BY id DESC LIMIT 1").query(Integer.class).optional().orElse(0);
        if (open > 0) throw conflict("bridge_reconciliation");
    }

    private static void checkPrice(long price) { if (price < 100 || price > 1_000_000_000L) throw conflict("invalid_price"); }
    private static void requireSignature(String proof) {
        if (proof == null || !proof.matches("[1-9A-HJ-NP-Za-km-z]{64,88}")) throw conflict("invalid_signature");
    }
    String wallet(long account) { return wallets.active(account).orElseThrow(() -> conflict("link_wallet_first")); }
    Weapon weapon(UUID id,boolean lock) {
        return db.sql("SELECT id,account_id,item_id,asset,issuer,expected_owner,deposited_to FROM weapon_withdrawals WHERE id=?" + (lock ? " FOR UPDATE" : ""))
                .param(id).query((rs,n) -> new Weapon(id,rs.getLong(2),rs.getString(3),rs.getString(4),rs.getString(5),rs.getString(6),rs.getObject(7,Long.class)))
                .optional().orElseThrow(() -> conflict("unknown_weapon"));
    }
    private Listing listing(UUID id,boolean lock) {
        return db.sql("SELECT withdrawal,seller,price,buyer,signature,cancelled FROM weapon_listings WHERE id=?" + (lock ? " FOR UPDATE" : ""))
                .param(id).query((rs,n) -> new Listing(id,rs.getObject(1,UUID.class),rs.getString(2),rs.getLong(3),rs.getString(4),rs.getString(5),rs.getBoolean(6)))
                .optional().orElseThrow(() -> conflict("unknown_listing"));
    }
    private static ApiException conflict(String code) { return new ApiException(HttpStatus.CONFLICT,code,"Weapon bridge request refused."); }
}
