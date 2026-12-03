package nadiendev.voidminersremastered.expansion.energy.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

import java.util.List;

/** Small procedural drawing helpers (bevels, wells, rounded rects, scaled text, pixel icons) for the energy GUIs. */
public final class PanelKit {
    private PanelKit() {}

    // ------------------------------------------------------------------ colours
    public static int mix(int a, int b, float t) {
        t = Mth.clamp(t, 0f, 1f);
        int ar = a >> 16 & 255, ag = a >> 8 & 255, ab = a & 255;
        int br = b >> 16 & 255, bg = b >> 8 & 255, bb = b & 255;
        return 0xFF000000 | ((int) Mth.lerp(t, ar, br) << 16) | ((int) Mth.lerp(t, ag, bg) << 8) | (int) Mth.lerp(t, ab, bb);
    }

    public static int alpha(int color, int alpha) {
        return (Mth.clamp(alpha, 0, 255) << 24) | (color & 0xFFFFFF);
    }

    public static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    // ------------------------------------------------------------------ surfaces
    /** Raised panel: dark outline, light top/left edge, shadow bottom/right edge, vertical gradient face. */
    public static void raised(GuiGraphicsExtractor g, int x, int y, int w, int h, int top, int bottom) {
        g.fill(x, y, x + w, y + h, 0xFF05060A);
        g.fillGradient(x + 1, y + 1, x + w - 1, y + h - 1, top, bottom);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, alpha(0xFFFFFF, 46));
        g.fill(x + 1, y + 1, x + 2, y + h - 1, alpha(0xFFFFFF, 26));
        g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, alpha(0x000000, 90));
        g.fill(x + w - 2, y + 1, x + w - 1, y + h - 1, alpha(0x000000, 60));
    }

    /** Sunken well with an inner shadow (top/left dark, bottom/right faint highlight). */
    public static void inset(GuiGraphicsExtractor g, int x, int y, int w, int h, int fillTop, int fillBottom) {
        g.fill(x, y, x + w, y + h, 0xFF030409);
        g.fillGradient(x + 1, y + 1, x + w - 1, y + h - 1, fillTop, fillBottom);
        g.fill(x + 1, y + 1, x + w - 1, y + 3, alpha(0x000000, 120));
        g.fill(x + 1, y + 1, x + 3, y + h - 1, alpha(0x000000, 80));
        g.fill(x, y + h - 1, x + w, y + h, alpha(0xFFFFFF, 30));
        g.fill(x + w - 1, y, x + w, y + h, alpha(0xFFFFFF, 22));
    }

    private static int insetFor(int row, int h, int r) {
        int d = Math.min(row, h - 1 - row);
        if (d >= r) return 0;
        double dy = r - d - 0.5;
        return (int) Math.ceil(r - Math.sqrt(Math.max(0, (double) r * r - dy * dy)));
    }

    public static void roundRect(GuiGraphicsExtractor g, int x, int y, int w, int h, int r, int color) {
        for (int row = 0; row < h; row++) {
            int in = insetFor(row, h, r);
            g.fill(x + in, y + row, x + w - in, y + row + 1, color);
        }
    }

    /** Row inset of a rounded rect, to clip custom fills to its outline. */
    public static int roundInset(int row, int h, int r) {
        return insetFor(row, h, r);
    }

    // ------------------------------------------------------------------ text
    public static int width(Font font, String text, float scale) {
        return Mth.ceil(font.width(text) * scale);
    }

    public static void text(GuiGraphicsExtractor g, Font font, String text, int x, int y, float scale, int color, boolean shadow) {
        if (scale == 1f) {
            g.text(font, text, x, y, color, shadow);
            return;
        }
        g.pose().pushMatrix();
        g.pose().translate((float) x, (float) y);
        g.pose().scale(scale, scale);
        g.text(font, text, 0, 0, color, shadow);
        g.pose().popMatrix();
    }

    /** Text centred on cx. */
    public static void centered(GuiGraphicsExtractor g, Font font, String text, int cx, int y, float scale, int color, boolean shadow) {
        text(g, font, text, cx - width(font, text, scale) / 2, y, scale, color, shadow);
    }

    /** Right aligned text ending at rightX. */
    public static void right(GuiGraphicsExtractor g, Font font, String text, int rightX, int y, float scale, int color, boolean shadow) {
        text(g, font, text, rightX - width(font, text, scale), y, scale, color, shadow);
    }

    /** Word-wrapped text (unscaled). Returns the number of lines drawn (max maxLines). */
    public static int wrapped(GuiGraphicsExtractor g, Font font, FormattedText text, int x, int y, int maxWidth, int maxLines, int color) {
        List<FormattedCharSequence> lines = font.split(text, maxWidth);
        int count = Math.min(lines.size(), maxLines);
        for (int i = 0; i < count; i++) {
            g.text(font, lines.get(i), x, y + i * (font.lineHeight + 1), color, false);
        }
        return count;
    }

    /** Pill badge with a coloured dot. Returns its width. */
    public static int badge(GuiGraphicsExtractor g, Font font, int x, int y, String text, int dotColor, int textColor) {
        int w = font.width(text) + 15;
        int h = font.lineHeight + 4;
        roundRect(g, x, y, w, h, 3, 0xFF05060A);
        roundRect(g, x + 1, y + 1, w - 2, h - 2, 2, 0xFF171B27);
        g.fill(x + 5, y + h / 2 - 1, x + 8, y + h / 2 + 2, dotColor);
        g.fill(x + 4, y + h / 2, x + 9, y + h / 2 + 1, alpha(dotColor, 90));
        g.text(font, text, x + 12, y + 2, textColor, false);
        return w;
    }

    // ------------------------------------------------------------------ pixel icons (7x7, '#' = pixel)
    /** Draws a pixel icon so that the bounding box of its set pixels is centred on (cx, cy). */
    public static void iconCentered(GuiGraphicsExtractor g, String[] rows, int cx, int cy, int color) {
        int minX = Integer.MAX_VALUE, maxX = -1, minY = Integer.MAX_VALUE, maxY = -1;
        for (int r = 0; r < rows.length; r++) {
            for (int c = 0; c < rows[r].length(); c++) {
                if (rows[r].charAt(c) != '#') continue;
                minX = Math.min(minX, c);
                maxX = Math.max(maxX, c);
                minY = Math.min(minY, r);
                maxY = Math.max(maxY, r);
            }
        }
        if (maxX < 0) return;
        int width = maxX - minX + 1;
        int height = maxY - minY + 1;
        icon(g, rows, cx - width / 2 - minX, cy - height / 2 - minY, color);
    }

    public static void icon(GuiGraphicsExtractor g, String[] rows, int x, int y, int color) {
        for (int r = 0; r < rows.length; r++) {
            String row = rows[r];
            for (int c = 0; c < row.length(); c++) {
                if (row.charAt(c) == '#') g.fill(x + c, y + r, x + c + 1, y + r + 1, color);
            }
        }
    }
}
