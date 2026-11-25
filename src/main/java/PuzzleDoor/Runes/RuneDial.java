package PuzzleDoor.Runes;

import PuzzleDoor.RNG.RNG;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

public class RuneDial {

    public static final int RUNE_COUNT = 9;
    public static final int EMPTY = -1;

    private static final int HALASTER = 2;
    private static final String[] RUNE_NAMES = {
            "Anarath", "Angras", "Halaster", "Korombos",
            "Laebos", "Lammath", "Nchasme", "Savaros", "Ullathar"
    };

    public final int level;
    public final int[] solution;
    public final int[] runes = {EMPTY, EMPTY, EMPTY, EMPTY, EMPTY, EMPTY, EMPTY, EMPTY, EMPTY};
    public boolean placeSelectorRune;

    private final int halasterSlot;
    private final boolean[] fixed = new boolean[RUNE_COUNT];


    public RuneDial(int level, int[] solution, int halasterSlot) {
        requireValidSolution(solution);
        this.level = level;
        this.solution = solution.clone();
        this.halasterSlot = halasterSlot;

        int secondSlot = (halasterSlot + 1) % RUNE_COUNT;
        int thirdSlot = (secondSlot + (level + 4) / 5) % RUNE_COUNT; //(level + 4) / 5 is the step needed to take

        placeRune(halasterSlot, HALASTER);
        placeRune(secondSlot, solution[1]);
        placeRune(thirdSlot, solution[2]);
    }

    /**
     * Picks a random solution that follows the rules:
     * - 3 different runes
     * - the 2nd and 3rd are never Halaster.
     * Every one of the 392 valid solutions is equally likely.
     */
    public static int[] randomSolution(RNG rng) {
        int second = randomRuneExcept(rng, HALASTER);
        int third = randomRuneExcept(rng, HALASTER, second);
        int first = randomRuneExcept(rng, second, third);
        return new int[]{first, second, third};
    }

    /**Places a rune into a specific spot on the dial*/
    public void placeRune(int slot, int rune) {
        if (runes[slot] != EMPTY) {
            throw new IllegalStateException("Slot " + slot + " already holds rune " + runes[slot]);
        }
        if (contains(rune)) {
            throw new IllegalStateException("Rune " + rune + " is already on the dial");
        }
        runes[slot] = rune;
        fixed[slot] = true;
    }

    /** Fills every empty slot with the runes that are not on the dial yet, in random order. */
    public void fill(RNG rng) {
        int[] slots = emptySlots();
        int[] missing = missingRunes();
        rng.shuffle(missing);

        for (int i = 0; i < slots.length; i++) {
            runes[slots[i]] = missing[i];
        }
    }

    /** Randomly fills the array while ignoring certain runes*/
    public void fillAvoiding(RNG rng, int[] forbidden) {
        int[] slots = emptySlots();
        fill(rng);

        for (int i = 0; i < slots.length; i++) {
            int slot = slots[i];
            if (runes[slot] == forbidden[slot]) {
                if (slots.length < 2) {
                    throw new IllegalStateException("The only empty slot can only take its forbidden rune");
                }
                int other = slots[(i + 1) % slots.length];
                int temp = runes[slot];
                runes[slot] = runes[other];
                runes[other] = temp;
            }
        }
    }

    // ---------------------------------------------------------------
    // Dial rearranges for the last dial in RDSGenerator
    // ---------------------------------------------------------------

    /**method that rearranges a dial.
     * It changes the order of the movable runes by one step and never touches the locked ones.*/
    public void nextArrangement() {
        if (emptySlots().length > 0) {
            throw new IllegalStateException("Fill the dial before rearranging it");
        }
        //take the runes out
        int[] slots = freeSlots();
        int[] values = new int[slots.length];
        for (int i = 0; i < slots.length; i++) {
            values[i] = runes[slots[i]];
        }

        //reorder them
        nextPermutation(values);

        //put them back
        for (int i = 0; i < slots.length; i++) {
            runes[slots[i]] = values[i];
        }
    }

    /** helper for findFreeArrangement() in RDSGenerator,counts how many different orders the movable runes can be put in*/
    public int arrangementCount() {
        int count = 1;
        for (int n = 2; n <= freeSlots().length; n++) {
            count *= n;
        }
        return count;
    }

