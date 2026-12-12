package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

/** Approaches a desired horizontal movement speed independently of physical inertia. */
public record GroundMovement(float accelerationSeconds, float brakingSeconds) implements ActorComponent {
    public float approach(float current, float target, float maxMovement, float deltaTime) {
        return approach(current, target, maxMovement, maxMovement, deltaTime);
    }

    float approachChase(float current, float target, float walkSpeed, float deltaTime) {
        float targetSpeed = Math.abs(target);
        if (targetSpeed <= walkSpeed || Math.abs(current) > targetSpeed) {
            return approach(current, target, walkSpeed, deltaTime);
        }

        float walkingTarget = Math.copySign(walkSpeed, target);
        if (current * walkingTarget < 0 || Math.abs(current) < walkSpeed) {
            float brakingTime = current * walkingTarget < 0 ? Math.abs(current) / walkSpeed * brakingSeconds : 0f;
            float startingSpeed = brakingTime > 0 ? 0f : Math.abs(current);
            float timeToWalk = brakingTime + (walkSpeed - startingSpeed) / walkSpeed * accelerationSeconds;
            if (deltaTime <= timeToWalk) {
                return approach(current, walkingTarget, walkSpeed, deltaTime);
            }
            current = walkingTarget;
            deltaTime -= timeToWalk;
        }
        return approach(current, target, walkSpeed, targetSpeed - walkSpeed, deltaTime);
    }

    private float approach(float current, float target, float maxMovement,
                           float accelerationRange, float deltaTime) {
        float braking = maxMovement / brakingSeconds;
        if (current * target < 0f) {
            float timeToStop = Math.abs(current) / braking;
            if (deltaTime <= timeToStop) {
                return current - Math.copySign(braking * deltaTime, current);
            }
            deltaTime -= timeToStop;
            current = 0f;
        }
        float rate = Math.abs(target) < Math.abs(current)
                ? braking : accelerationRange / accelerationSeconds;
        float difference = target - current;
        return current + Math.copySign(Math.min(Math.abs(difference), rate * deltaTime), difference);
    }
}
