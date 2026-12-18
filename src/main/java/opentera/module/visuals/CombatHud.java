package opentera.module.visuals;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.item.ItemStack;
import net.minecraft.network.play.client.C08PacketPlayerBlockPlacement;
import net.minecraft.network.play.server.S08PacketPlayerPosLook;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.EnumChatFormatting;
import opentera.config.Anchor;
import opentera.config.BooleanOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.event.ArrowVelocityEvent;
import opentera.event.ChatLineEvent;
import opentera.event.ClientTickStartEvent;
import opentera.event.ItemUseStopEvent;
import opentera.event.PacketReceiveEvent;
import opentera.event.PacketSendEvent;
import opentera.mixin.AccessorEntityArrow;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.combat.Focus;
import opentera.module.combat.FocusPriority;
import opentera.module.pit.PinTimer;
import opentera.module.pit.VenomTimer;
import opentera.pit.PitEnchantmentType;
import opentera.pit.PitMapType;
import opentera.ui.CombatWidget;
import opentera.ui.Theme;
import opentera.ui.Widget;
import opentera.ui.WidgetEditScreen;
import opentera.ui.WidgetUtils;
import opentera.util.GuiUtils;
import opentera.util.HypixelUtils;
import opentera.util.ModuleUtils;
import opentera.util.PitUtils;

public final class CombatHud implements Module {
    private final Minecraft mc = Minecraft.getMinecraft();
    private final Focus focus;
    private final VenomTimer venom;
    private final PinTimer pins;
    private BooleanOption showDistance;
    private BooleanOption vanillaFont;
    private BooleanOption showFocus;
    private BooleanOption auraOfProtectionTimer;
    private BooleanOption telebowTimer;
    private BooleanOption solitudeCheck;
    private BooleanOption mindAssaultModifier;
    private BooleanOption painFocusModifier;
    private BooleanOption sharkModifier;
    private BooleanOption venomTimer;
    private BooleanOption venomUsers;
    private BooleanOption pinTimer;
    private BooleanOption gambleBombCheck;
    private BooleanOption frenchBombCheck;
    private BooleanOption heighHoBombCheck;
    private static final String[] GROUPS = {"Focus", "Aura", "Telebow", "Solitude", "Mind Assault", "Pain Focus",
            "Shark", "Venom", "Pin", "Gamble Bomb", "French Bomb", "Heigh-Ho Bomb"};
    private static final Pattern COOLDOWN = Pattern.compile("Telebow: (\\d+)s cooldown!");
    private static final int[] TELEBOW = {1800, 900, 400};
    private static final double[] PAIN = {0.005, 0.01, 0.025};
    private static final double[] SHARK = {0.02, 0.04};
    private final List<CombatShot> shots = new ArrayList<>();
    private int tick;
    private int usedAura = -300;
    private int released = -100;
    private int sneakingShot = -100;
    private int duration;
    private volatile int cooldown;
    private final Widget[] widgets = new Widget[GROUPS.length + 1];
    private final BooleanOption[] separate = new BooleanOption[GROUPS.length];
    private final List<List<CombatLine>> rows = new ArrayList<>();
    private long refreshed;
    private boolean enabled;

    public CombatHud(Focus focus, VenomTimer venom, PinTimer pins) {
        this.focus = focus;
        this.venom = venom;
        this.pins = pins;
    }

    @Override
    public String getName() {
        return "CombatHUD";
    }

    @Override
    public Category getCategory() {
        return Category.PIT;
    }

