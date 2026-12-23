package opentera.module.pit.tracking;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.item.ItemStack;
import net.minecraft.network.play.server.S08PacketPlayerPosLook;
import net.minecraft.network.play.server.S18PacketEntityTeleport;
import net.minecraft.scoreboard.ScorePlayerTeam;
import net.minecraft.scoreboard.Team;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import opentera.config.BooleanOption;
import opentera.config.ColorOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.event.EventBus;
import opentera.event.client.ClientTickEndEvent;
import opentera.event.network.PacketReceiveEvent;
import opentera.event.player.DisplayNameEvent;
import opentera.event.render.RenderWorldEvent;
import opentera.event.world.WorldUnloadEvent;
import opentera.game.HypixelUtils;
import opentera.game.pit.PitEventType;
import opentera.game.pit.PitUtils;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ModuleToggle;
import opentera.render.WorldRenderUtils;

public class SpireTracker implements Module {
    private static final String[] FLOORS = {"ONE", "TWO", "THREE", "FOUR", "FIVE", "SIX", "SEVEN", "EIGHT", "NINE"};
    private static final double[] RADII = {18.5, 17.5, 16.5, 14.5, 12.5, 10.5, 7.5, 4.5, 3.5};
    private final Map<UUID, SoulCount> players = new HashMap<>();
    private final Map<String, String> prefixes = new HashMap<>();
    private BooleanOption showHeals;
    private BooleanOption keepPrestige;
    private BooleanOption showSpawns;
    private BooleanOption nextOnly;
    private ColorOption spawnColor;
    private ColorOption outlineColor;
    private ColorOption deathColor;
    private ColorOption deathOutline;
    private int tick;
    private volatile boolean active;
    private double previousX;
    private double previousZ;
    private double previousYaw = Double.NaN;
    private volatile boolean located;
    private double centerX;
    private double centerZ;
    private double floorY;
    private volatile int floor = -1;
    private volatile int lastSpawn = -1;

    @Override
    public String getName() {
        return "SpireTracker";
    }

    @Override
    public Category getCategory() {
        return Category.PIT;
    }

    @Override
    public String getDescription() {
        return "Counts the Fractured Souls players are carrying, marks the spawn points of the Spire floor you are on and puts back the prestige the Spire takes off their nametags";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleConfigGroup general = config.getOrCreateGroup("General");
        showHeals = general.addBoolean("Show Heals", true,
                "Whether how many Fractured Souls a player was last seen holding is written into their nametag");
        keepPrestige = general.addBoolean("Keep Prestige", true,
                "Whether the prestige the Spire replaces with a soul rank is put back on a player's nametag");
        ModuleConfigGroup spawns = config.getOrCreateGroup("Spawns");
        showSpawns = spawns.addBoolean("Show Spawns", true, "Whether the spawn points of the floor you are on are marked");
        nextOnly = spawns.addBoolean("Next Only", true,
                "Whether only the two points the next player can land on are marked, a kill carrying them most of the way "
                        + "around the ring from the last spawn and a death only just past it");
        spawnColor = spawns.addColor("Spawn Color", 0x4000AAFF, "Colour a spawn point is filled with");
        outlineColor = spawns.addColor("Outline Color", 0x8000AAFF, "Colour of the edges of a spawn point");
        deathColor = spawns.addColor("Death Color", 0x40FF5555,
                "Colour the point a player dropped in by a death would land on is filled with");
        deathOutline = spawns.addColor("Death Outline Color", 0x80FF5555,
                "Colour of the edges of the point a player dropped in by a death would land on");
        ModuleToggle.register(config, true, 0, this::onEnable, this::onDisable);
    }

    public void onEnable() {
        EventBus.CLIENT.register(this, ClientTickEndEvent.class, this::onTick);
        EventBus.CLIENT.register(this, DisplayNameEvent.class, 1, this::onName);
        EventBus.CLIENT.register(this, PacketReceiveEvent.class, this::onPosition);
        EventBus.CLIENT.register(this, PacketReceiveEvent.class, this::onTeleport);
        EventBus.CLIENT.register(this, RenderWorldEvent.class, this::onRender);
        EventBus.CLIENT.register(this, WorldUnloadEvent.class, this::onUnload);
    }

    public void onDisable() {
        EventBus.CLIENT.unregister(this);
        clear();
    }

