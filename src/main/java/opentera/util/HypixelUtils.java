package opentera.util;

import com.mojang.authlib.GameProfile;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.scoreboard.ScoreObjective;
import net.minecraft.scoreboard.ScorePlayerTeam;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;
import opentera.mixin.AccessorNetHandlerPlayClient;
import opentera.pit.PlayerProfile;

public class HypixelUtils {
    private static final Pattern SIDEBAR_SYMBOLS = Pattern.compile("[^\\x00-\\x7F§]");
    private static final Pattern PREFIX = Pattern.compile("(?:\\s|§.|\\[[^]]*]|[^\\x00-\\x7F])*");
    private static List<EntityOtherPlayerMP> cachedPlayers;
    private static int cachedTick;
    private static final Pattern GOLD = Pattern.compile("\\d+g$");

    public static boolean isInPit() {
        WorldClient world = Minecraft.getMinecraft().theWorld;
        if (world == null) return false;
        ScoreObjective sidebar = world.getScoreboard().getObjectiveInDisplaySlot(1);
        return sidebar != null && EnumChatFormatting.getTextWithoutFormattingCodes(sidebar.getDisplayName())
                .equals("THE HYPIXEL PIT");
    }

    public static NetworkPlayerInfo playerInfo(UUID uuid) {
        NetHandlerPlayClient handler = Minecraft.getMinecraft().getNetHandler();
        if (handler == null) return null;
        return (NetworkPlayerInfo) ((AccessorNetHandlerPlayClient) handler).getPlayerInfoMap().get(uuid);
    }

    public static String tabName(NetworkPlayerInfo info) {
        IChatComponent display = info.getDisplayName();
        String name = display == null ? ScorePlayerTeam.formatPlayerName(info.getPlayerTeam(), info.getGameProfile().getName())
                : display.getFormattedText();
        return GOLD.matcher(name).replaceAll("");
    }

    public static List<String> scoreboardLines() {
        WorldClient world = Minecraft.getMinecraft().theWorld;
        if (world == null) return Collections.emptyList();
        Scoreboard board = world.getScoreboard();
        ScoreObjective sidebar = board.getObjectiveInDisplaySlot(1);
        if (sidebar == null) return Collections.emptyList();
        return board.getSortedScores(sidebar).stream()
                .map(score -> ScorePlayerTeam.formatPlayerName(board.getPlayersTeam(score.getPlayerName()), score.getPlayerName()))
                .map(line -> SIDEBAR_SYMBOLS.matcher(line).replaceAll(""))
                .collect(Collectors.toList());
    }

    public static boolean isSyntheticId(UUID id) {
        return id.version() != 4 || id.variant() != 2;
    }

    public static boolean isPlayer(EntityOtherPlayerMP player) {
        if (player == null || player.isDead) return false;
        NetworkPlayerInfo info = playerInfo(player.getUniqueID());
        if (info == null || !isPlayer(info)) return false;
        String name = ScorePlayerTeam.formatPlayerName(player.getTeam(), player.getName());
        if (EnumChatFormatting.getTextWithoutFormattingCodes(name).startsWith("[NPC]")) return false;
        if (player.maxHurtTime != 0) return true;
        if (Math.abs(player.getHealth() - 20.0F) < 1.0E-4F) {
            if (name.length() == 10 && name.charAt(0) != '§') return false;
            return name.length() != 12 || !player.isPlayerSleeping() || name.charAt(0) != '§';
        }
        return !player.isInvisible() || !name.startsWith("§c");
    }

