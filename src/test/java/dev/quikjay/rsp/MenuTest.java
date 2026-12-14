package dev.quikjay.rsp;

import net.minecraft.client.gui.screens.packs.PackSelectionModel;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackCompatibility;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.world.flag.FeatureFlagSet;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class MenuTest {
    @TempDir Path root;

    private Pack pack(String id, PackSource source, boolean fixed) {
        var info = new PackLocationInfo(id, Component.literal(id), source, Optional.empty());
        var metadata = new Pack.Metadata(Component.empty(), PackCompatibility.COMPATIBLE,
                FeatureFlagSet.of(), List.of());
        var position = source == PackSource.SERVER ? Pack.Position.TOP : Pack.Position.BOTTOM;
        return new Pack(info, new PathPackResources.PathResourcesSupplier(root.resolve(id)),
                metadata, new PackSelectionConfig(fixed, position, fixed));
    }

    @Test
    void applyAllClientMixinsWithoutStartingRenderer() throws Exception {
        var loader = getClass().getClassLoader();
        for (String target : List.of("net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl",
                "net.minecraft.client.resources.server.DownloadedPackSource", "net.minecraft.client.Options")) {
            Class.forName(target, false, loader);
        }
    }

    @Test
    void menuMovesTheWholeGroupWithoutUnlockingRequiredPacks() {
        var base = pack("base", PackSource.BUILT_IN, true);
        var local = pack("local", PackSource.DEFAULT, false);
        var first = pack("s1", PackSource.SERVER, true);
        var second = pack("s2", PackSource.SERVER, true);
        var repo = new PackRepository(out -> List.of(base, local, first, second).forEach(out));
        repo.reload();
        repo.setSelected(List.of("base", "local", "s1", "s2"));
        var menu = new PackSelectionModel(row -> {}, p -> null, repo, r -> {});
        var rows = menu.getSelected().toList();
        assertEquals(List.of("s2", "s1", "local", "base"), rows.stream().map(r -> r.getId()).toList());
        assertTrue(first.isFixedPosition());
        assertTrue(rows.get(3).isFixedPosition());
        assertFalse(rows.get(1).isFixedPosition());
        assertFalse(rows.get(1).canUnselect());
        assertFalse(rows.get(1).canMoveUp());
        assertTrue(rows.get(1).canMoveDown());
        assertTrue(rows.get(2).canMoveUp());
        rows.get(1).moveDown();
        assertFalse(rows.get(1).canMoveDown());
        assertEquals(List.of("local", "s2", "s1", "base"), menu.getSelected().map(r -> r.getId()).toList());
        rows.get(2).moveDown();
        menu.commit();
        assertEquals(List.of(base, local, first, second), List.copyOf(repo.getSelectedPacks()));
    }

    @Test
    void commitThenReconnectWithAnEntirelyDifferentServerPack() {
        var base = pack("base", PackSource.BUILT_IN, true);
        var fresh = pack("file/FreshAnimations.zip", PackSource.DEFAULT, false);
        var ui = pack("file/UI.zip", PackSource.DEFAULT, false);
        var downloaded = new java.util.ArrayList<>(List.of(pack("old", PackSource.SERVER, true)));
        var repo = new PackRepository(out -> {
            List.of(base, fresh, ui).forEach(out);
            downloaded.forEach(out);
        });
        String address = java.util.UUID.randomUUID() + ".example";
        try {
            ServerPacks.connect(repo, address);
            repo.reload();
            repo.setSelected(List.of(base.getId(), fresh.getId(), ui.getId()));
            assertEquals(List.of(base, downloaded.getFirst(), fresh, ui), List.copyOf(repo.getSelectedPacks()));
            var menu = new PackSelectionModel(row -> {}, p -> null, repo, r -> assertTrue(ServerPacks.changed(r)));
            // Move Fresh Animations down across the required pack, then confirm.
            menu.getSelected().toList().get(1).moveDown();
            menu.commit();
            assertFalse(ServerPacks.changed(repo));
            assertEquals(List.of(base, fresh, downloaded.getFirst(), ui), List.copyOf(repo.getSelectedPacks()));

            ServerPacks.disconnect();
            downloaded.clear();
            repo.reload();
            assertEquals(List.of(base, fresh, ui), List.copyOf(repo.getSelectedPacks()));
            downloaded.add(pack("new", PackSource.SERVER, true));
            ServerPacks.connect(repo, address.toUpperCase(java.util.Locale.ROOT) + ":25565");
            repo.reload();
            assertEquals(List.of(base, fresh, downloaded.getFirst(), ui), List.copyOf(repo.getSelectedPacks()));

            repo.setSelected(List.of(ui.getId()));
            var unchanged = new PackSelectionModel(row -> {}, p -> null, repo, r -> assertFalse(ServerPacks.changed(r)));
            unchanged.commit();
            repo.setSelected(List.of(fresh.getId(), ui.getId()));
            assertEquals(List.of(base, fresh, downloaded.getFirst(), ui), List.copyOf(repo.getSelectedPacks()));
            ServerPacks.connect(repo, address + ":25566");
            repo.reload();
            assertEquals(List.of(base, downloaded.getFirst(), fresh, ui), List.copyOf(repo.getSelectedPacks()));
        } finally {
            ServerPacks.disconnect();
        }
    }

    private void writeTexture(String pack, int color) throws IOException {
        var path = root.resolve(pack).resolve("assets/rsp/textures/conflict.png");
        Files.createDirectories(path.getParent());
        var image = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
        image.setRGB(0, 0, color);
        ImageIO.write(image, "png", path.toFile());
    }

    private int loadedColor(PackRepository repo) throws IOException {
        var id = Identifier.fromNamespaceAndPath("rsp", "textures/conflict.png");
        try (var manager = new MultiPackResourceManager(PackType.CLIENT_RESOURCES, repo.openAllSelected());
             var stream = manager.getResource(id).orElseThrow().open()) {
            return ImageIO.read(stream).getRGB(0, 0);
        }
    }

    @Test
    void resourceManagerReadsWinningTextureAfterMoveAndReload() throws IOException {
        int blue = 0xff0000ff;
        int green = 0xff00ff00;
        writeTexture("local", blue);
        writeTexture("remote", green);
        var local = pack("local", PackSource.DEFAULT, false);
        var remote = pack("remote", PackSource.SERVER, true);
        var repo = new PackRepository(out -> List.of(local, remote).forEach(out));
        try {
            ServerPacks.connect(repo, java.util.UUID.randomUUID() + ".example");
            repo.reload();
            repo.setSelected(List.of("local"));
            assertEquals(blue, loadedColor(repo));
            var menu = new PackSelectionModel(row -> {}, p -> null, repo, r -> {});
            menu.getSelected().toList().get(1).moveUp();
            menu.commit();
            assertEquals(green, loadedColor(repo));
            repo.reload();
            assertEquals(green, loadedColor(repo));
        } finally {
            ServerPacks.disconnect();
        }
    }
}