    public void onUnload(WorldUnloadEvent event) {
        clear();
    }

    private void clear() {
        players.clear();
        prefixes.clear();
        previousYaw = Double.NaN;
        located = false;
        active = false;
        floor = -1;
        lastSpawn = -1;
    }

    public void onTick(ClientTickEndEvent event) {
        if (Minecraft.getMinecraft().theWorld == null) return;
        active = PitUtils.currentEvent() == PitEventType.SPIRE;
        if (!active) {
            players.clear();
            floor = -1;
            rememberPrefixes();
            return;
        }
        tick++;
        updateFloors();
        updateHeals();
    }

    private void rememberPrefixes() {
        if (!keepPrestige.get() || !HypixelUtils.isInPit()) return;
        for (NetworkPlayerInfo info : HypixelUtils.tabEntries()) {
            ScorePlayerTeam team = info.getPlayerTeam();
            if (team == null) continue;
            String prefix = team.getColorPrefix();
            if (!prefix.isEmpty() && !prefix.contains("???")) prefixes.put(info.getGameProfile().getName(), prefix);
        }
    }

    private static String combineRanks(String saved, String current) {
        int start = current.indexOf('[');
        int end = current.lastIndexOf(']');
        int bracket = saved.lastIndexOf(']');
        if (bracket < 0 || end <= start + 1 || current.lastIndexOf('#', end) < start) return saved;
        return saved.substring(0, bracket) + EnumChatFormatting.GRAY + "-" + current.substring(start + 1, end)
                + HypixelUtils.formattingAt(saved, bracket) + saved.substring(bracket);
    }

    public void onName(DisplayNameEvent event) {
        if (!active) return;
        Team team = event.getPlayer().getTeam();
        if (!(team instanceof ScorePlayerTeam)) return;
        String prefix = ((ScorePlayerTeam) team).getColorPrefix();
        if (prefix.isEmpty()) return;
        String name = event.getName().getFormattedText();
        int index = name.indexOf(prefix);
        if (index < 0) return;
        String saved = keepPrestige.get() ? prefixes.get(event.getPlayer().getName()) : null;
        String rank = saved == null ? prefix : combineRanks(saved, prefix);
        SoulCount state = showHeals.get() ? players.get(event.getPlayer().getUniqueID()) : null;
        String count = state == null ? "" : (state.souls > 0 ? EnumChatFormatting.GREEN : EnumChatFormatting.RED)
                .toString() + state.souls + " " + HypixelUtils.formattingAt(rank, rank.length());
        if (count.isEmpty() && rank.equals(prefix)) return;
        event.setName(new ChatComponentText(name.substring(0, index) + rank + count + name.substring(index + prefix.length())));
    }

    private static int floorNumber(String suffix) {
        String text = EnumChatFormatting.getTextWithoutFormattingCodes(suffix);
        for (int i = 0; i < FLOORS.length; i++) {
            if (text.endsWith(FLOORS[i])) return i + 1;
        }
        return -1;
    }

    private void updateFloors() {
        for (NetworkPlayerInfo info : HypixelUtils.tabEntries()) {
            ScorePlayerTeam team = info.getPlayerTeam();
            if (team == null) continue;
            int number = floorNumber(team.getColorSuffix());
            if (number < 0) continue;
            SoulCount state = players.computeIfAbsent(info.getGameProfile().getId(), id -> new SoulCount());
            if (state.floor > 0 && number != state.floor) {
                state.souls = number > state.floor ? Math.min(state.souls + 1, 2) : 0;
            }
            state.floor = number;
        }
    }

    private void updateHeals() {
        for (EntityOtherPlayerMP player : HypixelUtils.players()) {
            SoulCount state = players.computeIfAbsent(player.getUniqueID(), id -> new SoulCount());
            ItemStack held = player.getEquipmentInSlot(0);
            if (held != null && "Fractured Soul".equals(EnumChatFormatting.getTextWithoutFormattingCodes(held.getDisplayName()))) {
                state.souls = Math.max(state.souls, held.stackSize);
            }
            float health = player.getHealth();
            float absorption = player.getAbsorptionAmount();
            boolean healed = (absorption >= 5.99F && state.absorption < 5.99F)
                    || (health - state.health >= 2 && health < player.getMaxHealth() - 0.01F);
            if (healed && state.lastSeen == tick - 1 && tick - state.lastHeal > 4) {
                state.souls = Math.max(state.souls - 1, 0);
                state.lastHeal = tick;
            }
            state.health = health;
            state.absorption = absorption;
            state.lastSeen = tick;
        }
    }

