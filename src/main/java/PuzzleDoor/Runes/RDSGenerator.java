package PuzzleDoor.Runes;

import PuzzleDoor.RNG.RNG;
import PuzzleDoor.RNG.Seed;

import java.util.HashSet;
import java.util.Set;
import java.util.stream.IntStream;

public final class RDSGenerator {

    // All levels in play order (there is no level 6)
    private static final int[] LEVELS = {1, 2, 3, 4, 5, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22};

    public static final int DIAL_COUNT = LEVELS.length;

    // Only dials of these levels show the rune path selector on their handout
    private static final int[] SELECTOR_LEVELS = {1, 3, 5, 8, 10, 12, 14, 16, 18, 20, 22};

    private final String seed;
    private final RNG rng;
    private final Set<String> usedCircles = new HashSet<>();

    private RDSGenerator(String seed) {
        this.seed = seed;
        this.rng = new RNG(seed);
    }

    /**Generates a dialset using the given seed*/
    public static RuneDialSet generate(String rawSeed) {
        return new RDSGenerator(Seed.normalize(rawSeed)).build();
    }

    /**Build the actual dialset*/
    private RuneDialSet build() {
        int[] generationOrder = generateGenerationOrder();
        int[][] solutions = generateUniqueSolutions();

        // dials[i] is the dial for LEVELS[i], so the array is in level order
        RuneDial[] dials = new RuneDial[DIAL_COUNT];
        for (int i = 0; i < DIAL_COUNT - 1; i++) {
            int level = generationOrder[i];
            dials[indexOfLevel(level)] = generateDial(level, solutions[i]);
        }

        //generate the last dial
        int lastLevel = generationOrder[DIAL_COUNT - 1];
        int lastIndex = indexOfLevel(lastLevel);
        dials[lastIndex] = generateLastDial(lastLevel, solutions[DIAL_COUNT - 1], otherDialsStartingAfter(dials, lastIndex));

        //mark where the RunePath starts
        int startingIndex = findOnlyLoopStart(dials);
        //mark selector runes for image generation
        for (RuneDial dial : dials) {
            dial.placeSelectorRune = contains(SELECTOR_LEVELS, dial.level);
        }
        int[] runePath = RunePath.entrySlots(dials, startingIndex);

        // random backgroud order to shuffle the images on image generation later
        int[] backgroundsOrder = IntStream.range(0, DIAL_COUNT).toArray(); // 0-20
        rng.shuffle(backgroundsOrder);
        return new RuneDialSet(seed, dials, runePath, backgroundsOrder);
    }

    /**Generate a random order of levels by shuffleing the level order*/
    private int[] generateGenerationOrder() {
        int[] order = LEVELS.clone();
        rng.shuffle(order);
        return order;
    }



    /** returns the index of the level in array*/
    private static int indexOfLevel(int level) {
        for (int i = 0; i < LEVELS.length; i++) {
            if (LEVELS[i] == level) return i;
        }
        throw new IllegalArgumentException("There is no level " + level);
    }

    /**
     The dial built last is a random level, because the build order is shuffled. It could be level 9,
     somewhere in the middle. But generateLastDial and arrivals need that dial to come last in the path,
     so they can work out where each path enters it.
     */
    private static RuneDial[] otherDialsStartingAfter(RuneDial[] dials, int index) {
        RuneDial[] others = new RuneDial[DIAL_COUNT - 1];
        for (int i = 0; i < DIAL_COUNT - 1; i++) {
            others[i] = dials[(index + 1 + i) % DIAL_COUNT];
        }
        return others;
    }

    /**Generates a random unique solution for each dial. Checks for uniqueness using SolutionID in a hashmap*/
    private int[][] generateUniqueSolutions() {
        Set<Integer> usedSolutions = new HashSet<>();
        int[][] solutions = new int[DIAL_COUNT][];
        for (int i = 0; i < DIAL_COUNT; i++) {
            int[] solution;
            do {
                solution = RuneDial.randomSolution(rng);
            } while (!usedSolutions.add(RuneDial.getSolutionID(solution)));
            solutions[i] = solution;
        }
        return solutions;
    }

