package dev.soupclient.mixin;

import dev.soupclient.Module;
import dev.soupclient.SoupClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Cuenta los clics reales (CPS) y baja la sensibilidad con zoom. No genera ningún clic. */
@Mixin(MouseHandler.class)
public class MouseHandlerMixin {
    @Inject(method = "onButton", at = @At("HEAD"))
    private void soupclient$countClick(long window, MouseButtonInfo info, int action, CallbackInfo ci) {
        if (action != 1 || !Module.CPS.settings.enabled || Minecraft.getInstance().screen != null) return;
        if (info.button() == 0) SoupClient.LEFT.click(SoupClient.now());
        if (info.button() == 1) SoupClient.RIGHT.click(SoupClient.now());
    }

    @ModifyArg(method = "turnPlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"), index = 0)
    private double soupclient$slowX(double amount) {
        return soupclient$slow(amount);
    }

    @ModifyArg(method = "turnPlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"), index = 1)
    private double soupclient$slowY(double amount) {
        return soupclient$slow(amount);
    }

    @Unique
    private static double soupclient$slow(double amount) {
        return SoupClient.config.zoomSlow && Module.ZOOM.settings.enabled ? amount / SoupClient.zoom(1f) : amount;
    }
}
