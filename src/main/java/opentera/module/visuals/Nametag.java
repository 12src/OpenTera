package opentera.module.visuals;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.Vec3;
import opentera.config.BooleanOption;
import opentera.config.ColorOption;
import opentera.config.DoubleOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.event.EventBus;
import opentera.event.player.DisplayNameEvent;
import opentera.event.render.RenderLabelEvent;
import opentera.event.render.RenderNameEvent;
import opentera.event.render.RenderWorldEvent;
import opentera.game.HypixelUtils;
import opentera.game.pit.PitItemType;
import opentera.game.pit.PitMysticItem;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ModuleToggle;
import opentera.module.combat.Focus;
import opentera.module.pit.tracking.PinTimer;
import opentera.module.pit.tracking.VenomTimer;
import opentera.module.profile.PlayerLists;
import opentera.render.GuiUtils;
import opentera.render.WorldRenderUtils;
import org.lwjgl.opengl.GL11;

public final class Nametag implements Module {
    private final Minecraft mc = Minecraft.getMinecraft();
    private final PlayerLists lists;
    private final Focus focus;
    private final VenomTimer venom;
    private final PinTimer pins;
    private DoubleOption scale;
    private DoubleOption minScale;
    private DoubleOption maxScale;
    private BooleanOption alwaysInFront;
    private BooleanOption preventOverlap;
    private BooleanOption showSelf;
    private BooleanOption showHealth;
    private BooleanOption halveHealth;
    private BooleanOption showVenom;
    private BooleanOption showPin;
    private BooleanOption outlineEnemies;
    private BooleanOption outlineWatched;
    private ColorOption enemyOutlineColor;
    private BooleanOption outlineTruces;
    private ColorOption truceOutlineColor;
    private BooleanOption showMystics;
    private BooleanOption showWeakEnchantments;
    private DoubleOption mysticOffset;
    private final List<NametagLabel> labels = new ArrayList<>();
    private final Set<Entity> seen = new HashSet<>();

    public Nametag(PlayerLists lists, Focus focus, VenomTimer venom, PinTimer pins) {
        this.lists = lists;
        this.focus = focus;
        this.venom = venom;
        this.pins = pins;
    }

    @Override
    public String getName() {
        return "Nametag";
    }

    @Override
    public Category getCategory() {
        return Category.VISUALS;
    }

    @Override
    public String getDescription() {
        return "Resizes the nametag above a player and writes their health, timers and mystics into it";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleConfigGroup general = config.getOrCreateGroup("General");
        scale = general.addDouble("Scale", 1, 0.5, 4.0, 1, "x",
                "How big a nametag is next to vanilla's, measured at 8 blocks");
        minScale = general.addDouble("Min Scale", 0.5, 0, 4.0, 1, "x",
                "Size a nametag never shrinks below however far away the player is");
        maxScale = general.addDouble("Max Scale", 10.0, 0.1, 10.0, 1, "x",
                "Size a nametag never grows past however close the player is");
        alwaysInFront = general.addBoolean("Always In Front", true,
                "Whether nametags draw on top of the world, sneaking players included, instead of behind it");
        preventOverlap = general.addBoolean("Prevent Overlap", true,
                "Whether extra lines stack towards the top of the screen rather than straight up, keeping them apart when seen from above");
        showSelf = general.addBoolean("Show Self", true,
                "Whether your own nametag is drawn above your head in third person, which vanilla never does");
        ModuleConfigGroup info = config.getOrCreateGroup("Info");
        showHealth = info.addBoolean("Show Health", true,
                "Whether a player's health and absorption are written into their nametag");
        halveHealth = info.addBoolean("Halve Health", false,
                "Whether the health readout counts hearts rather than half hearts");
        showVenom = info.addBoolean("Show Venom", true,
                "Whether how long a player has left on Combo: Venom is written into their nametag");
        showPin = info.addBoolean("Show Pin", true,
                "Whether how long a player stays pinned by Pin down is written into their nametag");
        ModuleConfigGroup outline = config.getOrCreateGroup("Outline");
        outlineEnemies = outline.addBoolean("Outline Enemies", true,
                "Whether the nametag of a player on the enemy list is framed");
        outlineWatched = outline.addBoolean("Outline Watched", true,
                "Whether the nametag of a player on the watch list is framed, in the enemy colour");
        enemyOutlineColor = outline.addColor("Enemy Outline Color", 0xFFFF0000,
                "Colour of the frame around an enemy's nametag");
        outlineTruces = outline.addBoolean("Outline Truces", true,
                "Whether the nametag of a player on the truce list is framed");
        truceOutlineColor = outline.addColor("Truce Outline Color", 0xFF00DDFF,
                "Colour of the frame around a truce's nametag");
        ModuleConfigGroup mystics = config.getOrCreateGroup("Mystics");
        showMystics = mystics.addBoolean("Show Mystics", true,
                "Whether the enchantments on a player's pants and sword are listed above their nametag");
        showWeakEnchantments = mystics.addBoolean("Show Weak Enchantments", false,
                "Whether enchantments that rarely decide a fight are listed too");
        mysticOffset = mystics.addDouble("Mystic Offset", 0.3, 0, 1.5, 2, "",
                "How far above the nametag the first line sits");
        ModuleToggle.register(config, true, 0, this::enable, this::disable);
    }

