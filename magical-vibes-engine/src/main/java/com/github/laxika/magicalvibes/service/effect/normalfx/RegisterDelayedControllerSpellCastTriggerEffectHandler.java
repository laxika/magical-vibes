package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedControllerSpellCastTriggerEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Creates the resolving object's delayed "whenever you cast" ability (CR 603.7a) for its controller, with the resolving
 * object's source as its source (CR 603.7e), for the registration's duration (CR 603.7b), keeping the number the
 * resolution noted, if it noted one ("where X is the noted number"), and "the chosen name" its source has now (or had as
 * it left the battlefield), fixed as the ability is created: with none chosen it can't trigger (Medomai's Prophecy's
 * ruling).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RegisterDelayedControllerSpellCastTriggerEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return RegisterDelayedControllerSpellCastTriggerEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var registered = (RegisterDelayedControllerSpellCastTriggerEffect) effect;
        var e = registered.withSpellFilter(PredicateEvaluationService.bindSourceChosenName(registered.spellFilter(),
                sourceChosenName(gameData, entry)));
        gameData.temporaryGlobalTriggeredAbilities.add(e.delayed(entry.getControllerId(), entry.getCard(),
                entry.getSourcePermanentId(), gameData.turnNumber).keepingNotedAmount(entry.getResolutionResults()));
        log.info("Game {} - {} creates a delayed spell-cast ability ({})",
                gameData.id, entry.getCard().getName(), e.duration());
    }

    /** The name the resolving object's source permanent has chosen, read from its last known information once gone. */
    private String sourceChosenName(GameData gameData, StackEntry entry) {
        Permanent source = entry.getSourcePermanentId() == null
                ? null : gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
        if (source == null) {
            source = entry.getSourcePermanentSnapshot();
        }
        return source == null ? null : source.choicesFor(entry.getGainLink()).name();
    }
}
