package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.amount.CardsInHand;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardsCost;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardOfLibraryCost;
import com.github.laxika.magicalvibes.model.effect.FlipCoinsCost;
import com.github.laxika.magicalvibes.model.effect.GainControlOfPermanentsCost;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.OpponentCreatesTokensCost;
import com.github.laxika.magicalvibes.model.effect.OpponentGainsLifeCost;
import com.github.laxika.magicalvibes.model.effect.PutCounterOnOpponentCreatureCost;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardOfGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.MillControllerCost;
import com.github.laxika.magicalvibes.model.effect.PayEchoCost;
import com.github.laxika.magicalvibes.model.effect.PayEnergyCost;
import com.github.laxika.magicalvibes.model.effect.PutCardsFromGraveyardOnBottomOfLibraryCost;
import com.github.laxika.magicalvibes.model.effect.PutCounterOnSourceCost;
import com.github.laxika.magicalvibes.model.effect.RemoveCounterFromControlledPermanentCost;
import com.github.laxika.magicalvibes.model.effect.RemoveCounterFromSourceCost;
import com.github.laxika.magicalvibes.model.effect.ReturnCardFromGraveyardToHandCost;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPlayerHandEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.GainControlOfTargetEffect;
import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.model.effect.TargetPredicate;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaAbilities;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.ManaSpendContext;
import com.github.laxika.magicalvibes.model.ManaPaidFor;
import com.github.laxika.magicalvibes.model.rules.AttackHistory;
import com.github.laxika.magicalvibes.service.cast.ManaSpendRules;
import com.github.laxika.magicalvibes.service.target.TargetSource;
import com.github.laxika.magicalvibes.service.target.TargetabilityService;
import com.github.laxika.magicalvibes.service.target.ValidTargetService;
import com.github.laxika.magicalvibes.service.effect.GrantedTriggeredAbilitySupport;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TriggerIndex;
import com.github.laxika.magicalvibes.model.effect.PayManaCost;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.amount.ChosenCreatureOrWarpedCardPower;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.effect.AdditionalCombatPhaseEffect;
import com.github.laxika.magicalvibes.model.effect.AllowPlayMatchingCardsFromGraveyardThisTurnEffect;
import com.github.laxika.magicalvibes.model.effect.AirbendTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.BoardWipeEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.CreatureBoostEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.SourceControllerDrawsCost;
import com.github.laxika.magicalvibes.model.effect.DiscardHandCost;
import com.github.laxika.magicalvibes.model.effect.DiscardRandomCardCost;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.TapMultiplePermanentsCost;
import com.github.laxika.magicalvibes.model.effect.LandDropCost;
import com.github.laxika.magicalvibes.model.effect.PutCardFromHandOnTopOfLibraryCost;
import com.github.laxika.magicalvibes.model.effect.ReturnPermanentToHandCost;
import com.github.laxika.magicalvibes.model.effect.SacrificeCreaturesWithTotalPowerCost;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.DamageFromSourceCost;
import com.github.laxika.magicalvibes.model.effect.AnyOfCost;
import com.github.laxika.magicalvibes.model.effect.PayLifeCost;
import com.github.laxika.magicalvibes.model.effect.CounterSpellEffect;
import com.github.laxika.magicalvibes.model.effect.TokenCreatingEffect;
import com.github.laxika.magicalvibes.model.effect.DamageDealingEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DealDividedDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DivisionMode;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.PhaseOutEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilter;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAttackedThisTurnPredicate;
import com.github.laxika.magicalvibes.model.effect.CardDrawingEffect;
import com.github.laxika.magicalvibes.model.effect.RemovalEffect;
import com.github.laxika.magicalvibes.model.effect.RemovalKind;
import com.github.laxika.magicalvibes.model.effect.ControlStealingEffect;
import com.github.laxika.magicalvibes.model.effect.LifeGainEffect;
import com.github.laxika.magicalvibes.model.effect.KeywordGrantingEffect;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.ManaProducingEffect;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.RegenerationEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.effect.ScryEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.TapPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.TargetPlayerChoosesOneEffect;
import com.github.laxika.magicalvibes.model.effect.UntapPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardCardsEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.TargetSpec;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.ZoneChangeTrigger;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.cast.PotentialManaService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * Estimates the board evaluation delta from casting a specific card.
 * Uses instanceof pattern matching on the card's effects. No state mutation.
 */
public class SpellEvaluator {

    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final AmountEvaluationService amountEvaluationService;
    private final BoardEvaluator boardEvaluator;
    private final ManaSpendRules manaSpendRules;
    private final TargetabilityService targetabilityService;
    private final SizeGatedRemovalPump sizeGatedRemovalPump;
    private final ValidTargetService validTargetService;
    private final TriggerIndex triggerIndex;

    /**
     * An evaluator that asks {@code validTargetService} which permanents a removal could target and judges only a
     * payment's kind when estimating what the AI's mana may pay.
     */
    public SpellEvaluator(GameQueryService gameQueryService, BoardEvaluator boardEvaluator,
                          ValidTargetService validTargetService) {
        this(gameQueryService, boardEvaluator, null, validTargetService);
    }

    /**
     * An evaluator that judges what the AI's mana may pay as the engine does, by {@code manaSpendRules}: restricted
     * mana and spending permissions count where the payment they would be spent on allows them. Without rules, only a
     * payment's kind is judged. Which permanents a removal could target is asked of {@code validTargetService}.
     */
    public SpellEvaluator(GameQueryService gameQueryService, BoardEvaluator boardEvaluator,
                          ManaSpendRules manaSpendRules, ValidTargetService validTargetService) {
        this.predicateEvaluationService = new PredicateEvaluationService(gameQueryService);
        this.amountEvaluationService = new AmountEvaluationService(predicateEvaluationService, gameQueryService);
        this.gameQueryService = gameQueryService;
        this.sizeGatedRemovalPump = new SizeGatedRemovalPump(gameQueryService, amountEvaluationService);
        this.boardEvaluator = boardEvaluator;
        this.manaSpendRules = manaSpendRules;
        this.targetabilityService = new TargetabilityService(gameQueryService);
        this.validTargetService = validTargetService;
        this.triggerIndex = new TriggerIndex(gameQueryService, new GrantedTriggeredAbilitySupport(gameQueryService),
                predicateEvaluationService);
    }

    /**
     * What an effect being valued belongs to: {@code card} as it is cast, or the activated {@code ability} of
     * {@code permanent}, the other two {@code null}.
     */
    private record EffectOrigin(Card card, Permanent permanent, ActivatedAbility ability) {

        /** An ability whose source the estimate doesn't know. */
        private static final EffectOrigin UNKNOWN = new EffectOrigin(null, null, null);

        private static EffectOrigin of(Card card) {
            return new EffectOrigin(card, null, null);
        }

        private int maxTargets() {
            return card == null ? 1 : Math.max(1, card.getMaxTargets());
        }
    }

    /**
     * Net worth of activating an ability: what its effects are worth, less what its costs take
     * away, with the planeswalker-loyalty adjustments applied. A value at or below zero means the
     * activation costs more than it gains — sacrificing a healthy creature to deal 1 damage to
     * something the damage cannot kill, say.
     * <p>
     * This is the one place that valuation lives. Both the deterministic evaluator and the MCTS
     * search read it: the search's own reward signal cannot resolve a marginal activation (the
     * board evaluation squashes a 1-life swing to a fraction of one rollout's standard deviation),
     * so it needs the answer from here rather than from a second copy that could drift.
     */
    public double evaluateActivatedAbility(GameData gameData, ActivatedAbility ability,
                                           Permanent permanent, UUID aiPlayerId) {
        return gameQueryService.withQueryScope(gameData,
                () -> activatedAbilityValue(gameData, ability, permanent, aiPlayerId));
    }

    private double activatedAbilityValue(GameData gameData, ActivatedAbility ability,
                                         Permanent permanent, UUID aiPlayerId) {
        if (sacrificeCostConsumesOnlyBeneficiary(gameData, ability, permanent, aiPlayerId)) {
            return 0;
        }
        double value = evaluateAbilityEffects(gameData, new EffectOrigin(null, permanent, ability), ability.getEffects(),
                aiPlayerId)
                - evaluateAbilityCosts(gameData, ability, permanent, aiPlayerId);

        List<Card> estimatedExiledCards = estimatedGraveyardCardsExiledForCost(
                gameData, ability, aiPlayerId);
        if (!estimatedExiledCards.isEmpty()) {
            for (CardEffect effect : ability.getEffects()) {
                if (effect instanceof AllowPlayMatchingCardsFromGraveyardThisTurnEffect permission) {
                    value -= estimatedExiledCards.stream()
                            .filter(card -> predicateEvaluationService.matchesCardPredicate(
                                    card, permission.filter(), card.getId(), gameData))
                            .mapToDouble(card -> graveyardPlayPermissionValue(gameData, card))
                            .sum();
                }
            }
        }

        Integer loyaltyCost = ability.getLoyaltyCost();
        if (loyaltyCost != null) {
            if (loyaltyCost > 0) {
                // Gaining loyalty is inherently valuable — it protects the planeswalker
                value += loyaltyCost * 1.5;
            }
            // Planeswalker abilities should almost always be activated if legal, so uptick
            // abilities get a value floor.
            if (loyaltyCost >= 0 && value < 1.0) {
                value = 1.0;
            }
        }
        return value;
    }

    /**
     * Whether the ability's "sacrifice a creature" cost could only be paid by sacrificing its own
     * source while every effect just pumps that source (Bloodthrone Vampire with no other
     * creature): the boost would resolve for a creature that is already gone, so the activation
     * only throws the creature away.
     */
    public boolean sacrificeCostConsumesOnlyBeneficiary(GameData gameData, ActivatedAbility ability,
                                                        Permanent source, UUID controllerId) {
        boolean sacrificesChosenCreature = false;
        boolean hasEffect = false;
        for (CardEffect effect : ability.getEffects()) {
            if (effect instanceof CostEffect cost) {
                sacrificesChosenCreature |= cost.sacrificesChosenCreature();
                continue;
            }
            if (!(effect instanceof BoostEffect boost && boost.subject() instanceof PermanentSubject.Source)) {
                return false;
            }
            hasEffect = true;
        }
        if (!sacrificesChosenCreature || !hasEffect) {
            return false;
        }
        return otherSacrificeableCreatures(gameData, source, controllerId).isEmpty();
    }

    private List<Permanent> otherSacrificeableCreatures(GameData gameData, Permanent source, UUID controllerId) {
        return gameData.playerBattlefields.getOrDefault(controllerId, List.of()).stream()
                .filter(p -> !p.getId().equals(source.getId()))
                .filter(p -> gameQueryService.isCreature(gameData, p))
                .filter(p -> gameQueryService.canChooseToSacrificeForCosts(gameData, p))
                .toList();
    }

    /**
     * Estimates the cost of an ability's additional costs as a score deduction.
     * Higher cost means the ability needs higher effect value to be worth activating.
     */
    public double evaluateAbilityCosts(GameData gameData, ActivatedAbility ability,
                                       Permanent permanent, UUID aiPlayerId) {
        double cost = 0;
        UUID opponentId = getOpponentId(gameData, aiPlayerId);

        // Loyalty cost: losing counters makes the planeswalker more vulnerable
        if (ability.getLoyaltyCost() != null && ability.getLoyaltyCost() < 0) {
            int loyaltyLost = Math.abs(ability.getLoyaltyCost());
            int loyaltyRemaining = permanent.getCounterCount(CounterType.LOYALTY) - loyaltyLost;
            // Base cost: each loyalty counter lost is worth ~1.5
            cost += loyaltyLost * 1.5;
            // Extra penalty if the planeswalker would be left at very low loyalty
            if (loyaltyRemaining <= 1) {
                cost += 3.0;
            }
        }

        for (CardEffect effect : ability.getEffects()) {
            if (!(effect instanceof CostEffect costEffect)) {
                continue;
            }
            if (costEffect.consumesSourcePermanent()) {
                if (gameQueryService.isCreature(gameData, permanent)) {
                    // Use sacrificeCost so doomed/dying creatures are near-free
                    // (e.g. Mogg Fanatic pinging before Wrath resolves)
                    cost += boardEvaluator.sacrificeCost(gameData, permanent, aiPlayerId, opponentId);
                } else {
                    cost += gameQueryService.getPermanentManaValue(gameData, permanent) * 3.0;
                }
            } else if (costEffect.sacrificesChosenCreature()) {
                // Deduct the value of the best sacrifice candidate (cheapest to lose). The AI
                // keeps the outlet itself while other fodder exists (PermanentChoiceAiStrategy).
                List<Permanent> creatures = otherSacrificeableCreatures(gameData, permanent, aiPlayerId);
                if (creatures.isEmpty() && gameQueryService.isCreature(gameData, permanent)) {
                    creatures = List.of(permanent);
                }
                cost += boardEvaluator.bestSacrificeCost(gameData, creatures, aiPlayerId, opponentId);
            } else if (effect instanceof ExileCardsFromGraveyardCost graveyardCost && graveyardCost.exactFromYourGraveyard()) {
                cost += matchingGraveyardCards(gameData, aiPlayerId, graveyardCost).stream()
                        .sorted(Comparator.comparingDouble(card -> graveyardExileCost(gameData, card)))
                        .limit(graveyardCost.count())
                        .mapToDouble(card -> graveyardExileCost(gameData, card))
                        .sum();
            } else {
                // Scalar resources: life paid and/or charge counters removed from the source.
                cost += lifePaidForCost(gameData, costEffect, aiPlayerId, permanent) * 1.5;
                cost += costEffect.sourceCountersRemoved();
            }
        }
        return cost;
    }

