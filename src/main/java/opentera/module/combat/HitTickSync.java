package opentera.module.combat;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.network.play.client.C03PacketPlayer;
import net.minecraft.network.play.server.S02PacketChat;
import net.minecraft.network.play.server.S19PacketEntityStatus;
import net.minecraft.util.Timer;
import opentera.config.Anchor;
import opentera.config.BooleanOption;
import opentera.config.IntOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.event.EventBus;
import opentera.event.network.PacketReceiveEvent;
import opentera.event.network.PacketSendEvent;
import opentera.event.player.AttackEntityEvent;
import opentera.event.world.WorldUnloadEvent;
import opentera.game.pit.PitUtils;
import opentera.mixin.AccessorMinecraft;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ModuleToggle;
import opentera.ui.WidgetUtils;

public final class HitTickSync implements Module {
    private final Minecraft mc = Minecraft.getMinecraft();
    private IntOption margin;
    private IntOption maxShift;
    private BooleanOption moveKillAuraClicks;
    private BooleanOption showHud;
    private BooleanOption vanillaFont;
    private final Queue<TimedStatus> hurts = new ConcurrentLinkedQueue<>();
    private final Queue<TimedName> names = new ConcurrentLinkedQueue<>();
    private final Map<String, Double> confirmations = new HashMap<>();
    private final Map<Integer, HitHistory> histories = new HashMap<>();
    private final Deque<Boolean> recent = new ArrayDeque<>();
    private final double[] scores = new double[1000];
    private HitTickSyncWidget widget;
    private HitHistory current;
    private boolean enabled;
    private boolean calibrated;
    private boolean ready;
    private double latency;
    private double allowance;
    private double shifted;

    @Override
    public String getName() {
        return "HitTickSync";
    }

    @Override
    public Category getCategory() {
        return Category.COMBAT;
    }

    @Override
    public String getDescription() {
        return "Shifts your ticks so an attack reaches the server on the first tick the target can be hurt again";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleConfigGroup general = config.getOrCreateGroup("General");
        margin = general.addInt("Margin", 8, 0, 20, " ms",
                "The least time before the server's deadline an attack is aimed to arrive, raised on its own after hits that land a tick late");
        maxShift = general.addInt("Max Shift", 5, 1, 25, " ms",
                "How far one tick may be moved to line the next hit up");
        moveKillAuraClicks = general.addBoolean("Move KillAura Clicks", false,
                "Whether KillAura moves a click by a few ticks onto the target's first hittable tick, keeping the same number of clicks");
        ModuleConfigGroup hud = config.getOrCreateGroup("HUD");
        showHud = hud.addBoolean("Show HUD", true,
                "Whether to show how well your hits are lined up on screen");
        vanillaFont = hud.addBoolean("Vanilla Font", true,
                "Whether to draw the sync status with Minecraft's own font");
        widget = new HitTickSyncWidget(this, vanillaFont);
        WidgetUtils.register(config, hud, widget, "Perk", Anchor.TOP_LEFT, Anchor.BOTTOM_LEFT, 0, -16, false);
        showHud.observe(value -> visibility());
        ModuleToggle.register(config, true, 0, this::enable, this::disable);
    }

    private void enable() {
        enabled = true;
        reset();
        visibility();
        EventBus.CLIENT.register(this, AttackEntityEvent.class, this::attack);
        EventBus.CLIENT.register(this, PacketReceiveEvent.class, this::receiveStatus);
        EventBus.CLIENT.register(this, PacketReceiveEvent.class, this::receiveChat);
        EventBus.CLIENT.register(this, PacketSendEvent.class, this::send);
        EventBus.CLIENT.register(this, WorldUnloadEvent.class, event -> reset());
    }

    private void disable() {
        EventBus.CLIENT.unregister(this);
        enabled = false;
        visibility();
        reset();
    }

    private void visibility() {
        WidgetUtils.hide(widget);
        if (enabled && showHud.get()) WidgetUtils.show(widget);
    }

    private void reset() {
        hurts.clear();
        names.clear();
        confirmations.clear();
        recent.clear();
        histories.clear();
        Arrays.fill(scores, 0);
        current = null;
        latency = 0;
        calibrated = false;
        ready = false;
        allowance = margin.get();
        shifted = 0;
    }

    public String state() {
        return !calibrated ? "Idle" : ready ? "Synced" : "Calibrating";
    }

    public double estimatedMillis() {
        return latency;
    }

    public boolean hasEstimate() {
        return calibrated;
    }

    public boolean isSynced() {
        return ready;
    }

    public double marginMillis() {
        return allowance;
    }

    public double onTimeRate() {
        return recent.isEmpty() ? Double.NaN : (double) Collections.frequency(recent, true) / recent.size();
    }

    private static double now() {
        return System.nanoTime() / 1_000_000.0;
    }

    private void receiveStatus(PacketReceiveEvent event) {
        if (!(event.getPacket() instanceof S19PacketEntityStatus)) return;
        S19PacketEntityStatus packet = (S19PacketEntityStatus) event.getPacket();
        if (packet.getOpCode() == 2) hurts.add(new TimedStatus(packet, now()));
    }

    private void receiveChat(PacketReceiveEvent event) {
        if (!(event.getPacket() instanceof S02PacketChat)) return;
        String name = PitUtils.healthBarName((S02PacketChat) event.getPacket());
        if (name != null) names.add(new TimedName(name, now()));
    }

    private void attack(AttackEntityEvent event) {
        if (event.isCancelled()) return;
        double time = now();
        drain(time);
        current = histories.computeIfAbsent(event.getTarget().getEntityId(), id -> new HitHistory());
        current.attackTimes.addLast(time);
    }

