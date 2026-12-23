package opentera.module.macro;

import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.client.entity.EntityPlayerSP;
import opentera.config.IntOption;

final class MacroQueue {
    private final Deque<String> pending = new ArrayDeque<>();
    private int remaining;
    private boolean sending;

    void enqueue(Macro macro) {
        pending.addAll(macro.getLines());
    }

    void clear() {
        pending.clear();
    }

    void playerLeft() {
        clear();
        sending = false;
    }

    boolean isSending() {
        return sending;
    }

    void tick(EntityPlayerSP player, boolean stopMotion, IntOption delay) {
        // Movement input is updated later in the tick, even after the final line is sent.
        sending = !pending.isEmpty();
        if (!sending) return;
        if (stopMotion && (player.isSprinting() || player.isSneaking())) return;
        if (remaining-- > 0) return;
        player.sendChatMessage(pending.remove());
        remaining = pending.isEmpty() ? 0 : delay.get();
    }
}
