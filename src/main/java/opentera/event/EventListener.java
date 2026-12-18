package opentera.event;

import java.util.function.Consumer;

class EventListener<T> {
    private final Class<T> target;
    private final int priority;
    private final Consumer<? super T> consumer;
    private volatile boolean removed;

    public EventListener(Class<T> target, int priority, Consumer<? super T> consumer) {
        this.target = target;
        this.priority = priority;
        this.consumer = consumer;
    }

    Class<T> target() {
        return target;
    }

    int priority() {
        return priority;
    }

    void remove() {
        removed = true;
    }

    void dispatch(Object event) {
        // A copy-on-write iterator may still hold a registration removed during this post.
        if (!removed) consumer.accept(target.cast(event));
    }
}
