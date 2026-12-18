package opentera.module.pit;

import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;
import opentera.config.BooleanOption;
import opentera.config.DoubleOption;
import opentera.config.IntOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.event.ItemUseStopEvent;
import opentera.event.PlayerTickEndEvent;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.player.PacketAction;
import opentera.module.player.PacketOrder;
import opentera.pit.PitMapType;
import opentera.util.ArrowUtils;
import opentera.util.HypixelUtils;
import opentera.util.MessageLevel;
import opentera.util.MessageUtils;
import opentera.util.ModuleUtils;
import opentera.util.PitUtils;
import opentera.util.RotationUtils;

public final class BowStreaker implements Module {
    private final Minecraft mc = Minecraft.getMinecraft();
    private final PacketOrder order;
    private IntOption pullTicks;
    private BooleanOption aimAutomatically;
    private DoubleOption smoothing;
    private BooleanOption targetThreats;
    private BooleanOption targetFancyHatWearers;
    private IntOption neighbours;
    private EntityOtherPlayerMP target;
    private int drawn;
    private double yawOffset;
    private double pitchOffset;

    public BowStreaker(PacketOrder order) {
        this.order = order;
    }

    @Override
    public String getName() {
        return "BowStreaker";
    }

    @Override
    public Category getCategory() {
        return Category.PIT;
    }

    @Override
    public String getDescription() {
        return "Lobs charged bow shots onto whoever stands furthest away on the Pit floor";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleConfigGroup general = config.getOrCreateGroup("General");
        pullTicks = general.addInt("Pull Ticks", 21, 1, 40, " t",
                "How long the bow is held drawn before it is let go");
        aimAutomatically = general.addBoolean("Aim Automatically", true,
                "Whether to turn towards the target rather than only drawing the bow");
        smoothing = general.addDouble("Smoothing", 0.1, 0, 1, 2, "",
                "How much of the turn is spread over later ticks");
        ModuleConfigGroup targets = config.getOrCreateGroup("Targets");
        targetThreats = targets.addBoolean("Target Threats", false,
                "Whether to shoot at players wearing mystic pants or a diamond chestplate");
        targetFancyHatWearers = targets.addBoolean("Target Fancy Hat Wearers", true,
                "Whether to shoot at players wearing a fancy hat");
        neighbours = targets.addInt("Neighbours", 0, 0, 10, "",
                "How many other players have to stand within 5 blocks of a target");
        ModuleUtils.init(config, false, 0, this::enable, this::disable);
    }

    private void enable() {
        ModuleUtils.events().register(this, ItemUseStopEvent.class, this::release);
        ModuleUtils.events().register(this, PlayerTickEndEvent.class, this::update);
    }

    private void disable() {
        ModuleUtils.events().unregister(this);
        drawn = 0;
        target = null;
    }

    private void stop(String reason) {
        MessageUtils.send(MessageLevel.WARNING, "BowStreaker: disabled " + reason);
        ModuleUtils.enabled(this).set(false);
    }

    private boolean eligible(EntityOtherPlayerMP player, PitMapType map) {
        if (!targetThreats.get() && PitUtils.hasMysticPantsOrDiamondChest(player)) return false;
        ItemStack helmet = player.getEquipmentInSlot(4);
        if (!targetFancyHatWearers.get() && helmet != null && helmet.getItem() == Items.leather_helmet) return false;
        double radius = map.getRingRadius() - 1.5;
        return player.posX * player.posX + player.posZ * player.posZ <= radius * radius
                && player.posY <= map.getRingY() + 2.5;
    }

    private void release(ItemUseStopEvent event) {
        if (drawn > 0 && drawn < pullTicks.get()) event.setCancelled(true);
    }

    private void update(PlayerTickEndEvent event) {
        EntityPlayerSP player = mc.thePlayer;
        PitMapType map = PitUtils.currentMap();
        if (mc.currentScreen instanceof GuiContainer) stop("for opening a container");
        else if (map == null) stop("for not being in a map");
        else if (PitUtils.inSpawn(player)) stop("for being in spawn");
        else if (player.getHeldItem() == null || player.getHeldItem().getItem() != Items.bow) stop("for not holding a bow");
        else {
            if (!player.isUsingItem()) {
                drawn = 0;
                target = null;
            }
            List<EntityOtherPlayerMP> players = HypixelUtils.players();
            if (target == null || !players.contains(target) || !eligible(target, map) || !hasNeighbours(target, players)) {
                target = players.stream().filter(p -> eligible(p, map))
                        .filter(p -> hasNeighbours(p, players))
                        .max(Comparator.comparingDouble(player::getDistanceSqToEntity)).orElse(null);
                yawOffset = ThreadLocalRandom.current().nextDouble(-0.5, 0.5);
                pitchOffset = ThreadLocalRandom.current().nextDouble(-0.75, 0.75);
            }
            if (target == null) return;
            if (drawn == 0) {
                if (!order.allows(PacketAction.USE)) return;
                drawn = 1;
                mc.playerController.sendUseItem(player, mc.theWorld, player.getHeldItem());
                return;
            }
            drawn++;
            if (aimAutomatically.get()) aim(player, map);
            if (drawn >= pullTicks.get() && mc.currentScreen != null) mc.playerController.onStoppedUsingItem(player);
        }
    }

    private boolean hasNeighbours(EntityOtherPlayerMP candidate, List<EntityOtherPlayerMP> players) {
        return players.stream().filter(other -> other != candidate && other.getDistanceSqToEntity(candidate) <= 25)
                .count() >= neighbours.get();
    }

    private void aim(EntityPlayerSP player, PitMapType map) {
        double dx = target.posX - player.posX;
        double dz = target.posZ - player.posZ;
        double pitch = ArrowUtils.solvePitch(Math.hypot(dx, dz), player.posY + player.getEyeHeight() - 1 - map.getRingY());
        if (!Double.isFinite(pitch)) return;
        float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90 + yawOffset);
        float factor = (float) smoothing.get();
        player.rotationYaw = (float) RotationUtils.snap(player.rotationYaw,
                player.rotationYaw + RotationUtils.smoothDelta(player.rotationYaw, yaw, factor));
        float delta = RotationUtils.smoothDelta(player.rotationPitch, (float) (pitch + pitchOffset), factor);
        player.rotationPitch = (float) RotationUtils.snap(player.rotationPitch,
                MathHelper.clamp_float(player.rotationPitch + delta, -90, 90));
    }
}
