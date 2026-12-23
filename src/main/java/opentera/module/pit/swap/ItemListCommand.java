package opentera.module.pit.swap;

import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.util.EnumChatFormatting;
import opentera.command.ClientCommand;
import opentera.command.CommandContext;
import opentera.game.chat.MessageLevel;

public class ItemListCommand extends ClientCommand {
    private final MacroSwap swaps;
    private final BiConsumer<MessageLevel, String> output;

    public ItemListCommand(MacroSwap swaps, BiConsumer<MessageLevel, String> output) {
        this.swaps = swaps;
        this.output = output;
    }

    @Override
    public void run(CommandContext context) {
        List<ItemBind> binds = swaps.getBinds();
        output.accept(MessageLevel.INFO, EnumChatFormatting.WHITE + "Item binds "
                + EnumChatFormatting.GRAY + "(" + binds.size() + ")");
        for (ItemBind bind : binds) {
            int slot = bind.getSlot();
            String slotLabel = slot == -1 ? "auto" : "slot " + (slot + 1);
            String keyText = bind.getKeys().isEmpty() ? "unbound" : bind.getKeyText();
            output.accept(MessageLevel.INFO, " " + EnumChatFormatting.YELLOW + keyText
                    + EnumChatFormatting.GRAY + " \u2192 " + EnumChatFormatting.RESET + bind.getDisplayName()
                    + EnumChatFormatting.GRAY + " (" + slotLabel + ")");
        }
    }
}
