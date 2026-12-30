package com.github.laxika.magicalvibes.service.ability;

import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationRequest;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.CardNames;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.model.DepartureBatch;
import com.github.laxika.magicalvibes.model.DepartureIntent;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.PendingActivation;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.SelectionCount;
import com.github.laxika.magicalvibes.model.effect.ActivationCostModifierEffect;
import com.github.laxika.magicalvibes.model.effect.PayMulticoloredSourceManaCost;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.service.cost.ExileCardsFromGraveyardCostHandler;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.ForageCost;
import com.github.laxika.magicalvibes.model.effect.RemoveCounterFromSourceCost;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.HandCardCost;
import com.github.laxika.magicalvibes.service.battlefield.DepartureService;
import com.github.laxika.magicalvibes.service.cost.ChosenPermanentsCostHandler;
import com.github.laxika.magicalvibes.service.cost.CostContext;
import com.github.laxika.magicalvibes.service.cost.CostHandler;
import com.github.laxika.magicalvibes.service.cost.CostHandlerRegistry;
import com.github.laxika.magicalvibes.service.cost.CostObjects;
import com.github.laxika.magicalvibes.service.cost.CostQuestion;
import com.github.laxika.magicalvibes.service.cost.PaidCost;
import com.github.laxika.magicalvibes.service.cost.PermanentSacrificePaymentSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.LifeSupport;
import com.github.laxika.magicalvibes.service.event.GameMutationCoordinator;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.text.ChoiceOption;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.model.filter.StackEntryPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.StackEntryManaValueEqualsXPredicate;
import com.github.laxika.magicalvibes.model.effect.TapCreaturesForManaCost;
import com.github.laxika.magicalvibes.model.effect.WaterbendCost;
import com.github.laxika.magicalvibes.service.GameActionException;
import com.github.laxika.magicalvibes.service.cost.ForageCostHandler;
import com.github.laxika.magicalvibes.service.cost.ChosenCountersCostHandler;
import com.github.laxika.magicalvibes.service.cost.CounterPaymentSupport;
import com.github.laxika.magicalvibes.service.cost.WaterbendCostHandler;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;
import java.util.function.IntPredicate;
import java.util.stream.Stream;

/**
 * The costs of an activated ability other than its mana cost, as the {@link AbilityActivationPipeline} pays them: the
 * ability's {@link CostEffect}s in order, the one at position {@code i} paid with the objects an
 * {@link ActivationRequest} names under {@link CostKey#ability(int) CostKey.ability(i)}, through its
 * {@link CostHandler}. Cost modifiers ({@link ActivationCostModifierEffect}) belong to the mana cost, so they take no
 * objects and no handler pays them.
 *
 * <p>Every cost is checked before any is paid (CR 601.2h via 602.2b). A cost whose objects the request doesn't name
 * yet is chosen first: unasked when there is no choice, otherwise by asking the player, one prompt at a time. The open
 * prompt holds the request in {@link GameData#pendingActivation}, and the answer makes the activation again with the
 * object added; nothing is paid until every object is chosen.
 */
@Service
public class ActivationCosts {

    /** Why an ability whose mana neither mana nor waterbend taps can pay can't be activated. */
    static final String CANNOT_WATERBEND =
            "Not enough mana or untapped artifacts and creatures to pay waterbend cost";

    private final CostHandlerRegistry costHandlerRegistry;
    private final LifeSupport lifeSupport;
    private final DepartureService departureService;
    private final PlayerInputService playerInputService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final GameMutationCoordinator mutationCoordinator;
    private final GameQueryService gameQueryService;
    private final PermanentSacrificePaymentSupport sacrificeSupport;
    private final CounterPaymentSupport counterPaymentSupport;

    public ActivationCosts(CostHandlerRegistry costHandlerRegistry, @Lazy LifeSupport lifeSupport,
                           @Lazy DepartureService departureService, @Lazy PlayerInputService playerInputService,
                           @Lazy InteractionHandlerRegistry interactionHandlerRegistry,
                           @Lazy GameMutationCoordinator mutationCoordinator,
                           @Lazy GameQueryService gameQueryService,
                           @Lazy PermanentSacrificePaymentSupport sacrificeSupport,
                           @Lazy CounterPaymentSupport counterPaymentSupport) {
        this.counterPaymentSupport = counterPaymentSupport;
        this.gameQueryService = gameQueryService;
        this.sacrificeSupport = sacrificeSupport;
        this.costHandlerRegistry = costHandlerRegistry;
        this.lifeSupport = lifeSupport;
        this.departureService = departureService;
        this.playerInputService = playerInputService;
        this.interactionHandlerRegistry = interactionHandlerRegistry;
        this.mutationCoordinator = mutationCoordinator;
    }

    /** The costs of {@code ability} in order; {@link CostKey#ability(int)} names each by its position here. */
    static List<CostEffect> costsOf(ActivatedAbility ability) {
        return ability.getEffects().stream()
                .filter(CostEffect.class::isInstance)
                .map(CostEffect.class::cast)
                .toList();
    }

    /** Whether a handler pays {@code cost}: a change to the mana cost has none. */
    private boolean paidByHandler(CostEffect cost) {
        return costHandlerRegistry.find(cost).isPresent();
    }

    /** Whether {@code cost} is paid here with the objects chosen for it, not with the mana or by its route. */
    private boolean paidWithObjects(CostEffect cost) {
        return paidByHandler(cost) && !paidWithMana(cost) && !paidByRoute(cost);
    }

    /**
     * Whether {@code cost} is part of the ability's mana payment, paid through its handler with the mana and before
     * it ({@link #payWithMana}) rather than with the costs paid after the mana: one mana of a kind the pool must hold
     * ({Z}).
     */
    static boolean paidWithMana(CostEffect cost) {
        return cost instanceof PayMulticoloredSourceManaCost;
    }

    /**
     * Pays the costs of {@code costs} that are part of the mana payment ({@link #paidWithMana}) through their
     * handlers, as the ability's mana is paid and before the rest of it, so the mana they take isn't spent on it.
     */
    void payWithMana(CostContext context, List<CostEffect> costs, int xValue) {
        for (CostEffect cost : costs) {
            if (paidWithMana(cost)) {
                payWithHandler(context, cost, xValue, CostObjects.NONE);
            }
        }
    }

    /**
     * Why {@code ability} can't be activated because one of its {@code costs} can't be paid with the X {@code xValue},
     * whatever objects would be chosen for it, asked before any of them is chosen (CR 601.2h via 602.2b, 118.3); empty
     * when each can be. Every route asks this, a permanent's activation and the AI's dry run of one too:
     * {@code context} names the permanent whose ability it is, or none for an ability of a card in another zone.
     * Mana is asked apart from these, a waterbend's among it.
     */
    Optional<GameText> checkPayable(CostContext context, ActivatedAbility ability, List<CostEffect> costs,
                                    int xValue) {
        context = context.withAbility(ability);
        List<CostObjects> nothingChosen = Collections.nCopies(costs.size(), CostObjects.NONE);
        for (int part = 0; part < costs.size(); part++) {
            CostEffect cost = costs.get(part);
            if (paidByHandler(cost)) {
                Optional<GameText> refusal = cannotPay(besideOthers(context, costs, nothingChosen, part), cost,
                        xValue);
                if (refusal.isPresent()) {
                    return refusal;
                }
            }
        }
        return Optional.empty();
    }