    public void onPosition(PacketReceiveEvent event) {
        if (!active || !(event.getPacket() instanceof S08PacketPlayerPosLook)) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null) return;
        S08PacketPlayerPosLook packet = (S08PacketPlayerPosLook) event.getPacket();
        double x = packet.getX();
        double y = packet.getY();
        double z = packet.getZ();
        if (mc.thePlayer.getDistanceSq(x, y, z) < 4) return;
        double yaw = Math.toRadians(packet.getYaw());
        if (!located) {
            locateCenter(x, z, yaw);
            previousX = x;
            previousZ = z;
            previousYaw = yaw;
            if (!located) return;
        }
        double radius = radius(x - centerX, z - centerZ);
        for (int i = 0; i < RADII.length; i++) {
            if (Math.abs(RADII[i] - radius) <= 0.1) {
                floor = i;
                floorY = y;
                lastSpawn = spawnAt(x, y, z);
                return;
            }
        }
    }

    private void locateCenter(double x, double z, double yaw) {
        if (Double.isNaN(previousYaw) || Math.abs(Math.sin(yaw - previousYaw)) < 0.1) return;
        for (double previousRadius : RADII) {
            double candidateX = previousX - previousRadius * Math.sin(previousYaw);
            double candidateZ = previousZ + previousRadius * Math.cos(previousYaw);
            for (double radius : RADII) {
                if (Math.abs(candidateX - x + radius * Math.sin(yaw)) > 0.05) continue;
                if (Math.abs(candidateZ - z - radius * Math.cos(yaw)) > 0.05) continue;
                centerX = candidateX;
                centerZ = candidateZ;
                located = true;
                return;
            }
        }
    }

    private static double radius(double dx, double dz) {
        return Math.sqrt(dx * dx + dz * dz);
    }

    private int spawnAt(double x, double y, double z) {
        int currentFloor = floor;
        if (currentFloor < 0 || y != floorY) return -1;
        double dx = x - centerX;
        double dz = z - centerZ;
        if (Math.abs(radius(dx, dz) - RADII[currentFloor]) > 0.1) return -1;
        double index = Math.toDegrees(Math.atan2(dz, dx)) * 24 / 360;
        long nearest = Math.round(index);
        return Math.abs(index - nearest) > 0.02 ? -1 : (int) ((nearest + 24) % 24);
    }

    public void onTeleport(PacketReceiveEvent event) {
        if (!(event.getPacket() instanceof S18PacketEntityTeleport)) return;
        S18PacketEntityTeleport packet = (S18PacketEntityTeleport) event.getPacket();
        int spawn = spawnAt(packet.getX() / 32.0, packet.getY() / 32.0, packet.getZ() / 32.0);
        if (spawn >= 0) lastSpawn = spawn;
    }

    public void onRender(RenderWorldEvent event) {
        int currentFloor = floor;
        if (currentFloor < 0 || !showSpawns.get()) return;
        int spawn = lastSpawn;
        if (spawn < 0 || !nextOnly.get()) {
            for (int i = 0; i < 24; i++) drawSpawn(currentFloor, i, false);
            return;
        }
        drawSpawn(currentFloor, (spawn + 13) % 24, false);
        if (currentFloor < RADII.length - 1) drawSpawn(currentFloor, (spawn + 2) % 24, true);
    }

    private void drawSpawn(int currentFloor, int index, boolean death) {
        double radius = RADII[currentFloor];
        double angle = Math.toRadians(index * 360.0 / 24);
        double x = centerX + radius * Math.cos(angle);
        double z = centerZ + radius * Math.sin(angle);
        AxisAlignedBB box = new AxisAlignedBB(x - 0.5, floorY, z - 0.5, x + 0.5, floorY + 0.15, z + 0.5);
        WorldRenderUtils.fill(box, (death ? deathColor : spawnColor).get());
        WorldRenderUtils.outline(box, 1, (death ? deathOutline : outlineColor).get());
    }

    private static final class SoulCount {
        private int souls;
        private int floor = -1;
        private float health;
        private float absorption;
        private int lastSeen = -2;
        private int lastHeal = -5;
    }
}
