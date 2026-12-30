package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardNames;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.condition.ActivePlayerIsMonarch;
import com.github.laxika.magicalvibes.model.condition.AllNonartifactCreaturesShareColor;
import com.github.laxika.magicalvibes.model.condition.AnotherCreatureOnBattlefield;
import com.github.laxika.magicalvibes.model.condition.CanBeholdSubtype;
import com.github.laxika.magicalvibes.model.condition.CardTypesAmongControlledPermanentsAndGraveyardAtLeast;
import com.github.laxika.magicalvibes.model.condition.ChosenColorStrictlyMostCommonAmongOpponentNontokens;
import com.github.laxika.magicalvibes.model.condition.ColorMostCommonAmongAllPermanents;
import com.github.laxika.magicalvibes.model.condition.ControllerControlsCommander;
import com.github.laxika.magicalvibes.model.condition.ControllerControlsMorePermanentsThanEachOtherPlayer;
import com.github.laxika.magicalvibes.model.condition.ControllerControlsOwnCommander;
import com.github.laxika.magicalvibes.model.condition.ControllerControlsPrimeNumberOfLands;
import com.github.laxika.magicalvibes.model.condition.ControllerHasBoon;
import com.github.laxika.magicalvibes.model.condition.ControllerHasCityBlessing;
import com.github.laxika.magicalvibes.model.condition.ControllerHasCompletedDungeon;
import com.github.laxika.magicalvibes.model.condition.ControllerHasEmblem;
import com.github.laxika.magicalvibes.model.condition.ControllerHasEnduringStory;
import com.github.laxika.magicalvibes.model.condition.ControllerHasInitiative;
import com.github.laxika.magicalvibes.model.condition.ControllerIsMonarch;
import com.github.laxika.magicalvibes.model.condition.ControllerIsNotStartingPlayer;
import com.github.laxika.magicalvibes.model.condition.ControllerIsStartingPlayer;
import com.github.laxika.magicalvibes.model.condition.ControllerMaximumHandSizeOtherThanSeven;
import com.github.laxika.magicalvibes.model.condition.ControllerOwnsCardInExile;
import com.github.laxika.magicalvibes.model.condition.ControllerRingLevelAtLeast;
import com.github.laxika.magicalvibes.model.condition.ControllerWasNotStartingPlayer;
import com.github.laxika.magicalvibes.model.condition.ControlsAnotherPermanent;
import com.github.laxika.magicalvibes.model.condition.ControlsDistinctUnlockedRoomNamesCount;
import com.github.laxika.magicalvibes.model.condition.ControlsPermanent;
import com.github.laxika.magicalvibes.model.condition.ControlsPermanentsWithSameName;
import com.github.laxika.magicalvibes.model.condition.ControlsVillainWithGreaterManaValueThanTarget;
import com.github.laxika.magicalvibes.model.condition.CoolnessAtLeast;
import com.github.laxika.magicalvibes.model.condition.Coven;
import com.github.laxika.magicalvibes.model.condition.FullParty;
import com.github.laxika.magicalvibes.model.condition.MaxSpeed;
import com.github.laxika.magicalvibes.model.condition.Metalcraft;
import com.github.laxika.magicalvibes.model.condition.NoMonarch;
import com.github.laxika.magicalvibes.model.condition.OpponentOwnsCardInExile;
import com.github.laxika.magicalvibes.model.condition.OwnsCardInAllZones;
import com.github.laxika.magicalvibes.model.condition.PlayerCondition;
import com.github.laxika.magicalvibes.model.condition.StartingDeckAtLeast;
import com.github.laxika.magicalvibes.model.condition.TopCardOfLibraryColor;
import com.github.laxika.magicalvibes.model.condition.TopCardOfLibraryMatchesPredicate;
import com.github.laxika.magicalvibes.model.condition.TopCardOfLibraryType;
import com.github.laxika.magicalvibes.model.condition.TotalPermanentCountEven;
import com.github.laxika.magicalvibes.model.effect.IgnoreSourceAuraEffectsUntilEndOfTurnEffect;
import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.layer.CharacteristicState;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.room.RoomNameSupport;
import com.github.laxika.magicalvibes.service.turn.TurnCleanupService;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

