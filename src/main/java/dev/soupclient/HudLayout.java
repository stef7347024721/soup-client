package dev.soupclient;

/** Conversión entre píxeles y la fracción guardada, con ajuste a bordes y centro. */
public final class HudLayout {
    public static final int MARGIN = 4;
    private static final int SNAP = 6;

    public static int toPixels(float fraction, int screen, int size) {
        return MARGIN + Math.round(fraction * Math.max(0, screen - size - 2 * MARGIN));
    }

    public static float toFraction(int pixel, int screen, int size) {
        int free = screen - size - 2 * MARGIN;
        if (free <= 0) return 0;
        if (pixel - MARGIN <= SNAP) return 0;
        if (MARGIN + free - pixel <= SNAP) return 1;
        if (Math.abs(pixel - MARGIN - free / 2) <= SNAP) return 0.5f;
        return (pixel - MARGIN) / (float) free;
    }
}