    /**
     * The greatest X {@code ability}'s costs other than mana could be paid with now, 0 when they can't be paid at all,
     * or empty when none of them depends on X.
     */
    public OptionalInt greatestPayableX(CostContext context, ActivatedAbility ability) {
        List<CostEffect> costs = costsOf(ability);
        int unpayable = 1 << 20;
        if (checkPayable(context, ability, costs, unpayable).isEmpty()) {
            return OptionalInt.empty();
        }
        int payable = 0;
        while (unpayable - payable > 1) {
            int middle = (payable + unpayable) / 2;
            if (checkPayable(context, ability, costs, middle).isEmpty()) {
                payable = middle;
            } else {
                unpayable = middle;
            }
        }
        return OptionalInt.of(payable);
    }

    /** The cards of its payer's graveyard {@code cost} could exile. */
    List<Card> graveyardCardsFor(CostContext context, ExileCardsFromGraveyardCost cost, int xValue) {
        return costHandlerRegistry.handlerFor(cost).candidates(context, cost, xValue).graveyardCards();
    }

    /**
     * {@code context} for the cost at {@code part} of {@code costs}, with the permanents the others take with the
     * {@code objects} chosen for them so far: one permanent can't pay two costs that both take it (CR 118.3).
     */
    private CostContext besideOthers(CostContext context, List<CostEffect> costs, List<CostObjects> objects,
                                     int part) {
        Set<UUID> taken = new HashSet<>();
        for (int other = 0; other < costs.size(); other++) {
            if (other != part && paidWithObjects(costs.get(other))) {
                taken.addAll(taken(context, costs.get(other),
                        other < objects.size() ? objects.get(other) : CostObjects.NONE));
            }
        }
        return taken.isEmpty() ? context : context.withTaken(taken);
    }

    private <C extends CostEffect> List<UUID> taken(CostContext context, C cost, CostObjects named) {
        return costHandlerRegistry.handlerFor(cost).taken(context, cost, objectsFor(context, cost, named));
    }

    private <C extends CostEffect> Optional<GameText> cannotPay(CostContext context, C cost, int xValue) {
        return costHandlerRegistry.handlerFor(cost).cannotPay(context, cost, xValue);
    }

    private Permanent sourcePermanent(CostContext context) {
        return context.sourcePermanentId() == null ? null
                : gameQueryService.findPermanentById(context.gameData(), context.sourcePermanentId());
    }

    /** Forage's side "exile three cards from your graveyard", an "[A] or [B]" cost's first side (CR 701.61a). */
    static final int FORAGE_GRAVEYARD_SIDE = 0;

    /** Forage's side "sacrifice a Food", an "[A] or [B]" cost's second side (CR 701.61a). */
    static final int FORAGE_FOOD_SIDE = 1;

    /**
     * A cost of an activation and the key its request names the objects paying it under: an ability's own cost at its
     * position among its costs ({@link CostKey#ability(int)}), or a cost a permanent imposes on it
     * ({@link CostKey.Group#IMPOSED}).
     */
    record KeyedCost(CostKey key, CostEffect cost) {
    }

    /** {@code costs}, an ability's own costs in order, each keyed by its position among them. */
    static List<KeyedCost> keyed(List<CostEffect> costs) {
        List<KeyedCost> keyed = new ArrayList<>(costs.size());
        for (int part = 0; part < costs.size(); part++) {
            keyed.add(new KeyedCost(CostKey.ability(part), costs.get(part)));
        }
        return keyed;
    }

    /** The costs of {@code costs}, in order. */
    static List<CostEffect> costsOf(List<KeyedCost> costs) {
        return costs.stream().map(KeyedCost::cost).toList();
    }

    /**
     * Whether its route pays {@code cost} as part of the ability's mana payment, with objects it names itself: the
     * creatures a {@link TapCreaturesForManaCost} taps (named among the request's targets). No object is chosen for it
     * here and {@link #pay} skips it.
     */
    static boolean paidByRoute(CostEffect cost) {
        return cost instanceof TapCreaturesForManaCost;
    }

    /**
     * The most generic mana of an ability's total cost taps could pay for its waterbend costs among {@code costs}
     * (CR 701.67a), 0 when it has none.
     */
    int mostWaterbendTaps(CostContext context, List<CostEffect> costs, int xValue) {
        int most = 0;
        for (CostEffect cost : costs) {
            if (cost instanceof WaterbendCost waterbend) {
                most += waterbendHandler(waterbend).mostTaps(context, waterbend, xValue);
            }
        }
        return most;
    }

    /** The permanents that could be tapped for the waterbend costs among {@code costs}. */
    List<UUID> waterbendCandidates(CostContext context, List<CostEffect> costs, int xValue) {
        return costs.stream().filter(WaterbendCost.class::isInstance).map(WaterbendCost.class::cast)
                .flatMap(cost -> waterbendHandler(cost).candidates(context, cost, xValue).permanentIds().stream())
                .distinct().toList();
    }

    /** The generic mana the permanents {@code objects} names for the waterbend costs among {@code costs} pay. */
    static int waterbendTaps(List<CostEffect> costs, List<CostObjects> objects) {
        int taps = 0;
        for (int part = 0; part < costs.size(); part++) {
            if (costs.get(part) instanceof WaterbendCost) {
                taps += objects.get(part).permanentIds().size();
            }
        }
        return taps;
    }

    /**
     * The generic mana of a total cost: that of {@code cost} ({@code null}: none) with the X {@code xValue}, and
     * {@code change} more, less when negative. Waterbend taps pay no more than this, whatever reduced it.
     */
    static int genericMana(ManaCost cost, int xValue, int change) {
        return Math.max(0, change + (cost == null ? 0
                : cost.getGenericCost() - cost.getUnusedReduction() + xValue * cost.getXSymbolCount()));
    }

    private WaterbendCostHandler waterbendHandler(WaterbendCost cost) {
        return (WaterbendCostHandler) (CostHandler<?>) costHandlerRegistry.handlerFor(cost);
    }

    /**
     * The artifacts and creatures tapped for {@code cost}, each paying for one generic mana of it: those {@code request}
     * names, or the only ones that can be when there is no choice; {@code null} once the player is asked.
     */
    private CostObjects chooseWaterbendTaps(CostContext context, WaterbendCost cost, CostKey key,
                                            ActivationRequest request, int xValue, IntPredicate manaPayable) {
        if (request.names(key)) {
            CostObjects named = validated(context, cost, xValue,
                    CostObjects.permanents(request.payment(key).permanentIds()));
            if (!manaPayable.test(named.permanentIds().size())) {
                throw new IllegalStateException("The mana left of the waterbend cost can't be paid with those taps");
            }
            return named;
        }
        WaterbendCostHandler.Taps taps = waterbendHandler(cost).taps(context, cost, xValue, manaPayable)
                .orElseThrow(() -> new IllegalStateException(CANNOT_WATERBEND));
        if (taps.forced()) {
            return CostObjects.permanents(taps.fewest());
        }
        String count = taps.least() == taps.most() ? String.valueOf(taps.least())
                : taps.least() == 0 ? "up to " + taps.most() : taps.least() + " to " + taps.most();
        return askForPermanents(context, request, key, taps.candidates(), taps.most(), taps.fewest(),
                sourcePrompt(context, " — choose " + count
                        + " untapped artifacts and creatures to tap for waterbend. Each pays for {1}."));
    }

