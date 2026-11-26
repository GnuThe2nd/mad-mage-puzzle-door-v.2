package PuzzleDoor.Passcode;

/**
 * One passcode: 3 runes that open the door of a level, worked out by comparing
 * its door number with the door number of a neighboring level.
 * - runes[0]: walk (this door number minus neighboring door number) slots from the path rune: to the right if positive, to the left if negative
 * - runes[1]: the rune the runepath reads on this level's dial
 * - runes[2]: a rune that is odd on odd levels and even on even levels
 *
 * The 3 runes are always different.
 *
 * @param level      the level this passcode opens
 * @param otherLevel the neighboring level whose door number it is compared with
 * @param runes      the 3 runes, in order
 */
public record Passcode(int level, int otherLevel, int[] runes) {
}