    /**
     * What paying an "unless" ransom other than mana costs {@code payerId}, as a score deduction: life and damage per
     * point, the cheapest matching permanents to sacrifice, each permanent tapped, each card discarded, each card the
     * source's controller draws, each graveyard card exiled. {@link Double#POSITIVE_INFINITY} for a life payment or
     * damage at or above the payer's life total, which the AI never pays. Mana ransoms are scored by the caller from
     * the mana itself (0 here); an any-of ransom is priced by the alternative asked, an echo cost as the cost it names.
     */
    public double ransomCost(GameData gameData, CostEffect ransom, UUID payerId) {
        UUID opponentId = getOpponentId(gameData, payerId);
        int life = gameData.getLife(payerId);
        AmountContext context = AmountContext.forEstimation(payerId);
        return switch (ransom) {
            case PayLifeCost payLife -> {
                int amount = amountEvaluationService.evaluate(gameData, payLife.amount(), context);
                yield amount > 0 && amount >= life ? Double.POSITIVE_INFINITY : amount * 1.5;
            }
            case DamageFromSourceCost damage -> {
                int amount = amountEvaluationService.evaluate(gameData, damage.amount(), context);
                yield amount > 0 && amount >= life ? Double.POSITIVE_INFINITY : amount * 1.5;
            }
            case SacrificePermanentCost sacrifice -> cheapestSacrifices(gameData, payerId, opponentId,
                    sacrifice.filter(), sacrifice.count());
            case TapMultiplePermanentsCost tap -> amountEvaluationService.evaluate(gameData, tap.count(), context);
            case DiscardCardTypeCost discard -> discard.count() * 2.0;
            case DiscardRandomCardCost discard -> discard.count() * 2.0;
            case DiscardHandCost ignored -> gameData.playerHands.getOrDefault(payerId, List.of()).size() * 2.0;
            case SourceControllerDrawsCost draw -> draw.count() * 2.0;
            case ExileCardsFromGraveyardCost exile when exile.allForm() ->
                    gameData.playerGraveyards.getOrDefault(payerId, List.of()).size() * 0.5;
            case ExileCardsFromGraveyardCost exile -> exile.count() * 0.5;
            case ReturnPermanentToHandCost toHand -> cheapestReturn(gameData, payerId, toHand);
            case PutCardFromHandOnTopOfLibraryCost ignored -> 1.5;
            case LandDropCost ignored -> 1.0;
            case SacrificeCreaturesWithTotalPowerCost power -> sacrificesReachingPower(gameData, payerId, opponentId,
                    power.totalPower());
            case PayEnergyCost energy -> Math.max(0, amountEvaluationService.evaluate(gameData, energy.amount(),
                    context)) * 0.5;
            case ExileTopCardOfGraveyardCost ignored -> 0.5;
            case PutCardsFromGraveyardOnBottomOfLibraryCost bottom -> bottom.fromSingleGraveyard() ? 0
                    : bottom.count() * 0.5;
            case ReturnCardFromGraveyardToHandCost ignored -> 0;
            case MillControllerCost mill -> mill.count() * 0.25;
            case RemoveCounterFromSourceCost counters -> counters.count() * 1.0;
            case RemoveCounterFromControlledPermanentCost counters -> counters.count() * 1.0;
            case PutCounterOnSourceCost ignored -> 0;
            case FlipCoinsCost flip -> flip.count() * 0.5;
            case OpponentCreatesTokensCost tokens -> tokens.count() * 2.0;
            case PutCounterOnOpponentCreatureCost counters -> counters.count() * 1.0;
            case DrawCardsCost ignored -> 0;
            case ExileTopCardOfLibraryCost exile -> exile.count() * 0.25;
            case OpponentGainsLifeCost gain -> gain.amount() * 0.5;
            case GainControlOfPermanentsCost ignored -> 0;
            case PayEchoCost echo -> echo.handCardCost() != null ? ransomCost(gameData, echo.handCardCost(), payerId)
                    : echo.cost() != null ? ransomCost(gameData, echo.cost(), payerId) : 0;
            default -> 0;
        };
    }

    /**
     * Returning a permanent to its owner's hand: its mana value to replay (at least 1), the cheapest the payer can
     * return; a permanent the payer doesn't control returned to its owner costs them nothing.
     */
    private double cheapestReturn(GameData gameData, UUID payerId, ReturnPermanentToHandCost toHand) {
        double[] costs = gameData.playerBattlefields.getOrDefault(payerId, List.of()).stream()
                .filter(p -> toHand.filter() == null || predicateEvaluationService.matchesPermanentPredicate(gameData,
                        p, toHand.filter()))
                .mapToDouble(p -> Math.max(1.0, gameQueryService.getPermanentManaValue(gameData, p)))
                .sorted()
                .toArray();
        if (costs.length < toHand.count()) {
            return toHand.anyController() ? 0.0 : Double.POSITIVE_INFINITY;
        }
        return java.util.Arrays.stream(costs, 0, toHand.count()).sum();
    }

    /**
     * Sacrificing creatures with total power reaching {@code totalPower}: the most powerful ones first (the fewest
     * creatures), each at its sacrifice value; out of reach, never paid.
     */
    private double sacrificesReachingPower(GameData gameData, UUID payerId, UUID opponentId, int totalPower) {
        List<Permanent> creatures = gameData.playerBattlefields.getOrDefault(payerId, List.of()).stream()
                .filter(p -> gameQueryService.isCreature(gameData, p)
                        && !gameQueryService.cantBeChosenToSacrifice(gameData, p))
                .sorted(Comparator.comparingInt((Permanent p) -> gameQueryService.getEffectivePower(gameData, p))
                        .reversed())
                .toList();
        double cost = 0;
        int power = 0;
        for (Permanent creature : creatures) {
            if (power >= totalPower) {
                break;
            }
            power += Math.max(0, gameQueryService.getEffectivePower(gameData, creature));
            cost += boardEvaluator.sacrificeCost(gameData, creature, payerId, opponentId);
        }
        return power >= totalPower ? cost : Double.POSITIVE_INFINITY;
    }

    /**
     * The value of the {@code count} cheapest of {@code payerId}'s permanents matching {@code filter} that they could
     * choose to sacrifice; with fewer of them, never paid.
     */
    double cheapestSacrifices(GameData gameData, UUID payerId, UUID opponentId,
                              com.github.laxika.magicalvibes.model.filter.PermanentPredicate filter, int count) {
        double[] costs = gameData.playerBattlefields.getOrDefault(payerId, List.of()).stream()
                .filter(p -> filter == null || predicateEvaluationService.matchesPermanentPredicate(gameData, p,
                        filter))
                .filter(p -> !gameQueryService.cantBeChosenToSacrifice(gameData, p, filter))
                .mapToDouble(p -> permanentValue(gameData, p, payerId, opponentId))
                .sorted()
                .toArray();
        return costs.length < count ? Double.POSITIVE_INFINITY
                : java.util.Arrays.stream(costs, 0, count).sum();
    }

    /**
     * The life a cost makes its payer pay: a {@link PayLifeCost}'s amount evaluated against the payer and the source,
     * the life alternative of an "[A] or [B]" cost, else the cost's fixed {@link CostEffect#lifePaid} facet.
     */
    public int lifePaidForCost(GameData gameData, CostEffect cost, UUID payerId, Permanent source) {
        if (cost instanceof PayLifeCost payLifeCost) {
            return amountEvaluationService.evaluateCost(gameData, payLifeCost.amount(), payerId, source, 0);
        }
        if (cost instanceof AnyOfCost anyOf) {
            return anyOf.alternatives().stream().filter(PayLifeCost.class::isInstance)
                    .mapToInt(alternative -> lifePaidForCost(gameData, alternative, payerId, source)).max().orElse(0);
        }
        return cost.lifePaid(gameData.getLife(payerId));
    }

    /**
     * Evaluates the value of an ability whose source isn't known by scoring its non-cost effects.
     * Uses the same evaluation logic as spell effects, plus ability-specific effects
     * like BoostEffect.self and RegenerateEffect.
     */
    public double evaluateAbilityEffects(GameData gameData, List<CardEffect> effects, UUID aiPlayerId) {
        return evaluateAbilityEffects(gameData, EffectOrigin.UNKNOWN, effects, aiPlayerId);
    }

    private double evaluateAbilityEffects(GameData gameData, EffectOrigin origin, List<CardEffect> effects,
                                          UUID aiPlayerId) {
        UUID opponentId = getOpponentId(gameData, aiPlayerId);
        List<Permanent> oppBattlefield = gameData.playerBattlefields.getOrDefault(opponentId, List.of());
        List<Permanent> aiBattlefield = gameData.playerBattlefields.getOrDefault(aiPlayerId, List.of());

        double value = 0;
        for (CardEffect effect : AiUtils.withDrawsDelayedFromOwnLibrary(effects)) {
            if (effect instanceof CostEffect) continue;
            value += evaluateAbilityEffect(gameData, origin, effect, aiPlayerId, opponentId,
                    aiBattlefield, oppBattlefield);
        }
        return value;
    }

    /**
     * The life the payer of an "unless" loses when they don't pay ("that player loses 3 life unless …", "deals 2 damage
     * to that player unless they pay {2}"), as a negative number, or 0 when the branch doesn't make the payer lose life:
     * the branch names the payer by the payer's own subject. Scored on the ransom's life scale ({@link #ransomCost}).
     */
    private int payerLosesLife(GameData gameData, CardEffect branch, PlayerSubject payer, UUID aiPlayerId) {
        AmountContext context = AmountContext.forEstimation(aiPlayerId);
        if (branch instanceof LoseLifeEffect lose && lose.player().equals(payer)) {
            return -Math.max(0, amountEvaluationService.evaluate(gameData, lose.amount(), context));
        }
        if (branch instanceof DealDamageEffect damage && payer.equals(damage.players())) {
            return -Math.max(0, amountEvaluationService.evaluate(gameData, damage.damage(), context));
        }
        return 0;
    }

    /** One card discarded from a hand, as the hard AI scores a discard aimed at an opponent. */
    private static final double DISCARDED_CARD_VALUE = 4.0;

    /**
     * What paying the "unless" of {@code pending} gains {@code payerId}, who is asked it: the branch paid for over the
     * branch paid to avoid, each as the payer sees it (the ransom itself is weighed by the caller,
     * {@link #ransomCost}).
     * <ul>
     *   <li>"For each [object] … unless" asked about one object ({@code pending}'s target): the object leaving, a loss
     *       of its value to its controller, the payer's loss when it is theirs and their gain when it is an
     *       opponent's.</li>
     *   <li>A branch that sacrifices, destroys, exiles, bounces or phases out the source (an upkeep "sacrifice this
     *       unless you pay", Vexing Devil): the source's value, the same way round.</li>
     *   <li>The payer losing life or being dealt damage: on the ransom's life scale.</li>
     *   <li>The payer discarding the card revealed from their hand: one card's loss.</li>
     *   <li>Any other branch is written from its controller's side ("you" is the controller). Asked of the controller,
     *       it is scored as written; asked of another player (ward and "counter it unless" on the payer's spell, a
     *       discard aimed at the payer, a draw for the controller), it is scored from the controller's side, with the payer
     *       as the opponent, and its sign turned: what the controller gains, the payer loses.</li>
     * </ul>
     */
    public double unlessPaymentValue(GameData gameData, PendingMayAbility pending, UnlessPaysEffect unless,
                                     UUID payerId) {
        // "Each of them … unless they pay" does nothing to a payer who pays; the paid branch is about the others.
        if (unless.forEach() != null || unless.perPayer()) {
            return -unlessBranchValue(gameData, pending, unless, unless.ifNotPaid(), payerId);
        }
        return unlessBranchValue(gameData, pending, unless, unless.ifPaid(), payerId)
                - unlessBranchValue(gameData, pending, unless, unless.ifNotPaid(), payerId);
    }

    private double unlessBranchValue(GameData gameData, PendingMayAbility pending, UnlessPaysEffect unless,
                                     CardEffect branch, UUID payerId) {
        if (branch == null) {
            return 0;
        }
        // A spell or ability asked about ("each spell your opponents control") is countered: worth what that branch is.
        if (unless.forEach() != null && !unless.counters()) {
            Permanent object = gameQueryService.findPermanentById(gameData, pending.targetCardId());
            double factor = branch instanceof ReturnToHandEffect ? 0.6 : 1.0;
            return object == null ? 0 : factor * permanentValueTo(gameData, object, payerId);
        }
        if (removesSource(branch) && pending.sourcePermanentId() != null) {
            Permanent source = gameQueryService.findPermanentById(gameData, pending.sourcePermanentId());
            return source == null ? 0 : permanentValueTo(gameData, source, payerId);
        }
        int lifeLost = payerLosesLife(gameData, branch, unless.payer(), payerId);
        if (lifeLost < 0) {
            return lifeLost * 1.5;
        }
        // "That player discards it unless they pay" (Wand of Ith): the card revealed from the payer's hand is theirs to
        // lose, on the scale of a discard aimed at an opponent.
        if (branch instanceof DiscardCardsEffect) {
            return -DISCARDED_CARD_VALUE;
        }
        UUID controllerId = pending.sourceControllerId();
        if (controllerId == null || controllerId.equals(payerId)) {
            UUID opponentId = getOpponentId(gameData, payerId);
            return evaluateAbilityEffect(gameData, EffectOrigin.UNKNOWN, branch, payerId, opponentId,
                    gameData.playerBattlefields.getOrDefault(payerId, List.of()),
                    gameData.playerBattlefields.getOrDefault(opponentId, List.of()));
        }
        return -evaluateAbilityEffect(gameData, EffectOrigin.UNKNOWN, branch, controllerId, payerId,
                gameData.playerBattlefields.getOrDefault(controllerId, List.of()),
                gameData.playerBattlefields.getOrDefault(payerId, List.of()));
    }

    /**
     * Whether {@code effect} takes its own source away from its controller: sacrificed, destroyed, exiled, bounced,
     * phased out or handed to another player ("an opponent gains control of it"), alone or as a step of a sequence.
     */
    static boolean removesSource(CardEffect effect) {
        if (effect instanceof SequenceEffect sequence) {
            return sequence.steps().stream().anyMatch(SpellEvaluator::removesSource);
        }
        PermanentSubject subject = switch (effect) {
            case GainControlOfTargetEffect gain when !(gain.gainingPlayer() instanceof PlayerSubject.You) -> gain.subject();
            case SacrificeSelfEffect sacrifice -> sacrifice.subject();
            case DestroyTargetPermanentEffect destroy -> destroy.subject();
            case ExileTargetPermanentEffect exile -> exile.subject();
            case ReturnToHandEffect bounce -> bounce.subject();
            case PhaseOutEffect phaseOut -> phaseOut.subject();
            default -> null;
        };
        return subject instanceof PermanentSubject.Source;
    }

    /**
     * Losing {@code permanent} as {@code playerId} sees it: its value as a negative number when they control it, as a
     * positive one when someone else does.
     */
    private double permanentValueTo(GameData gameData, Permanent permanent, UUID playerId) {
        UUID controllerId = gameQueryService.findPermanentController(gameData, permanent.getId());
        if (controllerId == null) {
            return 0;
        }
        double value = permanentValue(gameData, permanent, controllerId, getOpponentId(gameData, controllerId));
        return controllerId.equals(playerId) ? -value : value;
    }

    /** A permanent's worth to its controller: a creature's sacrifice cost, else 3 per mana value (at least 3). */
    private double permanentValue(GameData gameData, Permanent permanent, UUID controllerId, UUID opponentId) {
        return gameQueryService.isCreature(gameData, permanent)
                ? boardEvaluator.sacrificeCost(gameData, permanent, controllerId, opponentId)
                : Math.max(3.0, gameQueryService.getPermanentManaValue(gameData, permanent) * 3.0);
    }

