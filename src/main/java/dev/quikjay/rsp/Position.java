package dev.quikjay.rsp;

import java.util.List;
import java.util.Objects;

/** All indices here run from low to high priority, like PackRepository. */
public record Position(Placement placement, String above, String below, int positionFromBottom) {
    public enum Placement { BOTTOM, RELATIVE, TOP }

    public static final Position BOTTOM = new Position(Placement.BOTTOM, null, null, 0);

    public Position {
        Objects.requireNonNull(placement);
        if (positionFromBottom < 0) throw new IllegalArgumentException("Negative pack position");
    }

    static Position at(List<String> locals, int index) {
        if (index == 0) return BOTTOM;
        if (index == locals.size()) return new Position(Placement.TOP, null, null, index);
        return new Position(Placement.RELATIVE, locals.get(index), locals.get(index - 1), index);
    }

    int resolve(List<String> locals) {
        if (placement == Placement.BOTTOM) return 0;
        if (placement == Placement.TOP) return locals.size();
        int lower = below == null ? -1 : locals.indexOf(below);
        if (lower >= 0) return lower + 1;
        int upper = above == null ? -1 : locals.indexOf(above);
        return upper >= 0 ? upper : Math.min(positionFromBottom, locals.size());
    }
}
