package dev.soupclient.gui;

import dev.soupclient.Config;
import dev.soupclient.Module;
import dev.soupclient.SoupClient;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

public final class MenuScreen extends Screen {
    public enum Tab { MODS, SETTINGS, WAYPOINTS }

    private enum Filter {
        ALL(Draw.ACCENT), NEW(Draw.ON), HUD(0xFF8B90A0), SERVER(0xFF8B90A0), MECHANIC(0xFF8B90A0);

        final int color;

        Filter(int color) {
            this.color = color;
        }

        boolean matches(Module m) {
            return switch (this) {
                case ALL -> true;
                case NEW -> m.ordinal() >= Module.ITEMS.ordinal();
                case HUD -> m.hasHud() && m != Module.PING && m != Module.SPRINT && m != Module.SNEAK;
                case SERVER -> m == Module.PING;
                case MECHANIC -> m == Module.SPRINT || m == Module.SNEAK || !m.hasHud();
            };
        }
    }

    private static final Module[] ORDER = {Module.FPS, Module.CPS, Module.SPRINT, Module.SNEAK, Module.ZOOM, Module.ARMOR,
            Module.KEYSTROKES, Module.COORDS, Module.EFFECTS, Module.PING, Module.CLOCK, Module.ITEMS, Module.COOLDOWNS,
            Module.DURABILITY, Module.SATURATION, Module.COMBO, Module.LOWFIRE, Module.LOWSHIELD};
    private static final int[] COLORS = {0xFFFFFFFF, 0xFF3B82F6, 0xFFFF6B81, 0xFF7CE38B, 0xFFFFA94D, 0xFFC79BFF};
    private static final int TOP = 26, SIDE = 112, WAYPOINT_ROW = 20;

    private final Screen parent;
    private Tab tab = Tab.MODS;
    private Filter filter = Filter.ALL;
    private Module selected; // modal de opciones
    private String renaming; // modal de perfil
    private EditBox nameBox;
    private String query = "";
    private boolean compact, alphabetical;
    private int scroll;
    private int left, top, panelWidth, panelHeight;
    private int modalX, modalY;
    private EditBox search;
    private final List<AbstractWidget> behind = new ArrayList<>();

    public MenuScreen(Screen parent) {
        super(Component.literal("soup client"));
        this.parent = parent;
    }

    /** Abre directamente el modal de un módulo. */
    public MenuScreen(Screen parent, Module selected) {
        this(parent);
        this.selected = selected;
    }

    public MenuScreen(Screen parent, Tab tab) {
        this(parent);
        this.tab = tab;
    }

    private static Component tr(String key) {
        return Draw.text(Component.translatable(key));
    }

    /** Mayúsculas con espacio fino entre letras. */
    private static Component spaced(String key) {
        String upper = Component.translatable(key).getString().toUpperCase(Locale.ROOT);
        return Draw.text(String.join("\u2009", upper.split("")));
    }

    private boolean modal() {
        return selected != null || renaming != null;
    }

    /** Con un modal abierto, lo de detrás se dibuja pero no recibe clics. */
    private <T extends AbstractWidget> T base(T widget) {
        if (modal()) behind.add(widget);
        else addRenderableWidget(widget);
        return widget;
    }

    /** Botón dibujado encima de una tarjeta o fila; su clic ya está registrado. */
    private void overlay(AbstractWidget widget) {
        if (modal()) behind.add(widget);
        else addRenderableOnly(widget);
    }

    @Override
    protected void init() {
        behind.clear();
        panelWidth = Math.min(520, width - 10);
        panelHeight = Math.min(300, height - 10);
        left = (width - panelWidth) / 2;
        top = (height - panelHeight) / 2;

        initTopBar();
        initProfiles();
        switch (tab) {
            case MODS -> initMods();
            case SETTINGS -> initSettings();
            case WAYPOINTS -> initWaypoints();
        }
        if (selected != null) initModuleModal();
        if (renaming != null) initProfileModal();
    }

    private void initTopBar() {
        int x = left + panelWidth / 2 - 99;
        for (Tab t : Tab.values()) {
            base(new FlatButton(x, top + 5, 64, 16, spaced("soupclient.tab." + t.name().toLowerCase(Locale.ROOT)), () -> {
                tab = t;
                scroll = 0;
                rebuildWidgets();
            }).colors(t == tab ? Draw.LINE : 0, t == tab ? Draw.TEXT : Draw.MUTED));
            x += 67;
        }
        base(new FlatButton(left + panelWidth - 22, top + 5, 16, 16, tr("gui.back"), this::closeAll).icon("close").colors(0, Draw.TEXT));
    }

