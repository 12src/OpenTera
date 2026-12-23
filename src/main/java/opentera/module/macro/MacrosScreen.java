package opentera.module.macro;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import opentera.render.GuiUtils;
import opentera.render.font.TeraFont;
import opentera.ui.DraftListScreen;
import opentera.ui.TeraTextField;
import opentera.ui.Theme;
import org.apache.logging.log4j.LogManager;
import org.lwjgl.input.Keyboard;

public class MacrosScreen extends DraftListScreen<MacroEditorEntry> {
    private static final float LINE_WIDTH = 570;
    private static final float LINE_STEP = 38;
    private static final String ADD_LINE = "+ line";
    private final Macros macros;

    public MacrosScreen(Macros macros) {
        this.macros = macros;
        for (Macro macro : macros.getMacros()) {
            MacroEditorEntry draft = new MacroEditorEntry();
            draft.setKeys(macro.getKeys());
            for (String line : macro.getLines()) draft.lines().add(lineField(line));
            drafts.add(draft);
        }
    }

    private static TeraTextField lineField(String text) {
        TeraTextField field = new TeraTextField(TeraFont.sans(11.5f), 100);
        field.setText(text);
        field.setPlaceholder("message or /command");
        return field;
    }

    @Override
    public void initGui() {
        Keyboard.enableRepeatEvents(true);
    }

    @Override
    public void onGuiClosed() {
        super.onGuiClosed();
        Keyboard.enableRepeatEvents(false);
        List<Macro> entries = new ArrayList<>();
        for (MacroEditorEntry draft : drafts) {
            Macro macro = new Macro(draft.keys());
            for (TeraTextField field : draft.lines()) {
                String text = field.getText().trim();
                if (!text.isEmpty()) macro.getLines().add(text);
            }
            entries.add(macro);
        }
        macros.replaceAll(entries);
        try {
            macros.save();
        } catch (IOException failure) {
            LogManager.getLogger(MacrosScreen.class).error("Failed to save the macro list", failure);
        }
    }

    @Override
    public String title() {
        return "macros";
    }

    @Override
    public String summary() {
        int lines = 0;
        for (MacroEditorEntry draft : drafts) lines += draft.lines().size();
        return drafts.size() + " macros · " + lines + " lines";
    }

    @Override
    public String addLabel() {
        return "+ Macro";
    }

    @Override
    public void addDraft() {
        MacroEditorEntry draft = new MacroEditorEntry();
        draft.lines().add(lineField(""));
        drafts.add(draft);
    }

    @Override
    public String hint() {
        return "click a key chip then press a key · lines are sent top to bottom · "
                + "a line starting with the command prefix runs as a client command";
    }

    @Override
    public List<Integer> keys(MacroEditorEntry draft) {
        return draft.keys();
    }

    @Override
    public void setKeys(MacroEditorEntry draft, List<Integer> keys) {
        draft.setKeys(keys);
    }

    @Override
    public float draftHeight(MacroEditorEntry draft) {
        return 54 + draft.lines().size() * LINE_STEP + 8 + BUTTON_HEIGHT;
    }

    private static float lineY(float top, int index) {
        return top + 12 + CHIP_HEIGHT + 8 + index * LINE_STEP;
    }

    private static void position(TeraTextField field, float x, float y) {
        field.setBounds(x + 10, y, LINE_WIDTH - 20, CHIP_HEIGHT);
    }

    @Override
    public void drawDraft(MacroEditorEntry draft, float y, double mouseX, double mouseY) {
        float x = left();
        float height = draftHeight(draft);
        GuiUtils.roundedRect(x, y, WIDTH, height, 12, Theme.PANEL);
        GuiUtils.stroke(x, y, WIDTH, height, 12, 1, Theme.PANEL_BORDER);
        float removeX = x + WIDTH - 12 - REMOVE_SIZE;
        drawChip(draft, x + 12, y + 12, mouseX, mouseY);
        drawRemove(removeX, y + 16, mouseX, mouseY);

        float lineX = x + 28;
        for (int i = 0; i < draft.lines().size(); i++) {
            TeraTextField field = draft.lines().get(i);
            float top = lineY(y, i);
            GuiUtils.roundedRect(lineX, top, LINE_WIDTH, CHIP_HEIGHT, 8, Theme.INPUT_BACKGROUND);
            GuiUtils.stroke(lineX, top, LINE_WIDTH, CHIP_HEIGHT, 8, 1,
                    field.isFocused() ? Theme.accent(128) : Theme.INPUT_BORDER);
            position(field, lineX, top);
            field.drawTextBox();
            drawRemove(removeX, top + 4, mouseX, mouseY);
        }
        drawButton(ADD_LINE, lineX, lineY(y, draft.lines().size()), buttonWidth(ADD_LINE), mouseX, mouseY, false);
    }

    @Override
    public boolean clickDraft(MacroEditorEntry draft, float y, double mouseX, double mouseY) {
        float x = left();
        if (!GuiUtils.contains(mouseX, mouseY, x, y, WIDTH, draftHeight(draft))) return false;
        float removeX = x + WIDTH - 12 - REMOVE_SIZE;
        if (GuiUtils.contains(mouseX, mouseY, x + 12, y + 12, chipWidth(draft), CHIP_HEIGHT)) {
            captureKey(draft);
            return true;
        }
        if (GuiUtils.contains(mouseX, mouseY, removeX, y + 16, REMOVE_SIZE, REMOVE_SIZE)) {
            drafts.remove(draft);
            return true;
        }

        float lineX = x + 28;
        for (int i = 0; i < draft.lines().size(); i++) {
            float top = lineY(y, i);
            if (GuiUtils.contains(mouseX, mouseY, removeX, top + 4, REMOVE_SIZE, REMOVE_SIZE)) {
                draft.lines().remove(i);
                return true;
            }
            TeraTextField field = draft.lines().get(i);
            position(field, lineX, top);
            field.click(mouseX, mouseY, 0);
        }
        if (GuiUtils.contains(mouseX, mouseY, lineX, lineY(y, draft.lines().size()), buttonWidth(ADD_LINE), BUTTON_HEIGHT)) {
            draft.lines().add(lineField(""));
        }
        return true;
    }

    @Override
    protected List<TeraTextField> fields(MacroEditorEntry draft) {
        return draft.lines();
    }
}
