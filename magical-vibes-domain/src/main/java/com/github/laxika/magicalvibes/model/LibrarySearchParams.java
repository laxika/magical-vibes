package com.github.laxika.magicalvibes.model;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import com.github.laxika.magicalvibes.model.effect.AnimatePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.EnterWithCountersEffect;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;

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
        List<Card> accumulatedCards,
        String filterCardName,
        UUID attachToPlayerId,
        UUID attachToPermanentId,
        UUID battlefieldControllerId,
        CardPredicate filterPredicate,
        UUID sourcePermanentId,
        LibrarySearchFollowUp followUp,
        boolean requireDifferentNames,
        boolean requireDifferentPowers,
        Integer manaValueBoundValue,
        boolean manaValueExact,
        Integer totalManaValueBound,
        List<String> excludedCardNames,
        boolean grantHaste,
        boolean sacrificeAtEndStep,
        boolean exileAtEndStep,
        boolean returnToHandAtEndStep,
        AnimatePermanentsEffect animateFound,
        CounterType battlefieldCounter,
        EnterWithCountersEffect enterWithCounters,
        boolean repeatUntilDecline,
        boolean sourceSideboard,
        CardSubtype battlefieldIfChosenBeholdType,
        boolean battlefieldIfChosenTapped,
        boolean battlefieldIfOpponentControlsMoreLands,
        boolean placeBattlefieldCardsSimultaneously,
        boolean finalCardToHand,
        boolean allowCastFromLibraryWhileSearching,
        boolean grantExilePlayPermission,
        AnyManaSpending exileManaSpending,
        CardPredicate exilePlayPermissionFilter,
        Integer mayCastManaValueAtMost,
        UUID returnToHandAtControllerEndStepId,
        boolean requireSharedLandType,
        Set<UUID> castOnlyCardIds,
        java.util.Map<UUID, Set<SpellFace>> offeredFaces,
        boolean recordsChoice,
        int castBaseGenericCost
) {
    public LibrarySearchParams {
        if (followUp == null) {
            followUp = LibrarySearchFollowUp.NONE;
        }
        castOnlyCardIds = castOnlyCardIds == null ? Set.of() : Set.copyOf(castOnlyCardIds);
        offeredFaces = offeredFaces == null ? java.util.Map.of() : java.util.Map.copyOf(offeredFaces);
        if (excludedCardNames == null) {
            excludedCardNames = List.of();
        } else {
            excludedCardNames = List.copyOf(excludedCardNames);
        }
    }

    public static Builder builder(UUID playerId, List<Card> cards) {
        return new Builder(playerId, cards);
    }

    /** Returns a copy with a different searchable card list (all other fields unchanged). */
    public LibrarySearchParams withCards(List<Card> newCards) {
        return new LibrarySearchParams(playerId, decisionPlayerId, newCards, reveals, canFailToFind, targetPlayerId,
                remainingCount, sourceCards, reorderRemainingToBottom, reorderRemainingToTop,
                restToGraveyard, restToExile, restToHand, shuffleAfterSelection, prompt, destination, topLibraryPosition, topLibraryCardLimit, discoverValue, filterCardTypes,
                accumulatedCards, filterCardName, attachToPlayerId, attachToPermanentId,
                battlefieldControllerId,
                filterPredicate, sourcePermanentId, followUp, requireDifferentNames, requireDifferentPowers,
                manaValueBoundValue, manaValueExact, totalManaValueBound, excludedCardNames, grantHaste, sacrificeAtEndStep, exileAtEndStep,
                returnToHandAtEndStep, animateFound, battlefieldCounter, enterWithCounters, repeatUntilDecline, sourceSideboard,
                battlefieldIfChosenBeholdType,
                battlefieldIfChosenTapped, battlefieldIfOpponentControlsMoreLands,
                placeBattlefieldCardsSimultaneously, finalCardToHand, allowCastFromLibraryWhileSearching,
                grantExilePlayPermission, exileManaSpending, exilePlayPermissionFilter, mayCastManaValueAtMost, returnToHandAtControllerEndStepId, requireSharedLandType, castOnlyCardIds, offeredFaces, recordsChoice, castBaseGenericCost);
    }

    /** The same search, which may or may not end with no card found. */
    public LibrarySearchParams withCanFailToFind(boolean mayFindNothing) {
        return new LibrarySearchParams(playerId, decisionPlayerId, cards, reveals, mayFindNothing, targetPlayerId,
                remainingCount, sourceCards, reorderRemainingToBottom, reorderRemainingToTop,
                restToGraveyard, restToExile, restToHand, shuffleAfterSelection, prompt, destination, topLibraryPosition, topLibraryCardLimit, discoverValue, filterCardTypes,
                accumulatedCards, filterCardName, attachToPlayerId, attachToPermanentId,
                battlefieldControllerId,
                filterPredicate, sourcePermanentId, followUp, requireDifferentNames, requireDifferentPowers,
                manaValueBoundValue, manaValueExact, totalManaValueBound, excludedCardNames, grantHaste, sacrificeAtEndStep, exileAtEndStep,
                returnToHandAtEndStep, animateFound, battlefieldCounter, enterWithCounters, repeatUntilDecline, sourceSideboard,
                battlefieldIfChosenBeholdType,
                battlefieldIfChosenTapped, battlefieldIfOpponentControlsMoreLands,
                placeBattlefieldCardsSimultaneously, finalCardToHand, allowCastFromLibraryWhileSearching,
                grantExilePlayPermission, exileManaSpending, exilePlayPermissionFilter, mayCastManaValueAtMost, returnToHandAtControllerEndStepId, requireSharedLandType, castOnlyCardIds, offeredFaces, recordsChoice, castBaseGenericCost);
    }

    /** Continues the same search with updated follow-up state and unchanged search permissions. */
    public LibrarySearchParams withFollowUp(LibrarySearchFollowUp updatedFollowUp) {
        return new LibrarySearchParams(playerId, decisionPlayerId, cards, reveals, canFailToFind, targetPlayerId,
                remainingCount, sourceCards, reorderRemainingToBottom, reorderRemainingToTop,
                restToGraveyard, restToExile, restToHand, shuffleAfterSelection, prompt, destination, topLibraryPosition,
                topLibraryCardLimit, discoverValue, filterCardTypes, accumulatedCards, filterCardName,
                attachToPlayerId, attachToPermanentId, battlefieldControllerId, filterPredicate,
                sourcePermanentId, updatedFollowUp, requireDifferentNames, requireDifferentPowers,
                manaValueBoundValue, manaValueExact, totalManaValueBound, excludedCardNames,
                grantHaste, sacrificeAtEndStep, exileAtEndStep, returnToHandAtEndStep, animateFound,
                battlefieldCounter, enterWithCounters, repeatUntilDecline,
                sourceSideboard, battlefieldIfChosenBeholdType,
                battlefieldIfChosenTapped, battlefieldIfOpponentControlsMoreLands,
                placeBattlefieldCardsSimultaneously, finalCardToHand, allowCastFromLibraryWhileSearching,
                grantExilePlayPermission, exileManaSpending, exilePlayPermissionFilter, mayCastManaValueAtMost,
                returnToHandAtControllerEndStepId, requireSharedLandType, castOnlyCardIds, offeredFaces, recordsChoice, castBaseGenericCost);
    }

    /** Marks cards offered only to be cast during the search; choosing one casts it instead of finding it. */
    public LibrarySearchParams withCastOnlyCardIds(Set<UUID> ids) {
        return new LibrarySearchParams(playerId, decisionPlayerId, cards, reveals, canFailToFind, targetPlayerId,
                remainingCount, sourceCards, reorderRemainingToBottom, reorderRemainingToTop,
                restToGraveyard, restToExile, restToHand, shuffleAfterSelection, prompt, destination, topLibraryPosition, topLibraryCardLimit, discoverValue, filterCardTypes,
                accumulatedCards, filterCardName, attachToPlayerId, attachToPermanentId,
                battlefieldControllerId,
                filterPredicate, sourcePermanentId, followUp, requireDifferentNames, requireDifferentPowers,
                manaValueBoundValue, manaValueExact, totalManaValueBound, excludedCardNames, grantHaste, sacrificeAtEndStep, exileAtEndStep,
                returnToHandAtEndStep, animateFound, battlefieldCounter, enterWithCounters, repeatUntilDecline, sourceSideboard,
                battlefieldIfChosenBeholdType,
                battlefieldIfChosenTapped, battlefieldIfOpponentControlsMoreLands,
                placeBattlefieldCardsSimultaneously, finalCardToHand, allowCastFromLibraryWhileSearching,
                grantExilePlayPermission, exileManaSpending, exilePlayPermissionFilter, mayCastManaValueAtMost, returnToHandAtControllerEndStepId, requireSharedLandType, ids,
                offeredFaces, recordsChoice, castBaseGenericCost);
    }

    public LibrarySearchParams withAllowCastFromLibraryWhileSearching(boolean allow) {
        return new LibrarySearchParams(playerId, decisionPlayerId, cards, reveals, canFailToFind, targetPlayerId,
                remainingCount, sourceCards, reorderRemainingToBottom, reorderRemainingToTop,
                restToGraveyard, restToExile, restToHand, shuffleAfterSelection, prompt, destination, topLibraryPosition, topLibraryCardLimit, discoverValue, filterCardTypes,
                accumulatedCards, filterCardName, attachToPlayerId, attachToPermanentId,
                battlefieldControllerId,
                filterPredicate, sourcePermanentId, followUp, requireDifferentNames, requireDifferentPowers,
                manaValueBoundValue, manaValueExact, totalManaValueBound, excludedCardNames, grantHaste, sacrificeAtEndStep, exileAtEndStep,
                returnToHandAtEndStep, animateFound, battlefieldCounter, enterWithCounters, repeatUntilDecline,
                sourceSideboard, battlefieldIfChosenBeholdType,
                battlefieldIfChosenTapped, battlefieldIfOpponentControlsMoreLands,
                placeBattlefieldCardsSimultaneously, finalCardToHand, allow,
                grantExilePlayPermission, exileManaSpending, exilePlayPermissionFilter, mayCastManaValueAtMost, returnToHandAtControllerEndStepId, requireSharedLandType, castOnlyCardIds, offeredFaces, recordsChoice, castBaseGenericCost);
    }

    public LibrarySearchParams withRemainingCount(int count) {
        return new LibrarySearchParams(playerId, decisionPlayerId, cards, reveals, canFailToFind, targetPlayerId,
                count, sourceCards, reorderRemainingToBottom, reorderRemainingToTop,
                restToGraveyard, restToExile, restToHand, shuffleAfterSelection, prompt, destination, topLibraryPosition, topLibraryCardLimit, discoverValue, filterCardTypes,
                accumulatedCards, filterCardName, attachToPlayerId, attachToPermanentId,
                battlefieldControllerId, filterPredicate, sourcePermanentId, followUp, requireDifferentNames, requireDifferentPowers,
                manaValueBoundValue, manaValueExact, totalManaValueBound, excludedCardNames, grantHaste, sacrificeAtEndStep, exileAtEndStep,
                returnToHandAtEndStep, animateFound, battlefieldCounter, enterWithCounters, repeatUntilDecline,
                sourceSideboard, battlefieldIfChosenBeholdType,
                battlefieldIfChosenTapped, battlefieldIfOpponentControlsMoreLands,
                placeBattlefieldCardsSimultaneously,
                finalCardToHand, allowCastFromLibraryWhileSearching, grantExilePlayPermission, exileManaSpending, exilePlayPermissionFilter,
                mayCastManaValueAtMost, returnToHandAtControllerEndStepId, requireSharedLandType, castOnlyCardIds, offeredFaces, recordsChoice, castBaseGenericCost);
    }

    public LibrarySearchParams withDecisionPlayerId(UUID decisionPlayerId) {
        return new LibrarySearchParams(playerId, decisionPlayerId, cards, reveals, canFailToFind, targetPlayerId,
                remainingCount, sourceCards, reorderRemainingToBottom, reorderRemainingToTop,
                restToGraveyard, restToExile, restToHand, shuffleAfterSelection, prompt, destination, topLibraryPosition, topLibraryCardLimit, discoverValue, filterCardTypes,
                accumulatedCards, filterCardName, attachToPlayerId, attachToPermanentId,
                battlefieldControllerId, filterPredicate, sourcePermanentId, followUp, requireDifferentNames, requireDifferentPowers,
                manaValueBoundValue, manaValueExact, totalManaValueBound, excludedCardNames, grantHaste, sacrificeAtEndStep, exileAtEndStep,
                returnToHandAtEndStep, animateFound, battlefieldCounter, enterWithCounters, repeatUntilDecline,
                sourceSideboard, battlefieldIfChosenBeholdType,
                battlefieldIfChosenTapped, battlefieldIfOpponentControlsMoreLands,
                placeBattlefieldCardsSimultaneously,
                finalCardToHand, allowCastFromLibraryWhileSearching, grantExilePlayPermission, exileManaSpending, exilePlayPermissionFilter,
                mayCastManaValueAtMost, returnToHandAtControllerEndStepId, requireSharedLandType, castOnlyCardIds, offeredFaces, recordsChoice, castBaseGenericCost);
    }

    public LibrarySearchParams withExcludedCardNames(List<String> names) {
        return new LibrarySearchParams(playerId, decisionPlayerId, cards, reveals, canFailToFind, targetPlayerId,
                remainingCount, sourceCards, reorderRemainingToBottom, reorderRemainingToTop,
                restToGraveyard, restToExile, restToHand, shuffleAfterSelection, prompt, destination, topLibraryPosition, topLibraryCardLimit, discoverValue, filterCardTypes,
                accumulatedCards, filterCardName, attachToPlayerId, attachToPermanentId,
                battlefieldControllerId, filterPredicate, sourcePermanentId, followUp, requireDifferentNames, requireDifferentPowers,
                manaValueBoundValue, manaValueExact, totalManaValueBound, names, grantHaste, sacrificeAtEndStep, exileAtEndStep,
                returnToHandAtEndStep, animateFound, battlefieldCounter, enterWithCounters, repeatUntilDecline,
                sourceSideboard, battlefieldIfChosenBeholdType,
                battlefieldIfChosenTapped, battlefieldIfOpponentControlsMoreLands,
                placeBattlefieldCardsSimultaneously,
                finalCardToHand, allowCastFromLibraryWhileSearching, grantExilePlayPermission, exileManaSpending, exilePlayPermissionFilter,
                mayCastManaValueAtMost, returnToHandAtControllerEndStepId, requireSharedLandType, castOnlyCardIds, offeredFaces, recordsChoice, castBaseGenericCost);
    }

    /** Returns a copy recording the cards already chosen in this search (used for total mana value bounds). */
    public LibrarySearchParams withAccumulatedCards(List<Card> newAccumulatedCards) {
        return new LibrarySearchParams(playerId, decisionPlayerId, cards, reveals, canFailToFind, targetPlayerId,
                remainingCount, sourceCards, reorderRemainingToBottom, reorderRemainingToTop,
                restToGraveyard, restToExile, restToHand, shuffleAfterSelection, prompt, destination, topLibraryPosition, topLibraryCardLimit, discoverValue, filterCardTypes,
                newAccumulatedCards, filterCardName, attachToPlayerId, attachToPermanentId,
                battlefieldControllerId, filterPredicate, sourcePermanentId, followUp, requireDifferentNames, requireDifferentPowers,
                manaValueBoundValue, manaValueExact, totalManaValueBound, excludedCardNames, grantHaste, sacrificeAtEndStep, exileAtEndStep,
                returnToHandAtEndStep, animateFound, battlefieldCounter, enterWithCounters, repeatUntilDecline,
                sourceSideboard, battlefieldIfChosenBeholdType,
                battlefieldIfChosenTapped, battlefieldIfOpponentControlsMoreLands,
                placeBattlefieldCardsSimultaneously,
                finalCardToHand, allowCastFromLibraryWhileSearching, grantExilePlayPermission, exileManaSpending, exilePlayPermissionFilter,
                mayCastManaValueAtMost, returnToHandAtControllerEndStepId, requireSharedLandType, castOnlyCardIds, offeredFaces, recordsChoice, castBaseGenericCost);
    }

    public static class Builder {
        private final UUID playerId;
        private final List<Card> cards;
        private UUID decisionPlayerId;
        private boolean reveals;
        private boolean canFailToFind;
        private UUID targetPlayerId;
        private int remainingCount;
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
        private List<Card> accumulatedCards = List.of();
        private String filterCardName;
        private UUID attachToPlayerId;
        private UUID attachToPermanentId;
        private UUID battlefieldControllerId;
        private CardPredicate filterPredicate;
        private UUID sourcePermanentId;
        private LibrarySearchFollowUp followUp = LibrarySearchFollowUp.NONE;
        private boolean requireDifferentNames;
        private boolean requireDifferentPowers;
        private Integer manaValueBoundValue;
        private boolean manaValueExact;
        private Integer totalManaValueBound;
        private List<String> excludedCardNames = List.of();
        private boolean grantHaste;
        private boolean sacrificeAtEndStep;
        private boolean exileAtEndStep;
        private boolean returnToHandAtEndStep;
        private AnimatePermanentsEffect animateFound;
        private CounterType battlefieldCounter;
        private EnterWithCountersEffect enterWithCounters;
        private boolean repeatUntilDecline;
        private boolean sourceSideboard;
        private CardSubtype battlefieldIfChosenBeholdType;
        private boolean battlefieldIfChosenTapped;
        private boolean battlefieldIfOpponentControlsMoreLands;
        private boolean placeBattlefieldCardsSimultaneously;
        private boolean finalCardToHand;
        private boolean allowCastFromLibraryWhileSearching;
        private boolean grantExilePlayPermission = true;
        private AnyManaSpending exileManaSpending = AnyManaSpending.ANY_TYPE;
        private CardPredicate exilePlayPermissionFilter;
        private Integer mayCastManaValueAtMost;
        private UUID returnToHandAtControllerEndStepId;
        private boolean requireSharedLandType;
        private Set<UUID> castOnlyCardIds = Set.of();
        private java.util.Map<UUID, Set<SpellFace>> offeredFaces = java.util.Map.of();
        private boolean recordsChoice;
        private int castBaseGenericCost;

        private Builder(UUID playerId, List<Card> cards) {
            this.playerId = playerId;
            this.cards = cards;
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

        public Builder accumulatedCards(List<Card> accumulatedCards) {
            this.accumulatedCards = accumulatedCards;
            return this;
        }

        public Builder filterCardName(String filterCardName) {
            this.filterCardName = filterCardName;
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

        public Builder filterPredicate(CardPredicate filterPredicate) {
            this.filterPredicate = filterPredicate;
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

        public Builder requireDifferentNames(boolean requireDifferentNames) {
            this.requireDifferentNames = requireDifferentNames;
            return this;
        }

        public Builder requireDifferentPowers(boolean requireDifferentPowers) {
            this.requireDifferentPowers = requireDifferentPowers;
            return this;
        }

        public Builder manaValueBound(Integer manaValueBoundValue, boolean manaValueExact) {
            this.manaValueBoundValue = manaValueBoundValue;
            this.manaValueExact = manaValueExact;
            return this;
        }

        public Builder totalManaValueBound(Integer totalManaValueBound) {
            this.totalManaValueBound = totalManaValueBound;
            return this;
        }

        public Builder excludedCardNames(List<String> excludedCardNames) {
            this.excludedCardNames = excludedCardNames == null ? List.of() : excludedCardNames;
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

        public Builder exileAtEndStep(boolean exileAtEndStep) {
            this.exileAtEndStep = exileAtEndStep;
            return this;
        }

        public Builder returnToHandAtEndStep(boolean returnToHandAtEndStep) {
            this.returnToHandAtEndStep = returnToHandAtEndStep;
            return this;
        }

        public Builder animateFound(AnimatePermanentsEffect animateFound) {
            this.animateFound = animateFound;
            return this;
        }

        public Builder battlefieldCounter(CounterType battlefieldCounter) {
            this.battlefieldCounter = battlefieldCounter;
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

        public Builder battlefieldIfChosenBeholdType(CardSubtype battlefieldIfChosenBeholdType) {
            this.battlefieldIfChosenBeholdType = battlefieldIfChosenBeholdType;
            return this;
        }

        public Builder battlefieldIfChosenTapped(boolean battlefieldIfChosenTapped) {
            this.battlefieldIfChosenTapped = battlefieldIfChosenTapped;
            return this;
        }

        public Builder battlefieldIfOpponentControlsMoreLands(boolean battlefieldIfOpponentControlsMoreLands) {
            this.battlefieldIfOpponentControlsMoreLands = battlefieldIfOpponentControlsMoreLands;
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
         * Marks an optional "you may search" prompt: declining it means the player never searched,
         * so their library is not shuffled.
         */

        /**
         * Each later pick of a multi-card search must share a land type with every card already picked
         * ("up to two basic land cards that share a land type").
         */
        public Builder requireSharedLandType(boolean requireSharedLandType) {
            this.requireSharedLandType = requireSharedLandType;
            return this;
        }

        /**
         * The faces each offered card of a {@link LibrarySearchDestination#CAST_WITHOUT_PAYING} choice may be cast as,
         * when the effect allows only some ("an instant or sorcery spell": an adventurer creature card's Adventure, a
         * modal double-faced card's matching face). A card not in the map may be cast as any of its faces.
         */
        public Builder offeredFaces(java.util.Map<UUID, Set<SpellFace>> offeredFaces) {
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
            return new LibrarySearchParams(playerId, decisionPlayerId, cards, reveals, canFailToFind, targetPlayerId,
                    remainingCount, sourceCards, reorderRemainingToBottom, reorderRemainingToTop,
                    restToGraveyard, restToExile, restToHand, shuffleAfterSelection, prompt, destination, topLibraryPosition, topLibraryCardLimit, discoverValue, filterCardTypes,
                    accumulatedCards, filterCardName, attachToPlayerId, attachToPermanentId,
                    battlefieldControllerId,
                    filterPredicate, sourcePermanentId, followUp, requireDifferentNames, requireDifferentPowers,
                    manaValueBoundValue, manaValueExact, totalManaValueBound, excludedCardNames, grantHaste, sacrificeAtEndStep, exileAtEndStep,
                    returnToHandAtEndStep, animateFound, battlefieldCounter, enterWithCounters, repeatUntilDecline, sourceSideboard,
                    battlefieldIfChosenBeholdType,
                    battlefieldIfChosenTapped, battlefieldIfOpponentControlsMoreLands,
                    placeBattlefieldCardsSimultaneously, finalCardToHand, allowCastFromLibraryWhileSearching,
                    grantExilePlayPermission, exileManaSpending, exilePlayPermissionFilter, mayCastManaValueAtMost, returnToHandAtControllerEndStepId, requireSharedLandType, castOnlyCardIds, offeredFaces, recordsChoice, castBaseGenericCost);
        }
    }
}
