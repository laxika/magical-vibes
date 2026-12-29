package com.github.laxika.magicalvibes.service.ability;

import com.github.laxika.magicalvibes.model.ManaPaidFor;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationRequest;
import com.github.laxika.magicalvibes.model.ActivationSource;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.ManaPayment;
import com.github.laxika.magicalvibes.model.ManaSourceTrait;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.PendingActivation;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Takes;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.LibraryNinjutsuEffect;
import com.github.laxika.magicalvibes.model.effect.NinjutsuEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsUnblockedAttackingPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.service.GameActionException;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.cast.AbilityCostReductions;
import com.github.laxika.magicalvibes.service.cast.CastingCostService;
import com.github.laxika.magicalvibes.service.cost.CostContext;
import com.github.laxika.magicalvibes.service.cost.CostHandler;
import com.github.laxika.magicalvibes.service.cost.CostObjects;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.event.GameMutationCoordinator;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.service.state.StateBasedActionService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.ActionEvents;
import com.github.laxika.magicalvibes.service.trigger.pipeline.SpellEvents;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TargetTriggers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.IntFunction;
import java.util.function.UnaryOperator;

/**
 * Activates an activated ability from an {@link ActivationRequest}, in the order of CR 602.2: the ability is announced
 * from its object ({@link ActivationSources}), may be activated ({@link ActivationLegality}), its targets are chosen
 * (CR 601.2c via 602.2b, {@link ActivationTargets}), its total cost is determined (CR 601.2f), every cost is checked before any is paid and then
 * paid (CR 601.2h), and once it is on the stack it becomes activated, which is when "whenever a player activates an
 * ability" abilities trigger (CR 601.2i via 602.2b). The abilities a cost's payment triggers wait until the ability is
 * on the stack, above it (CR 603.3). The stack object is built by {@link AbilityStackEntryFactory}.
 *
 * <p>Abilities of cards in graveyards (Magma Phoenix, embalm, scavenge), of cards in hands (cycling, ninjutsu,
 * forecast, channel, Elvish Spirit Guide's mana ability), of cards in exile (Greater Gargadon, Mister Immortal), of
 * cards in the command zone (Derevi, Empyrial Tactician), of emblems (Ob Nixilis of the Black Oath's, CR 114.4), of a
 * spell on the stack (Lightning Storm) and library ninjutsu (Panglacial Shinobi) are activated here, none of them as a
 * permanent (CR 109.2); suspending a card and discarding Circling Vultures, special actions listed among a card's hand
 * abilities, are taken by {@link HandAbilitySteps}. A request naming a permanent is handed to its route in
 * {@link AbilityActivationService}, which asks the same {@link ActivationLegality} and {@link ActivationTargets}
 * and pays the permanent's costs.
 *
 * <p>Each cost other than mana is paid through its {@link CostHandler} with the objects the request names
 * for it under {@link CostKey#ability(int)} at its position among the ability's costs ({@link ActivationCosts}); a
 * cost whose objects the request doesn't name is chosen first, asking the player when there is a choice, and the
 * answer ({@link #answerHandCardCost}, {@link #answerPermanentCost}, {@link #answerCost}) makes the activation again
 * with them. A permanent's activation chooses its costs' objects through the same {@link ActivationCosts} and is held
 * and made again the same way. A ninjutsu ability's attacker is its one cost beyond mana, at position 0.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AbilityActivationPipeline {

    private final ActivationSources activationSources;
    private final ActivationLegality activationLegality;
    private final ActivationTargets activationTargets;
    private final AbilityActivationService abilityActivationService;
    private final ActivationCosts activationCosts;
    private final AbilityStackEntryFactory abilityStackEntryFactory;
    private final HandAbilitySteps handAbilitySteps;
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
    private InteractionHandlerRegistry interactionHandlerRegistry;

    /**
     * Activates the ability {@code request} names for {@code player}. The caller has checked that the player may act
     * now (priority, or the library search the ability is activated during).
     *
     * @throws IllegalStateException when the ability can't be activated as requested; nothing is paid then
     */
    public void activate(GameData gameData, Player player, ActivationRequest request) {
        List<ChoiceContext.PlannedCounters> previous = gameData.costCounters;
        gameData.costCounters = request.costCounters();
        try {
            activateRequested(gameData, player, request);
        } finally {
            gameData.costCounters = previous;
        }
    }

    private void activateRequested(GameData gameData, Player player, ActivationRequest request) {
        switch (request.source()) {
            case ActivationSource.OnBattlefield ignored ->
                    abilityActivationService.activateAbility(gameData, player, request);
            case ActivationSource.InGraveyard ignored -> activateFromZone(gameData, player, request);
            case ActivationSource.InHand hand -> {
                requireOwnObject(player, hand.ownerId());
                activateFromZone(gameData, player, request);
            }
            case ActivationSource.OnStack ignored -> activateFromZone(gameData, player, request);
            case ActivationSource.InLibrary ignored -> activateFromZone(gameData, player, request);
            case ActivationSource.InExile ignored -> activateFromZone(gameData, player, request);
            case ActivationSource.InCommandZone ignored -> activateFromZone(gameData, player, request);
            case ActivationSource.OfEmblem emblem -> {
                requireOwnObject(player, emblem.controllerId());
                activateFromZone(gameData, player, request);
            }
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
        return activationLegality.checkAllowed(gameData, playerId, resolved, resolved.ability(abilityIndex)).isPresent();
    }

    /**
     * Whether {@code playerId} could activate the ability at {@code abilityIndex} of {@code source}, a card in a
     * graveyard, in exile or in the command zone, right now: a dry run of {@link #activate}'s checks that pays nothing
     * and changes nothing. It asks who may activate it, the prohibitions, timing and conditions, and the restrictions
     * on its use ({@link ActivationLegality#check}, CR 602.2, 602.5), whether a legal choice of targets exists
     * ({@link ActivationTargets#cardTargetsExist}, CR 601.2c via 602.2b), whether every cost other than mana could be
     * paid ({@link ActivationCosts}, CR 601.2h), and whether {@code pool} covers the total mana cost with its taxes and
     * reductions (CR 601.2f). X is its smallest legal value. A source that is no longer there, or has no such ability,
     * can't be activated.
     *
     * @param pool the mana judged, which may be hypothetical; {@code null} judges an empty pool
     * @throws IllegalArgumentException when {@code source} isn't a card in a graveyard, exile or the command zone
     */
    public boolean canActivate(GameData gameData, UUID playerId, ActivationSource source, int abilityIndex,
                               ManaPool pool) {
        if (!(source instanceof ActivationSource.InGraveyard || source instanceof ActivationSource.InExile
                || source instanceof ActivationSource.InCommandZone)) {
            throw new IllegalArgumentException("Only an ability of a card in a graveyard, exile or the command zone "
                    + "is judged here: " + source);
        }
        ActivationSources.ResolvedSource resolved = activationSources.find(gameData, source).orElse(null);
        if (resolved == null || abilityIndex < 0 || abilityIndex >= resolved.abilities().size()) {
            return false;
        }
        Player player = new Player(playerId, gameData.playerIdToName.get(playerId));
        ActivatedAbility listed = resolved.ability(abilityIndex);
        int xValue = Math.max(0, listed.getMinimumXValue());
        if (activationLegality.check(gameData, playerId, resolved, listed, abilityIndex, xValue).isPresent()) {
            return false;
        }
        ActivatedAbility ability = asActivated(gameData, resolved, listed, xValue);
        if (!activationTargets.cardTargetsExist(gameData, playerId, source, resolved.card(), ability, xValue)) {
            return false;
        }
        boolean zeroRatherThanCost = paysZeroRatherThanCost(gameData, playerId, ability, xValue);
        List<CostEffect> costs = zeroRatherThanCost ? List.of() : ActivationCosts.costsOf(ability);
        CostContext costContext = CostContext.activation(gameData, player, resolved.card(), null).withAbility(ability);
        if (activationCosts.checkPayable(costContext, ability, costs, xValue).isPresent()) {
            return false;
        }
        String manaCost = zeroRatherThanCost ? null : ability.getTotalManaCost();
        int costChange = totalCostChange(gameData, playerId, resolved, ability, manaCost, xValue)
                - activationCosts.mostWaterbendTaps(costContext, costs, xValue);
        return manaCost == null && costChange <= 0
                || abilityActivationService.checkManaCostFor(gameData, playerId, activating(resolved.card()), ability,
                manaCost != null ? manaCost : "{0}", xValue, costChange, pool != null ? pool : new ManaPool()).isEmpty();
    }

    private void activateFromZone(GameData gameData, Player player, ActivationRequest announced) {
        UUID playerId = player.getId();
        ActivationSources.ResolvedSource source = activationSources.resolve(gameData, announced.source());
        int abilityIndex = announced.abilityIndex();
        ActivatedAbility listed = source.ability(abilityIndex);
        boolean fromHand = source.zone() == Zone.HAND;
        if (fromHand && HandAbilitySteps.isSpecialAction(listed)) {
            handAbilitySteps.takeSpecialAction(gameData, player, source.card(), listed, announced);
            return;
        }
        GameActionException.throwIfPresent(
                activationLegality.check(gameData, playerId, source, listed, abilityIndex, announced.x()));
        ActivatedAbility ability = asActivated(gameData, source, listed, announced.x());
        ActivationRequest request = activationTargets.targetingCards(gameData, ability, announced);
        if (activatedFromCardZone(source)) {
            GameActionException.throwIfPresent(PaymentTaps.check(gameData, playerId,
                    () -> activationTargets.checkCardTargets(gameData, playerId, source.card(), ability, request)));
        } else if (fromHand && !ability.isNinjutsuAbility()) {
            activationTargets.validateHandTargets(gameData, playerId, source.card(), ability, request);
        }

        boolean zeroRatherThanCost = paysZeroRatherThanCost(gameData, playerId, ability, request.x());
        List<CostEffect> costs = zeroRatherThanCost ? List.of() : ActivationCosts.costsOf(ability);
        List<ActivationCosts.KeyedCost> keyedCosts = ActivationCosts.keyed(costs);
        if (ability.isNinjutsuAbility()) {
            requireNinjutsuPayment(request);
        } else {
            ActivationCosts.requireListedPayments(request, keyedCosts);
        }
        CostContext costContext = CostContext.activation(gameData, player, source.card(), null).withAbility(ability);
        GameActionException.throwIfPresent(activationCosts.checkPayable(costContext, ability, costs, request.x()));
        String manaCost = zeroRatherThanCost ? null : ability.getTotalManaCost();
        int totalChange = totalCostChange(gameData, playerId, source, ability, manaCost, request.x());
        boolean paysMana = manaCost != null || totalChange > 0;
        IntFunction<Optional<GameText>> checkManaTapping = taps -> abilityActivationService.checkManaCostFor(gameData,
                playerId, activating(source.card()), ability, manaCost != null ? manaCost : "{0}", request.x(),
                totalChange - taps);
        if (paysMana) {
            GameActionException.throwIfPresent(checkManaTapping.apply(
                    activationCosts.mostWaterbendTaps(costContext, costs, request.x())));
        }
        int genericMana = ActivationCosts.genericMana(manaCost == null ? null : new ManaCost(manaCost), request.x(),
                totalChange);
        List<CostObjects> costObjects = activationCosts.chooseObjects(costContext, keyedCosts, request, request.x(),
                taps -> taps <= genericMana && checkManaTapping.apply(taps).isEmpty());
        if (costObjects == null) {
            return;
        }
        int costChange = totalChange - ActivationCosts.waterbendTaps(costs, costObjects);
        Permanent attacker = ability.isNinjutsuAbility()
                ? ninjutsuAttacker(gameData, playerId, source, ability, request.payment(CostKey.ability(0))) : null;
        if (manaCost != null && abilityActivationService.askPhyrexianLifeFor(gameData, playerId,
                activating(source.card()), manaCost, request.x(), costChange, ability, source.card(), costs,
                request)) {
            return;
        }
        if (activationCosts.askCounterOrderFirst(costContext, ability, List.of(), costs, costObjects, request.x(),
                request)) {
            return;
        }
        if (activationCosts.askDeparturesFirst(costContext, costs, costObjects, request)) {
            return;
        }

        activationCosts.payWithMana(costContext, costs, request.x());
        payMana(gameData, playerId, source.card(), paysMana ? (manaCost != null ? manaCost : "{0}") : null,
                request.x(), costChange, request.phyrexianLifeCount());
        int xValue = activationCosts.pay(costContext, ability, costs, request.x(), costObjects).xValue();
        UUID attackTargetId = attacker != null ? returnNinjutsuAttacker(gameData, source, attacker) : null;
        int stackBeforeSourceCost = gameData.stack.size();
        boolean discarded = fromHand && handAbilitySteps.paySourceCost(gameData, player, source.card(), ability);
        AbilityActivationService.deferActivatedAbilityCostTriggers(gameData, stackBeforeSourceCost);
        activationLegality.recordUse(gameData, source, listed, abilityIndex);

        if (AbilityActivationService.isManaAbility(ability) && (activatedFromCardZone(source) || fromHand)) {
            resolveManaAbilityNow(gameData, player, source, ability, xValue);
            return;
        }
        StackEntry entry = abilityStackEntryFactory.create(gameData, source, playerId, ability,
                resolutionEffects(ability, attackTargetId), request, xValue);
        putOnStack(gameData, player, source, ability, entry);
        if (fromHand) {
            handAbilitySteps.afterActivated(gameData, playerId, source.card(), ability, request, xValue, discarded);
        }
    }

    /**
     * Whether the ability is of a card in a graveyard, in exile or in the command zone, or of an emblem: zones whose
     * abilities announce their targets and meet their timing restrictions alike.
     */
    private static boolean activatedFromCardZone(ActivationSources.ResolvedSource source) {
        return source.zone() == Zone.GRAVEYARD || source.zone() == Zone.EXILE || source.zone() == Zone.COMMAND;
    }

    /**
     * Whether {@code playerId} pays {0} rather than {@code ability}'s whole cost, every part of it but the card itself
     * (an alternative cost an effect provides, CR 601.2f via 602.2b): Kolaghan's sorcery-speed unearth, or the first cycling each turn under Gavi, Nest Warden
     * ("Cycling [cost]" means "[cost], Discard this card", CR 702.29a). An X can't be paid then.
     */
    private boolean paysZeroRatherThanCost(GameData gameData, UUID playerId, ActivatedAbility ability, int xValue) {
        if (!(ability.isUnearthAbility() || ability.isCyclingAbility())
                || !castingCostService.paysZeroRatherThanAbilityCost(gameData, playerId, ability)) {
            return false;
        }
        if (ability.isCyclingAbility() && xValue > 0) {
            throw new IllegalStateException("A cycling cost replaced with {0} can't be paid with X");
        }
        return true;
    }

    /** Mana spent to activate an ability of {@code card}, which isn't on the battlefield. */
    private static ManaPaidFor activating(Card card) {
        return new ManaPaidFor.Ability(card, null, ManaPaidFor.AbilityKind.ACTIVATED);
    }

    /**
     * Pays {@code manaCost} and {@code costChange} more generic mana for an ability of {@code card} ({@code null}
     * when nothing is paid), recording how much mana from Treasures was spent on it.
     */
    private void payMana(GameData gameData, UUID playerId, Card card, String manaCost, int xValue, int costChange,
                         Integer phyrexianLifeCount) {
        int treasureMana = 0;
        if (manaCost != null) {
            ManaPayment spent = gameData.playerManaPools.get(playerId).recordSpending(() ->
                    abilityActivationService.payManaCostFor(gameData, playerId, activating(card), manaCost, xValue,
                            costChange, phyrexianLifeCount));
            treasureMana = spent.count(ManaSourceTrait.TREASURE);
        }
        gameData.abilityActivationTreasureManaSpent.put(card.getId(), treasureMana);
    }

    /**
     * {@code listed} as it is activated: a scavenge ability's counters are as many as the power of the card it exiles
     * (CR 702.97a), read now, before its cost exiles it, so the ability keeps every other property it has (its zones,
     * the permanent granting it, its restrictions).
     */
    private ActivatedAbility asActivated(GameData gameData, ActivationSources.ResolvedSource source,
                                         ActivatedAbility listed, int xValue) {
        if (!listed.isScavengeAbility()) {
            return listed;
        }
        if (xValue != 0) {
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
     * Resolves {@code ability}, a mana ability of a card in a graveyard (Jack-o'-Lantern), a hand (Elvish Spirit
     * Guide), exile or the command zone, or of an emblem (You Compleat Me's), as soon as its costs are paid, without
     * using the stack (CR 605.3b). The abilities its costs and its activation trigger wait until a player would next
     * receive priority (CR 603.3).
     */
    private void resolveManaAbilityNow(GameData gameData, Player player, ActivationSources.ResolvedSource source,
                                       ActivatedAbility ability, int xValue) {
        gameData.pendingManaAbilityTriggers.addAll(gameData.pendingActivatedAbilityCostTriggers);
        gameData.pendingActivatedAbilityCostTriggers.clear();
        abilityActivationService.emitManaAbilityActivatedOffBattlefield(gameData, player.getId(), source.card(),
                ability, ability.getEffects(), xValue, source.zone());
        abilityActivationService.resolveCardManaAbility(gameData, player, source.card(), ability, xValue);
        if (source.zone() == Zone.HAND && ability.isExilesSourceFromHand()) {
            gameLogService.append(gameData, GameLog.textCardText(
                    player.getUsername() + " exiles ", source.card(), " from their hand for mana."));
        }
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
     * Refuses the objects {@code payment} names, given the key of the cost the activation
     * {@link GameData#pendingActivation} holds waits on, unless they pay that cost; checked before the prompt is
     * cleared, so a rejected answer leaves it standing.
     */
    public void requireAnswerPays(GameData gameData, Player player, Function<CostKey, CostPayment> payment) {
        PendingActivation pending = pendingActivationOf(gameData, player);
        ActivationSources.ResolvedSource source = activationSources.resolve(gameData, pending.request().source());
        ActivatedAbility ability = source.ability(pending.request().abilityIndex());
        CostContext context = CostContext.activation(gameData, player, source.card(),
                source.permanent() == null ? null : source.permanent().getId()).withAbility(ability);
        activationCosts.requireAnswerPays(context, ActivationCosts.keyed(ActivationCosts.costsOf(ability)),
                pending.costKey(), payment.apply(pending.costKey()), pending.request().x());
    }

    /**
     * Completes the activation {@link GameData#pendingActivation} holds with the permanent {@code permanentId}, chosen
     * for its permanent cost, and makes it again; the next permanent the cost takes is asked for then.
     */
    public void answerPermanentCost(GameData gameData, Player player, UUID permanentId) {
        PendingActivation pending = pendingActivationOf(gameData, player);
        continueWith(gameData, player, pending, CostPayment.permanent(pending.costKey(), permanentId));
    }

    /**
     * Completes the activation {@link GameData#pendingActivation} holds with the objects {@code payment} names, given
     * the key of the cost it waits on, chosen by the answering player, and makes it again.
     */
    public void answerCost(GameData gameData, Player player, Function<CostKey, CostPayment> payment) {
        PendingActivation pending = pendingActivationOf(gameData, player);
        gameData.interaction.clearAwaitingInput();
        continueWith(gameData, player, pending, payment.apply(pending.costKey()));
    }

    /**
     * Completes the activation {@link GameData#pendingActivation} holds with what {@code answer} adds to its request
     * (an X, the Phyrexian mana paid with life, a kind of counter, the side of an "[A] or [B]" cost), chosen by the
     * answering player, and makes it again.
     */
    public void answer(GameData gameData, Player player, UnaryOperator<ActivationRequest.Builder> answer) {
        PendingActivation pending = pendingActivationOf(gameData, player);
        gameData.interaction.clearAwaitingInput();
        gameData.pendingActivation = null;
        activate(gameData, player, answer.apply(pending.request().toBuilder()).build());
    }

    /**
     * Completes the activation {@link GameData#pendingActivation} holds with its payer choosing no more permanents for
     * the cost it waits on, whose permanents chosen so far pay it (crew, CR 702.122a), and makes it again.
     */
    public void closeCost(GameData gameData, Player player) {
        PendingActivation pending = pendingActivationOf(gameData, player);
        answer(gameData, player, builder -> builder.close(pending.costKey()));
    }

    /**
     * The activation {@link GameData#pendingActivation} holds for {@code player}.
     *
     * @throws IllegalStateException when it holds none of theirs
     */
    public static PendingActivation pendingActivationOf(GameData gameData, Player player) {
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
        entry.tieTargetsToPlayers(targetId -> gameQueryService.findPermanentController(gameData, targetId));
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
        } else if (ability.isNinjutsuAbility()) {
            gameLogService.append(gameData, GameLog.textCardText(
                    player.getUsername() + " activates ninjutsu on ", card, "."));
        } else if (source.zone() == Zone.HAND) {
            gameLogService.append(gameData, GameLog.textCardText(
                    player.getUsername() + " activates ", card, "'s ability from their hand."));
        } else {
            gameLogService.append(gameData, GameLog.textCardText(
                    player.getUsername() + " activates ", card, "'s ability from " + zoneName(source) + "."));
        }
        log.info("Game {} - {} activates {}'s ability from {}", gameData.id, player.getUsername(), card.getName(),
                source.zone());
    }

    private static String zoneName(ActivationSources.ResolvedSource source) {
        return switch (source.zone()) {
            case EXILE -> "exile";
            case COMMAND -> "the command zone";
            default -> "the " + source.zone().name().toLowerCase(java.util.Locale.ROOT);
        };
    }

    /**
     * The total cost's change from the activation cost of {@code ability} of a source that isn't a permanent: plus the
     * activation taxes (Suppression Field) and the ability's own increases, less every reduction, which comes off the
     * total with the increases in it (CR 601.2f, 602.2b) and takes no more than its generic mana: those of the
     * abilities its player activates (Zirda, the Dawnwaker), of cycling, of ninjutsu, of the abilities of cards in a
     * graveyard (Embalmer's Tools) and the ability's own. A tax or a reduction on the abilities of permanents of some
     * kind doesn't reach the source (CR 109.2), nor does one on sources with a chosen name reach an emblem, which has
     * no name (CR 114.3).
     *
     * @param manaCost the mana cost paid, or {@code null} for an ability without one or when {0} is paid rather than it
     */
    private int totalCostChange(GameData gameData, UUID playerId, ActivationSources.ResolvedSource source,
                                ActivatedAbility ability, String manaCost, int xValue) {
        boolean manaAbility = AbilityActivationService.isManaAbility(ability);
        Card card = source.card();
        AbilityCostReductions reductions = new AbilityCostReductions();
        int change;
        if (source.source() instanceof ActivationSource.OfEmblem) {
            change = castingCostService.getEmblemAbilityActivationTax(gameData, playerId, ability, manaAbility);
            castingCostService.addControllerEmblemAbilityCostReductions(reductions, gameData, playerId, ability);
        } else {
            change = castingCostService.getActivatedAbilityActivationTax(gameData, playerId, card, ability,
                    manaAbility);
            castingCostService.addControllerAbilityCostReductions(reductions, gameData, playerId, card, ability);
        }
        if (source.zone() == Zone.GRAVEYARD) {
            castingCostService.addGraveyardAbilityCostReductions(reductions, gameData, playerId, card);
        }
        if (source.zone() == Zone.HAND && ability.isCyclingAbility()) {
            reductions.add(castingCostService.getCyclingAbilityCostReduction(gameData, playerId), false);
        }
        if (ability.isNinjutsuAbility()) {
            reductions.add(castingCostService.getNinjutsuAbilityCostReduction(gameData, playerId), false);
        }
        change += castingCostService.addOwnActivationCostModifiers(gameData, reductions, ability,
                new AmountContext(playerId, null, null, xValue, 0, false, null, List.of(), card), manaCost != null);
        ManaCost cost = new ManaCost(manaCost == null ? "{0}" : manaCost);
        int xAndIncreases = xValue * cost.getXSymbolCount() + change;
        return change - reductions.amountOff(
                cost.getGenericCost() + xAndIncreases, cost.getManaValue() + xAndIncreases);
    }

    /** Refuses a payment for a ninjutsu ability other than its attacker's, at position 0. */
    private static void requireNinjutsuPayment(ActivationRequest request) {
        for (CostPayment payment : request.costPayments()) {
            CostKey key = payment.key();
            if (!key.equals(CostKey.ability(0))) {
                throw new IllegalStateException("That ability has no cost " + key);
            }
        }
    }

    /**
     * The attacking creature {@code playerId} controls that {@code payment} names to pay the attacker cost of
     * {@code ability}, a ninjutsu ability of the resolved {@code source}: an unblocked attacker (CR 702.49a), or one
     * matching the ability's own predicate (Zareth San's unblocked attacking Rogue).
     */
    private Permanent ninjutsuAttacker(GameData gameData, UUID playerId, ActivationSources.ResolvedSource source,
                                       ActivatedAbility ability, CostPayment payment) {
        String name = source.zone() == Zone.LIBRARY ? "Library ninjutsu" : "Ninjutsu";
        payment.requireFits(Takes.ONE, Takes.NONE, Takes.NONE, Takes.NONE);
        UUID attackerId = payment.permanentId();
        if (attackerId == null) {
            throw new IllegalStateException(name + " requires an unblocked attacking creature to return");
        }
        Permanent attacker = gameData.playerBattlefields.getOrDefault(playerId, List.of()).stream()
                .filter(permanent -> permanent.getId().equals(attackerId))
                .findFirst()
                .orElse(null);
        PermanentPredicate attackerPredicate = ability.getNinjutsuAttackerPredicate() != null
                ? ability.getNinjutsuAttackerPredicate() : new PermanentIsUnblockedAttackingPredicate();
        if (attacker == null
                || !predicateEvaluationService.matchesPermanentPredicate(gameData, attacker, attackerPredicate)) {
            throw new IllegalStateException(name + " requires an unblocked attacker you control");
        }
        return attacker;
    }

    /**
     * Pays a ninjutsu ability's attacker cost: {@code attacker} returns to its owner's hand, or is shuffled into its
     * owner's library for library ninjutsu; the abilities that triggers wait above the ability (CR 603.3).
     *
     * @return the player, planeswalker or battle {@code attacker} was attacking, which the ninja enters attacking
     *         (CR 702.49c)
     */
    private UUID returnNinjutsuAttacker(GameData gameData, ActivationSources.ResolvedSource source,
                                       Permanent attacker) {
        int stackBefore = gameData.stack.size();
        UUID attackTargetId = attacker.getAttackTarget();
        if (source.zone() == Zone.LIBRARY) {
            permanentRemovalService.shufflePermanentIntoOwnerLibrary(gameData, attacker);
        } else {
            permanentRemovalService.removePermanentToHand(gameData, attacker);
            gameLogService.append(gameData, GameLog.cardThen(attacker.getCard(), " is returned to its owner's hand."));
        }
        AbilityActivationService.deferActivatedAbilityCostTriggers(gameData, stackBefore);
        return attackTargetId;
    }

    /**
     * The effects of {@code ability} once its costs are paid; ninjutsu's records the player, planeswalker or battle the
     * returned attacker was attacking, which the card enters attacking (CR 702.49c).
     */
    private static List<CardEffect> resolutionEffects(ActivatedAbility ability, UUID attackTargetId) {
        List<CardEffect> effects = AbilityStackEntryFactory.resolutionEffects(ability);
        if (attackTargetId == null) {
            return effects;
        }
        return effects.stream()
                .map(effect -> switch (effect) {
                    case LibraryNinjutsuEffect libraryNinjutsu ->
                            new LibraryNinjutsuEffect(libraryNinjutsu.manaCost(), attackTargetId);
                    case NinjutsuEffect ignored -> new NinjutsuEffect(attackTargetId);
                    default -> effect;
                })
                .toList();
    }

    private static void requireOwnObject(Player player, UUID ownerId) {
        if (!player.getId().equals(ownerId)) {
            throw new IllegalStateException("You cannot activate that ability");
        }
    }
}
