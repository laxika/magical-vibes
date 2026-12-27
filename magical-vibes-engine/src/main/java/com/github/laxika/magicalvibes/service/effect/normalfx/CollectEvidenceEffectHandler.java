package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardPicks;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CollectEvidenceEffect;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.service.trigger.pipeline.ActionEvents;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * Collects evidence (CR 701.59a) as a {@link StepKind#COLLECT_EVIDENCE} step: it records nothing as it begins, asks for
 * the cards and, resolving again with them, exiles and records them; evidence 0 is collected unasked.
 * A player who can't exile enough mana value can't collect evidence (CR 701.59b), so the step stays empty.
 */
@Component
@RequiredArgsConstructor
public class CollectEvidenceEffectHandler implements NormalEffectHandlerBean {

    private final PlayerInputService playerInputService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final PredicateEvaluationService predicateEvaluationService;
    private final GraveyardService graveyardService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return CollectEvidenceEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        CollectEvidenceEffect collectEvidence = (CollectEvidenceEffect) effect;
        UUID controllerId = entry.getControllerId();
        CardPicks chosen = entry.takeCardPicks(entry.getResolvingEffectIndex());
        if (chosen != null) {
            graveyardService.exileChosenCardsFromGraveyard(gameData, controllerId, chosen.answer(),
                    " to collect evidence");
            recordCollected(gameData, entry, controllerId, chosen.answer());
            return;
        }
        entry.recordStep(StepKind.COLLECT_EVIDENCE, StepOutcome.NONE);
        List<Card> evidence = evidencePool(gameData, entry, collectEvidence);
        int available = evidence.stream().mapToInt(gameData::manaValueOf).sum();
        int minimumManaValue = collectEvidence.minimumManaValue();
        if (collectEvidence.chooseX()) {
            if (gameData.chosenXValue == null && available > 0) {
                interactionHandlerRegistry.begin(gameData, new PendingInteraction.XValueChoice(
                        controllerId, available,
                        entry.getCard().getName() + " — Choose X for collect evidence X.",
                        entry.getCard().getName()));
                return;
            }
            minimumManaValue = gameData.chosenXValue == null ? 0 : gameData.chosenXValue;
            gameData.chosenXValue = null;
            entry.setEventValue(minimumManaValue);
        }
        if (available < minimumManaValue) {
            return;
        }
        if (minimumManaValue == 0) {
            // Collect evidence 0 exiles nothing and is still collected (Incinerator of the Guilty's ruling).
            recordCollected(gameData, entry, controllerId, List.of());
            return;
        }

        entry.setProgress(CardPicks.asking(entry.getResolvingEffectIndex()));
        playerInputService.beginMultiGraveyardChoiceWithMinimumManaValue(
                gameData, controllerId, evidence, evidence.size(), minimumManaValue,
                entry.getCard().getName() + " — Collect evidence " + minimumManaValue
                        + ": choose cards from your graveyard.");
    }

    /**
     * The step's result once the evidence is exiled: the cards exiled as evidence and the collector, and the "whenever
     * you collect evidence" event.
     */
    private static void recordCollected(GameData gameData, StackEntry entry, UUID collectorId, List<UUID> exiledCardIds) {
        entry.recordStep(StepKind.COLLECT_EVIDENCE,
                new StepOutcome(1, List.copyOf(exiledCardIds), List.of(collectorId)));
        ActionEvents.evidenceCollected(gameData, collectorId);
    }

    private List<Card> evidencePool(GameData gameData, StackEntry entry, CollectEvidenceEffect collectEvidence) {
        List<Card> graveyard = gameData.playerGraveyards.getOrDefault(entry.getControllerId(), List.of());
        if (collectEvidence.evidenceFilter() == null) {
            return List.copyOf(graveyard);
        }
        return graveyard.stream()
                .filter(card -> predicateEvaluationService.matchesCardPredicate(card,
                        collectEvidence.evidenceFilter(), entry.getSourceObjectCardId(), gameData))
                .toList();
    }
}
