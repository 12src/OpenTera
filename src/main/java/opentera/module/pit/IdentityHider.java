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
import opentera.event.EventBus;
import opentera.event.gui.ChatLineEvent;
import opentera.event.gui.ExperienceEvent;
import opentera.event.gui.TabListEvent;
import opentera.event.player.CapeEvent;
import opentera.event.player.FormatNameEvent;
import opentera.event.player.SkinEvent;
import opentera.game.HypixelUtils;
import opentera.game.pit.PitEventType;
import opentera.game.pit.PitUtils;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ModuleToggle;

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
    private static final Pattern RANK = Pattern.compile("\\[(\\d{1,3})].+");
    private static final Pattern SERVER = Pattern.compile("[0-9]{2}/[0-9]{2}/[0-9]{2}  M.+");
    private static final Pattern PRESTIGE = Pattern.compile("Prestige: [IVXL]+");
    private static final Pattern LEVEL = Pattern.compile("Level: \\[[1-9][0-9]{0,2}]");
    private static final Pattern XP = Pattern.compile("(Needed )?XP: [\\d,]+|(MAXED)");
    private static final Pattern GOLD = Pattern.compile("Gold: ([\\d,.]+)g");
    private static final int[] ROMAN_VALUES = {50, 40, 10, 9, 5, 4, 1};
    private static final String[] ROMAN_SYMBOLS = {"L", "XL", "X", "IX", "V", "IV", "I"};
    private static final String[] LEVEL_COLORS = {"7", "9", "3", "2", "a", "e", "6§l",
            "c§l", "4§l", "5§l", "d§l", "f§l", "b§l"};
    private static final String PRESTIGE_COLORS = "7" + "9999" + "eeeee" + "66666" + "ccccc" + "55555"
            + "ddddd" + "fffff" + "bbbbb" + "11111" + "000" + "44" + "8";
    private static final Pattern PLAYER_PREFIX = Pattern.compile(
            "(?:\\[\\d{1,3}]|\\[.]|OVRDRV|BEAST|HERMIT|HIGH|MOON|UBER\\d{3}).+");
    private static final String PREFIX_CHARS = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789_[]+-§✬ ";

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
        ModuleToggle.register(config, false, 0, this::enable, this::disable);
    }

    private void enable() {
        EventBus.CLIENT.register(this, CapeEvent.class, this::cape);
        EventBus.CLIENT.register(this, ChatLineEvent.class, this::chat);
        EventBus.CLIENT.register(this, ExperienceEvent.class, this::experience);
        EventBus.CLIENT.register(this, FormatNameEvent.class, this::format);
        EventBus.CLIENT.register(this, SkinEvent.class, this::skin);
        EventBus.CLIENT.register(this, TabListEvent.class, this::tab);
    }

    private void disable() {
        EventBus.CLIENT.unregister(this);
    }

    private String roman() {
        int value = prestige.get();
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < ROMAN_VALUES.length; i++) {
            while (value >= ROMAN_VALUES[i]) {
                result.append(ROMAN_SYMBOLS[i]);
                value -= ROMAN_VALUES[i];
            }
        }
        return result.toString();
    }

    private String rank(String text, boolean withPrestige) {
        if (spoofPrestige.get()) {
            String color = "§" + PRESTIGE_COLORS.charAt(prestige.get());
            text = text.replaceFirst("\\[", color + "[").replaceFirst("]", color + "]");
            if (withPrestige) text = text.replaceFirst("\\[.+?-", color + "[§e" + roman() + color + "-");
        }
        if (!spoofLevel.get()) return text;
        String number = "§" + LEVEL_COLORS[level.get() / 10] + level.get();
        return withPrestige ? text.replaceFirst("-.+?(§.])", "-" + number + "$1")
                : text.replaceFirst("\\[.+(§.])", "[" + number + "$1");
    }

    private static String chatPrefix(String text, String local) {
        int end = text.indexOf(local);
        boolean rankStart = false;
        for (int i = end - 1; i >= 0; i--) {
            char c = text.charAt(i);
            if (PREFIX_CHARS.indexOf(c) < 0) break;
            if (c == '§' || i > 0 && text.charAt(i - 1) == '§') continue;
            if (c == '[' && rankStart && !text.startsWith("[VIP", i)) return text.substring(i, end);
            rankStart = "0123456789IVXL".indexOf(c) >= 0;
        }
        return null;
    }

    private String replaceName(String text) {
        return spoofName.get() ? text.replace(mc.thePlayer.getName(), name.get()) : text;
    }

    private void format(FormatNameEvent event) {
        if (mc.thePlayer == null || !HypixelUtils.isInPit()) return;
        String text = event.getName().replaceAll("[^\\x00-\\x7F§]", "");
        String clean = EnumChatFormatting.getTextWithoutFormattingCodes(text);
        if ((spoofName.get() || spoofLevel.get() || spoofPrestige.get())
                && clean.contains(mc.thePlayer.getName()) && PLAYER_PREFIX.matcher(clean).find()) {
            if (PitUtils.currentEvent() == PitEventType.SQUADS) return;
            event.setName(replaceName(rank(text, false)));
        } else if ((spoofDate.get() || spoofInstance.get()) && SERVER.matcher(clean).find()) {
            String[] parts = clean.split("  ");
            if (parts.length != 2) return;
            if (spoofDate.get()) parts[0] = date.get();
            if (spoofInstance.get()) parts[1] = instance.get();
            event.setName("§7" + parts[0] + "  §8" + parts[1]);
        } else if (spoofPrestige.get() && PRESTIGE.matcher(clean).find()) {
            event.setName("Prestige: §e" + roman());
        } else if ((spoofLevel.get() || spoofPrestige.get()) && LEVEL.matcher(clean).find()) {
            event.setName(rank(text, false));
        } else if (spoofLevel.get() && XP.matcher(clean).find()) {
            event.setName(level.get() == 120 ? "XP: §bMAXED!" : "Needed XP: §b1,337");
        } else if (goldOffset.get() != 0) {
            Matcher gold = GOLD.matcher(clean);
            if (!gold.find()) return;
            String[] parts = gold.group(1).split("\\.");
            int value = Integer.parseInt(parts[0].replace(",", "")) + goldOffset.get();
            String fraction = parts.length > 1 ? "." + parts[1] : "";
            event.setName("Gold: §6" + String.format(Locale.ROOT, "%,d", value) + fraction + "g");
        }
    }

    private void chat(ChatLineEvent event) {
        if (mc.thePlayer == null || !HypixelUtils.isInPit()) return;
        String text = event.getText();
        String prefix = chatPrefix(text, mc.thePlayer.getName());
        if (prefix != null) {
            boolean withPrestige = prefix.contains("I") || prefix.contains("V") || prefix.contains("X") || prefix.contains("L");
            text = text.replace(prefix, rank(prefix, withPrestige));
        }
        event.setText(replaceName(text));
    }

    private void experience(ExperienceEvent event) {
        if (!spoofLevel.get() || !HypixelUtils.isInPit()) return;
        int displayed = level.get();
        event.setLevel(displayed);
        event.setProgress(displayed == 120 ? 1 : displayed == 119 ? 0 : 0.9f);
    }

    private boolean local(NetworkPlayerInfo info) {
        return mc.thePlayer != null && mc.thePlayer.getName().equals(info.getGameProfile().getName());
    }

    private void skin(SkinEvent event) {
        if (hideSkin.get() && local(event.getInfo())) {
            event.setSkin(DefaultPlayerSkin.getDefaultSkin(event.getInfo().getGameProfile().getId()));
        }
    }

    private void cape(CapeEvent event) {
        if (hideCape.get() && local(event.getInfo())) event.setCape(null);
    }

    private static int tabLevel(NetworkPlayerInfo info) {
        Matcher match = RANK.matcher(EnumChatFormatting.getTextWithoutFormattingCodes(HypixelUtils.tabName(info)));
        return match.find() ? Integer.parseInt(match.group(1)) : 1000;
    }

    private void tab(TabListEvent event) {
        if (!spoofLevel.get() || !HypixelUtils.isInPit() || PitUtils.currentEvent() == PitEventType.SQUADS) return;
        List<NetworkPlayerInfo> sorted = new ArrayList<>(event.getEntries());
        sorted.sort(Comparator.comparingInt(IdentityHider::tabLevel).reversed());
        event.setEntries(sorted);
    }
}
