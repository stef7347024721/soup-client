package dev.soupclient.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

final class ProfileRow extends FlatButton {
    private final boolean selected;

    ProfileRow(int x, int y, int w, String name, boolean selected, Runnable action) {
        super(x, y, w, 18, Draw.text(name), action);
        this.selected = selected;
    }

    @Override
    protected void renderContents(GuiGraphics g, int mouseX, int mouseY, float delta) {
        if (selected) Draw.bordered(g, getX(), getY(), getWidth(), getHeight(), 5, 0x553B82F6);
        else if (isHovered() || isFocused()) Draw.round(g, getX(), getY(), getWidth(), getHeight(), 5, Draw.HOVER);
        Draw.round(g, getX() + 4, getY() + 5, 8, 8, 4, selected ? Draw.ACCENT : 0x55FFFFFF);
        var font = Minecraft.getInstance().font;
        // Los nombres largos se reducen para caber antes del botón de editar.
        int room = getWidth() - 34;
        float scale = Math.min(1f, room / (float) Math.max(1, font.width(getMessage())));
        Draw.push(g, getX() + 16, getY() + 9 - 4 * scale, scale);
        g.drawString(font, getMessage(), 0, 0, selected ? Draw.TEXT : Draw.MUTED, false);
        g.pose().popMatrix();
    }
}
