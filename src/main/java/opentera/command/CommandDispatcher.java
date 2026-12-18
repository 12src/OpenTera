package opentera.command;

import java.util.Arrays;
import java.util.function.BiConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.network.play.client.C01PacketChatMessage;
import opentera.config.BooleanOption;
import opentera.config.Config;
import opentera.config.ConfigStore;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.config.StringOption;
import opentera.event.EventBus;
import opentera.event.PacketSendEvent;
import opentera.event.RenderChatEvent;
import opentera.module.Category;
import opentera.module.MacroSwap;
import opentera.module.Macros;
import opentera.module.Module;
import opentera.module.PlayerStats;
import opentera.module.ProfileList;
import opentera.util.GuiUtils;
import opentera.util.MessageLevel;
import opentera.util.MessageUtils;
import opentera.util.ModuleUtils;

public final class CommandDispatcher implements Module {
    private StringOption prefix;
    private BooleanOption outline;
    private SubCommand root;
    private final Macros macros;
    private final MacroSwap swaps;
    private final ProfileList enemy;
    private final ProfileList truce;
    private final ProfileList watch;
    private final PlayerStats stats;
    private final BiConsumer<MessageLevel, String> output;

    public CommandDispatcher() {
        this(new Macros());
    }

    public CommandDispatcher(Macros macros) {
        this(macros, ProfileList.enemy(), ProfileList.truce(), ProfileList.watch(), new PlayerStats());
    }

    public CommandDispatcher(Macros macros, ProfileList enemy, ProfileList truce, ProfileList watch, PlayerStats stats) {
        this(macros, new MacroSwap(), enemy, truce, watch, stats);
    }

    public CommandDispatcher(Macros macros, MacroSwap swaps, ProfileList enemy, ProfileList truce, ProfileList watch,
                             PlayerStats stats) {
        this(macros, swaps, enemy, truce, watch, stats, MessageUtils::send);
    }

    private CommandDispatcher(Macros macros, MacroSwap swaps, ProfileList enemy, ProfileList truce, ProfileList watch,
                              PlayerStats stats,
                              BiConsumer<MessageLevel, String> output) {
        this.macros = macros;
        this.swaps = swaps;
        this.enemy = enemy;
        this.truce = truce;
        this.watch = watch;
        this.stats = stats;
        this.output = output;
    }

    public CommandDispatcher(EventBus events, Config config, ConfigStore store) {
        this(events, config, store, MessageUtils::send);
    }

    public CommandDispatcher(EventBus events, Config config, ConfigStore store, BiConsumer<MessageLevel, String> output) {
        this(new Macros(), new MacroSwap(), ProfileList.enemy(), ProfileList.truce(), ProfileList.watch(),
                new PlayerStats(), output);
        register(config.getOrCreateModule(getName()), events, config, store);
    }

    @Override
    public String getName() {
        return "Commands";
    }

    @Override
    public Category getCategory() {
        return Category.CLIENT;
    }

    @Override
    public String getDescription() {
        return "Runs client commands typed in chat behind a prefix";
    }

    @Override
    public void init(ModuleConfig module) {
        register(module, ModuleUtils.events(), ModuleUtils.config(), ModuleUtils.store());
    }

