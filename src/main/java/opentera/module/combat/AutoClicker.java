package opentera.module.combat;

import net.minecraft.client.Minecraft;
import net.minecraft.util.MovingObjectPosition;
import opentera.config.BooleanOption;
import opentera.config.DoubleOption;
import opentera.config.IntOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.event.EventBus;
import opentera.event.input.InputUpdateStartEvent;
import opentera.game.pit.PitUtils;
import opentera.mixin.AccessorKeyBinding;
import opentera.mixin.AccessorMinecraft;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ModuleToggle;

public final class AutoClicker implements Module {
    private final Minecraft mc = Minecraft.getMinecraft();
    private final AttributeSwap attributes;
    private final KillAura aura;
    private IntOption cps;
    private DoubleOption variance;
    private BooleanOption requiresHold;
    private BooleanOption weaponOnly;
    private int tick;

    public AutoClicker(AttributeSwap attributes, KillAura aura) {
        this.attributes = attributes;
        this.aura = aura;
    }

    @Override
    public String getName() {
        return "AutoClicker";
    }

    @Override
    public Category getCategory() {
        return Category.COMBAT;
    }

    @Override
    public String getDescription() {
        return "Clicks the attack key at a randomised rate";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleConfigGroup general = config.getOrCreateGroup("General");
        cps = general.addInt("CPS", 13, 1, 20, "",
                "How many clicks are sent each second");
        variance = general.addDouble("Variance", 0.3, 0, 1, 1, "",
                "How much the clicks per second drifts from one second to the next");
        requiresHold = general.addBoolean("Requires Hold", true,
                "Whether the attack key has to be held down");
        weaponOnly = general.addBoolean("Weapon Only", false,
                "Whether to click only while holding a melee weapon");
        ModuleToggle.register(config, false, 0, this::enable, this::disable);
    }

    private void enable() {
        EventBus.CLIENT.register(this, InputUpdateStartEvent.class, this::input);
    }

    private void disable() {
        EventBus.CLIENT.unregister(this);
    }

    @Override
    public String getSuffix() {
        return cps.get() + " cps";
    }

    private void input(InputUpdateStartEvent event) {
        tick++;
        if (mc.currentScreen != null || aura.isAttacking()) return;
        if (requiresHold.get() && !mc.gameSettings.keyBindAttack.isKeyDown()) return;
        if (mc.objectMouseOver != null && mc.objectMouseOver.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK) return;
        if (weaponOnly.get() && !PitUtils.isWeapon(mc.thePlayer.getHeldItem()) || mc.thePlayer.isUsingItem()) return;
        if (!attributes.shouldClick(cps.get(), variance.get(), tick, 0)) return;
        AccessorKeyBinding attack = (AccessorKeyBinding) mc.gameSettings.keyBindAttack;
        attack.setPressTime(attack.getPressTime() + 1);
        ((AccessorMinecraft) mc).setLeftClickCounter(0);
    }
}
