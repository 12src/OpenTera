package opentera.ui;

import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import opentera.config.BooleanOption;
import opentera.game.pit.PitEnchantment;
import opentera.game.pit.PitMysticItem;
import opentera.game.pit.PitUtils;
import opentera.render.font.TeraFont;

public class ItemWidget extends Widget {
    private static final List<ItemStack> PREVIEW = Collections.singletonList(new ItemStack(Items.diamond_sword));
    private final String name;
    private final Supplier<List<ItemStack>> source;
    private final boolean overlay;
    private ItemStack[] cached = new ItemStack[0];
    private String[][] labels = new String[0][];

    public ItemWidget(String name, BooleanOption vanilla, Supplier<List<ItemStack>> source, boolean overlay) {
        super(vanilla, 12);
        this.name = name;
        this.source = source;
        this.overlay = overlay;
    }

    @Override
    public String name() {
        return name;
    }

    private List<ItemStack> items() {
        List<ItemStack> items = source.get();
        return items.isEmpty() && Minecraft.getMinecraft().currentScreen instanceof WidgetEditScreen ? PREVIEW : items;
    }

    private String[][] labels(List<ItemStack> items) {
        if (cached.length != items.size()) {
            cached = new ItemStack[items.size()];
            labels = new String[items.size()][];
        }
        for (int i = 0; i < cached.length; i++) {
            ItemStack stack = items.get(i);
            if (stack == cached[i] && labels[i] != null) continue;
            cached[i] = stack;
            labels[i] = build(stack);
        }
        return labels;
    }

    private static String[] build(ItemStack stack) {
        PitMysticItem item = PitMysticItem.fromItemStack(stack);
        if (item == null) return new String[0];
        return item.getEnchantments().stream()
                .filter(enchantment -> enchantment.getType().isStrong())
                .sorted(Comparator.comparingInt(PitEnchantment::getPriority).reversed())
                .map(enchantment -> "" + enchantment.getType().getColor() + EnumChatFormatting.BOLD
                        + enchantment.getType().getShortName() + " " + enchantment.getLevel())
                .toArray(String[]::new);
    }

    private float iconSize() {
        return font().height() * (16f / 9);
    }

    @Override
    public float width() {
        List<ItemStack> items = items();
        if (items.isEmpty()) return 0;
        float widest = 0;
        for (String[] row : labels(items)) {
            for (String line : row) widest = Math.max(widest, font().width(line));
        }
        return 22 + iconSize() + (widest > 0 ? 10 + widest : 0);
    }

    @Override
    public float height() {
        String[][] rows = labels(items());
        if (rows.length == 0) return 0;
        float last = rows[rows.length - 1].length * font().height();
        float size = iconSize();
        return 22 + rows.length * size + (rows.length - 1) * 4 + Math.max(0, last - size);
    }

    @Override
    public void draw(float x, float y) {
        List<ItemStack> items = items();
        if (items.isEmpty()) return;
        panel(x, y, width(), height());
        String[][] rows = labels(items);
        TeraFont font = font();
        float size = iconSize();
        float top = y + 11;
        for (int i = 0; i < items.size(); i++) {
            drawItem(items.get(i), x + 11, top, size);
            float textY = top + Math.max(0, (size - rows[i].length * font.height()) / 2);
            for (String line : rows[i]) {
                font.draw(line, x + 11 + size + 10, textY, Theme.TEXT);
                textY += font.height();
            }
            top += size + 4;
        }
    }

    private static int count(Predicate<ItemStack> matches) {
        EntityPlayerSP player = Minecraft.getMinecraft().thePlayer;
        if (player == null) return 0;
        int count = 0;
        for (ItemStack stack : player.inventory.mainInventory) {
            if (matches.test(stack)) count += stack.stackSize;
        }
        return count;
    }

    private void drawItem(ItemStack stack, float x, float y, float size) {
        if (stack == null) return;
        if (overlay && stack.getItem() == Items.bow) {
            stack = stack.copy();
            stack.stackSize = count(item -> item != null && item.getItem() == Items.arrow);
        } else if (overlay && PitUtils.isJumpPotion(stack)) {
            stack = stack.copy();
            stack.stackSize = count(PitUtils::isJumpPotion);
        }
        Minecraft mc = Minecraft.getMinecraft();
        RenderItem renderer = mc.getRenderItem();
        RenderHelper.enableGUIStandardItemLighting();
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 0);
        GlStateManager.scale(size / 16, size / 16, size / 16);
        renderer.renderItemAndEffectIntoGUI(stack, 0, 0);
        if (overlay) renderer.renderItemOverlayIntoGUI(mc.fontRendererObj, stack, 0, 0, null);
        GlStateManager.popMatrix();
        RenderHelper.disableStandardItemLighting();
        GlStateManager.enableDepth();
    }
}
