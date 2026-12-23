package opentera.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiTextField;
import opentera.render.GuiUtils;
import opentera.render.font.TeraFont;

public class TeraTextField extends GuiTextField {
    private final TeraFont font;
    private float left;
    private float top;
    private float fieldWidth;
    private float fieldHeight;
    private int firstVisible;
    private long blinkStart = Minecraft.getSystemTime();
    private String placeholder = "";

    public TeraTextField(TeraFont font, int maxLength) {
        super(0, Minecraft.getMinecraft().fontRendererObj, 0, 0, 0, 0);
        this.font = font;
        setEnableBackgroundDrawing(false);
        setMaxStringLength(maxLength);
    }

    public void setPlaceholder(String text) {
        placeholder = text == null ? "" : text;
    }

    public void setBounds(float x, float y, float w, float h) {
        left = x;
        top = y;
        fieldWidth = w;
        fieldHeight = h;
        xPosition = (int) x;
        yPosition = (int) y;
        width = (int) w;
        height = (int) h;
    }

    public boolean contains(double mouseX, double mouseY) {
        return GuiUtils.contains(mouseX, mouseY, left, top, fieldWidth, fieldHeight);
    }

    @Override
    public void setFocused(boolean focused) {
        if (focused && !isFocused()) blinkStart = Minecraft.getSystemTime();
        super.setFocused(focused);
    }

    @Override
    public boolean textboxKeyTyped(char typedChar, int keyCode) {
        blinkStart = Minecraft.getSystemTime();
        return super.textboxKeyTyped(typedChar, keyCode);
    }

    private int cursorAt(double mouseX) {
        String text = visibleText();
        double x = left;
        for (int i = 0; i < text.length(); i++) {
            float advance = font.width(text.substring(i, i + 1));
            if (mouseX < x + advance / 2) return firstVisible + i;
            x += advance;
        }
        return firstVisible + text.length();
    }

    public void click(double mouseX, double mouseY, int button) {
        boolean inside = contains(mouseX, mouseY);
        setFocused(inside);
        if (!inside || button != 0 || !isFocused()) return;
        setCursorPosition(cursorAt(mouseX));
        setSelectionPos(getCursorPosition());
    }

    private String visibleText() {
        String text = getText();
        int cursor = Math.min(getCursorPosition(), text.length());
        firstVisible = Math.min(firstVisible, cursor);
        while (firstVisible < cursor && font.width(text.substring(firstVisible, cursor)) > fieldWidth) {
            firstVisible++;
        }
        while (firstVisible > 0 && font.width(text.substring(firstVisible - 1)) <= fieldWidth) {
            firstVisible--;
        }
        int end = text.length();
        while (end > firstVisible && font.width(text.substring(firstVisible, end)) > fieldWidth) {
            end--;
        }
        return text.substring(firstVisible, end);
    }

    @Override
    public void drawTextBox() {
        if (!getVisible()) return;
        String text = visibleText();
        float center = top + fieldHeight / 2;
        if (text.isEmpty() && !isFocused() && !placeholder.isEmpty()) {
            font.drawMiddle(placeholder, left, center, Theme.COUNT);
            return;
        }
        int cursor = Math.max(0, Math.min(text.length(), getCursorPosition() - firstVisible));
        int selection = Math.max(0, Math.min(text.length(), getSelectionEnd() - firstVisible));
        float barTop = center - font.height() / 2 - 1;
        float barHeight = font.height() + 2;
        if (cursor != selection) {
            int start = Math.min(cursor, selection);
            int end = Math.max(cursor, selection);
            float x = left + font.width(text.substring(0, start));
            GuiUtils.rect(x, barTop, font.width(text.substring(start, end)), barHeight, Theme.accent(89));
        }
        font.drawMiddle(text, left, center, Theme.LIGHT_GRAY);
        boolean cursorVisible = (Minecraft.getSystemTime() - blinkStart) / 500 % 2 == 0;
        if (isFocused() && cursorVisible) {
            float x = left + font.width(text.substring(0, cursor));
            GuiUtils.rect(x, barTop, 1, barHeight, Theme.LIGHT_GRAY);
        }
    }
}
