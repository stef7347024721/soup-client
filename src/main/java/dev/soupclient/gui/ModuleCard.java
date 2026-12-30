package dev.soupclient.gui;

import dev.soupclient.Module;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** Tarjeta: icono, título y barra de estado. Al pulsarla se activa o desactiva. */
final class ModuleCard extends FlatButton {
    static final int HEIGHT = 76, BAR = 14;
    private final Module module;
    private final Component title;
    private final Component on = Draw.text(Component.translatable("soupclient.enabled"));
    private final Component off = Draw.text(Component.translatable("soupclient.disabled"));

    ModuleCard(int x, int y, int w, Module module) {
        super(x, y, w, HEIGHT, module.title(), module::toggle);
        this.module = module;
        this.title = module.title();
    }

    @Override
    protected void renderContents(GuiGraphics g, int mouseX, int mouseY, float delta) {
        boolean enabled = module.settings.enabled;
        int x = getX(), y = getY(), w = getWidth(), h = getHeight();
        if (isFocused()) Draw.round(g, x - 2, y - 2, w + 4, h + 4, 9, Draw.ACCENT);
        boolean hover = mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
        Draw.bordered(g, x, y, w, h, 7, hover ? Draw.HOVER : Draw.CARD);
        Draw.icon(g, module.id, x + w / 2 - 11, y + 7, 22);
        Draw.centered(g, title, x + w / 2, y + 33, Draw.TEXT);
        g.fill(x + 6, y + 45, x + w - 6, y + 46, Draw.LINE);
        // Barra inferior a todo el ancho, redondeada solo por abajo.
        g.enableScissor(x, y + h - BAR, x + w, y + h);
        Draw.round(g, x, y + h - BAR - 10, w, BAR + 10, 7, enabled ? Draw.ON : Draw.OFF);
        g.disableScissor();
        Draw.centered(g, enabled ? on : off, x + w / 2, y + h - BAR + 3, Draw.TEXT);
    }
}
