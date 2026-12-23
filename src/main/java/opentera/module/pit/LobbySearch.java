package opentera.module.pit;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityOtherPlayerMP;
import opentera.config.BooleanOption;
import opentera.config.EnumOption;
import opentera.config.IntOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.config.StringOption;
import opentera.event.EventBus;
import opentera.event.client.ClientTickStartEvent;
import opentera.game.HypixelUtils;
import opentera.game.chat.MessageLevel;
import opentera.game.chat.MessageUtils;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ModuleToggle;
import opentera.module.profile.ProfileList;

public final class LobbySearch implements Module {
    private final Minecraft mc = Minecraft.getMinecraft();
    private final Denicker aliases;
    private final ProfileList enemy;
    private final ProfileList watch;
    private EnumOption mode;
    private BooleanOption stopAutomatically;
    private BooleanOption useHomeCommand;
    private IntOption playDelay;
    private IntOption lobbyDelay;
    private IntOption maxPlayers;
    private StringOption targets;
    private IntOption maxEnemyCount;
    private IntOption minPlayerCount;
    private int elapsed;
    private int playerCount;
    private int enemyCount;
    private boolean matched;

    public LobbySearch(Denicker aliases, ProfileList enemy, ProfileList watch) {
        this.aliases = aliases;
        this.enemy = enemy;
        this.watch = watch;
    }

    @Override
    public String getName() {
        return "LobbySearch";
    }

    @Override
    public Category getCategory() {
        return Category.PIT;
    }

    @Override
    public String getDescription() {
        return "Hops from lobby to lobby until it lands in one that matches";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleConfigGroup general = config.getOrCreateGroup("General");
        mode = general.addEnum("Mode", 0, Arrays.asList("Dead Lobby", "Stalker", "Streak"),
                "What the lobby has to hold for the search to stop");
        stopAutomatically = general.addBoolean("Stop Automatically", true,
                "Whether finding a lobby turns the module off instead of leaving you in it");
        useHomeCommand = general.addBoolean("Use Home Command", true,
                "Whether to leave a lobby with /home rather than /l");
        playDelay = general.addInt("Play Delay", 80, 20, 200, " t",
                "How long to wait before sending /play pit again");
        lobbyDelay = general.addInt("Lobby Delay", 20, 20, 200, " t",
                "How long to wait before leaving a lobby that does not match");
        ModuleConfigGroup deadlobby = config.getOrCreateGroup("Dead Lobby");
        maxPlayers = deadlobby.addInt("Max Players", 10, 1, 100, "",
                "How many players the lobby may hold at most");
        ModuleConfigGroup stalker = config.getOrCreateGroup("Stalker");
        targets = stalker.addString("Targets", "",
                "Comma separated names to look for, matched against a nick's real name too");
        ModuleConfigGroup streak = config.getOrCreateGroup("Streak");
        maxEnemyCount = streak.addInt("Max Enemy Count", 0, 0, 50, "",
                "How many players on the enemy or watch list the lobby may hold at most");
        minPlayerCount = streak.addInt("Min Player Count", 40, 1, 100, "",
                "How many players the lobby has to hold at least");
        ModuleToggle.register(config, false, 0, this::enable, this::disable);
    }

    private void enable() {
        matched = false;
        playerCount = enemyCount = elapsed = 0;
        EventBus.CLIENT.register(this, ClientTickStartEvent.class, this::update);
    }

    private void disable() {
        EventBus.CLIENT.unregister(this);
        if (mc.currentScreen instanceof LobbySearchScreen) mc.displayGuiScreen(null);
    }

    @Override
    public String getSuffix() {
        return mode.getSelected();
    }

    public void stop() {
        ModuleToggle.enabled(this).set(false);
    }

    public String status() {
        String prefix = mode.getSelected() + " · ";
        if (!HypixelUtils.isInPit()) return prefix + "joining the pit";
        return prefix + playerCount + " players" + (mode.get() == 2 ? " · " + enemyCount + " enemies" : "");
    }

    private List<String> names() {
        List<String> names = new ArrayList<>();
        for (String name : targets.get().split(",")) {
            String target = name.trim();
            if (!target.isEmpty()) names.add(target);
        }
        return names;
    }

    private String found(List<EntityOtherPlayerMP> players) {
        if (mode.get() == 1) {
            List<String> matches = new ArrayList<>();
            List<String> targets = names();
            for (EntityOtherPlayerMP player : players) {
                String alias = aliases.aliasName(player.getUniqueID());
                for (String target : targets) {
                    if (target.equalsIgnoreCase(player.getName())) matches.add("§e" + player.getName() + "§f");
                    else if (target.equalsIgnoreCase(alias)) matches.add("§e" + player.getName() + " (" + alias + ")§f");
                    else continue;
                    break;
                }
            }
            return matches.isEmpty() ? null : "§fFound " + String.join(", ", matches);
        }
        if (mode.get() == 2 && (playerCount < minPlayerCount.get() || enemyCount > maxEnemyCount.get())) return null;
        if (mode.get() != 2 && playerCount > maxPlayers.get()) return null;
        return "§fFound a lobby with §e" + playerCount + "§f players"
                + (mode.get() == 2 ? " and §e" + enemyCount + "§f enemies" : "");
    }

    private void update(ClientTickStartEvent event) {
        if (mc.thePlayer == null) {
            stop();
            return;
        }
        elapsed++;
        if (!(mc.currentScreen instanceof LobbySearchScreen)) mc.displayGuiScreen(new LobbySearchScreen(this));
        if (mode.get() == 1 && names().isEmpty()) {
            MessageUtils.send(MessageLevel.ERROR, "LobbySearch has no targets to look for");
            stop();
            return;
        }
        List<EntityOtherPlayerMP> players = HypixelUtils.players();
        playerCount = players.size();
        enemyCount = 0;
        for (EntityOtherPlayerMP player : players) {
            UUID id = player.getUniqueID();
            if (enemy.contains(id) || watch.contains(id)) enemyCount++;
        }
        boolean inPit = HypixelUtils.isInPit();
        String result = inPit && elapsed >= 20 ? found(players) : null;
        boolean wasMatched = matched;
        matched = result != null;
        if (matched) {
            if (!wasMatched) MessageUtils.send(MessageLevel.INFO, result);
            if (stopAutomatically.get()) stop();
            return;
        }
        if (inPit) {
            if (elapsed < lobbyDelay.get()) return;
            mc.thePlayer.sendChatMessage(useHomeCommand.get() ? "/home" : "/l");
        } else {
            if (elapsed < playDelay.get()) return;
            mc.thePlayer.sendChatMessage("/play pit");
        }
        elapsed = 0;
    }
}
