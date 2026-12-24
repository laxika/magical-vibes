package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.AfterCountersPutEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenThenMillControllerAndRepeatIfMilledEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.GameOutcomeService;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/** Resolves Grist's token-and-mill loop. */
@Component
@RequiredArgsConstructor
public class CreateTokenThenMillControllerAndRepeatIfMilledEffectHandler implements NormalEffectHandlerBean, GoesOnAfterCounters {

    private final PermanentControlSupport permanentControlSupport;
    private final SimultaneousCounterSupport simultaneousCounterSupport;
    private final GraveyardService graveyardService;
    private final GameOutcomeService gameOutcomeService;
    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return CreateTokenThenMillControllerAndRepeatIfMilledEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (CreateTokenThenMillControllerAndRepeatIfMilledEffect) effect;
        UUID controllerId = entry.getControllerId();

        // Resolved again once its controller has ordered the replacements: the tokens they ordered are created now.
        PermanentControlSupport.resumedTokenCreator(gameData);
        List<UUID> createdIds = permanentControlSupport.applyCreateToken(
                gameData, controllerId, e.tokenEffect(), entry.getCard().getSetCode());
        // The mill comes after the tokens (CR 608.2c).
        if (PermanentControlSupport.waitForTokenCreationOrder(gameData, entry)) {
            return;
        }
        entry.getCreatedPermanentIds().addAll(createdIds);
        List<Card> milled = graveyardService.resolveMillPlayerAndReturnAllMilledCards(gameData, controllerId, 1);
        boolean repeat = milled.stream().anyMatch(card -> predicateEvaluationService.matchesCardPredicate(
                card, e.repeatPredicate(), entry.getCard().getId(), gameData, controllerId));
        if (!repeat) {
            return;
        }
        MillRepetition repetition = new MillRepetition(e.bottomedMills());
        if (repetition.neverStops(gameData, controllerId, milled)) {
            gameOutcomeService.declareDraw(gameData);
            return;
        }
        Permanent source = gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
        simultaneousCounterSupport.putThenGoOn(gameData, entry, source == null ? List.of()
                        : List.of(new ChoiceContext.PlannedCounters(source.getId(), CounterType.LOYALTY, 1, controllerId)),
                new CreateTokenThenMillControllerAndRepeatIfMilledEffect(e.tokenEffect(), e.repeatPredicate(),
                        repetition.bottomedMills()));
    }

    /** Repeats the process once the loyalty counter is on. */
    @Override
    public void goOnAfterCounters(GameData gameData, StackEntry entry, AfterCountersPutEffect step) {
        entry.insertEffectsToResolve(entry.getResolvingEffectIndex() + 1, List.of(step.effect()));
    }
}