    private double evaluateAbilityEffect(GameData gameData, EffectOrigin origin, CardEffect effect,
                                         UUID aiPlayerId, UUID opponentId,
                                         List<Permanent> aiBattlefield, List<Permanent> oppBattlefield) {
        // "[P] may pay. If they do, X. If they don't, Y" asked of this AI: paying is worth what X gains over Y.
        if (effect instanceof UnlessPaysEffect unless) {
            double paid = unless.ifPaid() == null ? 0 : evaluateAbilityEffect(gameData, origin, unless.ifPaid(),
                    aiPlayerId, opponentId, aiBattlefield, oppBattlefield);
            int lifeLost = unless.ifNotPaid() == null ? 0
                    : payerLosesLife(gameData, unless.ifNotPaid(), unless.payer(), aiPlayerId);
            double notPaid = unless.ifNotPaid() == null ? 0 : lifeLost < 0 ? lifeLost * 1.5
                    : evaluateAbilityEffect(gameData, origin, unless.ifNotPaid(), aiPlayerId, opponentId,
                    aiBattlefield, oppBattlefield);
            return paid - notPaid;
        }
        // Self-pump (e.g. Shivan Dragon's {R}: +1/+0)
        if (effect instanceof BoostEffect boost && boost.subject() instanceof PermanentSubject.Source) {
            AmountContext ctx = AmountContext.forEstimation(aiPlayerId);
            return amountEvaluationService.evaluate(gameData, boost.powerBoost(), ctx) * 2.0
                    + amountEvaluationService.evaluate(gameData, boost.toughnessBoost(), ctx);
        }
        // Regenerate (shield from destruction)
        if (effect instanceof RegenerationEffect) {
            return 4.0;
        }
        // Scry
        if (effect instanceof ScryEffect scry) {
            return amountEvaluationService.evaluate(gameData, scry.count(),
                    AmountContext.forEstimation(aiPlayerId)) * 2.0;
        }
        if (effect instanceof AllowPlayMatchingCardsFromGraveyardThisTurnEffect permission) {
            return gameData.playerGraveyards.getOrDefault(aiPlayerId, List.of()).stream()
                    .filter(card -> predicateEvaluationService.matchesCardPredicate(
                            card, permission.filter(), card.getId(), gameData))
                    .mapToDouble(card -> graveyardPlayPermissionValue(gameData, card))
                    .sum();
        }
        // +1/+1 counters on all own creatures
        if (effect instanceof PutCountersEffect counters
                && counters.counterType() == CounterType.PLUS_ONE_PLUS_ONE
                && counters.subject() instanceof PermanentSubject.ControlledBy set
                && set.players() instanceof PlayerSubject.You) {
            long creatureCount = aiBattlefield.stream()
                    .filter(p -> gameQueryService.isCreature(gameData, p))
                    .count();
            int per = amountEvaluationService.evaluate(gameData, counters.amount(),
                    AmountContext.forEstimation(aiPlayerId));
            return creatureCount * per * 3.5;
        }
        // +1/+1 counter on target creature, a chosen creature or the triggering creature
        if (effect instanceof PutCountersEffect counters
                && counters.counterType() == CounterType.PLUS_ONE_PLUS_ONE
                && (counters.subject().declaresTarget()
                || counters.subject() instanceof PermanentSubject.Triggering)) {
            double value = amountEvaluationService.evaluate(gameData, counters.amount(),
                    AmountContext.forEstimation(aiPlayerId)) * 3.5;
            return counters.subject().declaresTarget()
                    ? bestTargetValue(gameData, origin, effect, aiBattlefield, aiPlayerId, p -> true, p -> value) : value;
        }
        // Tap target permanent
        if (effect instanceof TapPermanentsEffect tap && tap.subject() instanceof PermanentSubject.Target) {
            return evaluateTargetTapValue(gameData, origin, effect, oppBattlefield, opponentId, aiPlayerId);
        }
        // Fall through to the standard effect evaluation
        return evaluateSingleEffect(gameData, origin, effect, aiPlayerId, opponentId,
                aiBattlefield, oppBattlefield);
    }

    private List<Card> estimatedGraveyardCardsExiledForCost(
            GameData gameData, ActivatedAbility ability, UUID playerId) {
        return ability.getEffects().stream()
                .filter(ExileCardsFromGraveyardCost.class::isInstance)
                .map(ExileCardsFromGraveyardCost.class::cast)
                .filter(ExileCardsFromGraveyardCost::exactFromYourGraveyard)
                .findFirst()
                .map(cost -> matchingGraveyardCards(gameData, playerId, cost).stream()
                        .sorted(Comparator.comparingDouble(card -> graveyardExileCost(gameData, card)))
                        .limit(cost.count())
                        .toList())
                .orElse(List.of());
    }

    private List<Card> matchingGraveyardCards(
            GameData gameData, UUID playerId, ExileCardsFromGraveyardCost cost) {
        return gameData.playerGraveyards.getOrDefault(playerId, List.of()).stream()
                .filter(card -> cost.requiredType() == null || card.hasType(cost.requiredType()))
                .filter(card -> cost.predicate() == null
                        || predicateEvaluationService.matchesCardPredicate(
                        card, cost.predicate(), card.getId(), gameData))
                .toList();
    }

    private double graveyardExileCost(GameData gameData, Card card) {
        return 1.0 + gameData.manaValueOf(card) * 0.5;
    }

    private double graveyardPlayPermissionValue(GameData gameData, Card card) {
        return 4.0 + gameData.manaValueOf(card) * 0.5;
    }

    private double evaluateTargetTapValue(GameData gameData, EffectOrigin origin, CardEffect effect,
                                          List<Permanent> oppBattlefield, UUID opponentId, UUID aiPlayerId) {
        return bestTargetValue(gameData, origin, effect, oppBattlefield, aiPlayerId, p -> !p.isTapped(),
                p -> boardEvaluator.creatureScore(gameData, p, opponentId, aiPlayerId) * 0.3);
    }

    /**
     * Estimates the value of casting a card. Returns a score where higher is better.
     * Returns 0 or negative for cards that shouldn't be cast.
     *
     * Applies game-phase multipliers: early game boosts cheap creatures and tempo,
     * late game boosts card draw, board wipes, and big finishers.
     */
    public double estimateSpellValue(GameData gameData, Card card, UUID aiPlayerId) {
        // An estimate only reads the game: one query scope judges the board once for all of it.
        return gameQueryService.withQueryScope(gameData, () -> spellValue(gameData, card, aiPlayerId));
    }

    private double spellValue(GameData gameData, Card card, UUID aiPlayerId) {
        UUID opponentId = getOpponentId(gameData, aiPlayerId);
        List<Permanent> oppBattlefield = gameData.playerBattlefields.getOrDefault(opponentId, List.of());
        List<Permanent> aiBattlefield = gameData.playerBattlefields.getOrDefault(aiPlayerId, List.of());

        double baseValue;

        if (card.hasType(CardType.CREATURE)) {
            baseValue = evaluateCreature(gameData, card, aiPlayerId, opponentId);
        } else {
            // Evaluate by scanning effects across all slots
            baseValue = 0;

            baseValue += evaluateEffects(gameData, EffectOrigin.of(card), card.getCastingCostsAndSpellEffects(),
                    aiPlayerId, opponentId, aiBattlefield, oppBattlefield);
            baseValue += evaluateEffects(gameData, EffectOrigin.of(card), card.getOwnEntryEffects(),
                    aiPlayerId, opponentId, aiBattlefield, oppBattlefield);

            // Aura evaluation
            if (card.isAura()) {
                baseValue += evaluateAura(gameData, card, aiPlayerId, opponentId, aiBattlefield, oppBattlefield);
            }
        }

        baseValue += synergyBonus(gameData, card, aiPlayerId, aiBattlefield, oppBattlefield);

        if (baseValue <= 0) return baseValue;

        return baseValue * gamePhaseMultiplier(gameData, card, aiPlayerId)
                         * defensivePressureMultiplier(gameData, card, aiPlayerId);
    }

    /**
     * Returns a multiplier (0.7–1.3) that adjusts a spell's value based on the
     * current game phase. Early game rewards cheap creatures and tempo plays;
     * late game rewards card advantage, board wipes, and expensive finishers.
     */
    double gamePhaseMultiplier(GameData gameData, Card card, UUID aiPlayerId) {
        GamePhase phase = GamePhase.determine(gameData, aiPlayerId);
        if (phase == GamePhase.MID) return 1.0;

        if (phase == GamePhase.EARLY) {
            // Cheap creatures (mana value 1-3) are premium for board development
            if (card.hasType(CardType.CREATURE) && gameData.manaValueOf(card) <= 3) {
                return 1.3;
            }
            // Card draw is weaker — you need board presence, not more cards
            if (hasCardDrawEffect(card)) {
                return 0.7;
            }
            // Board wipes are rarely good when boards are small
            if (hasBoardWipeEffect(card)) {
                return 0.7;
            }
            return 1.0;
        }

        // LATE game
        // Small creatures are outclassed — a 2/2 doesn't matter on a stalled board
        if (card.hasType(CardType.CREATURE) && gameData.manaValueOf(card) <= 2) {
            return 0.7;
        }
        // Big finishers are at their best when you have mana to cast them
        if (card.hasType(CardType.CREATURE) && gameData.manaValueOf(card) >= 5) {
            return 1.2;
        }
        // Card draw is excellent — find answers and threats
        if (hasCardDrawEffect(card)) {
            return 1.3;
        }
        // Board wipes are strongest when boards are developed
        if (hasBoardWipeEffect(card)) {
            return 1.2;
        }
        return 1.0;
    }

    /**
     * A draw's worth to the AI: its own draw is card advantage, an opponents' draw the same as a cost for each opponent
     * still in the game, and a draw for every player both: its own draw less one for each opponent, nothing in a
     * two-player game; null for a draw whose players aren't known ahead (a target, an event's player).
     */
    private Double drawScore(GameData gameData, CardDrawingEffect draw, UUID aiPlayerId) {
        AiUtils.DrawRecipients recipients = AiUtils.drawRecipients(draw);
        if (recipients != AiUtils.DrawRecipients.CONTROLLER && recipients != AiUtils.DrawRecipients.OPPONENTS
                && recipients != AiUtils.DrawRecipients.EACH_PLAYER) {
            return null;
        }
        double cards = amountEvaluationService.evaluate(gameData, draw.drawnCardAmount(),
                AmountContext.forEstimation(aiPlayerId)) * 6.0;
        if (recipients == AiUtils.DrawRecipients.CONTROLLER) {
            return cards;
        }
        long opponents = Math.max(1, gameData.playerIds.stream().filter(id -> !id.equals(aiPlayerId)).count());
        return recipients == AiUtils.DrawRecipients.EACH_PLAYER ? cards - cards * opponents : -cards * opponents;
    }

    private boolean hasCardDrawEffect(Card card) {
        for (CardEffect effect : card.getCastingCostsAndSpellEffects()) {
            if (isDrawEffect(effect)) return true;
        }
        for (CardEffect effect : card.getOwnEntryEffects()) {
            if (isDrawEffect(effect)) return true;
        }
        return false;
    }

    private boolean isDrawEffect(CardEffect effect) {
        if (AiUtils.drawsForController(effect)) return true;
        if (effect instanceof ChooseOneEffect coe) {
            return coe.options().stream()
                    .flatMap(option -> option.effects().stream())
                    .anyMatch(this::isDrawEffect);
        }
        return false;
    }

    private boolean hasBoardWipeEffect(Card card) {
        for (CardEffect effect : card.getCastingCostsAndSpellEffects()) {
            if (isBoardWipeEffect(effect)) return true;
        }
        return false;
    }

    private boolean isBoardWipeEffect(CardEffect effect) {
        if (effect instanceof BoardWipeEffect wipe && wipe.sweepsBoard()) {
            return true;
        }
        // "For each player, deals damage to that player and each creature that player controls" (Incite Rebellion):
        // a sweep that is one step of a sequence.
        if (effect instanceof SequenceEffect sequence) {
            return sequence.steps().stream().anyMatch(this::isBoardWipeEffect);
        }
        if (effect instanceof ChooseOneEffect coe) {
            return coe.options().stream()
                    .flatMap(option -> option.effects().stream())
                    .anyMatch(this::isBoardWipeEffect);
        }
        // "If no one does, destroy all creatures" (Breaking Point): the wipe behind a punisher payment.
        if (effect instanceof UnlessPaysEffect unless) {
            // "For each Spirit, return it unless that player pays {3}": a sweep of every player's matching permanents.
            if (unless.forEach() instanceof PermanentSubject.ControlledBy objects
                    && objects.players() instanceof PlayerSubject.Each
                    && unless.ifNotPaid() instanceof BoardWipeEffect) {
                return true;
            }
            return unless.ifPaid() != null && isBoardWipeEffect(unless.ifPaid())
                    || unless.ifNotPaid() != null && isBoardWipeEffect(unless.ifNotPaid());
        }
        return false;
    }

    /**
     * Returns a multiplier (1.0–3.0) that boosts defensive spells when the AI
     * is under heavy board pressure. When opponent's board damage >= AI life
     * (one attack from dead), life gain is boosted up to 3x, board wipes 1.5x,
     * removal and creatures 1.3x. Scales linearly from 50% pressure to 100%.
     */
    double defensivePressureMultiplier(GameData gameData, Card card, UUID aiPlayerId) {
        UUID opponentId = getOpponentId(gameData, aiPlayerId);
        int aiLife = gameData.getLife(aiPlayerId);
        if (aiLife <= 0) return 1.0;

        int opponentBoardDamage = computeOpponentBoardDamage(gameData, opponentId);
        if (opponentBoardDamage == 0) return 1.0;

        double pressureRatio = (double) opponentBoardDamage / aiLife;
        if (pressureRatio < 0.5) return 1.0;

        // Determine the maximum multiplier based on spell category
        double maxMultiplier;
        if (hasLifeGainEffect(card)) {
            maxMultiplier = 3.0;
        } else if (hasBoardWipeEffect(card)) {
            maxMultiplier = 1.5;
        } else if (hasRemovalEffects(card) || card.hasType(CardType.CREATURE)) {
            maxMultiplier = 1.3;
        } else {
            return 1.0;
        }

        // Linear interpolation from 1.0 at 50% pressure to maxMultiplier at 100%+ pressure
        double t = Math.min(1.0, (pressureRatio - 0.5) / 0.5);
        return 1.0 + (maxMultiplier - 1.0) * t;
    }

    private int computeOpponentBoardDamage(GameData gameData, UUID opponentId) {
        List<Permanent> oppBattlefield = gameData.playerBattlefields.getOrDefault(opponentId, List.of());
        int damage = 0;
        for (Permanent perm : oppBattlefield) {
            if (!gameQueryService.isCreature(gameData, perm)) continue;
            if (gameQueryService.hasKeyword(gameData, perm, Keyword.DEFENDER)) continue;
            int power = gameQueryService.getEffectivePower(gameData, perm);
            if (power > 0) damage += power;
        }
        return damage;
    }

