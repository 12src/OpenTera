package opentera.module.pit;

import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.play.server.S02PacketChat;
import net.minecraft.network.play.server.S0BPacketAnimation;
import net.minecraft.network.play.server.S19PacketEntityStatus;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.Vec3;
import opentera.config.BooleanOption;
import opentera.config.DoubleOption;
import opentera.config.IntOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.event.AttackEntityEvent;
import opentera.event.ClientTickStartEvent;
import opentera.event.PacketReceiveEvent;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ProfileList;
import opentera.pit.PitEnchantmentType;
import opentera.util.HypixelUtils;
import opentera.util.MessageLevel;
import opentera.util.MessageUtils;
import opentera.util.ModuleUtils;
import opentera.util.PitUtils;

public final class VenomTimer implements Module {
    private final ProfileList enemy;
    private final ProfileList watch;
    private final ProfileList truce;
    private BooleanOption trackOthers;
    private BooleanOption message;
    private BooleanOption sound;
    private IntOption volume;
    private DoubleOption pitch;
    private BooleanOption listedOnly;
    private static final int ATTACKER_TICKS = 480;
    private static final int VICTIM_TICKS = 240;
    private static final int HIT_WINDOW = 65;
    private final Map<UUID, Integer> timers = new HashMap<>();
    private final Set<UUID> attackers = new HashSet<>();
    private final Map<UUID, VenomTrack> tracks = new HashMap<>();
    private final Map<UUID, Integer> attacks = new HashMap<>();
    private final Queue<Integer> swings = new ConcurrentLinkedQueue<>();
    private final Queue<VenomHurt> hurts = new ConcurrentLinkedQueue<>();
    private final Queue<String> confirmations = new ConcurrentLinkedQueue<>();
    private int lastSwing = -1;
    private int tick;
    private int poisonTicks;
    private UUID lastVictim;
    private int victimTick;
    private UUID lastAttacker;
    private int attackerTick;

    public VenomTimer(ProfileList enemy, ProfileList watch, ProfileList truce) {
        this.enemy = enemy;
        this.watch = watch;
        this.truce = truce;
    }

    @Override
    public String getName() {
        return "VenomTimer";
    }

    @Override
    public Category getCategory() {
        return Category.CLIENT;
    }

    @Override
    public String getDescription() {
        return "Works out how long each player has left on the Combo: Venom poison they landed";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleConfigGroup general = config.getOrCreateGroup("General");
        trackOthers = general.addBoolean("Track Other Players", true,
                "Whether to work out the venoms other players land on each other, from their swings and hit animations rather than from a poison you can read");
        message = general.addBoolean("Venom Message", true,
                "Whether to announce in chat who landed a venom on whom");
        sound = general.addBoolean("Venom Sound", false,
                "Whether a sound plays when someone lands a venom");
        volume = general.addInt("Volume", 100, 0, 100, "%",
                "How loud that sound is");
        pitch = general.addDouble("Pitch", 1, 0.5, 2, 1, "x",
                "How high that sound is");
        listedOnly = general.addBoolean("Listed Only", true,
                "Whether to announce only venoms landed by or on a player on the enemy, watch or truce list");
        ModuleUtils.events().register(this, AttackEntityEvent.class, event -> {
            if (!event.isCancelled()) attacks.put(event.getTarget().getUniqueID(), tick);
        });
        ModuleUtils.events().register(this, ClientTickStartEvent.class, event -> update());
        ModuleUtils.events().register(this, PacketReceiveEvent.class, this::onAnimation);
        ModuleUtils.events().register(this, PacketReceiveEvent.class, this::onStatus);
        ModuleUtils.events().register(this, PacketReceiveEvent.class, this::onChat);
    }

    public int remainingTicks(UUID id) {
        return timers.getOrDefault(id, 0);
    }

    public boolean isAttacker(UUID id) {
        return attackers.contains(id);
    }

    private VenomTrack track(UUID id) {
        return tracks.computeIfAbsent(id, key -> new VenomTrack());
    }

    private VenomTrack localTrack() {
        EntityPlayer player = Minecraft.getMinecraft().thePlayer;
        return player == null ? null : tracks.get(player.getUniqueID());
    }

    public int hits() {
        VenomTrack local = localTrack();
        return local == null ? 0 : local.recentHits(tick);
    }

    public int comboTicks() {
        VenomTrack local = localTrack();
        return local == null ? 0 : Math.max(0, HIT_WINDOW - (tick - local.getHitTick()));
    }

