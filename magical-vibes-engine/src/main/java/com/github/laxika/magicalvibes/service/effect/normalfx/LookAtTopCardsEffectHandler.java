package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.service.CardRevealService;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.LibrarySearchFollowUp;
import com.github.laxika.magicalvibes.model.LibrarySearchParams;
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
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.service.aura.AuraAttachmentService;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.exile.ExileService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import com.github.laxika.magicalvibes.service.library.LibraryShuffleHelper;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

/**
 * Look at (or reveal) the top N cards of your library, choose up to M of them (optionally
 * filtered) for the chosen destination, and put the rest to the rest destination. Handles
 * {@link LookAtTopCardsEffect}, the collapsed "look at top N, choose some" family. Each folded
 * subfamily keeps its original flow verbatim: the mandatory to-hand flows feed
 * {@link PendingInteraction.LibraryRevealChoice}, the optional ("may") single pick, the
 * battlefield destination and the put-one-on-top destination feed
 * {@link PendingInteraction.LibrarySearch}, and the optional multi pick feeds
 * {@link PendingInteraction.LibraryRevealChoice}.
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
    private final LifeSupport lifeSupport;
    private final SubjectResolutionService subjectResolutionService;
    private final ExileService exileService;
    private final CardRevealService cardRevealService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return LookAtTopCardsEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        LookAtTopCardsEffect e = (LookAtTopCardsEffect) effect;
        entry.recordStep(StepKind.CHOOSE, StepOutcome.NONE);
        entry.setRecordLibraryGraveyardCount(e.recordGraveyardCount());
        if (e.recordGraveyardCount()) {
            entry.setEventValue(0);
        }
        if (e.gainLifeEqualToGreatestPowerOfCardsPutIntoGraveyard()) {
            entry.setGainLifeEqualToGreatestPowerOfCardsPutIntoGraveyard(true);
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
        int chooseTotalManaValueAtMost = e.chooseTotalManaValueAtMost() == null
                ? Integer.MAX_VALUE
                : Math.max(0, amountEvaluationService.evaluate(
                        gameData, e.chooseTotalManaValueAtMost(), ctx));

        // Nothing to look at (e.g. Shrine of Piercing Vision with no charge counters).
        if (lookCount <= 0) {
            shuffleAfterEmptyLook(gameData, entry, e);
            return;
        }

        if (e.chosenDestination() == LibrarySearchDestination.BATTLEFIELD
                || e.chosenDestination() == LibrarySearchDestination.BATTLEFIELD_TAPPED) {
            resolveMayPutOntoBattlefield(gameData, entry, e, lookCount, chooseCount,
                    chooseManaValueAtMost, chooseTotalManaValueAtMost);
        } else if (e.chosenDestination() == LibrarySearchDestination.TOP_OF_LIBRARY) {
            if (e.optional() && e.restDestination() == LookDestination.GRAVEYARD) {
                resolveMayPutOnTopRestToGraveyard(gameData, entry, lookCount, chooseCount);
            } else if (e.optional() && e.restDestination() == LookDestination.BOTTOM_OF_LIBRARY
                    && e.choosePredicate() != null && chooseCount > 1) {
                resolveMayPutAnyNumberOnTopRestOnBottom(
                        gameData, entry, e, lookCount, chooseCount);
            } else {
                resolvePutOneOnTop(gameData, entry, e, lookCount);
            }
        } else if (e.chosenDestination() == LibrarySearchDestination.GRAVEYARD
                && e.restDestination() == LookDestination.TOP_OF_LIBRARY) {
            resolveOneToGraveyardRestOnTop(gameData, entry, lookCount);
        } else if (e.chosenDestination()
                == LibrarySearchDestination.EXILE_FACE_DOWN_AND_MAY_CAST_OR_PUT_INTO_HAND) {
            resolveOneToExileFaceDownRestToBottomRandomAndMayCast(
                    gameData, entry, lookCount, chooseManaValueAtMost);
        } else if (e.chosenDestination() == LibrarySearchDestination.EXILE
                || e.chosenDestination() == LibrarySearchDestination.EXILE_FACE_DOWN) {
            resolveOneToExile(gameData, entry, e, lookCount);
        } else if (e.optional()) {
            resolveMayRevealToHand(gameData, entry, e, lookCount, chooseCount, chooseManaValueAtMost);
        } else if (e.restDestination() == LookDestination.GRAVEYARD) {
            resolveRestToGraveyard(gameData, entry, e, lookCount, chooseCount);
        } else if (e.restDestination() == LookDestination.TOP_OF_LIBRARY) {
            resolveRestOnTop(gameData, entry, lookCount);
        } else if (e.restDestination() == LookDestination.EXILE) {
            resolveRestToExile(gameData, entry, e, lookCount, chooseCount);
        } else if (e.restDestination() == LookDestination.BOTTOM_OF_LIBRARY_RANDOM) {
            resolveRestToBottom(gameData, entry, e, lookCount, chooseCount, true);
        } else {
            resolveRestToBottom(gameData, entry, e, lookCount, chooseCount, false);
        }
    }

    // A "then shuffle" still happens when there were no cards to look at (X of 0 or an empty library).
    private void shuffleAfterEmptyLook(GameData gameData, StackEntry entry, LookAtTopCardsEffect e) {
        if (e.restDestination() == LookDestination.SHUFFLE_INTO_LIBRARY) {
            LibraryShuffleHelper.shuffleLibrary(gameData, entry.getControllerId());
        }
    }

    // you may put matching card(s) onto the battlefield, rest to the effect's destination
    // (Mayael the Anima / Mitotic Manipulation: one card via LibrarySearch;
    //  Nissa, Genesis Mage −10: any number via LibraryRevealChoice + random bottom)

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
        boolean anyNumber = chooseCount > 1 || randomBottom || shuffleIntoLibrary || remainingToHand;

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

        if (!anyNumber) {
            if (restToGraveyard) {
                String prompt = "Choose a card to put onto the battlefield. The rest go into your graveyard.";
                interactionHandlerRegistry.begin(gameData, new PendingInteraction.LibrarySearch(
                        LibrarySearchParams.builder(controllerId, matchingCards)
                                .reveals(true)
                                .canFailToFind(e.optional())
                                .sourceCards(new ArrayList<>(topCards))
                        .restToGraveyard(true)
                        .shuffleAfterSelection(false)
                        .prompt(prompt)
                        .destination(e.chosenDestination())
                        .grantHaste(e.grantHaste())
                        .returnToHandAtEndStep(e.returnToHandAtEndStep() || e.returnToHandAtNextEndStep())
                        .returnToHandAtControllerEndStepId(e.returnToHandAtEndStep() ? controllerId : null)
                        .enterWithCounters(e.battlefieldEntryReplacement())
                        .build(),
                        prompt,
                        e.optional()));
                return;
            }
            interactionHandlerRegistry.begin(gameData, new PendingInteraction.LibrarySearch(
                    LibrarySearchParams.builder(controllerId, matchingCards)
                            .canFailToFind(true)
                            .sourceCards(topCards)
                            .reorderRemainingToBottom(!restToGraveyard && !remainingToExile)
                            .restToGraveyard(restToGraveyard)
                    .restToExile(remainingToExile)
                    .shuffleAfterSelection(false)
                    .prompt("You may put one of these cards onto the battlefield.")
                    .grantHaste(e.grantHaste())
                    .returnToHandAtEndStep(e.returnToHandAtEndStep() || e.returnToHandAtNextEndStep())
                    .returnToHandAtControllerEndStepId(e.returnToHandAtEndStep() ? controllerId : null)
                    .enterWithCounters(e.battlefieldEntryReplacement())
                    .destination(e.chosenDestination())
                    .build(),
                    "You may put one of these cards onto the battlefield.",
                    true));
            return;
        }

        int maxCount = Math.min(chooseCount, matchingCards.size());
        int minCount = e.exactChooseCount() ? maxCount : 0;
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
                controllerId, topCards, cardIds, restToGraveyard, false,
                !restToGraveyard && !randomBottom && !remainingToExile && !shuffleIntoLibrary,
                randomBottom, remainingToExile, 0, null,
                maxCount, prompt, e.chosenDestination() == LibrarySearchDestination.BATTLEFIELD_TAPPED,
                minCount, e.gainLifeEqualToChosenCardManaValue(), false,
                e.recordChosenCount(), e.cloakChosenPermanents(), false,
                e.battlefieldSelectionFollowUp(), false, remainingToHand || chooseCount > 1, false,
                e.selectedCardMayGoToHandIfBattlefieldDeclined(), e.battlefieldEntryReplacement(), remainingToHand,
                chooseTotalManaValueAtMost == Integer.MAX_VALUE ? null : chooseTotalManaValueAtMost));
    }

    /** Whether the looked-at card can't be put onto the battlefield, or cloaked, from the zone it is chosen in. */
    private boolean cantEnter(GameData gameData, Card card, LookAtTopCardsEffect effect) {
        Zone origin = effect.exileBeforeChoosing() ? Zone.EXILE : Zone.LIBRARY;
        return effect.cloakChosenPermanents()
                ? gameQueryService.isManifestBlockedFromZone(gameData, card, origin)
                : gameQueryService.isCardBlockedFromEnteringFromZone(gameData, card, origin);
    }

    // ===== put one of the looked-at cards on top, rest on the bottom (Cream of the Crop) =====

    private void resolvePutOneOnTop(GameData gameData, StackEntry entry, LookAtTopCardsEffect e, int lookCount) {
        LibraryRevealSupport.TopCardsResult result =
                libraryRevealSupport.takeTopCardsFromLibrary(gameData, entry, lookCount, true);
        if (result == null) return;
        UUID controllerId = result.controllerId();
        List<Card> topCards = result.topCards();
        String playerName = result.playerName();

        if (topCards.size() == 1 && !e.optional()) {
            // Only one card looked at — it goes back on top, nothing to put on the bottom.
            cardRevealService.showLookedAt(gameData, controllerId, topCards);
            gameData.playerDecks.get(controllerId).addFirst(topCards.getFirst());
            gameLogService.append(gameData, GameLog.text(playerName + " puts a card on top of their library."));
            return;
        }

        List<Card> matchingCards = e.choosePredicate() == null
                ? topCards
                : filterEligibleCards(topCards, e.choosePredicate(), e, entry, gameData, controllerId);
        if (matchingCards.isEmpty()) {
            if (e.restDestination() == LookDestination.BOTTOM_OF_LIBRARY_RANDOM) {
                bottomInRandomOrder(gameData, controllerId, playerName, topCards, e.reveal());
            } else {
                bottomInChosenOrder(gameData, controllerId, topCards, e.reveal());
            }
            return;
        }

        List<Card> sourceCards = new ArrayList<>(topCards);
        boolean randomBottom = e.restDestination() == LookDestination.BOTTOM_OF_LIBRARY_RANDOM;
        String prompt = randomBottom
                ? e.reveal()
                ? "You may reveal a matching card from among them and put it on top of your library. "
                + "The rest go to the bottom of your library in a random order."
                : "You may put one of those cards on top of your library. "
                + "The rest go to the bottom of your library in a random order."
                : e.optional() && e.choosePredicate() != null
                ? "You may reveal a matching card from among them and put it on top of your library. "
                + "The rest go to the bottom of your library in any order."
                : "Put one card on top of your library. The rest go to the bottom of your library.";
        LibrarySearchParams.Builder params = LibrarySearchParams.builder(controllerId, matchingCards)
                .canFailToFind(e.optional())
                .reveals((randomBottom && e.reveal()) || (e.optional() && e.choosePredicate() != null))
                .sourceCards(sourceCards)
                .reorderRemainingToBottom(true)
                .shuffleAfterSelection(false)
                .prompt(prompt)
                .destination(LibrarySearchDestination.TOP_OF_LIBRARY);
        if (randomBottom) {
            params.followUp(LibrarySearchFollowUp.forBoundedPick(
                    LibrarySearchFollowUp.SecondBoundedPick.terminal(true)));
        }
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.LibrarySearch(
                params.build(), prompt, e.optional()));
    }

    private void resolveMayPutOnTopRestToGraveyard(
            GameData gameData, StackEntry entry, int lookCount, int chooseCount) {
        LibraryRevealSupport.TopCardsResult result =
                libraryRevealSupport.takeTopCardsFromLibrary(gameData, entry, lookCount, true);
        if (result == null) return;

        int maxCount = Math.min(chooseCount, result.topCards().size());
        String prompt = maxCount == 1
                ? "You may put one card on top of your library. The rest go into your graveyard."
                : "You may put up to " + maxCount
                        + " cards on top of your library. The rest go into your graveyard.";
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.LibrarySearch(
                LibrarySearchParams.builder(result.controllerId(), result.topCards())
                        .canFailToFind(true)
                        .remainingCount(maxCount)
                        .sourceCards(new ArrayList<>(result.topCards()))
                        .restToGraveyard(true)
                        .shuffleAfterSelection(false)
                        .prompt(prompt)
                        .destination(LibrarySearchDestination.TOP_OF_LIBRARY)
                        .build(),
                prompt,
                true));
    }

    private void resolveMayPutAnyNumberOnTopRestOnBottom(
            GameData gameData, StackEntry entry, LookAtTopCardsEffect effect,
            int lookCount, int chooseCount) {
        LibraryRevealSupport.TopCardsResult result =
                libraryRevealSupport.takeTopCardsFromLibrary(gameData, entry, lookCount, true);
        if (result == null) {
            return;
        }

        List<Card> matchingCards = filterEligibleCards(result.topCards(), effect.choosePredicate(),
                effect, entry, gameData, result.controllerId());
        if (matchingCards.isEmpty()) {
            interactionHandlerRegistry.begin(gameData, new PendingInteraction.LibraryReorder(
                    result.controllerId(), result.topCards(), true, result.controllerId(),
                    "Put these cards on the bottom of your library in any order.", List.of()));
            return;
        }

        int maxCount = Math.min(chooseCount, matchingCards.size());
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.LibraryRevealChoice(
                result.controllerId(), result.topCards(),
                matchingCards.stream().map(Card::getId).toList(), maxCount,
                "You may reveal any number of matching cards from among them and put them on top of your library. "
                        + "Put the rest on the bottom in any order.", true));
    }

    private void resolveOneToGraveyardRestOnTop(GameData gameData, StackEntry entry, int lookCount) {
        LibraryRevealSupport.TopCardsResult result =
                libraryRevealSupport.takeTopCardsFromLibrary(gameData, entry, lookCount, true);
        if (result == null) return;

        String prompt = "Put one card into your graveyard. Put the rest back on top of your library.";
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.LibrarySearch(
                LibrarySearchParams.builder(result.controllerId(), result.topCards())
                        .sourceCards(new ArrayList<>(result.topCards()))
                        .reorderRemainingToTop(true)
                        .shuffleAfterSelection(false)
                        .prompt(prompt)
                        .destination(LibrarySearchDestination.GRAVEYARD)
                        .build(),
                prompt,
                false));
    }

    private void resolveOneToExileFaceDownRestToBottomRandomAndMayCast(
            GameData gameData, StackEntry entry, int lookCount, int maxManaValue) {
        LibraryRevealSupport.TopCardsResult result =
                libraryRevealSupport.takeTopCardsFromLibrary(gameData, entry, lookCount, true);
        if (result == null) return;

        String prompt = "Exile one card face down. You may cast it without paying its mana cost "
                + "if it's an instant spell with mana value " + maxManaValue
                + " or less. Put the rest on the bottom of your library in a random order.";
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.LibrarySearch(
                LibrarySearchParams.builder(result.controllerId(), result.topCards())
                        .sourceCards(new ArrayList<>(result.topCards()))
                        .reorderRemainingToBottom(true)
                        .shuffleAfterSelection(false)
                        .prompt(prompt)
                        .destination(LibrarySearchDestination.EXILE_FACE_DOWN_AND_MAY_CAST_OR_PUT_INTO_HAND)
                        .filterCardTypes(Set.of(CardType.INSTANT))
                        .mayCastManaValueAtMost(maxManaValue)
                        .build(),
                prompt,
                false));
    }

    /**
     * One (matching) looked-at card exiled straight from among them, face up or face down ({@code EXILE_FACE_DOWN}: its
     * exiler may go on looking at it, CR 406.3), the rest into the hand (Make Your Own Luck) or on the bottom of the
     * library in a random order (Nahiri's Warcrafting, Florian, Voldaren Scion) or in any order (The Dragon-Kami
     * Reborn). The exile is the {@link StepKind#EXILE} step, begun as nothing and recorded as the pick is answered, so a
     * later step reads the card as {@code Subjects.cardsThisWay(StepKind.EXILE)} ("you may play the exiled card this
     * turn", "it becomes plotted", "with a hatching counter on it"). With no card to exile, every looked-at card goes
     * to the rest's destination; a face-down exile that must take the only looked-at card takes it unasked.
     */
    private void resolveOneToExile(GameData gameData, StackEntry entry, LookAtTopCardsEffect e, int lookCount) {
        entry.recordStep(StepKind.EXILE, StepOutcome.NONE);
        boolean faceDown = e.chosenDestination() == LibrarySearchDestination.EXILE_FACE_DOWN;
        LibraryRevealSupport.TopCardsResult result =
                libraryRevealSupport.takeTopCardsFromLibrary(gameData, entry, lookCount, true);
        if (result == null) {
            return;
        }
        UUID controllerId = result.controllerId();
        List<Card> topCards = result.topCards();
        boolean restToHand = e.restDestination() == LookDestination.HAND;
        boolean randomBottom = e.restDestination() == LookDestination.BOTTOM_OF_LIBRARY_RANDOM;

        List<Card> matchingCards = e.choosePredicate() == null ? topCards
                : filterEligibleCards(topCards, e.choosePredicate(), e, entry, gameData, controllerId);
        if (matchingCards.isEmpty()) {
            if (restToHand) {
                topCards.forEach(card -> gameData.addCardToHand(controllerId, card));
                gameLogService.append(gameData, GameLog.text(result.playerName() + " puts the cards into their hand."));
            } else if (randomBottom) {
                bottomInRandomOrder(gameData, controllerId, result.playerName(), topCards, e.reveal());
            } else {
                bottomInChosenOrder(gameData, controllerId, topCards, e.reveal());
            }
            return;
        }
        if (faceDown && !e.optional() && topCards.size() == 1) {
            Card card = topCards.getFirst();
            exileService.exileCardFaceDown(gameData, controllerId, card, null, controllerId);
            gameData.grantExileLookPermission(card.getId(), controllerId);
            entry.addToStep(StepKind.EXILE, StepOutcome.ofObjects(List.of(card.getId()), List.of(controllerId)));
            gameLogService.append(gameData, GameLog.text(result.playerName() + " exiles a card face down."));
            return;
        }

        String description = e.choosePredicate() == null ? "card"
                : CardPredicateUtils.describeFilter(e.choosePredicate());
        String prompt = (e.optional() ? "You may exile a " : "Exile a ") + description + " from among them"
                + (faceDown ? " face down. " : ". ")
                + (restToHand ? "Put the rest into your hand."
                : randomBottom ? "Put the rest on the bottom of your library in a random order."
                : "Put the rest on the bottom of your library in any order.");
        LibrarySearchParams.Builder params = LibrarySearchParams.builder(controllerId, matchingCards)
                .canFailToFind(e.optional())
                .sourceCards(new ArrayList<>(topCards))
                .restToHand(restToHand)
                .reorderRemainingToBottom(!restToHand)
                .shuffleAfterSelection(false)
                .prompt(prompt)
                .destination(e.chosenDestination());
        if (randomBottom) {
            params.followUp(LibrarySearchFollowUp.forBoundedPick(
                    LibrarySearchFollowUp.SecondBoundedPick.terminal(true)));
        }
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.LibrarySearch(
                params.build(), prompt, e.optional()));
    }

    /**
     * One looked-at card into hand, the rest back on top of the library in an order the player
     * chooses (Diabolic Vision). The pick and the reorder both run through the
     * {@code LibrarySearch} flow, which puts the leftovers back on top when
     * {@code reorderRemainingToTop} is set.
     */
    private void resolveRestOnTop(GameData gameData, StackEntry entry, int lookCount) {
        LibraryRevealSupport.TopCardsResult result =
                libraryRevealSupport.takeTopCardsFromLibrary(gameData, entry, lookCount, true);
        if (result == null) return;
        UUID controllerId = result.controllerId();
        List<Card> topCards = result.topCards();
        String playerName = result.playerName();

        // A single looked-at card leaves nothing to put back on top.
        if (topCards.size() == 1) {
            recordChosenIntoHand(entry, controllerId, topCards);
            gameData.addCardToHand(controllerId, topCards.getFirst());
            gameLogService.append(gameData, GameLog.text(
                    playerName + " looks at the top card of their library and puts it into their hand."));
            return;
        }

        String prompt = "Put one of these cards into your hand. The rest go back on top of your "
                + "library in any order.";
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.LibrarySearch(
                LibrarySearchParams.builder(controllerId, topCards)
                        .sourceCards(new ArrayList<>(topCards))
                        .reorderRemainingToTop(true)
                        .shuffleAfterSelection(false)
                        .prompt(prompt)
                        .destination(LibrarySearchDestination.HAND)
                        .recordsChoice(true)
                        .build(),
                prompt,
                false));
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

    private void putOnBottomInRandomOrder(GameData gameData, UUID controllerId, String playerName,
            List<Card> topCards, boolean revealed) {
        if (!revealed) {
            cardRevealService.showLookedAt(gameData, controllerId, topCards);
        }
        java.util.Collections.shuffle(topCards);
        gameData.playerDecks.get(controllerId).addAll(topCards);
        gameLogService.append(gameData, GameLog.text(playerName
                + " puts all looked-at cards on the bottom of their library in a random order."));
    }

    private void resolveMayRevealToHand(GameData gameData, StackEntry entry,
            LookAtTopCardsEffect e, int lookCount, int chooseCount, int chooseManaValueAtMost) {
        LibraryRevealSupport.TopCardsResult result =
                libraryRevealSupport.takeTopCardsFromLibrary(gameData, entry, lookCount, false);
        if (result == null) {
            if (e.recordChosenCount()) {
                entry.setEventValue(0);
            }
            return;
        }
        UUID controllerId = result.controllerId();
        List<Card> topCards = result.topCards();
        String playerName = result.playerName();
        boolean toGraveyard = e.restDestination() == LookDestination.GRAVEYARD;
        boolean randomBottom = e.restDestination() == LookDestination.BOTTOM_OF_LIBRARY_RANDOM;

        if (e.reveal()) {
            GameLog.Builder revealBuilder = GameLog.builder().text(playerName + " reveals ");
            appendCardList(revealBuilder, topCards);
            revealBuilder.text(" from the top of their library with ").card(entry.getCard()).text(".");
            gameLogService.append(gameData, revealBuilder.build());
        } else {
            gameLogService.append(gameData, GameLog.text(playerName + " looks at the top "
                    + LibraryRevealSupport.pluralCards(topCards.size()) + " of their library."));
        }

        List<Card> matchingCards = filterEligibleCards(topCards, e.choosePredicate(),
                e, entry, gameData, controllerId).stream()
                .filter(card -> gameData.manaValueOf(card) <= chooseManaValueAtMost)
                .toList();
        if (matchingCards.isEmpty()) {
            if (e.recordChosenCount()) {
                entry.setEventValue(0);
            }
            if (toGraveyard) {
                List<Card> entered = graveyardService.addCardsFromLibraryToGraveyard(gameData, controllerId, topCards);
                if (e.recordGraveyardCount()) {
                    entry.setEventValue(entered.size());
                }
                GameLog.Builder restBuilder = GameLog.builder().text(playerName + " puts ");
                appendCardList(restBuilder, topCards);
                restBuilder.text(" into their graveyard.");
                gameLogService.append(gameData, restBuilder.build());
            } else if (randomBottom) {
                bottomInRandomOrder(gameData, controllerId, playerName, topCards, e.reveal());
            } else {
                bottomInChosenOrder(gameData, controllerId, topCards, e.reveal());
            }
            return;
        }

        if (chooseCount <= 0) {
            if (e.recordChosenCount()) {
                entry.setEventValue(0);
            }
            if (randomBottom) {
                putOnBottomInRandomOrder(gameData, controllerId, playerName, topCards, e.reveal());
            } else {
                bottomInChosenOrder(gameData, controllerId, topCards, e.reveal());
            }
            return;
        }

        String description = CardPredicateUtils.describeFilter(e.choosePredicate());
        if (chooseCount > 1 || randomBottom || e.orderedBottomViaRevealChoice()) {
            List<UUID> cardIds = matchingCards.stream().map(Card::getId).toList();
            int max = Math.min(chooseCount, matchingCards.size());
            if (e.payLifePerSelectedCard() > 0) {
                int affordable = gameQueryService.canPlayerLoseLife(gameData, controllerId)
                        ? gameData.getLife(controllerId) / e.payLifePerSelectedCard()
                        : 0;
                max = Math.min(max, affordable);
                if (max == 0) {
                    if (e.recordChosenCount()) {
                        entry.setEventValue(0);
                    }
                    for (Card card : topCards) {
                        graveyardService.addCardToGraveyard(gameData, controllerId, card, Zone.LIBRARY);
                    }
                    gameLogService.append(gameData, GameLog.text(playerName
                            + " cannot pay for any of the revealed cards, so they are put into the graveyard."));
                    return;
                }
            }
            String revealPrompt;
            if (max == 1) {
                revealPrompt = e.payLifePerSelectedCard() > 0
                        ? "You may put a card into your hand by paying "
                                + e.payLifePerSelectedCard() + " life."
                        : e.reveal()
                        ? "You may put a " + description + " from among them into your hand."
                        : "You may reveal a " + description + " from among them and put it into your hand.";
            } else {
                revealPrompt = e.payLifePerSelectedCard() > 0
                        ? "You may put up to " + max + " cards into your hand by paying "
                                + e.payLifePerSelectedCard() + " life for each."
                        : e.reveal()
                        ? (chooseCount >= Integer.MAX_VALUE
                                ? "You may put any number of " + description + "s into your hand."
                                : "You may put up to " + max + " " + description + "s into your hand.")
                        : (chooseCount >= Integer.MAX_VALUE
                                ? "You may reveal any number of " + description + "s and put them into your hand."
                                : "You may reveal up to " + max + " " + description + "s and put them into your hand.");
            }
            interactionHandlerRegistry.begin(gameData, new PendingInteraction.LibraryRevealChoice(
                    controllerId, topCards, cardIds, toGraveyard, true,
                    !toGraveyard && !randomBottom, randomBottom, false,
                    e.payLifePerSelectedCard() > 0
                            ? e.payLifePerSelectedCard() : e.loseLifePerSelectedCard(),
                    null, max, revealPrompt, false, 0, false, true, e.recordChosenCount(),
                    false, e.payLifePerSelectedCard() > 0, null, false, false));
            return;
        }

        String prompt = e.reveal()
                ? "You may put a " + description + " from among them into your hand."
                : "You may reveal a " + description + " from among them and put it into your hand.";
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.LibrarySearch(
                LibrarySearchParams.builder(controllerId, matchingCards)
                        .reveals(true)
                        .canFailToFind(true)
                        .sourceCards(topCards)
                        .reorderRemainingToBottom(!toGraveyard)
                        .restToGraveyard(toGraveyard)
                        .shuffleAfterSelection(false)
                        .prompt(prompt)
                        .recordsChoice(true)
                        .build(),
                prompt,
                true));
    }

    // ===== exile the rest (Browse) =====

    private void resolveRestToExile(GameData gameData, StackEntry entry, LookAtTopCardsEffect e,
            int lookCount, int chooseCount) {
        LibraryRevealSupport.TopCardsResult result =
                libraryRevealSupport.takeTopCardsFromLibrary(gameData, entry, lookCount, !e.reveal());
        if (result == null) return;

        UUID controllerId = result.controllerId();
        List<Card> topCards = result.topCards();
        String playerName = result.playerName();

        if (e.reveal()) {
            GameLog.Builder revealBuilder = GameLog.builder().text(playerName + " reveals ");
            appendCardList(revealBuilder, topCards);
            revealBuilder.text(" from the top of their library with ").card(entry.getCard()).text(".");
            gameLogService.append(gameData, revealBuilder.build());
        }

        if (chooseCount == 0) {
            for (Card card : topCards) {
                gameData.addToExile(controllerId, card);
            }
            return;
        }

        // Not enough cards to choose from: they simply go to hand, nothing exiled.
        if (topCards.size() <= chooseCount) {
            recordChosenIntoHand(entry, controllerId, topCards);
            for (Card card : topCards) {
                gameData.addCardToHand(controllerId, card);
            }
            if (!topCards.isEmpty()) {
                gameLogService.append(gameData, GameLog.text(playerName + " puts " + topCards.size()
                        + " card(s) into their hand."));
            }
            return;
        }

        String handWord = chooseCount == 1 ? "one" : String.valueOf(chooseCount);
        List<UUID> cardIds = topCards.stream().map(Card::getId).toList();
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.LibraryRevealChoice(
                controllerId, topCards, cardIds,
                false, true, false, false, true, 0, null, chooseCount,
                "Look at the top " + topCards.size() + " cards of your library. Put " + handWord
                        + " into your hand and exile the rest.",
                false, Math.min(chooseCount, topCards.size()), false).recordingChoice());
    }

    // ===== rest on the bottom of the library (Stress Dream / Shrine / Jar of Eyeballs;
    //       Memory Deluge when randomRemaining) =====

    private void resolveRestToBottom(GameData gameData, StackEntry entry, LookAtTopCardsEffect e,
            int lookCount, int chooseCount, boolean randomRemaining) {
        LibraryRevealSupport.TopCardsResult result =
                libraryRevealSupport.takeTopCardsFromLibrary(gameData, entry, lookCount, true);
        if (result == null) {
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

        if (e.choosePredicate() != null) {
            resolveRestToBottomFiltered(gameData, entry, controllerId, topCards, playerName, e,
                    chooseCount, randomRemaining);
            return;
        }

        // Not enough cards to choose from: they simply go to hand, nothing on bottom.
        if (topCards.size() <= chooseCount) {
            recordChosenIntoHand(entry, controllerId, topCards);
            for (Card card : topCards) {
                gameData.addCardToHand(controllerId, card);
            }
            if (!topCards.isEmpty()) {
                if (e.reveal()) {
                    GameLog.Builder builder = GameLog.builder().text(playerName + " puts ");
                    appendCardList(builder, topCards);
                    builder.text(" into their hand.");
                    gameLogService.append(gameData, builder.build());
                } else {
                    gameLogService.append(gameData, GameLog.text(playerName + " puts " + topCards.size()
                            + " card(s) into their hand."));
                }
            }
            return;
        }

        String handWord = chooseCount == 1 ? "one" : String.valueOf(chooseCount);
        String restPhrase = randomRemaining
                ? "the rest on the bottom of your library in a random order."
                : "the rest on the bottom of your library.";
        List<UUID> cardIds = topCards.stream().map(Card::getId).toList();
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.LibraryRevealChoice(
                controllerId, topCards, cardIds,
                false, true, !randomRemaining, randomRemaining, false, 0, null, chooseCount,
                "Look at the top " + topCards.size() + " cards of your library. Put " + handWord
                        + " into your hand and " + restPhrase,
                false, e.optional() ? 0 : Math.min(chooseCount, topCards.size()), false)
                .withRevealSelected(e.reveal()).recordingChoice());
    }

    /**
     * Bottom-of-library variant restricted by {@code choosePredicate}: only matching cards are
     * eligible for hand, everything else goes to the bottom. With {@code chooseCount} at least the
     * number of eligible cards this is choice-free — every matching card auto-moves to hand
     * (Lair Delve).
     */
    private void resolveRestToBottomFiltered(GameData gameData, StackEntry entry, UUID controllerId,
            List<Card> topCards, String playerName, LookAtTopCardsEffect e, int chooseCount,
            boolean randomRemaining) {
        List<Card> eligibleCards = filterEligibleCards(topCards, e.choosePredicate(),
                e, entry, gameData, controllerId);

        if (eligibleCards.isEmpty()) {
            if (randomRemaining) {
                if (!e.reveal()) {
                    cardRevealService.showLookedAt(gameData, controllerId, topCards);
                }
                java.util.Collections.shuffle(topCards);
                gameData.playerDecks.get(controllerId).addAll(topCards);
                gameLogService.append(gameData, GameLog.text(playerName
                        + " puts the rest on the bottom of their library in a random order."));
            } else {
                bottomInChosenOrder(gameData, controllerId, topCards, e.reveal());
            }
            return;
        }

        if (eligibleCards.size() > chooseCount) {
            List<UUID> cardIds = eligibleCards.stream().map(Card::getId).toList();
            String handWord = chooseCount == 1 ? "one" : String.valueOf(chooseCount);
            String restPhrase = randomRemaining
                    ? "the rest on the bottom of your library in a random order."
                    : "the rest on the bottom of your library.";
            interactionHandlerRegistry.begin(gameData, new PendingInteraction.LibraryRevealChoice(
                    controllerId, topCards, cardIds,
                    false, true, !randomRemaining, randomRemaining, false, 0, null, chooseCount,
                    "Put " + handWord + " " + CardPredicateUtils.describeFilter(e.choosePredicate())
                            + " into your hand and " + restPhrase,
                    false, e.optional() ? 0 : Math.min(chooseCount, eligibleCards.size()), false)
                    .recordingChoice());
            return;
        }

        recordChosenIntoHand(entry, controllerId, eligibleCards);
        for (Card card : eligibleCards) {
            gameData.addCardToHand(controllerId, card);
        }
        if (!eligibleCards.isEmpty()) {
            GameLog.Builder handBuilder = GameLog.builder().text(playerName + " puts ");
            appendCardList(handBuilder, eligibleCards);
            handBuilder.text(" into their hand.");
            gameLogService.append(gameData, handBuilder.build());
        }

        List<Card> remainingCards = new ArrayList<>(topCards);
        remainingCards.removeAll(eligibleCards);
        if (!remainingCards.isEmpty()) {
            if (randomRemaining) {
                if (!e.reveal()) {
                    cardRevealService.showLookedAt(gameData, controllerId, remainingCards);
                }
                java.util.Collections.shuffle(remainingCards);
                gameData.playerDecks.get(controllerId).addAll(remainingCards);
                gameLogService.append(gameData, GameLog.text(playerName
                        + " puts the rest on the bottom of their library in a random order."));
            } else {
                bottomInChosenOrder(gameData, controllerId, remainingCards, e.reveal());
            }
        }
    }

    // ===== rest into the graveyard (Forbidden Alchemy / Dark Bargain / Tower Geist / Tracker's) =====

    private void resolveRestToGraveyard(GameData gameData, StackEntry entry, LookAtTopCardsEffect e,
            int lookCount, int chooseCount) {
        LibraryRevealSupport.TopCardsResult result = libraryRevealSupport.takeTopCardsFromLibrary(gameData, entry, lookCount);
        if (result == null) return;
        UUID controllerId = result.controllerId();
        List<Card> topCards = result.topCards();
        String playerName = result.playerName();
        String cardName = FaceDownVisibility.ref(gameData, entry).renderPublic();
        int count = topCards.size();
        int toHandCount = chooseCount;
        CardPredicate handChoicePredicate = e.choosePredicate();

        if (e.reveal()) {
            GameLog.Builder revealBuilder = GameLog.builder().text(playerName + " reveals ");
            appendCardList(revealBuilder, topCards);
            revealBuilder.text(" from the top of their library with ").card(entry.getCard()).text(".");
            gameLogService.append(gameData, revealBuilder.build());
        }

        if (handChoicePredicate == null) {
            resolveWithoutPredicate(gameData, entry, controllerId, topCards, playerName, count, toHandCount,
                    e);
            return;
        }

        List<Card> eligibleCards = filterEligibleCards(topCards, handChoicePredicate,
                e, entry, gameData, controllerId);

        if (eligibleCards.isEmpty()) {
            List<Card> entered = graveyardService.addCardsFromLibraryToGraveyard(gameData, controllerId, topCards);
            gainLifeForGreatestPowerOfGraveyardCards(gameData, entry, entered);
            GameLog.Builder restBuilder = GameLog.builder().text(playerName + " puts ");
            appendCardList(restBuilder, topCards);
            restBuilder.text(" into their graveyard.");
            gameLogService.append(gameData, restBuilder.build());
            log.info("Game {} - {} resolving {} — 0 eligible, {} to graveyard",
                    gameData.id, playerName, cardName, topCards.size());
            return;
        }

        if (eligibleCards.size() <= toHandCount) {
            recordChosenIntoHand(entry, controllerId, eligibleCards);
            for (Card card : eligibleCards) {
                gameData.addCardToHand(controllerId, card);
            }
            if (e.gainLifeEqualToChosenCardManaValue() && !eligibleCards.isEmpty()) {
                gainLifeForChosenCard(gameData, entry, eligibleCards.getFirst());
            }
            List<Card> remainingCards = new ArrayList<>(topCards);
            remainingCards.removeAll(eligibleCards);
            List<Card> entered = graveyardService.addCardsFromLibraryToGraveyard(gameData, controllerId, remainingCards);
            gainLifeForGreatestPowerOfGraveyardCards(gameData, entry, entered);

            GameLog.Builder handBuilder = GameLog.builder().text(playerName + " puts ");
            appendCardList(handBuilder, eligibleCards);
            handBuilder.text(" into their hand.");
            gameLogService.append(gameData, handBuilder.build());
            if (!remainingCards.isEmpty()) {
                GameLog.Builder restBuilder = GameLog.builder().text(playerName + " puts ");
                appendCardList(restBuilder, remainingCards);
                restBuilder.text(" into their graveyard.");
                gameLogService.append(gameData, restBuilder.build());
            }
            return;
        }

        String handWord = toHandCount == 1 ? "one" : String.valueOf(toHandCount);
        List<UUID> cardIds = eligibleCards.stream().map(Card::getId).toList();
        String actionVerb = e.reveal() ? "Reveal" : "Look at";
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.LibraryRevealChoice(
                controllerId, topCards, cardIds, true, true, false, false, false, 0, null, toHandCount,
                actionVerb + " the top " + count + " cards of your library. Put " + handWord
                        + " into your hand. The rest are put into your graveyard.",
                mandatoryToHandCount(e, toHandCount, eligibleCards.size()),
                e.gainLifeEqualToChosenCardManaValue())
                .recordingChoice());

        if (!e.reveal()) {
            gameLogService.append(gameData, GameLog.text(playerName + " looks at the top " + LibraryRevealSupport.pluralCards(count) + " of their library."));
        }
        log.info("Game {} - {} resolving {} with {} cards, {} eligible",
                gameData.id, playerName, cardName, count, eligibleCards.size());
    }

    /**
     * The fewest of the {@code eligible} cards the player must put into their hand: "put one of them into your hand and
     * the rest into your graveyard" is no option to put none there (CR 608.2c), nor is an exact number of several; "up
     * to two of them" is.
     */
    private static int mandatoryToHandCount(LookAtTopCardsEffect effect, int toHandCount, int eligible) {
        return effect.exactChooseCount() || toHandCount == 1 ? Math.min(toHandCount, eligible) : 0;
    }

    private void resolveWithoutPredicate(GameData gameData, StackEntry entry, UUID controllerId,
            List<Card> topCards, String playerName, int count, int toHandCount,
            LookAtTopCardsEffect effect) {
        boolean upToSeveral = toHandCount > 1 && !effect.exactChooseCount();
        if (count <= toHandCount && !upToSeveral) {
            recordChosenIntoHand(entry, controllerId, topCards);
            for (Card card : topCards) {
                gameData.addCardToHand(controllerId, card);
            }
            if (effect.gainLifeEqualToChosenCardManaValue() && !topCards.isEmpty()) {
                gainLifeForChosenCard(gameData, entry, topCards.getFirst());
            }
            String logMsg = count == 1
                    ? playerName + " looks at the top card of their library and puts it into their hand."
                    : playerName + " looks at the top " + LibraryRevealSupport.pluralCards(count)
                            + " of their library and puts them into their hand.";
            gameLogService.append(gameData, GameLog.text(logMsg));
            return;
        }

        String handWord = toHandCount == 1 ? "one" : String.valueOf(toHandCount);
        List<UUID> cardIds = topCards.stream().map(Card::getId).toList();
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.LibraryRevealChoice(
                controllerId, topCards, cardIds, true, true, false, false, false, 0, null, toHandCount,
                "Look at the top " + count + " cards of your library. Put " + handWord
                        + " into your hand. The rest are put into your graveyard.",
                mandatoryToHandCount(effect, toHandCount, topCards.size()),
                effect.gainLifeEqualToChosenCardManaValue())
                .withRevealSelected(effect.reveal())
                .recordingChoice());

        gameLogService.append(gameData, GameLog.text(playerName + " looks at the top " + LibraryRevealSupport.pluralCards(count) + " of their library."));
        log.info("Game {} - {} resolving {} with {} cards", gameData.id, playerName, entry.getCard().getName(), count);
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

    /**
     * Adds {@code cards}, chosen from among the looked-at cards to go into {@code ownerId}'s hand without a prompt, to
     * the step's {@link StepKind#CHOOSE} outcome; called before the cards move.
     */
    private static void recordChosenIntoHand(StackEntry entry, UUID ownerId, List<Card> cards) {
        if (cards.isEmpty()) {
            return;
        }
        entry.addToStep(StepKind.CHOOSE, StepOutcome.ofObjects(cards.stream().map(Card::getId).toList(),
                List.of(ownerId), cards.stream()
                        .map(card -> new MovedCard(card.getId(), card.getId(), Zone.HAND, ownerId)).toList()));
    }

    /**
     * The looked-at cards {@code predicate} admits, its card subjects ("a creature card that shares a creature type
     * with enchanted creature") bound to what they name as the effect applies (CR 608.2h).
     */
    private List<Card> filterEligibleCards(List<Card> topCards, CardPredicate predicate, LookAtTopCardsEffect effect,
            StackEntry entry, GameData gameData, UUID controllerId) {
        CardPredicate bound = subjectResolutionService.bindCardSubjects(gameData, entry, effect, predicate);
        List<Card> eligibleCards = new ArrayList<>();
        for (Card card : topCards) {
            if (predicateEvaluationService.matchesCardPredicate(
                    card, bound, entry.getCard().getId(), gameData, controllerId,
                    entry.getSourcePermanentId(), null, null, entry.getSourcePermanentSnapshot())) {
                eligibleCards.add(card);
            }
        }
        return eligibleCards;
    }

    private void gainLifeForChosenCard(GameData gameData, StackEntry entry, Card chosenCard) {
        int manaValue = gameData.manaValueOf(chosenCard);
        if (manaValue <= 0) {
            return;
        }
        lifeSupport.applyGainLife(gameData, entry.getControllerId(), manaValue,
                FaceDownVisibility.ref(gameData, entry).renderPublic(), entry.getCard(), entry.getEntryType());
    }

    private void gainLifeForGreatestPowerOfGraveyardCards(
            GameData gameData, StackEntry entry, List<Card> cards) {
        if (!entry.isGainLifeEqualToGreatestPowerOfCardsPutIntoGraveyard()) {
            return;
        }
        int greatestPower = cards.stream()
                .filter(card -> gameQueryService.cardHasType(card, CardType.CREATURE, gameData))
                .map(card -> gameQueryService.getEffectiveCardPower(gameData, card))
                .filter(java.util.Objects::nonNull)
                .mapToInt(power -> Math.max(0, power))
                .max()
                .orElse(0);
        if (greatestPower > 0) {
            lifeSupport.applyGainLife(gameData, entry.getControllerId(), greatestPower,
                    FaceDownVisibility.ref(gameData, entry).renderPublic(), entry.getCard(), entry.getEntryType());
        }
    }
}
