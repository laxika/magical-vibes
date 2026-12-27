package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.LibrarySearchParams;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.SearchLimits;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ManaValueBound;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardCouldEnchantPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIdSetPredicate;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasAllCardNamesPredicate;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.aura.AuraAttachmentService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Unified handler for {@link SearchLibraryEffect}: searches the library of the player its {@code searchPlayer} names
 * (the controller by default) for up to
 * {@code count} cards matching the effect's filter (plus an optional X-relative mana-value bound)
 * and routes them to the effect's {@link LibrarySearchDestination} through the shared
 * {@link LibrarySearchSupport}/{@code LibraryChoiceHandlerService} interaction pipeline.
 *
 * <p>Collapses the former {@code SearchLibraryFor*} family (to-hand tutors, by-name searches,
 * to-top, creature-to-battlefield with MV/colour/subtype constraints, card-types-to-battlefield).
 * Reveal / fail-to-find behaviour is derived uniformly: a restricted search (non-null filter or a
 * mana-value bound) can fail to find, and reveals its pick for {@code HAND} or
 * {@code TOP_OF_LIBRARY} destinations; an unrestricted search does neither.
 *
 * <p>Every exit goes through one {@link LibrarySearchSupport.BegunSearch}: the first part of a search begins it, a
 * later part ({@code continuesPreviousSearch}, CR 701.23h) continues it without recording a second search, and the
 * handler then either ends it without a choice (empty library, X = 0, nothing among the cards the search can find
 * matches) or presents it. Only {@link LibrarySearchSupport.BegunSearch#searchableCards} are filtered, so a search an
 * opponent's Aven Mindcensor limits to cards none of which match ends like any other search finding nothing, with
 * its no-card follow-up.
 *
 * <p>A search with {@link SearchLibraryEffect#followingSteps} adds them behind itself once, as it begins, and only
 * selects ({@code LibrarySelectionService}): its cards stay in the library until those steps move them.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class SearchLibraryEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final LibrarySearchSupport librarySearchSupport;
    private final AmountEvaluationService amountEvaluationService;
    private final SubjectResolutionService subjectResolutionService;
    private final AuraAttachmentService auraAttachmentService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return SearchLibraryEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var search = (SearchLibraryEffect) effect;
        entry.recordStep(StepKind.SEARCH, StepOutcome.NONE);
        UUID controllerId = subjectResolutionService.player(gameData, entry, search, search.searchPlayer());
        if (controllerId == null) return;
        // Who searches is part of the step even when nothing is found: that player shuffles.
        entry.recordStep(StepKind.SEARCH, StepOutcome.ofAmount(0, List.of(controllerId)));
        // The steps behind the search move the cards, and "then shuffle" is one of them, which happens whatever the
        // search finds and when it is prevented (Leonin Arbiter's ruling).
        List<CardEffect> followingSteps = search.followingSteps();
        if (!followingSteps.isEmpty()) {
            entry.spliceSequenceSteps(entry.getResolvingEffectIndex(), followingSteps, false);
        }
        LibrarySearchSupport.BegunSearch begun = search.continuesPreviousSearch()
                ? librarySearchSupport.continueSearch(gameData, controllerId, false)
                : librarySearchSupport.beginSearch(gameData, controllerId, false);
        if (begun == null) {
            if (search.reveals()) {
                entry.recordStep(StepKind.REVEAL, StepOutcome.NONE);
            }
            return;
        }

        AmountContext amountContext = AmountContext.forStackEntry(entry, resolveSource(gameData, entry));

        int count = (entry.isCastWithFlashback() || entry.getSourceZone() == Zone.GRAVEYARD)
                && search.castFromGraveyardCount() != 1
                ? search.castFromGraveyardCount()
                : Math.max(0, amountEvaluationService.evaluate(gameData, search.count(), amountContext));

        // "A card with the same name" as the triggering permanent, read as the ability resolves (Verdant Succession).
        CardPredicate describedFilter = AmountEvaluationService.bindTriggeringPermanentName(gameData, search.filter(),
                entry, gameQueryService);
        // "A different name than each Aura you control", "an Aura card that could enchant that creature": bound to what
        // the subjects name now (CR 608.2h), "exactly that many colors plus one" to its amount.
        CardPredicate filter = bindCouldEnchant(gameData, entry, search, controllerId,
                amountEvaluationService.bindAmounts(gameData, subjectResolutionService.bindCardSubjects(
                        gameData, entry, search, describedFilter), amountContext));
        ManaValueBound bound = search.manaValueBound();
        // Only once the filter is bound: "a card with the same name as the revealed card" reads an earlier reveal.
        if (search.reveals()) {
            entry.recordStep(StepKind.REVEAL, StepOutcome.NONE);
        }
        boolean restricted = filter != null || bound != null || search.totalManaValueBound() != null;
        Integer boundValue = bound == null ? null
                : amountEvaluationService.evaluate(gameData, bound.amount(), amountContext) + bound.offset();
        SearchLimits limits = new SearchLimits(
                filter == null ? null : new CardAnyOfPredicate(List.of(filter, new CardHasAllCardNamesPredicate())),
                boundValue, bound != null && bound.exact(), search.totalManaValueBound(), search.together());

        List<Card> deck = gameData.playerDecks.get(controllerId);
        String playerName = gameData.playerIdToName.get(controllerId);

        if (deck == null || deck.isEmpty()) {
            librarySearchSupport.endSearch(gameData, begun, false, null);
            gameLogService.append(gameData, GameLog.text(
                    playerName + " searches their library but it is empty."));
            return;
        }

        // "Up to X" with X=0 still searches and shuffles (Uncage the Menagerie ruling).
        if (count <= 0) {
            librarySearchSupport.endSearch(gameData, begun, false, null);
            gameLogService.append(gameData, GameLog.text(playerName + " searches their library."));
            return;
        }

        int topLibraryCardLimit = topLibraryCardLimit(deck.size(), search.topLibraryFractionDenominator());
        List<Card> searchableCards = begun.searchableCards(gameData);
        if (topLibraryCardLimit > 0) {
            java.util.Set<UUID> topCardIds = deck.subList(0, topLibraryCardLimit).stream().map(Card::getId)
                    .collect(java.util.stream.Collectors.toSet());
            searchableCards = searchableCards.stream().filter(card -> topCardIds.contains(card.getId())).toList();
        }
        List<Card> matchingCards = librarySearchSupport.stillFindable(
                gameData, limits, searchableCards, List.of(), controllerId);
        if (search.destination() == LibrarySearchDestination.BATTLEFIELD
                || search.destination() == LibrarySearchDestination.BATTLEFIELD_TAPPED) {
            matchingCards = matchingCards.stream()
                    .filter(card -> card.hasAllCardNames()
                            || !gameQueryService.isCardBlockedFromEnteringFromZone(gameData, card, Zone.LIBRARY))
                    .toList();
        }

        String baseDesc = describe(describedFilter, boundValue, bound);
        if (search.totalManaValueBound() != null) {
            baseDesc += " with total mana value " + search.totalManaValueBound() + " or less";
            count = Math.min(count, matchingCards.size());
        }

        boolean nothingMatches = matchingCards.isEmpty();
        // A card that may be cast during the search is still offered when the search can find nothing.
        if (nothingMatches && librarySearchSupport.librarySearchCastableCards(gameData, controllerId).stream()
                .noneMatch(searchableCards::contains)) {
            librarySearchSupport.endSearch(gameData, begun, false, null);
            // Pluralize the target description ("artifact card" -> "artifact cards", "card named X"
            // -> "cards named X") by promoting the first whole-word "card"; a mana-value-bound
            // description stays singular ("creature card with mana value N").
            String noMatchDesc = bound != null ? baseDesc : baseDesc.replaceFirst("\\bcard\\b", "cards");
            gameLogService.append(gameData, GameLog.text(
                    playerName + " searches their library but finds no " + noMatchDesc + "."));
            log.info("Game {} - {} searches library, no {} found", gameData.id, playerName, noMatchDesc);
            return;
        }

        LibrarySearchDestination destination = search.destination();
        String offered = search.together() == SearchLimits.Together.SHARED_LAND_TYPE
                ? baseDesc + " that shares a land type with the others" : baseDesc;
        String prompt = prompt(offered, search, count);
        LibrarySearchParams params = LibrarySearchParams.builder(controllerId, new ArrayList<>(matchingCards))
                .remainingCount(count)
                .reveals(search.reveals())
                .canFailToFind(nothingMatches || restricted || search.optionalCount())
                .destination(LibrarySearchDestination.KEEP_IN_LIBRARY)
                .topLibraryCardLimit(topLibraryCardLimit)
                .limits(limits)
                .prompt(prompt)
                .build();
        librarySearchSupport.sendLibrarySearchToPlayer(gameData, begun, params,
                count > 1 ? prompt + " (" + count + " remaining)." : prompt + ".", nothingMatches || restricted);

        log.info("Game {} - {} searches library for {} card(s) to {} ({} matches)",
                gameData.id, playerName, count, destination, matchingCards.size());
    }

    /**
     * {@code filter} with each {@link CardCouldEnchantPredicate} bound to the cards of {@code searcherId}'s library that
     * are Auras that could enchant one of the permanents its subject names: each as it is, or as it last existed on the
     * battlefield (CR 608.2h), judged by the Aura's enchant ability and what would make the attachment illegal
     * (protection, "can't be enchanted"; CR 303.4a, 702.16c). A filter without the predicate is returned as it is.
     */
    private CardPredicate bindCouldEnchant(GameData gameData, StackEntry entry, SearchLibraryEffect effect,
                                           UUID searcherId, CardPredicate filter) {
        return switch (filter) {
            case null -> null;
            case CardCouldEnchantPredicate couldEnchant -> {
                List<Permanent> hosts = subjectResolutionService.permanentIds(gameData, entry, effect,
                                couldEnchant.permanents()).stream()
                        .map(id -> asItIsOrLastWas(gameData, entry, id))
                        .filter(java.util.Objects::nonNull)
                        .toList();
                java.util.Set<UUID> ids = new java.util.HashSet<>();
                for (Card card : gameData.playerDecks.getOrDefault(searcherId, List.of())) {
                    if (card.isAura() && !card.isEnchantPlayer() && hosts.stream().anyMatch(host ->
                            !gameQueryService.cantBeEnchantedByOtherAuras(gameData, host)
                                    && auraAttachmentService.canEnchant(gameData, card, searcherId, host))) {
                        ids.add(card.getId());
                    }
                }
                yield new CardIdSetPredicate(ids);
            }
            case CardAllOfPredicate all -> new CardAllOfPredicate(all.predicates().stream()
                    .map(part -> bindCouldEnchant(gameData, entry, effect, searcherId, part)).toList());
            case CardAnyOfPredicate any -> new CardAnyOfPredicate(any.predicates().stream()
                    .map(part -> bindCouldEnchant(gameData, entry, effect, searcherId, part)).toList());
            case CardNotPredicate not -> new CardNotPredicate(
                    bindCouldEnchant(gameData, entry, effect, searcherId, not.predicate()));
            default -> filter;
        };
    }

    /** The permanent {@code permanentId} as it is on the battlefield, else as it last existed there, or {@code null}. */
    private Permanent asItIsOrLastWas(GameData gameData, StackEntry entry, UUID permanentId) {
        Permanent live = gameQueryService.findPermanentById(gameData, permanentId);
        if (live != null) {
            return live;
        }
        for (Permanent snapshot : java.util.Arrays.asList(entry.getSourcePermanentSnapshot(),
                entry.getTriggeringPermanentSnapshot())) {
            if (snapshot != null && permanentId.equals(snapshot.getId())) {
                return snapshot;
            }
        }
        return gameData.turnRecords.departedPermanentSnapshots.values().stream()
                .filter(departed -> permanentId.equals(departed.getId()))
                .findFirst().orElse(null);
    }

    private Permanent resolveSource(GameData gameData, StackEntry entry) {
        Permanent source = entry.getSourcePermanentId() != null
                ? gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId())
                : null;
        return source != null ? source : entry.getSourcePermanentSnapshot();
    }

    private int topLibraryCardLimit(int librarySize, int denominator) {
        if (denominator <= 0) {
            return 0;
        }
        return Math.min(librarySize, (librarySize + denominator - 1) / denominator);
    }

    /** Human description of the search target, e.g. "creature card with mana value 3 or less". */
    private String describe(CardPredicate filter, Integer boundValue, ManaValueBound bound) {
        String desc = CardPredicateUtils.describeFilter(filter);
        if (boundValue != null) {
            desc += bound.exact()
                    ? " with mana value " + boundValue
                    : " with mana value " + boundValue + " or less";
        }
        return desc;
    }

    /** What the searcher is asked, without the number of cards still to find and the full stop. */
    private static String prompt(String desc, SearchLibraryEffect search, int count) {
        String distinct = search.together() == SearchLimits.Together.DIFFERENT_NAMES ? " with a different name" : "";
        String reveal = search.reveals() ? "reveal and " : "";
        String and = count > 1 ? " to " : " and ";
        String it = count > 1 ? "put " : "put it ";
        return "Search your library for a " + desc + distinct + switch (search.destination()) {
            case HAND -> " to " + reveal + "put into your hand";
            case TOP_OF_LIBRARY -> (search.reveals() ? ", reveal it" : "") + ", then shuffle and put that card on top";
            case EXILE, EXILE_IMPRINT, EXILE_WITH_SOURCE -> " to exile";
            case GRAVEYARD -> and + it + "into your graveyard";
            case BATTLEFIELD_TAPPED -> and + it + "onto the battlefield tapped";
            case BATTLEFIELD -> and + it + "onto the battlefield";
            default -> search.reveals() ? " to reveal" : "";
        };
    }
}
