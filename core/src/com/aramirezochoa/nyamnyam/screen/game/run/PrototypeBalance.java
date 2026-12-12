package com.aramirezochoa.nyamnyam.screen.game.run;

/**
 * Tuning panel for the gameplay prototype. Values are provisional; edit and rebuild to try them.
 * Distances use tiles and times use seconds.
 */
public final class PrototypeBalance {
    private PrototypeBalance() { }

    // Camera recovery adds this speed (tiles/s) per tile of remaining distance to the target.
    public static final float CAMERA_CATCHUP_PER_SECOND = 8f;
    public static final float PORTAL_CAMERA_TRAVEL_SECONDS = 0.18f;
    public static final float PORTAL_REAPPEAR_DELAY_SECONDS = 0.25f;

    // Terminal falling speed (tiles/s); does not cap horizontal momentum or jumps.
    public static final float ROOM_TERMINAL_FALL_SPEED = 6.25f;
    // Terrain contact dissipates inertia tangent to the surface (tiles/s²), for every body.
    public static final float TILE_INERTIA_FRICTION = 56.25f;

    // Choose durations once on phase entry, not each frame.
    public static final float WALKER_MOVE_MIN_SECONDS = 0.35f;
    public static final float WALKER_MOVE_MAX_SECONDS = 0.8f;
    public static final float WALKER_OBSERVE_SIDE_SECONDS = 1f;
    public static final float WALKER_PANIC_SECONDS = 2.25f;
    public static final float WALKER_BITE_WARNING_SECONDS = 0.15f;
    public static final float WALKER_BITE_CHARGE_SECONDS = 0.65f;
    public static final float WALKER_EXPLOSIVE_WARNING_SECONDS = 0.15f;
    public static final float WALKER_EXPLOSIVE_CHARGE_SECONDS = 0.75f;
    public static final float WALKER_CHARGE_RECOVERY_SECONDS = 0.4f;
    public static final float WALKER_RUN_SPEED_FACTOR = 2f;
    public static final float WALKER_BURST_RADIUS_TILES = 0.75f;
    public static final float WALKER_BURST_VISUAL_SECONDS = 0.25f;

    public static final float DUMMY_PATROL_SPEED = 1.0f;
    public static final float CREATURE_GROUND_ACCELERATION_SECONDS = 0.18f;
    public static final float CREATURE_GROUND_BRAKING_SECONDS = 0.04f;
    public static final float CREATURE_HURT_SECONDS = 0.18f;
    public static final float CREATURE_DAMAGE_BLINK_SECONDS = 0.06f;

    public static final float BOOF_WALK_SPEED = 1.71875f;
    public static final float BOOF_CHASE_SPEED = 2.15f;
    public static final float BOOF_WALK_MIN_SECONDS = 1.5f;
    public static final float BOOF_WALK_MAX_SECONDS = 3.5f;
    public static final float BOOF_GAP_JUMP_SPEED = 7.1875f;
    public static final float BOOF_GAP_JUMP_X_FACTOR = 2f;
    public static final int BOOF_MAX_GAP_TILES = 1;
    public static final int BOOF_MAX_RISE_TILES = 3;
    public static final float BOOF_RISE_APEX_MARGIN_TILES = 0.25f;
    public static final float BOOF_GAP_JUMP_CHANCE = 0.60f;
    public static final float BOOF_RISE_CHANCE = 0.40f;
    public static final float BOOF_DROP_CHANCE = 0.30f;
    public static final float BOOF_ABANDON_CHASE_CHANCE = 0.15f;
    public static final float CREATURE_INSTINCT_CHANCE_ADJUSTMENT = 0.15f;
    public static final float LUCK_SENSE_CHANCE_ADJUSTMENT = 0.10f;
    public static final float BOOF_VISION_RANGE_TILES = 10f;
    public static final float BOOF_VISION_HALF_ANGLE_DEGREES = 8f;
    public static final int BOOF_VISIBLE_SAMPLES = 1;
    public static final int BOOF_CONTACT_DAMAGE_HALVES = 1;

    public static final float HOPPER_JUMP_PREPARE_SECONDS = 0.18f;
    public static final float HOPPER_LANDING_RECOVER_SECONDS = 0.15f;
    public static final float HOPPER_PATROL_JUMP_SPEED = 6.25f;
    public static final float HOPPER_PATROL_JUMP_CHANCE = 0.30f;
    public static final float HOPPER_VISIBLE_JUMP_CHANCE_BONUS = 0.20f;
    public static final float HOPPER_VISION_RANGE_TILES = 5.0f;
    public static final float HOPPER_VISION_HALF_ANGLE_DEGREES = 60f;
    public static final int HOPPER_VISIBLE_SAMPLES = 1;
    public static final float HOPPER_ATTACK_RANGE_TILES = 1.5f;
    public static final float HOPPER_ATTACK_WINDUP_SECONDS = 0.4f;
    public static final float HOPPER_ATTACK_RECOVERY_SECONDS = 0.6f;
    public static final float HOPPER_CHARGE_SECONDS = 0.45f;
    public static final float HOPPER_CHARGE_SPEED_FACTOR = 2.5f;

