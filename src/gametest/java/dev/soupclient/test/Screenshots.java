package dev.soupclient.test;

import dev.soupclient.Module;
import dev.soupclient.gui.EditorScreen;
import dev.soupclient.gui.MenuScreen;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/** Abre el juego de verdad, recorre las pantallas y guarda capturas. */
public class Screenshots implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        // La máquina de CI dibuja sin gráfica: ventana pequeña y poca distancia al cargar.
        context.runOnClient(mc -> {
            mc.options.renderDistance().set(2);
            mc.options.simulationDistance().set(5);
        });
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getClientWorld().waitForChunksRender();
            context.getInput().resizeWindow(1280, 720);
            world.getServer().runCommand("effect give @a speed 600 1");
            world.getServer().runCommand("item replace entity @a armor.head with diamond_helmet");
            world.getServer().runCommand("item replace entity @a armor.chest with iron_chestplate");
            context.runOnClient(mc -> {
                Module.SPRINT.toggle();
            });
            context.waitTicks(40);
            context.runOnClient(mc -> mc.getToastManager().clear());
            context.waitTicks(5);
            context.takeScreenshot("1-hud");
            context.setScreen(() -> new MenuScreen(null));
            context.waitTicks(10);
            context.takeScreenshot("2-menu");
            context.setScreen(() -> new MenuScreen(null, Module.FPS));
            context.waitTicks(10);
            context.takeScreenshot("3-ajustes");
            context.setScreen(() -> new EditorScreen(null));
            context.waitTicks(10);
            context.takeScreenshot("4-editor");
            context.setScreen(() -> null);
        }
    }
}
