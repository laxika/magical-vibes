package com.github.laxika.magicalvibes.service.cast;

import com.github.laxika.magicalvibes.model.ForetellCost;
import com.github.laxika.magicalvibes.model.rules.DamageHistory;
import com.github.laxika.magicalvibes.model.rules.ActivationHistory;
import com.github.laxika.magicalvibes.model.rules.LibraryHistory;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.AdventureCast;
import com.github.laxika.magicalvibes.model.BestowCast;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.DiscardCardCastingCost;
import com.github.laxika.magicalvibes.model.DiscardXCardsCastingCost;
import com.github.laxika.magicalvibes.model.CastingCost;
import com.github.laxika.magicalvibes.model.ExileCardsFromHandCastingCost;
import com.github.laxika.magicalvibes.model.ExileCardFromGraveyardCastingCost;
import com.github.laxika.magicalvibes.model.ExileNCardsFromGraveyardCastingCost;
import com.github.laxika.magicalvibes.model.ExilePermanentCastingCost;
import com.github.laxika.magicalvibes.model.ExileTopCardsFromGraveyardCastingCost;
import com.github.laxika.magicalvibes.model.FlashSurchargeCast;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.ForetellCast;
import com.github.laxika.magicalvibes.model.GraveyardCast;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.LifeCastingCost;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaCastingCost;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Emblem;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaPaidFor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.ManaSpendContext;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.RemoveCountersFromControlledCreaturesCastingCost;
import com.github.laxika.magicalvibes.model.RemoveXCountersFromControlledPermanentsCastingCost;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.SacrificePermanentsCost;
import com.github.laxika.magicalvibes.model.effect.ActivationCostModifierEffect;
import com.github.laxika.magicalvibes.model.effect.BuybackEffect;
import com.github.laxika.magicalvibes.model.effect.IncreaseActivationCostEffect;
import com.github.laxika.magicalvibes.model.effect.PayManaCost;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.SacrificeXPermanentsCastingCost;
import com.github.laxika.magicalvibes.model.ReturnPermanentsCost;
import com.github.laxika.magicalvibes.model.RevealCardsFromHandCastingCost;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.TapUntappedPermanentsCost;
import com.github.laxika.magicalvibes.model.effect.ActivatedAbilityCostIncreasingEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ActivatedAbilityAdditionalCostEffect;
import com.github.laxika.magicalvibes.model.effect.ActivatedAbilityCostReducingEffect;
import com.github.laxika.magicalvibes.model.effect.PayZeroRatherThanAbilityCostEffect;
import com.github.laxika.magicalvibes.model.effect.ActivatedAbilityKind;
import com.github.laxika.magicalvibes.model.effect.FirstActivatedAbilityCostReducingEffect;
import com.github.laxika.magicalvibes.model.effect.ReduceFirstActivatedAbilityCostForControlledCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.AdditionalSacrificePerManaSymbolTaxEffect;
import com.github.laxika.magicalvibes.model.effect.AlternativeCostForSpellsEffect;
import com.github.laxika.magicalvibes.model.effect.AlternativeSpellCost;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.SpellCastingAbilityGrantingEffect;
import com.github.laxika.magicalvibes.model.effect.PayLifeInsteadOfCommanderTaxEffect;
import com.github.laxika.magicalvibes.model.effect.CollectEvidenceCost;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.PayLifeEqualToSpellManaValueCost;
import com.github.laxika.magicalvibes.model.effect.KeywordCost;
import com.github.laxika.magicalvibes.model.effect.ModifyKeywordCostEffect;
import com.github.laxika.magicalvibes.model.effect.GraveyardActivatedAbilityCostReducingEffect;
import com.github.laxika.magicalvibes.model.effect.GlobalAttackLifeCostEffect;
import com.github.laxika.magicalvibes.model.effect.IncreaseCostOfSpellsTargetingThisSpellEffect;
import com.github.laxika.magicalvibes.model.effect.IncreaseOpponentCostForTargetingControlledPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.IncreaseSpellCostEffect;
import com.github.laxika.magicalvibes.model.effect.IncreaseOpponentLifeCostForTargetingControlledPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.LoyaltyAbilityCostIncreasingEffect;
import com.github.laxika.magicalvibes.model.effect.ReduceCastCostForMatchingSpellsEffect;
import com.github.laxika.magicalvibes.model.effect.ModifyCostForTargetingEffect;
import com.github.laxika.magicalvibes.model.effect.ModifyOwnCastCostForTargetingEffect;
import com.github.laxika.magicalvibes.model.effect.TargetPredicate;
import com.github.laxika.magicalvibes.model.effect.RequirePaymentToAttackEffect;
import com.github.laxika.magicalvibes.model.effect.RequirePhyrexianPaymentToAttackEffect;
import com.github.laxika.magicalvibes.model.filter.CardColorPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTruePredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasSourceChosenNamePredicate;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSourceChosenNamePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentTruePredicate;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.ConditionContext;
import com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService;
import com.github.laxika.magicalvibes.service.effect.cost.AdditionalSpellCostService;
import com.github.laxika.magicalvibes.service.spell.CastAnnouncer;
import com.github.laxika.magicalvibes.service.spell.CastCostQuestions;
import com.github.laxika.magicalvibes.service.spell.CastCosts;
import com.github.laxika.magicalvibes.service.spell.CostCandidates;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.target.TargetPredicateEvaluationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;
import java.util.function.ToIntFunction;
import java.util.stream.Stream;
import com.github.laxika.magicalvibes.model.effect.GrantFreeCastForNextMatchingSpellEffect;
import com.github.laxika.magicalvibes.model.effect.NextMatchingSpellCostEffect;

/**
 * Single source of truth for what a spell costs to cast: static cost increases/reductions
 * (dispatched to {@link CostModificationHandlerBean}s via the {@link CostModificationHandlerRegistry}),
 * targeting taxes, target-based reductions, alternative costs, and attack payment requirements.
 *
 * <p>Both the view side (playable-card previews in {@code GameActionAvailabilityService}) and the
 * validation/payment side ({@code SpellCastingService}) must go through this service so the UI
 * never advertises a different cost than the engine charges.
 */
@Component
@RequiredArgsConstructor
public class CastingCostService {

    private final CostModificationHandlerRegistry costModificationHandlerRegistry;
    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final ConditionEvaluationService conditionEvaluationService;
    private final AdditionalSpellCostService additionalSpellCostService;
    private final AmountEvaluationService amountEvaluationService;
    private final TargetPredicateEvaluationService targetPredicateEvaluationService;
    private final ManaSpendRules manaSpendRules;
    private final CastingPermissionService castingPermissionService;

    @org.springframework.beans.factory.annotation.Autowired
    @org.springframework.context.annotation.Lazy
    private CastCosts castCosts;

    @org.springframework.beans.factory.annotation.Autowired
    @org.springframework.context.annotation.Lazy
    private CastCostQuestions castCostQuestions;

    @org.springframework.beans.factory.annotation.Autowired
    @org.springframework.context.annotation.Lazy
    private CastAnnouncer castAnnouncer;

    /**
     * All cost-modifying static effects currently on the battlefield, in the command zone, in
     * emblems, or among active floating continuous effects that could affect spells cast by one
     * player, pre-collected in a single pass so per-card evaluation doesn't re-scan all permanents.
     */
    public record CostModifierSnapshot(List<CollectedCostModifier> modifiers) {
        public boolean containsEffect(Class<? extends CardEffect> effectType) {
            return modifiers.stream().anyMatch(modifier -> effectType.isInstance(modifier.effect()));
        }
    }

    public record AlternativeCostSelection(String manaCost, boolean castsWithWarp,
                                            CostEffect nonManaCost, UUID sourcePermanentId,
                                            boolean oncePerTurn) {

        public AlternativeCostSelection(String manaCost, boolean castsWithWarp) {
            this(manaCost, castsWithWarp, null, null, false);
        }

        /** The mana of this cost, the cost a cast paying it starts its total from: "" for life or energy. */
        public String paidManaCost() {
            return manaCost == null ? "" : manaCost;
        }
    }

    /** One kind of {@link ColoredCostChange}. */
    private enum ColoredChangeKind { INCREASE, REDUCTION, COLORED_ONLY_REDUCTION }

    /** Colored mana a cost change adds to a spell's cost or takes off it. */
    private record ColoredCostChange(ColoredChangeKind kind, ManaCost mana) {

        ManaCost applyTo(ManaCost cost) {
            return switch (kind) {
                case INCREASE -> cost.increasedBy(mana);
                case REDUCTION -> cost.reducedBy(mana);
                case COLORED_ONLY_REDUCTION -> cost.reducedByColoredOnly(mana);
            };
        }
    }

    /**
     * The generic mana the cost changes add to a spell's cost, and the modifiers that apply after them: a minimum total
     * cost.
     */
    private record GenericCostChange(int amount, List<CollectedCostModifier> afterOthers) {
    }

    /**
     * The cost change named by {@code key}, read from the game by {@code current}, or as it was locked in when the cast
     * in progress stopped for its caster to activate mana abilities ({@link GameData#castCostDetermination}, CR 601.2f).
     */
    private static <T> T determined(GameData gameData, java.util.function.Supplier<T> current, Object... key) {
        return gameData.castCostDetermination == null ? current.get()
                : gameData.castCostDetermination.determine(current, key);
    }

    record CollectedCostModifier(CostModificationHandlerBean handler, CardEffect effect, CostModificationSource source) {

        /** This modifier with its permanent as it is now. */
        CollectedCostModifier asItIsNow() {
            Permanent permanent = source.sourcePermanent();
            return permanent == null ? this : new CollectedCostModifier(handler, effect,
                    new CostModificationSource(new Permanent(permanent), source.controllerId(), source.sourceCard()));
        }

    }

    public CostModifierSnapshot buildCostModifierSnapshot(GameData gameData, UUID playerId) {
        List<CollectedCostModifier> modifiers = new ArrayList<>();
        for (GameQueryService.ActiveStaticEffect<CardEffect> active
                : gameQueryService.activeStaticEffects(gameData, CardEffect.class)) {
            Permanent perm = active.source();
            UUID pid = active.controllerId();
            CardEffect effect = active.effect();
            CostModificationHandlerBean handler = costModificationHandlerRegistry.getBattlefieldHandler(effect);
            if (handler != null) {
                modifiers.add(new CollectedCostModifier(handler, effect, new CostModificationSource(perm, pid)));
            }
        }
        for (UUID pid : gameData.orderedPlayerIds) {
            List<Card> commandZone = gameData.playerCommandZones.get(pid);
            if (commandZone == null) continue;
            for (Card card : List.copyOf(commandZone)) {
                for (CardEffect effect : card.getStaticEffects(Zone.COMMAND)) {
                    CostModificationHandlerBean handler = costModificationHandlerRegistry.getBattlefieldHandler(effect);
                    if (handler != null) {
                        modifiers.add(new CollectedCostModifier(handler, effect,
                                new CostModificationSource(null, pid, card)));
                    }
                }
            }
        }
        for (Emblem emblem : List.copyOf(gameData.emblems)) {
            for (CardEffect effect : emblem.staticEffects()) {
                CostModificationHandlerBean handler = costModificationHandlerRegistry.getBattlefieldHandler(effect);
                if (handler != null) {
                    modifiers.add(new CollectedCostModifier(handler, effect,
                            new CostModificationSource(null, emblem.controllerId())));
                }
            }
        }
        if (gameData.planechase != null) {
            UUID controllerId = gameData.planechase.controllerId;
            for (var planar : gameData.planechase.faceUp) {
                for (CardEffect effect : planar.getCard().getStaticEffects()) {
                    CostModificationHandlerBean handler = costModificationHandlerRegistry.getBattlefieldHandler(effect);
                    if (handler != null) {
                        modifiers.add(new CollectedCostModifier(handler, effect,
                                new CostModificationSource(null, controllerId)));
                    }
                }
            }
        }
        synchronized (gameData.floatingEffects) {
            for (var floating : gameData.floatingEffects) {
                CostModificationHandlerBean handler =
                        costModificationHandlerRegistry.getBattlefieldHandler(floating.effect());
                if (handler != null) {
                    // "The next spell target opponent casts" waits for the spell of the player its duration is
                    // measured from, as the duration clock judges the cast that uses it up. A modifier floated on a
                    // player ("spells they cast this turn cost {2} more", GrantStaticEffectToPlayerEffect) is that
                    // player's: its scope is judged from them, whoever controlled the effect that floated it.
                    UUID controllerId = floating.effect() instanceof NextMatchingSpellCostEffect
                            ? floating.durationPlayerId()
                            : floating.affectedPlayerId() != null ? floating.affectedPlayerId()
                            : floating.controllerId();
                    modifiers.add(new CollectedCostModifier(handler, floating.effect(),
                            new CostModificationSource(null, controllerId)));
                }
            }
        }
        return new CostModifierSnapshot(modifiers);
    }

    /** Returns the effective generic mana cost of the foretell special action. */
    public ManaCost getForetellActionCost(GameData gameData, UUID playerId) {
        int modifier = getForetellCostModifier(gameData, playerId, buildCostModifierSnapshot(gameData, playerId));
        if (modifier >= 0) {
            return new ManaCost("{" + (2 + modifier) + "}");
        }
        return new ManaCost("{2}").reducedBy(new ManaCost("{" + -modifier + "}"));
    }

    /** Returns the card's native or granted foretell cost, or {@code null} when it cannot be foretold. */
    public ForetellCost getForetellCost(GameData gameData, UUID playerId, Card card) {
        ManaCastingCost nativeCost = card.getCastingOption(ForetellCast.class)
                .map(ForetellCast::manaCostString)
                .filter(java.util.Objects::nonNull)
                .map(ManaCastingCost::new)
                .orElse(null);
        if (nativeCost != null) {
            return ForetellCost.of(new ManaCost(nativeCost.manaCost()));
        }

        CostModifierSnapshot snapshot = buildCostModifierSnapshot(gameData, playerId);
        for (CollectedCostModifier costModifier : snapshot.modifiers()) {
            ForetellCost granted = costModifier.handler().grantedForetellCost(
                    gameData, playerId, card, costModifier.effect(), costModifier.source());
            if (granted != null) {
                return granted;
            }
        }
        return null;
    }

    public boolean canForetellCard(GameData gameData, UUID playerId, Card card) {
        if (getForetellCost(gameData, playerId, card) != null) {
            return true;
        }
        return !card.hasType(com.github.laxika.magicalvibes.model.CardType.LAND)
                && buildCostModifierSnapshot(gameData, playerId).modifiers().stream().anyMatch(modifier ->
                modifier.effect() instanceof com.github.laxika.magicalvibes.model.effect.GrantForetellToNonlandCardsInHandEffect
                        && modifier.source().controlledBy(playerId));
    }

    /** Returns the net generic-mana delta applied to the foretell special action. */
    public int getForetellCostModifier(GameData gameData, UUID playerId) {
        return getForetellCostModifier(gameData, playerId, buildCostModifierSnapshot(gameData, playerId));
    }

    private int getForetellCostModifier(GameData gameData, UUID playerId, CostModifierSnapshot snapshot) {
        int modifier = 0;
        for (CollectedCostModifier costModifier : snapshot.modifiers()) {
            modifier += costModifier.handler().modifyForetellCost(
                    gameData, playerId, costModifier.effect(), costModifier.source());
        }
        return modifier;
    }

    /** Returns the effective mana cost of unlocking the selected door of a Room. */
    public ManaCost getRoomUnlockCost(GameData gameData, UUID playerId, Card room, int doorIndex) {
        ManaCost baseCost = new ManaCost(room.getRoomDoorManaCosts().get(doorIndex));
        int modifier = getRoomUnlockCostModifier(gameData, playerId, room,
                buildCostModifierSnapshot(gameData, playerId));
        ManaCost effectiveCost = baseCost;
        if (modifier > 0) {
            effectiveCost = baseCost.increasedBy(new ManaCost("{" + modifier + "}"));
        } else if (modifier < 0) {
            effectiveCost = baseCost.reducedBy(new ManaCost("{" + -modifier + "}"));
        }
        return applyManaCostPaymentAlternatives(gameData, playerId, effectiveCost);
    }

    private int getRoomUnlockCostModifier(GameData gameData, UUID playerId, Card room,
                                          CostModifierSnapshot snapshot) {
        int modifier = 0;
        for (CollectedCostModifier costModifier : snapshot.modifiers()) {
            modifier += costModifier.handler().modifyRoomUnlockCost(
                    gameData, playerId, room, costModifier.effect(), costModifier.source());
        }
        return modifier;
    }

    /** Whether the player may foretell during a turn whose active player is someone else. */
    public boolean canForetellDuringAnyTurn(GameData gameData, UUID playerId) {
        CostModifierSnapshot snapshot = buildCostModifierSnapshot(gameData, playerId);
        for (CollectedCostModifier costModifier : snapshot.modifiers()) {
            if (costModifier.handler().allowsForetellDuringAnyTurn(
                    gameData, playerId, costModifier.effect(), costModifier.source())) {
                return true;
            }
        }
        return false;
    }

    /**
     * Net generic-mana adjustment to the given card's cast cost for this player: positive means
     * the spell costs more, negative means it costs less. Covers static increases (taxes) and
     * reductions from the battlefield plus reductions on the spell itself; does NOT include
     * targeting-dependent modifiers ({@link #getTargetingSubtypeTax},
     * {@link #computeTargetBasedCostReduction}).
     */
    public int getCastCostModifier(GameData gameData, UUID playerId, Card card) {
        return getCastCostModifier(gameData, playerId, card, buildCostModifierSnapshot(gameData, playerId), false);
    }

    /** Returns the generic adjustment to a morph cost paid to turn a permanent face up. */
    public int getMorphCostModifier(GameData gameData, UUID playerId, Card card) {
        return getMorphCostModifier(gameData, playerId, card,
                buildCostModifierSnapshot(gameData, playerId));
    }

    public int getMorphCostModifier(GameData gameData, UUID playerId, Card card,
                                    CostModifierSnapshot snapshot) {
        CostModificationContext context = new CostModificationContext(gameData, playerId, card);
        return snapshot.modifiers().stream()
                .mapToInt(modifier -> modifier.handler().modifyMorphCost(
                        context, modifier.effect(), modifier.source()))
                .sum();
    }

    /** Returns the generic adjustment to a cost paid to turn a specific permanent face up. */
    public int getTurnFaceUpCostModifier(GameData gameData, UUID playerId, Card card,
                                         UUID permanentId) {
        CostModifierSnapshot snapshot = buildCostModifierSnapshot(gameData, playerId);
        CostModificationContext context = new CostModificationContext(
                gameData, playerId, card, false, 0, false, null, false, false, false, permanentId);
        return snapshot.modifiers().stream()
                .mapToInt(modifier -> modifier.handler().modifyTurnFaceUpCost(
                        context, modifier.effect(), modifier.source()))
                .sum();
    }

    public int getCastCostModifier(GameData gameData, UUID playerId, Card card, int xValue) {
        return getCastCostModifier(gameData, playerId, card, buildCostModifierSnapshot(gameData, playerId), false,
                xValue);
    }

    /** Returns the generic cast-cost adjustment for a face-down creature spell when requested. */
    public int getCastCostModifier(GameData gameData, UUID playerId, Card card, int xValue,
                                   boolean castingFaceDown) {
        return getCastCostModifier(gameData, playerId, card,
                buildCostModifierSnapshot(gameData, playerId), false, xValue, false, null,
                castingFaceDown);
    }

    public int getCastCostModifier(GameData gameData, UUID playerId, Card card, int xValue, Zone sourceZone) {
        return getCastCostModifier(gameData, playerId, card,
                buildCostModifierSnapshot(gameData, playerId), false, xValue, false, sourceZone, false);
    }

    public int getCastCostModifier(GameData gameData, UUID playerId, Card card, int xValue,
                                   Zone sourceZone, boolean collectEvidenceCostPaid) {
        return getCastCostModifier(gameData, playerId, card,
                buildCostModifierSnapshot(gameData, playerId), false, xValue, false, sourceZone, false,
                collectEvidenceCostPaid);
    }

    public int getCastCostModifier(GameData gameData, UUID playerId, Card card, int xValue,
                                   Zone sourceZone, boolean kicked, boolean collectEvidenceCostPaid) {
        return getCastCostModifier(gameData, playerId, card,
                buildCostModifierSnapshot(gameData, playerId), false, xValue, false, sourceZone, false,
                collectEvidenceCostPaid, kicked);
    }

    public int getCastCostModifier(GameData gameData, UUID playerId, Card card, CostModifierSnapshot snapshot) {
        return getCastCostModifier(gameData, playerId, card, snapshot, false);
    }

    public int getCastCostModifier(GameData gameData, UUID playerId, Card card,
                                   CostModifierSnapshot snapshot, int xValue) {
        return getCastCostModifier(gameData, playerId, card, snapshot, false, xValue);
    }

    public int getCastCostModifier(GameData gameData, UUID playerId, Card card, boolean flashbackCost) {
        return getCastCostModifier(gameData, playerId, card, buildCostModifierSnapshot(gameData, playerId), flashbackCost);
    }

    public int getCastCostModifier(GameData gameData, UUID playerId, Card card,
                                   boolean flashbackCost, boolean fromGraveyard) {
        return getCastCostModifier(gameData, playerId, card,
                buildCostModifierSnapshot(gameData, playerId), flashbackCost, fromGraveyard, 0);
    }

    public int getCastCostModifier(GameData gameData, UUID playerId, Card card,
                                   boolean flashbackCost, int xValue) {
        return getCastCostModifier(gameData, playerId, card, buildCostModifierSnapshot(gameData, playerId),
                flashbackCost, xValue);
    }

    public int getCastCostModifier(GameData gameData, UUID playerId, Card card,
                                   boolean flashbackCost, boolean fromGraveyard, int xValue) {
        return getCastCostModifier(gameData, playerId, card,
                buildCostModifierSnapshot(gameData, playerId), flashbackCost, fromGraveyard, xValue);
    }

    public int getCastCostModifier(GameData gameData, UUID playerId, Card card,
                                   CostModifierSnapshot snapshot, boolean flashbackCost) {
        return getCastCostModifier(gameData, playerId, card, snapshot, flashbackCost, 0);
    }

    public int getCastCostModifier(GameData gameData, UUID playerId, Card card,
                                   CostModifierSnapshot snapshot, boolean flashbackCost, int xValue) {
        return getCastCostModifier(gameData, playerId, card, snapshot, flashbackCost, xValue, false);
    }

    public int getCastCostModifier(GameData gameData, UUID playerId, Card card,
                                   CostModifierSnapshot snapshot, int xValue,
                                   boolean collectEvidenceCostPaid) {
        return getCastCostModifier(gameData, playerId, card, snapshot, false, xValue,
                false, null, false, collectEvidenceCostPaid);
    }

    public int getCastCostModifier(GameData gameData, UUID playerId, Card card,
                                   CostModifierSnapshot snapshot, boolean flashbackCost,
                                   boolean fromGraveyard, int xValue) {
        return getCastCostModifier(gameData, playerId, card, snapshot, flashbackCost, xValue,
                false, fromGraveyard ? Zone.GRAVEYARD : null, false, false);
    }

    public int getCastCostModifier(GameData gameData, UUID playerId, Card card,
                                   CostModifierSnapshot snapshot, Zone sourceZone) {
        return getCastCostModifier(gameData, playerId, card, snapshot, false, 0,
                false, sourceZone, false, false);
    }

    public int getCastCostModifier(GameData gameData, UUID playerId, Card card,
                                   boolean flashbackCost, int xValue, Zone sourceZone) {
        return getCastCostModifier(gameData, playerId, card,
                buildCostModifierSnapshot(gameData, playerId), flashbackCost, xValue,
                false, sourceZone, false, false);
    }

    public int getCastCostModifier(GameData gameData, UUID playerId, Card card,
                                   CostModifierSnapshot snapshot, boolean flashbackCost, int xValue,
                                   Zone sourceZone) {
        return getCastCostModifier(gameData, playerId, card, snapshot, flashbackCost, xValue,
                false, sourceZone, false, false);
    }

    /** Returns the generic adjustment that explicitly applies to plotting a card from hand. */
    public int getPlotCostModifier(GameData gameData, UUID playerId, Card card) {
        return getCastCostModifier(gameData, playerId, card,
                buildCostModifierSnapshot(gameData, playerId), false, 0, true, Zone.HAND, false);
    }

    /**
     * The generic mana {@code card}'s alternative cost with mana changes by when {@code altCast} pays
     * {@code paidManaCost} (CR 118.9d, 601.2f): every cast cost increase and reduction, the changes that name that kind
     * of alternative cost (dash, blitz: {@link #getAlternateHandCastCostModifier}) and {@code changeOutsideModifiers},
     * then a minimum total cost (Trinisphere) judged against {@code paidManaCost}. Includes
     * {@code changeOutsideModifiers}.
     */
    public int alternativeManaCostChange(GameData gameData, UUID playerId, Card card, AlternateHandCast altCast,
                                         String paidManaCost, int xValue, Zone sourceZone,
                                         int changeOutsideModifiers) {
        return getTotalCostChange(gameData, playerId, card, xValue, sourceZone, paidManaCost, changeOutsideModifiers
                + getAlternateHandCastCostModifier(gameData, playerId, card, altCast.blitz()));
    }

    /**
     * The generic change from effects that name one kind of alternative cost (a dash cost, a blitz granted to
     * spells); a cast cost change applies to every alternative cost through {@link #alternativeManaCostChange}.
     */
    public int getAlternateHandCastCostModifier(GameData gameData, UUID playerId, Card card) {
        return getAlternateHandCastCostModifier(gameData, playerId, card, false);
    }

