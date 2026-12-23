package opentera.module.visuals;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.item.ItemStack;
import net.minecraft.network.play.client.C08PacketPlayerBlockPlacement;
import net.minecraft.network.play.server.S08PacketPlayerPosLook;
import net.minecraft.util.EnumChatFormatting;
import opentera.event.EventBus;
import opentera.event.client.ClientTickStartEvent;
import opentera.event.gui.ChatLineEvent;
import opentera.event.network.PacketReceiveEvent;
import opentera.event.network.PacketSendEvent;
import opentera.event.player.ItemUseStopEvent;
import opentera.event.world.ArrowVelocityEvent;
import opentera.game.pit.PitEnchantmentType;
import opentera.game.pit.PitMapType;
import opentera.game.pit.PitMysticItem;
import opentera.game.pit.PitUtils;
import opentera.mixin.AccessorEntityArrow;

final class CombatCooldowns {
    private static final Pattern COOLDOWN = Pattern.compile("Telebow: (\\d+)s cooldown!");
    private static final int[] TELEBOW = {1800, 900, 400};

    private final Minecraft mc = Minecraft.getMinecraft();
    private final List<CombatShot> shots = new ArrayList<>();
    private volatile PitMapType currentMap;
    private volatile int tick;
    private volatile int usedAura = -300;
    private volatile int released = -5;
    private volatile int sneakingShot = -100;
    private volatile int duration = TELEBOW[0];
    private volatile int cooldown;

    void enable() {
        EventBus.CLIENT.register(this, ArrowVelocityEvent.class, this::arrow);
        EventBus.CLIENT.register(this, ChatLineEvent.class, this::chat);
        EventBus.CLIENT.register(this, ClientTickStartEvent.class, this::update);
        EventBus.CLIENT.register(this, ItemUseStopEvent.class, -1, this::release);
        EventBus.CLIENT.register(this, PacketReceiveEvent.class, this::receive);
        EventBus.CLIENT.register(this, PacketSendEvent.class, this::send);
    }

    void disable() {
        EventBus.CLIENT.unregister(this);
        shots.clear();
    }

    int immunityTicks() {
        return 300 - tick + usedAura;
    }

    int telebowTicks() {
        return cooldown;
    }

    int telebowDuration() {
        return duration;
    }

    private void send(PacketSendEvent event) {
        if (event.isCancelled() || !(event.getPacket() instanceof C08PacketPlayerBlockPlacement) || mc.thePlayer == null) return;
        ItemStack held = mc.thePlayer.getHeldItem();
        if (held != null && "§aAura of Protection".equals(held.getDisplayName())) usedAura = tick;
    }

    private void chat(ChatLineEvent event) {
        Matcher match = COOLDOWN.matcher(EnumChatFormatting.getTextWithoutFormattingCodes(event.getText()));
        if (match.find()) cooldown = Integer.parseInt(match.group(1)) * 20 + 19;
    }

    private void release(ItemUseStopEvent event) {
        if (event.isCancelled() || mc.thePlayer == null) return;
        PitMysticItem item = PitMysticItem.fromItemStack(mc.thePlayer.getHeldItem());
        if (item == null || !item.hasEnchantment(PitEnchantmentType.B_TELEBOW)) return;
        released = tick;
        if (mc.thePlayer.isSneaking()) {
            int level = item.getEnchantmentLevel(PitEnchantmentType.B_TELEBOW);
            duration = TELEBOW[Math.min(level, TELEBOW.length) - 1];
            sneakingShot = tick;
        }
    }

    private void receive(PacketReceiveEvent event) {
        if (!(event.getPacket() instanceof S08PacketPlayerPosLook) || mc.thePlayer == null) return;
        PitMapType map = currentMap;
        if (map == null) return;
        S08PacketPlayerPosLook packet = (S08PacketPlayerPosLook) event.getPacket();
        if (packet.getY() >= map.getSpawnY() - 1
                || mc.thePlayer.getDistanceSq(packet.getX(), packet.getY(), packet.getZ()) < 4
                || tick - sneakingShot > 100) return;
        cooldown = duration + 10 - (tick - sneakingShot);
    }

    private void arrow(ArrowVelocityEvent event) {
        if (mc.thePlayer == null || tick - released > 5 || event.getArrow().shootingEntity != mc.thePlayer) return;
        shots.removeIf(shot -> shot.getArrow() == event.getArrow());
        shots.add(new CombatShot(event.getArrow(), tick));
    }

    private void update(ClientTickStartEvent event) {
        tick++;
        cooldown = Math.max(0, cooldown - 1);
        if (mc.theWorld == null) {
            currentMap = null;
            shots.clear();
            return;
        }
        currentMap = PitUtils.currentMap();
        for (Iterator<CombatShot> it = shots.iterator(); it.hasNext(); ) {
            CombatShot shot = it.next();
            EntityArrow arrow = shot.getArrow();
            if (arrow.isDead) {
                if (tick - shot.getTick() < 1200 && !shot.isGrounded() && shot.isNearEntity()) {
                    cooldown = Math.max(0, cooldown - 60);
                }
                it.remove();
                continue;
            }
            if (((AccessorEntityArrow) arrow).isInGround()) shot.setGrounded(true);
            if (nearEntity(arrow)) shot.setNearEntity(true);
        }
    }

    private boolean nearEntity(EntityArrow arrow) {
        for (Entity entity : mc.theWorld.loadedEntityList) {
            if (entity == arrow || !entity.canBeCollidedWith()) continue;
            double dx = entity.posX - arrow.posX;
            double dy = (entity.posY - arrow.posY) / 2;
            double dz = entity.posZ - arrow.posZ;
            if (dx * dx + dy * dy + dz * dz < 4) return true;
        }
        return false;
    }
}
