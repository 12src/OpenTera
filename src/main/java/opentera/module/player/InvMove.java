package opentera.module.player;

import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.inventory.Container;
import net.minecraft.item.ItemStack;
import net.minecraft.network.Packet;
import net.minecraft.network.play.client.C0DPacketCloseWindow;
import net.minecraft.network.play.client.C0EPacketClickWindow;
import net.minecraft.network.play.client.C16PacketClientStatus;
import opentera.config.BooleanOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.event.EventBus;
import opentera.event.client.ClientTickStartEvent;
import opentera.event.gui.ScreenCloseEvent;
import opentera.event.gui.SlotClickEvent;
import opentera.event.network.PacketSendEvent;
import opentera.event.player.PlayerTickStartEvent;
import opentera.game.input.InputUtils;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ModuleToggle;
import opentera.module.pit.swap.ItemSwap;

public final class InvMove implements Module {
    private final Minecraft mc = Minecraft.getMinecraft();
    private final PacketOrder order;
    private final ItemSwap swaps;
    private final Deque<SlotClickEvent> queued = new ArrayDeque<>();
    private BooleanOption release;
    private BooleanOption deferPickup;
    private boolean released;
    private boolean inInventory;
    private boolean replayingQueue;
    private SlotClickEvent pickupCheck;
    private C0EPacketClickWindow pickup;

    public InvMove(PacketOrder order, ItemSwap swaps) {
        this.order = order;
        this.swaps = swaps;
    }

    @Override
    public String getName() {
        return "InvMove";
    }

    @Override
    public Category getCategory() {
        return Category.PLAYER;
    }

    @Override
    public String getDescription() {
        return "Lets you keep moving while your inventory is open";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleConfigGroup group = config.getOrCreateGroup("General");
        release = group.addBoolean("Release", true,
                "Whether the inventory is closed for the server, letting you move again, when a movement key is held with an empty cursor and nothing clicked");
        deferPickup = group.addBoolean("Defer Pick Up", true,
                "Whether picking an item up is applied locally only, and sent together with the click that puts it down");
        ModuleToggle.register(config, false, 0, this::enable, this::disable);
    }

    private void enable() {
        EventBus events = EventBus.CLIENT;
        events.register(this, ClientTickStartEvent.class, -2, event -> tick());
        events.register(this, PacketSendEvent.class, this::onSend);
        events.register(this, PlayerTickStartEvent.class, event -> updateKeys());
        events.register(this, SlotClickEvent.class, 2, this::onClick);
        events.register(this, ScreenCloseEvent.class, this::onClose);
    }

    private void disable() {
        EventBus.CLIENT.unregister(this);
        if (released) reopen();
        reset();
        inInventory = false;
    }

    private void reset() {
        released = false;
        queued.clear();
        pickup = null;
    }

    public boolean isReleased() {
        return released;
    }

    public boolean readyToClick() {
        if (released) {
            reopen();
            return false;
        }
        if (pickup == null) return true;
        if (order.canClick()) {
            mc.getNetHandler().addToSendQueue(pickup);
            pickup = null;
        }
        return false;
    }

    private boolean isPlayerInventory() {
        return mc.currentScreen != null && mc.currentScreen.getClass() == GuiInventory.class;
    }

    private void reopen() {
        if (mc.thePlayer == null || mc.getNetHandler() == null || !order.allows(PacketAction.OPEN_INVENTORY)) return;
        released = false;
        mc.getNetHandler().addToSendQueue(new C16PacketClientStatus(
                C16PacketClientStatus.EnumState.OPEN_INVENTORY_ACHIEVEMENT));
        mc.thePlayer.setSprinting(false);
        KeyBinding.setKeyBindState(mc.gameSettings.keyBindSprint.getKeyCode(), false);
    }

    private KeyBinding[] movementKeys() {
        GameSettings keys = mc.gameSettings;
        return new KeyBinding[]{keys.keyBindForward, keys.keyBindBack, keys.keyBindLeft, keys.keyBindRight, keys.keyBindJump};
    }

