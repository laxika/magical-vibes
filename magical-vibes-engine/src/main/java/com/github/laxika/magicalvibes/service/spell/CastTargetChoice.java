package com.github.laxika.magicalvibes.service.spell;

import java.util.Collections;
import com.github.laxika.magicalvibes.model.MultiGraveyardChoiceContext;
import com.github.laxika.magicalvibes.service.input.SpellGraveyardTargetChoices;
import com.github.laxika.magicalvibes.model.GraveyardTargets;
import com.github.laxika.magicalvibes.service.target.GraveyardTargetGroups;
import com.github.laxika.magicalvibes.service.GameActionException;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.EffectResolution;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.GraveyardCast;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.MultiTargetConstraint;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TargetGroup;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.BeholdCost;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CounterSpellEffect;
import com.github.laxika.magicalvibes.model.effect.GainControlOfTargetEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnTargetCardFromExileToHandEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnTargetCardFromGraveyardOrExileToHandEffect;
import com.github.laxika.magicalvibes.model.effect.TargetPredicate;
import com.github.laxika.magicalvibes.model.filter.CardColorPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.model.filter.ControlledPermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.GraveyardCardPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.StackEntryPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.TargetFilter;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.cast.CastingCostService;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.service.effect.cost.AdditionalCosts;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.target.TargetGroupAssignmentService;
import com.github.laxika.magicalvibes.service.target.TargetLegalityService;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

/**
 * The targets of a cast (CR 601.2c to 601.2e): works out which groups of targets the spell has with its chosen modes
 * and costs, stops the cast for those an opponent or a graveyard prompt names, and checks every one of them.
 */
@Service
@RequiredArgsConstructor
public class CastTargetChoice {

    private final CastDivision castDivision;
    private final SpellGraveyardTargetChoices spellGraveyardTargetChoices;
    private final GraveyardTargetGroups graveyardTargetGroups;
    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final CastingCostService castingCostService;
    private final CastingPermissionService castingPermissionService;
    private final TargetLegalityService targetLegalityService;
    private final com.github.laxika.magicalvibes.service.target.TargetGroupAssignmentService targetGroupAssignmentService;
    @Lazy private final PlayerInputService playerInputService;

    /**
     * Unwraps a {@link ConditionalEffect} so graveyard-targeting detection can see the inner effect
     * (e.g. a "if {B} was spent" reanimate on Torrent of Souls). Non-conditional effects pass through.
     */
    private static CardEffect unwrapConditional(CardEffect effect) {
        return effect instanceof ConditionalEffect conditional ? conditional.wrapped() : effect;
    }

    /**
     * Whether the spell's first target group selects graveyard cards and one of its cast-time effects is
     * bound to that group (Sevinne's Reclamation's "return target permanent card ... from your graveyard").
     * Such a group's choices are validated and carried as the target list, never as the single
     * permanent-or-player target.
     */
    private static boolean firstTargetGroupIsBoundGraveyardGroup(Card card, List<CardEffect> targetingSpellEffects) {
        List<TargetGroup> groups = card.getTargetGroups();
        if (groups.isEmpty() || !(groups.getFirst().getFilter() instanceof GraveyardCardPredicateTargetFilter)) {
            return false;
        }
        int groupIndex = groups.getFirst().getIndex();
        return EffectResolution.expandConditionalTargetingEffects(targetingSpellEffects).stream()
                .map(CastTargetChoice::unwrapConditional)
                .anyMatch(effect -> card.isEffectBoundToTargetGroup(effect, groupIndex));
    }

    /**
     * Whether every card in a graveyard {@code card}, an instant or sorcery with {@code effects}, targets is taken for
     * one of its target groups of cards in graveyards.
     */
    private static boolean takesOnlyGroupsOfGraveyardCards(Card card, List<CardEffect> effects) {
        return (card.hasType(CardType.SORCERY) || card.hasType(CardType.INSTANT) || card.hasType(CardType.EMBLEM))
                && !EffectResolution.graveyardTargets(effects).isEmpty()
                && EffectResolution.expandConditionalTargetingEffects(effects).stream()
                .noneMatch(effect -> effect.graveyardTargets().isEmpty()
                        && effect.targetSpec().admits(TargetPredicate.Kind.GRAVEYARD_CARD));
    }

    /**
     * Whether opponents still have to choose targets of {@code face}, cast as {@code request} announces it, its
     * caster's own targets chosen: the one target of an opponent's choice, or those the card marks (CR 601.2c).
     */
    static boolean awaitsTargetsOfOpponents(Card face, CastRequest request) {
        int marked = face.getOpponentChosenSpellTargetIndices().size();
        return marked > 0 ? request.targetIds().size() == face.getMultiTargetFilters().size() - marked
                : isOpponentChosenTargetSpell(face) && request.targetChoosingOpponentId() == null;
    }

    /**
     * Stops {@code cast}, a cast of {@code face} made step by step, for the targets opponents choose
     * ({@link #awaitsTargetsOfOpponents}): its caster is asked which opponent chooses, who is then asked for the
     * target.
     */
    void askTargetsOfOpponents(GameData gameData, Card face, GameData.SpellCastReplay cast) {
        CastRequest request = cast.request();
        if (!beginOpponentChosenSpellTargetsIfNeeded(gameData, cast.player(), request.xValue(), null,
                request.targetIds(), face, () -> cast)) {
            beginOpponentChosenTargetChoice(gameData, cast.player(), request.xValue(), face, cast);
        }
    }

    /** Whether an opponent could choose {@code face}'s target, {@link #isOpponentChosenTargetSpell} (CR 601.2c). */
    boolean anOpponentCanChooseTheTarget(GameData gameData, UUID playerId, Card face, CastRequest request) {
        return !targetLegalityService.computeValidOpponentChosenTargetPlayers(gameData, face, playerId,
                request.xValue(), request.kicked()).isEmpty();
    }

    /** Whether an opponent, chosen by its caster, chooses the one target of {@code card}. */
    static boolean isOpponentChosenTargetSpell(Card card) {
        return card.getSpellEffects().stream()
                .filter(GainControlOfTargetEffect.class::isInstance)
                .map(GainControlOfTargetEffect.class::cast)
                .anyMatch(GainControlOfTargetEffect::opponentChoosesTarget);
    }

    boolean beginOpponentChosenSpellTargetsIfNeeded(
            GameData gameData, Player player, Integer xValue, UUID targetId,
            List<UUID> targetIds, Card attempted, Supplier<GameData.SpellCastReplay> cast) {
        if (attempted == null || targetId != null
                || attempted.getOpponentChosenSpellTargetIndices().isEmpty()
                || targetIds == null) {
            return false;
        }

        List<Integer> opponentTargetIndices = attempted.getOpponentChosenSpellTargetIndices();
        int targetPositionCount = attempted.getMultiTargetFilters().size();
        int casterTargetCount = targetPositionCount - opponentTargetIndices.size();
        if (targetIds.size() != casterTargetCount) {
            return false;
        }

        Map<Integer, UUID> selectedTargets = new HashMap<>();
        int casterTargetIndex = 0;
        for (int positionIndex = 0; positionIndex < targetPositionCount; positionIndex++) {
            if (opponentTargetIndices.contains(positionIndex)) {
                continue;
            }
            int groupIndex = targetGroupIndexForPosition(attempted, positionIndex);
            UUID targetIdAtPosition = targetIds.get(casterTargetIndex++);
            GameActionException.throwIfPresent(targetLegalityService.checkSpellTargetGroup(
                    gameData, attempted, groupIndex, List.of(targetIdAtPosition),
                    player.getId(), xValue != null ? xValue : 0, false));
            selectedTargets.put(positionIndex, targetIdAtPosition);
        }

        beginOpponentChosenSpellTargetChoice(gameData, player, xValue, attempted, cast.get(), selectedTargets, 0);
        return true;
    }