    private double computeRebuildPotential(GameData gameData, UUID aiPlayerId) {
        List<Card> hand = gameData.playerHands.getOrDefault(aiPlayerId, List.of());
        return hand.stream()
                .filter(c -> c.hasType(CardType.CREATURE))
                .mapToDouble(c -> c.getPower() * 3.0 + c.getToughness() * 1.5)
                .sum();
    }

    /**
     * A life gain for a target player, or for a targeted spell's controller (Illumination), isn't scored as the AI's
     * own (neither was ever a {@code LifeGainEffect}).
     */
    private static boolean gainsForTargetPlayer(LifeGainEffect gain) {
        return gain.lifeGainingPlayer().declaresTarget()
                || gain.lifeGainingPlayer() instanceof PlayerSubject.ControllerOf(PermanentSubject.TargetSpell ignored);
    }

    /**
     * Whether the AI aims {@code gain}, a spell's life gain for a target player, at itself: the effect is bound to one
     * of the spell's target groups and that group admits the AI's own player (no filter, or a player filter that
     * doesn't ask for an opponent), so {@code AiTargetSelector} targets the AI with it ("any number of target players
     * each gain 6 life", Hunters' Feast). A gain for "target opponent" (Fiery Justice) or in a mode stays unscored.
     */
    private static boolean gainsForSelfAsTarget(Card card, LifeGainEffect gain) {
        if (!(gain.lifeGainingPlayer() instanceof PlayerSubject.TargetPlayer)
                || !card.getCastingCostsAndSpellEffects().contains(gain)) {
            return false;
        }
        int index = card.getEffectTargetIndex(gain);
        if (index < 0 || index >= card.getTargetGroups().size()) {
            return false;
        }
        TargetFilter filter = card.getTargetGroups().get(index).getFilter(false);
        return filter == null || filter instanceof PlayerPredicateTargetFilter(
                PlayerRelationPredicate(PlayerRelation relation), String ignored) && relation != PlayerRelation.OPPONENT;
    }

    /** Whether {@code gain} is scored as the AI's own life gain: for itself, or for a target player it aims at itself. */
    private static boolean gainsForSelf(Card card, LifeGainEffect gain) {
        return !gainsForTargetPlayer(gain) || gainsForSelfAsTarget(card, gain);
    }

    private boolean hasLifeGainEffect(Card card) {
        for (CardEffect effect : card.getCastingCostsAndSpellEffects()) {
            if (isLifeGainEffect(card, effect)) return true;
        }
        for (CardEffect effect : card.getOwnEntryEffects()) {
            if (isLifeGainEffect(card, effect)) return true;
        }
        return false;
    }

    private boolean isLifeGainEffect(Card card, CardEffect effect) {
        // A capability that reports Fixed(0) states a fact: this configuration gains no life. Reveal
        // effects carry the capability for the sake of their optional land rider, so a presence-only
        // check must read the amount or it would score every reveal as a lifegain spell.
        if (effect instanceof LifeGainEffect gain) return !gain.gainsNoLife() && gainsForSelf(card, gain);
        if (effect instanceof ChooseOneEffect coe) {
            return coe.options().stream()
                    .flatMap(option -> option.effects().stream())
                    .anyMatch(optionEffect -> isLifeGainEffect(card, optionEffect));
        }
        return false;
    }

    private double evaluateCreature(GameData gameData, Card card, UUID aiPlayerId, UUID opponentId) {
        double value = boardEvaluator.creatureCardScore(gameData, card, aiPlayerId);

        // Add ETB effect value
        for (CardEffect effect : card.getOwnEntryEffects()) {
            value += evaluateEtbEffect(gameData, card, effect, aiPlayerId, opponentId);
        }

        return value;
    }

    private double evaluateEtbEffect(GameData gameData, Card card, CardEffect effect,
                                     UUID aiPlayerId, UUID opponentId) {
        List<Permanent> oppBattlefield = gameData.playerBattlefields.getOrDefault(opponentId, List.of());

        // Modal ETB: evaluate each option and return the best value
        if (effect instanceof ChooseOneEffect coe) {
            double bestValue = 0;
            for (ChooseOneEffect.ChooseOneOption option : coe.options()) {
                double optionValue = option.effects().stream()
                        .mapToDouble(modeEffect -> evaluateEtbEffect(
                                gameData, card, modeEffect, aiPlayerId, opponentId))
                        .sum();
                bestValue = Math.max(bestValue, optionValue);
            }
            return bestValue;
        }
        if (effect instanceof TargetPlayerChoosesOneEffect choice) {
            return choice.options().stream()
                    .mapToDouble(option -> evaluateEtbEffect(gameData, card, option.effect(), aiPlayerId, opponentId))
                    .max()
                    .orElse(0);
        }

        // Sequence: scored as the sum of its steps, as on the spell path.
        if (effect instanceof SequenceEffect sequence) {
            double total = drawsForExiledHand(gameData, sequence, aiPlayerId);
            for (CardEffect step : sequence.steps()) {
                total += evaluateEtbEffect(gameData, card, step, aiPlayerId, opponentId);
            }
            return total;
        }

        // Removal (destroy / exile / single-target bounce) — see removalScore for the per-kind factors
        if (AiUtils.unconditional(effect) instanceof RemovalEffect rem && rem.removalKind() != null) {
            return removalScore(gameData, EffectOrigin.of(card), effect, rem.removalKind(), oppBattlefield, opponentId,
                    aiPlayerId);
        }
        if (effect instanceof ControlStealingEffect steal
                && Duration.PERMANENT.equals(steal.controlDuration())) {
            return bestTargetThreat(gameData, EffectOrigin.of(card), effect, oppBattlefield, opponentId, aiPlayerId) * 1.8;
        }
        if (AiUtils.drawOf(effect) instanceof CardDrawingEffect draw) {
            Double score = drawScore(gameData, draw, aiPlayerId);
            if (score != null) {
                return score;
            }
        }
        if (effect instanceof TokenCreatingEffect token && token.tokenController() instanceof PlayerSubject.You) {
            int tokenAmount = amountEvaluationService.evaluate(gameData, token.tokenAmount(),
                    AmountContext.forEstimation(aiPlayerId));
            if (token.tokenType() == CardType.CREATURE) {
                double tokenScore = token.tokenPower() * 3.0 + token.tokenToughness() * 1.5;
                return tokenScore * tokenAmount;
            } else {
                return 3.0 * tokenAmount;
            }
        }
        // Damage to creatures / any target (player-only damage isn't scored on the ETB path)
        if (effect instanceof DamageDealingEffect dmg && dmg.canDamageCreatures()) {
            int damage = estimateDamageAmount(gameData, card, dmg.damageAmount(), aiPlayerId);
            return dmg.canDamagePlayers()
                    ? evaluateDamageEffect(gameData, EffectOrigin.of(card), effect, damage, oppBattlefield, opponentId,
                    aiPlayerId)
                    : evaluateDamageToCreature(gameData, EffectOrigin.of(card), effect, damage, oppBattlefield, opponentId,
                    aiPlayerId);
        }
        if (effect instanceof LifeGainEffect gain && !gainsForTargetPlayer(gain)) {
            int gainAmount = amountEvaluationService.evaluate(gameData, gain.lifeGainAmount(),
                    AmountContext.forEstimation(aiPlayerId));
            return gainAmount * 0.5 * lifeGainMultiplier(gameData, aiPlayerId, opponentId);
        }
        if (effect instanceof DiscardEffect discard
                && discard.player().declaresTarget() && !discard.random()) {
            if (!canTargetPlayer(gameData, EffectOrigin.of(card), effect, opponentId, aiPlayerId)) {
                return 0;
            }
            int opponentHandSize = gameData.playerHands.getOrDefault(opponentId, List.of()).size();
            int discardAmount = amountEvaluationService.evaluate(gameData, discard.amount(),
                    AmountContext.forEstimation(aiPlayerId));
            int effectiveDiscards = Math.min(discardAmount, opponentHandSize);
            return effectiveDiscards * 4.0;
        }
        return 0;
    }

    /**
     * "Exile all cards from your hand, then draw that many cards": a step-result amount is 0 while estimating, so the
     * draw is scored by the cards in the hand the sequence exiles; 0 for any other sequence.
     */
    private double drawsForExiledHand(GameData gameData, SequenceEffect sequence, UUID aiPlayerId) {
        boolean exilesOwnHand = sequence.steps().stream().anyMatch(step -> step instanceof ExileTargetPlayerHandEffect
                hand && hand.players() instanceof PlayerSubject.You);
        boolean drawsThatMany = sequence.steps().stream().anyMatch(step -> step instanceof DrawCardEffect draw
                && draw.player() instanceof PlayerSubject.You
                && new AmountThisWay(StepKind.EXILE).equals(draw.amount()));
        return exilesOwnHand && drawsThatMany
                ? amountEvaluationService.evaluate(gameData, new CardsInHand(CountScope.CONTROLLER),
                        AmountContext.forEstimation(aiPlayerId)) * 6.0
                : 0;
    }

    private double evaluateEffects(GameData gameData, EffectOrigin origin, List<CardEffect> effects,
                                   UUID aiPlayerId, UUID opponentId,
                                   List<Permanent> aiBattlefield, List<Permanent> oppBattlefield) {
        double value = 0;
        for (CardEffect effect : effects) {
            value += evaluateSingleEffect(gameData, origin, effect, aiPlayerId, opponentId,
                    aiBattlefield, oppBattlefield);
        }
        return value;
    }

