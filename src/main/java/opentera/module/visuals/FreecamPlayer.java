package opentera.module.visuals;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import opentera.config.DoubleOption;

public class FreecamPlayer extends AbstractClientPlayer {
    private final Minecraft mc = Minecraft.getMinecraft();
    private final DoubleOption speed;
    private int lastChunkX;
    private int lastChunkZ;

    public FreecamPlayer(World world, DoubleOption speed) {
        super(world, new GameProfile(UUID.randomUUID(), ""));
        this.speed = speed;
        copyLocationAndAnglesFrom(mc.thePlayer);
        lastChunkX = MathHelper.floor_double(posX) >> 4;
        lastChunkZ = MathHelper.floor_double(posZ) >> 4;
        setInvisible(true);
        capabilities.allowFlying = true;
        capabilities.isFlying = true;
    }

    private static int axis(KeyBinding positive, KeyBinding negative) {
        return (positive.isKeyDown() ? 1 : 0) - (negative.isKeyDown() ? 1 : 0);
    }

    @Override
    public void onLivingUpdate() {
        EntityPlayerSP player = mc.thePlayer;
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(player.getMaxHealth());
        setHealth(player.getHealth());
        setAbsorptionAmount(player.getAbsorptionAmount());
        inventory.copyInventory(player.inventory);
        motionX = motionY = motionZ = 0;
        if (mc.currentScreen == null) {
            GameSettings keys = mc.gameSettings;
            double step = speed.get() * (keys.keyBindSprint.isKeyDown() ? 1.5 : 1);
            double forward = axis(keys.keyBindForward, keys.keyBindBack) * step;
            double sideways = axis(keys.keyBindLeft, keys.keyBindRight) * step;
            double yaw = Math.toRadians(rotationYaw);
            motionX = sideways * Math.cos(yaw) - forward * Math.sin(yaw);
            motionY = axis(keys.keyBindJump, keys.keyBindSneak) * step;
            motionZ = forward * Math.cos(yaw) + sideways * Math.sin(yaw);
        }
        moveEntity(motionX, motionY, motionZ);
        redrawNewChunks();
    }

    private void redrawNewChunks() {
        int chunkX = MathHelper.floor_double(posX) >> 4;
        int chunkZ = MathHelper.floor_double(posZ) >> 4;
        if (chunkX == lastChunkX && chunkZ == lastChunkZ) return;
        int distance = mc.gameSettings.renderDistanceChunks;
        for (int x = chunkX - distance; x <= chunkX + distance; x++) {
            for (int z = chunkZ - distance; z <= chunkZ + distance; z++) {
                if (Math.abs(x - lastChunkX) <= distance && Math.abs(z - lastChunkZ) <= distance) continue;
                worldObj.markBlockRangeForRenderUpdate(x << 4, 0, z << 4, (x << 4) + 15, 256, (z << 4) + 15);
            }
        }
        lastChunkX = chunkX;
        lastChunkZ = chunkZ;
    }

    @Override
    public void onDeathUpdate() {}

    @Override
    public boolean isSpectator() {
        return true;
    }

    @Override
    public boolean isInvisibleToPlayer(EntityPlayer player) {
        return true;
    }
}
