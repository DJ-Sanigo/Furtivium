package furtivium.mixin;

import furtivium.client.pose.HandPose;
import furtivium.client.pose.HandPoses;
import furtivium.item.custom.FurtiviumGladiusItem;
import furtivium.item.custom.FurtiviumGlaiveItem;
import furtivium.combat.ParryWeapons;
import furtivium.item.custom.VoidTouchedFurtiviumGladiusItem;
import furtivium.item.custom.VoidTouchedFurtiviumGlaiveItem;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * First-person poses for the Glaive (1.8 block), Spadone (parry) and Gladius (lunge).
 *
 * How it stays balanced and in control of the whole pose:
 *  - HEAD pushes ONE matrix and remembers the matrix as it is before vanilla does anything.
 *  - Just before the item is drawn, the matrix is put back to that remembered state (which throws away
 *    vanilla's own "using an item" pose, e.g. the trident pull-back), then the normal hand offset and our
 *    pose are applied. Nothing is pushed or popped here, so the stack can't go out of balance.
 *  - RETURN pops the matrix HEAD pushed, if and only if it pushed one.
 */
@Mixin(HeldItemRenderer.class)
public class HeldItemRendererMixin {

    @Unique private boolean furtivium$posePushed = false;
    @Unique private HandPose furtivium$pose = null;
    @Unique private boolean furtivium$leftHand = false;
    @Unique private float furtivium$equipProgress = 0.0F;
    @Unique private final Matrix4f furtivium$savedPosition = new Matrix4f();
    @Unique private final Matrix3f furtivium$savedNormal = new Matrix3f();

    @Inject(method = "renderFirstPersonItem", at = @At("HEAD"))
    private void furtivium$beginPose(AbstractClientPlayerEntity player, float tickDelta, float pitch, Hand hand,
                                     float swingProgress, ItemStack item, float equipProgress, MatrixStack matrices,
                                     VertexConsumerProvider vertexConsumers, int light, CallbackInfo ci) {

        this.furtivium$posePushed = false;
        this.furtivium$pose = null;

        // Only animate the hand that is actively using an item
        if (!player.isUsingItem() || hand != player.getActiveHand()) {
            return;
        }

        Item held = item.getItem();
        HandPose pose;

        if (held instanceof FurtiviumGlaiveItem || held instanceof VoidTouchedFurtiviumGlaiveItem) {
            pose = HandPoses.GLAIVE_FIRST;
        } else if (ParryWeapons.is(held)) {
            pose = HandPoses.SPADONE_FIRST;
        } else if (held instanceof FurtiviumGladiusItem || held instanceof VoidTouchedFurtiviumGladiusItem) {
            pose = HandPoses.GLADIUS_FIRST;
        } else {
            return;
        }

        Arm arm = hand == Hand.MAIN_HAND
                ? player.getMainArm()
                : player.getMainArm().getOpposite();

        matrices.push();
        this.furtivium$posePushed = true;
        this.furtivium$pose = pose;
        this.furtivium$leftHand = arm == Arm.LEFT;
        this.furtivium$equipProgress = equipProgress;

        // The matrix exactly as it is before vanilla touches it
        this.furtivium$savedPosition.set(matrices.peek().getPositionMatrix());
        this.furtivium$savedNormal.set(matrices.peek().getNormalMatrix());
    }

    /** Runs right before vanilla draws the held item: swap vanilla's pose for ours. */
    @Inject(
            method = "renderFirstPersonItem",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/render/item/HeldItemRenderer;renderItem(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;Lnet/minecraft/client/render/model/json/ModelTransformationMode;ZLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V"
            )
    )
    private void furtivium$applyPose(AbstractClientPlayerEntity player, float tickDelta, float pitch, Hand hand,
                                     float swingProgress, ItemStack item, float equipProgress, MatrixStack matrices,
                                     VertexConsumerProvider vertexConsumers, int light, CallbackInfo ci) {

        if (this.furtivium$pose == null) {
            return;
        }

        // Back to the state before vanilla's own use-pose (trident pull-back, etc.)
        MatrixStack.Entry entry = matrices.peek();
        entry.getPositionMatrix().set(this.furtivium$savedPosition);
        entry.getNormalMatrix().set(this.furtivium$savedNormal);

        // Vanilla's normal "item in the lower corner" offset...
        float side = this.furtivium$leftHand ? -1.0F : 1.0F;
        matrices.translate(side * 0.56F, -0.52F + this.furtivium$equipProgress * -0.6F, -0.72F);

        // ...then our pose on top of it
        this.furtivium$pose.apply(matrices, this.furtivium$leftHand);
    }

    @Inject(method = "renderFirstPersonItem", at = @At("RETURN"))
    private void furtivium$endPose(AbstractClientPlayerEntity player, float tickDelta, float pitch, Hand hand,
                                   float swingProgress, ItemStack item, float equipProgress, MatrixStack matrices,
                                   VertexConsumerProvider vertexConsumers, int light, CallbackInfo ci) {

        if (this.furtivium$posePushed) {
            matrices.pop();
            this.furtivium$posePushed = false;
        }
        this.furtivium$pose = null;
    }
}