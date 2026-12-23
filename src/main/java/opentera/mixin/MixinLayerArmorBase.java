package opentera.mixin;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.renderer.entity.layers.LayerArmorBase;
import net.minecraft.entity.EntityLivingBase;
import opentera.event.EventBus;
import opentera.event.render.RenderGlintEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LayerArmorBase.class)
public class MixinLayerArmorBase {

    @Inject(method = "renderGlint", at = @At("HEAD"), cancellable = true)
    public void onArmorGlint(EntityLivingBase entity, ModelBase model, float limbSwing, float limbSwingAmount,
            float partialTicks, float ageInTicks, float netHeadYaw, float headPitch, float scale,
            CallbackInfo callback) {
        RenderGlintEvent event = new RenderGlintEvent();
        EventBus.CLIENT.post(event);
        if (event.isCancelled()) callback.cancel();
    }
}
