package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CreateXTokenWithXCountersEffect;
import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class CreateXTokenWithXCountersEffectHandler implements NormalEffectHandlerBean {

    private final PermanentControlSupport permanentControlSupport;
    private final PermanentCounterSupport permanentCounterSupport;
    private final GameQueryService gameQueryService;
    private final AmountEvaluationService amountEvaluationService;
    private final SubjectResolutionService subjectResolutionService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return CreateXTokenWithXCountersEffect.class;
    }

    /**
     * Creates the blueprint's tokens with X counters. The player its token controller names creates them ("its controller
     * incubates X" after an exile: {@code forController(controllerOf(target()))}), the effect's controller by default.
     */
    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (CreateXTokenWithXCountersEffect) effect;
        Permanent source = entry.getSourcePermanentId() != null
                ? gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId())
                : null;
        if (source == null) {
            source = entry.getSourcePermanentSnapshot();
        }
        List<UUID> creators = e.tokenTemplate().tokenController() instanceof PlayerSubject.You
                ? List.of(entry.getControllerId())
                : subjectResolutionService.players(gameData, entry, e, e.tokenTemplate().tokenController());
        // Resolved again once a creator has ordered their replacements: it goes on with that creator, whose ordered
        // tokens are created now, so those before them don't create again.
        UUID orderingCreator = PermanentControlSupport.resumedTokenCreator(gameData);
        int first = orderingCreator == null ? 0 : Math.max(0, creators.indexOf(orderingCreator));
        for (UUID creatorId : creators.subList(first, creators.size())) {
            if (!createFor(gameData, entry, e, source, creatorId)) {
                return;
            }
        }
    }

    /** Creates {@code creatorId}'s tokens; false when the creation waits for its creator's replacement order. */
    private boolean createFor(GameData gameData, StackEntry entry, CreateXTokenWithXCountersEffect e,
                              Permanent source, UUID creatorId) {
        if (e.entersWithCounters() && e.counterType() == CounterType.PLUS_ONE_PLUS_ONE) {
            int entryCounters = Math.max(0, amountEvaluationService.evaluate(
                    gameData, e.counterAmount(), AmountContext.forStackEntry(entry, source)));
            List<UUID> enteredIds = permanentControlSupport.applyCreateToken(
                    gameData, creatorId,
                    e.tokenTemplate().withInitialPlusOnePlusOneCounters(entryCounters),
                    entry.getCard().getSetCode());
            if (PermanentControlSupport.waitForTokenCreationOrder(gameData, entry)) {
                return false;
            }
            entry.getCreatedPermanentIds().addAll(enteredIds);
            return true;
        }
        List<UUID> createdIds = permanentControlSupport.applyCreateToken(
                gameData, creatorId, e.tokenTemplate(), entry.getCard().getSetCode());
        if (PermanentControlSupport.waitForTokenCreationOrder(gameData, entry)) {
            return false;
        }
        entry.getCreatedPermanentIds().addAll(createdIds);
        // The token is created before X is counted, so a count of the controller's permanents
        // includes the new token (e.g. Gimbal, Gremlin Prodigy counts itself).
        int counterAmount = Math.max(0, amountEvaluationService.evaluate(
                gameData, e.counterAmount(), AmountContext.forStackEntry(entry, source)));
        if (counterAmount == 0 || createdIds.isEmpty()) {
            return true;
        }

        for (UUID tokenId : createdIds) {
            Permanent token = gameQueryService.findPermanentById(gameData, tokenId);
            if (token == null || gameQueryService.cantHaveCounters(gameData, token)) {
                continue;
            }
            permanentCounterSupport.placeCounterOnPermanent(
                    gameData, entry, token, e.counterType(), counterAmount);
        }
        return true;
    }
}
