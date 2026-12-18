package opentera.module.combat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.util.MovingObjectPosition;
import opentera.config.BooleanOption;
import opentera.config.DoubleOption;
import opentera.config.IntOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.event.InputUpdateStartEvent;
import opentera.mixin.AccessorKeyBinding;
import opentera.mixin.AccessorMinecraft;
import opentera.module.Category;
import opentera.module.Module;
import opentera.util.ModuleUtils;
import opentera.util.PitUtils;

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
        ModuleUtils.init(config, false, 0, this::enable, this::disable);
    }

    private void enable() {
        ModuleUtils.events().register(this, InputUpdateStartEvent.class, this::input);
    }

    private void disable() {
        ModuleUtils.events().unregister(this);
    }

    @Override
    public String getSuffix() {
        return cps.get() + " cps";
    }

    private void input(InputUpdateStartEvent event) {
        tick++;
        KeyBinding attack = mc.gameSettings.keyBindAttack;
        if (mc.currentScreen != null || mc.thePlayer == null || aura.isAttacking()) return;
        if (requiresHold.get() && !attack.isKeyDown()) return;
        if (mc.objectMouseOver != null && mc.objectMouseOver.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK) return;
        if (weaponOnly.get() && !PitUtils.isWeapon(mc.thePlayer.getHeldItem()) || mc.thePlayer.isUsingItem()) return;
        boolean click = attributes.shouldClick(cps.get(), variance.get(), tick, 0);
        ((AccessorKeyBinding) attack).setPressTime(click ? 1 : 0);
        ((AccessorMinecraft) mc).setLeftClickCounter(0);
    }
}
