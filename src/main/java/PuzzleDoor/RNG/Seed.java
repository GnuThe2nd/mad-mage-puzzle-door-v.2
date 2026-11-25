package PuzzleDoor.RNG;

import java.util.Locale;
import java.util.regex.Pattern;

public final class Seed {

    public static final int MAX_LENGTH = 20;

    private static final Pattern ALLOWED = Pattern.compile("[a-z0-9]+");

    public static String normalize(String raw) {
        if (raw == null) {
            throw new IllegalArgumentException("PuzzleDoor.RNG.Seed is missing");
        }

        //remove whitespaces in the beginning and end, also change all to lowercase for simplicyty
        String cleaned = raw.strip().toLowerCase(Locale.ROOT);

        if (cleaned.isEmpty()) {
            throw new IllegalArgumentException("PuzzleDoor.RNG.Seed must not be empty");
        }
        if (cleaned.length() > MAX_LENGTH) {
            throw new IllegalArgumentException(
                    "PuzzleDoor.RNG.Seed must be at most " + MAX_LENGTH + " characters long");
        }
        if (!ALLOWED.matcher(cleaned).matches()) {
            throw new IllegalArgumentException(
                    "PuzzleDoor.RNG.Seed may only contain letters a-z and numbers 0-9");
        }

        return cleaned;

    }
}