    private void onAnimation(PacketReceiveEvent event) {
        if (!trackOthers.get() || !(event.getPacket() instanceof S0BPacketAnimation)) return;
        S0BPacketAnimation animation = (S0BPacketAnimation) event.getPacket();
        if (animation.getAnimationType() != 0) return;
        swings.add(animation.getEntityID());
        lastSwing = animation.getEntityID();
    }

    private void onStatus(PacketReceiveEvent event) {
        if (!trackOthers.get() || !(event.getPacket() instanceof S19PacketEntityStatus)) return;
        S19PacketEntityStatus status = (S19PacketEntityStatus) event.getPacket();
        if (status.getOpCode() != 2) return;
        hurts.add(new VenomHurt(status, lastSwing));
        lastSwing = -1;
    }

    private void onChat(PacketReceiveEvent event) {
        if (!(event.getPacket() instanceof S02PacketChat)) return;
        String name = PitUtils.healthBarName((S02PacketChat) event.getPacket());
        if (name != null) confirmations.add(name);
    }

    private static double aimError(VenomTrack victim, VenomTrack attacker) {
        double best = Double.MAX_VALUE;
        for (VenomRay ray : attacker.getRays()) {
            Vec3 eye = ray.getStart();
            Vec3 look = eye.subtractReverse(ray.getEnd()).normalize();
            for (AxisAlignedBB box : victim.getBoxes()) {
                if (!box.isVecInside(eye) && box.calculateIntercept(eye, ray.getEnd()) == null) continue;
                Vec3 center = new Vec3((box.minX + box.maxX) / 2, (box.minY + box.maxY) / 2, (box.minZ + box.maxZ) / 2);
                best = Math.min(best, 1 - look.dotProduct(eye.subtractReverse(center).normalize()));
            }
        }
        return best;
    }

    private EntityPlayer attacker(List<EntityOtherPlayerMP> players, EntityPlayer victim, int swing) {
        if (!trackOthers.get()) return null;
        VenomTrack target = track(victim.getUniqueID());
        EntityPlayer best = null;
        int bestRank = -1;
        double bestAim = Double.MAX_VALUE;
        for (EntityOtherPlayerMP player : players) {
            if (player == victim) continue;
            VenomTrack source = tracks.get(player.getUniqueID());
            if (source == null || player.getDistanceSqToEntity(victim) > 64) continue;
            boolean paired = player.getEntityId() == swing;
            if (!paired && (source.getSwingTick() == tick || tick - source.getSwingTick() > 4)) continue;
            boolean sprintEnded = source.getSprintTick() == tick;
            double error = aimError(target, source);
            if (!sprintEnded && !paired && error == Double.MAX_VALUE) continue;
            int rank = (sprintEnded ? 2 : 0) + (paired ? 1 : 0);
            if (rank < bestRank || (rank == bestRank && error >= bestAim)) continue;
            best = player;
            bestRank = rank;
            bestAim = error;
        }
        return best;
    }

    public boolean isImmune(EntityPlayer player) {
        if (PitUtils.hasEnchantment(player, PitEnchantmentType.P_SOMBER)) return true;
        return player == Minecraft.getMinecraft().thePlayer ? player.getActivePotionEffect(Potion.poison) != null
                : remainingTicks(player.getUniqueID()) > 0;
    }

    private void hit(EntityPlayer source, EntityPlayer victim) {
        if (source == null || !PitUtils.hasEnchantment(source, PitEnchantmentType.P_COMBO_VENOM)
                || isImmune(source) || (isImmune(victim) && !PitUtils.wearsArmageddon(source))) return;
        UUID id = source.getUniqueID();
        VenomTrack combo = track(id);
        combo.setHits(combo.recentHits(tick) + 1);
        combo.setHitTick(tick);
        if (combo.getHits() < 3) return;
        combo.setHits(0);
        EntityPlayer local = Minecraft.getMinecraft().thePlayer;
        if (source == local || victim == local) return;
        timers.put(id, ATTACKER_TICKS);
        timers.put(victim.getUniqueID(), VICTIM_TICKS);
        attackers.add(id);
        attackers.remove(victim.getUniqueID());
        if (listedOnly.get() && !listed(id) && !listed(victim.getUniqueID())) return;
        if (sound.get()) local.playSound("note.pling", volume.get() / 100f, (float) pitch.get());
        if (message.get()) {
            MessageUtils.send(MessageLevel.WARNING, HypixelUtils.tabName(source.getName()) + EnumChatFormatting.WHITE
                    + " venomed " + HypixelUtils.tabName(victim.getName()));
        }
    }

    private boolean listed(UUID id) {
        return enemy.contains(id) || watch.contains(id) || truce.contains(id);
    }

