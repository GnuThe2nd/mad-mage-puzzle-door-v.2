package PuzzleDoor.Runes;

import java.util.Arrays;

public final class RunePath {

    /** @return the slot you end up at after following the path from start through all given dials */
    public static int follow(RuneDial[] dials, int start) {
        int position = start;
        for (RuneDial dial : dials) {
            position = dial.runes[position];
        }
        return position;
    }

    /**
     * For each slot in the starting array, which starting slot ends up there after following the path
     * through all given dials. Used when building the last dial, putting
     * arrivals[slot] into that slot closes a loop for that starting slot.
     */
    public static int[] arrivals(RuneDial[] dials) {
        int[] arrivals = new int[RuneDial.RUNE_COUNT];
        for (int start = 0; start < RuneDial.RUNE_COUNT; start++) {
            arrivals[follow(dials, start)] = start;
        }
        return arrivals;
    }

    /** @return every starting slot whose path loops back to itself through all given dials */
    public static int[] loopStarts(RuneDial[] dials) {
        int[] starts = new int[RuneDial.RUNE_COUNT];
        int count = 0;
        for (int start = 0; start < RuneDial.RUNE_COUNT; start++) {
            if (follow(dials, start) == start) starts[count++] = start;
        }
        return Arrays.copyOf(starts, count);
    }

    /** @return for each dial, the slot where the path should end*/
    public static int[] entrySlots(RuneDial[] dials, int start) {
        int[] entrySlots = new int[dials.length];
        int position = start;
        for (int i = 0; i < dials.length; i++) {
            entrySlots[i] = position;
            position = dials[i].runes[position];
        }
        return entrySlots;
    }

    /** For debugging. A readable picture of the path through all dials, with the visited slot in brackets*/
    public static String toDebugString(RuneDial[] dials, int start) {
        int position = start;
        StringBuilder sb = new StringBuilder();

        sb.append("Start: ").append(position).append('\n');

        for (int i = 0; i < dials.length; i++) {
            int[] runes = dials[i].runes;
            int next = runes[position];

            sb.append("Dial ").append(i + 1).append(": [");
            for (int slot = 0; slot < runes.length; slot++) {
                if (slot == position) sb.append('[').append(runes[slot]).append(']');
                else sb.append(' ').append(runes[slot]).append(' ');

                if (slot < runes.length - 1) sb.append(" |");
            }
            sb.append("] -> ").append(next).append('\n');

            position = next;
        }

        sb.append("End: ").append(position);
        sb.append(position == start ? " (loops)" : " (no loop)");
        return sb.toString();
    }
}