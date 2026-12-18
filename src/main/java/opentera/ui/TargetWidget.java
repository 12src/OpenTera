package opentera.ui;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import opentera.config.BooleanOption;
import opentera.module.combat.KillAura;
import opentera.pit.PitMysticItem;
import opentera.util.GuiUtils;
import opentera.util.HypixelUtils;

public final class TargetWidget extends Widget {
    private final KillAura aura;
    private final BooleanOption enchantments;
    private final BooleanOption halve;
    private final List<String> gear = new ArrayList<>();
    private EntityLivingBase last;
    private ItemStack weapon;
    private ItemStack pants;
    private long updated;
    private float health;
    private float absorption;

    public TargetWidget(KillAura aura, BooleanOption enchantments, BooleanOption halve, BooleanOption vanilla) {
        super(vanilla, 12);
        this.aura = aura;
        this.enchantments = enchantments;
        this.halve = halve;
    }

    @Override
    public String name() {
        return "Target";
    }

    private EntityLivingBase target() {
        Minecraft mc = Minecraft.getMinecraft();
        return mc.currentScreen instanceof WidgetEditScreen ? mc.thePlayer : aura.target();
    }

    private String label(EntityLivingBase entity) {
        return entity instanceof AbstractClientPlayer ? HypixelUtils.tabName(entity.getName())
                : entity.getDisplayName().getFormattedText();
    }

    private List<String> gear(EntityLivingBase entity) {
        if (!enchantments.get()) return Collections.emptyList();
        if (entity.getHeldItem() != weapon || entity.getEquipmentInSlot(2) != pants) {
            weapon = entity.getHeldItem();
            pants = entity.getEquipmentInSlot(2);
            gear.clear();
            for (ItemStack stack : new ItemStack[]{weapon, pants}) {
                PitMysticItem item = PitMysticItem.fromItemStack(stack);
                if (item == null) continue;
                String line = item.getMysticOverview(true, true);
                if (!line.isEmpty()) gear.add(line);
            }
        }
        return gear;
    }

    private String hp(float value) {
        return String.format(Locale.ROOT, "%.1f", halve.get() ? value / 2 : value);
    }

    private String text() {
        return hp(health) + (absorption > 0 ? " + " + hp(absorption) : "");
    }

    @Override
    public float width() {
        EntityLivingBase entity = target();
        if (entity == null) return 0;
        float width = Math.max(245, font().width(label(entity)) + 12 + font().width(text()));
        for (String line : gear(entity)) width = Math.max(width, font().width(line));
        return width + 22 + (entity instanceof AbstractClientPlayer ? 38 : 0);
    }

    @Override
    public float height() {
        EntityLivingBase entity = target();
        if (entity == null) return 0;
        float content = 10 + font().height() + gear(entity).size() * (font().height() + 5);
        return 22 + Math.max(entity instanceof AbstractClientPlayer ? 28 : 0, content);
    }

    private float smooth(float previous, float value, float amount) {
        return Math.abs(previous - value) < 0.05f ? value : previous + (value - previous) * amount;
    }

    @Override
    public void draw(float x, float y) {
        EntityLivingBase entity = target();
        if (entity == null) return;
        long now = Minecraft.getSystemTime();
        float amount = last == entity ? 1 - (float) Math.exp(-(now - updated) / 180.0) : 1;
        last = entity;
        updated = now;
        health = smooth(health, entity.getHealth(), amount);
        absorption = smooth(absorption, entity.getAbsorptionAmount(), amount);
        float width = width();
        panel(x, y, width, height());
        x += 11;
        y += 11;
        width -= 22;
        if (entity instanceof AbstractClientPlayer) {
            Minecraft.getMinecraft().getTextureManager().bindTexture(((AbstractClientPlayer) entity).getLocationSkin());
            GlStateManager.color(1, 1, 1, 1);
            Gui.drawScaledCustomSizeModalRect((int) x, (int) y, 8, 8, 8, 8, 28, 28, 64, 64);
            Gui.drawScaledCustomSizeModalRect((int) x, (int) y, 40, 8, 8, 8, 28, 28, 64, 64);
            x += 38;
            width -= 38;
        }
        font().draw(label(entity), x, y, Theme.TEXT);
        font().draw(text(), x + width - font().width(text()), y, Theme.TEXT);
        y += font().height() + 5;
        float total = Math.max(1, Math.max(entity.getMaxHealth(), health + absorption));
        GuiUtils.rect(x, y, width, 5, 0x30FFFFFF);
        GuiUtils.rect(x, y, width * health / total, 5, GuiUtils.redToGreen(health / entity.getMaxHealth()));
        GuiUtils.rect(x + width * health / total, y, width * absorption / total, 5, 0xFFFFCC44);
        y += 10;
        for (String line : gear(entity)) {
            font().draw(line, x, y, Theme.TEXT);
            y += font().height() + 5;
        }
    }
}
