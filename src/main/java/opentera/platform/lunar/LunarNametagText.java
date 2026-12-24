package opentera.platform.lunar;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ChatComponentText;
import opentera.event.EventBus;
import opentera.event.player.DisplayNameEvent;

public final class LunarNametagText {
    public interface Source {
        LunarNametagText tera$nametag();
    }

    private static final MethodHandle DESERIALIZE;
    private static final MethodHandle SERIALIZE;

    static {
        try {
            ClassLoader loader = LunarNametagText.class.getClassLoader();
            Class<?> component = Class.forName("com.moonsworth.lunar.lib.adventure.text.Component", false, loader);
            Class<?> serializer = Class.forName(
                    "com.moonsworth.lunar.lib.adventure.text.serializer.legacy.LegacyComponentSerializer",
                    false, loader);
            MethodHandles.Lookup lookup = MethodHandles.publicLookup();
            Object legacySection = serializer.getMethod("legacySection").invoke(null);
            DESERIALIZE = lookup.unreflect(serializer.getMethod("deserialize", String.class))
                    .bindTo(legacySection)
                    .asType(MethodType.methodType(Object.class, String.class));
            SERIALIZE = lookup.findVirtual(serializer, "serialize", MethodType.methodType(String.class, component))
                    .bindTo(legacySection)
                    .asType(MethodType.methodType(String.class, Object.class));
        } catch (ReflectiveOperationException failure) {
            throw new ExceptionInInitializerError(failure);
        }
    }

    private Object original;
    private String originalText;
    private Object modified;
    private String modifiedText;

    public Object displayName(EntityPlayer player, Object component) {
        if (component != original) {
            originalText = serialize(component);
            original = component;
            modified = null;
            modifiedText = null;
        }

        // Health and timers can change while Lunar reuses the same component.
        ChatComponentText base = new ChatComponentText(originalText);
        DisplayNameEvent event = new DisplayNameEvent(player, base);
        EventBus.CLIENT.post(event);
        if (event.getName() == base) return original;

        String text = event.getName().getFormattedText();
        if (!text.equals(modifiedText)) {
            modified = deserialize(text);
            modifiedText = text;
        }
        return modified;
    }

    public String label(Object component, boolean playerName, EntityPlayer player) {
        if (component == original) return originalText;
        if (component == modified) return modifiedText;
        if (playerName) return serialize(component);
        // Lunar passes false for every sneaking line, even when it restyles the name.
        if (!player.isSneaking()) return null;
        String text = serialize(component);
        return text.contains(player.getName()) ? text : null;
    }

    private static String serialize(Object component) {
        try {
            return (String) SERIALIZE.invokeExact(component);
        } catch (Throwable failure) {
            throw new IllegalStateException("Could not format the Lunar nametag", failure);
        }
    }

    private static Object deserialize(String text) {
        try {
            return DESERIALIZE.invokeExact(text);
        } catch (Throwable failure) {
            throw new IllegalStateException("Could not parse the Lunar nametag", failure);
        }
    }
}