    /**
     * Whether {@code cost} is paid with permanents chosen one at a time, judged by its
     * {@link ChosenPermanentsCostHandler}.
     */
    boolean takesChosenPermanents(CostEffect cost) {
        return paidWithObjects(cost)
                && costHandlerRegistry.handlerFor(cost) instanceof ChosenPermanentsCostHandler<CostEffect> handler
                && handler.oneByOne(cost);
    }

    /** Whether an activation takes the objects that pay {@code cost} from its request. */
    private boolean takesChosenObjects(CostContext context, CostEffect cost, int xValue) {
        return takesChosenPermanents(cost) || paidWithObjects(cost)
                && costHandlerRegistry.handlerFor(cost).question(context, cost, xValue).isPresent();
    }

    /**
     * Refuses a request naming objects for a cost of {@code costs} that takes none ({@link #takesChosenObjects}), or
     * for a cost the activation doesn't have; a forage cost's entry may name either side it is paid with.
     */
    void requireListedPayments(CostContext context, ActivationRequest request, List<KeyedCost> costs) {
        for (CostPayment payment : request.costPayments()) {
            CostKey key = payment.key();
            boolean listed = costs.stream().anyMatch(keyed -> key.choosesAlternative()
                    ? keyed.cost() instanceof ForageCost && keyed.key().group() == key.group()
                    && keyed.key().part() == key.part()
                    : keyed.key().equals(key) && takesChosenObjects(context, keyed.cost(), request.x()));
            if (!listed) {
                throw new IllegalStateException("That ability has no cost " + key);
            }
        }
    }

    /**
     * The kinds of counter an activation's request names for its counter costs, read in cost order, one each time the
     * payer has a kind to choose.
     */
    private static final class CounterKinds {

        private final List<CounterType> named;
        private int next;

        private CounterKinds(List<CounterType> named) {
            this.named = named;
        }

        /** The next kind named, one of {@code options}, or {@code null} when the payer hasn't chosen it yet. */
        private CounterType next(List<CounterType> options) {
            if (next >= named.size()) {
                return null;
            }
            CounterType kind = named.get(next++);
            if (!options.contains(kind)) {
                throw new IllegalStateException("Can't remove a " + kind + " counter for that cost");
            }
            return kind;
        }
    }

    /**
     * The objects that pay each of {@code costs} with the X {@code xValue}, or {@code null} when the player is asked
     * first: the prompt is open and {@link GameData#pendingActivation} holds {@code request}, the answer making the
     * activation again with it added. Each cost is chosen in order: the objects {@code request} names for it, or those
     * chosen unasked where there is no choice; the objects of each are checked against it as soon as it has them all,
     * before anything is paid (CR 601.2h via 602.2b), and no permanent pays two costs that both take it. A cost
     * whose objects the ability names itself, or that its route pays with the mana, takes {@link CostObjects#NONE} here.
     *
     * @param manaPayable whether the player can pay the ability's mana with that many of its generic mana paid by
     *                    waterbend taps
     */
    List<CostObjects> chooseObjects(CostContext context, List<KeyedCost> costs, ActivationRequest request,
                                    int xValue, IntPredicate manaPayable) {
        CounterKinds counterKinds = new CounterKinds(request.chosenCounterTypes());
        List<CostObjects> objects = new ArrayList<>(costs.size());
        List<CostEffect> effects = costsOf(costs);
        for (KeyedCost keyed : costs) {
            CostContext beside = besideOthers(context, effects, objects, objects.size());
            requireFree(beside, keyed.cost(), request.payment(keyed.key()));
            CostObjects chosen = choose(beside, keyed.cost(), keyed.key(), request, xValue, counterKinds,
                    manaPayable);
            if (chosen == null) {
                return null;
            }
            objects.add(chosen);
        }
        return objects;
    }

    /** Refuses a permanent {@code payment} names for {@code cost} that both this cost and another one take. */
    private <C extends CostEffect> void requireFree(CostContext context, C cost, CostPayment payment) {
        if (!context.taken().isEmpty() && paidWithObjects(cost)
                && costHandlerRegistry.handlerFor(cost).taken(context, cost,
                CostObjects.permanents(payment.permanentIds())).stream()
                .anyMatch(id -> payment.permanentIds().contains(id) && context.taken().contains(id))) {
            throw new IllegalStateException("That permanent already pays another of the ability's costs");
        }
    }

    private <C extends CostEffect> CostObjects choose(CostContext context, C cost, CostKey key,
                                                      ActivationRequest request, int xValue,
                                                      CounterKinds counterKinds, IntPredicate manaPayable) {
        if (!paidWithObjects(cost)) {
            return CostObjects.NONE;
        }
        return switch (cost) {
            case ForageCost forage -> chooseForage(context, forage, key, request, counterKinds);
            case WaterbendCost waterbend -> chooseWaterbendTaps(context, waterbend, key, request, xValue, manaPayable);
            case ExileCardsFromGraveyardCost exile when exile.oneFromYourGraveyard() ->
                    chooseOneGraveyardCard(context, exile, key, request, xValue);
            case HandCardCost hand -> chooseHandCards(context, hand, key, request, xValue);
            case RemoveCounterFromSourceCost counters when counters.counterType() == CounterType.ANY ->
                    chooseSourceCounterKinds(context, counters, key, request, counterKinds);
            default -> takesChosenPermanents(cost)
                    ? choosePermanents(context, chosenPermanentsHandler(cost), cost, cost, key, request, xValue,
                    counterKinds, false)
                    : chooseTogether(context, cost, key, request, xValue);
        };
    }

    /**
     * Chooses the objects {@code cost} takes all at once, as its handler's {@link CostHandler#question} says: those
     * {@code request} names, every one offered when it takes that many, otherwise asked for; none for a cost without a
     * question.
     */
    private <C extends CostEffect> CostObjects chooseTogether(CostContext context, C cost, CostKey key,
                                                              ActivationRequest request, int xValue) {
        CostQuestion question = costHandlerRegistry.handlerFor(cost).question(context, cost, xValue).orElse(null);
        if (question == null) {
            return CostObjects.NONE;
        }
        // A side of forage named with no objects says only which side is paid.
        boolean sideOnly = key.choosesAlternative() && request.payment(key).isEmpty();
        if (request.names(key) && !sideOnly) {
            return validated(context, cost, xValue, objectsOf(context, request.payment(key)));
        }
        if (question.maximum() == 0) {
            return CostObjects.NONE;
        }
        CostObjects candidates = question.candidates();
        int offered = candidates.size() + candidates.stackCards().size();
        if (offered <= question.minimum() && question.minimumTotalManaValue() == null) {
            return validated(context, cost, xValue, candidates);
        }
        if (offered == 0) {
            return validated(context, cost, xValue, CostObjects.NONE);
        }
        GameText prompt = costPrompt(context, question);
        int most = Math.min(question.maximum(), offered);
        List<Card> mixed = costHandlerRegistry.handlerFor(cost).mixedCandidates(context, cost);
        if (mixed.isEmpty() && !candidates.permanentIds().isEmpty()) {
            return askForPermanents(context, request, key, candidates.permanentIds(), most, null, prompt);
        }
        List<Card> cards = !mixed.isEmpty() ? mixed : Stream.of(candidates.handCards(), candidates.graveyardCards(),
                candidates.exiledCards(), candidates.stackCards()).flatMap(List::stream).toList();
        return ask(context, request, key, new PendingInteraction.CardPick(context.payerId(), cards,
                SelectionCount.atLeast(question.minimum(), most), prompt, new CardChoiceContext.ActivationCost(cost)));
    }

