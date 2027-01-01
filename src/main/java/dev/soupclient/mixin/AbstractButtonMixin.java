package dev.soupclient.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import dev.soupclient.gui.Skinned;
import dev.soupclient.gui.TitleStyle;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** Solo cambia el fondo de los botones marcados; el resto del juego se dibuja igual que siempre. */
@Mixin(AbstractButton.class)
public class AbstractButtonMixin implements Skinned {
    @Unique
    private boolean soupclient$skinned;
    @Unique
    private float soupclient$hover;
    @Unique
    private long soupclient$last;

    @Override
    public void soupclient$skin() {
        soupclient$skinned = true;
    }

    @WrapWithCondition(method = "renderDefaultSprite", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIIII)V"))
    private boolean soupclient$skinBackground(GuiGraphics g, RenderPipeline pipeline, Identifier sprite,
                                              int x, int y, int w, int h, int color) {
        if (!soupclient$skinned) return true;
        AbstractButton self = (AbstractButton) (Object) this;
        long now = Util.getMillis();
        float step = (now - soupclient$last) / 120f; // transición de 120 ms
        soupclient$last = now;
        float target = self.active && self.isHoveredOrFocused() ? 1f : 0f;
        soupclient$hover = Mth.approach(soupclient$hover, target, step);
        TitleStyle.button(g, x, y, w, h, soupclient$hover, (color >>> 24) / 255f);
        return false;
    }
}
