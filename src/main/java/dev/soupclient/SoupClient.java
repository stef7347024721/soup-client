package dev.soupclient;

import com.mojang.blaze3d.platform.InputConstants;
import dev.soupclient.gui.Draw;
import dev.soupclient.gui.EditorScreen;
import dev.soupclient.gui.MenuScreen;
import dev.soupclient.gui.TitleStyle;
import java.nio.file.Path;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class SoupClient implements ClientModInitializer {
    public static final String MOD_ID = "soupclient";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    public static final CpsCounter LEFT = new CpsCounter();
    public static final CpsCounter RIGHT = new CpsCounter();

    public static final Combo COMBO = new Combo();
    private static int lastTargetHurt, lastSelfHurt;

    public static Config config;
    private static final Module[] MODULES = Module.values(); // values() copia el array en cada llamada
    private static ConfigWriter writer;
    private static KeyMapping zoomKey;
    private static float zoomNow = 1f, zoomBefore = 1f;

    @Override
    public void onInitializeClient() {
        Path file = FabricLoader.getInstance().getConfigDir().resolve("soupclient.json");
        config = Config.load(file);
        writer = new ConfigWriter(file, () -> config.toJson());
        ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> writer.close());
        for (Module module : Module.values()) module.bind(config);

        zoomKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.soupclient.zoom", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_C,
                KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MOD_ID, "main"))));

        // Las opciones del juego solo existen cuando el cliente ya ha arrancado.
        ClientLifecycleEvents.CLIENT_STARTED.register(mc -> {
            for (Module module : Module.values()) {
                if (module.settings.enabled) module.applyVanillaToggle();
            }
        });

        ClientTickEvents.END_CLIENT_TICK.register(SoupClient::tick);

        // Solo anota a quién se ha atacado; devuelve PASS para no cambiar nada.
        AttackEntityCallback.EVENT.register((player, level, hand, target, hit) -> {
            if (level.isClientSide() && Module.COMBO.settings.enabled && target instanceof LivingEntity living) {
                COMBO.attack(living.getId(), Math.sqrt(living.getBoundingBox().distanceToSqr(player.getEyePosition())));
                lastTargetHurt = living.hurtTime;
            }
            return InteractionResult.PASS;
        });

        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT,
                Identifier.fromNamespaceAndPath(MOD_ID, "hud"), (g, delta) -> renderHud(g));

        // Fase posterior a la normal: así Mod Menu ya ha añadido su botón cuando recolocamos.
        Identifier late = Identifier.fromNamespaceAndPath(MOD_ID, "late");
        ScreenEvents.AFTER_INIT.addPhaseOrdering(Event.DEFAULT_PHASE, late);
        ScreenEvents.AFTER_INIT.register(late, (client, screen, width, height) -> {
            if (screen instanceof TitleScreen) TitleStyle.layout(Screens.getButtons(screen), width, height);
        });

        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            // Con F3+Esc el menú de pausa no tiene botones: no añadimos el nuestro.
            if (screen instanceof PauseScreen && !Screens.getButtons(screen).isEmpty()) {
                Screens.getButtons(screen).add(Button.builder(Component.literal("soup client"),
                                button -> client.setScreen(new MenuScreen(screen)))
                        .bounds(4, height - 24, 90, 20)
                        .build());
            }
        });
    }

    private static void tick(Minecraft mc) {
        writer.tick();
        Module.checkFont(mc);
        zoomBefore = zoomNow;
        boolean zooming = Module.ZOOM.settings.enabled && mc.screen == null && zoomKey.isDown();
        zoomNow += ((zooming ? config.zoom : 1f) - zoomNow) * 0.6f;
        if (!zooming && zoomNow < 1.01f) zoomNow = 1f;

        if (Module.COMBO.settings.enabled) tickCombo(mc);

        boolean editing = mc.screen instanceof EditorScreen;
        for (Module module : MODULES) {
            if (module.settings.enabled && module.hasHud()) module.update(mc, editing);
        }
    }

    private static void tickCombo(Minecraft mc) {
        if (mc.player == null || mc.level == null) return;
        boolean targetHit = false;
        if (COMBO.pendingId() != -1 && mc.level.getEntity(COMBO.pendingId()) instanceof LivingEntity target) {
            targetHit = target.hurtTime > lastTargetHurt;
            lastTargetHurt = target.hurtTime;
        }
        COMBO.tick(targetHit, mc.player.hurtTime > lastSelfHurt);
        lastSelfHurt = mc.player.hurtTime;
    }

    public static float zoom(float partialTick) {
        return zoomBefore + (zoomNow - zoomBefore) * partialTick;
    }

    public static void renderHud(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof EditorScreen || mc.getDebugOverlay().showDebugScreen()) return;
        for (Module module : MODULES) {
            if (module.settings.enabled && module.hasHud()) renderModule(g, module);
        }
    }

    public static void renderModule(GuiGraphics g, Module module) {
        Config.Settings s = module.settings;
        int x = HudLayout.toPixels(s.x, g.guiWidth(), Math.round(module.width() * s.scale));
        int y = HudLayout.toPixels(s.y, g.guiHeight(), Math.round(module.height() * s.scale));
        Draw.push(g, x, y, s.scale);
        module.draw(g);
        g.pose().popMatrix();
    }

    public static long now() {
        return System.nanoTime() / 1_000_000;
    }

    /** Cambia de perfil y vuelve a enlazar los módulos. */
    public static void selectProfile(String name) {
        config.profile = name;
        for (Module module : Module.values()) {
            boolean was = module.settings.enabled;
            module.bind(config);
            if (was != module.settings.enabled) module.applyVanillaToggle();
        }
        save();
    }

    public static void save() {
        writer.request();
    }
}
