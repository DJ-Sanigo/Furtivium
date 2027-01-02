package furtivium.combat;

import furtivium.item.custom.FurtiviumSpadoneitem;
import furtivium.item.custom.VoidTouchedFurtiviumSpadoneitem;
import net.minecraft.item.Item;

/**
 * Which items can parry, and each one's own parry numbers (window, cooldown, reflect, heal, stun).
 * The numbers themselves live as constants at the top of each item class; this class just looks up the
 * right item. Parry logic, the HUD and the hand poses all ask here, so to add another parry weapon
 * you only have to edit this class.
 */
public final class ParryWeapons {

    private ParryWeapons() {}

    public static boolean is(Item item) {
        return item instanceof FurtiviumSpadoneitem || item instanceof VoidTouchedFurtiviumSpadoneitem;
    }

    /** Parry window in ticks (only meaningful when is(item) is true). */
    public static int window(Item item) {
        if (item instanceof VoidTouchedFurtiviumSpadoneitem) {
            return VoidTouchedFurtiviumSpadoneitem.PARRY_WINDOW;
        }
        return FurtiviumSpadoneitem.PARRY_WINDOW;
    }

    /** Cooldown in ticks that starts when the block starts. */
    public static int cooldown(Item item) {
        if (item instanceof VoidTouchedFurtiviumSpadoneitem) {
            return VoidTouchedFurtiviumSpadoneitem.PARRY_COOLDOWN;
        }
        return FurtiviumSpadoneitem.PARRY_COOLDOWN;
    }

    /** Multiple of the blocked melee damage that is sent back at the attacker. */
    public static float reflectMultiplier(Item item) {
        if (item instanceof VoidTouchedFurtiviumSpadoneitem) {
            return VoidTouchedFurtiviumSpadoneitem.REFLECT_DAMAGE_MULTIPLIER;
        }
        return FurtiviumSpadoneitem.REFLECT_DAMAGE_MULTIPLIER;
    }

    /** Health restored on any successful parry (half-hearts). */
    public static float heal(Item item) {
        if (item instanceof VoidTouchedFurtiviumSpadoneitem) {
            return VoidTouchedFurtiviumSpadoneitem.PARRY_HEAL;
        }
        return FurtiviumSpadoneitem.PARRY_HEAL;
    }

    /** How long a melee parry stuns the attacker, in ticks. */
    public static int stunTicks(Item item) {
        if (item instanceof VoidTouchedFurtiviumSpadoneitem) {
            return VoidTouchedFurtiviumSpadoneitem.STUN_TICKS;
        }
        return FurtiviumSpadoneitem.STUN_TICKS;
    }
}