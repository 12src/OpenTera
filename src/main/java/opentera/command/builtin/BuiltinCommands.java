package opentera.command.builtin;

import java.util.Arrays;
import java.util.function.BiConsumer;
import java.util.function.Supplier;
import opentera.command.CommandDetails;
import opentera.command.SubCommand;
import opentera.config.Config;
import opentera.config.ConfigStore;
import opentera.event.EventBus;
import opentera.game.chat.MessageLevel;
import opentera.module.macro.MacroAddCommand;
import opentera.module.macro.MacroEditCommand;
import opentera.module.macro.MacroListCommand;
import opentera.module.macro.MacroRemoveCommand;
import opentera.module.macro.Macros;
import opentera.module.pit.swap.ItemAddCommand;
import opentera.module.pit.swap.ItemEditCommand;
import opentera.module.pit.swap.ItemListCommand;
import opentera.module.pit.swap.ItemRemoveCommand;
import opentera.module.pit.swap.MacroSwap;
import opentera.module.profile.PlayerLists;
import opentera.module.profile.PlayerStats;
import opentera.module.profile.ProfileAddCommand;
import opentera.module.profile.ProfileClearCommand;
import opentera.module.profile.ProfileInfoCommand;
import opentera.module.profile.ProfileList;
import opentera.module.profile.ProfileListCommand;
import opentera.module.profile.ProfileRemoveCommand;
import opentera.module.profile.StatsCommand;

final class BuiltinCommands {
    private final Macros macros;
    private final MacroSwap swaps;
    private final PlayerLists lists;
    private final PlayerStats stats;
    private final Supplier<String> prefix;
    private final BiConsumer<MessageLevel, String> output;

    BuiltinCommands(Macros macros, MacroSwap swaps, PlayerLists lists, PlayerStats stats,
                    Supplier<String> prefix, BiConsumer<MessageLevel, String> output) {
        this.macros = macros;
        this.swaps = swaps;
        this.lists = lists;
        this.stats = stats;
        this.prefix = prefix;
        this.output = output;
    }

    private SubCommand group(CommandDetails... entries) {
        return new SubCommand(Arrays.asList(entries), prefix, output);
    }

    SubCommand build(EventBus events, Config config, ConfigStore store) {
        HelpCommand help = new HelpCommand();
        SubCommand root = group(
                new CommandDetails("bind", new BindCommand(output), "Binds a key to the module", "b"),
                new CommandDetails("config", configCommands(config, store), "Manages configs", "c"),
                new CommandDetails("enemy", profileCommands(lists.enemy), "Manages the enemy list", "e"),
                new CommandDetails("help", help, "Shows this help message", "h"),
                new CommandDetails("item", itemCommands(events), "Manages item binds", "i"),
                new CommandDetails("list", new ListCommand(output), "Lists all modules", "l"),
                new CommandDetails("macro", macroCommands(events), "Manages macros", "m"),
                new CommandDetails("module", new ModuleCommand(config, output), "Shows and sets a module's options", "mod"),
                new CommandDetails("stats", new StatsCommand(stats, output), "Shows your kills on and deaths to a player"),
                new CommandDetails("toggle", new ToggleCommand(output), "Toggles the module", "t"),
                new CommandDetails("truce", profileCommands(lists.truce), "Manages the truce list", "tr", "friend", "f"),
                new CommandDetails("watch", profileCommands(lists.watch), "Manages the watch list", "w")
        );
        help.setParent(root);
        return root;
    }

    private SubCommand configCommands(Config config, ConfigStore store) {
        return group(
                new CommandDetails("folder", new ConfigFolderCommand(output), "Opens the config folder", "f"),
                new CommandDetails("list", new ConfigListCommand(store, output), "Lists all configs", "l"),
                new CommandDetails("load", new ConfigLoadCommand(config, store, output), "Loads a config"),
                new CommandDetails("save", new ConfigSaveCommand(config, store, output), "Saves the current config", "s")
        );
    }

    private SubCommand itemCommands(EventBus events) {
        return group(
                new CommandDetails("add", new ItemAddCommand(swaps, output), "Binds the item you are holding to a key", "a"),
                new CommandDetails("edit", new ItemEditCommand(swaps, events), "Opens the item bind editor", "e"),
                new CommandDetails("list", new ItemListCommand(swaps, output), "Lists every item bind", "l"),
                new CommandDetails("remove", new ItemRemoveCommand(swaps, output), "Removes every item bound to a key", "r")
        );
    }

    private SubCommand macroCommands(EventBus events) {
        return group(
                new CommandDetails("add", new MacroAddCommand(macros, output), "Adds a line to the macro on a key", "a"),
                new CommandDetails("edit", new MacroEditCommand(macros, events), "Opens the macro editor", "e"),
                new CommandDetails("list", new MacroListCommand(macros, output), "Lists every macro", "l"),
                new CommandDetails("remove", new MacroRemoveCommand(macros, output), "Removes the macro on a key", "r")
        );
    }

    private SubCommand profileCommands(ProfileList profiles) {
        String name = profiles.getName();
        return group(
                new CommandDetails("add", new ProfileAddCommand(profiles, output),
                        "Adds a player to the " + name + " list", "a"),
                new CommandDetails("clear", new ProfileClearCommand(profiles, output),
                        "Removes every player from the " + name + " list", "c"),
                new CommandDetails("info", new ProfileInfoCommand(profiles, output),
                        "Shows what the " + name + " list holds on a player", "i"),
                new CommandDetails("list", new ProfileListCommand(profiles, output),
                        "Lists every player in the " + name + " list", "l"),
                new CommandDetails("remove", new ProfileRemoveCommand(profiles, output),
                        "Removes a player from the " + name + " list", "r")
        );
    }
}
