package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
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
        UUID targetPlayerId = subjectResolutionService.player(gameData, entry, e, e.libraryOwner());
        if (targetPlayerId == null) {
            return;
        }
        UUID controllerId = entry.getControllerId();
        // "A card with the same name" as a target permanent or a card a step moved or revealed, read as the search
        // begins and before this search is the resolution's last reveal.
        CardPredicate filter = subjectResolutionService.bindCardSubjects(gameData, entry, e, e.filter());
        if (e.reveals()) {
            entry.recordStep(StepKind.REVEAL, StepOutcome.NONE);
        }
        // The steps behind the search move the cards, and the shuffle is one of them, which happens whatever the search
        // finds and when it is prevented.
        List<CardEffect> followingSteps = e.followingSteps();
        if (!followingSteps.isEmpty()) {
            entry.spliceSequenceSteps(entry.getResolvingEffectIndex(), followingSteps, false);
        }
        // A searcher other than you is the library's owner (the effect allows no other subject).
        UUID searcherId = e.searchPlayer() instanceof PlayerSubject.You ? controllerId : targetPlayerId;
        String searcherName = gameData.playerIdToName.get(searcherId);
        String targetName = gameData.playerIdToName.get(targetPlayerId);

        LibrarySearchSupport.BegunSearch begun =
                librarySearchSupport.beginSearch(gameData, searcherId, targetPlayerId, false);
        if (begun == null) {
            return;
        }

        List<Card> deck = gameData.playerDecks.get(targetPlayerId);
        if (deck == null || deck.isEmpty()) {
            librarySearchSupport.endSearch(gameData, begun, false, searcherName + " searches " + targetName
                    + "'s library but it is empty.");
            return;
        }

        SearchLimits limits = SearchLimits.matching(filter);
        List<Card> candidates = new ArrayList<>(librarySearchSupport.stillFindable(
                gameData, limits, begun.searchableCards(gameData), List.of(), targetPlayerId));
        if (candidates.isEmpty()) {
            librarySearchSupport.endSearch(gameData, begun, false, searcherName + " searches " + targetName
                    + "'s library but finds no matching cards.");
            return;
        }

        int count = Math.min(candidates.size(), amountEvaluationService.evaluate(gameData, e.count(),
                AmountContext.forStackEntry(entry, null)));
        if (count <= 0) {
            // "up to X" with X == 0 (e.g. Nightmare Incursion with no Swamps): nothing is found,
            // but the targeted player still shuffles.
            librarySearchSupport.endSearch(gameData, begun, false, searcherName + " searches " + targetName
                    + "'s library for no cards.");
            return;
        }

        String prompt = prompt(e.destination(), filter, targetName, searcherId.equals(targetPlayerId));
        LibrarySearchParams params = LibrarySearchParams.builder(searcherId, candidates)
                .reveals(e.reveals())
                .targetPlayerId(targetPlayerId)
                .remainingCount(count)
                .canFailToFind(e.canFailToFind())
                .destination(LibrarySearchDestination.KEEP_IN_LIBRARY)
                .limits(limits)
                .prompt(prompt)
                .build();
        librarySearchSupport.sendLibrarySearchToPlayer(gameData, begun, params,
                count > 1 ? prompt + " (" + count + " remaining)." : prompt + ".", e.canFailToFind(),
                searcherName + " searches " + targetName + "'s library.");

        log.info("Game {} - {} searching {}'s library for {} card(s) to {} ({} candidates)",
                gameData.id, searcherName, targetName, count, e.destination(), candidates.size());
    }

    /** What the searcher is asked, without the number of cards still to find and the full stop. */
    private static String prompt(LibrarySearchDestination destination, CardPredicate filter, String targetName,
                                 boolean ownLibrary) {
        String whose = ownLibrary ? "your" : "their";
        return "Search " + (ownLibrary ? "your" : targetName + "'s") + " library for a "
                + CardPredicateUtils.describeFilter(filter) + switch (destination) {
            case EXILE -> " to exile";
            case GRAVEYARD -> " to put into " + whose + " graveyard";
            case HAND -> " to " + (filter == null ? "" : "reveal and ") + "put into " + whose + " hand";
            case BATTLEFIELD_UNDER_SEARCHER -> " to put onto the battlefield under your control";
            default -> "";
        };
    }
}