    /** {@code question} as the payer of an activation cost reads it, naming the permanent whose ability it is. */
    private GameText costPrompt(CostContext context, CostQuestion question) {
        GameText.Builder prompt = GameText.builder().text(question.sentence() + " as an activation cost");
        Permanent source = sourcePermanent(context);
        if (source != null) {
            prompt.text(" of ").ref(FaceDownVisibility.ref(context.gameData(), source));
        }
        return prompt.text(".").build();
    }

    /** {@code objects}, once checked against {@code cost} with the X {@code xValue}. */
    private <C extends CostEffect> CostObjects validated(CostContext context, C cost, int xValue,
                                                         CostObjects objects) {
        validate(context, cost, xValue, objects);
        return objects;
    }

    /**
     * Chooses the side of forage the payer pays (CR 701.61a): the one the request names, the only one they can pay,
     * or asked; then the Food it sacrifices or the three graveyard cards it exiles, named under that side.
     */
    private CostObjects chooseForage(CostContext context, ForageCost forage, CostKey key, ActivationRequest request,
                                     CounterKinds counterKinds) {
        ForageCostHandler handler = (ForageCostHandler) costHandlerRegistry.handlerFor(forage);
        boolean hasFood = handler.canSacrificeFood(context, forage);
        boolean hasGraveyardCards = handler.canExileGraveyardCards(context, forage);
        if (!hasFood && !hasGraveyardCards) {
            throw new IllegalStateException("Cannot forage without a Food or three graveyard cards");
        }
        CostKey graveyardSide = CostKey.alternative(key.group(), key.part(), FORAGE_GRAVEYARD_SIDE);
        CostKey foodSide = CostKey.alternative(key.group(), key.part(), FORAGE_FOOD_SIDE);
        if (request.names(graveyardSide) && request.names(foodSide)) {
            throw new IllegalStateException("To forage is to exile three graveyard cards or sacrifice a Food");
        }
        Boolean sacrificeFood = request.names(foodSide) ? Boolean.TRUE
                : request.names(graveyardSide) ? Boolean.FALSE : null;
        if (sacrificeFood == null && hasFood && hasGraveyardCards) {
            return ask(context, request, key, new PendingInteraction.ColorChoice(context.payerId(),
                    context.sourcePermanentId(), null, new ChoiceContext.ActivatedAbilityForageCostChoice(
                    context.payerId()), List.of("Exile three graveyard cards", "Sacrifice a Food"),
                    "Choose how to forage."));
        }
        if (sacrificeFood == null) {
            sacrificeFood = hasFood;
        }
        if (sacrificeFood && !hasFood || !sacrificeFood && !hasGraveyardCards) {
            throw new IllegalStateException("The chosen forage payment cannot be paid");
        }
        CostObjects objects = sacrificeFood
                ? choosePermanents(context, chosenPermanentsHandler(ForageCostHandler.foodSacrifice(forage)),
                ForageCostHandler.foodSacrifice(forage), forage, foodSide, request, 0, counterKinds, true)
                : chooseTogether(context, ForageCostHandler.graveyardExile(), graveyardSide, request, 0);
        return objects == null ? null : validated(context, forage, 0, objects);
    }

    @SuppressWarnings("unchecked")
    private <C extends CostEffect> ChosenPermanentsCostHandler<C> chosenPermanentsHandler(C cost) {
        return (ChosenPermanentsCostHandler<C>) costHandlerRegistry.handlerFor(cost);
    }

    /**
     * Chooses the one card of the payer's graveyard a one-card exile cost takes, named by its index there, always
     * asked for when the request names none.
     */
    private CostObjects chooseOneGraveyardCard(CostContext context, ExileCardsFromGraveyardCost cost, CostKey key,
                                               ActivationRequest request, int xValue) {
        List<Card> graveyard = context.gameData().playerGraveyards.getOrDefault(context.payerId(), List.of());
        List<Card> candidates = costHandlerRegistry.handlerFor(cost).candidates(context, cost, xValue)
                .graveyardCards();
        List<Integer> valid = new ArrayList<>();
        for (int index = 0; index < graveyard.size(); index++) {
            Card card = graveyard.get(index);
            if (candidates.stream().anyMatch(candidate -> candidate == card)) {
                valid.add(index);
            }
        }
        if (!request.names(key)) {
            return ask(context, request, key, new PendingInteraction.GraveyardExileCostChoice(context.payerId(),
                    valid, "Choose a " + ExileCardsFromGraveyardCostHandler.kindOf(cost)
                    + "card from your graveyard to exile as an activation cost."));
        }
        List<Integer> chosen = request.payment(key).graveyardCardIndices();
        if (chosen.size() != 1 || !valid.contains(chosen.getFirst())) {
            throw new IllegalStateException("Invalid graveyard card index");
        }
        return validated(context, cost, xValue, CostObjects.graveyardCards(List.of(graveyard.get(chosen.getFirst()))));
    }

    /**
     * Chooses the cards of the payer's hand a hand-card cost takes, one at a time: every card is chosen before any is
     * paid. A cost whose card's mana value is the X of a target spell with mana value X takes only a card of that
     * spell's mana value (Kozilek, the Great Distortion).
     */
    private CostObjects chooseHandCards(CostContext context, HandCardCost cost, CostKey key,
                                        ActivationRequest request, int xValue) {
        int required = cost.requiredCount(xValue);
        if (required <= 0) {
            return CostObjects.NONE;
        }
        GameData gameData = context.gameData();
        List<Card> hand = gameData.playerHands.getOrDefault(context.payerId(), List.of());
        List<Integer> chosen = request.payment(key).handCardIndices();
        for (int index : chosen) {
            if (index < 0 || index >= hand.size()) {
                throw new IllegalStateException("Invalid hand card index");
            }
        }
        List<Card> payable = costHandlerRegistry.handlerFor(cost).candidates(context, cost, xValue).handCards();
        List<Card> candidates = payable;
        if (cost.sameName() && !chosen.isEmpty()) {
            // The rest have a name in common with every card chosen so far, one that enough cards have.
            List<List<String>> payableNames = payable.stream().map(CardNames::of).toList();
            candidates = payable.stream().filter(card -> CardNames.oneNameGroup(required,
                    Stream.concat(chosen.stream().map(hand::get), Stream.of(card)).map(CardNames::of).toList(),
                    payableNames)).toList();
        }
        Integer spellManaValue = cost.trackManaValue() ? targetSpellManaValue(context, request) : null;
        List<Integer> valid = new ArrayList<>();
        for (int index = 0; index < hand.size(); index++) {
            Card card = hand.get(index);
            if (candidates.contains(card)
                    && (spellManaValue == null || gameData.manaValueOf(card) == spellManaValue)) {
                valid.add(index);
            }
        }
        String label = cost.label() != null ? cost.label() + " " : "";
        int remaining = required - chosen.size();
        if (remaining > 0) {
            List<Integer> choosable = valid.stream().filter(index -> !chosen.contains(index)).toList();
            if (choosable.size() < remaining) {
                throw new IllegalStateException(chosen.isEmpty()
                        ? "Must " + cost.payVerb() + " a " + label + "card to activate ability"
                        : "No valid card to discard for the activation cost");
            }
            return ask(context, request, key, new PendingInteraction.DiscardCostChoice(context.payerId(), choosable,
                    "Choose a " + label + "card to " + cost.payVerb() + " as an activation cost"
                            + (required > 1 ? " (" + remaining + " remaining)." : ".")));
        }
        if (!valid.containsAll(chosen)) {
            throw new IllegalStateException("Must " + cost.payVerb() + " a " + label + "card");
        }
        return validated(context, cost, xValue, CostObjects.handCards(chosen.stream().map(hand::get).toList()));
    }