/** Judges each {@link PlayerCondition}, a condition about what players have or control now. */
@RequiredArgsConstructor
final class PlayerConditionEvaluator {

    private static final PermanentIsArtifactPredicate ARTIFACT_FILTER = new PermanentIsArtifactPredicate();
    private static final ThreadLocal<Set<UUID>> COVEN_EVALUATION =
            ThreadLocal.withInitial(HashSet::new);
    private static final ThreadLocal<Set<UUID>> HAND_SIZE_EVALUATION =
            ThreadLocal.withInitial(HashSet::new);

    private final ConditionEvaluationService conditions;
    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final TurnCleanupService turnCleanupService;

    boolean isMet(GameData gameData, PlayerCondition condition, ConditionContext ctx) {
        return switch (condition) {
            case Metalcraft ignored ->
                    isMetalcraftMet(gameData, ctx);
            case MaxSpeed ignored ->
                    ctx.controllerId() != null && gameData.playerSpeeds.getOrDefault(ctx.controllerId(), 0) == 4;
            case CoolnessAtLeast c ->
                    ctx.controllerId() != null
                            && gameData.playerCoolness.getOrDefault(ctx.controllerId(), 0) >= c.threshold();
            case Coven ignored ->
                    isCovenMet(gameData, ctx);
            case FullParty ignored ->
                    AmountEvaluationService.partyIsAlwaysFull(gameData, ctx.controllerId(), gameQueryService)
                            || AmountEvaluationService.partySize(gameData, ctx.controllerId(), gameQueryService) == 4;
            case AnotherCreatureOnBattlefield another -> otherCreatureCount(gameData, ctx) >= another.count();
            case CanBeholdSubtype c ->
                    canBeholdSubtype(gameData, ctx.controllerId(), c.subtype());
            case ControllerRingLevelAtLeast ringLevel ->
                    ctx.controllerId() != null
                            && gameData.ringLevel(ctx.controllerId()) >= ringLevel.minimumLevel();
            case ControllerControlsCommander ignored -> controllerControlsCommander(gameData, ctx);
            case ControllerControlsOwnCommander ignored -> controllerControlsOwnCommander(gameData, ctx);
            case ControlsPermanent c ->
                    controlsMatchingPermanent(gameData, ctx, c.filter());
            case ControlsVillainWithGreaterManaValueThanTarget ignored ->
                    controlsVillainWithGreaterManaValueThanTarget(gameData, ctx);
            case ControlsAnotherPermanent c ->
                    controlsAnotherMatchingPermanent(gameData, ctx, c.filter());
            case ControlsDistinctUnlockedRoomNamesCount c ->
                    countDistinctUnlockedRoomNames(gameData, ctx.controllerId()) >= c.minCount();
            case ControlsPermanentsWithSameName c ->
                    controlsMatchingPermanentsWithSameName(gameData, ctx, c.minCount(), c.filter());
            case NoMonarch ignored ->
                    gameData.monarchPlayerId == null;
            case ControllerHasCityBlessing ignored ->
                    ctx.controllerId() != null && gameData.playersWithCityBlessing.contains(ctx.controllerId());
            case ControllerHasInitiative ignored ->
                    ctx.controllerId() != null && ctx.controllerId().equals(gameData.initiativePlayerId);
            case ControllerHasEnduringStory ignored ->
                    ctx.controllerId() != null && gameData.playersWithEnduringStory.contains(ctx.controllerId());
            case ControllerHasCompletedDungeon completed ->
                    ctx.controllerId() != null && (completed.dungeon() == null
                            ? gameData.playersWhoCompletedDungeon.contains(ctx.controllerId())
                            : gameData.completedDungeonsByPlayer.getOrDefault(ctx.controllerId(), Set.of())
                            .contains(completed.dungeon()));
            case ControllerHasBoon ignored ->
                    ctx.controllerId() != null && gameData.temporaryGlobalTriggeredAbilities.stream()
                            .anyMatch(delayed -> delayed.boon() && ctx.controllerId().equals(delayed.controllerId()));
            case ControllerHasEmblem ignored ->
                    ctx.controllerId() != null
                            && gameData.emblems.stream()
                            .anyMatch(emblem -> ctx.controllerId().equals(emblem.controllerId()));
            case CardTypesAmongControlledPermanentsAndGraveyardAtLeast c ->
                    countCardTypesAmongControlledPermanentsAndGraveyard(gameData, ctx) >= c.threshold();
            case StartingDeckAtLeast c ->
                    startingDeckSize(gameData, ctx.controllerId())
                            >= gameData.format.minimumDeckSize() + c.cardsOverMinimum();
            case ControllerControlsMorePermanentsThanEachOtherPlayer c ->
                    controllerControlsMorePermanentsThanEachOtherPlayer(gameData, ctx.controllerId())
                            && (!c.requireDampingRestrictionActive()
                            || ctx.sourcePermanent() != null
                            && !gameData.ignoresEffectOf(ctx.sourcePermanent().getId(), IgnoreSourceAuraEffectsUntilEndOfTurnEffect.class, ctx.controllerId()));
            case ControllerMaximumHandSizeOtherThanSeven ignored ->
                    isMaximumHandSizeOtherThanSeven(gameData, ctx);
            case ControllerOwnsCardInExile ignored ->
                    controllerOwnsCardInExile(gameData, ctx.controllerId());
            case TotalPermanentCountEven ignored ->
                    totalPermanentCount(gameData) % 2 == 0;
            case OpponentOwnsCardInExile ignored ->
                    opponentOwnsCardInExile(gameData, ctx.controllerId());
            case OwnsCardInAllZones c -> ownsCardInAllZones(gameData, ctx, c.filter());
            case ControllerWasNotStartingPlayer ignored ->
                    ctx.controllerId() != null
                            && gameData.startingPlayerId != null
                            && !ctx.controllerId().equals(gameData.startingPlayerId);
            case ControllerControlsPrimeNumberOfLands ignored ->
                    isPrime(countMatchingControlledPermanents(
                            gameData, ctx.controllerId(), new PermanentIsLandPredicate(), ctx));
            case ControllerIsMonarch ignored ->
                    ctx.controllerId() != null && ctx.controllerId().equals(gameData.monarchPlayerId);
            case ControllerIsStartingPlayer ignored ->
                    ctx.controllerId() != null && ctx.controllerId().equals(gameData.startingPlayerId);
            case ControllerIsNotStartingPlayer ignored ->
                    ctx.controllerId() != null && gameData.startingPlayerId != null
                            && !ctx.controllerId().equals(gameData.startingPlayerId);
            case TopCardOfLibraryColor c ->
                    isTopCardOfLibraryColor(gameData, ctx.controllerId(), c);
            case TopCardOfLibraryMatchesPredicate c ->
                    isTopCardOfLibraryMatchesPredicate(
                            gameData, ctx, firstConditionPlayer(gameData, ctx, c.libraryOwner()), c);
            case TopCardOfLibraryType c ->
                    isTopCardOfLibraryType(gameData, firstConditionPlayer(gameData, ctx, c.libraryOwner()), c);
            case ActivePlayerIsMonarch ignored ->
                    gameData.activePlayerId != null && gameData.activePlayerId.equals(gameData.monarchPlayerId);
            case ChosenColorStrictlyMostCommonAmongOpponentNontokens ignored -> {
                Permanent source = conditions.sourcePermanent(gameData, ctx);
                yield source != null
                        && ChosenColorStrictlyMostCommonAmongOpponentNontokens.isStrictlyMostCommon(
                                gameData, source, ctx.controllerId(),
                                permanent -> GameQueryService.isStaticEvaluationActive()
                                        ? gameQueryService.colorsForStaticEvaluation(gameData, permanent)
                                        : gameQueryService.getEffectiveColors(gameData, permanent));
            }
            case ColorMostCommonAmongAllPermanents c ->
                    isMostCommonPermanentColor(gameData, c.color());
            case AllNonartifactCreaturesShareColor ignored ->
                    allNonartifactCreaturesShareColor(gameData);
        };
    }

