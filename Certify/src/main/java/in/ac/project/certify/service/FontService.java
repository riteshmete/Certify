package in.ac.project.certify.service;

import org.springframework.stereotype.Service;

import java.awt.Font;
import java.awt.FontFormatException;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.font.TextAttribute;
import java.awt.font.TextLayout;
import java.io.IOException;
import java.io.InputStream;
import java.text.AttributedString;
import java.util.HashMap;
import java.util.Map;

/** Loads the fonts from resources/fonts and draws text with them. */
@Service
public class FontService {

    private static final String MARATHI_FONT = "Noto Sans Devanagari";
    // The Marathi font has no English letters, so those are drawn with this font.
    private static final String ENGLISH_FONT = "Noto Sans";

    private static final Map<String, String> FONT_FILES = Map.ofEntries(
            Map.entry("Times New Roman", "TimesNewRoman-Regular.ttf"),
            Map.entry("Arial", "Arial-Regular.ttf"),
            Map.entry("Georgia", "Georgia-Regular.ttf"),
            Map.entry("Great Vibes", "GreatVibes-Regular.ttf"),
            Map.entry("Alex Brush", "AlexBrush-Regular.ttf"),
            Map.entry("Allura", "Allura-Regular.ttf"),
            Map.entry("Dancing Script", "DancingScript-Regular.ttf"),
            Map.entry("Playfair Display", "PlayfairDisplay-Regular.ttf"),
            Map.entry("Cinzel", "Cinzel-Regular.ttf"),
            Map.entry("Montserrat", "Montserrat-Regular.ttf"),
            Map.entry("Courier New", "CourierNew-Regular.ttf"),
            Map.entry("Verdana", "Verdana-Regular.ttf"),
            Map.entry("Trebuchet MS", "TrebuchetMS-Regular.ttf"),
            Map.entry("Impact", "Impact-Regular.ttf"),
            Map.entry(MARATHI_FONT, "NotoSansDevanagari-Regular.ttf"),
            Map.entry(ENGLISH_FONT, "NotoSans-Regular.ttf")
    );

    private final Map<String, Font> fonts = new HashMap<>();

    public FontService() throws IOException, FontFormatException {
        for (String name : FONT_FILES.keySet()) {
            try (InputStream file = getClass().getResourceAsStream("/fonts/" + FONT_FILES.get(name))) {
                fonts.put(name, Font.createFont(Font.TRUETYPE_FONT, file));
            }
        }
    }

    public boolean isSupported(String fontName) {
        return fonts.containsKey(fontName);
    }

    public Font getFont(String fontName, int style, int size) {
        return fonts.get(fontName).deriveFont(style, (float) size);
    }

    public boolean canDisplay(String text, String fontName) {
        Font font = fonts.get(fontName);
        Font secondFont = fontName.equals(MARATHI_FONT) ? fonts.get(ENGLISH_FONT) : font;
        return text.codePoints().allMatch(letter -> font.canDisplay(letter) || secondFont.canDisplay(letter));
    }

    public void drawCentered(Graphics2D g2d, String text, Font font, int centerX, int centerY) {
        // canDisplayUpTo returns -1 when the font has every letter of the text.
        if (font.canDisplayUpTo(text) != -1) {
            drawMixedText(g2d, text, font, centerX, centerY);
            return;
        }

        g2d.setFont(font);
        FontMetrics metrics = g2d.getFontMetrics();
        int x = centerX - metrics.stringWidth(text) / 2;
        int y = centerY + (metrics.getAscent() - metrics.getDescent()) / 2;
        g2d.drawString(text, x, y);
    }

    /** Draws a name with both Marathi and English letters, using the right font for each letter. */
    private void drawMixedText(Graphics2D g2d, String text, Font font, int centerX, int centerY) {
        Font englishFont = getFont(ENGLISH_FONT, font.getStyle(), font.getSize());

        AttributedString mixedText = new AttributedString(text);
        mixedText.addAttribute(TextAttribute.FONT, font);
        for (int i = 0; i < text.length(); i++) {
            if (!font.canDisplay(text.charAt(i))) {
                mixedText.addAttribute(TextAttribute.FONT, englishFont, i, i + 1);
            }
        }

        TextLayout layout = new TextLayout(mixedText.getIterator(), g2d.getFontRenderContext());
        float x = centerX - layout.getAdvance() / 2;
        float y = centerY + (layout.getAscent() - layout.getDescent()) / 2;
        layout.draw(g2d, x, y);
    }
}
