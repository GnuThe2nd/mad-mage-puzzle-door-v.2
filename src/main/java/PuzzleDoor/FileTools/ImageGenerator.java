package PuzzleDoor.FileTools;

import PuzzleDoor.Runes.RDSGenerator;
import PuzzleDoor.Runes.RuneDial;
import PuzzleDoor.Runes.RuneDialSet;

import javax.imageio.ImageIO;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class ImageGenerator {

    /** One handout per dial. */
    public static final int HANDOUT_COUNT = RDSGenerator.DIAL_COUNT;

    private static final double RUNE_SCALING_FACTOR = 1.4;
    private static final Font LEVEL_FONT = new Font("Arial", Font.BOLD, 120);

    /** handpicked positions for each of the 9 rune slots on the handout. adjust if needed */
    private static final int[][] RUNE_COORDINATES = {
            {615, 250}, // 0
            {843, 345}, // 1
            {968, 560}, // 2
            {923, 800}, // 3
            {740, 952}, // 4
            {487, 960}, // 5
            {302, 795}, // 6
            {257, 555}, // 7
            {380, 340}  // 8
    };

    private final BufferedImage[] backgrounds; // one per handout position
    private final BufferedImage[] runes;       // one per rune, already scaled to drawing size
    private final BufferedImage[] selectors;   // one per slot the rune path can enter at
    private final BufferedImage[] arrows;      // one per slot the arrow can point to

    /** Loads every image the handouts need from the assets folder.*/
    public ImageGenerator(Path assetsDir) throws IOException {
        this.backgrounds = loadAll(assetsDir.resolve("backgrounds"), "", HANDOUT_COUNT);
        this.runes = scaleAll(loadAll(assetsDir.resolve("runes"), "", RuneDial.RUNE_COUNT));
        this.selectors = loadAll(assetsDir.resolve("selector_positions"), "RunePath_Selector_", RuneDial.RUNE_COUNT);
        this.arrows = loadAll(assetsDir.resolve("triangle_positions"), "triangle_", RuneDial.RUNE_COUNT);
    }

    /**Draws the handouts for a puzzle and saves them as PNG files named, "Level N.png" in the output folder (created if it doesn't exist)*/
    public void writeHandouts(RuneDialSet dialSet, Path outputDir) throws IOException {
        Files.createDirectories(outputDir);
        List<BufferedImage> handouts = renderHandouts(dialSet);
        RuneDial[] dials = dialSet.dials();

        for (int i = 0; i < handouts.size(); i++) {
            Path file = outputDir.resolve("Level " + dials[i].level + ".png");
            ImageIO.write(handouts.get(i), "png", file.toFile());
        }
    }

    /**
     * Draws the handouts for a puzzle in memory, one per dial, in level order. Nothing is written to disk, so a web server can send
     * the images straight to the browser.
     */
    public List<BufferedImage> renderHandouts(RuneDialSet dialSet) {
        RuneDial[] dials = dialSet.dials();
        int[] runePath = dialSet.runePath();

        List<BufferedImage> handouts = new ArrayList<>(HANDOUT_COUNT);
        for (int i = 0; i < HANDOUT_COUNT; i++) {
            handouts.add(renderHandout(dials[i], runePath[i], i)); // dial i (level order) gets background i
        }
        return handouts;
    }

    /**
     * Draws one handout: background, the 9 runes, the rune path selector (only
     * on some levels), the arrow pointing at the 1st solution rune, and the
     * level number.
     */
    public BufferedImage renderHandout(RuneDial dial, int selectorPosition, int backgroundId) {
        BufferedImage background = backgrounds[backgroundId];
        BufferedImage output = new BufferedImage(background.getWidth(), background.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = output.createGraphics();

        graphics.drawImage(background, 0, 0, null);

        for (int slot = 0; slot < RuneDial.RUNE_COUNT; slot++) {
            graphics.drawImage(runes[dial.runes[slot]], RUNE_COORDINATES[slot][0], RUNE_COORDINATES[slot][1], null);
        }

        if (dial.placeSelectorRune) {
            graphics.drawImage(selectors[selectorPosition], 0, 0, null);
        }

        graphics.drawImage(arrows[slotOf(dial.runes, dial.solution[0])], 0, 0, null);

        graphics.setColor(Color.BLACK);
        graphics.setFont(LEVEL_FONT);
        graphics.drawString("Level " + dial.level, 25, 110);

        graphics.dispose();
        return output;
    }

    public BufferedImage[] getRuneImages() {
        return runes.clone();
    }

    // ---------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------

    /** Loads the images folder/prefix0.png up to folder/prefix(count - 1).png. */
    private static BufferedImage[] loadAll(Path folder, String prefix, int count) throws IOException {
        BufferedImage[] images = new BufferedImage[count];
        for (int i = 0; i < count; i++) {
            images[i] = load(folder.resolve(prefix + i + ".png"));
        }
        return images;
    }

    private static BufferedImage load(Path file) throws IOException {
        if (!Files.exists(file)) {
            throw new IOException("Missing image: " + file.toAbsolutePath());
        }
        BufferedImage image = ImageIO.read(file.toFile());
        if (image == null) {
            throw new IOException("Not a readable image: " + file.toAbsolutePath());
        }
        return image;
    }

    /**Scales all the runes to a better size*/
    private static BufferedImage[] scaleAll(BufferedImage[] images) {
        BufferedImage[] scaled = new BufferedImage[images.length];
        for (int i = 0; i < images.length; i++) {
            scaled[i] = scale(images[i]);
        }
        return scaled;
    }

    /**
     * Scales a rune to its drawing size once, so it doesn't have to be scaled again every time it is drawn
     */
    private static BufferedImage scale(BufferedImage image) {
        int width = (int) (image.getWidth() * RUNE_SCALING_FACTOR);
        int height = (int) (image.getHeight() * RUNE_SCALING_FACTOR);

        BufferedImage scaled = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = scaled.createGraphics();
        graphics.setComposite(AlphaComposite.Src);
        graphics.drawImage(image, 0, 0, width, height, null);
        graphics.dispose();
        return scaled;
    }

    /** @return the slot holding the given rune */
    private static int slotOf(int[] runes, int rune) {
        for (int slot = 0; slot < runes.length; slot++) {
            if (runes[slot] == rune) return slot;
        }
        throw new IllegalArgumentException("Rune " + rune + " is not on the dial");
    }
}