    @Override
    public String getDescription() {
        return "Reports the timers, damage modifiers and bombs that decide the fight you are in";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleConfigGroup general = config.getOrCreateGroup("General");
        showDistance = general.addBoolean("Show Distance", true,
                "Whether to show how far away each listed player is and which way they are");
        vanillaFont = general.addBoolean("Vanilla Font", true,
                "Whether to draw the combat readout with Minecraft's own font");
        ModuleConfigGroup rows = config.getOrCreateGroup("Rows");
        showFocus = rows.addBoolean("Show Focus", true,
                "Whether to name the mode Focus is cycled to");
        auraOfProtectionTimer = rows.addBoolean("Aura of Protection Timer", true,
                "Whether to count down the immunity an Aura of Protection gave you");
        telebowTimer = rows.addBoolean("Telebow Timer", true,
                "Whether to count down your own Telebow cooldown");
        solitudeCheck = rows.addBoolean("Solitude Check", true,
                "Whether to count the players standing close enough to break Solitude");
        mindAssaultModifier = rows.addBoolean("Mind Assault Modifier", true,
                "Whether to work out what Mind Assault is doing to your damage");
        painFocusModifier = rows.addBoolean("Pain Focus Modifier", true,
                "Whether to work out what Pain Focus is adding to your damage");
        sharkModifier = rows.addBoolean("Shark Modifier", true,
                "Whether to work out what Shark is adding to your damage");
        venomTimer = rows.addBoolean("Venom Timer", true,
                "Whether to count down the Combo: Venom poison on you and on everyone else");
        venomUsers = rows.addBoolean("Venom Users", true,
                "Whether the Venom Timer lists players who wear Combo: Venom or landed the venom they are poisoned with");
        pinTimer = rows.addBoolean("Pin Timer", true,
                "Whether to count down the Pin down on you and on everyone else");
        gambleBombCheck = rows.addBoolean("Gamble Bomb Check", true,
                "Whether to list the players carrying Gamble and Respawn: Absorption");
        frenchBombCheck = rows.addBoolean("French Bomb Check", true,
                "Whether to list the players carrying Billionaire and Do it like the French");
        heighHoBombCheck = rows.addBoolean("Heigh-Ho Bomb Check", true,
                "Whether to list the players carrying Billionaire and Heigh-Ho");
        widgets[GROUPS.length] = new CombatWidget(this, GROUPS.length, "Combat", vanillaFont);
        WidgetUtils.register(config, general, widgets[GROUPS.length], Anchor.TOP_CENTER, 0, 52);
        ModuleConfigGroup options = config.getOrCreateGroup("Widgets");
        for (int i = 0; i < GROUPS.length; i++) {
            String name = GROUPS[i];
            String id = name.replaceAll("\\W", "");
            Widget widget = new CombatWidget(this, i, id, vanillaFont);
            widgets[i] = widget;
            separate[i] = options.addBoolean("Separate " + name, false,
                    "Whether to draw " + name + " in a widget of its own");
            separate[i].observe(value -> {
                refreshed = 0;
                if (enabled && value) WidgetUtils.show(widget);
                else WidgetUtils.hide(widget);
            });
            WidgetUtils.configure(config, widget, general.getBoolean("Hide Background"), general.getBoolean("Rounded Corners"),
                    general.getBoolean("Text Shadow"), general.getDouble("Scale"), "Combat", Anchor.TOP_RIGHT, Anchor.TOP_LEFT,
                    16, 48 * (i + 1));
        }
        ModuleUtils.init(config, true, 0, this::enable, this::disable);
    }

    private void enable() {
        enabled = true;
        WidgetUtils.show(widgets[GROUPS.length]);
        for (int i = 0; i < GROUPS.length; i++) if (separate[i].get()) WidgetUtils.show(widgets[i]);
        ModuleUtils.events().register(this, ArrowVelocityEvent.class, this::arrow);
        ModuleUtils.events().register(this, ChatLineEvent.class, this::chat);
        ModuleUtils.events().register(this, ClientTickStartEvent.class, this::update);
        ModuleUtils.events().register(this, ItemUseStopEvent.class, -1, this::release);
        ModuleUtils.events().register(this, PacketReceiveEvent.class, this::receive);
        ModuleUtils.events().register(this, PacketSendEvent.class, this::send);
    }

    private void disable() {
        ModuleUtils.events().unregister(this);
        enabled = false;
        for (Widget widget : widgets) WidgetUtils.hide(widget);
        refreshed = 0;
        rows.clear();
        reset();
    }

    public List<CombatLine> rows(int index) {
        long now = Minecraft.getSystemTime();
        if (rows.isEmpty() || now - refreshed >= 50) {
            refreshed = now;
            rows.clear();
            for (int i = 0; i <= GROUPS.length; i++) rows.add(new ArrayList<>());
            if (mc.thePlayer != null) build();
        }
        return rows.get(index);
    }

    private void add(int group, CombatLine row) {
        rows.get(group < GROUPS.length && separate[group].get() ? group : GROUPS.length).add(row);
    }

    private void reset() {
        shots.clear();
        usedAura = tick - 300;
        released = sneakingShot = tick - 100;
        duration = cooldown = 0;
    }

