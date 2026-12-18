package opentera.module.pit;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.entity.EntityLiving;
import net.minecraft.init.Items;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.network.play.client.C08PacketPlayerBlockPlacement;
import net.minecraft.network.play.client.C0EPacketClickWindow;
import net.minecraft.network.play.client.C16PacketClientStatus;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.MovementInput;
import net.minecraft.util.ResourceLocation;
import opentera.config.Anchor;
import opentera.config.BooleanOption;
import opentera.config.DoubleOption;
import opentera.config.EnumOption;
import opentera.config.IntOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.event.CameraTurnEvent;
import opentera.event.ClientTickStartEvent;
import opentera.event.EventBus;
import opentera.event.FocusLossEvent;
import opentera.event.MovementInputUpdateEvent;
import opentera.event.PacketSendEvent;
import opentera.event.RenderScreenEvent;
import opentera.mixin.AccessorMinecraft;
import opentera.mixin.AccessorPlayerControllerMP;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.player.InvMove;
import opentera.module.player.PacketAction;
import opentera.module.player.PacketOrder;
import opentera.pit.PitEnchantment;
import opentera.pit.PitEnchantmentType;
import opentera.pit.PitMysticItem;
import opentera.ui.ItemSwapWidget;
import opentera.ui.WidgetUtils;
import opentera.util.MessageLevel;
import opentera.util.MessageUtils;
import opentera.util.ModuleUtils;
import opentera.util.PitUtils;

public final class ItemSwap implements Module {
    // Negative targets are equipment positions. Container slots 5..8 run from helmet to boots.
    private static final int[] TARGET_ORDER = {-2, -1, -3, -4, 0, 1, 2, 3, 4, 5, 6, 7, 8};
    private static final Predicate<ItemStack> SPADE = PitUtils::isCombatSpade;
    private static final Predicate<ItemStack> SWORD = stack -> stack != null && stack.getItem() == Items.diamond_sword;
    private static final Predicate<ItemStack> ENCHANTED_SWORD = SWORD.and(ItemStack::isItemEnchanted);

    private final Minecraft mc = Minecraft.getMinecraft();
    private final PacketOrder order;
    private final InvMove movement;
    private final MysticSwap phoenix = new MysticSwap(this, "AutoPhoenix", PitEnchantmentType.P_PHOENIX, 30, "Prefer Over AutoPod");
    private final MysticSwap pod = new MysticSwap(this, "AutoPod", PitEnchantmentType.P_ESCAPE_POD, 31, null);
    private final List<SwapRequest> requests = new ArrayList<>();
    private final SwapRequest manual = new SwapRequest(this, 0);
    private final Map<Integer, Predicate<ItemStack>> originals = new HashMap<>();
    private final Map<Integer, ItemStack> observed = new HashMap<>();
    private final Set<Integer> claimed = new HashSet<>();
    private final Set<Integer> restoring = new HashSet<>();
    private final Deque<SwapClick> clicks = new ArrayDeque<>();
    private final int[] blockCounts = new int[9];
    private final long[] lastPlacement = new long[9];

    private EnumOption rendering;
    private BooleanOption messages;
    private BooleanOption sound;
    private IntOption volume;
    private DoubleOption pitch;
    private BooleanOption autoWorkspace;
    private IntOption workspace;
    private IntOption swapDelay;
    private IntOption closeDelay;

    private WorldClient world;
    private SwapInventoryScreen inventory;
    private int source;
    private Predicate<ItemStack> expected;
    private int clickWait;
    private int closeWait;
    private String message;

    public ItemSwap(PacketOrder order) {
        this.order = order;
        movement = new InvMove(order, this);
    }

    public InvMove movement() {
        return movement;
    }

    public MysticSwap phoenix() {
        return phoenix;
    }

    public MysticSwap pod() {
        return pod;
    }

    @Override
    public String getName() {
        return "ItemSwap";
    }

    @Override
    public Category getCategory() {
        return Category.CLIENT;
    }

