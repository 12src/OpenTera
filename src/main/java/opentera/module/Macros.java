package opentera.module;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonPrimitive;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.util.MovementInput;
import opentera.config.BooleanOption;
import opentera.config.ConfigStore;
import opentera.config.IntOption;
import opentera.config.KeybindOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.event.ClientTickStartEvent;
import opentera.event.MovementInputUpdateEvent;
import opentera.ui.MacrosScreen;
import opentera.util.ModuleUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class Macros implements Module {
    private static final Logger LOGGER = LogManager.getLogger(Macros.class);
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private final Path file = ConfigStore.DIRECTORY.resolve("data/macros.json");
    private final List<Macro> macros = new ArrayList<>();
    private final Deque<String> pending = new ArrayDeque<>();
    private final boolean loadOnInit;
    private IntOption delay;
    private BooleanOption stopMotion;
    private int remaining;
    private boolean sending;
    private boolean unreadable;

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
        ModuleUtils.init(config, true, 0, this::onEnable, this::onDisable);
    }

    public void onEnable() {
        ModuleUtils.events().register(this, ClientTickStartEvent.class, this::onTick);
        ModuleUtils.events().register(this, MovementInputUpdateEvent.class, this::onMovement);
    }

    public void onDisable() {
        ModuleUtils.events().unregister(this);
        pending.clear();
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
            pending.clear();
            sending = false;
            return;
        }
        for (Macro macro : macros) {
            boolean down = mc.currentScreen == null && KeybindOption.isDown(macro.getKeys());
            if (down && !macro.held && !ModuleUtils.isShadowed(macro.getKeys())) {
                pending.addAll(macro.getLines());
            }
            macro.held = down;
        }

        // Movement input is updated later in the tick, even after the final line is sent.
        sending = !pending.isEmpty();
        if (!sending) return;
        if (stopMotion.get() && (mc.thePlayer.isSprinting() || mc.thePlayer.isSneaking())) return;
        if (remaining-- > 0) return;
        mc.thePlayer.sendChatMessage(pending.remove());
        remaining = pending.isEmpty() ? 0 : delay.get();
    }

    public void onMovement(MovementInputUpdateEvent event) {
        if (!sending || !stopMotion.get()) return;
        MovementInput input = event.getMovementInput();
        input.moveForward = 0;
        input.moveStrafe = 0;
        input.jump = false;
        input.sneak = false;
    }

    private static Macro decode(JsonObject data) {
        JsonElement key = data.get("key");
        JsonElement lines = data.get("lines");
        if (key == null || !key.isJsonPrimitive() || lines == null || !lines.isJsonArray()) return null;
        Macro macro = new Macro(KeybindOption.parseKeys(key.getAsString()));
        for (JsonElement value : lines.getAsJsonArray()) {
            if (!value.isJsonPrimitive()) continue;
            String line = value.getAsString().trim();
            if (!line.isEmpty()) macro.getLines().add(line);
        }
        return macro;
    }

    private static JsonObject encode(Macro macro) {
        JsonArray lines = new JsonArray();
        for (String line : macro.getLines()) lines.add(new JsonPrimitive(line));
        JsonObject data = new JsonObject();
        data.addProperty("key", KeybindOption.format(macro.getKeys(), false));
        data.add("lines", lines);
        return data;
    }

    public void load() throws IOException {
        if (Files.notExists(file)) {
            unreadable = false;
            return;
        }
        unreadable = true;
        JsonElement root;
        try {
            root = GSON.fromJson(new String(Files.readAllBytes(file), StandardCharsets.UTF_8), JsonElement.class);
        } catch (JsonParseException failure) {
            LOGGER.warn("Ignoring unreadable macro list {}", file, failure);
            return;
        }
        if (root == null || !root.isJsonArray()) return;
        macros.clear();
        for (JsonElement entry : root.getAsJsonArray()) {
            if (!entry.isJsonObject()) continue;
            Macro macro = decode(entry.getAsJsonObject());
            if (macro != null) macros.add(macro);
        }
        unreadable = false;
    }

    public void save() throws IOException {
        if (unreadable) throw new IOException("Refusing to overwrite unreadable macro list " + file);
        JsonArray entries = new JsonArray();
        for (Macro macro : macros) entries.add(encode(macro));
        Files.createDirectories(file.getParent());
        Files.write(file, GSON.toJson(entries).getBytes(StandardCharsets.UTF_8));
    }
}
