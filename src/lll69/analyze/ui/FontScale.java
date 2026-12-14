package lll69.analyze.ui;

import javax.swing.*;
import javax.swing.plaf.FontUIResource;
import java.awt.*;

public class FontScale {
    public static float scale = 1f;
    public static float tableRowScale = 1f;

    public static void applyScale() {
        UIDefaults defaults = UIManager.getLookAndFeelDefaults();
        Object[] keys = defaults.keySet().toArray();
        for (Object key : keys) {
            Object value = defaults.get(key);
            if (value instanceof Font) {
                Font font = (Font) value;
                if (font instanceof WrappedFontUIResource) {
                    font = ((WrappedFontUIResource) font).baseFont;
                }
                defaults.put(key, new WrappedFontUIResource(font, scale));
            }
        }
    }

    private static class WrappedFontUIResource extends FontUIResource {
        final Font baseFont;

        WrappedFontUIResource(Font baseFont, float scale) {
            super(baseFont.deriveFont(baseFont.getStyle(), baseFont.getSize2D() * scale));
            this.baseFont = baseFont;
        }
    }
}
