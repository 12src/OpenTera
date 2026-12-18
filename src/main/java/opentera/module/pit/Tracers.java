package opentera.module.pit;

import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.Vec3;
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
import opentera.pit.PitMysticItem;
import opentera.util.GuiUtils;
import opentera.util.HypixelUtils;
import opentera.util.ModuleUtils;
import opentera.util.PitUtils;
import opentera.util.WorldRenderUtils;
import org.lwjgl.opengl.GL11;

public final class Tracers implements Module {
    private final ProfileList enemy;
    private final ProfileList watch;
    private final ProfileList truce;
    private DoubleOption lineWidth;
    private ColorOption truceColor;
    private BooleanOption recolorSpawn;
    private ColorOption spawnColor;
    private BooleanOption showEnemies;
    private BooleanOption showWatched;
    private BooleanOption showTruces;
    private BooleanOption venomOnly;
    private BooleanOption hideSpawn;
    private BooleanOption hideDiamond;
    private BooleanOption hideIron;
    private BooleanOption hideNaked;

    public Tracers(ProfileList enemy, ProfileList watch, ProfileList truce) {
        this.enemy = enemy;
        this.watch = watch;
        this.truce = truce;
    }

    @Override
    public String getName() {
        return "Tracers";
    }

    @Override
    public Category getCategory() {
        return Category.PIT;
    }

    @Override
    public String getDescription() {
        return "Draws a line from the camera to every player worth looking at";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleConfigGroup general = config.getOrCreateGroup("General");
        lineWidth = general.addDouble("Line Width", 2, 1, 5, 1, " px",
                "How thick the lines are");
        truceColor = general.addColor("Truce Color", 0xff00ddff,
                "Colour of the line drawn to a player on the truce list, where an enemy's is red up close fading to green at 54 blocks");
        recolorSpawn = general.addBoolean("Recolor In Spawn", true,
                "Whether a player standing inside the Pit spawn is drawn in the spawn colour instead");
        spawnColor = general.addColor("Spawn Color", 0x80ffffff,
                "Colour of the line drawn to a player in spawn");
        ModuleConfigGroup targets = config.getOrCreateGroup("Targets");
        showEnemies = targets.addBoolean("Show Enemies", true,
                "Whether to draw a line to players on the enemy list");
        showWatched = targets.addBoolean("Show Watched", true,
                "Whether to draw a line to players on the watch list, in the enemy colour");
        showTruces = targets.addBoolean("Show Truces", false,
                "Whether to draw a line to players on the truce list");
        venomOnly = targets.addBoolean("Venom Only", false,
                "Whether to drop enemies who are not wearing Combo: Venom pants");
        ModuleConfigGroup filters = config.getOrCreateGroup("Filters");
        hideSpawn = filters.addBoolean("Hide In Spawn", false,
                "Whether to drop players standing inside the Pit spawn");
        hideDiamond = filters.addBoolean("Hide Diamond", false,
                "Whether to drop players wearing diamond armour and no mystic pants");
        hideIron = filters.addBoolean("Hide Iron", false,
                "Whether to drop players wearing iron or chainmail armour and no mystic pants");
        hideNaked = filters.addBoolean("Hide Naked", false,
                "Whether to drop players missing a piece of armour and wearing no mystic pants");
        ModuleUtils.init(config, true, 0,
                () -> ModuleUtils.events().register(this, RenderWorldEvent.class, this::render),
                () -> ModuleUtils.events().unregister(this));
    }

    private int color(EntityOtherPlayerMP player) {
        UUID id = player.getUniqueID();
        boolean hostile = (showEnemies.get() && enemy.contains(id)) || (showWatched.get() && watch.contains(id));
        if (hostile && (!venomOnly.get() || PitUtils.hasEnchantment(player, PitEnchantmentType.P_COMBO_VENOM))) {
            return GuiUtils.redToGreen(player.getDistanceToEntity(Minecraft.getMinecraft().getRenderViewEntity()) / 54f);
        }
        return showTruces.get() && truce.contains(id) ? truceColor.get() : 0;
    }

    private boolean hidden(EntityOtherPlayerMP player) {
        if (hideSpawn.get() && PitUtils.inSpawn(player)) return true;
        PitMysticItem pants = PitMysticItem.fromItemStack(player.getEquipmentInSlot(2));
        if (pants != null && !pants.getEnchantments().isEmpty()) return false;
        if (PitUtils.wearsMaterial(player, "diamond")) return hideDiamond.get();
        if (PitUtils.wearsMaterial(player, "chainmail") || PitUtils.wearsMaterial(player, "iron")) return hideIron.get();
        return hideNaked.get() && PitUtils.missingArmor(player);
    }

    private void render(RenderWorldEvent event) {
        RenderManager view = Minecraft.getMinecraft().getRenderManager();
        Vec3 origin = ActiveRenderInfo.getPosition().addVector(view.viewerPosX, view.viewerPosY, view.viewerPosZ);
        WorldRenderUtils.beginOverlay();
        try {
            GL11.glLineWidth((float) lineWidth.get());
            Tessellator tessellator = Tessellator.getInstance();
            WorldRenderer buffer = tessellator.getWorldRenderer();
            buffer.begin(GL11.GL_LINES, DefaultVertexFormats.POSITION_COLOR);
            for (EntityOtherPlayerMP player : HypixelUtils.players()) {
                int color = color(player);
                if (color == 0 || hidden(player)) continue;
                if (recolorSpawn.get() && PitUtils.inSpawn(player)) color = spawnColor.get();
                Vec3 pos = WorldRenderUtils.position(player, event.getPartialTicks());
                WorldRenderUtils.vertex(buffer, origin.xCoord, origin.yCoord, origin.zCoord, color);
                WorldRenderUtils.vertex(buffer, pos.xCoord, pos.yCoord + player.height / 2, pos.zCoord, color);
            }
            tessellator.draw();
        } finally {
            WorldRenderUtils.endOverlay();
        }
    }
}