    /**Builds one ordinary dial*/
    private RuneDial generateDial(int level, int[] solution) {
        RuneDial dial = new RuneDial(level, solution, rng.nextInt(RuneDial.RUNE_COUNT));
        dial.fill(rng);
        while (!usedCircles.add(dial.getCircleID())) {
            dial.nextArrangement();
        }
        return dial;
    }

    /**
     * Builds the last dial so that exactly one rune path loops through all dials.
     *- Pick solution slots where none of the 3 solution runes closes a loop.
     *- Pick a closing slot for RunePath and put its arrival rune there
     *- Fill the rest so no other slot gets its arrival rune
     *- If the circle is already used, try the other arrangements, closing slots and rotations
     */
    private RuneDial generateLastDial(int level, int[] solution, RuneDial[] otherDials) {
        int[] arrivals = RunePath.arrivals(otherDials);

        for (int solutionSlot : slotsInRandomOrder()) {
            RuneDial withSolution = new RuneDial(level, solution, solutionSlot);
            if (countLoopClosingSlots(withSolution, arrivals) > 0) continue;

            for (int closingSlot : slotsInRandomOrder()) {
                if (!canCloseLoopAt(withSolution, closingSlot, arrivals)) continue;
                RuneDial dial = new RuneDial(level, solution, solutionSlot);
                dial.placeRune(closingSlot, arrivals[closingSlot]);

                dial.fillAvoiding(rng, arrivals);
                if (findFreeArrangement(dial, arrivals)) return dial;
            }
        }
        // if every rotation, closing slot and arrangement was tried, but no dice
        throw new IllegalStateException("No valid last dial exists for seed " + seed);
    }

    /**
     * Steps through every arrangement of the filled-in runes, starting from the
     * current one, until one closes exactly one loop and is a circle no earlier dial uses
     */
    private boolean findFreeArrangement(RuneDial dial, int[] arrivals) {
        int arrangements = dial.arrangementCount();
        for (int i = 0; i < arrangements; i++) {
            if (countLoopClosingSlots(dial, arrivals) == 1 && usedCircles.add(dial.getCircleID())) {
                return true;
            }
            dial.nextArrangement();
        }
        return false;
    }

    /** counts the slots, where inputing a certain rune would close the loop */
    private static int countLoopClosingSlots(RuneDial dial, int[] arrivals) {
        int count = 0;
        for (int slot = 0; slot < RuneDial.RUNE_COUNT; slot++) {
            if (dial.runes[slot] == arrivals[slot]) count++;
        }
        return count;
    }

    /** A loop can be closed in an empty slot whose arrival rune isn't on the dial yet. */
    private static boolean canCloseLoopAt(RuneDial dial, int slot, int[] arrivals) {
        return dial.runes[slot] == RuneDial.EMPTY && !dial.contains(arrivals[slot]);
    }

    /** @return the slots 0-8 in random order */
    private int[] slotsInRandomOrder() {
        int[] slots = {0, 1, 2, 3, 4, 5, 6, 7, 8};
        rng.shuffle(slots);
        return slots;
    }

    /**
     * Finds the starting slot, which is the only slot whose path loops through all dials.
     * The last dial is built to guarantee exactly one RunePath, so this check is a final
     * safety net that fails loudly if a bug ever breaks it
     */
    private static int findOnlyLoopStart(RuneDial[] dials) {
        int[] loopStarts = RunePath.loopStarts(dials);
        if (loopStarts.length != 1) {
            int shownStart = loopStarts.length > 0 ? loopStarts[0] : 0;
            throw new IllegalStateException(
                    "Puzzle generation produced " + loopStarts.length + " loops through the dial set, expected exactly 1. "
                            + "Path:\n" + RunePath.toDebugString(dials, shownStart));
        }
        return loopStarts[0];
    }

    private static boolean contains(int[] array, int value) {
        for (int element : array) {
            if (element == value) return true;
        }
        return false;
    }
}