    public static List<EntityOtherPlayerMP> players() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null) return Collections.emptyList();
        int tick = mc.ingameGUI.getUpdateCounter();
        if (cachedPlayers == null || cachedTick != tick) {
            cachedPlayers = Collections.unmodifiableList(mc.theWorld.getEntities(EntityOtherPlayerMP.class, HypixelUtils::isPlayer));
            cachedTick = tick;
        }
        return cachedPlayers;
    }

    public static void clearPlayerCache() {
        cachedPlayers = null;
    }

    public static boolean isPlayer(NetworkPlayerInfo info) {
        String name = info.getGameProfile().getName();
        if (name.isEmpty() || name.length() > 16 || name.contains(" ") || name.contains("§")) return false;
        if (!isInPit()) return true;
        String display = EnumChatFormatting.getTextWithoutFormattingCodes(tabName(info));
        return !display.equals(name) && (display.contains("[") || PitUtils.hasStreakPrefix(display));
    }

    public static List<NetworkPlayerInfo> filterDuplicates(Collection<NetworkPlayerInfo> entries) {
        Set<String> aliases = new HashSet<>();
        for (NetworkPlayerInfo info : entries) {
            if (isSyntheticId(info.getGameProfile().getId())) aliases.add(tabName(info));
        }
        List<NetworkPlayerInfo> result = new ArrayList<>();
        for (NetworkPlayerInfo info : entries) {
            if (isSyntheticId(info.getGameProfile().getId()) || !aliases.contains(tabName(info))) result.add(info);
        }
        return result;
    }

    public static List<NetworkPlayerInfo> tabPlayers() {
        Minecraft mc = Minecraft.getMinecraft();
        UUID localId = mc.thePlayer == null ? null : mc.thePlayer.getUniqueID();
        return filterDuplicates(tabEntries()).stream()
                .filter(info -> !info.getGameProfile().getId().equals(localId) && isPlayer(info))
                .collect(Collectors.toList());
    }

    public static Map<UUID, EntityOtherPlayerMP> playersById() {
        Map<UUID, EntityOtherPlayerMP> result = new HashMap<>();
        for (EntityOtherPlayerMP player : players()) result.put(player.getUniqueID(), player);
        return result;
    }

    public static String tabName(String name) {
        NetworkPlayerInfo info = playerInfo(name);
        return info == null ? name : tabName(info);
    }

    private static int skipPrefix(String text, int start) {
        Matcher matcher = PREFIX.matcher(text);
        return matcher.find(start) ? matcher.end() : start;
    }

    public static String formattingAt(String text, int end) {
        StringBuilder codes = new StringBuilder();
        for (int i = 0; i + 1 < end; i++) {
            if (text.charAt(i) != '§') continue;
            char code = Character.toLowerCase(text.charAt(i + 1));
            boolean style = "klmno".indexOf(code) >= 0;
            if (!style && "0123456789abcdef".indexOf(code) < 0 && code != 'r') continue;
            if (!style) codes.setLength(0);
            if (code != 'r') codes.append('§').append(code);
            i++;
        }
        return codes.toString();
    }

    public static String shortTabName(String text) {
        int start = skipPrefix(text, 0);
        String prefix = "";
        if (PitUtils.hasStreakPrefix(EnumChatFormatting.getTextWithoutFormattingCodes(text.substring(start)))) {
            int space = text.indexOf(' ', start);
            if (space >= 0) {
                prefix = formattingAt(text, start) + text.charAt(start) + " ";
                start = skipPrefix(text, space);
            }
        }
        return prefix + formattingAt(text, start) + text.substring(start);
    }

    @SuppressWarnings("unchecked")
    public static Collection<NetworkPlayerInfo> tabEntries() {
        NetHandlerPlayClient handler = Minecraft.getMinecraft().getNetHandler();
        if (handler == null) return Collections.emptyList();
        return ((AccessorNetHandlerPlayClient) handler).getPlayerInfoMap().values();
    }

    public static NetworkPlayerInfo playerInfo(String name) {
        NetworkPlayerInfo fallback = null;
        for (NetworkPlayerInfo info : tabEntries()) {
            GameProfile profile = info.getGameProfile();
            if (!profile.getName().equalsIgnoreCase(name)) continue;
            if (!isSyntheticId(profile.getId())) return info;
            fallback = info;
        }
        return fallback;
    }

    public static PlayerProfile profile(String name) {
        NetworkPlayerInfo info = playerInfo(name);
        if (info == null || isSyntheticId(info.getGameProfile().getId())) {
            return new PlayerProfile(null, name, name, null);
        }
        GameProfile profile = info.getGameProfile();
        return new PlayerProfile(profile.getId(), profile.getName(), tabName(info), null);
    }
}
