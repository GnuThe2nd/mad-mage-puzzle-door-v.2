package PuzzleDoor.Passcode;

import java.util.ArrayList;
import java.util.List;

/**
 * All passcodes of a puzzle, created by PasscodeGenerator.
 *
 * @param doorNumbers for each dial in level order, its door number (1-8).
 *                    Any three levels in a row have three different numbers.
 * @param passcodes   check passcode class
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