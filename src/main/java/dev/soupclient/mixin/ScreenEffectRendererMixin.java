package dev.soupclient.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.soupclient.Module;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.spongepowered.asm.mixin.Mixin;

/** Fuego bajo: desplaza la superposición de fuego en primera persona. */
@Mixin(ScreenEffectRenderer.class)
public class ScreenEffectRendererMixin {
    @WrapMethod(method = "renderFire")
    private static void soupclient$lowFire(PoseStack pose, MultiBufferSource buffers, TextureAtlasSprite sprite,
                                           Operation<Void> original) {
        if (!Module.LOWFIRE.settings.enabled) {
            original.call(pose, buffers, sprite);
            return;
        }
        pose.pushPose();
        pose.translate(0f, -0.3f, 0f);
        original.call(pose, buffers, sprite);
        pose.popPose();
    }
}
