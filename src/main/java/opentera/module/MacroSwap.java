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
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import opentera.config.BooleanOption;
import opentera.config.ColorOption;
import opentera.config.ConfigStore;
import opentera.config.KeybindOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.event.ClientTickStartEvent;
import opentera.event.RenderItemOverlayEvent;
import opentera.module.pit.DarkSwap;
import opentera.module.pit.ItemSwap;
import opentera.module.player.PacketOrder;
import opentera.pit.PitMysticItem;
import opentera.ui.ItemSwapScreen;
import opentera.util.MessageLevel;
import opentera.util.MessageUtils;
import opentera.util.ModuleUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class MacroSwap implements Module {
    private static final Logger LOGGER = LogManager.getLogger(MacroSwap.class);
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private final Path file = ConfigStore.DIRECTORY.resolve("data/item_binds.json");
    private final List<ItemBind> binds = new ArrayList<>();
    private final Map<Integer, ItemBind> active = new HashMap<>();
    private final Map<Integer, Predicate<ItemStack>> previous = new HashMap<>();
    private final ItemSwap swaps;
    private final DarkSwap dark;
    private final boolean loadOnInit;
    private WorldClient world;
    private boolean enabled;
    private BooleanOption swapBack;
    private BooleanOption showKeys;
    private ColorOption keyColor;
    private boolean unreadable;

    public MacroSwap() {
        this(new ItemSwap(new PacketOrder()));
    }

    private MacroSwap(ItemSwap swaps) {
        this(swaps, new DarkSwap(swaps));
    }

    public MacroSwap(ItemSwap swaps, DarkSwap dark) {
        this(swaps, dark, false);
    }

    public static MacroSwap forRegistration(ItemSwap swaps, DarkSwap dark) {
        return new MacroSwap(swaps, dark, true);
    }

    private MacroSwap(ItemSwap swaps, DarkSwap dark, boolean loadOnInit) {
        this.swaps = swaps;
        this.dark = dark;
        this.loadOnInit = loadOnInit;
        if (!loadOnInit) loadBinds();
    }

    private void loadBinds() {
        try {
            load();
        } catch (IOException failure) {
            LOGGER.error("Failed to load the item bind list", failure);
        }
    }

    @Override
    public String getName() {
        return "MacroSwap";
    }

    @Override
    public Category getCategory() {
        return Category.PIT_SWAP;
    }

    @Override
    public String getDescription() {
        return "Swaps a bound item onto you or into a hotbar slot when you press its key";
    }

    @Override
    public String getSuffix() {
        return binds.size() + " binds";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleConfigGroup general = config.getOrCreateGroup("General");
        showKeys = general.addBoolean("Show Keys", true, "Whether the key an item is bound to is drawn over it");
        keyColor = general.addColor("Key Color", -43691, "Colour the bound key is drawn in");
        swapBack = general.addBoolean("Swap Back", true,
                "Whether pressing the key again while the item is in place swaps the original back");
        config.getOrCreateGroup("Editing").addButton("Edit Binds", "Bind a key to the item you are holding")
                .observe(() -> Minecraft.getMinecraft().displayGuiScreen(new ItemSwapScreen(this)));
        if (loadOnInit) loadBinds();
        ModuleUtils.init(config, true, 0, this::onEnable, this::onDisable);
    }

    public void onEnable() {
        enabled = true;
        ModuleUtils.events().register(this, ClientTickStartEvent.class, this::onTick);
        ModuleUtils.events().register(this, RenderItemOverlayEvent.class, this::onOverlay);
    }

    public void onDisable() {
        enabled = false;
        ModuleUtils.events().unregister(this);
        releaseBinds(null, null, true);
    }

    public void onTick(ClientTickStartEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (world != mc.theWorld) {
            world = mc.theWorld;
            active.clear();
            previous.clear();
            return;
        }
        if (mc.thePlayer == null) return;
        List<List<Integer>> pressed = null;
        for (ItemBind bind : binds) {
            if (bind.isRightClick()) continue;
            List<Integer> keys = bind.getKeys();
            boolean down = KeybindOption.isDown(keys);
            if (down && !bind.held && (mc.currentScreen == null || swaps.ownsInventory()) && !ModuleUtils.isShadowed(keys)) {
                if (pressed == null) pressed = new ArrayList<>();
                if (pressed.stream().noneMatch(other -> KeybindOption.sameKeys(keys, other))) pressed.add(keys);
            }
            bind.held = down;
        }
        if (pressed != null) {
            for (List<Integer> keys : pressed) activate(keys);
        }
    }

    public boolean rightClick(ItemStack stack) {
        if (!enabled) return false;
        for (ItemBind bind : binds) {
            if (!bind.usesRightClick(stack) || !bind.identity().test(stack)) continue;
            int slot = bind.getSlot();
            if (ItemSwap.inPlace(slot, bind.identity())) {
                if (swapBack.get()) release(slot, true);
            } else {
                prepare(slot);
                equip(slot, bind);
            }
            return true;
        }
        return false;
    }

    private void prepare(int slot) {
        ItemBind bind = active.get(slot);
        if (bind != null && !swaps.hasManualTarget(slot) && !swaps.isClaimed(slot)
                && !ItemSwap.inPlace(slot, bind.identity())) {
            release(slot, false);
        }
        dark.relinquish(slot);
    }

    private void equip(int slot, ItemBind bind) {
        Predicate<ItemStack> original = swaps.equip(slot, bind.identity());
        if (!original.test(null) && active.put(slot, bind) != bind) previous.put(slot, original);
    }

    private void release(int slot, boolean restore) {
        Predicate<ItemStack> original = previous.remove(slot);
        if (restore && original != null) swaps.restore(slot, original);
        active.remove(slot);
    }

    private void releaseBinds(List<Integer> keys, Map<Integer, ItemBind> keep, boolean restore) {
        for (int slot : new ArrayList<>(active.keySet())) {
            if (keys != null && !KeybindOption.sameKeys(active.get(slot).getKeys(), keys)) continue;
            if (keep == null || !keep.containsKey(slot)) release(slot, restore);
        }
    }

    private boolean isRepeat(List<Integer> keys, Map<Integer, ItemBind> targets) {
        boolean matched = false;
        for (Map.Entry<Integer, ItemBind> entry : active.entrySet()) {
            ItemBind bind = entry.getValue();
            if (!KeybindOption.sameKeys(bind.getKeys(), keys)) continue;
            matched = true;
            int slot = entry.getKey();
            if (targets.get(slot) == bind) return false;
            if (!swaps.isClaimed(slot) && !ItemSwap.inPlace(slot, bind.identity())) return false;
        }
        for (Map.Entry<Integer, ItemBind> entry : targets.entrySet()) {
            if (active.get(entry.getKey()) != entry.getValue()) return false;
        }
        return matched;
    }

    private void activate(List<Integer> keys) {
        Map<Integer, ItemBind> targets = new HashMap<>();
        boolean found = false;
        for (ItemBind bind : binds) {
            if (!KeybindOption.sameKeys(bind.getKeys(), keys)) continue;
            Predicate<ItemStack> matches = bind.identity();
            int index = ItemSwap.findSlot(matches);
            if (index == -1) {
                if (ItemSwap.isEquipped(matches)) found = true;
                continue;
            }
            found = true;
            int position = ItemSwap.armorSlot(Minecraft.getMinecraft().thePlayer.inventory.mainInventory[index]);
            int slot = bind.getSlot();
            if (slot == -1) {
                if (position == 0) {
                    MessageUtils.send(MessageLevel.WARNING, bind.getDisplayName() + EnumChatFormatting.RESET
                            + " is bound to no hotbar slot");
                    continue;
                }
                slot = -position;
            }
            if (!ItemSwap.inPlace(slot, matches)) targets.putIfAbsent(slot, bind);
        }
        for (int slot : targets.keySet()) prepare(slot);
        if (isRepeat(keys, targets)) {
            if (swapBack.get()) releaseBinds(keys, null, true);
            return;
        }
        if (!found) {
            MessageUtils.send(MessageLevel.WARNING, "No item bound to " + EnumChatFormatting.YELLOW
                    + KeybindOption.format(keys, false) + EnumChatFormatting.RESET + " is in your inventory");
            return;
        }
        if (targets.isEmpty()) return;
        releaseBinds(keys, targets, false);
        targets.forEach(this::equip);
    }

    public void onOverlay(RenderItemOverlayEvent event) {
        if (!showKeys.get()) return;
        ItemStack stack = event.getItem();
        if (stack == null) return;
        String name = stack.getDisplayName();
        int nonce = PitMysticItem.getNonce(stack);
        for (ItemBind bind : binds) {
            if (bind.getKeys().isEmpty() || bind.getNonce() != nonce || !bind.getName().equals(name)) continue;
            FontRenderer font = event.getFont();
            boolean rightClick = bind.usesRightClick(stack);
            String text = rightClick ? String.valueOf(bind.getSlot() + 1) : bind.getShortKeyText();
            float scale = Math.min(1.0f, 16.0f / font.getStringWidth(text));
            GlStateManager.disableLighting();
            GlStateManager.disableDepth();
            GlStateManager.disableBlend();
            GlStateManager.pushMatrix();
            GlStateManager.translate(event.getX() + 1, event.getY() + 1, 0);
            GlStateManager.scale(scale, scale, 1.0f);
            font.drawStringWithShadow(text, 0, 0, rightClick ? -11141121 : keyColor.get());
            GlStateManager.popMatrix();
            GlStateManager.enableLighting();
            GlStateManager.enableDepth();
            return;
        }
    }

    public static int defaultSlot(ItemStack stack) {
        if (ItemSwap.armorSlot(stack) != 0) return -1;
        Minecraft mc = Minecraft.getMinecraft();
        return mc.thePlayer == null ? 0 : mc.thePlayer.inventory.currentItem;
    }

    public List<ItemBind> getBinds() {
        return Collections.unmodifiableList(binds);
    }

    public void add(ItemBind bind) {
        binds.add(bind);
    }

    public boolean removeByKey(List<Integer> keys) {
        if (!binds.removeIf(bind -> KeybindOption.sameKeys(bind.getKeys(), keys))) return false;
        releaseBinds(null, null, true);
        return true;
    }

    public void replaceBinds(List<ItemBind> entries) {
        binds.clear();
        binds.addAll(entries);
        releaseBinds(null, null, true);
    }

    private static int number(JsonObject data, String key, int fallback) {
        JsonElement value = data.get(key);
        return value != null && value.isJsonPrimitive() ? value.getAsInt() : fallback;
    }

    private static ItemBind decode(JsonObject data) {
        JsonElement key = data.get("key");
        JsonElement name = data.get("name");
        if (key == null || !key.isJsonPrimitive() || name == null || !name.isJsonPrimitive()) return null;
        List<Integer> keys = KeybindOption.parseKeys(key.getAsString());
        String item = name.getAsString();
        int nonce = number(data, "nonce", 0);
        int maxLives = number(data, "maxLives", 0);
        JsonElement values = data.get("enchantments");
        // Missing enchantments in older files are a wildcard, not a requirement for an unenchanted item.
        List<String> enchantments = null;
        if (values != null && values.isJsonArray()) {
            enchantments = new ArrayList<>();
            for (JsonElement value : values.getAsJsonArray()) {
                if (value.isJsonPrimitive()) enchantments.add(value.getAsString());
            }
        }
        int slot = number(data, "slot", -1);
        return new ItemBind(keys, item, nonce, maxLives, enchantments, slot >= 0 && slot < 9 ? slot : -1);
    }

    private static JsonObject encode(ItemBind bind) {
        JsonObject data = new JsonObject();
        data.addProperty("key", KeybindOption.format(bind.getKeys(), false));
        data.addProperty("name", bind.getName());
        data.addProperty("nonce", bind.getNonce());
        data.addProperty("maxLives", bind.getMaxLives());
        JsonArray enchantments = new JsonArray();
        if (bind.getEnchantments() != null) {
            for (String value : bind.getEnchantments()) enchantments.add(new JsonPrimitive(value));
        }
        data.add("enchantments", enchantments);
        data.addProperty("slot", bind.getSlot());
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
            LOGGER.warn("Ignoring unreadable item bind list {}", file, failure);
            return;
        }
        if (root == null || !root.isJsonArray()) return;
        binds.clear();
        for (JsonElement entry : root.getAsJsonArray()) {
            if (!entry.isJsonObject()) continue;
            ItemBind bind;
            try {
                bind = decode(entry.getAsJsonObject());
            } catch (RuntimeException failure) {
                LOGGER.warn("Ignoring unreadable item bind {}", entry, failure);
                continue;
            }
            if (bind != null) binds.add(bind);
        }
        unreadable = false;
    }

    public void save() throws IOException {
        if (unreadable) throw new IOException("Refusing to overwrite unreadable item bind list " + file);
        JsonArray entries = new JsonArray();
        for (ItemBind bind : binds) entries.add(encode(bind));
        Files.createDirectories(file.getParent());
        Files.write(file, GSON.toJson(entries).getBytes(StandardCharsets.UTF_8));
    }
}