    private double evaluateSingleEffect(GameData gameData, EffectOrigin origin, CardEffect effect,
                                        UUID aiPlayerId, UUID opponentId,
                                        List<Permanent> aiBattlefield, List<Permanent> oppBattlefield) {
        // Modal spells: evaluate each option and return the best value
        if (effect instanceof ChooseOneEffect coe) {
            double bestValue = 0;
            for (ChooseOneEffect.ChooseOneOption option : coe.options()) {
                double optionValue = evaluateEffects(gameData, origin, option.effects(),
                        aiPlayerId, opponentId, aiBattlefield, oppBattlefield);
                bestValue = Math.max(bestValue, optionValue);
            }
            return bestValue;
        }
        if (effect instanceof TargetPlayerChoosesOneEffect choice) {
            return choice.options().stream()
                    .mapToDouble(option -> evaluateSingleEffect(gameData, origin, option.effect(),
                            aiPlayerId, opponentId, aiBattlefield, oppBattlefield))
                    .max()
                    .orElse(0);
        }

        // Sequence: steps resolve in order as one effect — score as the sum of the steps.
        if (effect instanceof SequenceEffect sequence) {
            double total = 0;
            for (CardEffect step : sequence.steps()) {
                total += evaluateSingleEffect(gameData, origin, step,
                        aiPlayerId, opponentId, aiBattlefield, oppBattlefield);
            }
            return total + drawsForExiledHand(gameData, sequence, aiPlayerId);
        }

        // Removal (destroy / exile / single-target bounce) — see removalScore for the per-kind factors
        if (AiUtils.unconditional(effect) instanceof RemovalEffect rem && rem.removalKind() != null) {
            return removalScore(gameData, origin, effect, rem.removalKind(), oppBattlefield, opponentId, aiPlayerId);
        }

        if (effect instanceof TapPermanentsEffect tap && tap.subject() instanceof PermanentSubject.Target) {
            return evaluateTargetTapValue(gameData, origin, effect, oppBattlefield, opponentId, aiPlayerId);
        }

        // Steal (opponent loses creature + we gain it)
        if (effect instanceof ControlStealingEffect steal
                && Duration.PERMANENT.equals(steal.controlDuration())) {
            return bestTargetThreat(gameData, origin, effect, oppBattlefield, opponentId, aiPlayerId) * 1.8;
        }
        // Temporary steal (attack with opponent's creature this turn)
        if (effect instanceof ControlStealingEffect steal
                && Duration.UNTIL_END_OF_TURN.equals(steal.controlDuration())) {
            return bestTargetThreat(gameData, origin, effect, oppBattlefield, opponentId, aiPlayerId) * 1.2;
        }

        // Extra combat phase (Relentless Assault) — worth the attack damage it adds;
        // 0 when nothing gets an additional attack, so the cast is never a pure waste.
        if (effect instanceof AdditionalCombatPhaseEffect extraCombat && extraCombat.followedByMainPhase()) {
            return extraCombatDamageGain(gameData, origin.card(), aiPlayerId) * 1.2;
        }

        // "Can't block this turn" (Panic Attack, Stun, …) — only useful when the AI can
        // attack into blockers. Empty board / no attackers → 0 so "up to N" optional
        // targeting never looks like a free cast.
        PermanentSubject keptFromBlocking = keptFromBlocking(effect);
        if (keptFromBlocking != null) {
            return evaluateCantBlockValue(gameData, origin, effect, keptFromBlocking, aiPlayerId, opponentId,
                    aiBattlefield, oppBattlefield);
        }

        // Damage to creatures / any target. Player-only damage (canDamageCreatures() == false)
        // falls through to the player-damage branches below, whose recipient
        // decides the sign — a fact no descriptive interface method expresses.
        if (effect instanceof DamageDealingEffect dmg && dmg.canDamageCreatures()) {
            int damage = estimateDamageAmount(gameData, origin.card(), dmg.damageAmount(), aiPlayerId);
            return dmg.canDamagePlayers()
                    ? evaluateDamageEffect(gameData, origin, effect, damage, oppBattlefield, opponentId, aiPlayerId)
                    : evaluateDamageToCreature(gameData, origin, effect, damage, oppBattlefield, opponentId, aiPlayerId);
        }
        if (effect instanceof DealDamageEffect dmg && dmg.players() != null && dmg.players().declaresTarget()) {
            return canTargetPlayer(gameData, origin, effect, opponentId, aiPlayerId)
                    ? estimateDamageAmount(gameData, origin.card(), dmg.damage(), aiPlayerId) * 1.5 : 0;
        }
        if (effect instanceof DealDamageEffect dmg && dmg.players() instanceof PlayerSubject.You) {
            return -estimateDamageAmount(gameData, origin.card(), dmg.damage(), aiPlayerId) * 1.5;
        }

        // Board wipes; a set the AI's opponents control ("each creature target opponent controls", Simoon; "destroy all
        // creatures target player controls", aimed at the opponent) spares the AI's own battlefield.
        // A filtered set ("each creature without flying", Tremor) is scored over the creatures it is dealt to.
        if (effect instanceof DealDamageEffect aoe && aoe.sweepsBoard()) {
            int damage = estimateDamageAmount(gameData, origin.card(), aoe.damage(), aiPlayerId);
            return evaluateBoardWipeDamage(gameData, damage, aiPlayerId, opponentId,
                    inSweptSet(gameData, aoe.subject(), aiBattlefield, aiPlayerId),
                    inSweptSet(gameData, aoe.subject(), oppBattlefield, aiPlayerId));
        }
        if (effect instanceof DealDamageEffect aoe && aoe.dealers() == null
                && aoe.recipient() == DealDamageEffect.Recipient.EACH_PERMANENT
                && aoe.subject() instanceof PermanentSubject.ControlledBy set && namesOpponentsOnly(set.players())) {
            int damage = estimateDamageAmount(gameData, origin.card(), aoe.damage(), aiPlayerId);
            FilterContext filterContext = FilterContext.of(gameData).withSourceControllerId(aiPlayerId);
            List<Permanent> dealt = oppBattlefield.stream()
                    .filter(p -> predicateEvaluationService.matchesPermanentPredicate(p, set.filter(), filterContext))
                    .toList();
            return evaluateBoardWipeDamage(gameData, damage, aiPlayerId, opponentId, List.of(), dealt);
        }
        if (effect instanceof DealDamageEffect each && each.dealers() == null
                && each.recipient() == DealDamageEffect.Recipient.EACH_TARGET) {
            int damage = estimateDamageAmount(gameData, origin.card(), each.damage(), aiPlayerId);
            return evaluateDamageToEachTarget(gameData, origin, each, damage, oppBattlefield, opponentId, aiPlayerId);
        }
        if (effect instanceof DestroyTargetPermanentEffect wipe && wipe.sweepsBoard()) {
            return evaluateDestroyAllValue(gameData, wipe.setFilter(), aiPlayerId, opponentId,
                    destroysOpponentsOnly(wipe) ? List.of() : aiBattlefield, oppBattlefield);
        }

        // "Choose up to one target creature, then airbend all other creatures" (Avatar's Wrath): a sweep that spares
        // the AI's own best creature, its target.
        if (effect instanceof AirbendTargetPermanentEffect airbend
                && airbend.subject() instanceof PermanentSubject.Except except
                && except.permanents() instanceof PermanentSubject.ControlledBy set
                && set.players() instanceof PlayerSubject.Each each && each.relation() == PlayerSubject.Relation.ALL) {
            Permanent spared = except.excluded() instanceof PermanentSubject.TargetDeclaredElsewhere
                    ? aiBattlefield.stream()
                            .filter(p -> gameQueryService.isCreature(gameData, p))
                            .filter(legalTargets(gameData, origin, null, aiPlayerId))
                            .max(Comparator.comparingDouble(
                                    p -> boardEvaluator.creatureScore(gameData, p, aiPlayerId, opponentId)))
                            .orElse(null)
                    : null;
            List<Permanent> aiAirbent = aiBattlefield.stream().filter(p -> p != spared).toList();
            return evaluateDestroyAllValue(gameData, set.filter(), aiPlayerId, opponentId, aiAirbent, oppBattlefield);
        }

        // Draw
        if (AiUtils.drawOf(effect) instanceof CardDrawingEffect draw) {
            Double score = drawScore(gameData, draw, aiPlayerId);
            if (score != null) {
                return score;
            }
        }

        // Bounce (single-target bounce is handled by the removal branch above; this is the
        // mass "return every matching permanent" board sweep). Only permanents matching the
        // effect's filter are actually bounced (a null filter matches everything), so a
        // colour/type-restricted sweep like Hibernation must not be scored as if it returns
        // every creature — that made the AI cast it with nothing matching on board.
        if (effect instanceof ReturnToHandEffect bounce && bounce.sweepsBoard()) {
            FilterContext filterContext = FilterContext.of(gameData).withSourceControllerId(aiPlayerId);
            java.util.function.Predicate<Permanent> bounced = p ->
                    gameQueryService.isCreature(gameData, p)
                    && (bounce.filter() == null
                        || predicateEvaluationService.matchesPermanentPredicate(p, bounce.filter(), filterContext));
            double oppValue = oppBattlefield.stream()
                    .filter(bounced)
                    .mapToDouble(p -> boardEvaluator.creatureScore(gameData, p, opponentId, aiPlayerId))
                    .sum();
            double aiValue = aiBattlefield.stream()
                    .filter(bounced)
                    .mapToDouble(p -> boardEvaluator.creatureScore(gameData, p, aiPlayerId, opponentId))
                    .sum();
            return (oppValue - aiValue) * 0.6;
        }

        // Tokens
        if (effect instanceof TokenCreatingEffect token && token.tokenController() instanceof PlayerSubject.You) {
            int tokenAmount = amountEvaluationService.evaluate(gameData, token.tokenAmount(),
                    AmountContext.forEstimation(aiPlayerId));
            if (token.tokenType() == CardType.CREATURE) {
                double tokenScore = token.tokenPower() * 3.0 + token.tokenToughness() * 1.5;
                return tokenScore * tokenAmount;
            } else {
                return 3.0 * tokenAmount;
            }
        }

        // Life — scaled by danger level: more valuable when AI is under pressure
        if (effect instanceof LifeGainEffect gain && gainsForSelf(origin.card(), gain)) {
            int gainAmount = amountEvaluationService.evaluate(gameData, gain.lifeGainAmount(),
                    AmountContext.forEstimation(aiPlayerId));
            return gainAmount * 0.5 * lifeGainMultiplier(gameData, aiPlayerId, opponentId);
        }
        if (effect instanceof LoseLifeEffect lose) {
            if (lose.player() instanceof PlayerSubject.You) {
                // Controller loses life — a cost/drawback (formerly LoseLifeEffect).
                int amount = amountEvaluationService.evaluate(gameData, lose.amount(),
                        AmountContext.forEstimation(aiPlayerId));
                return -amount * 0.5 * lifeGainMultiplier(gameData, aiPlayerId, opponentId);
            }
            if (lose.player() instanceof PlayerSubject.Each each
                    && each.relation() == PlayerSubject.Relation.OPPONENTS) {
                // Formerly only the X-scaled drain (Exsanguinate) was scored; the fixed
                // "each opponent loses N life" variants were not — kept faithful.
                if (lose.controllerGainsLifeLost() && amountEvaluationService.referencesXValue(lose.amount())) {
                    int estimatedX = estimateMaxX(gameData, origin.card(), aiPlayerId);
                    if (estimatedX <= 0) return 0;
                    return estimatedX * 1.5 + estimatedX * 0.5 * lifeGainMultiplier(gameData, aiPlayerId, opponentId); // drain value
                }
                return 0;
            }
            // Target player / each player were not scored before.
            return 0;
        }

        // Discard
        if (effect instanceof DiscardEffect discard
                && discard.player().declaresTarget() && !discard.random()) {
            if (!canTargetPlayer(gameData, origin, effect, opponentId, aiPlayerId)) {
                return 0;
            }
            int opponentHandSize = gameData.playerHands.getOrDefault(opponentId, List.of()).size();
            int discardAmount = amountEvaluationService.evaluate(gameData, discard.amount(),
                    AmountContext.forEstimation(aiPlayerId));
            int effectiveDiscards = Math.min(discardAmount, opponentHandSize);
            return effectiveDiscards * 4.0;
        }

        // Counter
        if (effect instanceof CounterSpellEffect) {
            // Counter spells are reactive - value depends on what's on the stack
            if (!gameData.stack.isEmpty()) {
                // A face-down spell is judged by its face-down characteristics, mana value 0 (CR 708.4).
                StackEntry topSpell = gameData.stack.getFirst();
                return (topSpell.isCastFaceDown() ? 0 : gameData.manaValueOf(topSpell.getCard())) * 5.0;
            }
            return 0;
        }

        // P/T boost to target creature
        if (CreatureBoostEffect.targetedBoost(effect) instanceof CreatureBoostEffect boost) {
            AmountContext ctx = AmountContext.forEstimation(aiPlayerId);
            double value = amountEvaluationService.evaluate(gameData, boost.powerBoost(), ctx) * 2.0
                    + amountEvaluationService.evaluate(gameData, boost.toughnessBoost(), ctx);
            if (value <= 0) {
                return value;
            }
            // One of the opponent's creatures is worth pumping when that lets a removal spell reach it.
            List<Permanent> worthPumping = new ArrayList<>(aiBattlefield);
            if (origin.card() != null) {
                worthPumping.addAll(sizeGatedRemovalPump.findEnabledOpponentCreatures(gameData, origin.card(),
                        aiPlayerId, opponentId));
            }
            return bestTargetValue(gameData, origin, effect, worthPumping, aiPlayerId, p -> true, p -> value);
        }

        // Divided damage among creatures (fixed total, no player targets — e.g. Ignite Disorder)
        if (effect instanceof DealDividedDamageEffect divided
                && divided.mode() == DivisionMode.CHOSEN && !divided.etbAssignments()
                && !divided.canTargetPlayers() && divided.totalDamage() instanceof Fixed fixedTotal) {
            return evaluateDamageToCreature(gameData, origin, effect, fixedTotal.value(), oppBattlefield, opponentId,
                    aiPlayerId);
        }

        return 0;
    }

    // ===== Synergy detection =====

    /**
     * Adds bonus value when a spell synergizes with the current board or hand state.
     * Checks 5 common patterns: sacrifice + tokens, equipment + evasion,
     * death triggers + sacrifice outlets, anthem + wide board, and token makers + death triggers.
     */
    double synergyBonus(GameData gameData, Card card, UUID aiPlayerId,
                        List<Permanent> aiBattlefield, List<Permanent> oppBattlefield) {
        double bonus = 0;
        bonus += sacrificeWithTokensBonus(gameData, card, aiBattlefield);
        bonus += equipmentWithEvasionBonus(gameData, card, aiPlayerId, aiBattlefield);
        bonus += deathTriggerWithSacOutletBonus(card, aiBattlefield);
        bonus += anthemWithWideBoardBonus(gameData, card, aiPlayerId, aiBattlefield);
        bonus += tokenMakerWithDeathTriggersBonus(gameData, card, aiPlayerId, aiBattlefield);
        return bonus;
    }

    /**
     * If the spell requires sacrificing a creature and the AI controls expendable tokens,
     * the sacrifice cost is effectively cheaper. Returns a bonus that partially offsets
     * the sacrifice penalty.
     */
    private double sacrificeWithTokensBonus(GameData gameData, Card card, List<Permanent> aiBattlefield) {
        boolean hasSacCost = false;

        // Check spell-level sacrifice costs
        for (CardEffect effect : card.getCastingCostsAndSpellEffects()) {
            if (effect instanceof CostEffect cost && cost.sacrificesChosenCreature()) {
                hasSacCost = true;
                break;
            }
        }

        // Check activated abilities for sacrifice costs (a chosen creature, or the source itself)
        if (!hasSacCost) {
            for (ActivatedAbility ability : card.getActivatedAbilities(Zone.BATTLEFIELD)) {
                for (CardEffect effect : ability.getEffects()) {
                    if (effect instanceof CostEffect cost
                            && (cost.sacrificesChosenCreature() || cost.consumesSourcePermanent())) {
                        hasSacCost = true;
                        break;
                    }
                }
                if (hasSacCost) break;
            }
        }

        if (!hasSacCost) return 0;

        // Count expendable token creatures
        long tokenCount = aiBattlefield.stream()
                .filter(p -> gameQueryService.isCreature(gameData, p) && p.getCard().isToken())
                .count();

        if (tokenCount == 0) return 0;

        // Each token makes sacrifice costs cheaper — a 1/1 token has ~4.5 creature score,
        // so having tokens reduces the effective cost. Cap at 8.0 bonus.
        return Math.min(tokenCount * 4.0, 8.0);
    }

    /**
     * Equipment that grants P/T or keywords is more valuable when the AI controls evasive
     * creatures (flying, menace, cant-be-blocked, etc.) that can deliver the extra damage.
     */
    private double equipmentWithEvasionBonus(GameData gameData, Card card, UUID aiPlayerId,
                                             List<Permanent> aiBattlefield) {
        if (!card.getSubtypes().contains(CardSubtype.EQUIPMENT)) return 0;

        // Check if this equipment grants a meaningful P/T boost
        double equipBoost = 0;
        for (CardEffect effect : card.getStaticEffects()) {
            StaticBoostReading boost = StaticBoostReading.of(amountEvaluationService, gameData, effect, null,
                    aiPlayerId);
            if (boost != null && GrantSubjectShapes.namesAttachedCreature(boost.subject())) {
                equipBoost += boost.powerBoost() * 3.0 + boost.toughnessBoost() * 1.5;
            }
        }
        if (equipBoost <= 0) return 0;

        // Check for evasive creatures on the AI's board
        boolean hasEvasive = aiBattlefield.stream()
                .filter(p -> gameQueryService.isCreature(gameData, p))
                .anyMatch(p -> gameQueryService.hasKeyword(gameData, p, Keyword.FLYING)
                        || gameQueryService.hasKeyword(gameData, p, Keyword.MENACE)
                        || gameQueryService.hasKeyword(gameData, p, Keyword.FEAR)
                        || gameQueryService.hasKeyword(gameData, p, Keyword.INTIMIDATE)
                        || gameQueryService.hasCantBeBlocked(gameData, p));

        // Equipment on an evasive creature is ~50% more effective
        return hasEvasive ? equipBoost * 0.5 : 0;
    }

    /**
     * Whether {@code card} has a "whenever a creature dies" or "whenever a creature you control dies" triggered
     * ability, "another" or "this or another" included.
     */
    private static boolean hasCreatureDeathTrigger(Card card) {
        return card.getTriggeredAbilities().stream()
                .flatMap(ability -> ability.conditions().stream())
                .anyMatch(condition -> condition.trigger() instanceof ZoneChangeTrigger trigger
                        && trigger.from().equals(Set.of(Zone.BATTLEFIELD)) && trigger.to() == Zone.GRAVEYARD
                        && trigger.relation() != ObjectRelation.THIS
                        && (trigger.relation().youControl() || trigger.relation() == ObjectRelation.ANY
                        || trigger.relation() == ObjectRelation.ANOTHER
                        || trigger.relation() == ObjectRelation.THIS_OR_ANOTHER));
    }

    /**
     * A creature with "whenever a creature dies" triggers is more valuable when the AI
     * already controls sacrifice outlets (activated abilities with a "sacrifice a creature" cost).
     */
    private double deathTriggerWithSacOutletBonus(Card card, List<Permanent> aiBattlefield) {
        if (!hasCreatureDeathTrigger(card)) return 0;

        // Check if the AI controls a sacrifice outlet
        boolean hasSacOutlet = aiBattlefield.stream().anyMatch(p -> hasSacrificeAbility(p.getCard()));

        // A death-trigger creature with a sacrifice outlet gets a significant bonus
        // because deaths can be triggered at will
        return hasSacOutlet ? 6.0 : 0;
    }

