package net.frostytrix.dawnglass.core;

/**
 * Points around a centre, in square rings that grow by {@link #STEP} blocks: the centre, then the nearest ring, and so on.
 * Within a ring the points nearest the centre come first, so its corners come last. Always the same order.
 *
 * <p>Points are asked for by number, from 0 to {@link #COUNT} excluded. A search can stop anywhere and go on later with
 * nothing to keep but the next number.
 */
public final class Rings {
    public static final int STEP = 64;
    public static final int RADIUS = 2048;
    private static final int LAST_RING = RADIUS / STEP;
    public static final int COUNT = (2 * LAST_RING + 1) * (2 * LAST_RING + 1);

    /** Blocks from the centre. */
    public record Offset(int x, int z) {
    }

    private Rings() {
    }

    public static Offset at(int number) {
        if (number < 0 || number >= COUNT) {
            throw new IndexOutOfBoundsException(number);
        }
        int ring = 0;
        // Rings 0 to n together are a square of 2n + 1 points a side.
        while ((2 * ring + 1) * (2 * ring + 1) <= number) {
            ring++;
        }
        if (ring == 0) {
            return new Offset(0, 0);
        }
        int inRing = number - (2 * ring - 1) * (2 * ring - 1);
        int along = alongSide(inRing / 4);
        return switch (inRing % 4) {
            case 0 -> offset(along, -ring);
            case 1 -> offset(ring, along);
            case 2 -> offset(-along, ring);
            default -> offset(-ring, -along);
        };
    }

    /** 0, 1, -1, 2, -2 and so on: from the middle of a side outwards. The last one is a corner. */
    private static int alongSide(int turn) {
        return turn % 2 == 0 ? -turn / 2 : (turn + 1) / 2;
    }

    private static Offset offset(int x, int z) {
        return new Offset(x * STEP, z * STEP);
    }
}
