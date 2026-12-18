package opentera.module.pit;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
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
    private static final int[] DURATION = {60, 100, 200};
    private final Map<UUID, Integer> expires = new HashMap<>();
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
        return Math.max(0, expires.getOrDefault(id, 0) - tick);
    }

    private void unload(WorldUnloadEvent event) {
        expires.clear();
        shots.clear();
        history.clear();
        counts.clear();
        hits.clear();
        tick = level = 0;
        released = -10;
    }

    private void release(ItemUseStopEvent event) {
        if (event.isCancelled() || mc.thePlayer == null) return;
        released = tick;
        level = PitUtils.enchantmentLevel(mc.thePlayer, PitEnchantmentType.B_PIN_DOWN);
    }

    private void arrow(ArrowVelocityEvent event) {
        EntityArrow arrow = event.getArrow();
        if (mc.thePlayer == null || !(arrow.shootingEntity instanceof EntityPlayer)) return;
        EntityPlayer shooter = (EntityPlayer) arrow.shootingEntity;
        int pin = shooter == mc.thePlayer ? (tick - released <= 10 ? level : 0)
                : PitUtils.enchantmentLevel(shooter, PitEnchantmentType.B_PIN_DOWN);
        double speed = new Vec3(arrow.motionX, arrow.motionY, arrow.motionZ).lengthVector();
        shots.removeIf(shot -> shot.getArrow() == arrow);
        if (pin <= 0 || speed < 2.9) shots.add(new PinShot(arrow, 0, Collections.emptyList()));
        else shots.add(new PinShot(arrow, DURATION[Math.min(pin, DURATION.length) - 1], ArrowUtils.trajectory(arrow)));
    }

    private void track(EntityPlayer player) {
        UUID id = player.getUniqueID();
        Deque<AxisAlignedBB> boxes = history.computeIfAbsent(id, key -> new ArrayDeque<>());
        boxes.addLast(player.getEntityBoundingBox().expand(0.6, 0.6, 0.6));
        if (boxes.size() > 10) boxes.removeFirst();
        int arrows = player.getArrowCountInEntity();
        Integer last = counts.put(id, arrows);
        if (last != null && arrows > last) hits.put(id, tick);
    }

    private boolean intersects(List<Vec3> points, int start, int end, UUID id) {
        for (int i = Math.max(0, start); i < Math.min(end, points.size() - 1); i++) {
            Vec3 from = points.get(i), to = points.get(i + 1);
            for (AxisAlignedBB box : history.get(id)) {
                if (box.isVecInside(from) || box.isVecInside(to) || box.calculateIntercept(from, to) != null) return true;
            }
        }
        return false;
    }

    private PinShot match(EntityPlayer victim) {
        UUID id = victim.getUniqueID();
        PinShot nearest = null;
        double distance = Double.MAX_VALUE;
        for (PinShot shot : shots) {
            if (shot.getArrow().shootingEntity == victim || shot.getDeathTick() < 0
                    || Math.abs(shot.getDeathTick() - hits.get(id)) > 10) continue;
            List<Vec3> path = shot.getPath();
            if (path.isEmpty() || !intersects(path, 0, path.size(), id)
                    && !intersects(shot.getTrajectory(), shot.getAge() - 10, shot.getAge() + 2, id)) continue;
            Vec3 end = path.get(path.size() - 1);
            double d = victim.getDistanceSq(end.xCoord, end.yCoord, end.zCoord);
            if (d < distance) {
                nearest = shot;
                distance = d;
            }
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
        expires.entrySet().removeIf(entry -> {
            EntityPlayer player = mc.theWorld.getPlayerEntityByUUID(entry.getKey());
            return tick >= entry.getValue() || player == null || PitUtils.inSpawn(player);
        });
        List<EntityPlayer> players = new ArrayList<>(HypixelUtils.players());
        players.add(mc.thePlayer);
        players.forEach(this::track);
        history.keySet().retainAll(players.stream().map(Entity::getUniqueID).collect(java.util.stream.Collectors.toSet()));
        counts.keySet().retainAll(history.keySet());
        hits.values().removeIf(time -> tick - time > 10);
        for (PinShot shot : shots) {
            if (shot.getDeathTick() >= 0) continue;
            EntityArrow arrow = shot.getArrow();
            shot.getPath().add(arrow.getPositionVector());
            shot.setAge(shot.getAge() + 1);
            if (arrow.isDead || ((AccessorEntityArrow) arrow).isInGround()) shot.setDeathTick(tick);
        }
        for (EntityPlayer victim : players) {
            if (!hits.containsKey(victim.getUniqueID())) continue;
            PinShot shot = match(victim);
            if (shot == null) continue;
            int hitTick = hits.remove(victim.getUniqueID());
            shots.remove(shot);
            Entity source = shot.getArrow().shootingEntity;
            if (shot.getDuration() <= 0 || venom.remainingTicks(source.getUniqueID()) > 0
                    || venom.remainingTicks(victim.getUniqueID()) > 0 && !PitUtils.wearsArmageddon((EntityPlayer) source)) continue;
            expires.put(victim.getUniqueID(), hitTick + shot.getDuration());
            if (source != mc.thePlayer && listedOnly.get() && !listed(source) && !listed(victim)) continue;
            if (pinSound.get()) mc.thePlayer.playSound("note.pling", volume.get() / 100f, (float) pitch.get());
            if (pinMessage.get()) MessageUtils.send(MessageLevel.WARNING, HypixelUtils.tabName(source.getName())
                    + "§f pinned " + HypixelUtils.tabName(victim.getName()) + "§f for " + shot.getDuration() / 20 + "s");
        }
        shots.removeIf(shot -> shot.getAge() > 400 || shot.getDeathTick() >= 0 && tick - shot.getDeathTick() > 10);
    }
}
