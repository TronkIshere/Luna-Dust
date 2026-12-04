package org.teavm.classlib.java.nio.channels;

/** java.nio.channels.FileLock for TeaVM: the lock that {@link TFileChannel#lock()} returns, released by close. */
public class TFileLock implements AutoCloseable {
    @Override
    public void close() {
    }
}
