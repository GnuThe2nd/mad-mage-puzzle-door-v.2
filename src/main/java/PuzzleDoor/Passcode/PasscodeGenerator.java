package PuzzleDoor.Passcode;

import PuzzleDoor.RNG.RNG;
import PuzzleDoor.Runes.RuneDial;
import PuzzleDoor.Runes.RuneDialSet;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class PasscodeGenerator {

    private static final int HIGHEST_DOOR_NUMBER = 8;

    private final RuneDial[] dials;
    private final int[] runePath;
    private final RNG rng;

    private final int[] doorNumbers;
    private final Passcode[] withPreviousLevel; // per dial; empty for level 1
    private final Passcode[] withNextLevel;     // per dial; empty for level 22
    private final Set<Integer> usedPasscodes = new HashSet<>();

    private PasscodeGenerator(RuneDialSet dialSet) {
        this.dials = dialSet.dials();
        this.runePath = dialSet.runePath();
        this.rng = new RNG(dialSet.seed() + "-passcodes"); //makes a new rng instance to make the passcodes
        this.doorNumbers = new int[dials.length];
        this.withPreviousLevel = new Passcode[dials.length];
        this.withNextLevel = new Passcode[dials.length];
    }

    /** Generates the door numbers and passcodes for a finished puzzle */
    public static PasscodeSet generate(RuneDialSet dialSet) {
        return new PasscodeGenerator(dialSet).build();
    }

    private PasscodeSet build() {
        doorNumbers[0] = 1 + rng.nextInt(HIGHEST_DOOR_NUMBER);
        for (int i = 1; i < dials.length; i++) {
            chooseDoorNumber(i);
        }

        List<Passcode> passcodes = new ArrayList<>();
        for (int i = 0; i < dials.length; i++) {
            if (withPreviousLevel[i] != null) passcodes.add(withPreviousLevel[i]);
            if (withNextLevel[i] != null) passcodes.add(withNextLevel[i]);
        }
        return new PasscodeSet(doorNumbers.clone(), passcodes);
    }

    /**
     * Picks the door number for dial i. Once it is known, two new passcodes
     * exist.
     * 1) Dial i - (i-1)
     * 2) Dial (i-1) - i
     * A number is accepted only if it differs from the two levels before, and
     * both new passcodes can still get a level rune that keeps every passcode
     * unique
     * */
    private void chooseDoorNumber(int i) {
        for (int door : doorNumbersInRandomOrder()) {
            if (door == doorNumbers[i - 1]) continue;
            if (i >= 2 && door == doorNumbers[i - 2]) continue;

            Passcode previousWithThis = makePasscode(i - 1, i, doorNumbers[i - 1] - door);
            if (previousWithThis == null) continue;

            Passcode thisWithPrevious = makePasscode(i, i - 1, door - doorNumbers[i - 1]);
            if (thisWithPrevious == null) { // undo, try the next number
                usedPasscodes.remove(getpasscodeID(previousWithThis.runes()));
                continue;
            }

            doorNumbers[i] = door;
            withNextLevel[i - 1] = previousWithThis;
            withPreviousLevel[i] = thisWithPrevious;
            return;
        }
        throw new IllegalStateException("No door number left for level " + dials[i].level + " that keeps every passcode unique");
    }

    /**
     * Makes the passcode of dial i compared with another dial, and marks it as used.
     */
    private Passcode makePasscode(int i, int otherIndex, int difference) {
        int[] runes = dials[i].runes;
        int pathSlot = runePath[i];

        int pathRune = runes[pathSlot];
        int differenceRune = runes[Math.floorMod(pathSlot + difference, RuneDial.RUNE_COUNT)];

        List<Integer> freeLevelRunes = new ArrayList<>();
        for (int rune = 0; rune < RuneDial.RUNE_COUNT; rune++) {
            boolean sameOddEven = rune % 2 == dials[i].level % 2;
            boolean alreadyInPasscode = rune == differenceRune || rune == pathRune;
            if (sameOddEven && !alreadyInPasscode
                    && !usedPasscodes.contains(getpasscodeID(new int[]{differenceRune, pathRune, rune}))) {
                freeLevelRunes.add(rune);
            }
        }
        if (freeLevelRunes.isEmpty()) {
            return null;
        }

        int levelRune = freeLevelRunes.get(rng.nextInt(freeLevelRunes.size()));
        int[] passcode = {differenceRune, pathRune, levelRune};
        usedPasscodes.add(getpasscodeID(passcode));
        return new Passcode(dials[i].level, dials[otherIndex].level, passcode);
    }

    /** @return a different number for every possible passcode, for fast duplicate checks */
    private static int getpasscodeID(int[] runes) {
        return runes[0] * 100 + runes[1] * 10 + runes[2];
    }

    /** @return the door numbers 1-8 in random order */
    private int[] doorNumbersInRandomOrder() {
        int[] numbers = new int[HIGHEST_DOOR_NUMBER];
        for (int n = 0; n < HIGHEST_DOOR_NUMBER; n++) {
            numbers[n] = n + 1;
        }
        rng.shuffle(numbers);
        return numbers;
    }
}