package opentera.util;

import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.network.play.server.S02PacketChat;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import opentera.pit.PitEnchantmentType;
import opentera.pit.PitEventType;
import opentera.pit.PitItemType;
import opentera.pit.PitMapFeature;
import opentera.pit.PitMapType;
import opentera.pit.PitMysticItem;

public class PitUtils {
    public static final int STASH_BUTTON_ID = 1_603_493_516;
    public static final String JUMP_POTION = "Potion Of Jump IV";
    public static final String PERMANENT_UPGRADES = "Permanent upgrades";
    public static final String[] DIRECTIONS = {"§f§l↑", "§f§l↗", "§f§l→", "§f§l↘", "§f§l↓", "§f§l↙", "§f§l←", "§f§l↖"};
    public static final Pattern KILL = Pattern.compile(
            "^(?:DOUBLE |TRIPLE |QUADRA |PENTA |MULTI )?KILL!?.*? on \\[[^]]*] (?<name>\\w{1,16}) (?:.*?\\+(?<xp>\\d+)XP \\+(?<gold>[\\d.]+)g)?");
    public static final Pattern ASSIST = Pattern.compile("^ASSIST! .+?\\+(?<xp>\\d+)XP \\+(?<gold>[\\d.]+)g");
    public static final Pattern DEATH = Pattern.compile("^DEATH! by \\[[^]]*] (?<name>\\w{1,16}) ");
    private static final Pattern HEALTH = Pattern.compile("^([a-zA-Z0-9_]{1,16}) ❤{10,16}(?: [0-9]+(?:\\.[0-9]{1,3})?HP)?$");
    private static final Pattern EVENT = Pattern.compile("^Event: (.+)$");
    private static final Pattern TEAM_COLOR = Pattern.compile("](§.)");
    private static final Pattern LEADING_SYMBOLS = Pattern.compile("^[^A-Za-z\\[]+");
    private static final String[] STREAKS = {"OVRDRV", "BEAST", "HERMIT", "HIGH", "MOON", "UBER"};

    public static String healthBarName(S02PacketChat packet) {
        if (packet.getType() != 2) return null;
        Matcher match = HEALTH.matcher(EnumChatFormatting.getTextWithoutFormattingCodes(
                packet.getChatComponent().getUnformattedText()));
        return match.matches() ? match.group(1) : null;
    }

    public static PitEventType currentEvent() {
        for (String line : HypixelUtils.scoreboardLines()) {
            Matcher match = EVENT.matcher(EnumChatFormatting.getTextWithoutFormattingCodes(line));
            if (match.find()) return PitEventType.fromLabel(match.group(1));
        }
        return null;
    }

    public static PitMapType currentMap() {
        WorldClient world = Minecraft.getMinecraft().theWorld;
        if (world == null) return null;
        for (PitMapType map : PitMapType.values()) {
            if (world.isBlockLoaded(map.getMarker(), false)
                    && world.getBlockState(map.getMarker()).getBlock() == map.getMarkerBlock()) return map;
        }
        return null;
    }

    public static int team(String name) {
        Matcher match = TEAM_COLOR.matcher(HypixelUtils.tabName(name));
        if (!match.find()) return 0;
        String color = match.group(1);
        if (color.equals(EnumChatFormatting.RED.toString())) return 1;
        if (color.equals(EnumChatFormatting.BLUE.toString())) return 2;
        return 0;
    }

    public static String distanceLabel(Entity entity) {
        if (inSpawn(entity)) return region(entity);
        return Math.round(entity.getDistanceToEntity(Minecraft.getMinecraft().getRenderViewEntity())) + "m";
    }

    public static String direction(Entity entity) {
        if (inSpawn(entity)) return "";
        Entity view = Minecraft.getMinecraft().getRenderViewEntity();
        double angle = Math.toDegrees(Math.atan2(entity.posZ - view.posZ, entity.posX - view.posX));
        double relative = MathHelper.wrapAngleTo180_double(angle - view.rotationYaw - 90.0);
        return DIRECTIONS[Math.floorMod((int) Math.round(relative / (360.0 / DIRECTIONS.length)), DIRECTIONS.length)];
    }

    public static String region(Entity entity) {
        if (insideSpawnRadius(entity)) return "§7SPAWN";
        PitMapType map = currentMap();
        return map == null ? "" : map.regionAt(entity.posX, entity.posY, entity.posZ);
    }

    public static int enchantmentLevel(EntityLivingBase entity, PitEnchantmentType type) {
        PitMysticItem item = PitMysticItem.fromItemStack(entity.getEquipmentInSlot(type.getItemType().getArmorSlot()));
        return item == null ? 0 : item.getEnchantmentLevel(type);
    }