    private void initProfiles() {
        int y = top + TOP + 18;
        int room = Math.max(1, (panelHeight - TOP - 18 - 44) / 20);
        List<String> names = new ArrayList<>(SoupClient.config.profiles.keySet());
        // Si hay más perfiles que huecos, la lista se desplaza para incluir el activo.
        int first = Math.max(0, names.indexOf(SoupClient.config.profile) - room + 1);
        for (String name : names.subList(first, Math.min(names.size(), first + room))) {
            boolean active = name.equals(SoupClient.config.profile);
            FlatButton edit = new FlatButton(left + SIDE - 20, y + 2, 14, 14, tr("soupclient.edit_profile"), () -> {
                renaming = name;
                rebuildWidgets();
            }).icon("edit").colors(0, Draw.TEXT);
            if (!modal()) addWidget(edit); // antes que la fila, para que reciba el clic
            base(new ProfileRow(left + 6, y, SIDE - 10, name, active, () -> {
                SoupClient.selectProfile(name);
                rebuildWidgets();
            }));
            overlay(edit);
            y += 20;
        }
        base(new FlatButton(left + 6, top + panelHeight - 42, SIDE - 10, 16, tr("soupclient.save_profile"), () -> {
            SoupClient.config.addProfile();
            SoupClient.selectProfile(SoupClient.config.profile);
            rebuildWidgets();
        }));
        base(new FlatButton(left + 6, top + panelHeight - 22, SIDE - 10, 16, tr("soupclient.edit_hud"),
                () -> minecraft.setScreen(new EditorScreen(this))).colors(Draw.ACCENT, Draw.TEXT));
    }

