package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.CardRevealService;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.LibrarySearchFollowUp;
import com.github.laxika.magicalvibes.model.LibrarySearchParams;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsRevealTwoTypesToHandThenRestEffect;
import com.github.laxika.magicalvibes.model.effect.LookDestination;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Look at (or reveal) the top N cards of your library, may put up to one card of each of two types
 * into your hand, then put the rest to the effect's rest destination — the bottom of the library
 * (Gift of the Gargantuan) or the graveyard (Benefaction of Rhonas). The at-most-one-per-type bound
 * is enforced by running two sequential single-card {@link PendingInteraction.LibrarySearch} picks
 * over the same looked-at cards: first the {@code firstType} card (carrying a
 * {@link LibrarySearchFollowUp.SecondBoundedPick} for the second type), then the {@code secondType}
 * card (which disposes the remaining cards on completion). When no first-type card is present the
 * second pick begins directly; when neither is present the looked-at cards are disposed immediately.
 */
@Component
@RequiredArgsConstructor
public class LookAtTopCardsRevealTwoTypesToHandThenRestEffectHandler implements NormalEffectHandlerBean {

    private final LibraryRevealSupport libraryRevealSupport;
    private final GraveyardService graveyardService;
    private final GameLogService gameLogService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final AmountEvaluationService amountEvaluationService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final SubjectResolutionService subjectResolutionService;
    private final CardRevealService cardRevealService;
    private final GameQueryService gameQueryService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return LookAtTopCardsRevealTwoTypesToHandThenRestEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        LookAtTopCardsRevealTwoTypesToHandThenRestEffect e =
                (LookAtTopCardsRevealTwoTypesToHandThenRestEffect) effect;
        if (!(e.player() instanceof PlayerSubject.You) && e.playerId() == null) {
            int effectIndex = entry.getEffectsToResolve().indexOf(effect);
            List<CardEffect> perPlayerEffects = subjectResolutionService.players(gameData, entry, e, e.player())
                    .stream()
                    .map(e::forPlayer)
                    .map(CardEffect.class::cast)
                    .toList();
            entry.getEffectsToResolve().addAll(effectIndex + 1, perPlayerEffects);
            return;
        }
        boolean toGraveyard = e.restDestination() == LookDestination.GRAVEYARD;
        int count = Math.max(0, amountEvaluationService.evaluate(gameData, e.count(),
                AmountContext.forStackEntry(entry, null)));

        LibraryRevealSupport.TopCardsResult result =
                libraryRevealSupport.takeTopCardsFromLibrary(gameData, entry,
                        e.playerId() != null ? e.playerId() : entry.getControllerId(), count, false);
        if (result == null) return;

        UUID controllerId = result.controllerId();
        List<Card> topCards = result.topCards();
        String playerName = result.playerName();

        if (e.reveal()) {
            GameLog.Builder builder = GameLog.builder().text(playerName + " reveals ");
            appendCardList(builder, topCards);
            builder.text(" from the top of their library with ").card(entry.getCard()).text(".");
            gameLogService.append(gameData, builder.build());
        } else {
            gameLogService.append(gameData, GameLog.text(playerName + " looks at the top "
                    + LibraryRevealSupport.pluralCards(topCards.size()) + " of their library."));
        }

        if (!e.subtypePicks().isEmpty()) {
            if (!beginSubtypePick(gameData, controllerId, topCards, e.subtypePicks())) {
                showUnlessRevealed(gameData, controllerId, topCards, e, true);
                disposeRest(gameData, controllerId, playerName, topCards, false, true);
            }
            return;
        }

        List<Card> firstEligible = topCards.stream()
                .filter(c -> matches(c, e.firstType(), e.firstPredicate(), gameData, controllerId)).toList();
        List<Card> secondEligible = topCards.stream()
                .filter(c -> matches(c, e.secondType(), e.secondPredicate(), gameData, controllerId)).toList();

