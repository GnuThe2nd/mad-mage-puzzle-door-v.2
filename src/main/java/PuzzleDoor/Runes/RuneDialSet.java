package PuzzleDoor.Runes;

/**
 * A finished puzzle: everything needed to print the handouts and check answers.
 * Plain data with no generation logic.
 * the constructor and accessor methods like {@code seed()} and {@code dials()} for you.)
 *
 * @param seed        the cleaned-up seed this puzzle was generated from
 * @param dials       all 21 dials in level order: dials[0] is level 1, dials[1] is
 *                    level 2, ..., dials[20] is level 22 (there is no level 6).
 * @param runePath    for each dial, the slot where the rune path enters it.
 *                    runePath[0] is the starting slot on the level 1 dial; following
 *                    the path through all dials leads back to it.
 */
//A "record" is a short way to write a class that only holds data. creates its get methods itself
public record RuneDialSet(String seed, RuneDial[] dials, int[] runePath) {

    /** @return the slot on the level 1 dial where the rune path starts*/
    public int startingIndex() {
        return runePath[0];
    }
}