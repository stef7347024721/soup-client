package dev.soupclient.gui;

import dev.soupclient.Module;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** Tarjeta de un módulo: al pulsarla se activa o desactiva. */
final class ModuleCard extends FlatButton {
    private final Module module;
    private final Component title, description;

    ModuleCard(int x, int y, int w, int h, Module module) {
        super(x, y, w, h, module.title(), module::toggle);
        this.module = module;
        this.title = module.title();
        this.description = module.description();
    }

    @Override
    protected void renderContents(GuiGraphics g, int mouseX, int mouseY, float delta) {
        boolean on = module.settings.enabled;
        if (isFocused()) Draw.round(g, getX() - 1, getY() - 1, getWidth() + 2, getHeight() + 2, 9, Draw.ACCENT);
        boolean hover = mouseX >= getX() && mouseX < getX() + getWidth() && mouseY >= getY() && mouseY < getY() + getHeight();
        Draw.round(g, getX(), getY(), getWidth(), getHeight(), 8, hover ? Draw.HOVER : Draw.CARD);
        var font = Minecraft.getInstance().font;
        g.drawString(font, title, getX() + 8, getY() + 6, on ? Draw.TEXT : Draw.MUTED, false);
        Draw.push(g, getX() + 8, getY() + 17, 0.75f);
        g.drawString(font, description, 0, 0, Draw.MUTED, false);
        g.pose().popMatrix();
        // interruptor
        int sx = getX() + 8, sy = getY() + getHeight() - 14;
        Draw.round(g, sx, sy, 20, 10, 5, on ? Draw.ACCENT : Draw.LINE);
        Draw.round(g, on ? sx + 11 : sx + 1, sy + 1, 8, 8, 4, on ? 0xFF101115 : Draw.MUTED);
    }
}