    private void sample(EntityPlayer player) {
        VenomTrack history = track(player.getUniqueID());
        Vec3 eye = player.getPositionVector().addVector(0, player.getEyeHeight(), 0);
        Vec3 look = player.getLookVec();
        if (history.isSprinting() && !player.isSprinting()) history.setSprintTick(tick);
        history.setSprinting(player.isSprinting());
        history.getBoxes().addLast(player.getEntityBoundingBox().expand(0.3, 0.3, 0.3));
        history.getRays().addLast(new VenomRay(eye, eye.addVector(3 * look.xCoord, 3 * look.yCoord, 3 * look.zCoord)));
        while (history.getBoxes().size() > 5) {
            history.getBoxes().pollFirst();
            history.getRays().pollFirst();
        }
    }

    private void drain(Minecraft mc) {
        List<EntityOtherPlayerMP> players = HypixelUtils.players();
        Set<UUID> present = new HashSet<>();
        for (EntityPlayer player : players) present.add(player.getUniqueID());
        present.add(mc.thePlayer.getUniqueID());
        tracks.keySet().retainAll(present);
        attacks.values().removeIf(time -> tick - time > 10);
        Integer swing;
        while ((swing = swings.poll()) != null) {
            Entity entity = mc.theWorld.getEntityByID(swing);
            if (entity != null && present.contains(entity.getUniqueID())) track(entity.getUniqueID()).setSwingTick(tick);
        }
        Set<UUID> confirmed = new HashSet<>();
        String name;
        while ((name = confirmations.poll()) != null) {
            for (EntityPlayer player : players) {
                if (!player.getName().equals(name)) continue;
                UUID id = player.getUniqueID();
                confirmed.add(id);
                if (attacks.containsKey(id)) {
                    lastVictim = id;
                    victimTick = tick;
                    hit(mc.thePlayer, player);
                }
                break;
            }
        }
        for (EntityPlayer player : players) sample(player);
        sample(mc.thePlayer);
        VenomHurt hurt;
        while ((hurt = hurts.poll()) != null) {
            Entity entity = hurt.getPacket().getEntity(mc.theWorld);
            if (!(entity instanceof EntityPlayer) || !present.contains(entity.getUniqueID())
                    || confirmed.contains(entity.getUniqueID())) continue;
            EntityPlayer victim = (EntityPlayer) entity;
            EntityPlayer source = attacker(players, victim, hurt.getSwing());
            if (victim == mc.thePlayer && source != null) {
                lastAttacker = source.getUniqueID();
                attackerTick = tick;
            }
            hit(source, victim);
        }
    }

    private void update() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || mc.theWorld == null) {
            timers.clear();
            attackers.clear();
            tracks.clear();
            attacks.clear();
            swings.clear();
            hurts.clear();
            confirmations.clear();
            return;
        }
        tick++;
        Iterator<Map.Entry<UUID, Integer>> entries = timers.entrySet().iterator();
        while (entries.hasNext()) {
            Map.Entry<UUID, Integer> entry = entries.next();
            EntityPlayer player = mc.theWorld.getPlayerEntityByUUID(entry.getKey());
            if (entry.getValue() <= 0 || player == null || PitUtils.inSpawn(player)) entries.remove();
            else entry.setValue(entry.getValue() - 1);
        }
        attackers.retainAll(timers.keySet());
        drain(mc);
        PotionEffect poison = mc.thePlayer.getActivePotionEffect(Potion.poison);
        int duration = poison == null ? 0 : poison.getDuration();
        if (duration > poisonTicks) attributePoison(mc, duration);
        poisonTicks = duration;
    }

    private void attributePoison(Minecraft mc, int duration) {
        if (duration > VICTIM_TICKS) {
            if (lastVictim != null && tick - victimTick <= 4) {
                timers.put(lastVictim, VICTIM_TICKS);
                attackers.remove(lastVictim);
            }
            track(mc.thePlayer.getUniqueID()).setHits(0);
        } else {
            EntityPlayer source = lastAttacker != null && tick - attackerTick <= 4
                    ? mc.theWorld.getPlayerEntityByUUID(lastAttacker) : null;
            if (source == null || !PitUtils.hasEnchantment(source, PitEnchantmentType.P_COMBO_VENOM)) {
                source = HypixelUtils.players().stream()
                        .filter(player -> PitUtils.hasEnchantment(player, PitEnchantmentType.P_COMBO_VENOM))
                        .min(Comparator.comparingDouble(mc.thePlayer::getDistanceSqToEntity)).orElse(null);
            }
            if (source == null) return;
            UUID id = source.getUniqueID();
            timers.put(id, ATTACKER_TICKS);
            attackers.add(id);
            track(id).setHits(0);
        }
    }
}
