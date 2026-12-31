package dev.soupclient.gui;

import dev.soupclient.Module;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** Presentación del HUD informativo. No participa en la actualización ni configuración de módulos. */
public final class HudVisuals {
    private static final int BASE = 0xF209090D;
    private static final int SURFACE = 0xFF191922;
    private static final int INNER = 0xFF252532;
    private static final int ACCENT = 0xFF914DE0;
    private static final int TEXT = 0xFFF2EEF8;
    private static final int MUTED = 0xFFB4A9C2;

    private HudVisuals() {}

    public static boolean handles(Module module) {
        return switch (module) {
            case FPS, CPS, PING, COORDS, CLOCK, EFFECTS, ARMOR, SPRINT, SNEAK -> true;
            default -> false;
        };
    }

    public static int width(Module module, List<Component> lines, Minecraft mc) {
        int textWidth = 0;
        for (Component line : lines) textWidth = Math.max(textWidth, mc.font.width(line));
        return module == Module.ARMOR ? Math.max(104, textWidth + 44) : Math.max(92, textWidth + 18);
    }

    public static int height(Module module, List<Component> lines) {
        if (lines.isEmpty()) return 0;
        if (module == Module.ARMOR) return lines.size() * 19 + 22;
        return 22 + lines.size() * 12 + 5;
    }

    public static void draw(GuiGraphics g, Module module, List<Component> lines, net.minecraft.world.item.ItemStack[] icons,
                            int width, int height, float pixels) {
        Minecraft mc = Minecraft.getInstance();
        if (module.settings.background) {
            Draw.panel(g, 0, 0, width, height, 7, BASE, pixels);
            Draw.round(g, 1, 1, width - 2, height - 2, 6, SURFACE, pixels);
        }
        Draw.round(g, 8, 8, 13, 3, 2, ACCENT, pixels);
        g.drawString(mc.font, module.title(), 27, 5, TEXT, false);
        Draw.round(g, 8, 17, width - 16, 1, 0, 0xFF34303D, pixels);

        if (module == Module.ARMOR) {
            for (int i = 0; i < lines.size(); i++) {
                int y = 22 + i * 19;
                g.renderItem(icons[i], 9, y);
                g.drawString(mc.font, lines.get(i), 31, y + 5, module.settings.color, false);
                if (i < lines.size() - 1) Draw.round(g, 31, y + 17, width - 40, 1, 0, 0x553F374A, pixels);
            }
            return;
        }
        for (int i = 0; i < lines.size(); i++) {
            g.drawString(mc.font, lines.get(i), 9, 23 + i * 12, module.settings.color, false);
        }
    }
}