    private List<Module> visibleModules() {
        List<Module> list = new ArrayList<>();
        for (Module m : ORDER) {
            if (filter.matches(m) && m.title().getString().toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT))) list.add(m);
        }
        if (alphabetical) list.sort(Comparator.comparing(m -> m.title().getString()));
        return list;
    }

    private int columns() {
        return compact ? 4 : 3;
    }

    private int gridRows() {
        return Math.max(1, (panelHeight - TOP - 44 + 6) / (ModuleCard.HEIGHT + 6));
    }

    private void initMods() {
        int x = left + SIDE + 6, y = top + TOP + 4;
        for (Filter f : Filter.values()) {
            Component label = tr("soupclient.filter." + f.name().toLowerCase(Locale.ROOT));
            int w = font.width(label) + 18;
            base(new FlatButton(x, y, w, 14, label, () -> {
                filter = f;
                scroll = 0;
                rebuildWidgets();
            }).dot(f.color).colors(f == filter ? (f.color & 0xFFFFFF) | 0x55000000 : Draw.CARD, Draw.TEXT));
            x += w + 3;
        }
        int right = left + panelWidth - 6;
        base(new FlatButton(right - 33, y + 18, 15, 14, tr("soupclient.grid"), () -> {
            compact = !compact;
            scroll = 0;
            rebuildWidgets();
        }).icon("grid").colors(compact ? Draw.ACCENT : Draw.CARD, Draw.TEXT));
        base(new FlatButton(right - 15, y + 18, 15, 14, tr("soupclient.sort"), () -> {
            alphabetical = !alphabetical;
            rebuildWidgets();
        }).icon("sort").colors(alphabetical ? Draw.ACCENT : Draw.CARD, Draw.TEXT));

        search = new EditBox(font, left + SIDE + 12, y + 21, panelWidth - SIDE - 58, 10, tr("soupclient.search"));
        search.setBordered(false);
        search.addFormatter((value, offset) -> FormattedCharSequence.forward(value, Draw.FONT));
        search.setValue(query);
        search.setResponder(value -> {
            if (value.equals(query)) return;
            query = value;
            scroll = 0;
            rebuildWidgets();
            setFocused(search);
        });
        base(search);

        int columns = columns();
        int cardWidth = (panelWidth - SIDE - 12 - 6 * (columns - 1)) / columns;
        List<Module> modules = visibleModules();
        for (int i = scroll * columns; i < Math.min(modules.size(), (scroll + gridRows()) * columns); i++) {
            Module module = modules.get(i);
            int cx = left + SIDE + 6 + (i % columns) * (cardWidth + 6);
            int cy = top + TOP + 42 + (i / columns - scroll) * (ModuleCard.HEIGHT + 6);
            // Fila dividida: opciones a la izquierda, acceso al editor a la derecha.
            FlatButton options = new FlatButton(cx + 4, cy + 47, cardWidth - 26, 13, tr("soupclient.options"), () -> {
                selected = module;
                rebuildWidgets();
            }).colors(Draw.LINE, Draw.TEXT);
            FlatButton nodes = new FlatButton(cx + cardWidth - 20, cy + 47, 16, 13, tr("soupclient.edit_hud"),
                    () -> minecraft.setScreen(new EditorScreen(this))).icon("nodes").colors(Draw.LINE, Draw.TEXT);
            nodes.active = module.hasHud();
            if (!modal()) {
                addWidget(options);
                addWidget(nodes);
            }
            base(new ModuleCard(cx, cy, cardWidth, module));
            overlay(options);
            overlay(nodes);
        }
    }

    private void initSettings() {
        int x = left + SIDE + 130, y = top + TOP + 12;
        stepper(x, y, -0.5f, 0.5f);
        base(new FlatButton(x, y + 28, 80, 16, tr("soupclient.reset"), () -> {
            for (Module m : Module.values()) m.resetPosition();
            SoupClient.save();
        }));
    }

    private void stepper(int x, int y, float less, float more) {
        base(new FlatButton(x, y, 16, 16, Draw.text("-"), () -> zoomBy(less)));
        base(new FlatButton(x + 64, y, 16, 16, Draw.text("+"), () -> zoomBy(more)));
    }

    private void zoomBy(float amount) {
        SoupClient.config.zoom = Math.clamp(SoupClient.config.zoom + amount, 1.5f, 10f);
        changed();
    }

    private int waypointRows() {
        return Math.max(1, (panelHeight - TOP - 34) / WAYPOINT_ROW);
    }

    private void initWaypoints() {
        List<Config.Waypoint> list = SoupClient.config.waypoints;
        FlatButton add = new FlatButton(left + SIDE + 6, top + TOP + 4, 150, 16, tr("soupclient.add_waypoint"), () -> {
            var player = minecraft.player;
            list.add(new Config.Waypoint("Waypoint " + (list.size() + 1), player.getBlockX(), player.getBlockY(),
                    player.getBlockZ(), minecraft.level.dimension().identifier().getPath()));
            scroll = Math.max(0, list.size() - waypointRows());
            changed();
        }).colors(Draw.ACCENT, Draw.TEXT);
        add.active = minecraft.player != null;
        base(add);
        scroll = Math.clamp(scroll, 0, Math.max(0, list.size() - waypointRows()));
        for (int i = scroll; i < Math.min(list.size(), scroll + waypointRows()); i++) {
            int index = i;
            base(new FlatButton(left + panelWidth - 24, top + TOP + 27 + (i - scroll) * WAYPOINT_ROW, 14, 14,
                    tr("soupclient.delete"), () -> {
                list.remove(index);
                changed();
            }).icon("close").colors(Draw.OFF, Draw.TEXT));
        }
    }

    private void initModuleModal() {
        Config.Settings s = selected.settings;
        modalX = width / 2 - 100;
        modalY = height / 2 - 66;
        int x = modalX + 80, y = modalY + 28;
        if (selected == Module.ZOOM) {
            addRenderableWidget(new FlatButton(x, y, 16, 16, Draw.text("-"), () -> zoomBy(-0.5f)));
            addRenderableWidget(new FlatButton(x + 64, y, 16, 16, Draw.text("+"), () -> zoomBy(0.5f)));
            boolean slow = SoupClient.config.zoomSlow;
            addRenderableWidget(new FlatButton(x + 36, y + 44, 44, 16, tr(slow ? "options.on" : "options.off"), () -> {
                SoupClient.config.zoomSlow = !SoupClient.config.zoomSlow;
                changed();
            }).colors(slow ? Draw.ON : Draw.CARD, Draw.TEXT));
        } else if (selected.hasHud()) {
            for (int i = 0; i < COLORS.length; i++) {
                int color = COLORS[i];
                addRenderableWidget(new FlatButton(x + i * 18, y, 14, 14, Draw.text(s.color == color ? "•" : " "), () -> {
                    s.color = color;
                    changed();
                }).colors(color, 0xFF101115));
            }
            addRenderableWidget(new FlatButton(x, y + 22, 16, 16, Draw.text("-"), () -> scaleBy(-0.1f)));
            addRenderableWidget(new FlatButton(x + 64, y + 22, 16, 16, Draw.text("+"), () -> scaleBy(0.1f)));
            addRenderableWidget(new FlatButton(x, y + 44, 44, 16, tr(s.background ? "options.on" : "options.off"), () -> {
                s.background = !s.background;
                changed();
            }).colors(s.background ? Draw.ON : Draw.CARD, Draw.TEXT));
            addRenderableWidget(new FlatButton(x, y + 66, 80, 16, tr("soupclient.reset"), () -> {
                selected.resetPosition();
                changed();
            }));
        }
        addRenderableWidget(new FlatButton(width / 2 - 40, modalY + 116, 80, 16, tr("gui.done"), this::onClose)
                .colors(Draw.ACCENT, Draw.TEXT));
    }

    private void scaleBy(float amount) {
        Config.Settings s = selected.settings;
        s.scale = Math.clamp(Math.round((s.scale + amount) * 10) / 10f, 0.5f, 2f);
        changed();
    }

    private void initProfileModal() {
        modalX = width / 2 - 100;
        modalY = height / 2 - 40;
        nameBox = new EditBox(font, modalX + 16, modalY + 31, 168, 10, tr("soupclient.profile_name"));
        nameBox.setBordered(false);
        nameBox.setMaxLength(24);
        nameBox.addFormatter((value, offset) -> FormattedCharSequence.forward(value, Draw.FONT));
        nameBox.setValue(renaming);
        addRenderableWidget(nameBox);
        setInitialFocus(nameBox);
        addRenderableWidget(new FlatButton(modalX + 10, modalY + 52, 86, 16, tr("gui.done"), () -> {
            if (SoupClient.config.rename(renaming, nameBox.getValue())) {
                SoupClient.save();
                onClose();
            }
        }).colors(Draw.ACCENT, Draw.TEXT));
        FlatButton delete = new FlatButton(modalX + 104, modalY + 52, 86, 16, tr("soupclient.delete"), () -> {
            SoupClient.config.remove(renaming);
            SoupClient.selectProfile(SoupClient.config.profile);
            onClose();
        }).colors(Draw.OFF, Draw.TEXT);
        delete.active = SoupClient.config.profiles.size() > 1;
        addRenderableWidget(delete);
    }

    private void changed() {
        SoupClient.save();
        rebuildWidgets();
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        if (modal()) return false;
        int max = switch (tab) {
            case MODS -> Math.max(0, (visibleModules().size() + columns() - 1) / columns() - gridRows());
            case WAYPOINTS -> Math.max(0, SoupClient.config.waypoints.size() - waypointRows());
            case SETTINGS -> 0;
        };
        int next = Math.clamp(scroll - (int) Math.signum(vertical), 0, max);
        if (next != scroll) {
            scroll = next;
            rebuildWidgets();
        }
        return true;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.renderBackground(g, mouseX, mouseY, delta); // desenfoque del juego
        g.fill(0, 0, width, height, 0x55000000);
        Draw.bordered(g, left, top, panelWidth, panelHeight, 10, Draw.PANEL);
        g.fill(left, top + TOP, left + panelWidth, top + TOP + 1, Draw.LINE);
        g.fill(left + SIDE, top + TOP + 1, left + SIDE + 1, top + panelHeight, Draw.LINE);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        if (tab == Tab.MODS) Draw.bordered(g, left + SIDE + 6, top + TOP + 22, panelWidth - SIDE - 46, 14, 5, Draw.CARD);
        // Los widgets del modal se añaden al final: se separa la capa justo antes de dibujarlos.
        if (modal()) {
            renderBase(g, mouseX, mouseY, delta);
        } else {
            super.render(g, mouseX, mouseY, delta);
            renderLabels(g);
        }
    }

    private void renderBase(GuiGraphics g, int mouseX, int mouseY, float delta) {
        for (AbstractWidget widget : behind) widget.render(g, -1, -1, delta);
        renderLabels(g);
        g.nextStratum();
        g.fill(0, 0, width, height, 0x99000000);
        int h = selected != null ? 140 : 78;
        Draw.bordered(g, modalX, modalY, 200, h, 9, 0xF5171A21);
        Component title = selected != null ? selected.title() : tr("soupclient.edit_profile");
        Draw.centered(g, title, width / 2, modalY + 9, Draw.TEXT);
        if (renaming != null) Draw.bordered(g, modalX + 10, modalY + 26, 180, 18, 5, Draw.CARD);
        super.render(g, mouseX, mouseY, delta); // solo los widgets del modal
        if (selected == null) return;
        int x = modalX + 12, y = modalY + 32;
        if (selected == Module.ZOOM) {
            label(g, "soupclient.zoom_level", x, y);
            Draw.centered(g, Draw.text(SoupClient.config.zoom + "x"), modalX + 120, y, Draw.TEXT);
            label(g, "soupclient.zoom_key", x, y + 24);
            label(g, "soupclient.zoom_slow", x, y + 48);
            return;
        }
        if (!selected.hasHud()) {
            label(g, "soupclient.no_options", x, y);
            return;
        }
        label(g, "soupclient.color", x, y - 1);
        label(g, "soupclient.scale", x, y + 22);
        label(g, "soupclient.background", x, y + 44);
        label(g, "soupclient.position", x, y + 66);
        Draw.centered(g, Draw.text(Math.round(selected.settings.scale * 100) + "%"), modalX + 120, y + 22, Draw.TEXT);
    }

    private void renderLabels(GuiGraphics g) {
        g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED,
                net.minecraft.resources.Identifier.fromNamespaceAndPath(SoupClient.MOD_ID, "icon.png"),
                left + 7, top + 5, 0, 0, 16, 16, 16, 16);
        g.drawString(font, Draw.text("soup client"), left + 27, top + 9, Draw.TEXT, false);
        g.drawString(font, spaced("soupclient.profiles"), left + 9, top + TOP + 6, Draw.MUTED, false);
        if (tab == Tab.MODS && query.isEmpty() && search != null && !search.isFocused()) {
            g.drawString(font, tr("soupclient.search"), search.getX(), search.getY(), Draw.MUTED, false);
        }
        int x = left + SIDE + 14, y = top + TOP + 16;
        if (tab == Tab.SETTINGS) {
            label(g, "soupclient.zoom_level", x, y);
            Draw.centered(g, Draw.text(SoupClient.config.zoom + "x"), left + SIDE + 170, y, Draw.TEXT);
            label(g, "soupclient.position", x, y + 28);
            label(g, "soupclient.zoom_key", x, y + 56);
        }
        if (tab != Tab.WAYPOINTS) return;
        List<Config.Waypoint> list = SoupClient.config.waypoints;
        if (list.isEmpty()) label(g, "soupclient.no_waypoints", x, top + TOP + 32);
        for (int i = scroll; i < Math.min(list.size(), scroll + waypointRows()); i++) {
            Config.Waypoint w = list.get(i);
            int rowY = top + TOP + 25 + (i - scroll) * WAYPOINT_ROW;
            Draw.round(g, left + SIDE + 6, rowY, panelWidth - SIDE - 34, 18, 5, Draw.CARD);
            g.drawString(font, Draw.text(w.name()), x, rowY + 5, Draw.TEXT, false);
            String info = w.x() + " / " + w.y() + " / " + w.z() + "  " + w.dimension();
            if (minecraft.player != null && minecraft.level.dimension().identifier().getPath().equals(w.dimension())) {
                info += "  " + (int) Math.sqrt(minecraft.player.blockPosition()
                        .distSqr(new net.minecraft.core.BlockPos(w.x(), w.y(), w.z()))) + " m";
            }
            Component text = Draw.text(info);
            g.drawString(font, text, left + panelWidth - 34 - font.width(text), rowY + 5, Draw.MUTED, false);
        }
    }

    private void label(GuiGraphics g, String key, int x, int y) {
        g.drawString(font, tr(key), x, y, Draw.MUTED, false);
    }

    /** Esc o "Hecho": primero cierra el modal. */
    @Override
    public void onClose() {
        if (modal()) {
            selected = null;
            renaming = null;
            rebuildWidgets();
            return;
        }
        closeAll();
    }

    private void closeAll() {
        SoupClient.save();
        minecraft.setScreen(parent);
    }
}