    /**
     * Anthem/lord effects are more valuable the wider the board is.
     * If the AI already controls 3+ creatures, casting a lord/anthem is a bigger swing.
     */
    private double anthemWithWideBoardBonus(GameData gameData, Card card, UUID aiPlayerId,
                                            List<Permanent> aiBattlefield) {
        // Check if this card has an anthem/lord static boost
        double perCreatureBoost = 0;
        for (CardEffect effect : card.getStaticEffects()) {
            StaticBoostReading boost = StaticBoostReading.of(amountEvaluationService, gameData, effect, null,
                    aiPlayerId);
            if (boost != null) {
                if (GrantSubjectShapes.namesAnthemSet(boost.subject())) {
                    perCreatureBoost += boost.perCreatureValue();
                }
            } else if (effect instanceof KeywordGrantingEffect grant) {
                if (GrantSubjectShapes.namesAnthemSet(grant.subject())) {
                    perCreatureBoost += grant.keywords().size() * 3.0;
                }
            }
        }
        if (perCreatureBoost <= 0) return 0;

        long creatureCount = aiBattlefield.stream()
                .filter(p -> gameQueryService.isCreature(gameData, p))
                .count();

        // The lordBonus in BoardEvaluator already counts buffed creatures, but that's
        // for threat scoring. Here we add extra synergy when the board is wide (3+).
        // The wider the board, the more the anthem overperforms its base value.
        if (creatureCount >= 5) return perCreatureBoost * 1.5;
        if (creatureCount >= 3) return perCreatureBoost * 0.75;
        return 0;
    }

    /**
     * Token-making spells are more valuable when the AI controls permanents with
     * "whenever a creature dies" or "whenever a creature enters" triggers.
     */
    private double tokenMakerWithDeathTriggersBonus(GameData gameData, Card card, UUID aiPlayerId, List<Permanent> aiBattlefield) {
        // Check if this card creates creature tokens
        int tokenCount = 0;
        for (CardEffect effect : card.getCastingCostsAndSpellEffects()) {
            if (effect instanceof TokenCreatingEffect token && token.tokenType() == CardType.CREATURE
                    && token.tokenController() instanceof PlayerSubject.You) {
                tokenCount += amountEvaluationService.evaluate(gameData, token.tokenAmount(),
                        AmountContext.forEstimation(aiPlayerId));
            }
        }
        for (CardEffect effect : card.getOwnEntryEffects()) {
            if (effect instanceof TokenCreatingEffect token && token.tokenType() == CardType.CREATURE
                    && token.tokenController() instanceof PlayerSubject.You) {
                tokenCount += amountEvaluationService.evaluate(gameData, token.tokenAmount(),
                        AmountContext.forEstimation(aiPlayerId));
            }
        }
        if (tokenCount == 0) return 0;

        double bonus = 0;

        // Check for "creature dies" triggers on the battlefield
        for (Permanent perm : aiBattlefield) {
            if (hasCreatureDeathTrigger(perm.getCard())) {
                bonus += 3.0;
            }
            // Sacrifice outlets make tokens doubly useful — both as sac fodder and trigger fuel
            if (hasSacrificeAbility(perm.getCard())) {
                bonus += 3.0;
            }
        }

        // Scale by number of tokens created
        return Math.min(bonus * tokenCount, 15.0);
    }

    /**
     * Checks whether a card has an activated ability with a sacrifice-creature cost,
     * indicating it's a sacrifice outlet.
     */
    private boolean hasSacrificeAbility(Card card) {
        for (ActivatedAbility ability : card.getActivatedAbilities(Zone.BATTLEFIELD)) {
            for (CardEffect effect : ability.getEffects()) {
                if (effect instanceof CostEffect cost && cost.sacrificesChosenCreature()) {
                    return true;
                }
            }
        }
        return false;
    }

    private double evaluateAura(GameData gameData, Card card, UUID aiPlayerId, UUID opponentId,
                                List<Permanent> aiBattlefield, List<Permanent> oppBattlefield) {
        double value = 0;
        boolean isBeneficial = false;

        for (CardEffect effect : card.getStaticEffects()) {
            StaticBoostReading boost = StaticBoostReading.of(amountEvaluationService, gameData, effect, null,
                    aiPlayerId);
            if (boost != null && GrantSubjectShapes.namesAttachedCreature(boost.subject())) {
                isBeneficial = true;
                value += boost.powerBoost() * 2.0 + boost.toughnessBoost();
            }
            if (effect instanceof KeywordGrantingEffect grant
                    && GrantSubjectShapes.namesAttachedCreature(grant.subject())) {
                isBeneficial = true;
                value += 3;
            }
        }

        if (AiTargetSelector.isControllerBeneficialLandAura(card)) {
            // Extra mana every turn, once it has a land of ours to enchant
            return aiBattlefield.stream().anyMatch(legalTargets(gameData, card, null, aiPlayerId)) ? 4 : 0;
        }

        if (isBeneficial) {
            // Only worth casting if we have a creature it can enchant
            boolean hasCreature = aiBattlefield.stream()
                    .filter(p -> gameQueryService.isCreature(gameData, p))
                    .anyMatch(legalTargets(gameData, card, null, aiPlayerId));
            return hasCreature ? value : 0;
        }

        // Detrimental aura - value based on neutralizing opponent's best creature
        return bestTargetThreat(gameData, EffectOrigin.of(card), null, oppBattlefield, opponentId, aiPlayerId) * 0.8;
    }

    /** The creatures {@code effect} says can't block this turn or combat, {@code null} for any other effect. */
    public static PermanentSubject keptFromBlocking(CardEffect effect) {
        return switch (effect) {
            case ApplyRuleToPermanentEffect apply when apply.rule() instanceof CantBlockEffect -> apply.subject();
            case GrantStaticEffectToPlayerEffect grant when grant.staticEffect() instanceof CantBlockEffect cantBlock ->
                    cantBlock.subject();
            case null, default -> null;
        };
    }

    /**
     * Scores a "creatures can't block this turn" effect. Returns 0 when the AI has no
     * creatures that can attack this turn, or when no opponent blockers would be
     * affected — so Panic Attack / Stun are never cast as empty board dumps. A target()
     * subject is capped at the spell's max targets; a set scores every matching
     * untapped opposing creature.
     */
    private double evaluateCantBlockValue(GameData gameData, EffectOrigin origin, CardEffect effect,
                                          PermanentSubject subject, UUID aiPlayerId, UUID opponentId,
                                          List<Permanent> aiBattlefield, List<Permanent> oppBattlefield) {
        boolean hasAttacker = aiBattlefield.stream().anyMatch(p -> canAttackThisTurn(gameData, p));
        if (!hasAttacker) return 0;

        FilterContext filterContext = FilterContext.of(gameData).withSourceControllerId(aiPlayerId);
        PermanentPredicate setFilter = subject instanceof PermanentSubject.ControlledBy set
                ? set.filter() : null;
        List<Permanent> blockers = oppBattlefield.stream()
                .filter(p -> gameQueryService.isCreature(gameData, p) && !p.isTapped())
                .filter(p -> setFilter == null
                        || predicateEvaluationService.matchesPermanentPredicate(p, setFilter, filterContext))
                .sorted(Comparator.comparingDouble(
                        (Permanent p) -> boardEvaluator.creatureScore(gameData, p, opponentId, aiPlayerId)).reversed())
                .toList();
        if (blockers.isEmpty()) return 0;

        // A target player's or every player's creatures: all of them; the rest of a target's controller's creatures
        // (Mark for Death) and an Aura's host are not scored.
        int maxNeutralized = switch (subject) {
            case PermanentSubject.Target ignored -> origin.maxTargets();
            case PermanentSubject.ControlledBy set when !(set.players() instanceof PlayerSubject.ControllerOf) ->
                    blockers.size();
            default -> 0;
        };
        if (maxNeutralized <= 0) return 0;

        Predicate<Permanent> reached = subject instanceof PermanentSubject.Target
                ? legalTargets(gameData, origin, effect, aiPlayerId) : p -> true;
        return blockers.stream()
                .filter(reached)
                .mapToDouble(p -> boardEvaluator.creatureScore(gameData, p, opponentId, aiPlayerId) * 0.3
                        - targetingCost(gameData, origin, effect, p, aiPlayerId))
                .filter(value -> value > 0)
                .limit(maxNeutralized)
                .sum();
    }

    private boolean canAttackThisTurn(GameData gameData, Permanent permanent) {
        if (!gameQueryService.isCreature(gameData, permanent)) return false;
        if (gameQueryService.hasKeyword(gameData, permanent, Keyword.DEFENDER)) return false;
        if (permanent.isTapped()) return false;
        return !permanent.isSummoningSick()
                || gameQueryService.hasKeyword(gameData, permanent, Keyword.HASTE);
    }

    /** Whether an untap names the creatures that attacked this turn ("untap all creatures that attacked this turn"). */
    private static boolean untapsAttackedCreatures(UntapPermanentsEffect untap) {
        return untap.subject() instanceof PermanentSubject.ControlledBy controlledBy
                && matchesAttackedThisTurn(controlledBy.filter());
    }

    private static boolean matchesAttackedThisTurn(PermanentPredicate filter) {
        return filter instanceof PermanentAttackedThisTurnPredicate
                || filter instanceof PermanentAllOfPredicate allOf
                && allOf.predicates().stream().anyMatch(SpellEvaluator::matchesAttackedThisTurn);
    }

    /**
     * Estimates the attack damage an extra-combat card (Relentless Assault) adds this
     * turn. Creatures that already attacked count when the card untaps attackers (or
     * they stayed untapped via vigilance); creatures that haven't attacked count only
     * after combat, where the extra phase grants an attack they otherwise wouldn't get —
     * in the precombat main the extra combat merely front-loads their single attack.
     * Returns 0 when the cast would grant no additional attacks.
     */
    public double extraCombatDamageGain(GameData gameData, Card card, UUID aiPlayerId) {
        boolean untapsAttackers = card != null && card.getSpellEffects().stream()
                .anyMatch(e -> e instanceof UntapPermanentsEffect untap
                        && untapsAttackedCreatures(untap));
        boolean afterCombat = gameData.currentStep == TurnStep.POSTCOMBAT_MAIN;

        double gain = 0;
        for (Permanent p : gameData.playerBattlefields.getOrDefault(aiPlayerId, List.of())) {
            if (!gameQueryService.isCreature(gameData, p)) continue;
            if (gameQueryService.hasKeyword(gameData, p, Keyword.DEFENDER)) continue;
            if (p.isSummoningSick() && !gameQueryService.hasKeyword(gameData, p, Keyword.HASTE)) continue;
            boolean attacksAgain = AttackHistory.creatureAttacked(gameData.turnHistory(), p.getId())
                    ? (untapsAttackers || !p.isTapped())
                    : (afterCombat && !p.isTapped());
            if (!attacksAgain) continue;
            gain += Math.max(0, gameQueryService.getEffectivePower(gameData, p));
        }
        return gain;
    }

    /**
     * Resolves a damage effect's {@link DynamicAmount} for heuristic estimation: X-based
     * amounts use the maximum X the AI could afford for the card, everything else
     * evaluates in a source-less estimation context.
     */
    int estimateDamageAmount(GameData gameData, Card card, DynamicAmount amount, UUID aiPlayerId) {
        if (amountEvaluationService.referencesXValue(amount)) {
            return estimateMaxX(gameData, card, aiPlayerId);
        }
        if (amount instanceof ChosenCreatureOrWarpedCardPower) {
            // The chosen object exists only once the spell is cast: estimate with the one the AI would choose.
            CreatureOrWarpedCardChoice choice = CreatureOrWarpedCardChoice.best(gameData, gameQueryService, aiPlayerId);
            return choice == null ? 0 : choice.power();
        }
        return amountEvaluationService.evaluate(gameData, amount, AmountContext.forEstimation(aiPlayerId));
    }

    private double evaluateDamageEffect(GameData gameData, EffectOrigin origin, CardEffect effect, int damage,
                                        List<Permanent> oppBattlefield, UUID opponentId, UUID aiPlayerId) {
        double bestKillValue = bestKillValue(gameData, origin, effect, damage, oppBattlefield, opponentId, aiPlayerId);
        double faceDamage = canTargetPlayer(gameData, origin, effect, opponentId, aiPlayerId) ? damage * 1.5 : 0;
        return Math.max(bestKillValue, faceDamage);
    }

    /** Damage that can only hit a creature: the best it kills, else a point per damage while it can hit one at all. */
    private double evaluateDamageToCreature(GameData gameData, EffectOrigin origin, CardEffect effect, int damage,
                                            List<Permanent> oppBattlefield, UUID opponentId, UUID aiPlayerId) {
        double bestKillValue = bestKillValue(gameData, origin, effect, damage, oppBattlefield, opponentId, aiPlayerId);
        return bestKillValue > 0 ? bestKillValue
                : bestTargetValue(gameData, origin, effect, oppBattlefield, aiPlayerId, p -> true, p -> damage * 1.0);
    }

    /** The threat of the best opposing creature {@code damage} kills, so lords and abilities count for more. */
    private double bestKillValue(GameData gameData, EffectOrigin origin, CardEffect effect, int damage,
                                 List<Permanent> oppBattlefield, UUID opponentId, UUID aiPlayerId) {
        return bestTargetValue(gameData, origin, effect, oppBattlefield, aiPlayerId,
                p -> gameQueryService.getEffectiveToughness(gameData, p) <= damage,
                p -> boardEvaluator.creatureThreatScore(gameData, p, opponentId, aiPlayerId));
    }

    /**
     * "N damage to each of [up to] N targets": each target is the opponent's creature it kills, by threat, or the
     * opponent when a player can be targeted, the best of them summed up to the card's target count.
     */
    private double evaluateDamageToEachTarget(GameData gameData, EffectOrigin origin, DealDamageEffect each, int damage,
                                              List<Permanent> oppBattlefield, UUID opponentId, UUID aiPlayerId) {
        List<Permanent> targets = oppBattlefield.stream()
                .filter(p -> gameQueryService.isCreature(gameData, p))
                .filter(legalTargets(gameData, origin, each, aiPlayerId))
                .toList();
        List<Double> values = new ArrayList<>(targets.stream()
                .filter(p -> gameQueryService.getEffectiveToughness(gameData, p) <= damage)
                .map(p -> boardEvaluator.creatureThreatScore(gameData, p, opponentId, aiPlayerId)
                        - targetingCost(gameData, origin, each, p, aiPlayerId))
                .filter(value -> value > 0)
                .toList());
        if (each.targetSpec().admits(TargetPredicate.Kind.PLAYER)
                && canTargetPlayer(gameData, origin, each, opponentId, aiPlayerId)) {
            values.add(damage * 1.5);
        }
        if (values.isEmpty()) {
            return targets.isEmpty() ? 0 : damage * 1.0;
        }
        values.sort(Comparator.reverseOrder());
        return values.stream().limit(origin.maxTargets()).mapToDouble(Double::doubleValue).sum();
    }

