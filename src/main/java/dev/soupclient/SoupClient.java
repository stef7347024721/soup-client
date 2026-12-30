package dev.soupclient;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class SoupClient implements ClientModInitializer {
    public static final String MOD_ID = "soupclient";

    private static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    private static final Component LABEL = Component.literal("soup client");

    @Override
    public void onInitializeClient() {
        // Marca temporal para ver que el mod carga; la Fase 2 la sustituye por los módulos.
        // Se engancha a CHAT (y no con addLast) para que F1 la oculte como al resto del HUD.
        HudElementRegistry.attachElementBefore(
                VanillaHudElements.CHAT,
                Identifier.fromNamespaceAndPath(MOD_ID, "watermark"),
                (graphics, delta) -> graphics.drawString(
                        Minecraft.getInstance().font, LABEL, 4, 4, 0xFFFFA94D, true));

        // Botón abajo a la izquierda para no chocar con los de vanilla ni con Mod Menu.
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            // Con F3+Esc el menú de pausa no tiene botones: no añadimos el nuestro.
            if (screen instanceof PauseScreen && !Screens.getButtons(screen).isEmpty()) {
                Screens.getButtons(screen).add(Button.builder(LABEL, button -> client.setScreen(new SoupMenuScreen(screen)))
                        .bounds(4, height - 24, 90, 20)
                        .build());
            }
        });

        LOGGER.info("soup client cargado");
    }
}
