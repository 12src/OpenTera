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
import opentera.event.DisplayNameEvent;
import opentera.event.RenderLabelEvent;
import opentera.event.RenderNameEvent;
import opentera.event.RenderWorldEvent;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ProfileList;
import opentera.module.combat.Focus;
import opentera.module.pit.PinTimer;
import opentera.module.pit.VenomTimer;
import opentera.pit.PitMysticItem;
import opentera.util.GuiUtils;
import opentera.util.HypixelUtils;
import opentera.util.ModuleUtils;
import opentera.util.WorldRenderUtils;

public final class Nametag implements Module {
    private final Minecraft mc = Minecraft.getMinecraft();
    private final ProfileList enemy;
    private final ProfileList watch;
    private final ProfileList truce;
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

    public Nametag(ProfileList enemy, ProfileList watch, ProfileList truce, Focus focus, VenomTimer venom, PinTimer pins) {
        this.enemy = enemy;
        this.watch = watch;
        this.truce = truce;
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
        ModuleUtils.init(config, true, 0, this::enable, this::disable);
    }

    private void enable() {
        ModuleUtils.events().register(this, DisplayNameEvent.class, this::name);
        ModuleUtils.events().register(this, RenderLabelEvent.class, this::label);
        ModuleUtils.events().register(this, RenderNameEvent.class, this::range);
        ModuleUtils.events().register(this, RenderWorldEvent.class, this::render);
    }

    private void disable() {
        ModuleUtils.events().unregister(this);
        seen.clear();
        labels.clear();
    }

    private int border(Entity entity) {
        UUID id = entity.getUniqueID();
        if (outlineTruces.get() && truce.contains(id)) return truceOutlineColor.get();
        if (outlineEnemies.get() && enemy.contains(id) || outlineWatched.get() && watch.contains(id)) {
            return enemyOutlineColor.get();
        }
        return 0;
    }

    private void name(DisplayNameEvent event) {
        EntityPlayer player = event.getPlayer();
        StringBuilder info = new StringBuilder();
        if (showHealth.get()) {
            float hp = player.getHealth() + player.getAbsorptionAmount();
            info.append(hp <= 6 ? " §c" : hp <= 12 ? " §e" : " §a")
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
        if (!(event.getEntity() instanceof EntityPlayer)) return;
        if (event.getEntity() instanceof EntityOtherPlayerMP) event.setSneaking(false);
        if (alwaysInFront.get()) {
            event.setInvisible(false);
            event.setRange(4096);
        }
    }

    private float size(Entity entity, double x, double y, double z) {
        double distance = Math.sqrt(x * x + (y + entity.height + 0.5) * (y + entity.height + 0.5) + z * z);
        return (float) (GuiUtils.clamp(distance * scale.get() / 8, minScale.get(), maxScale.get()) * 0.02666667);
    }

    private void label(RenderLabelEvent event) {
        if (!(event.getEntity() instanceof EntityPlayer) || event.isCancelled()) return;
        Entity entity = event.getEntity();
        event.setCancelled(true);
        if (focus.isInvisible(entity.getUniqueID())) return;
        seen.add(entity);
        double x = event.getX(), y = event.getY(), z = event.getZ();
        NametagLabel label = new NametagLabel(entity, event.getText(), x, y, z, size(entity, x, y, z));
        if (alwaysInFront.get()) labels.add(label);
        else if (x * x + y * y + z * z <= event.getMaxDistance() * event.getMaxDistance()) draw(label);
    }

    private void draw(NametagLabel label) {
        Entity entity = label.getEntity();
        RenderManager view = mc.getRenderManager();
        WorldRenderUtils.label(label.getText(), label.getX() + view.viewerPosX,
                label.getY() + entity.height + 0.5 + view.viewerPosY, label.getZ() + view.viewerPosZ,
                label.getScale(), 0, !alwaysInFront.get(), border(entity));
    }

    private void add(EntityPlayer player, float partial) {
        Vec3 pos = WorldRenderUtils.position(player, partial);
        RenderManager view = mc.getRenderManager();
        double x = pos.xCoord - view.viewerPosX, y = pos.yCoord - view.viewerPosY, z = pos.zCoord - view.viewerPosZ;
        labels.add(new NametagLabel(player, player.getDisplayName().getFormattedText(), x, y, z, size(player, x, y, z)));
    }

    private void mystics(EntityOtherPlayerMP player, float partial) {
        Vec3 pos = WorldRenderUtils.position(player, partial);
        RenderManager view = mc.getRenderManager();
        double x = pos.xCoord - view.viewerPosX, y = pos.yCoord - view.viewerPosY, z = pos.zCoord - view.viewerPosZ;
        if (!alwaysInFront.get() && x * x + y * y + z * z > 4096) return;
        float size = size(player, x, y, z);
        float relativeSize = size / 0.02666667f;
        float offset = (float) mysticOffset.get() * relativeSize;
        for (int slot : new int[]{2, 0}) {
            PitMysticItem item = PitMysticItem.fromItemStack(player.getEquipmentInSlot(slot));
            if (item == null) continue;
            String line = item.getMysticOverview(showWeakEnchantments.get(), true);
            if (line.isEmpty()) continue;
            WorldRenderUtils.label(line, pos.xCoord, pos.yCoord + player.height + 0.5 + (preventOverlap.get() ? 0 : offset),
                    pos.zCoord, size, preventOverlap.get() ? offset : 0, !alwaysInFront.get(), 0);
            offset += 0.25f * relativeSize;
        }
    }

    private void render(RenderWorldEvent event) {
        float partial = event.getPartialTicks();
        if (showSelf.get() && mc.gameSettings.thirdPersonView != 0 && mc.getRenderViewEntity() == mc.thePlayer) {
            add(mc.thePlayer, partial);
        }
        for (EntityOtherPlayerMP player : HypixelUtils.players()) {
            if (focus.isInvisible(player.getUniqueID())) continue;
            if (alwaysInFront.get() && !seen.contains(player)) add(player, partial);
            if (showMystics.get()) mystics(player, partial);
        }
        seen.clear();
        labels.sort(Comparator.comparingDouble(label -> -(label.getX() * label.getX()
                + label.getY() * label.getY() + label.getZ() * label.getZ())));
        labels.forEach(this::draw);
        labels.clear();
        GlStateManager.disableLighting();
    }
}
