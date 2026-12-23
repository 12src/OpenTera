package opentera.module.combat;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EnumPlayerModelParts;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import opentera.config.BooleanOption;
import opentera.game.HypixelUtils;
import opentera.game.pit.PitMysticItem;
import opentera.render.GuiUtils;
import opentera.render.font.TeraFont;
import opentera.ui.Theme;
import opentera.ui.Widget;
import opentera.ui.WidgetEditScreen;

public final class TargetWidget extends Widget {
    private final KillAura aura;
    private final BooleanOption enchantments;
    private final BooleanOption halve;
    private List<String> gear = Collections.emptyList();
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
        EntityLivingBase target = aura.target();
        if (target != null) return target;
        Minecraft mc = Minecraft.getMinecraft();
        return mc.currentScreen instanceof WidgetEditScreen ? mc.thePlayer : null;
    }

    private TeraFont nameFont() {
        return applyShadow(usesVanilla() ? TeraFont.vanilla(12) : TeraFont.monoBold(12));
    }

    private String label(EntityLivingBase entity) {
        return entity instanceof AbstractClientPlayer ? HypixelUtils.tabName(entity.getName())
                : entity.getDisplayName().getFormattedText();
    }

    private List<String> gear(EntityLivingBase entity) {
        if (!enchantments.get()) return Collections.emptyList();
        ItemStack currentWeapon = entity.getEquipmentInSlot(0);
        ItemStack currentPants = entity.getEquipmentInSlot(2);
        if (currentWeapon != weapon || currentPants != pants) {
            weapon = currentWeapon;
            pants = currentPants;
            gear = new ArrayList<>();
            for (ItemStack stack : new ItemStack[]{weapon, pants}) {
                PitMysticItem item = PitMysticItem.fromItemStack(stack);
                if (item == null) continue;
                String line = item.getMysticOverview(true, true);
                if (line != null && !line.isEmpty()) gear.add(line);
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

    private float contentWidth(EntityLivingBase entity) {
        float width = Math.max(245, nameFont().width(label(entity)) + 12 + font().width(text()));
        for (String line : gear(entity)) width = Math.max(width, font().width(line));
        return width;
    }

    private static float portraitWidth(EntityLivingBase entity) {
        return entity instanceof AbstractClientPlayer ? 38 : 0;
    }

    @Override
    public float width() {
        EntityLivingBase entity = target();
        return entity == null ? 0 : 11 + portraitWidth(entity) + contentWidth(entity) + 11;
    }

    @Override
    public float height() {
        EntityLivingBase entity = target();
        if (entity == null) return 0;
        float content = nameFont().height() + 5 + 5 + gear(entity).size() * (5 + font().height());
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
        if (last != entity) {
            last = entity;
            updated = now;
            health = entity.getHealth();
            absorption = entity.getAbsorptionAmount();
        } else {
            long elapsed = updated == 0 ? 0 : Math.min(200, now - updated);
            updated = now;
            float amount = 1 - (float) Math.exp(-elapsed / 180f);
            health = smooth(health, entity.getHealth(), amount);
            absorption = smooth(absorption, entity.getAbsorptionAmount(), amount);
        }
        float width = contentWidth(entity);
        panel(x, y, 11 + portraitWidth(entity) + width + 11, height());
        x += 11;
        y += 11;
        if (entity instanceof AbstractClientPlayer) {
            AbstractClientPlayer player = (AbstractClientPlayer) entity;
            ResourceLocation skin = player.getLocationSkin();
            if (skin != null) {
                Minecraft.getMinecraft().getTextureManager().bindTexture(skin);
                GlStateManager.pushMatrix();
                GlStateManager.translate(x, y, 0);
                GlStateManager.scale(28.0f / 8.0f, 28.0f / 8.0f, 1);
                GlStateManager.disableLighting();
                GlStateManager.enableTexture2D();
                GlStateManager.enableBlend();
                GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
                GlStateManager.color(1, 1, 1, 1);
                Gui.drawScaledCustomSizeModalRect(0, 0, 8, 8, 8, 8, 8, 8, 64, 64);
                if (player.isWearing(EnumPlayerModelParts.HAT)) {
                    Gui.drawScaledCustomSizeModalRect(0, 0, 40, 8, 8, 8, 8, 8, 64, 64);
                }
                GlStateManager.disableBlend();
                GlStateManager.popMatrix();
            }
            x += portraitWidth(entity);
        }
        TeraFont title = nameFont();
        float center = y + title.height() / 2;
        title.drawMiddle(label(entity), x, center, Theme.TEXT);
        TeraFont body = font();
        String suffix = entity.getAbsorptionAmount() > 0 ? " + " + hp(entity.getAbsorptionAmount()) : "";
        float start = x + width - body.width(text());
        float cursor = body.drawMiddle(hp(entity.getHealth()), start, center, GuiUtils.redToGreen(healthRatio(entity)));
        body.drawMiddle(suffix, cursor, center, 0xffffaa00);
        y += title.height() + 5;
        float ratio = healthRatio(entity);
        float filled = Math.min(ratio, 1) * width;
        GuiUtils.rect(x, y, filled, 5, GuiUtils.redToGreen(ratio));
        GuiUtils.rect(x + filled, y, width - filled, 5, Theme.SHADOW);
        y += 5;
        for (String line : gear(entity)) {
            y += 5;
            body.drawMiddle(line, x, y + body.height() / 2, Theme.GRAY);
            y += body.height();
        }
    }

    private float healthRatio(EntityLivingBase entity) {
        float max = entity.getMaxHealth();
        return max <= 0 ? 0 : health / max;
    }
}
