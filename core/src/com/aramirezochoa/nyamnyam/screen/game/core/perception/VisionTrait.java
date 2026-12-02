package com.aramirezochoa.nyamnyam.screen.game.core.perception;

import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.types.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.Avatar;

/** Optional behavior capability describing an avatar's visual field. */
public interface VisionTrait {
    VisionField getVisionField();
    float getVisionEyeHeightFraction();
    /** Direction used by perception; it follows lookingAt unless the behavior overrides it. */
    default DirectionType getVisionDirection(Avatar observer) {
        return observer.getLookingAt();
    }
}
