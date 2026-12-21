package com.github.laxika.magicalvibes.service.input;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.service.spell.CastSessionService;
import com.github.laxika.magicalvibes.service.spell.CastTargetSupport;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

/**
 * Completes the target choice of a spell an effect casts that takes more than one target, once every target is chosen
 * one at a time ({@link CastTargetSupport}).
 */
@Service
public class PermanentChoiceSpellHandlerService {
    private final CastSessionService castSessionService;

    public PermanentChoiceSpellHandlerService(@Lazy CastSessionService castSessionService) {
        this.castSessionService = castSessionService;
    }

    /**
     * Completes the target choice of a spell an effect casts that takes more than one target, with every target
     * chosen ({@link CastTargetSupport}): the cast session's target step is answered with the whole list.
     */
    public void completeFreeCastTargets(GameData gameData, PermanentChoiceContext.FreeCastTargets targets) {
        if (!(targets.castChoice() instanceof PermanentChoiceContext.CastStepTargets cst)) {
            throw new IllegalStateException("Not a free-cast target choice: " + targets.castChoice());
        }
        castSessionService.answerTargets(gameData, targets.chosenTargets(), false, cst);
    }
}
