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
import com.github.laxika.magicalvibes.model.effect.CraftMaterialCost;
import com.github.laxika.magicalvibes.model.effect.ExileArtifactsWithTotalManaValueCost;
import com.github.laxika.magicalvibes.model.effect.ExileInstantOrSorcerySpellCost;
import com.github.laxika.magicalvibes.model.effect.PayMulticoloredSourceManaCost;
import com.github.laxika.magicalvibes.model.effect.RevealChosenPlayerCost;
import com.github.laxika.magicalvibes.model.effect.RevealSourceChosenSubtypeCost;
import com.github.laxika.magicalvibes.model.effect.RevealTwoCardsSharingColorCost;
import com.github.laxika.magicalvibes.model.effect.RevealXCardsFromHandCost;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.service.cost.CraftMaterialCostHandler;
import com.github.laxika.magicalvibes.service.cost.RevealXCardsFromHandCostHandler;
import com.github.laxika.magicalvibes.model.effect.SacrificeSourceEquipmentCost;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.CollectEvidenceCost;
import com.github.laxika.magicalvibes.model.effect.DiscardRandomCardCost;
import com.github.laxika.magicalvibes.model.effect.ExileSourceEquipmentCost;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardOfGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardOfLibraryCost;
import com.github.laxika.magicalvibes.model.effect.ForageCost;
import com.github.laxika.magicalvibes.model.effect.MillControllerCost;
import com.github.laxika.magicalvibes.model.effect.PutCardExiledWithSourceIntoGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.PutCardsFromGraveyardOnBottomOfLibraryCost;
import com.github.laxika.magicalvibes.model.effect.PutCounterOnSourceCost;
import com.github.laxika.magicalvibes.model.effect.PutOpponentOwnedExiledCardIntoGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.RemoveCounterFromGrantingPermanentCost;
import com.github.laxika.magicalvibes.model.effect.RemoveCounterFromSourceCost;
import com.github.laxika.magicalvibes.model.effect.RemoveOneOrMoreCountersFromSourceCost;
import com.github.laxika.magicalvibes.model.effect.RemoveTimeCounterFromPermanentOrSuspendedCardCost;
import com.github.laxika.magicalvibes.model.effect.RemoveXCountersFromSourceCost;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;
import com.github.laxika.magicalvibes.model.effect.TapEnchantedPermanentCost;
import com.github.laxika.magicalvibes.model.effect.TapGrantingEquipmentCost;
import com.github.laxika.magicalvibes.model.effect.UnattachSourceEquipmentCost;
import com.github.laxika.magicalvibes.model.effect.UntapMultiplePermanentsCost;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.HandCardCost;
import com.github.laxika.magicalvibes.model.effect.PayLifeCost;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.service.battlefield.DepartureService;
import com.github.laxika.magicalvibes.service.cost.ChosenPermanentsCostHandler;
import com.github.laxika.magicalvibes.service.cost.CostContext;
import com.github.laxika.magicalvibes.service.cost.CostHandler;
import com.github.laxika.magicalvibes.service.cost.CostHandlerRegistry;
import com.github.laxika.magicalvibes.service.cost.CostObjects;
import com.github.laxika.magicalvibes.service.cost.OptionCosts;
import com.github.laxika.magicalvibes.service.cost.PaidCost;
import com.github.laxika.magicalvibes.service.cost.PayLifeCostHandler;
import com.github.laxika.magicalvibes.service.cost.PermanentSacrificePaymentSupport;
import com.github.laxika.magicalvibes.service.cost.SacrificeCostHandler;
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
import com.github.laxika.magicalvibes.model.effect.HandRevealCost;
import com.github.laxika.magicalvibes.model.effect.SacrificeDistinctNamePermanentsCost;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentsSequenceCost;
import com.github.laxika.magicalvibes.model.effect.TapMultiplePermanentsCost;
import com.github.laxika.magicalvibes.model.effect.TapTwoCreaturesSharingTypeCost;
import com.github.laxika.magicalvibes.model.effect.PowerBasedTapCost;
import com.github.laxika.magicalvibes.model.effect.ExilePermanentCost;
import com.github.laxika.magicalvibes.model.effect.UnattachEquipmentFromSourceCost;
import com.github.laxika.magicalvibes.model.effect.ReturnPermanentToHandCost;
import com.github.laxika.magicalvibes.model.effect.RemoveCounterFromControlledPermanentCost;
import com.github.laxika.magicalvibes.model.effect.RemoveCounterFromControlledCreatureCost;
import com.github.laxika.magicalvibes.model.effect.RemoveOneOrMoreCountersFromControlledPermanentsCost;
import com.github.laxika.magicalvibes.model.effect.PutCounterOnControlledCreatureCost;
import com.github.laxika.magicalvibes.service.GameActionException;
import com.github.laxika.magicalvibes.service.cost.ForageCostHandler;
import com.github.laxika.magicalvibes.service.cost.RevealTwoCardsSharingColorCostHandler;
import com.github.laxika.magicalvibes.service.cost.ChosenCountersCostHandler;
import com.github.laxika.magicalvibes.service.cost.CounterPaymentSupport;
import com.github.laxika.magicalvibes.service.cost.WaterbendCostHandler;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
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

    /** Whether {@code cost} takes no objects and no handler pays it: a change to the mana cost. */
    private static boolean paidOutsideHandlers(CostEffect cost) {
        return cost instanceof ActivationCostModifierEffect;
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
        // A special action isn't an ability, so a rule against paying life for abilities that aren't mana abilities
        // (Karn's Sylex) doesn't stop its life payment.
        boolean manaAbility = AbilityActivationService.isManaAbility(ability) || ability.isSpecialAction();
        context = context.withAbility(ability);
        for (CostEffect cost : costs) {
            if (!paidOutsideHandlers(cost) && costHandlerRegistry.find(cost).isPresent()) {
                Optional<GameText> refusal = checkPayable(context, ability, cost, xValue, manaAbility);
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

    @SuppressWarnings("unchecked")
    private <C extends CostEffect> Optional<GameText> checkPayable(CostContext context, ActivatedAbility ability,
                                                                   C cost, int xValue, boolean manaAbility) {
        CostHandler<C> handler = costHandlerRegistry.handlerFor(cost);
        GameData gameData = context.gameData();
        return switch (cost) {
            case ExileCardsFromGraveyardCost exile when exile.anyNumberForm() || exile.allForm() -> Optional.empty();
            case ExileCardsFromGraveyardCost exile when exile.oneFromYourGraveyard() -> {
                yield refuseUnless(!handler.candidates(context, cost, xValue).graveyardCards().isEmpty(), "No "
                        + AbilityActivationService.graveyardExileFilterLabel(exile.requiredType(), exile.predicate())
                        + "card in graveyard to exile");
            }
            case ExileCardsFromGraveyardCost exile when exile.fromSingleGraveyard() -> refuseUnlessCanPay(handler,
                    context, cost, xValue, "Not enough matching cards in a single graveyard to exile");
            case ExileCardsFromGraveyardCost exile -> {
                int needed = exile.xForm()
                        ? Math.max(xValue, exile.requireAtLeastOne() ? 1 : 0) : exile.count();
                yield refuseUnless(handler.candidates(context, cost, xValue).graveyardCards().size() >= needed,
                        "Not enough matching "
                                + AbilityActivationService.graveyardExileFilterLabel(exile.requiredType(),
                                exile.xForm() ? null : exile.predicate())
                                + "cards in graveyard to exile (need " + needed + ")");
            }
            case HandCardCost hand -> {
                String label = hand.label() != null ? hand.label() + " " : "";
                yield refuseUnless(
                        handler.candidates(context, cost, xValue).handCards().size() >= hand.requiredCount(xValue),
                        "Must " + hand.payVerb() + " a " + label + "card to activate ability");
            }
            // Karn's Sylex prohibits paying life for an ability that isn't a mana ability only.
            case PayLifeCost life -> lifeCostHandler().check(context, life, xValue, manaAbility);
            case SacrificeSelfCost ignored -> {
                Permanent source = sourcePermanent(context);
                if (source != null && !gameQueryService.canSacrificePermanentForCosts(gameData, source)) {
                    yield Optional.of(GameText.plain(
                            "Players can't sacrifice this permanent to activate abilities"));
                }
                yield handler.check(context, cost, xValue, CostObjects.NONE);
            }
            case ForageCost ignored -> refuseUnlessCanPay(handler, context, cost, xValue,
                    "Cannot forage without a Food or three graveyard cards");
            case RemoveTimeCounterFromPermanentOrSuspendedCardCost ignored -> refuseUnlessCanPay(handler, context, cost,
                    xValue, "No permanent you control or suspended card you own has a time counter to remove");
            case ExileTopCardOfGraveyardCost ignored -> refuseUnlessCanPay(handler, context, cost, xValue,
                    "No card in graveyard to exile");
            case PutCardExiledWithSourceIntoGraveyardCost ignored -> refuseUnlessCanPay(handler, context, cost, xValue,
                    "No card is exiled with this permanent");
            case PutOpponentOwnedExiledCardIntoGraveyardCost ignored -> refuseUnlessCanPay(handler, context, cost, xValue,
                    "No card an opponent owns is in exile");
            case PutCardsFromGraveyardOnBottomOfLibraryCost bottom -> refuseUnlessCanPay(handler, context, cost, xValue,
                    "Not enough cards in graveyard to pay the library cost (need " + bottom.count() + ")");
            case CollectEvidenceCost evidence -> refuseUnlessCanPay(handler, context, cost, evidence.minimumManaValue(),
                    "Not enough value in graveyard to pay the evidence cost (need " + evidence.minimumManaValue()
                            + ")");
            case DiscardRandomCardCost random -> {
                if (gameData.playerHands.getOrDefault(context.payerId(), List.of()).size() < random.count()) {
                    yield Optional.of(GameText.plain("Must have " + random.count()
                            + " cards to discard at random to activate ability"));
                }
                yield handler.check(context, cost, xValue, CostObjects.NONE);
            }
            case RemoveXCountersFromSourceCost all when all.all() -> Optional.empty();
            case RemoveCounterFromSourceCost ignored ->
                    handler.check(context, cost, xValue, ownObjects(context, cost, ability));
            case RemoveCounterFromGrantingPermanentCost ignored ->
                    handler.check(context, cost, xValue, ownObjects(context, cost, ability));
            case RemoveXCountersFromSourceCost ignored ->
                    handler.check(context, cost, xValue, ownObjects(context, cost, ability));
            case RemoveOneOrMoreCountersFromSourceCost ignored ->
                    handler.check(context, cost, xValue, ownObjects(context, cost, ability));
            case ExileSourceEquipmentCost ignored -> handler.check(context, cost, 0, ownObjects(context, cost, ability));
            case UnattachSourceEquipmentCost ignored ->
                    handler.check(context, cost, 0, ownObjects(context, cost, ability));
            case TapGrantingEquipmentCost ignored -> handler.check(context, cost, 0, ownObjects(context, cost, ability));
            case SacrificeSourceEquipmentCost ignored ->
                    handler.check(context, cost, 0, ownObjects(context, cost, ability));
            case TapEnchantedPermanentCost ignored -> handler.check(context, cost, xValue, CostObjects.NONE);
            case MillControllerCost ignored -> handler.check(context, cost, xValue, CostObjects.NONE);
            case ExileTopCardOfLibraryCost ignored -> handler.check(context, cost, xValue, CostObjects.NONE);
            case PutCounterOnSourceCost ignored -> handler.check(context, cost, 0, CostObjects.NONE);
            case ExileArtifactsWithTotalManaValueCost artifacts -> refuseUnlessCanPay(handler, context, cost, xValue,
                    "Must control at least " + artifacts.minimumCount() + " other artifacts to exile as a cost");
            case CraftMaterialCost craft -> refuseUnlessCanPay(handler, context, cost, xValue,
                    ((CraftMaterialCostHandler) handler).cannotPayMessage(craft));
            case ExileInstantOrSorcerySpellCost spell -> refuseUnlessCanPay(handler, context, cost, xValue,
                    spell.anySpell() ? "No spell you control to exile from the stack"
                            : "No instant or sorcery spell you control to exile from the stack");
            case RevealTwoCardsSharingColorCost ignored -> refuseUnlessCanPay(handler, context, cost, xValue,
                    "Must reveal two cards that share a color to activate ability");
            case RevealXCardsFromHandCost reveal -> refuseUnlessCanPay(handler, context, cost, xValue,
                    ((RevealXCardsFromHandCostHandler) handler).cannotPayMessage(context, reveal, xValue));
            case RevealChosenPlayerCost ignored -> handler.check(context, cost, xValue, CostObjects.NONE);
            case RevealSourceChosenSubtypeCost ignored -> handler.check(context, cost, xValue, CostObjects.NONE);
            case SacrificePermanentCost sacrifice when sacrifice.halfForm() -> throw new IllegalStateException(
                    "Sacrificing half the matching permanents is a spell's additional cost only");
            default -> {
                if (handler instanceof ChosenPermanentsCostHandler<?> chosen) {
                    if (cost instanceof SacrificePermanentCost sacrifice && sacrifice.sacrificesChosenCreature()
                            && !gameQueryService.canSacrificeCreaturesForCosts(gameData)) {
                        yield Optional.of(GameText.plain(
                                "Players can't sacrifice creatures to activate abilities"));
                    }
                    ChosenPermanentsCostHandler<C> permanents = (ChosenPermanentsCostHandler<C>) chosen;
                    yield permanents.canPay(context, cost, xValue) ? Optional.empty()
                            : Optional.of(GameText.plain(permanents.cannotPayMessage(context, cost, xValue)));
                }
                yield handler.canPay(context, cost, xValue) ? Optional.empty()
                        : handler.check(context, cost, xValue, CostObjects.NONE)
                        .or(() -> Optional.of(GameText.plain("That activation cost can't be paid")));
            }
        };
    }

    private static <C extends CostEffect> Optional<GameText> refuseUnlessCanPay(
            CostHandler<C> handler, CostContext context, C cost, int xValue, String message) {
        return refuseUnless(handler.canPay(context, cost, xValue), message);
    }

    private static Optional<GameText> refuseUnless(boolean payable, String message) {
        return payable ? Optional.empty() : Optional.of(GameText.plain(message));
    }

    /**
     * The objects {@code ability} names for {@code cost} itself, which aren't chosen: the permanent that granted the
     * ability for a cost on the granting Equipment or removing counters from the granting permanent (the permanent
     * whose ability it is, for unattaching its own Equipment), none otherwise.
     */
    static CostObjects ownObjects(CostContext context, CostEffect cost, ActivatedAbility ability) {
        UUID granter = ability.getGrantSourcePermanentId();
        return switch (cost) {
            case RemoveCounterFromGrantingPermanentCost ignored -> permanentsOf(granter);
            case RemoveXCountersFromSourceCost counters when counters.fromGrantingEquipment() -> permanentsOf(granter);
            case ExileSourceEquipmentCost ignored -> permanentsOf(granter);
            case TapGrantingEquipmentCost ignored -> permanentsOf(granter);
            case SacrificeSourceEquipmentCost ignored -> permanentsOf(granter);
            case UnattachSourceEquipmentCost ignored ->
                    permanentsOf(granter != null ? granter : context.sourcePermanentId());
            default -> CostObjects.NONE;
        };
    }

    private static CostObjects permanentsOf(UUID permanentId) {
        return permanentId == null ? CostObjects.NONE : CostObjects.permanents(List.of(permanentId));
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
        return askForPermanents(context, request, key, taps.candidates(), taps.most(), taps.fewest(), " — choose "
                + count + " untapped artifacts and creatures to tap for waterbend. Each pays for {1}.");
    }

    /**
     * Whether a permanent's ability takes the objects of {@code cost} from its request: a cost naming cards of a hand,
     * a graveyard, exile or the stack, permanents chosen one at a time or together, the permanent or suspended card a
     * time counter comes off, the side of forage it pays, or the artifacts and creatures tapped for waterbend.
     */
    static boolean takesChosenObjects(CostEffect cost) {
        return cost instanceof ForageCost
                || cost instanceof WaterbendCost
                || cost instanceof ExileCardsFromGraveyardCost
                || cost instanceof CollectEvidenceCost
                || cost instanceof PutCardsFromGraveyardOnBottomOfLibraryCost
                || cost instanceof ExileInstantOrSorcerySpellCost
                || cost instanceof HandCardCost
                || cost instanceof PutCardExiledWithSourceIntoGraveyardCost
                || cost instanceof PutOpponentOwnedExiledCardIntoGraveyardCost
                || cost instanceof HandRevealCost
                || cost instanceof RevealTwoCardsSharingColorCost
                || cost instanceof RemoveTimeCounterFromPermanentOrSuspendedCardCost
                || cost instanceof ExileArtifactsWithTotalManaValueCost
                || cost instanceof SacrificePermanentCost
                || cost instanceof CraftMaterialCost
                || takesChosenPermanents(cost);
    }

    /**
     * Whether {@code cost} is paid with permanents chosen one at a time, judged by its
     * {@link ChosenPermanentsCostHandler}: sacrificing, tapping, untapping, exiling or returning permanents, unattaching
     * an Equipment, or putting or removing counters on permanents its payer chooses.
     */
    static boolean takesChosenPermanents(CostEffect cost) {
        if (cost instanceof SacrificePermanentCost sacrifice) {
            return switch (sacrifice.form()) {
                case EXACTLY, ALL, X -> true;
                case ANY_NUMBER -> false;
                case HALF_ROUNDED_UP -> throw new IllegalStateException(
                        "Sacrificing half the matching permanents is a spell's additional cost only");
            };
        }
        return cost instanceof SacrificeDistinctNamePermanentsCost || cost instanceof SacrificePermanentsSequenceCost
                || cost instanceof TapMultiplePermanentsCost || cost instanceof UntapMultiplePermanentsCost
                || cost instanceof TapTwoCreaturesSharingTypeCost || cost instanceof PowerBasedTapCost
                || cost instanceof ExilePermanentCost || cost instanceof UnattachEquipmentFromSourceCost
                || cost instanceof ReturnPermanentToHandCost toHand && !toHand.anyController() && !toHand.anyNumber()
                || cost instanceof RemoveCounterFromControlledPermanentCost
                || cost instanceof RemoveCounterFromControlledCreatureCost
                || cost instanceof RemoveOneOrMoreCountersFromControlledPermanentsCost
                || cost instanceof PutCounterOnControlledCreatureCost;
    }

    /**
     * Refuses a request naming objects for a cost of {@code costs} that takes none ({@link #takesChosenObjects}), or
     * for a cost the activation doesn't have; a forage cost's entry may name either side it is paid with.
     */
    static void requireListedPayments(ActivationRequest request, List<KeyedCost> costs) {
        for (CostPayment payment : request.costPayments()) {
            CostKey key = payment.key();
            boolean listed = costs.stream().anyMatch(keyed -> key.choosesAlternative()
                    ? keyed.cost() instanceof ForageCost && keyed.key().group() == key.group()
                    && keyed.key().part() == key.part()
                    : keyed.key().equals(key) && takesChosenObjects(keyed.cost()));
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
     * before anything is paid (CR 601.2h via 602.2b), and no permanent is sacrificed for two costs. A cost whose objects
     * the ability names itself, or that its route pays with the mana, takes {@link CostObjects#NONE} here.
     *
     * @param manaPayable whether the player can pay the ability's mana with that many of its generic mana paid by
     *                    waterbend taps
     */
    List<CostObjects> chooseObjects(CostContext context, List<KeyedCost> costs, ActivationRequest request,
                                    int xValue, IntPredicate manaPayable) {
        CounterKinds counterKinds = new CounterKinds(request.chosenCounterTypes());
        List<CostObjects> objects = new ArrayList<>(costs.size());
        for (KeyedCost keyed : costs) {
            CostObjects chosen = choose(context, keyed.cost(), keyed.key(), request, xValue, counterKinds,
                    manaPayable);
            if (chosen == null) {
                return null;
            }
            objects.add(chosen);
        }
        requireDistinctSacrifices(costsOf(costs), objects);
        return objects;
    }

    @SuppressWarnings("unchecked")
    private <C extends CostEffect> CostObjects choose(CostContext context, C cost, CostKey key,
                                                      ActivationRequest request, int xValue,
                                                      CounterKinds counterKinds, IntPredicate manaPayable) {
        if (paidOutsideHandlers(cost) || paidWithMana(cost) || paidByRoute(cost)
                || costHandlerRegistry.find(cost).isEmpty()) {
            return CostObjects.NONE;
        }
        CostHandler<C> handler = costHandlerRegistry.handlerFor(cost);
        CostPayment payment = request.payment(key);
        CostObjects objects = switch (cost) {
            case ForageCost forage -> chooseForage(context, forage, key, request, counterKinds);
            case WaterbendCost waterbend ->
                    chooseWaterbendTaps(context, waterbend, key, request, xValue, manaPayable);
            case ExileCardsFromGraveyardCost exile when exile.anyNumberForm() || exile.allForm() ->
                    throw new IllegalStateException(
                            "Exiling any number of graveyard cards or a whole graveyard is not an activation cost");
            case ExileCardsFromGraveyardCost exile when exile.oneFromYourGraveyard() ->
                    chooseOneGraveyardCard(context, exile, key, request, xValue);
            case ExileCardsFromGraveyardCost exile when exile.xForm() -> {
                List<Card> candidates = handler.candidates(context, cost, xValue).graveyardCards();
                if (!request.names(key) && !candidates.isEmpty()) {
                    yield askForCards(context, request, key, cost, candidates, SelectionCount.upTo(candidates.size()),
                            "Choose any number of cards from your graveyard to exile as an activation cost.");
                }
                CostObjects named = objectsOf(context, cost, payment, xValue);
                if (exile.requireAtLeastOne() && named.graveyardCards().isEmpty()) {
                    throw new IllegalStateException("Must exile at least one card from your graveyard");
                }
                GameActionException.throwIfPresent(handler.check(context, cost, named.graveyardCards().size(), named));
                yield named;
            }
            case ExileCardsFromGraveyardCost exile when exile.fromSingleGraveyard() -> {
                if (payment.isEmpty()) {
                    List<Card> candidates = handler.candidates(context, cost, xValue).graveyardCards();
                    if (candidates.isEmpty()) {
                        throw new IllegalStateException("Not enough matching cards in a single graveyard to exile");
                    }
                    yield askForCards(context, request, key, cost, candidates,
                            SelectionCount.exactly(exile.count()), exile.count() == 1
                            ? "Choose a card from a graveyard to exile as an activation cost."
                            : "Choose " + exile.count() + " "
                            + AbilityActivationService.graveyardExileFilterLabel(exile.requiredType(), null)
                            + "cards from a single graveyard to exile as an activation cost.");
                }
                yield validated(context, cost, xValue, objectsOf(context, cost, payment, xValue));
            }
            case ExileCardsFromGraveyardCost exile -> chooseSeveralGraveyardCards(context, exile, key, request, xValue);
            case CollectEvidenceCost evidence -> {
                int value = evidence.minimumManaValue();
                if (!request.names(key)) {
                    if (!handler.canPay(context, cost, value)) {
                        throw new IllegalStateException("Not enough cards in graveyard to pay the evidence cost");
                    }
                    List<Card> candidates = handler.candidates(context, cost, value).graveyardCards();
                    String valueLabel = evidence.manaSymbolColor() == null ? "mana value"
                            : evidence.manaSymbolColor().name().toLowerCase() + " mana symbols";
                    yield askForCards(context, request, key, cost, candidates, SelectionCount.upTo(candidates.size()),
                            "Choose cards with total " + valueLabel + " at least " + value
                                    + " from your graveyard to exile as an activation cost.");
                }
                yield validated(context, cost, value, objectsOf(context, cost, payment, value));
            }
            case PutCardsFromGraveyardOnBottomOfLibraryCost bottom -> {
                if (!request.names(key)) {
                    yield askForCards(context, request, key, cost,
                            context.gameData().playerGraveyards.getOrDefault(context.payerId(), List.of()),
                            SelectionCount.exactly(bottom.count()), "Choose " + bottom.count()
                                    + " cards from your graveyard to put on the bottom of your library.");
                }
                yield validated(context, cost, xValue, objectsOf(context, cost, payment, xValue));
            }
            case ExileInstantOrSorcerySpellCost spell -> {
                List<Card> spells = handler.candidates(context, cost, 0).stackCards();
                List<UUID> spellIds = spells.stream().map(Card::getId).toList();
                UUID named = oneCardId(payment, key);
                if (named == null) {
                    yield askForCards(context, request, key, cost, spells, SelectionCount.exactly(1), spell.anySpell()
                            ? "Choose a spell you control to exile as an activation cost."
                            : "Choose an instant or sorcery spell you control to exile as an activation cost.");
                }
                if (!spellIds.contains(named)) {
                    throw new IllegalStateException(spell.anySpell()
                            ? "Selected spell is no longer on the stack"
                            : "Selected instant or sorcery spell is no longer on the stack");
                }
                yield validated(context, cost, xValue,
                        CostObjects.stackCards(List.of(spells.get(spellIds.indexOf(named)))));
            }
            case HandCardCost hand -> chooseHandCards(context, hand, key, request, xValue);
            case PutCardExiledWithSourceIntoGraveyardCost ignored -> chooseExiledCard(context, cost, key, request,
                    "No card is exiled with this permanent", "Selected card is no longer exiled with this permanent",
                    "Choose a card exiled with this permanent to put into its owner's graveyard as an activation cost.");
            case PutOpponentOwnedExiledCardIntoGraveyardCost ignored -> chooseExiledCard(context, cost, key, request,
                    "No card an opponent owns is in exile", "Selected card is no longer available in exile",
                    "Choose a card an opponent owns from exile to put into that player's graveyard as an activation"
                            + " cost.");
            case HandRevealCost ignored -> {
                if (!request.names(key) && xValue > 0) {
                    yield askToReveal(context, request, key, cost,
                            handler.candidates(context, cost, xValue).handCards(), xValue);
                }
                yield validated(context, cost, xValue, objectsOf(context, cost, payment, xValue));
            }
            case RevealTwoCardsSharingColorCost ignored -> {
                if (!request.names(key)) {
                    List<List<Card>> pairs = ((RevealTwoCardsSharingColorCostHandler) handler).pairs(context);
                    if (pairs.size() > 1) {
                        yield askToReveal(context, request, key, cost,
                                pairs.stream().flatMap(List::stream).distinct().toList(), 2);
                    }
                    yield validated(context, cost, 0, CostObjects.handCards(pairs.getFirst()));
                }
                yield validated(context, cost, 0, objectsOf(context, cost, payment, 0));
            }
            case RemoveTimeCounterFromPermanentOrSuspendedCardCost ignored -> {
                CostObjects candidates = handler.candidates(context, cost, 0);
                List<Card> cards = timeCounterCards(context, candidates);
                UUID named = oneCardId(payment, key);
                if (named == null && cards.size() > 1) {
                    yield askForCards(context, request, key, cost, cards, SelectionCount.exactly(1),
                            "Choose a permanent you control or suspended card you own"
                                    + " to remove a time counter from as a cost.");
                }
                yield validated(context, cost, xValue, timeCounterObject(context, candidates,
                        named != null ? named : cards.getFirst().getId()));
            }
            case ExileArtifactsWithTotalManaValueCost artifacts -> {
                List<UUID> candidates = handler.candidates(context, cost, 0).permanentIds();
                boolean choice = candidates.size() > 1
                        && (artifacts.allowsAdditionalArtifacts() || candidates.size() > artifacts.minimumCount());
                if (!request.names(key) && choice) {
                    yield askForPermanents(context, request, key, candidates, candidates.size(), " — choose "
                            + (artifacts.allowsAdditionalArtifacts() ? "one or more other artifacts"
                            : "exactly " + artifacts.minimumCount() + " other artifacts") + " to exile as a cost.");
                }
                yield validated(context, cost, 0, CostObjects.permanents(request.names(key)
                        ? payment.permanentIds() : candidates));
            }
            case SacrificePermanentCost sacrifice when sacrifice.anyNumberForm() -> {
                List<UUID> candidates = handler.candidates(context, cost, 0).permanentIds();
                if (!request.names(key) && !candidates.isEmpty()) {
                    int maximum = Math.min(sacrifice.count(), candidates.size());
                    yield askForPermanents(context, request, key, candidates, maximum,
                            sacrifice.count() != Integer.MAX_VALUE
                                    ? " — choose up to " + maximum + " permanents to sacrifice as a cost."
                                    : " — choose any number of permanents to sacrifice as a cost.");
                }
                yield validated(context, cost, 0, CostObjects.permanents(payment.permanentIds()));
            }
            case SacrificePermanentCost sacrifice when sacrifice.allForm() -> {
                if (request.names(key)) {
                    throw new IllegalStateException("That cost sacrifices every matching permanent");
                }
                yield CostObjects.permanents(handler.candidates(context, cost, xValue).permanentIds());
            }
            case CraftMaterialCost craft -> {
                CraftMaterialCostHandler craftHandler = (CraftMaterialCostHandler) handler;
                List<Card> candidates = craftHandler.candidateCards(context, craft);
                if (!request.names(key) && candidates.size() > craft.minimumCount()) {
                    yield askForCards(context, request, key, cost, candidates, SelectionCount.atLeast(
                            craft.minimumCount(),
                            craft.allowsAdditionalMaterials() ? candidates.size() : craft.minimumCount()),
                            sourcePrompt(context, " - choose " + craftHandler.prompt(craft) + "."));
                }
                yield validated(context, cost, 0, craftHandler.materialsNamed(context, request.names(key)
                        ? payment.cardIds() : candidates.stream().map(Card::getId).toList()));
            }
            case RemoveCounterFromSourceCost counters when counters.counterType() == CounterType.ANY ->
                    chooseSourceCounterKinds(context, counters, key, request, counterKinds);
            default -> takesChosenPermanents(cost)
                    ? choosePermanents(context, (ChosenPermanentsCostHandler<C>) handler, cost, cost, key, request,
                    xValue, counterKinds, false)
                    : CostObjects.NONE;
        };
        return objects;
    }

    /** {@code objects}, once checked against {@code cost} with the X {@code xValue}. */
    private <C extends CostEffect> CostObjects validated(CostContext context, C cost, int xValue,
                                                         CostObjects objects) {
        validate(context, cost, xValue, objects);
        return objects;
    }

    /** The one card {@code payment} names by id, or {@code null} when it names none. */
    private static UUID oneCardId(CostPayment payment, CostKey key) {
        if (payment.cardIds().size() > 1) {
            throw new IllegalStateException("The cost " + key + " takes one card");
        }
        return payment.cardIds().isEmpty() ? null : payment.cardIds().getFirst();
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
                : chooseSeveralGraveyardCards(context, ForageCostHandler.graveyardExile(), graveyardSide,
                request, 0);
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
                    valid, "Choose a " + AbilityActivationService.graveyardExileFilterLabel(cost.requiredType(),
                    cost.predicate()) + "card from your graveyard to exile as an activation cost."));
        }
        List<Integer> chosen = request.payment(key).graveyardCardIndices();
        if (chosen.size() != 1 || !valid.contains(chosen.getFirst())) {
            throw new IllegalStateException("Invalid graveyard card index");
        }
        return validated(context, cost, xValue, CostObjects.graveyardCards(List.of(graveyard.get(chosen.getFirst()))));
    }

    /**
     * Chooses the cards of the payer's graveyard a cost exiling several of them takes: those the request names, or the
     * first ones offered when there is no choice, otherwise asked for.
     */
    private CostObjects chooseSeveralGraveyardCards(CostContext context, ExileCardsFromGraveyardCost cost,
                                                    CostKey key, ActivationRequest request, int xValue) {
        CostPayment payment = request.payment(key);
        if (!payment.isEmpty()) {
            return validated(context, cost, xValue, objectsOf(context, cost, payment, xValue));
        }
        List<Card> candidates = costHandlerRegistry.handlerFor(cost).candidates(context, cost, xValue)
                .graveyardCards();
        if (candidates.size() < cost.count()) {
            throw new IllegalStateException("Not enough matching cards in graveyard to exile");
        }
        if (candidates.size() > cost.count()) {
            return askForCards(context, request, key, cost, candidates, SelectionCount.exactly(cost.count()),
                    "Choose " + cost.count() + " cards from your graveyard to exile as an activation cost.");
        }
        return validated(context, cost, xValue, CostObjects.graveyardCards(candidates));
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
     * Chooses the exiled card a cost putting one into its owner's graveyard takes: the one named, the only one, or
     * asked for with {@code prompt}.
     */
    private <C extends CostEffect> CostObjects chooseExiledCard(
            CostContext context, C cost, CostKey key, ActivationRequest request, String noneMessage,
            String goneMessage, String prompt) {
        List<Card> candidates = costHandlerRegistry.handlerFor(cost).candidates(context, cost, 0).exiledCards();
        List<UUID> cardIds = candidates.stream().map(Card::getId).toList();
        if (cardIds.isEmpty()) {
            throw new IllegalStateException(noneMessage);
        }
        UUID named = oneCardId(request.payment(key), key);
        if (named == null && cardIds.size() > 1) {
            return askForCards(context, request, key, cost, candidates, SelectionCount.exactly(1), prompt);
        }
        UUID cardId = named != null ? named : cardIds.getFirst();
        if (!cardIds.contains(cardId)) {
            throw new IllegalStateException(goneMessage);
        }
        return validated(context, cost, 0, CostObjects.exiledCards(List.of(candidates.get(cardIds.indexOf(cardId)))));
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
            Permanent permanent = costPermanent(gameData, context.payerId(), cost, permanentId);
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
                Permanent permanent = costPermanent(gameData, context.payerId(), cost, permanentId);
                if (!pickPermanent(context, handler, cost, key, xValue, chosen, kinds, permanent, request,
                        counterKinds)) {
                    return null;
                }
                remaining -= handler.weight(context, cost, permanent);
            }
        }
        if (cost instanceof PowerBasedTapCost && !named.isEmpty() && !request.closes(key)) {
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
     * The permanent {@code permanentId} named for {@code cost}: one its payer controls, unless the cost untaps an
     * opponent's permanents or unattaches an Equipment.
     */
    private Permanent costPermanent(GameData gameData, UUID playerId, CostEffect cost, UUID permanentId) {
        boolean anyController = cost instanceof UntapMultiplePermanentsCost untap && untap.opponentControlled()
                || cost instanceof UnattachEquipmentFromSourceCost;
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

    /** Asks for {@code count} of {@code cards} to pay {@code cost}, the cost {@code key}. */
    private CostObjects askForCards(CostContext context, ActivationRequest request, CostKey key, CostEffect cost,
                                    List<Card> cards, SelectionCount count, GameText prompt) {
        return ask(context, request, key, new PendingInteraction.CardPick(context.payerId(), cards, count, prompt,
                new CardChoiceContext.ActivationCost(cost)));
    }

    private CostObjects askForCards(CostContext context, ActivationRequest request, CostKey key, CostEffect cost,
                                    List<Card> cards, SelectionCount count, String prompt) {
        return askForCards(context, request, key, cost, cards, count, GameText.plain(prompt));
    }

    /** Asks for {@code count} of {@code candidates}, cards of the payer's hand, to reveal for {@code cost}. */
    private CostObjects askToReveal(CostContext context, ActivationRequest request, CostKey key, CostEffect cost,
                                    List<Card> candidates, int count) {
        Permanent source = sourcePermanent(context);
        GameText.Builder prompt = GameText.builder()
                .text("Choose " + (count == 1 ? "a card" : count + " cards") + " to reveal from your hand");
        if (source != null) {
            prompt.text(" for ").ref(FaceDownVisibility.ref(context.gameData(), source));
        }
        return askForCards(context, request, key, cost, candidates, SelectionCount.exactly(count),
                prompt.text(".").build());
    }

    /** The card of each of {@code candidates}, what a time counter may be removed from: permanents, then exiled cards. */
    private List<Card> timeCounterCards(CostContext context, CostObjects candidates) {
        List<Card> cards = new ArrayList<>();
        for (UUID permanentId : candidates.permanentIds()) {
            cards.add(gameQueryService.findPermanentById(context.gameData(), permanentId).getCard());
        }
        cards.addAll(candidates.exiledCards());
        return cards;
    }

    /** The permanent or exiled card of {@code candidates} whose card is {@code cardId}. */
    private CostObjects timeCounterObject(CostContext context, CostObjects candidates, UUID cardId) {
        int at = timeCounterCards(context, candidates).stream().map(Card::getId).toList().indexOf(cardId);
        if (at < 0) {
            throw new IllegalStateException("Chosen permanent or suspended card is no longer valid");
        }
        int permanents = candidates.permanentIds().size();
        return at < permanents ? CostObjects.permanents(List.of(candidates.permanentIds().get(at)))
                : CostObjects.exiledCards(List.of(candidates.exiledCards().get(at - permanents)));
    }

    /** Asks for the permanents the cost {@code key} takes at once, up to {@code maximum} of {@code candidates}. */
    private CostObjects askForPermanents(CostContext context, ActivationRequest request, CostKey key,
                                         List<UUID> candidates, int maximum, String prompt) {
        return askForPermanents(context, request, key, candidates, maximum, null, prompt);
    }

    /**
     * As {@link #askForPermanents(CostContext, ActivationRequest, CostKey, List, int, String)}, {@code fewest} being an
     * answer with as few permanents as pay the cost.
     */
    private CostObjects askForPermanents(CostContext context, ActivationRequest request, CostKey key,
                                         List<UUID> candidates, int maximum, List<UUID> fewest, String prompt) {
        GameData gameData = context.gameData();
        gameData.pendingActivation = new PendingActivation(context.payerId(), request, key);
        playerInputService.beginMultiPermanentChoice(gameData, context.payerId(), candidates, maximum,
                new MultiPermanentChoiceContext.ActivatedAbilityCostPermanents(fewest),
                sourcePrompt(context, prompt));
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
        CostObjects objects = switch (cost) {
            case CraftMaterialCost craft -> ((CraftMaterialCostHandler) (CostHandler<?>) costHandlerRegistry
                    .handlerFor(craft)).materialsNamed(context, payment.cardIds());
            case RemoveTimeCounterFromPermanentOrSuspendedCardCost timeCounter -> timeCounterObject(context,
                    costHandlerRegistry.handlerFor(timeCounter).candidates(context, timeCounter, 0), payment.cardId());
            default -> objectsOf(context, cost, payment, xValue);
        };
        int x = cost instanceof CollectEvidenceCost evidence ? evidence.minimumManaValue()
                : cost instanceof ExileCardsFromGraveyardCost exile && exile.xForm() ? objects.graveyardCards().size()
                : cost instanceof RevealTwoCardsSharingColorCost || cost instanceof ExileArtifactsWithTotalManaValueCost
                || cost instanceof SacrificePermanentCost || cost instanceof CraftMaterialCost ? 0 : xValue;
        validate(context, cost, x, objects);
    }

    private <C extends CostEffect> void validate(CostContext context, C cost, int xValue, CostObjects objects) {
        GameActionException.throwIfPresent(costHandlerRegistry.handlerFor(cost).check(context, cost, xValue, objects));
    }

    /**
     * The objects {@code payment} names for {@code cost}: indices name cards of the payer's hand and graveyard as they
     * are now, card ids cards in any graveyard, in exile or on the stack.
     */
    private <C extends CostEffect> CostObjects objectsOf(CostContext context, C cost, CostPayment payment,
                                                         int xValue) {
        GameData gameData = context.gameData();
        if (cost instanceof SacrificePermanentCost sacrifice && sacrifice.allForm() && payment.isEmpty()) {
            return costHandlerRegistry.handlerFor(cost).candidates(context, cost, xValue);
        }
        List<Card> graveyardCards = new ArrayList<>(cardsAt(gameData.playerGraveyards.get(context.payerId()),
                payment.graveyardCardIndices(), "graveyard"));
        List<Card> exiledCards = new ArrayList<>();
        List<Card> stackCards = new ArrayList<>();
        for (UUID cardId : payment.cardIds()) {
            Card inGraveyard = graveyardCard(gameData, cardId);
            if (inGraveyard != null) {
                graveyardCards.add(inGraveyard);
                continue;
            }
            ExiledCardEntry exiled = gameData.findExiledCard(cardId);
            if (exiled != null) {
                exiledCards.add(exiled.card());
                continue;
            }
            stackCards.add(gameData.stack.stream()
                    .map(StackEntry::getCard)
                    .filter(card -> card.getId().equals(cardId))
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException("That card is no longer there")));
        }
        return new CostObjects(payment.permanentIds(),
                cardsAt(gameData.playerHands.get(context.payerId()), payment.handCardIndices(), "hand"),
                graveyardCards, exiledCards, List.of(), stackCards);
    }

    private static Card graveyardCard(GameData gameData, UUID cardId) {
        for (UUID playerId : gameData.orderedPlayerIds) {
            for (Card card : gameData.playerGraveyards.getOrDefault(playerId, List.of())) {
                if (card.getId().equals(cardId)) {
                    return card;
                }
            }
        }
        return null;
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
        List<DepartureIntent> asked = new ArrayList<>();
        int lifePayment = 0;
        for (int part = 0; part < costs.size(); part++) {
            CostEffect cost = costs.get(part);
            if (cost instanceof PayLifeCost life) {
                lifePayment += lifeCostHandler().amount(context, life, request.x());
            } else if (!paidOutsideHandlers(cost)
                    && costHandlerRegistry.handlerFor(cost) instanceof SacrificeCostHandler<?>) {
                objects.get(part).permanentIds().forEach(id -> asked.add(DepartureIntent.sacrifice(id)));
            }
        }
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
    boolean askCounterOrderFirst(CostContext context, ActivatedAbility ability,
                                 List<ChoiceContext.PlannedCounters> loyalty, List<CostEffect> costs,
                                 List<CostObjects> objects, int xValue, ActivationRequest request) {
        if (request.costCounters() != null) {
            return false;
        }
        List<ChoiceContext.PlannedCounters> counters = new ArrayList<>(loyalty);
        for (int part = 0; part < costs.size(); part++) {
            counters.addAll(countersPut(context, ability, costs.get(part), objects.get(part), xValue));
        }
        if (!counterPaymentSupport.askOrder(context.gameData(), counters,
                new ChoiceContext.AfterPlannedCounters.ActivationCost())) {
            return false;
        }
        context.gameData().pendingActivation = new PendingActivation(context.payerId(), request, null);
        return true;
    }

    private <C extends CostEffect> List<ChoiceContext.PlannedCounters> countersPut(
            CostContext context, ActivatedAbility ability, C cost, CostObjects named, int xValue) {
        return costHandlerRegistry.find(cost).isEmpty() ? List.of() : costHandlerRegistry.handlerFor(cost)
                .countersPut(context, cost, xValue, objectsFor(context, ability, cost, named));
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
     * ones. A cost named with no objects takes those the ability names for it itself ({@link #ownObjects}): its
     * source, the permanent that granted it, the Equipment attached to it. The objects of one cost move together, as
     * one batch of events, so a "one or more" trigger sees them once (The Gitrog Monster); the abilities a payment
     * triggers wait until the ability is on the stack (CR 603.3). A cost no handler pays is paid by its route.
     *
     * @param xValue the ability's X as its costs are paid; a cost that gives the ability its X ("X is the discarded
     *               card's mana value", "the sacrificed creature's power", "the number of counters removed") sets it
     *               for the costs after it and for the ability
     */
    Payment pay(CostContext context, ActivatedAbility ability, List<CostEffect> costs, int xValue,
                List<CostObjects> objects) {
        GameData gameData = context.gameData();
        List<PaidCost> paid = new ArrayList<>(java.util.Collections.nCopies(costs.size(), PaidCost.NOTHING));
        List<Integer> sacrifices = new ArrayList<>();
        List<Integer> paidLast = new ArrayList<>();
        int abilityX = xValue;
        for (int part = 0; part < costs.size(); part++) {
            CostEffect cost = costs.get(part);
            if (paidOutsideHandlers(cost) || paidWithMana(cost) || paidByRoute(cost)
                    || costHandlerRegistry.find(cost).isEmpty()) {
                continue;
            }
            CostObjects named = objectsFor(context, ability, cost, objects.get(part));
            if (sacrifices(cost, named)) {
                sacrifices.add(part);
            } else if (paidAfterOthers(cost)) {
                paidLast.add(part);
            } else {
                abilityX = payOne(context, cost, part, abilityX, named, paid);
            }
        }
        if (!sacrifices.isEmpty()) {
            // The source is named first and the Equipment that granted the ability last, as one batch.
            sacrifices.sort(java.util.Comparator.comparingInt(part -> costs.get(part) instanceof SacrificeSelfCost ? 0
                    : costs.get(part) instanceof SacrificeSourceEquipmentCost ? 2 : 1));
            int stackBefore = gameData.stack.size();
            int[] runningX = {abilityX};
            sacrificeSupport.together(gameData, () -> {
                for (int part : sacrifices) {
                    CostEffect cost = costs.get(part);
                    PaidCost payment = payWithHandler(context, cost, runningX[0],
                            objectsFor(context, ability, cost, objects.get(part)));
                    paid.set(part, payment);
                    runningX[0] = xAfter(cost, payment, runningX[0]);
                }
                return null;
            });
            abilityX = runningX[0];
            AbilityActivationService.deferActivatedAbilityCostTriggers(gameData, stackBefore);
        }
        for (int part : paidLast) {
            CostEffect cost = costs.get(part);
            abilityX = payOne(context, cost, part, abilityX, objectsFor(context, ability, cost, objects.get(part)),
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
        return xAfter(cost, payment, xValue);
    }

    /**
     * The objects that pay {@code cost}: those {@code named} for it, or those the ability names for it itself (its
     * source, the permanent that granted it) when nothing is named or only the kinds of counter to remove from them.
     */
    private CostObjects objectsFor(CostContext context, ActivatedAbility ability, CostEffect cost,
                                   CostObjects named) {
        if (!named.isEmpty()) {
            return named;
        }
        CostObjects own = ownObjects(context, cost, ability);
        return named.counterKinds().isEmpty() ? own : CostObjects.counters(own.permanentIds(), named.counterKinds());
    }

    /** Whether paying {@code cost} with {@code objects} sacrifices them. */
    boolean sacrifices(CostEffect cost, CostObjects objects) {
        return cost instanceof SacrificeSelfCost || cost instanceof SacrificeSourceEquipmentCost
                || cost instanceof ForageCost && !objects.permanentIds().isEmpty()
                || costHandlerRegistry.find(cost).orElse(null) instanceof SacrificeCostHandler<?>;
    }

    /**
     * Whether {@code cost} has a random element or moves cards from a library to a public zone, so it is paid after
     * the activation's other costs (CR 601.2h).
     */
    static boolean paidAfterOthers(CostEffect cost) {
        return cost instanceof DiscardRandomCardCost || cost instanceof MillControllerCost
                || cost instanceof ExileTopCardOfLibraryCost;
    }

    /**
     * The ability's X once {@code cost} is paid as {@code payment}: the value the payment read, for a cost that gives
     * the ability its X; {@code xValue} otherwise.
     */
    private static int xAfter(CostEffect cost, PaidCost payment, int xValue) {
        boolean givesX = cost instanceof HandCardCost hand && hand.trackManaValue()
                || cost instanceof SacrificePermanentCost sacrifice && sacrifice.tracksSacrificedValue()
                || cost instanceof SacrificeSelfCost self && self.trackPower()
                || cost instanceof RemoveXCountersFromSourceCost counters && counters.all()
                || cost instanceof ExileArtifactsWithTotalManaValueCost;
        return givesX && payment.xValue() != null ? payment.xValue() : xValue;
    }

    /**
     * Refuses objects that pay two of {@code costs}' sacrifices with one permanent: once sacrificed it is in a
     * graveyard, so it can't pay the other (CR 701.21a, 118.3). This is about an activation's costs only; what several
     * of the costs a spell is cast for share is {@link OptionCosts}'s.
     */
    static void requireDistinctSacrifices(List<CostEffect> costs, List<CostObjects> objects) {
        java.util.Set<UUID> sacrificed = new HashSet<>();
        for (int part = 0; part < costs.size(); part++) {
            CostEffect cost = costs.get(part);
            if (cost instanceof SacrificePermanentCost || cost instanceof ForageCost
                    || cost.sacrificesChosenPermanent()) {
                for (UUID permanentId : objects.get(part).permanentIds()) {
                    if (!sacrificed.add(permanentId)) {
                        throw new IllegalStateException("That permanent is already being sacrificed");
                    }
                }
            }
        }
    }

    private <C extends CostEffect> PaidCost payWithHandler(CostContext context, C cost, int xValue,
                                                           CostObjects objects) {
        return costHandlerRegistry.handlerFor(cost).pay(context, cost, xValue, objects);
    }

    /** Any life cost, to find the life cost's handler by. */
    private static final PayLifeCost LIFE_COST_KEY = new PayLifeCost(0);

    private PayLifeCostHandler lifeCostHandler() {
        return (PayLifeCostHandler) costHandlerRegistry.handlerFor(LIFE_COST_KEY);
    }
}