    private void register(ModuleConfig module, EventBus events, Config config, ConfigStore store) {
        ModuleConfigGroup general = module.getOrCreateGroup("General");
        prefix = general.addString("Prefix", ".", "The prefix for commands");
        outline = general.addBoolean("Outline", true, "Outlines the chat box while a command is typed");

        SubCommand configs = new SubCommand(Arrays.asList(
                new CommandDetails("folder", new ConfigFolderCommand(output), "Opens the config folder", new String[] {"f"}),
                new CommandDetails("list", new ConfigListCommand(store, output), "Lists all configs", new String[] {"l"}),
                new CommandDetails("load", new ConfigLoadCommand(config, store, output), "Loads a config", new String[0]),
                new CommandDetails("save", new ConfigSaveCommand(config, store, output), "Saves the current config", new String[] {"s"})
        ), prefix::get, output);

        SubCommand itemCommands = new SubCommand(Arrays.asList(
                new CommandDetails("add", new ItemAddCommand(swaps, output), "Binds the item you are holding to a key", new String[] {"a"}),
                new CommandDetails("edit", new ItemEditCommand(swaps, events), "Opens the item bind editor", new String[] {"e"}),
                new CommandDetails("list", new ItemListCommand(swaps, output), "Lists every item bind", new String[] {"l"}),
                new CommandDetails("remove", new ItemRemoveCommand(swaps, output), "Removes every item bound to a key", new String[] {"r"})
        ), prefix::get, output);

        SubCommand macroCommands = new SubCommand(Arrays.asList(
                new CommandDetails("add", new MacroAddCommand(macros, output), "Adds a line to the macro on a key", new String[] {"a"}),
                new CommandDetails("edit", new MacroEditCommand(macros, events), "Opens the macro editor", new String[] {"e"}),
                new CommandDetails("list", new MacroListCommand(macros, output), "Lists every macro", new String[] {"l"}),
                new CommandDetails("remove", new MacroRemoveCommand(macros, output), "Removes the macro on a key", new String[] {"r"})
        ), prefix::get, output);

        HelpCommand help = new HelpCommand();
        root = new SubCommand(Arrays.asList(
                new CommandDetails("bind", new BindCommand(output), "Binds a key to the module", new String[] {"b"}),
                new CommandDetails("config", configs, "Manages configs", new String[] {"c"}),
                new CommandDetails("enemy", profileCommands(enemy), "Manages the enemy list", new String[] {"e"}),
                new CommandDetails("help", help, "Shows this help message", new String[] {"h"}),
                new CommandDetails("item", itemCommands, "Manages item binds", new String[] {"i"}),
                new CommandDetails("list", new ListCommand(output), "Lists all modules", new String[] {"l"}),
                new CommandDetails("macro", macroCommands, "Manages macros", new String[] {"m"}),
                new CommandDetails("module", new ModuleCommand(config, output), "Shows and sets a module's options", new String[] {"mod"}),
                new CommandDetails("stats", new StatsCommand(stats, output), "Shows your kills on and deaths to a player", new String[0]),
                new CommandDetails("toggle", new ToggleCommand(output), "Toggles the module", new String[] {"t"}),
                new CommandDetails("truce", profileCommands(truce), "Manages the truce list", new String[] {"tr", "friend", "f"}),
                new CommandDetails("watch", profileCommands(watch), "Manages the watch list", new String[] {"w"})
        ), prefix::get, output);
        help.setParent(root);
        events.register(this, PacketSendEvent.class, this::onPacketSend);
        events.register(this, RenderChatEvent.class, this::onRenderChat);
    }

    private SubCommand profileCommands(ProfileList profiles) {
        String name = profiles.getName();
        return new SubCommand(Arrays.asList(
                new CommandDetails("add", new ProfileAddCommand(profiles, output),
                        "Adds a player to the " + name + " list", new String[] {"a"}),
                new CommandDetails("clear", new ProfileClearCommand(profiles, output),
                        "Removes every player from the " + name + " list", new String[] {"c"}),
                new CommandDetails("info", new ProfileInfoCommand(profiles, output),
                        "Shows what the " + name + " list holds on a player", new String[] {"i"}),
                new CommandDetails("list", new ProfileListCommand(profiles, output),
                        "Lists every player in the " + name + " list", new String[] {"l"}),
                new CommandDetails("remove", new ProfileRemoveCommand(profiles, output),
                        "Removes a player from the " + name + " list", new String[] {"r"})
        ), prefix::get, output);
    }

    public String getPrefix() {
        return prefix.get();
    }

    public void onRenderChat(RenderChatEvent event) {
        if (!outline.get()) return;
        String start = getPrefix();
        if (start.isEmpty() || !event.getInput().startsWith(start)) return;
        ScaledResolution size = new ScaledResolution(Minecraft.getMinecraft());
        float hue = System.currentTimeMillis() % 2500 / 2500f;
        GuiUtils.rainbowStroke(2, size.getScaledHeight() - 14, size.getScaledWidth() - 4, 12, 0, 1, hue, 255);
    }

    public void onPacketSend(PacketSendEvent event) {
        if (!(event.getPacket() instanceof C01PacketChatMessage)) return;
        C01PacketChatMessage packet = (C01PacketChatMessage) event.getPacket();
        String start = getPrefix();
        if (start.isEmpty()) return;
        String message = packet.getMessage();
        if (!message.startsWith(start)) return;

        event.setCancelled(true);
        String[] words = message.substring(start.length()).trim().split("\\s+");
        try {
            root.run(new CommandContext("", Arrays.asList(words)));
        } catch (CommandException failure) {
            output.accept(MessageLevel.ERROR, failure.getMessage());
        }
    }
}
