package opentera.module.pit.swap;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.InventoryPlayer;
import opentera.config.IntOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.event.EventBus;
import opentera.event.client.ClientTickStartEvent;
import opentera.event.player.AttackEntityEvent;
import opentera.game.HypixelUtils;
import opentera.game.pit.PitEnchantmentType;
import opentera.game.pit.PitUtils;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ModuleToggle;
import opentera.module.profile.ProfileList;

public final class AutoDark implements Module {
    private final ItemSwap swaps;
    private final DarkSwap dark;
    private final ProfileList enemy;
    private final ProfileList truce;
    private IntOption hitWindow;
    private IntOption range;
    private IntOption targetHealth;
    private IntOption threatHealth;
    private IntOption selfHealth;
    private final Map<UUID, Integer> attacked = new HashMap<>();
    private final Map<UUID, Integer> hurtBy = new HashMap<>();
    private int tick;
    private boolean active;
    private boolean blocked;

    public AutoDark(ItemSwap swaps, DarkSwap dark, ProfileList enemy, ProfileList truce) {
        this.swaps = swaps;
        this.dark = dark;
        this.enemy = enemy;
        this.truce = truce;
    }

    @Override
    public String getName() {
        return "AutoDark";
    }

    @Override
    public Category getCategory() {
        return Category.PIT_SWAP;
    }

    @Override
    public String getDescription() {
        return "Wears your dark pants the way DarkSwap does while a low player on Escape Pod or Phoenix is near";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleConfigGroup general = config.getOrCreateGroup("General");
        hitWindow = general.addInt("Hit Window", 100, 1, 600, " t",
                "How long a hit between you and a player counts them as in the fight");
        range = general.addInt("Range", 8, 1, 64, " b",
                "Distance within which a player is considered");
        targetHealth = general.addInt("Target Health", 6, 1, 20, " HP",
                "Health below which a player you are fighting on Escape Pod or Phoenix brings the dark pants on");
        threatHealth = general.addInt("Threat Health", 10, 1, 20, " HP",
                "Health above which a player fighting you keeps the dark pants off, and a target takes them off");
        selfHealth = general.addInt("Self Health", 12, 1, 20, " HP",
                "Health below which the dark pants stay off");
        ModuleToggle.register(config, false, 0, this::enable, this::disable);
    }

    private void enable() {
        EventBus.CLIENT.register(this, ClientTickStartEvent.class, event -> update());
        EventBus.CLIENT.register(this, AttackEntityEvent.class, event -> {
            if (!event.isCancelled()) attacked.put(event.getTarget().getUniqueID(), tick);
        });
    }

    private void disable() {
        EventBus.CLIENT.unregister(this);
        clear();
    }

    private void clear() {
        swaps.release(this);
        attacked.clear();
        hurtBy.clear();
        active = false;
        blocked = false;
    }

    private void update() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || mc.theWorld == null) {
            clear();
            return;
        }
        tick++;
        attacked.values().removeIf(time -> tick - time > hitWindow.get());
        hurtBy.values().removeIf(time -> tick - time > hitWindow.get());
        List<EntityOtherPlayerMP> players = HypixelUtils.players();
        if (mc.thePlayer.hurtTime != 0 && mc.thePlayer.hurtTime == mc.thePlayer.maxHurtTime) {
            double nearest = 4;
            EntityOtherPlayerMP source = null;
            for (EntityOtherPlayerMP player : players) {
                double distance = mc.thePlayer.getDistanceToEntity(player);
                if (distance > nearest) continue;
                nearest = distance;
                source = player;
            }
            if (source != null) hurtBy.put(source.getUniqueID(), tick);
        }
        active = shouldWear(players);
        blocked = active && (blocked || manualConflict());
        if (!active || blocked || !dark.request(this, -1)) swaps.release(this);
    }

    private boolean manualConflict() {
        for (int slot = -2; slot < InventoryPlayer.getHotbarSize(); slot++) {
            if (dark.wants(slot) && swaps.hasManualTarget(slot)) return true;
        }
        return false;
    }

    private static float health(EntityLivingBase player) {
        return player.getHealth() + player.getAbsorptionAmount();
    }

    private boolean recentHit(Map<UUID, Integer> hits, UUID player) {
        Integer last = hits.get(player);
        return last != null && tick - last <= hitWindow.get();
    }

    private boolean shouldWear(List<EntityOtherPlayerMP> players) {
        Minecraft mc = Minecraft.getMinecraft();
        if (health(mc.thePlayer) < selfHealth.get()) return false;
        boolean target = false;
        for (EntityOtherPlayerMP player : players) {
            UUID id = player.getUniqueID();
            if (truce.contains(id) || mc.thePlayer.getDistanceToEntity(player) > range.get()) continue;
            boolean listed = enemy.contains(id);
            float hp = health(player);
            if ((listed || recentHit(hurtBy, id)) && hp > threatHealth.get()) return false;
            if (!listed && !recentHit(attacked, id)) continue;
            if (hp >= (active ? threatHealth.get() : targetHealth.get())) continue;
            target |= PitUtils.hasEnchantment(player, PitEnchantmentType.P_ESCAPE_POD)
                    || PitUtils.hasEnchantment(player, PitEnchantmentType.P_PHOENIX);
        }
        return target;
    }
}
