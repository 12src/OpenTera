package opentera.module.pit;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.util.EnumChatFormatting;
import opentera.config.BooleanOption;
import opentera.config.IntOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.config.StringOption;
import opentera.event.CapeEvent;
import opentera.event.ChatLineEvent;
import opentera.event.ExperienceEvent;
import opentera.event.FormatNameEvent;
import opentera.event.SkinEvent;
import opentera.event.TabListEvent;
import opentera.module.Category;
import opentera.module.Module;
import opentera.pit.PitEventType;
import opentera.util.HypixelUtils;
import opentera.util.ModuleUtils;
import opentera.util.PitUtils;

public final class IdentityHider implements Module {
    private final Minecraft mc = Minecraft.getMinecraft();
    private BooleanOption spoofName;
    private StringOption name;
    private BooleanOption spoofPrestige;
    private IntOption prestige;
    private BooleanOption spoofLevel;
    private IntOption level;
    private BooleanOption spoofDate;
    private StringOption date;
    private BooleanOption spoofInstance;
    private StringOption instance;
    private IntOption goldOffset;
    private BooleanOption hideSkin;
    private BooleanOption hideCape;
    private static final Pattern RANK = Pattern.compile("\\[(?:[IVXL]+-)?(\\d{1,3})]");
    private static final Pattern GOLD = Pattern.compile("Gold: ([\\d,]+)(\\.\\d+)?g");
    private static final String[] LEVEL_COLORS = {"7", "9", "3", "2", "a", "e", "6§l",
            "c§l", "4§l", "5§l", "d§l", "f§l", "b§l"};
    private static final String PRESTIGE_COLORS = "7" + "9999" + "eeeee" + "66666" + "ccccc" + "55555"
            + "ddddd" + "fffff" + "bbbbb" + "11111" + "000" + "44" + "8";
    private static final Pattern FORMATTED_RANK = Pattern.compile(
            "\\[((?:§.)*[IVXL]+(?:§.)*-)?((?:§.)*\\d{1,3})((?:§.)*)]");

    @Override
    public String getName() {
        return "IdentityHider";
    }

    @Override
    public Category getCategory() {
        return Category.PIT;
    }

    @Override
    public String getDescription() {
        return "Spoofs your name, level, prestige, gold and server on the scoreboard, in chat and above your head, and hides your skin and cape";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleConfigGroup nameGroup = config.getOrCreateGroup("Name");
        spoofName = nameGroup.addBoolean("Spoof Name", false,
                "Whether your name is replaced on the scoreboard, in chat and above your head");
        name = nameGroup.addString("Name", "Notch",
                "Name drawn in place of yours");
        ModuleConfigGroup levelGroup = config.getOrCreateGroup("Level");
        spoofPrestige = levelGroup.addBoolean("Spoof Prestige", false,
                "Whether your prestige is replaced on the scoreboard, in chat and above your head");
        prestige = levelGroup.addInt("Prestige", 50, 1, 50, "",
                "Prestige drawn in place of yours");
        spoofLevel = levelGroup.addBoolean("Spoof Level", false,
                "Whether your level is replaced on the scoreboard, in chat, above your head and in the XP bar, with the tab list re-sorted to match");
        level = levelGroup.addInt("Level", 120, 1, 120, "",
                "Level drawn in place of yours");
        ModuleConfigGroup server = config.getOrCreateGroup("Server");
        spoofDate = server.addBoolean("Spoof Date", false,
                "Whether the date on the scoreboard is replaced");
        date = server.addString("Date", "01/01/25",
                "Date drawn in place of the real one");
        spoofInstance = server.addBoolean("Spoof Instance", false,
                "Whether the server instance on the scoreboard is replaced");
        instance = server.addString("Instance", "M1D",
                "Instance drawn in place of the real one");
        ModuleConfigGroup gold = config.getOrCreateGroup("Gold");
        goldOffset = gold.addInt("Gold Offset", 0, 0, 10000000, "g",
                "Gold added to the amount on the scoreboard");
        ModuleConfigGroup textures = config.getOrCreateGroup("Textures");
        hideSkin = textures.addBoolean("Hide Skin", false,
                "Whether your skin is drawn as the default one");
        hideCape = textures.addBoolean("Hide Cape", false,
                "Whether your cape is hidden");
        ModuleUtils.init(config, false, 0, this::enable, this::disable);
    }

    private void enable() {
        ModuleUtils.events().register(this, CapeEvent.class, this::cape);
        ModuleUtils.events().register(this, ChatLineEvent.class, this::chat);
        ModuleUtils.events().register(this, ExperienceEvent.class, this::experience);
        ModuleUtils.events().register(this, FormatNameEvent.class, this::format);
        ModuleUtils.events().register(this, SkinEvent.class, this::skin);
        ModuleUtils.events().register(this, TabListEvent.class, this::tab);
    }

    private void disable() {
        ModuleUtils.events().unregister(this);
    }

