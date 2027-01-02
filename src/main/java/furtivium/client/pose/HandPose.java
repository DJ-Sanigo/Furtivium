package furtivium.client.pose;

import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;

import java.util.Locale;

/**
 * One hand pose: a move followed by up to four rotations.
 *
 * Rotations are applied in the order given by `order`, e.g. "YXYZ" means
 * angles[0] turns about Y, angles[1] about X, angles[2] about Y again, angles[3] about Z.
 * (Y = turn left/right, X = tip forward/back, Z = roll sideways.)
 *
 * The numbers are public and mutable so the /pose command can change them while the game runs.
 */
public final class HandPose {

    public final String order;
    /** Left hand gets the mirror image (move sideways the other way, turn and roll the other way). */
    public final boolean mirrorLeft;

    public float tx;
    public float ty;
    public float tz;
    public final float[] angles = new float[4];

    public HandPose(String order, boolean mirrorLeft, float tx, float ty, float tz,
                    float a0, float a1, float a2, float a3) {
        this.order = order;
        this.mirrorLeft = mirrorLeft;
        this.tx = tx;
        this.ty = ty;
        this.tz = tz;
        this.angles[0] = a0;
        this.angles[1] = a1;
        this.angles[2] = a2;
        this.angles[3] = a3;
    }

    public void apply(MatrixStack matrices, boolean leftHand) {
        float side = (leftHand && mirrorLeft) ? -1.0F : 1.0F;

        matrices.translate(tx * side, ty, tz);

        for (int i = 0; i < order.length() && i < angles.length; i++) {
            float degrees = angles[i];
            switch (order.charAt(i)) {
                case 'X' -> matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(degrees));
                case 'Y' -> matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(degrees * side));
                case 'Z' -> matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(degrees * side));
                default -> { }
            }
        }
    }

    /** Human readable, for the /pose command. */
    public String describe() {
        StringBuilder sb = new StringBuilder(String.format(Locale.ROOT, "move %.3f %.3f %.3f | rotate", tx, ty, tz));
        for (int i = 0; i < order.length() && i < angles.length; i++) {
            sb.append(String.format(Locale.ROOT, " %c=%.1f", order.charAt(i), angles[i]));
        }
        return sb.toString();
    }

    /** A line you can paste straight into HandPoses.java to make the current values permanent. */
    public String toJava() {
        return String.format(Locale.ROOT, "new HandPose(\"%s\", %s, %.3fF, %.3fF, %.3fF, %.1fF, %.1fF, %.1fF, %.1fF)",
                order, mirrorLeft, tx, ty, tz, angles[0], angles[1], angles[2], angles[3]);
    }
}