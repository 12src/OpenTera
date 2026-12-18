package opentera.mixin;

import net.minecraft.client.multiplayer.PlayerControllerMP;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import opentera.event.AttackEntityEvent;
import opentera.event.HeldSlotSyncEvent;
import opentera.event.ItemUseStopEvent;
import opentera.util.ModuleUtils;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerControllerMP.class)
public class MixinPlayerControllerMP {

    @Inject(method = "attackEntity", at = @At("HEAD"), cancellable = true)
    public void onAttackEntity(EntityPlayer player, Entity target, CallbackInfo callback) {
        AttackEntityEvent event = new AttackEntityEvent(target);
        ModuleUtils.events().post(event);
        if (event.isCancelled()) callback.cancel();
    }

    @Redirect(method = "syncCurrentPlayItem", at = @At(value = "FIELD",
            target = "Lnet/minecraft/entity/player/InventoryPlayer;currentItem:I", opcode = Opcodes.GETFIELD))
    public int getSlotToSync(InventoryPlayer inventory) {
        HeldSlotSyncEvent event = new HeldSlotSyncEvent(inventory.currentItem);
        ModuleUtils.events().post(event);
        return event.getSlot();
    }

    @Inject(method = "onStoppedUsingItem", at = @At("HEAD"), cancellable = true)
    public void onItemUseStop(EntityPlayer player, CallbackInfo callback) {
        ItemUseStopEvent event = new ItemUseStopEvent();
        ModuleUtils.events().post(event);
        if (event.isCancelled()) callback.cancel();
    }
}
