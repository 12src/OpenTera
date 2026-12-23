package opentera.module.pit.swap;

import net.minecraft.client.Minecraft;
import opentera.command.ClientCommand;
import opentera.command.CommandContext;
import opentera.event.EventBus;
import opentera.event.client.ClientTickStartEvent;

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
