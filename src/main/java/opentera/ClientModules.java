package opentera;

import java.util.Arrays;
import java.util.List;
import opentera.command.builtin.CommandDispatcher;
import opentera.module.Module;
import opentera.module.client.ClickGui;
import opentera.module.client.Hud;
import opentera.module.client.ModHider;
import opentera.module.client.ModuleListHud;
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
import opentera.module.combat.TargetUtils;
import opentera.module.macro.Macros;
import opentera.module.pit.AutoCarePackage;
import opentera.module.pit.AutoQuickMaths;
import opentera.module.pit.BetterTooltip;
import opentera.module.pit.Denicker;
import opentera.module.pit.DropNotify;
import opentera.module.pit.EchestSorter;
import opentera.module.pit.IdentityHider;
import opentera.module.pit.ItemEsp;
import opentera.module.pit.LobbySearch;
import opentera.module.pit.LowLifeAlert;
import opentera.module.pit.PantsColor;
import opentera.module.pit.PodEsp;
import opentera.module.pit.ProximityAlert;
import opentera.module.pit.RingHelper;
import opentera.module.pit.SewerEsp;
import opentera.module.pit.SmartBlock;
import opentera.module.pit.StereoDisabler;
import opentera.module.pit.Tracers;
import opentera.module.pit.bow.BetterMegaLongbow;
import opentera.module.pit.bow.BetterTelebow;
import opentera.module.pit.bow.BetterVolley;
import opentera.module.pit.bow.BowStreaker;
import opentera.module.pit.bow.TelebowEsp;
import opentera.module.pit.bow.TelebowNoRotate;
import opentera.module.pit.hud.EventListHud;
import opentera.module.pit.hud.PerkHud;
import opentera.module.pit.hud.ServerHud;
import opentera.module.pit.hud.StreakStatsHud;
import opentera.module.pit.hud.ThreatListHud;
import opentera.module.pit.hud.VenomHitCounterHud;
import opentera.module.pit.swap.AutoDark;
import opentera.module.pit.swap.DarkSwap;
import opentera.module.pit.swap.FastFix;
import opentera.module.pit.swap.ItemSwap;
import opentera.module.pit.swap.MacroSwap;
import opentera.module.pit.swap.PickSwap;
import opentera.module.pit.swap.Refiller;
import opentera.module.pit.swap.RightClickSwap;
import opentera.module.pit.swap.VenomSwap;
import opentera.module.pit.tracking.PinTimer;
import opentera.module.pit.tracking.SpireTracker;
import opentera.module.pit.tracking.VenomTimer;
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
import opentera.module.profile.PlayerStats;
import opentera.module.profile.PlayerLists;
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

final class ClientModules {
    final Macros macros;
    final MacroSwap swaps;
    final List<Module> all;

    ClientModules() {
        macros = Macros.forRegistration();
        PacketOrder order = new PacketOrder();
        ItemSwap items = new ItemSwap(order);
        DarkSwap dark = new DarkSwap(items);
        swaps = MacroSwap.forRegistration(items, dark);
        Denicker aliases = new Denicker();
        PlayerLists lists = new PlayerLists(aliases);
        VenomTimer venom = new VenomTimer(lists);
        PlayerStats stats = new PlayerStats(aliases);
        PinTimer pins = new PinTimer(venom, lists);
        Focus focus = new Focus(lists.enemy, lists.watch);
        TargetUtils targeting = new TargetUtils(lists.truce, focus);
        AttributeSwap attributes = new AttributeSwap();
        KeepSprint keepSprint = new KeepSprint();
        Displace displace = new Displace(keepSprint);
        HitTickSync sync = new HitTickSync();
        Blink blink = new Blink();
        KillAura aura = new KillAura(targeting, attributes, order, displace, sync);
        Timer timer = new Timer();
        Stasis stasis = new Stasis();
        Scaffold scaffold = new Scaffold(items, order, stasis);
        CommandDispatcher commands = new CommandDispatcher(macros, swaps, lists, stats);
        // Equal-priority listeners run in module initialization order.
        all = Arrays.asList(
                new ArmorHud(),
                attributes,
                new AutoCarePackage(order, items.movement()),
                new AutoClicker(attributes, aura),
                new AutoDark(items, dark, lists.enemy, lists.truce),
                new AutoFish(),
                items.phoenix(),
                items.pod(),
                new AutoQuickMaths(),
                new AutoTool(items, dark, order, aura),
                new AutoUse(items, order),
                new Backtrack(targeting, aura, blink),
                new BanAlert(),
                new BarrierViewer(),
                new BetterMegaLongbow(),
                new BetterTelebow(),
                new BetterTooltip(),
                new BetterVolley(order, timer),
                blink,
                new BowStreaker(order),
                new Chams(lists),
                new ClickGui(),
                new CombatHud(focus, venom, pins),
                commands,
                new Crosshair(),
                new CustomFov(),
                dark,
                aliases,
                displace,
                new DropNotify(lists),
                new EchestSorter(),
                lists.enemy,
                new EventListHud(),
                new FastFix(items),
                new FastPlace(),
                focus,
                new Freecam(),
                new FullBright(),
                new HealthHud(),
                sync,
                new Hud(),
                new IdentityHider(),
                items.movement(),
                new ItemEsp(),
                items,
                new JumpReset(),
                keepSprint,
                aura,
                new LobbySearch(aliases, lists.enemy, lists.watch),
                new LowLifeAlert(),
                swaps,
                macros,
                new ModHider(),
                new ModuleListHud(),
                new Nametag(lists, focus, venom, pins),
                new NoHitDelay(),
                new NoHurtCam(),
                order,
                new PantsColor(),
                new PerkHud(),
                new PickSwap(items, dark),
                pins,
                new PlayerEsp(lists),
                stats,
                new PodEsp(),
                new PotionHud(),
                new ProximityAlert(lists),
                new Refiller(items, order, scaffold),
                new RightClickSwap(items, dark, swaps, order),
                new RingHelper(),
                new SafeWalk(),
                scaffold,
                new ServerHud(),
                new SewerEsp(),
                new SmartBlock(),
                new SmartTarget(aura, lists.truce, focus),
                new SpireTracker(),
                stasis,
                new StereoDisabler(),
                new StreakStatsHud(),
                new TelebowEsp(venom, lists),
                new TelebowNoRotate(),
                new ThreatListHud(lists, aliases),
                timer,
                new ToggleSprint(keepSprint, items.movement()),
                new Tracers(lists),
                lists.truce,
                new VenomHitCounterHud(venom),
                new VenomSwap(items, dark),
                venom,
                new ViewClip(),
                lists.watch);
    }
}