    public int getAlternateHandCastCostModifier(GameData gameData, UUID playerId, Card card,
                                                boolean blitzCost) {
        CostModificationContext context = new CostModificationContext(
                gameData, playerId, card, false, 0, false, Zone.HAND, false, false, false, null, blitzCost);
        return determined(gameData, () -> buildCostModifierSnapshot(gameData, playerId).modifiers().stream()
                .mapToInt(modifier -> modifier.handler().modifyAlternateCost(
                        context, modifier.effect(), modifier.source()))
                .sum(), "alternate", playerId, card.getId(), blitzCost);
    }

    private int getCastCostModifier(GameData gameData, UUID playerId, Card card,
                                    CostModifierSnapshot snapshot, boolean flashbackCost, int xValue,
                                    boolean plottingFromHand) {
        return getCastCostModifier(gameData, playerId, card, snapshot, flashbackCost, xValue,
                plottingFromHand, null, false);
    }

    private int getCastCostModifier(GameData gameData, UUID playerId, Card card,
                                    CostModifierSnapshot snapshot, boolean flashbackCost, int xValue,
                                    boolean plottingFromHand, Zone sourceZone, boolean castFaceDown) {
        return getCastCostModifier(gameData, playerId, card, snapshot, flashbackCost, xValue,
                plottingFromHand, sourceZone, castFaceDown, false);
    }

    private int getCastCostModifier(GameData gameData, UUID playerId, Card card,
                                    CostModifierSnapshot snapshot, boolean flashbackCost, int xValue,
                                    boolean plottingFromHand, Zone sourceZone, boolean castFaceDown,
                                    boolean collectEvidenceCostPaid) {
        return getCastCostModifier(gameData, playerId, card, snapshot, flashbackCost, xValue,
                plottingFromHand, sourceZone, castFaceDown, collectEvidenceCostPaid, false);
    }

    private int getCastCostModifier(GameData gameData, UUID playerId, Card card,
                                    CostModifierSnapshot snapshot, boolean flashbackCost, int xValue,
                                    boolean plottingFromHand, Zone sourceZone, boolean castFaceDown,
                                    boolean collectEvidenceCostPaid, boolean kicked) {
        return getCastCostModifier(gameData, playerId, card, snapshot, flashbackCost, xValue, plottingFromHand,
                sourceZone, castFaceDown, collectEvidenceCostPaid, kicked, null, 0);
    }

    /**
     * {@code paidManaCost} is the mana of the cost the cast pays rather than its mana cost ("" for none), or null when
     * it pays its mana cost; a minimum total cost (Trinisphere) judges that cost, with {@code changeOutsideModifiers}
     * (the generic mana the caller adds itself, such as the chosen targets' taxes) counted among the changes before
     * it. The result doesn't include {@code changeOutsideModifiers}.
     */
    private int getCastCostModifier(GameData gameData, UUID playerId, Card card,
                                    CostModifierSnapshot snapshot, boolean flashbackCost, int xValue,
                                    boolean plottingFromHand, Zone sourceZone, boolean castFaceDown,
                                    boolean collectEvidenceCostPaid, boolean kicked, String paidManaCost,
                                    int changeOutsideModifiers) {
        synchronized (gameData) {
            List<Card> hand = gameData.playerHands.get(playerId);
            int handIndex = plottingFromHand || (sourceZone != null && sourceZone != Zone.HAND)
                    ? -1 : findPhysicalCardIndex(hand, card);
            Object layeredBoardCache = gameData.layeredBoardCache;
            List<Card> previewHand = null;
            if (handIndex >= 0) {
                previewHand = new ArrayList<>(hand);
                previewHand.remove(handIndex);
                gameData.playerHands.put(playerId, previewHand);
            }
            try {
                if (previewHand != null) {
                    // A proposed spell has left its hand before its total cost is determined.
                    // Preview that state so hand-dependent layered values cannot over-reduce it.
                    return gameQueryService.withFreshQueryScope(gameData,
                            () -> getCastCostModifierFromCurrentState(
                                    gameData, playerId, card, snapshot, flashbackCost, xValue,
                                    plottingFromHand, sourceZone, castFaceDown, collectEvidenceCostPaid, kicked,
                                    paidManaCost, changeOutsideModifiers));
                }
                return getCastCostModifierFromCurrentState(gameData, playerId, card, snapshot,
                        flashbackCost, xValue, plottingFromHand, sourceZone, castFaceDown,
                        collectEvidenceCostPaid, kicked, paidManaCost, changeOutsideModifiers);
            } finally {
                if (previewHand != null) {
                    gameData.playerHands.put(playerId, hand);
                    gameData.layeredBoardCache = layeredBoardCache;
                }
            }
        }
    }

    private static int findPhysicalCardIndex(List<Card> cards, Card spell) {
        if (cards == null) {
            return -1;
        }
        for (int i = 0; i < cards.size(); i++) {
            Card physicalCard = cards.get(i);
            if (physicalCard.getId().equals(spell.getId())
                    || (physicalCard.getBackFaceCard() != null
                    && physicalCard.getBackFaceCard().getId().equals(spell.getId()))) {
                return i;
            }
        }
        return -1;
    }

    private int getCastCostModifierFromCurrentState(
            GameData gameData, UUID playerId, Card card, CostModifierSnapshot snapshot,
            boolean flashbackCost, int xValue, boolean plottingFromHand, Zone sourceZone,
            boolean castFaceDown, boolean collectEvidenceCostPaid, boolean kicked, String paidManaCost,
            int changeOutsideModifiers) {
        // CR 708.4: a cost change applies to a face-down spell by its face-down characteristics, so a tax on white
        // spells (Gloom) doesn't apply to a white morph card cast face down.
        Card spell = castFaceDown ? CastingPermissionService.faceDownSpellCharacteristics(card) : card;
        CostModificationContext context = new CostModificationContext(gameData, playerId, spell,
                flashbackCost, xValue, plottingFromHand,
                playerId.equals(gameData.commandCastPlayerId) ? Zone.COMMAND : sourceZone, castFaceDown,
                collectEvidenceCostPaid, kicked, null, false, List.of(), gameData.castCostMinimumManaOffset(),
                paidManaCost);
        GenericCostChange change = determined(gameData, () -> genericCostChange(gameData, playerId, card, snapshot,
                        context), "generic", playerId, card.getId(), flashbackCost, xValue, plottingFromHand, sourceZone,
                castFaceDown, collectEvidenceCostPaid, kicked);
        int delta = change.amount();
        List<CollectedCostModifier> afterOtherModifiers = change.afterOthers();
        if (!afterOtherModifiers.isEmpty()) {
            String baseManaCost = paidManaCost != null ? paidManaCost : gameData.baseManaCostOf(card);
            // An alternative cost without mana ("") still takes the colored increases a minimum total cost counts.
            String pricedManaCost = paidManaCost != null && paidManaCost.isEmpty() ? "{0}" : baseManaCost;
            ManaCost printedCost = pricedManaCost == null || pricedManaCost.isEmpty()
                    ? null : new ManaCost(pricedManaCost);
            ManaCost coloredCost = printedCost == null ? null : applyColoredManaCostReductions(
                    gameData, playerId, spell, printedCost, snapshot, flashbackCost);
            int coloredModifier = coloredCost == null ? 0
                    : coloredCost.getManaValue() - coloredCost.getUnusedReduction() - printedCost.getManaValue();
            for (CollectedCostModifier modifier : afterOtherModifiers) {
                delta += modifier.handler().modifyCostAfterOtherModifiers(
                        context, modifier.effect(), modifier.source(),
                        delta + coloredModifier + changeOutsideModifiers);
            }
        }
        return delta;
    }

    /** The generic change every cost modifier makes to {@code card}'s cost, cast by {@code playerId} as {@code context} says. */
    private GenericCostChange genericCostChange(GameData gameData, UUID playerId, Card card,
                                                CostModifierSnapshot snapshot, CostModificationContext context) {
        int xValue = context.xValue();
        boolean plottingFromHand = context.plottingFromHand();
        boolean castFaceDown = context.castFaceDown();
        Zone sourceZone = context.sourceZone();
        UUID commanderId = sourceZone == Zone.COMMAND ? commanderIdOf(gameData, playerId, card) : null;
        int delta = commanderId != null
                && card.getStaticEffects().stream().noneMatch(PayLifeInsteadOfCommanderTaxEffect.class::isInstance)
                ? gameData.commanderTaxByCardId.getOrDefault(commanderId, 0) : 0;
        // "This spell costs {1} less to cast": plotting a card casts nothing (CR 116.2k).
        if (!plottingFromHand) {
            delta += PerpetualCardCastCostSupport.changeFor(gameData, card);
        }
        // A price an effect casts the spell for whose {X} is reduced once X is announced (CR 601.2f).
        CastSource castSource = gameData.castSourceOf(playerId);
        if (castSource != null && castSource.resolution() != null) {
            delta -= castSource.resolution().priceXReductionFor(xValue);
        }
        List<CollectedCostModifier> afterOtherModifiers = new ArrayList<>();
        var exilePlayCostModifier = gameData.exilePlayCostModifier(card.getId());
        if (exilePlayCostModifier != null
                && playerId.equals(exilePlayCostModifier.permittedPlayerId())
                && !playerId.equals(exilePlayCostModifier.sourceControllerId())) {
            delta += exilePlayCostModifier.amount();
        }
        if (!plottingFromHand && !castFaceDown && card.getId().equals(gameData.flashSurchargeCardId())) {
            delta += card.getCastingOption(FlashSurchargeCast.class).map(FlashSurchargeCast::genericAmount).orElse(0);
        }
        for (CardEffect effect : card.getStaticEffects()) {
            if (plottingFromHand && !(effect instanceof ReduceCastCostForMatchingSpellsEffect reduce
                    && reduce.plotFromHandOnly())) {
                continue;
            }
            CostModificationHandlerBean handler = costModificationHandlerRegistry.getSpellSelfHandler(effect);
            if (handler != null) {
                if (handler.appliesAfterOtherCostModifiers()) {
                    afterOtherModifiers.add(new CollectedCostModifier(
                            handler, effect, CostModificationSource.SPELL_ITSELF));
                } else {
                    delta += handler.modifyCost(context, effect, CostModificationSource.SPELL_ITSELF);
                }
            }
        }
        for (CollectedCostModifier modifier : snapshot.modifiers()) {
            if (plottingFromHand
                    && !(modifier.effect() instanceof ReduceCastCostForMatchingSpellsEffect reduce
                    && reduce.plotFromHandOnly())) {
                continue;
            }
            if (modifier.handler().appliesAfterOtherCostModifiers()) {
                afterOtherModifiers.add(modifier);
            } else {
                delta += modifier.handler().modifyCost(context, modifier.effect(), modifier.source());
            }
        }
        return new GenericCostChange(delta,
                afterOtherModifiers.stream().map(CollectedCostModifier::asItIsNow).toList());
    }

    /**
     * The commander {@code card} is, cast by {@code playerId} from the command zone: the one being cast, or the card
     * there that {@code card} is a face of.
     */
    private static UUID commanderIdOf(GameData gameData, UUID playerId, Card card) {
        if (playerId.equals(gameData.commandCastPlayerId)) {
            return gameData.commandCastCardId;
        }
        List<Card> commandZone = gameData.playerCommandZones.getOrDefault(playerId, List.of());
        int index = findPhysicalCardIndex(commandZone, card);
        return index < 0 ? card.getId() : commandZone.get(index).getId();
    }

    /** Returns generic mana taxes imposed by opponent-controlled static spell-cost increases. */
    public Map<UUID, Integer> getOpponentSpellTaxByController(GameData gameData, UUID castingPlayerId,
                                                               Card card, int xValue, Zone sourceZone,
                                                               boolean kicked, boolean collectEvidenceCostPaid) {
        CostModificationContext context = new CostModificationContext(
                gameData, castingPlayerId, card, false, xValue, false, sourceZone,
                false, collectEvidenceCostPaid, kicked);
        Map<UUID, Integer> taxes = new HashMap<>();
        for (CollectedCostModifier modifier : buildCostModifierSnapshot(gameData, castingPlayerId).modifiers()) {
            IncreaseSpellCostEffect increase = null;
            if (modifier.effect() instanceof IncreaseSpellCostEffect directIncrease) {
                increase = directIncrease;
            } else if (modifier.effect() instanceof ConditionalEffect conditional
                    && conditional.wrapped() instanceof IncreaseSpellCostEffect conditionalIncrease
                    && modifier.source().sourcePermanent() != null
                    && conditionEvaluationService.isMet(gameData, conditional.condition(),
                    ConditionContext.forStaticEffect(modifier.source().sourcePermanent(),
                            modifier.source().controllerId()))) {
                increase = conditionalIncrease;
            }
            if (increase == null) {
                continue;
            }
            UUID taxingPlayerId = modifier.source().controllerId();
            if (taxingPlayerId == null || taxingPlayerId.equals(castingPlayerId)) {
                continue;
            }
            int amount = modifier.handler().modifyCost(context, modifier.effect(), modifier.source());
            if (increase.manaCost() != null) {
                amount += new ManaCost(increase.manaCost()).getManaValue();
            }
            if (amount > 0) {
                taxes.merge(taxingPlayerId, amount, Integer::sum);
            }
        }
        return taxes;
    }

    public ManaCost applyColoredManaCostReductions(GameData gameData, UUID playerId, Card card,
                                                   ManaCost cost) {
        return applyColoredManaCostReductions(gameData, playerId, card, cost,
                buildCostModifierSnapshot(gameData, playerId), false);
    }

    public ManaCost applyColoredManaCostReductions(GameData gameData, UUID playerId, Card card,
                                                   ManaCost cost, boolean flashbackCost) {
        return applyColoredManaCostReductions(gameData, playerId, card, cost,
                buildCostModifierSnapshot(gameData, playerId), flashbackCost);
    }

    public ManaCost applyColoredManaCostReductions(GameData gameData, UUID playerId, Card card,
                                                   ManaCost cost, CostModifierSnapshot snapshot) {
        return applyColoredManaCostReductions(gameData, playerId, card, cost, snapshot, false);
    }

    public ManaCost applyColoredManaCostReductions(GameData gameData, UUID playerId, Card card,
                                                   ManaCost cost, CostModifierSnapshot snapshot,
                                                   boolean flashbackCost) {
        return applyColoredManaCostReductions(gameData, playerId, card, cost, snapshot,
                flashbackCost, List.of());
    }

    public ManaCost applyColoredManaCostReductions(GameData gameData, UUID playerId, Card card,
                                                   ManaCost cost, List<UUID> targetIds) {
        return applyColoredManaCostReductions(gameData, playerId, card, cost,
                buildCostModifierSnapshot(gameData, playerId), false, targetIds);
    }

    public ManaCost applyColoredManaCostReductions(GameData gameData, UUID playerId, Card card,
                                                   ManaCost cost, CostModifierSnapshot snapshot,
                                                   boolean flashbackCost, List<UUID> targetIds) {
        CostModificationContext context = new CostModificationContext(
                gameData, playerId, card, flashbackCost, targetIds);
        List<ColoredCostChange> changes = determined(gameData, () -> coloredCostChanges(gameData, playerId, card,
                        snapshot, context), "colored", playerId, card.getId(), flashbackCost,
                targetIds == null ? List.of() : new ArrayList<>(targetIds));
        ManaCost effectiveCost = cost;
        for (ColoredCostChange change : changes) {
            effectiveCost = change.applyTo(effectiveCost);
        }
        return applyManaCostPaymentAlternatives(context, effectiveCost, snapshot);
    }

    /**
     * The colored mana the cost modifiers add to {@code card}'s cost and take off it, cast by {@code playerId} as
     * {@code context} says: the increases first (CR 601.2f).
     */
    private List<ColoredCostChange> coloredCostChanges(GameData gameData, UUID playerId, Card card,
                                                       CostModifierSnapshot snapshot,
                                                       CostModificationContext context) {
        List<CollectedCostModifier> modifiers = new ArrayList<>();
        for (CardEffect effect : card.getStaticEffects()) {
            CostModificationHandlerBean handler = costModificationHandlerRegistry.getSpellSelfHandler(effect);
            if (handler != null) {
                modifiers.add(new CollectedCostModifier(handler, effect, CostModificationSource.SPELL_ITSELF));
            }
        }
        modifiers.addAll(snapshot.modifiers());
        List<ColoredCostChange> changes = new ArrayList<>();
        ManaCost perpetualIncrease = gameData.perpetualManaCostIncreases.get(card.getId());
        if (perpetualIncrease != null) {
            changes.add(new ColoredCostChange(ColoredChangeKind.INCREASE, perpetualIncrease));
        }
        for (CollectedCostModifier modifier : modifiers) {
            ManaCost increase = modifier.handler().coloredManaCostIncrease(
                    context, modifier.effect(), modifier.source());
            if (increase != null) {
                changes.add(new ColoredCostChange(ColoredChangeKind.INCREASE, increase));
            }
        }
        ManaCost ownTargetingReduction = getOwnTargetingColoredReduction(
                gameData, playerId, card, context.targetIds());
        if (ownTargetingReduction != null) {
            changes.add(new ColoredCostChange(ColoredChangeKind.REDUCTION, ownTargetingReduction));
        }
        for (CollectedCostModifier modifier : modifiers) {
            ManaCost reduction = modifier.handler().coloredManaCostReduction(
                    context, modifier.effect(), modifier.source());
            if (reduction != null) {
                changes.add(new ColoredCostChange(modifier.handler().coloredReductionCanReduceGeneric(modifier.effect())
                        ? ColoredChangeKind.REDUCTION : ColoredChangeKind.COLORED_ONLY_REDUCTION, reduction));
            }
        }
        return List.copyOf(changes);
    }

    /**
     * The plot cost {@code card}, on top of {@code playerId}'s library, is plotted for through a permission that gives
     * it plot: its own printed plot cost or its mana cost, the first {@code pool} can pay.
     */
    public ManaCost libraryTopPlotCost(GameData gameData, UUID playerId, Card card, ManaPool pool,
                                       ManaSpendContext context) {
        List<ManaCost> candidates = new ArrayList<>();
        if (card.getKeywords().contains(Keyword.PLOT)) {
            card.getCastingOption(AlternateHandCast.class)
                    .flatMap(option -> option.getCost(ManaCastingCost.class))
                    .ifPresent(cost -> candidates.add(new ManaCost(cost.manaCost())));
        }
        ManaCost ownManaCost = gameData.manaCostOf(card);
        if (ownManaCost != null) {
            candidates.add(ownManaCost);
        }
        if (candidates.isEmpty()) {
            throw new IllegalStateException("Card has no plot cost");
        }
        for (ManaCost candidate : candidates) {
            ManaCost adjusted = applyManaCostPaymentAlternatives(gameData, playerId, candidate);
            if (pool != null && withinPayableLife(gameData, playerId, adjusted).stream()
                    .anyMatch(payable -> payable.canPay(pool, context, 0))) {
                return adjusted;
            }
        }
        return applyManaCostPaymentAlternatives(gameData, playerId, candidates.getFirst());
    }

    /** Applies battlefield payment replacements to a cost used by a spell, ability, or action. */
    public ManaCost applyManaCostPaymentAlternatives(GameData gameData, UUID playerId, ManaCost cost) {
        if (cost == null) {
            return null;
        }
        return applyManaCostPaymentAlternatives(
                new CostModificationContext(gameData, playerId, null),
                cost,
                buildCostModifierSnapshot(gameData, playerId));
    }

    private ManaCost applyManaCostPaymentAlternatives(CostModificationContext context, ManaCost cost,
                                                      CostModifierSnapshot snapshot) {
        ManaCost effectiveCost = cost;
        for (CollectedCostModifier modifier : snapshot.modifiers()) {
            effectiveCost = modifier.handler().applyManaCostPaymentAlternatives(
                    context, modifier.effect(), modifier.source(), effectiveCost);
        }
        return effectiveCost;
    }

    /**
     * Applies spell-self and battlefield reductions that remove colored mana symbols from a spell's
     * cost. Generic-only modifiers remain represented by {@link #getCastCostModifier}.
     */
    public ManaCost applyCastCostReductions(GameData gameData, UUID playerId, Card card,
                                            ManaCost cost) {
        return applyCastCostReductions(gameData, playerId, card, cost,
                buildCostModifierSnapshot(gameData, playerId), false);
    }

    public ManaCost applyCastCostReductions(GameData gameData, UUID playerId, Card card,
                                            ManaCost cost, CostModifierSnapshot snapshot,
                                            boolean flashbackCost) {
        if (cost == null) {
            return null;
        }
        CostModificationContext context = new CostModificationContext(gameData, playerId, card, flashbackCost);
        ManaCost reduced = cost;
        for (CardEffect effect : card.getStaticEffects()) {
            CostModificationHandlerBean handler = costModificationHandlerRegistry.getSpellSelfHandler(effect);
            if (handler != null) {
                ManaCost reduction = handler.coloredManaCostReduction(context, effect, CostModificationSource.SPELL_ITSELF);
                if (reduction != null) {
                    reduced = reduced.reducedBy(reduction);
                }
            }
        }
        for (CollectedCostModifier modifier : snapshot.modifiers()) {
            ManaCost reduction = modifier.handler().coloredManaCostReduction(context, modifier.effect(), modifier.source());
            if (reduction != null) {
                reduced = reduced.reducedBy(reduction);
            }
        }
        return reduced;
    }

    /**
     * The generic mana {@code card}'s buyback cost itself changes by (Memory Crystal), positive when it costs more. The
     * changes to the spell's cost aren't in it: they apply once, to the total cost the buyback is a part of (CR 601.2f).
     */
    public int getBuybackCostModifier(GameData gameData, UUID playerId, Card card) {
        CostModificationContext context = new CostModificationContext(gameData, playerId, card);
        return determined(gameData, () -> buildCostModifierSnapshot(gameData, playerId).modifiers().stream()
                .mapToInt(modifier -> modifier.handler().modifyBuybackCost(
                        context, modifier.effect(), modifier.source()))
                .sum(), "buyback", playerId, card.getId());
    }

    /** The mana {@code buyback}, {@code card}'s, adds to its total cost, the changes to buyback costs applied. */
    public String buybackManaCost(GameData gameData, UUID playerId, Card card, BuybackEffect buyback) {
        ManaCost cost = new ManaCost(buyback.cost());
        int change = getBuybackCostModifier(gameData, playerId, card);
        return (change < 0 ? cost.reducedBy(new ManaCost("{" + -change + "}"))
                : cost.increasedBy(new ManaCost("{" + change + "}"))).toManaCostString();
    }

    /**
     * Computes the additional cost imposed by static effects that tax spells or abilities
     * targeting permanents with a specific subtype (e.g. Kopala, Warden of Waves).
     * The tax applies once per source permanent with the effect, regardless of how many
     * matching permanents are targeted.
     */
    public int getTargetingSubtypeTax(GameData gameData, UUID casterId, UUID targetId, List<UUID> targetIds) {
        return getTargetingSubtypeTax(gameData, casterId, targetId, targetIds, true);
    }

    public int getTargetingSubtypeTax(GameData gameData, UUID casterId, UUID targetId, List<UUID> targetIds,
                                      boolean activatedAbility) {
        return getTargetingSubtypeTaxByController(gameData, casterId, targetId, targetIds, activatedAbility)
                .values().stream().mapToInt(Integer::intValue).sum();
    }

    /** Targeting taxes ("spells your opponents cast that target ... cost {N} more") grouped by the player imposing each. */
    public Map<UUID, Integer> getTargetingSubtypeTaxByController(GameData gameData, UUID casterId, UUID targetId,
                                                                 List<UUID> targetIds, boolean activatedAbility) {
        Set<UUID> allTargetIds = new HashSet<>();
        if (targetId != null) allTargetIds.add(targetId);
        if (targetIds != null) allTargetIds.addAll(targetIds);
        Map<UUID, Integer> taxByController = new HashMap<>();
        if (allTargetIds.isEmpty()) return taxByController;

        for (UUID controllerId : gameData.orderedPlayerIds) {
            int tax = 0;
            if (controllerId.equals(casterId)) continue;
            List<Permanent> bf = gameData.playerBattlefields.get(controllerId);
            if (bf == null) continue;
            for (Permanent perm : bf) {
                List<CardEffect> effects = new ArrayList<>(gameQueryService.hasLostPrintedAbilities(gameData, perm)
                        ? List.of() : gameQueryService.asTextChanged(
                                gameData, perm, perm.getCard().getStaticEffects()));
                effects.addAll(gameQueryService.getGrantedEffects(gameData, perm));
                for (CardEffect effect : effects) {
                    CardEffect activeEffect = effect;
                    while (activeEffect instanceof ConditionalEffect conditional) {
                        if (!conditionEvaluationService.isMet(gameData, conditional.condition(),
                                ConditionContext.forStaticEffect(perm, controllerId))) {
                            activeEffect = null;
                            break;
                        }
                        activeEffect = conditional.wrapped();
                    }
                    if (activeEffect instanceof IncreaseOpponentCostForTargetingControlledPermanentEffect taxEffect
                            && taxEffect.perTargetedPermanent()) {
                        if (activatedAbility && !taxEffect.taxesActivatedAbilities()) continue;
                        for (UUID tid : allTargetIds) {
                            Permanent targetPerm = gameQueryService.findPermanentById(gameData, tid);
                            if (targetPerm != null
                                    && controllerId.equals(gameQueryService.findPermanentController(gameData, tid))
                                    && predicateEvaluationService.matchesPermanentPredicate(
                                            targetPerm, taxEffect.predicate(),
                                            FilterContext.of(gameData).withSourcePermanentSnapshot(perm))) {
                                tax += taxEffect.amount();
                            }
                        }
                    } else if (activeEffect instanceof IncreaseOpponentCostForTargetingControlledPermanentEffect taxEffect) {
                        if (activatedAbility && !taxEffect.taxesActivatedAbilities()) continue;
                        for (UUID tid : allTargetIds) {
                            if (taxEffect.taxesController() && controllerId.equals(tid)) {
                                tax += taxEffect.amount();
                                break;
                            }
                            Permanent targetPerm = gameQueryService.findPermanentById(gameData, tid);
                            if (targetPerm != null) {
                                UUID targetController = gameQueryService.findPermanentController(gameData, tid);
                                if (controllerId.equals(targetController)
                                        && predicateEvaluationService.matchesPermanentPredicate(
                                                targetPerm, taxEffect.predicate(),
                                                FilterContext.of(gameData).withSourcePermanentSnapshot(perm))) {
                                    tax += taxEffect.amount();
                                    break;
                                }
                            }
                        }
                    }
                }
            }
            if (tax > 0) {
                taxByController.put(controllerId, tax);
            }
        }
        return taxByController;
    }

