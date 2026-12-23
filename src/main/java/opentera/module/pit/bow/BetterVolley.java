package opentera.module.pit.bow;

import net.minecraft.client.Minecraft;
import net.minecraft.potion.Potion;
import opentera.config.BooleanOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.event.EventBus;
import opentera.event.client.ClientTickStartEvent;
import opentera.event.input.HotbarScrollEvent;
import opentera.event.input.InputUpdateStartEvent;
import opentera.event.input.MouseAction;
import opentera.event.input.MouseActionEvent;
import opentera.event.input.MovementInputUpdateEvent;
import opentera.event.player.ItemUseStopEvent;
import opentera.event.player.PlayerRotateEvent;
import opentera.game.pit.PitEnchantmentType;
import opentera.game.pit.PitMysticItem;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ModuleToggle;
import opentera.module.player.PacketAction;
import opentera.module.player.PacketOrder;
import opentera.module.player.Timer;

public final class BetterVolley implements Module {
    private final Minecraft mc = Minecraft.getMinecraft();
    private final PacketOrder order;
    private final Timer timer;
    private BooleanOption postponeHotbarKeys;
    private BooleanOption autoTimer;
    private int scroll;
    private int slot = -1;
    private boolean replayingScroll;
    private boolean pending;
    private boolean drawing;
    private boolean releasing;
    private int drawn;
    private int followThrough;
    private int apex;
    private int watchHurt;
    private int lastHurt;
    private boolean jump;
    private boolean slowed;

    public BetterVolley(PacketOrder order, Timer timer) {
        this.order = order;
        this.timer = timer;
    }

    @Override
    public String getName() {
        return "BetterVolley";
    }

    @Override
    public Category getCategory() {
        return Category.PIT;
    }

    @Override
    public String getDescription() {
        return "Charges a Volley bow on left click and shoots it straight up";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleConfigGroup general = config.getOrCreateGroup("General");
        postponeHotbarKeys = general.addBoolean("Postpone Hotbar Keys", true,
                "Whether a number key pressed while the bow is drawn takes effect after the shot rather than swallowing it");
        autoTimer = general.addBoolean("Auto Timer", false,
                "Whether a Volley shot from an FTTS bow jumps and holds the game clock at the apex, or with Jump Boost holds it as the first arrow lands on you");
        ModuleToggle.register(config, true, 0, this::enable, this::disable);
    }

    private void enable() {
        EventBus.CLIENT.register(this, ClientTickStartEvent.class, this::replay);
        EventBus.CLIENT.register(this, ClientTickStartEvent.class, -1, this::draw);
        EventBus.CLIENT.register(this, ClientTickStartEvent.class, this::clock);
        EventBus.CLIENT.register(this, HotbarScrollEvent.class, this::scroll);
        EventBus.CLIENT.register(this, InputUpdateStartEvent.class, this::input);
        EventBus.CLIENT.register(this, ItemUseStopEvent.class, this::release);
        EventBus.CLIENT.register(this, MouseActionEvent.class, this::mouse);
        EventBus.CLIENT.register(this, MovementInputUpdateEvent.class, this::move);
        EventBus.CLIENT.register(this, PlayerRotateEvent.class, 1, this::rotate);
    }

    private void disable() {
        EventBus.CLIENT.unregister(this);
        clearShot();
        scroll = 0;
        slot = -1;
        replayingScroll = jump = false;
        apex = watchHurt = 0;
        releaseTimer();
    }

    private void clearShot() {
        pending = drawing = false;
        drawn = followThrough = 0;
    }

    private boolean holding(PitEnchantmentType enchantment) {
        PitMysticItem item = PitMysticItem.fromItemStack(mc.thePlayer.getHeldItem());
        return item != null && item.hasEnchantment(enchantment);
    }

