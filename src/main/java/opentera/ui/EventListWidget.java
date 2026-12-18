package opentera.ui;

import java.util.List;
import opentera.config.BooleanOption;
import opentera.font.TeraFont;
import opentera.module.pit.EventListHud;
import opentera.module.visuals.PitEvent;

public class EventListWidget extends Widget {
    private final EventListHud schedule;

    public EventListWidget(BooleanOption vanilla, EventListHud schedule) {
        super(vanilla, 12);
        this.schedule = schedule;
    }

    @Override
    public String name() {
        return "EventList";
    }

    private static String countdown(PitEvent event) {
        long seconds = Math.max(0, event.getTimestamp() - System.currentTimeMillis()) / 1000;
        return String.format("%02d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60);
    }

    private static int color(String name) {
        switch (name) {
            case "Rage Pit":
            case "Pizza":
                return 0xffff5555;
            case "Robbery":
            case "Raffle":
            case "Care Package":
            case "All bounty":
                return 0xffffaa00;
            case "Beast":
            case "KOTL":
                return 0xff55ff55;
            case "Squads":
            case "KOTH":
                return 0xff55ffff;
            case "Blockhead":
                return 0xff5555ff;
            case "Spire":
            case "Team Deathmatch":
            case "Dragon Egg":
            case "Quick Maths":
                return 0xffaa00aa;
            case "2x Rewards":
                return 0xff00aa00;
            case "Auction":
                return 0xffffff55;
            case "Giant Cake":
                return 0xffff55ff;
            default:
                return Theme.WHITE;
        }
    }

    @Override
    public float width() {
        TeraFont font = font();
        float widest = 0;
        for (String name : schedule.eventNames()) widest = Math.max(widest, font.width(name));
        return 22 + Math.max(font.width("No upcoming events."), font.width("[00:00:00] ") + widest);
    }

    @Override
    public float height() {
        int rows = Math.max(1, schedule.upcoming().size());
        return 22 + rows * font().height() + (rows - 1) * 4;
    }

    @Override
    public void draw(float x, float y) {
        List<PitEvent> events = schedule.upcoming();
        float width = width();
        float height = height();
        panel(x, y, width, height);
        TeraFont font = font();
        if (events.isEmpty()) {
            font.drawMiddle("No upcoming events.", x + 11, y + height / 2, Theme.COUNT);
            return;
        }
        float top = y + 11;
        for (PitEvent event : events) {
            float end = font.draw("[", x + 11, top, 0xffaaaaaa);
            end = font.draw(countdown(event), end, top, Theme.TEXT);
            end = font.draw("] ", end, top, 0xffaaaaaa);
            font.draw(event.getName(), end, top, color(event.getName()));
            top += font.height() + 4;
        }
    }
}
