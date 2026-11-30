package PuzzleDoor.Web;

import PuzzleDoor.Runes.RDSGenerator;
import PuzzleDoor.Runes.RuneDialSet;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.*;

public final class FinalDoorLink {

    // must match ITERATIONS in web/final/index.html
    private static final int ITERATIONS = 2_000_000;
    private static final SecureRandom RANDOM = new SecureRandom();

    // returns salt.boardHash.validHashes, the part after the # in /final/#...
    public static String fragment(RuneDialSet dialSet) {
        String[] squares = squares(dialSet);

        byte[] salt = new byte[16];
        do {
            RANDOM.nextBytes(salt); //assigns random bits for the salt
        } while (hasFalseMatch(salt, squares)); //needed for an edgecase

        List<String> valid = new ArrayList<>();
        for (String square : squares) {
            valid.add(HexFormat.of().formatHex(squareHash(salt, square))); //gives every squares solution as a hex, since it easy to sort
        }
        Collections.sort(valid); // sorted, so the order says nothing about the squares
        byte[] validHashes = HexFormat.of().parseHex(String.join("", valid));  //join all hexes into a valid string

        return base64(salt) + "." + base64(boardHash(salt, String.join("", squares))) + "." + base64(validHashes);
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

    //to make the link shorter, all squares keep only the first 4 bytes.
    //due to this, there is a bloody edgecase, where 2 different squares share these 4 first bytes
    //this doesnt affect solving the thing BUT it will make a square marked as wrong, even though it is correct
    //to solve this, i just chose to choose a new salt and try again...
    //if its stupid and it works, its stupid but it works
    //according to Claude opus 5.5, the edgecase happens in 1/290 000. do with that what you will, but i didnt like it
    private static boolean hasFalseMatch(byte[] salt, String[] squares) {
        Set<String> solutions = new HashSet<>(Arrays.asList(squares));
        Set<String> validHashes = new HashSet<>();
        for (String square : squares) {
            validHashes.add(HexFormat.of().formatHex(squareHash(salt, square)));
        }
        for (int n = 0; n < 1000; n++) {
            String combination = String.format("%03d", n); //pads numbers with 0. 7 becomes "007" and 526 becomes "526"
            if (combination.contains("9")) continue; // runes only go 0-8
            if (!solutions.contains(combination) && validHashes.contains(HexFormat.of().formatHex(squareHash(salt, combination)))) {
                return true; // a wrong combination looks valid, so this salt is bad
            }
        }
        return false;
    }

    private static byte[] boardHash(byte[] salt, String board) {
        try {
            //runs the hash 2 million times into itself
            PBEKeySpec spec = new PBEKeySpec(board.toCharArray(), salt, ITERATIONS, 128);
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("PBKDF2 is missing from this Java", e);
        }
    }

    private static byte[] squareHash(byte[] salt, String square) {
        try {
            MessageDigest sha = MessageDigest.getInstance("SHA-256");
            sha.update(salt);
            //returns the 32-byte hash, shortened to the first 4 characters
            return Arrays.copyOf(sha.digest(square.getBytes(StandardCharsets.US_ASCII)), 4);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("SHA-256 is missing from this Java", e);
        }
    }

    private static String base64(byte[] bytes) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}