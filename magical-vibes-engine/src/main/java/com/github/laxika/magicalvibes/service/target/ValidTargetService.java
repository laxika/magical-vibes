package com.github.laxika.magicalvibes.service.target;

import com.github.laxika.magicalvibes.model.CardNames;
import com.github.laxika.magicalvibes.model.rules.BlockHistory;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.service.effect.HandCastCardCharacteristicsService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.EffectResolution;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.MultiTargetConstraint;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.filter.TargetFilter;
import com.github.laxika.magicalvibes.model.TargetType;
import com.github.laxika.magicalvibes.model.effect.LinkedCopyScope;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CastTimeXValueModifierEffect;
import com.github.laxika.magicalvibes.model.effect.TargetPredicate;
import com.github.laxika.magicalvibes.model.effect.TargetPredicates;
import com.github.laxika.magicalvibes.model.effect.ConditionalReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyCreatureBlockingThisEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.ExileGraveyardCardWithConditionalBonusEffect;
import com.github.laxika.magicalvibes.model.effect.GraveyardExileScope;
import com.github.laxika.magicalvibes.model.effect.GrantTargetCreatureCardGraveyardCastAndCopyActivatedAbilitiesEffect;
import com.github.laxika.magicalvibes.model.effect.GrantTargetGraveyardCardCastEffect;
import com.github.laxika.magicalvibes.model.effect.PlayTargetCardFromGraveyardWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardFromOpponentGraveyardOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnCardFromGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnTargetCardFromGraveyardOrExileToHandEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnTargetCardsFromGraveyardToBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.TargetCardGroupEffect;
import com.github.laxika.magicalvibes.model.effect.TargetedGraveyardCardsEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.TeamworkCost;
import com.github.laxika.magicalvibes.model.condition.TeamworkCostPaid;
import com.github.laxika.magicalvibes.model.filter.AnyTargetPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.ControlledPermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.ExiledCardPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.GraveyardCardPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.HandCardPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.OwnedPermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.rules.LibraryHistory;
import com.github.laxika.magicalvibes.model.rules.ZoneMoveHistory;
import com.github.laxika.magicalvibes.networking.message.ValidTargetsResponse;
import com.github.laxika.magicalvibes.service.effect.TargetValidationContext;
import com.github.laxika.magicalvibes.service.effect.TargetValidationService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class ValidTargetService {

    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final TargetLegalityService targetLegalityService;
    private final TargetValidationService targetValidationService;
    private final TargetPredicateEvaluationService targetPredicateEvaluationService;
    private final AmountEvaluationService amountEvaluationService;

    @Autowired
    public ValidTargetService(GameQueryService gameQueryService,
                              PredicateEvaluationService predicateEvaluationService,
                              TargetLegalityService targetLegalityService,
                              TargetValidationService targetValidationService,
                              TargetPredicateEvaluationService targetPredicateEvaluationService,
                              AmountEvaluationService amountEvaluationService) {
        this.gameQueryService = gameQueryService;
        this.predicateEvaluationService = predicateEvaluationService;
        this.targetLegalityService = targetLegalityService;
        this.targetValidationService = targetValidationService;
        this.targetPredicateEvaluationService = targetPredicateEvaluationService;
        this.amountEvaluationService = amountEvaluationService;
    }

    public ValidTargetService(GameQueryService gameQueryService,
                              PredicateEvaluationService predicateEvaluationService,
                              TargetLegalityService targetLegalityService,
                              TargetValidationService targetValidationService,
                              TargetPredicateEvaluationService targetPredicateEvaluationService) {
        this(gameQueryService, predicateEvaluationService, targetLegalityService, targetValidationService,
                targetPredicateEvaluationService, new AmountEvaluationService(predicateEvaluationService, gameQueryService));
    }

    /**
     * Legacy 2-arg constructor for contexts that only enumerate player targets for triggers
     * (e.g. StepTriggerService's upkeep pipeline) and never route a permanent through the shared
     * spell-target core. The structural and validator collaborators are left null; calling any
     * permanent-legality method on such an instance would NPE by design.
     */
    public ValidTargetService(GameQueryService gameQueryService,
                              PredicateEvaluationService predicateEvaluationService) {
        this(gameQueryService, predicateEvaluationService, null, null, null);
    }

    /**
     * The Adventure {@code playerId} casts {@code card} as, whose characteristics alone choose its targets
     * (CR 716.3a): its own, or the one a static effect grants it while it is in their hand (Starting Town NPC);
     * {@code null} when it has none.
     */
    public Card adventureCastFace(GameData gameData, UUID playerId, Card card) {
        return CastingPermissionService.adventureSpellCharacteristics(
                HandCastCardCharacteristicsService.effectiveCardIfInHand(gameData, playerId, card, gameQueryService));
    }

    public ValidTargetsResponse computeValidTargetsForSpell(GameData gameData, Card card, UUID controllerId, List<UUID> alreadySelectedIds) {
        return computeValidTargetsForSpell(gameData, card, controllerId, alreadySelectedIds, null, null);
    }

    public ValidTargetsResponse computeValidTargetsForSpell(GameData gameData, Card card, UUID controllerId, List<UUID> alreadySelectedIds, Integer xValue) {
        return computeValidTargetsForSpell(gameData, card, controllerId, alreadySelectedIds, xValue, null);
    }

    /**
     * Returns the target filters for the selected modal modes in target-position order, an "X target" mode
     * contributing one per target {@code modalX} lets it choose.
     */
    private List<TargetFilter> modalTargetFilters(ChooseOneEffect modal, Integer xValue, int modalX) {
        if (modal == null || xValue == null) {
            return List.of();
        }
        List<TargetFilter> filters = new ArrayList<>();
        List<Integer> chosenModeIndices;
        try {
            chosenModeIndices = modal.decodeModeIndices(xValue);
        } catch (IllegalStateException ignored) {
            return List.of();
        }
        for (int modeIndex : chosenModeIndices) {
            ChooseOneEffect.ChooseOneOption option = modal.options().get(modeIndex);
            if (option.targetFilters() != null) {
                filters.addAll(option.targetFilters());
            } else if (option.targetFilter() != null) {
                for (int i = 0; i < modeTargetCount(option, false, modalX); i++) {
                    filters.add(option.targetFilter());
                }
            }
        }
        return filters;
    }

    /**
     * The minimum or maximum number of targets {@code option} takes from its own target filter: an "X target" mode's
     * count is held to the X announced for the spell (CR 601.2b, 601.2c).
     */
    private static int modeTargetCount(ChooseOneEffect.ChooseOneOption option, boolean minimum, int modalX) {
        int count = minimum ? option.minTargets() : option.maxTargets();
        return option.xScaledTargets() ? Math.min(Math.max(0, modalX), count) : count;
    }

    /** Returns the selected modal's total minimum or maximum target count. */
    private int modalTargetCount(ChooseOneEffect modal, Integer xValue, boolean minimum, int fallback, int modalX) {
        if (modal == null || xValue == null) {
            return fallback;
        }
        List<Integer> chosenModeIndices;
        try {
            chosenModeIndices = modal.decodeModeIndices(xValue);
        } catch (IllegalStateException ignored) {
            return fallback;
        }
        int count = 0;
        for (int modeIndex : chosenModeIndices) {
            ChooseOneEffect.ChooseOneOption option = modal.options().get(modeIndex);
            if (option.targetFilters() != null) {
                count += option.targetFilters().size();
            } else {
                count += modeTargetCount(option, minimum, modalX);
            }
        }
        return count;
    }

    public ValidTargetsResponse computeValidTargetsForSpell(GameData gameData, Card card, UUID controllerId, List<UUID> alreadySelectedIds, Integer xValue, Boolean kicked) {
        return computeValidTargetsForSpell(gameData, card, controllerId, alreadySelectedIds, xValue, kicked, null);
    }

    /**
     * As {@link #computeValidTargetsForSpell(GameData, Card, UUID, List, Integer, Boolean)}, for a modal spell that
     * announces {@code modalXValue} as its X beside the mode selection {@code xValue} carries: an "X target" mode
     * takes that many targets, or none when it announces no X (CR 601.2b, 601.2c).
     */
    public ValidTargetsResponse computeValidTargetsForSpell(GameData gameData, Card card, UUID controllerId,
                                                            List<UUID> alreadySelectedIds, Integer xValue,
                                                            Boolean kicked, Integer modalXValue) {
        return computeValidTargetsForSpell(gameData, card, controllerId, alreadySelectedIds, xValue, kicked, true,
                modalXValue);
    }

    /**
     * The permanents {@code spell} could target ("each other creature that spell could target", "nonland permanents
     * that spell could target"): every permanent its controller could choose as one of its targets with its card, X
     * and mode as it is on the stack, by the same rules as casting (CR 115.1). Not a choice made while casting, so no
     * Flagbearer requirement applies.
     */
    public Set<UUID> permanentIdsSpellCouldTarget(GameData gameData, StackEntry spell) {
        return Set.copyOf(computeValidTargetsForSpell(gameData, spell.getCard(), spell.getControllerId(), List.of(),
                spell.getXValue(), null, false, null).validPermanentIds());
    }

    private ValidTargetsResponse computeValidTargetsForSpell(GameData gameData, Card card, UUID controllerId,
                                                              List<UUID> alreadySelectedIds, Integer xValue,
                                                              Boolean kicked, boolean applyFlagbearerRequirement,
                                                              Integer modalXValue) {
        int effectiveXValue = resolveCastTimeXValue(gameData, card, controllerId, xValue);
        int modalX = modalXValue != null ? modalXValue : 0;

        // For modal spells (and modal ETB creatures) the request's xValue carries the encoded
        // mode selection; resolve to the chosen mode's effects so targeting reflects that mode.
        ChooseOneEffect modalEffect = findModalEffect(card);
        ChooseOneEffect.ChooseOneOption chosenMode = findChosenMode(card, xValue);
        Integer modeSelection = chosenMode != null || hasModalEffect(card) && xValue != null ? xValue : null;
        List<TargetFilter> modalTargetFilters = modalTargetFilters(modalEffect, xValue, modalX);
        boolean isMultiTarget = card.getMaxTargets() > 1 || modalTargetFilters.size() > 1;

        List<CardEffect> spellEffects = card.getCastingCostsAndSpellEffects();
        List<CardEffect> etbEffects = card.getOwnEntryEffects();
        if (spellEffects.stream()
                .filter(com.github.laxika.magicalvibes.model.effect.GainControlOfTargetEffect.class::isInstance)
                .map(com.github.laxika.magicalvibes.model.effect.GainControlOfTargetEffect.class::cast)
                .anyMatch(com.github.laxika.magicalvibes.model.effect.GainControlOfTargetEffect::opponentChoosesTarget)) {
            List<UUID> validOpponentIds = targetLegalityService.computeValidOpponentChosenTargetPlayers(
                    gameData, card, controllerId, effectiveXValue, Boolean.TRUE.equals(kicked));
            return new ValidTargetsResponse(List.of(), validOpponentIds, List.of(), List.of(),
                    1, 1, "Choose an opponent for " + card.getName());
        }
        TargetFilter modeFilter = chosenMode != null && chosenMode.targetFilter() != null ? chosenMode.targetFilter()
                : modalTargetFilters.size() == 1 ? modalTargetFilters.getFirst() : null;
        List<TargetFilter> targetFilters = modalTargetFilters.isEmpty()
                ? card.getMultiTargetFilters(Boolean.TRUE.equals(kicked)) : modalTargetFilters;
        Set<TargetType> allowedTargets;
        if (kicked != null || modeSelection != null) {
            spellEffects = EffectResolution.resolveEffects(spellEffects, kicked, modeSelection);
            if (modeSelection != null) {
                etbEffects = EffectResolution.resolveEffects(etbEffects, kicked, modeSelection);
            }
            allowedTargets = EffectResolution.computeAllowedTargets(
                    spellEffects, etbEffects, card.isAuraThatRequiresAttachment(), card.isEnchantPlayer());
        } else {
            // Includes the ETB abilities' targets: an ETB target prompt and the AI's ETB target
            // choice both draw on this card-wide view.
            allowedTargets = EffectResolution.computeAllowedTargets(spellEffects, etbEffects,
                    card.isAuraThatRequiresAttachment(), card.isEnchantPlayer());
        }

        // A spell whose required target only its target group declares ("Target permanent.", Indicate; Intuition's
        // "target opponent", read by its steps) has no effect-derived target types above to say what it can target.
        TargetFilter declaredTargetFilter = card.getTargetFilter(Boolean.TRUE.equals(kicked));
        if (modeSelection == null
                && EffectResolution.requiresTargetOnlyThroughTargetGroup(card, spellEffects, declaredTargetFilter)) {
            allowedTargets = new java.util.HashSet<>(allowedTargets);
            if (TargetLegalityService.targetFilterAllowsPermanent(declaredTargetFilter)) {
                allowedTargets.add(TargetType.PERMANENT);
            }
            if (TargetLegalityService.targetFilterAllowsPlayer(declaredTargetFilter)) {
                allowedTargets.add(TargetType.PLAYER);
            }
        }

        List<UUID> validPermanentIds = new ArrayList<>();
        List<UUID> validPlayerIds = new ArrayList<>();
        List<UUID> validGraveyardCardIds = new ArrayList<>();
        List<UUID> validExiledCardIds = new ArrayList<>();
        List<UUID> validHandCardIds = new ArrayList<>();
        Set<UUID> excludeIds = alreadySelectedIds != null && !card.isAllowSharedTargets()
                ? Set.copyOf(alreadySelectedIds) : Set.of();

        int positionIndex = alreadySelectedIds != null ? alreadySelectedIds.size() : 0;
        if (isMultiTarget && positionIndex < targetFilters.size()
                && (targetFilters.get(positionIndex) instanceof PermanentPredicateTargetFilter
                || targetFilters.get(positionIndex) instanceof AnyTargetPredicateTargetFilter)) {
            allowedTargets = new java.util.HashSet<>(allowedTargets);
            allowedTargets.add(TargetType.PERMANENT);
        }
        // A prepared modal spell (its modes already chosen) still lists its modal among its card
        // effects, so a slot declared as a player target (alone or among "any target" choices, as
        // "target opponent or planeswalker") only shows up through its filter.
        if (isMultiTarget && positionIndex < targetFilters.size()
                && TargetLegalityService.targetFilterAllowsPlayer(targetFilters.get(positionIndex))) {
            allowedTargets = new java.util.HashSet<>(allowedTargets);
            allowedTargets.add(TargetType.PLAYER);
        }

        if (allowedTargets.equals(Set.of(TargetType.SPELL_ON_STACK))) {
            TargetFilter filter = positionIndex < targetFilters.size() ? targetFilters.get(positionIndex)
                    : TargetLegalityService.stackTargetFilter(modeFilter != null ? modeFilter
                            : card.getTargetFilter(Boolean.TRUE.equals(kicked)), card.getCastingCostsAndSpellEffects());
            List<UUID> stackIds = gameData.stack.stream().map(com.github.laxika.magicalvibes.model.StackEntry::getTargetableId)
                    .filter(id -> !excludeIds.contains(id))
                    .filter(id -> targetLegalityService.checkSpellTargetOnStack(gameData, id, filter,
                            controllerId, null, xValue, kicked).isEmpty()).toList();
            return new ValidTargetsResponse(stackIds, List.of(), List.of(), List.of(),
                    card.getMinTargets(), card.getMaxTargets(), "Select a stack target for " + card.getName());
        }

        if (allowedTargets.contains(TargetType.PERMANENT)) {
            // Determine per-position filter for multi-target spells; a chosen mode's
            // filter override plays the same role for modal spells.
            TargetFilter positionFilter = isMultiTarget && positionIndex < targetFilters.size()
                    ? targetFilters.get(positionIndex)
                    : modeFilter;

            if (!gameQueryService.isPeaceTalksActive(gameData)) {
            List<CardEffect> effectiveSpellEffects = spellEffects;
            gameData.forEachPermanent((playerId, perm) -> {
                if (excludeIds.contains(perm.getId())) return;
                if (isValidPermanentTarget(gameData, card, perm, controllerId, isMultiTarget, positionFilter,
                        effectiveSpellEffects, xValue, kicked)) {
                    validPermanentIds.add(perm.getId());
                }
            });

            // Optional single-target groups ("up to one target artifact, up to one target creature, ...")
            // may be skipped, so offer every permanent that still fits a group no other target fills.
            if (isMultiTarget && modalTargetFilters.isEmpty() && chosenMode == null
                    && targetLegalityService.hasAllOptionalPermanentTargetGroups(card)) {
                List<UUID> selected = alreadySelectedIds != null ? alreadySelectedIds : List.of();
                List<CardEffect> groupSpellEffects = spellEffects;
                validPermanentIds.clear();
                gameData.forEachPermanent((playerId, perm) -> {
                    if (excludeIds.contains(perm.getId())) return;
                    List<UUID> trial = new ArrayList<>(selected);
                    trial.add(perm.getId());
                    if (card.getTargetGroups().stream().anyMatch(group ->
                            isValidPermanentTarget(gameData, card, perm, controllerId, true,
                                    group.getFilter(), groupSpellEffects, xValue, kicked))
                            && targetLegalityService.fitsOptionalPermanentTargetGroups(
                            gameData, card, controllerId, trial)) {
                        validPermanentIds.add(perm.getId());
                    }
                });
            }

            // Cross-target restriction (e.g. Rivals' Duel): once a creature is chosen, later
            // positions may not choose a creature that shares a creature type with it.
            if (card.getMultiTargetConstraint() == MultiTargetConstraint.SHARE_NO_CREATURE_TYPES && !excludeIds.isEmpty()) {
                List<Permanent> selected = excludeIds.stream()
                        .map(id -> gameQueryService.findPermanentById(gameData, id))
                        .filter(java.util.Objects::nonNull)
                        .toList();
                validPermanentIds.removeIf(id -> {
                    Permanent perm = gameQueryService.findPermanentById(gameData, id);
                    return perm != null && selected.stream()
                            .anyMatch(sel -> gameQueryService.shareCreatureType(gameData, sel, perm));
                });
            }
            if (card.getMultiTargetConstraint() == MultiTargetConstraint.SHARE_CREATURE_TYPES && !excludeIds.isEmpty()) {
                List<Permanent> selected = excludeIds.stream()
                        .map(id -> gameQueryService.findPermanentById(gameData, id))
                        .filter(java.util.Objects::nonNull)
                        .toList();
                validPermanentIds.removeIf(id -> {
                    Permanent candidate = gameQueryService.findPermanentById(gameData, id);
                    return candidate == null || selected.stream()
                            .noneMatch(sel -> gameQueryService.shareCreatureType(gameData, sel, candidate));
                });
            }
            if (card.getMultiTargetConstraint() == MultiTargetConstraint.SHARE_TOUGHNESS && !excludeIds.isEmpty()) {
                List<Permanent> selected = excludeIds.stream()
                        .map(id -> gameQueryService.findPermanentById(gameData, id))
                        .filter(java.util.Objects::nonNull)
                        .toList();
                validPermanentIds.removeIf(id -> {
                    Permanent candidate = gameQueryService.findPermanentById(gameData, id);
                    return candidate == null || selected.stream()
                            .anyMatch(sel -> !gameQueryService.haveEqualToughness(gameData, sel, candidate));
                });
            }
            if (card.getMultiTargetConstraint() == MultiTargetConstraint.SHARE_PERMANENT_TYPE && !excludeIds.isEmpty()) {
                List<Permanent> selected = excludeIds.stream()
                        .map(id -> gameQueryService.findPermanentById(gameData, id))
                        .filter(java.util.Objects::nonNull)
                        .toList();
                validPermanentIds.removeIf(id -> {
                    Permanent candidate = gameQueryService.findPermanentById(gameData, id);
                    return candidate != null && selected.stream()
                            .noneMatch(sel -> gameQueryService.sharesPermanentType(gameData, sel, candidate));
                });
            }
            if (card.getMultiTargetConstraint() == MultiTargetConstraint.SHARE_CARD_TYPE && !excludeIds.isEmpty()) {
                List<Permanent> selected = excludeIds.stream()
                        .map(id -> gameQueryService.findPermanentById(gameData, id))
                        .filter(java.util.Objects::nonNull)
                        .toList();
                validPermanentIds.removeIf(id -> {
                    Permanent candidate = gameQueryService.findPermanentById(gameData, id);
                    return candidate != null && selected.stream()
                            .noneMatch(sel -> gameQueryService.sharesCardType(gameData, sel, candidate));
                });
            }
            if ((card.getMultiTargetConstraint() == MultiTargetConstraint.SHARE_ARTIFACT_CREATURE_OR_LAND_TYPE
                    || card.getMultiTargetConstraint() == MultiTargetConstraint.SHARE_ARTIFACT_OR_CREATURE_TYPE)
                    && !excludeIds.isEmpty()) {
                List<Permanent> selected = excludeIds.stream()
                        .map(id -> gameQueryService.findPermanentById(gameData, id))
                        .filter(java.util.Objects::nonNull)
                        .toList();
                validPermanentIds.removeIf(id -> {
                    Permanent candidate = gameQueryService.findPermanentById(gameData, id);
                    return candidate == null || selected.stream().noneMatch(sel ->
                            card.getMultiTargetConstraint()
                                            == MultiTargetConstraint.SHARE_ARTIFACT_CREATURE_OR_LAND_TYPE
                                    ? gameQueryService.sharesArtifactCreatureOrLandType(gameData, sel, candidate)
                                    : gameQueryService.sharesArtifactOrCreatureType(gameData, sel, candidate));
                });
            }
            if (card.getMultiTargetConstraint()
                    == MultiTargetConstraint.AT_MOST_ONE_ARTIFACT_ONE_CREATURE_ONE_ENCHANTMENT_AND_ONE_PLANESWALKER
                    && alreadySelectedIds != null && !alreadySelectedIds.isEmpty()) {
                validPermanentIds.removeIf(id -> {
                    List<UUID> trialTargets = new ArrayList<>(alreadySelectedIds);
                    trialTargets.add(id);
                    return !targetLegalityService.fitsAtMostOneArtifactCreatureEnchantmentAndPlaneswalker(
                            gameData, trialTargets);
                });
            }
            if (card.getMultiTargetConstraint()
                    == MultiTargetConstraint.AT_MOST_ONE_ARTIFACT_ONE_CREATURE_ONE_ENCHANTMENT_ONE_PLANESWALKER_AND_ONE_LAND
                    && alreadySelectedIds != null && !alreadySelectedIds.isEmpty()) {
                validPermanentIds.removeIf(id -> {
                    List<UUID> trialTargets = new ArrayList<>(alreadySelectedIds);
                    trialTargets.add(id);
                    return !targetLegalityService.fitsAtMostOneArtifactCreatureEnchantmentPlaneswalkerAndLand(
                            gameData, trialTargets);
                });
            }
            // Cross-target restriction (Bioshift): later positions may only choose permanents
            // controlled by the first target's controller.
            if (card.getMultiTargetConstraint() == MultiTargetConstraint.CONTROLLED_BY_FIRST_TARGET
                    && alreadySelectedIds != null && !alreadySelectedIds.isEmpty()) {
                UUID requiredControllerId = controllerOfFirstTarget(gameData, alreadySelectedIds.getFirst());
                validPermanentIds.removeIf(id ->
                        !java.util.Objects.equals(requiredControllerId,
                                gameQueryService.findPermanentController(gameData, id)));
            }
            if (card.getMultiTargetConstraint()
                    == MultiTargetConstraint.SAME_CREATURE_OR_LAND_TYPE_AS_FIRST_AURA_HOST
                    && alreadySelectedIds != null && !alreadySelectedIds.isEmpty()) {
                Permanent aura = gameQueryService.findPermanentById(gameData, alreadySelectedIds.getFirst());
                validPermanentIds.removeIf(id -> {
                    Permanent candidate = gameQueryService.findPermanentById(gameData, id);
                    return !isAnotherPermanentOfAuraHostType(gameData, aura, candidate);
                });
            }
            if (card.getMultiTargetConstraint() == MultiTargetConstraint.ATTACHED_TO_FIRST_TARGET
                    && alreadySelectedIds != null && !alreadySelectedIds.isEmpty()
                    && !excludeIds.isEmpty()) {
                Permanent firstTarget = gameQueryService.findPermanentById(
                        gameData, alreadySelectedIds.getFirst());
                validPermanentIds.removeIf(id -> {
                    Permanent target = gameQueryService.findPermanentById(gameData, id);
                    return firstTarget == null || target == null
                            || !firstTarget.getId().equals(target.getAttachedTo());
                });
            }
            if (card.getMultiTargetConstraint() == MultiTargetConstraint.BLOCKED_BY_FIRST_TARGET
                    && alreadySelectedIds != null && !alreadySelectedIds.isEmpty()) {
                validPlayerIds.clear();
                validGraveyardCardIds.clear();
                validPermanentIds.removeIf(id -> !wasBlockedByFirstTargetThisTurn(
                        gameData, alreadySelectedIds.getFirst(), id));
            }
            if (isOnePerControllerConstraint(card.getMultiTargetConstraint())
                    && !excludeIds.isEmpty()) {
                Set<UUID> selectedControllers = excludeIds.stream()
                        .map(id -> gameQueryService.findPermanentController(gameData, id))
                        .filter(java.util.Objects::nonNull)
                        .collect(Collectors.toSet());
                validPermanentIds.removeIf(id ->
                        selectedControllers.contains(gameQueryService.findPermanentController(gameData, id)));
            }
            }
        }

        if (allowedTargets.contains(TargetType.PLAYER)) {
            boolean positionAllowsPlayers;
            if (!isMultiTarget) {
                positionAllowsPlayers = true;
            } else {
                TargetFilter positionFilter = positionIndex < targetFilters.size()
                        ? targetFilters.get(positionIndex) : null;
                // A mode's slot declared without a filter (Fire's "any target") targets what its effects can.
                positionAllowsPlayers = modalEffect != null && xValue != null
                        ? positionFilter == null || positionFilter instanceof PlayerPredicateTargetFilter
                        || positionFilter instanceof AnyTargetPredicateTargetFilter
                        : card.doesPositionAllowPlayerTargets(positionIndex, Boolean.TRUE.equals(kicked));
            }

            if (positionAllowsPlayers && !gameQueryService.isPeaceTalksActive(gameData)) {
                for (UUID playerId : gameData.playerIds) {
                    if (excludeIds.contains(playerId)) continue;
                    TargetFilter playerFilter = isMultiTarget && positionIndex < targetFilters.size()
                            ? targetFilters.get(positionIndex)
                            : modeFilter != null ? modeFilter : card.getTargetFilter(Boolean.TRUE.equals(kicked));
                    if (isValidPlayerTarget(gameData, playerFilter,
                            playerId, controllerId, null, card)) {
                        validPlayerIds.add(playerId);
                    }
                }
            }
        }

        if (card.getMultiTargetConstraint() == MultiTargetConstraint.AT_MOST_TWO_CREATURES_AND_TWO_PLAYERS) {
            List<UUID> already = alreadySelectedIds != null ? alreadySelectedIds : List.of();
            validPermanentIds.removeIf(id -> {
                List<UUID> trial = new ArrayList<>(already);
                trial.add(id);
                return !targetLegalityService.fitsAtMostTwoCreaturesAndTwoPlayers(gameData, trial);
            });
            validPlayerIds.removeIf(id -> {
                List<UUID> trial = new ArrayList<>(already);
                trial.add(id);
                return !targetLegalityService.fitsAtMostTwoCreaturesAndTwoPlayers(gameData, trial);
            });
        }

        if (allowedTargets.contains(TargetType.GRAVEYARD)) {
            // A graveyard target group declares its own scope + card filter, so per-position
            // enumeration honours the group being filled (Spelltwine: own graveyard, then an
            // opponent's). Groups that declare no graveyard filter keep the card-wide enumeration.
            TargetFilter graveyardPositionFilter = isMultiTarget && positionIndex < targetFilters.size()
                    ? targetFilters.get(positionIndex)
                    : null;
            if (graveyardPositionFilter instanceof GraveyardCardPredicateTargetFilter graveyardFilter) {
                validGraveyardCardIds.addAll(
                computeValidGraveyardTargetsForFilter(gameData, card, graveyardFilter, controllerId,
                                excludeIds, card.getMultiTargetConstraint(), xValue));
            } else {
                validGraveyardCardIds.addAll(computeValidGraveyardTargets(gameData, card, spellEffects, controllerId, xValue,
                        null));
            }
            if (card.getMultiTargetConstraint() == MultiTargetConstraint.DIFFERENT_NAMES
                    && !excludeIds.isEmpty()) {
                validGraveyardCardIds.removeIf(id -> {
                    Card candidate = gameQueryService.findCardInGraveyardById(gameData, id);
                    return candidate != null && !hasDifferentNameFromSelected(gameData, candidate, excludeIds);
                });
            }
            if (card.getMultiTargetConstraint() == MultiTargetConstraint.DIFFERENT_MANA_VALUES
                    && !excludeIds.isEmpty()) {
                Set<Integer> selectedManaValues = excludeIds.stream()
                        .map(id -> gameQueryService.findCardInGraveyardById(gameData, id))
                        .filter(java.util.Objects::nonNull)
                        .map(gameData::manaValueOf)
                        .collect(Collectors.toSet());
                validGraveyardCardIds.removeIf(id -> {
                    Card candidate = gameQueryService.findCardInGraveyardById(gameData, id);
                    return candidate != null && selectedManaValues.contains(gameData.manaValueOf(candidate));
                });
            }
        }

        if (allowedTargets.contains(TargetType.EXILE)) {
            validExiledCardIds.addAll(computeValidExiledTargetsForSpell(
                    gameData, card, spellEffects, controllerId, excludeIds, effectiveXValue));
        }

        if (allowedTargets.contains(TargetType.HAND)) {
            TargetFilter handPositionFilter = isMultiTarget && positionIndex < targetFilters.size()
                    ? targetFilters.get(positionIndex) : modeFilter;
            validHandCardIds.addAll(computeValidHandTargetsForSpell(
                    gameData, card, spellEffects, controllerId, excludeIds, effectiveXValue,
                    handPositionFilter));
        }

        String prompt = "Select a target for " + card.getName();
        if (isMultiTarget) {
            prompt = "Select targets for " + card.getName();
        }

        boolean isKicked = Boolean.TRUE.equals(kicked);
        int effectiveX = xValue != null ? xValue : 0;
        int responseMinTargets;
        int responseMaxTargets;
        if (modalEffect != null && modalEffect.allowRepeatedModes() && modalEffect.variableModeCount()) {
            responseMinTargets = modalTargetCount(modalEffect, xValue, true, card.getMinTargets(), modalX);
            responseMaxTargets = modalTargetCount(modalEffect, xValue, false, card.getMaxTargets(), modalX);
        } else if (chosenMode != null && chosenMode.targetFilters() != null) {
            responseMinTargets = chosenMode.targetFilters().size();
            responseMaxTargets = chosenMode.targetFilters().size();
        } else if (chosenMode != null && chosenMode.targetFilter() != null) {
            // The mode is chosen by xValue, so an "X target" mode's count follows the X announced beside it.
            responseMinTargets = modeTargetCount(chosenMode, true, modalX);
            responseMaxTargets = modeTargetCount(chosenMode, false, modalX);
        } else {
            responseMinTargets = card.getEffectiveMinTargets(effectiveXValue, isKicked);
            responseMaxTargets = targetLegalityService.getEffectiveMaxTargets(
                    gameData, card, controllerId, effectiveX, isKicked);
        }
        if (applyFlagbearerRequirement) {
            enforceSpellFlagbearerTargetChoice(gameData, card, controllerId, alreadySelectedIds, xValue,
                    kicked, modalXValue, responseMaxTargets, validPermanentIds, validPlayerIds);
        }
        return new ValidTargetsResponse(validPermanentIds, validPlayerIds, validGraveyardCardIds,
                validExiledCardIds, validHandCardIds, responseMinTargets, responseMaxTargets, prompt);
    }

    private void enforceSpellFlagbearerTargetChoice(GameData gameData, Card card, UUID controllerId,
                                                     List<UUID> alreadySelectedIds, Integer xValue, Boolean kicked,
                                                     Integer modalXValue, int maxTargets, List<UUID> validPermanentIds,
                                                     List<UUID> validPlayerIds) {
        List<UUID> selected = alreadySelectedIds == null ? List.of() : alreadySelectedIds;
        if (!gameQueryService.hasFlagbearerTargetRequirementFromOpponent(gameData, controllerId)
                || selected.stream().anyMatch(id -> isFlagbearerTarget(gameData, id))) return;
        if (selected.size() + 1 >= maxTargets) {
            enforceFlagbearerTargetChoice(gameData, controllerId, selected, validPermanentIds, validPlayerIds);
            return;
        }
        boolean flagbearerAvailableNow = validPermanentIds.stream().anyMatch(id -> isFlagbearerTarget(gameData, id))
                || validPlayerIds.stream().anyMatch(id -> isFlagbearerTarget(gameData, id));
        if (!flagbearerAvailableNow) return;
        java.util.function.Predicate<UUID> cannotSatisfyRequirement = candidateId -> {
            if (isFlagbearerTarget(gameData, candidateId)) return false;
            List<UUID> trial = new ArrayList<>(selected);
            trial.add(candidateId);
            return !canChooseFlagbearerInLaterSpellSlot(gameData, card, controllerId, trial, xValue, kicked, modalXValue,
                    maxTargets);
        };
        validPermanentIds.removeIf(cannotSatisfyRequirement);
        validPlayerIds.removeIf(cannotSatisfyRequirement);
    }

    private boolean canChooseFlagbearerInLaterSpellSlot(GameData gameData, Card card, UUID controllerId,
                                                        List<UUID> selected, Integer xValue, Boolean kicked,
                                                        Integer modalXValue, int maxTargets) {
        if (selected.size() >= maxTargets) return false;
        ValidTargetsResponse next = computeValidTargetsForSpell(
                gameData, card, controllerId, selected, xValue, kicked, false, modalXValue);
        List<UUID> candidates = new ArrayList<>(next.validPermanentIds());
        candidates.addAll(next.validPlayerIds());
        if (candidates.stream().anyMatch(id -> isFlagbearerTarget(gameData, id))) return true;
        if (selected.size() + 1 >= maxTargets) return false;
        candidates.addAll(next.validGraveyardCardIds());
        candidates.addAll(next.validExiledCardIds());
        candidates.addAll(next.validHandCardIds());
        for (UUID candidate : candidates) {
            List<UUID> trial = new ArrayList<>(selected);
            trial.add(candidate);
            if (canChooseFlagbearerInLaterSpellSlot(gameData, card, controllerId, trial, xValue, kicked, modalXValue,
                    maxTargets)) {
                return true;
            }
        }
        return false;
    }

    private List<UUID> computeValidHandTargetsForSpell(GameData gameData, Card card,
                                                        List<CardEffect> spellEffects,
                                                        UUID controllerId, Set<UUID> excludeIds,
                                                        int xValue, TargetFilter positionFilter) {
        FilterContext context = targetFilterContext(gameData, card.getId(), controllerId, xValue);
        List<UUID> validIds = new ArrayList<>();
        for (Card candidate : gameData.playerHands.getOrDefault(controllerId, List.of())) {
            if (excludeIds.contains(candidate.getId()) || candidate.getId().equals(card.getId())) {
                continue;
            }
            if (positionFilter instanceof HandCardPredicateTargetFilter handFilter
                    && !predicateEvaluationService.matchesCardPredicate(
                    candidate, handFilter.predicate(), card.getId(), gameData, controllerId)) {
                continue;
            }
            boolean valid = spellEffects.stream()
                    .filter(effect -> effect.targetSpec().admits(TargetPredicate.Kind.HAND_CARD))
                    .anyMatch(effect -> targetPredicateEvaluationService.matchesHandCard(
                            effect.targetSpec().targetPredicate(), candidate, controllerId, context)
                            && targetValidationService.checkEffectTargets(List.of(effect),
                            new TargetValidationContext(gameData, candidate.getId(),
                                    com.github.laxika.magicalvibes.model.Zone.HAND, card, xValue,
                                    controllerId, null)).isEmpty());
            if (valid) {
                validIds.add(candidate.getId());
            }
        }
        return validIds;
    }

    private List<UUID> computeValidExiledTargetsForSpell(GameData gameData, Card card,
                                                          List<CardEffect> spellEffects,
                                                          UUID controllerId, Set<UUID> excludeIds,
                                                          int xValue) {
        FilterContext context = targetFilterContext(gameData, card.getId(), controllerId, xValue);
        List<UUID> validIds = new ArrayList<>();
        for (var exiledEntry : gameData.exiledCards) {
            UUID cardId = exiledEntry.card().getId();
            if (excludeIds.contains(cardId)) {
                continue;
            }
            boolean valid = spellEffects.stream()
                    .filter(effect -> effect.targetSpec().admits(TargetPredicate.Kind.EXILED_CARD))
                    .anyMatch(effect -> targetPredicateEvaluationService.matchesExiledCard(
                            effect.targetSpec().targetPredicate(), exiledEntry.card(), context)
                            && targetValidationService.checkEffectTargets(List.of(effect),
                            new TargetValidationContext(gameData, cardId,
                                    com.github.laxika.magicalvibes.model.Zone.EXILE, card, xValue,
                                    controllerId, null)).isEmpty());
            if (valid) {
                validIds.add(cardId);
            }
        }
        return validIds;
    }

    private int resolveCastTimeXValue(GameData gameData, Card card, UUID controllerId, Integer announcedXValue) {
        int announced = announcedXValue != null ? announcedXValue : 0;
        int effectiveXValue = card.getSpellEffects().stream()
                .filter(com.github.laxika.magicalvibes.model.effect.CastTimeXValueEffect.class::isInstance)
                .map(com.github.laxika.magicalvibes.model.effect.CastTimeXValueEffect.class::cast)
                .map(com.github.laxika.magicalvibes.model.effect.CastTimeXValueEffect::castTimeXValue)
                .filter(amount -> amount != null)
                .findFirst()
                .map(amount -> amountEvaluationService.evaluate(gameData, amount,
                        AmountContext.forCasting(controllerId, announced, card)))
                .orElse(announced);
        for (Permanent permanent : gameData.playerBattlefields.getOrDefault(controllerId, List.of())) {
            for (CardEffect effect : permanent.getCard().getStaticEffects()) {
                if (effect instanceof CastTimeXValueModifierEffect modifier
                        && modifier.appliesTo(card, controllerId, controllerId)) {
                    effectiveXValue = modifier.modifyCastTimeXValue(effectiveXValue);
                }
            }
        }
        return effectiveXValue;
    }

    /** Finds the card's modal effect in its spell ability, if any. */
    private ChooseOneEffect findModalEffect(Card card) {
        for (CardEffect e : card.getCastingCostsAndSpellEffects()) {
            if (e instanceof ChooseOneEffect coe && coe.chosenByCaster()) return coe;
        }
        return null;
    }

    private boolean hasModalEffect(Card card) {
        return findModalEffect(card) != null;
    }

    /**
     * Resolves the single chosen mode of a modal card from the request's encoded xValue.
     * Returns null for non-modal cards, missing/skip ({@code < 0}) selections, and
     * choose-multiple selections.
     */
    private ChooseOneEffect.ChooseOneOption findChosenMode(Card card, Integer xValue) {
        if (xValue == null) return null;
        ChooseOneEffect modal = findModalEffect(card);
        if (modal == null) return null;
        if (modal.choicesRequired() == 1 && modal.choicesMax() == 1) {
            if (xValue < 0 || xValue >= modal.options().size()) return null;
            return modal.options().get(xValue);
        }
        // Variable / choose-multiple: only resolve a single chosen mode for per-mode filter preview
        if (xValue < 0) {
            try {
                List<Integer> chosen = modal.decodeModeIndices(xValue);
                if (chosen.size() == 1) {
                    return modal.options().get(chosen.getFirst());
                }
            } catch (IllegalStateException ignored) {
                return null;
            }
        }
        return null;
    }

    public ValidTargetsResponse computeValidTargetsForAbility(GameData gameData, Card sourceCard, ActivatedAbility ability, UUID controllerId, int permanentIndex) {
        return computeValidTargetsForAbility(gameData, sourceCard, ability, controllerId, permanentIndex, List.of());
    }

    public ValidTargetsResponse computeValidTargetsForAbility(GameData gameData, Card sourceCard, ActivatedAbility ability, UUID controllerId, int permanentIndex, List<UUID> alreadySelectedIds) {
        return computeValidTargetsForAbility(gameData, sourceCard, ability, controllerId, permanentIndex, alreadySelectedIds, null);
    }

    /**
     * The legal new targets for {@code entry}, an activated or triggered ability on the stack or a copy of one, for
     * {@code controllerId} (CR 115.7, 707.10c). They are legal for its X, and judged from its source as it is on the
     * battlefield, since a copy's own card is a new object. {@code ability} is the activated ability it came from when
     * known, else {@code null}: then, as for an ability whose mode was chosen at activation, the targets follow from
     * the entry's own effects and target filter.
     */
    public ValidTargetsResponse computeNewTargetsForAbility(GameData gameData, StackEntry entry,
                                                            ActivatedAbility ability, UUID controllerId) {
        boolean known = ability != null && !ability.isModalChoiceAtActivation();
        ActivatedAbility targeting = ability;
        if (!known) {
            TargetFilter filter = entry.getTargetFilter();
            if (filter == null && entry.getTargetIds().size() == 1 && !entry.getTargetFilters().isEmpty()) {
                filter = entry.getTargetFilters().getFirst();
            }
            targeting = new ActivatedAbility(false, null, List.copyOf(entry.getEffectsToResolve()), "new targets",
                    filter);
        }
        Card sourceCard = entry.getCard();
        int permanentIndex = -1;
        UUID sourcePermanentId = entry.getSourcePermanentId();
        for (UUID playerId : gameData.orderedPlayerIds) {
            List<Permanent> battlefield = gameData.playerBattlefields.getOrDefault(playerId, List.of());
            for (int i = 0; i < battlefield.size(); i++) {
                if (battlefield.get(i).getId().equals(sourcePermanentId)) {
                    sourceCard = battlefield.get(i).getCard();
                    permanentIndex = i;
                }
            }
        }
        return computeValidTargetsForAbility(gameData, sourceCard, targeting, controllerId, permanentIndex, List.of(),
                entry.getXValue());
    }

    /**
     * Enumerates an ability's legal targets. {@code xValue} is the X the player announced for an
     * {@code {X}} cost: it bounds the target count for X-scaled abilities (Runed Arch's "X target creatures with
     * power 2 or less") and is the X a target restriction reads ("target creature with power X or less"). For an
     * ability whose mode is chosen at activation it is the encoded mode instead. An ability that divides an amount
     * among its targets takes no more of them than that amount, each getting at least one (CR 601.2d).
     */
    public ValidTargetsResponse computeValidTargetsForAbility(GameData gameData, Card sourceCard, ActivatedAbility ability, UUID controllerId, int permanentIndex, List<UUID> alreadySelectedIds, Integer xValue) {
        ValidTargetsResponse valid = enumerateTargetsForAbility(gameData, sourceCard, ability, controllerId,
                permanentIndex, alreadySelectedIds, xValue);
        AbilityDivision division = AbilityDivision.of(ability.getEffects());
        return division == null ? valid
                : withDivisionBounds(gameData, valid, division, sourceCard, ability, controllerId, alreadySelectedIds, xValue);
    }

    private ValidTargetsResponse withDivisionBounds(GameData gameData, ValidTargetsResponse valid,
                                                    AbilityDivision division, Card sourceCard,
                                                    ActivatedAbility ability, UUID controllerId,
                                                    List<UUID> alreadySelectedIds, Integer xValue) {
        boolean announcesCount = AbilityDivision.listsTargets(ability) || ability.getMaxTargets() > 1;
        int maxTargets = Math.min(announcesCount ? valid.maxTargets() : Integer.MAX_VALUE, division.maxTargets());
        if (!AbilityDivision.totalComesFromCosts(ability.getEffects())) {
            UUID sourceId = targetLegalityService.findSourcePermanentIdByCardId(gameData, sourceCard.getId());
            Permanent source = sourceId == null ? null : gameQueryService.findPermanentById(gameData, sourceId);
            maxTargets = Math.min(maxTargets, Math.max(0, amountEvaluationService.evaluate(gameData, division.total(),
                    new AmountContext(controllerId, source, null, xValue == null ? 0 : xValue, 0))));
        }
        int minTargets = AbilityDivision.listsTargets(ability) ? valid.minTargets()
                : division.allowsNoTargets(ability) ? 0 : 1;
        List<UUID> selected = alreadySelectedIds == null ? List.of() : alreadySelectedIds;
        List<UUID> permanentIds = valid.validPermanentIds().stream().filter(id -> !selected.contains(id)).toList();
        List<UUID> playerIds = valid.validPlayerIds().stream().filter(id -> !selected.contains(id)).toList();
        if (!announcesCount) {
            maxTargets = Math.min(maxTargets, selected.size() + permanentIds.size() + playerIds.size());
        }
        return new ValidTargetsResponse(permanentIds, playerIds, minTargets, maxTargets, "Select targets for " + sourceCard.getName() + " ability");
    }

    private ValidTargetsResponse enumerateTargetsForAbility(GameData gameData, Card sourceCard, ActivatedAbility ability, UUID controllerId, int permanentIndex, List<UUID> alreadySelectedIds, Integer xValue) {
        List<UUID> validPermanentIds = new ArrayList<>();
        List<UUID> validPlayerIds = new ArrayList<>();
        List<UUID> validGraveyardCardIds = new ArrayList<>();
        List<CardEffect> targetingEffects = ability.getEffects();
        if (ability.isModalChoiceAtActivation() && xValue != null) {
            targetingEffects = EffectResolution.resolveEffects(
                    targetingEffects, null, ability.modalEffectAtActivation().decodeModeIndices(xValue).getFirst());
        }
        // A mode chosen at activation takes the place of X, so such an ability's restrictions have none to read.
        Integer targetXValue = ability.isModalChoiceAtActivation() ? null : xValue;
        Set<UUID> excludeIds = alreadySelectedIds != null && !alreadySelectedIds.isEmpty()
                && !ability.isAllowSharedTargets() ? Set.copyOf(alreadySelectedIds) : Set.of();
        // Source-relative player predicates ("dealt damage by this creature this turn") key their
        // per-turn records by permanent id, so resolve the ability's own permanent up front.
        UUID abilitySourcePermanentId = targetLegalityService.findSourcePermanentIdByCardId(gameData, sourceCard.getId());
        int effectiveTargetScalingValue = xValue != null ? xValue : 0;
        if (ability.getSourceCounterScaledTargetsType() != null && abilitySourcePermanentId != null) {
            Permanent sourcePermanent = gameQueryService.findPermanentById(gameData, abilitySourcePermanentId);
            if (sourcePermanent != null) {
                effectiveTargetScalingValue = sourcePermanent.getCounterCount(ability.getSourceCounterScaledTargetsType());
            }
        }

        if (EffectResolution.needsSpellTarget(targetingEffects)) {
            Permanent source = abilitySourcePermanentId == null ? null
                    : gameQueryService.findPermanentById(gameData, abilitySourcePermanentId);
            TargetFilter stackFilter =
                    TargetLegalityService.stackTargetFilter(ability.getTargetFilter(), targetingEffects);
            List<UUID> stackIds = gameData.stack.stream().map(com.github.laxika.magicalvibes.model.StackEntry::getTargetableId)
                    .filter(id -> !excludeIds.contains(id))
                    .filter(id -> targetLegalityService.checkSpellTargetOnStack(gameData, id,
                            ability.getTargetFilter(), controllerId, source, xValue, null, ability.getGainLink())
                            .isEmpty()).toList();
            return new ValidTargetsResponse(stackIds, List.of(), List.of(), List.of(),
                    ability.getMinTargets(), ability.getMaxTargets(), "Select a stack target for " + sourceCard.getName());
        }

        // A filterless group ability ("each of up to six targets") declares no per-position filters
        // but still announces a group, so it takes the multi-target path too — mirroring the
        // dispatch in AbilityActivationService. X-scaled groups keep the single-target path, which
        // derives their bounds from the paid X.
        if (ability.isMultiTarget() || (ability.getMaxTargets() > 1 && !ability.isXScaledTargets())) {
            // Multi-target ability: use per-position filter
            int positionIndex = alreadySelectedIds != null ? alreadySelectedIds.size() : 0;
            TargetFilter positionFilter = positionIndex < ability.getMultiTargetFilters().size()
                    ? ability.getMultiTargetFilters().get(positionIndex)
                    : null;

            if (positionFilter instanceof GraveyardCardPredicateTargetFilter graveyardFilter) {
                validGraveyardCardIds.addAll(computeValidGraveyardTargetsForFilter(
                        gameData, sourceCard, graveyardFilter, controllerId, excludeIds,
                        ability.getMultiTargetConstraint(), xValue, ability.getGainLink()));
                restrictToSharedGraveyard(gameData, ability, positionIndex, alreadySelectedIds,
                        validGraveyardCardIds);
                return new ValidTargetsResponse(validPermanentIds, validPlayerIds, validGraveyardCardIds,
                        ability.getEffectiveMinTargets(effectiveTargetScalingValue),
                        targetLegalityService.getEffectiveMaxTargetsForAbility(
                                gameData, controllerId, ability, sourceCard, effectiveTargetScalingValue),
                        "Select targets for " + sourceCard.getName() + " ability");
            }

            if (positionFilter instanceof ExiledCardPredicateTargetFilter exiledFilter) {
                List<UUID> validExiledCardIds = computeValidExiledTargetsForFilter(
                        gameData, ability, sourceCard, controllerId, abilitySourcePermanentId,
                        exiledFilter, excludeIds, effectiveTargetScalingValue);
                return new ValidTargetsResponse(validPermanentIds, validPlayerIds,
                        validGraveyardCardIds, validExiledCardIds,
                        ability.getEffectiveMinTargets(effectiveTargetScalingValue),
                        targetLegalityService.getEffectiveMaxTargetsForAbility(
                                gameData, controllerId, ability, sourceCard, effectiveTargetScalingValue),
                        "Select targets for " + sourceCard.getName() + " ability");
            }

            if (positionFilter instanceof PlayerPredicateTargetFilter) {
                // Player-targeting position: add valid players
                if (!gameQueryService.isPeaceTalksActive(gameData)) {
                boolean opponentSelectionOnly = ability.getOpponentChosenTargetIndex() == 1 && positionIndex == 0;
                for (UUID playerId : gameData.playerIds) {
                    if (excludeIds.contains(playerId)) continue;
                    if (opponentSelectionOnly
                            ? matchesPlayerPredicateFilter(gameData, positionFilter, playerId, controllerId,
                            abilitySourcePermanentId, ability.getGainLink())
                            : isValidPlayerTarget(gameData, positionFilter, playerId, controllerId,
                            abilitySourcePermanentId, sourceCard, controllerId, null, ability.getGainLink())) {
                        validPlayerIds.add(playerId);
                    }
                }
                }
            } else if (positionFilter instanceof GraveyardCardPredicateTargetFilter graveyardFilter) {
                validGraveyardCardIds.addAll(computeValidGraveyardTargetsForFilter(
                        gameData, sourceCard, graveyardFilter, controllerId, excludeIds,
                        sourceCard.getMultiTargetConstraint(), null, ability.getGainLink()));
                restrictToSharedGraveyard(gameData, ability, positionIndex, alreadySelectedIds,
                        validGraveyardCardIds);
            } else if (positionFilter instanceof AnyTargetPredicateTargetFilter anyFilter) {
                // "Target player or planeswalker" position (Chandra, Pyromaster +1): players
                // matching the filter's player predicate alongside permanents matching its
                // permanent predicate.
                if (!gameQueryService.isPeaceTalksActive(gameData)) {
                for (UUID playerId : gameData.playerIds) {
                    if (excludeIds.contains(playerId)) continue;
                    if (isValidPlayerTarget(gameData, anyFilter, playerId, controllerId,
                            abilitySourcePermanentId, sourceCard, controllerId, null, ability.getGainLink())) {
                        validPlayerIds.add(playerId);
                    }
                }
                }
                if (!gameQueryService.isPeaceTalksActive(gameData)) {
                gameData.forEachPermanent((playerId, perm) -> {
                    if (excludeIds.contains(perm.getId())) return;
                    if (isValidAbilityPermanentTarget(gameData, sourceCard, ability, perm, controllerId, positionFilter, targetXValue)) {
                        validPermanentIds.add(perm.getId());
                    }
                });
                }
            } else {
                // An unfiltered position is restricted by what the ability's own effects declare —
                // "each of up to N targets" (Chandra, the Firebrand −6) declares "any target"
                // (CR 115.4), so it offers players alongside creatures and planeswalkers and never
                // another permanent type.
                boolean unfiltered = positionFilter == null;
                boolean effectsDeclareTarget = targetingEffects.stream()
                        .anyMatch(effect -> effect.targetSpec().declaredTarget() != null);
                PermanentPredicate declared = unfiltered
                        ? EffectResolution.declaredPermanentRestriction(targetingEffects).orElse(null)
                        : null;
                boolean effectAllowsPlayerTargets = EffectResolution.allowsPlayerTargets(targetingEffects);
                boolean filterAllowsPlayerTargets = targetFilterAllowsPlayer(ability.getTargetFilter());
                boolean effectsAllowGraveyardTargets = targetingEffects.stream()
                        .anyMatch(effect -> effect.targetSpec().admits(TargetPredicate.Kind.GRAVEYARD_CARD));
                if (unfiltered && effectsAllowGraveyardTargets) {
                    validGraveyardCardIds.addAll(computeValidGraveyardTargets(
                            gameData, sourceCard, targetingEffects, controllerId, xValue, ability.getGainLink()));
                    restrictToSharedGraveyard(gameData, ability, positionIndex, alreadySelectedIds,
                            validGraveyardCardIds);
                }
                if (unfiltered && (effectAllowsPlayerTargets
                        || filterAllowsPlayerTargets && !effectsDeclareTarget)
                        && !gameQueryService.isPeaceTalksActive(gameData)) {
                    for (UUID playerId : gameData.playerIds) {
                        if (excludeIds.contains(playerId)) continue;
                        if (isValidPlayerTarget(gameData, ability.getTargetFilter(), playerId, controllerId,
                                abilitySourcePermanentId, sourceCard, controllerId, null, ability.getGainLink())) {
                            validPlayerIds.add(playerId);
                        }
                    }
                }
                if (!gameQueryService.isPeaceTalksActive(gameData)) {
                gameData.forEachPermanent((playerId, perm) -> {
                    if (excludeIds.contains(perm.getId())) return;
                    if (declared != null && !targetPredicateEvaluationService.matchesPermanent(
                            TargetPredicates.permanents(declared), perm,
                            targetFilterContext(gameData, sourceCard.getId(), controllerId, xValue)
                                    .withGainLink(ability.getGainLink()))) {
                        return;
                    }
                    if (isValidAbilityPermanentTarget(gameData, sourceCard, ability, perm, controllerId, positionFilter, targetXValue)) {
                        validPermanentIds.add(perm.getId());
                    }
                });
                }
            }

            // All-optional slots ("up to one target artifact, up to one target creature, and up to one
            // target land"): any slot may be skipped, so offer every permanent that still fits a free slot.
            if (targetLegalityService.hasAllOptionalTargetSlots(ability, effectiveTargetScalingValue)
                    && ability.getMultiTargetFilters().stream().allMatch(
                    TargetGroupAssignmentService::isPermanentGroupFilter)) {
                List<UUID> selected = alreadySelectedIds != null ? alreadySelectedIds : List.of();
                validPermanentIds.clear();
                if (!gameQueryService.isPeaceTalksActive(gameData)) {
                    gameData.forEachPermanent((playerId, perm) -> {
                        if (excludeIds.contains(perm.getId())) return;
                        List<UUID> trial = new ArrayList<>(selected);
                        trial.add(perm.getId());
                        if (ability.getMultiTargetFilters().stream().anyMatch(slotFilter ->
                                isValidAbilityPermanentTarget(gameData, sourceCard, ability, perm, controllerId,
                                        slotFilter, targetXValue))
                                && targetLegalityService.fitsOptionalTargetSlots(
                                gameData, ability, sourceCard, controllerId, trial)) {
                            validPermanentIds.add(perm.getId());
                        }
                    });
                }
            }

            // Cross-target restriction (Chandra, Pyromaster +1): later positions may only choose
            // permanents controlled by the first target.
            if (ability.getMultiTargetConstraint() == MultiTargetConstraint.CONTROLLED_BY_FIRST_TARGET
                    && alreadySelectedIds != null && !alreadySelectedIds.isEmpty()) {
                UUID requiredControllerId = controllerOfFirstTarget(gameData, alreadySelectedIds.getFirst());
                validPlayerIds.clear();
                validPermanentIds.removeIf(id ->
                        !java.util.Objects.equals(requiredControllerId,
                                gameQueryService.findPermanentController(gameData, id)));
                validGraveyardCardIds.removeIf(id ->
                        !java.util.Objects.equals(requiredControllerId,
                                gameQueryService.findGraveyardOwnerById(gameData, id)));
            }
            if (ability.getMultiTargetConstraint() == MultiTargetConstraint.ATTACHED_TO_FIRST_TARGET
                    && alreadySelectedIds != null && !alreadySelectedIds.isEmpty()) {
                Permanent firstTarget = gameQueryService.findPermanentById(gameData, alreadySelectedIds.getFirst());
                validPlayerIds.clear();
                validPermanentIds.removeIf(id -> {
                    Permanent target = gameQueryService.findPermanentById(gameData, id);
                    return firstTarget == null || target == null
                            || !firstTarget.getId().equals(target.getAttachedTo());
                });
            }
            if (ability.getMultiTargetConstraint() == MultiTargetConstraint.BLOCKED_BY_FIRST_TARGET
                    && alreadySelectedIds != null && !alreadySelectedIds.isEmpty()) {
                validPlayerIds.clear();
                validGraveyardCardIds.clear();
                validPermanentIds.removeIf(id -> !wasBlockedByFirstTargetThisTurn(
                        gameData, alreadySelectedIds.getFirst(), id));
            }
            if (ability.getMultiTargetConstraint() == MultiTargetConstraint.SHARE_CREATURE_TYPES
                    && alreadySelectedIds != null && !alreadySelectedIds.isEmpty()) {
                List<Permanent> selected = alreadySelectedIds.stream()
                        .map(id -> gameQueryService.findPermanentById(gameData, id))
                        .filter(java.util.Objects::nonNull)
                        .toList();
                validPermanentIds.removeIf(id -> {
                    Permanent candidate = gameQueryService.findPermanentById(gameData, id);
                    return candidate == null || selected.stream()
                            .noneMatch(sel -> gameQueryService.shareCreatureType(gameData, sel, candidate));
                });
            }
            if (ability.getMultiTargetConstraint() == MultiTargetConstraint.SHARE_TOUGHNESS
                    && alreadySelectedIds != null && !alreadySelectedIds.isEmpty()) {
                List<Permanent> selected = alreadySelectedIds.stream()
                        .map(id -> gameQueryService.findPermanentById(gameData, id))
                        .filter(java.util.Objects::nonNull)
                        .toList();
                validPermanentIds.removeIf(id -> {
                    Permanent candidate = gameQueryService.findPermanentById(gameData, id);
                    return candidate == null || selected.stream()
                            .anyMatch(sel -> !gameQueryService.haveEqualToughness(gameData, sel, candidate));
                });
            }
            if ((ability.getMultiTargetConstraint() == MultiTargetConstraint.SHARE_ARTIFACT_CREATURE_OR_LAND_TYPE
                    || ability.getMultiTargetConstraint() == MultiTargetConstraint.SHARE_ARTIFACT_OR_CREATURE_TYPE)
                    && alreadySelectedIds != null && !alreadySelectedIds.isEmpty()) {
                MultiTargetConstraint constraint = ability.getMultiTargetConstraint();
                List<Permanent> selected = alreadySelectedIds.stream()
                        .map(id -> gameQueryService.findPermanentById(gameData, id))
                        .filter(java.util.Objects::nonNull)
                        .toList();
                validPermanentIds.removeIf(id -> {
                    Permanent candidate = gameQueryService.findPermanentById(gameData, id);
                    return candidate == null || selected.stream().noneMatch(sel ->
                            constraint == MultiTargetConstraint.SHARE_ARTIFACT_CREATURE_OR_LAND_TYPE
                                    ? gameQueryService.sharesArtifactCreatureOrLandType(gameData, sel, candidate)
                                    : gameQueryService.sharesArtifactOrCreatureType(gameData, sel, candidate));
                });
            }

            // "Up to two creatures and up to two lands" (Nissa, Genesis Mage +2): drop candidates
            // that would make a legal assignment to the two quotas impossible.
            if (ability.getMultiTargetConstraint() == MultiTargetConstraint.AT_MOST_TWO_CREATURES_AND_TWO_LANDS) {
                List<UUID> already = alreadySelectedIds != null ? alreadySelectedIds : List.of();
                validPermanentIds.removeIf(id -> {
                    List<UUID> trial = new ArrayList<>(already);
                    trial.add(id);
                    return !targetLegalityService.fitsAtMostTwoCreaturesAndTwoLands(gameData, trial);
                });
            }
            if (ability.getMultiTargetConstraint() == MultiTargetConstraint.AT_MOST_TWO_CREATURES_AND_TWO_PLAYERS) {
                List<UUID> already = alreadySelectedIds != null ? alreadySelectedIds : List.of();
                validPermanentIds.removeIf(id -> {
                    List<UUID> trial = new ArrayList<>(already);
                    trial.add(id);
                    return !targetLegalityService.fitsAtMostTwoCreaturesAndTwoPlayers(gameData, trial);
                });
                validPlayerIds.removeIf(id -> {
                    List<UUID> trial = new ArrayList<>(already);
                    trial.add(id);
                    return !targetLegalityService.fitsAtMostTwoCreaturesAndTwoPlayers(gameData, trial);
                });
            }
            if (isOnePerControllerConstraint(ability.getMultiTargetConstraint())
                    && alreadySelectedIds != null && !alreadySelectedIds.isEmpty()) {
                Set<UUID> selectedControllers = alreadySelectedIds.stream()
                        .map(id -> gameQueryService.findPermanentController(gameData, id))
                        .filter(java.util.Objects::nonNull)
                        .collect(Collectors.toSet());
                validPermanentIds.removeIf(id ->
                        selectedControllers.contains(gameQueryService.findPermanentController(gameData, id)));
            }

            enforceFlagbearerTargetChoice(gameData, controllerId, alreadySelectedIds,
                    validPermanentIds, validPlayerIds);

            String prompt = "Select targets for " + sourceCard.getName() + " ability";
            return new ValidTargetsResponse(validPermanentIds, validPlayerIds, validGraveyardCardIds,
                    ability.getEffectiveMinTargets(effectiveTargetScalingValue),
                    targetLegalityService.getEffectiveMaxTargetsForAbility(
                            gameData, controllerId, ability, sourceCard, effectiveTargetScalingValue), prompt);
        }

        boolean effectsDeclareTarget = targetingEffects.stream()
                .anyMatch(effect -> effect.targetSpec().declaredTarget() != null);
        boolean effectsAllowPlayerTargets = targetingEffects.stream()
                .anyMatch(effect -> effect.targetSpec().admits(TargetPredicate.Kind.PLAYER));
        boolean effectsAllowPermanentTargets = targetingEffects.stream()
                .anyMatch(effect -> effect.targetSpec().admits(TargetPredicate.Kind.PERMANENT));
        boolean filterAllowsPlayerTargets = targetFilterAllowsPlayer(ability.getTargetFilter());
        boolean filterAllowsPermanentTargets = targetFilterAllowsPermanent(ability.getTargetFilter());
        boolean targetsPlayer = ability.getTargetFilter() == null
                ? effectsAllowPlayerTargets
                : filterAllowsPlayerTargets && (effectsAllowPlayerTargets || !effectsDeclareTarget);
        boolean targetsPermanent = ability.getTargetFilter() == null
                ? effectsAllowPermanentTargets
                : filterAllowsPermanentTargets && (effectsAllowPermanentTargets || !effectsDeclareTarget);
        boolean targetsGraveyard = targetingEffects.stream()
                .anyMatch(e -> e.targetSpec().admits(TargetPredicate.Kind.GRAVEYARD_CARD));
        boolean targetsBlockingThis = targetingEffects.stream()
                .anyMatch(e -> e instanceof DestroyCreatureBlockingThisEffect);
        UUID sourcePermanentId = sourcePermanentId(gameData, sourceCard, permanentIndex);

        if (targetsPermanent) {
            gameData.forEachPermanent((playerId, perm) -> {
                if ((!targetsBlockingThis || isCreatureBlocking(gameData, perm, sourcePermanentId))
                        && isValidAbilityPermanentTarget(gameData, sourceCard, ability, perm, controllerId, null, targetXValue)) {
                    validPermanentIds.add(perm.getId());
                }
            });
        }

        if (targetsPlayer && !gameQueryService.isPeaceTalksActive(gameData)) {
            for (UUID playerId : gameData.playerIds) {
                if (isValidPlayerTarget(gameData, ability.getTargetFilter(), playerId, controllerId,
                        abilitySourcePermanentId, sourceCard, controllerId, null, ability.getGainLink())) {
                    validPlayerIds.add(playerId);
                }
            }
        }

        if (targetsGraveyard) {
            validGraveyardCardIds.addAll(computeValidGraveyardTargetsForAbility(
                    gameData, ability, controllerId, excludeIds, sourceCard.getId(), xValue));
        }

        List<UUID> validExiledCardIds = new ArrayList<>();
        boolean targetsExile = ability.getEffects().stream()
                .anyMatch(e -> e.targetSpec().admits(TargetPredicate.Kind.EXILED_CARD));
        if (targetsExile) {
            validExiledCardIds.addAll(computeValidExiledTargetsForAbility(
                    gameData, ability, sourceCard, controllerId, abilitySourcePermanentId, excludeIds,
                    effectiveTargetScalingValue));
        }

        int minTargets = 1;
        int maxTargets = 1;
        String prompt = "Select a target for " + sourceCard.getName() + " ability";

        for (CardEffect effect : targetingEffects) {
            if (effect instanceof ReturnTargetCardsFromGraveyardToBattlefieldEffect returnEffect
                    && returnEffect.hasTotalManaValueCap()) {
                Permanent sourcePermanent = abilitySourcePermanentId == null
                        ? null : gameQueryService.findPermanentById(gameData, abilitySourcePermanentId);
                int maxTotalManaValue = returnEffect.dynamicMaxTotalManaValue() == null
                        ? returnEffect.maxTotalManaValue()
                        : Math.max(0, amountEvaluationService.evaluate(gameData,
                                returnEffect.dynamicMaxTotalManaValue(),
                                new AmountContext(controllerId, sourcePermanent, null,
                                        xValue == null ? 0 : xValue, 0)));
                int selectedManaValue = (alreadySelectedIds == null ? List.<UUID>of() : alreadySelectedIds).stream()
                        .map(id -> gameQueryService.findCardInGraveyardById(gameData, id))
                        .filter(java.util.Objects::nonNull)
                        .mapToInt(gameData::manaValueOf)
                        .sum();
                validGraveyardCardIds.removeIf(id -> {
                    Card card = gameQueryService.findCardInGraveyardById(gameData, id);
                    return card == null
                            || selectedManaValue + gameData.manaValueOf(card) > maxTotalManaValue;
                });
                minTargets = 0;
                maxTargets = validGraveyardCardIds.size();
                prompt = "Select any number of target cards with total mana value "
                        + maxTotalManaValue + " or less";
                break;
            }
        }

        if (ability.isXScaledTargets()) {
            minTargets = ability.getEffectiveMinTargets(effectiveTargetScalingValue);
            maxTargets = ability.getEffectiveMaxTargets(effectiveTargetScalingValue);
            prompt = "Select targets for " + sourceCard.getName() + " ability";
        }

        // Multi-target graveyard ability (e.g. "exile two target cards")
        for (CardEffect effect : targetingEffects) {
            if (effect instanceof TargetedGraveyardCardsEffect graveyardEffect && !graveyardEffect.targetPlayer()) {
                minTargets = 0;
                maxTargets = graveyardEffect.maxTargets() == 0
                        ? validGraveyardCardIds.size()
                        : graveyardEffect.maxTargets();
                prompt = "Select up to " + maxTargets + " target cards from a graveyard";
                break;
            }
            if (effect instanceof ExileCardsEffect graveyardEffect
                    && graveyardEffect.scope() == GraveyardExileScope.TARGET_CARDS_OPPONENT_GRAVEYARD) {
                minTargets = graveyardEffect.allowZeroTargets() ? 0 : graveyardEffect.count();
                maxTargets = graveyardEffect.count();
                prompt = graveyardEffect.allowZeroTargets()
                        ? "Select up to " + graveyardEffect.count() + " target cards from an opponent's graveyard"
                        : "Select " + graveyardEffect.count() + " target cards from an opponent's graveyard";
                break;
            }
            if (effect instanceof ExileCardsEffect graveyardEffect
                    && graveyardEffect.scope() == GraveyardExileScope.TARGET_CARDS_CONTROLLER_GRAVEYARD) {
                int count = graveyardEffect.count();
                minTargets = graveyardEffect.allowZeroTargets() ? 0
                        : graveyardEffect.exactTargetCount() ? count : Math.min(1, count);
                maxTargets = Math.min(count, validGraveyardCardIds.size());
                prompt = count == Integer.MAX_VALUE ? "Select any number of target cards from your graveyard"
                        : graveyardEffect.allowZeroTargets()
                        ? "Select up to " + count + " target cards from your graveyard"
                        : count == 1 ? "Select target card from your graveyard"
                        : "Select " + count + " target cards from your graveyard";
                break;
            }
            // "Exile up to N target cards from a single graveyard" (Rag Dealer): "up to" allows zero
            if (effect instanceof ExileCardsEffect graveyardEffect
                    && graveyardEffect.scope() == GraveyardExileScope.TARGET_CARDS_ANY_GRAVEYARD
                    && (graveyardEffect.count() > 1 || graveyardEffect.allowZeroTargets())) {
                minTargets = 0;
                maxTargets = graveyardEffect.count();
                prompt = "Select up to " + graveyardEffect.count() + " target cards from a single graveyard";
                break;
            }
        }

        enforceFlagbearerTargetChoice(gameData, controllerId, alreadySelectedIds,
                validPermanentIds, validPlayerIds);

        return new ValidTargetsResponse(validPermanentIds, validPlayerIds, validGraveyardCardIds,
                validExiledCardIds, minTargets, maxTargets, prompt);
    }

    private void restrictToSharedGraveyard(GameData gameData, ActivatedAbility ability, int positionIndex,
                                           List<UUID> alreadySelectedIds, List<UUID> candidateIds) {
        if (alreadySelectedIds == null || alreadySelectedIds.isEmpty()) {
            return;
        }
        UUID requiredOwnerId = null;
        for (CardEffect effect : ability.getEffects()) {
            if (!(effect instanceof TargetCardGroupEffect groupedEffect)
                    || !groupedEffect.targetGroupsMustShareGraveyard()
                    || !groupedEffect.targetGroups().contains(positionIndex)) {
                continue;
            }
            int firstGroup = groupedEffect.targetGroups().getFirst();
            if (positionIndex > firstGroup && firstGroup < alreadySelectedIds.size()) {
                requiredOwnerId = gameQueryService.findGraveyardOwnerById(
                        gameData, alreadySelectedIds.get(firstGroup));
            }
            break;
        }
        UUID finalRequiredOwnerId = requiredOwnerId;
        if (finalRequiredOwnerId != null) {
            candidateIds.removeIf(id -> !finalRequiredOwnerId.equals(
                    gameQueryService.findGraveyardOwnerById(gameData, id)));
        }
    }

    private void enforceFlagbearerTargetChoice(GameData gameData, UUID controllerId,
                                                List<UUID> alreadySelectedIds,
                                                List<UUID> validPermanentIds, List<UUID> validPlayerIds) {
        if (!gameQueryService.hasFlagbearerTargetRequirementFromOpponent(gameData, controllerId)) {
            return;
        }
        if (alreadySelectedIds != null && alreadySelectedIds.stream()
                .anyMatch(id -> isFlagbearerTarget(gameData, id))) {
            return;
        }
        List<UUID> flagbearerPermanentIds = validPermanentIds.stream()
                .filter(id -> isFlagbearerTarget(gameData, id))
                .toList();
        List<UUID> flagbearerPlayerIds = validPlayerIds.stream()
                .filter(id -> isFlagbearerTarget(gameData, id))
                .toList();
        if (flagbearerPermanentIds.isEmpty() && flagbearerPlayerIds.isEmpty()) {
            return;
        }
        validPermanentIds.retainAll(flagbearerPermanentIds);
        validPlayerIds.retainAll(flagbearerPlayerIds);
    }

    private boolean isFlagbearerTarget(GameData gameData, UUID targetId) {
        Permanent permanent = gameQueryService.findPermanentById(gameData, targetId);
        return permanent != null
                ? gameQueryService.isFlagbearer(gameData, permanent)
                : gameQueryService.isFlagbearer(gameData, targetId);
    }

    private List<UUID> computeValidExiledTargetsForAbility(GameData gameData, ActivatedAbility ability,
                                                            Card sourceCard, UUID controllerId,
                                                            UUID sourcePermanentId, Set<UUID> excludeIds,
                                                            int xValue) {
        // Without its source on the battlefield (an ability on the stack choosing new targets), an ability still finds
        // every card in exile it names other than as one exiled with the source.
        Permanent sourcePermanent = sourcePermanentId == null
                ? null : gameQueryService.findPermanentById(gameData, sourcePermanentId);
        FilterContext context = targetFilterContext(gameData, sourceCard.getId(), controllerId, xValue)
                .withGainLink(ability.getGainLink());
        Set<UUID> validIds = new java.util.LinkedHashSet<>();
        for (CardEffect effect : ability.getEffects()) {
            if (!effect.targetSpec().admits(TargetPredicate.Kind.EXILED_CARD)) {
                continue;
            }
            UUID readingScope = LinkedCopyScope.readingScope(effect.targetSpec().targetPredicate()
                    .leaf(TargetPredicate.Kind.EXILED_CARD)
                    .map(leaf -> ((TargetPredicate.ExiledCards) leaf).linkedScope()).orElse(null),
                    sourcePermanent == null ? sourceCard : sourcePermanent.getCard());
            List<Card> candidateCards = effect.targetsAllExiledCardsInAbility()
                    ? gameData.exiledCards.stream().map(entry -> entry.card()).toList()
                    : gameData.exiledCards.stream()
                    .filter(entry -> sourcePermanent != null
                            && entry.exiledWithUnderScope(sourcePermanentId, readingScope))
                    .map(entry -> entry.card()).toList();
            for (Card exiledCard : candidateCards) {
                if (excludeIds.contains(exiledCard.getId())) {
                    continue;
                }
                boolean valid = targetPredicateEvaluationService.matchesExiledCard(
                        effect.targetSpec().targetPredicate(), exiledCard, context)
                        && targetValidationService.checkEffectTargets(List.of(effect),
                                new TargetValidationContext(gameData, exiledCard.getId(),
                                        com.github.laxika.magicalvibes.model.Zone.EXILE, sourceCard, xValue,
                                        controllerId, sourcePermanent).withGainLink(ability.getGainLink()))
                                .isEmpty();
                if (valid) {
                    validIds.add(exiledCard.getId());
                }
            }
        }
        return List.copyOf(validIds);
    }

    private List<UUID> computeValidExiledTargetsForFilter(GameData gameData, ActivatedAbility ability,
                                                           Card sourceCard, UUID controllerId,
                                                           UUID sourcePermanentId,
                                                           ExiledCardPredicateTargetFilter filter,
                                                           Set<UUID> excludeIds, int xValue) {
        List<UUID> validIds = computeValidExiledTargetsForAbility(
                gameData, ability, sourceCard, controllerId, sourcePermanentId, excludeIds, xValue);
        if (filter.predicate() == null) {
            return validIds;
        }
        return validIds.stream()
                .filter(id -> {
                    var entry = gameData.findExiledCard(id);
                    return entry != null && predicateEvaluationService.matchesCardPredicate(
                            entry.card(), filter.predicate(), sourceCard.getId(), gameData,
                            entry.ownerId(), sourcePermanentId, null, xValue);
                })
                .toList();
    }

    /**
     * Full permanent-target validation for a spell — the same logic used by
     * {@link #computeValidTargetsForSpell} (and therefore the frontend UI).
     * Includes protection/hexproof/shroud, the spell's TargetFilter, and the
     * "any target = creature/planeswalker/player" restriction.
     */
    public boolean isValidSpellPermanentTarget(GameData gameData, Card card, Permanent perm, UUID controllerId) {
        boolean isMultiTarget = card.getMaxTargets() > 1;
        return isValidPermanentTarget(gameData, card, perm, controllerId, isMultiTarget, null);
    }

    /**
     * Validates a permanent as a target for a specific position in a multi-target spell.
     * Uses the given positionFilter instead of the card's global targetFilter, so each
     * target group's filter is checked independently.
     */
    public boolean isValidMultiTargetPermanent(GameData gameData, Card card, Permanent perm, UUID controllerId, TargetFilter positionFilter) {
        return isValidPermanentTarget(gameData, card, perm, controllerId, true, positionFilter);
    }

    /**
     * Checks whether a permanent can legally be targeted by a spell cast by the given controller.
     * Evaluates shroud, hexproof, CantBeTargetOfSpellsOrAbilities, protection from color,
     * protection from card types, cant-be-targeted-by-spell-color, and the spell's TargetFilter.
     */
    public boolean canPermanentBeTargetedBySpell(GameData gameData, Permanent perm, Card spellCard, UUID castingPlayerId) {
        return canPermanentBeTargetedBySpell(gameData, perm, spellCard, castingPlayerId, null);
    }

    /** As above, evaluating an X-dependent target filter at {@code xValue} ({@code null} means X = 0). */
    public boolean canPermanentBeTargetedBySpell(GameData gameData, Permanent perm, Card spellCard,
                                                 UUID castingPlayerId, Integer xValue) {
        return canPermanentBeTargetedBySpell(gameData, perm, spellCard, castingPlayerId, xValue, null, false);
    }

    private boolean canPermanentBeTargetedBySpell(GameData gameData, Permanent perm, Card spellCard,
                                                  UUID castingPlayerId, Integer xValue, Boolean kicked) {
        return canPermanentBeTargetedBySpell(gameData, perm, spellCard, castingPlayerId, xValue, kicked, false);
    }

    private boolean canPermanentBeTargetedBySpell(GameData gameData, Permanent perm, Card spellCard,
                                                  UUID castingPlayerId, Integer xValue, Boolean kicked,
                                                  boolean teamworkCostPaid) {
        // Structural targeting rules (protection, can't-be-targeted, shroud, hexproof, hexproof-from-color)
        // are owned by the shared spell-target core; enumeration adds only the card's TargetFilter.
        if (!targetLegalityService.checkSpellPermanentTargetableReason(gameData, perm, spellCard, castingPlayerId).isEmpty()) {
            return false;
        }

        // Card's TargetFilter
        if (!passesTargetFilter(gameData, targetFilterForKickedCast(spellCard.getTargetFilter(
                        Boolean.TRUE.equals(kicked)), kicked,
                        teamworkCostPaid),
                perm, spellCard.getId(), castingPlayerId, xValue)) {
            return false;
        }

        return true;
    }

    private boolean isValidPermanentTarget(GameData gameData, Card card, Permanent perm, UUID controllerId,
                                            boolean isMultiTarget, TargetFilter positionFilter) {
        return isValidPermanentTarget(gameData, card, perm, controllerId, isMultiTarget, positionFilter,
                card.getCastingCostsAndSpellEffects());
    }

    private boolean isValidPermanentTarget(GameData gameData, Card card, Permanent perm, UUID controllerId,
                                            boolean isMultiTarget, TargetFilter positionFilter,
                                            List<CardEffect> spellEffects) {
        return isValidPermanentTarget(gameData, card, perm, controllerId, isMultiTarget, positionFilter,
                spellEffects, null);
    }

    private boolean isValidPermanentTarget(GameData gameData, Card card, Permanent perm, UUID controllerId,
                                            boolean isMultiTarget, TargetFilter positionFilter,
                                            List<CardEffect> spellEffects, Integer xValue) {
        return isValidPermanentTarget(gameData, card, perm, controllerId, isMultiTarget, positionFilter,
                spellEffects, xValue, null);
    }

    private boolean isValidPermanentTarget(GameData gameData, Card card, Permanent perm, UUID controllerId,
                                            boolean isMultiTarget, TargetFilter positionFilter,
                                            List<CardEffect> spellEffects, Integer xValue, Boolean kicked) {
        if (hasTeamworkCost(card) && hasAvailableTeamworkPayment(gameData, card, controllerId)) {
            return isValidPermanentTarget(gameData, card, perm, controllerId, isMultiTarget, positionFilter,
                    spellEffects, xValue, kicked, false)
                    || isValidPermanentTarget(gameData, card, perm, controllerId, isMultiTarget, positionFilter,
                    spellEffects, xValue, kicked, true);
        }
        return isValidPermanentTarget(gameData, card, perm, controllerId, isMultiTarget, positionFilter,
                spellEffects, xValue, kicked, false);
    }

    private boolean isValidPermanentTarget(GameData gameData, Card card, Permanent perm, UUID controllerId,
                                            boolean isMultiTarget, TargetFilter positionFilter,
                                            List<CardEffect> spellEffects, Integer xValue, Boolean kicked,
                                            boolean teamworkCostPaid) {
        // For multi-target spells with per-position filters, use protection/hexproof checks
        // but skip the global targetFilter from canPermanentBeTargetedBySpell, since the
        // per-position filter below handles type restriction for each target group.
        if (positionFilter != null) {
            if (!canPermanentBeTargetedBySpellCore(gameData, perm, card, controllerId)) {
                return false;
            }
        } else {
            if (!canPermanentBeTargetedBySpell(gameData, perm, card, controllerId, xValue, kicked,
                    teamworkCostPaid)) {
                return false;
            }
        }

        // Per-position filter for multi-target spells
        if (!passesTargetFilter(gameData, targetFilterForKickedCast(positionFilter, kicked,
                        teamworkCostPaid),
                perm, card.getId(), controllerId, xValue)) {
            return false;
        }

        // An unfiltered slot is restricted by what the spell's effects themselves declare. "Any
        // target" (CR 115.4: a creature, player, planeswalker or battle — battles are not modelled
        // yet) is one such declaration, evaluated layer-aware through the shared predicate
        // hierarchy (CR 613.1d).
        if (card.getTargetFilter(Boolean.TRUE.equals(kicked)) == null && positionFilter == null) {
            PermanentPredicate declared =
                    EffectResolution.declaredPermanentRestriction(spellEffects).orElse(null);
            if (declared != null) {
                if (!targetPredicateEvaluationService.matchesPermanent(TargetPredicates.permanents(declared),
                        perm, targetFilterContext(gameData, card.getId(), controllerId, xValue))) {
                    return false;
                }
            } else if (isMultiTarget && !gameQueryService.isCreature(gameData, perm)) {
                // Legacy default for a multi-target slot no effect restricts (Karn's Temporal
                // Sundering's bare "target player" group, whose permanents no effect claims).
                return false;
            }
        }

        // Per-effect @ValidatesTarget validators — the same type-narrowing the single-target cast
        // path (TargetLegalityService.checkSpellTargeting) applies. Running them here keeps UI/AI
        // enumeration from offering a permanent that cast-time validation would reject (e.g. a land
        // for a filterless "target creature" spell such as Wrack with Madness). Scoped to the
        // single-target case; multi-target positions are governed by their per-position TargetFilter
        // (validators for multi-target effects are intentionally out of scope — see refactor step 3).
        if (positionFilter == null && !isMultiTarget
                && targetValidationService.checkEffectTargets(spellEffects,
                        new TargetValidationContext(gameData, perm.getId(), null, card,
                                xValue != null ? xValue : 0, controllerId, null)).isPresent()) {
            return false;
        }

        return true;
    }

    /**
     * Core targeting checks (protection, hexproof, shroud) without the global TargetFilter check.
     * Used by multi-target spells where per-position filters handle type restriction.
     */
    private boolean canPermanentBeTargetedBySpellCore(GameData gameData, Permanent perm, Card spellCard, UUID castingPlayerId) {
        return targetLegalityService.checkSpellPermanentTargetableReason(gameData, perm, spellCard, castingPlayerId).isEmpty();
    }

    /**
     * Filters a list of candidate players down to those legal under the given target filter.
     * Used by the upkeep player-target pipeline so that "target opponent" triggers
     * (e.g. Nath of the Gilt-Leaf) do not offer the controller as a valid target.
     * A {@code null} filter leaves the candidates unrestricted (e.g. Bloodgift Demon's "target player").
     */
    public List<UUID> filterValidPlayerTargets(GameData gameData, TargetFilter targetFilter, List<UUID> candidates, UUID controllerId) {
        return filterValidPlayerTargets(gameData, targetFilter, candidates, controllerId, null);
    }

    public List<UUID> filterValidPlayerTargets(GameData gameData, TargetFilter targetFilter,
                                               List<UUID> candidates, UUID controllerId,
                                               UUID sourcePermanentId) {
        return filterValidPlayerTargets(gameData, targetFilter, candidates, controllerId, sourcePermanentId, null);
    }

    /**
     * Event-aware variant for a triggered ability's target choice: {@code triggeringPlayerId} is the player its event
     * was about, which a filter's "another target player" ({@code PlayerOtherThanTriggeringPlayerPredicate}) excludes.
     */
    public List<UUID> filterValidPlayerTargets(GameData gameData, TargetFilter targetFilter,
                                               List<UUID> candidates, UUID controllerId,
                                               UUID sourcePermanentId, UUID triggeringPlayerId) {
        List<UUID> result = new ArrayList<>();
        for (UUID playerId : candidates) {
            if (isValidPlayerTarget(gameData, targetFilter, playerId, controllerId, sourcePermanentId, null,
                    controllerId, triggeringPlayerId)) {
                result.add(playerId);
            }
        }
        return result;
    }

    /**
     * Filters player candidates for a choice made by {@code chooserId} on behalf of an ability controlled
     * by {@code abilityControllerId}. Player predicates are read from the chooser's side, while hexproof
     * is read from the ability's controller, since only abilities an opponent controls are blocked by it
     * (CR 702.11b).
     */
    public List<UUID> filterValidPlayerTargetsChosenBy(GameData gameData, TargetFilter targetFilter,
                                                       List<UUID> candidates, UUID chooserId,
                                                       UUID abilityControllerId, UUID sourcePermanentId) {
        return filterValidPlayerTargetsChosenBy(gameData, targetFilter, candidates, chooserId, abilityControllerId,
                sourcePermanentId, null);
    }

    /**
     * {@link #filterValidPlayerTargetsChosenBy(GameData, TargetFilter, List, UUID, UUID, UUID)} with
     * {@code triggeringPlayerId}, the player the trigger event was about, which "another target player" ({@code
     * PlayerOtherThanTriggeringPlayerPredicate}) excludes.
     */
    public List<UUID> filterValidPlayerTargetsChosenBy(GameData gameData, TargetFilter targetFilter,
                                                       List<UUID> candidates, UUID chooserId,
                                                       UUID abilityControllerId, UUID sourcePermanentId,
                                                       UUID triggeringPlayerId) {
        List<UUID> result = new ArrayList<>();
        for (UUID playerId : candidates) {
            if (isValidPlayerTarget(gameData, targetFilter, playerId, chooserId, sourcePermanentId, null,
                    abilityControllerId, triggeringPlayerId)) {
                result.add(playerId);
            }
        }
        return result;
    }

    private boolean isAnotherPermanentOfAuraHostType(GameData gameData, Permanent aura, Permanent candidate) {
        if (aura == null || candidate == null || !aura.isAttached()) {
            return false;
        }
        Permanent host = gameQueryService.findPermanentById(gameData, aura.getAttachedTo());
        if (host == null || host.getId().equals(candidate.getId())) {
            return false;
        }
        return (gameQueryService.isCreature(gameData, host) && gameQueryService.isCreature(gameData, candidate))
                || (gameQueryService.isLand(gameData, host) && gameQueryService.isLand(gameData, candidate));
    }

    /**
     * The player a {@link MultiTargetConstraint#CONTROLLED_BY_FIRST_TARGET} group is anchored to:
     * the first target itself when it is a player, else that permanent's controller.
     */
    private UUID controllerOfFirstTarget(GameData gameData, UUID firstTargetId) {
        if (gameData.playerIds.contains(firstTargetId)) {
            return firstTargetId;
        }
        UUID permanentController = gameQueryService.findPermanentController(gameData, firstTargetId);
        return permanentController != null
                ? permanentController
                : gameQueryService.findGraveyardOwnerById(gameData, firstTargetId);
    }

    private boolean isValidPlayerTarget(GameData gameData, TargetFilter targetFilter, UUID playerId, UUID controllerId) {
        return isValidPlayerTarget(gameData, targetFilter, playerId, controllerId, null);
    }

    /**
     * Source-aware variant. {@code sourcePermanentId} is the permanent an activated ability comes
     * from, needed by source-relative player predicates ("dealt damage by this creature this turn").
     */
    private boolean isValidPlayerTarget(GameData gameData, TargetFilter targetFilter, UUID playerId, UUID controllerId,
                                        UUID sourcePermanentId) {
        return isValidPlayerTarget(gameData, targetFilter, playerId, controllerId, sourcePermanentId, null);
    }

    private boolean isValidPlayerTarget(GameData gameData, TargetFilter targetFilter, UUID playerId, UUID controllerId,
                                        UUID sourcePermanentId, Card sourceCard) {
        return isValidPlayerTarget(gameData, targetFilter, playerId, controllerId, sourcePermanentId, sourceCard,
                controllerId);
    }

    private boolean isValidPlayerTarget(GameData gameData, TargetFilter targetFilter, UUID playerId, UUID controllerId,
                                        UUID sourcePermanentId, Card sourceCard, UUID abilityControllerId) {
        return isValidPlayerTarget(gameData, targetFilter, playerId, controllerId, sourcePermanentId, sourceCard,
                abilityControllerId, null);
    }

    private boolean isValidPlayerTarget(GameData gameData, TargetFilter targetFilter, UUID playerId, UUID controllerId,
                                        UUID sourcePermanentId, Card sourceCard, UUID abilityControllerId,
                                        UUID triggeringPlayerId) {
        return isValidPlayerTarget(gameData, targetFilter, playerId, controllerId, sourcePermanentId, sourceCard,
                abilityControllerId, triggeringPlayerId, null);
    }

    /**
     * As above, for an ability the source gained through {@code gainLink} ({@code null}: one of its own or a spell),
     * whose player filter reads "the chosen player" chosen for that ability's linked abilities (CR 607.5a).
     */
    private boolean isValidPlayerTarget(GameData gameData, TargetFilter targetFilter, UUID playerId, UUID controllerId,
                                        UUID sourcePermanentId, Card sourceCard, UUID abilityControllerId,
                                        UUID triggeringPlayerId, String gainLink) {
        if (targetFilter != null && !targetFilterAllowsPlayer(targetFilter)) {
            return false;
        }

        // Player shroud
        if (gameQueryService.playerHasShroud(gameData, playerId)) {
            return false;
        }

        // Player hexproof (only blocks opponents of the ability's controller)
        if (!abilityControllerId.equals(playerId)
                && gameQueryService.playerHasHexproof(gameData, playerId)
                && !gameQueryService.ignoresOpponentPlayerHexproof(gameData, abilityControllerId)) {
            return false;
        }

        // Each of a multicolored source's colors counts: a red and black source is a black source.
        if (!abilityControllerId.equals(playerId)
                && targetLegalityService.effectiveSourceColors(gameData, sourceCard).stream()
                .anyMatch(color -> gameQueryService.playerHasHexproofFromColor(gameData, playerId, color))) {
            return false;
        }

        // PlayerPredicateTargetFilter (e.g. "target opponent")
        if (targetFilter instanceof PlayerPredicateTargetFilter playerFilter
                && !targetLegalityService.matchesPlayerPredicate(
                        gameData, controllerId, playerId, playerFilter.predicate(), sourcePermanentId,
                        triggeringPlayerId, gainLink)) {
            return false;
        }

        // Any-target restriction: the player side is checked against the player predicate.
        if (targetFilter instanceof AnyTargetPredicateTargetFilter anyFilter
                && !targetLegalityService.matchesPlayerPredicate(
                        gameData, controllerId, playerId, anyFilter.playerPredicate(), sourcePermanentId,
                        triggeringPlayerId, gainLink)) {
            return false;
        }

        return true;
    }

    /**
     * Player-predicate check without shroud or hexproof, for the opponent selection of an ability
     * whose only real target is the creature that opponent then chooses (Preacher): the opponent
     * is picked, not targeted, so their protection from targeting does not apply (CR 115.1).
     */
    private boolean matchesPlayerPredicateFilter(GameData gameData, TargetFilter targetFilter, UUID playerId,
                                                 UUID controllerId, UUID sourcePermanentId, String gainLink) {
        return !(targetFilter instanceof PlayerPredicateTargetFilter playerFilter)
                || targetLegalityService.matchesPlayerPredicate(
                gameData, controllerId, playerId, playerFilter.predicate(), sourcePermanentId, null, gainLink);
    }

    private boolean targetFilterAllowsPlayer(TargetFilter targetFilter) {
        return targetFilter instanceof AnyTargetPredicateTargetFilter
                || targetFilter instanceof PlayerPredicateTargetFilter;
    }

    private boolean targetFilterAllowsPermanent(TargetFilter targetFilter) {
        return targetFilter instanceof AnyTargetPredicateTargetFilter
                || targetFilter instanceof ControlledPermanentPredicateTargetFilter
                || targetFilter instanceof OwnedPermanentPredicateTargetFilter
                || targetFilter instanceof PermanentPredicateTargetFilter;
    }

    /** Uses the same targeting restrictions for a triggered ability's optional target choice. */
    public boolean isValidTriggeredAbilityPermanentTarget(GameData gameData, Card sourceCard,
                                                            List<CardEffect> effects, TargetFilter filter,
                                                            Permanent target, UUID controllerId) {
        ActivatedAbility targeting = new ActivatedAbility(false, null, effects, "", filter);
        return isValidAbilityPermanentTarget(gameData, sourceCard, targeting, target, controllerId,
                filter, null);
    }

    /** The permanent of {@code sourceCard} at {@code permanentIndex} of a battlefield, or {@code null}. */
    private static UUID sourcePermanentId(GameData gameData, Card sourceCard, int permanentIndex) {
        for (UUID playerId : gameData.orderedPlayerIds) {
            List<Permanent> battlefield = gameData.playerBattlefields.getOrDefault(playerId, List.of());
            if (permanentIndex >= 0 && permanentIndex < battlefield.size()
                    && battlefield.get(permanentIndex).getCard() == sourceCard) {
                return battlefield.get(permanentIndex).getId();
            }
        }
        return null;
    }

    private boolean isCreatureBlocking(GameData gameData, Permanent blocker, UUID attackerId) {
        return gameQueryService.isCreature(gameData, blocker) && blocker.isBlocking()
                && attackerId != null && blocker.getBlockingTargetIds().contains(attackerId);
    }

    private boolean isValidAbilityPermanentTarget(GameData gameData, Card sourceCard, ActivatedAbility ability,
                                                   Permanent perm, UUID controllerId,
                                                   TargetFilter positionFilter, Integer xValue) {
        if (gameQueryService.isPeaceTalksActive(gameData)) {
            return false;
        }

        if (isBlockedByHexproofOrGrantedEffect(gameData, perm, controllerId)) {
            return false;
        }

        if (gameQueryService.isLandTargetRestricted(gameData, perm, controllerId)) {
            return false;
        }

        // Can't be the target of opponents' abilities (e.g. Shanna, Sisay's Legacy)
        if (gameQueryService.cantBeTargetOfOpponentAbilities(gameData, perm)) {
            UUID targetController = gameQueryService.findPermanentController(gameData, perm.getId());
            if (targetController != null && !targetController.equals(controllerId)) {
                return false;
            }
        }

        if (gameQueryService.cantBeTargetedByAbilityFromCardType(
                gameData, perm, sourceCard, null, controllerId)) {
            return false;
        }

        // Hexproof from color (blocks opponent's abilities of the specified color)
        Set<CardColor> effectiveSourceColors = targetLegalityService.effectiveSourceColors(gameData, sourceCard);
        if (gameQueryService.hasHexproofFromColorCount(gameData, perm, effectiveSourceColors.size())
                && !targetLegalityService.opponentHexproofLifted(gameData, perm, controllerId)) {
            UUID targetController = gameQueryService.findPermanentController(gameData, perm.getId());
            if (targetController != null && !targetController.equals(controllerId)) {
                return false;
            }
        }
        if (effectiveSourceColors.stream()
                .anyMatch(color -> isBlockedByHexproofFromColor(gameData, perm, color, controllerId))) {
            return false;
        }

        // Can't be targeted by non-color sources (e.g. Gaea's Revenge)
        if (gameQueryService.cantBeTargetedByNonColorSources(gameData, perm, sourceCard, controllerId)) {
            return false;
        }

        if (gameQueryService.cantBeTargetedByWallOnlySources(gameData, perm)
                && targetLegalityService.sourceCanTargetOnlyWalls(
                sourceCard, ability.getEffects(), ability.getTargetFilter(), ability.getMultiTargetFilters())) {
            return false;
        }

        // TargetFilter from ability
        if (!passesTargetFilter(gameData, ability.getTargetFilter(), perm, sourceCard.getId(), controllerId, xValue,
                ability.getGainLink())) {
            return false;
        }

        // Protection stops every target of an ability from a source with the quality, a beneficial one
        // included (CR 702.16b), the same check activation runs.
        UUID sourcePermanentId = targetLegalityService.findSourcePermanentIdByCardId(
                gameData, sourceCard.getId());
        Permanent sourcePermanent = sourcePermanentId == null
                ? null : gameQueryService.findPermanentById(gameData, sourcePermanentId);
        if (sourcePermanent != null
                && gameQueryService.hasProtectionFromSource(gameData, perm, sourcePermanent)) {
            return false;
        }
        if (gameQueryService.hasProtectionFromOpponents(gameData, perm, controllerId)) {
            return false;
        }
        if (effectiveSourceColors.stream()
                .anyMatch(color -> gameQueryService.hasProtectionFrom(gameData, perm, color))) {
            return false;
        }
        if (gameQueryService.hasProtectionFromSourceCardTypes(gameData, perm, sourceCard)) {
            return false;
        }
        if (gameQueryService.hasProtectionFromSourceSubtypes(gameData, perm, sourceCard)) {
            return false;
        }

        // Per-position filter for multi-target abilities
        if (!passesTargetFilter(gameData, positionFilter, perm, sourceCard.getId(), controllerId, xValue,
                ability.getGainLink())) {
            return false;
        }

        // Per-effect declarative TargetSpec + @ValidatesTarget checks — the same validation
        // activation runs (TargetLegalityService.validateActivatedAbilityTargeting). Running them
        // here keeps UI/AI enumeration from offering a permanent that activation would reject:
        // without it an "any target" ability (Rod of Ruin) enumerated every permanent, so the
        // frontend highlighted artifacts and lands and the MCTS simulator searched an illegal
        // activation. Scoped to the single-target case, mirroring the spell path; multi-target
        // ability positions are governed by their per-position TargetFilter.
        if (!ability.isMultiTarget()
                && targetValidationService.checkEffectTargets(ability.getEffects(),
                        new TargetValidationContext(gameData, perm.getId(), null, sourceCard,
                                xValue != null ? xValue : 0, controllerId, null, false,
                                targetLegalityService.findSourcePermanentIdByCardId(
                                        gameData, sourceCard.getId()), null)
                                .withGainLink(ability.getGainLink())).isPresent()) {
            return false;
        }

        return true;
    }

    /**
     * Returns true if at least one legal target exists for the given spell.
     * Per MTG rule 601.2c, a spell can't be cast unless a legal set of targets can be chosen for it.
     */
    public boolean hasValidTargetsForSpell(GameData gameData, Card card, UUID controllerId) {
        return hasValidTargetsForSpell(gameData, card, controllerId, null);
    }

    /**
     * As above for an {@code {X}} spell whose caster could announce X up to {@code maxXValue}. X is
     * announced in CR 601.2b, before targets are chosen in CR 601.2c, so a castability pre-check has
     * to ask whether any announceable X leaves a legal target — asking only at X = 0 would report
     * Killing Glare as unplayable whenever every creature has power 1 or more.
     */
    public boolean hasValidTargetsForSpell(GameData gameData, Card card, UUID controllerId, Integer maxXValue) {
        return hasValidTargetsForSpell(gameData, card, controllerId, maxXValue, null);
    }

    /**
     * As above, using a known kicker choice when the spell's target shape depends on it.
     */
    public boolean hasValidTargetsForSpell(GameData gameData, Card card, UUID controllerId,
                                           Integer maxXValue, Boolean kicked) {
        List<CardEffect> spellEffects = kicked == null
                ? card.getCastingCostsAndSpellEffects()
                : EffectResolution.resolveEffects(card.getCastingCostsAndSpellEffects(), kicked, null);
        List<CardEffect> requiredTargetEffects = EffectResolution.expandConditionalTargetingEffects(spellEffects)
                .stream()
                .filter(effect -> !(effect instanceof ReturnCardFromGraveyardEffect returnEffect
                        && returnEffect.upTo()))
                .toList();
        if (spellEffects.stream()
                .filter(com.github.laxika.magicalvibes.model.effect.GainControlOfTargetEffect.class::isInstance)
                .map(com.github.laxika.magicalvibes.model.effect.GainControlOfTargetEffect.class::cast)
                .anyMatch(com.github.laxika.magicalvibes.model.effect.GainControlOfTargetEffect::opponentChoosesTarget)) {
            int xValue = maxXValue != null ? maxXValue : 0;
            return !targetLegalityService.computeValidOpponentChosenTargetPlayers(
                    gameData, card, controllerId, xValue, Boolean.TRUE.equals(kicked)).isEmpty();
        }
        Set<TargetType> allowedTargets = EffectResolution.computeAllowedTargets(
                spellEffects, card.getOwnEntryEffects(),
                card.isAuraThatRequiresAttachment(), card.isEnchantPlayer());
        boolean isMultiTarget = card.getMaxTargets() > 1;
        boolean hasValidPermanentTargetSet = card.getMultiTargetConstraint()
                == MultiTargetConstraint.BLOCKED_BY_FIRST_TARGET
                ? hasValidBlockedByFirstTargetSet(gameData, card, controllerId, maxXValue, kicked)
                : anyAnnounceableXHasPermanentTarget(gameData, card, controllerId, isMultiTarget, maxXValue,
                        requiredTargetEffects, kicked);

        if (allowedTargets.contains(TargetType.PERMANENT)
                && hasValidPermanentTargetSet) {
            return true;
        }

        if (allowedTargets.contains(TargetType.PLAYER)) {
            // Check if any position allows player targets (position 0 for hasValidTargets check)
            boolean anyPositionAllowsPlayers;
            if (!isMultiTarget) {
                anyPositionAllowsPlayers = true;
            } else {
                anyPositionAllowsPlayers = card.doesPositionAllowPlayerTargets(0, Boolean.TRUE.equals(kicked));
            }

            if (anyPositionAllowsPlayers) {
                for (UUID playerId : gameData.playerIds) {
                    if (isValidPlayerTarget(gameData, card.getTargetFilter(Boolean.TRUE.equals(kicked)),
                            playerId, controllerId, null, card)) {
                        return true;
                    }
                }
            }
        }

        if (allowedTargets.contains(TargetType.SPELL_ON_STACK)) {
            if (gameData.stack.stream().anyMatch(entry -> targetLegalityService.checkSpellTargetOnStack(
                    gameData, entry.getTargetableId(), TargetLegalityService.stackTargetFilter(
                            card.getTargetFilter(Boolean.TRUE.equals(kicked)), spellEffects), controllerId,
                    null, maxXValue, kicked).isEmpty())) return true;
        }

        if (allowedTargets.contains(TargetType.GRAVEYARD)) {
            for (int x = maxXValue == null ? 0 : maxXValue; x >= 0; x--) {
                Integer xValue = maxXValue == null ? null : x;
                ValidTargetsResponse validTargets = computeValidTargetsForSpell(
                        gameData, card, controllerId, List.of(), xValue, kicked);
                if (!validTargets.validGraveyardCardIds().isEmpty()) {
                    return true;
                }
                if (allowedTargets.contains(TargetType.EXILE)
                        && !validTargets.validExiledCardIds().isEmpty()) {
                    return true;
                }
            }
        } else if (allowedTargets.contains(TargetType.EXILE)) {
            ValidTargetsResponse validTargets = computeValidTargetsForSpell(
                    gameData, card, controllerId, List.of(), maxXValue, kicked);
            if (!validTargets.validExiledCardIds().isEmpty()) {
                return true;
            }
            return true;
        }

        if (allowedTargets.contains(TargetType.EXILE)) {
            return !computeValidExiledTargetsForSpell(gameData, card, spellEffects, controllerId,
                    Set.of(), 0).isEmpty();
        }

        return false;
    }

    /**
     * Whether the spell can choose as many of the target cards in graveyards its steps name as they require at least
     * (CR 601.2c); see {@link TargetLegalityService#hasRequiredGraveyardCardTargets}.
     */
    public boolean hasRequiredGraveyardCardTargets(GameData gameData, Card card, List<CardEffect> spellEffects,
                                                   UUID controllerId) {
        return targetLegalityService.hasRequiredGraveyardCardTargets(gameData, card, spellEffects, controllerId);
    }

    /**
     * Whether some X the caster could announce leaves a legal permanent target for the spell. The
     * caster picks the X that makes their targets legal, so an equality-based filter — Entrancing
     * Melody's "creature with mana value X" — is satisfiable by a 1-drop as long as X = 1 is
     * affordable, however much more mana is available. {@code maxXValue} is null for spells with no
     * {@code {X}}, which are checked once at the filter's default X = 0.
     */
    private boolean anyAnnounceableXHasPermanentTarget(GameData gameData, Card card, UUID controllerId,
                                                       boolean isMultiTarget, Integer maxXValue,
                                                       List<CardEffect> spellEffects, Boolean kicked) {
        for (int x = maxXValue == null ? 0 : maxXValue; x >= 0; x--) {
            Integer xValue = maxXValue == null ? null : x;
            for (List<Permanent> battlefield : gameData.playerBattlefields.values()) {
                for (Permanent perm : battlefield) {
                    if (isValidPermanentTarget(gameData, card, perm, controllerId, isMultiTarget, null,
                            spellEffects, xValue, kicked)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private boolean hasValidBlockedByFirstTargetSet(GameData gameData, Card card, UUID controllerId,
                                                    Integer maxXValue, Boolean kicked) {
        int highestX = maxXValue == null ? 0 : maxXValue;
        for (int x = highestX; x >= 0; x--) {
            Integer xValue = maxXValue == null ? null : x;
            ValidTargetsResponse firstTargets = computeValidTargetsForSpell(
                    gameData, card, controllerId, List.of(), xValue, kicked);
            for (UUID firstTargetId : firstTargets.validPermanentIds()) {
                ValidTargetsResponse laterTargets = computeValidTargetsForSpell(
                        gameData, card, controllerId, List.of(firstTargetId), xValue, kicked);
                if (!laterTargets.validPermanentIds().isEmpty()) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Computes valid graveyard card targets for a spell. Handles scope filtering (controller's
     * graveyard, opponent's, or all), card predicate filtering, and X-value mana value matching.
     */
    /**
     * Enumerates the legal cards for a graveyard target group that declares its own scope and card
     * filter, excluding cards already chosen for an earlier group.
     */
    public List<UUID> computeValidGraveyardTargetsForFilter(GameData gameData, Card card,
                                                            GraveyardCardPredicateTargetFilter filter,
                                                            UUID controllerId, Set<UUID> excludeIds) {
        return computeValidGraveyardTargetsForFilter(gameData, card, filter, controllerId, excludeIds,
                card.getMultiTargetConstraint(), null);
    }

    private List<UUID> computeValidGraveyardTargetsForFilter(GameData gameData, Card card,
                                                             GraveyardCardPredicateTargetFilter filter,
                                                             UUID controllerId, Set<UUID> excludeIds,
                                                             MultiTargetConstraint constraint, Integer xValue) {
        return computeValidGraveyardTargetsForFilter(gameData, card, filter, controllerId, excludeIds, constraint,
                xValue, null);
    }

    /**
     * As above, for an ability the source gained through {@code gainLink} ({@code null}: one of its own or a spell),
     * whose card filter reads the choices made for that ability's linked abilities (CR 607.5a).
     */
    private List<UUID> computeValidGraveyardTargetsForFilter(GameData gameData, Card card,
                                                             GraveyardCardPredicateTargetFilter filter,
                                                             UUID controllerId, Set<UUID> excludeIds,
                                                             MultiTargetConstraint constraint, Integer xValue,
                                                             String gainLink) {
        if (!gameQueryService.canGraveyardCardsBeTargeted(gameData)) {
            return List.of();
        }
        List<UUID> searchPlayerIds = filter.scope().graveyardOwners(gameData.orderedPlayerIds, controllerId);

        List<UUID> validIds = new ArrayList<>();
        for (UUID playerId : searchPlayerIds) {
            if (filter.minimumPoisonCounters() != null
                    && !playerId.equals(controllerId)
                    && gameData.playerPoisonCounters.getOrDefault(playerId, 0)
                    < filter.minimumPoisonCounters()) {
                continue;
            }
            if (isOnePerControllerConstraint(constraint)
                    && !excludeIds.isEmpty()) {
                Set<UUID> selectedControllers = excludeIds.stream()
                        .map(id -> {
                            UUID permanentController = gameQueryService.findPermanentController(gameData, id);
                            return permanentController != null
                                    ? permanentController
                                    : gameQueryService.findGraveyardOwnerById(gameData, id);
                        })
                        .filter(java.util.Objects::nonNull)
                        .collect(Collectors.toSet());
                if (selectedControllers.contains(playerId)) {
                    continue;
                }
            }
            for (Card c : gameData.playerGraveyards.getOrDefault(playerId, List.of())) {
                if (excludeIds.contains(c.getId())) continue;
                if (gameQueryService.isLandCardTargetRestricted(gameData, c, controllerId)) continue;
                if (filter.predicate() != null
                        && !predicateEvaluationService.matchesCardPredicate(c, filter.predicate(), card.getId(),
                        gameData, gameQueryService.findGraveyardOwnerById(gameData, c.getId()),
                        null, null, xValue, null, null, gainLink)) {
                    continue;
                }
                if (constraint == MultiTargetConstraint.AT_MOST_ONE_INSTANT_AND_ONE_SORCERY
                        && !isValidInstantAndSorceryTarget(gameData, c, excludeIds)) {
                    continue;
                }
                if (constraint == MultiTargetConstraint.AT_MOST_ONE_CREATURE_AND_ONE_LAND
                        && !isValidCreatureAndLandTarget(gameData, c, excludeIds)) {
                    continue;
                }
                if (constraint == MultiTargetConstraint.DIFFERENT_NAMES
                        && !hasDifferentNameFromSelected(gameData, c, excludeIds)) {
                    continue;
                }
                if (constraint == MultiTargetConstraint.DIFFERENT_MANA_VALUES
                        && !hasDifferentManaValueFromSelected(gameData, c, excludeIds)) {
                    continue;
                }
                validIds.add(c.getId());
            }
        }
        return validIds;
    }

    private boolean hasDifferentNameFromSelected(GameData gameData, Card candidate, Set<UUID> excludeIds) {
        return excludeIds.stream()
                .map(id -> gameQueryService.findCardInGraveyardById(gameData, id))
                .filter(java.util.Objects::nonNull)
                .noneMatch(selected -> CardNames.share(selected, candidate));
    }

    private boolean hasDifferentManaValueFromSelected(GameData gameData, Card candidate, Set<UUID> excludeIds) {
        return excludeIds.stream()
                .map(id -> gameQueryService.findCardInGraveyardById(gameData, id))
                .filter(java.util.Objects::nonNull)
                .noneMatch(selected -> gameData.manaValueOf(selected) == gameData.manaValueOf(candidate));
    }

    private boolean isValidInstantAndSorceryTarget(GameData gameData, Card candidate, Set<UUID> excludeIds) {
        List<UUID> trial = new ArrayList<>(excludeIds);
        trial.add(candidate.getId());
        return targetLegalityService.fitsAtMostOneInstantAndOneSorcery(gameData, trial);
    }

    private boolean isValidCreatureAndLandTarget(GameData gameData, Card candidate, Set<UUID> excludeIds) {
        List<UUID> trial = new ArrayList<>(excludeIds);
        trial.add(candidate.getId());
        return targetLegalityService.fitsAtMostOneCreatureAndOneLand(gameData, trial);
    }

    private boolean isOnePerControllerConstraint(MultiTargetConstraint constraint) {
        return constraint == MultiTargetConstraint.AT_MOST_ONE_PER_CONTROLLER
                || constraint == MultiTargetConstraint.DIFFERENT_CONTROLLERS
                || constraint == MultiTargetConstraint.ONE_PER_CONTROLLER_IF_ABLE
                || constraint == MultiTargetConstraint.ONE_PER_OPPONENT
                || constraint == MultiTargetConstraint.ONE_PER_OPPONENT_IF_ABLE;
    }

    private boolean wasBlockedByFirstTargetThisTurn(GameData gameData, UUID firstTargetId,
                                                     UUID candidateId) {
        return BlockHistory.attackersBlockedBy(gameData.turnHistory(), firstTargetId).contains(candidateId);
    }

    /**
     * The graveyard cards {@code spellEffects} of {@code card} can target, judged for the ability {@code card} gained
     * through {@code gainLink} ({@code null}: a spell or one of its own abilities, CR 607.5a).
     */
    private List<UUID> computeValidGraveyardTargets(GameData gameData, Card card, List<CardEffect> spellEffects,
                                                    UUID controllerId, Integer xValue, String gainLink) {
        if (!gameQueryService.canGraveyardCardsBeTargeted(gameData)) {
            return List.of();
        }
        int effectiveXValue = xValue != null ? xValue : 0;
        List<UUID> validIds = new ArrayList<>();

        List<CardEffect> graveyardTargetingEffects = teamworkTargetingEffectsForEnumeration(
                gameData, card, spellEffects, controllerId);
        for (CardEffect effect : graveyardTargetingEffects) {
            GraveyardSearchScope scope = effect.targetSpec().graveyardScope().orElse(null);
            if (scope == null) continue;

            if (effect instanceof ReturnCardFromGraveyardEffect rge) {
                List<UUID> searchPlayerIds = scope.graveyardOwners(gameData.orderedPlayerIds, controllerId);

                for (UUID playerId : searchPlayerIds) {
                    for (Card c : gameData.playerGraveyards.getOrDefault(playerId, List.of())) {
                        if (gameQueryService.isLandCardTargetRestricted(gameData, c, controllerId)) {
                            continue;
                        }
                        if (!matchesReturnCardFilter(gameData, rge, c, card.getId(), controllerId, xValue,
                                gainLink)) {
                            continue;
                        }
                        int requiredManaValue = rge.requiredManaValue(effectiveXValue);
                        if (rge.requiresManaValueEqualsX() && gameData.manaValueOf(c) != requiredManaValue) {
                            continue;
                        }
                        if (rge.requiresManaValueAtMostX() && gameData.manaValueOf(c) > requiredManaValue) {
                            continue;
                        }
                        if (rge.targetPutIntoGraveyardFromBattlefieldThisTurn()
                                && !com.github.laxika.magicalvibes.model.rules.DepartureHistory.cardIdsPutIntoGraveyardFromBattlefield(gameData.turnHistory())
                                        .contains(c.getId())) {
                            continue;
                        }
                        if (rge.targetPutIntoGraveyardFromAnywhereThisTurn()
                                && !ZoneMoveHistory.inGraveyardSinceArrival(gameData.turnHistory(), playerId,
                                        c.getId(), move -> true)) {
                            continue;
                        }
                        if (rge.targetPutIntoGraveyardFromLibraryThisTurn()
                                && !ZoneMoveHistory.inGraveyardSinceArrival(gameData.turnHistory(), playerId,
                                        c.getId(), ZoneMoveHistory.CardMove::fromLibrary)) {
                            continue;
                        }
                        if (rge.targetMilledThisTurn()
                                && !ZoneMoveHistory.inGraveyardSinceArrival(gameData.turnHistory(), playerId,
                                        c.getId(), ZoneMoveHistory.CardMove::milled)) {
                            continue;
                        }
                        if (rge.targetDiscardedOrPutIntoGraveyardFromLibraryThisTurn()
                                && !LibraryHistory.discardedAndInGraveyard(gameData.turnHistory(), playerId,
                                        c.getId())
                                && !ZoneMoveHistory.inGraveyardSinceArrival(gameData.turnHistory(), playerId,
                                        c.getId(), ZoneMoveHistory.CardMove::fromLibrary)) {
                            continue;
                        }
                        if (rge.targetNotPutIntoGraveyardThisCombat()
                                && gameData.cardsPutIntoGraveyardThisCombat
                                        .getOrDefault(playerId, Set.of()).contains(c.getId())) {
                            continue;
                        }
                        validIds.add(c.getId());
                    }
                }
            } else {
                // Generic graveyard-targeting effects (e.g. PutCreatureFromOpponentGraveyard)
                List<UUID> searchPlayerIds = scope.graveyardOwners(gameData.orderedPlayerIds, controllerId);

                for (UUID playerId : searchPlayerIds) {
                    for (Card c : gameData.playerGraveyards.getOrDefault(playerId, List.of())) {
                        if (gameQueryService.isLandCardTargetRestricted(gameData, c, controllerId)) {
                            continue;
                        }
                        if (!matchesGraveyardEffectTypeFilter(gameData, effect, c, card.getId(), controllerId,
                                effectiveXValue, xValue, gainLink)) continue;
                        validIds.add(c.getId());
                    }
                }
            }

            if (!validIds.isEmpty() && !hasTeamworkCost(card)) break;
        }

        return validIds;
    }

    private List<CardEffect> teamworkTargetingEffectsForEnumeration(GameData gameData, Card card,
                                                                      List<CardEffect> spellEffects,
                                                                      UUID controllerId) {
        if (!hasTeamworkCost(card)) {
            return spellEffects;
        }
        boolean teamworkAvailable = hasAvailableTeamworkPayment(gameData, card, controllerId);
        List<CardEffect> result = new ArrayList<>();
        for (CardEffect effect : spellEffects) {
            if (effect instanceof ConditionalReplacementEffect replacement
                    && replacement.condition() instanceof TeamworkCostPaid) {
                if (replacement.baseEffect() != null) {
                    result.add(replacement.baseEffect());
                }
                if (teamworkAvailable && replacement.upgradedEffect() != null) {
                    result.add(replacement.upgradedEffect());
                }
            } else {
                result.add(effect);
            }
        }
        return result;
    }

    private List<UUID> computeValidGraveyardTargetsForAbility(GameData gameData, ActivatedAbility ability,
                                                                UUID controllerId, Set<UUID> excludeIds,
                                                                UUID sourceCardId, Integer xValue) {
        if (!gameQueryService.canGraveyardCardsBeTargeted(gameData)) {
            return List.of();
        }
        int effectiveXValue = xValue != null ? xValue : 0;
        List<UUID> validIds = new ArrayList<>();
        boolean costDerivedManaValueTarget = hasCostDerivedManaValueTarget(ability.getEffects());

        for (CardEffect effect : ability.getEffects()) {
            if (effect instanceof ExileCardsEffect ge
                    && ge.scope() == GraveyardExileScope.TARGET_CARDS_OPPONENT_GRAVEYARD) {
                // Opponent-only graveyard targeting
                for (UUID playerId : gameData.orderedPlayerIds) {
                    if (playerId.equals(controllerId)) continue;
                    for (Card c : gameData.playerGraveyards.getOrDefault(playerId, List.of())) {
                        if (!excludeIds.contains(c.getId())
                                && !gameQueryService.isLandCardTargetRestricted(gameData, c, controllerId)) {
                            validIds.add(c.getId());
                        }
                    }
                }
                break;
            }
            if (effect instanceof ExileCardsEffect ge
                    && ge.scope() == GraveyardExileScope.TARGET_CARDS_CONTROLLER_GRAVEYARD) {
                for (UUID playerId : List.of(controllerId)) {
                    for (Card c : gameData.playerGraveyards.getOrDefault(playerId, List.of())) {
                        if (!excludeIds.contains(c.getId())
                                && !gameQueryService.isLandCardTargetRestricted(gameData, c, controllerId)
                                && matchesGraveyardEffectTypeFilter(gameData, effect, c, sourceCardId,
                                controllerId, effectiveXValue, null, ability.getGainLink())) {
                            validIds.add(c.getId());
                        }
                    }
                }
                break;
            }
            GraveyardSearchScope scope = effect.targetSpec().graveyardScope().orElse(null);
            if (scope != null) {
                List<UUID> searchPlayerIds = scope.graveyardOwners(gameData.orderedPlayerIds, controllerId);
                for (UUID playerId : searchPlayerIds) {
                    for (Card c : gameData.playerGraveyards.getOrDefault(playerId, List.of())) {
                        if (!excludeIds.contains(c.getId())
                                && !gameQueryService.isLandCardTargetRestricted(gameData, c, controllerId)
                                && matchesGraveyardEffectTypeFilter(gameData, effect, c, sourceCardId,
                                controllerId, effectiveXValue, xValue, ability.getGainLink())) {
                            if (effect instanceof ReturnCardFromGraveyardEffect returnEffect
                                    && returnEffect.requiresManaValueEqualsX()
                                    && !costDerivedManaValueTarget
                                    && gameData.manaValueOf(c) != returnEffect.requiredManaValue(effectiveXValue)) {
                                continue;
                            }
                            if (effect instanceof ReturnCardFromGraveyardEffect returnEffect
                                    && returnEffect.requiresManaValueAtMostX()
                                    && !costDerivedManaValueTarget
                                    && gameData.manaValueOf(c) > returnEffect.requiredManaValue(effectiveXValue)) {
                                continue;
                            }
                            validIds.add(c.getId());
                        }
                    }
                }
                break;
            }
        }
        return validIds;
    }

    private boolean hasCostDerivedManaValueTarget(List<CardEffect> effects) {
        boolean tracksSacrificedManaValue = effects.stream().anyMatch(effect ->
                effect instanceof SacrificePermanentCost permanentCost && permanentCost.trackSacrificedManaValue());
        return tracksSacrificedManaValue && effects.stream().anyMatch(effect ->
                effect instanceof ReturnCardFromGraveyardEffect returnEffect
                        && (returnEffect.requiresManaValueEqualsX() || returnEffect.requiresManaValueAtMostX()));
    }

    /**
     * Checks whether a graveyard card matches the type restriction imposed by the given effect, judged for the ability
     * the source gained through {@code gainLink} ({@code null}: a spell or one of its own abilities, CR 607.5a).
     * Mirrors the validation in {@link com.github.laxika.magicalvibes.service.validate.GraveyardTargetValidators}.
     */
    private boolean matchesGraveyardEffectTypeFilter(GameData gameData, CardEffect effect, Card c,
                                                     UUID sourceCardId, UUID controllerId, int effectiveXValue,
                                                     Integer xValue, String gainLink) {
        var declaredFilter = effect.targetSpec().graveyardCardPredicate().orElse(null);
        UUID cardGraveyardOwnerId = gameQueryService.findGraveyardOwnerById(gameData, c.getId());
        UUID cardOwnerId = cardGraveyardOwnerId != null ? cardGraveyardOwnerId : controllerId;
        if (declaredFilter != null
                && !predicateEvaluationService.matchesCardPredicateForAbility(
                        c, declaredFilter, sourceCardId, gameData, cardOwnerId, xValue, gainLink)) {
            return false;
        }
        if (effect instanceof GrantTargetCreatureCardGraveyardCastAndCopyActivatedAbilitiesEffect) {
            return c.hasType(CardType.CREATURE);
        } else if (effect instanceof GrantTargetGraveyardCardCastEffect e) {
            return e.filter() == null || predicateEvaluationService.matchesCardPredicateForAbility(c, e.filter(),
                    sourceCardId, gameData, c.getOwnerId(), null, gainLink);
        } else if (effect instanceof ExileCardsEffect e
                && (e.scope() == GraveyardExileScope.TARGET_CARDS_ANY_GRAVEYARD
                || e.scope() == GraveyardExileScope.TARGET_CARDS_CONTROLLER_GRAVEYARD)
                && e.filter() != null) {
            return predicateEvaluationService.matchesCardPredicateForAbility(c, e.filter(), sourceCardId, gameData,
                    cardOwnerId, xValue, gainLink);
        } else if (effect instanceof ExileGraveyardCardWithConditionalBonusEffect e && e.filter() != null) {
            return predicateEvaluationService.matchesCardPredicateForAbility(c, e.filter(), sourceCardId, gameData,
                    c.getOwnerId(), null, gainLink);
        } else if (effect instanceof ReturnTargetCardsFromGraveyardToBattlefieldEffect e && e.filter() != null) {
            return predicateEvaluationService.matchesCardPredicateForAbility(c, e.filter(), sourceCardId,
                    gameData, controllerId, xValue, gainLink);
        } else if (effect instanceof PlayTargetCardFromGraveyardWithoutPayingManaCostEffect e && e.filter() != null) {
            return predicateEvaluationService.matchesCardPredicateForAbility(c, e.filter(), sourceCardId, gameData,
                    c.getOwnerId(), null, gainLink);
        } else if (effect instanceof PutCardFromOpponentGraveyardOntoBattlefieldEffect e) {
            return (e.filter() == null || predicateEvaluationService.matchesCardPredicateForAbility(c, e.filter(),
                    sourceCardId, gameData, c.getOwnerId(), null, gainLink))
                    && (e.maxManaValue() == null || e.checkManaValueOnlyOnResolution()
                    || gameData.manaValueOf(c) <= amountEvaluationService.evaluate(
                    gameData, e.maxManaValue(), AmountContext.forCasting(controllerId)));
        } else if (effect instanceof ReturnCardFromGraveyardEffect e) {
            if (!matchesReturnCardFilter(gameData, e, c, sourceCardId, controllerId, xValue, gainLink)) {
                return false;
            }
            UUID graveyardOwnerId = gameQueryService.findGraveyardOwnerById(gameData, c.getId());
            return !e.targetDiscardedOrPutIntoGraveyardFromLibraryThisTurn()
                    || (graveyardOwnerId != null
                    && (LibraryHistory.discardedAndInGraveyard(gameData.turnHistory(), graveyardOwnerId, c.getId())
                    || ZoneMoveHistory.inGraveyardSinceArrival(gameData.turnHistory(), graveyardOwnerId, c.getId(),
                    ZoneMoveHistory.CardMove::fromLibrary)));
        } else if (effect instanceof ReturnTargetCardFromGraveyardOrExileToHandEffect e) {
            return predicateEvaluationService.matchesCardPredicateForAbility(c, e.graveyardFilter(), sourceCardId,
                    gameData, c.getOwnerId(), null, gainLink);
        } else if (effect instanceof ReturnTargetCardsFromGraveyardToBattlefieldEffect e) {
            return e.filter() == null || predicateEvaluationService.matchesCardPredicateForAbility(c, e.filter(),
                    sourceCardId, gameData, controllerId, xValue, gainLink);
        }
        return effect.targetSpec().declaredTarget() instanceof TargetPredicate.GraveyardCards;
    }

    private boolean matchesReturnCardFilter(GameData gameData, ReturnCardFromGraveyardEffect effect,
                                             Card card, UUID sourceCardId, UUID controllerId, Integer xValue,
                                             String gainLink) {
        UUID cardOwnerId = card.getOwnerId() != null
                ? card.getOwnerId()
                : gameQueryService.findGraveyardOwnerById(gameData, card.getId());
        if (effect.targetMilledThisTurn()
                && (cardOwnerId == null
                || !ZoneMoveHistory.inGraveyardSinceArrival(gameData.turnHistory(), cardOwnerId, card.getId(),
                ZoneMoveHistory.CardMove::milled))) {
            return false;
        }
        if (effect.targetPutIntoGraveyardFromLibraryThisTurn()
                && (cardOwnerId == null
                || !ZoneMoveHistory.inGraveyardSinceArrival(gameData.turnHistory(), cardOwnerId, card.getId(),
                ZoneMoveHistory.CardMove::fromLibrary))) {
            return false;
        }
        if (effect.sourceChosenSubtype()) {
            CardSubtype chosenSubtype = findSourceChosenSubtype(gameData, sourceCardId, gainLink);
            return chosenSubtype != null
                    && gameQueryService.cardHasSubtype(card, chosenSubtype, gameData, cardOwnerId);
        }
        return effect.filter() == null
                || predicateEvaluationService.matchesCardPredicateForAbility(
                card, effect.filter(), sourceCardId, gameData, controllerId, xValue, gainLink);
    }

    /**
     * The type chosen for the linked abilities of the ability of {@code sourceCardId}'s permanent that it gained
     * through {@code gainLink} ({@code null}: one of its own, CR 607.5a); {@code null} when there is none.
     */
    private CardSubtype findSourceChosenSubtype(GameData gameData, UUID sourceCardId, String gainLink) {
        if (sourceCardId == null) {
            return null;
        }
        for (List<Permanent> battlefield : gameData.playerBattlefields.values()) {
            for (Permanent permanent : battlefield) {
                if (permanent.getCard().getId().equals(sourceCardId)
                        || permanent.getOriginalCard().getId().equals(sourceCardId)) {
                    return permanent.choicesFor(gainLink).subtype();
                }
            }
        }
        return null;
    }

    /**
     * Checks shroud, "can't be chosen" (a target is chosen, CR 601.2c), hexproof, and granted
     * "can't be the target of" restrictions (TargetingRestrictionEffect) on a permanent. Returns true if the permanent is blocked from being targeted by the
     * given controller.
     */
    public boolean isBlockedByHexproofOrGrantedEffect(GameData gameData, Permanent perm, UUID controllerId) {
        if (gameQueryService.cantBeAffectedByOwnEffects(gameData, perm, controllerId)) {
            return true;
        }

        // Shroud (Autumn Willow can hand out a per-player exemption for the turn)
        if (gameQueryService.hasKeyword(gameData, perm, Keyword.SHROUD)
                && !gameData.mayTargetIgnoringShroud(perm.getId(), controllerId)) {
            return true;
        }

        if (gameQueryService.cantBeChosen(gameData, perm)) {
            return true;
        }

        // Glaring Spotlight: opponents' hexproof creatures are targetable as though they had none.
        boolean hexproofLifted = targetLegalityService.opponentHexproofLifted(gameData, perm, controllerId);

        // Hexproof (only blocks if target is opponent's)
        if (!hexproofLifted && gameQueryService.hasKeyword(gameData, perm, Keyword.HEXPROOF)) {
            UUID targetController = gameQueryService.findPermanentController(gameData, perm.getId());
            if (targetController != null && !targetController.equals(controllerId)) {
                return true;
            }
        }

        // A granted "can't be the target of spells or abilities your opponents control" (Vines of Vastwood)
        if (gameQueryService.cantBeTargetedByOpponentSpellsOrAbilities(gameData, perm, controllerId)) {
            return true;
        }

        return false;
    }

    /**
     * Checks "hexproof from [color]" on a permanent.
     * Returns true if the permanent has hexproof from the source's color and is controlled by an opponent.
     */
    private boolean isBlockedByHexproofFromColor(GameData gameData, Permanent perm, CardColor sourceColor, UUID controllerId) {
        if (sourceColor == null) {
            return false;
        }
        if (gameQueryService.cantBeTargetedByColorSources(gameData, perm, sourceColor)) {
            return true;
        }
        if (gameQueryService.hasHexproofFromColor(gameData, perm, sourceColor)
                && !targetLegalityService.opponentHexproofLifted(gameData, perm, controllerId)) {
            UUID targetController = gameQueryService.findPermanentController(gameData, perm.getId());
            if (targetController != null && !targetController.equals(controllerId)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Validates a target filter against a permanent. Returns true if the filter is null or the permanent passes.
     */
    private boolean passesTargetFilter(GameData gameData, TargetFilter filter, Permanent perm, UUID sourceCardId, UUID controllerId) {
        return passesTargetFilter(gameData, filter, perm, sourceCardId, controllerId, null);
    }

    /**
     * As above, evaluating an X-dependent filter (Killing Glare's "creature with power X or less") at
     * {@code xValue}. {@code null} leaves the context's default of X = 0.
     */
    private boolean passesTargetFilter(GameData gameData, TargetFilter filter, Permanent perm, UUID sourceCardId,
                                       UUID controllerId, Integer xValue) {
        return passesTargetFilter(gameData, filter, perm, sourceCardId, controllerId, xValue, null);
    }

    /**
     * As above, for an ability the source gained through {@code gainLink} ({@code null}: one of its own or a spell),
     * whose filter reads the choices made for that ability's linked abilities (CR 607.5a).
     */
    private boolean passesTargetFilter(GameData gameData, TargetFilter filter, Permanent perm, UUID sourceCardId,
                                       UUID controllerId, Integer xValue, String gainLink) {
        if (filter == null) {
            return true;
        }
        try {
            predicateEvaluationService.validateTargetFilter(filter, perm,
                    targetFilterContext(gameData, sourceCardId, controllerId, xValue).withGainLink(gainLink));
            return true;
        } catch (IllegalStateException e) {
            return false;
        }
    }

    private TargetFilter targetFilterForKickedCast(TargetFilter targetFilter, Boolean kicked,
                                                   boolean teamworkCostPaid) {
        if (targetFilter instanceof PermanentPredicateTargetFilter filter) {
            return new PermanentPredicateTargetFilter(
                    filter.predicateFor(Boolean.TRUE.equals(kicked), false, teamworkCostPaid),
                    filter.errorMessageFor(false, teamworkCostPaid));
        }
        return targetFilter;
    }

    private boolean hasTeamworkCost(Card card) {
        return teamworkCost(card) != null;
    }

    private TeamworkCost teamworkCost(Card card) {
        return card.getCastingCosts().stream()
                .filter(TeamworkCost.class::isInstance)
                .map(TeamworkCost.class::cast)
                .findFirst()
                .orElse(null);
    }

    private boolean hasAvailableTeamworkPayment(GameData gameData, Card card, UUID controllerId) {
        TeamworkCost cost = teamworkCost(card);
        if (cost == null) {
            return false;
        }
        int totalPower = gameData.playerBattlefields.getOrDefault(controllerId, List.of()).stream()
                .filter(permanent -> !permanent.isTapped() && gameQueryService.isCreature(gameData, permanent))
                .mapToInt(permanent -> Math.max(0, gameQueryService.getEffectivePower(gameData, permanent)))
                .sum();
        return totalPower >= cost.requiredPower();
    }

    /**
     * The context a targeting predicate is evaluated in: the game state plus the source card and
     * its controller, which source-relative predicates ("another creature you control") need, and
     * the announced X for X-dependent ones ({@code null} leaves the default of X = 0).
     */
    private static FilterContext targetFilterContext(GameData gameData, UUID sourceCardId,
                                                     UUID controllerId, Integer xValue) {
        FilterContext filterContext = FilterContext.of(gameData)
                .withSourceCardId(sourceCardId)
                .withSourceControllerId(controllerId);
        return xValue != null ? filterContext.withXValue(xValue) : filterContext;
    }
}
