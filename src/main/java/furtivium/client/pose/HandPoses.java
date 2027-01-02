package furtivium.client.pose;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Every hand pose in one place. Tune them live with /pose, then paste the printed line back here.
 *
 * FIRST PERSON poses are written in the hand's own frame, after the normal "item held at the lower right"
 * offset: +X is toward your right, +Y up, +Z toward you (so forward is negative Z).
 * Order "YXYZ" = turn (Y), tip (X), turn again (Y), roll (Z).
 *
 * THIRD PERSON poses are applied at the fist, after the arm has been posed. They keep the values you
 * already had (order "ZYX": roll, turn, tip), because how they look depends on the arm pose.
 */
public final class HandPoses {

    // ---------------------------------------------------------------- First person

    /**
     * Glaive: the 1.8 sword block.
     * The old 1.8 numbers (move -0.5 0.2 0, then Y30 X-80 Y60 inside a 45-degree, 0.4x-scaled hand) are
     * converted into this frame: Y75, X-80, Y15, with the move scaled and turned to match.
     */
    public static final HandPose GLAIVE_FIRST =
            new HandPose("YXYZ", true, -0.141F, 0.080F, 0.141F, 75.0F, -80.0F, 15.0F, 0.0F);

    /**
     * Spadone: a real parry. Blade nearly upright and leaning a little left and away, hand raised and
     * brought toward the centre of the body, like a sword held up to catch a blow (a quarte/sixte guard).
     */
    public static final HandPose SPADONE_FIRST =
            new HandPose("YXYZ", true, -0.75F, 0F, 0F, 0F, -35F, 30F, -25f);

    /**
     * Gladius: a lunge. Blade levelled out and pointing straight ahead (turned a touch left),
     * arm pushed forward and in toward the centre.
     */
    public static final HandPose GLADIUS_FIRST =
            new HandPose("YXYZ", true, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 90.0F, -90.0F);

    // ---------------------------------------------------------------- Third person (your existing values)

    public static final HandPose GLAIVE_THIRD =
            new HandPose("ZYX", false, 0.0F, -0.1F, 0.0F, 0.0F, 20.0F, -20.0F, 40.0F);

    public static final HandPose SPADONE_THIRD =
            new HandPose("ZYX", false, 0.0F, 0.0F, 0.0F, 45.0F, -45.0F, -20.0F, 0.0F);

    public static final HandPose GLADIUS_THIRD =
            new HandPose("ZYX", false, 0.0F, 0.0F, 0.0F, -20.0F, 80.0F, -20.0F, 0.0F);

    // ---------------------------------------------------------------- Lookup for /pose

    public static final Map<String, HandPose> ALL = new LinkedHashMap<>();

    static {
        ALL.put("glaive_first", GLAIVE_FIRST);
        ALL.put("spadone_first", SPADONE_FIRST);
        ALL.put("gladius_first", GLADIUS_FIRST);
        ALL.put("glaive_third", GLAIVE_THIRD);
        ALL.put("spadone_third", SPADONE_THIRD);
        ALL.put("gladius_third", GLADIUS_THIRD);
    }

    private HandPoses() {}
}