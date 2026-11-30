package PuzzleDoor.FileTools;

import PuzzleDoor.Passcode.Passcode;
import PuzzleDoor.Passcode.PasscodeSet;
import PuzzleDoor.Runes.RuneDial;
import PuzzleDoor.Runes.RuneDialSet;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.graphics.image.JPEGFactory;
import org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.apache.pdfbox.pdmodel.interactive.action.PDActionURI;
import org.apache.pdfbox.pdmodel.interactive.annotation.PDAnnotationLink;
import org.apache.pdfbox.pdmodel.interactive.annotation.PDBorderStyleDictionary;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

// Packs a puzzle into a PDF (answer key + handouts) for printing or a ZIP (answer key PDF + handout PNGs) for digital solutions
public final class FileCompactor {

    public enum Format { PDF, ZIP }

    private static final float MARGIN = 40; //used to scale the PDF
    private static final float JPEG_QUALITY = 0.9f;

    private final ImageGenerator imageGenerator;

    public FileCompactor(ImageGenerator imageGenerator) {
        this.imageGenerator = imageGenerator;
    }

    public void write(Format format, RuneDialSet dialSet, PasscodeSet passcodeSet, String finalDoorLink, Path file) throws IOException {
        if (file.getParent() != null) { //if the filepath folders are missing, create them
            Files.createDirectories(file.getParent());
        }
        try (OutputStream out = Files.newOutputStream(file)) {
            write(format, dialSet, passcodeSet, finalDoorLink, out);
        }
    }

    public void write(Format format, RuneDialSet dialSet, PasscodeSet passcodeSet, String finalDoorLink, OutputStream out) throws IOException {
        switch (format) {
            case PDF -> writePdf(dialSet, passcodeSet, finalDoorLink, out);
            case ZIP -> writeZip(dialSet, passcodeSet, finalDoorLink, out);
        }
    }

    // ---------------------------------------------------------------
    // ZIP
    // ---------------------------------------------------------------

    private void writeZip(RuneDialSet dialSet, PasscodeSet passcodeSet, String finalDoorLink, OutputStream out) throws IOException {
        ZipOutputStream zip = new ZipOutputStream(out); //add here to include in the zip

        ByteArrayOutputStream answerKey = new ByteArrayOutputStream(); // holds the answer key PDF in memory
        writeAnswerKeyPdf(dialSet, passcodeSet, finalDoorLink, answerKey); //pdf now exists in memory as bytes
        zip.putNextEntry(new ZipEntry("Answer key.pdf")); // new file in the ZIP
        zip.write(answerKey.toByteArray()); //add bytes to pdf
        zip.closeEntry(); //save pdf in zip

        //add the images to the files as well
        RuneDial[] dials = dialSet.dials();
        for (int i = 0; i < dials.length; i++) {
            zip.putNextEntry(new ZipEntry("Level " + dials[i].level + ".png"));
            ImageIO.write(renderHandout(dialSet, i), "png", zip);
            zip.closeEntry();
        }
        zip.finish(); //export
    }

    // ---------------------------------------------------------------
    // PDF
    // ---------------------------------------------------------------

    private void writePdf(RuneDialSet dialSet, PasscodeSet passcodeSet, String finalDoorLink, OutputStream out) throws IOException {
        try (PDDocument document = new PDDocument()) {
            addAnswerKey(document, dialSet, passcodeSet, finalDoorLink);
            addHandoutPages(document, dialSet);
            document.save(out);
        }
    }

    private void writeAnswerKeyPdf(RuneDialSet dialSet, PasscodeSet passcodeSet, String finalDoorLink, OutputStream out)
            throws IOException {
        try (PDDocument document = new PDDocument()) {
            addAnswerKey(document, dialSet, passcodeSet, finalDoorLink);
            document.save(out);
        }
    }

    private void addAnswerKey(PDDocument document, RuneDialSet dialSet, PasscodeSet passcodeSet,
                              String finalDoorLink) throws IOException {
        BufferedImage[] runeImages = imageGenerator.getRuneImages();
        PDImageXObject[] runePictures = new PDImageXObject[runeImages.length];
        for (int i = 0; i < runeImages.length; i++) {
            runePictures[i] = LosslessFactory.createFromImage(document, runeImages[i]);
        }

        RuneDial[] dials = dialSet.dials();
        int start = dialSet.startingIndex();

        try (AnswerKeyPages pages = new AnswerKeyPages(document, runePictures)) {
            pages.title("Puzzle door - DM answer key");
            pages.text("Seed: " + dialSet.seed());
            pages.text("Final door link:");
            pages.link(finalDoorLink);
            pages.row(MARGIN, "Rune path start, slot " + start, new int[]{dials[0].runes[start]});

            for (int i = 0; i < dials.length; i++) {
                List<Passcode> passcodes = passcodeSet.forLevel(dials[i].level);
                pages.level(dials[i].level, passcodeSet.doorNumbers()[i], passcodes.size() + 1);
                for (Passcode passcode : passcodes) {
                    pages.row("Passcode " + passcode.level() + "-" + passcode.otherLevel(), passcode.runes());
                }
                pages.row("Puzzle door", dials[i].solution);
            }
        }
    }

