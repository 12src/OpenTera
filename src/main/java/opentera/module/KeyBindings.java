package opentera.module;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import opentera.config.Config;
import opentera.config.KeybindOption;
import opentera.event.EventBus;
import opentera.event.client.ClientTickStartEvent;

public final class KeyBindings {
    private static Supplier<Stream<List<Integer>>> bindings;

    private KeyBindings() {}

    public static void configure(Config config, Supplier<Stream<List<Integer>>> macroKeys,
                                 Supplier<Stream<List<Integer>>> itemKeys) {
        // Editors replace their lists while the client is running.
        bindings = () -> Stream.concat(moduleKeys(config), Stream.concat(macroKeys.get(), itemKeys.get()));
    }

    private static Stream<List<Integer>> moduleKeys(Config config) {
        return config.getModules().stream()
                .flatMap(module -> module.getGroups().stream())
                .flatMap(group -> group.getOptions().stream())
                .filter(KeybindOption.class::isInstance)
                .map(option -> ((KeybindOption) option).getKeys());
    }

    public static boolean isShadowed(List<Integer> keys) {
        return bindings.get().anyMatch(other -> other.size() > keys.size()
                && other.containsAll(keys) && KeybindOption.isDown(other));
    }

    public static void bind(KeybindOption binding, Runnable action) {
        EventBus.CLIENT.register(binding, ClientTickStartEvent.class, new Consumer<ClientTickStartEvent>() {
            private boolean held;

            @Override
            public void accept(ClientTickStartEvent tick) {
                boolean down = Minecraft.getMinecraft().currentScreen == null && binding.isDown();
                if (down && !held && !isShadowed(binding.getKeys())) action.run();
                held = down;
            }
        });
    }
}
