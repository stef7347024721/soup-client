package dev.soupclient.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.soupclient.Module;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;

/** Escudo bajo: desplaza el escudo que se ve en la mano en primera persona. */
@Mixin(ItemInHandRenderer.class)
public class ItemInHandRendererMixin {
    @WrapMethod(method = "renderArmWithItem")
    private void soupclient$lowShield(AbstractClientPlayer player, float partialTick, float pitch, InteractionHand hand,
                                      float swing, ItemStack stack, float equip, PoseStack pose,
                                      SubmitNodeCollector collector, int light, Operation<Void> original) {
        boolean lower = Module.LOWSHIELD.settings.enabled && stack.is(Items.SHIELD);
        if (lower) {
            pose.pushPose();
            pose.translate(0f, -0.2f, 0f);
        }
        original.call(player, partialTick, pitch, hand, swing, stack, equip, pose, collector, light);
        if (lower) pose.popPose();
    }
}