    @Override
    public String getDescription() {
        return "Drives every swap the Pit (Swap) modules ask for, and holds the timing they share";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleConfigGroup general = config.getOrCreateGroup("General");
        rendering = general.addEnum("Rendering Mode", 0, Arrays.asList("Transparent", "Normal"),
                "Whether the inventory a swap opens is drawn");
        messages = general.addBoolean("Show Messages", true, "Whether to name every item a swap equips in chat");
        sound = general.addBoolean("Swap Sound", true, "Whether to play a button click for every slot a swap touches");
        volume = general.addInt("Volume", 100, 0, 100, "%", "How loud that click is");
        pitch = general.addDouble("Pitch", 2.0, 0.5, 2.0, 1, "x", "How high that click is");
        autoWorkspace = general.addBoolean("Auto Select Workspace Slot", true,
                "Whether to pick the workspace slot automatically, skipping slots holding a Funky Feather or a player head");
        workspace = general.addInt("Workspace Slot", 2, 1, 9, "",
                "Hotbar slot an item deeper in the inventory passes through on its way to being worn or used");
        ModuleConfigGroup timing = config.getOrCreateGroup("Timing");
        swapDelay = timing.addInt("Swap Delay", 1, 1, 20, " t", "How long to wait between the clicks of a swap");
        closeDelay = timing.addInt("Close Delay", 1, 1, 20, " t", "How long to wait before closing the inventory a swap opened");
        ModuleConfigGroup hud = config.getOrCreateGroup("HUD");
        BooleanOption show = hud.addBoolean("Show HUD", true,
                "Whether to show on screen if your Escape Pod and Phoenix are still there to use");
        ItemSwapWidget widget = new ItemSwapWidget(hud.addBoolean("Vanilla Font", true,
                "Whether to draw the item swap HUD with Minecraft's own font"), pod, phoenix);
        WidgetUtils.register(config, hud, widget, "EventList", Anchor.TOP_RIGHT, Anchor.BOTTOM_RIGHT, 0, -16, false);
        show.observe(visible -> {
            if (visible) WidgetUtils.show(widget);
            else WidgetUtils.hide(widget);
        });
        if (show.get()) WidgetUtils.show(widget);

        requests.add(manual);
        EventBus events = ModuleUtils.events();
        events.register(this, CameraTurnEvent.class, event -> {
            if (inSwapScreen()) event.setCancelled(true);
        });
        events.register(this, ClientTickStartEvent.class, -1, event -> tick());
        events.register(this, FocusLossEvent.class, event -> {
            if (inSwapScreen()) event.setCancelled(true);
        });
        events.register(this, MovementInputUpdateEvent.class, event -> {
            if (!inSwapScreen()) return;
            MovementInput input = event.getMovementInput();
            input.moveForward = 0;
            input.moveStrafe = 0;
            input.jump = false;
            input.sneak = false;
        });
        events.register(this, PacketSendEvent.class, -2, this::onSend);
        events.register(this, RenderScreenEvent.class, event -> {
            if (inventory != null && event.getScreen() == inventory && rendering.get() == 0) event.setCancelled(true);
        });
    }

    public static int armorSlot(ItemStack stack) {
        return stack != null && stack.getItem() instanceof ItemArmor ? EntityLiving.getArmorPosition(stack) : 0;
    }

    public static List<String> enchantments(ItemStack stack) {
        PitMysticItem mystic = PitMysticItem.fromItemStack(stack);
        if (mystic == null) return Collections.emptyList();
        List<String> names = new ArrayList<>();
        for (PitEnchantment enchantment : mystic.getEnchantments()) {
            names.add(enchantment.getType().getName() + " " + enchantment.getLevel());
        }
        Collections.sort(names);
        return names;
    }

