package PuzzleDoor.RNG;

import java.util.random.RandomGenerator;
import java.util.random.RandomGeneratorFactory;

public class RNG {

    // Naming the algorithm should give the same sequence across JDK versions.
    private static final String ALGORITHM = "L64X128MixRandom";

    private final String seed;
    private final RandomGenerator generator;

    public RNG(String seed) {
        if (seed == null || seed.isBlank()) {
            throw new IllegalArgumentException("Seed must not be empty");
        }
        this.seed = seed;
        this.generator = RandomGeneratorFactory.of(ALGORITHM).create(seed.hashCode());
    }

    public int nextInt(int bound) {
        return generator.nextInt(bound);
    }

    /** Fisher-Yates shuffle*/
    public void shuffle(int[] targetArray) {
        for (int i = targetArray.length - 1; i > 0; i--) {
            int j = nextInt(i + 1);
            int temp = targetArray[i];
            targetArray[i] = targetArray[j];
            targetArray[j] = temp;
        }
    }
}