    private boolean allNonartifactCreaturesShareColor(GameData gameData) {
        Set<CardColor> sharedColors = EnumSet.allOf(CardColor.class);
        boolean foundCreature = false;
        for (UUID playerId : gameData.orderedPlayerIds) {
            List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
            if (battlefield == null) continue;
            for (Permanent permanent : battlefield) {
                if (!conditions.isCreatureForCondition(gameData, permanent)
                        || isArtifactForCondition(gameData, permanent)) {
                    continue;
                }
                foundCreature = true;
                Set<CardColor> colors = effectiveColorsForCondition(gameData, permanent);
                if (colors.isEmpty()) return false;
                sharedColors.retainAll(colors);
                if (sharedColors.isEmpty()) return false;
            }
        }
        return foundCreature && !sharedColors.isEmpty();
    }

    private boolean isArtifactForCondition(GameData gameData, Permanent permanent) {
        return GameQueryService.isStaticEvaluationActive()
                ? predicateEvaluationService.matchesStaticLeaf(permanent, ARTIFACT_FILTER)
                : gameQueryService.isArtifact(gameData, permanent);
    }

    private Set<CardColor> effectiveColorsForCondition(GameData gameData, Permanent permanent) {
        if (GameQueryService.isStaticEvaluationActive()) {
            CharacteristicState state = LayerSystemService.activeStateFor(permanent.getId());
            if (state != null) return state.getColors();
        }
        return gameQueryService.getEffectiveColors(gameData, permanent);
    }