    private double deadline(HitHistory history) {
        return history.lastHurtTime + 500 - latency;
    }

    int ticksUntilHit(Entity target) {
        if (!enabled || !moveKillAuraClicks.get()) return -1;
        double time = now();
        drain(time);
        HitHistory history = histories.get(target.getEntityId());
        if (!ready || history == null || Double.isNaN(history.lastHurtTime)) return -1;
        double remaining = deadline(history) - time;
        return remaining <= 0 ? -1 : (int) Math.ceil(remaining / 50) - 1;
    }

    private void send(PacketSendEvent event) {
        if (!(event.getPacket() instanceof C03PacketPlayer)) return;
        double time = now();
        drain(time);
        if (!ready || current == null || Double.isNaN(current.lastHurtTime)) return;
        double expected = deadline(current);
        Double last = current.attackTimes.peekLast();
        if (expected <= time || last != null && last > expected - 50) return;

        double phase = (expected - time) % 50;
        double offset = phase - allowance - 4;
        if (phase >= allowance / 2 && offset <= 4) return;
        double delay = offset > 0 ? offset : offset + 50;
        double advance = 50 - delay;
        double limit = maxShift.get();
        boolean canDelay = shifted + Math.min(delay, limit) <= 100;
        double shift;
        if (shifted > 0 && (advance < delay || !canDelay)) {
            shift = -Math.min(Math.min(advance, shifted), limit);
        } else if (canDelay) {
            shift = Math.min(delay, limit);
        } else {
            return;
        }
        shifted += shift;
        Timer timer = ((AccessorMinecraft) mc).getTimer();
        timer.elapsedPartialTicks -= (float) (shift * timer.timerSpeed / 50);
    }

    private void drain(double time) {
        TimedStatus hurt;
        while ((hurt = hurts.poll()) != null) {
            if (mc.theWorld == null) continue;
            Entity target = hurt.packet.getEntity(mc.theWorld);
            if (target == null) continue;
            HitHistory history = histories.computeIfAbsent(target.getEntityId(), id -> new HitHistory());
            double previous = history.lastHurtTime;
            long ticks = Math.round((hurt.time - previous) / 50);
            double at = hurt.time;
            double predicted = previous + ticks * 50.0;
            if (at > predicted && ticks <= 20) at = predicted + (at - predicted) * 0.2;
            double priorHit = ticks >= 10 && ticks <= 20 ? previous : Double.NaN;
            boolean judged = !Double.isNaN(priorHit) && history.attackTimes.stream().anyMatch(t -> t > priorHit);
            double expected = deadline(history);
            boolean aimed = history.attackTimes.stream().anyMatch(t -> t > expected - 50 && t <= expected);
            history.entityName = target.getName();
            history.latestSample = new HitSample(hurt.time, at, priorHit, ticks, judged, aimed);
            history.lastHurtTime = at;
        }
        TimedName name;
        while ((name = names.poll()) != null) confirmations.put(name.name, name.time);
        for (HitHistory history : histories.values()) {
            HitSample hit = history.latestSample;
            if (hit == null) continue;
            Double confirmation = confirmations.get(history.entityName);
            if (confirmation != null && Math.abs(confirmation - hit.time) <= 150) {
                record(history, hit);
            } else if (time - hit.time <= 150) {
                continue;
            }
            history.latestSample = null;
        }
        confirmations.values().removeIf(t -> time - t > 150);
        for (HitHistory history : histories.values()) {
            history.attackTimes.removeIf(t -> time - t > 1000);
        }
        histories.values().removeIf(h -> h.attackTimes.isEmpty() && !(time - h.lastHurtTime <= 1000));
    }

    private void record(HitHistory history, HitSample hit) {
        if (hit.judged) {
            if (hit.ticks == 10) allowance = Math.max(margin.get(), allowance - 0.05);
            else if (hit.aimed && ready) allowance = Math.min(20, allowance + 2);
            recent.addLast(hit.ticks == 10);
            if (recent.size() > 20) recent.removeFirst();
        }
        if (history.attackTimes.isEmpty() || history.attackTimes.peekFirst() >= hit.at) return;
        double earliest = Double.isNaN(hit.previous) ? hit.at - 50 : hit.previous + 450;
        boolean[] possible = new boolean[scores.length];
        boolean[] tooEarly = new boolean[scores.length];
        for (double attack : history.attackTimes) {
            if (attack >= hit.at) break;
            double boundary = hit.at - 50 - attack - 5;
            mark(possible, boundary, hit.at - attack + 5);
            mark(tooEarly, earliest - attack + 5, boundary);
        }
        int peak = 0;
        for (int i = 0; i < scores.length; i++) {
            scores[i] = scores[i] * 0.97 + (possible[i] && !tooEarly[i] ? 1 : 0);
            if (scores[i] > scores[peak]) peak = i;
        }
        int low = peak, high = peak;
        while (low > 0 && scores[low - 1] >= scores[peak] - 0.5) low--;
        while (high < scores.length - 1 && scores[high + 1] >= scores[peak] - 0.5) high++;
        latency = (low + high) / 2.0;
        calibrated = scores[peak] >= 3;
        ready = calibrated && high - low <= 25;
    }

    private static void mark(boolean[] bins, double from, double to) {
        int upper = Math.min(bins.length - 1, (int) to);
        for (int i = Math.max(0, (int) Math.ceil(from)); i <= upper; i++) bins[i] = true;
    }
}
