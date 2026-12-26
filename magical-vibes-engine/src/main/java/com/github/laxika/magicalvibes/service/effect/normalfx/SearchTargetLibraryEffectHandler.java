package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.LibrarySearchParams;
import com.github.laxika.magicalvibes.model.SearchLimits;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.model.effect.SearchTargetLibraryEffect;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Resolves {@link SearchTargetLibraryEffect}: the searcher searches the library of the player its
 * {@code libraryOwner} names (target player by default) for up to N matching cards and the per-card loop is driven by
 * {@link com.github.laxika.magicalvibes.service.input.LibraryChoiceHandlerService} through the
 * effect's {@link LibrarySearchDestination}.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class SearchTargetLibraryEffectHandler implements NormalEffectHandlerBean {

    private final GameLogService gameLogService;
    private final LibrarySearchSupport librarySearchSupport;
    private final AmountEvaluationService amountEvaluationService;
    private final SubjectResolutionService subjectResolutionService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return SearchTargetLibraryEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        SearchTargetLibraryEffect e = (SearchTargetLibraryEffect) effect;
        entry.recordStep(StepKind.SEARCH, StepOutcome.NONE);
        // With steps behind it the search only selects: they move the cards, and the shuffle is one of them, which
        // happens whatever the search finds and when it is prevented.
        List<CardEffect> followingSteps = e.followingSteps();
        boolean onlySelects = !followingSteps.isEmpty();
        boolean shuffles = !onlySelects;
        String shuffled = shuffles ? " Library is shuffled." : "";
        UUID targetPlayerId = subjectResolutionService.player(gameData, entry, e, e.libraryOwner());
        if (targetPlayerId == null) {
            return;
        }
        UUID controllerId = entry.getControllerId();
        if (onlySelects) {
            entry.spliceSequenceSteps(entry.getResolvingEffectIndex(), followingSteps, false);
        }
        // A searcher other than you is the library's owner (the effect allows no other subject).
        UUID searcherId = e.searchPlayer() instanceof PlayerSubject.You ? controllerId : targetPlayerId;
        String searcherName = gameData.playerIdToName.get(searcherId);
        String targetName = gameData.playerIdToName.get(targetPlayerId);

        // Leonin Arbiter: the search itself does not happen, but "then that player shuffles" is a
        // separate instruction that still does — and the library that shuffles is the one that was
        // to be searched, not the searcher's own.
        LibrarySearchSupport.BegunSearch begun =
                librarySearchSupport.beginSearch(gameData, searcherId, targetPlayerId, shuffles);
        if (begun == null) {
            if (shuffles) {
                gameLogService.append(gameData, GameLog.text(targetName + "'s library is shuffled."));
            }
            return;
        }

        List<Card> deck = gameData.playerDecks.get(targetPlayerId);
        if (deck == null || deck.isEmpty()) {
            librarySearchSupport.endSearch(gameData, begun, shuffles, searcherName + " searches " + targetName
                    + "'s library but it is empty." + shuffled);
            return;
        }

        // "A card with the same name" as a target permanent or a card a step moved, read as the search begins.
        CardPredicate filter = subjectResolutionService.bindCardSubjects(gameData, entry, e, e.filter());
        SearchLimits limits = SearchLimits.matching(filter);
        List<Card> candidates = new ArrayList<>(librarySearchSupport.stillFindable(
                gameData, limits, begun.searchableCards(gameData), List.of(), targetPlayerId));
        if (candidates.isEmpty()) {
            librarySearchSupport.endSearch(gameData, begun, shuffles, searcherName + " searches " + targetName
                    + "'s library but finds no matching cards." + shuffled);
            return;
        }

        int count = Math.min(candidates.size(), amountEvaluationService.evaluate(gameData, e.count(),
                AmountContext.forStackEntry(entry, null)));
        if (count <= 0) {
            // "up to X" with X == 0 (e.g. Nightmare Incursion with no Swamps): nothing is found,
            // but the targeted player still shuffles.
            librarySearchSupport.endSearch(gameData, begun, shuffles, searcherName + " searches " + targetName
                    + "'s library for no cards." + shuffled);
            return;
        }

        LibrarySearchParams.Builder params = LibrarySearchParams.builder(searcherId, candidates)
                .reveals(e.destination() == LibrarySearchDestination.HAND && filter != null)
                .targetPlayerId(targetPlayerId)
                .remainingCount(count)
                .canFailToFind(e.canFailToFind())
                .destination(e.destination())
                .limits(limits)
                .shuffleAfterSelection(shuffles)
                .onlySelects(onlySelects);
        if (grantsPlayPermission(e.destination())) {
            // Grinning Totem reads the source card back out of the params when it makes
            // its delayed ability for the card left unplayed.
            params.sourceCards(List.of(entry.getCard()));
        }

        librarySearchSupport.sendLibrarySearchToPlayer(gameData, begun, params.build(),
                prompt(e.destination(), filter, targetName, count, searcherId.equals(targetPlayerId)), e.canFailToFind(),
                searcherName + " searches " + targetName + "'s library.");

        log.info("Game {} - {} searching {}'s library for {} card(s) to {} ({} candidates)",
                gameData.id, searcherName, targetName, count, e.destination(), candidates.size());
    }

    private static boolean grantsPlayPermission(LibrarySearchDestination destination) {
        return destination == LibrarySearchDestination.EXILE_PLAYABLE
                || destination == LibrarySearchDestination.EXILE_PLAYABLE_UNTIL_NEXT_UPKEEP
                || destination == LibrarySearchDestination.EXILE_PLAYABLE_UNTIL_END_OF_TURN;
    }

    private static String prompt(LibrarySearchDestination destination, CardPredicate filter,
                                 String targetName, int count, boolean ownLibrary) {
        String subject = (ownLibrary ? "Search your library for a " : "Search " + targetName
                + "'s library for a ") + CardPredicateUtils.describeFilter(filter);
        return switch (destination) {
            case EXILE -> subject + " to exile (" + count + " remaining).";
            case EXILE_PLAYABLE, EXILE_PLAYABLE_UNTIL_NEXT_UPKEEP, EXILE_PLAYABLE_UNTIL_END_OF_TURN -> filter == null
                    ? subject + " to exile face down."
                    : subject + " to exile.";
            case EXILE_PLAYABLE_ANY_NUMBER -> subject + " to exile (any number).";
            case GRAVEYARD -> subject + " to put into their graveyard (" + count + " remaining).";
            case HAND -> filter == null
                    ? subject + " to put into " + (ownLibrary ? "your" : "their") + " hand (" + count + " remaining)."
                    : subject + (ownLibrary
                            ? " to reveal and put it into your hand."
                            : " to reveal and put it into their hand.");
            case BATTLEFIELD_UNDER_SEARCHER -> subject + " to put onto the battlefield under your control.";
            case CAST_WITHOUT_PAYING -> subject + " to cast without paying its mana cost.";
            default -> throw new IllegalStateException("Unsupported destination " + destination);
        };
    }
}
