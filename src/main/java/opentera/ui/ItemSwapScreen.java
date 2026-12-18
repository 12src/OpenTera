package opentera.ui;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;
import opentera.font.TeraFont;
import opentera.module.ItemBind;
import opentera.module.MacroSwap;
import opentera.module.pit.ItemSwap;
import opentera.util.GuiUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class ItemSwapScreen extends DraftListScreen<ItemBindEntry> {
    private static final Logger LOGGER = LogManager.getLogger(ItemSwapScreen.class);
    private static final float ROW_HEIGHT = 54.0f;
    private static final float GAP = 8.0f;
    private static final float RADIUS = 12.0f;
    private static final float SLOT_CHIP_MIN_WIDTH = 58.0f;
    private static final float SLOT_CHIP_PADDING = 24.0f;
    private static final int LAST_HOTBAR_SLOT = 8;
    private static final int ERROR_COLOR = 0xffff5d6c;
    private static final String DEFAULT_HINT =
            "click a key chip then press a key \u00b7 click the slot chip to pick where the item lands "
                    + "\u00b7 auto wears armour, anything else needs a hotbar slot";
    private static final String HOLD_ITEM_HINT = "hold the item you want to bind, then press this again";
    private final MacroSwap swaps;
    private String status;

    public ItemSwapScreen(MacroSwap swaps) {
        this.swaps = swaps;
        for (ItemBind bind : swaps.getBinds()) drafts.add(fromBind(bind));
    }

    private static ItemBindEntry fromBind(ItemBind bind) {
        ItemBindEntry entry = new ItemBindEntry();
        entry.keys = bind.getKeys();
        entry.name = bind.getName();
        entry.displayName = bind.getDisplayName();
        entry.nonce = bind.getNonce();
        entry.maxLives = bind.getMaxLives();
        entry.enchantments = bind.getEnchantments();
        entry.slot = bind.getSlot();
        entry.allowAutoSlot = bind.allowsAutoSlot();
        return entry;
    }

    @Override
    public void onGuiClosed() {
        super.onGuiClosed();
        List<ItemBind> entries = new ArrayList<>();
        for (ItemBindEntry draft : drafts) {
            entries.add(new ItemBind(draft.keys, draft.name, draft.nonce, draft.maxLives,
                    draft.enchantments, draft.slot));
        }
        swaps.replaceBinds(entries);
        try {
            swaps.save();
        } catch (IOException failure) {
            LOGGER.error("Failed to save the item bind list", failure);
        }
    }

    @Override
    public String title() {
        return "item binds";
    }

    @Override
    public String summary() {
        return drafts.size() + " binds";
    }

    @Override
    public String addLabel() {
        return "+ Bind Held Item";
    }

    @Override
    public void addDraft() {
        Minecraft mc = Minecraft.getMinecraft();
        ItemStack held = mc.thePlayer == null ? null : mc.thePlayer.getHeldItem();
        if (held == null) {
            status = HOLD_ITEM_HINT;
            return;
        }
        ItemBind bind = ItemBind.fromStack(Collections.emptyList(), held, MacroSwap.defaultSlot(held));
        ItemBindEntry draft = fromBind(bind);
        draft.allowAutoSlot = ItemSwap.armorSlot(held) != 0;
        drafts.add(draft);
        scroll = Float.MAX_VALUE;
        clampScroll();
        status = null;
        captureKey(draft);
    }

    @Override
    public String hint() {
        return status != null ? status : DEFAULT_HINT;
    }

    @Override
    public int hintColor() {
        return status == null ? Theme.COUNT : ERROR_COLOR;
    }

    @Override
    public List<Integer> keys(ItemBindEntry draft) {
        return draft.keys;
    }

    @Override
    public void setKeys(ItemBindEntry draft, List<Integer> keys) {
        draft.keys = keys;
    }

    @Override
    public float draftHeight(ItemBindEntry draft) {
        return ROW_HEIGHT;
    }

    private static String slotLabel(ItemBindEntry draft) {
        return draft.slot == -1 ? "auto" : "slot " + (draft.slot + 1);
    }

    private static float slotChipWidth(ItemBindEntry draft) {
        return Math.max(SLOT_CHIP_MIN_WIDTH,
                TeraFont.mono(11.5f).width(slotLabel(draft)) + SLOT_CHIP_PADDING);
    }

    @Override
    public void drawDraft(ItemBindEntry draft, float y, double mouseX, double mouseY) {
        float x = left();
        float chipY = y + 12.0f;
        GuiUtils.roundedRect(x, y, WIDTH, ROW_HEIGHT, RADIUS, Theme.PANEL);
        GuiUtils.stroke(x, y, WIDTH, ROW_HEIGHT, RADIUS, 1.0f, Theme.PANEL_BORDER);
        drawChip(draft, x + 12.0f, chipY, mouseX, mouseY);
        drawRemove(x + WIDTH - 12.0f - REMOVE_SIZE, chipY + 4.0f, mouseX, mouseY);

        float slotWidth = slotChipWidth(draft);
        float slotX = x + WIDTH - 12.0f - REMOVE_SIZE - GAP - slotWidth;
        drawButton(slotLabel(draft), slotX, chipY + 2.0f, slotWidth, mouseX, mouseY, false);

        float textX = x + 12.0f + chipWidth(draft) + GAP + 6.0f;
        TeraFont font = TeraFont.sans(12.0f);
        String label = font.ellipsize(draft.displayName, slotX - GAP - textX);
        font.drawMiddle(label, textX, chipY + 15.0f, Theme.LIGHT_GRAY);
    }

    @Override
    public boolean clickDraft(ItemBindEntry draft, float y, double mouseX, double mouseY) {
        float x = left();
        if (!GuiUtils.contains(mouseX, mouseY, x, y, WIDTH, ROW_HEIGHT)) return false;

        float chipY = y + 12.0f;
        if (GuiUtils.contains(mouseX, mouseY, x + 12.0f, chipY, chipWidth(draft), CHIP_HEIGHT)) {
            captureKey(draft);
            return true;
        }
        if (GuiUtils.contains(mouseX, mouseY, x + WIDTH - 12.0f - REMOVE_SIZE, chipY + 4.0f,
                REMOVE_SIZE, REMOVE_SIZE)) {
            drafts.remove(draft);
            return true;
        }

        float slotWidth = slotChipWidth(draft);
        float slotX = x + WIDTH - 12.0f - REMOVE_SIZE - GAP - slotWidth;
        if (GuiUtils.contains(mouseX, mouseY, slotX, chipY + 2.0f, slotWidth, BUTTON_HEIGHT)) {
            if (draft.slot < LAST_HOTBAR_SLOT) {
                draft.slot++;
            } else {
                draft.slot = draft.allowAutoSlot ? -1 : 0;
            }
        }
        return true;
    }
}
