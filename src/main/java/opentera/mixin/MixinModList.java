package opentera.mixin;

import java.util.List;
import java.util.Map;
import net.minecraftforge.fml.common.ModContainer;
import net.minecraftforge.fml.common.network.handshake.FMLHandshakeMessage.ModList;
import opentera.event.ModListEvent;
import opentera.util.ModuleUtils;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ModList.class)
public class MixinModList {
    @Shadow(remap = false)
    private Map<String, String> modTags;

    @Inject(method = "<init>(Ljava/util/List;)V", at = @At("RETURN"))
    public void onModList(List<ModContainer> mods, CallbackInfo callback) {
        ModuleUtils.events().post(new ModListEvent(modTags));
    }
}