    private boolean isMostCommonPermanentColor(GameData gameData, CardColor color) {
        Map<CardColor, Integer> counts = new java.util.EnumMap<>(CardColor.class);
        gameData.forEachPermanent((playerId, permanent) -> {
            Set<CardColor> permanentColors = GameQueryService.isStaticEvaluationActive()
                    ? gameQueryService.colorsForStaticEvaluation(gameData, permanent)
                    : gameQueryService.getEffectiveColors(gameData, permanent);
            for (CardColor currentColor : permanentColors) {
                counts.merge(currentColor, 1, Integer::sum);
            }
        });
        int colorCount = counts.getOrDefault(color, 0);
        return counts.values().stream().allMatch(count -> colorCount >= count);
    }

    private int countMatchingControlledPermanents(GameData gameData, UUID playerId,
                                                   PermanentPredicate filter, ConditionContext context) {
        List<Permanent> battlefield = playerId == null ? null : gameData.playerBattlefields.get(playerId);
        if (battlefield == null) return 0;
        int count = 0;
        for (Permanent permanent : battlefield) {
            if (conditions.matchesPermanent(gameData, permanent, filter, context)) {
                count += countContribution(gameData, permanent, filter);
            }
        }
        return count;
    }

    /** True if any opponent controls strictly more lands than the controller (Gift of Estates). */
    private boolean controlsVillainWithGreaterManaValueThanTarget(GameData gameData,
                                                                    ConditionContext ctx) {
        if (ctx.controllerId() == null || ctx.targetId() == null) {
            return false;
        }
        Permanent target = gameQueryService.findPermanentById(gameData, ctx.targetId());
        List<Permanent> battlefield = gameData.playerBattlefields.get(ctx.controllerId());
        if (target == null || battlefield == null) {
            return false;
        }
        PermanentPredicate villain = new PermanentHasSubtypePredicate(CardSubtype.VILLAIN);
        return battlefield.stream()
                .filter(permanent -> conditions.matchesPermanent(gameData, permanent, villain, ctx))
                .anyMatch(permanent -> gameQueryService.getPermanentManaValue(gameData, permanent)
                        > gameQueryService.getPermanentManaValue(gameData, target));
    }

