package opentera.module.pit.swap;

import java.util.Objects;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.world.World;
import opentera.config.ModuleConfig;
import opentera.event.EventBus;
import opentera.event.client.ClientTickStartEvent;
import opentera.game.chat.MessageLevel;
import opentera.game.chat.MessageUtils;
import opentera.game.pit.PitEnchantmentType;
import opentera.game.pit.PitUtils;
import opentera.mixin.AccessorEntityLivingBase;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ModuleToggle;

public final class FastFix implements Module {
    private final ItemSwap swaps;
    private static final Predicate<ItemStack> EMPTY = Objects::isNull;
    private static final Predicate<ItemStack> FAST = PitUtils.enchanted(PitEnchantmentType.P_GOTTA_GO_FAST);
    private World world;
    private ItemStack pants;
    private int settleTicks;
    private int emptyTicks;
    private Predicate<ItemStack> previous;

    public FastFix(ItemSwap swaps) {
        this.swaps = swaps;
    }

    @Override
    public String getName() {
        return "FastFix";
    }

    @Override
    public Category getCategory() {
        return Category.PIT_SWAP;
    }

    @Override
    public String getDescription() {
        return "Re-wears your Gotta go fast pants when /spawn has silently dropped their speed boost";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleToggle.register(config, true, 0,
                () -> EventBus.CLIENT.register(this, ClientTickStartEvent.class, event -> tick()), this::disable);
    }

    private void disable() {
        EventBus.CLIENT.unregister(this);
        previous = null;
    }

    private static final class SpeedModifiers {
        static final UUID[] IDS = {
                AccessorEntityLivingBase.getSprintingSpeedBoostModifierUuid(),
                speedModifier(Potion.moveSpeed),
                speedModifier(Potion.moveSlowdown)
        };
    }

    private static UUID speedModifier(Potion effect) {
        return effect.getAttributeModifierMap().get(SharedMonsterAttributes.movementSpeed).getID();
    }

    private static boolean boosted() {
        IAttributeInstance speed = Minecraft.getMinecraft().thePlayer.getEntityAttribute(SharedMonsterAttributes.movementSpeed);
        double value = speed.getAttributeValue();
        for (UUID id : SpeedModifiers.IDS) {
            AttributeModifier modifier = speed.getModifier(id);
            if (modifier != null) value /= 1 + modifier.getAmount();
        }
        return value > 0.101;
    }

    private void tick() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || mc.theWorld == null) return;
        if (world != mc.theWorld) {
            world = mc.theWorld;
            previous = null;
        }
        ItemStack current = mc.thePlayer.inventory.armorInventory[1];
        if (pants != current) {
            pants = current;
            settleTicks = 20;
        }
        if (previous != null) {
            if (!SwapItems.inPlace(-2, EMPTY) || emptyTicks-- > 0) return;
            swaps.restore(-2, previous);
            previous = null;
            return;
        }
        if (settleTicks-- > 0 || mc.thePlayer.getActivePotionEffect(Potion.poison) != null
                || swaps.ownsInventory() || swaps.isClaimed(-2)) return;
        if (!SwapItems.inPlace(-2, FAST) || boosted() || !SwapItems.available(EMPTY)) return;
        previous = swaps.equip(-2, EMPTY);
        emptyTicks = 5;
        MessageUtils.send(MessageLevel.INFO, "Gotta go fast stopped working, re-wearing pants");
    }
}