    private void beginOpponentChosenSpellTargetChoice(GameData gameData, Player player, Integer xValue, Card card,
                                                      GameData.SpellCastReplay cast,
                                                      Map<Integer, UUID> selectedTargets,
                                                      int nextTargetIndex) {
        int targetPosition = card.getOpponentChosenSpellTargetIndices().get(nextTargetIndex);
        int groupIndex = targetGroupIndexForPosition(card, targetPosition);
        List<UUID> validOpponentIds = targetLegalityService.computeValidOpponentChosenTargetGroupPlayers(
                gameData, card, player.getId(), groupIndex, xValue != null ? xValue : 0, false);
        if (validOpponentIds.isEmpty()) {
            throw new IllegalStateException("No legal opponent can choose a target");
        }
        playerInputService.beginPermanentChoice(gameData, player.getId(), validOpponentIds,
                new PermanentChoiceContext.OpponentChosenSpellTargets(card, cast, selectedTargets, nextTargetIndex,
                        null),
                "Choose an opponent to choose a target for " + card.getName() + ".");
    }

    private boolean hasRequiredSpellOnStackTargetGroup(Card card, List<CardEffect> targetingSpellEffects) {
        return card.getSpellTargetGroups().stream()
                .filter(group -> group.getMinTargets() > 0)
                .anyMatch(group -> targetingSpellEffects.stream()
                        .filter(effect -> card.getEffectTargetIndex(effect) == group.getIndex())
                        .anyMatch(EffectResolution::targetsSpellOnStack));
    }

    private int targetGroupIndexForPosition(Card card, int positionIndex) {
        int positionOffset = 0;
        for (TargetGroup target : card.getTargetGroups()) {
            int targetCount = target.getMaxTargets();
            if (positionIndex < positionOffset + targetCount) {
                return target.getIndex();
            }
            positionOffset += targetCount;
        }
        throw new IllegalArgumentException("Unknown spell target position");
    }

    boolean beginOpponentChosenTargetChoiceIfNeeded(
            GameData gameData, Player player, Integer xValue, UUID targetId,
            Card attempted, Supplier<GameData.SpellCastReplay> cast) {
        if (attempted == null || targetId == null || !gameData.playerIds.contains(targetId)
                || !isOpponentChosenTargetSpell(attempted)) {
            return false;
        }
        beginOpponentChosenTargetChoice(gameData, player, xValue, attempted, cast.get());
        return true;
    }

    private void beginOpponentChosenTargetChoice(GameData gameData, Player player, Integer xValue, Card card,
                                                 GameData.SpellCastReplay cast) {
        int announcedXValue = xValue != null ? xValue : 0;
        List<UUID> validOpponentIds = targetLegalityService.computeValidOpponentChosenTargetPlayers(
                gameData, card, player.getId(), announcedXValue, false);
        if (validOpponentIds.isEmpty()) {
            throw new IllegalStateException("No legal opponent can choose a target");
        }
        playerInputService.beginPermanentChoice(gameData, player.getId(), validOpponentIds,
                new PermanentChoiceContext.OpponentChosenSpellTarget(card, cast, null),
                "Choose an opponent to choose a creature for " + card.getName() + ".");
    }

    /**
     * The alternative cost {@code alternative} pays for {@code face} whose targets the spell then has
     * ({@link AlternateHandCast#alternateTargetFilter()}): its cleave or mutate cost, or the mutate ability a graveyard
     * cast uses (Brokkos, Apex of Forever); null when the cost it pays changes no target.
     */
    static AlternateHandCast castThatSetsTargets(Card face, AlternativeCostChoice alternative) {
        if (face == null) {
            return null;
        }
        Optional<AlternateHandCast> printed = face.getCastingOption(AlternateHandCast.class);
        if (alternative.chosenAlternativeCostSource() == HandAlternativeCost.Source.GRAVEYARD_CAST
                && face.getCastingOption(GraveyardCast.class).filter(GraveyardCast::mutate).isPresent()) {
            return printed.filter(AlternateHandCast::mutate).orElse(null);
        }
        if (!alternative.usingAlternateCost() || alternative.usingWarpAlternativeCost()) {
            return null;
        }
        return (alternative.payingUnprintedAlternativeCost()
                ? Optional.ofNullable(alternative.chosenAlternativeCost()).map(HandAlternativeCost::cast) : printed)
                .filter(cast -> cast.alternateTargetFilter() != null).orElse(null);
    }

