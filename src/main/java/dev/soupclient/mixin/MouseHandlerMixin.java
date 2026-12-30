package dev.soupclient.mixin;

import dev.soupclient.Module;
import dev.soupclient.SoupClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Solo cuenta los clics reales para mostrar los CPS. No genera ni modifica ninguno. */
@Mixin(MouseHandler.class)
public class MouseHandlerMixin {
    @Inject(method = "onButton", at = @At("HEAD"))
    private void soupclient$countClick(long window, MouseButtonInfo info, int action, CallbackInfo ci) {
        if (action != 1 || !Module.CPS.settings.enabled || Minecraft.getInstance().screen != null) return;
        if (info.button() == 0) SoupClient.LEFT.click(SoupClient.now());
        if (info.button() == 1) SoupClient.RIGHT.click(SoupClient.now());
    }
}
