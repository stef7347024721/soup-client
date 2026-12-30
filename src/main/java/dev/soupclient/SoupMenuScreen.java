package dev.soupclient;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

// Pantalla provisional: el menú real llega en la Fase 3.
public final class SoupMenuScreen extends Screen {
    private final Screen parent;

    public SoupMenuScreen(Screen parent) {
        super(Component.literal("soup client"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> onClose())
                .bounds(width / 2 - 50, height - 40, 100, 20)
                .build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, title, width / 2, 20, 0xFFFFA94D);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }
}
