package lunadust.server.chain.solana;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lunadust.content.ContentJson;
import lunadust.server.chain.AssetChain;
import org.p2p.solanaj.core.AccountMeta;
import org.p2p.solanaj.core.PublicKey;
import org.p2p.solanaj.core.TransactionInstruction;

/**
 * Codec for the `luna_assets` program driven by its published IDL (contracts/chain-assets/v1/luna_assets.json):
 * instruction discriminators and account order, event discriminators and Borsh field layouts, and the ADR-13 PDAs.
 */
final class AssetProgram {
    static final PublicKey CORE = new PublicKey("CoREENxT6tW1HoK8ypY1SxRMZTcVPm7R94rH4PZNhX7d");
    private static final HexFormat HEX = HexFormat.of();

    final PublicKey id;
    private final Map<String, byte[]> instructions = new HashMap<>();
    private final Map<String, String> events = new HashMap<>();          // hex discriminator -> event name
    private final Map<String, List<Map<?, ?>>> layouts = new HashMap<>(); // type name -> fields

    AssetProgram(String programId, Path idl) throws java.io.IOException {
        this.id = new PublicKey(programId);
        Map<?, ?> json = (Map<?, ?>) ContentJson.read(Files.readString(idl));
        for (Object o : (List<?>) json.get("instructions")) {
            Map<?, ?> ix = (Map<?, ?>) o;
            instructions.put((String) ix.get("name"), bytes((List<?>) ix.get("discriminator")));
        }
        for (Object o : (List<?>) json.get("events")) {
            Map<?, ?> ev = (Map<?, ?>) o;
            events.put(HEX.formatHex(bytes((List<?>) ev.get("discriminator"))), (String) ev.get("name"));
        }
        for (Object o : (List<?>) json.get("types")) {
            Map<?, ?> type = (Map<?, ?>) o;
            Map<?, ?> body = (Map<?, ?>) type.get("type");
            if ("struct".equals(body.get("kind"))) {
                @SuppressWarnings("unchecked") List<Map<?, ?>> fields = (List<Map<?, ?>>) body.get("fields");
                layouts.put((String) type.get("name"), fields);
            }
        }
    }

    private static byte[] bytes(List<?> values) {
        byte[] out = new byte[values.size()];
        for (int i = 0; i < out.length; i++) out[i] = ((Number) values.get(i)).byteValue();
        return out;
    }

    PublicKey pda(byte[]... seeds) {
        return PublicKey.findProgramAddress(Arrays.asList(seeds), id).getAddress();
    }

    PublicKey config() { return pda(utf8("config")); }
    PublicKey custody() { return pda(utf8("custody")); }
    PublicKey equipment() { return pda(utf8("collection"), utf8("equipment")); }
    PublicKey record(byte[] itemKey) { return pda(utf8("item"), itemKey); }
    PublicKey asset(byte[] itemKey) { return pda(utf8("asset"), itemKey); }

    private static byte[] utf8(String s) { return s.getBytes(StandardCharsets.UTF_8); }

    TransactionInstruction exportItem(PublicKey service, byte[] opId, byte[] itemKey, PublicKey wallet, String name, String uri) {
        var data = start("export_item");
        data.writeBytes(opId);
        data.writeBytes(itemKey);
        string(data, name);
        string(data, uri);
        data.write(0); // historical
        return new TransactionInstruction(id, List.of(new AccountMeta(service, true, true), new AccountMeta(config(), false, false),
                new AccountMeta(record(itemKey), false, true), new AccountMeta(asset(itemKey), false, true),
                new AccountMeta(wallet, false, false), new AccountMeta(custody(), false, false),
                new AccountMeta(equipment(), false, true), new AccountMeta(CORE, false, false),
                new AccountMeta(SolanaChainAdapter.SYSTEM, false, false)), data.toByteArray());
    }

    /** Records a legacy (P9) asset held by a wallet as the item's canonical asset. */
    TransactionInstruction registerLegacy(PublicKey service, byte[] opId, byte[] itemKey, PublicKey asset) {
        var data = start("register_legacy");
        data.writeBytes(opId);
        data.writeBytes(itemKey);
        return new TransactionInstruction(id, List.of(new AccountMeta(service, true, true), new AccountMeta(config(), false, false),
                new AccountMeta(record(itemKey), false, true), new AccountMeta(asset, false, false),
                new AccountMeta(SolanaChainAdapter.SYSTEM, false, false)), data.toByteArray());
    }

