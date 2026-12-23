package opentera.event.render;

import java.util.Objects;

public class RenderChatEvent {
    private final String input;

    public RenderChatEvent(String input) {
        this.input = input;
    }

    public String getInput() {
        return input;
    }

    public boolean canEqual(Object other) {
        return other instanceof RenderChatEvent;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof RenderChatEvent)) return false;
        RenderChatEvent that = (RenderChatEvent) other;
        return that.canEqual(this)
                && Objects.equals(getInput(), that.getInput());
    }

    @Override
    public int hashCode() {
        int result = 1;
        String input = getInput();
        result = result * 59 + (input == null ? 43 : input.hashCode());
        return result;
    }

    @Override
    public String toString() {
        return "RenderChatEvent(input=" + getInput() + ")";
    }
}
