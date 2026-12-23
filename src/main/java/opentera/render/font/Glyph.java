package opentera.render.font;

final class Glyph {
    private final float u0;
    private final float v0;
    private final float u1;
    private final float v1;
    private final float width;
    private final float height;
    private final float advance;

    Glyph(float u0, float v0, float u1, float v1, float width, float height, float advance) {
        this.u0 = u0;
        this.v0 = v0;
        this.u1 = u1;
        this.v1 = v1;
        this.width = width;
        this.height = height;
        this.advance = advance;
    }

    float u0() {
        return u0;
    }

    float v0() {
        return v0;
    }

    float u1() {
        return u1;
    }

    float v1() {
        return v1;
    }

    float width() {
        return width;
    }

    float height() {
        return height;
    }

    float advance() {
        return advance;
    }
}
