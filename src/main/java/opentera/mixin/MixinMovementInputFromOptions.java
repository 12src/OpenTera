package opentera.mixin;

import net.minecraft.util.MovementInput;
import net.minecraft.util.MovementInputFromOptions;
import opentera.event.EventBus;
import opentera.event.input.MovementInputUpdateEvent;
import opentera.game.input.MoveFix;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MovementInputFromOptions.class)
public class MixinMovementInputFromOptions {
    @Inject(method = "updatePlayerMoveState", at = @At("TAIL"))
    public void onMovementInput(CallbackInfo callback) {
        MovementInput input = (MovementInput) (Object) this;
        boolean wasSneaking = input.sneak;
        EventBus.CLIENT.post(new MovementInputUpdateEvent(input));
        if (input.sneak && !wasSneaking) {
            input.moveForward *= 0.3F;
            input.moveStrafe *= 0.3F;
        }
        MoveFix.correctInput(input);
    }
}
