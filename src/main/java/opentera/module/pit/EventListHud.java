package opentera.module.pit;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import opentera.config.Anchor;
import opentera.config.BooleanOption;
import opentera.config.IntOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.visuals.PitEvent;
import opentera.ui.EventListWidget;
import opentera.ui.WidgetUtils;
import opentera.util.ModuleUtils;
import opentera.util.NetworkUtils;
import org.apache.logging.log4j.LogManager;

public class EventListHud implements Module {
    private static final String SCHEDULE = "https://raw.githubusercontent.com/BrookeAFK/brookeafk-api/main/events.js";
    private static final Gson GSON = new Gson();
    private volatile List<PitEvent> events = Collections.emptyList();
    private volatile Set<String> names = Collections.emptySet();
    private long lastRequest;
    private IntOption limit;
    private EventListWidget widget;

    @Override
    public String getName() {
        return "EventListHUD";
    }

    @Override
    public Category getCategory() {
        return Category.PIT;
    }

    @Override
    public String getDescription() {
        return "Counts down to the upcoming Pit events";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleConfigGroup group = config.getOrCreateGroup("General");
        BooleanOption vanilla = group.addBoolean("Vanilla Font", true,
                "Whether to draw the event list with Minecraft's own font");
        widget = new EventListWidget(vanilla, this);
        limit = group.addInt("List Size", 5, 1, 20, "", "How many upcoming events to list");
        WidgetUtils.register(config, group, widget, Anchor.BOTTOM_RIGHT, -18, -16);
        ModuleUtils.init(config, true, 0, this::onEnable, this::onDisable);
    }

    public void onEnable() {
        WidgetUtils.show(widget);
    }

    public void onDisable() {
        WidgetUtils.hide(widget);
    }

    public List<PitEvent> upcoming() {
        long now = System.currentTimeMillis();
        if (now - lastRequest > 300000) {
            lastRequest = now;
            Thread worker = new Thread(this::fetch, "tera-event-list");
            worker.setDaemon(true);
            worker.start();
        }
        List<PitEvent> result = new ArrayList<>();
        for (PitEvent event : events) {
            if (event.getTimestamp() <= now) continue;
            if (result.size() >= limit.get()) break;
            result.add(event);
        }
        return result;
    }

    private void fetch() {
        try {
            List<PitEvent> schedule = new ArrayList<>();
            Set<String> labels = new LinkedHashSet<>();
            JsonArray data = GSON.fromJson(NetworkUtils.get(SCHEDULE), JsonArray.class);
            for (JsonElement element : data) {
                JsonObject entry = element.getAsJsonObject();
                String name = entry.get("event").getAsString();
                schedule.add(new PitEvent(name, entry.get("timestamp").getAsLong()));
                labels.add(name);
            }
            events = schedule;
            names = labels;
        } catch (IOException | RuntimeException failure) {
            LogManager.getLogger(EventListHud.class).warn("Failed to fetch the Pit event schedule", failure);
        }
    }

    public Set<String> eventNames() {
        return names;
    }
}
