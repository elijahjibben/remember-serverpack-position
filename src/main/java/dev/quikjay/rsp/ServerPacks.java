package dev.quikjay.rsp;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.server.packs.repository.PackSource;

import java.util.List;

import static dev.quikjay.rsp.PackOrder.Kind.*;

/** Client-thread state. Configuration-phase pushes can precede the play connection. */
public final class ServerPacks {
    private static final Preferences PREFERENCES = new Preferences(
            FabricLoader.getInstance().getConfigDir().resolve("remember-serverpack-position.json"));
    private static PackRepository activeRepository;
    private static String server;
    private static PackRepository changedRepository;

    private ServerPacks() {}

    public static void connect(PackRepository repository, String address) {
        activeRepository = repository;
        server = Preferences.key(address);
    }

    public static void disconnect() {
        activeRepository = null;
        server = null;
    }

    public static boolean isServer(Pack pack) {
        return pack.getPackSource() == PackSource.SERVER;
    }

    public static String keyFor(PackRepository repository) {
        return activeRepository == repository ? server : null;
    }

    public static PackOrder<Pack> snapshot(List<Pack> lowToHigh) {
        return new PackOrder<>(lowToHigh.stream()
                .map(pack -> new PackOrder.Item<>(pack, pack.getId(), kind(pack))).toList());
    }

    private static PackOrder.Kind kind(Pack pack) {
        if (isServer(pack)) return SERVER;
        if (!pack.isFixedPosition()) return LOCAL;
        return pack.getDefaultPosition() == Pack.Position.BOTTOM ? FIXED_BOTTOM : FIXED_TOP;
    }

    public static List<Pack> restore(PackRepository repository, List<Pack> packs) {
        if (packs.stream().noneMatch(ServerPacks::isServer)) return packs;
        String key = keyFor(repository);
        return key == null ? packs : snapshot(packs).restore(PREFERENCES.get(key));
    }

    public static void commit(PackRepository repository, String key, Position change, Runnable original) {
        if (change == null || key == null || !key.equals(keyFor(repository))) {
            original.run();
            return;
        }

        // setSelected rebuilds the list synchronously. It must already see the new rule.
        PREFERENCES.save(key, change);
        PackRepository previous = changedRepository;
        changedRepository = repository;
        try {
            original.run();
        } finally {
            changedRepository = previous;
        }
    }

    public static boolean changed(PackRepository repository) {
        return changedRepository == repository;
    }
}
