package dev.soupclient.gui;

import dev.soupclient.SoupClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;

/** Colores, fuente propia y rectángulos redondeados suavizados. */
public final class Draw {
    public static final int PANEL = 0xF5101115, CARD = 0xFF181A20, HOVER = 0xFF21242C, LINE = 0xFF2A2D36,
            TEXT = 0xFFF2F3F7, MUTED = 0xFF8B90A0, ACCENT = 0xFFFFA94D;

    public static final Style FONT = Style.EMPTY.withFont(
            new FontDescription.Resource(Identifier.fromNamespaceAndPath(SoupClient.MOD_ID, "ui")));

    public static Component text(String value) {
        return Component.literal(value).withStyle(FONT);
    }

    public static Component text(Component value) {
        return value.copy().withStyle(FONT);
    }

    public static void push(GuiGraphics g, float x, float y, float scale) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(scale, scale);
    }

    /** Se dibuja en píxeles reales para que las esquinas salgan lisas con cualquier escala de GUI. */
    public static void round(GuiGraphics g, int x, int y, int w, int h, int radius, int color) {
        round(g, x, y, w, h, radius, color, (float) Minecraft.getInstance().getWindow().getGuiScale());
    }

    public static void round(GuiGraphics g, int x, int y, int w, int h, int radius, int color, float s) {
        g.pose().pushMatrix();
        g.pose().scale(1 / s, 1 / s);
        int left = Math.round(x * s), top = Math.round(y * s);
        int right = Math.round((x + w) * s), bottom = Math.round((y + h) * s);
        int r = Math.min(Math.round(radius * s), Math.min(right - left, bottom - top) / 2);
        g.fill(left, top + r, right, bottom - r, color);
        int alpha = color >>> 24;
        for (int row = 0; row < r; row++) {
            double dy = r - row - 0.5;
            double edge = r - Math.sqrt(r * r - dy * dy); // hueco horizontal en esta fila
            int solid = (int) Math.ceil(edge);
            int soft = (int) (alpha * (solid - edge));
            int yTop = top + row, yBottom = bottom - row - 1;
            g.fill(left + solid, yTop, right - solid, yTop + 1, color);
            g.fill(left + solid, yBottom, right - solid, yBottom + 1, color);
            if (soft > 0) {
                int c = (soft << 24) | (color & 0xFFFFFF);
                g.fill(left + solid - 1, yTop, left + solid, yTop + 1, c);
                g.fill(right - solid, yTop, right - solid + 1, yTop + 1, c);
                g.fill(left + solid - 1, yBottom, left + solid, yBottom + 1, c);
                g.fill(right - solid, yBottom, right - solid + 1, yBottom + 1, c);
            }
        }
        g.pose().popMatrix();
    }
}
