package opentera.module.player;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.StringJoiner;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.network.Packet;
import net.minecraft.network.play.client.C00PacketKeepAlive;
import net.minecraft.network.play.client.C02PacketUseEntity;
import net.minecraft.network.play.client.C03PacketPlayer;
import net.minecraft.network.play.client.C07PacketPlayerDigging;
import net.minecraft.network.play.client.C08PacketPlayerBlockPlacement;
import net.minecraft.network.play.client.C09PacketHeldItemChange;
import net.minecraft.network.play.client.C0APacketAnimation;
import net.minecraft.network.play.client.C0BPacketEntityAction;
import net.minecraft.network.play.client.C0DPacketCloseWindow;
import net.minecraft.network.play.client.C0EPacketClickWindow;
import net.minecraft.network.play.client.C16PacketClientStatus;
import net.minecraft.network.play.client.C19PacketResourcePackStatus;
import net.minecraft.util.ChatComponentText;
import opentera.config.BooleanOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.event.AttackEntityEvent;
import opentera.event.ClientTickStartEvent;
import opentera.event.EventBus;
import opentera.event.ItemUseStopEvent;
import opentera.event.MouseAction;
import opentera.event.MouseActionEvent;
import opentera.event.PacketDispatchEvent;
import opentera.event.PacketSendEvent;
import opentera.event.ScreenCloseEvent;
import opentera.event.SlotClickEvent;
import opentera.module.Category;
import opentera.module.Module;
import opentera.util.MessageLevel;
import opentera.util.MessageUtils;
import opentera.util.ModuleUtils;

import static opentera.module.player.PacketAction.*;

public final class PacketOrder implements Module {
    private final Minecraft mc = Minecraft.getMinecraft();
    private final List<PacketAction> sent = new ArrayList<>();
    private final List<PacketAction> dispatched = new ArrayList<>();
    private final Deque<Integer> errors = new ArrayDeque<>();
    private BooleanOption showErrors;
    private BooleanOption disconnect;
    private int tick;
    private boolean disconnectPending;
    private boolean swung;
    private boolean changedSlot;
    private boolean awaitingInteract;
    private Entity interactTarget;

    @Override
    public String getName() {
        return "PacketOrder";
    }

    @Override
    public Category getCategory() {
        return Category.CLIENT;
    }

    @Override
    public String getDescription() {
        return "Holds back actions that would leave a tick's packets in an order no vanilla client sends";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleConfigGroup group = config.getOrCreateGroup("General");
        showErrors = group.addBoolean("Show Errors", true,
                "Whether to name a tick's packets in chat when they went out of order");
        disconnect = group.addBoolean("Disconnect", false,
                "Whether to leave the server once 3 ticks have sent packets out of order within a minute");
        EventBus events = ModuleUtils.events();
        events.register(this, AttackEntityEvent.class, 1, event -> {
            if (!allows(ATTACK)) event.setCancelled(true);
        });
        events.register(this, ClientTickStartEvent.class, event -> onTick());
        events.register(this, ItemUseStopEvent.class, 1, event -> {
            if (!allows(RELEASE)) event.setCancelled(true);
        });
        events.register(this, MouseActionEvent.class, 1, event -> {
            if (event.getAction() == MouseAction.USE && !allows(PLACE)) event.setCancelled(true);
        });
        events.register(this, PacketSendEvent.class, -1, event -> {
            if (!event.isCancelled() && isOpenInventory(event.getPacket()) && !allows(OPEN_INVENTORY)) {
                event.setCancelled(true);
            }
        });
        events.register(this, PacketSendEvent.class, -2, this::onSend);
        events.register(this, PacketDispatchEvent.class, event -> onDispatch(event.getPacket()));
        events.register(this, ScreenCloseEvent.class, 1, event -> {
            if (!allows(CLOSE_INVENTORY)) event.setCancelled(true);
        });
        events.register(this, SlotClickEvent.class, 1, event -> {
            if (!canClick()) event.setCancelled(true);
        });
    }

    public boolean allows(PacketAction action) {
        return allows(sent, action);
    }

