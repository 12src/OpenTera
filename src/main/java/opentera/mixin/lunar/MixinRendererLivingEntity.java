package opentera.mixin.lunar;

import net.minecraft.client.renderer.entity.RendererLivingEntity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import opentera.event.EventBus;
import opentera.event.render.RenderLabelEvent;
import opentera.platform.lunar.LunarNametagText;
import org.spongepowered.asm.mixin.Dynamic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = RendererLivingEntity.class, priority = 100)
public class MixinRendererLivingEntity {
    @Dynamic("Lunar draws standing labels without calling the wrapped renderName")
    @Inject(method = "impl$renderLivingLabel", at = @At("HEAD"), cancellable = true, remap = false, require = 1)
    private void onLabel(EntityLivingBase entity, @Coerce Object component, double x, double y, double z,
            int range, boolean playerName, CallbackInfoReturnable<Double> callback) {
        if (tera$replaceLabel(entity, component, x, y, z, range, playerName)) callback.setReturnValue(y);
    }

    @Dynamic("Lunar skips impl$renderLivingLabel when sneaking")
    @Inject(method = "lunar$drawDefaultLabel$v1_8", at = @At("HEAD"), cancellable = true, remap = false, require = 1)
    private void onSneakingLabel(EntityLivingBase entity, @Coerce Object component, double x, double y, double z,
            boolean sneaking, boolean playerName, CallbackInfo callback) {
        if (sneaking && tera$replaceLabel(entity, component, x, y, z,
                (int) RendererLivingEntity.NAME_TAG_RANGE_SNEAK, playerName)) callback.cancel();
    }

    @Unique
    private static boolean tera$replaceLabel(EntityLivingBase entity, Object component, double x, double y, double z,
            int range, boolean playerName) {
        if (!(entity instanceof EntityPlayer) || !EventBus.CLIENT.hasListeners(RenderLabelEvent.class)) return false;
        LunarNametagText name = ((LunarNametagText.Source) entity).tera$nametag();
        String text = name.label(component, playerName, (EntityPlayer) entity);
        if (text == null) return false;
        // Lunar passes the label height. Nametag adds the player's height itself.
        RenderLabelEvent event = new RenderLabelEvent(entity, text, x, y - entity.height - 0.5, z, range);
        EventBus.CLIENT.post(event);
        return event.isCancelled();
    }
}
