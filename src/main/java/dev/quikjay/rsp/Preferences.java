package dev.quikjay.rsp;

import com.google.common.net.HostAndPort;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public final class Preferences {
    private static final Logger LOG = LoggerFactory.getLogger("remember-serverpack-position");
    private static final Gson JSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private record Config(int configVersion, Map<String, Position> servers) {}

    private final Path path;
    private final Map<String, Position> servers = new HashMap<>();
    private boolean readable = true;

    public Preferences(Path path) {
        this.path = path;
        if (Files.notExists(path)) return;
        try {
            Config config = JSON.fromJson(Files.readString(path), Config.class);
            if (config == null || config.configVersion != 1 || config.servers == null) {
                throw new IllegalArgumentException("Missing or unsupported config version");
            }
            servers.putAll(Map.copyOf(config.servers));
        } catch (IOException | RuntimeException e) {
            readable = false;
            LOG.warn("Cannot read {}. Keeping changes in memory to preserve the original file.", path, e);
        }
    }

    public static String key(String address) {
        if (address == null || address.isBlank()) return null;
        try {
            HostAndPort host = HostAndPort.fromString(address.trim().toLowerCase(Locale.ROOT));
            return host.getHost().isBlank() ? null : host.withDefaultPort(25565).toString();
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    public Position get(String key) {
        return servers.getOrDefault(key, Position.BOTTOM);
    }

    public void save(String key, Position position) {
        if (key == null || position == null) return;
        Position old = servers.put(key, position);
        if (!readable || position.equals(old)) return;
        try {
            Files.createDirectories(path.getParent());
            Path temp = Files.createTempFile(path.getParent(), "rsp-", ".tmp");
            try {
                Files.writeString(temp, JSON.toJson(new Config(1, servers)) + "\n");
                Files.move(temp, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } finally {
                Files.deleteIfExists(temp);
            }
        } catch (IOException | UnsupportedOperationException e) {
            LOG.warn("Could not save {}. Using the new order for this session.", path, e);
        }
    }
}
