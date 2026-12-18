package opentera.module.visuals;

import java.util.UUID;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.client.renderer.GlStateManager;
import opentera.config.BooleanOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.event.RenderPlayerEndEvent;
import opentera.event.RenderPlayerStartEvent;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ProfileList;
import opentera.pit.PitEnchantmentType;
import opentera.util.HypixelUtils;
import opentera.util.ModuleUtils;
import opentera.util.PitUtils;

public final class Chams implements Module {
    private final ProfileList enemy;
    private final ProfileList watch;
    private final ProfileList truce;
    private BooleanOption showEnemies;
    private BooleanOption showWatched;
    private BooleanOption showTruces;
    private BooleanOption showRegularity;
    private BooleanOption showFrench;
    private BooleanOption showSomber;
    private BooleanOption showHunters;
    private BooleanOption showStreaks;
    private BooleanOption showNicked;
    private BooleanOption showOthers;
    private BooleanOption hideSpawn;

    public Chams(ProfileList enemy, ProfileList watch, ProfileList truce) {
        this.enemy = enemy;
        this.watch = watch;
        this.truce = truce;
    }

    @Override
    public String getName() {
        return "Chams";
    }

    @Override
    public Category getCategory() {
        return Category.VISUALS;
    }

    @Override
    public String getDescription() {
        return "Draws player models on top of the world so they show through walls";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleConfigGroup general = config.getOrCreateGroup("General");
        showEnemies = general.addBoolean("Show Enemies", true,
                "Whether to draw players on the enemy list through walls");
        showWatched = general.addBoolean("Show Watched", true,
                "Whether to draw players on the watch list through walls");
        showTruces = general.addBoolean("Show Truces", true,
                "Whether to draw players on the truce list through walls");
        showRegularity = general.addBoolean("Show Regularity", true,
                "Whether to draw players wearing Regularity pants through walls");
        showFrench = general.addBoolean("Show French", true,
                "Whether to draw players wearing Do it like the French pants through walls");
        showSomber = general.addBoolean("Show Somber", true,
                "Whether to draw players wearing Somber pants through walls");
        showHunters = general.addBoolean("Show Bounty Hunters", true,
                "Whether to draw players wearing golden pants through walls");
        showStreaks = general.addBoolean("Show Mega Streaks", true,
                "Whether to draw players on a mega streak through walls");
        showNicked = general.addBoolean("Show Nicked", true,
                "Whether to draw players hiding behind a nick through walls");
        showOthers = general.addBoolean("Show Others", true,
                "Whether to draw players on neither list through walls");
        hideSpawn = general.addBoolean("Hide In Spawn", true,
                "Whether to drop players standing inside the Pit spawn");
        ModuleUtils.init(config, true, 0, this::enable, () -> ModuleUtils.events().unregister(this));
    }

    private void enable() {
        ModuleUtils.events().register(this, RenderPlayerStartEvent.class, event -> {
            if (!visible(event.getPlayer())) return;
            GlStateManager.enablePolygonOffset();
            GlStateManager.doPolygonOffset(1, -2500000);
        });
        ModuleUtils.events().register(this, RenderPlayerEndEvent.class, event -> {
            if (!visible(event.getPlayer())) return;
            GlStateManager.doPolygonOffset(1, 2500000);
            GlStateManager.disablePolygonOffset();
        });
    }

    private boolean visible(AbstractClientPlayer player) {
        if (!(player instanceof EntityOtherPlayerMP) || !HypixelUtils.isPlayer((EntityOtherPlayerMP) player)) return false;
        if (hideSpawn.get() && PitUtils.inSpawn(player)) return false;
        if (showRegularity.get() && PitUtils.hasEnchantment(player, PitEnchantmentType.P_REGULARITY)) return true;
        if (showFrench.get() && PitUtils.hasEnchantment(player, PitEnchantmentType.P_DO_IT_LIKE_THE_FRENCH)) return true;
        if (showSomber.get() && PitUtils.hasEnchantment(player, PitEnchantmentType.P_SOMBER)) return true;
        if (showHunters.get() && PitUtils.wearsGoldPants(player)) return true;
        if (showStreaks.get() && PitUtils.onStreak(player)) return true;
        UUID id = player.getUniqueID();
        if (showNicked.get() && HypixelUtils.isSyntheticId(id)) return true;
        if (enemy.contains(id)) return showEnemies.get();
        if (watch.contains(id)) return showWatched.get();
        if (truce.contains(id)) return showTruces.get();
        return showOthers.get();
    }
}
