package opentera.module.pit.swap;

import opentera.config.BooleanOption;
import opentera.render.font.TeraFont;
import opentera.ui.Widget;

public final class ItemSwapWidget extends Widget {
    private final MysticSwap[] modules;

    public ItemSwapWidget(BooleanOption vanilla, MysticSwap pod, MysticSwap phoenix) {
        super(vanilla, 12);
        modules = new MysticSwap[]{pod, phoenix};
    }

    @Override
    public String name() {
        return "ItemSwap";
    }

    private static String status(MysticSwap module) {
        if (!module.isAvailable()) return "Inactive";
        return module.isUsed() ? "Used" : "Active";
    }

    private static int color(MysticSwap module) {
        if (!module.isAvailable()) return -5592406;
        return module.isUsed() ? -43691 : -11141291;
    }

    private float labelWidth() {
        float width = 0;
        for (MysticSwap module : modules) width = Math.max(width, font().width(module.getEnchantment().getName()));
        return width;
    }

    @Override
    public float width() {
        TeraFont font = font();
        return 22 + labelWidth() + 12 + Math.max(font.width("Inactive"), Math.max(font.width("Used"), font.width("Active")));
    }

    @Override
    public float height() {
        return 22 + modules.length * font().height() + (modules.length - 1) * 4;
    }

    @Override
    public void draw(float x, float y) {
        panel(x, y, width(), height());
        TeraFont font = font();
        float column = x + 11 + labelWidth() + 12;
        float top = y + 11;
        for (MysticSwap module : modules) {
            font.draw(module.getEnchantment().getName(), x + 11, top, -722949);
            font.draw(status(module), column, top, color(module));
            top += font.height() + 4;
        }
    }
}
