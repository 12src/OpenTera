package opentera.command.builtin;

import java.util.Arrays;
import java.util.function.BiConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.network.play.client.C01PacketChatMessage;
import opentera.command.CommandContext;
import opentera.command.CommandException;
import opentera.command.SubCommand;
import opentera.config.BooleanOption;
import opentera.config.Config;
import opentera.config.ConfigStore;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.config.StringOption;
import opentera.event.EventBus;
import opentera.event.network.PacketSendEvent;
import opentera.event.render.RenderChatEvent;
import opentera.game.chat.MessageLevel;
import opentera.game.chat.MessageUtils;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.Modules;
import opentera.module.macro.Macros;
import opentera.module.pit.swap.MacroSwap;
import opentera.module.profile.PlayerLists;
import opentera.module.profile.PlayerStats;
import opentera.render.GuiUtils;

public final class CommandDispatcher implements Module {
    private StringOption prefix;
    private BooleanOption outline;
    private SubCommand root;
    private final BuiltinCommands commands;
    private final BiConsumer<MessageLevel, String> output;

    public CommandDispatcher(Macros macros, MacroSwap swaps, PlayerLists lists, PlayerStats stats) {
        this(macros, swaps, lists, stats, MessageUtils::send);
    }

    private CommandDispatcher(Macros macros, MacroSwap swaps, PlayerLists lists, PlayerStats stats,
                              BiConsumer<MessageLevel, String> output) {
        this.output = output;
        commands = new BuiltinCommands(macros, swaps, lists, stats, this::getPrefix, output);
    }

    public CommandDispatcher(EventBus events, Config config, ConfigStore store, BiConsumer<MessageLevel, String> output) {
        this(new Macros(), new MacroSwap(), new PlayerLists(null), new PlayerStats(), output);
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
        register(module, EventBus.CLIENT, Modules.config(), Modules.store());
    }

    private void register(ModuleConfig module, EventBus events, Config config, ConfigStore store) {
        ModuleConfigGroup general = module.getOrCreateGroup("General");
        prefix = general.addString("Prefix", ".", "The prefix for commands");
        outline = general.addBoolean("Outline", true, "Outlines the chat box while a command is typed");

        root = commands.build(events, config, store);
        events.register(this, PacketSendEvent.class, this::onPacketSend);
        events.register(this, RenderChatEvent.class, this::onRenderChat);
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
