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
import com.github.laxika.magicalvibes.model.PendingActivation;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Takes;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.ActivationCostModifierEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.LibraryNinjutsuEffect;
import com.github.laxika.magicalvibes.model.effect.PayEnergyCost;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsUnblockedAttackingPredicate;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.cast.CastingCostService;
import com.github.laxika.magicalvibes.service.cost.CostContext;
import com.github.laxika.magicalvibes.service.cost.CostHandler;
import com.github.laxika.magicalvibes.service.cost.CostObjects;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.event.GameMutationCoordinator;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.service.state.StateBasedActionService;
import com.github.laxika.magicalvibes.service.target.TargetLegalityService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.ActionEvents;
import com.github.laxika.magicalvibes.service.trigger.pipeline.SpellEvents;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TargetTriggers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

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
 * <p>Abilities of cards in graveyards (Magma Phoenix, embalm, scavenge), of a spell on the stack (Lightning Storm) and
 * library ninjutsu (Panglacial Shinobi) are activated here. A request naming a card in exile or the command zone or an
 * emblem is handed to its route in {@link AbilityActivationService} after the checks every activation asks of its
 * player (Sen Triplets, City of Solitude); the other zones have their own entry points there.
 *
 * <p>Each cost other than mana and energy is paid through its {@link CostHandler} with the objects the request names
 * for it under {@link CostKey#ability(int)} at its position among the ability's costs ({@link ActivationCosts}); a
 * cost whose objects the request doesn't name is chosen first, asking the player when there is a choice, and the
 * answer ({@link #answerHandCardCost}, {@link #answerGraveyardCardCost}, {@link #answerPermanentCost}) makes the
 * activation again with them. Library ninjutsu's attacker is its one cost beyond mana, at position 0.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AbilityActivationPipeline {

    private final ActivationSources activationSources;
    private final ActivationLegality activationLegality;
    private final AbilityActivationService abilityActivationService;
    private final ActivationCosts activationCosts;
    private final CastingCostService castingCostService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final PermanentRemovalService permanentRemovalService;
    private final TargetTriggers targetTriggers;
    private final SpellEvents spellEvents;
    private final GameLogService gameLogService;
    private final GameMutationCoordinator mutationCoordinator;

    @Autowired
    @Lazy
    private StateBasedActionService stateBasedActionService;

    @Autowired
    @Lazy
    private GameQueryService gameQueryService;

    @Autowired
    @Lazy
    private AmountEvaluationService amountEvaluationService;

    @Autowired
    @Lazy
    private TargetLegalityService targetLegalityService;

    @Autowired
    @Lazy
    private InteractionHandlerRegistry interactionHandlerRegistry;

    /**
     * Activates the ability {@code request} names for {@code player}. The caller has checked that the player may act
     * now (priority, or the library search the ability is activated during).
     *
     * @throws IllegalStateException when the ability can't be activated as requested; nothing is paid then
     */
    public void activate(GameData gameData, Player player, ActivationRequest request) {
        switch (request.source()) {
            case ActivationSource.InGraveyard ignored -> activateFromZone(gameData, player, request);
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
        ActivatedAbility listed = source.ability(abilityIndex);
        activationLegality.validate(gameData, playerId, source, listed, abilityIndex);
        ActivatedAbility ability = asActivated(gameData, source, listed, request);
        if (source.zone() == Zone.GRAVEYARD) {
            validateGraveyardTargets(gameData, playerId, source.card(), ability, request);
            abilityActivationService.validateGraveyardTimingRestrictions(gameData, playerId, ability, source.card());
        }

        List<CostEffect> costs = ActivationCosts.costsOf(ability);
        requireListedPayments(request, ability.isNinjutsuAbility() ? 1 : costs.size());
        CostContext costContext = CostContext.activation(gameData, player, source.card(), null);
        activationCosts.requirePayable(costContext, costs, request.x());
        int energy = energyPayment(gameData, playerId, costs, request.x());
        String manaCost = manaCostOf(gameData, playerId, ability);
        int costChange = totalCostChange(gameData, playerId, source, ability, manaCost, request.x());
        boolean paysMana = manaCost != null || costChange > 0;
        if (paysMana) {
            abilityActivationService.validateManaCostForSourceCard(gameData, playerId, source.card(),
                    manaCost != null ? manaCost : "{0}", request.x(), costChange);
        }
        request = activationCosts.chooseObjects(costContext, costs, request);
        if (request == null) {
            return;
        }
        List<CostObjects> costObjects = activationCosts.validate(costContext, costs, request);
        Permanent attacker = ability.isNinjutsuAbility()
                ? libraryNinjutsuAttacker(gameData, playerId, request.payment(CostKey.ability(0))) : null;
        if (activationCosts.askDeparturesFirst(costContext, costs, costObjects, request)) {
            return;
        }

        if (paysMana) {
            abilityActivationService.payManaCostForSourceCard(gameData, playerId, source.card(),
                    manaCost != null ? manaCost : "{0}", request.x(), costChange);
        }
        if (ability.isUnearthAbility()) {
            gameData.playersWhoUsedMaxSpeedFreeUnearthThisTurn.add(playerId);
        }
        if (energy > 0) {
            gameData.setPlayerEnergyCounters(playerId, gameData.playerEnergyCounters.getOrDefault(playerId, 0) - energy);
            gameLogService.append(gameData,
                    GameLog.text(player.getUsername() + " pays " + energy + " energy counter(s)."));
        }
        int xValue = activationCosts.pay(costContext, costs, request.x(), costObjects);
        UUID attackTargetId = null;
        if (attacker != null) {
            int stackBefore = gameData.stack.size();
            attackTargetId = attacker.getAttackTarget();
            permanentRemovalService.removePermanentToLibraryShuffled(gameData, attacker);
            AbilityActivationService.deferActivatedAbilityCostTriggers(gameData, stackBefore);
        }
        activationLegality.recordUse(gameData, source, listed, abilityIndex);

        if (AbilityActivationService.isManaAbility(ability) && source.zone() == Zone.GRAVEYARD) {
            resolveManaAbilityNow(gameData, player, source, ability, xValue);
            return;
        }
        StackEntry entry = AbilityStackEntryFactory.create(gameData, source, playerId, ability,
                resolutionEffects(ability, attackTargetId), request, xValue);
        putOnStack(gameData, player, source, ability, entry);
    }

    /**
     * {@code listed} as it is activated: a scavenge ability's counters are as many as the power of the card it exiles
     * (CR 702.97a), read now, before its cost exiles it, so the ability keeps every other property it has (its zones,
     * the permanent granting it, its restrictions).
     */
    private ActivatedAbility asActivated(GameData gameData, ActivationSources.ResolvedSource source,
                                         ActivatedAbility listed, ActivationRequest request) {
        if (!listed.isScavengeAbility()) {
            return listed;
        }
        if (request.x() != 0) {
            throw new IllegalStateException("Scavenge can't be activated with a nonzero X");
        }
        Integer power = gameQueryService.getEffectiveCardPower(gameData, source.card());
        Fixed counters = new Fixed(power == null ? 0 : Math.max(0, power));
        return listed.withEffects(listed.getEffects().stream()
                .map(effect -> effect instanceof PutCountersEffect put
                        ? (CardEffect) new PutCountersEffect(put.counterType(), counters)
                        : effect)
                .toList());
    }

    /**
     * Checks the targets {@code request} announces for {@code ability} of {@code card}, a card in a graveyard, before
     * any cost is paid (CR 601.2c via 602.2b): a group of permanents or players, the cards in graveyards it targets
     * ({@link ActivationRequest#targetIds()} with {@link Zone#GRAVEYARD}), or its one target (a spell on the stack, a
     * permanent, a player). A self-exiling ability may target its own card, which is gone once its cost is paid.
     */
    private void validateGraveyardTargets(GameData gameData, UUID playerId, Card card, ActivatedAbility ability,
                                          ActivationRequest request) {
        List<CardEffect> effects = ability.getEffects();
        if (AbilityStackEntryFactory.announcesTargetGroup(ability)) {
            targetLegalityService.validateMultiTargetAbility(gameData, playerId, ability, request.targetIds(), card,
                    request.x(), effects);
        } else if (request.targetZone() == Zone.GRAVEYARD) {
            targetLegalityService.validateMultiTargetGraveyardAbility(gameData, playerId, effects,
                    request.targetIds(), card.getId(), null, ability.getGainLink());
        } else {
            if (ability.targetsSpellOnStack(null)) {
                targetLegalityService.validateSpellTargetOnStack(gameData, request.targetId(),
                        ability.getTargetFilter(), playerId);
            }
            targetLegalityService.validateActivatedAbilityTargeting(gameData, playerId, ability, effects,
                    request.targetId(), null, card, request.x());
        }
    }

    /**
     * The energy {@code costs} ask of {@code playerId}, checked against the energy they have (CR 107.14, 118.3) before
     * anything is paid.
     */
    private int energyPayment(GameData gameData, UUID playerId, List<CostEffect> costs, int xValue) {
        int needed = 0;
        for (CostEffect cost : costs) {
            if (cost instanceof PayEnergyCost energy) {
                int amount = amountEvaluationService.evaluateCost(gameData, energy.amount(), playerId, null, xValue);
                if (amount < 0) {
                    throw new IllegalStateException("Not enough energy to pay (need " + amount + ")");
                }
                needed += amount;
            }
        }
        int have = gameData.playerEnergyCounters.getOrDefault(playerId, 0);
        if (have < needed) {
            throw new IllegalStateException("Not enough energy to pay (need " + needed + ", have " + have + ")");
        }
        return needed;
    }

    /**
     * The mana cost {@code ability} is activated for, or {@code null} when it has none: an unearth ability whose cost a
     * player may pay {0} rather than (Kolaghan's sorcery-speed unearth) has none.
     */
    private String manaCostOf(GameData gameData, UUID playerId, ActivatedAbility ability) {
        if (ability.isUnearthAbility() && castingCostService.paysZeroRatherThanAbilityCost(gameData, playerId,
                ability)) {
            return null;
        }
        return ability.getManaCost();
    }

    /**
     * Resolves {@code ability}, a mana ability of a card in a graveyard (Jack-o'-Lantern), as soon as its costs are
     * paid, without using the stack (CR 605.3b). The abilities its costs and its activation trigger wait until a
     * player would next receive priority (CR 603.3).
     */
    private void resolveManaAbilityNow(GameData gameData, Player player, ActivationSources.ResolvedSource source,
                                       ActivatedAbility ability, int xValue) {
        gameData.pendingManaAbilityTriggers.addAll(gameData.pendingActivatedAbilityCostTriggers);
        gameData.pendingActivatedAbilityCostTriggers.clear();
        abilityActivationService.emitManaAbilityActivatedOffBattlefield(gameData, player.getId(), source.card(),
                ability, ability.getEffects(), xValue, source.zone());
        abilityActivationService.resolveGraveyardManaAbility(gameData, player, source.card(), ability, xValue);
    }

    /**
     * Completes the activation {@link GameData#pendingActivation} holds with the card at {@code cardIndex} of the
     * answering player's hand, chosen for its hand-card cost from {@code choice}'s options, and makes it again. An
     * index that isn't an option asks again.
     */
    public void answerHandCardCost(GameData gameData, Player player, PendingInteraction.DiscardCostChoice choice,
                                   int cardIndex) {
        PendingActivation pending = pendingActivationOf(gameData, player);
        if (choice.validIndices() == null || !choice.validIndices().contains(cardIndex)) {
            interactionHandlerRegistry.requestActiveDecision(gameData);
            return;
        }
        gameData.interaction.clearAwaitingInput();
        continueWith(gameData, player, pending, CostPayment.handCard(pending.costKey(), cardIndex));
    }

    /**
     * Completes the activation {@link GameData#pendingActivation} holds with the graveyard cards {@code cardIds},
     * chosen for its graveyard-card cost, and makes it again.
     */
    public void answerGraveyardCardCost(GameData gameData, Player player, List<UUID> cardIds) {
        PendingActivation pending = pendingActivationOf(gameData, player);
        gameData.interaction.clearAwaitingInput();
        continueWith(gameData, player, pending, CostPayment.cardIds(pending.costKey(), cardIds));
    }

    /**
     * Completes the activation {@link GameData#pendingActivation} holds with the permanent {@code permanentId}, chosen
     * for its permanent cost, and makes it again; the next permanent the cost takes is asked for then.
     */
    public void answerPermanentCost(GameData gameData, Player player, UUID permanentId) {
        PendingActivation pending = pendingActivationOf(gameData, player);
        continueWith(gameData, player, pending, CostPayment.permanent(pending.costKey(), permanentId));
    }

    private static PendingActivation pendingActivationOf(GameData gameData, Player player) {
        PendingActivation pending = gameData.pendingActivation;
        if (pending == null || !player.getId().equals(pending.playerId())) {
            throw new IllegalStateException("No pending activation");
        }
        return pending;
    }

    private void continueWith(GameData gameData, Player player, PendingActivation pending, CostPayment chosen) {
        gameData.pendingActivation = null;
        activate(gameData, player, pending.request().toBuilder().payMore(chosen).build());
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
     * The total cost's change from the activation cost (CR 601.2f): the activation taxes (Suppression Field), less the
     * reductions of an ability of a card in a graveyard (Embalmer's Tools) and its own cost modifiers, and less a
     * ninjutsu reduction; a reduction takes no more than the generic mana {@code manaCost} has. A tax is judged against
     * the card as though it were a permanent, as the routes that build a stand-in judge it.
     */
    private int totalCostChange(GameData gameData, UUID playerId, ActivationSources.ResolvedSource source,
                                ActivatedAbility ability, String manaCost, int xValue) {
        int tax = castingCostService.getActivatedAbilityActivationTax(gameData, playerId,
                new Permanent(source.card()), ability, AbilityActivationService.isManaAbility(ability));
        if (manaCost == null) {
            return tax;
        }
        ManaCost cost = new ManaCost(manaCost);
        int generic = cost.getGenericCost();
        int change = 0;
        if (source.zone() == Zone.GRAVEYARD) {
            change -= Math.min(castingCostService.getGraveyardActivatedAbilityCostReduction(gameData, playerId,
                    source.card(), cost), generic);
        }
        change += tax;
        AmountContext amountContext = new AmountContext(playerId, null, null, xValue, 0, false, null, List.of(),
                source.card());
        for (CardEffect effect : ability.getEffects()) {
            if (effect instanceof ActivationCostModifierEffect modifier && modifier.modifiesGenericCost()) {
                int amount = amountEvaluationService.evaluate(gameData, modifier.amount(), amountContext);
                change += modifier.reducesGenericCost() ? -Math.min(amount, Math.max(0, generic + change)) : amount;
            }
        }
        if (ability.isNinjutsuAbility()) {
            change -= Math.min(castingCostService.getNinjutsuAbilityCostReduction(gameData, playerId), generic);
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