    /**
     * The shape of the spell's targets (CR 601.2c): picks the spell's effects for the chosen kicker, overload and
     * teamwork branches, moves the announced targets into the places the spell's effects and target groups read them
     * from, resolves the ids of targeted spells on the stack, works out whether the spell targets spells, permanents
     * or both, and checks a chosen creature type, the targets an enter-the-battlefield ability would choose and the
     * graveyard cards a return-to-hand spell targets. Then prices the targets: the cost changes they bring and what a
     * hand alternative cost adds for them (CR 601.2f).
     *
     * @param targets the announced targets, rearranged and filled in place
     */
    void shapeTargets(CastContext ctx, PreparedSpell prepared, SpellChoices choices, CastTargets targets) {
        GameData gameData = ctx.gameData();
        UUID playerId = ctx.player().getId();
        Map<UUID, Integer> damageAssignments = ctx.damageAssignments();
        boolean kicked = ctx.kicked();
        boolean overloaded = ctx.overloaded();
        boolean giftPromised = ctx.giftPromised();
        CardSubtype chosenCreatureType = ctx.chosenCreatureType();
        final Card card = prepared.card();
        List<CardEffect> filteredSpellEffects = choices.filteredSpellEffects();
        boolean wasModal = choices.wasModal();
        int perTargetCost = choices.perTargetCost();
        String perTargetManaCost = choices.perTargetManaCost();
        String escalateManaSuffix = choices.escalateManaSuffix();
        UUID targetId = targets.targetId;
        List<UUID> targetIds = targets.targetIds;
        List<Integer> variableMixedTargetGroupSizes = targets.variableMixedTargetGroupSizes;
        // Kicker can add a target to a spell that is otherwise targetless (e.g. Unstable Footing),
        // so cast-time targeting must use the branch selected by the kicker choice. The raw effect
        // list remains on the stack entry so resolution can still evaluate other conditions there.
        List<CardEffect> targetingSpellEffects = EffectResolution.resolveEffects(
                filteredSpellEffects, kicked, overloaded, null, choices.teamworkCostPaid());
        if (targetId != null && targetIds.isEmpty() && !wasModal
                && gameQueryService.findGraveyardOwnerById(gameData, targetId) != null
                && firstTargetGroupIsBoundGraveyardGroup(card, targetingSpellEffects)) {
            // A lone graveyard card announced as the single target is the first entry of the target
            // list, which is how a graveyard target group's choices are validated and carried.
            targetIds = List.of(targetId);
            targetId = null;
        }
        List<UUID> targetsInGraveyards = List.of();
        if (takesOnlyGroupsOfGraveyardCards(card, targetingSpellEffects)) {
            targetsInGraveyards = graveyardTargetGroups.cardsInGraveyards(gameData, targetId, targetIds);
            if (!targetsInGraveyards.isEmpty()) {
                targets.namedGraveyardCardIds = targetsInGraveyards;
                targetId = targetsInGraveyards.contains(targetId) ? null : targetId;
                targetIds = targetIds.stream().filter(Predicate.not(targetsInGraveyards::contains)).toList();
                if (targetId == null && targetIds.size() == 1 && card.getTargetGroups().isEmpty()) {
                    // The one other target of a spell without target groups is its single target.
                    targetId = targetIds.getFirst();
                    targetIds = List.of();
                }
            }
            if (ctx.request().graveyardTargets() != null) {
                targetsInGraveyards = ctx.request().graveyardTargets().stream().flatMap(List::stream).toList();
            }
        }
        validateCastTimeCreatureTypeChoice(gameData, playerId, targetId, targetIds,
                targetingSpellEffects, chosenCreatureType);
        boolean splicedTextTargets = !choices.pendingSpliceCosts().isEmpty()
                && (EffectResolution.needsSpellCastTarget(targetingSpellEffects, false, false)
                || targetingSpellEffects.stream().anyMatch(EffectResolution::targetsSpellOnStack));
        if (!splicedTextTargets) {
            rejectEnterTheBattlefieldTargets(card, targetId, targetIds);
        }
        boolean unwrappedNeedsSpellTarget = targetingSpellEffects.stream()
                .anyMatch(EffectResolution::targetsSpellOnStack);
        if (unwrappedNeedsSpellTarget) {
            targetId = StackEntry.resolveTargetableId(gameData.stack, targetId);
            targetIds = targetIds.stream()
                    .map(id -> StackEntry.resolveTargetableId(gameData.stack, id)).toList();
        }
        if (wasModal && unwrappedNeedsSpellTarget && targetId == null && targetIds.size() == 1
                && card.getTargetGroups().isEmpty() && card.getMaxTargets() <= 1) {
            targetId = targetIds.getFirst();
            targetIds = List.of();
        }
        // ETB triggered abilities choose targets after a permanent enters; this helper only sees
        // the spell's effects and therefore does not make ETB targets cast-time requirements.
        boolean modalHasBattlefieldOrPlayerTarget = wasModal && EffectResolution.chosenModesDeclareTarget(card);
        // An instant or sorcery whose required target only its target group declares ("Target permanent.", Indicate;
        // Intuition's "target opponent", read by its steps) still has to be cast with that target (CR 601.2c). An
        // overloaded spell requires no targets (CR 702.96b), so its "target" group no longer asks for one.
        boolean targetOnlyThroughTargetGroup = !wasModal && !overloaded
                && EffectResolution.requiresTargetOnlyThroughTargetGroup(
                card, targetingSpellEffects, card.getTargetFilter(kicked));
        boolean unwrappedNeedsTarget = EffectResolution.needsSpellCastTarget(
                targetingSpellEffects, card.isAuraThatRequiresAttachment(), card.isEnchantPlayer())
                || modalHasBattlefieldOrPlayerTarget || targetOnlyThroughTargetGroup;
        if ((targetId != null || !targetIds.isEmpty()) && !unwrappedNeedsTarget && !unwrappedNeedsSpellTarget
                && card.getTargetGroups().isEmpty() && takesOnlyGroupsOfGraveyardCards(card, targetingSpellEffects)) {
            throw new IllegalStateException("The spell targets only cards in graveyards");
        }
        boolean allSpellTargetsAlsoAllowPermanents = unwrappedNeedsSpellTarget
                && targetingSpellEffects.stream()
                .filter(EffectResolution::targetsSpellOnStack)
                .allMatch(effect -> effect.targetSpec().admits(TargetPredicate.Kind.PERMANENT));
        // Targets multiple distinct spells on the stack. Two shapes qualify:
        //  - a modal mode that declares more than one spell target() slot (Choreographed Sparks' "both":
        //    one instant/sorcery spell + one creature spell);
        //  - a non-modal "counter up to N target spells" (Double Negative): a single spell-on-stack
        //    target group with max > 1 (bound to a CounterSpellEffect) and no permanent/player
        //    targets. In both cases the chosen targets ride in the flat targetIds list.
        boolean multipleSpellTargets = unwrappedNeedsSpellTarget && (wasModal
                ? !unwrappedNeedsTarget && targetId == null && !targetIds.isEmpty()
                        && !allSpellTargetsAlsoAllowPermanents
                : !unwrappedNeedsTarget && card.getMaxTargets() > 1);

        // A "spell or permanent" single-target chooser (e.g. Glamerdye) can target either zone. Infer
        // which one this cast is using from the actual target id so the right validation/entry path runs.
        boolean mixedSpellOrPermanentTarget = unwrappedNeedsSpellTarget && unwrappedNeedsTarget
                && !multipleSpellTargets && targetIds.isEmpty();
        boolean mixedSpellAndPermanentTargets = unwrappedNeedsSpellTarget && unwrappedNeedsTarget
                && !multipleSpellTargets && !targetIds.isEmpty();
        boolean firstDeclaredGroupTargetsSpell = card.getTargetGroups().stream()
                .filter(group -> group.getIndex() == 0)
                .findFirst()
                .map(group -> targetingSpellEffects.stream()
                        .filter(effect -> card.getEffectTargetIndex(effect) == group.getIndex())
                        .anyMatch(EffectResolution::targetsSpellOnStack))
                .orElse(false);
        boolean variableMixedTargetGroups = firstDeclaredGroupTargetsSpell
                && card.getTargetGroups().size() == 2
                && card.getTargetGroups().getFirst().getMaxTargets() > 1
                && card.getTargetGroups().get(1).getMaxTargets() > 1
                && card.getTargetGroups().getFirst().getFilter() instanceof StackEntryPredicateTargetFilter
                && card.getTargetGroups().get(1).getFilter() instanceof PermanentPredicateTargetFilter;
        int variableMixedStackTargetCount = 0;
        if (variableMixedTargetGroups) {
            List<UUID> allTargetIds = new ArrayList<>();
            if (targetId != null) {
                allTargetIds.add(targetId);
            }
            allTargetIds.addAll(targetIds);
            List<UUID> stackTargetIds = allTargetIds.stream()
                    .filter(candidateId -> targetLegalityService.isStackEntryOnStack(gameData, candidateId))
                    .toList();
            List<UUID> permanentTargetIds = allTargetIds.stream()
                    .filter(candidateId -> !targetLegalityService.isStackEntryOnStack(gameData, candidateId))
                    .toList();
            targetIds = new ArrayList<>(stackTargetIds);
            targetIds.addAll(permanentTargetIds);
            variableMixedStackTargetCount = stackTargetIds.size();
            variableMixedTargetGroupSizes = List.of(stackTargetIds.size(), permanentTargetIds.size());
            targetId = null;
        }
        if (mixedSpellAndPermanentTargets && targetId == null && !variableMixedTargetGroups) {
            UUID selectedStackTargetId = targetIds.stream()
                    .filter(candidateId -> targetLegalityService.isStackEntryOnStack(gameData, candidateId))
                    .findFirst()
                    .orElse(null);
            if (selectedStackTargetId != null) {
                targetId = selectedStackTargetId;
                targetIds = targetIds.stream()
                        .filter(candidateId -> !candidateId.equals(selectedStackTargetId))
                        .toList();
            } else if (hasRequiredSpellOnStackTargetGroup(card, targetingSpellEffects)) {
                throw new IllegalStateException("Spell requires a target");
            }
        }
        boolean targetingSpellOnStack = variableMixedTargetGroups
                ? true
                : allSpellTargetsAlsoAllowPermanents
                ? targetLegalityService.isStackEntryOnStack(gameData, targetId)
                : mixedSpellOrPermanentTarget
                ? targetLegalityService.isStackEntryOnStack(gameData, targetId)
                : mixedSpellAndPermanentTargets
                ? targetLegalityService.isStackEntryOnStack(gameData, targetId)
                : unwrappedNeedsSpellTarget;
        if (mixedSpellOrPermanentTarget && targetId == null && !variableMixedTargetGroups) {
            throw new IllegalStateException("Spell requires a target");
        }

        // Compute targeting tax from effects like Kopala, Warden of Waves and Kaervek's Torch. It changes whichever
        // cost is paid, an alternative cost included (CR 601.2f), so the alternative cost's checks below read it too.
        // A divided-damage spell announces its targets through the damage assignment.
        List<UUID> targetingCostTargetIds = targetIds.isEmpty() && targetId == null
                && damageAssignments != null && !damageAssignments.isEmpty()
                ? List.copyOf(damageAssignments.keySet()) : targetIds;
        if (!targetsInGraveyards.isEmpty()) {
            targetingCostTargetIds = Stream.concat(targetingCostTargetIds.stream(), targetsInGraveyards.stream()).toList();
        }
        int targetingTax = castingCostService.getTargetingSpellCostModifier(
                gameData, playerId, card, targetId, targetingCostTargetIds)
                + castingCostService.getTargetingStackEntryTax(gameData, targetId, targetingCostTargetIds);
        targets.targetId = targetId;
        targets.targetIds = targetIds;
        targets.variableMixedTargetGroupSizes = variableMixedTargetGroupSizes;
        targets.targetingSpellEffects = targetingSpellEffects;
        targets.unwrappedNeedsSpellTarget = unwrappedNeedsSpellTarget;
        targets.unwrappedNeedsTarget = unwrappedNeedsTarget;
        targets.allSpellTargetsAlsoAllowPermanents = allSpellTargetsAlsoAllowPermanents;
        targets.multipleSpellTargets = multipleSpellTargets;
        targets.mixedSpellAndPermanentTargets = mixedSpellAndPermanentTargets;
        targets.firstDeclaredGroupTargetsSpell = firstDeclaredGroupTargetsSpell;
        targets.variableMixedTargetGroups = variableMixedTargetGroups;
        targets.variableMixedStackTargetCount = variableMixedStackTargetCount;
        targets.targetingSpellOnStack = targetingSpellOnStack;
        targets.targetingCostTargetIds = targetingCostTargetIds;
        targets.targetingTax = targetingTax;
    }

