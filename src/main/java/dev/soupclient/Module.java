package dev.soupclient;

import dev.soupclient.gui.Draw;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffectUtil;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Un elemento configurable. Si está desactivado no se actualiza ni se dibuja. */
public enum Module {
    FPS(true, 0f, 0f),
    CPS(true, 0f, 0.095f),
    PING(true, 0f, 0.19f),
    COORDS(true, 0f, 0.34f),
    CLOCK(true, 1f, 0.24f),
    KEYSTROKES(true, 0f, 0.64f),
    ARMOR(true, 1f, 0.75f),
    EFFECTS(true, 1f, 0.45f),
    SPRINT(false, 1f, 1f),
    SNEAK(false, 1f, 0.91f),
    ZOOM(true, 0f, 0f);

    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    public final String id = name().toLowerCase(java.util.Locale.ROOT);
    private final boolean defaultEnabled;
    private final float defaultX, defaultY;
    public Config.Settings settings;

    // Caché: se recalcula 20 veces por segundo y solo si cambia el texto.
    private final List<Component> lines = new ArrayList<>();
    private final List<String> raw = new ArrayList<>();
    private final ItemStack[] armor = new ItemStack[4];
    private int width, height;
    private int measuredFont = -1;

    Module(boolean defaultEnabled, float defaultX, float defaultY) {
        this.defaultEnabled = defaultEnabled;
        this.defaultX = defaultX;
        this.defaultY = defaultY;
    }

    public void bind(Config config) {
        settings = config.active().computeIfAbsent(id, key -> {
            Config.Settings s = new Config.Settings();
            s.enabled = defaultEnabled;
            s.x = defaultX;
            s.y = defaultY;
            return s;
        });
    }

    public void resetPosition() {
        settings.x = defaultX;
        settings.y = defaultY;
        settings.scale = 1f;
    }

    public boolean hasHud() {
        return this != ZOOM;
    }

    public Component title() {
        return Draw.text(Component.translatable("soupclient.module." + id));
    }

    public Component description() {
        return Draw.text(Component.translatable("soupclient.module." + id + ".desc"));
    }

    public void toggle() {
        settings.enabled = !settings.enabled;
        applyVanillaToggle();
        SoupClient.save();
    }

    /** Toggle sprint/sneak usan la opción del propio juego: no tocamos el movimiento. */
    public void applyVanillaToggle() {
        var options = Minecraft.getInstance().options;
        if (this == SPRINT) options.toggleSprint().set(settings.enabled);
        if (this == SNEAK) options.toggleCrouch().set(settings.enabled);
    }

