package opentera.event.input;

import java.util.Objects;

public class MouseActionEvent {
    private final MouseAction action;
    private boolean cancelled;

    public MouseActionEvent(MouseAction action) {
        this.action = action;
    }

    public MouseAction getAction() {
        return action;
    }

    public boolean isCancelled() {
        return cancelled;
    }

    public void setCancelled(boolean cancelled) {
        this.cancelled = cancelled;
    }

    public boolean canEqual(Object other) {
        return other instanceof MouseActionEvent;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof MouseActionEvent)) return false;
        MouseActionEvent that = (MouseActionEvent) other;
        return that.canEqual(this)
                && isCancelled() == that.isCancelled()
                && Objects.equals(getAction(), that.getAction());
    }

    @Override
    public int hashCode() {
        int result = 1;
        result = result * 59 + (isCancelled() ? 79 : 97);
        MouseAction action = getAction();
        result = result * 59 + (action == null ? 43 : action.hashCode());
        return result;
    }

    @Override
    public String toString() {
        return "MouseActionEvent(action=" + getAction() + ", cancelled=" + isCancelled() + ")";
    }
}
