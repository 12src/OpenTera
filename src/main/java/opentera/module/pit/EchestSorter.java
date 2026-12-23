package opentera.module.pit;

import java.util.Comparator;
import java.util.stream.IntStream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.inventory.GuiChest;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ContainerChest;
import net.minecraft.inventory.Slot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.item.ItemTool;
import net.minecraft.network.play.server.S30PacketWindowItems;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.Vec3;
import opentera.config.ModuleConfig;
import opentera.event.EventBus;
import opentera.event.network.PacketReceiveEvent;
import opentera.event.render.RenderScreenEvent;
import opentera.game.HypixelUtils;
import opentera.game.RotationUtils;
import opentera.game.pit.PitItemType;
import opentera.game.pit.PitMysticItem;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ModuleToggle;

public class EchestSorter implements Module {
    private volatile S30PacketWindowItems pending;
    private int lastWindow = -1;

    @Override
    public String getName() {
        return "EchestSorter";
    }

    @Override
    public Category getCategory() {
        return Category.PIT;
    }

    @Override
    public String getDescription() {
        return "Draws the ender chest sorted (mystic swords, bows, pants, weapons, armor, the rest) without moving anything until it is reopened";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleToggle.register(config, false, 0, this::onEnable, this::onDisable);
    }

    public void onEnable() {
        EventBus.CLIENT.register(this, PacketReceiveEvent.class, this::onReceive);
        EventBus.CLIENT.register(this, RenderScreenEvent.class, this::onRender);
    }

    public void onDisable() {
        EventBus.CLIENT.unregister(this);
        pending = null;
    }

    private void onReceive(PacketReceiveEvent event) {
        if (event.getPacket() instanceof S30PacketWindowItems) pending = (S30PacketWindowItems) event.getPacket();
    }

    private void onRender(RenderScreenEvent event) {
        if (!HypixelUtils.isInPit()) return;
        S30PacketWindowItems packet = pending;
        if (packet == null || !(event.getScreen() instanceof GuiChest)) return;
        Container container = ((GuiChest) event.getScreen()).inventorySlots;
        if (container.windowId != packet.func_148911_c() || container.windowId == lastWindow) return;
        ContainerChest chest = (ContainerChest) container;
        if (!chest.getLowerChestInventory().getDisplayName().getUnformattedText().isEmpty() || !nearEnderChest()) return;
        pending = null;
        lastWindow = chest.windowId;
        ItemStack[] items = packet.getItemStacks();
        int size = Math.min(chest.getLowerChestInventory().getSizeInventory(), items.length);
        int[] order = IntStream.range(0, size).boxed()
                .sorted(Comparator.comparingInt((Integer slot) -> group(items[slot]))
                        .thenComparingInt(slot -> priority(items[slot])).thenComparingInt(Integer::intValue))
                .mapToInt(Integer::intValue).toArray();
        for (int i = 0; i < order.length; i++) {
            Slot slot = chest.getSlot(order[i]);
            slot.xDisplayPosition = 8 + i % 9 * 18;
            slot.yDisplayPosition = 18 + i / 9 * 18;
        }
    }

    private static boolean nearEnderChest() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null) return false;
        Vec3 eyes = mc.thePlayer.getPositionEyes(1);
        double reach = mc.playerController.getBlockReachDistance();
        int radius = (int) Math.ceil(reach);
        BlockPos origin = new BlockPos(eyes);
        for (BlockPos pos : BlockPos.getAllInBox(origin.add(-radius, -radius, -radius), origin.add(radius, radius, radius))) {
            if (mc.theWorld.getBlockState(pos).getBlock() != Blocks.ender_chest) continue;
            AxisAlignedBB box = new AxisAlignedBB(pos, pos.add(1, 1, 1));
            if (RotationUtils.distanceSquared(eyes, box) <= reach * reach) return true;
        }
        return false;
    }

    private static int group(ItemStack stack) {
        if (stack == null) return 6;
        PitMysticItem mystic = PitMysticItem.fromItemStack(stack);
        if (mystic != null) {
            if (mystic.getType() == PitItemType.SWORD) return 0;
            if (mystic.getType() == PitItemType.BOW) return 1;
            if (mystic.getType() == PitItemType.PANTS) return 2;
        }
        Item item = stack.getItem();
        if (item instanceof ItemSword || item instanceof ItemTool) return 3;
        return item instanceof ItemArmor ? 4 : 5;
    }

    private static int priority(ItemStack stack) {
        if (stack == null) return 0;
        if (stack.getItem() instanceof ItemArmor) return ((ItemArmor) stack.getItem()).armorType;
        PitMysticItem mystic = PitMysticItem.fromItemStack(stack);
        return mystic == null ? Item.getIdFromItem(stack.getItem()) : -mystic.getTotalLevel();
    }
}