    /** "Destroy all [X] target player controls": the AI aims it at an opponent. */
    private static boolean destroysOpponentsOnly(DestroyTargetPermanentEffect wipe) {
        PermanentSubject set = wipe.subject() instanceof PermanentSubject.Except except
                ? except.permanents() : wipe.subject();
        return set instanceof PermanentSubject.ControlledBy controlledBy && namesOpponentsOnly(controlledBy.players());
    }

    /**
     * Players the AI's set effect reaches only on its opponents' side: a target player (the AI targets an opponent),
     * each opponent, the gift's opponent, or "that player or that planeswalker's controller" of a targeted player or
     * planeswalker.
     */
    private static boolean namesOpponentsOnly(PlayerSubject players) {
        return switch (players) {
            case PlayerSubject.TargetPlayer ignored -> true;
            case PlayerSubject.Each each -> each.relation() == PlayerSubject.Relation.OPPONENTS;
            case PlayerSubject.OpponentsOf of -> of.player() instanceof PlayerSubject.You;
            case PlayerSubject.GiftOpponent ignored -> true;
            case PlayerSubject.ControllerOf of -> of.permanent() instanceof PermanentSubject.Target;
            case PlayerSubject.AllOf all -> all.subjects().stream().allMatch(SpellEvaluator::namesOpponentsOnly);
            default -> false;
        };
    }

    /** The permanents of {@code battlefield} a set subject's filter admits; every one for an unfiltered set. */
    private List<Permanent> inSweptSet(GameData gameData, PermanentSubject subject, List<Permanent> battlefield,
                                       UUID aiPlayerId) {
        if (!(subject instanceof PermanentSubject.ControlledBy set) || set.filter() == null) {
            return battlefield;
        }
        FilterContext filterContext = FilterContext.of(gameData).withSourceControllerId(aiPlayerId);
        return battlefield.stream()
                .filter(p -> predicateEvaluationService.matchesPermanentPredicate(p, set.filter(), filterContext))
                .toList();
    }

    private double evaluateBoardWipeDamage(GameData gameData, int damage,
                                           UUID aiPlayerId, UUID opponentId,
                                           List<Permanent> aiBattlefield, List<Permanent> oppBattlefield) {
        double oppLosses = oppBattlefield.stream()
                .filter(p -> gameQueryService.isCreature(gameData, p))
                .filter(p -> gameQueryService.getEffectiveToughness(gameData, p) <= damage)
                .mapToDouble(p -> boardEvaluator.creatureScore(gameData, p, opponentId, aiPlayerId))
                .sum();

        double aiLosses = aiBattlefield.stream()
                .filter(p -> gameQueryService.isCreature(gameData, p))
                .filter(p -> gameQueryService.getEffectiveToughness(gameData, p) <= damage)
                .mapToDouble(p -> boardEvaluator.creatureScore(gameData, p, aiPlayerId, opponentId))
                .sum();

        double value = oppLosses - aiLosses;

        // Survival urgency: if facing lethal on board and the wipe removes the threat, add a large bonus
        int aiLife = gameData.getLife(aiPlayerId);
        if (aiLife > 0) {
            int totalOppDamage = computeOpponentBoardDamage(gameData, opponentId);
            if (totalOppDamage >= aiLife) {
                // The opponent's whole board less what the sweep kills: a creature outside its set survives it.
                int remainingOppDamage = totalOppDamage - oppBattlefield.stream()
                        .filter(p -> gameQueryService.isCreature(gameData, p))
                        .filter(p -> !gameQueryService.hasKeyword(gameData, p, Keyword.DEFENDER))
                        .filter(p -> gameQueryService.getEffectiveToughness(gameData, p) <= damage)
                        .mapToInt(p -> Math.max(0, gameQueryService.getEffectivePower(gameData, p)))
                        .sum();
                if (remainingOppDamage < aiLife) {
                    value += 30.0;
                }
            }
        }

        // Rebuild potential: if AI has creatures in hand to replay, the effective cost of wiping is lower
        if (aiLosses > 0) {
            double rebuildValue = computeRebuildPotential(gameData, aiPlayerId);
            value += Math.min(rebuildValue * 0.5, aiLosses * 0.7);
        }

        return value;
    }

    private double evaluateDestroyAllValue(GameData gameData, PermanentPredicate wipeFilter,
                                           UUID aiPlayerId, UUID opponentId,
                                           List<Permanent> aiBattlefield, List<Permanent> oppBattlefield) {
        FilterContext filterContext = FilterContext.of(gameData).withSourceControllerId(aiPlayerId);

        double oppValue = oppBattlefield.stream()
                .filter(p -> predicateEvaluationService.matchesPermanentPredicate(p, wipeFilter, filterContext))
                .mapToDouble(p -> {
                    if (gameQueryService.isCreature(gameData, p)) {
                        return boardEvaluator.creatureScore(gameData, p, opponentId, aiPlayerId);
                    }
                    return gameQueryService.getPermanentManaValue(gameData, p) * 3.0;
                })
                .sum();

        double aiValue = aiBattlefield.stream()
                .filter(p -> predicateEvaluationService.matchesPermanentPredicate(p, wipeFilter, filterContext))
                .mapToDouble(p -> {
                    if (gameQueryService.isCreature(gameData, p)) {
                        return boardEvaluator.creatureScore(gameData, p, aiPlayerId, opponentId);
                    }
                    return gameQueryService.getPermanentManaValue(gameData, p) * 3.0;
                })
                .sum();

        double value = oppValue - aiValue;

        // Survival urgency: if facing lethal on board and the wipe removes the threat, add a large bonus
        int aiLife = gameData.getLife(aiPlayerId);
        if (aiLife > 0) {
            int totalOppDamage = computeOpponentBoardDamage(gameData, opponentId);
            if (totalOppDamage >= aiLife) {
                int remainingOppDamage = oppBattlefield.stream()
                        .filter(p -> gameQueryService.isCreature(gameData, p))
                        .filter(p -> !gameQueryService.hasKeyword(gameData, p, Keyword.DEFENDER))
                        .filter(p -> !predicateEvaluationService.matchesPermanentPredicate(p, wipeFilter, filterContext))
                        .mapToInt(p -> Math.max(0, gameQueryService.getEffectivePower(gameData, p)))
                        .sum();
                if (remainingOppDamage < aiLife) {
                    value += 30.0;
                }
            }
        }

        // Rebuild potential: if AI has creatures in hand to replay, the effective cost of wiping is lower
        double aiCreatureLosses = aiBattlefield.stream()
                .filter(p -> gameQueryService.isCreature(gameData, p))
                .filter(p -> predicateEvaluationService.matchesPermanentPredicate(p, wipeFilter, filterContext))
                .mapToDouble(p -> boardEvaluator.creatureScore(gameData, p, aiPlayerId, opponentId))
                .sum();
        if (aiCreatureLosses > 0) {
            double rebuildValue = computeRebuildPotential(gameData, aiPlayerId);
            value += Math.min(rebuildValue * 0.5, aiCreatureLosses * 0.7);
        }

        return value;
    }

    /**
     * Scores single-target removal against the opponent's best creature, weighted by kind:
     * exile (1.1x) edges destroy (1.0x) because it dodges regeneration/death triggers, while
     * bounce (0.6x) is temporary. These are the exact factors the former per-type branches used.
     * <p>
     * Only creatures the engine lets the AI target count ({@link #legalTargets}), each less what its ward costs the AI
     * ({@link #targetingCost}).
     * When the opponent has no legal target but the AI does, a mandatory-target removal would be
     * forced onto the AI's own board, so the least valuable own legal creature is scored as a
     * loss — this stops the AI from casting e.g. Nekrataal just to destroy its own Serra Angel.
     */
    private double removalScore(GameData gameData, EffectOrigin origin, CardEffect effect, RemovalKind kind,
                                List<Permanent> oppBattlefield, UUID opponentId, UUID aiPlayerId) {
        double kindFactor = switch (kind) {
            case DESTROY -> 1.0;
            case EXILE -> 1.1;
            case BOUNCE -> 0.6;
        };

        Predicate<Permanent> legal = legalTargets(gameData, origin, effect, aiPlayerId);
        List<Permanent> legalOppTargets = oppBattlefield.stream()
                .filter(p -> gameQueryService.isCreature(gameData, p))
                .filter(legal)
                .toList();
        if (!legalOppTargets.isEmpty()) {
            double best = legalOppTargets.stream()
                    .mapToDouble(p -> boardEvaluator.creatureThreatScore(gameData, p, opponentId, aiPlayerId)
                            - targetingCost(gameData, origin, effect, p, aiPlayerId))
                    .max()
                    .orElse(0);
            return Math.max(best, 0) * kindFactor;
        }

        // No legal opponent target — the removal could only be aimed at the AI's own board.
        // Count the creature the AI would be forced to give up (the least valuable legal one)
        // as a loss so the rest of the card must outweigh it.
        List<Permanent> aiBattlefield = gameData.playerBattlefields.getOrDefault(aiPlayerId, List.of());
        double forcedOwnLoss = aiBattlefield.stream()
                .filter(p -> gameQueryService.isCreature(gameData, p))
                .filter(legal)
                .mapToDouble(p -> boardEvaluator.creatureThreatScore(gameData, p, aiPlayerId, opponentId))
                .min()
                .orElse(0);
        return -Math.max(forcedOwnLoss, 0) * kindFactor;
    }

    /**
     * The permanents {@code controllerId} could choose as the target of {@code effect} of {@code source}, answered by the
     * engine's own targeting rules (shroud, hexproof and what lifts it, protection, "can't be chosen", the target filter
     * of the effect's target group or mode, at any X the caster could pay for, and the rest the cast and the UI check).
     * An instant or sorcery is checked as the spell that targets, and so is what an Aura enchants or a spell chooses as
     * it is cast, for which {@code effect} is null; any other effect comes from its card's own enters trigger, so it is
     * checked as that triggered ability. An effect that targets nothing reaches every permanent.
     */
    public Predicate<Permanent> legalTargets(GameData gameData, Card source, CardEffect effect, UUID controllerId) {
        return legalTargets(gameData, EffectOrigin.of(source), effect, controllerId);
    }

    /**
     * As {@link #legalTargets(GameData, Card, CardEffect, UUID)}; an effect of an activated ability is checked as that
     * ability of its permanent, and one whose source isn't known only for what stops an ability whatever its source.
     */
    private Predicate<Permanent> legalTargets(GameData gameData, EffectOrigin origin, CardEffect effect,
                                              UUID controllerId) {
        if (!isTargeted(origin, effect)) {
            return target -> true;
        }
        TargetSource targeting = targetSource(gameData, origin, effect, controllerId);
        if (targeting.card() == null) {
            return target -> targetabilityService.reason(gameData, target, targeting).isEmpty();
        }
        List<TargetFilter> filters = targetFilters(origin, effect);
        if (!targeting.isSpell()) {
            List<TargetSource> abilities = filters.stream().map(targeting::withFilter).toList();
            return target -> abilities.stream().anyMatch(ability ->
                    validTargetService.isValidAbilityPermanentTarget(gameData, ability, target));
        }
        Card source = origin.card();
        int maxX = estimateMaxX(gameData, source, controllerId);
        List<CardEffect> using = effect == null ? targeting.effects() : List.of(effect);
        return target -> filters.stream().anyMatch(filter -> IntStream.rangeClosed(0, maxX).anyMatch(x ->
                validTargetService.isValidMultiTargetPermanent(gameData, targeting, target, filter, using, x)));
    }

    /** Whether {@code effect} of {@code origin} (null: the target of the card itself) has a target. */
    private static boolean isTargeted(EffectOrigin origin, CardEffect effect) {
        Card card = origin.card();
        return effect == null || effect.targetSpec() != TargetSpec.NONE
                || card != null && (card.getTargetFilter() != null || card.getEffectTargetIndex(effect) >= 0);
    }

    /** What targets for {@code effect} of {@code origin}: see {@link #legalTargets}. */
    private TargetSource targetSource(GameData gameData, EffectOrigin origin, CardEffect effect, UUID controllerId) {
        Card source = origin.card();
        if (source == null) {
            Permanent permanent = origin.permanent();
            return permanent == null
                    ? targetabilityService.activatedAbility(gameData, null, null, controllerId, List.of(), List.of())
                    : targetabilityService.activatedAbility(gameData, permanent.getCard(), permanent.getId(), controllerId,
                            List.of(effect), List.of());
        }
        if (effect == null) {
            return targetabilityService.spell(gameData, source, controllerId);
        }
        return source.hasType(CardType.INSTANT) || source.hasType(CardType.SORCERY)
                ? targetabilityService.spell(gameData, source, controllerId, List.of(effect), source.getTargetFilter())
                : targetabilityService.triggeredAbility(gameData, source, (UUID) null, controllerId, List.of(effect),
                        source.getTargetFilter());
    }

    /**
     * The filters {@code effect}'s target has to match one of: its activated ability's, its target group's, those of the
     * modes of its card that have it, or the card's own; a null one restricts nothing.
     */
    private static List<TargetFilter> targetFilters(EffectOrigin origin, CardEffect effect) {
        if (origin.ability() != null) {
            List<TargetFilter> groups = origin.ability().getMultiTargetFilters();
            return groups.isEmpty() ? Collections.singletonList(origin.ability().getTargetFilter()) : groups;
        }
        Card card = origin.card();
        int group = effect == null ? -1 : card.getEffectTargetIndex(effect);
        if (group >= 0 && group < card.getMultiTargetFilters().size()) {
            return Collections.singletonList(card.getMultiTargetFilters().get(group));
        }
        List<TargetFilter> ofModes = new ArrayList<>();
        Stream.concat(card.getSpellEffects().stream(), card.getOwnEntryEffects().stream())
                .filter(ChooseOneEffect.class::isInstance)
                .flatMap(modal -> ((ChooseOneEffect) modal).options().stream())
                .filter(option -> option.effects().contains(effect))
                .forEach(option -> {
                    if (option.targetFilters() == null || option.targetFilters().isEmpty()) {
                        ofModes.add(option.targetFilter());
                    } else {
                        ofModes.addAll(option.targetFilters());
                    }
                });
        return ofModes.isEmpty() ? Collections.singletonList(card.getTargetFilter()) : ofModes;
    }

    /** Whether {@code effect} of {@code origin} may choose {@code playerId} as its target, if it has one at all. */
    private boolean canTargetPlayer(GameData gameData, EffectOrigin origin, CardEffect effect, UUID playerId,
                                    UUID aiPlayerId) {
        return !isTargeted(origin, effect) || targetabilityService.playerReason(gameData, playerId,
                targetSource(gameData, origin, effect, aiPlayerId)).isEmpty();
    }