    private void send(PacketSendEvent event) {
        if (event.isCancelled() || !(event.getPacket() instanceof C08PacketPlayerBlockPlacement) || mc.thePlayer == null) return;
        ItemStack held = mc.thePlayer.getHeldItem();
        if (held != null && "§aAura of Protection".equals(held.getDisplayName())) usedAura = tick;
    }

    private void chat(ChatLineEvent event) {
        Matcher match = COOLDOWN.matcher(EnumChatFormatting.getTextWithoutFormattingCodes(event.getText()));
        if (match.find() && match.group(1).length() <= 5) cooldown = Integer.parseInt(match.group(1)) * 20 + 19;
    }

    private void release(ItemUseStopEvent event) {
        if (event.isCancelled() || mc.thePlayer == null) return;
        int level = PitUtils.enchantmentLevel(mc.thePlayer, PitEnchantmentType.B_TELEBOW);
        if (level <= 0) return;
        released = tick;
        if (mc.thePlayer.isSneaking()) {
            duration = TELEBOW[Math.min(level, TELEBOW.length) - 1];
            sneakingShot = tick;
        }
    }

    private void receive(PacketReceiveEvent event) {
        if (!(event.getPacket() instanceof S08PacketPlayerPosLook) || mc.thePlayer == null || tick - sneakingShot > 100) return;
        S08PacketPlayerPosLook packet = (S08PacketPlayerPosLook) event.getPacket();
        PitMapType map = PitUtils.currentMap();
        if (map != null && packet.getY() < map.getSpawnY() - 1
                && mc.thePlayer.getDistanceSq(packet.getX(), packet.getY(), packet.getZ()) >= 4) {
            cooldown = duration + 10 - (tick - sneakingShot);
        }
    }

    private void arrow(ArrowVelocityEvent event) {
        if (tick - released > 5 || event.getArrow().shootingEntity != mc.thePlayer) return;
        shots.removeIf(shot -> shot.getArrow() == event.getArrow());
        shots.add(new CombatShot(event.getArrow(), tick));
    }

    private void update(ClientTickStartEvent event) {
        tick++;
        if (cooldown > 0) cooldown--;
        if (mc.theWorld == null) {
            reset();
            return;
        }
        shots.removeIf(shot -> {
            EntityArrow arrow = shot.getArrow();
            if (arrow.isDead || tick - shot.getTick() >= 1200) {
                if (tick - shot.getTick() < 1200 && shot.isNearEntity() && !shot.isGrounded()) cooldown = Math.max(0, cooldown - 60);
                return true;
            }
            if (((AccessorEntityArrow) arrow).isInGround()) shot.setGrounded(true);
            if (!shot.isGrounded() && !shot.isNearEntity()) {
                for (Entity entity : mc.theWorld.getEntitiesWithinAABBExcludingEntity(arrow,
                        arrow.getEntityBoundingBox().expand(2, 2, 2))) {
                    if (entity.canBeCollidedWith() && arrow.getDistanceSq(entity.posX, entity.posY + entity.height / 2.0, entity.posZ) < 4) shot.setNearEntity(true);
                }
            }
            return false;
        });
    }

    private void timer(int group, String label, int ticks, int max, int column) {
        if (ticks <= 0) return;
        add(group, new CombatLine(label, "", 0, String.format(Locale.ROOT, "%.1f", ticks / 20.0),
                GuiUtils.redToGreen((float) ticks / max), " seconds", column));
    }

    private void modifier(int group, String label, double value) {
        add(group, new CombatLine(label, "", 0, String.format(Locale.ROOT, "%+.1f", 100 * value),
                GuiUtils.redToGreen((float) (group == 4 ? (value + 0.6) / 2 : value * 2)), " %", 0));
    }