    /**
     * {@link AnotherCreatureOnBattlefield}: how many creatures other than the triggering permanent are on the
     * battlefield, with, while the creatures of one death event are being looked back at (CR 603.10a), the others that
     * died with it (the source excepted).
     */
    private long otherCreatureCount(GameData gameData, ConditionContext ctx) {
        UUID triggeringPermanentId = ctx.triggeringPermanentId();
        Set<UUID> others = new HashSet<>();
        gameData.forEachPermanent((playerId, permanent) -> {
            if (!permanent.getId().equals(triggeringPermanentId) && gameQueryService.isCreature(gameData, permanent)) {
                others.add(permanent.getId());
            }
        });
        gameData.leavingTogether.forEach((id, leaving) -> {
            if (leaving.creature() && !id.equals(triggeringPermanentId) && !id.equals(ctx.sourcePermanentId())
                    && gameQueryService.isCreature(gameData, leaving.permanent())) {
                others.add(id);
            }
        });
        return others.size();
    }

    /** Returns {@code true} if the given permanent is the condition's own source. */
    private boolean isSource(Permanent permanent, ConditionContext ctx) {
        if (ctx.sourcePermanentId() != null) {
            return permanent.getId().equals(ctx.sourcePermanentId());
        }
        return ctx.sourceCard() != null && permanent.getCard() == ctx.sourceCard();
    }

    /**
     * Metalcraft: three or more controlled artifacts. Static bonus computation cannot call the
     * general artifact check — it re-enters static bonus computation — so it counts through
     * {@link PredicateEvaluationService#matchesStaticLeaf}, which reads the layer-4 state
     * already computed for the in-flight pass (CR 613.1d). Counting printed types only made an
     * Equipment's "equipped creature is an artifact" invisible here while the layered
     * {@code isCreature} path saw it, animating a Rusted Relic as a 0/0 that then died to
     * CR 704.5f.
     */
    private boolean isMetalcraftMet(GameData gameData, ConditionContext ctx) {
        // No controller (e.g. static self bonus computed while the permanent is being removed):
        // controller-dependent conditions are simply not met
        if (ctx.controllerId() == null) return false;
        if (!GameQueryService.isStaticEvaluationActive()) {
            return gameQueryService.isMetalcraftMet(gameData, ctx.controllerId());
        }
        List<Permanent> battlefield = gameData.playerBattlefields.get(ctx.controllerId());
        if (battlefield == null) return false;
        return battlefield.stream()
                .filter(permanent -> predicateEvaluationService.matchesStaticLeaf(permanent, ARTIFACT_FILTER))
                .limit(3)
                .count() >= 3;
    }

    /**
     * Whether the controller has a maximum hand size other than seven. Computing the maximum hand size
     * reads the active static abilities of the controller's permanents, which can evaluate this same
     * condition again (Learned Learner); the nested evaluation is treated as unmet so it cannot recurse.
     */
    private boolean isMaximumHandSizeOtherThanSeven(GameData gameData, ConditionContext ctx) {
        if (ctx.controllerId() == null || turnCleanupService == null) return false;
        Set<UUID> evaluating = HAND_SIZE_EVALUATION.get();
        if (!evaluating.add(ctx.controllerId())) return false;
        try {
            return !turnCleanupService.hasNoMaximumHandSize(gameData, ctx.controllerId())
                    && turnCleanupService.getMaxHandSize(gameData, ctx.controllerId()) != 7;
        } finally {
            evaluating.remove(ctx.controllerId());
            if (evaluating.isEmpty()) {
                HAND_SIZE_EVALUATION.remove();
            }
        }
    }

