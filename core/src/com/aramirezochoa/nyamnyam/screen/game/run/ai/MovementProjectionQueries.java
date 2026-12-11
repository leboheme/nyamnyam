package com.aramirezochoa.nyamnyam.screen.game.run.ai;

/** Projects free movement with constant horizontal speed and vertical gravity. */
final class MovementProjectionQueries {
    private MovementProjectionQueries() { }

    /**
     * Time in seconds to cross the given height on descent, or NaN if it cannot be reached.
     * Height is relative to takeoff in tiles, jump speed is upward in tiles/s, and gravity is positive in tiles/s².
     */
    static float landingTime(float jumpSpeed, float height, float gravity) {
        float discriminant = jumpSpeed * jumpSpeed - 2 * gravity * height;
        return (jumpSpeed + (float) Math.sqrt(discriminant)) / gravity;
    }

    /** Landing X in tiles at takeoff height. Horizontal speed in tiles/s is signed. */
    static float projectLandingX(float startX, float horizontalSpeed, float jumpSpeed, float gravity) {
        return startX + horizontalSpeed * landingTime(jumpSpeed, 0, gravity);
    }
}