    /**
     * Whether the spell's targets are legal, checked once its total cost is known to be affordable (CR 601.2c,
     * 601.2e): checks targeted spells on the stack, works out whether the spell targets graveyard, exile or hand
     * cards and where its single target is, checks the required targets, the primary target, an Aura's lone enchant
     * target, a chosen mode's target and the minimum and distinct targets, sorts the target list into optional target
     * groups, then checks the target groups, a flagbearer's redirection and a flash permission that depends on
     * the targets, and that the graveyard holds enough cards for the X or exact-count graveyard targets. An instant or
     * sorcery whose graveyard targets the server picks asks for them here and stops the cast with
     * {@link CastStepStop}.
     *
     * @param targets the shaped targets, whose target list may be reordered into its groups and which records what
     *                the check learns
     */
    void checkTargetLegality(CastContext ctx, CastOrigin origin, CastFaceChoice face, PreparedSpell prepared,
                                     SpellChoices choices, CastTargets targets) {
        GameData gameData = ctx.gameData();
        UUID playerId = ctx.player().getId();
        Map<UUID, Integer> damageAssignments = ctx.damageAssignments();
        boolean kicked = ctx.kicked();
        boolean giftPromised = ctx.giftPromised();
        boolean adventure = ctx.adventure();
        CardSubtype chosenCreatureType = ctx.chosenCreatureType();
        CastCostPayment.CastStartState castStart = origin.castStart();
        Card physicalSourceCard = origin.physicalSourceCard();
        boolean castingFaceDown = face.castingFaceDown();
        final Card card = prepared.card();
        List<CardEffect> filteredSpellEffects = choices.filteredSpellEffects();
        AdditionalCosts additionalCosts = choices.additionalCosts();
        boolean wasModal = choices.wasModal();
        Card castFace = choices.castFace();
        List<String> repeatedAdditionalCosts = choices.repeatedAdditionalCosts();
        int effectiveXValue = choices.effectiveXValue();
        UUID targetId = targets.targetId;
        List<UUID> targetIds = targets.targetIds;
        List<CardEffect> targetingSpellEffects = targets.targetingSpellEffects;
        boolean unwrappedNeedsSpellTarget = targets.unwrappedNeedsSpellTarget;
        boolean unwrappedNeedsTarget = targets.unwrappedNeedsTarget;
        boolean multipleSpellTargets = targets.multipleSpellTargets;
        boolean mixedSpellAndPermanentTargets = targets.mixedSpellAndPermanentTargets;
        boolean variableMixedTargetGroups = targets.variableMixedTargetGroups;
        int variableMixedStackTargetCount = targets.variableMixedStackTargetCount;
        boolean targetingSpellOnStack = targets.targetingSpellOnStack;
        // Validate spell target (targeting a spell on the stack)
        if (unwrappedNeedsSpellTarget && targetingSpellOnStack) {
            if (variableMixedTargetGroups) {
                GameActionException.throwIfPresent(targetLegalityService.checkVariableMixedSpellAndPermanentTargets(
                        gameData, card,
                        targetIds.subList(0, variableMixedStackTargetCount),
                        targetIds.subList(variableMixedStackTargetCount, targetIds.size()),
                        playerId, effectiveXValue, kicked, giftPromised));
            } else if (multipleSpellTargets) {
                GameActionException.throwIfPresent(targetLegalityService.checkMultiSpellTargetsOnStack(
                        gameData, card, targetIds, playerId, kicked, giftPromised));
            } else if (targetId != null || hasRequiredSpellOnStackTargetGroup(card, targetingSpellEffects)) {
                // An optional spell target ("up to one target creature spell") may be declined.
                TargetFilter stackTargetFilter = card.getTargetFilter() instanceof StackEntryPredicateTargetFilter
                        ? card.getTargetFilter()
                        : card.getTargetGroups().stream().map(TargetGroup::getFilter)
                        .filter(StackEntryPredicateTargetFilter.class::isInstance).findFirst().orElse(null);
                GameActionException.throwIfPresent(targetLegalityService.checkSpellTargetOnStack(
                        gameData, targetId,
                        TargetLegalityService.stackTargetFilter(stackTargetFilter, targetingSpellEffects),
                        playerId, effectiveXValue, kicked, giftPromised));
            }
        }

        // For modal spells, graveyard-targeting is determined by the chosen mode's unwrapped effects
        // (the raw SPELL slot holds only the ChooseOneEffect, which reports no graveyard targeting).
        List<CardEffect> graveyardTargetingSource = EffectResolution
                .expandConditionalTargetingEffects(targetingSpellEffects);

        boolean hasBoundGraveyardTargetGroup = graveyardTargetingSource.stream()
                .map(CastTargetChoice::unwrapConditional)
                .filter(e -> e.targetSpec().admits(TargetPredicate.Kind.GRAVEYARD_CARD))
                .anyMatch(e -> card.getEffectTargetIndex(e) >= 0);

        // Detect any effect that targets a graveyard card
        boolean needsGraveyardEffectTargeting = !hasBoundGraveyardTargetGroup
                && graveyardTargetingSource.stream().anyMatch(e -> e.targetSpec().admits(TargetPredicate.Kind.GRAVEYARD_CARD));
        boolean needsHandTargeting = targetingSpellEffects.stream()
                .anyMatch(e -> e.targetSpec().admits(TargetPredicate.Kind.HAND_CARD));
        boolean needsImmediateGraveyardEffectTargeting = graveyardTargetingSource.stream()
                .filter(e -> e.graveyardTargets().isEmpty())
                .anyMatch(e -> e.targetSpec().admits(TargetPredicate.Kind.GRAVEYARD_CARD));
        Set<GraveyardSearchScope> graveyardScopes = graveyardTargetingSource.stream()
                .flatMap(e -> e.targetSpec().graveyardScope().stream())
                .collect(java.util.stream.Collectors.toSet());
        boolean canTargetAnyGraveyard = graveyardScopes.contains(GraveyardSearchScope.ALL_GRAVEYARDS);
        boolean targetsControllersGraveyardOnly =
                graveyardScopes.contains(GraveyardSearchScope.CONTROLLERS_GRAVEYARD);

        // Detect effects that target cards in exile (e.g. Runic Repetition and Darkpact).
        CardEffect exileTargetingEffect = targetingSpellEffects.stream()
                .filter(e -> e.targetSpec().admits(TargetPredicate.Kind.EXILED_CARD))
                .findFirst().orElse(null);
        ReturnTargetCardFromExileToHandEffect exileReturnEffect =
                exileTargetingEffect instanceof ReturnTargetCardFromExileToHandEffect returnEffect
                        ? returnEffect : null;
        ReturnTargetCardFromGraveyardOrExileToHandEffect graveyardOrExileReturnEffect =
                graveyardTargetingSource.stream()
                        .filter(e -> e instanceof ReturnTargetCardFromGraveyardOrExileToHandEffect)
                        .map(e -> (ReturnTargetCardFromGraveyardOrExileToHandEffect) e)
                        .findFirst().orElse(null);
        boolean needsGraveyardOrExileTargeting = graveyardOrExileReturnEffect != null;
        Zone graveyardOrExileTargetZone = null;
        boolean needsExileTargeting = exileTargetingEffect != null;
        boolean targetIsExiledCard = targetId != null && gameData.findExiledCard(targetId) != null;
        boolean hasGraveyardTargetInTargetIds = targetIds.stream().anyMatch(candidateId ->
                gameData.orderedPlayerIds.stream()
                        .flatMap(ownerId -> gameData.playerGraveyards.getOrDefault(ownerId, List.of()).stream())
                        .anyMatch(graveyardCard -> graveyardCard.getId().equals(candidateId)));
        boolean targetIsGraveyardCard = targetId != null
                && gameQueryService.findGraveyardOwnerById(gameData, targetId) != null;
        boolean hasExileTargetInTargetIds = targetIds.stream().anyMatch(candidateId ->
                gameData.orderedPlayerIds.stream()
                        .flatMap(ownerId -> gameData.getPlayerExiledCards(ownerId).stream())
                        .anyMatch(exiledCard -> exiledCard.getId().equals(candidateId)));

        if (!castingFaceDown && targetId == null && targetIds.isEmpty()
                && unwrappedNeedsTarget && !unwrappedNeedsSpellTarget
                && (card.getMaxTargets() == 0
                || card.getEffectiveMinTargets(effectiveXValue, kicked, giftPromised) > 0)
                && !EffectResolution.needsDamageDistribution(targetingSpellEffects)
                && !(kicked && castDivision.findKickedDividedDamageEffect(filteredSpellEffects) != null)
                && !needsExileTargeting && !needsGraveyardOrExileTargeting
                && !needsGraveyardEffectTargeting) {
            throw new IllegalStateException("Spell requires a target");
        }

        UUID validatedTargetId = targetId;

        // Validate target if specified (can be a permanent or a player)
        if (targetId != null && !targetingSpellOnStack && !castingFaceDown) {
            if (needsGraveyardOrExileTargeting) {
                graveyardOrExileTargetZone = findOwnedGraveyardOrExileTargetZone(gameData, playerId, targetId);
                if (graveyardOrExileTargetZone == null) {
                    throw new IllegalStateException("Target must be an instant or sorcery in your graveyard or an exiled card with flashback you own");
                }
                GameActionException.throwIfPresent(targetLegalityService.checkEffectTargetInZone(
                        gameData, card, targetId, graveyardOrExileTargetZone));
            } else if (needsExileTargeting && targetIsExiledCard) {
                if (exileReturnEffect != null && exileReturnEffect.ownedOnly()) {
                    boolean inControllersExile = gameData.getPlayerExiledCards(playerId)
                            .stream()
                            .anyMatch(c -> c.getId().equals(validatedTargetId));
                    if (!inControllersExile) {
                        throw new IllegalStateException("Target must be an exiled card you own");
                    }
                }
                GameActionException.throwIfPresent(
                        targetLegalityService.checkEffectTargetInZone(gameData, card, targetingSpellEffects,
                        targetId, Zone.EXILE, effectiveXValue, playerId));
            } else if (needsGraveyardEffectTargeting && targetIsGraveyardCard) {
                boolean inControllersGraveyard = gameData.playerGraveyards
                        .getOrDefault(playerId, List.of())
                        .stream()
                        .anyMatch(c -> c.getId().equals(validatedTargetId));
                if (targetsControllersGraveyardOnly) {
                    if (!inControllersGraveyard) {
                        throw new IllegalStateException("Target must be in your graveyard");
                    }
                } else if (!canTargetAnyGraveyard && inControllersGraveyard) {
                    throw new IllegalStateException("Target must be in an opponent's graveyard");
                }
                if (card.getMaxTargets() > 0) {
                    // Mixed graveyard + permanent targeting: validate only graveyard effects
                    GameActionException.throwIfPresent(targetLegalityService.checkGraveyardEffectTargetOnly(
                            gameData, card, graveyardTargetingSource, targetId, effectiveXValue, playerId));
                } else {
                    GameActionException.throwIfPresent(
                            targetLegalityService.checkEffectTargetInZone(gameData, card, graveyardTargetingSource,
                            targetId, Zone.GRAVEYARD, effectiveXValue, playerId));
                }
            } else {
                CastModes.validateModalTargetKind(gameData, wasModal, card, filteredSpellEffects, targetId);
                int primaryTargetPosition = mixedSpellAndPermanentTargets ? 0 : targetIds.size();
                List<CardEffect> primaryTargetEffects = effectsForTargetPosition(
                        card, targetingSpellEffects, primaryTargetPosition);
                GameActionException.throwIfPresent(
                        targetLegalityService.checkSpellTargeting(gameData, card, primaryTargetEffects,
                        targetId, null, playerId, unwrappedNeedsTarget, effectiveXValue, kicked,
                        giftPromised, choices.teamworkCostPaid()));
            }
        } else if (!castingFaceDown && unwrappedNeedsTarget && needsGraveyardOrExileTargeting) {
            throw new IllegalStateException("Must target an instant or sorcery in your graveyard or an exiled card with flashback you own");
        } else if (!castingFaceDown && unwrappedNeedsTarget && needsExileTargeting && !hasExileTargetInTargetIds) {
            if (exileReturnEffect != null) {
                String exileFilterLabel = CardPredicateUtils.describeFilter(exileReturnEffect.filter());
                throw new IllegalStateException(exileReturnEffect.ownedOnly()
                        ? "Must target an exiled " + exileFilterLabel + " you own"
                        : "Must target an exiled " + exileFilterLabel);
            }
            throw new IllegalStateException("Must target a card in exile");
        } else if (!castingFaceDown && unwrappedNeedsTarget && needsImmediateGraveyardEffectTargeting
                && !hasGraveyardTargetInTargetIds && !targetingSpellOnStack) {
            // A graveyard card targeted beside no permanent group is required.
            if (card.getMaxTargets() == 0) {
                throw new IllegalStateException("Must target a card in a graveyard");
            }
        }

        if (card.isAura() && targetIds.size() > 1
                && card.getCastingCostsAndSpellEffects().stream()
                .noneMatch(effect -> effect.targetSpec().declaredTarget() != null)) {
            throw new IllegalStateException("An Aura spell requires only its enchant target");
        }

        if (wasModal && card.getCastTimeTargetFilter() != null
                && targetId == null && !targetIds.isEmpty()) {
            if (targetIds.size() != 1) {
                throw new IllegalStateException("The chosen mode requires exactly one target");
            }
            if (card.getCastTimeTargetFilter() instanceof GraveyardCardPredicateTargetFilter) {
                GameActionException.throwIfPresent(targetLegalityService.checkGraveyardEffectTargetOnly(
                        gameData, card, targetingSpellEffects, targetIds.getFirst(), effectiveXValue, playerId));
            } else {
                GameActionException.throwIfPresent(targetLegalityService.checkSpellTargeting(
                        gameData, card, targetingSpellEffects, targetIds.getFirst(), null,
                        playerId, true, effectiveXValue, kicked, giftPromised, choices.teamworkCostPaid()));
            }
        }

        if (unwrappedNeedsTarget && !card.isAura() && targetId != null && targetIds.isEmpty()
                && effectiveMinTargetsForEffects(
                card, targetingSpellEffects, effectiveXValue, kicked, giftPromised) > 1) {
            throw new IllegalStateException("Spell requires additional targets");
        }

        // Validate multi-target permanent targeting (skip when the targets are spells on the stack)
        if (kicked && targetId != null && !card.isAllowSharedTargets() && targetIds.contains(targetId)) {
            throw new IllegalStateException("All targets must be different");
        }
        List<Integer> modalTargetGroupSizes = List.of();
        List<TargetGroup> modalGroups = card.getTargetGroups();
        if (!wasModal && targetId == null && modalGroups.size() > 1
                && modalGroups.stream().allMatch(group -> group.getMinTargets() == 0 && group.getMaxTargets() >= 1
                && TargetGroupAssignmentService.isPermanentGroupFilter(group.getFilter()))
                // A full list is positional (one target per group, in group order); only a partial
                // list of "you control" groups has to be matched to the group it fits.
                && (targetIds.size() < modalGroups.size() || modalGroups.stream().noneMatch(
                group -> group.getFilter() instanceof ControlledPermanentPredicateTargetFilter))) {
            var assignment = targetGroupAssignmentService.assignOptionalPermanentGroups(
                    gameData, card, playerId, targetIds)
                    .orElseThrow(() -> new IllegalStateException("Targets cannot fill the declared target groups"));
            targetIds = assignment.orderedTargetIds();
            modalTargetGroupSizes = assignment.groupSizes();
        }
        if (!wasModal && targetId == null && modalGroups.size() > 1 && !targetIds.isEmpty()
                && modalGroups.stream().allMatch(group -> group.getMinTargets() == 0 && group.getMaxTargets() == 1
                && group.getFilter() instanceof GraveyardCardPredicateTargetFilter)) {
            var graveyardAssignment = targetGroupAssignmentService.assignOptionalGraveyardGroups(
                    gameData, card, targetIds, effectiveXValue, ctx.request().chosenTargetGroups());
            if (graveyardAssignment.isPresent()) {
                if (graveyardAssignment.get().assignment() == null) {
                    throw new CastStoppedForTargetGroup(card, graveyardAssignment.get());
                }
                targetIds = graveyardAssignment.get().assignment().orderedTargetIds();
                modalTargetGroupSizes = graveyardAssignment.get().assignment().groupSizes();
            }
        }
        if (!wasModal && targetId == null && modalGroups.size() == 2 && !targetIds.isEmpty()
                && modalGroups.getFirst().getFilter() instanceof GraveyardCardPredicateTargetFilter
                != modalGroups.getLast().getFilter() instanceof GraveyardCardPredicateTargetFilter) {
            // Only one of the two groups takes graveyard cards, so each target shows which group it is chosen for.
            int cards = (int) targetIds.stream()
                    .filter(id -> gameQueryService.findCardInGraveyardById(gameData, id) != null).count();
            boolean cardsFirst = modalGroups.getFirst().getFilter() instanceof GraveyardCardPredicateTargetFilter;
            modalTargetGroupSizes = cardsFirst ? List.of(cards, targetIds.size() - cards)
                    : List.of(targetIds.size() - cards, cards);
        }
        if (wasModal && targetId == null && modalGroups.size() > 1
                && modalGroups.stream().filter(group ->
                        group.getMinTargets() < group.getMaxTargets()).count() == 1) {
            int fixedTargets = modalGroups.stream()
                    .filter(group -> group.getMinTargets() == group.getMaxTargets())
                    .mapToInt(TargetGroup::getMinTargets).sum();
            List<Integer> sizes = new ArrayList<>();
            for (TargetGroup group : modalGroups) {
                sizes.add(group.getMinTargets() == group.getMaxTargets()
                        ? group.getMinTargets() : targetIds.size() - fixedTargets);
            }
            modalTargetGroupSizes = List.copyOf(sizes);
        }
        validateBeholdConditionalTargetGroups(card, targetId, targetIds,
                additionalCosts.paidWithObjects(BeholdCost.class));
        if (!variableMixedTargetGroups && kicked && targetId != null && card.getTargetGroups().size() > 1
                && !multipleSpellTargets) {
            GameActionException.throwIfPresent(targetLegalityService.checkSpellTargetGroupsAfterPrimary(
                    gameData, card, targetIds, playerId, effectiveXValue, true));
        } else if (!variableMixedTargetGroups && card.getMaxTargets() > 0 && !multipleSpellTargets
                && (!targetIds.isEmpty() || (targetId == null
                && (card.getMultiTargetConstraint() == MultiTargetConstraint.ONE_PER_CONTROLLER_IF_ABLE
                || card.getMultiTargetConstraint() == MultiTargetConstraint.ONE_PER_OPPONENT
                || card.getMultiTargetConstraint() == MultiTargetConstraint.ONE_PER_OPPONENT_IF_ABLE)
                && card.getCastingCostsAndSpellEffects().stream().anyMatch(
                        effect -> effect.targetSpec().declaredTarget() != null)))) {
            if (!modalTargetGroupSizes.isEmpty()) {
                GameActionException.throwIfPresent(targetLegalityService.checkMultiSpellTargets(
                        gameData, card, targetIds, playerId, effectiveXValue, kicked, giftPromised,
                        targetingSpellEffects, modalTargetGroupSizes));
            } else if (!choices.dividedDamageTargetGroupSizes().isEmpty()) {
                GameActionException.throwIfPresent(targetLegalityService.checkMultiSpellTargets(
                        gameData, card, targetIds, playerId, effectiveXValue, kicked,
                        targetingSpellEffects, choices.dividedDamageTargetGroupSizes()));
            } else if (mixedSpellAndPermanentTargets) {
                GameActionException.throwIfPresent(targetLegalityService.checkMixedSpellAndPermanentTargets(
                        gameData, card, targetIds, playerId, effectiveXValue, giftPromised, targetingSpellEffects));
            } else {
                GameActionException.throwIfPresent(targetLegalityService.checkMultiSpellTargets(
                        gameData, card, targetIds, playerId, effectiveXValue, kicked, giftPromised,
                        targetingSpellEffects));
            }
        }

        // Validate permanent targets for spells that also target a spell on the stack (e.g. Lost in the Mist)
        if (unwrappedNeedsSpellTarget && unwrappedNeedsTarget && !targetIds.isEmpty()
                && !mixedSpellAndPermanentTargets && !variableMixedTargetGroups) {
            for (UUID permTargetId : targetIds) {
                GameActionException.throwIfPresent(targetLegalityService.checkSpellTargeting(
                        gameData, card, card.getCastingCostsAndSpellEffects(), permTargetId, null, playerId, true, 0, false,
                        giftPromised, false));
            }
        }

        GameActionException.throwIfPresent(targetLegalityService.checkFlagbearerTargetChoiceForSpellCast(
                gameData, card, targetingSpellEffects, targetId, targetIds, playerId, effectiveXValue, kicked));

        if (!castingPermissionService.isFlashCastTargetPermissionSatisfied(
                gameData, playerId, card, targetId, targetIds)) {
            throw new IllegalStateException("Card is not playable");
        }

        // CR 601.2c: an instant or sorcery takes as many cards in graveyards as each of its target groups there needs, asks
        // for them before any cost is paid, and is cast again with them chosen.
        if (!castingFaceDown && (castFace.hasType(CardType.SORCERY) || castFace.hasType(CardType.INSTANT)
                || castFace.hasType(CardType.EMBLEM))) {
            UUID targetPlayerId = targetIds.stream().filter(gameData.playerIds::contains).findFirst()
                    .orElse(targetId != null && gameData.playerIds.contains(targetId) ? targetId : null);
            targets.graveyardSpell = GraveyardTargets.of(card, playerId, filteredSpellEffects, effectiveXValue,
                    targetPlayerId, kicked && CastCostPayment.findKickerEffect(gameData, card) != null, giftPromised,
                    choices.teamworkCostPaid(), chosenCreatureType);
            targets.graveyardCardIds = chosenGraveyardTargets(gameData, targets.graveyardSpell, ctx.request(),
                    targets.namedGraveyardCardIds);
        }
        targets.targetIds = targetIds;
        targets.hasBoundGraveyardTargetGroup = hasBoundGraveyardTargetGroup;
        targets.needsGraveyardEffectTargeting = needsGraveyardEffectTargeting;
        targets.needsHandTargeting = needsHandTargeting;
        targets.needsGraveyardOrExileTargeting = needsGraveyardOrExileTargeting;
        targets.graveyardOrExileTargetZone = graveyardOrExileTargetZone;
        targets.needsExileTargeting = needsExileTargeting;
        targets.targetIsExiledCard = targetIsExiledCard;
        targets.hasGraveyardTargetInTargetIds = hasGraveyardTargetInTargetIds;
        targets.targetIsGraveyardCard = targetIsGraveyardCard;
        targets.modalTargetGroupSizes = modalTargetGroupSizes;
    }

