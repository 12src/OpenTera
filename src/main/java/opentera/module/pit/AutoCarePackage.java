package opentera.module.pit;

import java.util.Comparator;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.IntStream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.client.gui.inventory.GuiChest;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ContainerChest;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.play.client.C08PacketPlayerBlockPlacement;
import net.minecraft.network.play.server.S30PacketWindowItems;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import opentera.config.BooleanOption;
import opentera.config.ColorOption;
import opentera.config.IntOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.event.EventBus;
import opentera.event.client.ClientTickStartEvent;
import opentera.event.input.InputUpdateStartEvent;
import opentera.event.network.PacketReceiveEvent;
import opentera.event.network.PacketSendEvent;
import opentera.event.player.PickEntityEvent;
import opentera.event.render.DepthMaskEvent;
import opentera.event.render.RenderGlintEvent;
import opentera.event.render.RenderPlayerEndEvent;
import opentera.event.render.RenderPlayerStartEvent;
import opentera.event.render.RenderWorldEvent;
import opentera.game.HypixelUtils;
import opentera.game.RotationUtils;
import opentera.game.pit.PitUtils;
import opentera.mixin.AccessorKeyBinding;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ModuleToggle;
import opentera.module.player.InvMove;
import opentera.module.player.PacketAction;
import opentera.module.player.PacketOrder;
import opentera.render.WorldRenderUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;

public final class AutoCarePackage implements Module {
    private final Minecraft mc = Minecraft.getMinecraft();
    private final PacketOrder order;
    private final InvMove movement;
    private BooleanOption autoClick;
    private BooleanOption autoLoot;
    private ColorOption boxColor;
    private ColorOption outlineColor;
    private BooleanOption hideBlockers;
    private IntOption blockerOpacity;
    private static final Pattern COUNTDOWN = Pattern.compile("^(?:\\d+|OPEN!)$");
    private final Set<UUID> blockers = new HashSet<>();
    private final Set<Integer> taken = new HashSet<>();
    private BlockPos chest;
    private boolean open;
    private boolean alternate;
    private volatile boolean interacting;
    private boolean fading;
    private int window = -1;
    private volatile int updated = -1;

    public AutoCarePackage(PacketOrder order, InvMove movement) {
        this.order = order;
        this.movement = movement;
    }

    @Override
    public String getName() {
        return "AutoCarePackage";
    }

    @Override
    public Category getCategory() {
        return Category.PIT;
    }

    @Override
    public String getDescription() {
        return "Clicks the care package while you look at it and loots it fresh mystics first, then XP and gold, then the rest";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleConfigGroup general = config.getOrCreateGroup("General");
        autoClick = general.addBoolean("Auto Click", true,
                "Whether to alternate left and right clicks on the care package while you look at it");
        autoLoot = general.addBoolean("Auto Loot", true,
                "Whether to take everything out of the care package once it opens");
        ModuleConfigGroup rendering = config.getOrCreateGroup("Rendering");
        boxColor = rendering.addColor("Box Color", 0x80FFAA00,
                "Colour the care package is filled with");
        outlineColor = rendering.addColor("Outline Color", 0x80FFAA00,
                "Colour of the edges of the box");
        hideBlockers = rendering.addBoolean("Hide Blockers", true,
                "Whether players between you and the care package are drawn faintly and clicked through");
        blockerOpacity = rendering.addInt("Blocker Opacity", 25, 0, 100, "%",
                "How solid a player in the way is drawn");
        ModuleToggle.register(config, true, 0, this::enable, this::disable);
    }

    private void enable() {
        EventBus.CLIENT.register(this, ClientTickStartEvent.class, this::tick);
        EventBus.CLIENT.register(this, DepthMaskEvent.class, this::depth);
        EventBus.CLIENT.register(this, InputUpdateStartEvent.class, this::input);
        EventBus.CLIENT.register(this, PacketReceiveEvent.class, this::receive);
        EventBus.CLIENT.register(this, PacketSendEvent.class, this::send);
        EventBus.CLIENT.register(this, PickEntityEvent.class, this::pick);
        EventBus.CLIENT.register(this, RenderGlintEvent.class, this::glint);
        EventBus.CLIENT.register(this, RenderPlayerEndEvent.class, this::end);
        EventBus.CLIENT.register(this, RenderPlayerStartEvent.class, this::start);
        EventBus.CLIENT.register(this, RenderWorldEvent.class, this::render);
    }

    private void disable() {
        EventBus.CLIENT.unregister(this);
        chest = null;
        blockers.clear();
    }

