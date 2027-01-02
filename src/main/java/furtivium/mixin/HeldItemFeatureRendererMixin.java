package furtivium.mixin;

import furtivium.client.pose.HandPose;
import furtivium.client.pose.HandPoses;
import furtivium.item.custom.FurtiviumGladiusItem;
import furtivium.item.custom.FurtiviumGlaiveItem;
import furtivium.combat.ParryWeapons;
import furtivium.item.custom.VoidTouchedFurtiviumGladiusItem;
import furtivium.item.custom.VoidTouchedFurtiviumGlaiveItem;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.HeldItemFeatureRenderer;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Third-person poses. The pose values live in HandPoses so they can be tuned with /pose. */
@Mixin(HeldItemFeatureRenderer.class)
public abstract class HeldItemFeatureRendererMixin {

    @Inject(
            method = "renderItem",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/render/item/HeldItemRenderer;renderItem(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;Lnet/minecraft/client/render/model/json/ModelTransformationMode;ZLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V"
            )
    )
    private void furtivium$applyThirdPersonPose(LivingEntity entity, ItemStack stack,
                                                ModelTransformationMode transformationMode, Arm arm,
                                                MatrixStack matrices, VertexConsumerProvider vertexConsumers,
                                                int light, CallbackInfo ci) {

        // Only while actively using the item
        if (!entity.isUsingItem() || entity.getActiveItem() != stack) {
            return;
        }

        Item item = stack.getItem();
        HandPose pose;

        if (item instanceof FurtiviumGlaiveItem || item instanceof VoidTouchedFurtiviumGlaiveItem) {
            pose = HandPoses.GLAIVE_THIRD;
        } else if (ParryWeapons.is(item)) {
            pose = HandPoses.SPADONE_THIRD;
        } else if (item instanceof FurtiviumGladiusItem || item instanceof VoidTouchedFurtiviumGladiusItem) {
            pose = HandPoses.GLADIUS_THIRD;
        } else {
            return;
        }

        // No push/pop needed: vanilla wraps this whole call in its own push and pop
        pose.apply(matrices, arm == Arm.LEFT);
    }
}