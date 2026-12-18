package opentera.module.pit;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.util.EnumChatFormatting;
import opentera.config.BooleanOption;
import opentera.config.DoubleOption;
import opentera.config.IntOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.event.PlayerTickEndEvent;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ProfileList;
import opentera.pit.PitEnchantmentType;
import opentera.util.HypixelUtils;
import opentera.util.MessageLevel;
import opentera.util.MessageUtils;
import opentera.util.ModuleUtils;
import opentera.util.PitUtils;

public final class ProximityAlert implements Module {
    private final ProfileList enemy;
    private final ProfileList watch;
    private final ProfileList truce;
    private BooleanOption alertEnemies;
    private BooleanOption alertWatched;
    private BooleanOption alertVenom;
    private BooleanOption ignoreTruced;
    private BooleanOption ignoreSpawn;
    private BooleanOption showInChat;
    private IntOption radius;
    private IntOption volume;
    private IntOption minDelay;
    private IntOption maxDelay;
    private DoubleOption maxPitch;
    private DoubleOption minPitch;
    private int elapsed = -1;
    private boolean repeat;

    public ProximityAlert(ProfileList enemy, ProfileList watch, ProfileList truce) {
        this.enemy = enemy;
        this.watch = watch;
        this.truce = truce;
    }

    @Override
    public String getName() {
        return "ProximityAlert";
    }

    @Override
    public Category getCategory() {
        return Category.PIT;
    }

    @Override
    public String getDescription() {
        return "Pulses a sound that rises in pitch as a listed player or a Venom wearer closes in";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleConfigGroup targets = config.getOrCreateGroup("Targets");
        alertEnemies = targets.addBoolean("Alert Enemies", true,
                "Whether players on the enemy list set off the alert");
        alertWatched = targets.addBoolean("Alert Watched", true,
                "Whether players on the watch list set off the alert");
        alertVenom = targets.addBoolean("Alert Venom", true,
                "Whether players wearing Combo: Venom pants set off the alert on their own; any alerting Venom wearer makes it pulse twice");
        ignoreTruced = targets.addBoolean("Ignore Truced", true,
                "Whether a Venom wearer on the truce list is left alone");
        ignoreSpawn = targets.addBoolean("Ignore Spawn", true,
                "Whether players standing in spawn are left alone, and the alert stays quiet while you are in spawn");
        ModuleConfigGroup general = config.getOrCreateGroup("General");
        showInChat = general.addBoolean("Show In Chat", true,
                "Whether each pulse also names the players and their distance in chat");
        radius = general.addInt("Radius", 40, 1, 100, "m",
                "How close a player has to be to set off the alert");
        volume = general.addInt("Volume", 100, 0, 100, "%",
                "How loud the alert is");
        minDelay = general.addInt("Min Delay", 20, 2, 200, " t",
                "Gap between pulses with the closest player right on top of you");
        maxDelay = general.addInt("Max Delay", 40, 2, 200, " t",
                "Gap between pulses with the closest player at the edge of the radius");
        maxPitch = general.addDouble("Max Pitch", 2, 0.5, 2, 1, "x",
                "Pitch of the alert with the closest player right on top of you");
        minPitch = general.addDouble("Min Pitch", 0.5, 0.5, 2, 1, "x",
                "Pitch of the alert with the closest player at the edge of the radius");
        ModuleUtils.init(config, false, 0, this::enable, this::disable);
    }

    private void enable() {
        ModuleUtils.events().register(this, PlayerTickEndEvent.class, event -> tick());
    }

    private void disable() {
        ModuleUtils.events().unregister(this);
        reset();
    }

    private void reset() {
        elapsed = -1;
        repeat = false;
    }

    private static EnumChatFormatting color(double ratio) {
        if (ratio < 1.0 / 3) return EnumChatFormatting.RED;
        return ratio < 2.0 / 3 ? EnumChatFormatting.YELLOW : EnumChatFormatting.GREEN;
    }

    private static double interpolate(double start, double end, double ratio) {
        return start + (end - start) * ratio;
    }

    private void tick() {
        Minecraft mc = Minecraft.getMinecraft();
        if (ignoreSpawn.get() && PitUtils.inSpawn(mc.thePlayer)) {
            reset();
            return;
        }
        double range = radius.get();
        double nearest = range;
        boolean doublePulse = false;
        List<String> names = new ArrayList<>();
        for (EntityOtherPlayerMP player : HypixelUtils.players()) {
            double distance = player.getDistanceToEntity(mc.thePlayer);
            if (distance > range || (ignoreSpawn.get() && PitUtils.inSpawn(player))) continue;
            UUID id = player.getUniqueID();
            boolean venom = PitUtils.hasEnchantment(player, PitEnchantmentType.P_COMBO_VENOM);
            boolean venomAlert = alertVenom.get() && venom && !(ignoreTruced.get() && truce.contains(id));
            if (!venomAlert && !(alertEnemies.get() && enemy.contains(id))
                    && !(alertWatched.get() && watch.contains(id))) continue;
            doublePulse |= venom;
            nearest = Math.min(nearest, distance);
            String location = PitUtils.inSpawn(player) ? PitUtils.distanceLabel(player)
                    : color(distance / range) + " " + Math.round(distance) + "m " + PitUtils.direction(player);
            names.add(HypixelUtils.tabName(player.getName()) + EnumChatFormatting.GRAY + " (" + location
                    + EnumChatFormatting.GRAY + ")");
        }
        if (names.isEmpty()) {
            reset();
            return;
        }
        double ratio = nearest / range;
        float pitch = (float) interpolate(maxPitch.get(), minPitch.get(), ratio);
        if (repeat) {
            repeat = false;
            mc.thePlayer.playSound("note.pling", volume.get() / 100f, pitch);
        }
        if (elapsed >= 0 && ++elapsed < interpolate(minDelay.get(), maxDelay.get(), ratio)) return;
        elapsed = 0;
        repeat = doublePulse;
        mc.thePlayer.playSound("note.pling", volume.get() / 100f, pitch);
        if (showInChat.get()) MessageUtils.send(MessageLevel.WARNING, String.join(EnumChatFormatting.GRAY + ", ", names));
    }
}