    /** Coven: three or more controlled creatures with different effective powers. */
    private boolean isCovenMet(GameData gameData, ConditionContext ctx) {
        if (ctx.controllerId() == null) return false;
        if (!GameQueryService.isStaticEvaluationActive()) {
            return gameQueryService.isCovenMet(gameData, ctx.controllerId());
        }
        Set<UUID> evaluatingControllers = COVEN_EVALUATION.get();
        if (!evaluatingControllers.add(ctx.controllerId())) {
            List<Permanent> battlefield = gameData.playerBattlefields.get(ctx.controllerId());
            if (battlefield == null) return false;
            return battlefield.stream()
                    .filter(permanent -> predicateEvaluationService.matchesStaticLeaf(
                            permanent, ConditionEvaluationService.CREATURE_FILTER))
                    .map(gameQueryService::powerFromStaticBoard)
                    .distinct()
                    .limit(3)
                    .count() >= 3;
        }
        try {
            return gameQueryService.isCovenMet(gameData, ctx.controllerId());
        } finally {
            evaluatingControllers.remove(ctx.controllerId());
            if (evaluatingControllers.isEmpty()) {
                COVEN_EVALUATION.remove();
            }
        }
    }

    private boolean controlsMatchingPermanent(GameData gameData, ConditionContext ctx, PermanentPredicate filter) {
        if (ctx.controllerId() == null) return false;
        List<Permanent> battlefield = gameData.playerBattlefields.get(ctx.controllerId());
        if (battlefield == null) return false;
        return battlefield.stream().anyMatch(p -> conditions.matchesPermanent(gameData, p, filter, ctx));
    }

    private boolean controllerControlsOwnCommander(GameData gameData, ConditionContext ctx) {
        UUID controllerId = ctx.controllerId();
        if (controllerId == null) return false;

        List<Permanent> battlefield = gameData.playerBattlefields.get(controllerId);
        if (battlefield == null) return false;

        return battlefield.stream().anyMatch(permanent -> gameData.isCommanderOf(controllerId, permanent));
    }

    private boolean controllerControlsCommander(GameData gameData, ConditionContext ctx) {
        UUID controllerId = ctx.controllerId();
        if (controllerId == null) return false;

        List<Permanent> battlefield = gameData.playerBattlefields.get(controllerId);
        if (battlefield == null) return false;

        // A commander counts whoever owns it: "if you control a commander" only looks at control
        return battlefield.stream().anyMatch(permanent -> !gameData.commanderCardsOf(permanent).isEmpty());
    }