    // Hopper perception limits (tiles), not simulated or guaranteed jump reach.
    public static final float HOPPER_MAX_WALL_HEIGHT = 1.0f;
    public static final float HOPPER_MAX_WALL_WIDTH = 0.5f;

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
    public static final float TOOTH_PICKUP_SIZE = 0.5f;

    // Drop launch and contact tuning for room actors.
    public static final float ROOM_FREE_ENTITY_GRAVITY = 20.3125f;
    public static final float ROOM_RUNTIME_GRAVITY = 30.0f;
    public static final float ROOM_PHYSICS_MAX_MOVEMENT_STEP = 0.125f;
    // Player contact parts free items at this speed (tiles/s), without blocking the player.
    public static final float FREE_CONTACT_SEPARATION_SPEED = 5.625f;
    // Visual drop launch: tiles/s; entities are created at landing.
    public static final float DROP_HORIZONTAL_SPEED = 7.5f;
    public static final float DROP_SECOND_UPWARD_SPEED_MULTIPLIER = 0.85f;
    public static final float DROP_UPWARD_SPEED = 11.25f;
    public static final float DROP_ROOM_RESTITUTION = 0.85f;
    // Spin uses degrees/s.
    public static final float DROP_SPIN_DEGREES_PER_SECOND = 720f;
    // Defeated enemies fly without entity contacts until their body lands on terrain.
    public static final float DEFEAT_BODY_HORIZONTAL_SPEED = 5.625f;
    public static final float DEFEAT_BODY_UPWARD_SPEED = 10.0f;
    public static final float DEFEAT_BODY_GRAVITY = 18.75f;
    public static final float DEFEAT_BODY_SPIN_DEGREES_PER_SECOND = 720f;
    public static final float DEFEAT_BODY_FADE_SECONDS = 0.25f;

    // Bubble lifetime phases (also select the existing cold/warm/hot atlas animation).
    // Empty and occupied bubbles currently share these phases: total lifetime = their sum.
    // Absolute lifetime for spike balls and individual spikes, including portal transit.
    public static final float SPIKE_MAX_LIFETIME_SECONDS = 10f;
    // Nyam's logical body; atlas frames keep their original render size.
    public static final float NYAM_LOGICAL_WIDTH = 0.875f;
    public static final float NYAM_LOGICAL_HEIGHT = 0.875f;
    public static final float NYAM_GROUND_JUMP_APEX_TILES = 2.1f;
    public static final float NYAM_REBOUND_JUMP_APEX_TILES = 1.2f;
    public static final float NYAM_EDGE_JUMP_BUFFER_SECONDS = 0.06f;
    public static final float NYAM_EDGE_JUMP_COYOTE_SECONDS = 0.06f;
    public static final float NYAM_CROUCH_WALK_FACTOR = 0.5f;
    // Minimum horizontal movement speed at Speed 0.
    public static final float NYAM_BASE_MOVE_TILES_PER_SECOND = 3f;
    public static final float NYAM_GROUND_ACCELERATION_SECONDS = 0.085f;
    public static final float NYAM_GROUND_BRAKING_SECONDS = 0.04f;
    // Nyam's shot origin, reflected horizontally with facing direction.
    public static final float NYAM_SHOT_FORWARD_FRACTION = 0.8f;

    public static final float NYAM_MELEE_FACING_GRACE_SECONDS = 1f;
    public static final float NYAM_BITE_ACTIVE_SECONDS = 0.12f;
    public static final float NYAM_BITE_PUFF_SECONDS = 0.08f;
    public static final float NYAM_BITE_REACH_REFERENCE_TILES = 1.05f;
    public static final float NYAM_BITE_RANGE_REFERENCE = 3f;
    public static final float NYAM_BITE_RANGE_SCALE = 9f;