    /**
     * Computes the additional life cost imposed by static effects that tax opponent spells
     * targeting matching permanents controlled by the effect's controller.
     * The tax applies once per source permanent, regardless of how many matching permanents
     * are targeted.
     */
    public int getTargetingLifeTax(GameData gameData, UUID casterId, UUID targetId, List<UUID> targetIds) {
        Set<UUID> allTargetIds = new HashSet<>();
        if (targetId != null) allTargetIds.add(targetId);
        if (targetIds != null) allTargetIds.addAll(targetIds);
        if (allTargetIds.isEmpty()) return 0;
        return determined(gameData, () -> targetingLifeTax(gameData, casterId, allTargetIds),
                "targeting life", casterId, allTargetIds);
    }

    private int targetingLifeTax(GameData gameData, UUID casterId, Set<UUID> allTargetIds) {
        int tax = 0;
        for (GameQueryService.ActiveStaticEffect<IncreaseOpponentLifeCostForTargetingControlledPermanentEffect> active
                : gameQueryService.activeStaticEffects(gameData,
                IncreaseOpponentLifeCostForTargetingControlledPermanentEffect.class)) {
            UUID controllerId = active.controllerId();
            if (controllerId.equals(casterId)) continue;
            IncreaseOpponentLifeCostForTargetingControlledPermanentEffect taxEffect = active.effect();
            for (UUID tid : allTargetIds) {
                Permanent targetPerm = gameQueryService.findPermanentById(gameData, tid);
                if (targetPerm != null) {
                    UUID targetController = gameQueryService.findPermanentController(gameData, tid);
                    if (controllerId.equals(targetController)
                            && predicateEvaluationService.matchesPermanentPredicate(
                            targetPerm, taxEffect.predicate(),
                            FilterContext.of(gameData).withSourcePermanentSnapshot(active.source()))) {
                        tax += taxEffect.amount();
                        break;
                    }
                }
            }
        }
        return tax;
    }

    /**
     * Net generic-mana adjustment for a spell's chosen targets: the targeting taxes, the
     * {@link ModifyCostForTargetingEffect} modifiers on the battlefield, and the spell's own surcharge.
     */
    public int getTargetingSpellCostModifier(GameData gameData, UUID casterId, UUID targetId,
                                             List<UUID> targetIds) {
        return getTargetingSpellCostModifier(gameData, casterId, null, targetId, targetIds);
    }

    /**
     * Net generic-mana adjustment for a spell's chosen targets, including cost modifiers carried
     * by the spell itself. The battlefield modifiers apply to whichever cost is paid, an alternative cost
     * included (CR 601.2f).
     */
    public int getTargetingSpellCostModifier(GameData gameData, UUID casterId, Card card, UUID targetId,
                                             List<UUID> targetIds) {
        Set<UUID> targets = targetsOf(targetId, targetIds);
        return determined(gameData, () -> getTargetingSubtypeTax(gameData, casterId, targetId, targetIds, false)
                        + targetingCostChange(gameData, casterId, card, null, null, targets, false)
                        + ownTargetingCostChange(gameData, casterId, card, targets, 1),
                "targeting", casterId, card == null ? null : card.getId(), targets);
    }

    /**
     * Generic mana the {@link ModifyCostForTargetingEffect} modifiers on the battlefield remove from
     * {@code activatingPlayerId}'s activated ability of {@code sourcePermanent} with these targets (CR 602.2b).
     */
    public int getTargetingAbilityCostReduction(GameData gameData, UUID activatingPlayerId, Permanent sourcePermanent,
                                                ActivatedAbility ability, UUID targetId, List<UUID> targetIds) {
        if (ability == null) {
            return 0;
        }
        return -targetingCostChange(gameData, activatingPlayerId, null, ability, sourcePermanent,
                targetsOf(targetId, targetIds), true);
    }

    /**
     * Generic mana the {@link ModifyCostForTargetingEffect} reductions on the battlefield remove from
     * {@code playerId}'s {@code card} with these targets, its increases left out: what a playability preview may
     * subtract once it knows a legal target set.
     */
    public int getTargetingSpellCostReduction(GameData gameData, UUID playerId, Card card, List<UUID> targetIds) {
        return -targetingCostChange(gameData, playerId, card, null, null, targetsOf(null, targetIds), true);
    }

    /**
     * Whether the targets {@code casterId} chooses for {@code card} could make it cost more (CR 601.2f): its own
     * targeting surcharge, a {@link ModifyCostForTargetingEffect} increase naming them, or an opponent's targeting tax
     * ({@link IncreaseOpponentCostForTargetingControlledPermanentEffect}, Icefall Regent) on the battlefield.
     */
    public boolean mayIncreaseSpellCostForTargets(GameData gameData, UUID casterId, Card card) {
        return hasTargetBasedCostIncrease(card)
                || gameQueryService.activeStaticEffects(gameData, ModifyCostForTargetingEffect.class).stream()
                .anyMatch(active -> active.effect().amount() > 0 && active.effect().spellFilter() != null
                        && active.effect().scope().names(active.controllerId(), casterId))
                || java.util.stream.Stream.concat(
                        gameQueryService.activeStaticEffects(gameData,
                                IncreaseOpponentCostForTargetingControlledPermanentEffect.class).stream(),
                        gameQueryService.grantedStaticEffects(gameData,
                                IncreaseOpponentCostForTargetingControlledPermanentEffect.class).stream())
                .anyMatch(active -> !active.controllerId().equals(casterId));
    }

    /** Whether some {@link ModifyCostForTargetingEffect} on the battlefield could make {@code playerId}'s spells cheaper. */
    public boolean hasTargetingSpellCostReduction(GameData gameData, UUID playerId) {
        return gameQueryService.activeStaticEffects(gameData, ModifyCostForTargetingEffect.class).stream()
                .anyMatch(active -> active.effect().amount() < 0 && active.effect().spellFilter() != null
                        && active.effect().scope().names(active.controllerId(), playerId));
    }

    /**
     * The one reader of {@link ModifyCostForTargetingEffect}: the signed generic change the modifiers on every
     * battlefield make to {@code payerId}'s spell {@code spell}, or to their activated ability {@code ability} of
     * {@code abilitySource}, with {@code targets} chosen. Each modifier whose scope names the payer and which changes
     * that spell or ability counts the distinct targets its filter matches, judged with its permanent as the source,
     * and adds its amount once or for each of them. {@code reductionsOnly} leaves the increases out.
     */
    private int targetingCostChange(GameData gameData, UUID payerId, Card spell, ActivatedAbility ability,
                                    Permanent abilitySource, Set<UUID> targets, boolean reductionsOnly) {
        if (targets.isEmpty()) {
            return 0;
        }
        int change = 0;
        for (GameQueryService.ActiveStaticEffect<ModifyCostForTargetingEffect> active
                : gameQueryService.activeStaticEffects(gameData, ModifyCostForTargetingEffect.class)) {
            ModifyCostForTargetingEffect modifier = active.effect();
            if (reductionsOnly && modifier.amount() >= 0
                    || !modifier.scope().names(active.controllerId(), payerId)
                    || !changes(gameData, modifier, active, payerId, spell, ability, abilitySource)) {
                continue;
            }
            long counted = targets.stream()
                    .filter(targetId -> countsTarget(gameData, modifier.targetFilter(), targetId, active))
                    .count();
            if (counted > 0) {
                change += modifier.amount() * (modifier.eachTarget() ? (int) counted : 1);
            }
        }
        return change;
    }

    /** Whether {@code modifier} changes {@code spell} or, of {@code abilitySource}, {@code ability}. */
    private boolean changes(GameData gameData, ModifyCostForTargetingEffect modifier,
                            GameQueryService.ActiveStaticEffect<ModifyCostForTargetingEffect> active, UUID payerId,
                            Card spell, ActivatedAbility ability, Permanent abilitySource) {
        if (spell != null) {
            return modifier.spellFilter() != null && predicateEvaluationService.matchesCardPredicate(
                    spell, modifier.spellFilter(), active.source().getCard().getId(), gameData, payerId);
        }
        if (ability == null || modifier.abilityKind() == null || !modifier.abilityKind().matches(ability)) {
            return false;
        }
        return modifier.abilitySourceFilter() == null || abilitySource != null
                && predicateEvaluationService.matchesPermanentPredicate(
                abilitySource, modifier.abilitySourceFilter(), sourceContext(gameData, active));
    }

    /** Whether the chosen target {@code targetId} is one {@code filter} counts ({@code null}: every target). */
    private boolean countsTarget(GameData gameData, TargetPredicate filter, UUID targetId,
                                 GameQueryService.ActiveStaticEffect<ModifyCostForTargetingEffect> active) {
        if (filter == null) {
            return true;
        }
        UUID controllerId = active.controllerId();
        if (gameData.playerIds.contains(targetId) || gameData.orderedPlayerIds.contains(targetId)) {
            return targetPredicateEvaluationService.matchesPlayer(
                    filter, targetId, controllerId, active.source().getId(), gameData);
        }
        FilterContext context = sourceContext(gameData, active);
        Permanent permanent = gameQueryService.findPermanentById(gameData, targetId);
        if (permanent != null) {
            return targetPredicateEvaluationService.matchesPermanent(filter, permanent, context);
        }
        Card graveyardCard = gameQueryService.findCardInGraveyardById(gameData, targetId);
        if (graveyardCard != null) {
            return targetPredicateEvaluationService.matchesGraveyardCard(filter, graveyardCard,
                    gameQueryService.findGraveyardOwnerById(gameData, targetId), controllerId, context);
        }
        StackEntry spell = gameQueryService.findStackEntryByCardId(gameData, targetId);
        return spell != null
                && targetPredicateEvaluationService.matchesSpell(filter, spell, controllerId, active.source(), context);
    }

    private static FilterContext sourceContext(GameData gameData,
                                               GameQueryService.ActiveStaticEffect<ModifyCostForTargetingEffect> active) {
        return FilterContext.of(gameData)
                .withSourceCardId(active.source().getCard().getId())
                .withSourceControllerId(active.controllerId())
                .withSourcePermanentId(active.source().getId())
                .withSourcePermanentSnapshot(active.source());
    }

    /** The distinct chosen targets, {@code targetId} and {@code targetIds} together. */
    private static Set<UUID> targetsOf(UUID targetId, List<UUID> targetIds) {
        Set<UUID> targets = new java.util.LinkedHashSet<>();
        if (targetId != null) {
            targets.add(targetId);
        }
        if (targetIds != null) {
            targetIds.stream().filter(java.util.Objects::nonNull).forEach(targets::add);
        }
        return targets;
    }
    /**
     * Extra generic mana imposed by {@link IncreaseCostOfSpellsTargetingThisSpellEffect} on the
     * cards of the targeted stack entries (e.g. Kaervek's Torch taxes spells that target it {2}).
     * Symmetric — applies to both players — and to spells only, never activated abilities.
     */
    public int getTargetingStackEntryTax(GameData gameData, UUID targetId, List<UUID> targetIds) {
        Set<UUID> allTargetIds = new HashSet<>();
        if (targetId != null) allTargetIds.add(targetId);
        if (targetIds != null) allTargetIds.addAll(targetIds);

        int tax = 0;
        for (UUID tid : allTargetIds) {
            StackEntry entry = gameQueryService.findStackEntryByCardId(gameData, tid);
            if (entry == null || entry.getCard() == null) continue;
            for (CardEffect effect : entry.getCard().getStaticEffects()) {
                if (effect instanceof IncreaseCostOfSpellsTargetingThisSpellEffect taxEffect) {
                    tax += taxEffect.amount();
                }
            }
        }
        return tax;
    }

    /**
     * The surcharge the spell's own {@link ModifyOwnCastCostForTargetingEffect} increases add for these targets
     * (Vanish into Eternity's creature surcharge).
     */
    public int getTargetBasedCostIncrease(GameData gameData, UUID casterId, Card card, List<UUID> targetIds) {
        return ownTargetingCostChange(gameData, casterId, card, targetsOf(null, targetIds), 1);
    }

    /**
     * The least own-targeting surcharge among the single legal targets {@code candidateTargetIds}: a spell may choose
     * its cheapest legal target when its cost depends on that target.
     */
    public int getMinimumTargetBasedCostIncrease(GameData gameData, UUID casterId, Card card,
                                                 List<UUID> candidateTargetIds) {
        if (candidateTargetIds == null || candidateTargetIds.isEmpty()) {
            return 0;
        }
        return candidateTargetIds.stream()
                .mapToInt(targetId -> getTargetBasedCostIncrease(gameData, casterId, card, List.of(targetId)))
                .min()
                .orElse(0);
    }

    /** Whether {@code card} costs more to cast if it targets something (a {@link ModifyOwnCastCostForTargetingEffect} increase). */
    public boolean hasTargetBasedCostIncrease(Card card) {
        return ownTargetingModifiers(card, 1).findAny().isPresent();
    }

    /**
     * The spell's own targeting modifiers of one sign: {@code sign > 0} the increases, {@code sign < 0} the reductions
     * (a colored-only reduction included).
     */
    private static java.util.stream.Stream<ModifyOwnCastCostForTargetingEffect> ownTargetingModifiers(Card card,
                                                                                                     int sign) {
        if (card == null) {
            return java.util.stream.Stream.empty();
        }
        return card.getStaticEffects().stream()
                .filter(ModifyOwnCastCostForTargetingEffect.class::isInstance)
                .map(ModifyOwnCastCostForTargetingEffect.class::cast)
                .filter(modifier -> sign > 0 ? modifier.amount() > 0 : modifier.amount() <= 0);
    }

    /**
     * The one reader of {@link ModifyOwnCastCostForTargetingEffect}: the signed generic change {@code card}'s own
     * modifiers of one sign ({@link #ownTargetingModifiers}) make when {@code casterId} casts it with {@code targets}
     * chosen. Each modifier applies its amount once when any chosen target matches its filter, judged with the spell
     * as the source and the caster as its controller (CR 601.2f).
     */
    private int ownTargetingCostChange(GameData gameData, UUID casterId, Card card, Set<UUID> targets, int sign) {
        if (targets.isEmpty()) {
            return 0;
        }
        return ownTargetingModifiers(card, sign)
                .filter(modifier -> targets.stream()
                        .anyMatch(targetId -> ownTargetCounts(gameData, casterId, card, modifier.targets(), targetId)))
                .mapToInt(ModifyOwnCastCostForTargetingEffect::amount)
                .sum();
    }

    /**
     * The colored mana the spell's own targeting reductions take off with these targets ("costs {1}{U} less if it
     * targets an instant or sorcery spell", Brush Off), {@code null} for none.
     */
    public ManaCost getOwnTargetingColoredReduction(GameData gameData, UUID casterId, Card card,
                                                    List<UUID> targetIds) {
        Set<UUID> targets = targetsOf(null, targetIds);
        if (targets.isEmpty()) {
            return null;
        }
        String colored = ownTargetingModifiers(card, -1)
                .filter(modifier -> modifier.coloredReduction() != null)
                .filter(modifier -> targets.stream()
                        .anyMatch(targetId -> ownTargetCounts(gameData, casterId, card, modifier.targets(), targetId)))
                .map(ModifyOwnCastCostForTargetingEffect::coloredReduction)
                .reduce("", String::concat);
        return colored.isEmpty() ? null : new ManaCost(colored);
    }

    /** Whether the chosen target {@code targetId} is one the spell's own modifier filter {@code filter} counts. */
    private boolean ownTargetCounts(GameData gameData, UUID casterId, Card card, TargetPredicate filter,
                                    UUID targetId) {
        if (gameData.playerIds.contains(targetId) || gameData.orderedPlayerIds.contains(targetId)) {
            return targetPredicateEvaluationService.matchesPlayer(filter, targetId, casterId, gameData);
        }
        FilterContext context = FilterContext.of(gameData)
                .withSourceCardId(card.getId())
                .withSourceControllerId(casterId);
        Permanent permanent = gameQueryService.findPermanentById(gameData, targetId);
        if (permanent != null) {
            return targetPredicateEvaluationService.matchesPermanent(filter, permanent, context);
        }
        Card graveyardCard = gameQueryService.findCardInGraveyardById(gameData, targetId);
        if (graveyardCard != null) {
            return targetPredicateEvaluationService.matchesGraveyardCard(filter, graveyardCard,
                    gameQueryService.findGraveyardOwnerById(gameData, targetId), casterId, context);
        }
        StackEntry spell = gameQueryService.findStackEntryByCardId(gameData, targetId);
        return spell != null
                && targetPredicateEvaluationService.matchesSpell(filter, spell, casterId, null, context);
    }

    /**
     * Extra generic mana required to activate an activated ability of {@code sourcePermanent},
     * summed over every {@link ActivatedAbilityCostIncreasingEffect} on any battlefield whose
     * predicate matches the source (e.g. Gloom taxes white enchantments' abilities {3} more).
     * Symmetric — applies regardless of who controls the source or the taxing permanent. Suspend is a
     * special action (CR 116.2f), not an activated ability, so suspending a card is never taxed.
     */
    public int getActivatedAbilityActivationTax(GameData gameData, Permanent sourcePermanent) {
        return getActivatedAbilityActivationTax(gameData, null, sourcePermanent, null, false);
    }

    public int getActivatedAbilityActivationTax(GameData gameData, UUID activatingPlayerId,
                                                Permanent sourcePermanent, ActivatedAbility ability,
                                                boolean manaAbility) {
        return activationTax(gameData, activatingPlayerId, ability, manaAbility,
                (predicate, context, effectSource) ->
                        predicateEvaluationService.matchesPermanentPredicate(sourcePermanent, predicate, context));
    }

    /**
     * Extra generic mana required to activate {@code ability} of {@code card}, a card that isn't a permanent (in a
     * hand, a graveyard, exile, the command zone or a library, or a spell on the stack). A tax on every activated
     * ability (Suppression Field, Tithe Taker) or on the abilities of sources with a chosen name (Skyseer's Chariot)
     * reaches it; a tax on the abilities of permanents of some kind (Gloom's white enchantments) doesn't (CR 109.2).
     */
    public int getActivatedAbilityActivationTax(GameData gameData, UUID activatingPlayerId, Card card,
                                                ActivatedAbility ability, boolean manaAbility) {
        return activationTax(gameData, activatingPlayerId, ability, manaAbility,
                (predicate, context, effectSource) -> reachesCardSource(gameData, card, predicate, effectSource));
    }

    /**
     * Extra generic mana required to activate {@code ability} of an emblem: only a tax on every activated ability
     * (Suppression Field) reaches it, since an emblem has no characteristics but its abilities, a name included
     * (CR 114.3), and isn't a permanent (CR 109.2).
     */
    public int getEmblemAbilityActivationTax(GameData gameData, UUID activatingPlayerId, ActivatedAbility ability,
                                             boolean manaAbility) {
        return activationTax(gameData, activatingPlayerId, ability, manaAbility,
                (predicate, context, effectSource) -> predicate instanceof PermanentTruePredicate);
    }

    private int activationTax(GameData gameData, UUID activatingPlayerId, ActivatedAbility ability,
                              boolean manaAbility, AbilitySourceMatcher sourceMatcher) {
        int tax = 0;
        for (GameQueryService.ActiveStaticEffect<ActivatedAbilityCostIncreasingEffect> active
                : gameQueryService.activeStaticEffects(gameData, ActivatedAbilityCostIncreasingEffect.class)) {
            Permanent perm = active.source();
            UUID pid = active.controllerId();
            ActivatedAbilityCostIncreasingEffect taxEffect = active.effect();
            if (!(ability != null && ability.isSuspendsSourceFromHand())
                    && taxEffect.appliesTo(ability, manaAbility, activatingPlayerId, pid)
                    && sourceMatcher.matches(taxEffect.affectedPermanents(),
                            FilterContext.of(gameData)
                                    .withSourceCardId(perm.getOriginalCard().getId())
                                    .withSourcePermanentId(perm.getId())
                                    .withSourceControllerId(pid), perm)) {
                tax += taxEffect.additionalGenericCost();
            }
        }
        return tax;
    }

    /**
     * How the source of an ability being activated is judged against the predicate of an effect that changes the cost
     * of abilities of matching sources.
     */
    @FunctionalInterface
    private interface AbilitySourceMatcher {

        /**
         * Whether the source matches {@code predicate}, judged in {@code context} for the effect of
         * {@code effectSource} ({@code null} when the effect has no permanent source on the battlefield).
         */
        boolean matches(PermanentPredicate predicate, FilterContext context, Permanent effectSource);
    }

    /**
     * Whether {@code card}, a card that isn't a permanent, is a source of the kind {@code predicate} describes, for
     * the effect of {@code effectSource}: every source, or a source with the name {@code effectSource} chose. A
     * description of permanents of some kind means permanents on the battlefield only (CR 109.2).
     */
    private boolean reachesCardSource(GameData gameData, Card card, PermanentPredicate predicate,
                                      Permanent effectSource) {
        return switch (predicate) {
            case PermanentTruePredicate ignored -> true;
            case PermanentHasSourceChosenNamePredicate ignored -> effectSource != null
                    && predicateEvaluationService.matchesCardPredicate(card, new CardHasSourceChosenNamePredicate(),
                    effectSource.getOriginalCard().getId(), gameData, card.getOwnerId(), effectSource.getId(), null);
            default -> false;
        };
    }

    /** Returns activated-ability mana taxes grouped by the controller imposing each tax. */
    public Map<UUID, Integer> getActivatedAbilityTaxByController(
            GameData gameData, UUID activatingPlayerId, Permanent sourcePermanent,
            ActivatedAbility ability, boolean manaAbility) {
        Map<UUID, Integer> taxes = new HashMap<>();
        for (GameQueryService.ActiveStaticEffect<ActivatedAbilityCostIncreasingEffect> active
                : gameQueryService.activeStaticEffects(gameData, ActivatedAbilityCostIncreasingEffect.class)) {
            Permanent perm = active.source();
            UUID pid = active.controllerId();
            ActivatedAbilityCostIncreasingEffect taxEffect = active.effect();
            if (!(ability != null && ability.isSuspendsSourceFromHand())
                    && taxEffect.appliesTo(ability, manaAbility, activatingPlayerId, pid)
                    && predicateEvaluationService.matchesPermanentPredicate(
                    sourcePermanent, taxEffect.affectedPermanents(),
                    FilterContext.of(gameData)
                            .withSourceCardId(perm.getOriginalCard().getId())
                            .withSourcePermanentId(perm.getId())
                            .withSourceControllerId(pid))) {
                taxes.merge(pid, taxEffect.additionalGenericCost(), Integer::sum);
            }
        }
        return taxes;
    }

    /**
     * Additional loyalty counters required to activate a loyalty ability, summed over static
     * effects controlled by the activating player whose predicates match the source permanent.
     */
    public int getLoyaltyAbilityCostIncrease(GameData gameData, UUID activatingPlayerId,
                                             Permanent sourcePermanent, ActivatedAbility ability) {
        int increase = 0;
        for (UUID pid : gameData.orderedPlayerIds) {
            List<Permanent> battlefield = gameData.playerBattlefields.get(pid);
            if (battlefield == null) continue;
            for (Permanent permanent : battlefield) {
                for (CardEffect effect : gameQueryService.getActiveStaticEffects(gameData, permanent, pid)) {
                    if (effect instanceof LoyaltyAbilityCostIncreasingEffect costEffect
                            && costEffect.appliesTo(ability, activatingPlayerId, pid)
                            && predicateEvaluationService.matchesPermanentPredicate(
                            sourcePermanent, costEffect.affectedPermanents(),
                            FilterContext.of(gameData)
                                    .withSourceCardId(permanent.getOriginalCard().getId())
                                    .withSourcePermanentId(permanent.getId())
                                    .withSourceControllerId(pid))) {
                        increase += costEffect.additionalLoyaltyCost();
                    }
                }
            }
        }
        return increase;
    }

