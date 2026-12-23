package opentera.module.pit;

import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.Vec3;
import opentera.config.BooleanOption;
import opentera.config.ColorOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.event.EventBus;
import opentera.event.render.RenderWorldEvent;
import opentera.game.HypixelUtils;
import opentera.game.pit.PitUtils;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ModuleToggle;
import opentera.render.WorldRenderUtils;

public class ItemEsp implements Module {
    private static final Pattern INGOTS = Pattern.compile("^Ingots: \\d+/\\d+$");
    private static final Pattern RAFFLE = Pattern.compile("^Event: RAFFLE$");
    private BooleanOption showIngots;
    private ColorOption ingotFill;
    private ColorOption ingotOutline;
    private BooleanOption showTickets;
    private ColorOption ticketFill;
    private ColorOption ticketOutline;
    private BooleanOption showMystics;
    private ColorOption mysticFill;
    private ColorOption mysticOutline;

    @Override
    public String getName() {
        return "ItemESP";
    }

    @Override
    public Category getCategory() {
        return Category.PIT;
    }

    @Override
    public String getDescription() {
        return "Highlights dropped items worth picking up";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleConfigGroup ingots = config.getOrCreateGroup("Ingots");
        showIngots = ingots.addBoolean("Show Ingots", true, "Whether to highlight gold ingots while the Ingots quest is taken");
        ingotFill = ingots.addColor("Ingot Box Color", 0x80FFAA00, "Colour ingots are filled with");
        ingotOutline = ingots.addColor("Ingot Outline Color", 0x80FFAA00, "Colour of the edges of the box");
        ModuleConfigGroup tickets = config.getOrCreateGroup("Tickets");
        showTickets = tickets.addBoolean("Show Tickets", true, "Whether to highlight raffle tickets during the Raffle event");
        ticketFill = tickets.addColor("Ticket Box Color", 0x80FFAA00, "Colour tickets are filled with");
        ticketOutline = tickets.addColor("Ticket Outline Color", 0x80FFAA00, "Colour of the edges of the box");
        ModuleConfigGroup mystics = config.getOrCreateGroup("Mystics");
        showMystics = mystics.addBoolean("Show Mystics", true, "Whether to highlight mystic items that have never been enchanted");
        mysticFill = mystics.addColor("Mystic Box Color", 0x80FFAA00, "Colour mystics are filled with");
        mysticOutline = mystics.addColor("Mystic Outline Color", 0x80FFAA00, "Colour of the edges of the box");
        ModuleToggle.register(config, true, 0, this::onEnable, this::onDisable);
    }

    public void onEnable() {
        EventBus.CLIENT.register(this, RenderWorldEvent.class, this::onRender);
    }

    public void onDisable() {
        EventBus.CLIENT.unregister(this);
    }

    private static boolean hasScoreboardLine(Pattern pattern) {
        return HypixelUtils.scoreboardLines().stream().map(EnumChatFormatting::getTextWithoutFormattingCodes)
                .anyMatch(line -> pattern.matcher(line).matches());
    }

    private static void highlight(Entity entity, float ticks, int fill, int outline) {
        Vec3 pos = WorldRenderUtils.position(entity, ticks);
        AxisAlignedBB box = new AxisAlignedBB(pos.xCoord - 0.25, pos.yCoord, pos.zCoord - 0.25,
                pos.xCoord + 0.25, pos.yCoord + 0.5, pos.zCoord + 0.25);
        WorldRenderUtils.fill(box, fill);
        WorldRenderUtils.outline(box, 1, outline);
    }

    public void onRender(RenderWorldEvent event) {
        if (!HypixelUtils.isInPit()) return;
        boolean ingots = showIngots.get() && hasScoreboardLine(INGOTS);
        boolean tickets = showTickets.get() && hasScoreboardLine(RAFFLE);
        boolean mystics = showMystics.get();
        if (!ingots && !tickets && !mystics) return;
        for (Entity entity : Minecraft.getMinecraft().theWorld.loadedEntityList) {
            if (!(entity instanceof EntityItem)) continue;
            ItemStack stack = ((EntityItem) entity).getEntityItem();
            if (stack == null) continue;
            if (ingots && stack.getItem() == Items.gold_ingot) {
                highlight(entity, event.getPartialTicks(), ingotFill.get(), ingotOutline.get());
            }
            if (tickets && stack.getItem() == Items.name_tag) {
                highlight(entity, event.getPartialTicks(), ticketFill.get(), ticketOutline.get());
            }
            if (mystics && PitUtils.isFreshMystic(stack)) {
                highlight(entity, event.getPartialTicks(), mysticFill.get(), mysticOutline.get());
            }
        }
    }
}
