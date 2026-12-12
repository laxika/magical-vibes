package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.BecomeUnpreparedEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Resolves {@link BecomeUnpreparedEffect}: the permanent its subject names becomes unprepared.
 */
@Component
@RequiredArgsConstructor
public class BecomeUnpreparedEffectHandler implements NormalEffectHandlerBean {

    private final PreparedSupport preparedSupport;
    private final SubjectResolutionService subjectResolutionService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return BecomeUnpreparedEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        BecomeUnpreparedEffect unprepared = (BecomeUnpreparedEffect) effect;
        Permanent permanent = subjectResolutionService.permanent(gameData, entry, effect, unprepared.subject());
        if (permanent == null) {
            return;
        }
        preparedSupport.unpreparePermanent(gameData, permanent);
    }
}