    /**
     * The mana value of the spell {@code request} targets when its ability's target must be a spell with mana value
     * X, which the card its cost discards then has to share; {@code null} otherwise.
     */
    private static Integer targetSpellManaValue(CostContext context, ActivationRequest request) {
        if (context.ability() == null
                || !(context.ability().getTargetFilter() instanceof StackEntryPredicateTargetFilter filter)
                || !(filter.predicate() instanceof StackEntryManaValueEqualsXPredicate)
                || request.targetZone() != Zone.STACK || request.targetId() == null) {
            return null;
        }
        for (StackEntry spell : context.gameData().stack) {
            if (spell.isIdentifiedBy(request.targetId())) {
                return context.gameData().spellManaValueOf(spell);
            }
        }
        return null;
    }

    /**
     * Chooses the kinds of the counters a cost removing counters of any kind from its source removes, when its payer
     * has a choice (several kinds, more counters than it removes), from those {@code counterKinds} names, asking for
     * the next one it doesn't name yet.
     */
    private CostObjects chooseSourceCounterKinds(CostContext context, RemoveCounterFromSourceCost cost, CostKey key,
                                                 ActivationRequest request, CounterKinds counterKinds) {
        Permanent source = sourcePermanent(context);
        GameData gameData = context.gameData();
        if (source == null || gameQueryService.counterReplacements()
                .removableCounterKinds(gameData, source, 1).size() <= 1
                || cost.count() != 1 && gameQueryService.counterReplacements()
                        .removableCounterTotal(gameData, source) <= cost.count()) {
            return CostObjects.NONE;
        }
        int required = cost.count();
        List<CounterType> picked = new ArrayList<>();
        List<CounterType> options = gameQueryService.counterReplacements().removableCounterKinds(gameData, source, 1);
        while (!options.isEmpty()) {
            CounterType next = counterKinds.next(options);
            if (next == null) {
                return askForCounterKind(context, request, key, options, sourcePrompt(context, required > 1
                        ? " - Choose a kind of counter to remove (" + (picked.size() + 1) + " of " + required + ")."
                        : " - Choose a kind of counter to remove."));
            }
            picked.add(next);
            options = required > 1 ? fillForcedCounterKinds(gameData, source, picked, required) : List.of();
        }
        return CostObjects.counters(List.of(), List.copyOf(picked));
    }

    /**
     * Adds to {@code pickedKinds}, the kinds already picked for the counters a cost removes from {@code permanent},
     * every pick left with nothing to choose, until {@code required} are picked. Returns the kinds the payer still
     * chooses the next counter from, or an empty list once every pick is made.
     */
    private List<CounterType> fillForcedCounterKinds(GameData gameData, Permanent permanent,
                                                     List<CounterType> pickedKinds, int required) {
        while (pickedKinds.size() < required) {
            List<CounterType> remainingKinds = gameQueryService.counterReplacements()
                    .removableCounterKinds(gameData, permanent, 1).stream()
                    .filter(kind -> permanent.getCounterCount(kind) > java.util.Collections.frequency(pickedKinds,
                            kind))
                    .toList();
            int remainingCounters = 0;
            for (CounterType kind : remainingKinds) {
                remainingCounters += permanent.getCounterCount(kind)
                        - java.util.Collections.frequency(pickedKinds, kind);
            }
            if (remainingKinds.size() > 1 && remainingCounters > required - pickedKinds.size()) {
                return remainingKinds;
            }
            if (remainingKinds.size() == 1) {
                pickedKinds.add(remainingKinds.getFirst());
            } else {
                for (CounterType kind : remainingKinds) {
                    int available = permanent.getCounterCount(kind) - java.util.Collections.frequency(pickedKinds,
                            kind);
                    for (int i = 0; i < available; i++) {
                        pickedKinds.add(kind);
                    }
                }
            }
        }
        return List.of();
    }