    /** @return a different number for every possible solution, for fast duplicate checks in a HashSet */
    public static int getSolutionID(int[] solution) {
        return solution[0] * 100 + solution[1] * 10 + solution[2];
    }

    /**
     * An ID for the circle of runes: the runes after Halaster, in slot order,
     * as digits, exaplme "53647081". Halaster itself is left out because every
     * dial has it first. Rotated copies of the same circle get the same ID,
     * since it "starts" with the Halaster rune.
     */
    public String getCircleID() {
        StringBuilder id = new StringBuilder();
        for (int k = 1; k < RUNE_COUNT; k++) {
            id.append(runes[(halasterSlot + k) % RUNE_COUNT]);
        }
        return id.toString();
    }

    /**we siply check if this dial alread a specific rune*/
    public boolean contains(int rune) {
        for (int r : runes) {
            if (r == rune) return true;
        }
        return false;
    }

    /**This returns the runes of a specific dial in name form: [Angras, Laebos, Anarath....]*/
    public static List<String> getDialRuneNames(int[] runes) {
        List<String> names = new ArrayList<>();
        for (int rune : runes) {
            names.add(RUNE_NAMES[rune]);
        }
        return names;
    }


    // ---------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------

    /**
     * Checks that a solution follows the puzzle rules
     * @param solution the solution to check
     * @throws IllegalArgumentException if any rule is broken
     */
    private static void requireValidSolution(int[] solution) {
        // 1. the solution must have 3 runes
        if (solution == null || solution.length != 3) {
            throw new IllegalArgumentException("A solution must have exactly 3 runes");
        }
        // 2. The 2nd or 3rd rune cannot be Halaster Rune
        if (solution[1] == HALASTER || solution[2] == HALASTER) {
            throw new IllegalArgumentException("The 2nd and 3rd rune of a solution can't be Halaster");
        }
        // 3. All runes must be unique
        if (solution[0] == solution[1] || solution[0] == solution[2] || solution[1] == solution[2]) {
            throw new IllegalArgumentException("The runes of a solution must all be different");
        }
    }

    /** @return a random rune (0-8) that is not one of the excluded ones */
    private static int randomRuneExcept(RNG rng, int... excluded) {
        int choice = rng.nextInt(RUNE_COUNT - excluded.length);
        for (int rune = 0; rune < RUNE_COUNT; rune++) {
            if (isOneOf(rune, excluded)) continue;
            if (choice == 0) return rune;
            choice--;
        }
        throw new IllegalStateException("Unreachable: excluded runes must all be different");
    }

    // helper for randomRuneExcept
    private static boolean isOneOf(int value, int[] values) {
        for (int v : values) {
            if (v == value) return true;
        }
        return false;
    }


    private int[] emptySlots() {
        // make stream, filter by empty slots, make an array
        return IntStream.range(0, RUNE_COUNT).filter(slot -> runes[slot] == EMPTY).toArray();
    }

    // gives the slot numbers whose runes the generator is allowed to move.
    private int[] freeSlots() {
        // make stream, filter by fixed slots, make an array
        return IntStream.range(0, RUNE_COUNT).filter(slot -> !fixed[slot]).toArray();
    }

    // return the runes that are not on the dial yet, smallest first
    private int[] missingRunes() {
        // make stream, filter for slots that are empty, make an array
        return IntStream.range(0, RUNE_COUNT).filter(rune -> !contains(rune)).toArray();
    }

    /**
     * Turns the array into the next arrangement in sorted ("dictionary") order,
     * or back to the first arrangement if it was already the last one.
     */
    private static void nextPermutation(int[] a) {
        int i = a.length - 2;
        while (i >= 0 && a[i] >= a[i + 1]) i--;

        if (i >= 0) {
            int j = a.length - 1;
            while (a[j] <= a[i]) j--;
            swap(a, i, j);
        }
        reverse(a, i + 1); // when i is -1 this reverses everything: last arrangement -> first
    }

    private static void reverse(int[] a, int from) {
        for (int left = from, right = a.length - 1; left < right; left++, right--) {
            swap(a, left, right);
        }
    }

    private static void swap(int[] a, int i, int j) {
        int temp = a[i];
        a[i] = a[j];
        a[j] = temp;
    }
}