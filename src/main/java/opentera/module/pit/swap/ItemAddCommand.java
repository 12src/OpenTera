package opentera.module.pit.swap;

import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.function.BiConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import opentera.command.ClientCommand;
import opentera.command.CommandContext;
import opentera.command.CommandException;
import opentera.command.CommandUtils;
import opentera.command.PositionedArgument;
import opentera.config.KeybindOption;
import opentera.game.chat.MessageLevel;

public class ItemAddCommand extends ClientCommand {
    private final PositionedArgument<String> key = syntax.nextString("key", true);
    private final PositionedArgument<Integer> slot = syntax.nextInt("slot", false);
    private final MacroSwap swaps;
    private final BiConsumer<MessageLevel, String> output;

    public ItemAddCommand(MacroSwap swaps, BiConsumer<MessageLevel, String> output) {
        this.swaps = swaps;
        this.output = output;
    }

    @Override
    public void run(CommandContext context) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null) throw new CommandException("You are not in a world");

        String normalized = key.get(context).toUpperCase(Locale.ROOT);
        List<Integer> keys = CommandUtils.parseKeys(normalized);
        if (keys.isEmpty()) throw new CommandException("A bind has to be bound to a key");

        Integer chosenSlot = slot.get(context);
        if (chosenSlot != null && (chosenSlot < 1 || chosenSlot > 9)) {
            throw new CommandException("A slot has to be between 1 and 9");
        }

        ItemStack held = mc.thePlayer.getHeldItem();
        if (held == null) throw new CommandException("Hold the item you want to bind");

        int targetSlot = chosenSlot == null ? MacroSwap.defaultSlot(held) : chosenSlot - 1;
        ItemBind bind = ItemBind.fromStack(keys, held, targetSlot);
        swaps.add(bind);
        try {
            swaps.save();
        } catch (IOException failure) {
            throw new CommandException("Failed to save the item bind list", failure);
        }
        output.accept(MessageLevel.INFO, "Bound " + held.getDisplayName() + EnumChatFormatting.RESET
                + " to " + EnumChatFormatting.YELLOW + KeybindOption.format(keys, false));
    }
}