        boolean randomBottom = e.randomRest()
                || e.restDestination() == LookDestination.BOTTOM_OF_LIBRARY_RANDOM;
        LibrarySearchDestination firstDestination = e.firstChosenDestination();
        LibrarySearchDestination secondDestination = e.chosenDestination();
        if (e.mustChooseOne()) {
            firstDestination = e.chooseZoneAfterPicks()
                    ? LibrarySearchDestination.HOLD_OUT_THEN_BATTLEFIELD_OR_HAND
                    : LibrarySearchDestination.HOLD_OUT_THEN_HAND;
            secondDestination = firstDestination;
        }

        // Nothing eligible — dispose everything.
        if (firstEligible.isEmpty() && secondEligible.isEmpty()) {
            if (!toGraveyard) {
                showUnlessRevealed(gameData, controllerId, topCards, e, randomBottom);
            }
            disposeRest(gameData, controllerId, playerName, topCards, toGraveyard, randomBottom);
            return;
        }

        if (!firstEligible.isEmpty()) {
            // First pick: the first type. The second pick runs (and disposes the rest) afterwards.
            beginPick(gameData, controllerId, firstEligible, topCards,
                    e.firstPrompt() != null ? promptFor(e.firstPrompt(), firstDestination)
                            : promptFor(e.firstType(), firstDestination),
                    e.secondPredicate() != null
                            ? LibrarySearchFollowUp.forSecondBoundedPick(
                                    e.secondPredicate(), e.secondPrompt(), randomBottom, secondDestination)
                            : LibrarySearchFollowUp.forSecondBoundedPick(e.secondType(), toGraveyard,
                                    randomBottom, secondDestination),
                    toGraveyard, firstDestination, !e.mustChooseOne() || !secondEligible.isEmpty());
            return;
        }

