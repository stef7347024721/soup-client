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
        g.drawString(font, getMessage(), getX() + (getWidth() - font.width(getMessage())) / 2,
                getY() + (getHeight() - 8) / 2, foreground, false);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
