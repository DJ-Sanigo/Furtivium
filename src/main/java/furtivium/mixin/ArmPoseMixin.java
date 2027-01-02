package furtivium.mixin;

import furtivium.item.TwoHandedItem;
import furtivium.item.custom.FurtiviumGladiusItem;
import furtivium.item.custom.FurtiviumGlaiveItem;
import furtivium.combat.ParryWeapons;
import furtivium.item.custom.VoidTouchedFurtiviumGladiusItem;
import furtivium.item.custom.VoidTouchedFurtiviumGlaiveItem;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.item.Item;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Third-person ARM poses, used for the local player in F5 and for every other player on your screen
 * (everything here comes from state the game already syncs: whether they are using an item, and which hand).
 *
 *  - Glaive and Spadone while using: BLOCK, the arm bent across the body, as in 1.8.
 *  - Gladius while using: BOW_AND_ARROW, the arm thrust straight out along your view (the lunge).
 *    Note this vanilla pose also swings the other arm forward.
 *  - Anything else that is a TwoHandedItem keeps the crossbow poses you already had.
 */
@Mixin(PlayerEntityRenderer.class)
public class ArmPoseMixin {

    @Inject(method = "getArmPose", at = @At("HEAD"), cancellable = true)
    private static void render(AbstractClientPlayerEntity player, Hand hand,
                               CallbackInfoReturnable<BipedEntityModel.ArmPose> cir) {

        Item item = player.getStackInHand(hand).getItem();

        boolean usingThisHand = player.isUsingItem()
                && player.getActiveHand() == hand
                && player.getItemUseTimeLeft() > 0;

        if (usingThisHand) {
            if (item instanceof FurtiviumGlaiveItem
                    || item instanceof VoidTouchedFurtiviumGlaiveItem
                    || ParryWeapons.is(item)) {
                cir.setReturnValue(BipedEntityModel.ArmPose.BLOCK);
                return;
            }

            if (item instanceof FurtiviumGladiusItem || item instanceof VoidTouchedFurtiviumGladiusItem) {
                cir.setReturnValue(BipedEntityModel.ArmPose.BOW_AND_ARROW);
                return;
            }
        }

        // Your existing two-handed behaviour
        if (item instanceof TwoHandedItem) {
            if (!player.isUsingItem() && !player.handSwinging) {
                cir.setReturnValue(BipedEntityModel.ArmPose.CROSSBOW_CHARGE);
            } else if (player.handSwinging) {
                cir.setReturnValue(BipedEntityModel.ArmPose.CROSSBOW_HOLD);
            }
        }
    }
}