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
import com.github.laxika.magicalvibes.service.aura.AuraAttachmentService;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import com.github.laxika.magicalvibes.service.library.LibraryShuffleHelper;
import java.util.List;
import java.util.UUID;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

/**
 * Looks at (or reveals) the top N cards of your library, chooses up to M of them (optionally filtered) for the chosen
 * destination and puts the rest to the rest destination ({@link LookAtTopCardsEffect}). It only looks here, and
 * {@link LookAtTopCardsEffect#followingSteps} do the rest, but for the looks that put cards from a list onto the
 * battlefield ({@link LookAtTopCardsEffect#movesTheCards}): those ask with a
 * {@link PendingInteraction.LibraryRevealChoice}, the cards out of the library meanwhile.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LookAtTopCardsEffectHandler implements NormalEffectHandlerBean {

    private final GameLogService gameLogService;
    private final LibraryRevealSupport libraryRevealSupport;
    private final AuraAttachmentService auraAttachmentService;
    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final AmountEvaluationService amountEvaluationService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    @Autowired
    @Lazy
    private GraveyardService graveyardService;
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
        int chooseTotalManaValueAtMost = e.chooseTotalManaValueAtMost() == null
                ? Integer.MAX_VALUE
                : Math.max(0, amountEvaluationService.evaluate(
                        gameData, e.chooseTotalManaValueAtMost(), ctx));

        // Nothing to look at (e.g. Shrine of Piercing Vision with no charge counters).
        if (lookCount <= 0) {
            shuffleAfterEmptyLook(gameData, entry, e);
            return;
        }

        if (e.movesTheCards(chooseCount)) {
            resolveMayPutOntoBattlefield(gameData, entry, e, lookCount, chooseCount,
                    chooseManaValueAtMost, chooseTotalManaValueAtMost);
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
     * "You may put any number of [matching cards] from among them onto the battlefield", chosen in a list: the cards are
     * taken out of the library, and {@code LibraryChoiceHandlerService} moves them as the choice is answered.
     */
    private void resolveMayPutOntoBattlefield(GameData gameData, StackEntry entry,
            LookAtTopCardsEffect e, int lookCount, int chooseCount, int chooseManaValueAtMost,
            int chooseTotalManaValueAtMost) {
        LibraryRevealSupport.TopCardsResult result =
                libraryRevealSupport.takeTopCardsFromLibrary(gameData, entry, lookCount, !e.reveal());
        if (result == null) {
            shuffleAfterEmptyLook(gameData, entry, e);
            return;
        }
        UUID controllerId = result.controllerId();
        List<Card> topCards = result.topCards();
        String playerName = result.playerName();

        if (e.reveal()) {
            GameLog.Builder revealBuilder = GameLog.builder().text(playerName + " reveals ");
            appendCardList(revealBuilder, topCards);
            revealBuilder.text(" from the top of their library with ").card(entry.getCard()).text(".");
            gameLogService.append(gameData, revealBuilder.build());
        }

        UUID sourceCardId = entry.getCard() != null ? entry.getCard().getId() : null;
        CardPredicate choosePredicate = subjectResolutionService.bindCardSubjects(gameData, entry, e,
                e.choosePredicate());
        List<Card> matchingCards = topCards.stream()
                .filter(card -> gameData.manaValueOf(card) <= chooseManaValueAtMost)
                .filter(card -> gameData.manaValueOf(card) <= chooseTotalManaValueAtMost)
                .filter(card -> predicateEvaluationService.matchesCardPredicate(
                        card, choosePredicate, sourceCardId, gameData, controllerId,
                        entry.getSourcePermanentId(), null, null, entry.getSourcePermanentSnapshot()))
                // An Aura that could enchant nothing can't be put onto the battlefield (CR 303.4g), so it can't be
                // chosen (CR 608.2d), unless it may go to the hand instead or is put face down.
                .filter(card -> e.cloakChosenPermanents() || e.selectedCardMayGoToHandIfBattlefieldDeclined()
                        || !auraAttachmentService.hasNothingToEnchant(gameData, card, controllerId))
                // Nor can a card that can't enter from where it is chosen (Grafdigger's Cage).
                .filter(card -> e.selectedCardMayGoToHandIfBattlefieldDeclined()
                        || !cantEnter(gameData, card, e))
                .toList();

        boolean randomBottom = e.restDestination() == LookDestination.BOTTOM_OF_LIBRARY_RANDOM;
        boolean remainingToExile = e.restDestination() == LookDestination.EXILE;
        if (e.exileBeforeChoosing()) {
            for (Card card : topCards) {
                gameData.addToExile(controllerId, card);
            }
        }
        boolean restToGraveyard = e.restDestination() == LookDestination.GRAVEYARD;
        boolean remainingToHand = e.restDestination() == LookDestination.HAND;
        boolean shuffleIntoLibrary = e.restDestination() == LookDestination.SHUFFLE_INTO_LIBRARY;

        if (matchingCards.isEmpty()) {
            if (e.recordChosenCount()) {
                entry.setEventValue(0);
            }
            if (remainingToHand) {
                for (Card card : topCards) {
                    gameData.addCardToHand(controllerId, card);
                }
            } else if (remainingToExile) {
                if (!e.exileBeforeChoosing()) {
                    for (Card card : topCards) {
                        gameData.addToExile(controllerId, card);
                    }
                }
            } else if (restToGraveyard) {
                for (Card card : topCards) {
                    graveyardService.addCardToGraveyard(gameData, controllerId, card);
                }
                gameLogService.append(gameData, GameLog.text(
                        playerName + " puts the revealed cards into their graveyard."));
            } else if (randomBottom) {
                bottomInRandomOrder(gameData, controllerId, playerName, topCards, e.reveal());
            } else if (shuffleIntoLibrary) {
                if (!e.reveal()) {
                    cardRevealService.showLookedAt(gameData, controllerId, topCards);
                }
                gameData.playerDecks.get(controllerId).addAll(topCards);
                LibraryShuffleHelper.shuffleLibrary(gameData, controllerId);
                gameLogService.append(gameData, GameLog.text(
                        playerName + " finds no eligible cards. The revealed cards are shuffled into their library."));
            } else {
                bottomInChosenOrder(gameData, controllerId, topCards, e.reveal());
            }
            return;
        }

        int maxCount = Math.min(chooseCount, matchingCards.size());
        int minCount = e.optional() ? 0 : maxCount;
        String prompt = minCount == 1 && maxCount == 1 && shuffleIntoLibrary
                ? "Choose a card to put onto the battlefield. The rest are shuffled into your library."
                : remainingToExile
                ? "Choose any number of eligible cards to put onto the battlefield. Exile the rest."
                : restToGraveyard
                ? "Choose any number of eligible cards to put onto the battlefield. The rest go into your graveyard."
                : remainingToHand
                ? "Choose any number of eligible cards to put onto the battlefield. The rest go into your hand."
                : e.cloakChosenPermanents()
                ? "Choose exactly " + minCount + " cards to cloak. The rest go to the bottom of your library in a random order."
                : randomBottom
                ? "Choose any number of eligible cards to put onto the battlefield. The rest go to the bottom of your library in a random order."
                : shuffleIntoLibrary
                ? "Choose any number of eligible cards to put onto the battlefield. The rest are shuffled into your library."
                : "Choose any number of eligible cards to put onto the battlefield. The rest go to the bottom of your library.";
        List<UUID> cardIds = matchingCards.stream().map(Card::getId).toList();
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.LibraryRevealChoice(
                controllerId, topCards, cardIds, minCount, maxCount, prompt,
                chooseTotalManaValueAtMost == Integer.MAX_VALUE ? null : chooseTotalManaValueAtMost, false, 0,
                new PendingInteraction.LibraryRevealChoice.OntoBattlefield(e.restDestination(),
                        e.chosenDestination() == LibrarySearchDestination.BATTLEFIELD_TAPPED,
                        remainingToHand || chooseCount > 1, e.recordChosenCount(), e.cloakChosenPermanents(), false,
                        e.selectedCardMayGoToHandIfBattlefieldDeclined(), e.battlefieldSelectionFollowUp(),
                        e.battlefieldEntryReplacement())));
    }

    /** Whether the looked-at card can't be put onto the battlefield, or cloaked, from the zone it is chosen in. */
    private boolean cantEnter(GameData gameData, Card card, LookAtTopCardsEffect effect) {
        Zone origin = effect.exileBeforeChoosing() ? Zone.EXILE : Zone.LIBRARY;
        return effect.cloakChosenPermanents()
                ? gameQueryService.isManifestBlockedFromZone(gameData, card, origin)
                : gameQueryService.isCardBlockedFromEnteringFromZone(gameData, card, origin);
    }

    /**
     * {@link LibraryRevealSupport#reorderRemainingToBottom}, showing {@code controllerId} the only card looked at, which
     * goes to the bottom without an order to choose, unless every player saw it {@code revealed}.
     */
    private void bottomInChosenOrder(GameData gameData, UUID controllerId, List<Card> cards, boolean revealed) {
        if (cards.size() == 1 && !revealed) {
            cardRevealService.showLookedAt(gameData, controllerId, cards);
        }
        libraryRevealSupport.reorderRemainingToBottom(gameData, controllerId, cards);
    }

    /** No eligible card was found: every looked-at card goes to the bottom in a random order. */
    private void bottomInRandomOrder(GameData gameData, UUID controllerId, String playerName,
            List<Card> topCards, boolean revealed) {
        if (!revealed) {
            cardRevealService.showLookedAt(gameData, controllerId, topCards);
        }
        java.util.Collections.shuffle(topCards);
        gameData.playerDecks.get(controllerId).addAll(topCards);
        gameLogService.append(gameData, GameLog.text(playerName
                + " finds no eligible cards. All cards are put on the bottom of their library in a random order."));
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
