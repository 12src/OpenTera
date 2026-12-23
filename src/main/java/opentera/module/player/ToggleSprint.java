package opentera.module.player;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.settings.KeyBinding;
import opentera.config.BooleanOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.event.EventBus;
import opentera.event.player.PlayerTickStartEvent;
import opentera.event.render.FovModifierEvent;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ModuleToggle;
import opentera.module.combat.KeepSprint;

public final class ToggleSprint implements Module {
    private final Minecraft mc = Minecraft.getMinecraft();
    private final KeepSprint keepSprint;
    private final InvMove movement;
    private BooleanOption keepFov;
    private float previous = 1;

    public ToggleSprint(KeepSprint keepSprint, InvMove movement) {
        this.keepSprint = keepSprint;
        this.movement = movement;
    }

    @Override
    public String getName() {
        return "ToggleSprint";
    }

    @Override
    public Category getCategory() {
        return Category.PLAYER;
    }

    @Override
    public String getDescription() {
        return "Keeps sprint held down without holding the key";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleConfigGroup general = config.getOrCreateGroup("General");
        keepFov = general.addBoolean("Keep FOV", true,
                "Whether to hold the sprint field of view while a hit takes sprint away");
        ModuleToggle.register(config, true, 0, this::enable, this::disable);
    }

    private void enable() {
        EventBus.CLIENT.register(this, FovModifierEvent.class, this::fov);
        EventBus.CLIENT.register(this, PlayerTickStartEvent.class, this::tick);
    }

    private void disable() {
        EventBus.CLIENT.unregister(this);
        KeyBinding.setKeyBindState(mc.gameSettings.keyBindSprint.getKeyCode(), false);
        previous = 1;
    }

    private void fov(FovModifierEvent event) {
        float value = event.getModifier();
        EntityPlayerSP player = mc.thePlayer;
        if (!player.isSprinting() && keepFov.get() && previous > value
                && player.movementInput.moveForward > 0 && !player.isUsingItem()) {
            event.setModifier(previous);
        } else {
            previous = value;
        }
    }

    private void tick(PlayerTickStartEvent event) {
        if ((mc.currentScreen == null || movement.isReleased()) && !keepSprint.suppressSprint()) {
            KeyBinding.setKeyBindState(mc.gameSettings.keyBindSprint.getKeyCode(), true);
        }
    }
}
