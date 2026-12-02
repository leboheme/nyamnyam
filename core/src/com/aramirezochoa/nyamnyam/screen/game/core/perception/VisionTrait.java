package com.aramirezochoa.nyamnyam.screen.game.core.perception;

/** Optional behavior capability describing an avatar's visual field. */
public interface VisionTrait {
    VisionField getVisionField();
    float getVisionEyeHeightFraction();
}
