package nadiendev.voidminersremastered.expansion.mining.client;

import nadiendev.voidminersremastered.VoidMinersRemastered;
import nadiendev.voidminersremastered.config.FeatureConfig;
import nadiendev.voidminersremastered.expansion.mining.MinerKind;
import nadiendev.voidminersremastered.expansion.mining.yield.YieldMath;
import nadiendev.voidminersremastered.server.recipe.MinerRecipe;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

/**
 * Yield Oracle screen: exact chance of every output of a miner family for a tier and a dimension.
 * Numbers come from {@link YieldMath} (weight / total weight), the same math the miners use.
 */
public class YieldOracleScreen extends Screen {
    private static final int WIDTH = 260;
    private static final int HEIGHT = 246;
    private static final int ROW = 18;
    private static final int LIST_TOP = 74;
    private static final int LIST_ROWS = 7;

    private final List<MinerKind> kinds = new ArrayList<>();
    private int kindIndex;
    private int tier;
    private ResourceKey<Level> dimension;

    private List<MinerRecipe> recipes = List.of();
    private List<ResourceKey<Level>> dimensions = List.of();
    private List<YieldMath.Entry> entries = List.of();
    private int scroll = 0;

    private Button kindButton;
    private Button tierButton;
    private Button dimensionButton;

    public YieldOracleScreen(MinerKind kind, int tier, ResourceKey<Level> dimension) {
        super(Component.translatable("gui.voidminersremastered.mining.yield_oracle.title"));
        for (MinerKind candidate : List.of(MinerKind.ORE, MinerKind.RESOURCE, MinerKind.BOTANIC, MinerKind.MOB)) {
            if (FeatureConfig.isEnabled(candidate.featureRoot)) kinds.add(candidate);
        }
        if (kinds.isEmpty()) kinds.add(MinerKind.ORE);
        this.kindIndex = Math.max(0, kinds.indexOf(kind));
        this.tier = Math.min(9, Math.max(1, tier));
        this.dimension = dimension;
    }

    private int left() {
        return (width - WIDTH) / 2;
    }

    private int top() {
        return (height - HEIGHT) / 2;
    }

    @Override
    protected void init() {
        // no client recipe manager in 26.1.2: the miner recipes are mirrored by the opt-in recipe sync
        recipes = YieldMath.allRecipes();

        int x = left() + 8;
        int y = top() + 22;
        int half = (WIDTH - 20) / 2;
        kindButton = addRenderableWidget(Button.builder(Component.empty(), b -> {
            kindIndex = (kindIndex + 1) % kinds.size();
            refresh();
        }).bounds(x, y, half, 20).build());
        tierButton = addRenderableWidget(Button.builder(Component.empty(), b -> {
            tier = tier % 9 + 1;
            refresh();
        }).bounds(x + half + 4, y, half, 20).build());
        dimensionButton = addRenderableWidget(Button.builder(Component.empty(), b -> {
            if (!dimensions.isEmpty()) {
                int index = dimensions.indexOf(dimension);
                dimension = dimensions.get((index + 1) % dimensions.size());
            }
            refresh();
        }).bounds(x, y + 24, WIDTH - 16, 20).build());
        refresh();
    }

    private void refresh() {
        MinerKind kind = kinds.get(kindIndex);
        dimensions = YieldMath.dimensions(recipes, kind.id, tier);
        if (!dimensions.contains(dimension)) dimension = dimensions.isEmpty() ? Level.OVERWORLD : dimensions.getFirst();
        entries = YieldMath.compute(recipes, kind.id, tier, dimension);
        scroll = 0;

        kindButton.setMessage(Component.translatable("gui.voidminersremastered.mining.kind." + kind.id));
        tierButton.setMessage(Component.translatable("gui.voidminersremastered.mining.yield_oracle.tier", tier,
                Component.literal(capitalize(VoidMinersRemastered.TIERS.get(tier - 1)))));
        dimensionButton.setMessage(Component.literal(dimension.identifier().toString()));
    }

