package opentera;

import java.io.IOException;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import opentera.config.Config;
import opentera.config.ConfigStore;
import opentera.event.EventBus;
import opentera.event.world.WorldUnloadEvent;
import opentera.game.HypixelUtils;
import opentera.module.KeyBindings;
import opentera.module.Module;
import opentera.module.Modules;
import opentera.module.macro.Macro;
import opentera.module.pit.swap.ItemBind;
import org.apache.logging.log4j.LogManager;

@Mod(modid = "tera", name = "OpenTera", version = "dev", acceptableRemoteVersions = "*", clientSideOnly = true)
public final class OpenTeraMod {
    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        Config config = new Config();
        ConfigStore store = new ConfigStore();
        ClientModules modules = new ClientModules();
        Modules.install(config, store, modules.all);
        KeyBindings.configure(config,
                () -> modules.macros.getMacros().stream().map(Macro::getKeys),
                () -> modules.swaps.getBinds().stream().map(ItemBind::getKeys));
        for (Module module : modules.all) {
            module.init(config.getOrCreateModule(module.getName()));
        }
        loadDefaultConfig(config, store);
        EventBus.CLIENT.register(HypixelUtils.class, WorldUnloadEvent.class, ignored -> HypixelUtils.clearPlayerCache());
    }

    private static void loadDefaultConfig(Config config, ConfigStore store) {
        try {
            store.load(config, store.getActiveName());
        } catch (IOException failure) {
            LogManager.getLogger(OpenTeraMod.class).error("Failed to load default config", failure);
        }
    }
}
