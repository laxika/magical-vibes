package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.EnterWithCountersEffect;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Parameter object for initiating a library search interaction.
 * Use the static {@link #builder(UUID, List)} method to construct instances.
 */
public record LibrarySearchParams(
        UUID playerId,
        UUID decisionPlayerId,
        List<Card> cards,
        boolean reveals,
        boolean canFailToFind,
        UUID targetPlayerId,
        int remainingCount,
        boolean onlySelects,
        SearchLimits limits,
        List<Card> found,
        List<Card> sourceCards,
        boolean reorderRemainingToBottom,
        boolean reorderRemainingToTop,
        boolean restToGraveyard,
        boolean restToExile,
        boolean restToHand,
        boolean shuffleAfterSelection,
        String prompt,
        LibrarySearchDestination destination,
        int topLibraryPosition,
        int topLibraryCardLimit,
        Integer discoverValue,
        Set<CardType> filterCardTypes,
        UUID attachToPermanentId,
        UUID battlefieldControllerId,
        UUID sourcePermanentId,
        LibrarySearchFollowUp followUp,
        boolean grantHaste,
        boolean sacrificeAtEndStep,
        boolean returnToHandAtEndStep,
        EnterWithCountersEffect enterWithCounters,
        boolean repeatUntilDecline,
        boolean sourceSideboard,
        boolean battlefieldIfChosenTapped,
        boolean placeBattlefieldCardsSimultaneously,
        boolean finalCardToHand,
        boolean allowCastFromLibraryWhileSearching,
        boolean grantExilePlayPermission,
        AnyManaSpending exileManaSpending,
        CardPredicate exilePlayPermissionFilter,
        Integer mayCastManaValueAtMost,
        UUID returnToHandAtControllerEndStepId,
        Set<UUID> castOnlyCardIds,
        Map<UUID, Set<SpellFace>> offeredFaces,
        boolean recordsChoice,
        int castBaseGenericCost
) {
    public LibrarySearchParams {
        if (followUp == null) {
            followUp = LibrarySearchFollowUp.NONE;
        }
        if (limits == null) {
            limits = SearchLimits.NONE;
        }
        found = found == null ? List.of() : List.copyOf(found);
        castOnlyCardIds = castOnlyCardIds == null ? Set.of() : Set.copyOf(castOnlyCardIds);
        offeredFaces = offeredFaces == null ? Map.of() : Map.copyOf(offeredFaces);
    }

    public static Builder builder(UUID playerId, List<Card> cards) {
        return new Builder(playerId, cards);
    }

    /** A builder that starts from these parameters, for a search that goes on with some of them changed. */
    public Builder toBuilder() {
        return new Builder(this);
    }

    /** Returns a copy with a different searchable card list (all other fields unchanged). */
    public LibrarySearchParams withCards(List<Card> newCards) {
        return toBuilder().cards(newCards).build();
    }

    /** The same search, which may or may not end with no card found. */
    public LibrarySearchParams withCanFailToFind(boolean mayFindNothing) {
        return toBuilder().canFailToFind(mayFindNothing).build();
    }

    /** Continues the same search with updated follow-up state and unchanged search permissions. */
    public LibrarySearchParams withFollowUp(LibrarySearchFollowUp updatedFollowUp) {
        return toBuilder().followUp(updatedFollowUp).build();
    }

    /** Marks cards offered only to be cast during the search; choosing one casts it instead of finding it. */
    public LibrarySearchParams withCastOnlyCardIds(Set<UUID> ids) {
        return toBuilder().castOnlyCardIds(ids).build();
    }

    public LibrarySearchParams withAllowCastFromLibraryWhileSearching(boolean allow) {
        return toBuilder().allowCastFromLibraryWhileSearching(allow).build();
    }

    public LibrarySearchParams withDecisionPlayerId(UUID decisionPlayerId) {
        return toBuilder().decisionPlayerId(decisionPlayerId).build();
    }

    public static class Builder {
        private final UUID playerId;
        private UUID decisionPlayerId;
        private List<Card> cards;
        private boolean reveals;
        private boolean canFailToFind;
        private UUID targetPlayerId;
        private int remainingCount;
        private boolean onlySelects;
        private SearchLimits limits = SearchLimits.NONE;
        private List<Card> found = List.of();
        private List<Card> sourceCards;
        private boolean reorderRemainingToBottom;
        private boolean reorderRemainingToTop;
        private boolean restToGraveyard;
        private boolean restToExile;
        private boolean restToHand;
        private boolean shuffleAfterSelection = true;
        private String prompt;
        private LibrarySearchDestination destination = LibrarySearchDestination.HAND;
        private int topLibraryPosition;
        private int topLibraryCardLimit;
        private Integer discoverValue;
        private Set<CardType> filterCardTypes;
        private UUID attachToPermanentId;
        private UUID battlefieldControllerId;
        private UUID sourcePermanentId;
        private LibrarySearchFollowUp followUp = LibrarySearchFollowUp.NONE;
        private boolean grantHaste;
        private boolean sacrificeAtEndStep;
        private boolean returnToHandAtEndStep;
        private EnterWithCountersEffect enterWithCounters;
        private boolean repeatUntilDecline;
        private boolean sourceSideboard;
        private boolean battlefieldIfChosenTapped;
        private boolean placeBattlefieldCardsSimultaneously;
        private boolean finalCardToHand;
        private boolean allowCastFromLibraryWhileSearching;
        private boolean grantExilePlayPermission = true;
        private AnyManaSpending exileManaSpending = AnyManaSpending.ANY_TYPE;
        private CardPredicate exilePlayPermissionFilter;
        private Integer mayCastManaValueAtMost;
        private UUID returnToHandAtControllerEndStepId;
        private Set<UUID> castOnlyCardIds = Set.of();
        private Map<UUID, Set<SpellFace>> offeredFaces = Map.of();
        private boolean recordsChoice;
        private int castBaseGenericCost;

        private Builder(UUID playerId, List<Card> cards) {
            this.playerId = playerId;
            this.cards = cards;
        }

        private Builder(LibrarySearchParams params) {
            this.playerId = params.playerId;
            this.decisionPlayerId = params.decisionPlayerId;
            this.cards = params.cards;
            this.reveals = params.reveals;
            this.canFailToFind = params.canFailToFind;
            this.targetPlayerId = params.targetPlayerId;
            this.remainingCount = params.remainingCount;
            this.onlySelects = params.onlySelects;
            this.limits = params.limits;
            this.found = params.found;
            this.sourceCards = params.sourceCards;
            this.reorderRemainingToBottom = params.reorderRemainingToBottom;
            this.reorderRemainingToTop = params.reorderRemainingToTop;
            this.restToGraveyard = params.restToGraveyard;
            this.restToExile = params.restToExile;
            this.restToHand = params.restToHand;
            this.shuffleAfterSelection = params.shuffleAfterSelection;
            this.prompt = params.prompt;
            this.destination = params.destination;
            this.topLibraryPosition = params.topLibraryPosition;
            this.topLibraryCardLimit = params.topLibraryCardLimit;
            this.discoverValue = params.discoverValue;
            this.filterCardTypes = params.filterCardTypes;
            this.attachToPermanentId = params.attachToPermanentId;
            this.battlefieldControllerId = params.battlefieldControllerId;
            this.sourcePermanentId = params.sourcePermanentId;
            this.followUp = params.followUp;
            this.grantHaste = params.grantHaste;
            this.sacrificeAtEndStep = params.sacrificeAtEndStep;
            this.returnToHandAtEndStep = params.returnToHandAtEndStep;
            this.enterWithCounters = params.enterWithCounters;
            this.repeatUntilDecline = params.repeatUntilDecline;
            this.sourceSideboard = params.sourceSideboard;
            this.battlefieldIfChosenTapped = params.battlefieldIfChosenTapped;
            this.placeBattlefieldCardsSimultaneously = params.placeBattlefieldCardsSimultaneously;
            this.finalCardToHand = params.finalCardToHand;
            this.allowCastFromLibraryWhileSearching = params.allowCastFromLibraryWhileSearching;
            this.grantExilePlayPermission = params.grantExilePlayPermission;
            this.exileManaSpending = params.exileManaSpending;
            this.exilePlayPermissionFilter = params.exilePlayPermissionFilter;
            this.mayCastManaValueAtMost = params.mayCastManaValueAtMost;
            this.returnToHandAtControllerEndStepId = params.returnToHandAtControllerEndStepId;
            this.castOnlyCardIds = params.castOnlyCardIds;
            this.offeredFaces = params.offeredFaces;
            this.recordsChoice = params.recordsChoice;
            this.castBaseGenericCost = params.castBaseGenericCost;
        }

        /**
         * A search that only selects: each card it finds stays in the library, and when the search is over all of them are
         * recorded as the parked entry's {@code StepKind.SEARCH} step. The effect's following steps move them and shuffle.
         */
        public Builder onlySelects(boolean onlySelects) {
            this.onlySelects = onlySelects;
            return this;
        }

        public Builder limits(SearchLimits limits) {
            this.limits = limits;
            return this;
        }

        /** The cards this search or look has already found, for its limits and for what is done with all of them. */
        public Builder found(List<Card> found) {
            this.found = found;
            return this;
        }

        public Builder cards(List<Card> cards) {
            this.cards = cards;
            return this;
        }

        public Builder castOnlyCardIds(Set<UUID> castOnlyCardIds) {
            this.castOnlyCardIds = castOnlyCardIds;
            return this;
        }

        public Builder reveals(boolean reveals) {
            this.reveals = reveals;
            return this;
        }

        public Builder canFailToFind(boolean canFailToFind) {
            this.canFailToFind = canFailToFind;
            return this;
        }

        public Builder targetPlayerId(UUID targetPlayerId) {
            this.targetPlayerId = targetPlayerId;
            return this;
        }

        public Builder decisionPlayerId(UUID decisionPlayerId) {
            this.decisionPlayerId = decisionPlayerId;
            return this;
        }

        public Builder remainingCount(int remainingCount) {
            this.remainingCount = remainingCount;
            return this;
        }

        public Builder sourceCards(List<Card> sourceCards) {
            this.sourceCards = sourceCards;
            return this;
        }

        public Builder reorderRemainingToBottom(boolean reorderRemainingToBottom) {
            this.reorderRemainingToBottom = reorderRemainingToBottom;
            return this;
        }

        public Builder reorderRemainingToTop(boolean reorderRemainingToTop) {
            this.reorderRemainingToTop = reorderRemainingToTop;
            return this;
        }

        public Builder restToGraveyard(boolean restToGraveyard) {
            this.restToGraveyard = restToGraveyard;
            return this;
        }

        public Builder restToExile(boolean restToExile) {
            this.restToExile = restToExile;
            return this;
        }

        /** Puts the looked-at {@code sourceCards} left after the pick into the searcher's hand ("put the rest into your hand"). */
        public Builder restToHand(boolean restToHand) {
            this.restToHand = restToHand;
            return this;
        }

        public Builder shuffleAfterSelection(boolean shuffleAfterSelection) {
            this.shuffleAfterSelection = shuffleAfterSelection;
            return this;
        }

        public Builder prompt(String prompt) {
            this.prompt = prompt;
            return this;
        }

        public Builder destination(LibrarySearchDestination destination) {
            this.destination = destination;
            return this;
        }

        public Builder topLibraryPosition(int topLibraryPosition) {
            this.topLibraryPosition = topLibraryPosition;
            return this;
        }

        public Builder topLibraryCardLimit(int topLibraryCardLimit) {
            this.topLibraryCardLimit = topLibraryCardLimit;
            return this;
        }

        public Builder discoverValue(Integer discoverValue) {
            this.discoverValue = discoverValue;
            return this;
        }

        public Builder filterCardTypes(Set<CardType> filterCardTypes) {
            this.filterCardTypes = filterCardTypes;
            return this;
        }

        public Builder attachToPermanentId(UUID attachToPermanentId) {
            this.attachToPermanentId = attachToPermanentId;
            return this;
        }

        public Builder battlefieldControllerId(UUID battlefieldControllerId) {
            this.battlefieldControllerId = battlefieldControllerId;
            return this;
        }

        public Builder sourcePermanentId(UUID sourcePermanentId) {
            this.sourcePermanentId = sourcePermanentId;
            return this;
        }

        public Builder followUp(LibrarySearchFollowUp followUp) {
            this.followUp = followUp;
            return this;
        }

        public Builder grantHaste(boolean grantHaste) {
            this.grantHaste = grantHaste;
            return this;
        }

        public Builder sacrificeAtEndStep(boolean sacrificeAtEndStep) {
            this.sacrificeAtEndStep = sacrificeAtEndStep;
            return this;
        }

        public Builder returnToHandAtEndStep(boolean returnToHandAtEndStep) {
            this.returnToHandAtEndStep = returnToHandAtEndStep;
            return this;
        }

        public Builder enterWithCounters(EnterWithCountersEffect enterWithCounters) {
            this.enterWithCounters = enterWithCounters;
            return this;
        }

        public Builder repeatUntilDecline(boolean repeatUntilDecline) {
            this.repeatUntilDecline = repeatUntilDecline;
            return this;
        }

        public Builder sourceSideboard(boolean sourceSideboard) {
            this.sourceSideboard = sourceSideboard;
            return this;
        }

        public Builder allowCastFromLibraryWhileSearching(boolean allowCastFromLibraryWhileSearching) {
            this.allowCastFromLibraryWhileSearching = allowCastFromLibraryWhileSearching;
            return this;
        }

        public Builder battlefieldIfChosenTapped(boolean battlefieldIfChosenTapped) {
            this.battlefieldIfChosenTapped = battlefieldIfChosenTapped;
            return this;
        }

        /** Holds selected battlefield cards until a bounded multi-pick flow completes. */
        public Builder placeBattlefieldCardsSimultaneously(boolean placeBattlefieldCardsSimultaneously) {
            this.placeBattlefieldCardsSimultaneously = placeBattlefieldCardsSimultaneously;
            return this;
        }

        /** Puts the final selected card into hand after the accumulated battlefield cards. */
        public Builder finalCardToHand(boolean finalCardToHand) {
            this.finalCardToHand = finalCardToHand;
            return this;
        }

        public Builder grantExilePlayPermission(boolean grantExilePlayPermission) {
            this.grantExilePlayPermission = grantExilePlayPermission;
            return this;
        }

        /** Whether a granted exile play permission lets mana of any type be spent (the default) or none. */
        public Builder allowAnyManaType(boolean allowAnyManaType) {
            return exileManaSpending(allowAnyManaType ? AnyManaSpending.ANY_TYPE : AnyManaSpending.NONE);
        }

        /** How a granted exile play permission lets mana be spent to cast the card. */
        public Builder exileManaSpending(AnyManaSpending exileManaSpending) {
            this.exileManaSpending = exileManaSpending;
            return this;
        }

        public Builder exilePlayPermissionFilter(CardPredicate exilePlayPermissionFilter) {
            this.exilePlayPermissionFilter = exilePlayPermissionFilter;
            return this;
        }

        public Builder mayCastManaValueAtMost(Integer mayCastManaValueAtMost) {
            this.mayCastManaValueAtMost = mayCastManaValueAtMost;
            return this;
        }

        public Builder returnToHandAtControllerEndStepId(UUID returnToHandAtControllerEndStepId) {
            this.returnToHandAtControllerEndStepId = returnToHandAtControllerEndStepId;
            return this;
        }

        /**
         * The faces each offered card of a {@link LibrarySearchDestination#CAST_WITHOUT_PAYING} choice may be cast as,
         * when the effect allows only some ("an instant or sorcery spell": an adventurer creature card's Adventure, a
         * modal double-faced card's matching face). A card not in the map may be cast as any of its faces.
         */
        public Builder offeredFaces(Map<UUID, Set<SpellFace>> offeredFaces) {
            this.offeredFaces = offeredFaces;
            return this;
        }

        /**
         * Marks the to-hand pick of a {@code LookAtTopCardsEffect} step: the card it puts into the hand is added to the
         * parked entry's {@code StepKind.CHOOSE} step as the pick is answered.
         */
        public Builder recordsChoice(boolean recordsChoice) {
            this.recordsChoice = recordsChoice;
            return this;
        }

        /**
         * The generic mana a {@link LibrarySearchDestination#CAST_WITHOUT_PAYING} choice casts its card for rather than
         * its mana cost ("by paying {1}", CR 118.9), its cost increases and reductions applied to it (CR 601.2f); 0 for
         * a cast without paying its mana cost.
         */
        public Builder castBaseGenericCost(int castBaseGenericCost) {
            this.castBaseGenericCost = castBaseGenericCost;
            return this;
        }

        public LibrarySearchParams build() {
            return new LibrarySearchParams(
                    playerId, decisionPlayerId, cards, reveals, canFailToFind, targetPlayerId, remainingCount,
                    onlySelects, limits, found, sourceCards, reorderRemainingToBottom, reorderRemainingToTop,
                    restToGraveyard, restToExile, restToHand, shuffleAfterSelection, prompt, destination,
                    topLibraryPosition, topLibraryCardLimit, discoverValue, filterCardTypes, attachToPermanentId,
                    battlefieldControllerId, sourcePermanentId, followUp, grantHaste, sacrificeAtEndStep,
                    returnToHandAtEndStep, enterWithCounters, repeatUntilDecline, sourceSideboard,
                    battlefieldIfChosenTapped, placeBattlefieldCardsSimultaneously, finalCardToHand,
                    allowCastFromLibraryWhileSearching, grantExilePlayPermission, exileManaSpending,
                    exilePlayPermissionFilter, mayCastManaValueAtMost, returnToHandAtControllerEndStepId,
                    castOnlyCardIds, offeredFaces, recordsChoice, castBaseGenericCost);
        }
    }
}