    /**
     * Rejects targets supplied for a permanent spell whose only targets belong to its ETB abilities.
     * Those abilities choose their targets as they are put on the stack (CR 603.3d), so a target named
     * while casting would only be mistaken for a target of the spell (CR 601.2c).
     */
    private static void rejectEnterTheBattlefieldTargets(Card card, UUID targetId, List<UUID> targetIds) {
        if (targetId == null && (targetIds == null || targetIds.isEmpty())
                || !EffectResolution.targetsOnlyWithEtbAbilities(card)) {
            return;
        }
        throw new IllegalStateException(card.getName() + " has no targets as it is cast; its enters-the-battlefield"
                + " abilities choose their targets when they trigger");
    }

    private void validateCastTimeCreatureTypeChoice(GameData gameData, UUID playerId, UUID targetId,
                                                    List<UUID> targetIds, List<CardEffect> effects,
                                                    CardSubtype chosenCreatureType) {
        boolean requiresChoice = effects.stream().anyMatch(CardEffect::choosesTargetsCreatureType);
        if (!requiresChoice) {
            return;
        }
        if (chosenCreatureType == null || !CardSubtype.rulesCreatureTypes().contains(chosenCreatureType)) {
            throw new IllegalStateException("Must choose a creature type");
        }

        PermanentPredicate chosenTypeFilter = new PermanentAllOfPredicate(List.of(
                new PermanentIsCreaturePredicate(),
                new PermanentHasSubtypePredicate(chosenCreatureType)));
        List<UUID> announcedTargets = !targetIds.isEmpty()
                ? targetIds
                : targetId != null ? List.of(targetId) : List.of();
        for (UUID announcedTarget : announcedTargets) {
            Permanent target = gameQueryService.findPermanentById(gameData, announcedTarget);
            if (target == null || !predicateEvaluationService.matchesPermanentPredicate(
                    gameData, target, chosenTypeFilter)) {
                throw new IllegalStateException("Targets must have the chosen creature type");
            }
        }
    }

