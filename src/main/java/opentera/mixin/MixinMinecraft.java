package opentera.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import opentera.event.EventBus;
import opentera.event.client.ClientTickEndEvent;
import opentera.event.client.ClientTickStartEvent;
import opentera.event.client.FocusLossEvent;
import opentera.event.input.InputUpdateEndEvent;
import opentera.event.input.InputUpdateStartEvent;
import opentera.event.input.MouseAction;
import opentera.event.input.MouseActionEvent;
import opentera.event.world.WorldUnloadEvent;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;

@Mixin(Minecraft.class)
public class MixinMinecraft {
    private boolean isMouseActionCancelled(MouseAction action) {
        MouseActionEvent event = new MouseActionEvent(action);
        EventBus.CLIENT.post(event);
        return event.isCancelled();
    }

    @Inject(method = "clickMouse", at = @At("HEAD"), cancellable = true)
    public void onAttack(CallbackInfo callback) {
        if (isMouseActionCancelled(MouseAction.ATTACK)) callback.cancel();
    }

    @Inject(method = "rightClickMouse", at = @At("HEAD"), cancellable = true)
    public void onUse(CallbackInfo callback) {
        if (isMouseActionCancelled(MouseAction.USE)) callback.cancel();
    }

    @Inject(method = "sendClickBlockToController", at = @At("HEAD"), cancellable = true)
    public void onBreakBlock(boolean leftClick, CallbackInfo callback) {
        if (isMouseActionCancelled(MouseAction.BREAK)) callback.cancel();
    }

    @Inject(method = "setIngameNotInFocus", at = @At("HEAD"), cancellable = true)
    public void onFocusLoss(CallbackInfo callback) {
        FocusLossEvent event = new FocusLossEvent();
        EventBus.CLIENT.post(event);
        if (event.isCancelled()) callback.cancel();
    }

    @Inject(method = "loadWorld(Lnet/minecraft/client/multiplayer/WorldClient;Ljava/lang/String;)V",
            at = @At("HEAD"))
    public void onWorldChange(WorldClient nextWorld, String message, CallbackInfo callback) {
        if (((Minecraft) (Object) this).theWorld != null) EventBus.CLIENT.post(new WorldUnloadEvent());
    }

    @Inject(method = "runTick", at = @At("HEAD"))
    public void onTickStart(CallbackInfo callback) {
        EventBus.CLIENT.post(new ClientTickStartEvent());
    }

    @Inject(method = "runTick", at = @At("TAIL"))
    public void onTickEnd(CallbackInfo callback) {
        EventBus.CLIENT.post(new ClientTickEndEvent());
    }

    @Inject(method = "runTick", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
            target = "Lnet/minecraft/client/settings/GameSettings;keyBindsHotbar:[Lnet/minecraft/client/settings/KeyBinding;"),
            locals = LocalCapture.CAPTURE_FAILHARD)
    public void onInputStart(CallbackInfo callback, int slot) {
        if (slot == 0) EventBus.CLIENT.post(new InputUpdateStartEvent());
    }

    @Inject(method = "runTick", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
            target = "Lnet/minecraft/client/settings/GameSettings;chatVisibility:Lnet/minecraft/entity/player/EntityPlayer$EnumChatVisibility;"))
    public void onInputEnd(CallbackInfo callback) {
        EventBus.CLIENT.post(new InputUpdateEndEvent());
    }
}