    /** @param preview datos de ejemplo para el editor cuando no hay nada que mostrar */
    public void update(Minecraft mc, boolean preview) {
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) return;
        List<String> next = new ArrayList<>(3);
        switch (this) {
            case FPS -> next.add(mc.getFps() + " FPS");
            case CPS -> {
                long now = SoupClient.now();
                next.add(SoupClient.LEFT.count(now) + " | " + SoupClient.RIGHT.count(now) + " CPS");
            }
            case PING -> {
                PlayerInfo info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(player.getUUID());
                next.add((info == null ? 0 : info.getLatency()) + " ms");
            }
            case COORDS -> {
                next.add("XYZ " + player.getBlockX() + " / " + player.getBlockY() + " / " + player.getBlockZ());
                next.add(I18n.get("soupclient.direction." + player.getDirection().getName()));
                mc.level.getBiome(player.blockPosition()).unwrapKey().ifPresent(key ->
                        next.add(I18n.get(key.identifier().toLanguageKey("biome"))));
            }
            case CLOCK -> {
                LocalTime time = LocalTime.now();
                next.add(String.format("%02d:%02d", time.getHour(), time.getMinute()));
            }
            case SPRINT -> {
                if (preview || player.isSprinting() || mc.options.keySprint.isDown()) next.add(I18n.get("soupclient.sprinting"));
            }
            case SNEAK -> {
                if (preview || mc.options.keyShift.isDown()) next.add(I18n.get("soupclient.sneaking"));
            }
            case EFFECTS -> {
                for (MobEffectInstance effect : player.getActiveEffects()) {
                    int level = effect.getAmplifier() + 1;
                    next.add(effect.getEffect().value().getDisplayName().getString() + (level > 1 ? " " + level : "")
                            + "  " + MobEffectUtil.formatDuration(effect, 1f, mc.level.tickRateManager().tickrate()).getString());
                }
                if (preview && next.isEmpty()) next.add(I18n.get("effect.minecraft.speed") + "  1:30");
            }
            case ARMOR -> {
                for (int i = 0; i < SLOTS.length; i++) {
                    armor[i] = player.getItemBySlot(SLOTS[i]);
                }
                if (preview && armor[0].isEmpty() && armor[1].isEmpty() && armor[2].isEmpty() && armor[3].isEmpty()) {
                    armor[0] = new ItemStack(Items.IRON_HELMET);
                    armor[1] = new ItemStack(Items.IRON_CHESTPLATE);
                }
                for (ItemStack stack : armor) {
                    if (!stack.isEmpty()) {
                        next.add(stack.isDamageableItem() ? Integer.toString(stack.getMaxDamage() - stack.getDamageValue()) : "");
                    }
                }
            }
            default -> { }
        }
        boolean changed = !next.equals(raw);
        if (changed) {
            raw.clear();
            raw.addAll(next);
            lines.clear();
            for (String line : next) lines.add(Draw.text(line));
        }
        if (changed || measuredFont != fontGeneration) {
            measure(mc);
            measuredFont = fontGeneration;
        }
    }

    private void measure(Minecraft mc) {
        if (this == KEYSTROKES) {
            width = 62;
            height = 78;
            return;
        }
        int w = 0;
        for (Component line : lines) w = Math.max(w, mc.font.width(line));
        if (this == ARMOR) {
            width = lines.isEmpty() ? 0 : w + 30;
            height = lines.isEmpty() ? 0 : lines.size() * 18 + 6;
        } else {
            width = lines.isEmpty() ? 0 : w + 12;
            height = lines.isEmpty() ? 0 : lines.size() * 11 + 7;
        }
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    /** Dibuja en (0,0); quien llama ya ha trasladado y escalado. */
    public void draw(GuiGraphics g) {
        if (width == 0) return;
        Minecraft mc = Minecraft.getInstance();
        float pixels = (float) mc.getWindow().getGuiScale() * settings.scale;
        if (this == KEYSTROKES) {
            drawKeys(g, mc, pixels);
            return;
        }
        if (settings.background) Draw.panel(g, 0, 0, width, height, 5, 0xA6101116, pixels);
        if (this == ARMOR) {
            int row = 0;
            for (ItemStack stack : armor) {
                if (stack == null || stack.isEmpty() || row >= lines.size()) continue;
                g.renderItem(stack, 4, 3 + row * 18);
                g.drawString(mc.font, lines.get(row), 24, 7 + row * 18, settings.color, false);
                row++;
            }
            return;
        }
        for (int i = 0; i < lines.size(); i++) {
            g.drawString(mc.font, lines.get(i), 6, 4 + i * 11, settings.color, false);
        }
    }

    /** Cambia cuando cambia la fuente; los anchos cacheados se recalculan. */
    private static int fontGeneration;
    private static boolean unicode, japanese;

    static void checkFont(Minecraft mc) {
        boolean u = mc.options.forceUnicodeFont().get(), j = mc.options.japaneseGlyphVariants().get();
        // Con la pantalla de carga se están recargando recursos (y con ellos las fuentes).
        if (mc.getOverlay() != null || u != unicode || j != japanese) fontGeneration++;
        unicode = u;
        japanese = j;
    }

    private static final Component[] KEY_LABELS = {Draw.text("W"), Draw.text("A"), Draw.text("S"), Draw.text("D"),
            Draw.text("LMB"), Draw.text("RMB"), Draw.text("———")};
    private static final int[][] KEY_BOXES = {{21, 0, 20, 20}, {0, 21, 20, 20}, {21, 21, 20, 20}, {42, 21, 20, 20},
            {0, 42, 30, 20}, {32, 42, 30, 20}, {0, 64, 62, 14}};
    private static final int[] KEY_TEXT_X = new int[KEY_LABELS.length];
    private static int keyTextFont = -1;
    private KeyMapping[] keys;

    private void drawKeys(GuiGraphics g, Minecraft mc, float pixels) {
        if (keys == null) {
            var o = mc.options;
            keys = new KeyMapping[] {o.keyUp, o.keyLeft, o.keyDown, o.keyRight, o.keyAttack, o.keyUse, o.keyJump};
        }
        if (keyTextFont != fontGeneration) {
            for (int i = 0; i < KEY_LABELS.length; i++) {
                KEY_TEXT_X[i] = KEY_BOXES[i][0] + (KEY_BOXES[i][2] - mc.font.width(KEY_LABELS[i])) / 2;
            }
            keyTextFont = fontGeneration;
        }
        for (int i = 0; i < KEY_LABELS.length; i++) {
            int[] box = KEY_BOXES[i];
            boolean down = keys[i].isDown();
            if (down) Draw.panel(g, box[0], box[1], box[2], box[3], 4, 0xE6FFFFFF, pixels);
            else if (settings.background) Draw.panel(g, box[0], box[1], box[2], box[3], 4, 0xA6101116, pixels);
            g.drawString(mc.font, KEY_LABELS[i], KEY_TEXT_X[i], box[1] + (box[3] - 8) / 2, down ? 0xFF101116 : settings.color, false);
        }
    }
}
