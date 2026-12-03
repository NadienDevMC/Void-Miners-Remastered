package nadiendev.voidminersremastered.expansion.energy.client;

import nadiendev.voidminersremastered.VoidMinersRemastered;
import nadiendev.voidminersremastered.expansion.energy.block.entity.VoidReservoirBE;
import nadiendev.voidminersremastered.expansion.energy.common.EnergyUtil;
import nadiendev.voidminersremastered.expansion.energy.menu.VoidBatteryMenu;
import nadiendev.voidminersremastered.init.ModRarities;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

import java.util.ArrayList;
import java.util.List;

/**
 * Void Battery GUI, drawn procedurally (no textures). Layout (256 x 202):
 * <pre>
 *  +--------------------------------------------------+
 *  |  [ title, tier accent ]                          |
 *  | +----+ +------------------+ +----------------+  |
 *  | |gauge| | STORED  big      | |  FACES         |  |
 *  | |     | | capacity | charge| |    [top]       |  |
 *  | |     | | net flow + ETA   | | [L][F][R][K]   |  |
 *  | |     | | history: stored  | |    [bot]       |  |
 *  | |     | | history: flow    | | legend / quick |  |
 *  | +----+ +------------------+ +----------------+  |
 *  | [structure badge] [heat badge]        [tier]     |
 *  +--------------------------------------------------+
 * </pre>
 * Ideas taken from the energy GUIs of Mekanism (tall gauge + dark info screen + history graph + side configuration),
 * Powah (big readout with unit), Flux Networks (rounded dark panels, status chips) and Oritech (layered bevelled panels).
 */
public class VoidBatteryScreen extends AbstractContainerScreen<VoidBatteryMenu> {
    private static final int W = 256;
    private static final int H = 214;

    // gauge
    private static final int GX = 18;
    private static final int GY = 34;
    private static final int GW = 22;
    private static final int GH = 132;
    private static final int GR = 5;

    // middle (info) panel
    private static final int MX = 48;
    private static final int MY = 30;
    private static final int MW = 114;
    private static final int MH = 154;
    private static final int FOOTER_Y = 188;

    // tabs (chips inside the title bar)
    private static final int TAB_W = 52;
    private static final int TAB_H = 13;

    // right (faces) panel
    private static final int RX = 168;
    private static final int RW = 82;
    private static final int CELL = 18;
    private static final int GAP = 2;
    // faces panel vertical layout (relative to the panel top): header 5, cross 20..78, legend 82.., then quick row and transfer
    private static final int CROSS_Y = 20;
    private static final int LEGEND_Y = 82;

    // history
    private static final int SAMPLE_EVERY = 5;
    private static final int HISTORY = 56;

    private static final int[] MODE_COLORS = {0xFF3B82F6, 0xFFF59E0B, 0xFF22C55E, 0xFF7A8294};
    private static final String[] MODE_SHORT = {"IN", "OUT", "I/O", "OFF"};

    private static final String[][] ICONS = {
            // input: arrow down onto a plate
            {"...#...", "...#...", "#..#..#", ".#.#.#.", "..###..", "...#...", "#######"},
            // output: arrow up from a plate
            {"...#...", "..###..", ".#.#.#.", "#..#..#", "...#...", "...#...", "#######"},
            // both: double arrow
            {"...#...", "..###..", ".#.#.#.", "...#...", ".#.#.#.", "..###..", "...#..."},
            // closed: cross
            {"#.....#", ".#...#.", "..#.#..", "...#...", "..#.#..", ".#...#.", "#.....#"}
    };

    private record FaceCell(String shortKey, String nameKey, Direction face, int x, int y) {}

    private final long[] energyHistory = new long[HISTORY];
    private final long[] flowHistory = new long[HISTORY];
    private int samples = 0;
    private int tickCounter = 0;
    private float partial = 0f;
    private boolean wirelessTab = false;

    private static final String[] GHOST_INFINITE = {".##.##.", "#..#..#", "#..#..#", ".##.##."};
    private static final String[] GHOST_DIMENSIONAL = {".#####.", "#.....#", "#.###.#", "#.###.#", "#.....#", ".#####."};