    private static List<CardEffect> effectsForTargetPosition(Card card, List<CardEffect> effects,
                                                             int targetPosition) {
        List<CardEffect> positionEffects = effects.stream()
                .filter(effect -> card.getEffectTargetIndex(effect) == targetPosition
                        || card.getEffectTargetIndex(effect) < 0)
                .toList();
        return positionEffects.isEmpty() ? effects : positionEffects;
    }

    /**
     * A target group whose only effects are "if this spell's additional cost was paid" conditionals
     * (Hulk's Thunderclap's "destroy target noncreature artifact or noncreature enchantment") is
     * chosen only when the behold cost was paid, and then must be chosen (CR 601.2c); the group is the
     * trailing one, so its targets are those past the fixed groups before it.
     */
    private void validateBeholdConditionalTargetGroups(Card card, UUID targetId, List<UUID> targetIds,
                                                       boolean beholdPaid) {
        List<TargetGroup> groups = card.getSpellTargetGroups();
        int total = targetIds.size() + (targetId != null && !targetIds.contains(targetId) ? 1 : 0);
        int offset = 0;
        for (TargetGroup group : groups) {
            if (card.isTargetGroupOnlyForBeholdCost(group.getIndex()) && group.getIndex() == groups.size() - 1) {
                int chosen = Math.max(0, total - offset);
                if (!beholdPaid && chosen > 0) {
                    throw new IllegalStateException("This target can only be chosen if the additional cost was paid");
                }
                if (beholdPaid && chosen < 1 && group.getMaxTargets() > 0) {
                    throw new IllegalStateException("A target is required when the additional cost was paid");
                }
            }
            offset += group.getMaxTargets();
        }
    }

