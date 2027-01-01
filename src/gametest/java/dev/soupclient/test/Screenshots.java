package dev.soupclient.test;

import dev.soupclient.Config;
import dev.soupclient.Module;
import dev.soupclient.SoupClient;
import dev.soupclient.gui.EditorScreen;
import dev.soupclient.gui.MenuScreen;
import java.util.function.Supplier;
import net.minecraft.client.gui.screens.Screen;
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
            context.runOnClient(HudBenchmark::run);
            shot(context, () -> new MenuScreen(null), "2-menu");
            shot(context, () -> new MenuScreen(null, Module.FPS), "3-opciones");
            context.runOnClient(mc -> SoupClient.config.waypoints.add(new Config.Waypoint("Base", 100, -60, 40, "overworld")));
            shot(context, () -> new MenuScreen(null, MenuScreen.Tab.WAYPOINTS), "5-waypoints");
            shot(context, () -> new MenuScreen(null, MenuScreen.Tab.SETTINGS), "6-ajustes");
            context.setScreen(() -> new EditorScreen(null));
            context.waitTicks(10);
            context.takeScreenshot("4-editor");
            context.setScreen(() -> null);

            // Funciones PvP encendidas, con objetos, fuego y escudo para ver que los Mixins cargan.
            world.getServer().runCommand("give @a golden_apple 8");
            world.getServer().runCommand("give @a ender_pearl 16");
            world.getServer().runCommand("item replace entity @a armor.feet with iron_boots[damage=180]");
            world.getServer().runCommand("item replace entity @a weapon.offhand with shield");
            world.getServer().runCommand("execute at @a run summon pig ~ ~ ~2 {NoAI:1b}");
            context.runOnClient(mc -> {
                for (Module m : Module.values()) {
                    if (m.ordinal() >= Module.ITEMS.ordinal()) m.toggle();
                }
                SoupClient.config.zoomSlow = true;
            });
            context.waitTicks(40);
            context.runOnClient(mc -> {
                var pig = mc.level.getEntitiesOfClass(net.minecraft.world.entity.animal.pig.Pig.class,
                        mc.player.getBoundingBox().inflate(6)).getFirst();
                mc.gameMode.attack(mc.player, pig);
            });
            context.waitTicks(15);
            context.runOnClient(mc -> {
                if (SoupClient.COMBO.count() != 1) throw new AssertionError("combo=" + SoupClient.COMBO.count() + " pendiente=" + SoupClient.COMBO.pendingId());
                mc.getToastManager().clear();
            });
            context.waitTicks(2);
            context.takeScreenshot("7-pvp");
            shot(context, () -> new MenuScreen(null, Module.ZOOM), "8-zoom");
            context.setScreen(() -> null);

            // Fuego bajo y barra de recarga.
            world.getServer().runCommand("gamemode survival @a");
            world.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst().setRemainingFireTicks(200));
            context.runOnClient(mc -> mc.player.getCooldowns().addCooldown(new net.minecraft.world.item.ItemStack(
                    net.minecraft.world.item.Items.ENDER_PEARL), 200));
            context.waitTicks(40);
            context.takeScreenshot("9-fuego");
            context.setScreen(() -> null);
        }

        // Menú principal (ya sin mundo): tamaño normal y ventana pequeña.
        context.waitTicks(60);
        context.runOnClient(mc -> mc.getToastManager().clear());
        context.takeScreenshot("10-titulo");
        context.getInput().resizeWindow(640, 480);
        context.waitTicks(20);
        context.takeScreenshot("11-titulo-pequeno");
    }

    private static void shot(ClientGameTestContext context, Supplier<Screen> screen, String name) {
        context.setScreen(screen::get);
        context.waitTicks(10);
        context.takeScreenshot(name);
    }
}
