package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardMaxManaValuePredicate;
import com.github.laxika.magicalvibes.service.CardRevealService;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.MovedCard;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsEffect;
import com.github.laxika.magicalvibes.model.effect.LookDestination;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.service.library.LibraryShuffleHelper;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Looks at (or reveals) the top N cards of your library, chooses up to M of them (optionally filtered) for the chosen
 * destination and puts the rest to the rest destination ({@link LookAtTopCardsEffect}). It only looks here, and
 * {@link LookAtTopCardsEffect#followingSteps} do the rest, but for the look that cloaks the chosen cards: that asks with
 * a {@link PendingInteraction.LibraryRevealChoice}, the cards out of the library meanwhile.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LookAtTopCardsEffectHandler implements NormalEffectHandlerBean {

    private final GameLogService gameLogService;
    private final LibraryRevealSupport libraryRevealSupport;
    private final GameQueryService gameQueryService;
    private final AmountEvaluationService amountEvaluationService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final SubjectResolutionService subjectResolutionService;
    private final CardRevealService cardRevealService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return LookAtTopCardsEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        LookAtTopCardsEffect e = (LookAtTopCardsEffect) effect;
        entry.recordStep(StepKind.CHOOSE, StepOutcome.NONE);
        if (e.ontoBattlefield()) {
            entry.recordStep(StepKind.RETURN, StepOutcome.NONE);
        }

        // Source-relative amounts (CountersOnSource for Shrine of Piercing Vision) use the live
        // source permanent when it is still on the battlefield, else the last-known snapshot — the
        // source is sacrificed as a cost (Mill/Grindclock precedent).
        Permanent source = entry.getSourcePermanentId() != null
                ? gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId())
                : null;
        if (source == null) {
            source = entry.getSourcePermanentSnapshot();
        }
        AmountContext ctx = AmountContext.forStackEntry(entry, source);
        int lookCount = Math.max(0, amountEvaluationService.evaluate(gameData, e.lookCount(), ctx));
        int chooseCount = Math.max(0, amountEvaluationService.evaluate(gameData, e.chooseCount(), ctx));
        int chooseManaValueAtMost = e.chooseManaValueAtMost() == null
                ? Integer.MAX_VALUE
                : Math.max(0, amountEvaluationService.evaluate(gameData, e.chooseManaValueAtMost(), ctx));
        // Nothing to look at (e.g. Shrine of Piercing Vision with no charge counters).
        if (lookCount <= 0) {
            shuffleAfterEmptyLook(gameData, entry, e);
            return;
        }

        if (e.cloakChosenPermanents()) {
            cloakChosen(gameData, entry, e, lookCount, chooseCount);
        } else {
            lookThenGoOn(gameData, entry, e, lookCount, chooseCount, chooseManaValueAtMost);
        }
    }

    /**
     * The look alone: its cards stay in the library, recorded as {@link StepKind#LOOK}, or as {@link StepKind#REVEAL} when
     * every player sees them, and {@link LookAtTopCardsEffect#followingSteps} become the resolution's next steps. With an
     * empty library there is nothing to go on with.
     */
    private void lookThenGoOn(GameData gameData, StackEntry entry, LookAtTopCardsEffect e, int lookCount,
                              int chooseCount, int chooseManaValueAtMost) {
        UUID controllerId = entry.getControllerId();
        String playerName = gameData.playerIdToName.get(controllerId);
        List<Card> deck = gameData.playerDecks.get(controllerId);
        StepKind seen = e.reveal() ? StepKind.REVEAL : StepKind.LOOK;
        entry.recordStep(seen, StepOutcome.NONE);
        if (e.restDestination() == LookDestination.GRAVEYARD) {
            entry.recordStep(StepKind.PUT_INTO_GRAVEYARD, StepOutcome.NONE);
        }
        if (e.restDestination() == LookDestination.EXILE || e.chosenDestination() == LibrarySearchDestination.EXILE
                || e.chosenDestination() == LibrarySearchDestination.EXILE_FACE_DOWN) {
            entry.recordStep(StepKind.EXILE, StepOutcome.NONE);
        }
        if (deck.isEmpty()) {
            gameLogService.append(gameData, GameLog.builder().card(entry.getCard())
                    .text(": " + playerName + "'s library is empty.").build());
            shuffleAfterEmptyLook(gameData, entry, e);
            return;
        }
        List<Card> topCards = List.copyOf(deck.subList(0, Math.min(lookCount, deck.size())));
        if (e.reveal()) {
            GameLog.Builder revealed = GameLog.builder().text(playerName + " reveals ");
            appendCardList(revealed, topCards);
            gameLogService.append(gameData, revealed.text(" from the top of their library with ")
                    .card(entry.getCard()).text(".").build());
        } else {
            gameLogService.append(gameData, GameLog.text(playerName + " looks at the top "
                    + (topCards.size() == 1 ? "card" : topCards.size() + " cards") + " of their library."));
        }
        List<UUID> cardIds = topCards.stream().map(Card::getId).toList();
        entry.recordStep(seen, StepOutcome.ofObjects(cardIds, List.of(controllerId), cardIds.stream()
                .map(cardId -> new MovedCard(cardId, cardId, Zone.LIBRARY, controllerId)).toList()));
        CardPredicate eligible = subjectResolutionService.bindCardSubjects(gameData, entry, e, e.choosePredicate());
        if (e.chooseManaValueAtMost() != null) {
            CardPredicate cheapEnough = new CardMaxManaValuePredicate(chooseManaValueAtMost);
            eligible = eligible == null ? cheapEnough : new CardAllOfPredicate(List.of(eligible, cheapEnough));
        }
        entry.spliceSequenceSteps(entry.getResolvingEffectIndex(),
                e.followingSteps(chooseCount, topCards.size(), eligible), false);
    }

    // A "then shuffle" still happens when there were no cards to look at (X of 0 or an empty library).
    private void shuffleAfterEmptyLook(GameData gameData, StackEntry entry, LookAtTopCardsEffect e) {
        if (e.restDestination() == LookDestination.SHUFFLE_INTO_LIBRARY) {
            LibraryShuffleHelper.shuffleLibrary(gameData, entry.getControllerId());
        }
    }

    /**
     * "Cloak two of them and put the rest on the bottom of your library in a random order": the cards are taken out of the
     * library, and {@code LibraryChoiceHandlerService} moves them as the choice is answered.
     */
    private void cloakChosen(GameData gameData, StackEntry entry, LookAtTopCardsEffect e, int lookCount,
                             int chooseCount) {
        LibraryRevealSupport.TopCardsResult result =
                libraryRevealSupport.takeTopCardsFromLibrary(gameData, entry, lookCount, true);
        if (result == null) {
            return;
        }
        UUID controllerId = result.controllerId();
        List<Card> topCards = result.topCards();
        // A card that can't enter face down from the library can't be cloaked.
        List<UUID> cardIds = topCards.stream()
                .filter(card -> !gameQueryService.isManifestBlockedFromZone(gameData, card, Zone.LIBRARY))
                .map(Card::getId).toList();
        if (cardIds.isEmpty()) {
            cardRevealService.showLookedAt(gameData, controllerId, topCards);
            Collections.shuffle(topCards);
            gameData.playerDecks.get(controllerId).addAll(topCards);
            gameLogService.append(gameData, GameLog.text(result.playerName()
                    + " finds no eligible cards. All cards are put on the bottom of their library in a random order."));
            return;
        }
        int count = Math.min(chooseCount, cardIds.size());
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.LibraryRevealChoice(controllerId, topCards,
                cardIds, count, count, "Choose exactly " + count
                + " cards to cloak. The rest go to the bottom of your library in a random order.",
                PendingInteraction.LibraryRevealChoice.OntoBattlefield.cloaking(e.restDestination())));
    }

    /** Appends {@code cards} to {@code builder} as comma-separated card segments. */
    private static void appendCardList(GameLog.Builder builder, List<Card> cards) {
        for (int i = 0; i < cards.size(); i++) {
            if (i > 0) {
                builder.text(", ");
            }
            builder.card(cards.get(i));
        }
    }
}
