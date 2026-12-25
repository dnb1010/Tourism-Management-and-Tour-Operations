package TourSystem.Data;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.channels.OverlappingFileLockException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

/** One JVM per file store. The OS drops the lock if the process exits. */
public final class StoreLease implements AutoCloseable {
    private final FileChannel channel;

    public StoreLease(Path directory) throws IOException {
        Files.createDirectories(directory);
        Path lockFile = directory.toRealPath().resolve(".tourflow.lock");
        channel = FileChannel.open(lockFile, StandardOpenOption.CREATE, StandardOpenOption.WRITE);
        try {
            if (channel.tryLock() != null) return;
        } catch (OverlappingFileLockException busy) {
            // The store is already in use within this JVM.
        } catch (IOException | RuntimeException failure) {
            channel.close();
            throw failure;
        }
        channel.close();
        throw new IOException("Kho dữ liệu đang được máy chủ khác sử dụng: " + directory);
    }

    @Override
    public void close() throws IOException {
        channel.close();
    }
}