    public boolean canClick() {
        return none(sent, OPEN_INVENTORY, PICK_UP, QUICK_MOVE);
    }

    private static boolean none(List<PacketAction> actions, PacketAction... excluded) {
        for (PacketAction action : excluded) {
            if (actions.contains(action)) return false;
        }
        return true;
    }

    static boolean allows(List<PacketAction> actions, PacketAction next) {
        switch (next) {
            case ATTACK:
            case DROP:
                return none(actions, ATTACK, DIG, INTERACT, PLACE, RELEASE, SNEAK, SPRINT, USE);
            case USE:
                return none(actions, DIG, RELEASE, SNEAK, SPRINT)
                        && (!actions.contains(ATTACK) || actions.contains(INTERACT));
            case PLACE:
                return allows(actions, USE) && !actions.contains(USE);
            case RELEASE:
                return none(actions, ATTACK, DIG, INTERACT, PLACE, SNEAK, SPRINT, USE);
            case INTERACT:
                return none(actions, DIG, RELEASE, SNEAK, SPRINT, USE);
            case DIG:
                return none(actions, SNEAK, SPRINT);
            case SPRINT:
                return !actions.contains(SNEAK);
            case SLOT:
                return none(actions, ATTACK, INTERACT, LEAVE_BED, MOUNT_JUMP, OPEN_INVENTORY, PLACE,
                        RELEASE, SNEAK, SPRINT, USE);
            case OPEN_INVENTORY:
                return none(actions, ATTACK, CLICK, CLOSE_INVENTORY, DIG, DROP, INTERACT, PICK_UP, PLACE,
                        QUICK_MOVE, RELEASE, SNEAK, SPRINT, USE);
            case CLICK:
            case CLOSE_INVENTORY:
                return !actions.contains(OPEN_INVENTORY);
            case PICK_UP:
                return none(actions, OPEN_INVENTORY, QUICK_MOVE);
            case QUICK_MOVE:
                return none(actions, OPEN_INVENTORY, PICK_UP);
            default:
                return true;
        }
    }

    static boolean isOpenInventory(Packet<?> packet) {
        return packet instanceof C16PacketClientStatus && ((C16PacketClientStatus) packet).getStatus()
                == C16PacketClientStatus.EnumState.OPEN_INVENTORY_ACHIEVEMENT;
    }

    private static PacketAction action(Packet<?> packet) {
        if (packet instanceof C02PacketUseEntity) {
            return ((C02PacketUseEntity) packet).getAction() == C02PacketUseEntity.Action.ATTACK ? ATTACK : INTERACT;
        }
        if (packet instanceof C08PacketPlayerBlockPlacement) {
            return ((C08PacketPlayerBlockPlacement) packet).getPlacedBlockDirection() == 255 ? USE : PLACE;
        }
        if (packet instanceof C07PacketPlayerDigging) {
            switch (((C07PacketPlayerDigging) packet).getStatus()) {
                case START_DESTROY_BLOCK:
                case ABORT_DESTROY_BLOCK:
                case STOP_DESTROY_BLOCK: return DIG;
                case RELEASE_USE_ITEM: return RELEASE;
                case DROP_ITEM:
                case DROP_ALL_ITEMS: return DROP;
                default: return null;
            }
        }
        if (packet instanceof C09PacketHeldItemChange) return SLOT;
        if (packet instanceof C0BPacketEntityAction) {
            switch (((C0BPacketEntityAction) packet).getAction()) {
                case START_SNEAKING:
                case STOP_SNEAKING: return SNEAK;
                case START_SPRINTING:
                case STOP_SPRINTING: return SPRINT;
                case STOP_SLEEPING: return LEAVE_BED;
                case RIDING_JUMP: return MOUNT_JUMP;
                case OPEN_INVENTORY: return OPEN_INVENTORY;
                default: return null;
            }
        }
        if (packet instanceof C0DPacketCloseWindow) return CLOSE_INVENTORY;
        if (packet instanceof C0EPacketClickWindow) {
            switch (((C0EPacketClickWindow) packet).getMode()) {
                case 0:
                case 6: return PICK_UP;
                case 1: return QUICK_MOVE;
                default: return CLICK;
            }
        }
        return isOpenInventory(packet) ? OPEN_INVENTORY : null;
    }

