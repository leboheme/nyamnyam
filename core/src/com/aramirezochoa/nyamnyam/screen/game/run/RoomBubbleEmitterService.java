package com.aramirezochoa.nyamnyam.screen.game.run;

import com.aramirezochoa.nyamnyam.Constant;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.EntityFactory;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.types.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.bubble.Bubble;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomBubbleEmitter;

/** Timed emissions; movement and contacts belong to the ordinary bubble systems. */
final class RoomBubbleEmitterService {
    private final AreaRuntime context;
    private float timer = PrototypeBalance.BUBBLE_EMISSION_SECONDS;

    RoomBubbleEmitterService(AreaRuntime context) { this.context = context; }

    void update(float deltaTime) {
        timer -= deltaTime;
        if (timer > 0) return;
        timer = PrototypeBalance.BUBBLE_EMISSION_SECONDS;
        for (RoomBubbleEmitter emitter : context.getCurrentRoom().getBubbleEmitters()) {
            float width = Constant.CANDY_DIMENSION.x, height = Constant.CANDY_DIMENSION.y;
            int dx = emitter.direction.x, dy = emitter.direction.y;
            float cx = emitter.x + (dx == 0 ? emitter.length / 2 : 0);
            float cy = emitter.y + (dx != 0 ? emitter.length / 2 : 0);
            float x = cx - width / 2 + dx * (width / 2 + 0.01f);
            float y = cy - height / 2 + dy * (height / 2 + 0.01f);
            if (!context.getBubbleTerrain().canOccupy(x, y, width, height)) continue;
            Bubble bubble = EntityFactory.bubble(x, y, dx < 0 ? DirectionType.LEFT : DirectionType.RIGHT, context);
            bubble.setContent(emitter.type);
            bubble.push(dx * PrototypeBalance.BUBBLE_ATTRACTION_SPEED, dy * PrototypeBalance.BUBBLE_ATTRACTION_SPEED);
            context.getEntityWorld().addBubble(bubble);
        }
    }
}