    private void enable() {
        EventBus.CLIENT.register(this, DisplayNameEvent.class, this::name);
        EventBus.CLIENT.register(this, RenderLabelEvent.class, this::label);
        EventBus.CLIENT.register(this, RenderNameEvent.class, this::range);
        EventBus.CLIENT.register(this, RenderWorldEvent.class, this::render);
    }

    private void disable() {
        EventBus.CLIENT.unregister(this);
        labels.clear();
        seen.clear();
    }

    private int border(Entity entity) {
        UUID id = entity.getUniqueID();
        if (outlineTruces.get() && lists.truce.contains(id)) return truceOutlineColor.get();
        if (outlineEnemies.get() && lists.enemy.contains(id) || outlineWatched.get() && lists.watch.contains(id)) {
            return enemyOutlineColor.get();
        }
        return 0;
    }

    private void name(DisplayNameEvent event) {
        EntityPlayer player = event.getPlayer();
        StringBuilder info = new StringBuilder();
        if (showHealth.get()) {
            float hp = player.getHealth() + player.getAbsorptionAmount();
            info.append(hp < 6 ? " §c" : hp < 12 ? " §e" : " §a")
                    .append(String.format(Locale.ROOT, "%.1f", halveHealth.get() ? hp / 2 : hp));
        }
        int poison = venom.remainingTicks(player.getUniqueID());
        if (showVenom.get() && poison > 0) info.append(String.format(Locale.ROOT, " §a§l%.1fs", poison / 20.0));
        int pin = pins.remainingTicks(player.getUniqueID());
        if (showPin.get() && pin > 0) info.append(String.format(Locale.ROOT, " §b§l%.1fs", pin / 20.0));
        if (info.length() > 0) event.setName(new ChatComponentText("").appendSibling(event.getName())
                .appendSibling(new ChatComponentText(info.toString())));
    }

    private void range(RenderNameEvent event) {
        if (event.getEntity() instanceof EntityOtherPlayerMP) event.setInvisible(false);
        if (alwaysInFront.get() && event.getEntity() instanceof EntityPlayer) {
            event.setSneaking(false);
            event.setRange(4096);
        }
    }

    private static double distanceSquared(double x, double y, double z) {
        return x * x + y * y + z * z;
    }

    private float size(Entity entity, double x, double y, double z) {
        double distance = Math.sqrt(distanceSquared(x, y + entity.height + 0.5, z));
        double factor = GuiUtils.clamp(scale.get() * 8 / distance, minScale.get(), maxScale.get());
        return (float) (0.02666667F * factor * distance / 8);
    }

