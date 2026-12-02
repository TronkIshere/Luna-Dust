package lunadust.server.forge;

import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.MessageDigest;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import lunadust.content.ContentJson;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Luna-Dust attestations for integrations (P13 §6.4): Ed25519 over the exact payload string, which travels with the
 * signature so verifiers never re-serialize JSON. See contracts/ecosystem/v1.
 */
@Service
public class Attestations {
    private static final Logger LOG = LoggerFactory.getLogger(Attestations.class);
    private final PrivateKey signer;
    private final PublicKey verifier;
    private final String publicKey;
    private final String keyId;

    Attestations(@Value("${luna.attestation.private-key:}") String pkcs8,
                 @Value("${luna.attestation.public-key:}") String spki) throws Exception {
        KeyPair pair;
        if (pkcs8.isBlank()) {
            // shortcut: an unset key gets a per-process key, so old signatures stop verifying after a restart; set both keys for a shared devnet.
            LOG.warn("luna.attestation.private-key is not set; signing with a temporary key.");
            pair = KeyPairGenerator.getInstance("Ed25519").generateKeyPair();
        } else {
            var factory = KeyFactory.getInstance("Ed25519");
            pair = new KeyPair(factory.generatePublic(new X509EncodedKeySpec(Base64.getDecoder().decode(spki))),
                    factory.generatePrivate(new PKCS8EncodedKeySpec(Base64.getDecoder().decode(pkcs8))));
        }
        signer = pair.getPrivate();
        verifier = pair.getPublic();
        byte[] encoded = verifier.getEncoded();
        publicKey = Base64.getEncoder().encodeToString(encoded);
        keyId = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(encoded)).substring(0, 16);
        if (!verify(sign("self_check", Map.of()))) throw new IllegalStateException("Attestation keys do not match.");
    }

    public Map<String, Object> key() {
        return Map.of("alg", "Ed25519", "key_id", keyId, "public_key_spki", publicKey);
    }

    /** Signs {@code {"schema": "luna-ecosystem-v1", "type": type, ...body}} serialized with sorted keys. */
    public Map<String, Object> sign(String type, Map<String, ?> body) {
        var payload = new TreeMap<String, Object>(body);
        payload.put("schema", "luna-ecosystem-v1");
        payload.put("type", type);
        String text = ContentJson.write(sorted(payload));
        try {
            var signature = Signature.getInstance("Ed25519");
            signature.initSign(signer);
            signature.update(text.getBytes(StandardCharsets.UTF_8));
            return Map.of("alg", "Ed25519", "key_id", keyId, "payload", text,
                    "signature", Base64.getEncoder().encodeToString(signature.sign()));
        } catch (java.security.GeneralSecurityException e) {
            throw new IllegalStateException("Attestation signing failed", e);
        }
    }

    boolean verify(Map<String, Object> envelope) {
        try {
            var signature = Signature.getInstance("Ed25519");
            signature.initVerify(verifier);
            signature.update(((String) envelope.get("payload")).getBytes(StandardCharsets.UTF_8));
            return signature.verify(Base64.getDecoder().decode((String) envelope.get("signature")));
        } catch (java.security.GeneralSecurityException | IllegalArgumentException e) {
            return false;
        }
    }

    private static Object sorted(Object value) {
        if (value instanceof Map<?, ?> map) {
            var copy = new TreeMap<String, Object>();
            map.forEach((k, v) -> copy.put((String) k, sorted(v)));
            return copy;
        }
        if (value instanceof List<?> list) return list.stream().map(Attestations::sorted).toList();
        return value;
    }
}
