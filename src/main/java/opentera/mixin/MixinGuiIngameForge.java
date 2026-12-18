package opentera.mixin;

import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraftforge.client.GuiIngameForge;
import opentera.event.ExperienceEvent;
import opentera.event.RenderHighlightTipEvent;
import opentera.util.ModuleUtils;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(GuiIngameForge.class)
public class MixinGuiIngameForge {

    @ModifyArg(method = "renderToolHightlight", index = 2, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/FontRenderer;drawStringWithShadow(Ljava/lang/String;FFI)I"))
    public float getHighlightY(float y) {
        RenderHighlightTipEvent event = new RenderHighlightTipEvent(y);
        ModuleUtils.events().post(event);
        return event.getY();
    }

    @Unique
    private static ExperienceEvent postExperience(EntityPlayerSP player) {
        ExperienceEvent event = new ExperienceEvent(player.experienceLevel, player.experience);
        ModuleUtils.events().post(event);
        return event;
    }

    @Redirect(method = "renderExperience", at = @At(value = "FIELD",
            target = "Lnet/minecraft/client/entity/EntityPlayerSP;experience:F", opcode = Opcodes.GETFIELD))
    public float getExperienceProgress(EntityPlayerSP player) {
        return postExperience(player).getProgress();
    }

    @Redirect(method = "renderExperience", at = @At(value = "FIELD",
            target = "Lnet/minecraft/client/entity/EntityPlayerSP;experienceLevel:I", opcode = Opcodes.GETFIELD))
    public int getExperienceLevel(EntityPlayerSP player) {
        return postExperience(player).getLevel();
    }
}
