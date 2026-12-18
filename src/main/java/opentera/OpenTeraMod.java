package opentera;

import java.io.IOException;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import opentera.command.CommandDispatcher;
import opentera.config.Config;
import opentera.config.ConfigStore;
import opentera.event.WorldUnloadEvent;
import opentera.module.ClickGui;
import opentera.module.Hud;
import opentera.module.ItemBind;
import opentera.module.Macro;
import opentera.module.MacroSwap;
import opentera.module.Macros;
import opentera.module.ModHider;
import opentera.module.Module;
import opentera.module.ModuleListHud;
import opentera.module.PlayerStats;
import opentera.module.ProfileList;
import opentera.module.combat.AttributeSwap;
import opentera.module.combat.AutoClicker;
import opentera.module.combat.Backtrack;
import opentera.module.combat.Displace;
import opentera.module.combat.Focus;
import opentera.module.combat.HitTickSync;
import opentera.module.combat.JumpReset;
import opentera.module.combat.KeepSprint;
import opentera.module.combat.KillAura;
import opentera.module.combat.NoHitDelay;
import opentera.module.combat.SmartTarget;
import opentera.module.pit.AutoCarePackage;
import opentera.module.pit.AutoDark;
import opentera.module.pit.AutoQuickMaths;
import opentera.module.pit.BetterMegaLongbow;
import opentera.module.pit.BetterTelebow;
import opentera.module.pit.BetterTooltip;
import opentera.module.pit.BetterVolley;
import opentera.module.pit.BowStreaker;
import opentera.module.pit.DarkSwap;
import opentera.module.pit.Denicker;
import opentera.module.pit.DropNotify;
import opentera.module.pit.EchestSorter;
import opentera.module.pit.EventListHud;
import opentera.module.pit.FastFix;
import opentera.module.pit.IdentityHider;
import opentera.module.pit.ItemEsp;
import opentera.module.pit.ItemSwap;
import opentera.module.pit.LobbySearch;
import opentera.module.pit.LowLifeAlert;
import opentera.module.pit.PantsColor;
import opentera.module.pit.PerkHud;
import opentera.module.pit.PickSwap;
import opentera.module.pit.PinTimer;
import opentera.module.pit.PodEsp;
import opentera.module.pit.ProximityAlert;
import opentera.module.pit.Refiller;
import opentera.module.pit.RightClickSwap;
import opentera.module.pit.RingHelper;
import opentera.module.pit.ServerHud;
import opentera.module.pit.SewerEsp;
import opentera.module.pit.SmartBlock;
import opentera.module.pit.SpireTracker;
import opentera.module.pit.StereoDisabler;
import opentera.module.pit.StreakStatsHud;
import opentera.module.pit.TelebowEsp;
import opentera.module.pit.TelebowNoRotate;
import opentera.module.pit.ThreatListHud;
import opentera.module.pit.Tracers;
import opentera.module.pit.VenomHitCounterHud;
import opentera.module.pit.VenomSwap;
import opentera.module.pit.VenomTimer;
import opentera.module.player.AutoFish;
import opentera.module.player.AutoTool;
import opentera.module.player.AutoUse;
import opentera.module.player.BanAlert;
import opentera.module.player.Blink;
import opentera.module.player.FastPlace;
import opentera.module.player.PacketOrder;
import opentera.module.player.SafeWalk;
import opentera.module.player.Scaffold;
import opentera.module.player.Stasis;
import opentera.module.player.Timer;
import opentera.module.player.ToggleSprint;
import opentera.module.visuals.ArmorHud;
import opentera.module.visuals.BarrierViewer;
import opentera.module.visuals.Chams;
import opentera.module.visuals.CombatHud;
import opentera.module.visuals.Crosshair;
import opentera.module.visuals.CustomFov;
import opentera.module.visuals.Freecam;
import opentera.module.visuals.FullBright;
import opentera.module.visuals.HealthHud;
import opentera.module.visuals.Nametag;
import opentera.module.visuals.NoHurtCam;
import opentera.module.visuals.PlayerEsp;
import opentera.module.visuals.PotionHud;
import opentera.module.visuals.ViewClip;
import opentera.util.HypixelUtils;
import opentera.util.ModuleUtils;
import opentera.util.TargetUtils;
import org.apache.logging.log4j.LogManager;

