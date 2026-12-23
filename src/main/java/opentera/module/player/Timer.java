package opentera.module.player;

import net.minecraft.client.Minecraft;
import opentera.config.DoubleOption;
import opentera.config.ModuleConfig;
import opentera.mixin.AccessorMinecraft;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ModuleToggle;

public class Timer implements Module {
    private DoubleOption speed;
    private boolean enabled;
    private Float overrideSpeed;

    @Override
    public String getName() {
        return "Timer";
    }

    @Override
    public Category getCategory() {
        return Category.PLAYER;
    }

    @Override
    public String getDescription() {
        return "Slows the game clock down, so the client ticks slower than the server";
    }

    @Override
    public void init(ModuleConfig config) {
        speed = config.getOrCreateGroup("General").addDouble("Speed", 1, 0.05, 1, 2, "x",
                "How fast the game clock runs compared to normal");
        speed.observe(value -> updateSpeed());
        ModuleToggle.register(config, false, 0, this::onEnable, this::onDisable);
    }

    public void onEnable() {
        enabled = true;
        updateSpeed();
    }

    public void onDisable() {
        enabled = false;
        updateSpeed();
    }

    @Override
    public String getSuffix() {
        return speed.format(speed.get());
    }

    public void setOverrideSpeed(Float value) {
        overrideSpeed = value;
        updateSpeed();
    }

    private void updateSpeed() {
        float multiplier = overrideSpeed != null ? overrideSpeed : enabled ? (float) speed.get() : 1;
        ((AccessorMinecraft) Minecraft.getMinecraft()).getTimer().timerSpeed = multiplier;
    }
}
