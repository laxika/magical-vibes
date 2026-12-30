package com.github.laxika.magicalvibes.service.effect.normalfx;

import java.util.ArrayList;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CreateXTokenWithXCountersEffect;
import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.model.effect.Subjects;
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
    private final SimultaneousCounterSupport simultaneousCounterSupport;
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
     * Each of several creators' tokens and counters are a step of their own, because the counters may wait for the order
     * of their replacements (CR 616.1).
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
        if (creators.size() > 1) {
            entry.insertEffectsToResolve(entry.getResolvingEffectIndex() + 1, creators.stream()
                    .<CardEffect>map(creatorId -> new CreateXTokenWithXCountersEffect(
                            e.tokenTemplate().forController(Subjects.player(creatorId)), e.counterAmount(),
                            e.counterType(), e.entersWithCounters()))
                    .toList());
        } else if (!creators.isEmpty()) {
            // Resolved again once the creator has ordered their replacements: the tokens they ordered are created now.
            PermanentControlSupport.resumedTokenCreator(gameData);
            createFor(gameData, entry, e, source, creators.getFirst());
        }
    }

    /** Creates {@code creatorId}'s tokens, unless the creation waits for its creator's replacement order. */
    private void createFor(GameData gameData, StackEntry entry, CreateXTokenWithXCountersEffect e,
                           Permanent source, UUID creatorId) {
        if (e.entersWithCounters() && e.counterType() == CounterType.PLUS_ONE_PLUS_ONE) {
            int entryCounters = Math.max(0, amountEvaluationService.evaluate(
                    gameData, e.counterAmount(), AmountContext.forStackEntry(entry, source)));
            List<UUID> enteredIds = permanentControlSupport.applyCreateToken(
                    gameData, creatorId,
                    e.tokenTemplate().withInitialPlusOnePlusOneCounters(entryCounters),
                    entry.getCard().getSetCode());
            if (PermanentControlSupport.waitForTokenCreationOrder(gameData, entry)) {
                return;
            }
            entry.getCreatedPermanentIds().addAll(enteredIds);
            return;
        }
        List<UUID> createdIds = permanentControlSupport.applyCreateToken(
                gameData, creatorId, e.tokenTemplate(), entry.getCard().getSetCode());
        if (PermanentControlSupport.waitForTokenCreationOrder(gameData, entry)) {
            return;
        }
        entry.getCreatedPermanentIds().addAll(createdIds);
        // The token is created before X is counted, so a count of the controller's permanents
        // includes the new token (e.g. Gimbal, Gremlin Prodigy counts itself).
        int counterAmount = Math.max(0, amountEvaluationService.evaluate(
                gameData, e.counterAmount(), AmountContext.forStackEntry(entry, source)));
        if (counterAmount == 0 || createdIds.isEmpty()) {
            return;
        }
        List<ChoiceContext.PlannedCounters> placements = new ArrayList<>();

        for (UUID tokenId : createdIds) {
            Permanent token = gameQueryService.findPermanentById(gameData, tokenId);
            if (token == null || gameQueryService.counterReplacements().cantHaveCounters(gameData, token)) {
                continue;
            }
            placements.add(new ChoiceContext.PlannedCounters(tokenId, e.counterType(), counterAmount,
                    entry.getControllerId()));
        }
        simultaneousCounterSupport.put(gameData, entry, placements);
    }
}