@Mod(modid = "tera", name = "OpenTera", version = "dev", acceptableRemoteVersions = "*", clientSideOnly = true)
public final class OpenTeraMod {
    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        Config config = new Config();
        ConfigStore store = new ConfigStore();
        Macros macros = Macros.forRegistration();
        PacketOrder order = new PacketOrder();
        ItemSwap items = new ItemSwap(order);
        DarkSwap dark = new DarkSwap(items);
        MacroSwap swaps = MacroSwap.forRegistration(items, dark);
        ProfileList enemy = ProfileList.enemy();
        ProfileList truce = ProfileList.truce();
        ProfileList watch = ProfileList.watch();
        VenomTimer venom = new VenomTimer(enemy, watch, truce);
        Denicker aliases = new Denicker();
        enemy.setAliases(aliases);
        truce.setAliases(aliases);
        watch.setAliases(aliases);
        PlayerStats stats = new PlayerStats(aliases);
        PinTimer pins = new PinTimer(venom, enemy, watch, truce);
        Focus focus = new Focus(enemy, watch);
        TargetUtils targeting = new TargetUtils(truce, focus);
        AttributeSwap attributes = new AttributeSwap();
        KeepSprint keepSprint = new KeepSprint();
        Displace displace = new Displace(keepSprint);
        HitTickSync sync = new HitTickSync();
        Blink blink = new Blink();
        KillAura aura = new KillAura(targeting, attributes, order, displace, sync);
        Timer timer = new Timer();
        Stasis stasis = new Stasis();
        Scaffold scaffold = new Scaffold(items, order, stasis);
        CommandDispatcher commands = new CommandDispatcher(macros, swaps, enemy, truce, watch, stats);
        List<Module> modules = Collections.unmodifiableList(Arrays.asList(
                new ArmorHud(), attributes, new AutoCarePackage(order, items.movement()), new AutoClicker(attributes, aura),
                new AutoDark(items, dark, enemy, truce), new AutoFish(), items.phoenix(), items.pod(), new AutoQuickMaths(),
                new AutoTool(items, dark, order, aura), new AutoUse(items, order), new Backtrack(targeting, aura, blink), new BanAlert(),
                new BarrierViewer(), new BetterMegaLongbow(), new BetterTelebow(), new BetterTooltip(),
                new BetterVolley(order, timer), blink, new BowStreaker(order), new Chams(enemy, watch, truce),
                new ClickGui(), new CombatHud(focus, venom, pins), commands, new Crosshair(), new CustomFov(), dark,
                aliases, displace, new DropNotify(enemy, watch, truce), new EchestSorter(), enemy, new EventListHud(),
                new FastFix(items), new FastPlace(), focus, new Freecam(), new FullBright(), new HealthHud(), sync,
                new Hud(), new IdentityHider(), items.movement(), new ItemEsp(), items, new JumpReset(), keepSprint,
                aura, new LobbySearch(aliases, enemy, watch), new LowLifeAlert(), swaps, macros, new ModHider(),
                new ModuleListHud(), new Nametag(enemy, watch, truce, focus, venom, pins), new NoHitDelay(), new NoHurtCam(),
                order, new PantsColor(), new PerkHud(), new PickSwap(items, dark), pins, new PlayerEsp(enemy, watch, truce),
                stats, new PodEsp(), new PotionHud(), new ProximityAlert(enemy, watch, truce),
                new Refiller(items, order, scaffold), new RightClickSwap(items, dark, swaps, order), new RingHelper(),
                new SafeWalk(), scaffold, new ServerHud(), new SewerEsp(), new SmartBlock(), new SmartTarget(aura, truce, focus),
                new SpireTracker(), stasis, new StereoDisabler(), new StreakStatsHud(), new TelebowEsp(venom, enemy, watch, truce),
                new TelebowNoRotate(), new ThreatListHud(enemy, watch, truce, aliases), timer,
                new ToggleSprint(keepSprint, items.movement()), new Tracers(enemy, watch, truce), truce,
                new VenomHitCounterHud(venom), new VenomSwap(items, dark), venom, new ViewClip(), watch));
        ModuleUtils.connect(config, store, modules, ModuleUtils.events(),
                () -> macros.getMacros().stream().map(Macro::getKeys),
                () -> swaps.getBinds().stream().map(ItemBind::getKeys));
        for (Module module : modules) {
            module.init(config.getOrCreateModule(module.getName()));
        }
        try {
            store.load(config, store.getActiveName());
        } catch (IOException failure) {
            LogManager.getLogger(OpenTeraMod.class).error("Failed to load default config", failure);
        }
        ModuleUtils.events().register(HypixelUtils.class, WorldUnloadEvent.class,
                ignored -> HypixelUtils.clearPlayerCache());
    }
}