    private void build() {
        boolean editing = mc.currentScreen instanceof WidgetEditScreen;
        EntityPlayerSP player = mc.thePlayer;
        List<EntityOtherPlayerMP> nearby = new ArrayList<>(HypixelUtils.players());
        nearby.sort(Comparator.comparingDouble(player::getDistanceSqToEntity));
        if (showFocus.get() && (editing || focus.mode() != FocusPriority.DISABLED)) {
            add(0, new CombatLine("§d§lFOCUS", "", 0, "§c§l" + (editing ? "Event / Enemy" : focus.mode().getLabel()),
                    Theme.TEXT, "", 0));
        }
        if (auraOfProtectionTimer.get()) timer(1, "§b§lTRUE IMMUNITY", editing ? 180 : 300 - tick + usedAura, 300, 0);
        if (telebowTimer.get()) timer(2, "§5§lTELEBOW", editing ? 80 : cooldown, Math.max(100, duration), 0);
        int solitude = PitUtils.enchantmentLevel(player, PitEnchantmentType.P_SOLITUDE);
        if (solitudeCheck.get() && (editing || solitude > 0)) {
            long count = nearby.stream().filter(p -> p.getDistanceSqToEntity(player) < 49).count();
            add(3, new CombatLine("§b§lSOLITUDE", "", 0, Long.toString(count),
                    count < (solitude > 1 ? 2 : 1) ? 0xFF55FF55 : 0xFFFF5555, " players", 0));
        }
        if (mindAssaultModifier.get() && (editing || PitUtils.hasEnchantment(player, PitEnchantmentType.P_MIND_ASSAULT))) {
            int count = nearby.stream().filter(p -> player.getDistanceSqToEntity(p) < 121 && PitUtils.wearsMaterial(p, "leather"))
                    .mapToInt(p -> 1 + PitUtils.enchantmentLevel(p, PitEnchantmentType.P_SYBIL)).sum();
            modifier(4, "§d§lMIND ASSAULT", editing ? 0.45 : (2.8 + Math.min(16, 1.5 * count) - 7) / 7);
        }
        int pain = PitUtils.enchantmentLevel(player, PitEnchantmentType.S_PAIN_FOCUS);
        if (painFocusModifier.get() && (editing || pain > 0)) modifier(5, "§c§lPAIN FOCUS",
                editing ? 0.125 : PAIN[Math.min(pain, PAIN.length) - 1] * (player.getMaxHealth() - player.getHealth()));
        int shark = PitUtils.enchantmentLevel(player, PitEnchantmentType.S_SHARK);
        if (sharkModifier.get() && (editing || shark > 0)) {
            long count = nearby.stream().filter(p -> p.getDistanceSqToEntity(player) < 144 && p.getHealth() < 12).count();
            modifier(6, "§b§lSHARK", editing ? 0.14 : SHARK[Math.min(shark, SHARK.length) - 1] * count);
        }
        PotionEffect poison = player.getActivePotionEffect(Potion.poison);
        if (venomTimer.get()) timer(7, "§a§lVENOM", editing ? 240 : poison == null ? 0 : poison.getDuration(), 240, 1);
        if (pinTimer.get()) timer(8, "§b§lPIN DOWN", editing ? 200 : pins.remainingTicks(player.getUniqueID()), 200, 2);
        for (EntityOtherPlayerMP other : nearby) {
            String name = HypixelUtils.tabName(other.getName());
            String suffix = showDistance.get() ? " §7(§r" + PitUtils.distanceLabel(other) + " " + PitUtils.direction(other) + "§7)" : "";
            UUID id = other.getUniqueID();
            if (venomTimer.get() && (venomUsers.get() || !venom.isAttacker(id)
                    && !PitUtils.hasEnchantment(other, PitEnchantmentType.P_COMBO_VENOM))) {
                timer(7, name + suffix, venom.remainingTicks(id), 240, 1);
            }
            if (pinTimer.get()) timer(8, name + suffix, pins.remainingTicks(id), 200, 2);
            boolean billionaire = PitUtils.hasEnchantment(other, PitEnchantmentType.S_BILLIONAIRE);
            if (gambleBombCheck.get() && PitUtils.hasEnchantment(other, PitEnchantmentType.S_GAMBLE)
                    && PitUtils.hasEnchantment(other, PitEnchantmentType.P_RESPAWN_ABSORPTION)) bomb(9, name, suffix);
            if (frenchBombCheck.get() && billionaire && PitUtils.hasEnchantment(other, PitEnchantmentType.P_DO_IT_LIKE_THE_FRENCH)) {
                bomb(10, name, suffix);
            }
            if (heighHoBombCheck.get() && billionaire && PitUtils.hasEnchantment(other, PitEnchantmentType.P_HEIGH_HO)) {
                bomb(11, name, suffix);
            }
        }
        if (editing) {
            for (int i = 9; i < GROUPS.length; i++) bomb(i, "Player" + (i - 6), " §7(12m)");
        }
    }

    private void bomb(int group, String name, String suffix) {
        add(group, new CombatLine("§e§l" + GROUPS[group].toUpperCase(Locale.ROOT), "", 0, name, Theme.TEXT, suffix, 3));
    }
}