    /**
     * Non-mana costs imposed on an activated ability by static effects on the battlefield. Costs
     * are collected before any activation cost is paid so they can use the normal permanent-choice
     * payment and interaction path.
     */
    public List<CostEffect> getActivatedAbilityAdditionalCosts(GameData gameData, Permanent sourcePermanent) {
        List<CostEffect> costs = new ArrayList<>();
        for (GameQueryService.ActiveStaticEffect<CardEffect> active
                : gameQueryService.activeStaticEffects(gameData, CardEffect.class)) {
            Permanent perm = active.source();
            UUID pid = active.controllerId();
            CardEffect effect = active.effect();
            if (effect instanceof ActivatedAbilityAdditionalCostEffect additionalCost
                    && predicateEvaluationService.matchesPermanentPredicate(
                            sourcePermanent, additionalCost.affectedPermanents(),
                            FilterContext.of(gameData)
                                    .withSourceCardId(perm.getOriginalCard().getId())
                                    .withSourcePermanentId(perm.getId())
                                    .withSourceControllerId(pid))) {
                costs.add(additionalCost.additionalCost());
            }
        }
        List<CostEffect> combined = new ArrayList<>();
        for (int i = 0; i < costs.size(); i++) {
            CostEffect cost = costs.get(i);
            if (cost instanceof SacrificePermanentCost sacrifice && sacrifice.exactCount() && !sacrifice.excludeSource()
                    && sacrifice.plain()) {
                if (costs.indexOf(cost) != i) continue;
                List<CostEffect> same = costs.stream().filter(cost::equals).toList();
                combined.add(same.size() > 1
                        ? SacrificePermanentCost.of(same.size() * sacrifice.count(), sacrifice.filter()) : cost);
            } else {
                combined.add(cost);
            }
        }
        return combined;
    }

    /**
     * Adds to {@code reductions} the generic mana that controller-scoped reductions on the activating player's
     * battlefield take off the cost of {@code sourcePermanent}'s {@code ability} with these targets. Symmetric
     * reductions are collected by {@link #addSymmetricAbilityCostReductions}.
     */
    public void addControllerAbilityCostReductions(AbilityCostReductions reductions, GameData gameData,
                                                   UUID activatingPlayerId, Permanent sourcePermanent,
                                                   ActivatedAbility ability, UUID targetId, List<UUID> targetIds) {
        addControllerAbilityCostReductions(reductions, gameData, activatingPlayerId, ability, targetId, targetIds,
                (predicate, context, effectSource) ->
                        predicateEvaluationService.matchesPermanentPredicate(sourcePermanent, predicate, context));
    }

    /**
     * Adds to {@code reductions} the generic mana that controller-scoped reductions take off the cost of
     * {@code ability} of {@code card}, a card that isn't a permanent, as for a permanent's ability: a reduction of
     * every ability its player activates (Zirda, the Dawnwaker) or of the abilities of sources with a chosen name
     * reaches it; one of the abilities of permanents of some kind (Boom Scholar's other permanents you control)
     * doesn't (CR 109.2).
     */
    public void addControllerAbilityCostReductions(AbilityCostReductions reductions, GameData gameData,
                                                   UUID activatingPlayerId, Card card, ActivatedAbility ability) {
        addControllerAbilityCostReductions(reductions, gameData, activatingPlayerId, ability, null, List.of(),
                (predicate, context, effectSource) -> reachesCardSource(gameData, card, predicate, effectSource));
    }

    /**
     * As {@link #addControllerAbilityCostReductions(AbilityCostReductions, GameData, UUID, Card, ActivatedAbility)} for
     * {@code ability} of an emblem: only a reduction of every activated ability reaches it, since an emblem has no
     * characteristics but its abilities, a name included (CR 114.3), and isn't a permanent (CR 109.2).
     */
    public void addControllerEmblemAbilityCostReductions(AbilityCostReductions reductions, GameData gameData,
                                                         UUID activatingPlayerId, ActivatedAbility ability) {
        addControllerAbilityCostReductions(reductions, gameData, activatingPlayerId, ability, null, List.of(),
                (predicate, context, effectSource) -> predicate instanceof PermanentTruePredicate);
    }

    /**
     * Adds to {@code reductions} what {@code ability}'s own text takes off its generic mana ("This ability costs {1}
     * less to activate for each ...") and returns what its text adds to it, both read in {@code context}: every
     * increase is part of the total cost before any reduction comes off it (CR 601.2f, 602.2b). An {X} its text defines
     * is mana of the activation cost itself, so it isn't added when that cost isn't paid ({@code paysManaCost} false,
     * {0} paid rather than it).
     */
    public int addOwnActivationCostModifiers(GameData gameData, AbilityCostReductions reductions,
                                             ActivatedAbility ability, AmountContext context,
                                             boolean paysManaCost) {
        int increase = 0;
        for (CardEffect effect : ability.getEffects()) {
            if (!(effect instanceof ActivationCostModifierEffect modifier) || !modifier.modifiesGenericCost()
                    || !paysManaCost && modifier instanceof IncreaseActivationCostEffect own && own.definesX()) {
                continue;
            }
            int amount = amountEvaluationService.evaluate(gameData, modifier.amount(), context);
            if (modifier.reducesGenericCost()) {
                reductions.add(amount, false);
            } else {
                increase += amount;
            }
        }
        return increase;
    }

    private void addControllerAbilityCostReductions(AbilityCostReductions reductions, GameData gameData,
                                                    UUID activatingPlayerId, ActivatedAbility ability,
                                                    UUID targetId, List<UUID> targetIds,
                                                    AbilitySourceMatcher sourceMatcher) {
        if (gameData.playerBattlefields.get(activatingPlayerId) == null) return;

        for (GameQueryService.ActiveStaticEffect<CardEffect> active
                : gameQueryService.activeStaticEffects(gameData, activatingPlayerId, CardEffect.class)) {
            Permanent permanent = active.source();
            ActivatedAbilityCostReducingEffect reducer = activeActivatedAbilityCostReducer(
                    gameData, active.effect(), permanent, activatingPlayerId);
            if (reducer != null
                    && !reducer.appliesSymmetrically()
                    && appliesToActivatedAbilityCostReduction(gameData, reducer, activatingPlayerId,
                    permanent, ability, targetId, targetIds)
                    && sourceMatcher.matches(reducer.affectedPermanents(),
                    FilterContext.of(gameData)
                            .withSourceCardId(permanent.getOriginalCard().getId())
                            .withSourceControllerId(activatingPlayerId)
                            .withSourcePermanentSnapshot(permanent)
                            .withSourcePermanentId(permanent.getId()), permanent)) {
                int amount = evaluateActivatedAbilityCostReduction(
                        gameData, reducer, permanent, activatingPlayerId);
                reductions.add(amount, reducer.preventsReductionBelowOneMana());
            }
        }
        synchronized (gameData.floatingEffects) {
            for (var floating : gameData.floatingEffects) {
                if (floating.effect() instanceof ActivatedAbilityCostReducingEffect reducer
                        && java.util.Objects.equals(floating.affectedPlayerId(), activatingPlayerId)
                        && reducer.appliesTo(ability, floating.sourcePermanentId(), targetId, targetIds)
                        && sourceMatcher.matches(reducer.affectedPermanents(),
                        FilterContext.of(gameData).withSourceControllerId(floating.controllerId())
                                .withSourcePermanentId(floating.sourcePermanentId()),
                        floating.sourcePermanentId() == null ? null
                                : gameQueryService.findPermanentById(gameData, floating.sourcePermanentId()))) {
                    int amount = evaluateActivatedAbilityCostReduction(
                            gameData, reducer, null, floating.controllerId());
                    reductions.add(amount, reducer.preventsReductionBelowOneMana());
                }
            }
        }
    }

    /**
     * Whether {@code activatingPlayerId} may pay {0} rather than {@code ability}'s cost (CR 118.9, 602.2b): an active
     * {@link PayZeroRatherThanAbilityCostEffect} of a permanent they control names the ability's kind, and, when it is
     * for the first such ability each turn, they haven't activated one of that kind this turn.
     */
    public boolean paysZeroRatherThanAbilityCost(GameData gameData, UUID activatingPlayerId,
                                                 ActivatedAbility ability) {
        for (var active : gameQueryService.activeStaticEffects(
                gameData, activatingPlayerId, PayZeroRatherThanAbilityCostEffect.class)) {
            PayZeroRatherThanAbilityCostEffect free = active.effect();
            if (free.kind().matches(ability)
                    && (!free.firstEachTurn() || !activatedAbilityOfKindThisTurn(gameData, activatingPlayerId, free.kind()))) {
                return true;
            }
        }
        return false;
    }

    private static boolean activatedAbilityOfKindThisTurn(GameData gameData, UUID playerId, ActivatedAbilityKind kind) {
        return switch (kind) {
            case EQUIP -> ActivationHistory.activatedBy(gameData.turnHistory(), playerId,
                    ActivationHistory.ability(ActivatedAbility::isEquipAbility));
            case POWER_UP -> ActivationHistory.activatedBy(gameData.turnHistory(), playerId,
                    ActivationHistory.ability(ActivatedAbility::isPowerUpAbility));
            case CYCLING -> LibraryHistory.countCycled(gameData.turnHistory(), playerId) > 0;
            case UNEARTH -> ActivationHistory.activatedBy(gameData.turnHistory(), playerId,
                    ActivationHistory.ability(ActivatedAbility::isUnearthAbility));
            default -> throw new IllegalArgumentException("No per-turn activation record for " + kind + " abilities");
        };
    }

    /**
     * Generic mana removed from cycling abilities activated by {@code activatingPlayerId}.
     */
    public int getCyclingAbilityCostReduction(GameData gameData, UUID activatingPlayerId) {
        return keywordActivationCostReduction(gameData, activatingPlayerId, KeywordCost.CYCLING);
    }

    /**
     * Generic mana removed from a {@code cost} activation (cycling, ninjutsu) by {@code activatingPlayerId}: the
     * {@link ModifyKeywordCostEffect}s on any battlefield whose scope names that player, as a positive reduction.
     */
    private int keywordActivationCostReduction(GameData gameData, UUID activatingPlayerId, KeywordCost cost) {
        int change = 0;
        for (UUID controllerId : gameData.orderedPlayerIds) {
            for (Permanent permanent : gameData.playerBattlefields.getOrDefault(controllerId, List.of())) {
                if (gameQueryService.hasLostAllAbilities(gameData, permanent)) continue;
                for (CardEffect effect : permanent.getCard().getStaticEffects()) {
                    if (effect instanceof ModifyKeywordCostEffect modify && modify.cost() == cost
                            && modify.scope().names(controllerId, activatingPlayerId)) {
                        change += modify.amount();
                    }
                }
            }
        }
        return -change;
    }

    /** Generic mana removed from ninjutsu abilities activated by {@code activatingPlayerId}. */
    public int getNinjutsuAbilityCostReduction(GameData gameData, UUID activatingPlayerId) {
        return keywordActivationCostReduction(gameData, activatingPlayerId, KeywordCost.NINJUTSU);
    }

    /**
     * Adds to {@code reductions} the generic mana that the symmetric reductions on every battlefield take off the
     * cost of {@code sourcePermanent}'s {@code ability} with these targets, whoever controls the source or the
     * reducing permanent.
     */
    public void addSymmetricAbilityCostReductions(AbilityCostReductions reductions, GameData gameData,
                                                  Permanent sourcePermanent, ActivatedAbility ability,
                                                  UUID targetId, List<UUID> targetIds) {
        for (GameQueryService.ActiveStaticEffect<CardEffect> active
                : gameQueryService.activeStaticEffects(gameData, CardEffect.class)) {
            Permanent perm = active.source();
            UUID pid = active.controllerId();
            CardEffect effect = active.effect();
            ActivatedAbilityCostReducingEffect reducingEffect = activeActivatedAbilityCostReducer(
                    gameData, effect, perm, pid);
            if (reducingEffect != null
                    && reducingEffect.appliesSymmetrically()
                    && appliesToActivatedAbilityCostReduction(gameData, reducingEffect, pid,
                    perm, ability, targetId, targetIds)
                    && predicateEvaluationService.matchesPermanentPredicate(
                        sourcePermanent, reducingEffect.affectedPermanents(),
                        FilterContext.of(gameData)
                                .withSourceCardId(perm.getOriginalCard().getId())
                                .withSourceControllerId(pid)
                                .withSourcePermanentId(perm.getId()))) {
                int amount = evaluateActivatedAbilityCostReduction(
                        gameData, reducingEffect, perm, pid);
                reductions.add(amount, reducingEffect.preventsReductionBelowOneMana());
            }
        }
    }

    /** Records a successful activation for once-each-turn controller-scoped reducers. */
    public void recordActivatedAbilityCostReductionUse(GameData gameData, UUID activatingPlayerId,
                                                        Permanent sourcePermanent, ActivatedAbility ability,
                                                        UUID targetId, List<UUID> targetIds) {
        if (activatingPlayerId.equals(gameData.activePlayerId)
                && targetsControlledCreature(gameData, activatingPlayerId, targetId, targetIds)) {
            gameData.turnRecords.keyedTriggersFired
                    .computeIfAbsent(activatingPlayerId, ignored -> java.util.concurrent.ConcurrentHashMap.newKeySet())
                    .add(ReduceFirstActivatedAbilityCostForControlledCreatureEffect.USAGE_KEY);
        }
        List<Permanent> battlefield = gameData.playerBattlefields.get(activatingPlayerId);
        if (battlefield == null) return;

        for (Permanent reducingPermanent : battlefield) {
            for (CardEffect effect : gameQueryService.asTextChanged(
                    gameData, reducingPermanent, reducingPermanent.getCard().getStaticEffects())) {
                ActivatedAbilityCostReducingEffect reducer = activeActivatedAbilityCostReducer(
                        gameData, effect, reducingPermanent, activatingPlayerId);
                if (!(reducer instanceof FirstActivatedAbilityCostReducingEffect first)
                        || first.isUsedThisTurn(gameData, reducingPermanent.getId())
                        || !appliesToActivatedAbilityCostReduction(gameData, reducer, activatingPlayerId,
                        reducingPermanent, ability, targetId, targetIds)) {
                    continue;
                }
                first.markUsedThisTurn(gameData, reducingPermanent.getId());
            }
        }
    }

    private boolean appliesToActivatedAbilityCostReduction(
            GameData gameData, ActivatedAbilityCostReducingEffect reducer, UUID activatingPlayerId,
            Permanent reducingPermanent, ActivatedAbility ability, UUID targetId, List<UUID> targetIds) {
        if (!reducer.appliesTo(ability, reducingPermanent.getId(), targetId, targetIds)) {
            return false;
        }
        if (reducer instanceof FirstActivatedAbilityCostReducingEffect first) {
            if (!activatingPlayerId.equals(gameData.activePlayerId)
                    || first.isUsedThisTurn(gameData, reducingPermanent.getId())
                    || (first.requiresControlledCreatureTarget()
                    && (!targetsControlledCreature(gameData, activatingPlayerId, targetId, targetIds)
                    || gameData.turnRecords.keyedTriggersFired
                    .getOrDefault(activatingPlayerId, Set.of()).contains(first.usageKey())))) {
                return false;
            }
        }
        return true;
    }

    private boolean targetsControlledCreature(GameData gameData, UUID activatingPlayerId,
                                               UUID targetId, List<UUID> targetIds) {
        if (targetId != null && isControlledCreature(gameData, activatingPlayerId, targetId)) {
            return true;
        }
        return targetIds != null && targetIds.stream()
                .anyMatch(id -> isControlledCreature(gameData, activatingPlayerId, id));
    }

    private boolean isControlledCreature(GameData gameData, UUID playerId, UUID targetId) {
        Permanent target = gameQueryService.findPermanentById(gameData, targetId);
        return target != null
                && gameQueryService.isCreature(gameData, target)
                && playerId.equals(gameQueryService.findPermanentController(gameData, targetId));
    }

    private int evaluateActivatedAbilityCostReduction(
            GameData gameData, ActivatedAbilityCostReducingEffect reducer,
            Permanent reducingPermanent, UUID reducingControllerId) {
        if (reducer.genericCostReductionAmount() != null) {
            return amountEvaluationService.evaluate(
                    gameData,
                    reducer.genericCostReductionAmount(),
                    AmountContext.forStaticEffect(reducingPermanent, reducingControllerId));
        }
        return reducer.genericCostReduction();
    }

    private ActivatedAbilityCostReducingEffect activeActivatedAbilityCostReducer(
            GameData gameData, CardEffect effect, Permanent sourcePermanent, UUID controllerId) {
        CardEffect current = effect;
        while (current instanceof ConditionalEffect conditional) {
            if (!conditionEvaluationService.isMet(gameData, conditional.condition(),
                    ConditionContext.forStaticEffect(sourcePermanent, controllerId))) {
                return null;
            }
            current = conditional.wrapped();
        }
        return current instanceof ActivatedAbilityCostReducingEffect reducer ? reducer : null;
    }

    /**
     * The values of the instances of {@code ability} (casualty, conspire) that permanents {@code playerId} controls and
     * perpetual effects grant {@code card} as it is cast from {@code sourceZone}, one per instance: those of the
     * perpetual grants on the card first, then those of each permanent's static grant in battlefield order. A grant
     * limited to its controller's first matching spell each turn adds nothing once such a spell was cast this turn.
     */
    public List<Integer> spellCastingAbilityGrantValues(GameData gameData, UUID playerId, Card card,
                                                        Keyword ability, Zone sourceZone) {
        List<Integer> values = new ArrayList<>();
        gameData.perpetualCardSpellCastingAbilityGrants
                .getOrDefault(card.getId(), List.of()).stream()
                .filter(grant -> grant.grantedAbility() == ability
                        && grant.appliesToSourceZone(sourceZone)
                        && predicateEvaluationService.matchesCardPredicate(card, grant.filter(), null,
                        gameData, playerId))
                .map(SpellCastingAbilityGrantingEffect::abilityValue)
                .forEach(values::add);
        List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
        if (battlefield == null) return values;
        for (Permanent permanent : battlefield) {
            for (CardEffect effect : gameQueryService.asTextChanged(
                    gameData, permanent, permanent.getCard().getStaticEffects())) {
                if (effect instanceof SpellCastingAbilityGrantingEffect grant
                        && grant.grantedAbility() == ability
                        && grant.appliesToSourceZone(sourceZone)
                        && !gameQueryService.hasLostAllAbilities(gameData, permanent)
                        && predicateEvaluationService.matchesCardPredicate(card, grant.filter(), null, gameData)) {
                    if (grant.appliesOnlyToFirstMatchingSpellEachTurn()
                            && gameData.getCastsThisTurn(playerId).stream().anyMatch(previousCast ->
                            predicateEvaluationService.matchesCast(
                                    previousCast, grant.filter(), permanent.getCard().getId(), gameData))) {
                        continue;
                    }
                    values.add(grant.abilityValue());
                }
            }
        }
        return values;
    }

    /**
     * Extra sacrifice-of-matching-permanent requirement imposed by battlefield taxes such as
     * Drought: one sacrifice per matching mana symbol in {@code cost}, summed across every
     * {@link AdditionalSacrificePerManaSymbolTaxEffect} on any battlefield. Symmetric.
     * {@code forSpell}/{@code forAbility} select which tax flags apply.
     */
    public ImposedSacrificeRequirement getImposedSacrificeRequirement(
            GameData gameData, ManaCost cost, boolean forSpell, boolean forAbility) {
        if (cost == null) {
            return ImposedSacrificeRequirement.none();
        }
        int total = 0;
        PermanentPredicate filter = null;
        String description = null;
        for (GameQueryService.ActiveStaticEffect<CardEffect> active
                : gameQueryService.activeStaticEffects(gameData, CardEffect.class)) {
            CardEffect effect = active.effect();
            if (!(effect instanceof AdditionalSacrificePerManaSymbolTaxEffect tax)) continue;
            if (forSpell && !tax.taxesSpells()) continue;
            if (forAbility && !tax.taxesActivatedAbilities()) continue;
            int symbols = cost.countColorSymbols(tax.color());
            if (symbols <= 0) continue;
            total += symbols;
            if (filter == null) {
                filter = tax.sacrificeFilter();
                description = tax.description();
            }
        }
        if (total <= 0 || filter == null) {
            return ImposedSacrificeRequirement.none();
        }
        return new ImposedSacrificeRequirement(total, filter, description != null ? description : "a permanent");
    }

    /** Spell-cast convenience for {@link #getImposedSacrificeRequirement}. */
    public ImposedSacrificeRequirement getImposedSacrificeRequirementForSpell(GameData gameData, Card spell) {
        return getImposedSacrificeRequirement(gameData, gameData.manaCostOf(spell), true, false);
    }

    /** Ability-activation convenience for {@link #getImposedSacrificeRequirement}. */
    public ImposedSacrificeRequirement getImposedSacrificeRequirementForAbility(GameData gameData, String abilityManaCost) {
        if (abilityManaCost == null || abilityManaCost.isBlank()) {
            return ImposedSacrificeRequirement.none();
        }
        return getImposedSacrificeRequirement(gameData, new ManaCost(abilityManaCost), false, true);
    }

    /**
     * True when the player controls enough permanents to pay every imposed per-symbol sacrifice
     * tax for casting {@code card} (in addition to any SPELL-slot additional costs).
     */
    public boolean canPayImposedSacrificeTax(GameData gameData, UUID playerId, Card card) {
        ImposedSacrificeRequirement req = getImposedSacrificeRequirementForSpell(gameData, card);
        if (req.isEmpty()) return true;
        List<Permanent> battlefield = gameData.playerBattlefields.getOrDefault(playerId, List.of());
        long matching = battlefield.stream()
                .filter(p -> predicateEvaluationService.matchesPermanentPredicate(gameData, p, req.filter()))
                .count();
        return matching >= req.count();
    }

    /**
     * Battlefield-imposed additional sacrifice cost: sacrifice {@code count} permanents matching
     * {@code filter} (e.g. Drought's "Sacrifice a Swamp" per black mana symbol).
     */
    public record ImposedSacrificeRequirement(int count, PermanentPredicate filter, String description) {
        public static ImposedSacrificeRequirement none() {
            return new ImposedSacrificeRequirement(0, null, null);
        }

        public boolean isEmpty() {
            return count <= 0 || filter == null;
        }
    }

    /**
     * Adds to {@code reductions} the generic mana that the {@link GraveyardActivatedAbilityCostReducingEffect}s
     * {@code activatingPlayerId} controls take off the cost of an activated ability of {@code graveyardCard} in their
     * graveyard (Embalmer's Tools makes creature cards' abilities cost {1} less), leaving at least one mana where the
     * effect says so. The activating player is always the graveyard's owner, so only their battlefield is scanned.
     */
    public void addGraveyardAbilityCostReductions(AbilityCostReductions reductions, GameData gameData,
                                                  UUID activatingPlayerId, Card graveyardCard) {
        for (GameQueryService.ActiveStaticEffect<GraveyardActivatedAbilityCostReducingEffect> active
                : gameQueryService.activeStaticEffects(gameData, activatingPlayerId,
                GraveyardActivatedAbilityCostReducingEffect.class)) {
            GraveyardActivatedAbilityCostReducingEffect reducer = active.effect();
            if (predicateEvaluationService.matchesCardPredicate(
                            graveyardCard, reducer.affectedGraveyardCards(), null, gameData)) {
                reductions.add(reducer.genericCostReduction(), reducer.preventsReductionBelowOneMana());
            }
        }
    }

    public boolean hasAlternativeZeroCostFromBattlefield(GameData gameData, UUID playerId, Card card) {
        return hasAlternativeZeroCostFromBattlefield(gameData, playerId, card, true);
    }

    /**
     * Legacy boolean overload of {@link #hasAlternativeZeroCostFromBattlefield(GameData, UUID, Card, Zone)}.
     * {@code false} represents an exile cast; use the {@link Zone} overload for other source zones.
     */
    public boolean hasAlternativeZeroCostFromBattlefield(GameData gameData, UUID playerId, Card card, boolean fromHand) {
        return hasAlternativeZeroCostFromBattlefield(gameData, playerId, card,
                fromHand ? Zone.HAND : Zone.EXILE);
    }

    public boolean hasAlternativeZeroCostFromBattlefield(GameData gameData, UUID playerId, Card card,
                                                         Zone sourceZone) {
        return findFreeCastSource(gameData, playerId, card, sourceZone) != null;
    }

    /**
     * The permanent whose {0} alternative cost a cast of {@code card} from {@code sourceZone} would pay by itself
     * ({@link #hasAlternativeZeroCostFromBattlefield}), such as As Foretold; null when that free cast comes from an
     * emblem, an effect or the card itself, or when none applies.
     */
    public Permanent freeCastSourcePermanent(GameData gameData, UUID playerId, Card card, Zone sourceZone) {
        FreeCastSource source = findFreeCastSource(gameData, playerId, card, sourceZone);
        return source == null ? null : source.permanent();
    }

    /**
     * The card a permanent lets {@code playerId} discard rather than pay {@code card}'s mana cost
     * ({@code AlternativeCostForSpellsEffect.discardCard}, {@link GameQueryService#findGrantedDiscardAlternateCast}),
     * judged against the spell's colors, or {@code null} when none is offered for it.
     */
    public DiscardCardCastingCost findDiscardAlternativeCost(GameData gameData, UUID playerId, Card card) {
        return gameQueryService.findGrantedDiscardAlternateCast(gameData, playerId, card)
                .flatMap(cast -> cast.getCost(DiscardCardCastingCost.class))
                .orElse(null);
    }

    /** Whether a permanent lets {@code playerId} discard a card rather than pay {@code card}'s mana cost. */
    public boolean hasDiscardAlternativeCostFromBattlefield(GameData gameData, UUID playerId, Card card) {
        return findDiscardAlternativeCost(gameData, playerId, card) != null;
    }

