package opentera.module.pit;

import net.minecraft.client.Minecraft;
import net.minecraft.potion.Potion;
import opentera.config.BooleanOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.event.ClientTickStartEvent;
import opentera.event.HotbarScrollEvent;
import opentera.event.InputUpdateStartEvent;
import opentera.event.ItemUseStopEvent;
import opentera.event.MouseAction;
import opentera.event.MouseActionEvent;
import opentera.event.MovementInputUpdateEvent;
import opentera.event.PlayerRotateEvent;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.player.PacketAction;
import opentera.module.player.PacketOrder;
import opentera.module.player.Timer;
import opentera.pit.PitEnchantmentType;
import opentera.util.ModuleUtils;
import opentera.util.PitUtils;

public final class BetterVolley implements Module {
    private final Minecraft mc = Minecraft.getMinecraft();
    private final PacketOrder order;
    private final Timer timer;
    private BooleanOption postponeHotbarKeys;
    private BooleanOption autoTimer;
    private int scroll;
    private int slot = -1;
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
        ModuleUtils.init(config, true, 0, this::enable, this::disable);
    }

    private void enable() {
        ModuleUtils.events().register(this, ClientTickStartEvent.class, this::replay);
        ModuleUtils.events().register(this, ClientTickStartEvent.class, -1, this::draw);
        ModuleUtils.events().register(this, ClientTickStartEvent.class, this::clock);
        ModuleUtils.events().register(this, HotbarScrollEvent.class, this::scroll);
        ModuleUtils.events().register(this, InputUpdateStartEvent.class, this::input);
        ModuleUtils.events().register(this, ItemUseStopEvent.class, this::release);
        ModuleUtils.events().register(this, MouseActionEvent.class, this::mouse);
        ModuleUtils.events().register(this, MovementInputUpdateEvent.class, this::move);
        ModuleUtils.events().register(this, PlayerRotateEvent.class, 1, this::rotate);
    }

    private void disable() {
        ModuleUtils.events().unregister(this);
        clear();
    }

    private void clear() {
        pending = drawing = jump = false;
        drawn = followThrough = apex = watchHurt = scroll = 0;
        slot = -1;
        releaseTimer();
    }

    private boolean volley() {
        return PitUtils.hasEnchantment(mc.thePlayer, PitEnchantmentType.B_VOLLEY);
    }

    private void mouse(MouseActionEvent event) {
        if (event.isCancelled() || event.getAction() != MouseAction.ATTACK || !volley()) return;
        event.setCancelled(true);
        if (!drawing && followThrough == 0) pending = true;
    }

    private void draw(ClientTickStartEvent event) {
        if (mc.thePlayer == null) {
            clear();
            return;
        }
        if (!pending) return;
        if (mc.thePlayer.isUsingItem() || !volley()) {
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
        if (!drawing || event.getDirection() == 0) return;
        scroll = event.getDirection();
        event.setCancelled(true);
    }

    private void input(InputUpdateStartEvent event) {
        if (!drawing || !postponeHotbarKeys.get()) return;
        for (int i = 0; i < 9; i++) {
            while (mc.gameSettings.keyBindsHotbar[i].isPressed()) slot = i;
        }
    }

    private void replay(ClientTickStartEvent event) {
        if (drawing || mc.thePlayer == null) return;
        if (scroll != 0) mc.thePlayer.inventory.changeCurrentItem(scroll);
        if (slot != -1) mc.thePlayer.inventory.currentItem = slot;
        scroll = 0;
        slot = -1;
    }

    private void release(ItemUseStopEvent event) {
        if (drawing && !releasing) event.setCancelled(true);
    }

    private void rotate(PlayerRotateEvent event) {
        if (drawing && !mc.thePlayer.isUsingItem()) {
            pending = drawing = false;
            drawn = followThrough = 0;
        }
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
        if (!autoTimer.get() || !PitUtils.hasEnchantment(mc.thePlayer, PitEnchantmentType.B_FASTER_THAN_THEIR_SHADOW)) return;
        if (mc.thePlayer.isPotionActive(Potion.jump)) {
            watchHurt = 100;
            lastHurt = mc.thePlayer.hurtTime;
        } else {
            jump = true;
            apex = 7;
        }
    }

    private void move(MovementInputUpdateEvent event) {
        if (jump) event.getMovementInput().jump = true;
        jump = false;
    }

    private void releaseTimer() {
        if (slowed) timer.setOverrideSpeed(null);
        slowed = false;
    }

    private void clock(ClientTickStartEvent event) {
        releaseTimer();
        if (mc.thePlayer == null) return;
        if (apex > 0 && --apex == 0) {
            slowed = true;
            timer.setOverrideSpeed(1f / 17);
        }
        if (watchHurt <= 0) return;
        watchHurt--;
        if (mc.thePlayer.hurtTime > lastHurt) {
            watchHurt = 0;
            slowed = true;
            timer.setOverrideSpeed(0.1f);
        }
        lastHurt = mc.thePlayer.hurtTime;
    }
}
