package opentera.ui;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;
import opentera.config.KeybindOption;
import opentera.game.input.InputUtils;
import org.lwjgl.input.Keyboard;

public final class KeyCapture {
    private Object owner;
    private Consumer<List<Integer>> commit;
    private final List<Integer> keys = new ArrayList<>();

    public void start(Object owner, Consumer<List<Integer>> commit) {
        keys.clear();
        this.owner = owner;
        this.commit = commit;
    }

    public boolean isCapturing(Object owner) {
        return owner != null && this.owner == owner;
    }

    public boolean keyTyped(int keyCode) {
        if (owner == null) return false;
        if (keyCode == Keyboard.KEY_ESCAPE) {
            if (keys.isEmpty()) {
                commit.accept(Collections.emptyList());
                cancel();
                return true;
            }
            finish();
            return false;
        }
        if (keyCode == Keyboard.KEY_NONE) return true;
        keys.removeIf(code -> !InputUtils.isDown(code));
        if (!keys.contains(keyCode)) keys.add(keyCode);
        return true;
    }

    public boolean mouseClicked(int button) {
        return button != 0 && keyTyped(InputUtils.FIRST_MOUSE_KEY + button);
    }

    public void update() {
        if (owner == null) return;
        for (int key : keys) {
            if (!InputUtils.isDown(key)) {
                finish();
                return;
            }
        }
    }

    public void finish() {
        if (owner != null && !keys.isEmpty()) commit.accept(new ArrayList<>(keys));
        cancel();
    }

    public void cancel() {
        owner = null;
        commit = null;
        keys.clear();
    }

    public String getDisplayText() {
        return keys.isEmpty() ? "press a key…" : KeybindOption.format(keys, false) + "…";
    }
}