    /**
     * Whether {@code playerId} has a card in hand other than {@code card} that the discard a permanent offers rather
     * than {@code card}'s mana cost accepts.
     */
    public boolean canPayDiscardAlternativeCostFromBattlefield(GameData gameData, UUID playerId, Card card) {
        DiscardCardCastingCost discard = findDiscardAlternativeCost(gameData, playerId, card);
        return discard != null && gameData.playerHands.getOrDefault(playerId, List.of()).stream()
                .anyMatch(candidate -> !candidate.getId().equals(card.getId())
                        && discardAlternativeCostAccepts(gameData, discard, candidate));
    }

    /**
     * Whether {@code playerId} can cast {@code card} from hand for the discard a permanent offers rather than its mana
     * cost: a card in hand it accepts, and the spell's cost increases paid from {@code pool}, as they apply to an
     * alternative cost too (CR 118.9d).
     */
    public boolean canPayHandDiscardAlternativeCost(GameData gameData, UUID playerId, Card card, ManaPool pool,
                                                    Zone sourceZone) {
        return gameQueryService.findGrantedDiscardAlternateCast(gameData, playerId, card)
                .map(cast -> canPayHandAlternativeCost(gameData, playerId, card,
                        HandAlternativeCost.granted(HandAlternativeCost.Source.GRANTED_DISCARD, cast), 0, pool,
                        sourceZone))
                .orElse(false);
    }

    /**
     * Validates the hand card chosen for the discard a permanent offers rather than {@code card}'s mana cost, given by
     * its index before the spell left the hand, and returns its index in the current hand. This works both before and
     * after the spell itself has been removed from the hand ({@code spellCardIndex}, or -1 when the spell isn't cast
     * from that hand).
     */
    public int validateDiscardAlternativeCost(GameData gameData, UUID playerId, Card card,
                                              Integer discardHandCardIndex, int spellCardIndex) {
        DiscardCardCastingCost discard = findDiscardAlternativeCost(gameData, playerId, card);
        if (discard == null) {
            throw new IllegalStateException("No permanent offers a discard rather than the mana cost");
        }
        List<Card> hand = gameData.playerHands.get(playerId);
        String required = "Must discard " + (discard.label() != null ? discard.label() : "a card")
                + " to cast " + card.getName();
        if (discardHandCardIndex == null || hand == null) {
            throw new IllegalStateException(required);
        }
        boolean spellStillInHand = spellCardIndex >= 0 && spellCardIndex < hand.size()
                && hand.get(spellCardIndex).getId().equals(card.getId());
        int effectiveIndex = spellCardIndex >= 0 && !spellStillInHand && discardHandCardIndex > spellCardIndex
                ? discardHandCardIndex - 1 : discardHandCardIndex;
        int selectedIndex = spellStillInHand ? discardHandCardIndex : effectiveIndex;
        if (selectedIndex < 0 || selectedIndex >= hand.size()) {
            throw new IllegalStateException(required);
        }
        Card selected = hand.get(selectedIndex);
        if (selected.getId().equals(card.getId()) || !discardAlternativeCostAccepts(gameData, discard, selected)) {
            throw new IllegalStateException(required);
        }
        return selectedIndex;
    }

    private boolean discardAlternativeCostAccepts(GameData gameData, DiscardCardCastingCost discard, Card candidate) {
        return discard.predicate() == null || predicateEvaluationService.matchesCardPredicate(
                candidate, discard.predicate(), candidate.getId(), gameData);
    }

    /**
     * Applies a battlefield "you may pay {0}" alternative cost to the card being cast and, for a
     * once-each-turn source (As Foretold), records that the source has been used this turn so it
     * offers no further free cast until the next turn. Returns whether a free cast applied.
     * Non-mutating callers (playability previews, validation) must use
     * {@link #hasAlternativeZeroCostFromBattlefield} instead.
     */
    public boolean consumeFreeCastFromBattlefield(GameData gameData, UUID playerId, Card card) {
        return consumeFreeCastFromBattlefield(gameData, playerId, card, true);
    }

    /**
     * Legacy boolean overload of {@link #consumeFreeCastFromBattlefield(GameData, UUID, Card, Zone)}.
     * {@code false} represents an exile cast; use the {@link Zone} overload for other source zones.
     */
    public boolean consumeFreeCastFromBattlefield(GameData gameData, UUID playerId, Card card, boolean fromHand) {
        return consumeFreeCastFromBattlefield(gameData, playerId, card,
                fromHand ? Zone.HAND : Zone.EXILE);
    }

    public boolean consumeFreeCastFromBattlefield(GameData gameData, UUID playerId, Card card, Zone sourceZone) {
        FreeCastSource source = findFreeCastSource(gameData, playerId, card, sourceZone);
        if (source == null) return false;
        if (source.nextSpellPredicate() != null) {
            gameData.floatingEffectsOnPlayer(playerId, GrantFreeCastForNextMatchingSpellEffect.class).stream()
                    .filter(fe -> predicateEvaluationService.matchesCardPredicate(card,
                            ((GrantFreeCastForNextMatchingSpellEffect) fe.effect()).predicate(), null, gameData))
                    .forEach(gameData::endFloatingEffect);
        } else if (source.effect() != null && source.effect().oncePerTurn()
                && source.permanent() != null) {
            gameData.turnRecords.freeCastPermissionsUsed.add(source.permanent().getId());
        }
        return true;
    }

    /**
     * "The next [matching] spell you cast this turn can be cast without paying its mana cost" applies
     * only to the next matching spell: casting it while paying its mana cost anyway (a nonzero X) still
     * uses the permission up.
     */
    public void discardNextSpellFreeCastPermission(GameData gameData, UUID playerId, Card card) {
        gameData.floatingEffectsOnPlayer(playerId, GrantFreeCastForNextMatchingSpellEffect.class).stream()
                .filter(fe -> predicateEvaluationService.matchesCardPredicate(card,
                        ((GrantFreeCastForNextMatchingSpellEffect) fe.effect()).predicate(), null, gameData))
                .findFirst().ifPresent(gameData::endFloatingEffect);
    }

    private record FreeCastSource(Permanent permanent, AlternativeCostForSpellsEffect effect,
                                  CardPredicate nextSpellPredicate) {
    }

    /**
     * A permanent whose {@link AlternativeCostForSpellsEffect} offers the player a zero
     * alternative cost currently applicable to {@code card}: the filter matches, any counter-based
     * mana-value cap is satisfied, and a once-each-turn source has not yet been used this turn. An
     * unlimited source (e.g. Rooftop Storm) is preferred over a once-each-turn source (As Foretold)
     * so the limited use is not spent while a free one is available. A hand-only source (Omniscience)
     * is skipped entirely when the spell is not being cast from hand. The player's emblems are
     * consulted first; permanents are then searched across every battlefield, but an opponent's
     * source only counts when it applies to all players (Aluren). None while the cast in progress
     * announced its mana cost ({@link GameData#castAnnouncesManaCost}) or a permanent's other alternative cost
     * ({@link #announcesManaPaymentAlternativeCost}) or a cost a cast from exile or a graveyard pays rather than the mana
     * cost ({@link HandAlternativeCost#isZoneManaCostId}): a free cast is an alternative cost its caster may decline, and
     * only one applies (CR 118.9a, 601.2b). A cast that names one permanent's free cast
     * ({@link HandAlternativeCost#freeCastId}) gets that one's or none. When only once-each-turn sources apply and the
     * cast names none of them, the one with the lowest mana value cap is used, which leaves the others for costlier
     * spells.
     */
    private FreeCastSource findFreeCastSource(GameData gameData, UUID playerId, Card card, Zone sourceZone) {
        if (gameData.castAnnouncesManaCost() || announcesManaPaymentAlternativeCost(gameData)
                || HandAlternativeCost.isZoneManaCostId(gameData.announcedAlternativeCostId)) {
            return null;
        }
        String announced = gameData.announcedAlternativeCostId;
        if (HandAlternativeCost.isFreeCastId(announced) && !HandAlternativeCost.FREE_CAST_ID.equals(announced)) {
            return permanentFreeCastSources(gameData, playerId, card, sourceZone).stream()
                    .filter(source -> HandAlternativeCost.freeCastId(source.permanent().getId()).equals(announced))
                    .findFirst().orElse(null);
        }
        FreeCastSource cardSelfSource = findCardSelfFreeCastSource(gameData, card, sourceZone);
        if (cardSelfSource != null) {
            return cardSelfSource;
        }

        // An unlimited permission floated on the player ("until end of turn, you may cast spells from your hand without
        // paying their mana costs") is used before a "next spell" one, which a cast would use up.
        synchronized (gameData.floatingEffects) {
            for (var floating : gameData.floatingEffects) {
                if (!playerId.equals(floating.affectedPlayerId())
                        || !(floating.effect() instanceof AlternativeCostForSpellsEffect altCost)
                        || altCost.oncePerTurn()
                        || !isApplicableZeroAlternative(gameData, playerId, card, sourceZone, altCost, null)) {
                    continue;
                }
                return new FreeCastSource(null, altCost, null);
            }
        }
        for (var floating : gameData.floatingEffectsOnPlayer(playerId, GrantFreeCastForNextMatchingSpellEffect.class)) {
            CardPredicate predicate = ((GrantFreeCastForNextMatchingSpellEffect) floating.effect()).predicate();
            if (predicateEvaluationService.matchesCardPredicate(card, predicate, null, gameData)) {
                return new FreeCastSource(null, null, predicate);
            }
        }
        FreeCastSource emblemSource = findEmblemFreeCastSource(gameData, playerId, card, sourceZone);
        if (emblemSource != null) return emblemSource;

        return permanentFreeCastSources(gameData, playerId, card, sourceZone).stream()
                .min(Comparator.comparing((FreeCastSource source) -> source.effect().oncePerTurn())
                        .thenComparingInt(source -> manaValueCap(gameData, playerId, source.permanent(),
                                source.effect())))
                .orElse(null);
    }

    /** Every permanent whose {0} alternative cost {@code card} can be cast for now, in battlefield order. */
    private List<FreeCastSource> permanentFreeCastSources(GameData gameData, UUID playerId, Card card,
                                                          Zone sourceZone) {
        List<FreeCastSource> sources = new ArrayList<>();
        for (GameQueryService.ActiveStaticEffect<AlternativeCostForSpellsEffect> active
                : gameQueryService.activeStaticEffects(gameData, AlternativeCostForSpellsEffect.class)) {
            Permanent perm = active.source();
            AlternativeCostForSpellsEffect altCost = active.effect();
            if (!altCost.appliesToSpellItself()
                    && (altCost.appliesToAllPlayers() || active.controllerId().equals(playerId))
                    && isApplicableZeroAlternative(gameData, playerId, card, sourceZone, altCost, perm)
                    && !(altCost.oncePerTurn() && gameData.turnRecords.freeCastPermissionsUsed.contains(perm.getId()))) {
                sources.add(new FreeCastSource(perm, altCost, null));
            }
        }
        return sources;
    }

    /**
     * The permanents whose once-each-turn free cast {@code card} could use, when several do and nothing gives it an
     * unlimited one: the caster chooses which permission the cast uses up (CR 601.2b, 118.9a). Empty when there is
     * nothing to choose.
     */
    public List<Permanent> freeCastSourceChoices(GameData gameData, UUID playerId, Card card, Zone sourceZone) {
        FreeCastSource applied = findFreeCastSource(gameData, playerId, card, sourceZone);
        if (applied == null || applied.permanent() == null || !applied.effect().oncePerTurn()) {
            return List.of();
        }
        List<Permanent> sources = permanentFreeCastSources(gameData, playerId, card, sourceZone).stream()
                .map(FreeCastSource::permanent).distinct().toList();
        return sources.size() > 1 ? sources : List.of();
    }

    private FreeCastSource findCardSelfFreeCastSource(GameData gameData, Card card, Zone sourceZone) {
        for (CardEffect effect : card.getStaticEffects()) {
            if (!(effect instanceof AlternativeCostForSpellsEffect altCost)
                    || !altCost.appliesToSpellItself()
                    || altCost.oncePerTurn()
                    || altCost.manaValueCapCounter() != null
                    || altCost.manaValueCapAmount() != null
                    || altCost.nonManaCost() != null
                    || altCost.controllerTurnOnly()
                    || (altCost.allowedZones() != null && !altCost.allowedZones().contains(sourceZone))
                    || new ManaCost(altCost.manaCostFor(gameData.manaValueOf(card))).getManaValue() != 0
                    || !predicateEvaluationService.matchesCardPredicate(card, altCost.filter(), null, gameData)) {
                continue;
            }
            return new FreeCastSource(null, altCost, null);
        }
        return null;
    }

    private boolean isApplicableZeroAlternative(GameData gameData, UUID playerId, Card card, Zone sourceZone,
                                                AlternativeCostForSpellsEffect altCost, Permanent sourcePermanent) {
        if ((!altCost.controllerTurnOnly() || playerId.equals(gameData.activePlayerId))
                && (!altCost.firstSpellOfCasterTurnOnly() || gameData.getSpellsCastThisTurn(playerId).isEmpty())
                && altCost.nonManaCost() == null
                && new ManaCost(altCost.manaCostFor(gameData.manaValueOf(card))).getManaValue() == 0
                && (sourceZone == Zone.HAND || !altCost.fromHandOnly())
                && (altCost.allowedZones() == null || altCost.allowedZones().contains(sourceZone))
                && matchesAlternativeCostPredicate(gameData, playerId, card, altCost.filter())) {
            if (altCost.manaValueCapCounter() == null && altCost.manaValueCapAmount() == null) {
                return true;
            }
            return sourcePermanent != null && manaValueCapSatisfied(gameData, playerId, sourcePermanent, card, altCost);
        }
        return false;
    }

    private boolean matchesAlternativeCostPredicate(GameData gameData, UUID playerId, Card card,
                                                    CardPredicate predicate) {
        return predicateEvaluationService.matchesCardPredicate(card, predicate, null, gameData, playerId);
    }

    /**
     * The emblem counterpart of {@link #findFreeCastSource}: an emblem the player has whose
     * {@link AlternativeCostForSpellsEffect} offers a zero alternative cost for {@code card}
     * ("You may cast spells from your hand without paying their mana costs." — Tamiyo, Field
     * Researcher's −7). An emblem is not a permanent, so it carries no counters and cannot be
     * "used this turn"; the counter-capped and once-each-turn variants are therefore skipped rather
     * than silently treated as unlimited. The returned source has a null permanent — every caller
     * only consults {@code effect()}, and {@code consumeFreeCastFromBattlefield} touches the
     * permanent only on the once-each-turn path this can never take.
     */
    private FreeCastSource findEmblemFreeCastSource(GameData gameData, UUID playerId, Card card, Zone sourceZone) {
        for (Emblem emblem : List.copyOf(gameData.emblems)) {
            if (!playerId.equals(emblem.controllerId())) continue;
            for (CardEffect effect : emblem.staticEffects()) {
                if (effect instanceof AlternativeCostForSpellsEffect altCost
                        && altCost.manaValueCapCounter() == null
                        && altCost.manaValueCapAmount() == null
                        && !altCost.oncePerTurn()
                        && (!altCost.controllerTurnOnly() || playerId.equals(gameData.activePlayerId))
                        && altCost.nonManaCost() == null
                        && new ManaCost(altCost.manaCostFor(gameData.manaValueOf(card))).getManaValue() == 0
                        && (sourceZone == Zone.HAND || !altCost.fromHandOnly())
                        && (altCost.allowedZones() == null || altCost.allowedZones().contains(sourceZone))
                        && matchesAlternativeCostPredicate(gameData, playerId, card, altCost.filter())) {
                    return new FreeCastSource(null, altCost, null);
                }
            }
        }
        return null;
    }

    private boolean manaValueCapSatisfied(GameData gameData, UUID playerId, Permanent perm, Card card,
                                          AlternativeCostForSpellsEffect altCost) {
        return gameData.manaValueOf(card) <= manaValueCap(gameData, playerId, perm, altCost);
    }

    /** The greatest mana value {@code altCost} of {@code perm} admits, {@link Integer#MAX_VALUE} when it has no limit. */
    private int manaValueCap(GameData gameData, UUID playerId, Permanent perm,
                             AlternativeCostForSpellsEffect altCost) {
        if (altCost.manaValueCapAmount() != null) {
            return amountEvaluationService.evaluate(gameData, altCost.manaValueCapAmount(),
                    new AmountContext(playerId, perm, null, 0, 0));
        }
        return altCost.manaValueCapCounter() == null ? Integer.MAX_VALUE
                : perm.getCounterCount(altCost.manaValueCapCounter());
    }

    /**
     * Returns true if any permanent the player controls provides a non-zero alternative mana cost
     * for the given card AND the player's mana pool can pay that alternative cost (plus any modifiers).
     */
    public boolean canAffordAlternativeCostFromBattlefield(GameData gameData, UUID playerId, Card card, ManaPool pool, int additionalCost) {
        return canAffordAlternativeCostFromBattlefield(gameData, playerId, card, pool, additionalCost, Zone.HAND);
    }

    public boolean canAffordAlternativeCostFromBattlefield(GameData gameData, UUID playerId, Card card,
                                                            ManaPool pool, int additionalCost, Zone sourceZone) {
        return findAffordableAlternativeCostSelection(gameData, playerId, card, pool, additionalCost,
                sourceZone) != null;
    }

    /**
     * Returns the mana cost string of an affordable non-zero alternative cost from the battlefield,
     * or null if none exists or none is affordable.
     */
    public String findAffordableAlternativeCostFromBattlefield(GameData gameData, UUID playerId, Card card, ManaPool pool, int additionalCost) {
        return findAffordableAlternativeCostFromBattlefield(gameData, playerId, card, pool, additionalCost, Zone.HAND);
    }

    public String findAffordableAlternativeCostFromBattlefield(GameData gameData, UUID playerId, Card card,
                                                                ManaPool pool, int additionalCost, Zone sourceZone) {
        AlternativeCostSelection selection = findAffordableAlternativeCostSelection(
                gameData, playerId, card, pool, additionalCost, sourceZone);
        return selection == null ? null : selection.manaCost();
    }

    /**
     * The alternative cost a permanent, a plane or a "next spell" permission offers {@code card} that {@code pool}
     * can pay (Jodah's mana, life equal to the spell's mana value, energy): whether a card whose mana cost can't be
     * paid is playable all the same. A cast pays one only when it names it (CR 118.9a, 601.2b,
     * {@link #namedAlternativeCostSelection}). Null when none can be paid, or while the cast in progress announced its
     * mana cost ({@link GameData#castAnnouncesManaCost}).
     */
    public AlternativeCostSelection findAffordableAlternativeCostSelection(GameData gameData, UUID playerId,
                                                                            Card card, ManaPool pool,
                                                                            int additionalCost, Zone sourceZone) {
        return findAffordableAlternativeCostSelection(gameData, playerId, card, pool, paid -> additionalCost,
                sourceZone);
    }

    /**
     * {@link #findAffordableAlternativeCostSelection(GameData, UUID, Card, ManaPool, int, Zone)} with the generic mana
     * each cost adds priced by {@code additionalCostFor} from the {@link AlternativeCostSelection#paidManaCost} it
     * pays, such as {@link #getTotalCostChange}, whose minimum total cost judges that cost (CR 601.2f).
     */
    public AlternativeCostSelection findAffordableAlternativeCostSelection(GameData gameData, UUID playerId,
                                                                            Card card, ManaPool pool,
                                                                            ToIntFunction<String> additionalCostFor,
                                                                            Zone sourceZone) {
        if (gameData.castAnnouncesManaCost()) {
            return null;
        }
        if (sourceZone == null) sourceZone = Zone.HAND;
        if (gameData.hasNextSpellPayLifeEqualToManaValue(playerId)
                && canPayLifeEqualToManaValue(gameData, playerId, card)
                && canPayWithoutOwnMana(gameData, playerId, card, pool, sourceZone, additionalCostFor)) {
            return new AlternativeCostSelection(null, false,
                    new PayLifeEqualToSpellManaValueCost(), null, false);
        }
        for (GameQueryService.ActiveStaticEffect<AlternativeCostForSpellsEffect> active
                : gameQueryService.activeStaticEffects(gameData, playerId, AlternativeCostForSpellsEffect.class)) {
            AlternativeCostSelection selection = affordableSelection(gameData, playerId, card, pool,
                    additionalCostFor, sourceZone, active.source(), active.effect());
            if (selection != null) {
                return selection;
            }
        }
        return null;
    }

    /**
     * The alternative cost the cast in progress names ({@link GameData#announcedAlternativeCostId}) when it is a
     * permanent's or a "next spell" permission's ({@link HandAlternativeCost#paidAsManaPayment}), if {@code pool} can
     * pay it with {@code additionalCost} more generic mana; null when the cast names another one or none, or can't pay
     * the one it names. A cast pays only the alternative cost it names (CR 601.2b, 118.9a).
     */
    public AlternativeCostSelection namedAlternativeCostSelection(GameData gameData, UUID playerId, Card card,
                                                                  ManaPool pool, int additionalCost,
                                                                  Zone sourceZone) {
        return namedAlternativeCostSelection(gameData, playerId, card, pool, paid -> additionalCost, sourceZone);
    }

    /**
     * {@link #namedAlternativeCostSelection(GameData, UUID, Card, ManaPool, int, Zone)} with the generic mana the named
     * cost adds priced by {@code additionalCostFor} from the {@link AlternativeCostSelection#paidManaCost} it pays.
     * With a null {@code pool} its mana isn't checked: creatures or artifacts tapped for convoke or improvise pay a part
     * of it (CR 702.51a), so its payment checks it.
     */
    public AlternativeCostSelection namedAlternativeCostSelection(GameData gameData, UUID playerId, Card card,
                                                                  ManaPool pool,
                                                                  ToIntFunction<String> additionalCostFor,
                                                                  Zone sourceZone) {
        return alternativeCostSelection(gameData, playerId, card, pool, additionalCostFor, sourceZone,
                gameData.announcedAlternativeCostId);
    }

    /**
     * The alternative cost {@code announced} names when it is a permanent's or a "next spell" permission's
     * ({@link HandAlternativeCost#paidAsManaPayment}), if {@code pool} can pay it with the generic mana
     * {@code additionalCostFor} prices for the {@link AlternativeCostSelection#paidManaCost} it pays; null when it names
     * another one or none, or that one can't be paid.
     */
    public AlternativeCostSelection alternativeCostSelection(GameData gameData, UUID playerId, Card card,
                                                             ManaPool pool, ToIntFunction<String> additionalCostFor,
                                                             Zone sourceZone, String announced) {
        if (announced == null) {
            return null;
        }
        if (sourceZone == null) sourceZone = Zone.HAND;
        if (HandAlternativeCost.Source.NEXT_SPELL_LIFE.id().equals(announced)) {
            return gameData.hasNextSpellPayLifeEqualToManaValue(playerId)
                    && canPayLifeEqualToManaValue(gameData, playerId, card)
                    && canPayWithoutOwnMana(gameData, playerId, card, pool, sourceZone, additionalCostFor)
                    ? new AlternativeCostSelection(null, false, new PayLifeEqualToSpellManaValueCost(), null, false)
                    : null;
        }
        // The permission to cast the top card of a library or a card in exile that offers it is checked as the cast
        // begins, and only such a cast offers it, or an effect that casts the card from a hand for that life.
        if (HandAlternativeCost.Source.PERMISSION_LIFE.id().equals(announced)) {
            com.github.laxika.magicalvibes.model.CastSource source = gameData.castSourceOf(playerId);
            return (sourceZone != Zone.HAND || source != null && source.resolution() != null
                    && source.resolution().paysLifeEqualToManaValue())
                    && canPayLifeEqualToManaValue(gameData, playerId, card)
                    && canPayWithoutOwnMana(gameData, playerId, card, pool, sourceZone, additionalCostFor)
                    ? new AlternativeCostSelection(null, false, new PayLifeEqualToSpellManaValueCost(), null, false)
                    : null;
        }
        UUID sourcePermanentId = HandAlternativeCost.permanentIdOf(announced);
        if (sourcePermanentId == null) {
            return null;
        }
        for (GameQueryService.ActiveStaticEffect<AlternativeCostForSpellsEffect> active
                : gameQueryService.activeStaticEffects(gameData, playerId, AlternativeCostForSpellsEffect.class)) {
            if (active.source().getId().equals(sourcePermanentId)) {
                AlternativeCostSelection selection = affordableSelection(gameData, playerId, card, pool,
                        additionalCostFor, sourceZone, active.source(), active.effect());
                if (selection != null) {
                    return selection;
                }
            }
        }
        return null;
    }

    /**
     * The alternative costs {@code playerId} could pay rather than {@code card}'s mana cost through its mana payment as
     * an effect casts it from {@code sourceZone} while it resolves ({@link GameQueryService#manaPaymentAlternativeCosts}):
     * those {@code pool}, the mana the caster has and could make, pays with the spell's cost changes (CR 601.2f, 118.9d),
     * life and energy those that the caster has. The cast's caster names one or the mana cost (CR 601.2b, 118.9a).
     */
    public List<HandAlternativeCost> payableManaPaymentAlternativeCosts(GameData gameData, UUID playerId, Card card,
                                                                        Zone sourceZone, ManaPool pool) {
        ToIntFunction<String> additionalCostFor = paidManaCost -> getTotalCostChange(gameData, playerId, card, 0,
                sourceZone, paidManaCost, 0);
        return gameQueryService.manaPaymentAlternativeCosts(gameData, playerId, card, sourceZone).stream()
                .filter(cost -> alternativeCostSelection(gameData, playerId, card, pool, additionalCostFor,
                        sourceZone, cost.id()) != null)
                .toList();
    }

