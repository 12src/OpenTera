package opentera.module.pit;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.network.play.server.S01PacketJoinGame;
import net.minecraft.network.play.server.S07PacketRespawn;
import net.minecraft.util.EnumChatFormatting;
import opentera.config.DoubleOption;
import opentera.config.IntOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.event.ClientTickStartEvent;
import opentera.event.PacketReceiveEvent;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ProfileList;
import opentera.util.HypixelUtils;
import opentera.util.MessageLevel;
import opentera.util.MessageUtils;
import opentera.util.ModuleUtils;
import opentera.util.PitUtils;

public final class DropNotify implements Module {
    private final ProfileList enemy;
    private final ProfileList watch;
    private final ProfileList truce;
    private IntOption volume;
    private DoubleOption dropPitch;
    private DoubleOption joinPitch;
    private final List<DropWatch> watches = new ArrayList<>();
    private int quietTicks;

    public DropNotify(ProfileList enemy, ProfileList watch, ProfileList truce) {
        this.enemy = enemy;
        this.watch = watch;
        this.truce = truce;
    }

    @Override
    public String getName() {
        return "DropNotify";
    }

    @Override
    public Category getCategory() {
        return Category.PIT;
    }

    @Override
    public String getDescription() {
        return "Announces when a listed player leaves the Pit spawn or joins the lobby";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleConfigGroup general = config.getOrCreateGroup("General");
        volume = general.addInt("Volume", 100, 0, 100, "%",
                "How loud those sounds are");
        dropPitch = general.addDouble("Drop Pitch", 0.7, 0.5, 2, 1, "x",
                "How high the drop sound is");
        joinPitch = general.addDouble("Join Pitch", 1, 0.5, 2, 1, "x",
                "How high the join sound is");
        addWatch(config, "Enemy", enemy, true);
        addWatch(config, "Watch", watch, true);
        addWatch(config, "Truce", truce, false);
        ModuleUtils.init(config, false, 0, this::enable, this::disable);
    }

    private void addWatch(ModuleConfig config, String label, ProfileList profiles, boolean sound) {
        String listed = "Whether to announce a listed " + label.toLowerCase(Locale.ROOT);
        ModuleConfigGroup group = config.getOrCreateGroup(label);
        watches.add(new DropWatch(profiles,
                group.addBoolean("Notify " + label + " Drop", true, listed + " leaving the Pit spawn"),
                group.addBoolean("Notify " + label + " Join", true, listed + " joining the lobby"),
                group.addBoolean(label + " Drop Sound", sound, "Whether an anvil sound plays along with that drop message"),
                group.addBoolean(label + " Join Sound", sound, "Whether an anvil sound plays along with that join message")));
    }

    private void enable() {
        ModuleUtils.events().register(this, ClientTickStartEvent.class, event -> tick());
        ModuleUtils.events().register(this, PacketReceiveEvent.class, event -> {
            if (event.getPacket() instanceof S01PacketJoinGame || event.getPacket() instanceof S07PacketRespawn) {
                quietTicks = 100;
            }
        });
    }

    private void disable() {
        ModuleUtils.events().unregister(this);
        clear();
    }

    private void clear() {
        for (DropWatch group : watches) {
            group.presentEntityNames = Collections.emptySet();
            group.listedNames = Collections.emptySet();
        }
    }

    private void tick() {
        if (Minecraft.getMinecraft().thePlayer == null || !HypixelUtils.isInPit()) {
            clear();
            return;
        }
        List<NetworkPlayerInfo> tab = HypixelUtils.tabPlayers();
        Map<UUID, EntityOtherPlayerMP> players = HypixelUtils.playersById();
        Set<UUID> handled = new HashSet<>();
        for (DropWatch group : watches) {
            Set<String> listed = new HashSet<>();
            Set<String> spawn = new HashSet<>();
            Set<String> dropped = new HashSet<>();
            for (NetworkPlayerInfo info : tab) {
                UUID id = info.getGameProfile().getId();
                if (handled.contains(id) || !group.profiles.contains(id)) continue;
                handled.add(id);
                String name = info.getGameProfile().getName();
                listed.add(name);
                EntityOtherPlayerMP player = players.get(id);
                boolean wasInSpawn = group.presentEntityNames.contains(name);
                if (player == null ? wasInSpawn : PitUtils.inSpawn(player)) spawn.add(name);
                else if (wasInSpawn) dropped.add(name);
            }
            Set<String> joined = new HashSet<>(listed);
            joined.removeAll(group.listedNames);
            group.presentEntityNames = spawn;
            group.listedNames = listed;
            if (group.dropOption.get()) {
                announce(MessageLevel.WARNING, dropped, " has dropped", dropPitch, group.dropSoundOption.get());
            }
            if (group.joinOption.get()) {
                announce(MessageLevel.INFO, joined, " has joined", joinPitch, group.joinSoundOption.get());
            }
        }
        if (quietTicks > 0) quietTicks--;
    }

    private void announce(MessageLevel level, Set<String> names, String action, DoubleOption pitch, boolean sound) {
        if (names.isEmpty() || quietTicks > 0) return;
        if (sound) Minecraft.getMinecraft().thePlayer.playSound("random.anvil_land", volume.get() / 100f, (float) pitch.get());
        for (String name : names) MessageUtils.send(level, HypixelUtils.tabName(name) + EnumChatFormatting.WHITE + action);
    }
}