    /**
     * The cards in graveyards {@code spell} takes for each of its target groups there: those {@code request} announces,
     * those {@code named} among its targets, or, when there is something to choose, the ones its caster is asked for as
     * the cast stops (CR 601.2c).
     *
     * @throws CastStepStop          when its caster is asked
     * @throws IllegalStateException when it needs a target player it lacks, can't choose as many cards as it needs, or
     *                               can't have the cards announced as its targets
     */
    List<List<UUID>> chosenGraveyardTargets(GameData gameData, GraveyardTargets spell, CastRequest request,
                                            List<UUID> named) {
        if (spell.groups().isEmpty()) {
            return List.of();
        }
        List<List<UUID>> chosen = request.graveyardTargets();
        if (chosen != null && gameData.castCostDetermination != null && gameData.castCostDetermination.isLocked()) {
            // Judged before its caster could activate mana abilities, which may have moved them since (CR 601.2g).
            return chosen;
        }
        if (spell.targetPlayerId() == null && spell.ofTargetPlayer()) {
            throw new IllegalStateException("Must target a player");
        }
        GameActionException.throwIfPresent(graveyardTargetGroups.refusal(gameData, spell));
        List<GraveyardTargets.TargetQuestion> questions = graveyardTargetGroups.questions(gameData, spell);
        if (chosen != null && !chosen.stream().flatMap(List::stream).toList().containsAll(named)) {
            throw new IllegalStateException("The spell doesn't target that card in a graveyard");
        }
        if (chosen == null) {
            if (!named.isEmpty()) {
                chosen = graveyardTargetGroups.byGroup(questions, named).orElseThrow(() ->
                        new IllegalStateException("The spell doesn't target that card in a graveyard"));
            } else if (questions.stream().anyMatch(question -> question.max() > 0 && !question.cards().isEmpty())) {
                throw new CastStepStop(request, cast -> spellGraveyardTargetChoices.askNext(gameData,
                        new MultiGraveyardChoiceContext.SpellTargets(spell, questions, cast, List.of())));
            } else {
                return Collections.nCopies(questions.size(), List.of());
            }
        }
        if (chosen.size() != questions.size()) {
            throw new IllegalStateException("The spell doesn't have the graveyard targets announced for it");
        }
        for (int i = 0; i < chosen.size(); i++) {
            GameActionException.throwIfPresent(graveyardTargetGroups.refusal(gameData, spell, questions.get(i),
                    chosen.subList(0, i), chosen.get(i)));
        }
        return chosen;
    }