    /**
     * The mana the alternative cost with id {@code alternativeCostId} pays rather than {@code card}'s mana cost, cast
     * from {@code sourceZone} ({@link GameQueryService#manaPaymentAlternativeCosts},
     * {@link GameQueryService#handAlternativeCosts}): its mana, or "" for one without mana, such as life or energy, or
     * for a free cast ({@link HandAlternativeCost#isFreeCastId}); null when no such cost applies.
     */
    public String alternativeManaCost(GameData gameData, UUID playerId, Card card, Zone sourceZone,
                                                 String alternativeCostId) {
        if (HandAlternativeCost.isFreeCastId(alternativeCostId)) {
            return "";
        }
        return Stream.concat(gameQueryService.manaPaymentAlternativeCosts(gameData, playerId, card, sourceZone).stream(),
                        gameQueryService.handAlternativeCosts(gameData, playerId, card, null, sourceZone).stream())
                .filter(cost -> cost.id().equals(alternativeCostId))
                .findFirst().map(CastingCostService::manaOf).orElse(null);
    }

    /** The mana {@code cost} pays, "" for one without mana. */
    public static String manaOf(HandAlternativeCost cost) {
        return cost.cast() == null ? ""
                : cost.cast().getCost(ManaCastingCost.class).map(ManaCastingCost::manaCost).orElse("");
    }

    /** Whether the cast in progress names a permanent's or a permission's alternative cost paid with its mana payment. */
    public static boolean announcesManaPaymentAlternativeCost(GameData gameData) {
        String announced = gameData.announcedAlternativeCostId;
        return announced != null && (HandAlternativeCost.Source.NEXT_SPELL_LIFE.id().equals(announced)
                || HandAlternativeCost.Source.PERMISSION_LIFE.id().equals(announced)
                || HandAlternativeCost.permanentIdOf(announced) != null);
    }

    /** Whether {@code playerId} can pay life equal to {@code card}'s mana value (CR 119.4, 119.4b). */
    public boolean canPayLifeEqualToManaValue(GameData gameData, UUID playerId, Card card) {
        return gameQueryService.canPayLifeForCosts(gameData, playerId, gameData.manaValueOf(card));
    }

    /**
     * The alternative cost {@code altCost} of {@code perm} offers {@code card} cast from {@code sourceZone}, if
     * {@code pool} can pay it with the generic mana {@code additionalCostFor} prices for its mana ("" for life or
     * energy); null otherwise. A zero mana cost is a free cast, never this.
     */
    private AlternativeCostSelection affordableSelection(GameData gameData, UUID playerId, Card card, ManaPool pool,
                                                         ToIntFunction<String> additionalCostFor, Zone sourceZone,
                                                         Permanent perm, AlternativeCostForSpellsEffect altCost) {
        if ((sourceZone != Zone.HAND && altCost.fromHandOnly())
                || (altCost.allowedZones() != null && !altCost.allowedZones().contains(sourceZone))
                || (altCost.controllerTurnOnly() && !playerId.equals(gameData.activePlayerId))
                || (altCost.oncePerTurn() && gameData.turnRecords.freeCastPermissionsUsed.contains(perm.getId()))
                || !manaValueCapSatisfied(gameData, playerId, perm, card, altCost)
                || !matchesAlternativeCostPredicate(gameData, playerId, card, altCost.filter())) {
            return null;
        }
        if (altCost.nonManaCost() instanceof AlternativeSpellCost alternativeSpellCost
                && alternativeSpellCost.kind() == AlternativeSpellCost.Kind.PAY_LIFE_EQUAL_TO_SPELL_MANA_VALUE
                && canPayLifeEqualToManaValue(gameData, playerId, card)
                && canPayWithoutOwnMana(gameData, playerId, card, pool, sourceZone, additionalCostFor)) {
            return new AlternativeCostSelection(null, altCost.castsWithWarp(),
                    altCost.nonManaCost(), perm.getId(), altCost.oncePerTurn());
        }
        if (altCost.nonManaCost() instanceof AlternativeSpellCost alternativeSpellCost
                && alternativeSpellCost.kind() == AlternativeSpellCost.Kind.PAY_ENERGY
                && gameData.playerEnergyCounters.getOrDefault(playerId, 0) >= alternativeSpellCost.fixedAmount()
                && canPayWithoutOwnMana(gameData, playerId, card, pool, sourceZone, additionalCostFor)) {
            return new AlternativeCostSelection(null, altCost.castsWithWarp(),
                    altCost.nonManaCost(), perm.getId(), altCost.oncePerTurn());
        }
        if (altCost.nonManaCost() == null) {
            String alternativeCostString = altCost.manaCostFor(gameData.manaValueOf(card));
            ManaCost alternativeManaCost = applyColoredManaCostReductions(
                    gameData, playerId, card, new ManaCost(alternativeCostString));
            if (alternativeManaCost.getManaValue() > 0 && (pool == null || canPayTotalMana(gameData, playerId, card,
                    alternativeManaCost, additionalCostFor.applyAsInt(alternativeCostString), pool, sourceZone))) {
                return new AlternativeCostSelection(alternativeCostString, altCost.castsWithWarp(),
                        null, perm.getId(), altCost.oncePerTurn());
            }
        }
        return null;
    }

    /** {@code playerId}'s payment from {@code pool} for the spell {@code spell}. */
    private ManaSpendContext spellContext(GameData gameData, UUID playerId, ManaPool pool, ManaPaidFor.Spell spell) {
        return ManaSpendRules.contextFor(manaSpendRules, gameData, playerId, pool, spell);
    }

    /**
     * The mana of the total cost of {@code card} cast for a cost without mana of its own (a cast without paying its mana
     * cost, life, a discard), but its generic changes ({@link #getTotalCostChange} with ""): {@code additionalManaCost},
     * the mana of its additional costs ("" for none), with the colored cost changes that affect the spell (CR 118.9d,
     * 601.2f): Alabaster Leech's {W}.
     */
    public ManaCost costWithoutOwnMana(GameData gameData, UUID playerId, Card card, String additionalManaCost) {
        return applyColoredManaCostReductions(gameData, playerId, card, new ManaCost("{0}" + additionalManaCost));
    }

    /**
     * Whether {@code pool} pays the total cost of {@code card}, cast from {@code sourceZone} for a cost without mana of
     * its own: every cost increase, less the reductions, {@code changeOutsideModifiers} included as in
     * {@link #getTotalCostChange} (CR 118.9d, 601.2f).
     */
    public boolean canPayWithoutOwnMana(GameData gameData, UUID playerId, Card card, ManaPool pool, Zone sourceZone,
                                        int changeOutsideModifiers) {
        return canPayTotalMana(gameData, playerId, card, costWithoutOwnMana(gameData, playerId, card, ""),
                getTotalCostChange(gameData, playerId, card, 0, sourceZone, "", changeOutsideModifiers), pool, sourceZone);
    }

    private boolean canPayWithoutOwnMana(GameData gameData, UUID playerId, Card card, ManaPool pool, Zone sourceZone,
                                         ToIntFunction<String> additionalCostFor) {
        return pool == null || canPayTotalMana(gameData, playerId, card,
                costWithoutOwnMana(gameData, playerId, card, ""), additionalCostFor.applyAsInt(""), pool, sourceZone);
    }

    /**
     * The costs {@code cost} comes to within the life {@code playerId} can pay for its Phyrexian mana symbols (CR 107.4f):
     * none of it while they can't pay life for a cost (CR 119.8), and else no more than they have (CR 119.4). The cost
     * is payable when one of them is ({@link ManaCost#withPhyrexianLifeAtMost}); a {@code null} cost has none.
     */
    public List<ManaCost> withinPayableLife(GameData gameData, UUID playerId, ManaCost cost) {
        if (cost == null || !cost.hasPhyrexianMana()) {
            return cost == null ? List.of() : List.of(cost);
        }
        return cost.withPhyrexianLifeAtMost(gameQueryService.canPayLifeForCosts(gameData, playerId)
                ? gameData.getLife(playerId) : 0);
    }

    /**
     * Whether {@code pool} pays the mana of {@code spell}'s total cost, {@code cost} with {@code additionalCost} more
     * generic mana, whatever cost it is cast for from {@code sourceZone}, with all that may pay a part of it: mana of any
     * type, life for black mana (K'rrik), cards exiled for delve (CR 702.66a), creatures tapped for convoke (CR 702.51a)
     * and artifacts for improvise.
     */
    public boolean canPayTotalMana(GameData gameData, UUID playerId, Card spell, ManaCost cost, int additionalCost,
                                   ManaPool pool, Zone sourceZone) {
        return canPayTotalMana(gameData, playerId, spell, cost, additionalCost, pool,
                spellContext(gameData, playerId, pool, new ManaPaidFor.Spell(spell)
                        .withCast(ManaSpendRules.castFacts(gameData, playerId, sourceZone))), sourceZone);
    }

    /** {@link #canPayTotalMana(GameData, UUID, Card, ManaCost, int, ManaPool, Zone)} spending mana as {@code context} says. */
    private boolean canPayTotalMana(GameData gameData, UUID playerId, Card spell, ManaCost cost, int additionalCost,
                                    ManaPool pool, ManaSpendContext context, Zone sourceZone) {
        int afterDelve = additionalCost - maximumDelveReduction(gameData, playerId, spell, cost, additionalCost);
        List<ManaCost> costs = withinPayableLife(gameData, playerId, cost);
        if (spell.isRequiresCreatureMana()) {
            return costs.stream().anyMatch(each -> each.canPayCreatureOnly(pool, context, afterDelve));
        }
        if (spell.isRequiresBasicLandMana()) {
            return costs.stream().anyMatch(each -> each.canPayBasicLandOnly(pool, context, 0, afterDelve));
        }
        ManaPool payingPool = spell.isRequiresNoMana() ? new ManaPool() : pool;
        if (costs.stream().anyMatch(each -> each.canPay(payingPool, context, 0, afterDelve))
                || castingPermissionService.canSpendAnyManaTypeToCast(gameData, playerId, spell)
                && costs.stream().anyMatch(each -> each.canPayAsGeneric(payingPool, 0, afterDelve))) {
            return true;
        }
        List<ManaCost> payableCosts = gameQueryService.canPayBlackManaWithLife(gameData, playerId)
                ? withinPayableLife(gameData, playerId, cost.withBlackManaAsPhyrexian()) : costs;
        if (payableCosts.stream().anyMatch(each -> each.canPay(payingPool, context, 0, afterDelve))) {
            return true;
        }
        List<Set<ManaColor>> helpers = new ArrayList<>();
        List<Permanent> battlefield = gameData.playerBattlefields.getOrDefault(playerId, List.of());
        if (hasCastKeyword(gameData, playerId, spell, Keyword.CONVOKE, sourceZone)) {
            helpers.addAll(convokeColors(gameData, battlefield));
        } else if (hasCastKeyword(gameData, playerId, spell, Keyword.IMPROVISE, sourceZone)) {
            battlefield.stream().filter(permanent -> gameQueryService.isArtifact(gameData, permanent)
                            && !permanent.isTapped() && !gameQueryService.cantBeChosen(gameData, permanent))
                    .forEach(artifact -> helpers.add(Set.of()));
        }
        return !helpers.isEmpty()
                && payableCosts.stream().anyMatch(each ->
                ConvokePaymentSupport.choose(each, payingPool, context, afterDelve, helpers) != null);
    }

    /** Whether {@code playerId}'s cast of {@code spell} from {@code sourceZone} has {@code keyword}, its own or granted. */
    public boolean hasCastKeyword(GameData gameData, UUID playerId, Card spell, Keyword keyword, Zone sourceZone) {
        return spell.getKeywords().contains(keyword)
                || gameQueryService.hasSpellCastingAbilityGrant(gameData, playerId, spell, keyword, sourceZone);
    }

    /**
     * The colors each creature on {@code battlefield} that could be tapped for convoke could pay (CR 702.51a): every
     * untapped creature that may be tapped now and chosen, each with its colors (none pays only generic mana).
     */
    public List<Set<ManaColor>> convokeColors(GameData gameData, List<Permanent> battlefield) {
        List<Set<ManaColor>> convokeColors = new ArrayList<>();
        if (battlefield == null) {
            return convokeColors;
        }
        for (Permanent perm : battlefield) {
            if (gameQueryService.isCreature(gameData, perm) && !perm.isTapped()
                    && !perm.isTapRestrictedUnlessAttacking()
                    && !gameQueryService.cantBeChosen(gameData, perm)) {
                convokeColors.add(gameQueryService.getEffectiveColors(gameData, perm).stream()
                        .map(color -> ManaColor.fromCode(color.getCode()))
                        .filter(java.util.Objects::nonNull).collect(java.util.stream.Collectors.toSet()));
            }
        }
        return convokeColors;
    }

    /** Records use of a once-per-turn non-free alternative cost after its payment succeeds. */
    public void consumeAlternativeCost(AlternativeCostSelection selection, GameData gameData) {
        if (selection != null && selection.oncePerTurn() && selection.sourcePermanentId() != null) {
            gameData.turnRecords.freeCastPermissionsUsed.add(selection.sourcePermanentId());
        }
    }

    /**
     * Whether {@code playerId} can cast {@code card} from {@code sourceZone} for the web-slinging a permanent of theirs gives it
     * ({@link GameQueryService#findGrantedWebSlingingAlternateCast}): a tapped creature to return, and the grant's
     * mana with the spell's cost increases and reductions and {@code additionalGenericCost} more paid from
     * {@code pool}, as they apply to an alternative cost too (CR 601.2f, 118.9d).
     */
    public boolean canPayGrantedWebSlingingCost(GameData gameData, UUID playerId, Card card, ManaPool pool,
                                                int additionalGenericCost, Zone sourceZone) {
        return gameQueryService.findGrantedWebSlingingAlternateCast(gameData, playerId, card)
                .map(cast -> canPayHandAlternativeCost(gameData, playerId, card,
                        HandAlternativeCost.granted(HandAlternativeCost.Source.GRANTED_WEB_SLINGING, cast),
                        additionalGenericCost, pool, sourceZone))
                .orElse(false);
    }

    /**
     * Returns the collect-evidence alternative cost offered by a permanent the player controls,
     * or {@code null} when no matching source is currently on the battlefield.
     */
    public CollectEvidenceCost findCollectEvidenceAlternativeCostFromBattlefield(
            GameData gameData, UUID playerId, Card card) {
        return gameQueryService.findCollectEvidenceAlternativeCost(gameData, playerId, card).orElse(null);
    }

    public boolean canPayCollectEvidenceAlternativeCost(GameData gameData, UUID playerId, Card card) {
        CollectEvidenceCost cost = findCollectEvidenceAlternativeCostFromBattlefield(gameData, playerId, card);
        if (cost == null) return false;
        return gameData.playerGraveyards.getOrDefault(playerId, List.of()).stream()
                .mapToInt(gameData::manaValueOf)
                .sum() >= cost.minimumManaValue();
    }

    public boolean canPayCollectEvidenceCost(GameData gameData, UUID playerId, Card card) {
        int graveyardManaValue = gameData.playerGraveyards.getOrDefault(playerId, List.of()).stream()
                .mapToInt(gameData::manaValueOf)
                .sum();
        return card.getCastingCosts().stream()
                .filter(CollectEvidenceCost.class::isInstance)
                .map(CollectEvidenceCost.class::cast)
                .anyMatch(cost -> graveyardManaValue >= cost.minimumManaValue());
    }

    /** Resolves a collect-evidence threshold that depends on the spell's announced targets. */
    public int resolveCollectEvidenceMinimumManaValue(GameData gameData, CollectEvidenceCost cost,
                                                      UUID targetId, List<UUID> targetIds) {
        return additionalSpellCostService.resolveCollectEvidenceMinimumManaValue(
                gameData, cost, targetId, targetIds);
    }

    /**
     * Returns true if one of the card's alternative costs from hand ({@link GameQueryService#handAlternativeCosts}:
     * printed, perpetual or granted by a permanent, e.g. Demon of Death's Gate's) can be paid in full (life,
     * sacrifices, taps, mana), or, when it has none, its Adventure or bestow cost can.
     */
    public boolean canPayAlternateHandCast(GameData gameData, UUID playerId, Card card) {
        return canPayAlternateHandCast(gameData, playerId, card, gameData.playerManaPools.get(playerId),
                gameData.castingSourceZone(playerId));
    }

    /**
     * {@link #canPayAlternateHandCast(GameData, UUID, Card)} paying the mana from {@code pool} instead of the caster's
     * mana pool, such as a pool that also holds the mana the caster's untapped sources make, with the cost changes of a
     * cast from {@code sourceZone}.
     */
    public boolean canPayAlternateHandCast(GameData gameData, UUID playerId, Card card, ManaPool pool,
                                           Zone sourceZone) {
        if (gameQueryService.handAlternativeCosts(gameData, playerId, card, null, sourceZone).stream()
                .anyMatch(cost -> canPayHandAlternativeCost(gameData, playerId, card, cost, 0, pool, sourceZone))) {
            return true;
        }
        var adventureCast = card.getCastingOption(AdventureCast.class);
        if (adventureCast.isPresent()) {
            Card adventureFace = card.getBackFaceCard() != null ? card.getBackFaceCard() : card;
            return adventureCast.get().getCost(ManaCastingCost.class)
                    .map(cost -> {
                        ManaCost adventureCost = applyColoredManaCostReductions(gameData, playerId, adventureFace,
                                new ManaCost(cost.manaCost()));
                        int modifier = getCastCostModifier(gameData, playerId, adventureFace, 0, sourceZone);
                        ManaSpendContext context = spellContext(gameData, playerId, pool,
                                new ManaPaidFor.Spell(adventureFace)
                                        .withCast(ManaSpendRules.castFacts(gameData, playerId, sourceZone)));
                        return withinPayableLife(gameData, playerId, adventureCost).stream()
                                .anyMatch(payable -> payable.canPay(pool, context, modifier));
                    })
                    .orElse(false);
        }
        return false;
    }

    /**
     * Whether {@code playerId} can pay {@code card}'s bestow cost with its cost modifiers and {@code additionalGenericCost}
     * more generic mana (negative: less), such as the change a chosen target's {@link ModifyCostForTargetingEffect}
     * modifiers make (CR 118.9d). False when the card has no bestow cost.
     */
    public boolean canPayBestowCost(GameData gameData, UUID playerId, Card card, int additionalGenericCost) {
        return canPayBestowCost(gameData, playerId, card, additionalGenericCost, gameData.playerManaPools.get(playerId),
                gameData.castingSourceZone(playerId));
    }

    /**
     * {@link #canPayBestowCost(GameData, UUID, Card, int)} paying the mana from {@code pool}. The cost changes are
     * those of a cast from {@code sourceZone}, judged by the bestowed spell, an Aura enchantment spell rather than a creature spell (CR 702.103b).
     */
    public boolean canPayBestowCost(GameData gameData, UUID playerId, Card card, int additionalGenericCost,
                                    ManaPool pool, Zone sourceZone) {
        return card.getCastingOption(BestowCast.class)
                .flatMap(bestowCast -> bestowCast.getCost(ManaCastingCost.class))
                .map(cost -> {
                    Card auraSpell = BestowCast.auraSpellCopy(card);
                    ManaCost bestowCost = applyColoredManaCostReductions(gameData, playerId, auraSpell,
                            new ManaCost(cost.manaCost()));
                    return canPayTotalMana(gameData, playerId, auraSpell, bestowCost, getTotalCostChange(gameData,
                            playerId, auraSpell, 0, sourceZone, cost.manaCost(), additionalGenericCost), pool, sourceZone);
                })
                .orElse(false);
    }

    /**
     * Whether {@code playerId} can pay {@code cost}, one of {@code card}'s alternative costs from hand, in full: its
     * availability (prowl's combat damage, a condition such as freerunning's, sneak's step) and each of its parts.
     */
    public boolean canPayHandAlternativeCost(GameData gameData, UUID playerId, Card card, HandAlternativeCost cost) {
        return canPayHandAlternativeCost(gameData, playerId, card, cost, 0);
    }

    /**
     * Whether {@code playerId} can pay {@code cost} with {@code additionalGenericCost} more generic mana (negative:
     * less), such as the change a chosen target's {@link ModifyCostForTargetingEffect} modifiers make, which applies
     * to an alternative cost too (CR 118.9d).
     */
    public boolean canPayHandAlternativeCost(GameData gameData, UUID playerId, Card card, HandAlternativeCost cost,
                                             int additionalGenericCost) {
        return canPayHandAlternativeCost(gameData, playerId, card, cost, additionalGenericCost,
                gameData.playerManaPools.get(playerId), gameData.castingSourceZone(playerId));
    }

    /**
     * Whether {@code cost}'s mana, with {@code additionalGenericCost} more generic mana, can be paid from {@code pool}
     * instead of the caster's mana pool, such as a pool that also holds the mana the caster's untapped sources make, with
     * the cost changes of a cast from {@code sourceZone}.
     */
    public boolean canPayHandAlternativeCost(GameData gameData, UUID playerId, Card card, HandAlternativeCost cost,
                                             int additionalGenericCost, ManaPool pool, Zone sourceZone) {
        return switch (cost.source()) {
            case BESTOW -> canPayBestowCost(gameData, playerId, card, additionalGenericCost, pool, sourceZone);
            case GRANTED_COLLECT_EVIDENCE -> gameData.playerGraveyards.getOrDefault(playerId, List.of()).stream()
                    .mapToInt(gameData::manaValueOf).sum() >= cost.collectEvidenceAmount()
                    && canPayWithoutOwnMana(gameData, playerId, card, pool, sourceZone, additionalGenericCost);
            case NEXT_SPELL_LIFE -> gameData.hasNextSpellPayLifeEqualToManaValue(playerId)
                    && canPayLifeEqualToManaValue(gameData, playerId, card)
                    && canPayWithoutOwnMana(gameData, playerId, card, pool, sourceZone, additionalGenericCost);
            case PERMISSION_LIFE -> canPayLifeEqualToManaValue(gameData, playerId, card)
                    && canPayWithoutOwnMana(gameData, playerId, card, pool, Zone.LIBRARY, additionalGenericCost);
            case GRANTED_BY_PERMANENT -> gameQueryService.activeStaticEffects(gameData, playerId,
                            AlternativeCostForSpellsEffect.class).stream()
                    .filter(active -> active.source().getId().equals(cost.sourcePermanentId()))
                    .anyMatch(active -> affordableSelection(gameData, playerId, card, pool,
                            paid -> getTotalCostChange(gameData, playerId, card, 0, sourceZone, paid,
                                    additionalGenericCost), sourceZone, active.source(), active.effect()) != null);
            default -> canPayAlternateHandCast(gameData, playerId, card, cost.cast(), cost.isPrinted(),
                    additionalGenericCost, pool, sourceZone);
        };
    }

    /**
     * The generic mana a hand alternative cost without a mana component pays (CR 118.9d, 601.2f): every cost increase
     * and reduction of the spell, a minimum total cost (Trinisphere) judging the alternative cost as {0}, and
     * {@code additionalGenericCost} more (a chosen target's tax or reduction). Zero or less pays nothing. Whatever
     * the cost is made of (exiled or discarded cards, returned or sacrificed permanents, life), the same total.
     */
    public int handAlternativeCostWithoutManaIncrease(GameData gameData, UUID playerId, Card card,
                                                      int xValue, Zone sourceZone,
                                                      int additionalGenericCost) {
        return getTotalCostChange(gameData, playerId, card, xValue, sourceZone, false, false, "", additionalGenericCost);
    }

    /**
     * The generic mana {@code card}'s total cost differs by from {@code paidManaCost}, the cost its cast pays (CR 601.2f,
     * 118.9d): every cast cost increase and reduction, {@code changeOutsideModifiers} (the generic mana the caller
     * prices itself: the chosen targets' taxes and reductions, an additional cost's), and last a minimum total cost
     * (Trinisphere) judged against that cost with those changes. {@code paidManaCost} is the mana of an alternative
     * cost the cast pays ("" for one without mana or a cast without paying its mana cost), or null when it pays its
     * mana cost. The result includes {@code changeOutsideModifiers}. During a cast from a graveyard paying a flashback
     * cost ({@link GameData#castPaysFlashbackCost}) the changes to flashback costs apply too.
     */
    public int getTotalCostChange(GameData gameData, UUID playerId, Card card, int xValue, Zone sourceZone,
                                  boolean kicked, boolean collectEvidenceCostPaid, String paidManaCost,
                                  int changeOutsideModifiers) {
        return getCastCostModifier(gameData, playerId, card, buildCostModifierSnapshot(gameData, playerId),
                gameData.castPaysFlashbackCost(playerId),
                xValue, false, sourceZone, false, collectEvidenceCostPaid, kicked, paidManaCost, changeOutsideModifiers)
                + changeOutsideModifiers;
    }

    /**
     * {@link #getTotalCostChange(GameData, UUID, Card, int, Zone, boolean, boolean, String, int)} unkicked, reading
     * the modifiers from {@code snapshot}.
     */
    public int getTotalCostChange(GameData gameData, UUID playerId, Card card, CostModifierSnapshot snapshot,
                                  int xValue, Zone sourceZone, boolean collectEvidenceCostPaid, String paidManaCost,
                                  int changeOutsideModifiers) {
        return getCastCostModifier(gameData, playerId, card, snapshot, false, xValue, false, sourceZone, false,
                collectEvidenceCostPaid, false, paidManaCost, changeOutsideModifiers) + changeOutsideModifiers;
    }

