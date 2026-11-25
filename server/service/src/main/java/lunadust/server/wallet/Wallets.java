package lunadust.server.wallet;

import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Map;
import java.util.Optional;
import lunadust.server.audit.AuditLog;
import lunadust.server.web.ApiException;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Wallet linking by signed challenge (#139, ADR-10, E-13): an expiring, single-use message bound to one account, signed
 * with the wallet's Ed25519 key. One active wallet per account and per address; the server never holds a wallet key.
 * Only present with {@code luna.chain.enabled=true}.
 */
@Service
@ConditionalOnProperty(name = "luna.chain.enabled", havingValue = "true")
public class Wallets {

    static final Duration CHALLENGE_TTL = Duration.ofMinutes(5);
    private static final byte[] ED25519_X509_PREFIX = HexFormat.of().parseHex("302a300506032b6570032100");
    private static final String BASE58 = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final JdbcClient jdbc;
    private final TransactionTemplate tx;
    private final AuditLog audit;

    public Wallets(JdbcClient jdbc, TransactionTemplate tx, AuditLog audit) {
        this.jdbc = jdbc;
        this.tx = tx;
        this.audit = audit;
    }

    public record Challenge(String id, String message, Instant expiresAt) {}

    public Challenge challenge(long account) {
        byte[] raw = new byte[16];
        RANDOM.nextBytes(raw);
        String id = Base64.getUrlEncoder().withoutPadding().encodeToString(raw);
        Instant expires = Instant.now().plus(CHALLENGE_TTL);
        String message = "Luna Dust wallet link (devnet simulation)\naccount: " + account + "\nnonce: " + id
                + "\nexpires: " + expires;
        jdbc.sql("INSERT INTO wallet_challenges (id, account_id, message, expires_at) VALUES (?, ?, ?, ?)")
                .params(id, account, message, java.sql.Timestamp.from(expires)).update();
        return new Challenge(id, message, expires);
    }

    /** The message to sign, for the web page that holds only the challenge ID. */
    public String message(String challengeId) {
        return jdbc.sql("SELECT message FROM wallet_challenges WHERE id = ? AND consumed_at IS NULL AND expires_at > now()")
                .param(challengeId).query(String.class).optional()
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "unknown_challenge", "This link request is unknown, used or expired."));
    }

    /** Verifies the signature over the stored message and links the wallet; returns the base58 address. */
    public String link(String challengeId, String publicKeyBase64, String signatureBase64) {
        byte[] key = decode(publicKeyBase64, 32, "public key");
        byte[] signature = decode(signatureBase64, 64, "signature");
        String address = base58(key);
        return tx.execute(s -> {
            record Row(long account, String message, Instant expires, boolean consumed) {}
            Row row = jdbc.sql("SELECT account_id, message, expires_at, consumed_at IS NOT NULL FROM wallet_challenges WHERE id = ? FOR UPDATE")
                    .param(challengeId).query((rs, n) -> new Row(rs.getLong(1), rs.getString(2), rs.getTimestamp(3).toInstant(), rs.getBoolean(4)))
                    .optional().orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "unknown_challenge", "This link request is unknown."));
            if (row.consumed()) {
                throw new ApiException(HttpStatus.CONFLICT, "challenge_used", "This link request was already used.");
            }
            if (row.expires().isBefore(Instant.now())) {
                throw new ApiException(HttpStatus.GONE, "challenge_expired", "This link request has expired.");
            }
            if (!verify(key, row.message().getBytes(StandardCharsets.UTF_8), signature)) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "invalid_signature", "The signature does not match this wallet and message.");
            }
            jdbc.sql("UPDATE wallet_challenges SET consumed_at = now() WHERE id = ?").param(challengeId).update();
            Optional<String> previous = active(row.account());
            if (previous.isPresent() && previous.get().equals(address)) {
                return address;
            }
            jdbc.sql("UPDATE wallet_links SET unlinked_at = now() WHERE account_id = ? AND unlinked_at IS NULL").param(row.account()).update();
            try {
                jdbc.sql("INSERT INTO wallet_links (account_id, address) VALUES (?, ?)").params(row.account(), address).update();
            } catch (DuplicateKeyException e) {
                throw new ApiException(HttpStatus.CONFLICT, "wallet_in_use", "This wallet is linked to another account.");
            }
            audit.record(row.account(), "wallet.linked", "account:" + row.account(), "{\"address\":\"" + address + "\"}");
            return address;
        });
    }

    public Optional<String> active(long account) {
        return jdbc.sql("SELECT address FROM wallet_links WHERE account_id = ? AND unlinked_at IS NULL").param(account)
                .query(String.class).optional();
    }

    public void unlink(long account) {
        int changed = jdbc.sql("UPDATE wallet_links SET unlinked_at = now() WHERE account_id = ? AND unlinked_at IS NULL")
                .param(account).update();
        if (changed == 0) {
            throw new ApiException(HttpStatus.NOT_FOUND, "no_wallet", "No wallet is linked to this account.");
        }
        audit.record(account, "wallet.unlinked", "account:" + account);
    }

    static boolean verify(byte[] publicKey, byte[] message, byte[] signature) {
        try {
            byte[] encoded = new byte[ED25519_X509_PREFIX.length + 32];
            System.arraycopy(ED25519_X509_PREFIX, 0, encoded, 0, ED25519_X509_PREFIX.length);
            System.arraycopy(publicKey, 0, encoded, ED25519_X509_PREFIX.length, 32);
            PublicKey key = KeyFactory.getInstance("Ed25519").generatePublic(new X509EncodedKeySpec(encoded));
            Signature verifier = Signature.getInstance("Ed25519");
            verifier.initVerify(key);
            verifier.update(message);
            return verifier.verify(signature);
        } catch (GeneralSecurityException e) {
            return false;  // a malformed key or signature is simply not a valid signature
        }
    }

    static String base58(byte[] bytes) {
        StringBuilder out = new StringBuilder();
        BigInteger value = new BigInteger(1, bytes);
        BigInteger radix = BigInteger.valueOf(58);
        while (value.signum() > 0) {
            BigInteger[] division = value.divideAndRemainder(radix);
            out.append(BASE58.charAt(division[1].intValue()));
            value = division[0];
        }
        for (int i = 0; i < bytes.length && bytes[i] == 0; i++) {
            out.append('1');
        }
        return out.reverse().toString();
    }

    private static byte[] decode(String base64, int length, String what) {
        byte[] bytes;
        try {
            bytes = Base64.getDecoder().decode(base64 == null ? "" : base64);
        } catch (IllegalArgumentException e) {
            bytes = new byte[0];
        }
        if (bytes.length != length) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "invalid_request", "The " + what + " must be " + length + " bytes in base64.");
        }
        return bytes;
    }

    static Map<String, Object> view(Challenge challenge) {
        return Map.of("challengeId", challenge.id(), "message", challenge.message(), "expiresAt", challenge.expiresAt().toString());
    }
}
