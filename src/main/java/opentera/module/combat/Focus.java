package opentera.module.combat;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.EnumChatFormatting;
import opentera.config.BooleanOption;
import opentera.config.EnumOption;
import opentera.config.IntOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.event.EventBus;
import opentera.event.client.ClientTickStartEvent;
import opentera.event.gui.TabEntryEvent;
import opentera.event.player.PickEntityEvent;
import opentera.event.render.DepthMaskEvent;
import opentera.event.render.RenderEntityEvent;
import opentera.event.render.RenderGlintEvent;
import opentera.event.render.RenderPlayerEndEvent;
import opentera.event.render.RenderPlayerStartEvent;
import opentera.game.HypixelUtils;
import opentera.game.chat.MessageLevel;
import opentera.game.chat.MessageUtils;
import opentera.game.pit.PitEnchantmentType;
import opentera.game.pit.PitEventType;
import opentera.game.pit.PitUtils;
import opentera.module.Category;
import opentera.module.KeyBindings;
import opentera.module.Module;
import opentera.module.profile.ProfileList;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;

public final class Focus implements Module {
    private final ProfileList enemy;
    private final ProfileList watch;
    private BooleanOption eventMode;
    private BooleanOption threatMode;
    private BooleanOption nonThreatMode;
    private BooleanOption hideThreats;
    private BooleanOption showMessage;
    private BooleanOption hideFromTab;
    private EnumOption renderMode;
    private IntOption opacity;
    private final Set<UUID> hidden = new HashSet<>();
    private FocusPriority mode = FocusPriority.DISABLED;
    private boolean transparent;

    public Focus(ProfileList enemy, ProfileList watch) {
        this.enemy = enemy;
        this.watch = watch;
    }

    @Override
    public String getName() {
        return "Focus";
    }

    @Override
    public Category getCategory() {
        return Category.PIT;
    }

    @Override
    public String getDescription() {
        return "Hides every player you are not there to fight, its keybind cycling through the modes rather than toggling";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleConfigGroup general = config.getOrCreateGroup("General");
        eventMode = general.addBoolean("Event / Enemy", true,
                "Whether the keybind offers the Event / Enemy mode, which keeps the event's targets and the enemy and watch lists");
        threatMode = general.addBoolean("Threat", true,
                "Whether the keybind offers the Threat mode, which keeps mystic pants and diamond chestplates");
        nonThreatMode = general.addBoolean("Non-Threat", true,
                "Whether the keybind offers the Non-Threat mode, which keeps everyone the Threat mode hides");
        hideThreats = general.addBoolean("Hide Threats", true,
                "Whether Event / Enemy hides threats as well, leaving the ones on the enemy or watch list and the beast alone");
        showMessage = general.addBoolean("Show Message", false,
                "Whether to name the mode in chat every time the keybind cycles it");
        hideFromTab = general.addBoolean("Hide From Tab", false,
                "Whether a hidden player also disappears from the tab list, hiding them from other mods that read it");
        ModuleConfigGroup rendering = config.getOrCreateGroup("Rendering");
        renderMode = rendering.addEnum("Rendering Mode", 1, Arrays.asList("Invisible", "Transparent"),
                "Whether a hidden player is dropped outright or drawn faintly");
        opacity = rendering.addInt("Opacity", 25, 0, 100, "%",
                "How solid a hidden player is drawn in Transparent mode");
        KeyBindings.bind(config.getOrCreateGroup("Binding").addKeybind("Keybind", 0,
                "Key that cycles the focus mode"), this::cycle);
        EventBus.CLIENT.register(this, ClientTickStartEvent.class, event -> update());
        EventBus.CLIENT.register(this, DepthMaskEvent.class, event -> {
            if (transparent && event.isFlag()) event.setCancelled(true);
        });
        EventBus.CLIENT.register(this, PickEntityEvent.class, event -> {
            if (!hidden.isEmpty()) event.getEntities().removeIf(entity -> isHidden(entity.getUniqueID()));
        });
        EventBus.CLIENT.register(this, RenderEntityEvent.class, event -> {
            if (renderMode.get() == 0 && isHidden(event.getEntity().getUniqueID())) event.setCancelled(true);
        });
        EventBus.CLIENT.register(this, RenderGlintEvent.class, event -> {
            if (transparent) event.setCancelled(true);
        });
        EventBus.CLIENT.register(this, RenderPlayerEndEvent.class, event -> endRender());
        EventBus.CLIENT.register(this, RenderPlayerStartEvent.class, event -> {
            if (renderMode.get() != 1 || !isHidden(event.getPlayer().getUniqueID())) return;
            transparent = true;
            GlStateManager.enableBlend();
            GlStateManager.blendFunc(GL11.GL_CONSTANT_ALPHA, GL11.GL_ONE_MINUS_CONSTANT_ALPHA);
            GL14.glBlendColor(0, 0, 0, opacity.get() / 100f);
            GlStateManager.depthMask(false);
        });
        EventBus.CLIENT.register(this, TabEntryEvent.class, event -> {
            if (!hidden.isEmpty() && hideFromTab.get() && isHidden(event.getInfo().getGameProfile().getId())) {
                event.setCancelled(true);
            }
        });
    }

