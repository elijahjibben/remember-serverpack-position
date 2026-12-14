package dev.quikjay.rsp;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

import static dev.quikjay.rsp.PackOrder.Kind.*;
import static org.junit.jupiter.api.Assertions.*;

class OrderTest {
    private static java.util.Map<String, Boolean> sides(PackOrder<String> start) {
        var sides = new java.util.HashMap<String, Boolean>();
        start.trackSelection(sides);
        return sides;
    }

    @Test
    void enabledAndMovedInSameEdit() {
        var sides = sides(order("s", "ui"));
        order("s", "ui", "fresh").trackSelection(sides);
        assertNull(order("s", "ui", "fresh").changeFrom(sides));
        assertEquals(Position.at(List.of("fresh", "ui"), 1), order("fresh", "s", "ui").changeFrom(sides));
    }

    private static PackOrder<String> order(String... ids) {
        return new PackOrder<>(Arrays.stream(ids).map(id -> new PackOrder.Item<>(id, id, switch (id) {
            case "base" -> FIXED_BOTTOM;
            case "fixed" -> FIXED_TOP;
            case "s", "new", "s2" -> SERVER;
            default -> LOCAL;
        })).toList());
    }

    @Test
    void resolveLowerThenUpperThenClampedIndex() {
        var saved = order("fresh", "s", "ui", "extra").changeFrom(sides(order("s", "fresh", "ui", "extra")));
        assertEquals(new Position(Position.Placement.RELATIVE, "ui", "fresh", 1), saved);
        assertEquals(List.of("x", "fresh", "new", "y", "ui"), order("new", "x", "fresh", "y", "ui").restore(saved));
        assertEquals(List.of("x", "y", "new", "ui"), order("x", "y", "ui", "new").restore(saved));
        assertEquals(List.of("x", "new", "y"), order("x", "y", "new").restore(saved));
        assertEquals(List.of("base", "new", "fixed"), order("base", "fixed", "new").restore(saved));
        assertEquals(List.of("fresh", "ui"), order("fresh", "ui").restore(saved));
    }

    @Test
    void edgesStayPinnedAndRequiredPacksRemainInOrder() {
        var top = order("a", "s").changeFrom(sides(order("s", "a")));
        var bottom = order("s", "a").changeFrom(sides(order("a", "s")));
        var packs = order("base", "s2", "a", "s", "b", "fixed");
        assertEquals(List.of("base", "a", "b", "s2", "s", "fixed"), packs.restore(top));
        assertEquals(List.of("base", "s2", "s", "a", "b", "fixed"), packs.restore(bottom));
        assertEquals(List.of("base", "s"), order("s", "base").restore(top));
    }

    @Test
    void passiveChangesDoNotReplaceAnchors() {
        var start = order("fresh", "s", "ui", "b");
        assertNull(start.changeFrom(sides(start)));
        assertNull(order("s", "ui", "b").changeFrom(sides(start)));
        assertNull(order("fresh", "s", "b", "ui").changeFrom(sides(start)));
        assertNull(order("fresh", "ui").changeFrom(sides(start)));
        assertNull(order("fresh", "new", "ui", "b").changeFrom(sides(start)));
    }

    @Test
    void preferencesSurviveProcessRestart(@TempDir Path dir) {
        var path = dir.resolve("config/order.json");
        var key = Preferences.key("PLAY.Wynncraft.com");
        assertEquals("play.wynncraft.com:25565", key);
        assertEquals(key, Preferences.key("play.wynncraft.com:25565"));
        assertEquals("[::1]:25565", Preferences.key("::1"));
        assertEquals("[::1]:25566", Preferences.key("[::1]:25566"));
        var saved = Position.at(List.of("fresh", "ui"), 1);
        var config = new Preferences(path);
        assertFalse(Files.exists(path));
        config.save(key, saved);
        var reloaded = new Preferences(path);
        assertEquals(saved, reloaded.get(key));
        assertEquals(Position.BOTTOM, reloaded.get(Preferences.key("play.wynncraft.com:1234")));
    }

    @Test
    void preserveUnreadableFiles(@TempDir Path dir) throws IOException {
        var path = dir.resolve("config.json");
        for (String text : List.of("{", "null", "{\"configVersion\":9,\"servers\":{}}")) {
            Files.writeString(path, text);
            var config = new Preferences(path);
            assertEquals(Position.BOTTOM, config.get("host"));
            config.save("host", Position.at(List.of("x"), 1));
            assertEquals(text, Files.readString(path));
        }
    }
}
