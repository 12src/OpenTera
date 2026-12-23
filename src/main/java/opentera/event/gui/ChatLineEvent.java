package opentera.event.gui;

import java.util.Objects;

public class ChatLineEvent {
    private String text;

    public ChatLineEvent(String text) {
        this.text = text;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    public boolean canEqual(Object other) {
        return other instanceof ChatLineEvent;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof ChatLineEvent)) return false;
        ChatLineEvent that = (ChatLineEvent) other;
        return that.canEqual(this)
                && Objects.equals(getText(), that.getText());
    }

    @Override
    public int hashCode() {
        int result = 1;
        String text = getText();
        result = result * 59 + (text == null ? 43 : text.hashCode());
        return result;
    }

    @Override
    public String toString() {
        return "ChatLineEvent(text=" + getText() + ")";
    }
}
