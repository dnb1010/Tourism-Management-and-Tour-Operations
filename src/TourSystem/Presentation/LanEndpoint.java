package TourSystem.Presentation;

import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpsConfigurator;
import com.sun.net.httpserver.HttpsServer;

import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import java.io.IOException;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.util.Arrays;
import java.util.concurrent.Executor;

/** Optional second listener. Both listeners use the same handlers, session registry and data. */
final class LanEndpoint {
    private LanEndpoint() {}

    static HttpsServer create(String host, int port, int prefix, Path keyFile, Path passwordFile,
                              Executor executor, HttpHandler handler) throws IOException {
        InetAddress local = InetAddress.getByName(host);
        if (!(local instanceof Inet4Address) || !local.isSiteLocalAddress()
                || !local.getHostAddress().equals(host) || port < 1 || port > 65535) {
            throw new IOException("Cần địa chỉ IPv4 LAN cụ thể và cổng HTTPS hợp lệ.");
        }
        NetworkInterface nic = NetworkInterface.getByInetAddress(local);
        if (nic == null || !nic.isUp() || prefix < 1 || prefix > 32
                || nic.getInterfaceAddresses().stream().noneMatch(a ->
                    a.getAddress().equals(local) && a.getNetworkPrefixLength() == prefix)) {
            throw new IOException("IP hoặc độ dài tiền tố mạng đã thay đổi. Kiểm tra lại cấu hình LAN.");
        }
        SSLContext context = loadContext(keyFile, passwordFile);
        HttpsServer server = HttpsServer.create(new InetSocketAddress(local, port), 0);
        server.setHttpsConfigurator(new HttpsConfigurator(context));
        server.setExecutor(executor);
        server.createContext("/", exchange -> {
            if (!sameSubnet(local, exchange.getRemoteAddress().getAddress(), prefix)) {
                try (exchange) { exchange.sendResponseHeaders(403, -1); }
                return;
            }
            handler.handle(exchange);
        });
        return server;
    }

    static boolean sameSubnet(InetAddress local, InetAddress remote, int prefix) {
        if (!(local instanceof Inet4Address) || !(remote instanceof Inet4Address)
                || prefix < 1 || prefix > 32) return false;
        byte[] a = local.getAddress();
        byte[] b = remote.getAddress();
        for (int i = 0; i < prefix; i++) {
            if (((a[i / 8] ^ b[i / 8]) & (0x80 >> (i % 8))) != 0) return false;
        }
        return true;
    }

    private static SSLContext loadContext(Path keyFile, Path passwordFile) throws IOException {
        char[] password = Files.readString(passwordFile).strip().toCharArray();
        try (var in = Files.newInputStream(keyFile)) {
            KeyStore keys = KeyStore.getInstance("PKCS12");
            keys.load(in, password);
            KeyManagerFactory km = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
            km.init(keys, password);
            SSLContext context = SSLContext.getInstance("TLS");
            context.init(km.getKeyManagers(), null, null);
            return context;
        } catch (GeneralSecurityException e) {
            throw new IOException("Không thể nạp khóa HTTPS.", e);
        } finally {
            Arrays.fill(password, '\0');
        }
    }
}