    /**
     * {@link #getTotalCostChange(GameData, UUID, Card, int, Zone, String, int)} for {@code card} cast face down, whose
     * face-down characteristics alone the changes see (CR 708.4).
     */
    public int getFaceDownTotalCostChange(GameData gameData, UUID playerId, Card card, Zone sourceZone,
                                          String paidManaCost, int changeOutsideModifiers) {
        return getCastCostModifier(gameData, playerId, card, buildCostModifierSnapshot(gameData, playerId), false, 0,
                false, sourceZone, true, false, false, paidManaCost, changeOutsideModifiers) + changeOutsideModifiers;
    }

    /** {@link #getTotalCostChange(GameData, UUID, Card, int, Zone, boolean, boolean, String, int)} unkicked. */
    public int getTotalCostChange(GameData gameData, UUID playerId, Card card, int xValue, Zone sourceZone,
                                  String paidManaCost, int changeOutsideModifiers) {
        return getTotalCostChange(gameData, playerId, card, xValue, sourceZone, false, false, paidManaCost,
                changeOutsideModifiers);
    }

    /**
     * {@code printed} says whether {@code altCast} is the card's printed alternative cost, the one whose face-down
     * (morph) or plot cost modifiers apply. {@code additionalGenericCost} is added to the generic mana the cast pays
     * from {@code pool}.
     */
    private boolean canPayAlternateHandCast(GameData gameData, UUID playerId, Card card,
                                             AlternateHandCast altCast, boolean printed, int additionalGenericCost,
                                             ManaPool pool, Zone sourceZone) {
        return canPayAlternateHandCastFrom(gameData, playerId, card, altCast, printed, additionalGenericCost,
                pool, sourceZone, spellContext(gameData, playerId, pool, (printed && card.getMorphCost() != null
                        ? ManaSpendRules.faceDownSpell(card) : new ManaPaidFor.Spell(card))
                        .withCast(ManaSpendRules.castFacts(gameData, playerId, sourceZone))));
    }

    private boolean canPayAlternateHandCastFrom(GameData gameData, UUID playerId, Card card,
                                                AlternateHandCast altCast, boolean printed, int additionalGenericCost,
                                                ManaPool pool, Zone sourceZone, ManaSpendContext context) {
        if (altCast.sneak() && (gameData.currentStep != TurnStep.DECLARE_BLOCKERS
                || !playerId.equals(gameData.activePlayerId))) {
            return false;
        }
        List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);

        // Prowl: the alternate cost is only available if the caster dealt combat damage to a
        // player this turn with a source of one of the spell's creature types.
        if (!altCast.prowlDamageSubtypes().isEmpty() && !prowlConditionMet(gameData, playerId, card)) {
            return false;
        }

        // General availability gate (e.g. Qasali Ambusher's "if a creature is attacking you and you
        // control a Forest and a Plains").
        if (altCast.availabilityCondition() != null
                && !conditionEvaluationService.isMet(gameData, altCast.availabilityCondition(),
                        ConditionContext.forCasting(playerId))) {
            return false;
        }

        var lifeCost = altCast.getCost(LifeCastingCost.class);
        if (lifeCost.isPresent()
                && (!gameQueryService.canPayLifeForCosts(gameData)
                || !gameQueryService.canPlayerLoseLife(gameData, playerId)
                || gameData.getLife(playerId) < lifeCost.get().amount())) {
            return false;
        }

        if (altCast.getCost(com.github.laxika.magicalvibes.model.EachOpponentGainsLifeCastingCost.class).isPresent()
                && gameData.orderedPlayerIds.stream().anyMatch(opponentId ->
                !opponentId.equals(playerId) && !gameQueryService.canPlayerGainLife(gameData, opponentId))) {
            return false;
        }

        // Only a permanent that can be sacrificed pays the cost, or reduces the mana by its sacrifice (CR 118.3).
        var sacCost = altCast.getCost(SacrificePermanentsCost.class);
        List<Permanent> sacrificeable = sacCost.isEmpty() || battlefield == null ? List.of() : battlefield.stream()
                .filter(p -> gameQueryService.canChooseToSacrificeForCosts(gameData, p))
                .filter(p -> predicateEvaluationService.matchesPermanentPredicate(gameData, p, sacCost.get().filter()))
                .toList();
        if (sacCost.isPresent() && sacrificeable.size() < sacCost.get().count()) {
            return false;
        }

        var tapCost = altCast.getCost(TapUntappedPermanentsCost.class);
        if (tapCost.isPresent()) {
            if (battlefield == null) return false;
            long matchingCount = battlefield.stream()
                    .filter(p -> !p.isTapped() && predicateEvaluationService.matchesPermanentPredicate(gameData, p, tapCost.get().filter()))
                    .count();
            if (matchingCount < tapCost.get().count()) return false;
        }

        var returnCost = altCast.getCost(ReturnPermanentsCost.class);
        if (returnCost.isPresent()) {
            if (battlefield == null) return false;
            long matchingCount = battlefield.stream()
                    .filter(p -> predicateEvaluationService.matchesPermanentPredicate(gameData, p, returnCost.get().filter()))
                    .count();
            if (matchingCount < returnCost.get().count()) return false;
        }

        var exileHandCost = altCast.getCost(ExileCardsFromHandCastingCost.class);
        if (exileHandCost.isPresent()) {
            List<Card> hand = gameData.playerHands.get(playerId);
            if (hand == null) return false;
            long matchingCount = hand.stream()
                    .filter(c -> c != card)
                    .filter(c -> exileHandCost.get().predicate() == null
                            || matchesExileFromHandCostCard(gameData, c, exileHandCost.get().predicate()))
                    .count();
            if (matchingCount < exileHandCost.get().count()) return false;
        }

        List<DiscardCardCastingCost> discardHandCosts = altCast.getCosts(DiscardCardCastingCost.class);
        if (!canPayDiscardCosts(gameData, playerId, card, discardHandCosts)) return false;

        var revealHandCost = altCast.getCost(RevealCardsFromHandCastingCost.class);
        if (revealHandCost.isPresent() && !revealHandCost.get().revealEntireHand()) {
            List<Card> hand = gameData.playerHands.get(playerId);
            if (hand == null) return false;
            boolean hasMatchingCard = hand.stream()
                    .filter(c -> c != card)
                    .anyMatch(c -> revealHandCost.get().predicate() == null
                            || predicateEvaluationService.matchesCardPredicate(
                                    c, revealHandCost.get().predicate(), c.getId(), gameData));
            if (!hasMatchingCard) return false;
        }

        var exileGraveyardCost = altCast.getCost(ExileTopCardsFromGraveyardCastingCost.class);
        if (exileGraveyardCost.isPresent()) {
            List<Card> graveyard = gameData.playerGraveyards.get(playerId);
            if (graveyard == null) return false;
            long matchingCount = graveyard.stream()
                    .filter(c -> exileGraveyardCost.get().predicate() == null
                            || predicateEvaluationService.matchesCardPredicate(
                                    c, exileGraveyardCost.get().predicate(), c.getId(), gameData))
                    .count();
            if (matchingCount < exileGraveyardCost.get().count()) return false;
        }

        var chosenExileGraveyardCost = altCast.getCost(ExileCardFromGraveyardCastingCost.class);
        if (chosenExileGraveyardCost.isPresent()) {
            List<Card> graveyard = gameData.playerGraveyards.get(playerId);
            if (graveyard == null || graveyard.stream().noneMatch(c ->
                    chosenExileGraveyardCost.get().predicate() == null
                            || predicateEvaluationService.matchesCardPredicate(
                            c, chosenExileGraveyardCost.get().predicate(), c.getId(), gameData))) return false;
        }

        var manaCost = altCast.getCost(ManaCastingCost.class);
        if (manaCost.isPresent()) {
            ManaCost printedAlternativeCost = new ManaCost(manaCost.get().manaCost());
            boolean plot = printed && card.getKeywords().contains(Keyword.PLOT);
            boolean faceDown = printed && card.getMorphCost() != null;
            Card spell = faceDown ? CastingPermissionService.faceDownSpellCharacteristics(card) : card;
            ManaPool payingPool = manaCost.get().treasureManaOnly() ? pool.treasureManaPool() : pool;
            ManaCost cost = plot
                    ? printedAlternativeCost
                    : applyColoredManaCostReductions(gameData, playerId, spell, printedAlternativeCost);
            if (altCast.reduceManaBySacrificedManaCost() && sacCost.isPresent()
                    && sacCost.get().count() == 1) {
                return sacrificeable.stream()
                        .map(p -> manaCostOf(gameData, p))
                        .anyMatch(reduction -> canPayTotalMana(gameData, playerId, card, cost.reducedBy(reduction),
                                alternativeManaCostChange(gameData, playerId, card, altCast, manaCost.get().manaCost(),
                                        0, sourceZone, additionalGenericCost - reduction.getManaValue())
                                        + reduction.getManaValue(), payingPool, context, sourceZone));
            }
            // Emerge: optimistically reduce by the highest mana value among sacrificeable permanents.
            int emergeReduction = 0;
            if (altCast.reduceManaBySacrificedManaValue()) {
                emergeReduction = sacrificeable.stream()
                        .mapToInt(p -> gameQueryService.getPermanentManaValue(gameData, p))
                        .max()
                        .orElse(0);
            }
            int additionalCost = faceDown
                    ? getFaceDownTotalCostChange(gameData, playerId, card, sourceZone, manaCost.get().manaCost(),
                            additionalGenericCost)
                    : plot
                    ? additionalGenericCost + getPlotCostModifier(gameData, playerId, card)
                    : alternativeManaCostChange(gameData, playerId, card, altCast,
                            manaCost.get().manaCost(), 0, sourceZone, additionalGenericCost - emergeReduction);
            // Plotting a card casts no spell, so nothing but mana helps pay it.
            if (!(plot ? withinPayableLife(gameData, playerId, cost).stream()
                    .anyMatch(payable -> payable.canPay(payingPool, context, additionalCost))
                    : canPayTotalMana(gameData, playerId, spell, cost, additionalCost, payingPool, context,
                            sourceZone))) {
                return false;
            }
        } else if (!canPayTotalMana(gameData, playerId, card, costWithoutOwnMana(gameData, playerId, card, ""),
                handAlternativeCostWithoutManaIncrease(
                gameData, playerId, card, 0, sourceZone, additionalGenericCost), pool, context, sourceZone)) {
            // CR 118.9d: an alternative cost without mana (Pyrokinesis's exiled card, Fireblast's sacrifice) still pays
            // the spell's cost increases.
            return false;
        }

