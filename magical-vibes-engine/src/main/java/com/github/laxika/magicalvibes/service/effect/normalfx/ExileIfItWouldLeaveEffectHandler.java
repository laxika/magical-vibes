package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileIfItWouldLeaveEffect;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Resolves {@link ExileIfItWouldLeaveEffect} on the permanents its subject names now. */
@Component
@RequiredArgsConstructor
public class ExileIfItWouldLeaveEffectHandler implements NormalEffectHandlerBean {

    private final SubjectResolutionService subjectResolutionService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ExileIfItWouldLeaveEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        subjectResolutionService.permanents(gameData, entry, effect, ((ExileIfItWouldLeaveEffect) effect).permanents())
                .forEach(permanent -> permanent.setExileIfLeavesBattlefield(true));
    }
}