    private void label(RenderLabelEvent event) {
        Entity entity = event.getEntity();
        if (!(entity instanceof EntityPlayer)) return;
        event.setCancelled(true);
        // Show Self draws our label once, even when the client supplies its own.
        if (entity == mc.thePlayer) return;
        seen.add(entity);
        double x = event.getX(), y = event.getY(), z = event.getZ();
        float scale = size(entity, x, y, z);
        if (alwaysInFront.get()) {
            labels.add(new NametagLabel(entity, event.getText(), x, y, z, scale));
            return;
        }
        double max = event.getMaxDistance();
        if (distanceSquared(x, y, z) > max * max) return;
        draw(entity, event.getText(), x, y, z, scale, 0, 0, true, border(entity));
    }

    private void draw(Entity entity, String text, double x, double y, double z, float scale,
                      float worldOffset, float screenOffset, boolean depthTest, int border) {
        RenderManager view = mc.getRenderManager();
        WorldRenderUtils.label(text, x + view.viewerPosX, y + entity.height + 0.5 + worldOffset + view.viewerPosY,
                z + view.viewerPosZ, scale, screenOffset, depthTest, border);
    }

    private void add(EntityPlayer player, float partial) {
        RenderManager view = mc.getRenderManager();
        Vec3 pos = WorldRenderUtils.position(player, partial);
        double x = pos.xCoord - view.viewerPosX, y = pos.yCoord - view.viewerPosY, z = pos.zCoord - view.viewerPosZ;
        labels.add(new NametagLabel(player, player.getDisplayName().getFormattedText(), x, y, z, size(player, x, y, z)));
    }

    private void mystics(EntityOtherPlayerMP player, float partial) {
        PitMysticItem pants = PitMysticItem.fromItemStack(player.getEquipmentInSlot(PitItemType.PANTS.getArmorSlot()));
        PitMysticItem sword = PitMysticItem.fromItemStack(player.getEquipmentInSlot(PitItemType.SWORD.getArmorSlot()));
        String[] lines = {
                pants == null ? "" : pants.getMysticOverview(showWeakEnchantments.get(), true),
                sword == null ? "" : sword.getMysticOverview(showWeakEnchantments.get(), true)
        };
        RenderManager view = mc.getRenderManager();
        Vec3 pos = WorldRenderUtils.position(player, partial);
        double x = pos.xCoord - view.viewerPosX, y = pos.yCoord - view.viewerPosY, z = pos.zCoord - view.viewerPosZ;
        if (!alwaysInFront.get() && distanceSquared(x, y, z) > 4096) return;
        float size = size(player, x, y, z);
        float relativeSize = size / 0.02666667f;
        float offset = (float) (mysticOffset.get() * relativeSize);
        for (String line : lines) {
            if (line.isEmpty()) continue;
            draw(player, line, x, y, z, size, preventOverlap.get() ? 0 : offset,
                    preventOverlap.get() ? offset : 0, !alwaysInFront.get(), 0);
            offset += 0.25f * relativeSize;
        }
    }

    private void render(RenderWorldEvent event) {
        float partial = event.getPartialTicks();
        if (showSelf.get() && mc.gameSettings.thirdPersonView != 0 && mc.getRenderViewEntity() == mc.thePlayer) {
            add(mc.thePlayer, partial);
        }
        if (alwaysInFront.get()) {
            for (EntityOtherPlayerMP player : HypixelUtils.players()) {
                if (!seen.contains(player) && !focus.isInvisible(player.getUniqueID())) add(player, partial);
            }
        }
        seen.clear();
        if (labels.isEmpty() && !showMystics.get()) return;
        GlStateManager.alphaFunc(GL11.GL_GREATER, 0.1f);
        if (showMystics.get()) {
            for (EntityOtherPlayerMP player : HypixelUtils.players()) {
                if (!focus.isInvisible(player.getUniqueID())) mystics(player, partial);
            }
        }
        Vec3 camera = ActiveRenderInfo.getPosition();
        labels.sort(Comparator.comparingDouble(label -> -distanceSquared(label.getX() - camera.xCoord,
                label.getY() - camera.yCoord, label.getZ() - camera.zCoord)));
        for (NametagLabel label : labels) {
            Entity entity = label.getEntity();
            draw(entity, label.getText(), label.getX(), label.getY(), label.getZ(), label.getScale(),
                    0, 0, !alwaysInFront.get(), border(entity));
        }
        labels.clear();
        GlStateManager.disableLighting();
    }
}