        return true;
    }

    /**
     * Whether {@code card} may be exiled from hand for an alternative cost that takes cards of {@code predicate}: a
     * color is read from the card's color as effects have changed it.
     */
    public boolean matchesExileFromHandCostCard(GameData gameData, Card card, CardPredicate predicate) {
        if (predicate instanceof CardColorPredicate colorPredicate) {
            return gameQueryService.getEffectiveCardColors(gameData, card).contains(colorPredicate.color());
        }
        return predicateEvaluationService.matchesCardPredicate(card, predicate, card.getId(), gameData);
    }

    private boolean canPayDiscardCosts(GameData gameData, UUID playerId, Card sourceCard,
                                       List<DiscardCardCastingCost> costs) {
        if (costs.isEmpty()) return true;
        List<Card> hand = gameData.playerHands.get(playerId);
        if (hand == null) return false;
        List<DiscardCardCastingCost> individualCosts = new ArrayList<>();
        for (DiscardCardCastingCost cost : costs) {
            for (int i = 0; i < cost.count(); i++) {
                individualCosts.add(cost);
            }
        }
        return canMatchDiscardCosts(gameData, hand, sourceCard, individualCosts, 0, new HashSet<>());
    }

    private boolean canMatchDiscardCosts(GameData gameData, List<Card> hand, Card sourceCard,
                                         List<DiscardCardCastingCost> costs, int costIndex,
                                         Set<UUID> usedCardIds) {
        if (costIndex == costs.size()) return true;
        DiscardCardCastingCost cost = costs.get(costIndex);
        for (Card candidate : hand) {
            if ((sourceCard != null && candidate.getId().equals(sourceCard.getId()))
                    || usedCardIds.contains(candidate.getId())) {
                continue;
            }
            if (cost.predicate() == null || predicateEvaluationService.matchesCardPredicate(
                    candidate, cost.predicate(), candidate.getId(), gameData)) {
                usedCardIds.add(candidate.getId());
                if (canMatchDiscardCosts(gameData, hand, sourceCard, costs, costIndex + 1, usedCardIds)) {
                    return true;
                }
                usedCardIds.remove(candidate.getId());
            }
        }
        return false;
    }

    private ManaCost manaCostOf(GameData gameData, Permanent permanent) {
        ManaCost manaCost = gameData.manaCostOf(permanent);
        return manaCost == null ? new ManaCost("{0}") : manaCost;
    }

    /**
     * Prowl (CR 702.76a): whether a source {@code playerId} controlled dealt combat damage to a player this turn while
     * it had any of the creature types {@code card} has now as a spell of that player, which a type-changing effect
     * may have added to or replaced (Arcane Adaptation, Conspiracy).
     */
    public boolean prowlConditionMet(GameData gameData, UUID playerId, Card card) {
        Set<CardSubtype> subtypes = gameQueryService.getCardCreatureTypes(card, gameData, playerId);
        return playerId != null && DamageHistory.any(gameData.turnHistory(), DamageHistory.combat()
                .and(DamageHistory.toAnyPlayer()).and(DamageHistory.byController(playerId))
                .and(damage -> subtypes.stream().anyMatch(subtype -> DamageHistory.bySubtype(subtype).test(damage))));
    }

    /**
     * The generic mana the spell's own {@link ModifyOwnCastCostForTargetingEffect} reductions take off with these
     * targets ("this spell costs {N} less to cast if it targets [X]": Ajani's Response, Savage Stomp's "a Dinosaur you
     * control", No One Left Behind's graveyard card, Brush Off's spell). The {@link ModifyCostForTargetingEffect}
     * modifiers other permanents give are read by
     * {@link #getTargetingSpellCostModifier(GameData, UUID, Card, UUID, List)}.
     */
    public int computeTargetBasedCostReduction(GameData gameData, UUID playerId, Card card, List<UUID> targetIds) {
        Set<UUID> targets = targetsOf(null, targetIds);
        return determined(gameData, () -> -ownTargetingCostChange(gameData, playerId, card, targets, -1),
                "own targeting", playerId, card.getId(), targets);
    }

    /** Whether {@code card} costs less to cast if it targets something (a {@link ModifyOwnCastCostForTargetingEffect} reduction). */
    public boolean hasTargetBasedCastCostReduction(Card card) {
        return ownTargetingModifiers(card, -1).findAny().isPresent();
    }

    /** Whether some {@link ModifyCostForTargetingEffect} on the battlefield makes {@code playerId}'s spells cost more. */
    public boolean hasPerTargetCastCostIncrease(GameData gameData, UUID playerId) {
        return gameQueryService.activeStaticEffects(gameData, ModifyCostForTargetingEffect.class).stream()
                .anyMatch(active -> active.effect().amount() > 0 && active.effect().spellFilter() != null
                        && active.effect().scope().names(active.controllerId(), playerId));
    }

    /**
     * The least targeting increase {@code playerId}'s spell can pay with {@code minimumTargetCount} targets: one
     * counted target of each increase that counts every target of every spell while the spell needs a target, none
     * otherwise.
     */
    public int getMinimumPerTargetCastCostIncrease(GameData gameData, UUID playerId, int minimumTargetCount) {
        if (minimumTargetCount <= 0) {
            return 0;
        }
        return gameQueryService.activeStaticEffects(gameData, ModifyCostForTargetingEffect.class).stream()
                .filter(active -> active.effect().amount() > 0 && active.effect().targetFilter() == null
                        && active.effect().spellFilter() instanceof CardTruePredicate
                        && active.effect().scope().names(active.controllerId(), playerId))
                .mapToInt(active -> active.effect().amount())
                .sum();
    }

    /**
     * Generic mana {@code attackingPlayerId} must pay for each creature to attack, asked without a chosen
     * attacker or attack target: the largest such tax over that player's opponents, so a two-player game reads its
     * one defender. Attacker-relative taxes (Nils, Discipline Enforcer) count only with an attacker.
     */
    public int getAttackPaymentPerCreature(GameData gameData, UUID attackingPlayerId) {
        int largest = 0;
        for (UUID defenderId : opponentsOf(gameData, attackingPlayerId)) {
            largest = Math.max(largest, getAttackPaymentPerCreature(gameData, attackingPlayerId, defenderId));
        }
        return largest;
    }

    public int getAttackPaymentPerCreature(GameData gameData, UUID attackingPlayerId, UUID attackTargetId) {
        return getAttackPaymentPerCreature(gameData, attackingPlayerId, attackTargetId, null);
    }

    /**
     * Generic mana {@code attackingPlayerId} must pay for {@code attackingCreature} (nullable) to attack
     * {@code attackTargetId} under the defender's {@link RequirePaymentToAttackEffect}s, printed on its permanents
     * or floated on that player. The defender is the attacked player or the attacked planeswalker's controller
     * (CR 506.2a, 508.5); an attack on a battle is taxed only by a tax that names no player ({@code includesBattles},
     * War Tax), judged for the battle's protector (CR 506.2).
     */
    public int getAttackPaymentPerCreature(GameData gameData, UUID attackingPlayerId, UUID attackTargetId,
                                           Permanent attackingCreature) {
        Permanent attackTarget = gameQueryService.findPermanentById(gameData, attackTargetId);
        if (attackTarget != null && gameQueryService.isBattle(gameData, attackTarget)) {
            return battleAttackPayment(gameData, attackTarget.getProtectorPlayerId(), attackingCreature);
        }
        UUID defenderId = attackedPlayerId(gameData, attackingPlayerId, attackTargetId);
        List<Permanent> defenderBattlefield = gameData.playerBattlefields.get(defenderId);
        if (defenderBattlefield == null) return 0;

        boolean attackingPlaneswalker = defenderBattlefield.stream()
                .filter(perm -> perm.getId().equals(attackTargetId))
                .findFirst()
                .map(perm -> gameQueryService.isPlaneswalker(gameData, perm))
                .orElse(false);
        int totalTax = 0;
        for (GameQueryService.ActiveStaticEffect<RequirePaymentToAttackEffect> active
                : gameQueryService.activeStaticEffects(gameData, defenderId, RequirePaymentToAttackEffect.class)) {
            Permanent perm = active.source();
            RequirePaymentToAttackEffect tax = active.effect();
            if (!perm.isFaceDown()
                    && !gameQueryService.hasLostAllAbilities(gameData, perm)
                    && taxesAttackOn(tax, attackingPlaneswalker)
                    && (tax.activeCondition() == null || conditionEvaluationService.isMet(
                            gameData, tax.activeCondition(), ConditionContext.forPermanent(perm, defenderId)))) {
                totalTax += amountEvaluationService.evaluate(gameData, tax.amountPerAttacker(),
                        againstAttacker(AmountContext.forStaticEffect(perm, defenderId), attackingCreature));
            }
        }
        for (CardEffect floated : gameData.floatingPlayerEffects(defenderId, RequirePaymentToAttackEffect.class)) {
            RequirePaymentToAttackEffect tax = (RequirePaymentToAttackEffect) floated;
            if (tax.activeCondition() == null && taxesAttackOn(tax, attackingPlaneswalker)) {
                totalTax += amountEvaluationService.evaluate(gameData, tax.amountPerAttacker(),
                        againstAttacker(AmountContext.forEstimation(defenderId), attackingCreature));
            }
        }
        return totalTax;
    }

    /** The taxes on attacking a battle ({@code includesBattles}), read from its protector's permanents and floats. */
    private int battleAttackPayment(GameData gameData, UUID protectorId, Permanent attackingCreature) {
        if (protectorId == null) return 0;
        int totalTax = 0;
        for (GameQueryService.ActiveStaticEffect<RequirePaymentToAttackEffect> active
                : gameQueryService.activeStaticEffects(gameData, protectorId, RequirePaymentToAttackEffect.class)) {
            Permanent perm = active.source();
            RequirePaymentToAttackEffect tax = active.effect();
            if (tax.includesBattles() && !perm.isFaceDown() && !gameQueryService.hasLostAllAbilities(gameData, perm)
                    && (tax.activeCondition() == null || conditionEvaluationService.isMet(
                            gameData, tax.activeCondition(), ConditionContext.forPermanent(perm, protectorId)))) {
                totalTax += amountEvaluationService.evaluate(gameData, tax.amountPerAttacker(),
                        againstAttacker(AmountContext.forStaticEffect(perm, protectorId), attackingCreature));
            }
        }
        for (CardEffect floated : gameData.floatingPlayerEffects(protectorId, RequirePaymentToAttackEffect.class)) {
            RequirePaymentToAttackEffect tax = (RequirePaymentToAttackEffect) floated;
            if (tax.includesBattles() && tax.activeCondition() == null) {
                totalTax += amountEvaluationService.evaluate(gameData, tax.amountPerAttacker(),
                        againstAttacker(AmountContext.forEstimation(protectorId), attackingCreature));
            }
        }
        return totalTax;
    }

    private static boolean taxesAttackOn(RequirePaymentToAttackEffect tax, boolean attackingPlaneswalker) {
        return (!tax.planeswalkersOnly() || attackingPlaneswalker)
                && (!attackingPlaneswalker || tax.protectsPlaneswalkers());
    }

    /** A target-relative tax amount reads the attacking creature ("the number of counters on that creature"). */
    private static AmountContext againstAttacker(AmountContext context, Permanent attackingCreature) {
        return attackingCreature == null ? context : context.withTargetPermanentId(attackingCreature.getId());
    }

    /**
     * The player an attack on {@code attackTargetId} is against: that player, or the controller of the attacked
     * permanent (CR 506.2a, 508.5). Without a target, the attacking player's opponent in a two-player game.
     */
    private UUID attackedPlayerId(GameData gameData, UUID attackingPlayerId, UUID attackTargetId) {
        if (attackTargetId != null) {
            if (gameData.playerIds.contains(attackTargetId)) {
                return attackTargetId;
            }
            UUID controllerId = gameQueryService.findPermanentController(gameData, attackTargetId);
            if (controllerId != null) {
                return controllerId;
            }
        }
        return gameQueryService.getOpponentId(gameData, attackingPlayerId);
    }

    private static List<UUID> opponentsOf(GameData gameData, UUID playerId) {
        synchronized (gameData.orderedPlayerIds) {
            return gameData.orderedPlayerIds.stream().filter(id -> !id.equals(playerId)).toList();
        }
    }

    /**
     * Life the attacking player must pay for one creature to attack the specified player or that
     * player's planeswalker under the life attack taxes floated on the defender (Sivitri, Dragon Master).
     */
    public int getAttackLifePaymentPerCreature(GameData gameData, UUID attackingPlayerId,
                                               UUID attackTargetId, Permanent attackingCreature) {
        if (attackingCreature == null) return 0;
        Permanent attackedPermanent = attackTargetId == null ? null
                : gameQueryService.findPermanentById(gameData, attackTargetId);
        // Life taxes cover attacks on the defending player and their planeswalkers, never on a battle.
        if (attackedPermanent != null && gameQueryService.isBattle(gameData, attackedPermanent)) return 0;
        UUID defenderId = attackedPlayerId(gameData, attackingPlayerId, attackTargetId);
        List<Permanent> defenderBattlefield = gameData.playerBattlefields.get(defenderId);
        if (defenderBattlefield == null) return 0;

        boolean attackingPlaneswalker = defenderBattlefield.stream()
                .filter(perm -> perm.getId().equals(attackTargetId))
                .findFirst()
                .map(perm -> gameQueryService.isPlaneswalker(gameData, perm))
                .orElse(false);
        int totalTax = 0;
        for (CardEffect floated : gameData.floatingPlayerEffects(defenderId, GlobalAttackLifeCostEffect.class)) {
            GlobalAttackLifeCostEffect tax = (GlobalAttackLifeCostEffect) floated;
            if (!attackingPlaneswalker || tax.protectsPlaneswalkers()) {
                totalTax += tax.lifeCostPerCreature();
            }
        }
        return totalTax;
    }

    /**
     * The Phyrexian symbols one creature pays to attack the opponent who demands the most of them (Norn's Annex):
     * empty when no opponent of {@code attackingPlayerId} taxes attacks this way, an upper bound otherwise.
     */
    public List<ManaColor> getPhyrexianAttackPaymentsPerCreature(GameData gameData, UUID attackingPlayerId) {
        List<ManaColor> most = List.of();
        for (UUID defenderId : opponentsOf(gameData, attackingPlayerId)) {
            List<ManaColor> payments = phyrexianAttackPaymentsImposedBy(gameData, defenderId);
            if (payments.size() > most.size()) {
                most = payments;
            }
        }
        return most;
    }

    /**
     * The Phyrexian symbols one creature pays to attack {@code attackTargetId} (a player, or a planeswalker that
     * player controls): the attack taxes of the attacked player's permanents (Norn's Annex: "can't attack you or
     * planeswalkers you control unless their controller pays"). An attack on a battle pays none.
     */
    public List<ManaColor> getPhyrexianAttackPaymentsPerCreature(GameData gameData, UUID attackingPlayerId,
                                                                 UUID attackTargetId) {
        Permanent attacked = attackTargetId == null ? null : gameQueryService.findPermanentById(gameData, attackTargetId);
        if (attacked != null && gameQueryService.isBattle(gameData, attacked)) {
            return List.of();
        }
        return phyrexianAttackPaymentsImposedBy(gameData, attackedPlayerId(gameData, attackingPlayerId, attackTargetId));
    }

    private List<ManaColor> phyrexianAttackPaymentsImposedBy(GameData gameData, UUID defenderId) {
        List<ManaColor> payments = new ArrayList<>();
        for (GameQueryService.ActiveStaticEffect<RequirePhyrexianPaymentToAttackEffect> active
                : gameQueryService.activeStaticEffects(gameData, defenderId, RequirePhyrexianPaymentToAttackEffect.class)) {
            payments.add(active.effect().color());
        }
        return payments;
    }

    public boolean canPayFlashbackCounterCosts(GameData gameData, UUID playerId, FlashbackCast flashback) {
        return flashback.costs().stream()
                .filter(RemoveXCountersFromControlledPermanentsCastingCost.class::isInstance)
                .map(RemoveXCountersFromControlledPermanentsCastingCost.class::cast)
                .allMatch(cost -> totalMatchingCounters(gameData, playerId, cost) > 0);
    }

    private int totalMatchingCounters(GameData gameData, UUID playerId,
                                       RemoveXCountersFromControlledPermanentsCastingCost cost) {
        return gameData.playerBattlefields.getOrDefault(playerId, List.of()).stream()
                .filter(permanent -> cost.permanentPredicate() == null
                        || predicateEvaluationService.matchesPermanentPredicate(permanent, cost.permanentPredicate(),
                        FilterContext.of(gameData).withSourceControllerId(playerId)))
                .mapToInt(permanent -> additionalSpellCostService.removableCostCounters(
                        gameData, permanent, cost.counterType()))
                .sum();
    }

    public boolean canPayFlashbackSacrificeCost(GameData gameData, UUID playerId, FlashbackCast flashback) {
        List<Permanent> battlefield = gameData.playerBattlefields.getOrDefault(playerId, List.of());
        List<SacrificePermanentsCost> sacrificeCosts = flashback.getCosts(SacrificePermanentsCost.class);
        List<SacrificeXPermanentsCastingCost> xSacrificeCosts =
                flashback.getCosts(SacrificeXPermanentsCastingCost.class);
        if (sacrificeCosts.isEmpty() && xSacrificeCosts.isEmpty()) {
            return false;
        }
        FilterContext filterContext = FilterContext.of(gameData).withSourceControllerId(playerId);
        return sacrificeCosts.stream().allMatch(cost -> battlefield.stream()
                .filter(permanent -> gameQueryService.canChooseToSacrificeForCosts(gameData, permanent))
                .filter(permanent -> predicateEvaluationService.matchesPermanentPredicate(
                        permanent, cost.filter(), filterContext))
                .count() >= cost.count());
    }

    public boolean canPayFlashbackLifeCost(GameData gameData, UUID playerId, FlashbackCast flashback) {
        var lifeCost = flashback.getCost(LifeCastingCost.class);
        return lifeCost.isEmpty()
                || (gameQueryService.canPayLifeForCosts(gameData, playerId)
                && gameData.getLife(playerId) >= lifeCost.get().amount());
    }

    /** Returns whether all supported permanent components of a flashback cost can be paid. */
    public boolean canPayFlashbackPermanentCosts(GameData gameData, UUID playerId, FlashbackCast flashback) {
        for (CastingCost cost : flashback.costs()) {
            if (!(cost instanceof ManaCastingCost)
                    && !(cost instanceof TapUntappedPermanentsCost)
                    && !(cost instanceof SacrificePermanentsCost)
                    && !(cost instanceof SacrificeXPermanentsCastingCost)
                    && !(cost instanceof DiscardXCardsCastingCost)
                    && !(cost instanceof DiscardCardCastingCost)
                    && !(cost instanceof LifeCastingCost)
                    && !(cost instanceof RemoveXCountersFromControlledPermanentsCastingCost)) {
                return false;
            }
        }

        if (!canPayFlashbackCounterCosts(gameData, playerId, flashback)) {
            return false;
        }
        if (!canPayFlashbackFixedDiscardCosts(gameData, playerId, flashback)) {
            return false;
        }
        if ((!flashback.getCosts(SacrificePermanentsCost.class).isEmpty()
                || !flashback.getCosts(SacrificeXPermanentsCastingCost.class).isEmpty())
                && !canPayFlashbackSacrificeCost(gameData, playerId, flashback)) {
            return false;
        }

        List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
        if (battlefield == null) {
            return flashback.costs().stream().allMatch(cost -> cost instanceof ManaCastingCost
                    || cost instanceof DiscardXCardsCastingCost
                    || cost instanceof DiscardCardCastingCost
                    || cost instanceof LifeCastingCost
                    || cost instanceof RemoveXCountersFromControlledPermanentsCastingCost
                    || cost instanceof SacrificeXPermanentsCastingCost);
        }

        var tapCost = flashback.getCost(TapUntappedPermanentsCost.class);
        if (tapCost.isPresent()) {
            long matchingUntapped = battlefield.stream()
                    .filter(p -> !p.isTapped() && predicateEvaluationService.matchesPermanentPredicate(
                            p, tapCost.get().filter(), FilterContext.of(gameData).withSourceControllerId(playerId)))
                    .count();
            if (matchingUntapped < tapCost.get().count()) {
                return false;
            }
        }

        int requiredSacrifices = flashback.costs().stream()
                .filter(SacrificePermanentsCost.class::isInstance)
                .map(SacrificePermanentsCost.class::cast)
                .mapToInt(SacrificePermanentsCost::count)
                .sum();
        if (requiredSacrifices > 0) {
            long matchingSacrifices = battlefield.stream()
                    .filter(p -> predicateEvaluationService.matchesPermanentPredicate(
                            p, flashback.getCost(SacrificePermanentsCost.class).orElseThrow().filter(),
                            FilterContext.of(gameData).withSourceControllerId(playerId)))
                    .count();
            if (matchingSacrifices < requiredSacrifices) {
                return false;
            }
        }
        return true;
    }

    /**
     * Whether the player's hand holds enough cards for a flashback cost's fixed discards ("discard a card",
     * Twinned Vision), each matching its cost's filter.
     */
    private boolean canPayFlashbackFixedDiscardCosts(GameData gameData, UUID playerId, FlashbackCast flashback) {
        List<DiscardCardCastingCost> discardCosts = flashback.getCosts(DiscardCardCastingCost.class);
        if (discardCosts.isEmpty()) {
            return true;
        }
        List<Card> hand = gameData.playerHands.getOrDefault(playerId, List.of());
        int required = discardCosts.stream().mapToInt(DiscardCardCastingCost::count).sum();
        if (hand.size() < required) {
            return false;
        }
        for (DiscardCardCastingCost cost : discardCosts) {
            if (cost.predicate() == null) {
                continue;
            }
            long matching = hand.stream()
                    .filter(c -> predicateEvaluationService.matchesCardPredicate(c, cost.predicate(), c.getId(), gameData))
                    .count();
            if (matching < cost.count()) {
                return false;
            }
        }
        return true;
    }

    /**
     * CR 601.2b/601.2f: can the player currently satisfy every non-mana additional cast cost on
     * the card? Thin delegate to {@link AdditionalSpellCostService#satisfiable} — the engine's
     * single satisfiability query — so the playable-card previews and the AI's move generation
     * can never disagree with cast-time validation. Pure query; never mutates state.
     */
    public boolean canPayAdditionalSpellCosts(GameData gameData, UUID playerId, Card card) {
        return canPayAdditionalSpellCosts(gameData, playerId, card, gameData.playerManaPools.get(playerId),
                gameData.castingSourceZone(playerId));
    }

    /**
     * {@link #canPayAdditionalSpellCosts(GameData, UUID, Card)} with the mana a cost may take instead ("[A] or pay
     * {N}") judged against {@code pool}, the mana the caster could have, rather than the mana in their pool now, with
     * the cost changes of a cast from {@code sourceZone}.
     */
    public boolean canPayAdditionalSpellCosts(GameData gameData, UUID playerId, Card card, ManaPool pool,
                                              Zone sourceZone) {
        return additionalSpellCostService.satisfiable(gameData, playerId, card, pool, sourceZone)
                && canPayImposedSacrificeTax(gameData, playerId, card);
    }

    /**
     * Whether {@code cost}, an additional cost of {@code card}'s cast or one side of it, could be paid with what
     * {@code playerId} has now ({@link AdditionalSpellCostService#alternativeSatisfiable}).
     */
    public boolean canPayAdditionalSpellCost(GameData gameData, UUID playerId, Card card, CostEffect cost) {
        return additionalSpellCostService.alternativeSatisfiable(gameData, playerId, card, cost, false);
    }

    /** Validates permanent selections for additional costs imposed by a top-library permission. */
    public void validateTopLibraryAdditionalCosts(GameData gameData, UUID playerId, Card card,
                                                  List<CastingCost> costs, List<UUID> permanentIds) {
        List<UUID> ids = permanentIds == null ? List.of() : permanentIds;
        int required = 0;
        for (CastingCost cost : costs) {
            if (cost instanceof SacrificePermanentsCost sacrificeCost) {
                required += sacrificeCost.count();
            } else if (!(cost instanceof RemoveCountersFromControlledCreaturesCastingCost)) {
                throw new IllegalStateException("Top-library additional cost is not supported");
            }
        }
        if (ids.size() != required) {
            throw new IllegalStateException("Must sacrifice exactly " + required
                    + " permanents to cast " + card.getName() + " from the top of the library");
        }
        if (ids.stream().distinct().count() != ids.size()) {
            throw new IllegalStateException("Cannot sacrifice the same permanent more than once");
        }
        int selectedIndex = 0;
        FilterContext filterContext = FilterContext.of(gameData).withSourceControllerId(playerId);
        for (CastingCost cost : costs) {
            if (!(cost instanceof SacrificePermanentsCost sacrificeCost)) continue;
            for (int i = 0; i < sacrificeCost.count(); i++) {
                UUID permanentId = ids.get(selectedIndex++);
                Permanent permanent = gameQueryService.findPermanentById(gameData, permanentId);
                if (permanent == null
                        || !playerId.equals(gameQueryService.findPermanentController(gameData, permanentId))) {
                    throw new IllegalStateException("Can only sacrifice permanents you control");
                }
                if (!gameQueryService.canChooseToSacrificeForCosts(gameData, permanent)) {
                    throw new IllegalStateException("Permanent cannot be sacrificed to cast " + card.getName());
                }
                if (!predicateEvaluationService.matchesPermanentPredicate(
                        permanent, sacrificeCost.filter(), filterContext)) {
                    throw new IllegalStateException("Sacrifice target does not match the top-library cost");
                }
            }
        }
    }

    /** Checks the mana alternative of an "[A] or [B]" additional cast cost, with the spell's mana cost, against a pool. */
    public boolean canPayManaAlternative(GameData gameData, UUID playerId, Card card, PayManaCost alternative,
                                         ManaPool pool, Zone sourceZone) {
        return additionalSpellCostService.canAffordManaAlternative(gameData, playerId, card, alternative, pool, sourceZone);
    }

    /** Checks additional costs for a spell being cast from a graveyard zone. */
    public boolean canPayAdditionalSpellCostsFromGraveyard(GameData gameData, UUID playerId, Card card) {
        if (!additionalSpellCostService.satisfiableForGraveyardCast(gameData, playerId, card)
                || !canPayImposedSacrificeTax(gameData, playerId, card)) {
            return false;
        }
        boolean canPayCounterCosts = card.getCastingOption(GraveyardCast.class)
                .map(GraveyardCast::costs)
                .orElse(List.of())
                .stream()
                .filter(RemoveCountersFromControlledCreaturesCastingCost.class::isInstance)
                .map(RemoveCountersFromControlledCreaturesCastingCost.class::cast)
                .allMatch(cost -> totalMatchingCounters(gameData, playerId, cost) >= cost.count());
        return canPayCounterCosts && canPayGraveyardCastAdditionalCosts(gameData, playerId, card);
    }

    private int totalMatchingCounters(GameData gameData, UUID playerId,
                                      RemoveCountersFromControlledCreaturesCastingCost cost) {
        return gameData.playerBattlefields.getOrDefault(playerId, List.of()).stream()
                .filter(p -> gameQueryService.isCreature(gameData, p))
                .mapToInt(p -> additionalSpellCostService.removableCostCounters(gameData, p, cost.counterType()))
                .sum();
    }

    private boolean canPayGraveyardCastAdditionalCosts(GameData gameData, UUID playerId, Card card) {
        var graveyardCast = card.getCastingOption(GraveyardCast.class);
        if (graveyardCast.isEmpty()) {
            return true;
        }
        if (!canPayDiscardCosts(gameData, playerId, card,
                graveyardCast.get().getCosts(DiscardCardCastingCost.class))) {
            return false;
        }
        List<Permanent> battlefield = gameData.playerBattlefields.getOrDefault(playerId, List.of());
        for (CastingCost cost : graveyardCast.get().additionalCosts()) {
            if (cost instanceof DiscardCardCastingCost) {
                continue;
            } else if (cost instanceof LifeCastingCost lifeCost) {
                if (gameData.getLife(playerId) < lifeCost.amount()
                        || !gameQueryService.canPayLifeForCosts(gameData, playerId)) {
                    return false;
                }
            } else if (cost instanceof SacrificePermanentsCost sacrificeCost) {
                long matchingCount = battlefield.stream()
                        .filter(permanent -> gameQueryService.canChooseToSacrificeForCosts(gameData, permanent))
                        .filter(permanent -> predicateEvaluationService.matchesPermanentPredicate(
                                permanent, sacrificeCost.filter(),
                                FilterContext.of(gameData).withSourceControllerId(playerId)))
                        .count();
                if (matchingCount < sacrificeCost.count()) {
                    return false;
                }
            } else if (cost instanceof ExilePermanentCastingCost exileCost) {
                long matchingCount = battlefield.stream()
                        .filter(permanent -> predicateEvaluationService.matchesPermanentPredicate(
                                permanent, exileCost.filter(),
                                FilterContext.of(gameData).withSourceControllerId(playerId)))
                        .count();
                if (matchingCount < 1) {
                    return false;
                }
            } else if (cost instanceof ExileNCardsFromGraveyardCastingCost exileCost) {
                List<Card> matchingCards = gameData.playerGraveyards.getOrDefault(playerId, List.of()).stream()
                        .filter(graveyardCard -> !graveyardCard.getId().equals(card.getId()))
                        .filter(graveyardCard -> exileCost.predicate() == null
                                || predicateEvaluationService.matchesCardPredicate(
                                graveyardCard, exileCost.predicate(), graveyardCard.getId(), gameData))
                        .toList();
                if (matchingCards.size() < exileCost.count()) {
                    return false;
                }
                if (exileCost.minCardTypes() > 0) {
                    if (gameQueryService.cardTypesAmong(matchingCards, gameData, playerId).size()
                            < exileCost.minCardTypes()) {
                        return false;
                    }
                }
            } else {
                return false;
            }
        }
        return true;
    }

    /**
     * The most generic mana delve can pay for {@code card} cast for its mana cost, X {@code effectiveXValue}, with
     * {@code additionalGenericCost} more generic mana.
     */
    public int maximumDelveReduction(GameData gameData, UUID playerId, Card card,
                                     int effectiveXValue, int additionalGenericCost) {
        ManaCost manaCost = gameData.manaCostOf(card);
        return maximumDelveReduction(gameData, playerId, card, manaCost, additionalGenericCost
                + (manaCost != null && manaCost.hasX() ? effectiveXValue * manaCost.getXSymbolCount() : 0));
    }

    /**
     * The most generic mana delve can pay for {@code card} (CR 702.66a): one for each other card in its caster's
     * graveyard, up to the generic mana of its total cost, the {@code mana} of that cost with
     * {@code additionalGenericCost} more, its X among it (CR 601.2f, 702.66b). 0 without delve, or for {@code null}
     * {@code mana}, a spell with nothing to pay.
     */
    public int maximumDelveReduction(GameData gameData, UUID playerId, Card card, ManaCost mana,
                                     int additionalGenericCost) {
        if (mana == null || additionalSpellCostService.peek(card).delveCost() == null
                && !gameQueryService.hasSpellCastingAbilityGrant(gameData, playerId, card,
                com.github.laxika.magicalvibes.model.Keyword.DELVE)) {
            return 0;
        }
        int genericDemand = mana.getGenericCost() - mana.getUnusedReduction() + additionalGenericCost;
        int otherCards = (int) gameData.playerGraveyards.getOrDefault(playerId, List.of()).stream()
                .filter(graveyardCard -> !graveyardCard.getId().equals(card.getId()))
                .count();
        return Math.min(otherCards, Math.max(0, genericDemand));
    }

    /**
     * The {@code ADDITIONAL} parts of {@code face}'s own additional costs a cast by {@code playerId} names objects
     * for, as the cast finds them ({@link CastCosts#additionalCostParts}).
     */
    public List<CastCosts.PayableCost> additionalCostParts(GameData gameData, UUID playerId, Card face) {
        return face == null ? List.of() : CastCosts.additionalCostParts(
                additionalSpellCostService.peek(gameData, playerId, face).extractedCosts(), face);
    }

    /**
     * Every cost {@code playerId}'s cast of {@code face}, made with {@code choices}, may name objects for
     * ({@link CastCosts#payableCosts}): the spell's own additional costs, those of its kicker, buyback and repeated
     * payments, those a permanent imposes on it, and those of the alternative cost and the permission it uses. A pure
     * read.
     */
    public List<CastCosts.PayableCost> payableCosts(GameData gameData, UUID playerId, Card face,
                                                    CastCosts.CastChoices choices) {
        return face == null ? List.of() : gameQueryService.withQueryScope(gameData,
                () -> castCosts.payableCosts(gameData, playerId, face, choices));
    }

    /** @see AdditionalSpellCostService#validDiscardCostIndices */
    public List<Integer> validDiscardCostIndices(GameData gameData, UUID playerId, Card card) {
        return additionalSpellCostService.validDiscardCostIndices(gameData, playerId, card);
    }

    /**
     * What each cost of {@code playerId}'s cast of the card {@code castCardId}, made with {@code choices} and X
     * {@code xValue}, may take or choose, as the cast session would ask it ({@link CastCostQuestions}): one entry for
     * each of its costs ({@link CastCosts#payableCosts}) that takes objects a player names, in that order, then the
     * choices its additional costs make without a part of their own ({@link CastCostQuestions#costChoices}). The card
     * is cast from the hand it is in, else from its caster's graveyard or command zone, as itself, its mana cost paid
     * unless {@code choices} names an alternative cost. A pure read: it writes nothing to {@code gameData}.
     *
     * @throws IllegalArgumentException when the card is in none of those zones
     */
    public List<CostCandidates> costCandidates(GameData gameData, UUID playerId, UUID castCardId,
                                               CastCosts.CastChoices choices, int xValue) {
        return gameQueryService.withQueryScope(gameData, () -> {
            CastCostQuestions.Cast cast = costingCast(gameData, playerId, castCardId, choices, xValue);
            List<CostCandidates> candidates = new ArrayList<>();
            for (CastCosts.PayableCost part : castCosts.payableCosts(gameData, playerId, cast.face(), choices)) {
                CostCandidates question = castCostQuestions.candidates(gameData, playerId, cast, part);
                if (question != null) {
                    candidates.add(question);
                }
            }
            candidates.addAll(castCostQuestions.costChoices(gameData, playerId, cast));
            return List.copyOf(candidates);
        });
    }

    /**
     * What {@code part}, one cost of {@code playerId}'s cast of the card {@code castCardId} made with {@code choices}
     * and X {@code xValue}, may take or choose ({@link #costCandidates(GameData, UUID, UUID, CastCosts.CastChoices,
     * int)}), or {@code null} when it takes no object a player names. A pure read.
     *
     * @throws IllegalArgumentException when the card is in none of the zones a cast is judged from
     */
    public CostCandidates costCandidates(GameData gameData, UUID playerId, UUID castCardId,
                                         CastCosts.PayableCost part, CastCosts.CastChoices choices, int xValue) {
        return gameQueryService.withQueryScope(gameData, () -> castCostQuestions.candidates(gameData, playerId,
                costingCast(gameData, playerId, castCardId, choices, xValue), part));
    }

    /**
     * What {@code part}, one cost of {@code playerId}'s cast of {@code card} from {@code zone} as {@code request}
     * announces it, may take or choose, wherever the card is; {@code null} when it takes no object a player names.
     * A pure read.
     */
    public CostCandidates costCandidates(GameData gameData, UUID playerId, Card card, Zone zone, CastRequest request,
                                         CastCosts.PayableCost part) {
        return gameQueryService.withQueryScope(gameData, () -> castCostQuestions.candidates(gameData, playerId,
                costingCast(card, zone, request, null), part));
    }

    /**
     * The permanents {@code playerId}'s cast of the card {@code castCardId}, a spell with convoke or improvise, made
     * with {@code choices} and X {@code xValue}, may tap for its total cost, with the fewest that pay it
     * ({@link CastCostQuestions#convoke}); {@code null} when it taps none. A pure read.
     *
     * @throws IllegalArgumentException when the card is in none of the zones a cast is judged from
     */
    public CastCostQuestions.ConvokeCandidates convokeCandidates(GameData gameData, UUID playerId, UUID castCardId,
                                                                 CastCosts.CastChoices choices, int xValue) {
        return gameQueryService.withQueryScope(gameData, () -> castCostQuestions.convoke(gameData, playerId,
                costingCast(gameData, playerId, castCardId, choices, xValue), false));
    }

    /**
     * Whether {@code pool}, the mana {@code playerId} has or could make, pays the total cost of their cast of
     * {@code card} from {@code zone} as {@code request} announces it, paying {@code alternative} rather than the mana
     * cost unless it is {@code null} ({@link CastCostQuestions#payableFrom}): its modes, X and targets are those
     * {@code request} names. Whether the objects {@code alternative} takes are there is the caller's to check
     * ({@link #canPayHandAlternativeCost}). A pure read.
     */
    public boolean castPayable(GameData gameData, UUID playerId, Card card, Zone zone, CastRequest request,
                               HandAlternativeCost alternative, ManaPool pool) {
        return gameQueryService.withQueryScope(gameData, () -> castCostQuestions.payableFrom(gameData, playerId,
                costingCast(card, zone, request, alternative), pool));
    }

    /**
     * The least mana that cast could take ({@link CastCostQuestions#leastPayment}); {@code null} for one that takes none
     * whatever its price. A pure read.
     */
    public CastCostQuestions.LeastPayment leastPayment(GameData gameData, UUID playerId, Card card, Zone zone,
                                                       CastRequest request, HandAlternativeCost alternative) {
        return gameQueryService.withQueryScope(gameData, () -> castCostQuestions.leastPayment(gameData, playerId,
                costingCast(card, zone, request, alternative)));
    }

    /**
     * The greatest X {@code playerId} could announce for their cast of {@code card} from {@code zone} as {@code request}
     * announces it so far, paying its mana cost from {@code pool}, or whatever its price when {@code pool} is
     * {@code null} ({@link CastAnnouncer#greatestX}): empty for a cast without an X, -1 when it can't be paid with any.
     * A pure read.
     */
    public OptionalInt greatestX(GameData gameData, UUID playerId, Card card, Zone zone, CastRequest request,
                                 ManaPool pool) {
        return gameQueryService.withQueryScope(gameData, () -> castAnnouncer.greatestX(gameData, playerId,
                costingCast(card, zone, request, null), pool));
    }

    /**
     * The cast {@link CastCostQuestions} judges for {@code playerId}'s cast of the card {@code castCardId} with
     * {@code choices} and X {@code xValue}: from the hand the card is in, else from their graveyard or command zone,
     * as itself, paying its mana cost unless {@code choices} names an alternative cost.
     */
    private CastCostQuestions.Cast costingCast(GameData gameData, UUID playerId, UUID castCardId,
                                               CastCosts.CastChoices choices, int xValue) {
        Zone zone = null;
        Card card = null;
        for (List<Card> hand : gameData.playerHands.values()) {
            card = hand.stream().filter(candidate -> candidate.getId().equals(castCardId)).findFirst().orElse(null);
            if (card != null) {
                zone = Zone.HAND;
                break;
            }
        }
        if (card == null) {
            card = gameData.playerGraveyards.getOrDefault(playerId, List.of()).stream()
                    .filter(candidate -> candidate.getId().equals(castCardId)).findFirst().orElse(null);
            zone = Zone.GRAVEYARD;
        }
        if (card == null) {
            card = gameData.playerCommandZones.getOrDefault(playerId, List.of()).stream()
                    .filter(candidate -> candidate.getId().equals(castCardId)).findFirst().orElse(null);
            zone = Zone.COMMAND;
        }
        if (card == null) {
            throw new IllegalArgumentException("Card " + castCardId + " is not in a zone it may be cast from");
        }
        return costingCast(card, zone, CastRequest.forCard(castCardId).xValue(xValue).kicked(choices.kicked())
                .buyback(choices.buyback())
                .repeatedAdditionalCosts(choices.repeatedPayments() == null ? List.of() : choices.repeatedPayments())
                .build(), choices.alternativeCost());
    }

    /** The cast of {@code card} from {@code zone} as {@code request} announces it, for {@code alternative} if not null. */
    private static CastCostQuestions.Cast costingCast(Card card, Zone zone, CastRequest request,
                                                      HandAlternativeCost alternative) {
        return new CastCostQuestions.Cast(zone, card, card, request, alternative == null,
                alternative == null ? null : manaOf(alternative), alternative);
    }
}