    /** {@code asset} is the record's asset: the canonical PDA, or the registered legacy address. */
    TransactionInstruction releaseItem(PublicKey service, byte[] opId, byte[] itemKey, PublicKey asset, PublicKey wallet) {
        var data = start("release_item");
        data.writeBytes(opId);
        return new TransactionInstruction(id, List.of(new AccountMeta(service, true, true), new AccountMeta(config(), false, false),
                new AccountMeta(record(itemKey), false, true), new AccountMeta(asset, false, true),
                new AccountMeta(wallet, false, false), new AccountMeta(custody(), false, false),
                new AccountMeta(equipment(), false, false), new AccountMeta(CORE, false, false)), data.toByteArray());
    }

    TransactionInstruction returnItem(PublicKey holder, byte[] opId, byte[] itemKey, PublicKey asset, byte[] destCommitment) {
        var data = start("return_item");
        data.writeBytes(opId);
        data.writeBytes(destCommitment);
        return new TransactionInstruction(id, List.of(new AccountMeta(holder, true, true), new AccountMeta(config(), false, false),
                new AccountMeta(record(itemKey), false, true), new AccountMeta(asset, false, true),
                new AccountMeta(custody(), false, false), new AccountMeta(equipment(), false, false),
                new AccountMeta(CORE, false, false)), data.toByteArray());
    }

    private ByteArrayOutputStream start(String instruction) {
        var data = new ByteArrayOutputStream();
        data.writeBytes(instructions.get(instruction));
        return data;
    }

    private static void string(ByteArrayOutputStream out, String value) {
        byte[] b = utf8(value);
        out.writeBytes(ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(b.length).array());
        out.writeBytes(b);
    }

    /**
     * Events emitted while this program is the executing program (an invoke stack over the log lines), so a log written
     * by another program in the same transaction is never taken as a receipt.
     */
    List<AssetChain.Event> events(String signature, long slot, List<?> logs) {
        var stack = new ArrayDeque<String>();
        var out = new ArrayList<AssetChain.Event>();
        String self = id.toBase58();
        for (Object o : logs) {
            String line = String.valueOf(o);
            if (line.startsWith("Program ") && line.contains(" invoke [")) {
                stack.push(line.substring(8, line.indexOf(' ', 8)));
            } else if (line.startsWith("Program ") && (line.endsWith(" success") || line.contains(" failed"))) {
                if (!stack.isEmpty()) stack.pop();
            } else if (line.startsWith("Program data: ") && self.equals(stack.peek())) {
                byte[] raw = Base64.getDecoder().decode(line.substring(14).trim());
                if (raw.length < 8) continue;
                String name = events.get(HEX.formatHex(raw, 0, 8));
                if (name == null) continue;
                out.add(new AssetChain.Event(signature, out.size(), slot, name, decode(name, ByteBuffer.wrap(raw, 8, raw.length - 8).order(ByteOrder.LITTLE_ENDIAN))));
            }
        }
        return out;
    }

    private Map<String, String> decode(String type, ByteBuffer in) {
        var fields = new LinkedHashMap<String, String>();
        for (Map<?, ?> field : layouts.getOrDefault(type, List.of())) {
            Object t = field.get("type");
            String value;
            if (t instanceof String s) {
                value = switch (s) {
                    case "u8", "bool" -> Integer.toString(in.get() & 0xff);
                    case "u16" -> Integer.toString(in.getShort() & 0xffff);
                    case "u32" -> Long.toString(in.getInt() & 0xffffffffL);
                    case "u64" -> Long.toUnsignedString(in.getLong());
                    case "i64" -> Long.toString(in.getLong());
                    case "pubkey" -> { byte[] k = new byte[32]; in.get(k); yield new PublicKey(k).toBase58(); }
                    default -> throw new IllegalStateException("Unsupported IDL type " + s);
                };
            } else if (t instanceof Map<?, ?> m && m.get("array") instanceof List<?> array) {
                byte[] b = new byte[((Number) array.get(1)).intValue()];
                in.get(b);
                value = HEX.formatHex(b);
            } else if (t instanceof Map<?, ?> m && m.containsKey("defined")) {
                value = Integer.toString(in.get() & 0xff); // fieldless enums only
            } else {
                throw new IllegalStateException("Unsupported IDL type " + t);
            }
            fields.put((String) field.get("name"), value);
        }
        return fields;
    }
}
