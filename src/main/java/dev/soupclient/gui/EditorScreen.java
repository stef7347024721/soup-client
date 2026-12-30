package dev.soupclient.gui;

import dev.soupclient.HudLayout;
import dev.soupclient.Module;
import dev.soupclient.SoupClient;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Editor del HUD: arrastrar para mover, rueda para cambiar el tamaño. */
public final class EditorScreen extends Screen {
    private final Screen parent;
    private Module dragged;
    private double grabX, grabY;

    public EditorScreen(Screen parent) {
        super(Component.literal("soup client HUD"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        for (Module module : Module.values()) {
            if (module.settings.enabled && module.hasHud()) module.update(minecraft, true);
        }
        addRenderableWidget(new FlatButton(width / 2 - 92, height / 2 + 6, 90, 20,
                Draw.text(Component.translatable("soupclient.reset")), () -> {
            for (Module module : Module.values()) module.resetPosition();
        }));
        addRenderableWidget(new FlatButton(width / 2 + 2, height / 2 + 6, 90, 20,
                Draw.text(Component.translatable("gui.done")), this::onClose).colors(Draw.ACCENT, 0xFF101115));
    }

    private static int w(Module m) {
        return Math.round(m.width() * m.settings.scale);
    }

    private static int h(Module m) {
        return Math.round(m.height() * m.settings.scale);
    }

    private Module at(double mouseX, double mouseY) {
        Module[] all = Module.values();
        for (int i = all.length - 1; i >= 0; i--) {
            Module m = all[i];
            if (!m.settings.enabled || !m.hasHud() || m.width() == 0) continue;
            int x = HudLayout.toPixels(m.settings.x, width, w(m));
            int y = HudLayout.toPixels(m.settings.y, height, h(m));
            if (mouseX >= x && mouseX < x + w(m) && mouseY >= y && mouseY < y + h(m)) return m;
        }
        return null;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) return true;
        dragged = event.button() == 0 ? at(event.x(), event.y()) : null;
        if (dragged == null) return false;
        grabX = event.x() - HudLayout.toPixels(dragged.settings.x, width, w(dragged));
        grabY = event.y() - HudLayout.toPixels(dragged.settings.y, height, h(dragged));
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (dragged == null) return super.mouseDragged(event, dx, dy);
        dragged.settings.x = Math.clamp(HudLayout.toFraction((int) (event.x() - grabX), width, w(dragged)), 0f, 1f);
        dragged.settings.y = Math.clamp(HudLayout.toFraction((int) (event.y() - grabY), height, h(dragged)), 0f, 1f);
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        dragged = null;
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        Module m = at(mouseX, mouseY);
        if (m == null) return false;
        m.settings.scale = Math.clamp(Math.round((m.settings.scale + (float) Math.signum(vertical) * 0.1f) * 10) / 10f, 0.5f, 2f);
        return true;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        g.fill(0, 0, width, height, 0x80000000); // sin desenfoque: hay que ver el HUD
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        if (dragged != null) {
            if (dragged.settings.x == 0.5f) g.fill(width / 2, 0, width / 2 + 1, height, Draw.ACCENT);
            if (dragged.settings.y == 0.5f) g.fill(0, height / 2, width, height / 2 + 1, Draw.ACCENT);
        }
        Module hovered = dragged != null ? dragged : at(mouseX, mouseY);
        for (Module m : Module.values()) {
            if (!m.settings.enabled || !m.hasHud() || m.width() == 0) continue;
            int x = HudLayout.toPixels(m.settings.x, width, w(m));
            int y = HudLayout.toPixels(m.settings.y, height, h(m));
            Draw.round(g, x - 2, y - 2, w(m) + 4, h(m) + 4, 7, m == hovered ? 0x66FFA94D : 0x22FFFFFF);
            SoupClient.renderModule(g, m);
        }
        Component hint = Draw.text(Component.translatable("soupclient.editor_hint"));
        g.drawString(font, hint, (width - font.width(hint)) / 2, height / 2 - 12, Draw.TEXT, false);
        super.render(g, mouseX, mouseY, delta);
    }

    @Override
    public void onClose() {
        SoupClient.save();
        minecraft.setScreen(parent);
    }
}
