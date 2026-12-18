package opentera.mixin;

import java.util.Map;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.network.NetHandlerPlayClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = NetHandlerPlayClient.class)
public interface AccessorNetHandlerPlayClient {
    @Accessor(value = "playerInfoMap")
    Map getPlayerInfoMap();

    @Accessor(value = "guiScreenServer")
    GuiScreen getGuiScreenServer();
}
