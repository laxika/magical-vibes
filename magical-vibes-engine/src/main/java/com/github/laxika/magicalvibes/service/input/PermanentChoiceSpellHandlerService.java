package com.github.laxika.magicalvibes.service.input;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.service.spell.CastSessionService;
import com.github.laxika.magicalvibes.service.spell.CastTargetSupport;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

/**
 * Handles the permanent choice contexts of a spell an effect or the cast session asks targets for one at a time: a
 * free cast's targets and a cast step's one target.
 */
@Service
public class PermanentChoiceSpellHandlerService {
    private final CastSessionService castSessionService;
    @Autowired
    @Lazy
    private CastTargetSupport castTargetSupport;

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

    /** Takes the next target of a free cast that takes more than one, chosen one at a time. */
    public void handleFreeCastTarget(GameData gameData, UUID targetId, PermanentChoiceContext.FreeCastTargets targets) {
        castTargetSupport.answerTarget(gameData, targetId, targets);
    }

    /** Takes the one target of a spell its caster announces as the engine asks ({@link CastSessionService}). */
    public void handleCastStepTarget(GameData gameData, UUID targetId,
                                     PermanentChoiceContext.CastStepTargets context) {
        castSessionService.answerTargets(gameData, List.of(targetId), true, context);
    }
}
