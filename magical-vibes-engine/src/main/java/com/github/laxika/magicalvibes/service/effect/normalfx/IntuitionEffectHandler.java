package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardNames;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.MovedCard;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.IntuitionEffect;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.exile.ExileService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Resolves {@link IntuitionEffect}: the controller searches their library, and with
 * {@link IntuitionEffect#alsoGraveyard()} their graveyard, in one {@link PendingInteraction.IntuitionSearchChoice} and
 * reveals what they find, recording {@link StepKind#SEARCH} and {@link StepKind#REVEAL} with the found cards still where
 * they were. A step that pauses at its end: the search records {@code REVEAL} as nothing before it asks, and the answer
 * ({@link #found}) records what was found before the resolution goes on. A lone candidate of an exact search leaves no
 * choice, so that card is found unasked; a search with nothing that can be found finds nothing. A prevented library
 * search finds nothing in the library, the graveyard still searched. Shuffling is a later step.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class IntuitionEffectHandler implements NormalEffectHandlerBean {

    private final GameLogService gameLogService;
    private final LibrarySearchSupport librarySearchSupport;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final ExileService exileService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final AmountEvaluationService amountEvaluationService;
    private final PermanentRemovalService permanentRemovalService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return IntuitionEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var search = (IntuitionEffect) effect;
        UUID controllerId = entry.getControllerId();
        entry.recordStep(StepKind.REVEAL, StepOutcome.NONE);
        entry.recordStep(StepKind.SEARCH, StepOutcome.NONE);
        LibrarySearchSupport.BegunSearch begun = librarySearchSupport.beginSearch(gameData, controllerId, false);
        if (begun == null && !search.alsoGraveyard()) {
            return;
        }

        String controllerName = gameData.playerIdToName.get(controllerId);
        List<Card> deck = gameData.playerDecks.get(controllerId);
        if (!search.alsoGraveyard() && (deck == null || deck.isEmpty())) {
            librarySearchSupport.endSearch(gameData, begun, false,
                    controllerName + " searches their library but it is empty.");
            return;
        }

        // "Mana value X or less": X as the step resolves (CR 608.2h).
        CardPredicate filter = amountEvaluationService.bindAmounts(gameData, search.filter(),
                AmountContext.forStackEntry(entry, null));
        List<Card> candidates = new ArrayList<>();
        if (begun != null) {
            // A card with all card names can be found in a library in place of any card searched for (MB2 504 ruling).
            begun.searchableCards(gameData).stream()
                    .filter(card -> card.hasAllCardNames() || matches(gameData, card, filter, controllerId))
                    .forEach(candidates::add);
        }
        List<Card> graveyardCandidates = !search.alsoGraveyard() ? List.of()
                : gameData.playerGraveyards.getOrDefault(controllerId, List.of()).stream()
                .filter(card -> matches(gameData, card, filter, controllerId))
                .toList();
        candidates.addAll(graveyardCandidates);

        UUID searchControllerId = begun == null ? null
                : librarySearchSupport.oppositionAgentControllerId(gameData, controllerId);
        if (candidates.isEmpty() || search.differentNames() && !search.upTo()
                && CardNames.mostDifferentInSearch(candidates, card -> !graveyardCandidates.contains(card))
                < search.count()) {
            String message = controllerName + " searches their " + where(search) + " and finds "
                    + (search.differentNames() && !search.upTo()
                    ? "no " + search.count() + " cards with different names." : "nothing.");
            if (begun != null) {
                librarySearchSupport.endSearch(gameData, begun, false, message);
            } else {
                gameLogService.append(gameData, GameLog.text(message));
            }
            return;
        }
        if (candidates.size() == 1 && !search.upTo()) {
            found(gameData, entry, controllerId, candidates, searchControllerId);
            return;
        }

        int count = Math.min(search.count(), candidates.size());
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.IntuitionSearchChoice(
                controllerId, candidates, count, search.differentNames(), searchControllerId, search.upTo(),
                graveyardCandidates.stream().map(Card::getId).collect(Collectors.toSet())));
        log.info("Game {} - {} searches their {} for {} cards", gameData.id, controllerName, where(search), count);
    }

    /**
     * The cards the search of {@code controllerId}'s library (and graveyard) found: revealed and recorded as the step's
     * {@link StepKind#SEARCH} and {@link StepKind#REVEAL} result, still where they were; under Opposition Agent
     * ({@code agentControllerId}) every one of them, a graveyard card too, is exiled instead, playable by the Agent's
     * controller, and nothing is revealed (the Opposition Agent rulings).
     */
    public void found(GameData gameData, StackEntry entry, UUID controllerId, List<Card> found,
                      UUID agentControllerId) {
        String controllerName = gameData.playerIdToName.get(controllerId);
        if (found.isEmpty()) {
            gameLogService.append(gameData, GameLog.text(controllerName + " searches and finds nothing."));
            return;
        }
        List<Card> graveyard = gameData.playerGraveyards.getOrDefault(controllerId, List.of());
        Set<UUID> inGraveyard = found.stream()
                .filter(card -> graveyard.stream().anyMatch(held -> held.getId().equals(card.getId())))
                .map(Card::getId)
                .collect(Collectors.toSet());
        if (agentControllerId != null) {
            List<Card> deck = gameData.playerDecks.get(controllerId);
            for (Card card : found) {
                if (inGraveyard.contains(card.getId())) {
                    permanentRemovalService.removeCardFromGraveyardByIdForExile(gameData, card.getId());
                } else {
                    deck.remove(card);
                }
                exileService.exileCard(gameData, controllerId, card);
                gameData.grantExilePlayPermission(card.getId(), agentControllerId, Duration.PERMANENT);
                gameData.updateExilePlayPermission(card.getId(), granted -> granted.withAnyManaType(true));
                gameLogService.append(gameData, GameLog.textCardText(
                        controllerName + " exiles ", card, " (Opposition Agent)."));
            }
            return;
        }
        List<UUID> cardIds = new ArrayList<>();
        List<MovedCard> whereTheyAre = new ArrayList<>();
        for (Card card : found) {
            cardIds.add(card.getId());
            whereTheyAre.add(inGraveyard.contains(card.getId())
                    ? gameData.boundToStay(new MovedCard(card.getId(), card.getId(), Zone.GRAVEYARD, controllerId))
                    : new MovedCard(card.getId(), card.getId(), Zone.LIBRARY, controllerId));
        }
        logReveal(gameData, controllerName, found.stream().filter(card -> !inGraveyard.contains(card.getId()))
                .toList(), " from their library.");
        logReveal(gameData, controllerName, found.stream().filter(card -> inGraveyard.contains(card.getId()))
                .toList(), " from their graveyard.");
        entry.recordStep(StepKind.SEARCH, StepOutcome.ofObjects(cardIds, List.of(controllerId), whereTheyAre));
        entry.recordStep(StepKind.REVEAL, StepOutcome.ofObjects(cardIds, List.of(controllerId), whereTheyAre));
    }

    private void logReveal(GameData gameData, String controllerName, List<Card> cards, String from) {
        if (cards.isEmpty()) {
            return;
        }
        GameLog.Builder reveal = GameLog.builder().text(controllerName + " reveals ");
        for (int i = 0; i < cards.size(); i++) {
            if (i > 0) {
                reveal.text(", ");
            }
            reveal.card(cards.get(i));
        }
        gameLogService.append(gameData, reveal.text(from).build());
    }

    private boolean matches(GameData gameData, Card card, CardPredicate filter, UUID controllerId) {
        return filter == null || predicateEvaluationService.matchesCardPredicate(card, filter, null, gameData,
                controllerId);
    }

    private static String where(IntuitionEffect search) {
        return search.alsoGraveyard() ? "library and graveyard" : "library";
    }
}
