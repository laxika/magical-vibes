package com.github.laxika.magicalvibes.service.target;

import com.github.laxika.magicalvibes.model.CardNames;
import com.github.laxika.magicalvibes.model.rules.BlockHistory;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.service.effect.HandCastCardCharacteristicsService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.EffectResolution;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.MultiTargetConstraint;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.filter.TargetFilter;
import com.github.laxika.magicalvibes.model.TargetGroup;
import com.github.laxika.magicalvibes.model.TargetType;
import com.github.laxika.magicalvibes.model.effect.IndependentlyTargetedGraveyardCardsEffect;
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
import com.github.laxika.magicalvibes.model.filter.PlayerPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.rules.CombatHistory;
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
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class ValidTargetService {

    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final TargetLegalityService targetLegalityService;
    private final TargetabilityService targetabilityService;
    private final TargetValidationService targetValidationService;
    private final TargetPredicateEvaluationService targetPredicateEvaluationService;
    private final AmountEvaluationService amountEvaluationService;

    @Autowired
    public ValidTargetService(GameQueryService gameQueryService,
                              PredicateEvaluationService predicateEvaluationService,
                              TargetLegalityService targetLegalityService,
                              TargetabilityService targetabilityService,
                              TargetValidationService targetValidationService,
                              TargetPredicateEvaluationService targetPredicateEvaluationService,
                              AmountEvaluationService amountEvaluationService) {
        this.gameQueryService = gameQueryService;
        this.predicateEvaluationService = predicateEvaluationService;
        this.targetLegalityService = targetLegalityService;
        this.targetabilityService = targetabilityService;
        this.targetValidationService = targetValidationService;
        this.targetPredicateEvaluationService = targetPredicateEvaluationService;
        this.amountEvaluationService = amountEvaluationService;
    }

    public ValidTargetService(GameQueryService gameQueryService,
                              PredicateEvaluationService predicateEvaluationService,
                              TargetLegalityService targetLegalityService,
                              TargetabilityService targetabilityService,
                              TargetValidationService targetValidationService,
                              TargetPredicateEvaluationService targetPredicateEvaluationService) {
        this(gameQueryService, predicateEvaluationService, targetLegalityService, targetabilityService,
                targetValidationService, targetPredicateEvaluationService,
                new AmountEvaluationService(predicateEvaluationService, gameQueryService));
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
        List<Integer> chosenModeIndices = modal.selectedModes(xValue).orElse(null);
        if (chosenModeIndices == null) {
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
        List<Integer> chosenModeIndices = modal.selectedModes(xValue).orElse(null);
        if (chosenModeIndices == null) {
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
        List<CardEffect> etbEffects = card.getOwnEntryEffectsSureToTrigger();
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

        TargetSource source = targetabilityService.spell(gameData, card, controllerId);
        if (allowedTargets.contains(TargetType.PERMANENT)) {
            // Determine per-position filter for multi-target spells; a chosen mode's
            // filter override plays the same role for modal spells.
            TargetFilter positionFilter = isMultiTarget && positionIndex < targetFilters.size()
                    ? targetFilters.get(positionIndex)
                    : modeFilter;

            List<CardEffect> slotEffects = isMultiTarget && positionFilter == null && modalTargetFilters.isEmpty()
                    ? slotEffects(card, groupAtPosition(card, positionIndex, Boolean.TRUE.equals(kicked)), kicked,
                    spellEffects)
                    : spellEffects;
            gameData.forEachPermanent((playerId, perm) -> {
                if (excludeIds.contains(perm.getId())) return;
                if (isValidPermanentTarget(gameData, source, perm, isMultiTarget, positionFilter, slotEffects,
                        xValue, kicked)) {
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
                            isValidPermanentTarget(gameData, source, perm, true, group.getFilter(),
                                    slotEffects(card, group, kicked, groupSpellEffects), xValue, kicked))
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
                validPermanentIds.removeIf(id -> !fitsConstraint(gameData, card.getMultiTargetConstraint(), alreadySelectedIds, id));
            }
            if (card.getMultiTargetConstraint()
                    == MultiTargetConstraint.AT_MOST_ONE_ARTIFACT_ONE_CREATURE_ONE_ENCHANTMENT_ONE_PLANESWALKER_AND_ONE_LAND
                    && alreadySelectedIds != null && !alreadySelectedIds.isEmpty()) {
                validPermanentIds.removeIf(id -> !fitsConstraint(gameData, card.getMultiTargetConstraint(), alreadySelectedIds, id));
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

            if (positionAllowsPlayers) {
                for (UUID playerId : gameData.orderedPlayerIds) {
                    if (excludeIds.contains(playerId)) continue;
                    TargetFilter playerFilter = isMultiTarget && positionIndex < targetFilters.size()
                            ? targetFilters.get(positionIndex)
                            : modeFilter != null ? modeFilter : card.getTargetFilter(Boolean.TRUE.equals(kicked));
                    if (isValidPlayerTarget(gameData, source, playerFilter, playerId, controllerId, null, null)
                            && (isMultiTarget
                            || effectsAcceptPlayer(gameData, source, spellEffects, playerId, xValue, null))) {
                        validPlayerIds.add(playerId);
                    }
                }
            }
        }

        if (card.getMultiTargetConstraint() == MultiTargetConstraint.AT_MOST_TWO_CREATURES_AND_TWO_PLAYERS) {
            List<UUID> already = alreadySelectedIds != null ? alreadySelectedIds : List.of();
            validPermanentIds.removeIf(id -> !fitsConstraint(gameData, card.getMultiTargetConstraint(), already, id));
            validPlayerIds.removeIf(id -> !fitsConstraint(gameData, card.getMultiTargetConstraint(), already, id));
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
        return xValue >= 0 ? null : modal.selectedModes(xValue).filter(chosen -> chosen.size() == 1)
                .map(chosen -> modal.options().get(chosen.getFirst())).orElse(null);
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
        TargetSource source = targetabilityService.of(gameData, entry, targeting.getTargetFilter())
                .withEffects(targetingEffects(targeting, entry.getXValue()));
        return computeValidTargetsForAbility(gameData, source, sourceCard, targeting, controllerId, permanentIndex,
                List.of(), entry.getXValue());
    }

    /**
     * Enumerates an ability's legal targets. {@code xValue} is the X the player announced for an
     * {@code {X}} cost: it bounds the target count for X-scaled abilities (Runed Arch's "X target creatures with
     * power 2 or less") and is the X a target restriction reads ("target creature with power X or less"). For an
     * ability whose mode is chosen at activation it is the encoded mode instead. An ability that divides an amount
     * among its targets takes no more of them than that amount, each getting at least one (CR 601.2d).
     */
    public ValidTargetsResponse computeValidTargetsForAbility(GameData gameData, Card sourceCard, ActivatedAbility ability, UUID controllerId, int permanentIndex, List<UUID> alreadySelectedIds, Integer xValue) {
        TargetSource source = targetabilityService.activatedAbility(gameData, sourceCard, controllerId, ability,
                targetingEffects(ability, xValue));
        return computeValidTargetsForAbility(gameData, source, sourceCard, ability, controllerId, permanentIndex,
                alreadySelectedIds, xValue);
    }

    /** The effects that declare the targets of {@code ability}: those of its mode when {@code xValue} chooses one. */
    private static List<CardEffect> targetingEffects(ActivatedAbility ability, Integer xValue) {
        return ability.isModalChoiceAtActivation() && xValue != null
                ? EffectResolution.resolveEffects(ability.getEffects(), null,
                ability.modalEffectAtActivation().decodeModeIndices(xValue).getFirst())
                : ability.getEffects();
    }

    private ValidTargetsResponse computeValidTargetsForAbility(GameData gameData, TargetSource source, Card sourceCard,
                                                               ActivatedAbility ability, UUID controllerId,
                                                               int permanentIndex, List<UUID> alreadySelectedIds,
                                                               Integer xValue) {
        ValidTargetsResponse valid = enumerateTargetsForAbility(gameData, source, sourceCard, ability, controllerId,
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

    private ValidTargetsResponse enumerateTargetsForAbility(GameData gameData, TargetSource source, Card sourceCard,
                                                            ActivatedAbility ability, UUID controllerId,
                                                            int permanentIndex, List<UUID> alreadySelectedIds,
                                                            Integer xValue) {
        List<UUID> validPermanentIds = new ArrayList<>();
        List<UUID> validPlayerIds = new ArrayList<>();
        List<UUID> validGraveyardCardIds = new ArrayList<>();
        List<CardEffect> targetingEffects = source.effects();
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
            Permanent sourcePermanent = abilitySourcePermanentId == null ? null
                    : gameQueryService.findPermanentById(gameData, abilitySourcePermanentId);
            TargetFilter stackFilter =
                    TargetLegalityService.stackTargetFilter(ability.getTargetFilter(), targetingEffects);
            List<UUID> stackIds = gameData.stack.stream().map(com.github.laxika.magicalvibes.model.StackEntry::getTargetableId)
                    .filter(id -> !excludeIds.contains(id))
                    .filter(id -> targetLegalityService.checkSpellTargetOnStack(gameData, id,
                            stackFilter, controllerId, sourcePermanent, xValue, null, ability.getGainLink()).isEmpty()).toList();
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
                boolean opponentSelectionOnly = ability.getOpponentChosenTargetIndex() == 1 && positionIndex == 0;
                for (UUID playerId : gameData.orderedPlayerIds) {
                    if (excludeIds.contains(playerId)) continue;
                    if (opponentSelectionOnly
                            ? matchesPlayerFilter(gameData, positionFilter, playerId, controllerId,
                            abilitySourcePermanentId, null, ability.getGainLink())
                            : isValidPlayerTarget(gameData, source, positionFilter, playerId, controllerId,
                            abilitySourcePermanentId, ability.getGainLink())) {
                        validPlayerIds.add(playerId);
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
                for (UUID playerId : gameData.orderedPlayerIds) {
                    if (excludeIds.contains(playerId)) continue;
                    if (isValidPlayerTarget(gameData, source, anyFilter, playerId, controllerId,
                            abilitySourcePermanentId, ability.getGainLink())) {
                        validPlayerIds.add(playerId);
                    }
                }
                gameData.forEachPermanent((playerId, perm) -> {
                    if (excludeIds.contains(perm.getId())) return;
                    if (isValidAbilityPermanentTarget(gameData, source, ability, perm, positionFilter, targetXValue)) {
                        validPermanentIds.add(perm.getId());
                    }
                });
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
                        || filterAllowsPlayerTargets && !effectsDeclareTarget)) {
                    for (UUID playerId : gameData.orderedPlayerIds) {
                        if (excludeIds.contains(playerId)) continue;
                        if (isValidPlayerTarget(gameData, source, ability.getTargetFilter(), playerId, controllerId,
                                abilitySourcePermanentId, ability.getGainLink())) {
                            validPlayerIds.add(playerId);
                        }
                    }
                }
                gameData.forEachPermanent((playerId, perm) -> {
                    if (excludeIds.contains(perm.getId())) return;
                    if (declared != null && !targetPredicateEvaluationService.matchesPermanent(
                            TargetPredicates.permanents(declared), perm,
                            targetFilterContext(gameData, sourceCard.getId(), controllerId, xValue)
                                    .withGainLink(ability.getGainLink()))) {
                        return;
                    }
                    if (isValidAbilityPermanentTarget(gameData, source, ability, perm, positionFilter, targetXValue)) {
                        validPermanentIds.add(perm.getId());
                    }
                });
            }

            // All-optional slots ("up to one target artifact, up to one target creature, and up to one
            // target land"): any slot may be skipped, so offer every permanent that still fits a free slot.
            if (targetLegalityService.hasAllOptionalTargetSlots(ability, effectiveTargetScalingValue)
                    && ability.getMultiTargetFilters().stream().allMatch(
                    TargetGroupAssignmentService::isPermanentGroupFilter)) {
                List<UUID> selected = alreadySelectedIds != null ? alreadySelectedIds : List.of();
                validPermanentIds.clear();
                gameData.forEachPermanent((playerId, perm) -> {
                    if (excludeIds.contains(perm.getId())) return;
                    List<UUID> trial = new ArrayList<>(selected);
                    trial.add(perm.getId());
                    if (ability.getMultiTargetFilters().stream().anyMatch(slotFilter ->
                            isValidAbilityPermanentTarget(gameData, source, ability, perm, slotFilter, targetXValue))
                            && targetLegalityService.fitsOptionalTargetSlots(
                            gameData, ability, sourceCard, controllerId, trial)) {
                        validPermanentIds.add(perm.getId());
                    }
                });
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
                validPermanentIds.removeIf(id -> !fitsConstraint(gameData, ability.getMultiTargetConstraint(), already, id));
            }
            if (ability.getMultiTargetConstraint() == MultiTargetConstraint.AT_MOST_TWO_CREATURES_AND_TWO_PLAYERS) {
                List<UUID> already = alreadySelectedIds != null ? alreadySelectedIds : List.of();
                validPermanentIds.removeIf(id -> !fitsConstraint(gameData, ability.getMultiTargetConstraint(), already, id));
                validPlayerIds.removeIf(id -> !fitsConstraint(gameData, ability.getMultiTargetConstraint(), already, id));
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
                        && isValidAbilityPermanentTarget(gameData, source, ability, perm, null, targetXValue)) {
                    validPermanentIds.add(perm.getId());
                }
            });
        }

        if (targetsPlayer) {
            for (UUID playerId : gameData.orderedPlayerIds) {
                if (isValidPlayerTarget(gameData, source, ability.getTargetFilter(), playerId, controllerId,
                        abilitySourcePermanentId, ability.getGainLink())
                        && effectsAcceptPlayer(gameData, source, targetingEffects, playerId, targetXValue,
                        ability.getGainLink())) {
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
     * Full permanent-target validation for {@code spell}, a spell being cast — the same logic used by
     * {@link #computeValidTargetsForSpell} (and therefore the frontend UI): whether it may target the permanent at all
     * ({@link TargetabilityService}), the spell's TargetFilter, and the "any target = creature/planeswalker/player"
     * restriction, for the X announced ({@code null}: not known). A spell whose first of several targets has no filter
     * may target what any of its target groups accepts.
     */
    public boolean isValidSpellPermanentTarget(GameData gameData, TargetSource spell, Permanent perm,
                                               Integer xValue) {
        return fitsSpell(gameData, spell, perm, spell.card().getMaxTargets() > 1,
                spell.card().getCastingCostsAndSpellEffects(), xValue, null, false);
    }

    /**
     * Whether {@code perm} is a legal target of the spell, before it is known for which of its target groups. Several
     * groups without a filter for the first are judged one by one, each by its own text, and with
     * {@code upToFirstRequired} only as far as the first that must have a target: a legal target for a later one doesn't
     * make the spell castable.
     */
    private boolean fitsSpell(GameData gameData, TargetSource spell, Permanent perm, boolean isMultiTarget,
                              List<CardEffect> spellEffects, Integer xValue, Boolean kicked,
                              boolean upToFirstRequired) {
        Card card = spell.card();
        TargetFilter cardFilter = card.getTargetFilter(Boolean.TRUE.equals(kicked));
        if (!isMultiTarget || card.getTargetGroups().isEmpty() || cardFilter != null) {
            return isValidPermanentTarget(gameData, spell, perm, isMultiTarget, isMultiTarget ? cardFilter : null,
                    spellEffects, xValue, kicked);
        }
        for (TargetGroup group : card.getTargetGroups()) {
            if (isValidPermanentTarget(gameData, spell, perm, true, group.getFilter(Boolean.TRUE.equals(kicked)),
                    slotEffects(card, group, kicked, spellEffects), xValue, kicked)) {
                return true;
            }
            if (upToFirstRequired && group.getMinTargets() > 0) {
                return false;
            }
        }
        return false;
    }

    /** The target group the target at {@code position} of all the spell's belongs to, or {@code null}. */
    private static TargetGroup groupAtPosition(Card card, int position, boolean kicked) {
        int end = 0;
        for (TargetGroup group : card.getTargetGroups()) {
            end += kicked ? group.getKickedMaxTargets() : group.getMaxTargets();
            if (position < end) {
                return group;
            }
        }
        return null;
    }

    /**
     * What says which targets {@code group} takes when it has no filter: the effects that use its targets, and all of
     * {@code spellEffects} for one no effect is bound to.
     */
    private static List<CardEffect> slotEffects(Card card, TargetGroup group, Boolean kicked,
                                                List<CardEffect> spellEffects) {
        List<CardEffect> bound = group == null ? List.of() : card.effectsBoundToTargetGroup(group.getIndex());
        if (bound.isEmpty()) {
            return spellEffects;
        }
        return kicked == null ? bound : EffectResolution.resolveEffects(bound, kicked, null);
    }

    /**
     * Validates a permanent as a target for a specific position in a multi-target spell.
     * Uses the given positionFilter instead of the card's global targetFilter, so each
     * target group's filter is checked independently, for the X announced ({@code null}: not known).
     * {@code positionEffects}, the effects that use the target, say what a position without a filter takes.
     */
    public boolean isValidMultiTargetPermanent(GameData gameData, TargetSource spell, Permanent perm,
                                               TargetFilter positionFilter, List<CardEffect> positionEffects,
                                               Integer xValue) {
        return isValidPermanentTarget(gameData, spell, perm, spell.card().getMaxTargets() > 1, positionFilter,
                positionEffects, xValue, null);
    }

    /** As {@link #isValidMultiTargetPermanent}, for a player. */
    public boolean isValidMultiTargetPlayer(GameData gameData, TargetSource spell, UUID playerId,
                                            TargetFilter positionFilter) {
        return isValidPlayerTarget(gameData, spell, positionFilter, playerId, spell.controllerId(), null, null);
    }

    private boolean isValidPermanentTarget(GameData gameData, TargetSource spell, Permanent perm,
                                           boolean isMultiTarget, TargetFilter positionFilter,
                                           List<CardEffect> spellEffects, Integer xValue, Boolean kicked) {
        if (hasTeamworkCost(spell.card())
                && hasAvailableTeamworkPayment(gameData, spell.card(), spell.controllerId())) {
            return isValidPermanentTarget(gameData, spell, perm, isMultiTarget, positionFilter,
                    spellEffects, xValue, kicked, false)
                    || isValidPermanentTarget(gameData, spell, perm, isMultiTarget, positionFilter,
                    spellEffects, xValue, kicked, true);
        }
        return isValidPermanentTarget(gameData, spell, perm, isMultiTarget, positionFilter,
                spellEffects, xValue, kicked, false);
    }

    private boolean isValidPermanentTarget(GameData gameData, TargetSource spell, Permanent perm,
                                           boolean isMultiTarget, TargetFilter positionFilter,
                                           List<CardEffect> spellEffects, Integer xValue, Boolean kicked,
                                           boolean teamworkCostPaid) {
        Card card = spell.card();
        UUID controllerId = spell.controllerId();
        TargetFilter cardFilter = card.getTargetFilter(Boolean.TRUE.equals(kicked));
        if (isMultiTarget && positionFilter == null
                && cardFilter == card.getDeclaredTargetFilter(Boolean.TRUE.equals(kicked))) {
            // The first target group's own filter says nothing about another group.
            cardFilter = null;
        }
        // A position's filter takes the place of the card's own, each target group having its own type restriction.
        if (targetabilityService.reason(gameData, perm, spell).isPresent()
                || !passesSpellFilter(gameData, spell, perm, positionFilter != null ? positionFilter : cardFilter,
                xValue, kicked, teamworkCostPaid)) {
            return false;
        }

        // An unfiltered slot is restricted by what the effects using it declare: "any target" (CR 115.4: a creature,
        // player, planeswalker or battle) is one such declaration, evaluated layer-aware through the shared predicate
        // hierarchy (CR 613.1d), and "target player" takes no permanent at all.
        if (cardFilter == null && positionFilter == null) {
            PermanentPredicate declared =
                    EffectResolution.declaredPermanentRestriction(spellEffects).orElse(null);
            if (declared != null) {
                if (!targetPredicateEvaluationService.matchesPermanent(TargetPredicates.permanents(declared),
                        perm, targetFilterContext(gameData, card.getId(), controllerId, xValue))) {
                    return false;
                }
            } else if (isMultiTarget && spellEffects.stream()
                    .noneMatch(effect -> effect.targetSpec().admits(TargetPredicate.Kind.PERMANENT))) {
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

    private boolean passesSpellFilter(GameData gameData, TargetSource spell, Permanent perm, TargetFilter filter,
                                      Integer xValue, Boolean kicked, boolean teamworkCostPaid) {
        return passesTargetFilter(gameData, targetFilterForKickedCast(filter, kicked, teamworkCostPaid), perm,
                spell.card().getId(), spell.controllerId(), xValue, null);
    }

    /**
     * Those of {@code candidates}, players an ability may target, that its {@code targetFilter} accepts, read from the
     * side of {@code chooserId}, who chooses its targets. {@code triggeringPlayerId} is the player its trigger event was
     * about, which "another target player" ({@code PlayerOtherThanTriggeringPlayerPredicate}) excludes.
     */
    public List<UUID> playersMatchingFilter(GameData gameData, TargetFilter targetFilter, List<UUID> candidates,
                                            UUID chooserId, UUID sourcePermanentId, UUID triggeringPlayerId) {
        return candidates.stream().filter(playerId -> matchesPlayerFilter(gameData, targetFilter, playerId, chooserId,
                sourcePermanentId, triggeringPlayerId, null)).toList();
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

    /**
     * Whether {@code source} may target the player and its filter accepts them. {@code sourcePermanentId} is the permanent
     * an ability comes from, needed by source-relative player predicates ("dealt damage by this creature this turn"), and
     * {@code gainLink} the link of an ability the source gained ({@code null}: one of its own or a spell), whose player
     * filter reads "the chosen player" chosen for that ability's linked abilities (CR 607.5a).
     */
    private boolean isValidPlayerTarget(GameData gameData, TargetSource source, TargetFilter targetFilter, UUID playerId,
                                        UUID controllerId, UUID sourcePermanentId, String gainLink) {
        return (targetFilter == null || targetFilterAllowsPlayer(targetFilter))
                && targetabilityService.playerReason(gameData, playerId, source).isEmpty()
                && matchesPlayerFilter(gameData, targetFilter, playerId, controllerId, sourcePermanentId, null, gainLink);
    }

    /**
     * Whether the {@code effects} that can target a player accept this one as the single target of {@code source}. An
     * effect may narrow which players it targets where no target filter says so ("target opponent or planeswalker"), and
     * the cast or activation refuses those it doesn't accept (CR 601.2c, 602.2b).
     */
    private boolean effectsAcceptPlayer(GameData gameData, TargetSource source, List<CardEffect> effects,
                                        UUID playerId, Integer xValue, String gainLink) {
        List<CardEffect> playerEffects = EffectResolution.expandConditionalTargetingEffects(effects).stream()
                .filter(effect -> effect.targetSpec().admits(TargetPredicate.Kind.PLAYER))
                .toList();
        return targetValidationService.checkEffectTargets(playerEffects,
                new TargetValidationContext(gameData, playerId, null, source.card(), xValue != null ? xValue : 0,
                        source.controllerId(), null, false,
                        source.permanent() == null ? null : source.permanent().getId(), null)
                        .withGainLink(gainLink)).isEmpty();
    }

    /**
     * Whether the filter accepts the player, without asking whether they may be targeted: enough for the opponent an
     * ability has choose its target (Preacher), since that opponent is picked, not targeted (CR 115.1).
     */
    private boolean matchesPlayerFilter(GameData gameData, TargetFilter targetFilter, UUID playerId, UUID controllerId,
                                        UUID sourcePermanentId, UUID triggeringPlayerId, String gainLink) {
        PlayerPredicate predicate = switch (targetFilter) {
            case PlayerPredicateTargetFilter playerFilter -> playerFilter.predicate();
            case AnyTargetPredicateTargetFilter anyFilter -> anyFilter.playerPredicate();
            case null, default -> null;
        };
        return predicate == null || targetLegalityService.matchesPlayerPredicate(gameData, controllerId, playerId,
                predicate, sourcePermanentId, triggeringPlayerId, gainLink);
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

    /** Whether {@code source}, an ability with at most one target filter, could target the permanent. */
    public boolean isValidAbilityPermanentTarget(GameData gameData, TargetSource source, Permanent target) {
        TargetFilter filter = source.filters().isEmpty() ? null : source.filters().getFirst();
        return isValidAbilityPermanentTarget(gameData, source,
                new ActivatedAbility(false, null, source.effects(), "", filter), target, null, null);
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

    private boolean isValidAbilityPermanentTarget(GameData gameData, TargetSource source, ActivatedAbility ability,
                                                  Permanent perm, TargetFilter positionFilter, Integer xValue) {
        Card sourceCard = source.card();
        UUID controllerId = source.controllerId();
        if (targetabilityService.reason(gameData, perm, source).isPresent()
                || !passesTargetFilter(gameData, ability.getTargetFilter(), perm, sourceCard.getId(), controllerId, xValue,
                ability.getGainLink())
                || !passesTargetFilter(gameData, positionFilter, perm, sourceCard.getId(), controllerId, xValue,
                ability.getGainLink())) {
            return false;
        }

        // Per-effect declarative TargetSpec + @ValidatesTarget checks — the same validation
        // activation runs (TargetLegalityService.checkActivatedAbilityTargeting). Running them
        // here keeps UI/AI enumeration from offering a permanent that activation would reject:
        // without it an "any target" ability (Rod of Ruin) enumerated every permanent, so the
        // frontend highlighted artifacts and lands and the MCTS simulator searched an illegal
        // activation. Scoped to the single-target case, mirroring the spell path; multi-target
        // ability positions are governed by their per-position TargetFilter.
        if (!ability.isMultiTarget()
                && targetValidationService.checkEffectTargets(ability.getEffects(),
                        new TargetValidationContext(gameData, perm.getId(), null, sourceCard,
                                xValue != null ? xValue : 0, controllerId, null, false,
                                source.permanent() == null ? null : source.permanent().getId(), null)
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
                spellEffects, card.getOwnEntryEffectsSureToTrigger(),
                card.isAuraThatRequiresAttachment(), card.isEnchantPlayer());
        boolean isMultiTarget = card.getMaxTargets() > 1;
        TargetSource source = targetabilityService.spell(gameData, card, controllerId);
        boolean hasValidPermanentTargetSet = card.getMultiTargetConstraint()
                == MultiTargetConstraint.BLOCKED_BY_FIRST_TARGET
                ? hasValidBlockedByFirstTargetSet(gameData, card, controllerId, maxXValue, kicked)
                : anyAnnounceableXHasPermanentTarget(gameData, source, isMultiTarget, maxXValue,
                        requiredTargetEffects, kicked);

        if (allowedTargets.contains(TargetType.PERMANENT)
                && hasValidPermanentTargetSet) {
            return true;
        }

        if (allowedTargets.contains(TargetType.PLAYER)) {
            if (!isMultiTarget) {
                TargetFilter playerFilter = card.getTargetFilter(Boolean.TRUE.equals(kicked));
                if (gameData.playerIds.stream().anyMatch(playerId ->
                        isValidPlayerTarget(gameData, source, playerFilter, playerId, controllerId, null, null)
                                && effectsAcceptPlayer(gameData, source, spellEffects, playerId, maxXValue, null))) {
                    return true;
                }
            } else {
                int position = 0;
                for (TargetGroup group : card.getTargetGroups()) {
                    if (card.doesPositionAllowPlayerTargets(position, Boolean.TRUE.equals(kicked))
                            && hasValidPlayerTarget(gameData, source, group.getFilter(Boolean.TRUE.equals(kicked)),
                            controllerId)) {
                        return true;
                    }
                    if (group.getMinTargets() > 0) {
                        // Without a target for this group no player chosen for a later one makes the spell castable.
                        break;
                    }
                    position += group.getMaxTargets();
                }
            }
        }

        if (allowedTargets.contains(TargetType.SPELL_ON_STACK)) {
            if (gameData.stack.stream().anyMatch(entry -> targetLegalityService.checkSpellTargetOnStack(
                    gameData, entry.getTargetableId(), TargetLegalityService.stackTargetFilter(
                            card.getTargetFilter(Boolean.TRUE.equals(kicked)), spellEffects), controllerId,
                    null, maxXValue, kicked).isEmpty())) return true;
        }

        if (allowedTargets.contains(TargetType.GRAVEYARD) || allowedTargets.contains(TargetType.EXILE)) {
            for (int x = maxXValue == null ? 0 : maxXValue; x >= 0; x--) {
                ValidTargetsResponse validTargets = computeValidTargetsForSpell(
                        gameData, card, controllerId, List.of(), maxXValue == null ? null : x, kicked);
                if (!validTargets.validGraveyardCardIds().isEmpty() || !validTargets.validExiledCardIds().isEmpty()) {
                    return true;
                }
            }
        }

        return false;
    }

    private boolean hasValidPlayerTarget(GameData gameData, TargetSource source, TargetFilter filter,
                                         UUID controllerId) {
        return gameData.playerIds.stream().anyMatch(playerId -> isValidPlayerTarget(gameData, source, filter, playerId,
                controllerId, null, null));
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
    private boolean anyAnnounceableXHasPermanentTarget(GameData gameData, TargetSource source,
                                                       boolean isMultiTarget, Integer maxXValue,
                                                       List<CardEffect> spellEffects, Boolean kicked) {
        for (int x = maxXValue == null ? 0 : maxXValue; x >= 0; x--) {
            Integer xValue = maxXValue == null ? null : x;
            for (List<Permanent> battlefield : gameData.playerBattlefields.values()) {
                for (Permanent perm : battlefield) {
                    if (fitsSpell(gameData, source, perm, isMultiTarget, spellEffects, xValue, kicked, true)) {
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
                        && !fitsConstraint(gameData, MultiTargetConstraint.AT_MOST_ONE_INSTANT_AND_ONE_SORCERY, excludeIds, c.getId())) {
                    continue;
                }
                if (constraint == MultiTargetConstraint.AT_MOST_ONE_CREATURE_AND_ONE_LAND
                        && !fitsConstraint(gameData, MultiTargetConstraint.AT_MOST_ONE_CREATURE_AND_ONE_LAND, excludeIds, c.getId())) {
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

    /** Whether {@code candidateId} may join the targets {@code chosen} so far under {@code constraint}. */
    private boolean fitsConstraint(GameData gameData, MultiTargetConstraint constraint, Collection<UUID> chosen,
                                   UUID candidateId) {
        List<UUID> trial = new ArrayList<>(chosen);
        trial.add(candidateId);
        return targetLegalityService.checkMultiTargetConstraint(gameData, constraint, trial).isEmpty();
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
                                && CombatHistory.putIntoGraveyard(gameData.turnHistory(), playerId, c.getId())) {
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
        if (effect instanceof IndependentlyTargetedGraveyardCardsEffect e) {
            return e.targetFilters().stream().anyMatch(filter -> predicateEvaluationService
                    .matchesCardPredicateForAbility(c, filter, sourceCardId, gameData, cardOwnerId, xValue, gainLink));
        } else if (effect instanceof GrantTargetCreatureCardGraveyardCastAndCopyActivatedAbilitiesEffect) {
            return gameQueryService.cardHasType(c, CardType.CREATURE, gameData);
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
     * Whether the filter accepts the permanent; a {@code null} one accepts any. An X-dependent filter (Killing Glare's
     * "creature with power X or less") reads {@code xValue}, 0 for {@code null}, and a filter of an ability the source
     * gained through {@code gainLink} ({@code null}: one of its own or a spell) the choices made for that ability's linked
     * abilities (CR 607.5a).
     */
    private boolean passesTargetFilter(GameData gameData, TargetFilter filter, Permanent perm, UUID sourceCardId,
                                       UUID controllerId, Integer xValue, String gainLink) {
        return filter == null || predicateEvaluationService.checkTargetFilter(filter, perm,
                targetFilterContext(gameData, sourceCardId, controllerId, xValue).withGainLink(gainLink)).isEmpty();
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

    /** Whether {@code card} has a teamwork cost {@code controllerId}'s untapped creatures have the power to pay. */
    public boolean hasAvailableTeamworkPayment(GameData gameData, Card card, UUID controllerId) {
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
