package furtivium.mixin;

import furtivium.item.custom.FurtiviumGlaiveItem;
import furtivium.item.custom.FurtiviumSpadoneitem;
import furtivium.item.custom.VoidTouchedFurtiviumGlaiveItem;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.math.RotationAxis;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HeldItemRenderer.class)
public class HeldItemRendererMixin {

    /**
     * Remembers whether HEAD pushed a matrix, so RETURN pops if and only if a push happened.
     * This makes an unbalanced push/pop impossible, whatever the item or conditions are.
     */
    @Unique
    private boolean furtivium$posePushed = false;

    @Inject(method = "renderFirstPersonItem", at = @At("HEAD"))
    private void furtivium$applyPose(AbstractClientPlayerEntity player, float tickDelta, float pitch, Hand hand, float swingProgress, ItemStack item, float equipProgress, MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light, CallbackInfo ci) {

        this.furtivium$posePushed = false;

        // Only animate the hand that is actively using an item
        if (!player.isUsingItem() || hand != player.getActiveHand()) {
            return;
        }

        Item held = item.getItem();
        boolean glaive = held instanceof FurtiviumGlaiveItem || held instanceof VoidTouchedFurtiviumGlaiveItem;
        boolean spadone = held instanceof FurtiviumSpadoneitem;

        if (!glaive && !spadone) {
            return;
        }

        Arm arm = hand == Hand.MAIN_HAND
                ? player.getMainArm()
                : player.getMainArm().getOpposite();

        // Isolate the pose transformations; popped again at RETURN
        matrices.push();
        this.furtivium$posePushed = true;

        if (glaive) {
            if (arm == Arm.RIGHT) {
                matrices.translate(0.0F, 0.10F, 0.15F);
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-40.0F));
            } else {
                matrices.translate(-0.20F, -0.10F, -0.15F);
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-45.0F));
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(2.0F));
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(25.0F));
            }
        } else {
            // Spadone (parry pose), the same on both sides apart from the translation
            if (arm == Arm.RIGHT) {
                matrices.translate(0.0F, 0.10F, 0.15F);
            } else {
                matrices.translate(-0.20F, -0.10F, -0.15F);
            }
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-35.0F));
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(30.0F));
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-25.0F));
        }
    }

    @Inject(method = "renderFirstPersonItem", at = @At("RETURN"))
    private void furtivium$resetPose(AbstractClientPlayerEntity player, float tickDelta, float pitch, Hand hand, float swingProgress, ItemStack item, float equipProgress, MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light, CallbackInfo ci) {

        if (this.furtivium$posePushed) {
            matrices.pop();
            this.furtivium$posePushed = false;
        }
    }
}