    /**
     * The value of the best creature of {@code battlefield} among those {@code reached} that {@code effect} of
     * {@code origin} can target, less what targeting it costs; 0 when none is worth it.
     */
    private double bestTargetValue(GameData gameData, EffectOrigin origin, CardEffect effect,
                                   List<Permanent> battlefield, UUID aiPlayerId, Predicate<Permanent> reached,
                                   ToDoubleFunction<Permanent> value) {
        double best = battlefield.stream()
                .filter(p -> gameQueryService.isCreature(gameData, p))
                .filter(reached)
                .filter(legalTargets(gameData, origin, effect, aiPlayerId))
                .mapToDouble(p -> value.applyAsDouble(p) - targetingCost(gameData, origin, effect, p, aiPlayerId))
                .max()
                .orElse(0);
        return Math.max(best, 0);
    }

    /** {@link #bestTargetValue} by the creatures' threat. */
    private double bestTargetThreat(GameData gameData, EffectOrigin origin, CardEffect effect,
                                    List<Permanent> oppBattlefield, UUID opponentId, UUID aiPlayerId) {
        return bestTargetValue(gameData, origin, effect, oppBattlefield, aiPlayerId, p -> true,
                p -> boardEvaluator.creatureThreatScore(gameData, p, opponentId, aiPlayerId));
    }

    /**
     * What aiming {@code effect} of {@code origin} at {@code target} costs the AI on top of the card, nothing for an effect
     * that targets nothing: the target's ward and other "counter it unless that player pays" abilities (CR 702.21a), as
     * the engine lists them ({@link TriggerIndex#wardCosts}): the mana value of a mana ward, the life a ward asks and
     * any other ransom as {@link #ransomCost} prices it. {@link Double#POSITIVE_INFINITY} when the AI can't pay, so the
     * spell or ability would be countered: the mana its untapped sources make, less the card's own mana value, doesn't
     * cover the ward's mana, or the ransom is one the AI never pays.
     */
    private double targetingCost(GameData gameData, EffectOrigin origin, CardEffect effect, Permanent target,
                                 UUID aiPlayerId) {
        if (!isTargeted(origin, effect)) {
            return 0;
        }
        List<CostEffect> costs = triggerIndex.wardCosts(gameData, target, aiPlayerId);
        if (costs.isEmpty()) {
            return 0;
        }
        Card card = origin.card();
        ManaPool pool = virtualManaPool(gameData, aiPlayerId);
        int manaLeft = Math.min(pool.getTotal(), pool.getMostMana()
                - (card == null || gameData.baseManaCostOf(card) == null ? 0
                : gameData.manaCostOf(card).getManaValue()));
        double cost = 0;
        for (CostEffect ransom : costs) {
            if (ransom instanceof PayManaCost mana) {
                int manaValue = mana.manaCost() == null ? 0 : new ManaCost(mana.manaCost()).getManaValue();
                manaLeft -= manaValue;
                cost += manaValue + (mana.lifeAmount() > 0
                        ? ransomCost(gameData, new PayLifeCost(new Fixed(mana.lifeAmount())), aiPlayerId) : 0);
            } else {
                cost += ransomCost(gameData, ransom, aiPlayerId);
            }
        }
        return manaLeft < 0 ? Double.POSITIVE_INFINITY : cost;
    }

    /**
     * Estimates the maximum X value the AI could afford for an X spell by building a virtual mana pool from the
     * current pool, its restricted mana included, and all untapped mana sources, judged as a payment for casting
     * {@code card}: restricted mana counts only where it may be spent on that spell, and the player's spending
     * permissions apply.
     */
    private int estimateMaxX(GameData gameData, Card card, UUID playerId) {
        if (card == null || gameData.baseManaCostOf(card) == null) return 0;
        ManaCost cost = gameData.manaCostOf(card);
        if (!cost.hasX()) return 0;

        ManaPool virtualPool = virtualManaPool(gameData, playerId);
        ManaSpendContext context = ManaSpendRules.contextFor(manaSpendRules, gameData, playerId, virtualPool,
                new ManaPaidFor.Spell(card));
        int maxX;
        if (card.getXColorRestrictions() != null) {
            maxX = cost.calculateMaxX(virtualPool, context, card.getXColorRestrictions(), 0);
        } else {
            maxX = cost.calculateMaxX(virtualPool, context, 0);
        }
        if (card.getXValueCap() != null) {
            int cap = amountEvaluationService.evaluate(gameData, card.getXValueCap(),
                    com.github.laxika.magicalvibes.service.effect.AmountContext.forCasting(playerId));
            maxX = Math.min(maxX, Math.max(0, cap));
        }
        return maxX;
    }

    /**
     * {@code playerId}'s mana pool, its restricted mana included, plus one tap of each untapped mana source that can
     * tap now: a fixed single-colour producer's amount of its colour, any other one mana of any colour.
     */
    private ManaPool virtualManaPool(GameData gameData, UUID playerId) {
        ManaPool currentPool = gameData.playerManaPools.get(playerId);
        ManaPool virtualPool = currentPool == null ? new ManaPool() : currentPool.copy();

        List<Permanent> battlefield = gameData.playerBattlefields.getOrDefault(playerId, List.of());
        for (Permanent perm : battlefield) {
            if (perm.isTapped()) continue;
            if (gameQueryService.isCreature(gameData, perm) && perm.isSummoningSick()
                    && !gameQueryService.hasKeyword(gameData, perm, Keyword.HASTE)) continue;
            // One tap: the first "{T}: Add …" ability that costs no mana and can be activated while a cost is paid.
            List<CardEffect> tapManaEffects = ManaAbilities.withIntrinsic(perm.getCard()).stream()
                    .filter(PotentialManaService::isFreeTapManaAbility)
                    .filter(ability -> !PotentialManaService.needsPriority(ability))
                    .findFirst()
                    .map(ActivatedAbility::getEffects)
                    .orElse(List.of());
            for (CardEffect manaEffect : tapManaEffects) {
                if (manaEffect instanceof ManaProducingEffect mp && mp.modeledByManaEstimator()) {
                    ManaColor color = mp.estimatedManaColor();
                    if (color != null) {
                        // Fixed single-color producer (basic land, mana dork) — a flat quantity.
                        int amt = mp.estimatedManaAmount() instanceof Fixed f ? f.value() : 0;
                        virtualPool.add(color, amt);
                    } else {
                        // Any-color / spend-restricted any-color producer → one flexible mana toward X.
                        virtualPool.add(ManaColor.COLORLESS);
                    }
                }
            }
        }

        return virtualPool;
    }

    /**
     * Evaluates how valuable a card is to keep in hand given the current board state,
     * for discard-to-hand-size decisions. Higher score = more worth keeping.
     *
     * Unlike estimateSpellValue (which scores "how good is this spell in a vacuum"),
     * this method adjusts for:
     * - Removal value: removal is more valuable when opponent has threats
     * - Land value: lands are more valuable when still ramping, less when flooded
     * - Redundancy: duplicate cards in hand are worth less (second copy discounted)
     * - Castability: uncastable cards (too expensive for available mana sources) are worth less
     */
    public double evaluateCardForDiscard(GameData gameData, Card card, List<Card> hand, UUID aiPlayerId) {
        UUID opponentId = getOpponentId(gameData, aiPlayerId);
        List<Permanent> aiBattlefield = gameData.playerBattlefields.getOrDefault(aiPlayerId, List.of());
        List<Permanent> oppBattlefield = gameData.playerBattlefields.getOrDefault(opponentId, List.of());

        // Lands: value depends on how many mana sources the AI already has
        if (card.hasType(CardType.LAND)) {
            return evaluateLandForDiscard(gameData, card, hand, aiBattlefield);
        }

        // Start with base spell value
        double value = estimateSpellValue(gameData, card, aiPlayerId);

        // Removal bonus: if opponent has threatening creatures, removal is more valuable
        value += removalContextBonus(gameData, card, opponentId, oppBattlefield, aiPlayerId);

        // Castability penalty: cards we can't cast soon are less valuable to keep
        value *= castabilityMultiplier(gameData, card, aiBattlefield, hand);

        // Redundancy penalty: second+ copy of same card in hand is worth less
        value *= redundancyMultiplier(card, hand);

        return value;
    }

    private double evaluateLandForDiscard(GameData gameData, Card card, List<Card> hand, List<Permanent> aiBattlefield) {
        long manaSourceCount = aiBattlefield.stream()
                .filter(p -> p.getCard().hasType(CardType.LAND) || hasOnTapManaEffects(p.getCard()))
                .count();

        // Count how many lands are already in hand (excluding this one)
        long landsInHand = hand.stream()
                .filter(c -> c.hasType(CardType.LAND) && c != card)
                .count();

        // Still developing mana base (0-4 sources): lands are very valuable
        if (manaSourceCount <= 4) {
            return 12.0;
        }

        // Mid-game (5-6 sources): lands still useful but less critical
        if (manaSourceCount <= 6) {
            // Check if hand has expensive spells that need more mana
            boolean hasExpensiveSpells = hand.stream()
                    .filter(c -> !c.hasType(CardType.LAND))
                    .anyMatch(c -> gameData.manaValueOf(c) > manaSourceCount);
            return hasExpensiveSpells ? 8.0 : 4.0;
        }

        // Late game (7+ sources): extra lands are mostly dead draws
        // But keep at least one land if we have expensive spells
        if (landsInHand > 0) {
            // Multiple lands in hand with 7+ mana sources — extra lands are low value
            return 1.0;
        }
        return 2.0;
    }

    private double removalContextBonus(GameData gameData, Card card, UUID opponentId,
                                       List<Permanent> oppBattlefield, UUID aiPlayerId) {
        List<CardEffect> removals = removalEffects(card);
        if (removals.isEmpty()) return 0;

        // Score based on the biggest threat the opponent has that the removal could be aimed at
        double bestThreat = oppBattlefield.stream()
                .filter(p -> gameQueryService.isCreature(gameData, p))
                .filter(removals.stream().map(removal -> legalTargets(gameData, card, removal, aiPlayerId))
                        .reduce(Predicate::or).orElseThrow())
                .mapToDouble(p -> boardEvaluator.creatureThreatScore(gameData, p, opponentId, aiPlayerId))
                .max()
                .orElse(0);

        // If opponent has big threats, removal is extra valuable
        if (bestThreat >= 15.0) return 8.0;
        if (bestThreat >= 10.0) return 4.0;
        if (bestThreat >= 5.0) return 2.0;
        return 0;
    }

    boolean hasRemovalEffects(Card card) {
        return !removalEffects(card).isEmpty();
    }

    private static List<CardEffect> removalEffects(Card card) {
        return Stream.concat(card.getCastingCostsAndSpellEffects().stream(), card.getOwnEntryEffects().stream())
                .flatMap(effect -> effect instanceof ChooseOneEffect modal
                        ? modal.options().stream().flatMap(option -> option.effects().stream()) : Stream.of(effect))
                .filter(SpellEvaluator::isRemovalEffect)
                .toList();
    }

    private static boolean isRemovalEffect(CardEffect effect) {
        // Single-target removal (destroy/exile/bounce) or creature-hitting damage counts as
        // removal; player-only damage (canDamageCreatures() == false) does not, matching the
        // former explicit any-target/creature-only list.
        return (AiUtils.unconditional(effect) instanceof RemovalEffect rem && rem.removalKind() != null)
                || (effect instanceof DamageDealingEffect dmg && dmg.canDamageCreatures())
                || (effect instanceof ControlStealingEffect steal
                        && Duration.PERMANENT.equals(steal.controlDuration()));
    }

    /**
     * Returns a multiplier (0.2–1.0) based on how many turns until we can cast this card.
     * Considers current mana sources and lands in hand (guaranteed future land drops).
     * Cards many turns away are heavily discounted; lacking lands in hand to bridge
     * the gap penalises further (topdecking lands is ~50% per draw). The card's mana cost and
     * mana value are read with its perpetual changes.
     */
    double castabilityMultiplier(GameData gameData, Card card, List<Permanent> aiBattlefield, List<Card> hand) {
        String manaCost = gameData.baseManaCostOf(card);
        if (manaCost == null || manaCost.isEmpty()) return 1.0;
        return castabilityMultiplier(card, gameData.manaValueOf(card), aiBattlefield, hand);
    }

    private double castabilityMultiplier(Card card, int manaValue, List<Permanent> aiBattlefield, List<Card> hand) {
        long totalMana = aiBattlefield.stream()
                .filter(p -> p.getCard().hasType(CardType.LAND) || hasOnTapManaEffects(p.getCard()))
                .count();

        // Can cast right now or next turn (with one more land drop)
        if (manaValue <= totalMana + 1) return 1.0;

        int turnsAway = (int) (manaValue - totalMana);

        // Count lands in hand (excluding the card being evaluated) — each guarantees
        // a future land drop, making expensive spells more reachable
        long landsInHand = hand.stream()
                .filter(c -> c != card && c.hasType(CardType.LAND))
                .count();

        // We need (turnsAway - 1) additional land drops beyond the next one.
        // Lands in hand cover some of those drops; the rest require topdecks,
        // which add ~0.5 effective turns each (~50% chance of drawing a land).
        long guaranteedDrops = Math.min(landsInHand, turnsAway - 1);
        long missingDrops = (turnsAway - 1) - guaranteedDrops;
        double effectiveTurnsAway = turnsAway + missingDrops * 0.5;

        // Smooth decay: each effective turn away reduces the multiplier by 0.15
        return Math.max(0.2, 1.0 - effectiveTurnsAway * 0.15);
    }

    /**
     * Returns a multiplier (0.5–1.0) that penalizes redundant copies of the same card.
     */
    private double redundancyMultiplier(Card card, List<Card> hand) {
        long copies = hand.stream()
                .filter(c -> c.getName() != null && c.getName().equals(card.getName()))
                .count();
        // First copy: full value. Second+: 50% value (discard the extra)
        return copies > 1 ? 0.5 : 1.0;
    }

    private boolean hasOnTapManaEffects(Card card) {
        return PotentialManaService.hasFreeTapManaAbility(card);
    }

    private double lifeGainMultiplier(GameData gameData, UUID aiPlayerId, UUID opponentId) {
        int aiLife = gameData.getLife(aiPlayerId);
        int opponentBoardDamage = computeOpponentBoardDamage(gameData, opponentId);
        return BoardEvaluator.lifeGainMultiplier(opponentBoardDamage, aiLife);
    }

    private UUID getOpponentId(GameData gameData, UUID playerId) {
        for (UUID id : gameData.orderedPlayerIds) {
            if (!id.equals(playerId)) {
                return id;
            }
        }
        return null;
    }
}
