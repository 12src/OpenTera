package opentera.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import opentera.event.ClientTickEndEvent;
import opentera.event.ClientTickStartEvent;
import opentera.event.FocusLossEvent;
import opentera.event.InputUpdateEndEvent;
import opentera.event.InputUpdateStartEvent;
import opentera.event.MouseAction;
import opentera.event.MouseActionEvent;
import opentera.event.WorldUnloadEvent;
import opentera.util.ModuleUtils;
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
        ModuleUtils.events().post(event);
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
        ModuleUtils.events().post(event);
        if (event.isCancelled()) callback.cancel();
    }

    @Inject(method = "loadWorld(Lnet/minecraft/client/multiplayer/WorldClient;Ljava/lang/String;)V",
            at = @At("HEAD"))
    public void onWorldChange(WorldClient nextWorld, String message, CallbackInfo callback) {
        if (((Minecraft) (Object) this).theWorld != null) ModuleUtils.events().post(new WorldUnloadEvent());
    }

    @Inject(method = "runTick", at = @At("HEAD"))
    public void onTickStart(CallbackInfo callback) {
        ModuleUtils.events().post(new ClientTickStartEvent());
    }

    @Inject(method = "runTick", at = @At("TAIL"))
    public void onTickEnd(CallbackInfo callback) {
        ModuleUtils.events().post(new ClientTickEndEvent());
    }

    @Inject(method = "runTick", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
            target = "Lnet/minecraft/client/settings/GameSettings;keyBindsHotbar:[Lnet/minecraft/client/settings/KeyBinding;"),
            locals = LocalCapture.CAPTURE_FAILHARD)
    public void onInputStart(CallbackInfo callback, int slot) {
        if (slot == 0) ModuleUtils.events().post(new InputUpdateStartEvent());
    }

    @Inject(method = "runTick", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
            target = "Lnet/minecraft/client/settings/GameSettings;chatVisibility:Lnet/minecraft/entity/player/EntityPlayer$EnumChatVisibility;"))
    public void onInputEnd(CallbackInfo callback) {
        ModuleUtils.events().post(new InputUpdateEndEvent());
    }
}