    /**
     * The instant or sorcery with the cards in graveyards chosen for its target groups there, beside whatever else it
     * targets: a spell it counters, the player whose graveyard they are in, the targets of its other modes.
     */
    StackEntry spellTargetingGraveyardCards(GameData gameData, CastTargets targets, StackEntryType entryType,
                                                    List<CardEffect> effects, int xValue) {
        GraveyardTargets spell = targets.graveyardSpell;
        List<UUID> cardIds = targets.graveyardCardIds.stream().flatMap(List::stream).toList();
        List<UUID> otherTargetIds = spell.boundGroup() == null ? targets.targetIds
                : targets.targetIds.stream().filter(id -> !cardIds.contains(id)).toList();
        boolean targetsSpell = targets.unwrappedNeedsSpellTarget && targets.targetingSpellOnStack;
        boolean playerAmongTargetIds = targets.targetId == null && spell.ofTargetPlayer();
        StackEntry entry = StackEntry.builder(entryType, spell.card(), spell.controllerId(), spell.card().getName(),
                effects)
                .xValue(xValue).targetId(playerAmongTargetIds ? spell.targetPlayerId() : targets.targetId)
                .targetZone(targetsSpell ? Zone.STACK : null).targetCardIds(cardIds).targetIds(otherTargetIds).build();
        if (playerAmongTargetIds) {
            entry.setPrimaryTargetStoredSeparately(false);
        }
        entry.setTargetCardIdsByEffect(EffectResolution.graveyardTargetsByEffect(effects, spell.groups(),
                targets.graveyardCardIds));
        entry.setTargetCardGroupSizes(targets.graveyardCardIds.stream().map(List::size).toList());
        return entry;
    }

    /**
     * Thrown by a cast stopped, before it pays anything, to ask which target group a graveyard card that fits several
     * is chosen for (CR 601.2c).
     */
    static final class CastStoppedForTargetGroup extends RuntimeException {
        final transient Card card;
        final transient TargetGroupAssignmentService.GraveyardGroups question;

        CastStoppedForTargetGroup(Card card, TargetGroupAssignmentService.GraveyardGroups question) {
            super(null, null, false, false);
            this.card = card;
            this.question = question;
        }
    }

    List<UUID> graveyardTargetIds(GameData gameData, UUID primaryTargetId, List<UUID> declaredTargetIds) {
        List<UUID> graveyardTargetIds = new ArrayList<>();
        for (UUID targetId : declaredTargetIds) {
            if (gameQueryService.findCardInGraveyardById(gameData, targetId) != null
                    && !graveyardTargetIds.contains(targetId)) {
                graveyardTargetIds.add(targetId);
            }
        }
        if (primaryTargetId != null
                && gameQueryService.findCardInGraveyardById(gameData, primaryTargetId) != null
                && !graveyardTargetIds.contains(primaryTargetId)) {
            graveyardTargetIds.add(primaryTargetId);
        }
        return graveyardTargetIds;
    }

    /** What the caster reads for the target group at {@code index}: the color or card type its filter asks for. */
    static String targetGroupLabel(TargetFilter filter, int index) {
        CardPredicate predicate = filter instanceof GraveyardCardPredicateTargetFilter graveyard
                ? graveyard.predicate() : null;
        String quality = switch (predicate) {
            case CardColorPredicate color -> color.color().name();
            case CardTypePredicate type -> type.cardType().name();
            case null, default -> "Target " + (index + 1);
        };
        return quality.charAt(0) + quality.substring(1).toLowerCase(java.util.Locale.ROOT);
    }

    private int effectiveMinTargetsForEffects(Card card, List<CardEffect> effects, int xValue,
                                              boolean kicked, boolean giftPromised) {
        Set<Integer> targetGroupIndices = effects.stream()
                .mapToInt(card::getEffectTargetIndex)
                .filter(index -> index >= 0)
                .boxed()
                .collect(java.util.stream.Collectors.toSet());
        return card.getTargetGroups().stream()
                .filter(target -> !card.bindsEffectToTargetGroup(target.getIndex())
                        || targetGroupIndices.contains(target.getIndex()))
                .mapToInt(target -> {
                    int min = giftPromised
                            ? target.getGiftPromisedMinTargets()
                            : kicked ? target.getKickedMinTargets() : target.getMinTargets();
                    if (!target.isXScaled()) {
                        return min;
                    }
                    return target.isExactlyXScaled() ? xValue : Math.min(xValue, min);
                })
                .sum();
    }

    private Zone findOwnedGraveyardOrExileTargetZone(GameData gameData, UUID playerId, UUID targetId) {
        boolean inGraveyard = gameData.playerGraveyards.getOrDefault(playerId, List.of()).stream()
                .anyMatch(card -> card.getId().equals(targetId));
        if (inGraveyard) {
            return Zone.GRAVEYARD;
        }
        boolean inExile = gameData.getPlayerExiledCards(playerId).stream()
                .anyMatch(card -> card.getId().equals(targetId));
        return inExile ? Zone.EXILE : null;
    }
}