    private void tick(ClientTickStartEvent event) {
        chest = null;
        blockers.clear();
        if (mc.thePlayer == null || !HypixelUtils.isInPit()) return;
        for (Entity entity : mc.theWorld.loadedEntityList) {
            if (!(entity instanceof EntityArmorStand)) continue;
            String text = EnumChatFormatting.getTextWithoutFormattingCodes(entity.getCustomNameTag());
            if (!COUNTDOWN.matcher(text).matches()) continue;
            BlockPos pos = new BlockPos(entity).down();
            if (mc.theWorld.getBlockState(pos).getBlock() != Blocks.chest) continue;
            chest = pos;
            open = text.equals("OPEN!");
            break;
        }
        if (chest == null) return;
        loot();
        if (!hideBlockers.get()) return;
        Vec3 eyes = mc.thePlayer.getPositionEyes(1);
        Vec3 center = new Vec3(chest).addVector(0.5, 0.5, 0.5);
        for (EntityOtherPlayerMP player : HypixelUtils.players()) {
            if (RotationUtils.hitBox(player).calculateIntercept(eyes, center) != null) blockers.add(player.getUniqueID());
        }
    }

    private boolean looking(MovingObjectPosition hit) {
        return hit != null && hit.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK
                && chest.equals(hit.getBlockPos());
    }

    private void pick(PickEntityEvent event) {
        if (hideBlockers.get() && chest != null && looking(mc.objectMouseOver)) event.getEntities().clear();
    }

    private void input(InputUpdateStartEvent event) {
        if (!autoClick.get() || chest == null || mc.currentScreen != null) return;
        MovingObjectPosition hit = mc.objectMouseOver;
        if (!looking(hit)) return;
        alternate = !alternate;
        if (alternate && !open) {
            if (!order.allows(PacketAction.DIG)) return;
            mc.thePlayer.swingItem();
            mc.playerController.clickBlock(chest, hit.sideHit);
            mc.playerController.resetBlockRemoving();
        } else {
            AccessorKeyBinding use = (AccessorKeyBinding) mc.gameSettings.keyBindUseItem;
            use.setPressTime(use.getPressTime() + 1);
        }
    }

    private void receive(PacketReceiveEvent event) {
        if (event.getPacket() instanceof S30PacketWindowItems) {
            updated = ((S30PacketWindowItems) event.getPacket()).func_148911_c();
        }
    }

    private void send(PacketSendEvent event) {
        if (event.getPacket() instanceof C08PacketPlayerBlockPlacement) {
            BlockPos target = chest;
            interacting = target != null && target.equals(((C08PacketPlayerBlockPlacement) event.getPacket()).getPosition());
        }
    }

    private int priority(ItemStack stack) {
        if (PitUtils.isFreshMystic(stack)) return 0;
        if (stack.hasTagCompound()) {
            NBTTagList lore = stack.getTagCompound().getCompoundTag("display").getTagList("Lore", 8);
            for (int i = 0; i < lore.tagCount(); i++) {
                if ("Click to claim!".equals(EnumChatFormatting.getTextWithoutFormattingCodes(lore.getStringTagAt(i)))) return 1;
            }
        }
        return 2;
    }

    private void loot() {
        if (!autoLoot.get() || !interacting || !(mc.currentScreen instanceof GuiChest)) return;
        Container container = mc.thePlayer.openContainer;
        if (!(container instanceof ContainerChest)) return;
        IInventory inventory = ((ContainerChest) container).getLowerChestInventory();
        if (!inventory.getDisplayName().getUnformattedText().isEmpty()) return;
        if (window != container.windowId) {
            window = container.windowId;
            taken.clear();
        }
        if (updated == container.windowId) {
            updated = -1;
            taken.clear();
        }
        if (!order.canClick() || !movement.readyToClick()) return;
        IntStream.range(0, inventory.getSizeInventory())
                .filter(slot -> !taken.contains(slot) && inventory.getStackInSlot(slot) != null)
                .boxed()
                .min(Comparator.comparingInt(slot -> priority(inventory.getStackInSlot(slot))))
                .ifPresent(slot -> {
                    taken.add(slot);
                    mc.playerController.windowClick(container.windowId, slot, 0, 1, mc.thePlayer);
                });
    }

    private void render(RenderWorldEvent event) {
        if (chest == null) return;
        AxisAlignedBB box = new AxisAlignedBB(chest, chest.add(1, 1, 1));
        WorldRenderUtils.fill(box, boxColor.get());
        WorldRenderUtils.outline(box, 1, outlineColor.get());
    }

    private void start(RenderPlayerStartEvent event) {
        if (!blockers.contains(event.getPlayer().getUniqueID())) return;
        fading = true;
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GL11.GL_CONSTANT_ALPHA, GL11.GL_ONE_MINUS_CONSTANT_ALPHA);
        GL14.glBlendColor(0, 0, 0, blockerOpacity.get() / 100f);
        GlStateManager.depthMask(false);
    }

    private void end(RenderPlayerEndEvent event) {
        if (!fading) return;
        fading = false;
        GlStateManager.depthMask(true);
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GlStateManager.disableBlend();
    }

    private void depth(DepthMaskEvent event) {
        if (fading && event.isFlag()) event.setCancelled(true);
    }

    private void glint(RenderGlintEvent event) {
        if (fading) event.setCancelled(true);
    }
}
