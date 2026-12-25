package TourSystem.Presentation;

import TourSystem.Data.StoreLease;
import java.io.IOException;
import java.net.InetAddress;
import java.nio.file.Files;
import java.nio.file.Path;

/** Standalone regression checks. Uses only an empty, temporary directory. */
public final class SharedStoreTest {
    public static void main(String[] args) throws Exception {
        InetAddress host = InetAddress.getByName("192.168.12.14");
        if (!LanEndpoint.sameSubnet(host, InetAddress.getByName("192.168.15.254"), 21)
                || !LanEndpoint.sameSubnet(host, InetAddress.getByName("192.168.8.1"), 21)
                || LanEndpoint.sameSubnet(host, InetAddress.getByName("192.168.16.1"), 21)
                || LanEndpoint.sameSubnet(host, InetAddress.getByName("192.168.7.254"), 21)
                || LanEndpoint.sameSubnet(host, InetAddress.getByName("::1"), 21)
                || LanEndpoint.sameSubnet(host, host, 0)) {
            throw new AssertionError("LAN subnet checks failed");
        }

        Path root = Files.createTempDirectory("tourflow-store-test-");
        try {
            try (StoreLease first = new StoreLease(root)) {
                try (StoreLease duplicate = new StoreLease(root.resolve("."))) {
                    throw new AssertionError("A second writer acquired the same store");
                } catch (IOException expected) {
                    if (!expected.getMessage().contains("máy chủ khác")) throw expected;
                }
            }
            try (StoreLease reopened = new StoreLease(root)) {
                System.out.println("PASS subnet boundaries, exclusive writer, reopen after release");
            }
        } finally {
            Files.deleteIfExists(root.resolve(".tourflow.lock"));
            Files.deleteIfExists(root);
        }
    }
}