    public VoidBatteryScreen(VoidBatteryMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, W, H);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (tickCounter++ % SAMPLE_EVERY != 0) return;
        long capacity = Math.max(1, menu.capacity());
        long fraction = Math.round(1_000_000.0 * Mth.clamp((double) menu.energy() / capacity, 0.0, 1.0));
        if (samples == HISTORY) {
            System.arraycopy(energyHistory, 1, energyHistory, 0, HISTORY - 1);
            System.arraycopy(flowHistory, 1, flowHistory, 0, HISTORY - 1);
            samples--;
        }
        energyHistory[samples] = fraction;
        flowHistory[samples] = menu.netFlow();
        samples++;
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        // everything is drawn in extractBackground
    }

    // ------------------------------------------------------------------ helpers
    private int tierColor() {
        String tier = VoidMinersRemastered.TIERS.get(Math.min(menu.tierIndex(), VoidMinersRemastered.TIERS.size() - 1));
        return 0xFF000000 | ModRarities.getColorForCrystal(tier).getTextColor().getValue();
    }

    private String tierName() {
        return EnergyUtil.tierDisplayName(VoidMinersRemastered.TIERS.get(Math.min(menu.tierIndex(), VoidMinersRemastered.TIERS.size() - 1)));
    }

    private static String grouped(long value) {
        return String.format("%,d", value);
    }

    private static String duration(long ticks) {
        long seconds = ticks / 20;
        if (seconds > 86400L * 365) return "∞";
        long d = seconds / 86400;
        long h = seconds % 86400 / 3600;
        long m = seconds % 3600 / 60;
        long s = seconds % 60;
        if (d > 0) return d + "d " + h + "h";
        if (h > 0) return h + "h " + m + "m";
        if (m > 0) return m + "m " + s + "s";
        return s + "s";
    }

    private static String signedFlow(long flow) {
        return (flow > 0 ? "+" : flow < 0 ? "-" : "") + EnergyUtil.format(Math.abs(flow)) + "/t";
    }

    private static int flowColor(long flow) {
        return flow > 0 ? 0xFF55FF7F : flow < 0 ? 0xFFFF6B6B : 0xFFA9B0C0;
    }

    /** Splits "838.86 TFE" into number and unit. */
    private static String[] splitUnit(String formatted) {
        int space = formatted.lastIndexOf(' ');
        return space < 0 ? new String[]{formatted, ""} : new String[]{formatted.substring(0, space), formatted.substring(space + 1)};
    }

    /** Scale (<= max) so that text fits maxWidth. */
    private float fit(String text, float max, int maxWidth) {
        int w = Math.max(1, font.width(text));
        return w * max <= maxWidth ? max : (float) maxWidth / w;
    }

    private List<FaceCell> faceCells() {
        // labels are relative to the controller: front = its outward face, left/right as seen by someone looking at it
        Direction facing = menu.facing();
        int ox = leftPos + RX + (RW - (4 * CELL + 3 * GAP)) / 2;
        int oy = topPos + MY + CROSS_Y;
        int step = CELL + GAP;
        List<FaceCell> cells = new ArrayList<>();
        cells.add(new FaceCell("top", "top", Direction.UP, ox + step, oy));
        cells.add(new FaceCell("left", "left", facing.getClockWise(), ox, oy + step));
        cells.add(new FaceCell("front", "front", facing, ox + step, oy + step));
        cells.add(new FaceCell("right", "right", facing.getCounterClockWise(), ox + 2 * step, oy + step));
        cells.add(new FaceCell("back", "back", facing.getOpposite(), ox + 3 * step, oy + step));
        cells.add(new FaceCell("bottom", "bottom", Direction.DOWN, ox + step, oy + 2 * step));
        return cells;
    }

    private int quickX(int index) {
        int total = 3 * 24 + 2 * 3;
        return leftPos + RX + (RW - total) / 2 + index * 27;
    }

    /** Legend entries (colour square + short text) that fit in one row, otherwise two rows. */
    private int legendRows() {
        int total = 0;
        for (String text : MODE_SHORT) total += 6 + PanelKit.width(font, text, 0.5f);
        return total + 3 * 4 <= RW - 8 ? 1 : 2;
    }

    private int legendY() {
        return topPos + MY + LEGEND_Y;
    }

    private int quickLabelY() {
        return legendY() + legendRows() * 8 + 3;
    }

    private int quickY() {
        return quickLabelY() + 9;
    }

    // ------------------------------------------------------------------ rendering
    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(g, mouseX, mouseY, partialTick);
        partial = partialTick;
        int x = leftPos;
        int y = topPos;
        int tier = tierColor();

        long energy = menu.energy();
        long capacity = Math.max(1, menu.capacity());
        double fraction = Mth.clamp((double) energy / capacity, 0.0, 1.0);
        long flow = menu.netFlow();

        // outer frame (tier tinted) + body
        g.fill(x - 2, y - 2, x + W + 2, y + H + 2, 0xFF020306);
        g.fill(x - 1, y - 1, x + W + 1, y + H + 1, PanelKit.mix(tier, 0xFF000000, 0.35f));
        PanelKit.raised(g, x, y, W, H, 0xFF1A1E2B, 0xFF0D1019);

        menu.wirelessTab = wirelessTab;

        drawTitle(g, x, y, tier, mouseX, mouseY);
        if (wirelessTab) {
            drawWireless(g, x, y, tier, mouseX, mouseY);
        } else {
            drawGauge(g, x + GX, y + GY, tier, fraction, flow);
            drawInfo(g, x + MX, y + MY, tier, energy, capacity, fraction, flow);
            drawFaces(g, x + RX, y + MY, tier, mouseX, mouseY);
        }
        drawFooter(g, x, y + FOOTER_Y, tier);
    }

    private int tabX(int index) {
        return leftPos + W - 12 - 2 * TAB_W - 3 + index * (TAB_W + 3);
    }

    private int tabY() {
        return topPos + 9;
    }

    private void drawTitle(GuiGraphicsExtractor g, int x, int y, int tier, int mouseX, int mouseY) {
        int bx = x + 6;
        int by = y + 6;
        int bw = W - 12;
        PanelKit.raised(g, bx, by, bw, 19, PanelKit.mix(tier, 0xFF000000, 0.55f), PanelKit.mix(tier, 0xFF000000, 0.8f));
        g.fill(bx + 1, by + 17, bx + bw - 1, by + 18, PanelKit.alpha(tier, 220));
        String text = title.getString();
        int available = tabX(0) - (bx + 8) - 6;
        float scale = fit(text, 1f, available);
        int textY = by + (18 - Math.round(font.lineHeight * scale)) / 2;
        PanelKit.text(g, font, text, bx + 8, textY, scale, 0xFFFFFFFF, true);

        String[] keys = {"gui.voidminersremastered.battery.tab_energy", "gui.voidminersremastered.battery.tab_wireless"};
        for (int i = 0; i < 2; i++) {
            boolean selected = (i == 1) == wirelessTab;
            boolean hover = PanelKit.inside(mouseX, mouseY, tabX(i), tabY(), TAB_W, TAB_H);
            int tx = tabX(i);
            int ty = tabY();
            g.fill(tx, ty, tx + TAB_W, ty + TAB_H, selected ? PanelKit.alpha(tier, 255) : 0xFF05060A);
            g.fillGradient(tx + 1, ty + 1, tx + TAB_W - 1, ty + TAB_H - 1,
                    selected ? PanelKit.mix(tier, 0xFF000000, 0.25f) : (hover ? 0xFF2A3042 : 0xFF161A26),
                    selected ? PanelKit.mix(tier, 0xFF000000, 0.55f) : 0xFF0D1019);
            String label = Component.translatable(keys[i]).getString();
            float labelScale = fit(label, 0.85f, TAB_W - 6);
            PanelKit.centered(g, font, label, tx + TAB_W / 2, ty + (TAB_H - Math.round(font.lineHeight * labelScale)) / 2 + 1, labelScale,
                    selected ? 0xFFFFFFFF : 0xFF9AA3B8, false);
        }
    }

    // ---- wireless tab -----------------------------------------------------------
    private int switchX() {
        return leftPos + 12;
    }

    private int switchY() {
        return topPos + 43;
    }

    private void drawWireless(GuiGraphicsExtractor g, int x, int y, int tier, int mouseX, int mouseY) {
        int px = x + 6;
        int py = y + MY;
        int pw = 162;
        int ph = 72;
        PanelKit.inset(g, px, py, pw, ph, 0xFF0B0D15, 0xFF07080E);
        g.enableScissor(px + 1, py + 1, px + pw - 1, py + ph - 1);

        int dim = 0xFF7F8AA3;
        String caption = Component.translatable("gui.voidminersremastered.battery.wireless_caption").getString();
        PanelKit.text(g, font, caption, px + 6, py + 4, fit(caption, 0.75f, pw - 12), dim, false);

        // per-player toggle switch
        boolean on = menu.subscribed();
        boolean enabled = menu.wirelessEnabled();
        int sx = switchX();
        int sy = switchY();
        int sw = 64;
        int sh = 16;
        boolean hover = PanelKit.inside(mouseX, mouseY, sx, sy, sw, sh);
        int accent = !enabled ? MODE_COLORS[3] : on ? MODE_COLORS[2] : 0xFFB04A4A;
        PanelKit.roundRect(g, sx - 1, sy - 1, sw + 2, sh + 2, 5, hover ? 0xFFFFFFFF : PanelKit.mix(accent, 0xFF000000, 0.3f));
        PanelKit.roundRect(g, sx, sy, sw, sh, 4, PanelKit.mix(accent, 0xFF000000, 0.78f));
        int knob = on && enabled ? sx + sw - sh + 1 : sx + 1;
        PanelKit.roundRect(g, knob, sy + 1, sh - 2, sh - 2, 3, accent);
        g.fill(knob + 2, sy + 2, knob + sh - 4, sy + 3, PanelKit.alpha(0xFFFFFF, 90));
        String state = Component.translatable(!enabled ? "gui.voidminersremastered.battery.wireless_disabled"
                : on ? "gui.voidminersremastered.battery.on" : "gui.voidminersremastered.battery.off").getString();
        int textArea = sw - sh;
        int textCenter = on && enabled ? sx + textArea / 2 : sx + sh + textArea / 2;
        float stateScale = fit(state, 0.9f, textArea - 4);
        PanelKit.centered(g, font, state, textCenter, sy + (sh - Math.round(font.lineHeight * stateScale)) / 2 + 1, stateScale, 0xFFFFFFFF, false);
        String you = Component.translatable("gui.voidminersremastered.battery.you").getString();
        PanelKit.text(g, font, you, sx + sw + 6, sy + 4, fit(you, 0.75f, pw - sw - 24), dim, false);

        // status rows
        String range;
        if (menu.hasDimensionalCard()) range = Component.translatable("gui.voidminersremastered.battery.range_dimensional").getString();
        else if (menu.hasInfiniteCard()) range = Component.translatable("gui.voidminersremastered.battery.range_infinite").getString();
        else range = Component.translatable("gui.voidminersremastered.battery.range_local", menu.baseRangeChunks()).getString();

        String chunk;
        int chunkColor;
        if (menu.chunkLoading()) {
            chunk = Component.translatable("gui.voidminersremastered.battery.on").getString();
            chunkColor = 0xFF55FF7F;
        } else if (!menu.hasInfiniteCard() && !menu.hasDimensionalCard()) {
            chunk = Component.translatable("gui.voidminersremastered.battery.chunk_needs_card").getString();
            chunkColor = 0xFF9AA3B8;
        } else if (!menu.cardsChunkLoadConfigured()) {
            chunk = Component.translatable("gui.voidminersremastered.battery.chunk_config_off").getString();
            chunkColor = 0xFFFFA45C;
        } else {
            chunk = Component.translatable("gui.voidminersremastered.battery.off").getString();
            chunkColor = 0xFFFF6B6B;
        }

        String[] labels = {"gui.voidminersremastered.battery.row_range", "gui.voidminersremastered.battery.row_chunks",
                "gui.voidminersremastered.battery.row_subscribed", "gui.voidminersremastered.battery.row_output"};
        String[] values = {range, chunk, String.valueOf(menu.subscriberCount()), EnergyUtil.format(menu.wirelessOutput()) + "/t"};
        int[] colors = {tier, chunkColor, 0xFFE6EAF5, menu.wirelessOutput() > 0 ? 0xFFFFD166 : 0xFFB8C0D4};
        int rowY = py + 29;
        for (int i = 0; i < 4; i++) {
            int ry = rowY + i * 10;
            g.fill(px + 4, ry - 1, px + pw - 4, ry, PanelKit.alpha(0xFFFFFF, 10));
            String label = Component.translatable(labels[i]).getString();
            PanelKit.text(g, font, label, px + 6, ry + 1, 0.85f, dim, false);
            int labelW = PanelKit.width(font, label, 0.85f);
            float valueScale = fit(values[i], 0.85f, pw - 12 - labelW - 6);
            PanelKit.right(g, font, values[i], px + pw - 6, ry + 1, valueScale, colors[i], false);
        }
        g.disableScissor();

        // cards panel
        int cx = x + RX + 4;
        int cy = y + MY;
        int cw = RW - 4;
        PanelKit.inset(g, cx, cy, cw, ph, 0xFF0B0D15, 0xFF07080E);
        String header = Component.translatable("gui.voidminersremastered.battery.cards").getString();
        PanelKit.centered(g, font, header, cx + cw / 2, cy + 4, fit(header, 0.85f, cw - 6), tier, false);
        g.fill(cx + 5, cy + 14, cx + cw - 5, cy + 15, PanelKit.alpha(tier, 110));

        String[] slotLabels = {"gui.voidminersremastered.battery.card_infinite", "gui.voidminersremastered.battery.card_dimensional"};
        for (int i = 0; i < 2; i++) {
            int fx = x + VoidBatteryMenu.CARD_SLOT_X[i] - 1;
            int fy = y + VoidBatteryMenu.CARD_SLOT_Y - 1;
            drawSlotFrame(g, fx, fy, tier, true);
            boolean has = menu.slots.get(i).hasItem();
            if (!has) {
                String[] ghost = i == 0 ? GHOST_INFINITE : GHOST_DIMENSIONAL;
                PanelKit.icon(g, ghost, fx + 1 + (16 - 7) / 2, fy + 1 + (16 - ghost.length) / 2, PanelKit.alpha(tier, 110));
            }
            String label = Component.translatable(slotLabels[i]).getString();
            PanelKit.centered(g, font, label, fx + 9, fy + 22, fit(label, 0.5f, 38), has ? tier : 0xFF7F8AA3, false);
        }
        String hint = Component.translatable("gui.voidminersremastered.battery.cards_hint").getString();
        int hy = cy + 47;
        for (var line : font.split(Component.literal(hint), (int) ((cw - 8) / 0.5f))) {
            g.pose().pushMatrix();
            g.pose().translate((float) cx + 4, (float) hy);
            g.pose().scale(0.5f, 0.5f);
            g.text(font, line, 0, 0, 0xFF6B7488, false);
            g.pose().popMatrix();
            hy += 5;
        }

        // inventory
        int ix = x + VoidBatteryMenu.INV_X - 6;
        int iy = y + MY + ph + 2;
        PanelKit.inset(g, ix, iy, 9 * 18 + 12, MH - ph - 2, 0xFF0B0D15, 0xFF07080E);
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                drawSlotFrame(g, x + VoidBatteryMenu.INV_X + col * 18 - 1, y + VoidBatteryMenu.INV_Y + row * 18 - 1, tier, false);
            }
        }
        for (int col = 0; col < 9; col++) {
            drawSlotFrame(g, x + VoidBatteryMenu.INV_X + col * 18 - 1, y + VoidBatteryMenu.HOTBAR_Y - 1, tier, false);
        }
    }

    private void drawSlotFrame(GuiGraphicsExtractor g, int fx, int fy, int tier, boolean card) {
        g.fill(fx, fy, fx + 18, fy + 18, card ? PanelKit.alpha(tier, 255) : 0xFF030409);
        g.fill(fx + 1, fy + 1, fx + 17, fy + 17, 0xFF0A0C14);
        g.fillGradient(fx + 1, fy + 1, fx + 17, fy + 17, 0xFF111522, 0xFF1A1F2E);
        g.fill(fx + 1, fy + 1, fx + 17, fy + 2, PanelKit.alpha(0x000000, 130));
        g.fill(fx + 1, fy + 1, fx + 2, fy + 17, PanelKit.alpha(0x000000, 90));
        g.fill(fx + 1, fy + 16, fx + 17, fy + 17, PanelKit.alpha(0xFFFFFF, card ? 40 : 20));
    }

    // ---- gauge ---------------------------------------------------------------
    private void drawGauge(GuiGraphicsExtractor g, int gx, int gy, int tier, double fraction, long flow) {
        float time = (minecraft != null && minecraft.level != null ? minecraft.level.getGameTime() : 0) + partial;

        // glow behind the frame
        if (fraction > 0) {
            int pulse = (int) (26 + 12 * Math.sin(time * 0.12));
            for (int i = 3; i >= 1; i--) {
                PanelKit.roundRect(g, gx - 3 - i, gy - 3 - i, GW + 6 + 2 * i, GH + 6 + 2 * i, GR + 3 + i, PanelKit.alpha(tier, pulse / i));
            }
        }
        PanelKit.roundRect(g, gx - 3, gy - 3, GW + 6, GH + 6, GR + 3, 0xFF02030A);
        PanelKit.roundRect(g, gx - 2, gy - 2, GW + 4, GH + 4, GR + 2, PanelKit.mix(tier, 0xFF000000, 0.5f));
        PanelKit.roundRect(g, gx - 1, gy - 1, GW + 2, GH + 2, GR + 1, 0xFF05060C);

        // empty interior
        for (int row = 0; row < GH; row++) {
            int in = PanelKit.roundInset(row, GH, GR);
            int shade = PanelKit.mix(0xFF0B0D16, 0xFF181C2A, row / (float) GH);
            g.fill(gx + in, gy + row, gx + GW - in, gy + row + 1, shade);
        }

        // filled part
        double exact = GH * fraction;
        int filled = (int) Math.ceil(exact);
        int first = GH - filled;
        for (int row = first; row < GH; row++) {
            int in = PanelKit.roundInset(row, GH, GR);
            float t = 1f - row / (float) GH;
            int color = PanelKit.mix(PanelKit.mix(tier, 0xFF000000, 0.55f), PanelKit.mix(tier, 0xFFFFFFFF, 0.3f), t);
            int a = (row == first && filled > exact) ? (int) (255 * (exact - Math.floor(exact))) : 255;
            g.fill(gx + in, gy + row, gx + GW - in, gy + row + 1, PanelKit.alpha(color, a));
            // vertical cylinder shading
            g.fill(gx + in, gy + row, gx + in + 3, gy + row + 1, PanelKit.alpha(0xFFFFFF, 38));
            g.fill(gx + GW - in - 4, gy + row, gx + GW - in, gy + row + 1, PanelKit.alpha(0x000000, 70));
        }
        if (filled > 0) {
            int in = PanelKit.roundInset(first, GH, GR);
            g.fill(gx + in, gy + first, gx + GW - in, gy + first + 1, PanelKit.alpha(0xFFFFFF, 190));

            // moving scanline while charging / discharging
            if (flow != 0) {
                int travel = Math.max(2, filled);
                int offset = (int) ((time * 1.6f) % travel);
                int row = flow > 0 ? GH - 1 - offset : first + offset;
                for (int k = 0; k < 3; k++) {
                    int r = flow > 0 ? row + k : row - k;
                    if (r < first || r >= GH) continue;
                    int inset = PanelKit.roundInset(r, GH, GR);
                    g.fill(gx + inset, gy + r, gx + GW - inset, gy + r + 1, PanelKit.alpha(0xFFFFFF, 90 - k * 28));
                }
            }
        }

        // segment ticks: every 10 %
        for (int i = 1; i < 10; i++) {
            int ty = gy + GH - Math.round(GH * i / 10f);
            g.fill(gx + 3, ty, gx + GW - 3, ty + 1, PanelKit.alpha(0x000000, i == 5 ? 120 : 70));
        }
        int[] marks = {25, 50, 75};
        for (int mark : marks) {
            int ty = gy + GH - Math.round(GH * mark / 100f);
            g.fill(gx - 4, ty, gx - 1, ty + 1, PanelKit.alpha(tier, 255));
            g.fill(gx + GW + 1, ty, gx + GW + 4, ty + 1, PanelKit.alpha(tier, 255));
            PanelKit.right(g, font, String.valueOf(mark), gx - 6, ty - 2, 0.5f, 0xFF8A93A8, false);
        }
        PanelKit.right(g, font, "100", gx - 6, gy - 2, 0.5f, 0xFF8A93A8, false);
        PanelKit.right(g, font, "0", gx - 6, gy + GH - 3, 0.5f, 0xFF8A93A8, false);
    }

    // ---- info ----------------------------------------------------------------
    private void drawInfo(GuiGraphicsExtractor g, int ix, int iy, int tier, long energy, long capacity, double fraction, long flow) {
        PanelKit.inset(g, ix, iy, MW, MH, 0xFF0B0D15, 0xFF07080E);
        g.enableScissor(ix + 1, iy + 1, ix + MW - 1, iy + MH - 1);

        int pad = 6;
        int x0 = ix + pad;
        int inner = MW - 2 * pad;
        int dim = 0xFF7F8AA3;

        // STORED
        PanelKit.text(g, font, Component.translatable("gui.voidminersremastered.battery.stored").getString(), x0, iy + 5, 0.75f, dim, false);
        String[] stored = splitUnit(EnergyUtil.format(energy));
        int numberW = PanelKit.width(font, stored[0], 2f);
        int unitW = font.width(stored[1]);
        if (numberW + 3 + unitW <= inner) {
            PanelKit.text(g, font, stored[0], x0, iy + 14, 2f, 0xFFFFFFFF, true);
            PanelKit.text(g, font, stored[1], x0 + numberW + 3, iy + 14 + 16 - font.lineHeight, 1f, PanelKit.mix(tier, 0xFFFFFFFF, 0.35f), true);
        } else {
            String joined = stored[0] + " " + stored[1];
            PanelKit.text(g, font, joined, x0, iy + 14, fit(joined, 2f, inner), 0xFFFFFFFF, true);
        }
        String exact = grouped(energy) + " FE";
        PanelKit.text(g, font, exact, x0, iy + 33, fit(exact, 0.75f, inner), 0xFF626C84, false);

        divider(g, ix, iy + 44, tier);

        // CAPACITY and CHARGE: one row each, label left, value right (measured, never overlapping)
        String capLabel = Component.translatable("gui.voidminersremastered.battery.capacity").getString();
        PanelKit.text(g, font, capLabel, x0, iy + 50, 0.75f, dim, false);
        int capLabelW = PanelKit.width(font, capLabel, 0.75f);
        String cap = EnergyUtil.format(capacity);
        PanelKit.right(g, font, cap, x0 + inner, iy + 49, fit(cap, 1f, inner - capLabelW - 6), 0xFFFFD166, false);

        String chargeLabel = Component.translatable("gui.voidminersremastered.battery.charge").getString();
        PanelKit.text(g, font, chargeLabel, x0, iy + 62, 0.75f, dim, false);
        int chargeLabelW = PanelKit.width(font, chargeLabel, 0.75f);
        String percent = String.format("%.2f%%", fraction * 100);
        PanelKit.right(g, font, percent, x0 + inner, iy + 60, fit(percent, 1.25f, inner - chargeLabelW - 6), tier, true);

        divider(g, ix, iy + 74, tier);

        // NET FLOW + ETA
        PanelKit.text(g, font, Component.translatable("gui.voidminersremastered.battery.flow").getString(), x0, iy + 79, 0.75f, dim, false);
        String flowText = signedFlow(flow);
        PanelKit.text(g, font, flowText, x0, iy + 88, fit(flowText, 1.25f, inner), flowColor(flow), true);

        Component estimate;
        if (flow > 0 && energy < capacity) {
            estimate = Component.translatable("gui.voidminersremastered.battery.time_full", duration((capacity - energy) / flow));
        } else if (flow < 0 && energy > 0) {
            estimate = Component.translatable("gui.voidminersremastered.battery.time_empty", duration(energy / -flow));
        } else {
            estimate = Component.translatable(energy >= capacity ? "gui.voidminersremastered.battery.is_full" : "gui.voidminersremastered.battery.stable");
        }
        String estimateText = estimate.getString();
        PanelKit.text(g, font, estimateText, x0, iy + 102, fit(estimateText, 1f, inner), 0xFFB8C0D4, false);

        // history graphs: labels get their own column
        drawGraph(g, x0, iy + 114, inner, 15, tier, false);
        drawGraph(g, x0, iy + 131, inner, 15, tier, true);

        g.disableScissor();
    }

    private void divider(GuiGraphicsExtractor g, int ix, int y, int tier) {
        g.fill(ix + 5, y, ix + MW - 5, y + 1, PanelKit.alpha(tier, 90));
        g.fill(ix + 5, y + 1, ix + MW - 5, y + 2, PanelKit.alpha(0xFFFFFF, 14));
    }

    /** Sparkline of the last samples: stored fraction (area chart) or net flow (bars around a zero line). */
    private void drawGraph(GuiGraphicsExtractor g, int labelX, int y, int totalW, int h, int tier, boolean flowGraph) {
        String label = Component.translatable(flowGraph ? "gui.voidminersremastered.battery.graph_flow" : "gui.voidminersremastered.battery.graph_stored").getString();
        String other = Component.translatable(flowGraph ? "gui.voidminersremastered.battery.graph_stored" : "gui.voidminersremastered.battery.graph_flow").getString();
        float labelScale = 0.6f;
        int labelColumn = Math.max(PanelKit.width(font, label, labelScale), PanelKit.width(font, other, labelScale)) + 4;
        PanelKit.text(g, font, label, labelX, y + (h - Math.round(font.lineHeight * labelScale)) / 2 + 1, labelScale, 0xFF7F8AA3, false);
        int x = labelX + labelColumn;
        int w = totalW - labelColumn;
        PanelKit.inset(g, x, y, w, h, 0xFF05060B, 0xFF090B12);
        int innerW = w - 4;
        int innerH = h - 4;
        int colW = Math.max(1, innerW / HISTORY);
        int startX = x + 2 + innerW - colW * samples;
        int base = y + 2;

        long maxAbs = 1;
        if (flowGraph) {
            for (int i = 0; i < samples; i++) maxAbs = Math.max(maxAbs, Math.abs(flowHistory[i]));
            int mid = base + innerH / 2;
            g.fill(x + 2, mid, x + w - 2, mid + 1, PanelKit.alpha(0xFFFFFF, 36));
        }

        for (int i = 0; i < samples; i++) {
            int cx = startX + i * colW;
            if (cx < x + 2) continue;
            if (!flowGraph) {
                int height = (int) Math.round(innerH * energyHistory[i] / 1_000_000.0);
                if (height <= 0) continue;
                g.fillGradient(cx, base + innerH - height, cx + colW, base + innerH, PanelKit.alpha(tier, 230), PanelKit.alpha(tier, 70));
                g.fill(cx, base + innerH - height, cx + colW, base + innerH - height + 1, PanelKit.alpha(0xFFFFFF, 150));
            } else {
                long value = flowHistory[i];
                int half = innerH / 2;
                int height = (int) Math.round(half * (double) Math.abs(value) / maxAbs);
                if (value != 0) height = Math.max(1, height);
                int mid = base + half;
                if (value > 0) g.fill(cx, mid - height, cx + colW, mid, 0xFF3FD97A);
                else if (value < 0) g.fill(cx, mid + 1, cx + colW, mid + 1 + height, 0xFFE05555);
            }
        }
    }

    // ---- faces ---------------------------------------------------------------
    private void drawFaces(GuiGraphicsExtractor g, int px, int py, int tier, int mouseX, int mouseY) {
        PanelKit.inset(g, px, py, RW, MH, 0xFF0B0D15, 0xFF07080E);
        int cx = px + RW / 2;

        String header = Component.translatable("gui.voidminersremastered.battery.faces").getString();
        PanelKit.centered(g, font, header, cx, py + 5, fit(header, 1f, RW - 8), tier, false);
        g.fill(px + 5, py + 16, px + RW - 5, py + 17, PanelKit.alpha(tier, 110));

        for (FaceCell cell : faceCells()) {
            int mode = Mth.clamp(menu.faceMode(cell.face()), 0, 3);
            int color = MODE_COLORS[mode];
            boolean hover = PanelKit.inside(mouseX, mouseY, cell.x(), cell.y(), CELL, CELL);
            g.fill(cell.x(), cell.y(), cell.x() + CELL, cell.y() + CELL, hover ? 0xFFFFFFFF : PanelKit.mix(color, 0xFF000000, 0.35f));
            g.fillGradient(cell.x() + 1, cell.y() + 1, cell.x() + CELL - 1, cell.y() + CELL - 1,
                    PanelKit.mix(color, 0xFF000000, hover ? 0.55f : 0.72f), PanelKit.mix(color, 0xFF000000, hover ? 0.75f : 0.86f));
            g.fill(cell.x() + 1, cell.y() + 1, cell.x() + CELL - 1, cell.y() + 2, PanelKit.alpha(0xFFFFFF, 40));
            PanelKit.iconCentered(g, ICONS[mode], cell.x() + CELL / 2, cell.y() + 6, color);
            String label = Component.translatable("gui.voidminersremastered.battery.face_short." + cell.shortKey()).getString();
            PanelKit.centered(g, font, label, cell.x() + CELL / 2, cell.y() + CELL - 6, 0.5f, 0xFFD5DAE8, false);
        }

        // legend: colour square + short text, never above the face cells (they end at CROSS_Y + 58)
        int rows = legendRows();
        int perRow = (4 + rows - 1) / rows;
        for (int row = 0; row < rows; row++) {
            int from = row * perRow;
            int to = Math.min(4, from + perRow);
            int total = 0;
            for (int i = from; i < to; i++) total += 6 + PanelKit.width(font, MODE_SHORT[i], 0.5f);
            int gapLegend = to - from > 1 ? Math.max(2, (RW - 8 - total) / (to - from - 1)) : 0;
            gapLegend = Math.min(gapLegend, 10);
            int used = total + gapLegend * (to - from - 1);
            int lx = px + (RW - used) / 2;
            int ly = legendY() + row * 8;
            for (int i = from; i < to; i++) {
                g.fill(lx, ly + 1, lx + 4, ly + 5, MODE_COLORS[i]);
                PanelKit.text(g, font, MODE_SHORT[i], lx + 6, ly, 0.5f, 0xFF9AA3B8, false);
                lx += 6 + PanelKit.width(font, MODE_SHORT[i], 0.5f) + gapLegend;
            }
        }

        // quick row
        String quick = Component.translatable("gui.voidminersremastered.battery.quick").getString();
        PanelKit.centered(g, font, quick, cx, quickLabelY(), fit(quick, 0.75f, RW - 8), 0xFF7F8AA3, false);
        int[] colors = {MODE_COLORS[3], MODE_COLORS[0], MODE_COLORS[1]};
        int[] icons = {3, 0, 1};
        for (int i = 0; i < 3; i++) {
            int bx = quickX(i);
            int by = quickY();
            boolean hover = PanelKit.inside(mouseX, mouseY, bx, by, 24, 16);
            g.fill(bx, by, bx + 24, by + 16, hover ? 0xFFFFFFFF : PanelKit.mix(colors[i], 0xFF000000, 0.4f));
            g.fillGradient(bx + 1, by + 1, bx + 23, by + 15, PanelKit.mix(colors[i], 0xFF000000, hover ? 0.5f : 0.7f), PanelKit.mix(colors[i], 0xFF000000, 0.85f));
            PanelKit.iconCentered(g, ICONS[icons[i]], bx + 12, by + 8, colors[i]);
        }

        // transfer limit (own block at the bottom of the panel)
        int transferTop = quickY() + 16 + 5;
        g.fill(px + 5, transferTop, px + RW - 5, transferTop + 1, PanelKit.alpha(tier, 90));
        String transferLabel = Component.translatable("gui.voidminersremastered.battery.transfer").getString();
        PanelKit.centered(g, font, transferLabel, cx, transferTop + 4, fit(transferLabel, 0.75f, RW - 8), 0xFF7F8AA3, false);
        String transfer = Component.translatable("gui.voidminersremastered.battery.transfer_value", EnergyUtil.format(menu.transferLimit())).getString();
        PanelKit.centered(g, font, transfer, cx, transferTop + 12, fit(transfer, 1f, RW - 8), 0xFFE6EAF5, false);
    }

    // ---- footer --------------------------------------------------------------
    private void drawFooter(GuiGraphicsExtractor g, int x, int y, int tier) {
        PanelKit.raised(g, x + 6, y, W - 12, 20, 0xFF151927, 0xFF0C0F18);
        g.fill(x + 7, y + 1, x + W - 7, y + 3, PanelKit.alpha(tier, 200));

        int by = y + 5;
        int bx = x + 12;
        boolean complete = menu.structureComplete();
        Component status = complete
                ? Component.translatable("gui.voidminersremastered.battery.structure_ok")
                : Component.translatable("gui.voidminersremastered.battery.structure_missing", menu.missingBlocks());
        bx += PanelKit.badge(g, font, bx, by, status.getString(), complete ? 0xFF55FF7F : 0xFFFF6B6B, complete ? 0xFFB5F5C4 : 0xFFFFB0B0) + 4;

        String tierText = tierName();
        int tw = font.width(tierText) + 15;
        int tierX = x + W - 12 - tw;

        if (menu.heat() > 0.05f || menu.coolingPower() > 0) {
            String heat = Component.translatable("gui.voidminersremastered.battery.heat", String.format("%.1f", menu.heat()), menu.coolingPower()).getString();
            if (bx + font.width(heat) + 15 < tierX - 4) {
                PanelKit.badge(g, font, bx, by, heat, 0xFFFFA45C, 0xFFFFD2A8);
            }
        }

        PanelKit.badge(g, font, tierX, by, tierText, tier, 0xFFE6EAF5);
    }

    // ------------------------------------------------------------------ tooltips
    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(g, mouseX, mouseY, partialTick);
        renderHoverTooltips(g, mouseX, mouseY);
    }

    private void renderHoverTooltips(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        if (hoveredSlot != null && hoveredSlot.hasItem()) return;
        if (wirelessTab) {
            renderWirelessTooltips(g, mouseX, mouseY);
            return;
        }
        for (int i = 0; i < 2; i++) {
            if (PanelKit.inside(mouseX, mouseY, tabX(i), tabY(), TAB_W, TAB_H)) {
                g.setTooltipForNextFrame(font, Component.translatable(i == 0 ? "gui.voidminersremastered.battery.tab_energy_tip" : "gui.voidminersremastered.battery.tab_wireless_tip"), mouseX, mouseY);
                return;
            }
        }
        long energy = menu.energy();
        long capacity = Math.max(1, menu.capacity());

        boolean overGauge = PanelKit.inside(mouseX, mouseY, leftPos + GX - 4, topPos + GY - 4, GW + 8, GH + 8);
        boolean overStored = PanelKit.inside(mouseX, mouseY, leftPos + MX, topPos + MY, MW, 72);
        if (overGauge || overStored) {
            List<Component> lines = new ArrayList<>();
            lines.add(Component.translatable("gui.voidminersremastered.battery.bar_title").withStyle(ChatFormatting.GOLD));
            lines.add(Component.literal(grouped(energy) + " / " + grouped(capacity) + " FE").withStyle(ChatFormatting.WHITE));
            lines.add(Component.literal(EnergyUtil.format(energy) + " / " + EnergyUtil.format(capacity)
                    + String.format("  (%.2f%%)", 100.0 * energy / capacity)).withStyle(ChatFormatting.GRAY));
            g.setComponentTooltipForNextFrame(font, lines, mouseX, mouseY);
            return;
        }

        if (PanelKit.inside(mouseX, mouseY, leftPos + MX + 6, topPos + MY + 78, MW - 12, 33)) {
            long flow = menu.netFlow();
            List<Component> lines = new ArrayList<>();
            lines.add(Component.translatable("gui.voidminersremastered.battery.flow").withStyle(ChatFormatting.GOLD));
            lines.add(Component.literal((flow > 0 ? "+" : "") + grouped(flow) + " FE/t").withStyle(flow >= 0 ? ChatFormatting.GREEN : ChatFormatting.RED));
            lines.add(Component.literal(signedFlow(flow)).withStyle(ChatFormatting.GRAY));
            g.setComponentTooltipForNextFrame(font, lines, mouseX, mouseY);
            return;
        }

        if (PanelKit.inside(mouseX, mouseY, leftPos + MX + 6, topPos + MY + 114, MW - 12, 33)) {
            g.setTooltipForNextFrame(font, Component.translatable("gui.voidminersremastered.battery.graph_tip", HISTORY * SAMPLE_EVERY / 20), mouseX, mouseY);
            return;
        }

        for (FaceCell cell : faceCells()) {
            if (PanelKit.inside(mouseX, mouseY, cell.x(), cell.y(), CELL, CELL)) {
                int mode = Mth.clamp(menu.faceMode(cell.face()), 0, 3);
                List<Component> lines = new ArrayList<>();
                lines.add(Component.translatable("gui.voidminersremastered.battery.face." + cell.nameKey()).withStyle(ChatFormatting.WHITE)
                        .append(Component.literal(" (").withStyle(ChatFormatting.GRAY)
                                .append(Component.translatable("tooltip.voidminersremastered.controller.export.side." + cell.face().getName()))
                                .append(Component.literal(")"))));
                lines.add(Component.translatable("gui.voidminersremastered.battery.mode." + VoidReservoirBE.FaceMode.values()[mode].name().toLowerCase())
                        .withColor(MODE_COLORS[mode] & 0xFFFFFF));
                lines.add(Component.translatable("gui.voidminersremastered.battery.face_tip").withStyle(ChatFormatting.DARK_GRAY));
                lines.add(Component.translatable("gui.voidminersremastered.battery.face_whole").withStyle(ChatFormatting.DARK_GRAY));
                g.setComponentTooltipForNextFrame(font, lines, mouseX, mouseY);
                return;
            }
        }

        String[] labels = {"gui.voidminersremastered.battery.all_closed", "gui.voidminersremastered.battery.all_in", "gui.voidminersremastered.battery.all_out"};
        for (int i = 0; i < 3; i++) {
            if (PanelKit.inside(mouseX, mouseY, quickX(i), quickY(), 24, 16)) {
                g.setTooltipForNextFrame(font, Component.translatable(labels[i]), mouseX, mouseY);
                return;
            }
        }

        if (!menu.structureComplete() && PanelKit.inside(mouseX, mouseY, leftPos + 12, topPos + FOOTER_Y + 4, 120, 14)) {
            g.setTooltipForNextFrame(font, Component.translatable("gui.voidminersremastered.battery.structure_tip"), mouseX, mouseY);
        }
    }

    private void renderWirelessTooltips(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        for (int i = 0; i < 2; i++) {
            if (PanelKit.inside(mouseX, mouseY, tabX(i), tabY(), TAB_W, TAB_H)) {
                g.setTooltipForNextFrame(font, Component.translatable(i == 0 ? "gui.voidminersremastered.battery.tab_energy_tip" : "gui.voidminersremastered.battery.tab_wireless_tip"), mouseX, mouseY);
                return;
            }
        }

        if (PanelKit.inside(mouseX, mouseY, switchX(), switchY(), 64, 16)) {
            List<Component> lines = new ArrayList<>();
            lines.add(Component.translatable("gui.voidminersremastered.battery.wireless_caption").withStyle(ChatFormatting.GOLD));
            if (!menu.wirelessEnabled()) {
                lines.add(Component.translatable("gui.voidminersremastered.battery.wireless_disabled_tip").withStyle(ChatFormatting.RED));
            } else {
                lines.add(Component.translatable(menu.subscribed() ? "gui.voidminersremastered.battery.toggle_on_tip" : "gui.voidminersremastered.battery.toggle_off_tip")
                        .withStyle(menu.subscribed() ? ChatFormatting.GREEN : ChatFormatting.GRAY));
                lines.add(Component.translatable("gui.voidminersremastered.battery.toggle_tip").withStyle(ChatFormatting.DARK_GRAY));
                lines.add(Component.translatable("gui.voidminersremastered.battery.what_charged").withStyle(ChatFormatting.DARK_GRAY));
            }
            g.setComponentTooltipForNextFrame(font, lines, mouseX, mouseY);
            return;
        }

        if (PanelKit.inside(mouseX, mouseY, leftPos + 6, topPos + MY + 28, 162, 42)) {
            List<Component> lines = new ArrayList<>();
            lines.add(Component.translatable("gui.voidminersremastered.battery.status_title").withStyle(ChatFormatting.GOLD));
            lines.add(Component.translatable("gui.voidminersremastered.battery.status_range", menu.baseRangeChunks()).withStyle(ChatFormatting.GRAY));
            lines.add(Component.translatable("gui.voidminersremastered.battery.status_output", grouped(menu.wirelessOutput())).withStyle(ChatFormatting.GRAY));
            g.setComponentTooltipForNextFrame(font, lines, mouseX, mouseY);
            return;
        }

        for (int i = 0; i < 2; i++) {
            if (PanelKit.inside(mouseX, mouseY, leftPos + VoidBatteryMenu.CARD_SLOT_X[i] - 1, topPos + VoidBatteryMenu.CARD_SLOT_Y - 1, 18, 18)
                    && !menu.slots.get(i).hasItem()) {
                List<Component> lines = new ArrayList<>();
                lines.add(Component.translatable(i == 0 ? "item.voidminersremastered.infinite_range_card" : "item.voidminersremastered.dimensional_card")
                        .withStyle(ChatFormatting.AQUA));
                lines.add(Component.translatable(i == 0 ? "tooltip.voidminersremastered.energy.card.infinite_range_card" : "tooltip.voidminersremastered.energy.card.dimensional_card")
                        .withStyle(ChatFormatting.GRAY));
                lines.add(Component.translatable("gui.voidminersremastered.battery.slot_empty").withStyle(ChatFormatting.DARK_GRAY));
                g.setComponentTooltipForNextFrame(font, lines, mouseX, mouseY);
                return;
            }
        }
    }

    // ------------------------------------------------------------------ input
    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mouseX = event.x();
        double mouseY = event.y();
        int button = event.button();
        if (button == 0 && minecraft != null && minecraft.gameMode != null) {
            for (int i = 0; i < 2; i++) {
                if (PanelKit.inside(mouseX, mouseY, tabX(i), tabY(), TAB_W, TAB_H)) {
                    wirelessTab = i == 1;
                    menu.wirelessTab = wirelessTab;
                    minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
                    return true;
                }
            }
            if (wirelessTab) {
                if (menu.wirelessEnabled() && PanelKit.inside(mouseX, mouseY, switchX(), switchY(), 64, 16)) {
                    press(VoidBatteryMenu.BUTTON_TOGGLE_WIRELESS);
                    return true;
                }
                return super.mouseClicked(event, doubleClick);
            }
            for (FaceCell cell : faceCells()) {
                if (PanelKit.inside(mouseX, mouseY, cell.x(), cell.y(), CELL, CELL)) {
                    press(cell.face().ordinal());
                    return true;
                }
            }
            int[] ids = {VoidBatteryMenu.BUTTON_ALL_CLOSED, VoidBatteryMenu.BUTTON_ALL_INPUT, VoidBatteryMenu.BUTTON_ALL_OUTPUT};
            for (int i = 0; i < 3; i++) {
                if (PanelKit.inside(mouseX, mouseY, quickX(i), quickY(), 24, 16)) {
                    press(ids[i]);
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    private void press(int id) {
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }
}
