package lunadust.runtime;

import lunadust.content.ContentJson;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Durable local receipts. An expedition ID is settled at most once, including after a restart. */
final class LocalSettlement {
    private final Path file;
    private final Map<String, Map<String, Object>> memory = new LinkedHashMap<>();

    LocalSettlement(Path file) { this.file = file; }

    synchronized Map<String, Object> sanctuary() throws IOException {
        return withReceipts(LocalSettlement::projection);
    }

    synchronized boolean contains(String expedition) throws IOException {
        return withReceipts(receipts -> receipts.containsKey(expedition));
    }

    synchronized void settle(String expedition, Map<String, Object> result) throws IOException {
        withReceipts(receipts -> {
            var existing = receipts.get(expedition);
            if (existing != null) {
                if (!ContentJson.write(existing).equals(ContentJson.write(result))) {
                    throw new IOException("Conflicting settlement receipt for expedition");
                }
                return null;
            }
            receipts.put(expedition, Map.copyOf(result));
            if (file != null) save(receipts);
            return null;
        });
    }

    private <T> T withReceipts(Operation<T> operation) throws IOException {
        if (file == null) return operation.apply(memory);
        var lock = file.resolveSibling(file.getFileName() + ".lock");
        try (var channel = FileChannel.open(lock, StandardOpenOption.CREATE, StandardOpenOption.WRITE);
             var locked = channel.lock()) {
            return operation.apply(read());
        } catch (java.nio.channels.OverlappingFileLockException busy) {
            throw new IOException("Local settlement is in use", busy);
        }
    }

    private Map<String, Map<String, Object>> read() throws IOException {
        var receipts = new LinkedHashMap<String, Map<String, Object>>();
        if (Files.notExists(file)) return receipts;
        try {
            if (!(ContentJson.read(Files.readString(file)) instanceof Map<?, ?> document)
                    || !"p3-local-settlement-v1".equals(document.get("format"))
                    || !(document.get("receipts") instanceof List<?> stored)) {
                throw new IllegalArgumentException("Invalid local settlement format");
            }
            for (var entry : stored) {
                if (!(entry instanceof Map<?, ?> record) || !(record.get("id") instanceof String id)
                        || !(record.get("result") instanceof Map<?, ?> receipt)
                        || !(receipt.get("dust_awarded") instanceof Long dust) || dust < 0 || dust > 24
                        || receipts.containsKey(id)) {
                    throw new IllegalArgumentException("Invalid local settlement receipt");
                }
                var row = new TreeMap<String, Object>();
                receipt.forEach((key, value) -> row.put((String) key, value));
                receipts.put(id, Map.copyOf(row));
            }
            return receipts;
        } catch (RuntimeException invalid) {
            throw new IOException("Invalid local settlement file", invalid);
        }
    }

    private void save(Map<String, Map<String, Object>> receipts) throws IOException {
        Path staged = Files.createTempFile(file.toAbsolutePath().getParent(), "settlement-", ".tmp");
        try {
            var ordered = receipts.entrySet().stream().map(entry ->
                    Map.of("id", entry.getKey(), "result", entry.getValue())).toList();
            byte[] bytes = ContentJson.write(Map.of("format", "p3-local-settlement-v1", "receipts", ordered))
                    .getBytes(StandardCharsets.UTF_8);
            try (var output = FileChannel.open(staged, StandardOpenOption.WRITE)) {
                var data = ByteBuffer.wrap(bytes);
                while (data.hasRemaining()) output.write(data);
                output.force(true);
            }
            Files.move(staged, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(staged);
        }
    }

    private static Map<String, Object> projection(Map<String, Map<String, Object>> receipts) {
        long dust = 0;
        var history = new ArrayList<Map<String, Object>>();
        for (var entry : receipts.entrySet()) {
            var row = new TreeMap<>(entry.getValue());
            row.put("expedition_id", entry.getKey());
            row.put("week", 2 + history.size());
            history.add(Map.copyOf(row));
            dust = Math.addExact(dust, ((Number) row.get("dust_awarded")).longValue());
        }
        return Map.of("type", "sanctuary", "week", 1L + receipts.size(), "dust", dust, "settlements", history);
    }

    @FunctionalInterface
    private interface Operation<T> {
        T apply(Map<String, Map<String, Object>> receipts) throws IOException;
    }
}
