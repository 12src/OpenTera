package opentera.module.visuals;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.IntSupplier;
import java.util.function.Predicate;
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
import opentera.pit.PitMysticItem;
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
    private enum Group {
        FOCUS("Focus", 0),
        AURA("Aura", 0),
        TELEBOW("Telebow", 0),
        SOLITUDE("Solitude", 0),
        MIND_ASSAULT("Mind Assault", 0),
        PAIN_FOCUS("Pain Focus", 0),
        SHARK("Shark", 0),
        VENOM("Venom", 1),
        PIN("Pin", 2),
        GAMBLE_BOMB("Gamble Bomb", 3),
        FRENCH_BOMB("French Bomb", 3),
        HEIGH_HO_BOMB("Heigh-Ho Bomb", 3);

        final String label;
        final int column;

        Group(String label, int column) {
            this.label = label;
            this.column = column;
        }
    }

    private static final Group[] GROUPS = Group.values();
    private static final CombatLine GAP = new CombatLine("", "", 0, null, 0, null, 0);
    private static final DecimalFormat NUMBER = new DecimalFormat("0.0");
    private static final DecimalFormat SIGNED = new DecimalFormat("+0.0;-0.0");
    private static final Pattern COOLDOWN = Pattern.compile("Telebow: (\\d+)s cooldown!");
    private static final int[] TELEBOW = {1800, 900, 400};
    private static final double[] PAIN = {0.005, 0.01, 0.025};
    private static final double[] SHARK = {0.02, 0.04, 0.07};
    private final List<CombatShot> shots = new ArrayList<>();
    private volatile PitMapType currentMap;
    private volatile int tick;
    private volatile int usedAura = -300;
    private volatile int released = -5;
    private volatile int sneakingShot = -100;
    private volatile int duration = TELEBOW[0];
    private volatile int cooldown;
    private final Widget[] widgets = new Widget[GROUPS.length + 1];
    private final BooleanOption[] separate = new BooleanOption[GROUPS.length];
    private List<List<CombatLine>> rows = emptyRows();
    private List<List<CombatLine>> pendingRows;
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
            String name = GROUPS[i].label;
            String id = name.replaceAll("\\W", "");
            Widget widget = new CombatWidget(this, i, id, vanillaFont);
            widgets[i] = widget;
            separate[i] = options.addBoolean("Separate " + name, false,
                    "Whether to draw " + name + " in a widget of its own");
            separate[i].observe(value -> {
                if (!enabled) return;
                if (value) WidgetUtils.show(widget);
                else WidgetUtils.hide(widget);
            });
            WidgetUtils.configure(config, widget, general.getBoolean("Hide Background"), general.getBoolean("Rounded Corners"),
                    general.getBoolean("Text Shadow"), general.getDouble("Scale"), "Combat", Anchor.TOP_RIGHT, Anchor.TOP_LEFT,
                    16, 48 * i);
        }
        ModuleUtils.init(config, true, 0, this::enable, this::disable);
    }

    private void enable() {
        ModuleUtils.events().register(this, ArrowVelocityEvent.class, this::arrow);
        ModuleUtils.events().register(this, ChatLineEvent.class, this::chat);
        ModuleUtils.events().register(this, ClientTickStartEvent.class, this::update);
        ModuleUtils.events().register(this, ItemUseStopEvent.class, -1, this::release);
        ModuleUtils.events().register(this, PacketReceiveEvent.class, this::receive);
        ModuleUtils.events().register(this, PacketSendEvent.class, this::send);
        WidgetUtils.show(widgets[GROUPS.length]);
        enabled = true;
        for (int i = 0; i < GROUPS.length; i++) if (separate[i].get()) WidgetUtils.show(widgets[i]);
    }

    private void disable() {
        ModuleUtils.events().unregister(this);
        enabled = false;
        for (Widget widget : widgets) WidgetUtils.hide(widget);
        shots.clear();
        rows = emptyRows();
    }

    private static List<List<CombatLine>> emptyRows() {
        List<List<CombatLine>> rows = new ArrayList<>(GROUPS.length + 1);
        for (int i = 0; i <= GROUPS.length; i++) rows.add(new ArrayList<>());
        return rows;
    }

    public List<CombatLine> rows(int index) {
        long now = Minecraft.getSystemTime();
        if (now - refreshed >= 50) {
            refreshed = now;
            pendingRows = emptyRows();
            if (mc.currentScreen instanceof WidgetEditScreen) buildPreview();
            else if (mc.thePlayer != null) build();
            for (List<CombatLine> lines : pendingRows) {
                int last = lines.size() - 1;
                if (last >= 0 && lines.get(last) == GAP) lines.remove(last);
            }
            rows = pendingRows;
            pendingRows = null;
        }
        return rows.get(index);
    }

    private List<CombatLine> lines(Group group) {
        int index = group.ordinal();
        return pendingRows.get(separate[index].get() ? index : GROUPS.length);
    }

    private void gap(Group group) {
        List<CombatLine> lines = lines(group);
        if (!lines.isEmpty() && lines.get(lines.size() - 1) != GAP) lines.add(GAP);
    }

    private void add(Group group, String label, String value, int color, String unit) {
        lines(group).add(new CombatLine(label, "", 0, value, color, unit, group.column));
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

    private static String label(PitEnchantmentType enchantment, String name) {
        return enchantment.getColor() + "§l" + name;
    }

    private void focus(FocusPriority mode) {
        add(Group.FOCUS, "§d§lFOCUS", "§c§l" + mode.getLabel(), Theme.TEXT, "");
        gap(Group.FOCUS);
    }

    private void immunity(int ticks) {
        if (ticks <= 0) return;
        add(Group.AURA, "§b§lTRUE IMMUNITY", NUMBER.format(ticks / 20.0),
                GuiUtils.redToGreen(ticks / 300F), " seconds");
    }

    private static int pinDuration() {
        return PinTimer.DURATION[PinTimer.DURATION.length - 1];
    }

    private void timer(Group group, String label, int ticks, int max) {
        timer(group, label, "", 0, ticks, max);
    }

    private void timer(Group group, String label, String suffix, int suffixColor, int ticks, int max) {
        float elapsed = (float) (Math.max(0, (double) max - ticks) / max);
        lines(group).add(new CombatLine(label, suffix, suffixColor, NUMBER.format(ticks / 20.0),
                GuiUtils.redToGreen(elapsed), " seconds", group.column));
    }

    private void solitude(long count, int threshold) {
        add(Group.SOLITUDE, label(PitEnchantmentType.P_SOLITUDE, "SOLITUDE"),
                (count < threshold ? "§a" : "§c") + count, Theme.TEXT, " players");
    }

    private void modifier(Group group, PitEnchantmentType type, double value) {
        boolean signed = group == Group.MIND_ASSAULT;
        double fraction = signed ? (value + 0.6) / 2 : value * 2;
        String percent = signed ? SIGNED.format(100 * value) : "+" + NUMBER.format(100 * value);
        add(group, label(type, group.label.toUpperCase(Locale.ROOT)), percent,
                GuiUtils.redToGreen((float) fraction), " %");
    }

    private String suffix(String distance, String direction) {
        if (!showDistance.get()) return "";
        return " §7(§r" + distance + (direction.isEmpty() ? "" : " " + direction) + "§7)";
    }

    private void buildPreview() {
        focus(FocusPriority.EVENT_ENEMY);
        immunity(180);
        timer(Group.TELEBOW, label(PitEnchantmentType.B_TELEBOW, "TELEBOW"), 80, 100);
        solitude(0, 1);
        modifier(Group.MIND_ASSAULT, PitEnchantmentType.P_MIND_ASSAULT, 0.45);
        modifier(Group.PAIN_FOCUS, PitEnchantmentType.S_PAIN_FOCUS, 0.125);
        modifier(Group.SHARK, PitEnchantmentType.S_SHARK, 0.14);
        gap(Group.VENOM);
        timer(Group.VENOM, label(PitEnchantmentType.P_COMBO_VENOM, "VENOM"), 240, 240);
        timer(Group.VENOM, "Player1", suffix("12m", "§f§l↑"), GuiUtils.redToGreen(12 / 54F), 130, 240);
        gap(Group.PIN);
        timer(Group.PIN, label(PitEnchantmentType.B_PIN_DOWN, "PIN DOWN"), 200, pinDuration());
        timer(Group.PIN, "Player2", suffix("30m", "§f§l↘"), GuiUtils.redToGreen(30 / 54F), 60, pinDuration());
        bombHeader(Group.GAMBLE_BOMB);
        bomb(Group.GAMBLE_BOMB, "Player1", "12m", "§f§l↑", 12);
        bombHeader(Group.FRENCH_BOMB);
        bomb(Group.FRENCH_BOMB, "Player2", "30m", "§f§l↘", 30);
        bombHeader(Group.HEIGH_HO_BOMB);
        bomb(Group.HEIGH_HO_BOMB, "Player3", "47m", "§f§l←", 47);
    }

    private static boolean wearsLeather(EntityOtherPlayerMP player) {
        for (int slot = 1; slot <= 4; slot++) {
            ItemStack armor = player.getEquipmentInSlot(slot);
            if (armor != null && armor.getItem().getRegistryName().contains("leather")) return true;
        }
        return false;
    }

    private void build() {
        EntityPlayerSP player = mc.thePlayer;
        if (showFocus.get() && focus.mode() != FocusPriority.DISABLED) focus(focus.mode());
        PotionEffect poison = player.getActivePotionEffect(Potion.poison);
        List<EntityOtherPlayerMP> nearby = HypixelUtils.players();
        if (auraOfProtectionTimer.get()) immunity(300 - tick + usedAura);
        if (telebowTimer.get() && cooldown > 0) {
            timer(Group.TELEBOW, label(PitEnchantmentType.B_TELEBOW, "TELEBOW"), cooldown, duration);
        }
        if (poison == null && solitudeCheck.get() && PitUtils.hasEnchantment(player, PitEnchantmentType.P_SOLITUDE)) {
            int solitude = PitUtils.enchantmentLevel(player, PitEnchantmentType.P_SOLITUDE);
            long count = nearby.stream().filter(p -> player.getDistanceSqToEntity(p) < 49).count();
            solitude(count, solitude > 1 ? 2 : 1);
        }
        if (mindAssaultModifier.get() && PitUtils.hasEnchantment(player, PitEnchantmentType.P_MIND_ASSAULT)) {
            int count = nearby.stream().filter(p -> p.getDistanceSqToEntity(player) < 121 && wearsLeather(p))
                    .mapToInt(p -> 1 + PitUtils.enchantmentLevel(p, PitEnchantmentType.P_SYBIL)).sum();
            double damage = 7 * (1 - 0.6) + Math.min(16, 1.5 * count);
            modifier(Group.MIND_ASSAULT, PitEnchantmentType.P_MIND_ASSAULT, (damage - 7) / 7);
        }
        int pain = PitUtils.enchantmentLevel(player, PitEnchantmentType.S_PAIN_FOCUS);
        if (painFocusModifier.get() && pain > 0) {
            modifier(Group.PAIN_FOCUS, PitEnchantmentType.S_PAIN_FOCUS,
                    PAIN[Math.min(pain, PAIN.length) - 1] * (player.getMaxHealth() - player.getHealth()));
        }
        int shark = PitUtils.enchantmentLevel(player, PitEnchantmentType.S_SHARK);
        if (sharkModifier.get() && shark > 0) {
            long count = nearby.stream().filter(p -> p.getDistanceSqToEntity(player) < 144 && p.getHealth() < 12).count();
            modifier(Group.SHARK, PitEnchantmentType.S_SHARK, SHARK[Math.min(shark, SHARK.length) - 1] * count);
        }
        if (venomTimer.get()) {
            timers(Group.VENOM, label(PitEnchantmentType.P_COMBO_VENOM, "VENOM"),
                    poison == null ? null : poison.getDuration(), () -> 240, nearby);
        }
        if (pinTimer.get()) {
            int ticks = pins.remainingTicks(player.getUniqueID());
            timers(Group.PIN, label(PitEnchantmentType.B_PIN_DOWN, "PIN DOWN"),
                    ticks > 0 ? ticks : null, CombatHud::pinDuration, nearby);
        }
        if (gambleBombCheck.get()) bombs(Group.GAMBLE_BOMB, nearby, p -> PitUtils.hasEnchantment(p, PitEnchantmentType.S_GAMBLE)
                && PitUtils.hasEnchantment(p, PitEnchantmentType.P_RESPAWN_ABSORPTION));
        if (frenchBombCheck.get()) bombs(Group.FRENCH_BOMB, nearby, p -> PitUtils.hasEnchantment(p, PitEnchantmentType.S_BILLIONAIRE)
                && PitUtils.hasEnchantment(p, PitEnchantmentType.P_DO_IT_LIKE_THE_FRENCH));
        if (heighHoBombCheck.get()) bombs(Group.HEIGH_HO_BOMB, nearby, p -> PitUtils.hasEnchantment(p, PitEnchantmentType.S_BILLIONAIRE)
                && PitUtils.hasEnchantment(p, PitEnchantmentType.P_HEIGH_HO));
    }

    private void timers(Group group, String label, Integer ownTicks, IntSupplier max, List<EntityOtherPlayerMP> players) {
        List<EntityOtherPlayerMP> active = new ArrayList<>();
        for (EntityOtherPlayerMP player : players) {
            UUID id = player.getUniqueID();
            int ticks = group == Group.VENOM ? venom.remainingTicks(id) : pins.remainingTicks(id);
            if (ticks <= 0) continue;
            if (group == Group.VENOM && !venomUsers.get() && (venom.isAttacker(id)
                    || PitUtils.hasEnchantment(player, PitEnchantmentType.P_COMBO_VENOM))) continue;
            active.add(player);
        }
        if (ownTicks == null && active.isEmpty()) return;
        active.sort(Comparator.comparingDouble(p -> p.getDistanceSqToEntity(mc.getRenderViewEntity())));
        gap(group);
        if (ownTicks != null) timer(group, label, ownTicks, max.getAsInt());
        else add(group, label, null, 0, null);
        for (EntityOtherPlayerMP player : active) {
            UUID id = player.getUniqueID();
            timer(group, HypixelUtils.tabName(player.getName()), suffix(PitUtils.distanceLabel(player), PitUtils.direction(player)),
                    distanceColor(player), group == Group.VENOM ? venom.remainingTicks(id) : pins.remainingTicks(id),
                    max.getAsInt());
        }
    }

    private int distanceColor(Entity player) {
        return GuiUtils.redToGreen((float) (player.getDistanceToEntity(mc.getRenderViewEntity()) / 54.0));
    }

    private void bombs(Group group, List<EntityOtherPlayerMP> players, Predicate<EntityOtherPlayerMP> matches) {
        boolean header = false;
        for (EntityOtherPlayerMP player : players) {
            if (!matches.test(player)) continue;
            if (!header) {
                bombHeader(group);
                header = true;
            }
            String name = HypixelUtils.tabName(player.getName());
            if (showDistance.get()) add(group, name, PitUtils.distanceLabel(player), distanceColor(player), PitUtils.direction(player));
            else add(group, name, null, 0, null);
        }
    }

    private void bombHeader(Group group) {
        gap(group);
        lines(group).add(new CombatLine("§e§l" + group.label.toUpperCase(Locale.ROOT), "", 0, null, 0, null, 0));
    }

    private void bomb(Group group, String name, String distance, String direction, float blocks) {
        if (showDistance.get()) add(group, name, distance, GuiUtils.redToGreen(blocks / 54), direction);
        else add(group, name, null, 0, null);
    }
}
