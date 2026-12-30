package dev.soupclient.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;

/** Botón plano y redondeado; hereda foco, teclado, sonido y narrador de vanilla. */
public class FlatButton extends AbstractButton {
    private final Runnable action;
    int background = Draw.CARD;
    int foreground = Draw.TEXT;

    private String icon;
    private int dot;

    FlatButton icon(String icon) {
        this.icon = icon;
        return this;
    }

    /** Punto de color a la izquierda del texto (etiquetas de filtro). */
    FlatButton dot(int color) {
        this.dot = color;
        return this;
    }

    FlatButton(int x, int y, int w, int h, Component label, Runnable action) {
        super(x, y, w, h, label);
        this.action = action;
    }

    FlatButton colors(int background, int foreground) {
        this.background = background;
        this.foreground = foreground;
        return this;
    }

    @Override
    public void onPress(InputWithModifiers input) {
        action.run();
    }

    @Override
    protected void renderContents(GuiGraphics g, int mouseX, int mouseY, float delta) {
        if (isFocused()) Draw.round(g, getX() - 1, getY() - 1, getWidth() + 2, getHeight() + 2, 7, Draw.ACCENT);
        int fill = isHovered() && background == Draw.CARD ? Draw.HOVER : background;
        Draw.round(g, getX(), getY(), getWidth(), getHeight(), 6, fill);
        var font = Minecraft.getInstance().font;
        if (icon != null) {
            int size = Math.min(10, getHeight() - 4);
            Draw.icon(g, icon, getX() + (getWidth() - size) / 2, getY() + (getHeight() - size) / 2, size);
            return;
        }
        int textX = getX() + (getWidth() - font.width(getMessage()) + (dot != 0 ? 8 : 0)) / 2;
        if (dot != 0) Draw.round(g, textX - 8, getY() + getHeight() / 2 - 2, 4, 4, 2, dot);
        g.drawString(font, getMessage(), textX, getY() + (getHeight() - 8) / 2, foreground, false);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
