package opentera.config;

import java.util.Locale;

public class PositionOption {
    private final String name;
    private final String description;
    private final String presetReference;
    private final Anchor presetRefAnchor;
    private final Anchor presetAnchor;
    private final float presetX;
    private final float presetY;
    private String reference;
    private Anchor refAnchor;
    private Anchor anchor;
    private float x;
    private float y;

    public PositionOption(String name, String reference, Anchor refAnchor, Anchor anchor,
                          float x, float y, String description) {
        this.name = name;
        this.description = description;
        this.presetReference = reference;
        this.presetRefAnchor = refAnchor;
        this.presetAnchor = anchor;
        this.presetX = x;
        this.presetY = y;
        set(reference, refAnchor, anchor, x, y);
    }

    public void set(Anchor anchor, float x, float y) {
        set(null, null, anchor, x, y);
    }

    public void set(String reference, Anchor refAnchor, Anchor anchor, float x, float y) {
        this.anchor = anchor == null ? presetAnchor : anchor;
        this.reference = reference == null || reference.isEmpty() ? null : reference;
        this.refAnchor = this.reference == null || refAnchor == null ? this.anchor : refAnchor;
        this.x = x;
        this.y = y;
    }

    public String format() {
        String position = String.format(Locale.ROOT, "%s, %.1f, %.1f", anchor.getName(), x, y);
        return reference == null ? position : position + ", " + reference + ", " + refAnchor.getName();
    }

    public void parse(String text) {
        if (text != null && parsePosition(text.split(","))) return;
        set(presetReference, presetRefAnchor, presetAnchor, presetX, presetY);
    }

    private boolean parsePosition(String[] parts) {
        boolean relative = parts.length == 5;
        if (parts.length != 3 && !relative) return false;
        Anchor anchor = parseAnchor(parts[0]);
        Anchor refAnchor = relative ? parseAnchor(parts[4]) : null;
        if (anchor == null || relative && refAnchor == null) return false;
        try {
            set(relative ? parts[3].trim() : null, refAnchor, anchor,
                    Float.parseFloat(parts[1].trim()), Float.parseFloat(parts[2].trim()));
            return true;
        } catch (NumberFormatException invalid) {
            return false;
        }
    }

    private static Anchor parseAnchor(String text) {
        String label = text.trim();
        for (Anchor anchor : Anchor.values()) {
            if (anchor.getName().equalsIgnoreCase(label)) return anchor;
        }
        return null;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public String getPresetReference() {
        return presetReference;
    }

    public Anchor getPresetRefAnchor() {
        return presetRefAnchor;
    }

    public Anchor getPresetAnchor() {
        return presetAnchor;
    }

    public float getPresetX() {
        return presetX;
    }

    public float getPresetY() {
        return presetY;
    }

    public String getReference() {
        return reference;
    }

    public Anchor getRefAnchor() {
        return refAnchor;
    }

    public Anchor getAnchor() {
        return anchor;
    }

    public float getX() {
        return x;
    }

    public float getY() {
        return y;
    }
}