    private void updateKeys() {
        if (!isPlayerInventory()) {
            if (inInventory && mc.currentScreen == null) InputUtils.updateMovementKeys();
            inInventory = false;
            return;
        }
        inInventory = true;
        for (KeyBinding key : movementKeys()) {
            KeyBinding.setKeyBindState(key.getKeyCode(), released && InputUtils.isDown(key.getKeyCode()));
        }
    }

    private void tick() {
        if (mc.thePlayer == null || !isPlayerInventory()) {
            reset();
            return;
        }
        if (queued.isEmpty()) {
            if (release.get()) tryRelease();
            return;
        }
        if (!readyToClick()) return;
        while (!queued.isEmpty() && order.canClick()) {
            SlotClickEvent click = queued.removeFirst();
            SlotClickEvent replay = copyClick(click);
            replayingQueue = true;
            EventBus.CLIENT.post(replay);
            replayingQueue = false;
            if (replay.isCancelled()) continue;
            int slot = click.getSlot() == null ? click.getSlotId() : click.getSlot().slotNumber;
            mc.playerController.windowClick(mc.thePlayer.openContainer.windowId, slot, click.getButton(),
                    click.getMode(), mc.thePlayer);
        }
    }

    private void tryRelease() {
        if (released || !order.allows(PacketAction.CLOSE_INVENTORY) || swaps.hasPendingClicks()) return;
        boolean moving = false;
        for (KeyBinding key : movementKeys()) {
            if (InputUtils.isDown(key.getKeyCode())) {
                moving = true;
                break;
            }
        }
        if (!moving || mc.thePlayer.inventory.getItemStack() != null) return;
        for (int slot = 1; slot <= 4; slot++) {
            if (mc.thePlayer.inventoryContainer.getSlot(slot).getHasStack()) return;
        }
        mc.getNetHandler().addToSendQueue(new C0DPacketCloseWindow(0));
        released = true;
    }

    private static SlotClickEvent copyClick(SlotClickEvent click) {
        return new SlotClickEvent(click.getSlot(), click.getSlotId(), click.getButton(), click.getMode());
    }

    private void onClick(SlotClickEvent click) {
        if (click.isCancelled() || click == pickupCheck || replayingQueue) return;
        if (deferPickup.get() && released && queued.isEmpty() && pickup == null && click.getMode() == 0
                && click.getSlot() != null && click.getSlot().getHasStack() && mc.thePlayer.inventory.getItemStack() == null) {
            click.setCancelled(true);
            pickupCheck = copyClick(click);
            EventBus.CLIENT.post(pickupCheck);
            boolean cancelled = pickupCheck.isCancelled();
            pickupCheck = null;
            if (cancelled) return;
            Container container = mc.thePlayer.openContainer;
            int slot = click.getSlot().slotNumber;
            short transaction = container.getNextTransactionID(mc.thePlayer.inventory);
            ItemStack result = container.slotClick(slot, click.getButton(), 0, mc.thePlayer);
            pickup = new C0EPacketClickWindow(container.windowId, slot, click.getButton(), 0, result, transaction);
            return;
        }
        if (queued.isEmpty() && readyToClick()) return;
        click.setCancelled(true);
        queued.addLast(click);
    }

    private void onClose(ScreenCloseEvent event) {
        if (event.isCancelled() || pickup == null) return;
        mc.thePlayer.openContainer.slotClick(pickup.getSlotId(), 0, 0, mc.thePlayer);
        pickup = null;
    }

    private void onSend(PacketSendEvent event) {
        if (event.isCancelled()) return;
        Packet<?> packet = event.getPacket();
        if (PacketAction.isOpenInventory(packet)) {
            if (mc.currentScreen != null || swaps.ownsInventory()) return;
            event.setCancelled(true);
            released = true;
            queued.clear();
        } else if (packet instanceof C0DPacketCloseWindow && released) {
            event.setCancelled(true);
            released = false;
            queued.clear();
        }
    }
}
