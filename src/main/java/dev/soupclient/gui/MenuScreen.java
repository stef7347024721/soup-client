package dev.soupclient.gui;

import dev.soupclient.Config;
import dev.soupclient.Module;
import dev.soupclient.SoupClient;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.util.FormattedCharSequence;

public final class MenuScreen extends Screen {
    private static final Identifier ICON = Identifier.fromNamespaceAndPath(SoupClient.MOD_ID, "icon.png");
    private static final int[] COLORS = {0xFFFFFFFF, 0xFFFFA94D, 0xFFFF6B81, 0xFF7CE38B, 0xFF5CC8FF, 0xFFC79BFF};
    private static final int COLUMNS = 3, CARD_HEIGHT = 42, GAP = 6;

    private final Screen parent;
    private Module selected;
    private EditBox search;
    private String query = "";
    private int left, top, panelWidth, panelHeight, scrollRow;

    public MenuScreen(Screen parent) {
        super(Component.literal("soup client"));
        this.parent = parent;
    }

    /** Abre directamente los ajustes de un módulo. */
    public MenuScreen(Screen parent, Module selected) {
        this(parent);
        this.selected = selected;
    }

    private static Component tr(String key) {
        return Draw.text(Component.translatable(key));
    }

    @Override
    protected void init() {
        panelWidth = Math.min(390, width - 16);
        panelHeight = Math.min(228, height - 12);
        left = (width - panelWidth) / 2;
        top = (height - panelHeight) / 2;

        if (selected != null) {
            initSettings();
            return;
        }
        addRenderableWidget(new FlatButton(left + panelWidth - 80, top + 9, 70, 18, tr("soupclient.edit_hud"),
                () -> minecraft.setScreen(new EditorScreen(this))).colors(Draw.ACCENT, 0xFF101115));

        search = new EditBox(font, left + panelWidth - 188, top + 14, 96, 10, tr("soupclient.search"));
        search.setBordered(false);
        search.addFormatter((value, offset) -> FormattedCharSequence.forward(value, Draw.FONT));
        search.setValue(query);
        search.setResponder(value -> {
            if (value.equals(query)) return;
            query = value;
            scrollRow = 0;
            rebuildWidgets();
            setFocused(search);
        });
        addRenderableWidget(search);

        int cardWidth = (panelWidth - 20 - GAP * (COLUMNS - 1)) / COLUMNS;
        int visibleRows = visibleRows();
        int index = 0;
        for (Module module : Module.values()) {
            if (!module.title().getString().toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT))) continue;
            int row = index / COLUMNS - scrollRow;
            int column = index % COLUMNS;
            index++;
            if (row < 0 || row >= visibleRows) continue;
            int x = left + 10 + column * (cardWidth + GAP);
            int y = top + 36 + row * (CARD_HEIGHT + GAP);
            // El botón de ajustes se registra antes para que reciba el clic; se dibuja encima.
            FlatButton options = new FlatButton(x + cardWidth - 24, y + CARD_HEIGHT - 15, 18, 12, Draw.text("•••"), () -> {
                selected = module;
                rebuildWidgets();
            }).colors(Draw.LINE, Draw.TEXT);
            addWidget(options);
            addRenderableWidget(new ModuleCard(x, y, cardWidth, CARD_HEIGHT, module));
            addRenderableOnly(options);
        }
    }

    private int visibleRows() {
        return Math.max(1, (panelHeight - 40 + GAP) / (CARD_HEIGHT + GAP));
    }

    private void initSettings() {
        Config.Settings s = selected.settings;
        int x = left + 130, y = top + 50;
        addRenderableWidget(new FlatButton(left + 10, top + 9, 52, 18, tr("soupclient.back"), () -> {
            selected = null;
            rebuildWidgets();
        }));
        if (selected == Module.ZOOM) {
            stepper(x, y, () -> SoupClient.config.zoom -= 0.5f, () -> SoupClient.config.zoom += 0.5f, 1.5f, 10f);
            return;
        }
        for (int i = 0; i < COLORS.length; i++) {
            int color = COLORS[i];
            addRenderableWidget(new FlatButton(x + i * 22, y, 18, 18, Draw.text(s.color == color ? "•" : " "), () -> {
                s.color = color;
                changed();
            }).colors(color, 0xFF101115));
        }
        stepper(x, y + 30, () -> s.scale -= 0.1f, () -> s.scale += 0.1f, 0.5f, 2f);
        addRenderableWidget(new FlatButton(x, y + 60, 60, 18, tr(s.background ? "options.on" : "options.off"), () -> {
            s.background = !s.background;
            changed();
        }).colors(s.background ? Draw.ACCENT : Draw.CARD, s.background ? 0xFF101115 : Draw.TEXT));
        addRenderableWidget(new FlatButton(x, y + 90, 128, 18, tr("soupclient.reset"), () -> {
            selected.resetPosition();
            changed();
        }));
    }

    private void stepper(int x, int y, Runnable less, Runnable more, float min, float max) {
        addRenderableWidget(new FlatButton(x, y, 18, 18, Draw.text("-"), () -> step(less, min, max)));
        addRenderableWidget(new FlatButton(x + 62, y, 18, 18, Draw.text("+"), () -> step(more, min, max)));
    }

    private void step(Runnable change, float min, float max) {
        change.run();
        if (selected == Module.ZOOM) {
            SoupClient.config.zoom = Math.clamp(SoupClient.config.zoom, min, max);
        } else {
            selected.settings.scale = Math.clamp(Math.round(selected.settings.scale * 10) / 10f, min, max);
        }
        changed();
    }

    private void changed() {
        SoupClient.save();
        rebuildWidgets();
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        if (selected != null) return false;
        long matches = java.util.Arrays.stream(Module.values())
                .filter(m -> m.title().getString().toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT))).count();
        int maxRow = Math.max(0, (int) Math.ceil(matches / (double) COLUMNS) - visibleRows());
        int next = Math.clamp(scrollRow - (int) Math.signum(vertical), 0, maxRow);
        if (next != scrollRow) {
            scrollRow = next;
            rebuildWidgets();
        }
        return true;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.renderBackground(g, mouseX, mouseY, delta);
        g.fill(0, 0, width, height, 0x66000000);
        Draw.round(g, left, top, panelWidth, panelHeight, 12, Draw.PANEL);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        if (selected == null) {
            Draw.round(g, left + panelWidth - 196, top + 9, 110, 18, 6, Draw.CARD);
        }
        super.render(g, mouseX, mouseY, delta);
        if (selected == null) {
            g.blit(RenderPipelines.GUI_TEXTURED, ICON, left + 10, top + 9, 0, 0, 18, 18, 18, 18);
            g.drawString(font, Draw.text("soup client"), left + 34, top + 14, Draw.TEXT, false);
            if (query.isEmpty() && !search.isFocused()) {
                g.drawString(font, tr("soupclient.search"), search.getX(), search.getY(), Draw.MUTED, false);
            }
            return;
        }
        g.drawString(font, selected.title(), left + 72, top + 14, Draw.TEXT, false);
        int x = left + 16, y = top + 55;
        if (selected == Module.ZOOM) {
            label(g, "soupclient.zoom_level", x, y);
            g.drawString(font, Draw.text(SoupClient.config.zoom + "x"), left + 154, y, Draw.TEXT, false);
            label(g, "soupclient.zoom_key", x, y + 30);
            return;
        }
        label(g, "soupclient.color", x, y);
        label(g, "soupclient.scale", x, y + 30);
        label(g, "soupclient.background", x, y + 60);
        label(g, "soupclient.position", x, y + 90);
        g.drawString(font, Draw.text(Math.round(selected.settings.scale * 100) + "%"), left + 154, y + 30, Draw.TEXT, false);
    }

    private void label(GuiGraphics g, String key, int x, int y) {
        g.drawString(font, tr(key), x, y, Draw.MUTED, false);
    }

    @Override
    public void onClose() {
        SoupClient.save();
        minecraft.setScreen(parent);
    }
}
