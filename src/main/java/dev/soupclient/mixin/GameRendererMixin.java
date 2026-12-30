package dev.soupclient.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.soupclient.SoupClient;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Zoom: solo divide el campo de visión, y solo mientras se mantiene la tecla. */
@Mixin(GameRenderer.class)
public class GameRendererMixin {
    @ModifyReturnValue(method = "getFov", at = @At("RETURN"))
    private float soupclient$zoom(float fov, Camera camera, float partialTick, boolean useFovSetting) {
        return useFovSetting ? fov / SoupClient.zoom(partialTick) : fov;
    }
}