    private void addHandoutPages(PDDocument document, RuneDialSet dialSet) throws IOException {
        PDRectangle a4 = PDRectangle.A4;

        for (int i = 0; i < dialSet.dials().length; i++) {
            BufferedImage handout = renderHandout(dialSet, i);
            PDImageXObject image = JPEGFactory.createFromImage(document, handout, JPEG_QUALITY);

            float scale = Math.min((a4.getWidth() - 2 * MARGIN) / handout.getWidth(),
                    (a4.getHeight() - 2 * MARGIN) / handout.getHeight());
            float width = handout.getWidth() * scale;
            float height = handout.getHeight() * scale;

            PDPage page = new PDPage(a4);
            document.addPage(page);
            try (PDPageContentStream content = new PDPageContentStream(document, page)) {
                content.drawImage(image, (a4.getWidth() - width) / 2, (a4.getHeight() - height) / 2, width, height);
            }
        }
    }

    // ---------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------

    private BufferedImage renderHandout(RuneDialSet dialSet, int i) {
        return imageGenerator.renderHandout(dialSet.dials()[i], dialSet.runePath()[i], dialSet.backgroundOrder()[i]);
    }

    /** Writes the answer key top to bottom, starting a new page when the current one is full. */
    //Claude Opus 5.5 was used here for formatting
    private static final class AnswerKeyPages implements AutoCloseable {

        private static final float LABEL_X = 60;
        private static final float RUNES_X = 180;
        private static final float RUNE_SIZE = 28;
        private static final float RUNE_SLOT = 100;
        private static final float ROW_HEIGHT = 36;
        private static final float LEVEL_HEADING_HEIGHT = 34;
        private static final int LINK_CHARS = 100; // characters per line, Courier 8 fits about 107

        private final PDDocument document;
        private final PDImageXObject[] runePictures;
        private final PDFont regular;
        private final PDFont bold;
        private final PDFont mono;

        private PDPage page;
        private PDPageContentStream content;
        private float y; // PDF y counts up from the bottom of the page

        AnswerKeyPages(PDDocument document, PDImageXObject[] runePictures) throws IOException {
            this.document = document;
            this.runePictures = runePictures;
            this.regular = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
            this.bold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
            this.mono = new PDType1Font(Standard14Fonts.FontName.COURIER);
            newPage();
        }

        void title(String text) throws IOException {
            y -= 18;
            write(bold, 18, MARGIN, y, text);
            y -= 10;
        }

        void text(String text) throws IOException {
            makeRoom(16);
            y -= 16;
            write(regular, 11, MARGIN, y, text);
        }

        // the link split into lines, with one clickable area over all of them
        void link(String url) throws IOException {
            int lines = (url.length() + LINK_CHARS - 1) / LINK_CHARS; // rounded up
            makeRoom(lines * 11 + 3);
            float top = y;
            for (int i = 0; i < url.length(); i += LINK_CHARS) {
                y -= 11;
                write(mono, 8, MARGIN, y, url.substring(i, Math.min(url.length(), i + LINK_CHARS)));
            }

            PDAnnotationLink clickable = new PDAnnotationLink();
            clickable.setRectangle(new PDRectangle(MARGIN, y - 3, LINK_CHARS * 4.8f, top - y + 3));
            PDBorderStyleDictionary noBorder = new PDBorderStyleDictionary();
            noBorder.setWidth(0);
            clickable.setBorderStyle(noBorder);
            PDActionURI action = new PDActionURI();
            action.setURI(url);
            clickable.setAction(action);
            page.getAnnotations().add(clickable);
        }

        // keeps a level's heading and all its rows on the same page
        void level(int level, int door, int rowCount) throws IOException {
            makeRoom(LEVEL_HEADING_HEIGHT + rowCount * ROW_HEIGHT);
            y -= LEVEL_HEADING_HEIGHT;
            write(bold, 13, MARGIN, y, "Level " + level);
            write(regular, 11, MARGIN + 70, y, "Door number " + roman(door) + " (" + door + ")");
        }

        private static String roman(int number) {
            int[] values = {10, 9, 5, 4, 1};
            String[] symbols = {"X", "IX", "V", "IV", "I"};
            StringBuilder roman = new StringBuilder();
            for (int i = 0; i < values.length; i++) {
                while (number >= values[i]) {
                    roman.append(symbols[i]);
                    number -= values[i];
                }
            }
            return roman.toString();
        }

        void row(String label, int[] runes) throws IOException {
            row(LABEL_X, label, runes);
        }

        void row(float labelX, String label, int[] runes) throws IOException {
            makeRoom(ROW_HEIGHT);
            y -= ROW_HEIGHT;
            float textY = y + RUNE_SIZE / 2 - 4;
            write(regular, 11, labelX, textY, label);

            float x = RUNES_X;
            for (int rune : runes) {
                PDImageXObject picture = runePictures[rune];
                float width = RUNE_SIZE * picture.getWidth() / picture.getHeight();
                content.drawImage(picture, x, y, width, RUNE_SIZE);
                write(regular, 11, x + width + 5, textY, RuneDial.getDialRuneNames(new int[]{rune}).get(0));
                x += RUNE_SLOT;
            }
        }

        private void makeRoom(float height) throws IOException {
            if (y - height < MARGIN) {
                newPage();
            }
        }

        private void newPage() throws IOException {
            if (content != null) {
                content.close();
            }
            page = new PDPage(PDRectangle.A4);
            document.addPage(page);
            content = new PDPageContentStream(document, page);
            y = PDRectangle.A4.getHeight() - MARGIN;
        }

        private void write(PDFont font, float size, float x, float y, String text) throws IOException {
            content.beginText();
            content.setFont(font, size);
            content.newLineAtOffset(x, y);
            content.showText(text);
            content.endText();
        }

        @Override
        public void close() throws IOException {
            content.close();
        }
    }
}