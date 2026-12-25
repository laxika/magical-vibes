package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.CardNames;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.MovedCard;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.SelectionCount;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.IntuitionEffect;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.input.choice.Epilogue;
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
 * {@link IntuitionEffect#alsoGraveyard()} their graveyard, in one {@link PendingInteraction.CardPick} and
 * reveals what they find, recording {@link StepKind#SEARCH} and {@link StepKind#REVEAL} with the found cards still where
 * they were. A step that pauses at its end: the search records {@code REVEAL} as nothing before it asks, and the answer
 * ({@link #found}) records what was found before the resolution goes on. A lone candidate of an exact search leaves no
 * choice, so that card is found unasked; a search with nothing that can be found finds nothing. A prevented library
 * search finds nothing in the library, the graveyard still searched. Shuffling is a later step.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class IntuitionEffectHandler implements ChosenCardsEffectHandlerBean {

    private final GameLogService gameLogService;
    private final LibrarySearchSupport librarySearchSupport;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final PredicateEvaluationService predicateEvaluationService;
    private final AmountEvaluationService amountEvaluationService;
    private final OppositionAgentSupport oppositionAgentSupport;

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

        UUID finderId = oppositionAgentSupport.finderOf(gameData, begun, controllerId);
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
            found(gameData, entry, controllerId, finderId, candidates);
            return;
        }

        int count = Math.min(search.count(), candidates.size());
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.CardPick(finderId, candidates,
                selectionCount(search, count), prompt(search, count), new CardChoiceContext.ForEffect(effect)));
        log.info("Game {} - {} searches their {} for {} cards", gameData.id, controllerName, where(search), count);
    }

    /**
     * Cards of a stated quality needn't be found (CR 701.23b), but "exactly N" of them are N or none; a mere quantity
     * has to be (CR 701.23d).
     */
    private static SelectionCount selectionCount(IntuitionEffect search, int count) {
        if (search.upTo()) {
            return SelectionCount.upTo(count);
        }
        return search.differentNames() ? SelectionCount.exactlyOrNone(count) : SelectionCount.exactly(count);
    }

    private static GameText prompt(IntuitionEffect search, int count) {
        boolean exactly = search.differentNames() && !search.upTo();
        return GameText.plain("Search your " + where(search) + " for "
                + (search.upTo() ? "up to " : exactly ? "exactly " : "") + count + " cards"
                + (search.differentNames() ? " with different names" : "") + (exactly ? " (or none)" : "")
                + " to reveal.");
    }

    @Override
    public void validate(GameData gameData, StackEntry entry, CardEffect effect, List<Card> cards) {
        List<Card> library = gameData.playerDecks.get(entry.getControllerId());
        if (((IntuitionEffect) effect).differentNames() && !CardNames.differentInSearch(cards, library::contains)) {
            throw new IllegalStateException("Must choose cards with different names");
        }
    }

    @Override
    public Epilogue completeCards(GameData gameData, StackEntry entry, Player player, CardEffect effect,
                                  List<Card> cards) {
        found(gameData, entry, entry.getControllerId(), player.getId(), cards);
        return Epilogue.FINISH;
    }

    /**
     * The cards the search of {@code controllerId}'s library (and graveyard) found: revealed and recorded as the step's
     * {@link StepKind#SEARCH} and {@link StepKind#REVEAL} result, still where they were; those an Opposition Agent's
     * controller found ({@code finderId}) are exiled instead, and nothing is revealed.
     */
    private void found(GameData gameData, StackEntry entry, UUID controllerId, UUID finderId, List<Card> found) {
        String controllerName = gameData.playerIdToName.get(controllerId);
        if (found.isEmpty()) {
            gameLogService.append(gameData, GameLog.text(controllerName + " searches and finds nothing."));
            return;
        }
        if (oppositionAgentSupport.exilesFound(gameData, controllerId, finderId, found)) {
            return;
        }
        List<Card> graveyard = gameData.playerGraveyards.getOrDefault(controllerId, List.of());
        Set<UUID> inGraveyard = found.stream()
                .filter(card -> graveyard.stream().anyMatch(held -> held.getId().equals(card.getId())))
                .map(Card::getId)
                .collect(Collectors.toSet());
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
