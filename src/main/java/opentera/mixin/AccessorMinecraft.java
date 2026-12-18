package opentera.mixin;

import java.util.Queue;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Timer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = Minecraft.class)
public interface AccessorMinecraft {
    @Accessor(value = "timer")
    Timer getTimer();

    @Accessor(value = "scheduledTasks")
    Queue getScheduledTasks();

    @Accessor(value = "leftClickCounter")
    void setLeftClickCounter(int value);

    @Accessor(value = "rightClickDelayTimer")
    void setRightClickDelayTimer(int value);
}
