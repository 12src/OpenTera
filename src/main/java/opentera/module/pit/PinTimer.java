package opentera.module.pit;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.Vec3;
import opentera.config.BooleanOption;
import opentera.config.DoubleOption;
import opentera.config.IntOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.event.ArrowVelocityEvent;
import opentera.event.ClientTickStartEvent;
import opentera.event.ItemUseStopEvent;
import opentera.event.WorldUnloadEvent;
import opentera.mixin.AccessorEntityArrow;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ProfileList;
import opentera.pit.PitEnchantmentType;
import opentera.util.ArrowUtils;
import opentera.util.HypixelUtils;
import opentera.util.MessageLevel;
import opentera.util.MessageUtils;
import opentera.util.ModuleUtils;
import opentera.util.PitUtils;

public final class PinTimer implements Module {
    public static final int[] DURATION = {60, 100, 200};

    private final Minecraft mc = Minecraft.getMinecraft();
    private final VenomTimer venom;
    private final ProfileList enemy;
    private final ProfileList watch;
    private final ProfileList truce;
    private BooleanOption pinMessage;
    private BooleanOption pinSound;
    private IntOption volume;
    private DoubleOption pitch;
    private BooleanOption listedOnly;
    private final Map<UUID, Integer> timers = new HashMap<>();
    private final Map<UUID, Deque<AxisAlignedBB>> history = new HashMap<>();
    private final Map<UUID, Integer> counts = new HashMap<>();
    private final Map<UUID, Integer> hits = new HashMap<>();
    private final List<PinShot> shots = new ArrayList<>();
    private int tick;
    private int released = -10;
    private int level;

    public PinTimer(VenomTimer venom, ProfileList enemy, ProfileList watch, ProfileList truce) {
        this.venom = venom;
        this.enemy = enemy;
        this.watch = watch;
        this.truce = truce;
    }

    @Override
    public String getName() {
        return "PinTimer";
    }

    @Override
    public Category getCategory() {
        return Category.CLIENT;
    }

    @Override
    public String getDescription() {
        return "Works out how long each player stays pinned by the Pin down arrow that hit them";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleConfigGroup general = config.getOrCreateGroup("General");
        pinMessage = general.addBoolean("Pin Message", true,
                "Whether to announce in chat who pinned whom");
        pinSound = general.addBoolean("Pin Sound", false,
                "Whether a sound plays when someone is pinned");
        volume = general.addInt("Volume", 100, 0, 100, "%",
                "How loud that sound is");
        pitch = general.addDouble("Pitch", 1.4, 0.5, 2.0, 1, "x",
                "How high that sound is");
        listedOnly = general.addBoolean("Listed Only", true,
                "Whether to announce only pins shot by or landed on a player on the enemy, watch or truce list");
        ModuleUtils.events().register(this, ArrowVelocityEvent.class, this::arrow);
        ModuleUtils.events().register(this, ClientTickStartEvent.class, this::update);
        ModuleUtils.events().register(this, ItemUseStopEvent.class, -1, this::release);
        ModuleUtils.events().register(this, WorldUnloadEvent.class, this::unload);
    }

    public int remainingTicks(UUID id) {
        return timers.getOrDefault(id, 0);
    }

    private void unload(WorldUnloadEvent event) {
        timers.clear();
        history.clear();
        counts.clear();
        hits.clear();
        shots.clear();
        tick = 0;
        released = -10;
    }

    private void release(ItemUseStopEvent event) {
        if (event.isCancelled() || mc.thePlayer == null) return;
        int pin = PitUtils.enchantmentLevel(mc.thePlayer, PitEnchantmentType.B_PIN_DOWN);
        if (pin == 0) return;
        released = tick;
        level = pin;
    }

    private void arrow(ArrowVelocityEvent event) {
        if (mc.thePlayer == null) return;
        EntityArrow arrow = event.getArrow();
        if (!(arrow.shootingEntity instanceof EntityPlayer)) return;
        EntityPlayer shooter = (EntityPlayer) arrow.shootingEntity;
        int pin = shooter == mc.thePlayer ? (tick - released <= 10 ? level : 0)
                : PitUtils.enchantmentLevel(shooter, PitEnchantmentType.B_PIN_DOWN);
        double speed = Math.sqrt(arrow.motionX * arrow.motionX + arrow.motionY * arrow.motionY
                + arrow.motionZ * arrow.motionZ);
        if (speed < 2.9) pin = 0;
        shots.removeIf(shot -> shot.getArrow() == arrow);
        if (pin == 0) shots.add(new PinShot(arrow, 0, Collections.emptyList()));
        else shots.add(new PinShot(arrow, DURATION[Math.min(pin, DURATION.length) - 1], ArrowUtils.trajectory(arrow)));
    }

