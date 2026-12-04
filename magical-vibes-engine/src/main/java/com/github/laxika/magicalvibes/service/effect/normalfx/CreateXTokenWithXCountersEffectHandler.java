package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CreateXTokenWithXCountersEffect;
import com.github.laxika.magicalvibes.model.effect.NoteAmountEffect;
import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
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
        for (UUID creatorId : creators) {
            if (!createFor(gameData, entry, e, source, creatorId)) {
                return;
            }
        }
    }

    /** Creates {@code creatorId}'s tokens; false when creation paused for a replacement choice. */
    private boolean createFor(GameData gameData, StackEntry entry, CreateXTokenWithXCountersEffect e,
                              Permanent source, UUID creatorId) {
        if (e.entersWithCounters() && e.counterType() == CounterType.PLUS_ONE_PLUS_ONE) {
            int entryCounters = Math.max(0, amountEvaluationService.evaluate(
                    gameData, e.counterAmount(), AmountContext.forStackEntry(entry, source)));
            List<UUID> enteredIds = permanentControlSupport.applyCreateToken(
                    gameData, creatorId,
                    e.tokenTemplate().withInitialPlusOnePlusOneCounters(entryCounters),
                    entry.getCard().getSetCode());
            entry.getCreatedPermanentIds().addAll(enteredIds);
            return true;
        }
        List<UUID> createdIds = permanentControlSupport.applyCreateToken(
                gameData, creatorId, e.tokenTemplate(), entry.getCard().getSetCode());
        entry.getCreatedPermanentIds().addAll(createdIds);
        if (createdIds.isEmpty() && gameData.interaction.isAwaitingInput()) {
            // Creation paused for a replacement choice (Jinnie Fay, Parallel Lives ordering). Whatever
            // token is created once it is answered receives the counters (they are never part of entering). The
            // amount is noted first, so it is counted against this ability's source rather than the token.
            entry.insertEffectsToResolve(entry.getResolvingEffectIndex() + 1, List.of(
                    new NoteAmountEffect(e.counterAmount()),
                    new PutCountersEffect(Subjects.createdThisResolution(), e.counterType(),
                            AmountThisWay.noted())));
            return false;
        }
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
