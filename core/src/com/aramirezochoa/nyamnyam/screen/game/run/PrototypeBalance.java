package com.aramirezochoa.nyamnyam.screen.game.run;

/**
 * Tuning panel for the gameplay prototype. Values are provisional; edit and rebuild to try them.
 * Distances use logical world pixels and times use seconds.
 */
public final class PrototypeBalance {
    private PrototypeBalance() { }

    // Camera recovery adds this speed (px/s) per pixel of remaining distance to the target.
    public static final float CAMERA_CATCHUP_PER_SECOND = 8f;
    public static final float PORTAL_CAMERA_TRAVEL_SECONDS = 0.18f;
    public static final float PORTAL_REAPPEAR_DELAY_SECONDS = 0.25f;

    // Terminal falling speed (px/s); does not cap horizontal momentum or jumps.
    public static final float ROOM_TERMINAL_FALL_SPEED = 200f;
    // Terrain contact dissipates inertia tangent to the surface (px/s²), for every body.
    public static final float TILE_INERTIA_FRICTION = 1800f;

    // Choose durations once on phase entry, not each frame.
    public static final float WALKER_MOVE_MIN_SECONDS = 0.35f;
    public static final float WALKER_MOVE_MAX_SECONDS = 0.8f;
    public static final float WALKER_OBSERVE_SIDE_SECONDS = 1f;
    public static final float WALKER_BACK_UP_MIN_SECONDS = 0.25f;
    public static final float WALKER_BACK_UP_MAX_SECONDS = 0.55f;
    public static final float WALKER_IDLE_REST_MIN_SECONDS = 0.2f;
    public static final float WALKER_IDLE_REST_MAX_SECONDS = 0.5f;
    // Still used by the provisional Enemy behavior shared by Turner and BigWalker.
    public static final float WALKER_REST_MIN_SECONDS = 0.1f;
    public static final float WALKER_REST_MAX_SECONDS = 0.25f;
    public static final float WALKER_TURN_PAUSE_SECONDS = 0.1f;
    public static final float WALKER_VISION_RANGE_TILES = 6f;
    public static final float WALKER_VISION_HALF_ANGLE_DEGREES = 60f;
    public static final int WALKER_VISIBLE_SAMPLES = 2;
    public static final float WALKER_SENSE_INTERVAL_SECONDS = 0.1f;
    public static final float WALKER_REACTION_RANGE_TILES = 4f;
    public static final float WALKER_FLEE_MIN_TILES = 2f;
    public static final float WALKER_FLEE_MAX_TILES = 3f;
    public static final float WALKER_BURST_RADIUS_TILES = 1.5f;
    public static final float WALKER_FATAL_PROXIMITY_SECONDS = 0.15f;
    public static final float WALKER_BURST_DELAY_MIN_SECONDS = 0.5f;
    public static final float WALKER_BURST_DELAY_MAX_SECONDS = 0.75f;
    public static final float WALKER_SCARE_JUMP_SPEED = 112f;
    public static final float WALKER_BURST_VISUAL_SECONDS = 0.25f;
    public static final float TURNER_SENSE_INTERVAL_SECONDS = 0.1f;
    public static final float TURNER_VISION_RANGE_TILES = 5f;
    public static final float TURNER_VISION_HALF_ANGLE_DEGREES = 60f;
    public static final int TURNER_VISIBLE_SAMPLES = 2;
    public static final float TURNER_RETREAT_TILES = 1f;
    public static final float TURNER_FOLLOW_TILES = 2f;
    public static final float TURNER_FOLLOW_SPEED_FACTOR = 0.5f;
    public static final float TURNER_WALK_MIN_SECONDS = 0.35f;
    public static final float TURNER_WALK_MAX_SECONDS = 0.9f;
    public static final float TURNER_PAUSE_MIN_SECONDS = 0.4f;
    public static final float TURNER_PAUSE_MAX_SECONDS = 0.9f;
    public static final float TURNER_OBSTACLE_PAUSE_SECONDS = 0.15f;

    public static final int NYAM_BITE_DAMAGE_HALVES = 2;
    public static final float DUMMY_PATROL_SPEED = 32f;
    public static final float DEBUG_STUN_SECONDS = 2f;
    public static final float CREATURE_HURT_SECONDS = 0.18f;
    public static final float CREATURE_DAMAGE_BLINK_SECONDS = 0.06f;

    public static final float NYAM_BITE_ACTIVE_SECONDS = 0.12f;
    public static final float NYAM_BITE_MIN_OVERLAP = 0.25f;

    public static final float TURNER_DISTURBED_RETREAT_TILES = 2f;
    public static final float TURNER_DISTURBED_SPEED_FACTOR = 1.6f;
    public static final float TURNER_DISTURBED_LOOK_SECONDS = 0.35f;
    public static final float TURNER_BITE_WARNING_SECONDS = 0.3f;
    public static final float TURNER_BITE_RECOVERY_SECONDS = 0.4f;
    public static final float TURNER_BITE_JUMP_SPEED = 138f;
    public static final float TURNER_BITE_TRAVEL_FACTOR = 2.3f;
    public static final float TURNER_SHAKE_PERIOD_SECONDS = 0.08f;
    public static final float TURNER_SHAKE_AMPLITUDE = 1f;