        // No first-type card among the looked-at cards — go straight to the second pick.
        LibrarySearchFollowUp secondFollowUp = randomBottom
                ? LibrarySearchFollowUp.forBoundedPick(
                        LibrarySearchFollowUp.SecondBoundedPick.terminal(true, e.chosenDestination()))
                : LibrarySearchFollowUp.NONE;
        beginPick(gameData, controllerId, secondEligible, topCards,
                e.secondPrompt() != null ? promptFor(e.secondPrompt(), e.chosenDestination())
                        : promptFor(e.secondType(), e.chosenDestination()),
                secondFollowUp, toGraveyard, e.chosenDestination());
    }

    private boolean matches(Card card, CardType type,
                            com.github.laxika.magicalvibes.model.filter.CardPredicate predicate,
                            GameData gameData, UUID controllerId) {
        if (predicate != null) {
            return predicateEvaluationService.matchesCardPredicate(
                    card, predicate, null, gameData, controllerId);
        }
        return type != null && gameQueryService.cardHasType(card, type, gameData);
    }

    private void beginPick(GameData gameData, UUID controllerId, List<Card> eligible,
            List<Card> lookedAtCards, String prompt, LibrarySearchFollowUp followUp, boolean toGraveyard,
            LibrarySearchDestination destination) {
        beginPick(gameData, controllerId, eligible, lookedAtCards, prompt, followUp, toGraveyard,
                destination, true);
    }

    private void beginPick(GameData gameData, UUID controllerId, List<Card> eligible,
            List<Card> lookedAtCards, String prompt, LibrarySearchFollowUp followUp, boolean toGraveyard,
            LibrarySearchDestination destination, boolean canDecline) {
        boolean toBattlefield = destination == LibrarySearchDestination.BATTLEFIELD;
        LibrarySearchParams params = LibrarySearchParams.builder(controllerId, new ArrayList<>(eligible))
                .reveals(true)
                .canFailToFind(canDecline)
                .destination(destination)
                .sourceCards(new ArrayList<>(lookedAtCards))
                .reorderRemainingToBottom(!toGraveyard)
                .restToGraveyard(toGraveyard)
                .shuffleAfterSelection(false)
                .placeBattlefieldCardsSimultaneously(toBattlefield)
                .followUp(followUp)
                .prompt(prompt)
                .build();
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.LibrarySearch(params, prompt, canDecline));
    }

    private boolean beginSubtypePick(GameData gameData, UUID controllerId, List<Card> lookedAtCards,
            List<CardSubtype> subtypes) {
        for (int i = 0; i < subtypes.size(); i++) {
            CardSubtype subtype = subtypes.get(i);
            List<Card> eligible = lookedAtCards.stream()
                    .filter(card -> predicateEvaluationService.matchesCardPredicate(
                            card, new CardSubtypePredicate(subtype), null, gameData, controllerId))
                    .toList();
            if (!eligible.isEmpty()) {
                beginPick(gameData, controllerId, eligible, lookedAtCards,
                        promptFor(subtype),
                        LibrarySearchFollowUp.forSubtypeBoundedPick(subtypes.subList(i + 1, subtypes.size()), true),
                        false, LibrarySearchDestination.HAND);
                return true;
            }
        }
        return false;
    }

    /**
     * Shows the player who looked at {@code cards} the ones that go to the bottom without a choice that shows them: in
     * a random order, or the only one.
     */
    private void showUnlessRevealed(GameData gameData, UUID controllerId, List<Card> cards,
                                    LookAtTopCardsRevealTwoTypesToHandThenRestEffect effect, boolean randomBottom) {
        if (!effect.reveal() && (randomBottom || cards.size() == 1)) {
            cardRevealService.showLookedAt(gameData, controllerId, cards);
        }
    }

    private void disposeRest(GameData gameData, UUID controllerId, String playerName,
            List<Card> cards, boolean toGraveyard) {
        disposeRest(gameData, controllerId, playerName, cards, toGraveyard, false);
    }

    private void disposeRest(GameData gameData, UUID controllerId, String playerName,
            List<Card> cards, boolean toGraveyard, boolean randomBottom) {
        if (!toGraveyard) {
            if (randomBottom) {
                Collections.shuffle(cards);
                gameData.playerDecks.get(controllerId).addAll(cards);
                gameLogService.append(gameData, GameLog.text(playerName
                        + " puts the unchosen cards on the bottom of their library in a random order."));
            } else {
                libraryRevealSupport.reorderRemainingToBottom(gameData, controllerId, cards);
            }
            return;
        }
        gameData.rulesEvents.together(() -> {
            for (Card card : cards) {
                graveyardService.addCardToGraveyard(gameData, controllerId, card, Zone.LIBRARY);
            }
        });
        GameLog.Builder builder = GameLog.builder().text(playerName + " puts ");
        appendCardList(builder, cards);
        builder.text(" into their graveyard.");
        gameLogService.append(gameData, builder.build());
    }

    private static boolean isHeldDestination(LibrarySearchDestination destination) {
        return destination == LibrarySearchDestination.HOLD_OUT_THEN_HAND
                || destination == LibrarySearchDestination.HOLD_OUT_THEN_BATTLEFIELD_OR_HAND;
    }

    private static String promptFor(CardType type, LibrarySearchDestination destination) {
        if (isHeldDestination(destination)) {
            return "Choose a " + type.getDisplayName().toLowerCase() + " card from among them.";
        }
        String destinationPhrase = isBattlefieldDestination(destination)
                ? "onto the battlefield" : "into your hand";
        return "You may reveal a " + type.getDisplayName().toLowerCase()
                + " card from among them and put it " + destinationPhrase + ".";
    }

    private static String promptFor(String description, LibrarySearchDestination destination) {
        if (isHeldDestination(destination)) {
            return "Choose " + description + " from among them.";
        }
        String destinationPhrase = isBattlefieldDestination(destination)
                ? "onto the battlefield" : "into your hand";
        return "You may reveal " + description + " from among them and put it "
                + destinationPhrase + ".";
    }

    private static boolean isBattlefieldDestination(LibrarySearchDestination destination) {
        return destination == LibrarySearchDestination.BATTLEFIELD
                || destination == LibrarySearchDestination.BATTLEFIELD_TAPPED;
    }

    private static String promptFor(CardSubtype subtype) {
        return "You may reveal a " + subtype.getDisplayName().toLowerCase()
                + " card from among them and put it into your hand.";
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