    /**
     * Chooses the permanents {@code cost} takes (CR 601.2h via 602.2b): those {@code request} names, each checked as
     * the next pick once the ones before it are chosen, then unasked while every permanent that may be chosen next is
     * needed, otherwise asking for the next one; for a counter cost, the kind of each counter it removes where there is
     * a choice, from {@code counterKinds}. Returns {@code null} once it asks. Crew and the like may take more creatures
     * than they need: once enough are chosen the payer is offered the rest until they close the cost (CR 702.122a).
     *
     * @param recordedAs  the cost the prompt names ({@code cost}, or the forage whose Food it sacrifices)
     * @param neverForced whether the payer is asked even when only one permanent could be chosen
     */
    private <C extends CostEffect> CostObjects choosePermanents(CostContext context,
                                                                ChosenPermanentsCostHandler<C> handler, C cost,
                                                                CostEffect recordedAs, CostKey key,
                                                                ActivationRequest request, int xValue,
                                                                CounterKinds counterKinds, boolean neverForced) {
        GameData gameData = context.gameData();
        List<UUID> chosen = new ArrayList<>();
        List<CounterType> kinds = new ArrayList<>();
        int remaining = handler.count(context, cost, xValue);
        List<UUID> named = request.payment(key).permanentIds();
        for (UUID permanentId : named) {
            Permanent permanent = costPermanent(gameData, context.payerId(), handler.anyController(cost), permanentId);
            if (!pickPermanent(context, handler, cost, key, xValue, chosen, kinds, permanent, request, counterKinds)) {
                return null;
            }
            remaining -= handler.weight(context, cost, permanent);
        }
        while (remaining > 0) {
            if (!handler.canFinish(context, cost, xValue, chosen, remaining)) {
                throw new IllegalStateException("Not enough permanents remaining");
            }
            List<UUID> choosable = handler.choosableNext(context, cost, xValue, chosen);
            // A counter cost whose payer chooses the kinds of counter removed asks for its permanents, unless one
            // permanent pays a one-pick cost alone, whose kinds are asked without asking for it first.
            boolean kindChoice = handler instanceof ChosenCountersCostHandler<?>
                    && choosable.stream().map(id -> gameQueryService.findPermanentById(gameData, id))
                    .filter(java.util.Objects::nonNull)
                    .anyMatch(candidate -> !counterKindOptions(handler, context, cost, xValue, chosen, kinds,
                            candidate).isEmpty());
            boolean onlyPick = kindChoice && choosable.size() == 1 && chosen.isEmpty()
                    && handler.count(context, cost, xValue) == 1;
            boolean forced = !neverForced
                    && (onlyPick || !kindChoice && handler.forced(context, cost, xValue, chosen, remaining));
            if (!forced) {
                gameData.pendingActivation = new PendingActivation(context.payerId(), request, key);
                playerInputService.beginPermanentChoice(gameData, context.payerId(), choosable,
                        new PermanentChoiceContext.ActivatedAbilityCostChoice(context.sourcePermanentId(), recordedAs, remaining),
                        handler.prompt(cost, chosen, remaining));
                mutationCoordinator.invalidateAllPlayerViews(gameData);
                return null;
            }
            List<UUID> forcedPicks = onlyPick ? choosable : handler.forcedPicks(context, cost, xValue, chosen, remaining);
            if (forcedPicks.isEmpty()) {
                throw new IllegalStateException("Not enough permanents remaining");
            }
            for (UUID permanentId : forcedPicks) {
                Permanent permanent = costPermanent(gameData, context.payerId(), handler.anyController(cost),
                        permanentId);
                if (!pickPermanent(context, handler, cost, key, xValue, chosen, kinds, permanent, request,
                        counterKinds)) {
                    return null;
                }
                remaining -= handler.weight(context, cost, permanent);
            }
        }
        if (handler.mayTakeMore(cost) && !named.isEmpty() && !request.closes(key)) {
            List<UUID> extras = handler.choosableNext(context, cost, xValue, chosen).stream()
                    .filter(id -> {
                        Permanent candidate = gameQueryService.findPermanentById(gameData, id);
                        return candidate == null || !gameQueryService.cantBeChosen(gameData, candidate);
                    })
                    .toList();
            if (!extras.isEmpty()) {
                gameData.pendingActivation = new PendingActivation(context.payerId(), request, key);
                playerInputService.beginAnyTargetChoice(gameData, context.payerId(), extras,
                        List.of(context.payerId()),
                        new PermanentChoiceContext.ActivatedAbilityCostChoice(context.sourcePermanentId(), recordedAs, remaining),
                        "Choose another creature to tap, or choose yourself to finish paying the cost.");
                mutationCoordinator.invalidateAllPlayerViews(gameData);
                return null;
            }
        }
        return handler instanceof ChosenCountersCostHandler<?>
                ? CostObjects.counters(List.copyOf(chosen), java.util.Collections.unmodifiableList(
                new ArrayList<>(kinds)))
                : CostObjects.permanents(List.copyOf(chosen));
    }

    /**
     * The permanent {@code permanentId} named for {@code cost}: one its payer controls, unless the cost takes
     * those of {@code anyController}.
     */
    private Permanent costPermanent(GameData gameData, UUID playerId, boolean anyController, UUID permanentId) {
        Permanent permanent = anyController ? gameQueryService.findPermanentById(gameData, permanentId)
                : gameData.playerBattlefields.getOrDefault(playerId, List.of()).stream()
                .filter(candidate -> candidate.getId().equals(permanentId))
                .findFirst()
                .orElse(null);
        if (permanent == null) {
            throw new IllegalStateException(anyController ? "Invalid target permanent"
                    : "Must choose a permanent you control");
        }
        return permanent;
    }

    /**
     * Adds {@code permanent} to {@code chosen} as the next pick of {@code cost}, with the kinds of counter it removes
     * for a counter cost ({@code null} when there is no choice), asking for a kind {@code counterKinds} doesn't name
     * yet; returns {@code false} once it asks.
     */
    private <C extends CostEffect> boolean pickPermanent(CostContext context, ChosenPermanentsCostHandler<C> handler,
                                                         C cost, CostKey key, int xValue, List<UUID> chosen,
                                                         List<CounterType> kinds, Permanent permanent,
                                                         ActivationRequest request, CounterKinds counterKinds) {
        GameActionException.throwIfPresent(handler.checkNext(context, cost, xValue, chosen, permanent));
        if (handler instanceof ChosenCountersCostHandler<C> counters) {
            List<CounterType> options = counterKindOptions(handler, context, cost, xValue, chosen, kinds, permanent);
            if (options.isEmpty()) {
                kinds.add(null);
            } else {
                int perPick = counters.kindsPerPick(cost, xValue);
                List<CounterType> picked = new ArrayList<>();
                while (!options.isEmpty()) {
                    CounterType kind = counterKinds.next(options);
                    if (kind == null) {
                        askForCounterKind(context, request, key, options, GameText.plain(perPick > 1
                                ? "Choose a kind of counter to remove (" + (picked.size() + 1) + " of " + perPick
                                + ")."
                                : "Choose a kind of counter to remove."));
                        return false;
                    }
                    picked.add(kind);
                    options = perPick > 1 ? fillForcedCounterKinds(context.gameData(), permanent, picked, perPick)
                            : List.of();
                }
                kinds.addAll(picked);
            }
        }
        chosen.add(permanent.getId());
        return true;
    }

    /**
     * The kinds of counter {@code permanent} has left for a counter cost to remove whose payer must choose among them
     * for its next pick, or an empty list when there is no such choice.
     */
    private static <C extends CostEffect> List<CounterType> counterKindOptions(
            ChosenPermanentsCostHandler<C> handler, CostContext context, C cost, int xValue, List<UUID> chosen,
            List<CounterType> kinds, Permanent permanent) {
        if (!(handler instanceof ChosenCountersCostHandler<C> counters)) {
            return List.of();
        }
        return counters.needsKindChoice(context, cost, xValue, chosen, kinds, permanent)
                ? counters.kindsLeft(context, cost, permanent, chosen, kinds) : List.of();
    }

    /** A prompt that begins with the permanent whose ability it is, named only to a reader who may look at it. */
    private GameText sourcePrompt(CostContext context, String rest) {
        Permanent source = sourcePermanent(context);
        return source == null ? GameText.plain(rest)
                : GameText.builder().ref(FaceDownVisibility.ref(context.gameData(), source)).text(rest).build();
    }

    /**
     * Holds {@code request} in {@link GameData#pendingActivation}, waiting on the objects of its cost {@code key}, and
     * asks its payer for them with {@code interaction}; the answer makes the activation again with them.
     *
     * @return {@code null}, as {@link #chooseObjects} does once it asks
     */
    private CostObjects ask(CostContext context, ActivationRequest request, CostKey key,
                            PendingInteraction interaction) {
        context.gameData().pendingActivation = new PendingActivation(context.payerId(), request, key);
        interactionHandlerRegistry.begin(context.gameData(), interaction);
        return null;
    }

    /**
     * Asks for the permanents the cost {@code key} takes at once, up to {@code maximum} of {@code candidates},
     * {@code fewest} being an answer with as few as pay the cost ({@code null}: not known).
     */
    private CostObjects askForPermanents(CostContext context, ActivationRequest request, CostKey key,
                                         List<UUID> candidates, int maximum, List<UUID> fewest, GameText prompt) {
        GameData gameData = context.gameData();
        gameData.pendingActivation = new PendingActivation(context.payerId(), request, key);
        playerInputService.beginMultiPermanentChoice(gameData, context.payerId(), candidates, maximum,
                new MultiPermanentChoiceContext.ActivatedAbilityCostPermanents(fewest), prompt);
        mutationCoordinator.invalidateAllPlayerViews(gameData);
        return null;
    }