    public static final float BIG_WALKER_MOVE_MIN_SECONDS = 2f;
    public static final float BIG_WALKER_MOVE_MAX_SECONDS = 4f;
    public static final float BIG_WALKER_REST_MIN_SECONDS = 0.5f;
    public static final float BIG_WALKER_REST_MAX_SECONDS = 0.9f;
    public static final float BIG_WALKER_TURN_PAUSE_SECONDS = 0.3f;
    public static final float BIG_WALKER_STAMPEDE_SECONDS = 0.85f;
    public static final float BIG_WALKER_STAMPEDE_SPEED_FACTOR = 3f;
    public static final float BIG_WALKER_RECOVERY_SECONDS = 0.4f;
    public static final float BIG_WALKER_SHAKE_PERIOD_SECONDS = 0.1f;
    public static final float BIG_WALKER_SHAKE_AMPLITUDE = 2f;
    public static final float HOPPER_JUMP_PREPARE_SECONDS = 0.18f;
    public static final float HOPPER_LANDING_RECOVER_SECONDS = 0.15f;

    public static final float BIG_WALKER_SPEED = 50f;

    public static final float CHASER_SPEED = 65f;
    public static final float CHASER_VISION_RANGE = 192f;
    public static final float CHASER_VISION_HALF_ANGLE_DEGREES = 45f;
    public static final int CHASER_VISIBLE_SAMPLES = 2;
    public static final float CHASER_SENSE_INTERVAL_SECONDS = 0.1f;
    public static final float CHASER_MEMORY_SECONDS = 2f;
    public static final float CHASER_SEARCH_LOOK_MIN_SECONDS = 0.5f;
    public static final float CHASER_SEARCH_LOOK_MAX_SECONDS = 1f;
    public static final float CHASER_TARGET_HORIZONTAL_TOLERANCE = 4f;

    // Hopper perception limits (px), not simulated or guaranteed jump reach.
    public static final float HOPPER_MAX_WALL_HEIGHT = 32f;
    public static final float HOPPER_MAX_WALL_WIDTH = 16f;

    // Health is stored in half teeth: 1 unit = 0.5 tooth. Normal containers reserve whole spaces.
    public static final int STARTING_TOOTH_CONTAINERS = 3;
    public static final int MAX_TOOTH_SPACES = 8;
    public static final int BASIC_ENEMY_DAMAGE_HALVES = 1;
    public static final float PLAYER_HIT_INVULNERABILITY_SECONDS = 1f;
    // Death presentation advances for this long before the Game over overlay pauses the screen.
    public static final float PLAYER_DEFEAT_DELAY_SECONDS = 1.2f;
    // Provisional drop chances: evaluated once per remate, separately from common food.
    public static final float TOOTH_DROP_CHANCE = 0.2f;
    public static final float TOOTH_DROP_CARIES_CHANCE = 0.5f;
    public static final float TOOTH_DROP_HALF_CHANCE = 0.5f;
    public static final float TOOTH_PICKUP_SIZE = 16f;

    // Drop launch and contact tuning for room actors.
    public static final float ROOM_FREE_ENTITY_GRAVITY = 650f;
    public static final float ROOM_RUNTIME_GRAVITY = 960f;
    public static final float ROOM_PHYSICS_MAX_MOVEMENT_STEP = 4f;
    // Player contact parts free items at this speed (px/s), without blocking the player.
    public static final float FREE_CONTACT_SEPARATION_SPEED = 180f;
    // Visual drop launch: px/s; entities are created at landing.
    public static final float DROP_HORIZONTAL_SPEED = 240f;
    public static final float DROP_SECOND_UPWARD_SPEED_MULTIPLIER = 0.85f;
    public static final float DROP_UPWARD_SPEED = 360f;
    public static final float DROP_ROOM_RESTITUTION = 0.85f;
    // Spin uses degrees/s.
    public static final float DROP_SPIN_DEGREES_PER_SECOND = 720f;
    // Defeated enemies fly without entity contacts until their body lands on terrain.
    public static final float DEFEAT_BODY_HORIZONTAL_SPEED = 180f;
    public static final float DEFEAT_BODY_UPWARD_SPEED = 320f;
    public static final float DEFEAT_BODY_GRAVITY = 600f;
    public static final float DEFEAT_BODY_SPIN_DEGREES_PER_SECOND = 720f;
    public static final float DEFEAT_BODY_FADE_SECONDS = 0.25f;

