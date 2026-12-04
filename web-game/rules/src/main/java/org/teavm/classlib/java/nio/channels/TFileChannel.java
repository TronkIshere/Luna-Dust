package org.teavm.classlib.java.nio.channels;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.OpenOption;
import java.nio.file.Path;

/**
 * java.nio.channels.FileChannel for TeaVM, covering only what the rules call: {@code open}, {@code write},
 * {@code force}, {@code lock} and {@code close}. Writes are buffered and land in TeaVM's in-memory file system on
 * close. Locks are no-ops: one Worker owns the save, and the page holds a Web Lock for it (CONVENTIONS.md §6).
 */
public class TFileChannel implements AutoCloseable {
    private final Path path;
    private final ByteArrayOutputStream written = new ByteArrayOutputStream();
    private boolean dirty;

    private TFileChannel(Path path) {
        this.path = path;
    }

    public static TFileChannel open(Path path, OpenOption... options) {
        return new TFileChannel(path);
    }

    public int write(ByteBuffer source) {
        int count = source.remaining();
        byte[] bytes = new byte[count];
        source.get(bytes);
        written.write(bytes, 0, count);
        dirty = true;
        return count;
    }

    public void force(boolean metaData) {
    }

    public TFileLock lock() {
        return new TFileLock();
    }

    @Override
    public void close() throws IOException {
        if (dirty) Files.write(path, written.toByteArray());
    }
}
