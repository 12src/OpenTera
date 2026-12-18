package opentera.mixin;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.client.network.NetworkPlayerInfo;
import opentera.event.TabEntryEvent;
import opentera.util.ModuleUtils;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(NetHandlerPlayClient.class)
public class MixinNetHandlerPlayClient {

    @Inject(method = "getPlayerInfoMap", at = @At("RETURN"), cancellable = true)
    public void filterTabEntries(CallbackInfoReturnable<Collection<NetworkPlayerInfo>> callback) {
        Collection<NetworkPlayerInfo> entries = callback.getReturnValue();
        List<NetworkPlayerInfo> visible = new ArrayList<>(entries.size());
        for (NetworkPlayerInfo info : entries) {
            if (!isHidden(info)) visible.add(info);
        }
        if (visible.size() != entries.size()) callback.setReturnValue(visible);
    }

    @Inject(method = "getPlayerInfo(Ljava/util/UUID;)Lnet/minecraft/client/network/NetworkPlayerInfo;", at = @At("RETURN"), cancellable = true)
    public void filterPlayerByUuid(UUID uuid, CallbackInfoReturnable<NetworkPlayerInfo> callback) {
        if (isHidden(callback.getReturnValue())) callback.setReturnValue(null);
    }

    @Inject(method = "getPlayerInfo(Ljava/lang/String;)Lnet/minecraft/client/network/NetworkPlayerInfo;", at = @At("RETURN"), cancellable = true)
    public void filterPlayerByName(String name, CallbackInfoReturnable<NetworkPlayerInfo> callback) {
        if (isHidden(callback.getReturnValue())) callback.setReturnValue(null);
    }

    private static boolean isHidden(NetworkPlayerInfo info) {
        if (info == null) return false;
        TabEntryEvent event = new TabEntryEvent(info);
        ModuleUtils.events().post(event);
        return event.isCancelled();
    }
}
