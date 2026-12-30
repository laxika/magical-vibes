package com.github.laxika.magicalvibes.service.ability;

import com.github.laxika.magicalvibes.model.effect.CardSubject;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationRequest;
import com.github.laxika.magicalvibes.model.ActivationSource;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.EffectResolution;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.ExileSelfFromGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.GrantLandwalkOfSacrificedLandToTargetEffect;
import com.github.laxika.magicalvibes.model.effect.HandCardCost;
import com.github.laxika.magicalvibes.model.effect.TapMultiplePermanentsCost;
import com.github.laxika.magicalvibes.model.effect.TargetCardGroupEffect;
import com.github.laxika.magicalvibes.model.effect.TargetPredicate;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.GraveyardCardPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.TargetFilter;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.target.TargetGroupAssignmentService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Builds the stack object an activated ability becomes (CR 602.2a): an object that isn't a card, controlled by the
 * player who activated it, with the text of the ability, its effects being the ability's effects other than its costs.
 * An ability of a card that isn't a permanent records the zone its source was activated from
 * ({@link StackEntry#getSourceZone()}); an ability of a permanent ({@link #forPermanent}) records what paying its costs
 * left for its effects to read.
 */
@Component
public class AbilityStackEntryFactory {

    private final GameQueryService gameQueryService;
    private final TargetGroupAssignmentService targetGroupAssignmentService;

    public AbilityStackEntryFactory(@Lazy GameQueryService gameQueryService,
                                    @Lazy TargetGroupAssignmentService targetGroupAssignmentService) {
        this.gameQueryService = gameQueryService;
        this.targetGroupAssignmentService = targetGroupAssignmentService;
    }

    /** The effects {@code ability} has once its costs are paid: every effect that isn't a cost. */
    static List<CardEffect> resolutionEffects(ActivatedAbility ability) {
        return ability.getEffects().stream()
                .filter(effect -> !(effect instanceof CostEffect))
                .toList();
    }

    /**
     * The stack entry of {@code ability} of the resolved {@code source}, activated by {@code controllerId} as
     * {@code request} asks with the X {@code xValue}, resolving {@code effects}. An ability of a spell targets that
     * spell (the spell is the object its effects change). An ability of a card in a graveyard, in exile or in the
     * command zone, or of an emblem (named by the card that made it), has its targets as announced: a group of
     * permanents or players, the cards in graveyards it targets, a spell, or one permanent or player; a card in a graveyard or in exile is kept in that stay, for its effects to
     * find it (CR 400.7). An ability of a card in a hand has its targets as announced too, except a cycling ability
     * whose targets belong to its "when you cycle" trigger.
     */
    StackEntry create(GameData gameData, ActivationSources.ResolvedSource source, UUID controllerId,
                             ActivatedAbility ability, List<CardEffect> effects, ActivationRequest request,
                             int xValue) {
        Card card = source.card();
        StackEntry entry = switch (source.source()) {
            case ActivationSource.InGraveyard ignored ->
                    graveyardEntry(gameData, card, controllerId, ability, effects, request, xValue);
            case ActivationSource.InExile ignored -> {
                StackEntry exileEntry = cardEntry(gameData, card, controllerId, ability, effects, request, xValue);
                exileEntry.setSourceExileEntryVersion(
                        gameData.exileEntryVersionsOf(List.of(card.getId())).get(card.getId()));
                yield exileEntry;
            }
            case ActivationSource.InCommandZone ignored ->
                    cardEntry(gameData, card, controllerId, ability, effects, request, xValue);
            case ActivationSource.OfEmblem ignored ->
                    cardEntry(gameData, card, controllerId, ability, effects, request, xValue);
            case ActivationSource.OnStack ignored -> {
                StackEntry abilityEntry = entry(card, controllerId, card.getName() + "'s ability", effects,
                        card.getId(), Zone.STACK);
                abilityEntry.setActivePlayerId(gameData.activePlayerId);
                abilityEntry.setSourceStackCardId(card.getId());
                abilityEntry.setTargetFilter(ability.getTargetFilter());
                yield abilityEntry;
            }
            case ActivationSource.InHand ignored -> handEntry(gameData, card, controllerId, ability, effects, request,
                    xValue);
            case ActivationSource.InLibrary ignored -> entry(card, controllerId,
                    card.getName() + "'s library ninjutsu ability", effects, null, null);
            default -> throw new IllegalStateException(
                    "Abilities activated from " + source.zone() + " take their own route");
        };
        entry.setSourceZone(source.zone());
        return entry;
    }

    private static StackEntry graveyardEntry(GameData gameData, Card card, UUID controllerId,
                                             ActivatedAbility ability, List<CardEffect> effects,
                                             ActivationRequest request, int xValue) {
        StackEntry entry = cardEntry(gameData, card, controllerId, ability, effects, request, xValue);
        entry.setTriggeringCardId(card.getId());
        entry.setTriggeringCardGraveyardEntryVersion(gameData.graveyardEntryVersion(card.getId()));
        entry.setSourceGraveyardEntryVersion(gameData.graveyardEntryVersion(card.getId()));
        if (ability.getEffects().stream().anyMatch(ExileSelfFromGraveyardCost.class::isInstance)
                && gameData.findExiledCard(card.getId()) != null) {
            // "Shuffle it into its owner's library" finds the card its cost exiled, in that stay (CR 400.7j).
            entry.setSourceExileEntryVersion(gameData.exileEntryVersionsOf(List.of(card.getId())).get(card.getId()));
        }
        return entry;
    }

    /**
     * The entry of {@code ability} of {@code card}, a card that isn't a permanent, with the targets {@code request}
     * announces: a group of permanents or players, the cards in graveyards it targets, a spell, or one permanent or
     * player.
     */
    private static StackEntry cardEntry(GameData gameData, Card card, UUID controllerId, ActivatedAbility ability,
                                        List<CardEffect> effects, ActivationRequest request, int xValue) {
        String description = card.getName() + "'s ability";
        List<CardEffect> entryEffects = new ArrayList<>(effects);
        boolean targetGroup = announcesTargetGroup(ability);
        List<UUID> graveyardTargetIds = targetGroup || request.targetZone() != Zone.GRAVEYARD
                ? List.of() : request.targetIds();
        StackEntry entry;
        if (targetGroup) {
            entry = StackEntry.builder(StackEntryType.ACTIVATED_ABILITY, card, controllerId, description, entryEffects)
                    .xValue(xValue).targetId(request.targetId()).targetIds(new ArrayList<>(request.targetIds()))
                    .build();
        } else if (!graveyardTargetIds.isEmpty()) {
            // Graveyard-card targets fizzle one by one, as the graveyard handlers find them (CR 608.2b).
            entry = StackEntry.builder(StackEntryType.ACTIVATED_ABILITY, card, controllerId, description, entryEffects)
                    .xValue(xValue).targetId(request.targetId()).targetZone(Zone.GRAVEYARD)
                    .targetCardIds(new ArrayList<>(graveyardTargetIds)).build();
        } else if (ability.targetsSpellOnStack(null)) {
            entry = StackEntry.builder(StackEntryType.ACTIVATED_ABILITY, card, controllerId, description, entryEffects)
                    .xValue(xValue).targetId(request.targetId()).targetZone(Zone.STACK).build();
        } else {
            entry = StackEntry.builder(StackEntryType.ACTIVATED_ABILITY, card, controllerId, description, entryEffects)
                    .xValue(xValue).targetId(request.targetId()).build();
        }
        entry.setTargetFilter(ability.getTargetFilter());
        if (targetGroup) {
            configureTargets(entry, ability, request.targetIds());
        }
        return entry;
    }

    private static StackEntry handEntry(GameData gameData, Card card, UUID controllerId, ActivatedAbility ability,
                                        List<CardEffect> effects, ActivationRequest request, int xValue) {
        if (ability.isNinjutsuAbility()) {
            StackEntry ninjutsu = entry(card, controllerId, card.getName() + "'s ninjutsu ability", effects, null, null);
            ninjutsu.setSourceHandEntryVersion(gameData.handEntryVersions.getOrDefault(card.getId(), 0L));
            return ninjutsu;
        }
        String description = card.getName() + "'s ability";
        StackEntry entry;
        if (request.targetZone() == Zone.GRAVEYARD) {
            entry = StackEntry.builder(StackEntryType.ACTIVATED_ABILITY, card, controllerId, description,
                    new ArrayList<>(effects))
                    .xValue(xValue).targetZone(Zone.GRAVEYARD).targetCardIds(new ArrayList<>(request.targetIds()))
                    .build();
        } else {
            // A cycling ability's announced targets are its "when you cycle" trigger's (LibraryEvent.Cycled).
            boolean ownTargets = !ability.isCyclingTriggerTargets();
            List<UUID> targetIds = ownTargets && !request.targetIds().isEmpty() ? request.targetIds() : null;
            entry = StackEntry.builder(StackEntryType.ACTIVATED_ABILITY, card, controllerId, description,
                    new ArrayList<>(effects))
                    .xValue(xValue).targetId(ownTargets ? request.targetId() : null)
                    .targetZone(ability.isNeedsSpellTarget() ? Zone.STACK : null)
                    .targetIds(targetIds != null ? new ArrayList<>(targetIds) : List.of()).build();
            if (ownTargets) {
                configureTargets(entry, ability, targetIds);
            }
        }
        entry.setCyclingAbility(ability.isCyclingAbility());
        if (ability.isSourceStaysInHand()) {
            entry.setSourceHandEntryVersion(gameData.handEntryVersions.getOrDefault(card.getId(), 0L));
        }
        return entry;
    }

    /**
     * Whether {@code ability}, activated from a graveyard, announces a group of permanents or players as its targets
     * (Soul of Shandalar) rather than cards in graveyards or a single target: its targets are then the request's
     * {@link ActivationRequest#targetIds()}, as a permanent's would be.
     */
    static boolean announcesTargetGroup(ActivatedAbility ability) {
        return !targetsGraveyardCards(ability)
                && (ability.isMultiTarget() || ability.isXScaledTargets() || ability.getMaxTargets() > 1);
    }

    /** Whether {@code ability} has target groups of cards in graveyards, none of them in a target player's. */
    static boolean hasGraveyardTargetGroups(ActivatedAbility ability) {
        List<CardSubject.TargetGraveyardCards> groups = EffectResolution.graveyardTargets(ability.getEffects());
        return !groups.isEmpty() && groups.stream().noneMatch(CardSubject.TargetGraveyardCards::ofTargetPlayer);
    }

    /** Whether {@code ability} targets cards in graveyards rather than a player's whole graveyard. */
    static boolean targetsGraveyardCards(ActivatedAbility ability) {
        return hasGraveyardTargetGroups(ability) || ability.getEffects().stream()
                        .anyMatch(effect -> effect.targetSpec().admits(TargetPredicate.Kind.GRAVEYARD_CARD));
    }

    private static StackEntry entry(Card card, UUID controllerId, String description, List<CardEffect> effects,
                                    UUID targetId, Zone targetZone) {
        return StackEntry.builder(StackEntryType.ACTIVATED_ABILITY, card, controllerId, description, effects)
                .targetId(targetId).targetZone(targetZone).build();
    }

    /**
     * Gives {@code entry} the target filters of {@code ability}: its one filter, one per target of
     * {@code targetIds} when it has several (the filter at the target's position, else its one filter), and its
     * constraint across them.
     */
    static void configureTargets(StackEntry entry, ActivatedAbility ability, List<UUID> targetIds) {
        entry.setTargetFilter(ability.getTargetFilter());
        if (targetIds != null && !ability.getMultiTargetFilters().isEmpty()) {
            List<TargetFilter> targetFilters = new ArrayList<>(targetIds.size());
            for (int i = 0; i < targetIds.size(); i++) {
                targetFilters.add(i < ability.getMultiTargetFilters().size()
                        ? ability.getMultiTargetFilters().get(i)
                        : ability.getTargetFilter());
            }
            entry.setTargetFilters(targetFilters);
        }
        entry.setMultiTargetConstraint(ability.getMultiTargetConstraint());
        entry.setSharedTargetsAllowed(ability.isAllowSharedTargets());
    }

    /**
     * What the paid activation of an ability of a permanent gives its stack entry.
     *
     * @param permanent              the permanent whose ability it is, as it is now (it may have left paying a cost)
     * @param controllerId           the player who activated it
     * @param sourceControllerId     the permanent's controller as the activation began, or {@code null} for a stand-in
     *                               that isn't on the battlefield
     * @param ability                the ability activated
     * @param effects                its effects once its costs are paid, runtime values baked in
     * @param xValue                 its X
     * @param targetId               its one target, or the first battlefield target of a mixed group
     * @param targetZone             the zone its targets were announced in ({@code null} for the battlefield)
     * @param targetIds              its group of targets
     * @param damageAssignments      the damage it divides among its targets
     * @param nonTargeting           whether it chose graveyard cards through a targetless effect and is still checked
     *                               as a targeting ability's (CR 608.2b)
     * @param chosenCostPermanentIds the permanents its costs chose that its effects read ("the creature tapped this way")
     * @param sacrificedSourceSnapshot the permanent as its sacrifice-self cost sacrificed it, or {@code null}
     * @param sacrificedAttachedEquipmentIds the Equipment attached to the sacrificed source
     * @param sacrificedCardIds      the cards of every permanent its costs sacrificed
     * @param discardedCardSnapshot  the card a random discard cost discarded, or {@code null}
     * @param exiledCostCardSnapshot the card a cost exiled or moved out of exile, or {@code null}
     * @param exiledCardIds          the cards its graveyard-exile cost exiled that its effects read
     * @param damageSourceCard       the card that is the source of its damage when it isn't the permanent (the
     *                               sacrificed or unattached Equipment), or {@code null}
     */
    record PermanentActivation(Permanent permanent, UUID controllerId, UUID sourceControllerId,
                               ActivatedAbility ability, List<CardEffect> effects, int xValue, UUID targetId,
                               Zone targetZone, List<UUID> targetIds, Map<UUID, Integer> damageAssignments,
                               boolean nonTargeting, List<UUID> chosenCostPermanentIds,
                               Permanent sacrificedSourceSnapshot, List<UUID> sacrificedAttachedEquipmentIds,
                               List<UUID> sacrificedCardIds, Card discardedCardSnapshot,
                               Card exiledCostCardSnapshot, List<UUID> exiledCardIds, Card damageSourceCard) {
    }

    /**
     * The stack entry of the paid activation of an ability of a permanent: its targets as announced, a group of
     * battlefield and graveyard targets split by the slot each fills, each target's slot filter kept for the check on
     * resolution (CR 608.2b); the source as it last existed (CR 608.2h) and what paying its costs left for its effects
     * (the permanents chosen, sacrificed, discarded or exiled, the mana spent, the loyalty removed).
     */
    StackEntry forPermanent(GameData gameData, PermanentActivation activation) {
        Permanent permanent = activation.permanent();
        ActivatedAbility ability = activation.ability();
        UUID targetId = activation.targetId();
        Zone targetZone = activation.targetZone();
        if (ability.targetsSpellOnStack(targetZone)) {
            targetZone = Zone.STACK;
        }
        if (targetZone == Zone.BATTLEFIELD) {
            targetZone = null;
        }
        List<UUID> targetIds = activation.targetIds() != null ? activation.targetIds() : List.of();
        // The ability keeps the text it was activated with, whatever happens to its source (CR 602.2a, 113.7a).
        TargetFilter targetFilter = ability.getTargetFilter();
        List<TargetFilter> slotFilters = ability.getMultiTargetFilters();
        boolean mixedBattlefieldAndGraveyardTargets = targetZone == null && targetId == null && !targetIds.isEmpty()
                && slotFilters.stream().anyMatch(GraveyardCardPredicateTargetFilter.class::isInstance);
        // Graveyard-card targets are target card ids, for the graveyard handlers to find and fizzle one by one.
        List<UUID> targetCardIds;
        List<UUID> permanentTargetIds;
        List<TargetFilter> mixedPermanentSlotFilters = new ArrayList<>();
        if (mixedBattlefieldAndGraveyardTargets) {
            List<UUID> graveyardTargetIds = new ArrayList<>();
            List<UUID> battlefieldTargetIds = new ArrayList<>();
            for (int i = 0; i < targetIds.size(); i++) {
                if (i < slotFilters.size() && slotFilters.get(i) instanceof GraveyardCardPredicateTargetFilter) {
                    graveyardTargetIds.add(targetIds.get(i));
                } else {
                    battlefieldTargetIds.add(targetIds.get(i));
                    mixedPermanentSlotFilters.add(i < slotFilters.size() ? slotFilters.get(i) : targetFilter);
                }
            }
            if (!battlefieldTargetIds.isEmpty()) {
                targetId = battlefieldTargetIds.removeFirst();
            }
            targetCardIds = graveyardTargetIds;
            permanentTargetIds = battlefieldTargetIds;
        } else {
            boolean graveyardTargets = targetZone == Zone.GRAVEYARD && !targetIds.isEmpty();
            targetCardIds = graveyardTargets ? targetIds : List.of();
            permanentTargetIds = graveyardTargets ? List.of() : targetIds;
        }
        Map<UUID, Integer> damageAssignments = activation.damageAssignments() != null
                ? activation.damageAssignments() : Map.of();
        StackEntry entry = StackEntry.builder(StackEntryType.ACTIVATED_ABILITY, permanent.getCard(),
                activation.controllerId(), FaceDownVisibility.ref(gameData, permanent).renderPublic() + "'s ability",
                activation.effects())
                .xValue(activation.xValue()).targetId(targetId).sourcePermanentId(permanent.getId())
                .damageAssignments(damageAssignments).targetZone(targetZone).targetCardIds(targetCardIds)
                .targetIds(permanentTargetIds).build();
        entry.setActivePlayerId(gameData.activePlayerId);
        entry.setLoyaltyAbility(ability.getLoyaltyCost() != null);
        // "Heliod's Punishment" in an ability the Aura grants: an unbound Subjects.granter() anywhere in the ability,
        // an effect's "if" included, names the permanent that granted it as it was activated.
        entry.setGrantingPermanentId(ability.getGrantSourcePermanentId());
        entry.setGainLink(ability.getGainLink());
        entry.setTargetFilter(targetFilter);
        if (mixedBattlefieldAndGraveyardTargets) {
            // The first battlefield target rides as the primary target, so its own slot filter is rechecked on
            // resolution (CR 608.2b); the remaining ones follow in their slot order.
            if (!mixedPermanentSlotFilters.isEmpty()) {
                entry.setTargetFilter(mixedPermanentSlotFilters.getFirst());
                entry.setTargetFilters(new ArrayList<>(
                        mixedPermanentSlotFilters.subList(1, mixedPermanentSlotFilters.size())));
            }
        } else if (!slotFilters.isEmpty()) {
            entry.setTargetFilters(slotFiltersForTargets(gameData, activation.controllerId(), permanent, ability,
                    slotFilters, targetFilter, permanentTargetIds, activation.xValue()));
        }
        entry.setMultiTargetConstraint(ability.getMultiTargetConstraint());
        entry.setSharedTargetsAllowed(ability.isAllowSharedTargets());
        entry.setTargetCardIdsByEffect(targetCardIdsByEffect(ability, activation.effects(), targetIds, targetZone));
        entry.setSourcePermanentSnapshot(sourceAsItLastExisted(gameData, permanent, targetId));
        entry.setSourcePermanentControllerId(activation.sourceControllerId());
        if (permanent.getAttachedTo() != null) {
            Permanent attached = gameQueryService.findPermanentById(gameData, permanent.getAttachedTo());
            if (attached != null) {
                entry.setAttachedPermanentSnapshot(new Permanent(attached));
            }
        }
        recordCostResults(gameData, entry, activation);
        if (activation.nonTargeting() || ability.getTargetFilter() == null && slotFilters.isEmpty()
                && damageAssignments.isEmpty() && targetCardIds.isEmpty()
                && activation.effects().stream().noneMatch(effect -> effect.targetSpec().declaredTarget() != null)) {
            entry.setNonTargeting(true);
        }
        if (activation.damageSourceCard() != null) {
            entry.setDamageSourceCard(activation.damageSourceCard());
        }
        return entry;
    }

    /**
     * Records on {@code entry} what paying the costs of {@code activation} left for its effects to read: the
     * permanents its costs chose and their snapshots, the sacrificed, discarded and exiled cards, the mana and
     * Treasure mana spent on it and the loyalty it removed.
     */
    private void recordCostResults(GameData gameData, StackEntry entry, PermanentActivation activation) {
        Permanent permanent = activation.permanent();
        ActivatedAbility ability = activation.ability();
        UUID cardId = permanent.getCard().getId();
        List<UUID> chosenIds = activation.chosenCostPermanentIds() == null
                ? List.of() : List.copyOf(activation.chosenCostPermanentIds());
        entry.setChosenCostPermanentIds(chosenIds);
        List<Permanent> chosenSnapshots = new ArrayList<>();
        for (UUID chosenId : chosenIds) {
            Permanent chosen = gameQueryService.findPermanentById(gameData, chosenId);
            if (chosen != null) {
                chosenSnapshots.add(new Permanent(chosen));
            }
        }
        entry.setChosenCostPermanentSnapshots(chosenSnapshots);
        List<CostEffect> costs = ActivationCosts.costsOf(ability);
        if (costs.stream().anyMatch(CostEffect::tracksSacrificedCard) || ability.getEffects().stream()
                .anyMatch(GrantLandwalkOfSacrificedLandToTargetEffect.class::isInstance)) {
            entry.setSacrificedCardSnapshot(permanent.getChosenCard());
        }
        if (activation.discardedCardSnapshot() != null) {
            entry.setDiscardedCardSnapshot(activation.discardedCardSnapshot());
        } else if (costs.stream().anyMatch(cost -> cost instanceof HandCardCost hand && hand.imprintOnSource())) {
            entry.setDiscardedCardSnapshot(gameData.getImprintedCard(permanent.getCard()));
        }
        if (activation.exiledCostCardSnapshot() != null) {
            entry.setExiledCostCardSnapshot(activation.exiledCostCardSnapshot());
            entry.setExiledCostCardId(activation.exiledCostCardSnapshot().getId());
        }
        if (costs.stream().anyMatch(CostEffect::recordsSacrificedPermanentSnapshot)) {
            Permanent sacrificed = permanent.getChosenSacrificedPermanentSnapshot();
            entry.setSacrificedPermanentSnapshot(sacrificed);
            if (sacrificed != null) {
                entry.setSacrificedPower(permanent.getChosenSacrificedPower());
                entry.setSacrificedToughness(permanent.getChosenSacrificedToughness());
                entry.setSacrificedColorCount(permanent.getChosenSacrificedColorCount());
            }
        }
        if (activation.sacrificedSourceSnapshot() != null) {
            entry.setSacrificedPermanentSnapshot(activation.sacrificedSourceSnapshot());
            entry.setSacrificedAttachedEquipmentIds(List.copyOf(activation.sacrificedAttachedEquipmentIds()));
        }
        List<UUID> sacrificedCardIds = activation.sacrificedCardIds() == null
                ? List.of() : List.copyOf(activation.sacrificedCardIds());
        entry.setSacrificedCardIds(sacrificedCardIds);
        if (!sacrificedCardIds.isEmpty()) {
            Map<UUID, Long> sacrificedVersions = new HashMap<>();
            for (UUID sacrificedId : sacrificedCardIds) {
                sacrificedVersions.put(sacrificedId, gameData.graveyardEntryVersion(sacrificedId));
            }
            entry.setSacrificedCardGraveyardVersions(sacrificedVersions);
        }
        if (gameQueryService.findCardInGraveyardById(gameData, cardId) != null) {
            entry.setSourceGraveyardEntryVersion(gameData.graveyardEntryVersion(cardId));
        } else if (gameData.findExiledCard(cardId) != null) {
            // "Return this card to the battlefield transformed" finds the card its craft cost exiled, in that stay
            // (CR 400.7j).
            entry.setSourceExileEntryVersion(gameData.exileEntryVersions.getOrDefault(cardId, 0L));
        }
        entry.setActivatedAbilityExiledCardIds(activation.exiledCardIds() == null
                ? List.of() : List.copyOf(activation.exiledCardIds()));
        entry.setActivatedAbilityExiledCards(entry.getActivatedAbilityExiledCardIds().stream()
                .map(gameData::findExiledCard)
                .filter(java.util.Objects::nonNull)
                .map(exiled -> exiled.card())
                .toList());
        Map<ManaColor, Integer> manaSpent = gameData.abilityActivationManaSpent.get(cardId);
        entry.setActivationManaSpent(manaSpent == null ? Map.of() : Map.copyOf(manaSpent));
        entry.setActivationTreasureManaSpent(gameData.abilityActivationTreasureManaSpent.getOrDefault(cardId, 0));
        if (ability.getLoyaltyCost() != null && !ability.isSparkAbility()) {
            entry.setActivationLoyaltyCountersRemoved(gameData.activationLoyaltyCountersRemoved);
        }
        // "The creature tapped this way": ChosenPermanentPower reads its power as the ability resolves (Impelled Giant).
        if (!chosenIds.isEmpty() && costs.stream().anyMatch(cost ->
                cost instanceof TapMultiplePermanentsCost tap && tap.tracksSingleTappedPermanent())) {
            entry.setChosenPermanentId(chosenIds.getLast());
        }
    }

    /**
     * The entry a mana ability of {@code permanent} activated by {@code controllerId} would be on the stack, which it
     * never uses (CR 605.3b): what "whenever a player activates an ability" abilities see of it (CR 602.2b, 601.2i).
     */
    StackEntry manaAbilityOfPermanent(GameData gameData, Permanent permanent, UUID controllerId,
                                      ActivatedAbility ability, List<CardEffect> effects, int xValue, UUID targetId,
                                      Zone targetZone, List<UUID> targetIds, Map<UUID, Integer> damageAssignments) {
        Zone effectiveTargetZone = targetZone;
        if (ability.targetsSpellOnStack(targetZone)) {
            effectiveTargetZone = Zone.STACK;
        } else if (effectiveTargetZone == Zone.BATTLEFIELD) {
            effectiveTargetZone = null;
        }
        List<UUID> effectiveTargetIds = targetIds != null ? targetIds : List.of();
        boolean graveyardTargets = effectiveTargetZone == Zone.GRAVEYARD;
        StackEntry entry = StackEntry.builder(StackEntryType.ACTIVATED_ABILITY, permanent.getCard(), controllerId,
                FaceDownVisibility.ref(gameData, permanent).renderPublic() + "'s ability", effects)
                .xValue(xValue).targetId(targetId).sourcePermanentId(permanent.getId())
                .damageAssignments(damageAssignments != null ? damageAssignments : Map.of())
                .targetZone(effectiveTargetZone).targetCardIds(graveyardTargets ? effectiveTargetIds : List.of())
                .targetIds(graveyardTargets ? List.of() : effectiveTargetIds).build();
        entry.setActivePlayerId(gameData.activePlayerId);
        entry.setLoyaltyAbility(ability.getLoyaltyCost() != null);
        entry.setGrantingPermanentId(ability.getGrantSourcePermanentId());
        entry.setGainLink(ability.getGainLink());
        entry.setTargetFilter(ability.getTargetFilter());
        if (!ability.getMultiTargetFilters().isEmpty()) {
            entry.setTargetFilters(new ArrayList<>(ability.getMultiTargetFilters()));
        }
        entry.setMultiTargetConstraint(ability.getMultiTargetConstraint());
        entry.setSharedTargetsAllowed(ability.isAllowSharedTargets());
        entry.setSourcePermanentSnapshot(new Permanent(permanent));
        return entry;
    }

    /**
     * Pairs each announced battlefield target with the target slot it fills. Targets normally fill the slots in
     * order, but when every slot is optional ("up to one target creature and up to one target land") each target is
     * matched to the distinct slot it was chosen for, so an omitted earlier slot or an out-of-order list still
     * rechecks each target against its own slot on resolution.
     */
    private List<TargetFilter> slotFiltersForTargets(GameData gameData, UUID playerId, Permanent source,
                                                     ActivatedAbility ability, List<TargetFilter> slots,
                                                     TargetFilter targetFilter, List<UUID> targetIds, int xValue) {
        List<Integer> assignedSlots = null;
        if (slots.size() >= 2 && ability.getEffectiveMinTargets(xValue) == 0) {
            FilterContext context = FilterContext.of(gameData)
                    .withSourceCardId(source.getCard().getId())
                    .withSourceControllerId(playerId);
            assignedSlots = targetGroupAssignmentService.assignOptionalSlots(gameData, slots, targetIds, context)
                    .orElse(null);
        }
        List<TargetFilter> result = new ArrayList<>(targetIds.size());
        for (int i = 0; i < targetIds.size(); i++) {
            int slot = assignedSlots != null ? assignedSlots.get(i) : i;
            result.add(slot < slots.size() ? slots.get(slot) : targetFilter);
        }
        return result;
    }

    /**
     * The activated permanent's last-known information (CR 608.2h). A cost that moved an Aura or Equipment off the
     * battlefield (Krasis Incubation's "return this Aura to its owner's hand") detached it on the way, so the host the
     * activation captured before paying costs is restored: as the source last existed on the battlefield it was
     * attached to that permanent, and "enchanted creature" still names it.
     */
    private Permanent sourceAsItLastExisted(GameData gameData, Permanent permanent, UUID capturedHostId) {
        Permanent snapshot = new Permanent(permanent);
        if (permanent.getAttachedTo() == null && capturedHostId != null
                && capturedHostId.equals(permanent.getLastAttachedTo())
                && gameQueryService.findPermanentById(gameData, permanent.getId()) == null) {
            snapshot.setAttachedTo(capturedHostId);
        }
        return snapshot;
    }

    /**
     * The graveyard cards each grouped effect of {@code ability} targets, by the target group each graveyard slot
     * fills, for an ability whose targets were announced in graveyards.
     */
    private static Map<CardEffect, List<UUID>> targetCardIdsByEffect(ActivatedAbility ability, List<CardEffect> effects,
                                                                      List<UUID> targetIds, Zone targetZone) {
        if (targetZone != Zone.GRAVEYARD || targetIds == null || targetIds.isEmpty()
                || ability.getMultiTargetFilters().isEmpty()) {
            return Map.of();
        }
        Map<Integer, UUID> targetByGroup = new HashMap<>();
        for (int i = 0; i < targetIds.size() && i < ability.getMultiTargetFilters().size(); i++) {
            if (ability.getMultiTargetFilters().get(i) instanceof GraveyardCardPredicateTargetFilter) {
                targetByGroup.put(i, targetIds.get(i));
            }
        }
        if (targetByGroup.isEmpty()) {
            return Map.of();
        }
        Map<CardEffect, List<UUID>> result = new IdentityHashMap<>();
        for (CardEffect effect : effects) {
            if (effect instanceof TargetCardGroupEffect grouped) {
                List<UUID> effectTargetIds = grouped.targetGroups().stream()
                        .map(targetByGroup::get)
                        .filter(Objects::nonNull)
                        .toList();
                if (!effectTargetIds.isEmpty()) {
                    result.put(effect, effectTargetIds);
                }
            }
        }
        return result;
    }
}
