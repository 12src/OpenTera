package opentera.module.pit.bow;

import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;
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
import opentera.event.EventBus;
import opentera.event.player.ItemUseStopEvent;
import opentera.event.player.PlayerTickEndEvent;
import opentera.game.ArrowUtils;
import opentera.game.HypixelUtils;
import opentera.game.RotationUtils;
import opentera.game.chat.MessageLevel;
import opentera.game.chat.MessageUtils;
import opentera.game.pit.PitItemType;
import opentera.game.pit.PitMapType;
import opentera.game.pit.PitUtils;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ModuleToggle;
import opentera.module.player.PacketAction;
import opentera.module.player.PacketOrder;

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
        ModuleToggle.register(config, false, 0, this::enable, this::disable);
    }

    private void enable() {
        EventBus.CLIENT.register(this, ItemUseStopEvent.class, this::release);
        EventBus.CLIENT.register(this, PlayerTickEndEvent.class, this::update);
    }

    private void disable() {
        EventBus.CLIENT.unregister(this);
        target = null;
        drawn = 0;
    }

    private void stop(String reason) {
        MessageUtils.send(MessageLevel.WARNING, "BowStreaker: disabled " + reason);
        ModuleToggle.enabled(this).set(false);
    }

    private boolean eligible(EntityOtherPlayerMP player, PitMapType map) {
        if (!targetThreats.get() && PitUtils.hasMysticPantsOrDiamondChest(player)) return false;
        ItemStack helmet = player.getEquipmentInSlot(PitItemType.HELMET.getArmorSlot());
        if (!targetFancyHatWearers.get() && helmet != null && helmet.getItem() == Items.leather_helmet) return false;
        double radius = map.getRingRadius() - 1.5;
        if (player.posX * player.posX + player.posZ * player.posZ > radius * radius) return false;
        return player.posY <= map.getRingY() + 2.5;
    }

    private boolean drawing() {
        return drawn > 0 && drawn < pullTicks.get();
    }

    private void release(ItemUseStopEvent event) {
        if (!event.isCancelled() && drawing()) event.setCancelled(true);
    }

    private void update(PlayerTickEndEvent event) {
        if (mc.currentScreen instanceof GuiContainer) {
            stop("for opening a container");
            return;
        }
        PitMapType map = PitUtils.currentMap();
        if (map == null) {
            stop("for not being in a map");
            return;
        }
        EntityPlayerSP player = mc.thePlayer;
        if (PitUtils.inSpawn(player)) {
            stop("for being in spawn");
            return;
        }
        ItemStack held = player.getHeldItem();
        if (held == null || held.getItem() != Items.bow) {
            stop("for not holding a bow");
            return;
        }
        if (!player.isUsingItem()) {
            drawn = 0;
            target = null;
        }
        List<EntityOtherPlayerMP> players = HypixelUtils.players();
        List<EntityOtherPlayerMP> targets = players.stream()
                .filter(p -> eligible(p, map))
                .filter(p -> hasNeighbours(p, players))
                .sorted(Comparator.comparingDouble(player::getDistanceSqToEntity).reversed())
                .collect(Collectors.toList());
        if (targets.isEmpty()) return;
        if (target == null || !targets.contains(target)) {
            target = targets.get(0);
            yawOffset = ThreadLocalRandom.current().nextDouble(-0.5, 0.5);
            pitchOffset = ThreadLocalRandom.current().nextDouble(-0.75, 0.75);
        }
        if (drawn == 0) {
            if (!order.allows(PacketAction.USE)) return;
            drawn = 1;
            mc.playerController.sendUseItem(player, mc.theWorld, held);
            return;
        }
        drawn++;
        if (aimAutomatically.get()) aim(player, map);
        if (!drawing() && mc.currentScreen != null) mc.playerController.onStoppedUsingItem(player);
    }

    private boolean hasNeighbours(EntityOtherPlayerMP candidate, List<EntityOtherPlayerMP> players) {
        return players.stream().filter(other -> other != candidate && other.getDistanceSqToEntity(candidate) <= 25)
                .count() >= neighbours.get();
    }

    private void aim(EntityPlayerSP player, PitMapType map) {
        double dx = target.posX - player.posX;
        double dz = target.posZ - player.posZ;
        double distance = Math.sqrt(dx * dx + dz * dz);
        double pitch = ArrowUtils.solvePitch(distance, player.posY + player.getEyeHeight() - 1 - map.getRingY()) + pitchOffset;
        if (Double.isNaN(pitch)) return;
        double yaw = Math.toDegrees(Math.atan2(dz, dx)) - 90 + yawOffset;
        float factor = (float) smoothing.get();
        float nextYaw = player.rotationYaw + RotationUtils.smoothDelta(player.rotationYaw, (float) yaw, factor);
        float nextPitch = MathHelper.clamp_float(player.rotationPitch
                + RotationUtils.smoothDelta(player.rotationPitch, (float) pitch, factor), -90, 90);
        player.rotationYaw = (float) RotationUtils.snap(player.rotationYaw, nextYaw);
        player.rotationPitch = (float) RotationUtils.snap(player.rotationPitch, nextPitch);
    }
}
