package com.github.laxika.magicalvibes.service.ability;

import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationRequest;
import com.github.laxika.magicalvibes.model.ActivationSource;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Takes;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.LibraryNinjutsuEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsUnblockedAttackingPredicate;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.cast.CastingCostService;
import com.github.laxika.magicalvibes.service.cost.CostContext;
import com.github.laxika.magicalvibes.service.cost.CostHandler;
import com.github.laxika.magicalvibes.service.cost.CostHandlerRegistry;
import com.github.laxika.magicalvibes.service.cost.CostObjects;
import com.github.laxika.magicalvibes.service.event.GameMutationCoordinator;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.state.StateBasedActionService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.ActionEvents;
import com.github.laxika.magicalvibes.service.trigger.pipeline.SpellEvents;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TargetTriggers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Activates an activated ability from an {@link ActivationRequest}, in the order of CR 602.2: the ability is announced
 * from its object ({@link ActivationSources}), may be activated ({@link ActivationLegality}), its targets are chosen
 * (CR 601.2c via 602.2b), its total cost is determined (CR 601.2f), every cost is checked before any is paid and then
 * paid (CR 601.2h), and once it is on the stack it becomes activated, which is when "whenever a player activates an
 * ability" abilities trigger (CR 601.2i via 602.2b). The abilities a cost's payment triggers wait until the ability is
 * on the stack, above it (CR 603.3). The stack object is built by {@link AbilityStackEntryFactory}.
 *
 * <p>Abilities of a spell on the stack (Lightning Storm) and library ninjutsu (Panglacial Shinobi) are activated here.
 * A request naming a card in exile or the command zone or an emblem is handed to its route in
 * {@link AbilityActivationService} after the checks every activation asks of its player (Sen Triplets, City of
 * Solitude); the other zones have their own entry points there.
 *
 * <p>Each cost other than mana is paid through its {@link CostHandler} with the objects the request names for it under
 * {@link CostKey#ability(int)} at its position among the ability's costs. Library ninjutsu's attacker is its one cost
 * beyond mana, at position 0.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AbilityActivationPipeline {

    private final ActivationSources activationSources;
    private final ActivationLegality activationLegality;
    private final AbilityActivationService abilityActivationService;
    private final CastingCostService castingCostService;
    private final CostHandlerRegistry costHandlerRegistry;
    private final PredicateEvaluationService predicateEvaluationService;
    private final PermanentRemovalService permanentRemovalService;
    private final TargetTriggers targetTriggers;
    private final SpellEvents spellEvents;
    private final GameLogService gameLogService;
    private final GameMutationCoordinator mutationCoordinator;

    @Autowired
    @Lazy
    private StateBasedActionService stateBasedActionService;

    /**
     * Activates the ability {@code request} names for {@code player}. The caller has checked that the player may act
     * now (priority, or the library search the ability is activated during).
     *
     * @throws IllegalStateException when the ability can't be activated as requested; nothing is paid then
     */
    public void activate(GameData gameData, Player player, ActivationRequest request) {
        switch (request.source()) {
            case ActivationSource.OnStack ignored -> activateFromZone(gameData, player, request);
            case ActivationSource.InLibrary ignored -> activateFromZone(gameData, player, request);
            case ActivationSource.InExile exile -> {
                activationLegality.validateMayActivateAbilities(gameData, player.getId());
                abilityActivationService.activateExiledAbility(gameData, player, exile.cardId(),
                        request.abilityIndex(), request.xValue(), request.targetId());
            }
            case ActivationSource.InCommandZone command -> {
                requireOwnObject(player, command.ownerId());
                activationLegality.validateMayActivateAbilities(gameData, player.getId());
                abilityActivationService.activateCommandZoneAbility(gameData, player, command.cardId(),
                        request.abilityIndex());
            }
            case ActivationSource.OfEmblem emblem -> {
                requireOwnObject(player, emblem.controllerId());
                abilityActivationService.activateEmblemAbility(gameData, player, emblem.emblemIndex(),
                        request.abilityIndex(), request.xValue(), request.targetId(), request.targetZone(),
                        request.targetIds().isEmpty() ? null : request.targetIds(), request.damageAssignments());
            }
            default -> throw new IllegalStateException(
                    "Abilities activated from " + request.source().zone() + " take their own route");
        }
    }

    /**
     * Whether something stops {@code playerId} from beginning to activate the ability at {@code abilityIndex} of
     * {@code source}: who may activate it (CR 602.2) and the prohibitions on it (CR 602.5); its costs and the
     * restrictions on its use aren't asked. A source that is no longer there, or has no such ability, is prohibited.
     */
    public boolean isProhibited(GameData gameData, UUID playerId, ActivationSource source, int abilityIndex) {
        ActivationSources.ResolvedSource resolved = activationSources.find(gameData, source).orElse(null);
        if (resolved == null || abilityIndex < 0 || abilityIndex >= resolved.abilities().size()) {
            return true;
        }
        return activationLegality.refusal(gameData, playerId, resolved, resolved.ability(abilityIndex)) != null;
    }

    private void activateFromZone(GameData gameData, Player player, ActivationRequest request) {
        UUID playerId = player.getId();
        ActivationSources.ResolvedSource source = activationSources.resolve(gameData, request.source());
        int abilityIndex = request.abilityIndex();
        ActivatedAbility ability = source.ability(abilityIndex);
        activationLegality.validate(gameData, playerId, source, ability, abilityIndex);

        List<CostEffect> costs = ability.getEffects().stream()
                .filter(CostEffect.class::isInstance)
                .map(CostEffect.class::cast)
                .toList();
        requireListedPayments(request, ability.isNinjutsuAbility() ? 1 : costs.size());
        int costChange = totalCostChange(gameData, playerId, source, ability);

        CostContext costContext = CostContext.activation(gameData, player, source.card(), null);
        List<CostObjects> costObjects = new ArrayList<>(costs.size());
        for (int part = 0; part < costs.size(); part++) {
            CostObjects objects = objectsOf(gameData, playerId, request.payment(CostKey.ability(part)));
            validate(costContext, costs.get(part), request.x(), objects);
            costObjects.add(objects);
        }
        Permanent attacker = ability.isNinjutsuAbility()
                ? libraryNinjutsuAttacker(gameData, playerId, request.payment(CostKey.ability(0))) : null;

        if (ability.getManaCost() != null || costChange > 0) {
            abilityActivationService.payManaCostForSourceCard(gameData, playerId, source.card(),
                    ability.getManaCost() != null ? ability.getManaCost() : "{0}", 0, costChange);
        }
        int stackBeforeCosts = gameData.stack.size();
        for (int part = 0; part < costs.size(); part++) {
            pay(costContext, costs.get(part), request.x(), costObjects.get(part));
        }
        UUID attackTargetId = null;
        if (attacker != null) {
            attackTargetId = attacker.getAttackTarget();
            permanentRemovalService.removePermanentToLibraryShuffled(gameData, attacker);
        }
        AbilityActivationService.deferActivatedAbilityCostTriggers(gameData, stackBeforeCosts);
        activationLegality.recordUse(gameData, source, ability, abilityIndex);

        StackEntry entry = AbilityStackEntryFactory.create(gameData, source, playerId, ability,
                resolutionEffects(ability, attackTargetId));
        putOnStack(gameData, player, source, ability, entry);
    }

    /**
     * Puts the activated ability on the stack and makes it activated (CR 602.2b, 601.2i): its target's
     * becomes-the-target abilities, a crime it commits and the "whenever a player activates an ability" abilities
     * trigger, then the abilities its costs triggered wait above it (CR 603.3). An activation made while its player
     * held priority gives that player priority again (CR 117.3c), so state-based actions are checked (CR 704.3); one
     * made while an effect resolves (library ninjutsu during a search) doesn't.
     */
    private void putOnStack(GameData gameData, Player player, ActivationSources.ResolvedSource source,
                            ActivatedAbility ability, StackEntry entry) {
        UUID playerId = player.getId();
        gameData.stack.add(entry);
        if (entry.hasAnyTarget()) {
            targetTriggers.checkBecomesTargetOfAbilityTriggers(gameData);
        }
        ActionEvents.crimeCommitted(gameData, entry);
        spellEvents.activated(gameData, new SpellEvents.Activation(
                playerId, entry, ability, null, playerId, ability.isManaAbility()));
        if (!(source.source() instanceof ActivationSource.InLibrary)) {
            stateBasedActionService.performStateBasedActions(gameData);
        }
        gameData.priorityPassedBy.clear();
        mutationCoordinator.invalidateAllPlayerViews(gameData);
        AbilityActivationService.flushActivatedAbilityCostTriggers(gameData);

        Card card = source.card();
        if (source.source() instanceof ActivationSource.InLibrary) {
            gameLogService.append(gameData, GameLog.textCardText(
                    player.getUsername() + " activates library ninjutsu on ", card, "."));
        } else {
            gameLogService.append(gameData, GameLog.textCardText(
                    player.getUsername() + " activates ", card, "'s ability from the " + zoneName(source) + "."));
        }
        log.info("Game {} - {} activates {}'s ability from {}", gameData.id, player.getUsername(), card.getName(),
                source.zone());
    }

    private static String zoneName(ActivationSources.ResolvedSource source) {
        return source.zone().name().toLowerCase(java.util.Locale.ROOT);
    }

    /**
     * The total cost's change from the activation cost (CR 601.2f): the activation taxes (Suppression Field), less a
     * ninjutsu reduction (no more than the generic mana it has). A tax is judged against the card as though it were a
     * permanent, as the routes that build a stand-in judge it.
     */
    private int totalCostChange(GameData gameData, UUID playerId, ActivationSources.ResolvedSource source,
                                ActivatedAbility ability) {
        int change = castingCostService.getActivatedAbilityActivationTax(gameData, playerId,
                new Permanent(source.card()), ability, AbilityActivationService.isManaAbility(ability));
        if (ability.isNinjutsuAbility() && ability.getManaCost() != null) {
            change -= Math.min(castingCostService.getNinjutsuAbilityCostReduction(gameData, playerId),
                    new ManaCost(ability.getManaCost()).getGenericCost());
        }
        return change;
    }

    /** Refuses a payment for a cost the ability doesn't have: one under a key other than its first {@code costs}. */
    private static void requireListedPayments(ActivationRequest request, int costs) {
        for (CostPayment payment : request.costPayments()) {
            CostKey key = payment.key();
            if (key.group() != CostKey.Group.ABILITY || key.part() >= costs || key.choosesAlternative()) {
                throw new IllegalStateException("That ability has no cost " + key);
            }
        }
    }

    /**
     * The objects {@code payment} names, by identity: its permanents, the cards at its indices in {@code playerId}'s
     * hand and graveyard.
     */
    private static CostObjects objectsOf(GameData gameData, UUID playerId, CostPayment payment) {
        payment.requireFits(Takes.ANY, Takes.ANY, Takes.ANY, Takes.NONE);
        return new CostObjects(payment.permanentIds(),
                cardsAt(gameData.playerHands.get(playerId), payment.handCardIndices(), "hand"),
                cardsAt(gameData.playerGraveyards.get(playerId), payment.graveyardCardIndices(), "graveyard"));
    }

    private static List<Card> cardsAt(List<Card> zone, List<Integer> indices, String zoneName) {
        List<Card> cards = new ArrayList<>(indices.size());
        for (int index : indices) {
            if (zone == null || index < 0 || index >= zone.size()) {
                throw new IllegalStateException("Invalid " + zoneName + " card index");
            }
            cards.add(zone.get(index));
        }
        return cards;
    }

    private <C extends CostEffect> void validate(CostContext context, C cost, int xValue, CostObjects objects) {
        costHandlerRegistry.handlerFor(cost).validate(context, cost, xValue, objects);
    }

    private <C extends CostEffect> void pay(CostContext context, C cost, int xValue, CostObjects objects) {
        costHandlerRegistry.handlerFor(cost).pay(context, cost, xValue, objects);
    }

    /**
     * The unblocked attacking creature {@code playerId} controls that {@code payment} names to pay library ninjutsu's
     * attacker cost, shuffled into its owner's library as ninjutsu returns it to its owner's hand (CR 702.49a).
     */
    private Permanent libraryNinjutsuAttacker(GameData gameData, UUID playerId, CostPayment payment) {
        payment.requireFits(Takes.ONE, Takes.NONE, Takes.NONE, Takes.NONE);
        UUID attackerId = payment.permanentId();
        if (attackerId == null) {
            throw new IllegalStateException("Library ninjutsu requires an unblocked attacking creature to return");
        }
        Permanent attacker = gameData.playerBattlefields.getOrDefault(playerId, List.of()).stream()
                .filter(permanent -> permanent.getId().equals(attackerId))
                .findFirst()
                .orElse(null);
        if (attacker == null || !predicateEvaluationService.matchesPermanentPredicate(
                gameData, attacker, new PermanentIsUnblockedAttackingPredicate())) {
            throw new IllegalStateException("Library ninjutsu requires an unblocked attacker you control");
        }
        return attacker;
    }

    /**
     * The effects of {@code ability} once its costs are paid; library ninjutsu's records the player, planeswalker or
     * battle the returned attacker was attacking, which the card enters attacking (CR 702.49c).
     */
    private static List<CardEffect> resolutionEffects(ActivatedAbility ability, UUID attackTargetId) {
        List<CardEffect> effects = AbilityStackEntryFactory.resolutionEffects(ability);
        if (attackTargetId == null) {
            return effects;
        }
        return effects.stream()
                .map(effect -> effect instanceof LibraryNinjutsuEffect libraryNinjutsu
                        ? new LibraryNinjutsuEffect(libraryNinjutsu.manaCost(), attackTargetId)
                        : effect)
                .toList();
    }

    private static void requireOwnObject(Player player, UUID ownerId) {
        if (!player.getId().equals(ownerId)) {
            throw new IllegalStateException("You cannot activate that ability");
        }
    }
}
