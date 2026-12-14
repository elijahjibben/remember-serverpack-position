package dev.quikjay.rsp;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/** Immutable view of a selection in repository order. Server IDs never become anchors. */
public final class PackOrder<T> {
    public enum Kind { SERVER, LOCAL, FIXED_BOTTOM, FIXED_TOP }
    public record Item<T>(T value, String id, Kind kind) {}

    private final List<T> locals = new ArrayList<>();
    private final List<T> servers = new ArrayList<>();
    private final List<String> movable = new ArrayList<>();
    private final List<Integer> slots = new ArrayList<>();
    private int lowerBound;
    private int upperBound;
    private int index = -1;

    public PackOrder(List<Item<T>> packs) {
        upperBound = packs.size();
        for (Item<T> item : packs) {
            if (item.kind == Kind.SERVER) {
                if (index < 0) index = movable.size();
                servers.add(item.value);
                continue;
            }
            switch (item.kind) {
                case FIXED_BOTTOM -> lowerBound = locals.size() + 1;
                case FIXED_TOP -> upperBound = Math.min(upperBound, locals.size());
                case LOCAL -> {
                    movable.add(item.id);
                    slots.add(locals.size());
                }
            }
            locals.add(item.value);
        }
        slots.add(locals.size());
    }

    public boolean hasServer() {
        return !servers.isEmpty();
    }

    public List<T> restore(Position preference) {
        if (!hasServer()) return List.copyOf(locals);
        int slot = slots.get(preference.resolve(movable));
        var result = new ArrayList<>(locals);
        result.addAll(Math.clamp(slot, lowerBound, Math.max(lowerBound, upperBound)), servers);
        return List.copyOf(result);
    }

    /** Record which side each local starts on, including packs enabled mid-edit. */
    public void trackSelection(Map<String, Boolean> startsBelow) {
        startsBelow.keySet().retainAll(movable);
        if (!hasServer()) return;
        for (int i = 0; i < movable.size(); i++) {
            startsBelow.putIfAbsent(movable.get(i), i < index);
        }
    }

    /** Ignore toggles, temporary missing packs, and reorders on the same side of the group. */
    public Position changeFrom(Map<String, Boolean> startsBelow) {
        if (!hasServer()) return null;
        for (int i = 0; i < movable.size(); i++) {
            Boolean before = startsBelow.get(movable.get(i));
            if (before != null && before != (i < index)) {
                return Position.at(movable, index);
            }
        }
        return null;
    }

    /**
     * Vanilla has swapped two adjacent rows. Slide the local row past any remaining
     * server rows before vanilla redraws the list, keeping the group's original order.
     */
    public static <T> void finishMove(List<T> rows, T moved, int step, Predicate<T> isServer) {
        int i = rows.indexOf(moved);
        int other = i - step;
        if (i < 0 || other < 0 || other >= rows.size() || Math.abs(step) != 1) return;
        if (isServer.test(moved) == isServer.test(rows.get(other))) return;
        if (isServer.test(moved)) {
            i = other;
            step = -step;
        }
        int next = i + step;
        while (next >= 0 && next < rows.size() && isServer.test(rows.get(next))) {
            Collections.swap(rows, i, next);
            i = next;
            next += step;
        }
    }
}
