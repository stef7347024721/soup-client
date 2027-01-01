package dev.soupclient.gui;

import dev.soupclient.SoupClient;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.PlainTextButton;
import net.minecraft.client.gui.components.SpriteIconButton;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;

/** Menú principal: recoloca los botones originales y dibuja fondo, logo y piel de botón. */
public final class TitleStyle {
    // Paleta propia de estas pantallas; la de Draw no se toca.
    private static final int BASE = 0xFF0B0B0F, GREY = 0xFF2A2A32, PURPLE = 0xFF4C1D95, LIT = 0xFF6D28D9,
            TEXT = 0xFFF4F4F5, MUTED = 0xFFA1A1AA;

    private static final int RADIUS = 7, GAP = 6, SMALL_H = 20;
    private static final Identifier ICON = Identifier.fromNamespaceAndPath(SoupClient.MOD_ID, "icon.png");
    private static final Component NAME = Draw.text("soup client");

    private static int headerY, headerH, realmsRight, realmsY;

    private TitleStyle() {
    }

    public static void layout(List<AbstractWidget> widgets, int width, int height) {
        List<AbstractButton> big = new ArrayList<>(), row = new ArrayList<>(), icons = new ArrayList<>();
        AbstractButton realms = null, mods = null, options = null, quit = null;
        for (AbstractWidget widget : widgets) {
            // El aviso de copyright de Mojang (texto enlazado) se queda como está.
            if (!(widget instanceof AbstractButton button) || button instanceof PlainTextButton) continue;
            String key = button.getMessage().getContents() instanceof TranslatableContents t ? t.getKey() : "";
            if (button instanceof SpriteIconButton || button.getWidth() <= 24) icons.add(button);
            else if (key.equals("menu.online")) realms = button;
            else if (key.startsWith("modmenu.") || button.getClass().getSimpleName().startsWith("ModMenu")) mods = button;
            else if (key.equals("menu.options")) options = button;
            else if (key.equals("menu.quit")) quit = button;
            else big.add(button); // Un jugador, Multijugador, demo y botones de otros mods.
        }
        // Nombres cortos para que quepan en la fila pequeña.
        if (realms != null) realms.setMessage(Component.literal("Realms"));
        if (quit != null) quit.setMessage(Component.translatable("soupclient.title.quit"));
        for (AbstractButton button : new AbstractButton[]{realms, mods, options, quit}) {
            if (button != null) row.add(button);
        }

        int bigH = height >= 300 ? 28 : 22;
        headerH = height >= 300 ? 60 : 42;
        int total = headerH + big.size() * (bigH + GAP) + SMALL_H + GAP + (icons.isEmpty() ? 0 : SMALL_H);
        headerY = Math.max(4, (height - total) / 2 - 8);

        int y = headerY + headerH;
        int bigW = Math.min(220, width - 40);
        for (AbstractButton button : big) {
            place(button, (width - bigW) / 2, y, bigW, bigH);
            y += bigH + GAP;
        }
        int rowW = Math.min(300, width - 20);
        int left = (width - rowW) / 2;
        for (int i = 0; i < row.size(); i++) {
            // Bordes calculados así para que la fila mida exactamente rowW.
            int x = left + i * (rowW + GAP) / row.size();
            int next = left + (i + 1) * (rowW + GAP) / row.size();
            place(row.get(i), x, y, next - x - GAP, SMALL_H);
        }
        if (realms != null) {
            realmsRight = realms.getRight();
            realmsY = realms.getY();
        }
        y += SMALL_H + GAP;
        int x = (width - icons.size() * (SMALL_H + GAP) + GAP) / 2;
        for (AbstractButton button : icons) {
            place(button, x, y, SMALL_H, SMALL_H);
            x += SMALL_H + GAP;
        }
    }

    private static void place(AbstractButton button, int x, int y, int w, int h) {
        button.setRectangle(w, h, x, y);
        ((Skinned) (Object) button).soupclient$skin();
        if (!(button instanceof SpriteIconButton)) {
            button.setMessage(button.getMessage().copy()
                    .withStyle(Draw.FONT.withColor((button.active ? TEXT : MUTED) & 0xFFFFFF)));
        }
    }

    public static void background(GuiGraphics g) {
        int w = g.guiWidth(), h = g.guiHeight();
        g.fill(0, 0, w, h, BASE);
        g.fillGradient(0, h / 4, w, h, 0x004C1D95, 0x804C1D95);
    }

    /** Icono y nombre centrados, en el sitio del logo de Minecraft. */
    public static void header(GuiGraphics g, float alpha) {
        var font = Minecraft.getInstance().font;
        int icon = headerH >= 60 ? 32 : 22;
        float scale = headerH >= 60 ? 2f : 1.5f;
        int x = (g.guiWidth() - icon - 8 - Math.round(font.width(NAME) * scale)) / 2;
        g.blit(RenderPipelines.GUI_TEXTURED, ICON, x, headerY, 0, 0, icon, icon, 256, 256, 256, 256, ARGB.white(alpha));
        Draw.push(g, x + icon + 8, headerY + (icon - 8 * scale) / 2, scale);
        g.drawString(font, NAME, 0, 0, ARGB.color(alpha, TEXT), false);
        g.pose().popMatrix();
    }

    /** Fondo redondeado de un botón; hover va de 0 a 1 y alpha es la del fundido de entrada. */
    public static void button(GuiGraphics g, int x, int y, int w, int h, float hover, float alpha) {
        float s = Minecraft.getInstance().getWindow().getGuiScale();
        Draw.panel(g, x, y, w, h, RADIUS, ARGB.multiplyAlpha(ARGB.linearLerp(hover, PURPLE, LIT), alpha), s);
        Draw.panel(g, x + 1, y + 1, w - 2, h - 2, RADIUS - 1,
                ARGB.multiplyAlpha(ARGB.linearLerp(hover, GREY, LIT), alpha), s);
    }

    /** Los iconos de avisos de Realms van pegados a la posición original del botón. */
    public static void moveRealmsBadges(GuiGraphics g) {
        g.pose().translate(realmsRight - (g.guiWidth() / 2 + 100), realmsY - (g.guiHeight() / 4 + 96));
    }
}
