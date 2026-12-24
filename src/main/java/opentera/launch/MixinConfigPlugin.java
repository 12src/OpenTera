package opentera.launch;

import java.util.List;
import java.util.Set;
import opentera.platform.lunar.LunarSupport;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

public class MixinConfigPlugin implements IMixinConfigPlugin {
    private boolean lunar;

    @Override
    public void onLoad(String mixinPackage) {
        lunar = LunarSupport.isLoaded();
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (mixinClassName.startsWith("opentera.mixin.lunar.")) return lunar;
        if (mixinClassName.equals("opentera.mixin.MixinEntityRendererCamera")
                || mixinClassName.equals("opentera.mixin.MixinGuiPlayerTabOverlaySort")) {
            return !lunar;
        }
        return true;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, org.spongepowered.asm.lib.tree.ClassNode targetClass,
            String mixinClassName, IMixinInfo mixinInfo) {}

    @Override
    public void postApply(String targetClassName, org.spongepowered.asm.lib.tree.ClassNode targetClass,
            String mixinClassName, IMixinInfo mixinInfo) {}
}