    public static final float ACTIVE_COOLDOWN_MIN_SECONDS = 0.12f;
    public static final float ACTIVE_COOLDOWN_REFERENCE_SECONDS = 4f;
    public static final float ACTIVE_COOLDOWN_CADENCE_EXPONENT = 1f / 3f;
    public static final float NYAM_BEAM_MIN_RANGE_TILES = 2f;
    public static final float NYAM_BEAM_BASE_SPEED = 7f;
    public static final float NYAM_BEAM_POWER_REFERENCE = 1f;
    public static final float NYAM_BEAM_POWER_SPEED_FACTOR = 0.2f;
    public static final float NYAM_SHOT_RECOVERY_REFERENCE_SECONDS = 1.5f;
    public static final float NYAM_RECOVERY_POWER_FACTOR = 0.3f;

    // Beam body and local origin adjustments; the visual frame keeps its atlas size.
    public static final float BEAM_LOGICAL_HEIGHT = 0.5f;
    public static final float BEAM_TERRAIN_PROBE_WIDTH = 0.03125f;
    public static final float BEAM_ORIGIN_VERTICAL_ADJUSTMENT = 0.25f;
    public static final float BUBBLE_SPAWN_ADJUSTMENT = 0.5f;

    // Soul combat P1: provisional feedback and separation window, independent of bubbles.
    public static final float SOUL_SIZE = 0.375f;
    public static final float SOUL_BODY_PUSH_TILES = 0.125f;
    public static final float SOUL_EXTRACTION_TILES = 0.5f;
    public static final float SOUL_EXTRACTION_SECONDS = 0.22f;
    public static final float SOUL_SEPARATION_SECONDS = 10f;
    public static final float SOUL_FLOAT_AMPLITUDE = 0.03125f;
    public static final float SOUL_WHIP_SECONDS = 0.12f;

    public static final float BUBBLE_EMISSION_SECONDS = 3f;
    public static final float BUBBLE_COLD_SECONDS = 5f;
    public static final float BUBBLE_WARM_SECONDS = 3f;
    public static final float BUBBLE_HOT_SECONDS = 2f;
    public static final float BUBBLE_BASE_LIFETIME_SECONDS = BUBBLE_COLD_SECONDS + BUBBLE_WARM_SECONDS + BUBBLE_HOT_SECONDS;
    public static final float CREATURE_ANGER_SECONDS = BUBBLE_BASE_LIFETIME_SECONDS;
    public static final float BUBBLE_CHAIN_DELAY_SECONDS = 0.08f;
    // Bubble movement: speeds in tiles/s; damping removes this fraction of impulse per second.
    public static final float BUBBLE_ATTRACTION_SPEED = 1.25f;
    public static final float BUBBLE_MAX_PUSH_SPEED = 6.25f;
    public static final float BUBBLE_SUSTAINED_PUSH_SPEED = 5.3125f;
    public static final float BUBBLE_SUSTAINED_PUSH_TILES = 1.0f;
    public static final float BUBBLE_IMPULSE_DAMPING_PER_SECOND = 6f;
    public static final float BUBBLE_MIN_UPWARD_PUSH_SPEED = 1.25f;
    // Sum of neighboring overlap areas / bubble area; permits overlap before compression resists.
    public static final float BUBBLE_CLUSTER_MAX_OVERLAP = 1.25f;

    // Pressure is an accumulated resource, not a direct contact timer.
    // Net contact rate = gain - relaxation: 1/s freely, 4/s against terrain.
    // With the default threshold this bursts after ~0.65s freely or ~0.16s blocked.
    public static final float BUBBLE_PRESSURE_THRESHOLD = 0.65f;
    public static final float BUBBLE_PRESSURE_RELAXATION_PER_SECOND = 1f;
    public static final float BUBBLE_PRESSURE_GAIN_PER_SECOND = 2f;
    public static final float BUBBLE_BLOCKED_PRESSURE_GAIN_PER_SECOND = 5f;
    // Relative impact speed in tiles/s that bursts immediately, without waiting for pressure.
    public static final float BUBBLE_BURST_IMPACT_SPEED = 8.75f;
    // A jump into the underside should pop more readily than a sideways shove.
    public static final float BUBBLE_UNDERSIDE_BURST_IMPACT_SPEED = 4.6875f;

    // Contact margin in tiles, shared by player contact, grouping and chain propagation.
    public static final float BUBBLE_CONTACT_MARGIN = 0.0078125f;
    // The Beam holds its final position briefly before becoming a bubble.
    public static final float BEAM_TO_BUBBLE_DELAY_SECONDS = 0.1f;

    // Collision solver tolerances, not balance controls. Change with care.
    public static final float BUBBLE_TERRAIN_EDGE_EPSILON = 0.00003125f;
    public static final float BUBBLE_CONTACT_MOVEMENT_EPSILON = 0.00003125f;
    // Probe distance in tiles used to detect whether a pushed group is blocked.
    public static final float BUBBLE_BLOCKED_PROBE_DISTANCE = 0.0625f;
}