    public FocusPriority mode() {
        return mode;
    }

    public boolean isHidden(UUID id) {
        return hidden.contains(id);
    }

    public boolean isInvisible(UUID id) {
        return renderMode.get() == 0 && isHidden(id);
    }

    private void endRender() {
        if (!transparent) return;
        transparent = false;
        GlStateManager.depthMask(true);
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GlStateManager.disableBlend();
    }

    private void cycle() {
        FocusPriority[] modes = FocusPriority.values();
        do {
            mode = modes[(mode.ordinal() + 1) % modes.length];
        } while (!available(mode));
        if (showMessage.get()) MessageUtils.send(MessageLevel.INFO, "Focus: " + mode.getLabel());
    }

    private boolean available(FocusPriority priority) {
        if (priority == FocusPriority.EVENT_ENEMY) return eventMode.get();
        if (priority == FocusPriority.THREAT) return threatMode.get();
        if (priority == FocusPriority.NON_THREAT) return nonThreatMode.get();
        return true;
    }

    private void update() {
        hidden.clear();
        if (mode == FocusPriority.DISABLED || Minecraft.getMinecraft().thePlayer == null) return;
        PitEventType event = mode == FocusPriority.EVENT_ENEMY ? PitUtils.currentEvent() : null;
        for (EntityOtherPlayerMP player : HypixelUtils.players()) {
            if (!keep(player, event)) hidden.add(player.getUniqueID());
        }
    }

    private boolean keep(EntityOtherPlayerMP player, PitEventType event) {
        if (mode == FocusPriority.THREAT) return PitUtils.hasMysticPantsOrDiamondChest(player);
        if (mode == FocusPriority.NON_THREAT) return !PitUtils.hasMysticPantsOrDiamondChest(player);
        boolean beast = event == PitEventType.BEAST && isBeast(player.getName());
        UUID id = player.getUniqueID();
        boolean listed = enemy.contains(id) || watch.contains(id);
        if (hideThreats.get() && !listed && !beast && PitUtils.hasMysticPantsOrDiamondChest(player)) return false;
        String local = Minecraft.getMinecraft().thePlayer.getName();
        if (event == PitEventType.TEAM_DEATHMATCH) return PitUtils.team(local) != PitUtils.team(player.getName());
        if (event == PitEventType.BEAST) {
            if (isBeast(local)) return !beast && !PitUtils.hasEnchantment(player, PitEnchantmentType.P_SOMBER);
            if (beast) return true;
        }
        return listed;
    }

    private static boolean isBeast(String name) {
        return HypixelUtils.tabName(name).endsWith(" " + EnumChatFormatting.GREEN + EnumChatFormatting.BOLD + "BEAST");
    }
}
