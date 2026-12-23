package opentera.module.macro;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.util.MovementInput;
import opentera.config.BooleanOption;
import opentera.config.IntOption;
import opentera.config.KeybindOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.event.EventBus;
import opentera.event.client.ClientTickStartEvent;
import opentera.event.input.MovementInputUpdateEvent;
import opentera.module.Category;
import opentera.module.KeyBindings;
import opentera.module.Module;
import opentera.module.ModuleToggle;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class Macros implements Module {
    private static final Logger LOGGER = LogManager.getLogger(Macros.class);
    private final MacroFile file = new MacroFile();
    private final List<Macro> macros = new ArrayList<>();
    private final MacroQueue queue = new MacroQueue();
    private final boolean loadOnInit;
    private IntOption delay;
    private BooleanOption stopMotion;

    public Macros() {
        this(false);
    }

    public static Macros forRegistration() {
        return new Macros(true);
    }

    private Macros(boolean loadOnInit) {
        this.loadOnInit = loadOnInit;
        if (!loadOnInit) loadMacros();
    }

    private void loadMacros() {
        try {
            load();
        } catch (IOException failure) {
            LOGGER.error("Failed to load the macro list", failure);
        }
    }

    @Override
    public String getName() {
        return "Macros";
    }

    @Override
    public Category getCategory() {
        return Category.CLIENT;
    }

    @Override
    public String getDescription() {
        return "Sends a list of chat messages or commands when you press a key";
    }

    @Override
    public String getSuffix() {
        return macros.size() + " macros";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleConfigGroup general = config.getOrCreateGroup("General");
        delay = general.addInt("Delay", 1, 0, 100, " t", "How long to wait before sending the next line of the same macro");
        stopMotion = general.addBoolean("Stop Motion", false,
                "Whether to stop sprinting, sneaking and moving, and hold each line back until the server has been told, "
                        + "so the lines do not arrive while you are moving");
        config.getOrCreateGroup("Editing").addButton("Edit Macros", "Bind a key to each macro and type the lines it sends")
                .observe(() -> Minecraft.getMinecraft().displayGuiScreen(new MacrosScreen(this)));
        if (loadOnInit) loadMacros();
        ModuleToggle.register(config, true, 0, this::onEnable, this::onDisable);
    }

    public void onEnable() {
        EventBus.CLIENT.register(this, ClientTickStartEvent.class, this::onTick);
        EventBus.CLIENT.register(this, MovementInputUpdateEvent.class, this::onMovement);
    }

    public void onDisable() {
        EventBus.CLIENT.unregister(this);
        queue.clear();
    }

    public List<Macro> getMacros() {
        return Collections.unmodifiableList(macros);
    }

    public Macro find(List<Integer> keys) {
        for (Macro macro : macros) {
            if (KeybindOption.sameKeys(macro.getKeys(), keys)) return macro;
        }
        return null;
    }

    public void add(Macro macro) {
        macros.add(macro);
    }

    public void remove(Macro macro) {
        macros.remove(macro);
    }

    public void replaceAll(List<Macro> entries) {
        macros.clear();
        macros.addAll(entries);
    }

    public void onTick(ClientTickStartEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null) {
            queue.playerLeft();
            return;
        }
        for (Macro macro : macros) {
            boolean down = mc.currentScreen == null && KeybindOption.isDown(macro.getKeys());
            if (down && !macro.held && !KeyBindings.isShadowed(macro.getKeys())) {
                queue.enqueue(macro);
            }
            macro.held = down;
        }
        queue.tick(mc.thePlayer, stopMotion.get(), delay);
    }

    public void onMovement(MovementInputUpdateEvent event) {
        if (!queue.isSending() || !stopMotion.get()) return;
        MovementInput input = event.getMovementInput();
        input.moveForward = 0;
        input.moveStrafe = 0;
        input.jump = false;
        input.sneak = false;
    }

    public void load() throws IOException {
        file.load(macros);
    }

    public void save() throws IOException {
        file.save(macros);
    }
}
