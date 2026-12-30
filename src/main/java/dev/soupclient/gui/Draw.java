package dev.soupclient.gui;

import dev.soupclient.SoupClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;

/** Colores, fuente propia y rectángulos redondeados suavizados. */
public final class Draw {
    public static final int PANEL = 0xC40E1014, CARD = 0xB81B1E26, HOVER = 0xD0272B36, LINE = 0x24FFFFFF,
            TEXT = 0xFFF2F3F7, MUTED = 0xFF8B90A0, ACCENT = 0xFF3B82F6,
            ON = 0xFF22A565, OFF = 0xFFC02E5C;

    public static final Style FONT = Style.EMPTY.withFont(
            new FontDescription.Resource(Identifier.fromNamespaceAndPath(SoupClient.MOD_ID, "ui")));

    public static Component text(String value) {
        return Component.literal(value).withStyle(FONT);
    }

    public static Component text(Component value) {
        return value.copy().withStyle(FONT);
    }

    public static void icon(GuiGraphics g, String name, int x, int y, int size) {
        g.blit(RenderPipelines.GUI_TEXTURED,
                Identifier.fromNamespaceAndPath(SoupClient.MOD_ID, "textures/icon/" + name + ".png"),
                x, y, 0, 0, size, size, size, size);
    }

    public static void centered(GuiGraphics g, Component text, int centerX, int y, int color) {
        var font = Minecraft.getInstance().font;
        g.drawString(font, text, centerX - font.width(text) / 2, y, color, false);
    }

    /** Borde de un píxel real: primero el borde y encima el relleno. */
    public static void bordered(GuiGraphics g, int x, int y, int w, int h, int radius, int fill) {
        round(g, x - 1, y - 1, w + 2, h + 2, radius + 1, LINE);
        round(g, x, y, w, h, radius, fill);
    }

    private static final Identifier ROUND = Identifier.fromNamespaceAndPath(SoupClient.MOD_ID, "textures/hud/round.png");
    private static final int CORNER = 16, TEX = 2 * CORNER + 2;

    /** Fondo del HUD: nueve trozos de una textura teñida (9 quads en vez de decenas de fill). */
    public static void panel(GuiGraphics g, int x, int y, int w, int h, int radius, int color, float s) {
        g.pose().pushMatrix();
        g.pose().scale(1 / s, 1 / s);
        int left = Math.round(x * s), top = Math.round(y * s);
        int width = Math.round((x + w) * s) - left, height = Math.round((y + h) * s) - top;
        int r = Math.min(Math.round(radius * s), Math.min(width, height) / 2);
        int right = left + width - r, bottom = top + height - r;
        int midW = width - 2 * r, midH = height - 2 * r;
        slice(g, left, top, 0, 0, r, r, CORNER, CORNER, color);
        slice(g, left + r, top, CORNER, 0, midW, r, 2, CORNER, color);
        slice(g, right, top, CORNER + 2, 0, r, r, CORNER, CORNER, color);
        slice(g, left, top + r, 0, CORNER, r, midH, CORNER, 2, color);
        slice(g, left + r, top + r, CORNER, CORNER, midW, midH, 2, 2, color);
        slice(g, right, top + r, CORNER + 2, CORNER, r, midH, CORNER, 2, color);
        slice(g, left, bottom, 0, CORNER + 2, r, r, CORNER, CORNER, color);
        slice(g, left + r, bottom, CORNER, CORNER + 2, midW, r, 2, CORNER, color);
        slice(g, right, bottom, CORNER + 2, CORNER + 2, r, r, CORNER, CORNER, color);
        g.pose().popMatrix();
    }

    private static void slice(GuiGraphics g, int x, int y, int u, int v, int w, int h, int uw, int vh, int color) {
        if (w > 0 && h > 0) g.blit(RenderPipelines.GUI_TEXTURED, ROUND, x, y, u, v, w, h, uw, vh, TEX, TEX, color);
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
