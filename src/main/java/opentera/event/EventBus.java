package opentera.event;

import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class EventBus {
    // Mixins can post events before Forge calls the mod's initialization handler.
    public static final EventBus CLIENT = new EventBus();

    private static final Logger LOGGER = LogManager.getLogger(EventBus.class);
    private static final Comparator<EventListener<?>> BY_PRIORITY = Comparator.comparingInt(EventListener<?>::priority).reversed();

    private final Map<Class<?>, List<EventListener<?>>> byType = new ConcurrentHashMap<>();
    private final Map<Object, List<EventListener<?>>> byOwner = new ConcurrentHashMap<>();

    public <T> void register(Object owner, Class<T> type, Consumer<? super T> consumer) {
        register(owner, type, 0, consumer);
    }

    public <T> void register(Object owner, Class<T> type, int priority, Consumer<? super T> consumer) {
        EventListener<T> listener = new EventListener<>(type, priority, consumer);
        byType.compute(type, (key, listeners) -> {
            if (listeners == null) listeners = new CopyOnWriteArrayList<>();
            listeners.add(listener);
            listeners.sort(BY_PRIORITY);
            return listeners;
        });
        byOwner.computeIfAbsent(owner, key -> new CopyOnWriteArrayList<>()).add(listener);
    }

    public void unregister(Object owner) {
        List<EventListener<?>> registered = byOwner.remove(owner);
        if (registered == null) return;
        for (EventListener<?> listener : registered) {
            listener.remove();
            byType.computeIfPresent(listener.target(), (key, listeners) -> {
                listeners.remove(listener);
                return listeners.isEmpty() ? null : listeners;
            });
        }
    }

    public boolean hasListeners(Class<?> type) {
        return byType.containsKey(type);
    }

    public void post(Object event) {
        for (EventListener<?> listener : byType.getOrDefault(event.getClass(), Collections.emptyList())) {
            try {
                listener.dispatch(event);
            } catch (Exception failure) {
                LOGGER.error("Handler for {} threw an exception", event.getClass().getName(), failure);
            }
        }
    }
}
