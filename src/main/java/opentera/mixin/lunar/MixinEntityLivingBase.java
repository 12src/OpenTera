package opentera.mixin.lunar;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import opentera.event.EventBus;
import opentera.event.player.DisplayNameEvent;
import opentera.platform.lunar.LunarNametagText;
import org.spongepowered.asm.mixin.Dynamic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = EntityLivingBase.class, priority = 100)
public class MixinEntityLivingBase implements LunarNametagText.Source {
    @Unique private LunarNametagText tera$nametag;

    @Override
    public LunarNametagText tera$nametag() {
        if (tera$nametag == null) tera$nametag = new LunarNametagText();
        return tera$nametag;
    }

    @Dynamic("Lunar adds the component getter at priority 200")
    @Inject(method = "bridge$getDisplayNameComponent", at = @At("RETURN"), cancellable = true, remap = false, require = 1)
    private void onDisplayName(CallbackInfoReturnable<Object> callback) {
        if (!((Object) this instanceof EntityPlayer) || !EventBus.CLIENT.hasListeners(DisplayNameEvent.class)) return;
        EntityPlayer player = (EntityPlayer) (Object) this;
        if (!player.worldObj.isRemote) return;
        Object original = callback.getReturnValue();
        Object name = tera$nametag().displayName(player, original);
        if (name != original) callback.setReturnValue(name);
    }
}
