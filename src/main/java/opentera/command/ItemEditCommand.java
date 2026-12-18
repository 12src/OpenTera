package opentera.command;

import net.minecraft.client.Minecraft;
import opentera.event.ClientTickStartEvent;
import opentera.event.EventBus;
import opentera.module.MacroSwap;
import opentera.ui.ItemSwapScreen;

public class ItemEditCommand extends ClientCommand {
    private final MacroSwap swaps;
    private final EventBus events;

    public ItemEditCommand(MacroSwap swaps, EventBus events) {
        this.swaps = swaps;
        this.events = events;
    }

    @Override
    public void run(CommandContext context) {
        events.register(this, ClientTickStartEvent.class, event -> {
            events.unregister(this);

            if (Minecraft.getMinecraft().theWorld == null) {
                return;
            }

            Minecraft.getMinecraft().displayGuiScreen(new ItemSwapScreen(swaps));
        });
    }
}