    private void onTick() {
        tick++;
        sent.clear();
        resetDispatch();
        if (!disconnectPending) return;
        disconnectPending = false;
        errors.clear();
        if (mc.getNetHandler() != null) {
            mc.getNetHandler().getNetworkManager().closeChannel(new ChatComponentText(
                    "Tera left the server: 3 packets went out of order within a minute"));
        }
    }

    private void onSend(PacketSendEvent event) {
        if (event.isCancelled()) return;
        if (event.getPacket() instanceof C03PacketPlayer) {
            sent.clear();
            return;
        }
        PacketAction next = action(event.getPacket());
        if (next != null) sent.add(next);
    }

    private void resetDispatch() {
        dispatched.clear();
        awaitingInteract = false;
        interactTarget = null;
        changedSlot = false;
        swung = false;
    }

    private void onDispatch(Packet<?> packet) {
        if (packet instanceof C00PacketKeepAlive || packet instanceof C19PacketResourcePackStatus) return;
        if (packet instanceof C0APacketAnimation) {
            swung = true;
            changedSlot = false;
            return;
        }
        if (packet instanceof C03PacketPlayer) {
            if (awaitingInteract) report("sent interact at without the interact that follows it");
            resetDispatch();
            return;
        }
        String error = checkOrder(packet);
        if (error != null) report(error);
        if (packet instanceof C02PacketUseEntity) recordInteraction((C02PacketUseEntity) packet);
        if (packet instanceof C09PacketHeldItemChange && !changedSlot) {
            changedSlot = true;
        } else {
            changedSlot = false;
            swung = false;
        }
        PacketAction next = action(packet);
        if (next != null) dispatched.add(next);
    }

    private String checkOrder(Packet<?> packet) {
        if (packet instanceof C02PacketUseEntity) {
            String error = checkEntity((C02PacketUseEntity) packet);
            if (error != null) return error;
        }
        PacketAction next = action(packet);
        if (next == null || allows(dispatched, next)) return null;
        StringJoiner previous = new StringJoiner(", ");
        for (PacketAction entry : dispatched) previous.add(entry.getLabel());
        return "sent " + next.getLabel() + (previous.length() == 0
                ? " out of order" : " after " + previous + " in one tick");
    }

    private Entity resolveTarget(C02PacketUseEntity packet) {
        return mc.theWorld == null ? null : packet.getEntityFromWorld(mc.theWorld);
    }

    private String checkEntity(C02PacketUseEntity packet) {
        if (packet.getAction() == C02PacketUseEntity.Action.ATTACK) {
            return swung ? null : "sent attack without a swing";
        }
        Entity target = resolveTarget(packet);
        if (target instanceof EntityArmorStand) return null;
        if (packet.getAction() == C02PacketUseEntity.Action.INTERACT_AT) {
            return awaitingInteract ? "sent interact at without the interact that follows it" : null;
        }
        if (!awaitingInteract) return "sent interact without a preceding interact at";
        if (target != null && interactTarget != null && target != interactTarget) {
            return "sent interact for a different entity than interact at";
        }
        return null;
    }

    private void recordInteraction(C02PacketUseEntity packet) {
        if (packet.getAction() == C02PacketUseEntity.Action.ATTACK) return;
        Entity target = resolveTarget(packet);
        if (target instanceof EntityArmorStand) return;
        awaitingInteract = packet.getAction() == C02PacketUseEntity.Action.INTERACT_AT;
        interactTarget = awaitingInteract ? target : null;
    }

    private void report(String error) {
        while (!errors.isEmpty() && tick - errors.peekFirst() > 1200) errors.pollFirst();
        if (errors.isEmpty() || errors.peekLast() != tick) {
            errors.addLast(tick);
            disconnectPending = errors.size() >= 3 && disconnect.get();
        }
        if (showErrors.get() && mc.thePlayer != null) MessageUtils.send(MessageLevel.ERROR, "PacketOrder: " + error);
    }
}
