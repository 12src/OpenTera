package opentera.module.combat;

import net.minecraft.client.Minecraft;
import net.minecraft.network.play.server.S12PacketEntityVelocity;
import net.minecraft.potion.Potion;
import opentera.config.BooleanOption;
import opentera.config.ModuleConfig;
import opentera.event.MovementInputUpdateEvent;
import opentera.event.PacketReceiveEvent;
import opentera.module.Category;
import opentera.module.Module;
import opentera.util.ModuleUtils;

public class JumpReset implements Module {
    private BooleanOption disableWithJumpBoost;
    private volatile boolean receivedVelocity;

    @Override
    public String getName() {
        return "JumpReset";
    }

    @Override
    public Category getCategory() {
        return Category.COMBAT;
    }

    @Override
    public String getDescription() {
        return "Jumps right after a hit lands on you to cut the knockback short";
    }

    @Override
    public void init(ModuleConfig config) {
        disableWithJumpBoost = config.getOrCreateGroup("General").addBoolean("Disable With Jump Boost", true,
                "Whether to stop while you have Jump Boost, whose extra height the reset would waste");
        ModuleUtils.init(config, false, 0, this::onEnable, this::onDisable);
    }

    public void onEnable() {
        ModuleUtils.events().register(this, PacketReceiveEvent.class, this::onPacket);
        ModuleUtils.events().register(this, MovementInputUpdateEvent.class, this::onInput);
    }

    public void onDisable() {
        ModuleUtils.events().unregister(this);
        receivedVelocity = false;
    }

    public void onPacket(PacketReceiveEvent event) {
        if (!(event.getPacket() instanceof S12PacketEntityVelocity)) return;
        S12PacketEntityVelocity packet = (S12PacketEntityVelocity) event.getPacket();
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer != null && packet.getEntityID() == mc.thePlayer.getEntityId()) receivedVelocity = true;
    }

    public void onInput(MovementInputUpdateEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.currentScreen != null) return;
        if (mc.thePlayer.hurtTime == 0) {
            receivedVelocity = false;
            return;
        }
        if (!receivedVelocity || !mc.thePlayer.onGround) return;
        if (disableWithJumpBoost.get() && mc.thePlayer.getActivePotionEffect(Potion.jump) != null) return;
        event.getMovementInput().jump = true;
    }
}
