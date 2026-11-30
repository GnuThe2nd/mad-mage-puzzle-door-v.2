package PuzzleDoor.Web;

import PuzzleDoor.Runes.RDSGenerator;
import PuzzleDoor.Runes.RuneDialSet;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.io.ByteArrayOutputStream;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;

public final class FinalDoorLink {

    // how much work checking one square takes; must match LOCK_ITERATIONS in web/puzzledoor/index.html
    private static final int LOCK_ITERATIONS = 300_000;
    // 6 bytes per square: a wrong code matching by chance is about 1 in 280 trillion
    private static final int LOCK_BITS = 48;
    private static final SecureRandom RANDOM = new SecureRandom();

    // returns salt.locks, the part after the # in /puzzledoor/#...
    public static String fragment(RuneDialSet dialSet) {
        String[] squares = squares(dialSet);

        byte[] salt = new byte[16];
        RANDOM.nextBytes(salt); //assigns random bits for the salt

        // one lock per square, in square order, so the page can tell which squares hold their own code
        ByteArrayOutputStream locks = new ByteArrayOutputStream();
        for (int square = 0; square < squares.length; square++) {
            locks.writeBytes(lockHash(salt, square, squares[square]));
        }

        return base64(salt) + "." + base64(locks.toByteArray());
    }

    /** @return each square's solution as "xyz", square k is the dial drawn on background k */
    public static String[] squares(RuneDialSet dialSet) {
        String[] squares = new String[RDSGenerator.DIAL_COUNT];
        for (int i = 0; i < squares.length; i++) {
            int[] runes = dialSet.dials()[i].solution;
            squares[dialSet.backgroundOrder()[i]] = "" + runes[0] + runes[1] + runes[2];
        }
        return squares;
    }

    //the lock of one square: a slow hash of its number and its runes, e.g. "7:458".
    //the number is part of it, so the same runes give a different lock on every square
    private static byte[] lockHash(byte[] salt, int square, String runes) {
        try {
            //runs the hash 300 000 times into itself
            PBEKeySpec spec = new PBEKeySpec((square + ":" + runes).toCharArray(), salt, LOCK_ITERATIONS, LOCK_BITS);
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("PBKDF2 is missing from this Java", e);
        }
    }

    private static String base64(byte[] bytes) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}