    public static Predicate<ItemStack> identity(ItemStack stack) {
        if (stack == null) return item -> item == null;
        int nonce = PitMysticItem.getNonce(stack);
        return nonce == 0 ? identity(stack.getDisplayName(), 0, 0, null)
                : identity(stack.getDisplayName(), nonce, PitMysticItem.getMaxLives(stack), enchantments(stack));
    }

    public static Predicate<ItemStack> identity(String name, int nonce, int maxLives, List<String> enchantments) {
        return item -> item != null && item.getDisplayName().equals(name)
                && PitMysticItem.getNonce(item) == nonce
                && (maxLives == 0 || PitMysticItem.getMaxLives(item) == maxLives)
                && (enchantments == null || enchantments.equals(enchantments(item)));
    }

    public static int findSlot(Predicate<ItemStack> matches) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null) return -1;
        int best = -1;
        int count = 0;
        for (int i = 0; i < 36; i++) {
            ItemStack stack = mc.thePlayer.inventory.mainInventory[i];
            if (!matches.test(stack)) continue;
            int size = stack == null ? 0 : stack.stackSize;
            if (best == -1 || size > count) {
                best = i;
                count = size;
            }
        }
        return best;
    }

    public static boolean isEquipped(Predicate<ItemStack> matches) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null) return false;
        for (ItemStack stack : mc.thePlayer.inventory.armorInventory) {
            if (stack != null && matches.test(stack)) return true;
        }
        return false;
    }

    public static boolean inPlace(int slot, Predicate<ItemStack> matches) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null) return false;
        ItemStack stack = slot < 0 ? mc.thePlayer.inventory.armorInventory[-slot - 1]
                : mc.thePlayer.inventory.mainInventory[slot];
        if (!matches.test(stack)) return false;
        if (stack == null || stack.stackSize >= stack.getMaxStackSize()) return true;
        int best = findSlot(matches);
        return best == -1 || mc.thePlayer.inventory.mainInventory[best].stackSize <= stack.stackSize;
    }

    public static boolean available(Predicate<ItemStack> matches) {
        return findSlot(matches) != -1 || isEquipped(matches);
    }

    public static Predicate<ItemStack> weapon(boolean preferSword) {
        if (!preferSword && available(SPADE)) return SPADE;
        if (available(ENCHANTED_SWORD)) return ENCHANTED_SWORD;
        if (available(SWORD)) return SWORD;
        return preferSword && available(SPADE) ? SPADE : null;
    }

    public int blockCount(int slot) {
        ItemStack stack = mc.thePlayer.inventory.mainInventory[slot];
        if (stack == null || !(stack.getItem() instanceof ItemBlock)) return 0;
        return Minecraft.getSystemTime() - lastPlacement[slot] < 2000
                ? Math.min(blockCounts[slot], stack.stackSize) : stack.stackSize;
    }

    private void onSend(PacketSendEvent event) {
        if (event.isCancelled()) return;
        if (event.getPacket() instanceof C0EPacketClickWindow) {
            Arrays.fill(lastPlacement, 0);
        } else if (event.getPacket() instanceof C08PacketPlayerBlockPlacement) {
            C08PacketPlayerBlockPlacement packet = (C08PacketPlayerBlockPlacement) event.getPacket();
            if (packet.getPlacedBlockDirection() == 255 || packet.getStack() == null
                    || !(packet.getStack().getItem() instanceof ItemBlock)) return;
            int slot = ((AccessorPlayerControllerMP) mc.playerController).getCurrentPlayerItem();
            blockCounts[slot] = Math.max(0, blockCount(slot) - 1);
            lastPlacement[slot] = Minecraft.getSystemTime();
        }
    }

    SwapRequest request(Object owner, int priority) {
        release(owner);
        SwapRequest request = new SwapRequest(owner, priority);
        requests.add(request);
        requests.sort(Comparator.comparingInt(SwapRequest::getPriority).reversed());
        return request;
    }

    void release(Object owner) {
        requests.removeIf(request -> request != manual && request.owner == owner);
    }

    public Predicate<ItemStack> equip(int slot, Predicate<ItemStack> target) {
        Predicate<ItemStack> previous;
        if (manual.targets.containsKey(slot)) previous = manual.targets.get(slot);
        else if (originals.containsKey(slot)) previous = originals.get(slot);
        else previous = identity(stackAt(slot));
        manual.target(slot, target);
        restoring.remove(slot);
        return previous;
    }

    public void restore(int slot, Predicate<ItemStack> previous) {
        manual.target(slot, previous);
        restoring.add(slot);
    }

    public boolean hasManualTarget(int slot) {
        return manual.targets.containsKey(slot) && !restoring.contains(slot);
    }

    public boolean ownsInventory() {
        return inventory != null;
    }

    private boolean inSwapScreen() {
        return ownsInventory() && mc.currentScreen == inventory;
    }

    public boolean hasPendingClicks() {
        return !clicks.isEmpty();
    }

    boolean hasHigherPriority(int slot, int priority) {
        for (SwapRequest request : requests) {
            if (request.priority > priority && request.targets.containsKey(slot)) return true;
        }
        return false;
    }

    public boolean isClaimed(int slot) {
        for (SwapRequest request : requests) {
            if (request != manual && request.targets.containsKey(slot)) return true;
        }
        return false;
    }

    private ItemStack stackAt(int slot) {
        return slot < 0 ? mc.thePlayer.inventory.armorInventory[-slot - 1] : mc.thePlayer.inventory.mainInventory[slot];
    }

    private static int containerSlot(int index) {
        return index < 9 ? index + 36 : index;
    }

    private int nextTarget() {
        for (int slot : TARGET_ORDER) {
            for (SwapRequest request : requests) {
                if (!request.targets.containsKey(slot)) continue;
                Predicate<ItemStack> target = request.targets.get(slot);
                if (!inPlace(slot, target)) {
                    source = findSlot(target);
                    if (source != -1) {
                        expected = target;
                        return slot;
                    }
                }
                break;
            }
        }
        return 9;
    }

    private boolean updateClaims() {
        for (int slot : TARGET_ORDER) {
            if (!originals.containsKey(slot)) remember(slot, stackAt(slot));
        }
        boolean added = false;
        for (int slot : TARGET_ORDER) {
            if (isClaimed(slot)) {
                claimed.add(slot);
            } else if (claimed.remove(slot) && !manual.targets.containsKey(slot)) {
                restore(slot, originals.get(slot));
                added = true;
            }
        }
        return added;
    }

    private void remember(int slot, ItemStack stack) {
        observed.put(slot, stack);
        originals.put(slot, identity(stack));
    }

    private void refreshOriginals() {
        for (int slot : TARGET_ORDER) {
            if (isClaimed(slot) || manual.targets.containsKey(slot)) continue;
            ItemStack stack = stackAt(slot);
            if (observed.get(slot) != stack) remember(slot, stack);
        }
    }

    public int workspaceSlot() {
        if (autoWorkspace.get()) {
            for (int i = 8; i >= 0; i--) {
                if (i == mc.thePlayer.inventory.currentItem || isClaimed(i) || manual.targets.containsKey(i)) continue;
                ItemStack stack = stackAt(i);
                if (stack == null || stack.getItem() != Items.feather && stack.getItem() != Items.skull) return i;
            }
        }
        return workspace.get() - 1;
    }

    private void plan(int target) {
        if (target >= 0) {
            clicks.add(new SwapClick(containerSlot(source), target));
        } else if (source < 9) {
            clicks.add(new SwapClick(9 + target, source));
        } else {
            int hotbar = workspaceSlot();
            clicks.add(new SwapClick(containerSlot(source), hotbar));
            clicks.add(new SwapClick(9 + target, hotbar));
            clicks.add(new SwapClick(containerSlot(source), hotbar));
        }
        ItemStack stack = stackAt(source);
        if (stack != null && !restoring.contains(target)) {
            message = stack.getDisplayName() + EnumChatFormatting.RESET + " has been equipped";
        }
    }

    private boolean openInventory() {
        if (mc.currentScreen instanceof GuiInventory) return true;
        if (mc.currentScreen != null || mc.getNetHandler() == null || !order.allows(PacketAction.OPEN_INVENTORY)) {
            return false;
        }
        inventory = new SwapInventoryScreen(mc.thePlayer);
        ((AccessorPlayerControllerMP) mc.playerController).syncCurrentPlayItem();
        mc.getNetHandler().addToSendQueue(new C16PacketClientStatus(
                C16PacketClientStatus.EnumState.OPEN_INVENTORY_ACHIEVEMENT));
        mc.displayGuiScreen(inventory);
        if (mc.thePlayer.isUsingItem()) mc.playerController.onStoppedUsingItem(mc.thePlayer);
        clickWait = swapDelay.get();
        return true;
    }

    private void forgetInventory() {
        inventory = null;
        ((AccessorMinecraft) mc).setLeftClickCounter(0);
    }

    private boolean clearCursor() {
        if (mc.thePlayer.inventory.getItemStack() == null) return true;
        int empty = mc.thePlayer.inventory.getFirstEmptyStack();
        if (empty == -1) return true;
        if (order.canClick()) click(containerSlot(empty), 0, 0);
        return false;
    }

    private void closeInventory() {
        if (inventory == null) return;
        if (!inSwapScreen()) {
            forgetInventory();
            return;
        }
        if (!order.allows(PacketAction.CLOSE_INVENTORY) || !clearCursor() || closeWait-- > 0) return;
        forgetInventory();
        mc.thePlayer.closeScreen();
    }

    private void discardPlan() {
        clicks.clear();
        message = null;
        expected = null;
    }

    private void tick() {
        if (mc.thePlayer == null || mc.theWorld == null || mc.playerController == null || mc.theWorld != world) {
            world = mc.theWorld;
            discardPlan();
            manual.targets.clear();
            originals.clear();
            observed.clear();
            claimed.clear();
            restoring.clear();
            forgetInventory();
            return;
        }
        if (inventory != null && !inSwapScreen()) forgetInventory();
        if (mc.playerController.isInCreativeMode()) {
            discardPlan();
            closeInventory();
            return;
        }
        boolean added = updateClaims();
        if (clicks.isEmpty()) {
            manual.targets.entrySet().removeIf(entry ->
                    inPlace(entry.getKey(), entry.getValue()) || findSlot(entry.getValue()) == -1);
            restoring.retainAll(manual.targets.keySet());
            int target = nextTarget();
            if (target == 9) {
                refreshOriginals();
                if (!added) closeInventory();
                return;
            }
            if (mc.currentScreen != null && !(mc.currentScreen instanceof GuiInventory)) return;
            plan(target);
        }
        if (!openInventory()) {
            discardPlan();
            return;
        }
        if (clickWait-- > 0 || !order.canClick() || !movement.readyToClick()) return;
        if (inSwapScreen() ? !clearCursor() : mc.thePlayer.inventory.getItemStack() != null) return;
        // Only the first click reads the original source. Later clicks move the displaced stack back.
        if (expected != null && !expected.test(stackAt(source))) {
            discardPlan();
            return;
        }
        expected = null;
        SwapClick next = clicks.removeFirst();
        click(next.slotId, next.button, 2);
        clickWait = swapDelay.get() - 1;
        closeWait = closeDelay.get() - 1;
        if (message != null && clicks.isEmpty()) {
            if (messages.get()) MessageUtils.send(MessageLevel.INFO, message);
            message = null;
        }
    }

    private void click(int slot, int button, int mode) {
        mc.playerController.windowClick(0, slot, button, mode, mc.thePlayer);
        if (sound.get()) {
            mc.getSoundHandler().playSound(new SwapSound(volume, new ResourceLocation("gui.button.press"),
                    1, (float) pitch.get(), 0, 0, 0));
        }
    }
}
