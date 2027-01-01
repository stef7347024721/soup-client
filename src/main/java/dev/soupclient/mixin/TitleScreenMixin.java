package dev.soupclient.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import dev.soupclient.gui.TitleStyle;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.LogoRenderer;
import net.minecraft.client.gui.components.SplashRenderer;
import net.minecraft.client.gui.screens.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Cambia el panorama, el logo y la frase amarilla; versión, copyright y botones siguen siendo los originales. */
@Mixin(TitleScreen.class)
public class TitleScreenMixin {
    @WrapWithCondition(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/TitleScreen;renderPanorama(Lnet/minecraft/client/gui/GuiGraphics;F)V"))
    private boolean soupclient$background(TitleScreen screen, GuiGraphics g, float partialTick) {
        TitleStyle.background(g);
        return false;
    }

    @WrapWithCondition(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/components/LogoRenderer;renderLogo(Lnet/minecraft/client/gui/GuiGraphics;IF)V"))
    private boolean soupclient$logo(LogoRenderer logo, GuiGraphics g, int width, float alpha) {
        TitleStyle.header(g, alpha);
        return false;
    }

    @WrapWithCondition(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/components/SplashRenderer;render(Lnet/minecraft/client/gui/GuiGraphics;ILnet/minecraft/client/gui/Font;F)V"))
    private boolean soupclient$noSplash(SplashRenderer splash, GuiGraphics g, int width, Font font, float alpha) {
        return false;
    }

    @Inject(method = "render", at = @At(value = "INVOKE",
            target = "Lcom/mojang/realmsclient/gui/screens/RealmsNotificationsScreen;render(Lnet/minecraft/client/gui/GuiGraphics;IIF)V"))
    private void soupclient$badgesStart(GuiGraphics g, int mouseX, int mouseY, float delta, CallbackInfo info) {
        g.pose().pushMatrix();
        TitleStyle.moveRealmsBadges(g);
    }

    @Inject(method = "render", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lcom/mojang/realmsclient/gui/screens/RealmsNotificationsScreen;render(Lnet/minecraft/client/gui/GuiGraphics;IIF)V"))
    private void soupclient$badgesEnd(GuiGraphics g, int mouseX, int mouseY, float delta, CallbackInfo info) {
        g.pose().popMatrix();
    }
}