    private static String capitalize(String text) {
        return text.isEmpty() ? text : Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        int x = left();
        int y = top();
        graphics.fill(x - 1, y - 1, x + WIDTH + 1, y + HEIGHT + 1, 0xFF7B4FB8);
        graphics.fill(x, y, x + WIDTH, y + HEIGHT, 0xF0101018);
        graphics.fill(x + 6, y + LIST_TOP - 2, x + WIDTH - 6, y + LIST_TOP + LIST_ROWS * ROW + 2, 0xFF1C1C28);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        int x = left();
        int y = top();
        graphics.centeredText(font, title, x + WIDTH / 2, y + 8, 0xFFE0C8FF);

        if (entries.isEmpty()) {
            graphics.centeredText(font, Component.translatable("gui.voidminersremastered.mining.yield_oracle.empty"),
                    x + WIDTH / 2, y + LIST_TOP + 20, 0xFFFF6060);
        }

        YieldMath.Entry hovered = null;
        for (int i = 0; i < LIST_ROWS && scroll + i < entries.size(); i++) {
            YieldMath.Entry entry = entries.get(scroll + i);
            int rowY = y + LIST_TOP + i * ROW;
            if ((i + scroll) % 2 == 0) graphics.fill(x + 6, rowY, x + WIDTH - 6, rowY + ROW, 0x20FFFFFF);
            graphics.item(entry.stack(), x + 10, rowY + 1);
            graphics.itemDecorations(font, entry.stack(), x + 10, rowY + 1);

            String name = font.plainSubstrByWidth(entry.stack().getHoverName().getString(), WIDTH - 110);
            graphics.text(font, name, x + 30, rowY + 5, entry.boosted() ? 0xFF55FFFF : 0xFFFFFFFF);
            String percent = YieldMath.format(entry.percent());
            graphics.text(font, percent, x + WIDTH - 12 - font.width(percent), rowY + 5, entry.boosted() ? 0xFF55FFFF : 0xFFFFE070);

            // chance bar
            int barWidth = (int) Math.round((WIDTH - 46) * Math.min(1.0, entry.percent() / 100.0));
            graphics.fill(x + 30, rowY + 15, x + 30 + barWidth, rowY + 16, 0xFF7B4FB8);

            if (mouseX >= x + 6 && mouseX < x + WIDTH - 6 && mouseY >= rowY && mouseY < rowY + ROW) hovered = entry;
        }

        int footerY = y + LIST_TOP + LIST_ROWS * ROW + 8;
        graphics.text(font, Component.translatable("gui.voidminersremastered.mining.yield_oracle.footer", entries.size(),
                entries.isEmpty() ? 1 : scroll + 1, Math.min(entries.size(), scroll + LIST_ROWS)), x + 8, footerY, 0xFFAAAAAA);
        graphics.textWithWordWrap(font, Component.translatable("gui.voidminersremastered.mining.yield_oracle.hint"), x + 8, footerY + 12, WIDTH - 16, 0xFF777777);

        if (hovered != null) {
            List<Component> lines = new ArrayList<>();
            lines.add(hovered.stack().getHoverName());
            lines.add(Component.translatable("gui.voidminersremastered.mining.yield_oracle.chance", YieldMath.format(hovered.percent())));
            lines.add(Component.translatable("gui.voidminersremastered.mining.yield_oracle.weight",
                    trim(hovered.baseWeight()), trim(hovered.weight())));
            if (hovered.boosted()) lines.add(Component.translatable("gui.voidminersremastered.mining.yield_oracle.boosted").withColor(0x55FFFF));
            graphics.setComponentTooltipForNextFrame(font, lines, mouseX, mouseY);
        }
    }

    private static String trim(float value) {
        String text = String.format("%.4f", value);
        text = text.replaceAll("0+$", "");
        return text.replaceAll("[.,]$", "");
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int max = Math.max(0, entries.size() - LIST_ROWS);
        scroll = (int) Math.max(0, Math.min(max, scroll - Math.signum(scrollY)));
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
