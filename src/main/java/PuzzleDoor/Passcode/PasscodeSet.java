package PuzzleDoor.Passcode;

import java.util.ArrayList;
import java.util.List;

/**
 * All passcodes of a puzzle, created by {@link PasscodeGenerator}.
 *
 * @param doorNumbers for each dial in level order, its door number (1-8).
 *                    Any three levels in a row have three different numbers.
 * @param passcodes   all passcodes in level order, all different. Level 1 and
 *                    level 22 have one (with their only neighbor); every other
 *                    level has two (with the level before and the level after).
 */
public record PasscodeSet(int[] doorNumbers, List<Passcode> passcodes) {

    /** @return the passcodes of one level: one for level 1 and 22, two for the others */
    public List<Passcode> forLevel(int level) {
        List<Passcode> result = new ArrayList<>();
        for (Passcode passcode : passcodes) {
            if (passcode.level() == level) result.add(passcode);
        }
        return result;
    }
}