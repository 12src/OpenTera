package opentera.module.macro;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import opentera.config.JsonListFile;
import opentera.config.KeybindOption;

final class MacroFile extends JsonListFile<Macro> {
    MacroFile() {
        super("macros.json", "macro list");
    }

    @Override
    protected Macro decode(JsonObject data) {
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

    @Override
    protected JsonObject encode(Macro macro) {
        JsonArray lines = new JsonArray();
        for (String line : macro.getLines()) lines.add(new JsonPrimitive(line));
        JsonObject data = new JsonObject();
        data.addProperty("key", KeybindOption.format(macro.getKeys(), false));
        data.add("lines", lines);
        return data;
    }
}