    private boolean controllerControlsMorePermanentsThanEachOtherPlayer(GameData gameData, UUID controllerId) {
        if (controllerId == null) return false;
        int controllerCount = gameData.playerBattlefields.getOrDefault(controllerId, List.of()).size();
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (!playerId.equals(controllerId)
                    && controllerCount <= gameData.playerBattlefields.getOrDefault(playerId, List.of()).size()) {
                return false;
            }
        }
        return true;
    }

    private boolean controlsAnotherMatchingPermanent(GameData gameData, ConditionContext ctx, PermanentPredicate filter) {
        if (ctx.controllerId() == null) return false;
        List<Permanent> battlefield = gameData.playerBattlefields.get(ctx.controllerId());
        if (battlefield == null) return false;
        return battlefield.stream()
                .anyMatch(p -> !isSource(p, ctx) && conditions.matchesPermanent(gameData, p, filter, ctx));
    }

    private static boolean isPrime(int number) {
        if (number < 2) return false;
        for (int divisor = 2; divisor * divisor <= number; divisor++) {
            if (number % divisor == 0) return false;
        }
        return true;
    }

    private long countDistinctUnlockedRoomNames(GameData gameData, java.util.UUID controllerId) {
        if (controllerId == null) return 0;
        List<Permanent> battlefield = gameData.playerBattlefields.get(controllerId);
        if (battlefield == null) return 0;

        Set<String> names = new HashSet<>();
        for (Permanent permanent : battlefield) {
            if (!gameQueryService.hasEffectiveSubtype(gameData, permanent, CardSubtype.ROOM)) continue;
            names.addAll(RoomNameSupport.unlockedDoorNames(permanent));
        }
        return names.size();
    }

    private int countContribution(GameData gameData, Permanent permanent, PermanentPredicate filter) {
        return CreatureCountSupport.countsCreatures(filter)
                ? CreatureCountSupport.creatureCount(gameData, permanent, gameQueryService) : 1;
    }

    private boolean ownsCardInAllZones(GameData gameData, ConditionContext ctx, CardPredicate filter) {
        UUID controllerId = ctx.controllerId();
        if (controllerId == null) return false;

        if (!containsMatchingNontokenCard(LayerSystemService.handOf(gameData, controllerId), gameData, ctx, filter)
                || !containsMatchingNontokenCard(gameData.playerGraveyards.get(controllerId), gameData, ctx, filter)) {
            return false;
        }

        boolean ownsMatchingCardInExile;
        synchronized (gameData.exiledCards) {
            ownsMatchingCardInExile = gameData.exiledCards.stream()
                    .filter(entry -> controllerId.equals(entry.ownerId()) && !entry.faceDown())
                    .map(ExiledCardEntry::card)
                    .anyMatch(card -> isMatchingNontokenCard(gameData, ctx, card, filter));
        }
        if (!ownsMatchingCardInExile) return false;

        for (UUID playerId : gameData.orderedPlayerIds) {
            List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
            if (battlefield == null) continue;
            for (Permanent permanent : battlefield) {
                if (permanent.getCard().isToken() || permanent.isFaceDown()
                        || !isMatchingCard(gameData, ctx, permanent.getCard(), filter)) {
                    continue;
                }
                UUID ownerId = gameData.stolenCreatures.getOrDefault(permanent.getId(), playerId);
                if (controllerId.equals(ownerId)) return true;
            }
        }
        return false;
    }

    private boolean containsMatchingNontokenCard(List<Card> cards, GameData gameData,
                                                  ConditionContext ctx, CardPredicate filter) {
        return cards != null && cards.stream()
                .anyMatch(card -> isMatchingNontokenCard(gameData, ctx, card, filter));
    }

    private boolean isMatchingNontokenCard(GameData gameData, ConditionContext ctx,
                                           Card card, CardPredicate filter) {
        return !card.isToken() && isMatchingCard(gameData, ctx, card, filter);
    }

    private boolean isMatchingCard(GameData gameData, ConditionContext ctx,
                                   Card card, CardPredicate filter) {
        UUID sourceCardId = ctx.sourceCard() != null
                ? ctx.sourceCard().getId()
                : ctx.sourcePermanent() == null ? null : ctx.sourcePermanent().getOriginalCard().getId();
        return GameQueryService.isStaticEvaluationActive()
                ? predicateEvaluationService.matchesCardPredicate(card, filter, sourceCardId, gameData)
                : predicateEvaluationService.matchesCardPredicate(
                        card, filter, sourceCardId, gameData, ctx.controllerId());
    }

    private int countCardTypesAmongControlledPermanentsAndGraveyard(
            GameData gameData, ConditionContext ctx) {
        if (ctx.controllerId() == null) return 0;
        Set<CardType> cardTypes = EnumSet.noneOf(CardType.class);
        List<Permanent> battlefield = gameData.playerBattlefields.get(ctx.controllerId());
        if (battlefield != null) {
            for (Permanent permanent : battlefield) {
                cardTypes.addAll(gameQueryService.getEffectiveCardTypes(gameData, permanent));
            }
        }
        List<Card> graveyard = gameData.playerGraveyards.get(ctx.controllerId());
        cardTypes.addAll(gameQueryService.cardTypesAmong(graveyard, gameData, ctx.controllerId()));
        return cardTypes.size();
    }

    private boolean controlsMatchingPermanentsWithSameName(GameData gameData, ConditionContext ctx,
                                                            int minimum, PermanentPredicate filter) {
        if (ctx.controllerId() == null) return false;
        List<Permanent> battlefield = gameData.playerBattlefields.get(ctx.controllerId());
        if (battlefield == null) return false;

        return CardNames.oneNameGroup(minimum, List.of(), battlefield.stream()
                .filter(permanent -> conditions.matchesPermanent(gameData, permanent, filter, ctx))
                .map(permanent -> gameQueryService.namesOf(gameData, permanent))
                .toList());
    }

    private boolean canBeholdSubtype(GameData gameData, UUID controllerId, CardSubtype subtype) {
        if (controllerId == null) return false;
        List<Permanent> battlefield = gameData.playerBattlefields.getOrDefault(controllerId, List.of());
        if (battlefield.stream().anyMatch(permanent -> predicateEvaluationService.matchesPermanentPredicate(
                gameData, permanent, new PermanentHasSubtypePredicate(subtype)))) {
            return true;
        }
        return LayerSystemService.handOf(gameData, controllerId).stream()
                .anyMatch(card -> predicateEvaluationService.matchesCardPredicate(
                        card, new CardSubtypePredicate(subtype), card.getId(), gameData));
    }

    /** Total permanents on the battlefield across every player. */
    private int totalPermanentCount(GameData gameData) {
        int count = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
            if (battlefield != null) {
                count += battlefield.size();
            }
        }
        return count;
    }

    private int countCardsInLibrary(GameData gameData, UUID controllerId) {
        if (controllerId == null) return 0;
        List<Card> deck = gameData.playerDecks.get(controllerId);
        return deck == null ? 0 : deck.size();
    }

    private int startingDeckSize(GameData gameData, UUID controllerId) {
        if (controllerId == null) return 0;
        Integer startingDeckSize = gameData.startingDeckSizes.get(controllerId);
        if (startingDeckSize != null) return startingDeckSize;
        return countCardsInLibrary(gameData, controllerId);
    }

    private boolean opponentOwnsCardInExile(GameData gameData, UUID controllerId) {
        if (controllerId == null) return false;
        return gameData.exiledCards.stream()
                .anyMatch(entry -> !controllerId.equals(entry.ownerId()));
    }

    private boolean controllerOwnsCardInExile(GameData gameData, UUID controllerId) {
        if (controllerId == null) return false;
        return gameData.exiledCards.stream()
                .anyMatch(entry -> controllerId.equals(entry.ownerId()));
    }

    private boolean isTopCardOfLibraryColor(GameData gameData, UUID controllerId, TopCardOfLibraryColor c) {
        if (controllerId == null) return false;
        List<Card> deck = gameData.playerDecks.get(controllerId);
        if (deck == null || deck.isEmpty()) return false;
        return gameData.colorsOf(deck.getFirst()).contains(c.color());
    }

    private boolean isTopCardOfLibraryType(GameData gameData, UUID controllerId, TopCardOfLibraryType c) {
        if (controllerId == null) return false;
        List<Card> deck = gameData.playerDecks.get(controllerId);
        if (deck == null || deck.isEmpty()) return false;
        return gameQueryService.cardHasType(deck.getFirst(), c.cardType(), gameData, controllerId);
    }

    /**
     * The top card of {@code libraryOwnerId}'s library matches the condition's predicate, a source-relative one ("if it
     * shares a creature type with this creature", kinship) judged against the source, or its last known information
     * once it has left the battlefield (CR 608.2h).
     */
    private boolean isTopCardOfLibraryMatchesPredicate(
            GameData gameData, ConditionContext ctx, UUID libraryOwnerId, TopCardOfLibraryMatchesPredicate c) {
        if (libraryOwnerId == null) return false;
        List<Card> deck = gameData.playerDecks.get(libraryOwnerId);
        if (deck == null || deck.isEmpty()) return false;
        return predicateEvaluationService.matchesCardPredicate(deck.getFirst(), c.predicate(),
                ctx.sourceCard() == null ? null : ctx.sourceCard().getId(), gameData, libraryOwnerId,
                ctx.sourcePermanentId(), null, ctx.xValue(), conditions.sourcePermanent(gameData, ctx));
    }

    /** The first player {@link ConditionEvaluationService#conditionPlayers} names, or {@code null}. */
    private UUID firstConditionPlayer(GameData gameData, ConditionContext ctx, PlayerSubject subject) {
        List<UUID> players = conditions.conditionPlayers(gameData, ctx, subject);
        return players.isEmpty() ? null : players.getFirst();
    }
}
