package opentera.module.pit.swap;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.util.ArrayList;
import java.util.List;
import opentera.config.JsonListFile;
import opentera.config.KeybindOption;
import org.apache.logging.log4j.LogManager;

final class ItemBindFile extends JsonListFile<ItemBind> {
    ItemBindFile() {
        super("item_binds.json", "item bind list");
    }

    private static int number(JsonObject data, String key, int fallback) {
        JsonElement value = data.get(key);
        return value != null && value.isJsonPrimitive() ? value.getAsInt() : fallback;
    }

    @Override
    protected ItemBind decode(JsonObject data) {
        try {
            return readBind(data);
        } catch (RuntimeException failure) {
            LogManager.getLogger(ItemBindFile.class).warn("Ignoring unreadable item bind {}", data, failure);
            return null;
        }
    }

    private static ItemBind readBind(JsonObject data) {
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

    @Override
    protected JsonObject encode(ItemBind bind) {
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
}