    // Bubble lifetime phases (also select the existing cold/warm/hot atlas animation).
    // Empty and occupied bubbles currently share these phases: total lifetime = their sum.
    // Absolute lifetime for spike balls and individual spikes, including portal transit.
    public static final float SPIKE_MAX_LIFETIME_SECONDS = 10f;
    // Nyam's logical body; atlas frames keep their original render size.
    public static final float NYAM_LOGICAL_WIDTH = 28f;
    public static final float NYAM_LOGICAL_HEIGHT = 28f;
    public static final float NYAM_CROUCH_WALK_FACTOR = 0.5f;
    public static final float NYAM_CHARGE_WALK_FACTOR = 0.5f;
    public static final float NYAM_CROUCH_JUMP_FACTOR = 0.5f;
    public static final float NYAM_CROUCH_JUMP_CHARGE_SECONDS = 0.6f;
    public static final float NYAM_CROUCH_JUMP_MAX_TRAVEL_BONUS = 0.25f;
    public static final float BASE_ATTACK_RANGE_TILES = 2f;
    // TODO: Apply character and item range bonuses through the same run stat calculation.
    public static final float NYAM_ATTACK_RANGE_BONUS_TILES = 2f;
    // Nyam's shot origin, reflected horizontally with facing direction.
    public static final float NYAM_SHOT_FORWARD_FRACTION = 0.8f;

    // Beam body and local origin adjustments; the visual frame keeps its atlas size.
    public static final float BEAM_LOGICAL_HEIGHT = 16f;
    public static final float BEAM_ORIGIN_VERTICAL_ADJUSTMENT = 8f;
    public static final float BUBBLE_SPAWN_ADJUSTMENT = 16f;

    public static final float DOUBLE_JUMP_FACTOR = 1f;

    // Soul combat P1: provisional feedback and separation window, independent of bubbles.
    public static final float SOUL_SIZE = 12f;
    public static final float SOUL_BODY_PUSH_TILES = 0.25f;
    public static final float SOUL_EXTRACTION_TILES = 1f;
    public static final float SOUL_EXTRACTION_SECONDS = 0.22f;
    public static final float SOUL_SEPARATION_SECONDS = 10f;
    public static final float SOUL_FLOAT_AMPLITUDE = 1f;
    public static final float SOUL_WHIP_SECONDS = 0.12f;

    public static final float BUBBLE_EMISSION_SECONDS = 3f;
    public static final float BUBBLE_COLD_SECONDS = 5f;
    public static final float BUBBLE_WARM_SECONDS = 3f;
    public static final float BUBBLE_HOT_SECONDS = 2f;
    public static final float BUBBLE_CHAIN_DELAY_SECONDS = 0.08f;
    // Bubble movement: speeds in px/s; damping removes this fraction of impulse per second.
    public static final float BUBBLE_ATTRACTION_SPEED = 40f;
    public static final float BUBBLE_MAX_PUSH_SPEED = 200f;
    public static final float BUBBLE_SUSTAINED_PUSH_SPEED = 170f;
    public static final float BUBBLE_SUSTAINED_PUSH_TILES = 2f;
    public static final float BUBBLE_IMPULSE_DAMPING_PER_SECOND = 6f;
    public static final float BUBBLE_MIN_UPWARD_PUSH_SPEED = 40f;
    // Sum of neighboring overlap areas / bubble area; permits overlap before compression resists.
    public static final float BUBBLE_CLUSTER_MAX_OVERLAP = 1.25f;

    // Pressure is an accumulated resource, not a direct contact timer.
    // Net contact rate = gain - relaxation: 1/s freely, 4/s against terrain.
    // With the default threshold this bursts after ~0.65s freely or ~0.16s blocked.
    public static final float BUBBLE_PRESSURE_THRESHOLD = 0.65f;
    public static final float BUBBLE_PRESSURE_RELAXATION_PER_SECOND = 1f;
    public static final float BUBBLE_PRESSURE_GAIN_PER_SECOND = 2f;
    public static final float BUBBLE_BLOCKED_PRESSURE_GAIN_PER_SECOND = 5f;
    // Relative impact speed in px/s that bursts immediately, without waiting for pressure.
    public static final float BUBBLE_BURST_IMPACT_SPEED = 280f;
    // A jump into the underside should pop more readily than a sideways shove.
    public static final float BUBBLE_UNDERSIDE_BURST_IMPACT_SPEED = 150f;

    // Contact margin in px, shared by player contact, grouping and chain propagation.
    public static final float BUBBLE_CONTACT_MARGIN = 0.25f;
    // The Beam holds its final position briefly before becoming a bubble.
    public static final float BEAM_TO_BUBBLE_DELAY_SECONDS = 0.1f;

    // Collision solver tolerances, not balance controls. Change with care.
    public static final float BUBBLE_TERRAIN_EDGE_EPSILON = 0.001f;
    public static final float BUBBLE_CONTACT_MOVEMENT_EPSILON = 0.001f;
    // Probe distance in px used to detect whether a pushed group is blocked.
    public static final float BUBBLE_BLOCKED_PROBE_DISTANCE = 2f;
}