    /** Asks for the kind of the next counter the cost {@code key} removes, from {@code options}. */
    private CostObjects askForCounterKind(CostContext context, ActivationRequest request, CostKey key,
                                          List<CounterType> options, GameText prompt) {
        ChoiceContext.ActivationCounterKindChoice choice = new ChoiceContext.ActivationCounterKindChoice(options);
        ask(context, request, key, new PendingInteraction.ColorChoice(context.payerId(), null, null, choice,
                ChoiceOption.plain(choice.options()), prompt));
        mutationCoordinator.invalidateAllPlayerViews(context.gameData());
        return null;
    }

    /**
     * Refuses {@code payment}, the answer to the prompt for the cost {@code key} of {@code costs}, unless its objects
     * pay that cost, so a rejected answer leaves the prompt standing; forage's graveyard side is judged as its exile.
     */
    void requireAnswerPays(CostContext context, List<KeyedCost> costs, CostKey key, CostPayment payment,
                           int xValue) {
        CostEffect cost = costs.stream()
                .filter(keyed -> keyed.key().group() == key.group() && keyed.key().part() == key.part())
                .map(KeyedCost::cost)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("The activation no longer has that cost"));
        if (cost instanceof ForageCost forage && key.choosesAlternative()) {
            cost = key.alternative() == FORAGE_GRAVEYARD_SIDE ? ForageCostHandler.graveyardExile()
                    : ForageCostHandler.foodSacrifice(forage);
        }
        validate(context, cost, xValue, objectsOf(context, payment));
    }

    private <C extends CostEffect> void validate(CostContext context, C cost, int xValue, CostObjects objects) {
        GameActionException.throwIfPresent(costHandlerRegistry.handlerFor(cost).check(context, cost, xValue, objects));
    }

    /**
     * The objects {@code payment} names: indices name cards of the payer's hand and graveyard as they are now, card ids
     * cards in that hand, in any graveyard, in exile or on the stack, or a permanent the payer controls by its card.
     */
    private static CostObjects objectsOf(CostContext context, CostPayment payment) {
        GameData gameData = context.gameData();
        List<Card> hand = gameData.playerHands.getOrDefault(context.payerId(), List.of());
        List<UUID> permanentIds = new ArrayList<>(payment.permanentIds());
        List<Card> handCards = new ArrayList<>(cardsAt(hand, payment.handCardIndices(), "hand"));
        List<Card> graveyardCards = new ArrayList<>(cardsAt(gameData.playerGraveyards.get(context.payerId()),
                payment.graveyardCardIndices(), "graveyard"));
        List<Card> exiledCards = new ArrayList<>();
        List<Card> stackCards = new ArrayList<>();
        for (UUID cardId : payment.cardIds()) {
            Card inHand = cardById(hand, cardId);
            Card inGraveyard = graveyardCard(gameData, cardId);
            ExiledCardEntry exiled = gameData.findExiledCard(cardId);
            Card onStack = cardById(gameData.stack.stream().map(StackEntry::getCard).toList(), cardId);
            if (inHand != null) {
                handCards.add(inHand);
            } else if (inGraveyard != null) {
                graveyardCards.add(inGraveyard);
            } else if (exiled != null) {
                exiledCards.add(exiled.card());
            } else if (onStack != null) {
                stackCards.add(onStack);
            } else {
                permanentIds.add(gameData.playerBattlefields.getOrDefault(context.payerId(), List.of()).stream()
                        .filter(permanent -> permanent.getCard().getId().equals(cardId))
                        .map(Permanent::getId)
                        .findFirst()
                        .orElseThrow(() -> new IllegalStateException("That card is no longer there")));
            }
        }
        return new CostObjects(permanentIds, handCards, graveyardCards, exiledCards, List.of(), stackCards);
    }

    private static Card cardById(List<Card> cards, UUID cardId) {
        return cards.stream().filter(card -> card != null && card.getId().equals(cardId)).findFirst().orElse(null);
    }

    private static Card graveyardCard(GameData gameData, UUID cardId) {
        return cardById(gameData.orderedPlayerIds.stream()
                .flatMap(playerId -> gameData.playerGraveyards.getOrDefault(playerId, List.of()).stream()).toList(),
                cardId);
    }

    private static List<Card> cardsAt(List<Card> zone, List<Integer> indices, String zoneName) {
        if (new HashSet<>(indices).size() != indices.size()) {
            throw new IllegalStateException("The same " + zoneName + " card can't pay a cost twice");
        }
        List<Card> cards = new ArrayList<>(indices.size());
        for (int index : indices) {
            if (zone == null || index < 0 || index >= zone.size()) {
                throw new IllegalStateException("Invalid " + zoneName + " card index");
            }
            cards.add(zone.get(index));
        }
        return cards;
    }

    /**
     * Asks, before anything is paid, the death replacement questions (CR 616.1) of the permanents {@code costs}
     * sacrifice with {@code objects} and of the Lich's Duel Mastery their life payments would sacrifice instead
     * (paying life is losing it, CR 119.4). When one is asked, nothing is paid and the activation is to be made again
     * with {@code request} once every answer is in ({@link GameData.ActivationReplay}); the sacrifices then consume
     * the answers.
     *
     * @return {@code true} when the activation stopped to ask
     */
    boolean askDeparturesFirst(CostContext context, List<CostEffect> costs, List<CostObjects> objects,
                               ActivationRequest request) {
        GameData gameData = context.gameData();
        List<DepartureIntent> asked = new ArrayList<>(sacrificed(context, costs, objects).stream()
                .map(DepartureIntent::sacrifice).toList());
        int lifePayment = costs.stream().filter(this::paidByHandler)
                .mapToInt(cost -> costHandlerRegistry.handlerFor(cost).lifePaid(context, cost, request.x())).sum();
        DepartureIntent lifeSacrifice = lifePayment > 0
                ? lifeSupport.lifeLossSacrifice(gameData, context.payerId(), lifePayment) : null;
        if (lifeSacrifice != null && !asked.contains(lifeSacrifice)) {
            asked.add(lifeSacrifice);
        }
        if (asked.isEmpty() || !departureService.askBeforePayment(gameData, DepartureBatch.of(asked))) {
            return false;
        }
        gameData.pendingDeathReplacementChoiceReplay = new GameData.ActivationReplay(context.payer(), request);
        mutationCoordinator.invalidateAllPlayerViews(gameData);
        return true;
    }

    /**
     * Asks, before anything is paid, for the order of the replacements of the counters the activation puts as a cost,
     * {@code loyalty} (a loyalty or spark cost's) and those {@code costs} put with {@code objects}, when it changes how
     * many are put (CR 616.1, 601.2h via 602.2b). When one is asked, {@code request} is held in
     * {@link GameData#pendingActivation} and made again with the counters the orders leave
     * ({@link ActivationRequest#costCounters()}).
     *
     * @return {@code true} when the activation stopped to ask
     */
    boolean askCounterOrderFirst(CostContext context, List<ChoiceContext.PlannedCounters> loyalty,
                                 List<CostEffect> costs, List<CostObjects> objects, int xValue,
                                 ActivationRequest request) {
        if (request.costCounters() != null) {
            return false;
        }
        List<ChoiceContext.PlannedCounters> counters = new ArrayList<>(loyalty);
        for (int part = 0; part < costs.size(); part++) {
            counters.addAll(countersPut(context, costs.get(part), objects.get(part), xValue));
        }
        if (!counterPaymentSupport.askOrder(context.gameData(), counters,
                new ChoiceContext.AfterPlannedCounters.ActivationCost())) {
            return false;
        }
        context.gameData().pendingActivation = new PendingActivation(context.payerId(), request, null);
        return true;
    }

    private <C extends CostEffect> List<ChoiceContext.PlannedCounters> countersPut(
            CostContext context, C cost, CostObjects named, int xValue) {
        return !paidByHandler(cost) ? List.of() : costHandlerRegistry.handlerFor(cost)
                .countersPut(context, cost, xValue, objectsFor(context, cost, named));
    }

    /**
     * What paying an activation's costs left: each cost's payment at its position ({@link PaidCost#NOTHING} for one
     * no handler paid), and the X of the ability once they are paid.
     */
    record Payment(List<PaidCost> paid, int xValue) {
    }

    /**
     * Pays each of {@code costs} of {@code ability} with its {@code objects}, which were checked before anything was
     * paid, through its handler (CR 601.2h via 602.2b): first every cost that has no random element and moves no card
     * from a library to a public zone, in order, the permanents sacrificed for every cost sacrificed together as one
     * event at the end of them (CR 603.10a: their dies triggers see one another leave), then the random and library
     * ones. A cost named with no objects takes those the ability names for it itself
     * ({@link CostHandler#ownObjects}): its source, the permanent that granted it, the Equipment attached to it. The objects of one cost move together, as
     * one batch of events, so a "one or more" trigger sees them once (The Gitrog Monster); the abilities a payment
     * triggers wait until the ability is on the stack (CR 603.3). A cost no handler pays is paid by its route.
     *
     * @param xValue the ability's X as its costs are paid; a cost that gives the ability its X ("X is the discarded
     *               card's mana value", "the sacrificed creature's power", "the number of counters removed") sets it
     *               for the costs after it and for the ability
     */
    Payment pay(CostContext context, List<CostEffect> costs, int xValue, List<CostObjects> objects) {
        GameData gameData = context.gameData();
        List<PaidCost> paid = new ArrayList<>(java.util.Collections.nCopies(costs.size(), PaidCost.NOTHING));
        List<Integer> sacrifices = sacrificingParts(context, costs, objects);
        List<Integer> paidLast = new ArrayList<>();
        int abilityX = xValue;
        for (int part = 0; part < costs.size(); part++) {
            CostEffect cost = costs.get(part);
            if (!paidWithObjects(cost) || sacrifices.contains(part)) {
                continue;
            }
            if (costHandlerRegistry.handlerFor(cost).paidLast(cost)) {
                paidLast.add(part);
            } else {
                abilityX = payOne(context, cost, part, abilityX, objectsFor(context, cost, objects.get(part)), paid);
            }
        }
        if (!sacrifices.isEmpty()) {
            int stackBefore = gameData.stack.size();
            int[] runningX = {abilityX};
            sacrificeSupport.together(gameData, () -> {
                for (int part : sacrifices) {
                    CostEffect cost = costs.get(part);
                    PaidCost payment = payWithHandler(context, cost, runningX[0],
                            objectsFor(context, cost, objects.get(part)));
                    paid.set(part, payment);
                    runningX[0] = xAfter(payment, runningX[0]);
                }
                return null;
            });
            abilityX = runningX[0];
            AbilityActivationService.deferActivatedAbilityCostTriggers(gameData, stackBefore);
        }
        for (int part : paidLast) {
            CostEffect cost = costs.get(part);
            abilityX = payOne(context, cost, part, abilityX, objectsFor(context, cost, objects.get(part)),
                    paid);
        }
        return new Payment(List.copyOf(paid), abilityX);
    }

    /** Pays {@code cost} at {@code part} with {@code objects} as one batch of events; returns the ability's X after. */
    private int payOne(CostContext context, CostEffect cost, int part, int xValue, CostObjects objects,
                       List<PaidCost> paid) {
        GameData gameData = context.gameData();
        int stackBefore = gameData.stack.size();
        PaidCost payment;
        gameData.beginSimultaneousEventBatch();
        try {
            payment = payWithHandler(context, cost, xValue, objects);
        } finally {
            gameData.endSimultaneousEventBatch();
        }
        AbilityActivationService.deferActivatedAbilityCostTriggers(gameData, stackBefore);
        paid.set(part, payment);
        return xAfter(payment, xValue);
    }

    /**
     * The objects that pay {@code cost}: those {@code named} for it, or those the ability names for it itself (its
     * source, the permanent that granted it) when nothing is named or only the kinds of counter to remove from them.
     */
    private <C extends CostEffect> CostObjects objectsFor(CostContext context, C cost, CostObjects named) {
        if (!named.isEmpty()) {
            return named;
        }
        CostObjects own = costHandlerRegistry.handlerFor(cost).ownObjects(context, cost);
        return named.counterKinds().isEmpty() ? own : CostObjects.counters(own.permanentIds(), named.counterKinds());
    }

    /** The permanents paying {@code costs} with {@code objects} sacrifices, in the order they are named. */
    List<UUID> sacrificed(CostContext context, List<CostEffect> costs, List<CostObjects> objects) {
        return sacrificingParts(context, costs, objects).stream()
                .flatMap(part -> sacrificed(context, costs.get(part), objects.get(part)).stream()).toList();
    }

    private <C extends CostEffect> List<UUID> sacrificed(CostContext context, C cost, CostObjects named) {
        return !paidWithObjects(cost) ? List.of()
                : costHandlerRegistry.handlerFor(cost).sacrificed(context, cost, objectsFor(context, cost, named));
    }

    /**
     * The positions of the costs of {@code costs} that sacrifice permanents when paid with {@code objects}, in the
     * order the one event of their sacrifices names them: the source first and the permanent that granted the ability
     * last.
     */
    private List<Integer> sacrificingParts(CostContext context, List<CostEffect> costs, List<CostObjects> objects) {
        List<Integer> source = new ArrayList<>();
        List<Integer> chosen = new ArrayList<>();
        List<Integer> granter = new ArrayList<>();
        for (int part = 0; part < costs.size(); part++) {
            List<UUID> ids = sacrificed(context, costs.get(part), objects.get(part));
            if (!ids.isEmpty()) {
                (context.sourcePermanentId() != null && ids.contains(context.sourcePermanentId()) ? source
                        : ids.equals(context.granter().permanentIds()) ? granter : chosen).add(part);
            }
        }
        return Stream.of(source, chosen, granter).flatMap(List::stream).toList();
    }

    /** The ability's X once a cost is paid as {@code payment}: the one the payment gives, else {@code xValue}. */
    private static int xAfter(PaidCost payment, int xValue) {
        return payment.xValue() != null ? payment.xValue() : xValue;
    }

    private <C extends CostEffect> PaidCost payWithHandler(CostContext context, C cost, int xValue,
                                                           CostObjects objects) {
        return costHandlerRegistry.handlerFor(cost).pay(context, cost, xValue, objects);
    }
}