    public static boolean hasEnchantment(EntityLivingBase entity, PitEnchantmentType type) {
        return enchantmentLevel(entity, type) > 0;
    }

    public static Predicate<ItemStack> enchanted(PitEnchantmentType type) {
        return stack -> {
            PitMysticItem item = PitMysticItem.fromItemStack(stack);
            return item != null && item.hasEnchantment(type);
        };
    }

    public static boolean wearsArmageddon(EntityLivingBase entity) {
        ItemStack boots = entity.getEquipmentInSlot(1);
        return boots != null && EnumChatFormatting.getTextWithoutFormattingCodes(boots.getDisplayName()).contains("Armageddon Boots");
    }

    public static boolean wearsGoldPants(EntityLivingBase entity) {
        ItemStack pants = entity.getEquipmentInSlot(2);
        return pants != null && pants.getItem() == Items.golden_leggings;
    }

    public static boolean hasStreakPrefix(String text) {
        String name = LEADING_SYMBOLS.matcher(text).replaceFirst("");
        for (String streak : STREAKS) {
            if (name.startsWith(streak)) return true;
        }
        return false;
    }

    public static boolean onStreak(EntityPlayer player) {
        return hasStreakPrefix(EnumChatFormatting.getTextWithoutFormattingCodes(HypixelUtils.tabName(player.getName())));
    }

    public static boolean onStreak(NetworkPlayerInfo info) {
        return hasStreakPrefix(EnumChatFormatting.getTextWithoutFormattingCodes(HypixelUtils.tabName(info)));
    }

    public static boolean wearsMaterial(EntityLivingBase player, String material) {
        for (int slot = 1; slot < 4; slot++) {
            ItemStack armor = player.getEquipmentInSlot(slot);
            if (armor != null && armor.getItem().getRegistryName().contains(material)) return true;
        }
        return false;
    }

    public static boolean hasMysticPantsOrDiamondChest(EntityLivingBase player) {
        PitMysticItem pants = PitMysticItem.fromItemStack(player.getEquipmentInSlot(PitItemType.PANTS.getArmorSlot()));
        if (pants != null && !pants.getEnchantments().isEmpty()) return true;
        ItemStack chest = player.getEquipmentInSlot(PitItemType.CHESTPLATE.getArmorSlot());
        return chest != null && chest.getItem() == Items.diamond_chestplate;
    }

    public static boolean missingArmor(EntityLivingBase player) {
        for (int slot = 1; slot < 4; slot++) {
            if (player.getEquipmentInSlot(slot) == null) return true;
        }
        return false;
    }

    public static boolean inSpawn(Entity entity) {
        if (insideSpawnRadius(entity)) return true;
        PitMapType map = currentMap();
        Vec3 pos = serverPosition(entity);
        for (PitMapFeature feature : PitMapFeature.values()) {
            if (feature.getMap() == map && feature.isSpawn() && feature.contains(pos.xCoord, pos.yCoord, pos.zCoord)) return true;
        }
        return false;
    }

    public static boolean insideSpawnRadius(Entity entity) {
        PitMapType map = currentMap();
        if (map == null) return false;
        Vec3 pos = serverPosition(entity);
        return pos.yCoord >= map.getSpawnY() - 1 && pos.yCoord <= map.getSpawnY() + 10
                && pos.xCoord * pos.xCoord + pos.zCoord * pos.zCoord < map.getSpawnRadius() * map.getSpawnRadius();
    }

    private static Vec3 serverPosition(Entity entity) {
        if (!(entity instanceof EntityOtherPlayerMP)) return entity.getPositionVector();
        return new Vec3(entity.serverPosX / 32.0, entity.serverPosY / 32.0, entity.serverPosZ / 32.0);
    }

    public static boolean isWeapon(ItemStack stack) {
        if (stack == null) return false;
        String id = stack.getItem().getRegistryName();
        return id.endsWith("_sword") || id.endsWith("_axe") || isCombatSpade(stack)
                || EnchantmentHelper.getEnchantmentLevel(Enchantment.knockback.effectId, stack) > 0;
    }

    public static boolean isCombatSpade(ItemStack stack) {
        return stack != null && EnumChatFormatting.getTextWithoutFormattingCodes(stack.getDisplayName()).equals("Combat Spade");
    }

    public static boolean isJumpPotion(ItemStack stack) {
        return stack != null && JUMP_POTION.equalsIgnoreCase(EnumChatFormatting.getTextWithoutFormattingCodes(stack.getDisplayName()).trim());
    }

    public static boolean isFreshMystic(ItemStack stack) {
        PitMysticItem item = PitMysticItem.fromItemStack(stack);
        return item != null && item.getType() != null && item.getTier() == 0;
    }
}