    private void mouse(MouseActionEvent event) {
        if (event.isCancelled() || event.getAction() != MouseAction.ATTACK || !holding(PitEnchantmentType.B_VOLLEY)) return;
        event.setCancelled(true);
        if (!drawing && followThrough <= 0) pending = true;
    }

    private void draw(ClientTickStartEvent event) {
        if (!pending) return;
        if (mc.thePlayer == null) {
            clearShot();
            return;
        }
        if (mc.thePlayer.isUsingItem()) return;
        if (!holding(PitEnchantmentType.B_VOLLEY)) {
            pending = false;
            return;
        }
        if (!order.allows(PacketAction.USE)) return;
        pending = false;
        drawing = true;
        drawn = 0;
        if (mc.playerController.sendUseItem(mc.thePlayer, mc.theWorld, mc.thePlayer.getHeldItem())) {
            mc.getItemRenderer().resetEquippedProgress2();
        }
    }

    private void scroll(HotbarScrollEvent event) {
        if (replayingScroll || event.getDirection() == 0 || !drawing) return;
        scroll = event.getDirection();
        event.setCancelled(true);
    }

    private void input(InputUpdateStartEvent event) {
        if (!postponeHotbarKeys.get() || !drawing) return;
        for (int i = 0; i < 9; i++) {
            boolean pressed = false;
            while (mc.gameSettings.keyBindsHotbar[i].isPressed()) pressed = true;
            if (pressed) slot = i;
        }
    }

    private void replay(ClientTickStartEvent event) {
        if ((scroll == 0 && slot == -1) || drawing || mc.thePlayer == null) return;
        if (scroll != 0) {
            replayingScroll = true;
            try {
                mc.thePlayer.inventory.changeCurrentItem(scroll);
            } finally {
                replayingScroll = false;
            }
            scroll = 0;
        }
        if (slot != -1) {
            mc.thePlayer.inventory.currentItem = slot;
            slot = -1;
        }
    }

    private void release(ItemUseStopEvent event) {
        if (!event.isCancelled() && !releasing && drawing) event.setCancelled(true);
    }

    private void rotate(PlayerRotateEvent event) {
        if (drawing && !mc.thePlayer.isUsingItem()) clearShot();
        if (!drawing && followThrough == 0) return;
        event.rotate(event.getYaw(), -90);
        event.setCancelled(true);
        if (!drawing) {
            followThrough--;
            return;
        }
        if (++drawn < 2 || mc.thePlayer.getItemInUseDuration() <= 3) return;
        releasing = true;
        try {
            mc.playerController.onStoppedUsingItem(mc.thePlayer);
        } finally {
            releasing = false;
        }
        if (mc.thePlayer.isUsingItem()) return;
        drawing = false;
        followThrough = 8;
        if (!autoTimer.get() || !holding(PitEnchantmentType.B_FASTER_THAN_THEIR_SHADOW)) return;
        if (mc.thePlayer.isPotionActive(Potion.jump)) {
            watchHurt = 100;
            lastHurt = mc.thePlayer.hurtTime;
        } else {
            jump = true;
            apex = 7;
        }
    }

    private void move(MovementInputUpdateEvent event) {
        if (!jump) return;
        jump = false;
        event.getMovementInput().jump = true;
    }

    private void releaseTimer() {
        if (!slowed) return;
        slowed = false;
        timer.setOverrideSpeed(null);
    }

    private void clock(ClientTickStartEvent event) {
        releaseTimer();
        if (mc.thePlayer == null) {
            apex = watchHurt = 0;
            return;
        }
        if (apex > 0 && --apex == 0) {
            slowed = true;
            timer.setOverrideSpeed(1f / 17);
        }
        if (watchHurt <= 0) return;
        watchHurt--;
        boolean hurt = mc.thePlayer.hurtTime > lastHurt;
        lastHurt = mc.thePlayer.hurtTime;
        if (hurt) {
            watchHurt = 0;
            slowed = true;
            timer.setOverrideSpeed(0.1f);
        }
    }
}
