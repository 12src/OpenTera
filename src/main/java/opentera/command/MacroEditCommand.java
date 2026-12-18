package opentera.command;

import net.minecraft.client.Minecraft;
import opentera.event.ClientTickStartEvent;
import opentera.event.EventBus;
import opentera.module.Macros;
import opentera.ui.MacrosScreen;

public class MacroEditCommand extends ClientCommand {
    private final Macros macros;
    private final EventBus events;

    public MacroEditCommand(Macros macros, EventBus events) {
        this.macros = macros;
        this.events = events;
    }

    @Override
    public void run(CommandContext context) {
        events.register(this, ClientTickStartEvent.class, event -> {
            events.unregister(this);
            Minecraft mc = Minecraft.getMinecraft();
            if (mc.theWorld != null) mc.displayGuiScreen(new MacrosScreen(macros));
        });
    }
}
