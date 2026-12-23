package opentera.module.visuals;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ResourceLocation;
import opentera.config.BooleanOption;
import opentera.render.font.TeraFont;
import opentera.ui.Theme;
import opentera.ui.Widget;
import opentera.ui.WidgetEditScreen;

public class PotionWidget extends Widget {
    private static final ResourceLocation INVENTORY = new ResourceLocation("textures/gui/container/inventory.png");
    private static final List<PotionEffect> PREVIEW = Arrays.asList(
            new PotionEffect(Potion.moveSpeed.getId(), 3820, 1),
            new PotionEffect(Potion.damageBoost.getId(), 1240, 0),
            new PotionEffect(Potion.regeneration.getId(), 180, 2));

    public PotionWidget(BooleanOption vanilla) {
        super(vanilla, 12);
    }

    @Override
    public String name() {
        return "Potion";
    }

    private List<PotionEffect> effects() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.currentScreen instanceof WidgetEditScreen) return PREVIEW;
        if (mc.thePlayer == null) return Collections.emptyList();
        List<PotionEffect> effects = new ArrayList<>();
        for (PotionEffect effect : mc.thePlayer.getActivePotionEffects()) {
            int id = effect.getPotionID();
            if (id >= 0 && id < Potion.potionTypes.length && Potion.potionTypes[id] != null
                    && !effect.getIsPotionDurationMax()) effects.add(effect);
        }
        effects.sort(Comparator.comparingInt(PotionEffect::getPotionID));
        return effects;
    }

    private float iconSize() {
        return font().height() * (16f / 9);
    }

    @Override
    public float width() {
        List<PotionEffect> effects = effects();
        if (effects.isEmpty()) return 0;
        float widest = 0;
        for (PotionEffect effect : effects) widest = Math.max(widest, font().width(Potion.getDurationString(effect)));
        return 22 + iconSize() + 10 + widest;
    }

    @Override
    public float height() {
        int count = effects().size();
        return count == 0 ? 0 : 22 + count * iconSize() + (count - 1) * 4;
    }

    @Override
    public void draw(float x, float y) {
        List<PotionEffect> effects = effects();
        if (effects.isEmpty()) return;
        panel(x, y, width(), height());
        TeraFont font = font();
        float size = iconSize();
        float top = y + 11;
        for (PotionEffect effect : effects) {
            drawIcon(effect, x + 11, top, size);
            font.drawMiddle(Potion.getDurationString(effect), x + 11 + size + 10, top + size / 2, Theme.TEXT);
            top += size + 4;
        }
    }

    private static void drawIcon(PotionEffect effect, float x, float y, float size) {
        Minecraft mc = Minecraft.getMinecraft();
        int icon = Potion.potionTypes[effect.getPotionID()].getStatusIconIndex();
        mc.getTextureManager().bindTexture(INVENTORY);
        GlStateManager.color(1, 1, 1, 1);
        GlStateManager.enableBlend();
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 0);
        GlStateManager.scale(size / 18, size / 18, 1);
        Gui.drawModalRectWithCustomSizedTexture(0, 0, icon % 8 * 18, 198 + icon / 8 * 18, 18, 18, 256, 256);
        GlStateManager.popMatrix();
        GlStateManager.disableBlend();
        if (effect.getAmplifier() == 0) return;
        String level = Integer.toString(effect.getAmplifier() + 1);
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 0);
        GlStateManager.scale(size / 16, size / 16, 1);
        mc.fontRendererObj.drawStringWithShadow(level, 17 - mc.fontRendererObj.getStringWidth(level), 9, 0xffffff);
        GlStateManager.popMatrix();
    }
}
