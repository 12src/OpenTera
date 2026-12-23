package opentera.module.pit;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.item.ItemStack;
import net.minecraft.network.play.server.S02PacketChat;
import net.minecraft.util.EnumChatFormatting;
import opentera.config.BooleanOption;
import opentera.config.ColorOption;
import opentera.config.DoubleOption;
import opentera.config.IntOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.event.EventBus;
import opentera.event.client.ClientTickStartEvent;
import opentera.event.network.PacketReceiveEvent;
import opentera.event.render.RenderItemOverlayEvent;
import opentera.game.chat.MessageLevel;
import opentera.game.chat.MessageUtils;
import opentera.game.pit.PitMysticItem;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ModuleToggle;

public class LowLifeAlert implements Module {
    private IntOption threshold;
    private IntOption volume;
    private DoubleOption pitch;
    private BooleanOption showLives;
    private BooleanOption hideSafe;
    private IntOption danger;
    private IntOption warning;
    private ColorOption dangerColor;
    private ColorOption warningColor;
    private ColorOption safeColor;
    private volatile int delay = -1;

    @Override
    public String getName() {
        return "LowLifeAlert";
    }

    @Override
    public Category getCategory() {
        return Category.PIT;
    }

    @Override
    public String getDescription() {
        return "Draws the lives left on every mystic and calls out the ones running out after a death";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleConfigGroup general = config.getOrCreateGroup("General");
        threshold = general.addInt("Alert Threshold", 2, 1, 20, "",
                "Lives at or below which a mystic is called out in chat after you die");
        volume = general.addInt("Volume", 100, 0, 100, "%", "How loud that alert is");
        pitch = general.addDouble("Pitch", 0.6, 0.5, 2, 1, "x", "How high that alert is");
        ModuleConfigGroup counter = config.getOrCreateGroup("Counter");
        showLives = counter.addBoolean("Show Lives", true, "Whether the lives left are drawn over the item");
        hideSafe = counter.addBoolean("Hide Safe Lives", true,
                "Whether an item with more lives than the warning threshold is left unmarked");
        danger = counter.addInt("Danger Threshold", 2, 1, 20, "", "Lives at or below which the count takes the danger colour");
        warning = counter.addInt("Warning Threshold", 5, 1, 20, "", "Lives at or below which the count takes the warning colour");
        dangerColor = counter.addColor("Danger Color", 0xFFFF5555, "Colour of a count at or below the danger threshold");
        warningColor = counter.addColor("Warning Color", 0xFFFFAA00, "Colour of a count at or below the warning threshold");
        safeColor = counter.addColor("Safe Color", 0xFF55FF55, "Colour of a count above the warning threshold");
        ModuleToggle.register(config, true, 0, this::onEnable, this::onDisable);
    }

    public void onEnable() {
        EventBus.CLIENT.register(this, ClientTickStartEvent.class, this::onTick);
        EventBus.CLIENT.register(this, PacketReceiveEvent.class, this::onChat);
        EventBus.CLIENT.register(this, RenderItemOverlayEvent.class, this::onOverlay);
    }

    public void onDisable() {
        EventBus.CLIENT.unregister(this);
        delay = -1;
    }

    public void onOverlay(RenderItemOverlayEvent event) {
        if (!showLives.get()) return;
        int lives = PitMysticItem.getLives(event.getItem());
        if (lives == 0 || hideSafe.get() && lives > warning.get()) return;
        FontRenderer font = event.getFont();
        String count = Integer.toString(lives);
        int x = event.getX() + 17 - font.getStringWidth(count);
        int y = event.getY() + 9;
        GlStateManager.disableLighting();
        GlStateManager.disableDepth();
        GlStateManager.disableBlend();
        font.drawStringWithShadow(count, x, y, colorFor(lives));
        GlStateManager.enableLighting();
        GlStateManager.enableDepth();
    }

    private int colorFor(int lives) {
        if (lives <= danger.get()) return dangerColor.get();
        return lives <= warning.get() ? warningColor.get() : safeColor.get();
    }

    public void onChat(PacketReceiveEvent event) {
        if (!(event.getPacket() instanceof S02PacketChat)) return;
        S02PacketChat chat = (S02PacketChat) event.getPacket();
        if (chat.getType() != 2 && chat.getChatComponent().getFormattedText().startsWith("§c§lDEATH! §7by ")) {
            delay = 10;
        }
    }

    public void onTick(ClientTickStartEvent event) {
        EntityPlayerSP player = Minecraft.getMinecraft().thePlayer;
        if (player == null || delay < 0 || delay-- > 0) return;
        warn(player, player.inventory.mainInventory);
        warn(player, player.inventory.armorInventory);
    }

    private void warn(EntityPlayerSP player, ItemStack[] items) {
        for (ItemStack item : items) {
            int lives = PitMysticItem.getLives(item);
            if (lives == 0 || lives > threshold.get()) continue;
            MessageUtils.send(MessageLevel.WARNING, item.getDisplayName() + EnumChatFormatting.WHITE + " has only "
                    + EnumChatFormatting.RED + lives + EnumChatFormatting.WHITE + " lives left");
            player.playSound("note.pling", volume.get() / 100f, (float) pitch.get());
        }
    }
}