    private void track(EntityPlayer player) {
        UUID id = player.getUniqueID();
        Deque<AxisAlignedBB> boxes = history.computeIfAbsent(id, key -> new ArrayDeque<>());
        boxes.addLast(player.getEntityBoundingBox().expand(0.6, 0.6, 0.6));
        while (boxes.size() > 10) boxes.pollFirst();
        Integer last = counts.put(id, player.getArrowCountInEntity());
        if (last != null && player.getArrowCountInEntity() > last) hits.put(id, tick);
    }

    private static boolean intersects(List<Vec3> points, int start, int end, Iterable<AxisAlignedBB> boxes) {
        for (int i = Math.max(0, start); i < Math.min(end, points.size() - 1); i++) {
            for (AxisAlignedBB box : boxes) {
                Vec3 from = points.get(i), to = points.get(i + 1);
                if (box.isVecInside(from) || box.isVecInside(to) || box.calculateIntercept(from, to) != null) return true;
            }
        }
        return false;
    }

    private PinShot match(EntityPlayer victim, int hitTick) {
        Deque<AxisAlignedBB> boxes = history.get(victim.getUniqueID());
        PinShot nearest = null;
        double distance = Double.MAX_VALUE;
        for (PinShot shot : shots) {
            if (shot.getDeathTick() < 0 || Math.abs(hitTick - shot.getDeathTick()) > 10
                    || shot.getArrow().shootingEntity == victim) continue;
            List<Vec3> path = shot.getPath();
            if (!intersects(path, 0, path.size(), boxes)
                    && !intersects(shot.getTrajectory(), shot.getAge() - 10, shot.getAge() + 2, boxes)) continue;
            Vec3 end = path.get(path.size() - 1);
            double d = victim.getDistanceSq(end.xCoord, end.yCoord, end.zCoord);
            if (d >= distance) continue;
            nearest = shot;
            distance = d;
        }
        return nearest;
    }

    private boolean listed(Entity player) {
        UUID id = player.getUniqueID();
        return enemy.contains(id) || watch.contains(id) || truce.contains(id);
    }

    private void update(ClientTickStartEvent event) {
        if (mc.thePlayer == null || mc.theWorld == null) return;
        tick++;
        Iterator<Map.Entry<UUID, Integer>> active = timers.entrySet().iterator();
        while (active.hasNext()) {
            Map.Entry<UUID, Integer> entry = active.next();
            EntityPlayer player = mc.theWorld.getPlayerEntityByUUID(entry.getKey());
            if (entry.getValue() <= 0 || player == null || PitUtils.inSpawn(player)) active.remove();
            else entry.setValue(entry.getValue() - 1);
        }
        List<EntityPlayer> players = new ArrayList<>(HypixelUtils.players());
        players.add(mc.thePlayer);
        players.forEach(this::track);
        Set<UUID> present = players.stream().map(Entity::getUniqueID).collect(Collectors.toSet());
        history.keySet().retainAll(present);
        counts.keySet().retainAll(present);
        hits.values().removeIf(time -> tick - time > 10);
        for (PinShot shot : shots) {
            EntityArrow arrow = shot.getArrow();
            if (shot.getDeathTick() >= 0) continue;
            shot.getPath().add(new Vec3(arrow.posX, arrow.posY, arrow.posZ));
            shot.setAge(shot.getAge() + 1);
            if (arrow.isDead || ((AccessorEntityArrow) arrow).isInGround()) shot.setDeathTick(tick);
        }
        for (EntityPlayer victim : players) {
            Integer hitTick = hits.get(victim.getUniqueID());
            if (hitTick == null) continue;
            PinShot shot = match(victim, hitTick);
            if (shot == null) continue;
            hits.remove(victim.getUniqueID());
            shots.remove(shot);
            if (shot.getDuration() <= 0) continue;
            EntityPlayer shooter = (EntityPlayer) shot.getArrow().shootingEntity;
            if (venom.isImmune(shooter) || (venom.isImmune(victim) && !PitUtils.wearsArmageddon(shooter))) continue;
            timers.put(victim.getUniqueID(), shot.getDuration() - (tick - hitTick));
            announce(shot.getArrow().shootingEntity, victim, shot.getDuration());
        }
        shots.removeIf(shot -> shot.getDeathTick() >= 0 ? tick - shot.getDeathTick() > 10 : shot.getAge() > 400);
    }

    private void announce(Entity source, EntityPlayer victim, int duration) {
        if (victim == mc.thePlayer || listedOnly.get() && !listed(source) && !listed(victim)) return;
        if (pinSound.get()) mc.thePlayer.playSound("note.pling", volume.get() / 100f, (float) pitch.get());
        if (pinMessage.get()) MessageUtils.send(MessageLevel.WARNING, HypixelUtils.tabName(source.getName())
                + "§f pinned " + HypixelUtils.tabName(victim.getName()) + "§f for " + duration / 20 + "s");
    }
}
