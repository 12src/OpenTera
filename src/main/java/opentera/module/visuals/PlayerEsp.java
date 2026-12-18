package opentera.module.visuals;

import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.util.AxisAlignedBB;
import opentera.config.BooleanOption;
import opentera.config.ColorOption;
import opentera.config.DoubleOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.event.RenderWorldEvent;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ProfileList;
import opentera.pit.PitEnchantmentType;
import opentera.util.GuiUtils;
import opentera.util.HypixelUtils;
import opentera.util.ModuleUtils;
import opentera.util.PitUtils;
import opentera.util.WorldRenderUtils;

public final class PlayerEsp implements Module {
    private final ProfileList enemy;
    private final ProfileList watch;
    private final ProfileList truce;
    private DoubleOption width;
    private BooleanOption fadeBox;
    private BooleanOption fadeOutline;
    private BooleanOption showEnemies;
    private BooleanOption showWatched;
    private ColorOption enemyBox;
    private ColorOption enemyOutline;
    private BooleanOption showTruces;
    private ColorOption truceBox;
    private ColorOption truceOutline;
    private BooleanOption showVenom;
    private ColorOption venomBox;
    private ColorOption venomOutline;
    private BooleanOption prioritizeVenom;
    private BooleanOption venomEnemiesOnly;
    private BooleanOption showHunters;
    private ColorOption hunterBox;
    private ColorOption hunterOutline;

    public PlayerEsp(ProfileList enemy, ProfileList watch, ProfileList truce) {
        this.enemy = enemy;
        this.watch = watch;
        this.truce = truce;
    }

    @Override
    public String getName() {
        return "PlayerESP";
    }

    @Override
    public Category getCategory() {
        return Category.VISUALS;
    }

    @Override
    public String getDescription() {
        return "Draws a box around every player worth looking at";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleConfigGroup general = config.getOrCreateGroup("General");
        width = general.addDouble("Outline Width", 2, 1, 5, 1, " px",
                "How thick the edges of the box are");
        fadeBox = general.addBoolean("Fade Box", true,
                "Whether the box fades out as the player gets closer, reaching full opacity at 18 blocks");
        fadeOutline = general.addBoolean("Fade Outline", true,
                "Whether the edges of the box fade the same way");
        ModuleConfigGroup enemies = config.getOrCreateGroup("Enemies");
        showEnemies = enemies.addBoolean("Show Enemies", true,
                "Whether to draw a box around players on the enemy list");
        showWatched = enemies.addBoolean("Show Watched", true,
                "Whether to draw a box around players on the watch list, in the enemy colour");
        enemyBox = enemies.addColor("Enemy Box Color", 0x80ff0000,
                "Colour enemies are filled with");
        enemyOutline = enemies.addColor("Enemy Outline Color", 0x80ff0000,
                "Colour of the edges of the box");
        ModuleConfigGroup truces = config.getOrCreateGroup("Truces");
        showTruces = truces.addBoolean("Show Truces", true,
                "Whether to draw a box around players on the truce list");
        truceBox = truces.addColor("Truce Box Color", 0x8000ddff,
                "Colour truces are filled with");
        truceOutline = truces.addColor("Truce Outline Color", 0x8000ddff,
                "Colour of the edges of the box");
        ModuleConfigGroup venom = config.getOrCreateGroup("Venom");
        showVenom = venom.addBoolean("Show Venom", true,
                "Whether to draw a box around players wearing Combo: Venom pants");
        venomBox = venom.addColor("Venom Box Color", 0x8000ff00,
                "Colour Venom wearers are filled with");
        venomOutline = venom.addColor("Venom Outline Color", 0x8000ff00,
                "Colour of the edges of the box");
        prioritizeVenom = venom.addBoolean("Prioritize Venom", false,
                "Whether a Venom wearer is drawn in the Venom colour even when they are on the enemy or watch list");
        venomEnemiesOnly = venom.addBoolean("Venom Enemies Only", false,
                "Whether to drop Venom wearers who are on neither the enemy nor the watch list");
        ModuleConfigGroup bounty = config.getOrCreateGroup("Bounty Hunters");
        showHunters = bounty.addBoolean("Show Bounty Hunters", true,
                "Whether to draw a box around players wearing golden pants");
        hunterBox = bounty.addColor("Bounty Hunter Box Color", 0x80ffaa00,
                "Colour bounty hunters are filled with");
        hunterOutline = bounty.addColor("Bounty Hunter Outline Color", 0x80ffaa00,
                "Colour of the edges of the box");
        ModuleUtils.init(config, true, 0,
                () -> ModuleUtils.events().register(this, RenderWorldEvent.class, this::render),
                () -> ModuleUtils.events().unregister(this));
    }

    private PlayerEspColors colors(EntityOtherPlayerMP player) {
        UUID id = player.getUniqueID();
        if (showTruces.get() && truce.contains(id)) return new PlayerEspColors(truceBox.get(), truceOutline.get());
        boolean listedEnemy = enemy.contains(id);
        boolean watched = watch.contains(id);
        boolean venom = showVenom.get() && (!venomEnemiesOnly.get() || listedEnemy || watched)
                && PitUtils.hasEnchantment(player, PitEnchantmentType.P_COMBO_VENOM);
        if (venom && prioritizeVenom.get()) return new PlayerEspColors(venomBox.get(), venomOutline.get());
        if ((showEnemies.get() && listedEnemy) || (showWatched.get() && watched)) {
            return new PlayerEspColors(enemyBox.get(), enemyOutline.get());
        }
        if (showHunters.get() && PitUtils.wearsGoldPants(player) && HypixelUtils.isInPit()) {
            return new PlayerEspColors(hunterBox.get(), hunterOutline.get());
        }
        return venom ? new PlayerEspColors(venomBox.get(), venomOutline.get()) : null;
    }

    private static int fade(int color, double opacity) {
        return GuiUtils.withAlpha(color, (int) ((color >>> 24) * opacity));
    }

    private void render(RenderWorldEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        for (EntityOtherPlayerMP player : HypixelUtils.players()) {
            PlayerEspColors colors = colors(player);
            if (colors == null) continue;
            double opacity = Math.min(1, player.getDistanceSqToEntity(mc.getRenderViewEntity()) / 324);
            int box = colors.getBox();
            int outline = colors.getOutline();
            AxisAlignedBB bounds = WorldRenderUtils.bounds(player, event.getPartialTicks());
            WorldRenderUtils.fill(bounds, fadeBox.get() ? fade(box, opacity) : box);
            WorldRenderUtils.outline(bounds, width.get(), fadeOutline.get() ? fade(outline, opacity) : outline);
        }
    }
}