    private String roman() {
        int value = prestige.get();
        int[] amounts = {50, 40, 10, 9, 5, 4, 1};
        String[] symbols = {"L", "XL", "X", "IX", "V", "IV", "I"};
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < amounts.length; i++) {
            while (value >= amounts[i]) {
                result.append(symbols[i]);
                value -= amounts[i];
            }
        }
        return result.toString();
    }

    private String rank(String text) {
        Matcher rank = FORMATTED_RANK.matcher(text);
        if (!rank.find()) return text;
        String color = spoofPrestige.get() ? "§" + PRESTIGE_COLORS.charAt(prestige.get()) : "";
        String numeral = rank.group(1);
        if (numeral == null) numeral = "";
        else if (spoofPrestige.get()) numeral = "§e" + roman() + color + "-";
        String number = spoofLevel.get() ? "§" + LEVEL_COLORS[level.get() / 10] + level.get() : rank.group(2);
        String closing = spoofPrestige.get() ? color : rank.group(3);
        return text.substring(0, rank.start()) + color + "[" + numeral + number + closing + "]" + text.substring(rank.end());
    }

    private static int localNameIndex(String text, String local) {
        for (int start = text.indexOf(local); start >= 0; start = text.indexOf(local, start + 1)) {
            int end = start + local.length();
            if (start > 0 && Character.isJavaIdentifierPart(text.charAt(start - 1))
                    && !(start >= 2 && text.charAt(start - 2) == '§')) continue;
            if (end == text.length() || !Character.isJavaIdentifierPart(text.charAt(end))) return start;
        }
        return -1;
    }

    private String replacePlayer(String text) {
        String local = mc.thePlayer.getName();
        int start = localNameIndex(text, local);
        if (start < 0) return text;
        String prefix = text.substring(0, start);
        int bracket = prefix.lastIndexOf('[');
        if (bracket >= 0 && prefix.substring(bracket).matches("\\[[^]]+] (?:§.)*")) {
            prefix = prefix.substring(0, bracket) + rank(prefix.substring(bracket));
        }
        return prefix + (spoofName.get() ? name.get() : local) + text.substring(start + local.length());
    }

    private void format(FormatNameEvent event) {
        if (mc.thePlayer == null || !HypixelUtils.isInPit()) return;
        String text = event.getName();
        String clean = EnumChatFormatting.getTextWithoutFormattingCodes(text.replaceAll("[^\\x00-\\x7F§]", ""));
        if (clean.contains(mc.thePlayer.getName())) {
            event.setName(replacePlayer(text));
        } else if ((spoofDate.get() || spoofInstance.get()) && clean.matches("\\d{2}/\\d{2}/\\d{2}  M.+")) {
            String[] parts = clean.split("  ", 2);
            event.setName("§7" + (spoofDate.get() ? date.get() : parts[0]) + "  §8" + (spoofInstance.get() ? instance.get() : parts[1]));
        } else if (spoofPrestige.get() && clean.startsWith("Prestige: ")) {
            event.setName("Prestige: §e" + roman());
        } else if (clean.startsWith("Level: [")) {
            event.setName(rank(text));
        } else if (spoofLevel.get() && (clean.startsWith("Needed XP: ") || clean.startsWith("XP: "))) {
            event.setName(level.get() == 120 ? "XP: §bMAXED!" : "Needed XP: §b1,337");
        } else if (goldOffset.get() != 0) {
            Matcher gold = GOLD.matcher(clean);
            if (!gold.find()) return;
            String whole = gold.group(1).replace(",", "");
            if (whole.length() > 16) return;
            long value = Long.parseLong(whole) + goldOffset.get();
            event.setName("Gold: §6" + String.format(Locale.ROOT, "%,d", value)
                    + (gold.group(2) == null ? "" : gold.group(2)) + "g");
        }
    }

    private void chat(ChatLineEvent event) {
        if (mc.thePlayer != null && HypixelUtils.isInPit()) event.setText(replacePlayer(event.getText()));
    }

    private void experience(ExperienceEvent event) {
        if (!spoofLevel.get() || !HypixelUtils.isInPit()) return;
        event.setLevel(level.get());
        if (level.get() == 120) event.setProgress(1);
        else if (level.get() == 119) event.setProgress(0.9f);
    }

    private boolean local(NetworkPlayerInfo info) {
        return mc.thePlayer != null && info.getGameProfile().getName().equals(mc.thePlayer.getName());
    }

    private void skin(SkinEvent event) {
        if (hideSkin.get() && local(event.getInfo())) {
            event.setSkin(DefaultPlayerSkin.getDefaultSkin(event.getInfo().getGameProfile().getId()));
        }
    }

    private void cape(CapeEvent event) {
        if (hideCape.get() && local(event.getInfo())) event.setCape(null);
    }

    private int tabLevel(NetworkPlayerInfo info) {
        if (local(info)) return level.get();
        Matcher match = RANK.matcher(EnumChatFormatting.getTextWithoutFormattingCodes(HypixelUtils.tabName(info)));
        return match.find() ? Integer.parseInt(match.group(1)) : 1000;
    }

    private void tab(TabListEvent event) {
        if (!spoofLevel.get() || !HypixelUtils.isInPit() || PitUtils.currentEvent() == PitEventType.SQUADS) return;
        List<NetworkPlayerInfo> sorted = new ArrayList<>(event.getEntries());
        sorted.sort(Comparator.comparingInt(this::tabLevel).reversed());
        event.setEntries(sorted);
    }
}
