package com.github.laxika.magicalvibes.service.ability;

import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.service.GameActionException;
import com.github.laxika.magicalvibes.model.effect.AwardManaOfColorsEffect;
import com.github.laxika.magicalvibes.model.effect.GuardianAngelPermissionEffect;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.BendingType;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.EffectResolution;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PlayerCounterType;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.ManaAbilities;
import com.github.laxika.magicalvibes.model.ManaActivation;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaPayment;
import com.github.laxika.magicalvibes.model.ManaPaidFor;
import com.github.laxika.magicalvibes.model.effect.ManaRestriction;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.ManaProduction;
import com.github.laxika.magicalvibes.model.ManaSpendContext;
import com.github.laxika.magicalvibes.model.ManaProvenance;
import com.github.laxika.magicalvibes.model.ManaSourceTrait;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PendingManaActivation;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TemporaryGlobalTriggeredAbility;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.VirtualManaPool;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.ActivationRequest;
import com.github.laxika.magicalvibes.model.PendingActivation;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.ActivationSource;
import com.github.laxika.magicalvibes.model.ActivationUseKey;
import com.github.laxika.magicalvibes.model.CounterCause;
import com.github.laxika.magicalvibes.model.effect.ActivationCostModifierEffect;
import com.github.laxika.magicalvibes.model.effect.AwardAnyColorManaEffect;
import com.github.laxika.magicalvibes.model.effect.AwardManaEffect;
import com.github.laxika.magicalvibes.model.effect.CardDrawingEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ManaColorLandScope;
import com.github.laxika.magicalvibes.model.effect.AwardManaOfTypeLandsCouldProduceEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.service.cost.CostContext;
import com.github.laxika.magicalvibes.service.cost.ExileArtifactsWithTotalManaValueCostHandler;
import com.github.laxika.magicalvibes.service.cost.CostHandler;
import com.github.laxika.magicalvibes.service.cost.CostHandlerRegistry;
import com.github.laxika.magicalvibes.service.cost.PermanentMovePaymentSupport;
import com.github.laxika.magicalvibes.service.cost.PermanentTapPaymentSupport;
import com.github.laxika.magicalvibes.service.cost.SacrificePermanentCostHandler;
import com.github.laxika.magicalvibes.service.cost.CostObjects;
import com.github.laxika.magicalvibes.service.cost.PaidCost;
import com.github.laxika.magicalvibes.service.cost.PayLifeCostHandler;
import com.github.laxika.magicalvibes.model.effect.DrawCardsCost;
import com.github.laxika.magicalvibes.model.effect.ExileArtifactsWithTotalManaValueCost;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.ExilePermanentCost;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardOfLibraryCost;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardOfOwnLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.ForageCost;
import com.github.laxika.magicalvibes.model.effect.GrantLandwalkOfSacrificedLandToTargetEffect;
import com.github.laxika.magicalvibes.model.effect.HandCardCost;
import com.github.laxika.magicalvibes.model.effect.ImprintedCardXCostEffect;
import com.github.laxika.magicalvibes.model.effect.ManaProducingEffect;
import com.github.laxika.magicalvibes.model.effect.MayPayLifeForColorlessManaEffect;
import com.github.laxika.magicalvibes.model.effect.MayTapLandsYouDontControlForSpellsUntilEndOfTurnEffect;
import com.github.laxika.magicalvibes.model.effect.MillControllerCost;
import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.PayLifeCost;
import com.github.laxika.magicalvibes.model.effect.PayMulticoloredSourceManaCost;
import com.github.laxika.magicalvibes.model.effect.RemoveOneOrMoreCountersFromSourceCost;
import com.github.laxika.magicalvibes.model.effect.RemoveXCountersFromSourceCost;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.TapCreaturesForManaCost;
import com.github.laxika.magicalvibes.model.effect.TapMultiplePermanentsCost;
import com.github.laxika.magicalvibes.model.effect.UnattachEquipmentEffect;
import com.github.laxika.magicalvibes.model.effect.UnattachEquipmentFromSourceCost;
import com.github.laxika.magicalvibes.model.effect.WaterbendCost;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.replacement.LandManaEvent;
import com.github.laxika.magicalvibes.model.rules.EntryHistory;
import com.github.laxika.magicalvibes.model.rules.SpellEvent;
import com.github.laxika.magicalvibes.model.rules.TapEvent;
import com.github.laxika.magicalvibes.model.rules.TapEvent.ProducedMana;
import com.github.laxika.magicalvibes.service.CardRevealService;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameActionAvailabilityService;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.TriggeredAbilityQueueService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.cast.AbilityCostReductions;
import com.github.laxika.magicalvibes.service.cast.CastingCostService;
import com.github.laxika.magicalvibes.service.cast.ManaSpendRules;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.AnyColorManaChoiceSupport;
import com.github.laxika.magicalvibes.service.effect.ManaProductionSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.LifeSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.PermanentCounterSupport;
import com.github.laxika.magicalvibes.service.effect.replacement.mana.LandManaReplacementService;
import com.github.laxika.magicalvibes.service.event.GameMutationCoordinator;
import com.github.laxika.magicalvibes.service.exile.ExileService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.target.AbilityDivision;
import com.github.laxika.magicalvibes.service.target.TargetLegalityService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.SpellEvents;
import com.github.laxika.magicalvibes.service.trigger.pipeline.ActionEvents;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.cost.CounterPaymentSupport;

/**
 * Activates the abilities of permanents, the battlefield route of the {@link AbilityActivationPipeline}, and the
 * mana abilities tapped while paying (CR 602.2, 605.3b). A permanent's {@link ActivationRequest} is asked the same
 * {@link ActivationLegality} and {@link ActivationTargets} as every other zone's; its costs' objects are chosen and
 * checked through {@link ActivationCosts}, its death replacements are asked before anything is paid, and once its
 * mana is paid the {@link PaidActivation} goes to {@link ActivatedAbilityExecutionService#completeActivation}, which
 * pays the other costs through their handlers and puts the ability on the stack. A cost prompt holds the request in
 * {@link GameData#pendingActivation}; its answer handlers here make the activation again through the pipeline.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AbilityActivationService {

    @org.springframework.beans.factory.annotation.Autowired
    @org.springframework.context.annotation.Lazy
    private GameActionAvailabilityService actionAvailabilityService;

    /** Makes the activations from other zones again once their cost prompts are answered. */
    @org.springframework.beans.factory.annotation.Autowired
    @org.springframework.context.annotation.Lazy
    private AbilityActivationPipeline abilityActivationPipeline;

    private final CardRevealService cardRevealService;

    private final GraveyardService graveyardService;
    private final CostHandlerRegistry costHandlerRegistry;
    /** Moves the permanents an activation's costs exile together. */
    @org.springframework.beans.factory.annotation.Autowired
    @org.springframework.context.annotation.Lazy
    private PermanentMovePaymentSupport permanentMovePaymentSupport;
    /** The tap costs' payment action, which taps a waterbend's artifacts and creatures. */
    @org.springframework.beans.factory.annotation.Autowired
    @org.springframework.context.annotation.Lazy
    private PermanentTapPaymentSupport permanentTapPaymentSupport;

    private final GameQueryService gameQueryService;

    private final com.github.laxika.magicalvibes.service.effect.manafx.ManaAbilityManaSupport manaAbilityManaSupport;

    private final PredicateEvaluationService predicateEvaluationService;

    private final AmountEvaluationService amountEvaluationService;

    private final GameLogService gameLogService;

    private final CastingCostService castingCostService;

    private final TargetLegalityService targetLegalityService;

    private final ActivatedAbilityExecutionService activatedAbilityExecutionService;

    private final AbilityStackEntryFactory abilityStackEntryFactory;

    private final PlayerInputService playerInputService;

    private final PermanentRemovalService permanentRemovalService;

    private final com.github.laxika.magicalvibes.service.battlefield.DepartureService departureService;

    private final SpellEvents spellEvents;
    private final TriggeredAbilityQueueService triggeredAbilityQueueService;

    private final ExileService exileService;

    private final LifeSupport lifeSupport;

    private final com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry interactionHandlerRegistry;

    private final GameMutationCoordinator mutationCoordinator;


    private final PermanentCounterSupport permanentCounterSupport;

    private final LandManaReplacementService landManaReplacementService;

    private final ManaSpendRules manaSpendRules;

    private final ActivationLegality activationLegality;

    /** Finds a permanent's abilities and the object an activation counts its uses under. */
    private final ActivationSources activationSources;

    /** Chooses and checks the targets of a permanent's ability (CR 601.2c, 601.2d via 602.2b). */
    private final ActivationTargets activationTargets;

    /** Checks, as every zone's activation does, that the costs its handlers pay can be paid. */
    private final ActivationCosts activationCosts;

    /** The mana types a land's basic land types make it produce before any replacement applies. */
    private static Set<ManaColor> baseLandManaColors(List<ManaColor> overriddenManaColors,
                                                     Set<ManaColor> intrinsicBasicLandManaColors) {
        return overriddenManaColors.isEmpty() ? intrinsicBasicLandManaColors : Set.copyOf(overriddenManaColors);
    }

    /**
     * The {T} mana ability tapping the permanent activates: the first plain "{T}: Add …" (no other cost, condition
     * or rider), else the first {T} mana ability.
     */
    private int tapManaAbilityIndex(GameData gameData, Permanent permanent) {
        List<ActivatedAbility> abilities = getEffectiveActivatedAbilities(gameData, permanent);
        int first = -1;
        for (int i = 0; i < abilities.size(); i++) {
            ActivatedAbility ability = abilities.get(i);
            if (ability.isRequiresTap() && isManaAbility(ability)) {
                if (isPlainTapManaAbility(ability)) {
                    return i;
                }
                if (first < 0) {
                    first = i;
                }
            }
        }
        return first;
    }

    private static boolean isPlainTapManaAbility(ActivatedAbility ability) {
        return ability.getManaCost() == null
                && ability.getActivationCondition() == null
                && ability.getRequiredSourceCounterType() == null
                && ability.getEffects().stream().allMatch(AwardManaEffect.class::isInstance);
    }

    /**
     * Taps a permanent for mana, adding the produced mana to the player's pool. A land whose basic land types
     * give it its mana abilities (CR 305.6), or whose land types an effect set (CR 305.7), produces that mana,
     * with a choice of color when there are several; any other permanent activates its first {T} mana ability.
     *
     * @param gameData       the current game state
     * @param player         the player tapping the permanent
     * @param permanentIndex index of the permanent on the player's battlefield
     * @throws IllegalStateException if the permanent is already tapped, has no tap mana ability,
     *                               has summoning sickness (creatures without haste), or is blocked by Arrest
     */
    public void tapPermanent(GameData gameData, Player player, int permanentIndex) {
        UUID playerId = player.getId();
        List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
        if (battlefield == null || permanentIndex < 0 || permanentIndex >= battlefield.size()) {
            throw new IllegalStateException("Invalid permanent index");
        }

        Permanent permanent = battlefield.get(permanentIndex);
        if (permanent.isTapped()) {
            throw new IllegalStateException("Permanent is already tapped");
        }
        if (permanent.isTapRestrictedUnlessAttacking()) {
            throw new IllegalStateException("Permanent can't become tapped unless it is attacking");
        }
        validateHasTapManaAbility(gameData, permanent);
        // Check for land type override (e.g. Evil Presence / Lush Growth)
        List<ManaColor> overriddenManaColors = gameQueryService.getOverriddenLandManaColors(gameData, permanent);
        Set<ManaColor> intrinsicBasicLandManaColors = gameQueryService.intrinsicBasicLandManaColors(gameData, permanent);

        if (overriddenManaColors.isEmpty() && intrinsicBasicLandManaColors.isEmpty()) {
            int abilityIndex = tapManaAbilityIndex(gameData, permanent);
            if (abilityIndex < 0) {
                throw new IllegalStateException("Permanent has no tap effects");
            }
            activateAbilityInternalImpl(gameData, player, permanent, requestFor(permanent, abilityIndex).build());
            return;
        }
        validateIntrinsicManaAbilityActivation(gameData, playerId, permanent);

        IntrinsicManaAbilityCosts costs = intrinsicManaAbilityCosts(gameData, playerId, permanent);
        if (askManaAbilityLifeCostFirst(gameData, playerId, costs.lifePayments(),
                new GameData.ManaAbilityLifeCostReplay(player, permanent.getId()))) {
            return;
        }
        // CR 603.2 + 603.3: triggers from a mana ability (its costs, its activation, a land tapping for mana, the
        // enchanted permanent becoming tapped) wait until a player next would receive priority before going on the
        // stack, a mode or target unchosen until then (CR 603.3d). They are deferred into pendingManaAbilityTriggers
        // so they don't block sorcery-speed spell casting when mana is being tapped to pay a cost.
        int stackBeforeTriggers = gameData.stack.size();
        int pendingBeforeTriggers = gameData.pendingManaAbilityTriggers.size();
        int irreversibleTriggersBefore = gameData.irreversibleManaTriggers;
        ManaPool manaPool = gameData.playerManaPools.get(playerId);
        EnumMap<ManaColor, Integer> poolBefore;
        EnumMap<ManaColor, Integer> creatureManaBefore;
        Map<UUID, Map<ManaColor, Integer>> manaTypesBefore;
        boolean manaTypeChoicePending;
        gameData.manaAbilityActivationDepth++;
        try {
            payIntrinsicManaAbilityCosts(gameData, playerId, permanent, costs);
            permanent.tap();
            emitIntrinsicManaAbilityActivated(gameData, playerId, permanent, playerId,
                    overriddenManaColors.isEmpty() ? List.copyOf(intrinsicBasicLandManaColors) : overriddenManaColors);

            poolBefore = snapshotPoolColors(manaPool);
            creatureManaBefore = snapshotCreatureManaColors(manaPool);
            manaTypesBefore = gameData.manaByPlayer();
            TappedForMana tapped = tappedForMana(gameData, playerId, permanent);
            addIntrinsicLandMana(gameData, playerId, permanent, tapped.land(), overriddenManaColors,
                    intrinsicBasicLandManaColors);

            gameLogService.append(gameData, GameLog.playerTaps(player.getUsername(), permanent.getCard()));
            log.info("Game {} - {} taps {}", gameData.id, player.getUsername(), permanent.getCard().getName());

            manaTypeChoicePending = isAwaitingOwnManaColorChoice(gameData, playerId);
            emitTappedForMana(gameData, tapped, manaTypesBefore, manaTypeChoicePending);
        } finally {
            gameData.manaAbilityActivationDepth--;
        }
        List<StackEntry> deferred = deferManaAbilityTriggers(gameData, stackBeforeTriggers, pendingBeforeTriggers);

        // Reversing the tap gives back no mana or life an effect made it cost.
        boolean revertable = costs.free();
        if (manaTypeChoicePending) {
            // A land whose type was overridden into several basic types stops to ask which colour to
            // add, so its mana does not exist yet. Recording now would log an activation with no
            // mana, and reverting it would untap the land while leaving the colour it went on to
            // produce floating in the pool.
            gameData.pendingRevertableManaActivation = new PendingManaActivation(
                    playerId, permanent.getId(), revertable ? poolBefore : null, creatureManaBefore, deferred,
                    manaTypesBefore, irreversibleTriggersBefore);
        } else if (revertable) {
            recordRevertableManaActivation(gameData, playerId, permanent.getId(), poolBefore, creatureManaBefore,
                    deferred, irreversibleTriggersBefore);
        } else {
            gameData.revertableManaActivations.clear();
        }

        mutationCoordinator.invalidateAllPlayerViews(gameData);
    }

    /**
     * Throws when {@code permanent} can't be tapped for mana because an effect took its abilities away (Deep Freeze) or
     * named it (Phyrexian Revoker): tapping it for mana is activating a mana ability it has.
     */
    private void validateHasTapManaAbility(GameData gameData, Permanent permanent) {
        // Granted mana abilities use activateAbility.
        if (gameQueryService.computeStaticBonus(gameData, permanent).losesAllAbilities()
                || gameData.losesAllAbilitiesByEffect(permanent)) {
            throw new IllegalStateException("Permanent has lost its abilities");
        }
        GameActionException.throwIfPresent(activationLegality.checkNameLock(gameData, permanent, true));
    }

    /**
     * Throws when {@code playerId} can't activate the {T} mana ability {@code permanent}'s basic land types give it: it
     * is a creature with summoning sickness, or an effect stops its {T} abilities (Serra Bestiary) or all of them.
     */
    private void validateIntrinsicManaAbilityActivation(GameData gameData, UUID playerId, Permanent permanent) {
        if (gameQueryService.isSummoningSickForTapCost(gameData, permanent, playerId)) {
            throw new IllegalStateException("Creature has summoning sickness");
        }
        if (gameQueryService.isLockedFromActivatingTapAbilities(gameData, permanent)) {
            throw new GameActionException(GameText.builder().text("Tap abilities of ")
                    .ref(FaceDownVisibility.ref(gameData, permanent)).text(" can't be activated").build());
        }
        GameActionException.throwIfPresent(activationLegality.checkPermanentLock(gameData, permanent, true));
        GameActionException.throwIfPresent(activationLegality.checkAbilityLock(gameData, playerId, permanent));
    }

    /**
     * What effects add to the {T} of a mana ability a permanent's basic land types give it: {@code tax} generic mana
     * (Oppressive Rays) and a number of life payments.
     */
    private record IntrinsicManaAbilityCosts(int tax, int lifePayments) {

        private boolean free() {
            return tax == 0 && lifePayments == 0;
        }
    }

    private IntrinsicManaAbilityCosts intrinsicManaAbilityCosts(GameData gameData, UUID playerId,
                                                                Permanent permanent) {
        int tax = castingCostService.getActivatedAbilityActivationTax(gameData, playerId, permanent, null, true);
        int lifePayments = (int) castingCostService.getActivatedAbilityAdditionalCosts(gameData, permanent).stream()
                .filter(cost -> cost instanceof PayLifeCost lifeCost
                        && lifePaymentAmount(gameData, playerId, permanent, lifeCost, 0) > 0)
                .count();
        return new IntrinsicManaAbilityCosts(tax, lifePayments);
    }

    private void payIntrinsicManaAbilityCosts(GameData gameData, UUID playerId, Permanent permanent,
                                              IntrinsicManaAbilityCosts costs) {
        if (costs.tax() > 0) {
            // A mana ability can't be copied, so a copy rider doesn't fire for it.
            payManaCost(new ManaCost("{0}"), gameData, playerId, abilityContext(gameData, playerId,
                    ManaPaidFor.ability(permanent, ManaPaidFor.AbilityKind.ACTIVATED)).withFiringRiders(Set.of()),
                    0, costs.tax(), null, null);
        }
        payAdditionalTapAbilityCosts(gameData, playerId, permanent);
    }

    /**
     * Adds the mana of tapping {@code permanent} for one of its basic land types, or asks for its color: of the type an
     * effect made it instead of its own when one did, and as the land-mana replacements change it.
     */
    private void addIntrinsicLandMana(GameData gameData, UUID playerId, Permanent permanent, boolean land,
                                      List<ManaColor> overriddenManaColors,
                                      Set<ManaColor> intrinsicBasicLandManaColors) {
        ManaPool manaPool = gameData.playerManaPools.get(playerId);
        // The mana the land adds records its source as it is added (CR 106.3).
        ManaProvenance sourceProvenance = manaAbilityManaSupport.provenanceOf(gameData, permanent);
        // Mana-production replacement effects are applied to the tapped permanent.
        int manaMultiplier = gameQueryService.manaProductionMultiplier(gameData, playerId, permanent);
        LandManaReplacementService.Resolution landManaReplacement = land
                ? landManaReplacementService.produce(gameData, playerId, permanent,
                        baseLandManaColors(overriddenManaColors, intrinsicBasicLandManaColors),
                        1,
                        ChoiceContext.ManaColorChoice.builder().playerId(playerId).provenance(sourceProvenance)
                                .build())
                : new LandManaReplacementService.Resolution.Unchanged();
        if (!(landManaReplacement instanceof LandManaReplacementService.Resolution.Unchanged)) {
            // The replacement service already added the replaced mana or asked for its color.
        } else if (!overriddenManaColors.isEmpty()) {
            // Land type is overridden — produce a new basic land type's mana instead of original
            if (overriddenManaColors.size() == 1) {
                manaPool.add(overriddenManaColors.getFirst(), manaMultiplier, sourceProvenance);
            } else {
                ChoiceContext.ManaColorChoice choiceContext = ChoiceContext.ManaColorChoice.builder()
                        .playerId(playerId).amount(manaMultiplier)
                        .provenance(sourceProvenance).sourcePermanentId(permanent.getId()).build();
                List<String> colors = overriddenManaColors.stream().map(Enum::name).toList();
                interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(
                        playerId, null, null, choiceContext, colors,
                        "Choose a color of mana to add."));
            }
        } else {
            if (intrinsicBasicLandManaColors.size() > 1) {
                ChoiceContext.ManaColorChoice choiceContext = ChoiceContext.ManaColorChoice.builder()
                        .playerId(playerId).amount(manaMultiplier)
                        .provenance(sourceProvenance).sourcePermanentId(permanent.getId()).build();
                interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(
                        playerId, null, null, choiceContext,
                        intrinsicBasicLandManaColors.stream().map(Enum::name).toList(),
                        "Choose a color of mana from a basic land type."));
            } else {
                for (ManaColor color : intrinsicBasicLandManaColors) {
                    int amount = manaMultiplier;
                    ManaColor effectiveColor = ManaProductionSupport.effectiveColor(gameData, playerId,
                            permanent, color);
                    ManaProvenance provenance = sourceProvenance;
                    if (gameQueryService.isArtifact(gameData, permanent)) {
                        provenance = provenance.withSpellCastTriggerSource(permanent.getId());
                    }
                    manaPool.add(effectiveColor, amount, provenance);
                }
            }
        }
    }

    /**
     * A permanent {@code playerId} taps for mana, as it is once its costs are paid and before its mana is added: whether
     * it is a land or a creature is what "taps a land for mana" and "taps a creature for mana" ask.
     */
    private record TappedForMana(UUID playerId, Permanent permanent, boolean land, boolean creature) {
    }

    private TappedForMana tappedForMana(GameData gameData, UUID playerId, Permanent permanent) {
        return new TappedForMana(playerId, permanent, gameQueryService.isLand(gameData, permanent),
                gameQueryService.isCreature(gameData, permanent));
    }

    /**
     * Emits the events of {@code tapped} tapped for mana through one of its basic land types, its mana added since
     * {@code manaBefore} or, with {@code choicePending}, still to be chosen: the land-tap watchers and those of the
     * resolved mana ability then see it once that choice is answered ({@code ManaChoiceSupport}).
     */
    private void emitTappedForMana(GameData gameData, TappedForMana tapped,
                                   Map<UUID, Map<ManaColor, Integer>> manaBefore, boolean choicePending) {
        UUID playerId = tapped.playerId();
        Permanent permanent = tapped.permanent();
        // Read once: the mana a triggered mana ability adds isn't mana the permanent produced.
        ProducedMana added = ProducedMana.between(manaBefore, gameData.manaByPlayer());
        ProducedMana produced = choicePending ? added.asPending() : added;
        if (!choicePending) {
            int manaProduced = manaDifference(manaBefore.get(playerId),
                    gameData.playerManaPools.get(playerId).getAllManaTotals());
            if (tapped.land()) {
                gameData.rulesEvents.occur(new TapEvent.LandTappedForMana(playerId, permanent.getId(), produced));
            }
            gameData.rulesEvents.separately(() -> gameData.rulesEvents.emit(
                    new SpellEvent.ManaAbilityResolved(permanent, playerId, manaProduced)));
        }
        if (tapped.creature()) {
            gameData.rulesEvents.occur(new TapEvent.CreatureTappedForMana(playerId, permanent.getId(), produced));
        }
        gameData.rulesEvents.occur(new TapEvent.SelfTappedForMana(permanent, playerId, produced));
        gameData.rulesEvents.occur(new TapEvent.PermanentTappedForMana(playerId, permanent, produced, true));
        gameData.rulesEvents.occur(new TapEvent.PermanentTappedForMana(playerId, permanent, produced, false));
        gameData.rulesEvents.occur(new TapEvent.BecameTapped(permanent, playerId, false));
    }

    private static int manaDifference(Map<ManaColor, Integer> before, Map<ManaColor, Integer> after) {
        return after.values().stream().mapToInt(Integer::intValue).sum()
                - before.values().stream().mapToInt(Integer::intValue).sum();
    }

    /**
     * Emits "[a player] activates an ability" for the mana ability a basic land type gives {@code permanent}
     * (CR 305.6), which taps for {@code colors}, once its costs are paid (CR 602.2b, 601.2i).
     */
    private void emitIntrinsicManaAbilityActivated(GameData gameData, UUID playerId, Permanent permanent,
                                                   UUID controllerId, List<ManaColor> colors) {
        ActivatedAbility ability = colors.size() == 1 ? ManaAbilities.tapFor(colors.getFirst())
                : new ActivatedAbility(true, null, List.of(new AwardManaOfColorsEffect(colors, 1)),
                        "{T}: Add one mana of a color of its basic land types.");
        StackEntry wouldBe = abilityStackEntryFactory.manaAbilityOfPermanent(gameData, permanent, playerId, ability,
                List.copyOf(ability.getEffects()), 0, null, null, null, null);
        spellEvents.activated(gameData, new SpellEvents.Activation(playerId, wouldBe, ability, permanent, controllerId,
                true, gameQueryService.isArtifact(gameData, permanent)));
    }

    /**
     * Moves the triggers a mana ability put on the stack since it held {@code stackBefore} objects to
     * {@link GameData#pendingManaAbilityTriggers} and returns all the ability deferred there since it held
     * {@code pendingBefore}.
     */
    private static List<StackEntry> deferManaAbilityTriggers(GameData gameData, int stackBefore, int pendingBefore) {
        if (gameData.stack.size() > stackBefore) {
            List<StackEntry> triggered = gameData.stack.subList(stackBefore, gameData.stack.size());
            gameData.pendingManaAbilityTriggers.addAll(triggered);
            triggered.clear();
        }
        return List.copyOf(gameData.pendingManaAbilityTriggers.subList(pendingBefore,
                gameData.pendingManaAbilityTriggers.size()));
    }

    private void payAdditionalTapAbilityCosts(GameData gameData, UUID playerId, Permanent permanent) {
        List<CostEffect> additionalCosts = castingCostService.getActivatedAbilityAdditionalCosts(gameData, permanent);
        if (additionalCosts.isEmpty()) {
            return;
        }

        List<PayLifeCost> lifeCosts = new ArrayList<>();
        for (CostEffect additionalCost : additionalCosts) {
            if (!(additionalCost instanceof PayLifeCost payLifeCost)) {
                throw new IllegalStateException("Unsupported additional cost for a direct tap ability");
            }
            lifeCosts.add(payLifeCost);
        }

        // Each payment is judged with the life the ones before it leave (CR 119.4); Karn's Sylex doesn't stop paying
        // life for a mana ability.
        PayLifeCostHandler handler = lifeCostHandler();
        CostContext context = activationCostContext(gameData, playerId, permanent.getCard(), permanent.getId());
        int total = 0;
        for (PayLifeCost lifeCost : lifeCosts) {
            GameActionException.throwIfPresent(handler.check(context, lifeCost, 0, true));
            total += Math.max(0, handler.amount(context, lifeCost, 0));
            GameActionException.throwIfPresent(handler.check(context, new PayLifeCost(total), 0, true));
        }
        for (PayLifeCost lifeCost : lifeCosts) {
            handler.pay(context, lifeCost, 0, CostObjects.NONE);
        }
    }

    /**
     * True when the mana activation just performed stopped to ask this player which colour of
     * ordinary mana to add, so its mana is still owed and the pool diff would measure nothing.
     *
     * <p>Restricted variants (flashback-only, creature-spells-only, subtype, fixed-colour menus) are
     * excluded: they pay into buckets {@link #recordRevertableManaActivation} does not read, so a
     * revert would untap the source without draining what it produced.
     */
    static boolean isAwaitingOwnManaColorChoice(GameData gameData, UUID playerId) {
        PendingInteraction.PermanentChoice playerChoice =
                gameData.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        if (playerChoice != null && playerId.equals(playerChoice.playerId())
                && playerChoice.context() instanceof PermanentChoiceContext.ManaAbilityAddToChosenPlayer chosen
                && chosen.anyColor()) {
            return true;
        }

        PendingInteraction.ColorChoice choice =
                gameData.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        if (choice == null || !playerId.equals(choice.playerId())) {
            return false;
        }
        if (choice.context() instanceof ChoiceContext.DevotionManaColorChoice) {
            return true;
        }
        if (choice.context() instanceof ChoiceContext.CommanderCounterManaColorChoice) {
            return true;
        }
        if (choice.context() instanceof ChoiceContext.TreasureManaColorChoice) {
            return true;
        }
        if (choice.context() instanceof ChoiceContext.RestrictedManaColorChoice) {
            return true;
        }
        if (choice.context() instanceof ChoiceContext.CommanderManaColorChoice) {
            return true;
        }
        if (choice.context() instanceof ChoiceContext.ReplacementEffectOrder order
                && order.event() instanceof LandManaEvent) {
            return true;
        }
        if (!(choice.context() instanceof ChoiceContext.ManaColorChoice manaChoice)) {
            return false;
        }
        return manaChoice.restrictedToCreatureSubtype() == null
                && !manaChoice.flashbackOnly()
                && !manaChoice.instantSorceryOnly()
                && !manaChoice.creatureSpellOnly()
                && !manaChoice.creatureSpellOrAbilityOnly()
                && !manaChoice.abilityOnly()
                && !manaChoice.artifactSpellOrAbilityOnly()
                && manaChoice.fixedColorOptions() == null;
    }

    /** Per-color snapshot of the plain pool, for computing what a mana activation added. */
    static EnumMap<ManaColor, Integer> snapshotPoolColors(ManaPool pool) {
        EnumMap<ManaColor, Integer> snapshot = new EnumMap<>(ManaColor.class);
        for (ManaColor color : ManaColor.values()) {
            snapshot.put(color, pool.get(color));
        }
        return snapshot;
    }

    static EnumMap<ManaColor, Integer> snapshotCreatureManaColors(ManaPool pool) {
        EnumMap<ManaColor, Integer> snapshot = new EnumMap<>(ManaColor.class);
        for (ManaColor color : ManaColor.values()) {
            snapshot.put(color, pool.getSourceMana(ManaSourceTrait.CREATURE, color));
        }
        return snapshot;
    }

    /**
     * Completes an activation that tapped its source and then stopped for a colour choice: the
     * parked snapshot is diffed against the pool now that the chosen mana has landed. Called by the
     * colour-choice answer handler, which is the first moment the produced mana exists.
     *
     * <p>A standalone activation (no payment in progress) whose triggers are about to go on the
     * stack is not recorded: a trigger on the stack can't be taken back, so the activation leaves
     * the cancel-casting undo window, as one that finishes without a prompt does.
     */
    public static void completeParkedManaActivation(GameData gameData, PendingManaActivation parked) {
        if (parked.standalone() && !parked.deferredTriggers().isEmpty()) {
            return;
        }
        if (parked.poolBefore() != null) {
            recordRevertableManaActivation(gameData, parked.playerId(), parked.permanentId(),
                    parked.poolBefore(), parked.creatureManaBefore(), parked.deferredTriggers(),
                    parked.irreversibleManaTriggersBefore());
        }
    }

    /**
     * Logs a completed pure mana activation (source tapped, mana added, nothing else) into
     * {@link GameData#revertableManaActivations} so the MTGO-style cancel-casting UI can undo it. One whose triggered
     * mana abilities did what taking the mana back wouldn't undo, counted in {@link GameData#irreversibleManaTriggers}
     * since it was {@code irreversibleTriggersBefore}, can't be undone alone, so it closes the undo window instead: a
     * reversed mana ability takes what it triggered back with it (CR 734.1).
     */
    static void recordRevertableManaActivation(GameData gameData, UUID playerId, UUID permanentId,
                                                       EnumMap<ManaColor, Integer> poolBefore,
                                                       EnumMap<ManaColor, Integer> creatureManaBefore,
                                                       List<StackEntry> deferredTriggers,
                                                       int irreversibleTriggersBefore) {
        if (gameData.irreversibleManaTriggers != irreversibleTriggersBefore) {
            gameData.revertableManaActivations.clear();
            return;
        }
        ManaPool pool = gameData.playerManaPools.get(playerId);
        EnumMap<ManaColor, Integer> manaAdded = new EnumMap<>(ManaColor.class);
        EnumMap<ManaColor, Integer> creatureManaAdded = new EnumMap<>(ManaColor.class);
        for (ManaColor color : ManaColor.values()) {
            int added = pool.get(color) - poolBefore.getOrDefault(color, 0);
            if (added > 0) {
                manaAdded.put(color, added);
            }
            int creatureAdded = pool.getSourceMana(ManaSourceTrait.CREATURE, color) - creatureManaBefore.getOrDefault(color, 0);
            if (creatureAdded > 0) {
                creatureManaAdded.put(color, creatureAdded);
            }
        }
        if (manaAdded.isEmpty() && deferredTriggers.isEmpty()) {
            return;
        }
        gameData.revertableManaActivations.add(new ManaActivation(
                playerId, permanentId, manaAdded, creatureManaAdded, List.copyOf(deferredTriggers)));
    }

    /**
     * Undoes this player's still-revertable mana-ability activations: untaps each recorded
     * source, drains the mana it produced, and removes its deferred triggers. Entries are
     * processed newest-first and skipped (dropped without reverting) when the produced mana
     * is no longer in the pool or the source is no longer tapped — a safety net in case the
     * mana was spent through a path that didn't clear the log.
     */
    public void revertManaActivations(GameData gameData, Player player) {
        UUID playerId = player.getId();
        ManaPool pool = gameData.playerManaPools.get(playerId);
        boolean revertedAny = false;

        // An activation still waiting on its colour choice owes mana that does not exist yet, so it
        // can neither be reverted nor left behind to attach itself to a later prompt.
        if (gameData.pendingRevertableManaActivation != null
                && playerId.equals(gameData.pendingRevertableManaActivation.playerId())) {
            gameData.pendingRevertableManaActivation = null;
        }

        List<ManaActivation> activations = gameData.revertableManaActivations;
        for (int i = activations.size() - 1; i >= 0; i--) {
            ManaActivation activation = activations.get(i);
            if (!playerId.equals(activation.playerId())) {
                continue;
            }
            activations.remove(i);

            Permanent source = gameQueryService.findPermanentById(gameData, activation.permanentId());
            boolean poolStillHasMana = pool != null && activation.manaAdded().entrySet().stream()
                    .allMatch(e -> pool.get(e.getKey()) >= e.getValue());
            if (source == null || !source.isTapped() || !poolStillHasMana) {
                continue;
            }

            // Taking the activation back undoes its tap cost: the permanent doesn't become untapped as a game
            // event, so nothing triggers, no duration ends (all of them saw it tapped only by this activation) and
            // a stun counter on it stays.
            source.reverseTap();
            for (Map.Entry<ManaColor, Integer> e : activation.manaAdded().entrySet()) {
                int creatureMana = Math.min(Math.min(e.getValue(),
                        activation.creatureManaAdded().getOrDefault(e.getKey(), 0)), pool.getSourceMana(ManaSourceTrait.CREATURE, e.getKey()));
                pool.removeCreatureMana(e.getKey(), creatureMana);
                for (int n = creatureMana; n < e.getValue(); n++) {
                    pool.remove(e.getKey());
                }
            }
            gameData.pendingManaAbilityTriggers.removeAll(activation.deferredTriggers());
            revertedAny = true;
        }

        if (revertedAny) {
            String logEntry = player.getUsername() + " cancels — mana abilities reverted.";
            gameLogService.append(gameData, GameLog.text(logEntry));
            log.info("Game {} - {} reverts their mana ability activations", gameData.id, player.getUsername());
        }
        mutationCoordinator.invalidateAllPlayerViews(gameData);
    }

    /**
     * Taps a land the player does not control for mana (Piracy). Legal only while the player is marked in
     * floating {@link MayTapLandsYouDontControlForSpellsUntilEndOfTurnEffect}. The produced mana carries the
     * {@link ManaRestriction.Spells} restriction, so it can be spent only to cast spells.
     *
     * @param gameData     the current game state
     * @param player       the player tapping the foreign land
     * @param permanentId  the id of the land to tap (on any battlefield)
     * @throws IllegalStateException if the player may not tap foreign lands, the permanent is not a land
     *                               the player fails to control, it is already tapped, or has no mana ability
     */
    public void tapForeignLandForMana(GameData gameData, Player player, UUID permanentId) {
        UUID playerId = player.getId();
        if (!gameData.hasFloatingEffectOnPlayer(playerId, MayTapLandsYouDontControlForSpellsUntilEndOfTurnEffect.class)) {
            throw new IllegalStateException("You may not tap lands you don't control");
        }

        Permanent permanent = null;
        UUID controllerId = null;
        for (Map.Entry<UUID, List<Permanent>> entry : gameData.playerBattlefields.entrySet()) {
            for (Permanent candidate : entry.getValue()) {
                if (candidate.getId().equals(permanentId)) {
                    permanent = candidate;
                    controllerId = entry.getKey();
                }
            }
        }
        if (permanent == null) {
            throw new IllegalStateException("Land not found");
        }
        if (playerId.equals(controllerId)) {
            throw new IllegalStateException("You control that land; tap it normally");
        }
        if (!permanent.getCard().hasType(CardType.LAND)) {
            throw new IllegalStateException("Permanent is not a land");
        }
        if (permanent.isTapped()) {
            throw new IllegalStateException("Land is already tapped");
        }
        if (permanent.isTapRestrictedUnlessAttacking()) {
            throw new IllegalStateException("Land can't become tapped unless it is attacking");
        }
        if (gameQueryService.isSummoningSickForTapCost(gameData, permanent, playerId)) {
            throw new IllegalStateException("Creature has summoning sickness");
        }
        validateHasTapManaAbility(gameData, permanent);
        // The mana of a land's basic land types (CR 305.6), or of the land types an effect set (CR 305.7).
        List<ManaColor> overriddenManaColors = gameQueryService.getOverriddenLandManaColors(gameData, permanent);
        if (overriddenManaColors.isEmpty()) {
            overriddenManaColors = List.copyOf(gameQueryService.intrinsicBasicLandManaColors(gameData, permanent));
        }
        ManaColor overriddenManaColor = overriddenManaColors.size() == 1 ? overriddenManaColors.getFirst() : null;
        if (overriddenManaColors.isEmpty()) {
            List<ActivatedAbility> abilities = getEffectiveActivatedAbilities(gameData, permanent);
            for (int i = 0; i < abilities.size(); i++) {
                ActivatedAbility manaAbility = abilities.get(i);
                if (!manaAbility.isRequiresTap() || !isManaAbility(manaAbility)) continue;
                int abilityIndex = i;
                Permanent land = permanent;
                // Every unit the land's ability adds can be spent only to cast spells, as it is added; mana a
                // color choice adds later is spells-only through its choice below.
                gameData.playerManaPools.get(playerId).producing(
                        ManaProduction.restrictedTo(new ManaRestriction.Spells()),
                        () -> activateAbilityInternalImpl(gameData, player, land, requestFor(land, abilityIndex).build()));
                if (gameData.interaction.activeInteraction() instanceof PendingInteraction.ColorChoice pending
                        && pending.context() instanceof ChoiceContext.ManaColorChoice colorChoice) {
                    gameData.interaction.clearAwaitingInput();
                    // One color for all of the land's mana, as its own choice was; the tap triggers waiting on the
                    // type it produced resolve once it is chosen (CR 106.12a).
                    interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(
                            pending.playerId(), pending.permanentId(), pending.etbTargetId(),
                            new ChoiceContext.SpellOnlyManaColorChoice(colorChoice.playerId(),
                                    colorChoice.provenance(), colorChoice.amount() * colorChoice.manaPerPick(), false)
                                    .withRiders(colorChoice.riders()),
                            pending.keys(), "Choose a color of mana to add (spells only)."));
                }
                mutationCoordinator.invalidateAllPlayerViews(gameData);
                return;
            }
            throw new IllegalStateException("Land has no mana ability");
        }
        validateIntrinsicManaAbilityActivation(gameData, playerId, permanent);

        IntrinsicManaAbilityCosts costs = intrinsicManaAbilityCosts(gameData, playerId, permanent);
        if (askManaAbilityLifeCostFirst(gameData, playerId, costs.lifePayments(),
                new GameData.ManaAbilityLifeCostReplay(player, permanent.getId()))) {
            return;
        }
        int stackBeforeTriggers = gameData.stack.size();
        int pendingBeforeTriggers = gameData.pendingManaAbilityTriggers.size();
        int irreversibleTriggersBefore = gameData.irreversibleManaTriggers;
        boolean manaTypeChoicePending;
        Map<UUID, Map<ManaColor, Integer>> manaTypesBefore;
        gameData.manaAbilityActivationDepth++;
        try {
            payIntrinsicManaAbilityCosts(gameData, playerId, permanent, costs);
            permanent.tap();
            emitIntrinsicManaAbilityActivated(gameData, playerId, permanent, controllerId, overriddenManaColors);

            ManaPool manaPool = gameData.playerManaPools.get(playerId);
            manaTypesBefore = gameData.manaByPlayer();
            TappedForMana tapped = tappedForMana(gameData, playerId, permanent);
            PendingInteraction promptBefore = gameData.interaction.activeInteraction();
            ManaProvenance landProvenance = manaAbilityManaSupport.provenanceOf(gameData, permanent);
            LandManaReplacementService.Resolution landManaReplacement = landManaReplacementService.produce(gameData,
                    playerId, permanent,
                    baseLandManaColors(overriddenManaColors, Set.of()),
                    1,
                    ChoiceContext.ManaColorChoice.builder().playerId(playerId).provenance(landProvenance).build(),
                    true);
            if (landManaReplacement instanceof LandManaReplacementService.Resolution.Unchanged) {
                int manaMultiplier = gameQueryService.manaProductionMultiplier(gameData, playerId, permanent);
                if (overriddenManaColors.size() > 1) {
                    interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(
                            playerId, null, null,
                            new ChoiceContext.SpellOnlyManaColorChoice(playerId, landProvenance, manaMultiplier, false),
                            overriddenManaColors.stream().map(Enum::name).toList(),
                            "Choose a color of mana to add (spells only)."));
                } else {
                    addForeignLandMana(manaPool, ManaProductionSupport.effectiveColor(gameData, playerId,
                                    permanent, overriddenManaColor), manaMultiplier, landProvenance);
                }
            }

            gameLogService.append(gameData,
                    GameLog.playerTaps(player.getUsername(), permanent.getCard(), " for mana (Piracy)."));
            log.info("Game {} - {} taps foreign land {} for mana", gameData.id, player.getUsername(),
                    permanent.getCard().getName());

            // The land's color, or the order of the replacements of its mana, is still asked for.
            manaTypeChoicePending = gameData.interaction.activeInteraction() instanceof PendingInteraction.ColorChoice
                    && gameData.interaction.activeInteraction() != promptBefore;
            emitTappedForMana(gameData, tapped, manaTypesBefore, manaTypeChoicePending);
        } finally {
            gameData.manaAbilityActivationDepth--;
        }
        List<StackEntry> deferred = deferManaAbilityTriggers(gameData, stackBeforeTriggers, pendingBeforeTriggers);
        if (manaTypeChoicePending) {
            // Its spells-only mana isn't in the pool a reversed activation drains, so it can't be reversed.
            gameData.pendingRevertableManaActivation = new PendingManaActivation(playerId, permanent.getId(), null, null,
                    deferred, manaTypesBefore, irreversibleTriggersBefore);
        } else if (!costs.free()) {
            // Mana paid for it may be mana of an earlier activation, so none of those can be reversed any more.
            gameData.revertableManaActivations.clear();
        }

        mutationCoordinator.invalidateAllPlayerViews(gameData);
    }

    /**
     * Adds mana from a land tapped through Piracy, which can be spent only to cast spells, recording the land as
     * {@link ManaAbilityManaSupport#provenanceOf} describes it ({@code provenance}, CR 106.3).
     */
    private static void addForeignLandMana(ManaPool manaPool, ManaColor color, int amount,
                                           ManaProvenance provenance) {
        if (amount <= 0) {
            return;
        }
        new ManaRestriction.Spells().applyTo(manaPool, color, amount, provenance);
    }

    /**
     * Pays 1 life to add {@code {C}} to the player's mana pool (Channel). This is a mana ability special
     * action, legal only while the player is marked in
     * a {@link MayPayLifeForColorlessManaEffect} floating effect and only if they have at least 1 life.
     *
     * @param gameData the current game state
     * @param player   the player paying life for mana
     * @throws IllegalStateException if the player may not pay life for mana this turn or has less than 1 life
     */
    /**
     * CR 605.3a and CR 616.1: before a mana ability (a land tapped for mana), or Channel's "pay 1 life: add {C}",
     * pays its {@code lifePayments} life costs, asks the death replacement questions of the Lich's Duel Mastery
     * those payments would sacrifice instead (paying life is losing it, CR 119.4). When one is asked, nothing is
     * tapped or paid and {@code replay} is stored; the ability is activated again once every answer is in
     * ({@link #activateManaAbilityAgainAfterLifeCostAnswers}), and the life payment's sacrifice consumes the answers.
     *
     * @return {@code true} when the activation stopped to ask
     */
    private boolean askManaAbilityLifeCostFirst(GameData gameData, UUID playerId, int lifePayments,
                                                GameData.ManaAbilityLifeCostReplay replay) {
        List<com.github.laxika.magicalvibes.model.DepartureIntent> sacrifices = lifePayments > 0
                ? lifeSupport.successiveLifeLossSacrifices(gameData, playerId, lifePayments) : List.of();
        if (sacrifices.isEmpty() || !departureService.askBeforePayment(gameData,
                com.github.laxika.magicalvibes.model.DepartureBatch.of(sacrifices))) {
            return false;
        }
        gameData.pendingDeathReplacementChoiceReplay = replay;
        mutationCoordinator.invalidateAllPlayerViews(gameData);
        return true;
    }

    /**
     * Activates again the mana ability {@link #askManaAbilityLifeCostFirst} stopped, once every death replacement it
     * asked about is chosen: the land tapped for mana, or Channel's life paid for {C}. One activated during a payment
     * prompt asked in front of that prompt, so the prompt is active again while it completes (CR 605.3a).
     */
    public void activateManaAbilityAgainAfterLifeCostAnswers(GameData gameData,
                                                             GameData.ManaAbilityLifeCostReplay replay) {
        boolean nested = gameData.interaction.activeInteraction() == null
                && interactionHandlerRegistry.resumeSuspended(gameData);
        if (nested) {
            gameData.interaction.openNestedPromptWindow();
        }
        try {
            if (replay.permanentId() == null) {
                payLifeForColorlessMana(gameData, replay.player());
                return;
            }
            List<Permanent> battlefield = gameData.playerBattlefields.getOrDefault(replay.player().getId(), List.of());
            int permanentIndex = -1;
            for (int i = 0; i < battlefield.size(); i++) {
                if (battlefield.get(i).getId().equals(replay.permanentId())) {
                    permanentIndex = i;
                    break;
                }
            }
            if (permanentIndex < 0) {
                if (gameQueryService.findPermanentById(gameData, replay.permanentId()) == null) {
                    throw new IllegalStateException("The permanent tapped for mana left the battlefield");
                }
                tapForeignLandForMana(gameData, replay.player(), replay.permanentId());
                return;
            }
            tapPermanent(gameData, replay.player(), permanentIndex);
        } finally {
            if (nested) {
                gameData.interaction.closeNestedPromptWindow();
            }
        }
    }

    public void payLifeForColorlessMana(GameData gameData, Player player) {
        UUID playerId = player.getId();
        if (!gameData.hasFloatingEffectOnPlayer(playerId, MayPayLifeForColorlessManaEffect.class)) {
            throw new IllegalStateException("You may not pay life for mana");
        }
        if (!gameQueryService.canPlayerLoseLife(gameData, playerId)) {
            throw new IllegalStateException("You can't pay life while your life total can't change");
        }

        int life = gameData.getLife(playerId);
        if (life < 1) {
            throw new IllegalStateException("Not enough life to pay (need 1, have " + life + ")");
        }
        if (askManaAbilityLifeCostFirst(gameData, playerId, 1, new GameData.ManaAbilityLifeCostReplay(player, null))) {
            return;
        }

        lifeSupport.applyLifePayment(gameData, playerId, 1, "Channel");
        gameData.playerManaPools.get(playerId).add(ManaColor.COLORLESS, 1);

        String logEntry = player.getUsername() + " pays 1 life to add {C} (Channel).";
        gameLogService.append(gameData, GameLog.text(logEntry));
        log.info("Game {} - {} pays 1 life for colorless mana", gameData.id, player.getUsername());

        mutationCoordinator.invalidateAllPlayerViews(gameData);
    }

    /**
     * Pays {@code {1}} for a Guardian Angel target's next-damage prevention shield. This is a
     * repeatable special action available to the Guardian Angel spell's controller until cleanup.
     */
    public void payGuardianAngel(GameData gameData, Player player, UUID targetId) {
        UUID playerId = player.getId();
        boolean permitted = gameData.floatingPlayerEffects(playerId, GuardianAngelPermissionEffect.class).stream()
                .anyMatch(permission -> targetId.equals(((GuardianAngelPermissionEffect) permission).targetId()));
        if (!permitted) {
            throw new IllegalStateException("You may not pay for Guardian Angel prevention to that target");
        }

        Permanent target = gameQueryService.findPermanentById(gameData, targetId);
        if (target == null && !gameData.playerIds.contains(targetId)) {
            throw new IllegalStateException("Guardian Angel's target is no longer available");
        }

        ManaPool pool = gameData.playerManaPools.get(playerId);
        ManaCost cost = new ManaCost("{1}");
        ManaSpendContext context = pool == null ? null
                : abilityContext(gameData, playerId, new ManaPaidFor.SpecialAction());
        if (pool == null || !cost.canPayForSpecialAction(pool, context)) {
            throw new IllegalStateException("Not enough mana to pay for Guardian Angel prevention");
        }
        cost.payForSpecialAction(pool, context);

        if (target != null) {
            gameData.addEffectOnPermanent("Guardian Angel", null, playerId,
                    PreventDamageEffect.to(Subjects.named(target.getId())).preventingNext(1), target.getId(),
                    Duration.UNTIL_END_OF_TURN);
        } else if (gameData.playerIds.contains(targetId)) {
            gameData.addShield("Guardian Angel", null, playerId, null,
                    PreventDamageEffect.to(Subjects.player(targetId)).preventingNext(1), Duration.UNTIL_END_OF_TURN);
        }

        gameLogService.append(gameData, GameLog.text(
                player.getUsername() + " pays {1} for Guardian Angel prevention."));
        log.info("Game {} - {} pays {1} for Guardian Angel prevention to target {}",
                gameData.id, player.getUsername(), targetId);
        // CR 117.4: the opponent's earlier pass does not carry over past this action, so the
        // stack resolves only after all players pass again in succession.
        gameData.priorityPassedBy.clear();
        mutationCoordinator.invalidateAllPlayerViews(gameData);
    }

    /**
     * Special action (CR 116.2c): pays one outstanding "unless [that player] pays [cost] before that
     * step" obligation — Quenchable Fire's, Sabertooth Cobra's, Nafs Asp's — from {@code sourceCardId} against
     * {@code affectedId}, so its delayed ability won't trigger. Uses no stack; the player keeps
     * priority (CR 116.3), and earlier passes no longer count as passing in succession (CR 117.4).
     *
     * @throws IllegalStateException if {@code player} owes no such obligation or can't pay its cost
     */
    public void payDelayedTriggerCost(GameData gameData, Player player, UUID sourceCardId, UUID affectedId) {
        UUID playerId = player.getId();
        GameActionAvailabilityService.DelayedTriggerPayment payment = actionAvailabilityService
                .getDelayedTriggerPaymentsOwedBy(gameData, playerId).stream()
                .filter(p -> p.sourceCard().getId().equals(sourceCardId) && p.affectedId().equals(affectedId))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No unpaid delayed-trigger obligation to pay"));
        ManaPool pool = gameData.playerManaPools.get(playerId);
        ManaCost cost = new ManaCost(payment.manaCost());
        if (pool == null) {
            throw new IllegalStateException("Not enough mana to pay " + payment.manaCost()
                    + " for " + payment.sourceCard().getName());
        }
        ManaSpendContext context = abilityContext(gameData, playerId, new ManaPaidFor.SpecialAction());
        if (!cost.canPayForSpecialAction(pool, context)) {
            throw new IllegalStateException("Not enough mana to pay " + payment.manaCost()
                    + " for " + payment.sourceCard().getName());
        }
        cost.payForSpecialAction(pool, context);
        removeFirstListed(gameData.temporaryGlobalTriggeredAbilities, payment.obligation());
        gameData.revertableManaActivations.clear();
        gameData.priorityPassedBy.clear();
        gameLogService.append(gameData, GameLog.textCardText(
                player.getUsername() + " pays " + payment.manaCost() + " so ",
                payment.sourceCard(), "'s delayed ability won't trigger."));
        log.info("Game {} - {} pays {} to cancel {}'s delayed ability", gameData.id, player.getUsername(),
                payment.manaCost(), payment.sourceCard().getName());
        mutationCoordinator.invalidateAllPlayerViews(gameData);
    }

    private static void removeFirstListed(List<TemporaryGlobalTriggeredAbility> list,
                                          TemporaryGlobalTriggeredAbility delayed) {
        synchronized (list) {
            for (int i = 0; i < list.size(); i++) {
                if (list.get(i) == delayed) {
                    list.remove(i);
                    return;
                }
            }
        }
    }

    /**
     * Activates the ability {@code request} names of the permanent its {@link ActivationSource.OnBattlefield} names:
     * one the player controls, or another player's whose ability there the player may reach
     * ({@link #requireReachableAbility}). The request may name the objects that pay the ability's costs
     * ({@link #activateAbilityInternalImpl}); those it doesn't name are chosen as it is activated. Every activation of
     * a permanent's ability comes through here, from {@link AbilityActivationPipeline#activate}.
     */
    public void activateAbility(GameData gameData, Player player, ActivationRequest request) {
        if (!(request.source() instanceof ActivationSource.OnBattlefield onBattlefield)) {
            throw new IllegalArgumentException("Not a permanent's ability: " + request.source());
        }
        Permanent source = gameQueryService.findPermanentById(gameData, onBattlefield.permanentId());
        if (source == null) {
            throw new IllegalStateException("Invalid permanent");
        }
        requireReachableAbility(gameData, player.getId(), source, request.abilityIndex());
        activateAbilityInternalImpl(gameData, player, source, request);
    }

    /** A request to activate the ability at {@code abilityIndex} of {@code source}, a permanent. */
    private static ActivationRequest.Builder requestFor(Permanent source, Integer abilityIndex) {
        return ActivationRequest.from(new ActivationSource.OnBattlefield(source.getId())).abilityIndex(abilityIndex);
    }

    /**
     * Throws unless {@code playerId} can reach the ability at {@code abilityIndex} of {@code source}: every ability
     * of a source the player controls, and on any other permanent only one flagged
     * {@link ActivatedAbility#isActivatableByAnyPlayer()} or {@link ActivatedAbility#isActivatableOnlyByOwner()} (its
     * owner may activate it while another player controls it). Narrower restrictions on who may activate it (owner
     * only, opponents only) are checked by the activation itself.
     */
    public void requireReachableAbility(GameData gameData, UUID playerId, Permanent source, Integer abilityIndex) {
        if (playerId.equals(gameQueryService.findPermanentController(gameData, source.getId()))) {
            return;
        }
        List<ActivatedAbility> abilities = getEffectiveActivatedAbilities(gameData, source);
        int idx = abilityIndex != null ? abilityIndex : 0;
        if (idx < 0 || idx >= abilities.size() || !(abilities.get(idx).isActivatableByAnyPlayer()
                || abilities.get(idx).isActivatableOnlyByOwner())) {
            throw new IllegalStateException("You cannot activate that ability");
        }
    }

    /**
     * The value a sacrifice cost that tracks the sacrificed permanent snapshots into the ability's xValue: its mana value,
     * power, toughness or number of mana symbols of one color (when several are tracked, the last of those wins).
     */
    private int trackedSacrificeValue(GameData gameData, SacrificePermanentCost cost, Permanent sacrificed) {
        Integer value = sacrificePermanentCostHandler().xValueOf(
                CostContext.activation(gameData, new Player(null, null), null, null), cost, List.of(sacrificed));
        return value == null ? 0 : value;
    }

    private SacrificePermanentCostHandler sacrificePermanentCostHandler() {
        return (SacrificePermanentCostHandler) costHandlerRegistry.handlerFor(SacrificePermanentCost.creature());
    }

    private Integer trackedSacrificedManaValue(GameData gameData, CardEffect costEffect, Permanent chosen) {
        if (costEffect instanceof SacrificePermanentCost cost && cost.trackSacrificedManaValue()) {
            return gameQueryService.getPermanentManaValue(gameData, chosen);
        }
        if (costEffect instanceof UnattachEquipmentFromSourceCost) {
            return gameQueryService.getPermanentManaValue(gameData, chosen);
        }
        return null;
    }

    /**
     * Resolves {@code ability}, a mana ability of {@code card} activated from a graveyard, now (CR 605.3b): adds the
     * mana it makes, or asks for the color of the mana of any color it makes.
     */
    void resolveCardManaAbility(GameData gameData, Player player, Card card,
                                             ActivatedAbility ability, int xValue) {
        UUID playerId = player.getId();
        ManaPool pool = gameData.playerManaPools.get(playerId);
        AmountContext context = new AmountContext(playerId, null, null, xValue, 0, false, null, List.of(), card);
        for (CardEffect effect : ability.getEffects()) {
            if (effect instanceof AwardManaEffect awardMana) {
                int amount = amountEvaluationService.evaluate(gameData, awardMana.amount(), context);
                if (amount > 0) {
                    ManaProductionSupport.add(gameData, playerId, pool, awardMana.color(), amount);
                }
            } else if (effect instanceof AwardAnyColorManaEffect anyColor) {
                int amount = amountEvaluationService.evaluate(gameData, anyColor.amount(), context);
                AnyColorManaChoiceSupport.beginColorChoice(interactionHandlerRegistry, gameQueryService, gameData, playerId,
                        anyColor, amount, null, card);
            }
        }
        mutationCoordinator.invalidateAllPlayerViews(gameData);
    }

    /**
     * The activation of {@code ability}, a mana ability of {@code card} activated from {@code sourceZone} (a graveyard,
     * a hand), now that its costs are paid (CR 602.2b, 601.2i), with the entry it would have been on the stack: an
     * ability of a card that isn't a permanent. The "whenever [a player] activates an ability" abilities it triggers
     * wait for the next time a player would receive priority, as a mana ability's do (CR 603.3).
     */
    void emitManaAbilityActivatedOffBattlefield(GameData gameData, UUID playerId, Card card,
                                                        ActivatedAbility ability, List<CardEffect> abilityEffects,
                                                        int xValue, Zone sourceZone) {
        List<CardEffect> effects = abilityEffects.stream()
                .filter(effect -> !(effect instanceof CostEffect))
                .toList();
        StackEntry wouldBe = new StackEntry(StackEntryType.ACTIVATED_ABILITY, card, playerId,
                card.getName() + "'s ability", new ArrayList<>(effects), xValue, null, Map.of());
        wouldBe.setSourceZone(sourceZone);
        int stackBefore = gameData.stack.size();
        spellEvents.activated(gameData, new SpellEvents.Activation(playerId, wouldBe, ability, null, playerId, true));
        if (gameData.stack.size() > stackBefore) {
            List<StackEntry> triggered = gameData.stack.subList(stackBefore, gameData.stack.size());
            gameData.pendingManaAbilityTriggers.addAll(triggered);
            triggered.clear();
        }
    }

    /**
     * Makes the activation of {@code context}'s ability again once the opponent who chooses its second target has
     * chosen {@code chosenTargetId}.
     * The answer's checks (the chooser, the source still on the battlefield) were made before its prompt closed.
     */
    public void handleOpponentChosenTarget(GameData gameData, UUID chosenTargetId,
                                            PermanentChoiceContext.ActivatedAbilityOpponentTarget context) {
        Permanent sourcePermanent = gameQueryService.findPermanentById(gameData, context.sourcePermanentId());
        Player activatingPlayer = new Player(context.activatingPlayerId(),
                gameData.playerIdToName.get(context.activatingPlayerId()));
        List<UUID> targetIds = List.of(context.firstTargetId(), chosenTargetId);
        activateAbilityInternalImpl(gameData, activatingPlayer, sourcePermanent,
                requestFor(sourcePermanent, context.abilityIndex()).xValue(context.xValue())
                        .targetId(context.firstTargetId()).targetZone(context.targetZone()).targetIds(targetIds)
                        .opponentTargetChosen(true).build());
    }

    /**
     * Makes the activation of {@code context}'s ability again once the opponent who chooses its only target has
     * chosen {@code chosenTargetId}.
     * The answer's checks (the chooser, the source still on the battlefield) were made before its prompt closed.
     */
    public void handleSoleOpponentChosenTarget(GameData gameData, UUID chosenTargetId,
                                                PermanentChoiceContext.ActivatedAbilitySoleOpponentTarget context) {
        Permanent sourcePermanent = gameQueryService.findPermanentById(gameData, context.sourcePermanentId());
        Player activatingPlayer = new Player(context.activatingPlayerId(),
                gameData.playerIdToName.get(context.activatingPlayerId()));
        activateAbilityInternalImpl(gameData, activatingPlayer, sourcePermanent,
                requestFor(sourcePermanent, context.abilityIndex()).xValue(context.xValue())
                        .targetId(chosenTargetId).targetZone(context.targetZone())
                        .opponentTargetChosen(true).build());
    }

    /**
     * Callback for when a player has chosen a card of their hand to pay an activated ability's hand-card cost (e.g.
     * {@link DiscardCardTypeCost}): the activation {@link GameData#pendingActivation} holds is made again with the card
     * added, asking for the next one until the cost has all it takes; only then is anything paid.
     *
     * @param gameData  the current game state
     * @param player    the player who chose the card
     * @param cardIndex index of the chosen card in the player's hand
     * @throws IllegalStateException if there is no pending ability activation or the player is not the one who
     *                               should be choosing; an index that isn't an option asks again
     */
    public void handleActivatedAbilityDiscardCostChosen(GameData gameData, Player player, int cardIndex) {
        PendingInteraction.DiscardCostChoice cardChoice =
                gameData.interaction.activeInteraction(PendingInteraction.DiscardCostChoice.class);
        if (cardChoice == null || !player.getId().equals(cardChoice.playerId())) {
            throw new IllegalStateException("Not your turn to choose");
        }
        abilityActivationPipeline.answerHandCardCost(gameData, player, cardChoice, cardIndex);
        if (!gameData.interaction.isAwaitingInput()) {
            triggeredAbilityQueueService.beginStackDoorChoices(gameData);
        }
    }

    /**
     * The card at {@code cardIndex} of the player's graveyard, chosen to pay a "exile a card from your graveyard" cost:
     * the activation {@link GameData#pendingActivation} holds is made again with it.
     */
    public void handleActivatedAbilityGraveyardExileCostChosen(GameData gameData, Player player, int cardIndex) {
        PendingInteraction.GraveyardExileCostChoice choice =
                gameData.interaction.activeInteraction(PendingInteraction.GraveyardExileCostChoice.class);
        if (choice == null) {
            throw new IllegalStateException("Not awaiting graveyard exile cost choice");
        }
        if (!choice.validIndices().contains(cardIndex)) {
            throw new IllegalStateException("Invalid graveyard card index");
        }
        abilityActivationPipeline.answerCost(gameData, player,
                key -> CostPayment.graveyardCards(key, List.of(cardIndex)));
    }

    /**
     * The hand cards {@code cardIds}, chosen to be revealed for a hand-reveal cost: checked against the cost, then the
     * activation {@link GameData#pendingActivation} holds is made again with them, named by their hand indices.
     */
    public void handleActivatedAbilityRevealCardsChosen(
            GameData gameData, Player player,
            PendingInteraction.RevealAnyNumberOfCardsFromHandChoice choice,
            List<UUID> cardIds) {
        PendingInteraction.RevealAnyNumberOfCardsFromHandChoice activeChoice =
                gameData.interaction.activeInteraction(PendingInteraction.RevealAnyNumberOfCardsFromHandChoice.class);
        if (activeChoice == null || !activeChoice.equals(choice)
                || choice.activatedAbilityContext() == null) {
            throw new IllegalStateException("Not awaiting activated ability hand reveal cost choice");
        }
        if (!player.getId().equals(choice.playerId())) {
            throw new IllegalStateException("Not your turn to choose");
        }

        List<Card> hand = gameData.playerHands.getOrDefault(player.getId(), List.of());
        List<Integer> indices = (cardIds == null ? List.<UUID>of() : cardIds).stream()
                .map(cardId -> indexOfCard(hand, cardId)).toList();
        if (indices.contains(-1)) {
            throw new IllegalStateException(choice.activatedAbilityContext().cardCount() == 2
                    ? "Must reveal two cards that share a color" : "Selected card is not a valid hand reveal cost");
        }
        abilityActivationPipeline.requireAnswerPays(gameData, player, key -> CostPayment.handCards(key, indices));
        abilityActivationPipeline.answerCost(gameData, player, key -> CostPayment.handCards(key, indices));
    }

    /**
     * The graveyard cards {@code cardIds}, chosen to pay a graveyard-exile cost: checked against the cost
     * {@link GameData#pendingActivation} waits on (the prompt stays open when they don't pay it), then the activation
     * is made again with them, named by their ids.
     */
    public void handleActivatedAbilityGraveyardExileCostChosen(
            GameData gameData, Player player,
            PendingInteraction.ActivatedAbilityGraveyardExileCostChoice choice,
            List<UUID> cardIds) {
        PendingInteraction.ActivatedAbilityGraveyardExileCostChoice activeChoice =
                gameData.interaction.activeInteraction(PendingInteraction.ActivatedAbilityGraveyardExileCostChoice.class);
        if (activeChoice == null || !activeChoice.equals(choice)) {
            throw new IllegalStateException("Not awaiting activated ability graveyard exile cost choice");
        }
        if (!player.getId().equals(choice.playerId())) {
            throw new IllegalStateException("Not your turn to choose");
        }

        List<UUID> selectedIds = cardIds == null ? List.of() : List.copyOf(cardIds);
        if (selectedIds.size() > choice.cards().size()) {
            throw new IllegalStateException("Too many cards selected");
        }
        if (new HashSet<>(selectedIds).size() != selectedIds.size()
                || !choice.validCardIds().containsAll(selectedIds)) {
            throw new IllegalStateException("Invalid graveyard card selection");
        }
        if (selectedIds.size() < choice.minimumCards() || selectedIds.size() > choice.maximumCards()) {
            throw new IllegalStateException("Invalid number of graveyard cards selected");
        }
        if (choice.singleGraveyard() && !cardsAreFromSingleGraveyard(gameData, selectedIds)) {
            throw new IllegalStateException("Selected cards must be from a single graveyard");
        }

        abilityActivationPipeline.requireAnswerPays(gameData, player, key -> CostPayment.cardIds(key, selectedIds));
        abilityActivationPipeline.answerCost(gameData, player, key -> CostPayment.cardIds(key, selectedIds));
    }

    /**
     * The graveyard cards {@code cardIds}, chosen to be put on the bottom of the library as a cost: checked against
     * the cost, then the activation {@link GameData#pendingActivation} holds is made again with them.
     */
    public void handleActivatedAbilityGraveyardLibraryCostChosen(
            GameData gameData, Player player,
            PendingInteraction.ActivatedAbilityGraveyardLibraryCostChoice choice,
            List<UUID> cardIds) {
        PendingInteraction.ActivatedAbilityGraveyardLibraryCostChoice activeChoice =
                gameData.interaction.activeInteraction(
                        PendingInteraction.ActivatedAbilityGraveyardLibraryCostChoice.class);
        if (activeChoice == null || !activeChoice.equals(choice)) {
            throw new IllegalStateException("Not awaiting activated ability graveyard library cost choice");
        }
        if (!player.getId().equals(choice.playerId())) {
            throw new IllegalStateException("Not your turn to choose");
        }

        List<UUID> selectedIds = cardIds == null ? List.of() : List.copyOf(cardIds);
        if (selectedIds.size() < choice.minimumCards() || selectedIds.size() > choice.maximumCards()
                || new HashSet<>(selectedIds).size() != selectedIds.size()
                || !choice.validCardIds().containsAll(selectedIds)) {
            throw new IllegalStateException("Invalid graveyard card selection");
        }

        abilityActivationPipeline.requireAnswerPays(gameData, player, key -> CostPayment.cardIds(key, selectedIds));
        abilityActivationPipeline.answerCost(gameData, player, key -> CostPayment.cardIds(key, selectedIds));
    }

    /**
     * The spell {@code cardId}, chosen to be exiled from the stack as a cost: the activation
     * {@link GameData#pendingActivation} holds is made again with it.
     */
    public void handleActivatedAbilityExileInstantOrSorcerySpellCostChosen(
            GameData gameData, Player player,
            PendingInteraction.ExileInstantOrSorcerySpellCostChoice choice, UUID cardId) {
        if (!player.getId().equals(choice.playerId())) {
            throw new IllegalStateException("Not your turn to choose");
        }
        PendingInteraction.ExileInstantOrSorcerySpellCostChoice activeChoice =
                gameData.interaction.activeInteraction(PendingInteraction.ExileInstantOrSorcerySpellCostChoice.class);
        if (activeChoice == null || !activeChoice.equals(choice)) {
            throw new IllegalStateException(choice.anySpell()
                    ? "Not awaiting spell cost choice"
                    : "Not awaiting instant or sorcery spell cost choice");
        }
        if (!choice.validCardIds().contains(cardId)) {
            throw new IllegalStateException(choice.anySpell()
                    ? "Invalid spell choice"
                    : "Invalid instant or sorcery spell choice");
        }
        abilityActivationPipeline.answerCost(gameData, player, key -> CostPayment.card(key, cardId));
    }

    /**
     * The card {@code cardId}, exiled with the source and chosen to be put into its owner's graveyard as a cost: the
     * activation {@link GameData#pendingActivation} holds is made again with it.
     */
    public void handlePutCardExiledWithSourceIntoGraveyardCostChosen(
            GameData gameData, Player player,
            PendingInteraction.PutCardExiledWithSourceIntoGraveyardCostChoice choice, UUID cardId) {
        if (!player.getId().equals(choice.playerId())) {
            throw new IllegalStateException("Not your turn to choose");
        }
        PendingInteraction.PutCardExiledWithSourceIntoGraveyardCostChoice activeChoice =
                gameData.interaction.activeInteraction(
                        PendingInteraction.PutCardExiledWithSourceIntoGraveyardCostChoice.class);
        if (activeChoice == null || !activeChoice.equals(choice)) {
            throw new IllegalStateException("Not awaiting an exiled-card cost choice");
        }
        if (!choice.validCardIds().contains(cardId)) {
            throw new IllegalStateException("Invalid exiled-card cost choice");
        }
        abilityActivationPipeline.answerCost(gameData, player, key -> CostPayment.card(key, cardId));
    }

    /**
     * The card {@code cardId}, an exiled card an opponent owns chosen to be put into its owner's graveyard as a cost:
     * the activation {@link GameData#pendingActivation} holds is made again with it.
     */
    public void handlePutOpponentOwnedExiledCardIntoGraveyardCostChosen(
            GameData gameData, Player player,
            PendingInteraction.PutOpponentOwnedExiledCardIntoGraveyardCostChoice choice, UUID cardId) {
        if (!player.getId().equals(choice.playerId())) {
            throw new IllegalStateException("Not your turn to choose");
        }
        PendingInteraction.PutOpponentOwnedExiledCardIntoGraveyardCostChoice activeChoice =
                gameData.interaction.activeInteraction(
                        PendingInteraction.PutOpponentOwnedExiledCardIntoGraveyardCostChoice.class);
        if (activeChoice == null || !activeChoice.equals(choice)) {
            throw new IllegalStateException("Not awaiting an opponent-owned exiled-card cost choice");
        }
        if (!choice.validCardIds().contains(cardId)) {
            throw new IllegalStateException("Invalid exiled-card cost choice");
        }
        abilityActivationPipeline.answerCost(gameData, player, key -> CostPayment.card(key, cardId));
    }


    /**
     * The index of {@code permanent} on its controller's battlefield, which an ability's "blocking this" target
     * restriction reads, or -1 when it isn't on the battlefield.
     */
    private static int battlefieldIndexOf(GameData gameData, Permanent permanent) {
        for (List<Permanent> battlefield : gameData.playerBattlefields.values()) {
            int index = battlefield.indexOf(permanent);
            if (index >= 0) {
                return index;
            }
        }
        return -1;
    }

    /** What an activation that has paid or logged nothing yet leaves unchanged: its log, mana pool, life and stack. */
    private record ActivationStartState(int logSize, int mana, int life, int stackSize) {
        static ActivationStartState of(GameData gameData, UUID playerId) {
            ManaPool pool = gameData.playerManaPools.get(playerId);
            return new ActivationStartState(gameData.gameLog.size(), pool == null ? 0 : pool.getTotalAllMana(),
                    gameData.getLife(playerId), gameData.stack.size());
        }
    }

    /**
     * How many Phyrexian symbols of a mana cost its payer could pay with 2 life each (CR 107.4f): at least
     * {@code fewest}, as the mana can't pay more of them beside the rest of the cost, and at most {@code most}, as
     * their life can't.
     */
    private record PhyrexianLife(int fewest, int most) {

        /** The number {@code request} announced, or the fewest when it announced none, there being one way to pay. */
        int symbolsPaid(ActivationRequest request) {
            return request.phyrexianLifeCount() != null ? request.phyrexianLifeCount() : fewest;
        }
    }

    /**
     * The ways {@code playerId} could divide {@code cost}'s Phyrexian symbols between mana and life, or {@code null}
     * when they can't pay it at all.
     *
     * @param lifeAllowed whether nothing stops players from paying life for this kind of cost; a player who can't lose
     *                    life can't pay any either way (CR 119.8)
     * @param otherLife   the life the other costs paid with it take
     * @param payable     whether the mana available pays a cost whose Phyrexian symbols are settled
     */
    private PhyrexianLife phyrexianLife(GameData gameData, UUID playerId, ManaCost cost, boolean lifeAllowed,
                                        int otherLife, Predicate<ManaCost> payable) {
        int symbols = cost.getPhyrexianManaCount();
        int most = symbols > 0 && lifeAllowed && gameQueryService.canPlayerLoseLife(gameData, playerId)
                ? Math.min(symbols, Math.max(0, gameData.getLife(playerId) - otherLife) / 2) : 0;
        for (int fewest = 0; fewest <= most; fewest++) {
            if (settledCost(cost, fewest, payable) != null) {
                return new PhyrexianLife(fewest, most);
            }
        }
        return null;
    }

    /** {@code cost} with {@code lifeSymbols} Phyrexian symbols paid with life, as {@code payable} pays it, or null. */
    private static ManaCost settledCost(ManaCost cost, int lifeSymbols, Predicate<ManaCost> payable) {
        return cost.withPhyrexianSymbolsSettled(lifeSymbols).stream().filter(payable).findFirst().orElse(null);
    }

    /**
     * Asks {@code playerId} how many Phyrexian symbols they pay with 2 life each when there is a choice {@code request}
     * hasn't announced (CR 601.2b via 602.2b); the answer makes the activation again with it.
     *
     * @return {@code true} when the activation stopped to ask
     * @throws IllegalStateException when {@code phyrexianLife} is {@code null}, or the number announced can't be paid
     */
    private boolean askPhyrexianLife(GameData gameData, UUID playerId, PhyrexianLife phyrexianLife,
                                     ActivationRequest request, GameText.ObjectRef source) {
        if (phyrexianLife == null) {
            throw new IllegalStateException("Not enough mana or life to activate ability");
        }
        Integer announced = request.phyrexianLifeCount();
        if (announced != null) {
            if (announced < phyrexianLife.fewest() || announced > phyrexianLife.most()) {
                throw new IllegalStateException("Can't pay " + announced + " Phyrexian mana with life");
            }
            return false;
        }
        if (phyrexianLife.fewest() == phyrexianLife.most()) {
            return false;
        }
        askForCost(gameData, playerId, request, null, new PendingInteraction.XValueChoice(
                playerId, phyrexianLife.fewest(), phyrexianLife.most(),
                GameText.builder()
                        .text("Choose how many Phyrexian mana symbols to pay with 2 life each to activate ")
                        .ref(source).text("'s ability.").build(),
                GameText.of(source)));
        return true;
    }

    /**
     * {@link #askPhyrexianLife(GameData, UUID, PhyrexianLife, ActivationRequest, GameText.ObjectRef)} for
     * {@code ability} of {@code card}, a card outside the battlefield, whose mana cost {@link #checkManaCostFor}
     * accepted and whose other costs are {@code costs}.
     */
    boolean askPhyrexianLifeFor(GameData gameData, UUID playerId, ManaPaidFor paidFor, String abilityCost,
                                int effectiveXValue, int additionalCost, ActivatedAbility ability, Card card,
                                List<CostEffect> costs, ActivationRequest request) {
        ManaCost cost = costToPay(gameData, playerId, abilityCost);
        if (!cost.hasPhyrexianMana()) {
            return false;
        }
        ManaPool pool = gameData.playerManaPools.get(playerId);
        ManaSpendContext context = abilityContext(gameData, playerId, paidFor);
        int xValue = cost.hasX() ? effectiveXValue : 0;
        PhyrexianLife phyrexianLife = phyrexianLife(gameData, playerId, cost, mayPayLife(gameData, paidFor, ability),
                lifeOfCosts(activationCostContext(gameData, playerId, card, null), costs, effectiveXValue),
                settled -> settled.canPay(pool, context, xValue, additionalCost));
        return askPhyrexianLife(gameData, playerId, phyrexianLife, request,
                FaceDownVisibility.ref(gameData, card));
    }

    /** The life the "pay N life" costs among {@code costs} take. */
    private int lifeOfCosts(CostContext context, List<CostEffect> costs, int xValue) {
        return costs.stream()
                .filter(PayLifeCost.class::isInstance)
                .mapToInt(cost -> lifeCostHandler().amount(context, (PayLifeCost) cost, xValue))
                .sum();
    }

    /** Whether no "players can't pay life to activate abilities" effect applies to {@code ability}'s costs. */
    private boolean mayPayLifeToActivate(GameData gameData, ActivatedAbility ability) {
        return gameQueryService.canPayLifeForCosts(gameData, isManaAbility(ability));
    }

    /** As {@link #mayPayLifeToActivate}; a special action isn't an activated ability, so no such effect applies. */
    private boolean mayPayLife(GameData gameData, ManaPaidFor paidFor, ActivatedAbility ability) {
        return paidFor instanceof ManaPaidFor.SpecialAction || mayPayLifeToActivate(gameData, ability);
    }

    /** {@code abilityCost} as {@code playerId} may pay it: black mana as Phyrexian mana under K'rrik. */
    private ManaCost costToPay(GameData gameData, UUID playerId, String abilityCost) {
        ManaCost cost = new ManaCost(abilityCost);
        return gameQueryService.canPayBlackManaWithLife(gameData, playerId) ? cost.withBlackManaAsPhyrexian() : cost;
    }

    /**
     * Whether paying {@code cost} would pay a Phyrexian symbol with life ({@link ManaCost#payPhyrexianManaAuto} on a
     * copy of the pool), a life payment the activation makes before its other costs' (CR 119.4).
     */
    private boolean paysPhyrexianWithLife(GameData gameData, UUID playerId, ManaPaidFor paidFor, ManaCost cost,
                                          int xValue, int additionalGenericCost) {
        ManaCost payable = gameQueryService.canPayBlackManaWithLife(gameData, playerId)
                ? cost.withBlackManaAsPhyrexian() : cost;
        ManaPool pool = gameData.playerManaPools.get(playerId);
        if (!payable.hasPhyrexianMana() || pool == null) {
            return false;
        }
        int restDemand = Math.max(0, (payable.hasX() ? xValue : 0) + additionalGenericCost);
        return payable.payPhyrexianManaAuto(new ManaPool(pool), abilityContext(gameData, playerId, paidFor),
                restDemand) > 0;
    }

    /**
     * CR 616.1 and CR 601.2h via 602.2b: once every cost of the activation of {@code ability} of {@code permanent} is
     * chosen and before anything is paid, asks the death replacement questions of the permanents it would sacrifice
     * ({@link ActivatedAbilityExecutionService#costDepartures}): its cost sacrifices, the source a mana ability
     * sacrifices, and the Lich's Duel Mastery its life payments (its Phyrexian mana paid with life included) would
     * sacrifice instead. When one is asked, the activation stops with nothing paid and is made again with
     * {@code request} once every answer is in ({@link GameData.ActivationReplay}); its sacrifices then consume the
     * answers.
     *
     * @return {@code true} when the activation stopped to ask
     */
    private boolean askDeparturesFirst(GameData gameData, Player player, Permanent permanent,
                                       ActivatedAbility ability, List<CardEffect> abilityEffects, int xValue,
                                       List<UUID> chosenSacrificeIds, int phyrexianLifePayments,
                                       ActivationRequest request) {
        List<com.github.laxika.magicalvibes.model.DepartureIntent> departures =
                activatedAbilityExecutionService.costDepartures(gameData, player, permanent, ability, abilityEffects,
                        xValue, chosenSacrificeIds, phyrexianLifePayments);
        if (departures.isEmpty() || !departureService.askBeforePayment(gameData,
                com.github.laxika.magicalvibes.model.DepartureBatch.of(departures))) {
            return false;
        }
        gameData.pendingDeathReplacementChoiceReplay = new GameData.ActivationReplay(player, request);
        mutationCoordinator.invalidateAllPlayerViews(gameData);
        return true;
    }

    /**
     * Activates the ability {@code request} names of {@code permanent}. The cards its costs that name cards take are
     * those the request names under {@link CostKey#ability(int)} at the cost's position among the ability's costs: a
     * hand-card cost's hand indices (chosen one at a time, every card chosen before any is paid), graveyard-exile costs'
     * graveyard indices (one card, X cards, collected evidence) or card ids (several cards of your graveyard or of a
     * single graveyard, forage's three cards), the card ids of graveyard cards put on the bottom of the library, of the
     * spell exiled from the stack and of the exiled card put into a graveyard, and the hand indices of revealed cards.
     * A cost whose cards the request doesn't name yet is asked for: the request waits in
     * {@link GameData#pendingActivation} and the answer makes it again with them, through the
     * {@link AbilityActivationPipeline}. Every such cost is chosen and checked before any cost is paid (CR 601.2h via
     * 602.2b).
     */
    private void activateAbilityInternalImpl(GameData gameData, Player player, Permanent permanent,
                                             ActivationRequest request) {
        Integer abilityIndex = request.abilityIndex();
        Integer xValue = request.xValue();
        UUID targetId = request.targetId();
        Zone targetZone = request.targetZone();
        List<UUID> targetIds = request.targetIds().isEmpty() ? null : request.targetIds();
        Map<UUID, Integer> damageAssignments = request.damageAssignments();
        boolean opponentTargetAlreadyChosen = request.opponentTargetChosen();
        int effectiveXValue = xValue != null ? xValue : 0;
        gameData.activationLifePaid = 0;
        gameData.trackingActivationLifePaid = true;

        UUID playerId = player.getId();
        int permanentIndex = battlefieldIndexOf(gameData, permanent);
        ActivationStartState activationStart = ActivationStartState.of(gameData, playerId);
        List<ActivatedAbility> abilities = getEffectiveActivatedAbilities(gameData, permanent);
        if (abilities.isEmpty()) {
            throw new IllegalStateException("Permanent has no activated ability");
        }

        int effectiveIndex = effectiveAbilityIndex(abilityIndex);
        ActivatedAbility ability = resolveAbility(gameData, permanent, abilityIndex);
        if (ability.getRequiredXSourceCounterType() != null
                && effectiveXValue != permanent.getCounterCount(ability.getRequiredXSourceCounterType())) {
            throw new IllegalStateException("X must equal the number of counters on the source");
        }
        List<CardEffect> abilityEffects = ability.getEffects();
        Integer costChosenX = costChosenXValue(gameData, playerId, request, abilityEffects, effectiveXValue);
        if (costChosenX != null) {
            xValue = costChosenX;
            effectiveXValue = costChosenX;
        }
        if (ability.isActivatableOnlyByGrantingPlayer()
                && !playerId.equals(ability.getGrantingPlayerId())) {
            throw new IllegalStateException("Only the player who created this effect may end it");
        }
        if (ability.isSpecialAction() && abilityEffects.stream().noneMatch(CostEffect.class::isInstance)) {
            ManaCost cost = new ManaCost(ability.getManaCost() == null ? "{0}" : ability.getManaCost());
            if (gameQueryService.canPayBlackManaWithLife(gameData, playerId)) {
                cost = cost.withBlackManaAsPhyrexian();
            }
            ManaPool activationPool = gameData.playerManaPools.get(playerId);
            ManaPool specialActionPool = activationPool != null ? activationPool : new ManaPool();
            // A special action isn't an activated ability (CR 116.2), so its source's permissions for its abilities
            // don't apply to it.
            ManaSpendContext specialActionContext = manaSpendRules.contextFor(gameData, playerId, specialActionPool,
                    new ManaPaidFor.SpecialAction());
            // Its timing ("Motivate only as a sorcery"), activation limit and who may take it are checked before
            // anything is paid, as for a special action with other costs.
            GameActionException.throwIfPresent(
                    checkActivationLegality(gameData, playerId, permanent, ability, effectiveIndex, effectiveXValue,
                    specialActionPool, 0));
            Predicate<ManaCost> payable =
                    settled -> settled.canPayForSpecialAction(specialActionPool, specialActionContext);
            PhyrexianLife phyrexianLife = phyrexianLife(gameData, playerId, cost, true, 0, payable);
            if (phyrexianLife == null) {
                throw new IllegalStateException("Not enough mana to pay for this special action");
            }
            if (askPhyrexianLife(gameData, playerId, phyrexianLife, request,
                    FaceDownVisibility.ref(gameData, permanent))) {
                return;
            }
            int lifeSymbols = phyrexianLife.symbolsPaid(request);
            settledCost(cost, lifeSymbols, payable).payForSpecialAction(specialActionPool, specialActionContext);
            if (lifeSymbols > 0) {
                lifeSupport.applyLifePayment(gameData, playerId, 2 * lifeSymbols, "Phyrexian mana");
            }
            recordAbilityActivationUse(gameData, permanent, effectiveIndex, ability, effectiveXValue);
            activatedAbilityExecutionService.performSpecialAction(gameData, player, permanent, ability);
            return;
        }
        String abilityCost = effectiveAbilityManaCost(gameData, permanent, ability);
        if (paysZeroRatherThanManaCost(gameData, playerId, ability, abilityCost, effectiveXValue)) {
            abilityCost = null;
        }
        gameData.abilityActivationTreasureManaSpent.remove(permanent.getCard().getId());
        ManaCost effectiveManaCost = abilityCost == null
                ? null : effectiveAbilityManaCostForPayment(gameData, permanent, ability);
        if (ability.getSourceCounterScaledTargetsType() != null) {
            effectiveXValue = permanent.getCounterCount(ability.getSourceCounterScaledTargetsType());
        }
        effectiveManaCost = applyActivatedAbilityManaCostReductions(
                gameData, playerId, permanent, ability, targetId, effectiveXValue, effectiveManaCost);
        effectiveManaCost = applySourceChosenColorRestriction(permanent, ability, effectiveManaCost);
        if (effectiveManaCost != null && gameQueryService.canPayBlackManaWithLife(gameData, playerId)) {
            effectiveManaCost = effectiveManaCost.withBlackManaAsPhyrexian();
        }
        List<CardEffect> activationEffects = abilityEffects;
        if (ability.isModalChoiceAtActivation()) {
            if (xValue == null) {
                throw new IllegalStateException("Choose a mode for this ability");
            }
            activationEffects = EffectResolution.resolveEffects(
                    abilityEffects, null, ability.modalEffectAtActivation().decodeModeIndices(effectiveXValue).getFirst());
        }

        if (EffectResolution.needsSpellTarget(activationEffects)) {
            targetId = ActivationTargets.spellTargetId(gameData, targetId);
            targetIds = ActivationTargets.spellTargetIds(gameData, targetIds);
        }

        // A target chosen at random (Goblin Test Pilot) is no player's choice, so one the activating player names
        // is not used.
        if ((targetIds == null || targetIds.isEmpty())
                && activationEffects.stream().anyMatch(CardEffect::targetChosenAtRandom)) {
            targetId = activationTargets.randomTarget(gameData, playerId, permanent.getCard(), ability,
                    permanentIndex, effectiveXValue);
        }

        TapCreaturesForManaCost tapCreaturesForManaCost = abilityEffects.stream()
                .filter(TapCreaturesForManaCost.class::isInstance)
                .map(TapCreaturesForManaCost.class::cast)
                .findFirst()
                .orElse(null);
        List<UUID> creatureManaPaymentIds = tapCreaturesForManaCost == null
                ? List.of()
                : targetIds != null ? targetIds : List.of();
        if (tapCreaturesForManaCost != null) {
            targetIds = List.of();
        }

        int additionalGenericCost = getActivatedAbilityAdditionalGenericCost(
                gameData, playerId, permanent, ability, targetId, targetIds, effectiveXValue);

        // An activation that names its targets without dividing what the ability divides among them is judged by a
        // division each of them gets some of, and its player is asked for theirs once the targets are legal.
        AbilityDivision division = AbilityDivision.of(activationEffects);
        List<UUID> dividedTargets = division == null ? List.of()
                : AbilityDivision.announcedTargets(targetId, targetIds);
        boolean divisionAnnounced = damageAssignments != null && !damageAssignments.isEmpty();
        boolean divisionTotalFromCosts = AbilityDivision.totalComesFromCosts(abilityEffects);
        boolean asksDivision = !dividedTargets.isEmpty() && !divisionAnnounced;
        if (division != null && divisionAnnounced) {
            ActivationTargets.requireDivisionAmongTargets(ability, dividedTargets, damageAssignments);
        } else if (asksDivision) {
            damageAssignments = ActivationTargets.leastDivision(dividedTargets, divisionTotalFromCosts
                    ? dividedTargets.size()
                    : activationTargets.divisionTotal(gameData, playerId, permanent, division, effectiveXValue));
        }
        if (division != null && !AbilityDivision.listsTargets(ability)) {
            targetId = null;
            targetIds = null;
        }

        // All state-based legality checks, shared with the AI's dry-run query. Nothing is mutated
        // until every check (including targeting below) has passed, so an illegal activation
        // rewinds cleanly with no cost paid (CR 602.2b/601.2c).
        GameActionException.throwIfPresent(
                checkActivationLegality(gameData, playerId, permanent, ability, effectiveIndex, effectiveXValue,
                gameData.playerManaPools.get(playerId), additionalGenericCost,
                tapCreaturesForManaCost == null ? null : creatureManaPaymentIds));

        if (ability.getOpponentChosenTargetIndex() >= 0 && !opponentTargetAlreadyChosen) {
            activationTargets.askOpponentForTarget(gameData, playerId, permanent, ability, permanentIndex,
                    effectiveIndex, effectiveXValue, targetId, targetIds, targetZone);
            return;
        }

        activationTargets.validateSpellTarget(gameData, playerId, permanent, ability, targetId, targetZone, xValue,
                effectiveXValue);

        CostContext costContext = CostContext.activation(gameData, player, permanent.getCard(), permanent.getId())
                .withAbility(ability);
        // The X the objects its costs take are counted with: the X announced (CR 601.2b).
        final int permanentCostX = effectiveXValue;
        List<ActivationCosts.KeyedCost> imposedCosts = imposedCosts(gameData, permanent, ability, abilityCost,
                effectiveManaCost);
        List<ActivationCosts.KeyedCost> costs = new ArrayList<>(ActivationCosts.keyed(ActivationCosts.costsOf(ability)));
        costs.addAll(imposedCosts);
        ActivationCosts.requireListedPayments(request, costs);
        GameActionException.throwIfPresent(
                activationCosts.checkPayable(costContext, ability, ActivationCosts.costsOf(imposedCosts), permanentCostX));

        // The variable X of a remove-X-counters cost is announced before targets are checked
        // (CR 601.2b announces X, CR 601.2c announces targets), so this prompt has to run ahead of
        // the target legality pass below: a target filter that reads X (Quillmane Baku's "creature
        // with mana value X or less") would otherwise be evaluated against a placeholder X of 0.
        RemoveXCountersFromSourceCost pendingVariableCounterCost = abilityEffects.stream()
                .filter(RemoveXCountersFromSourceCost.class::isInstance)
                .map(RemoveXCountersFromSourceCost.class::cast)
                .filter(cost -> !cost.all())
                .findFirst()
                .orElse(null);
        if (pendingVariableCounterCost != null && xValue == null) {
            int maxCounters = permanent.getCounterCount(pendingVariableCounterCost.counterType());
            askForCost(gameData, playerId, request, costKey(abilityEffects, pendingVariableCounterCost),
                    new PendingInteraction.XValueChoice(
                    playerId, 0, maxCounters,
                    GameText.plain("Choose how many "
                            + pendingVariableCounterCost.counterType().name().toLowerCase().replace('_', ' ')
                            + " counters to remove as an activation cost."),
                    GameText.of(FaceDownVisibility.ref(gameData, permanent))));
            return;
        }

        activationTargets.validatePreventionDivision(gameData, playerId, permanent, ability, activationEffects,
                effectiveXValue, damageAssignments);
        boolean hasPaymentDerivedXValue = abilityEffects.stream()
                .filter(CostEffect.class::isInstance)
                .map(CostEffect.class::cast)
                .anyMatch(CostEffect::derivesXValueFromPayment);
        activationTargets.validateDivision(gameData, playerId, permanent, ability, activationEffects,
                effectiveXValue, damageAssignments, divisionTotalFromCosts);

        if (costs.stream().noneMatch(keyed -> ActivationCosts.takesChosenPermanents(keyed.cost()))
                && ability.getTargetFilter() != null && ability.getEffectiveMinTargets(effectiveXValue) > 0
                && targetId == null && (targetIds == null || targetIds.isEmpty())) {
            throw new IllegalStateException("Ability requires a target");
        }

        boolean selectedModeNeedsTarget = ability.isModalChoiceAtActivation()
                && EffectResolution.needsTarget(activationEffects, List.of(), false, false);
        if (selectedModeNeedsTarget && targetId == null) {
            throw new IllegalStateException("Ability requires a target");
        }

        // Targets are checked before any cost is paid (CR 601.2c via 602.2b).
        int targetValidationXValue = effectiveXValue;
        for (CardEffect effect : abilityEffects) {
            if (effect instanceof ExileArtifactsWithTotalManaValueCost exileArtifacts) {
                targetValidationXValue = Math.max(targetValidationXValue,
                        exileArtifactsHandler().maximumX(costContext, exileArtifacts));
            }
        }
        activationTargets.validatePermanentAbilityTargets(gameData, playerId, permanent, ability, activationEffects,
                targetId, targetZone, targetIds, targetValidationXValue);
        if (asksDivision && !divisionTotalFromCosts && askDivision(gameData, playerId, permanent, request, division,
                dividedTargets, effectiveXValue)) {
            return;
        }

        // Every object its costs take is chosen and checked before anything is paid (CR 601.2h via 602.2b).
        List<CostObjects> costObjects = activationCosts.chooseObjects(costContext, costs, request, permanentCostX);
        if (costObjects == null) {
            return;
        }
        List<UUID> waterbendTaps = List.of();
        for (ActivationCosts.KeyedCost keyed : costs) {
            if (keyed.cost() instanceof WaterbendCost waterbend) {
                waterbendTaps = chooseWaterbendTaps(costContext, permanent, ability, waterbend, keyed.key(), request,
                        permanentCostX);
                if (waterbendTaps == null) {
                    return;
                }
            }
        }
        for (int part = 0; part < costs.size(); part++) {
            if (!(costs.get(part).cost() instanceof ExileCardsFromGraveyardCost exile)) {
                continue;
            }
            List<Card> exiled = costObjects.get(part).graveyardCards();
            if (exile.xForm()) {
                effectiveXValue = exiled.size();
            } else if (exile.oneFromYourGraveyard()) {
                // An "exile and pay its mana cost" ability pays the exiled card's (Back from the Brink).
                if (exile.payExiledCardManaCost()) {
                    abilityCost = gameData.manaCostStringOf(exiled.getFirst());
                    if (abilityCost == null || abilityCost.isBlank()) {
                        throw new IllegalStateException("The exiled card has no payable mana cost");
                    }
                    effectiveManaCost = applyActivatedAbilityManaCostReductions(gameData, playerId, permanent,
                            ability, targetId, effectiveXValue, new ManaCost(abilityCost));
                    if (gameQueryService.canPayBlackManaWithLife(gameData, playerId)) {
                        effectiveManaCost = effectiveManaCost.withBlackManaAsPhyrexian();
                    }
                }
                if (exile.imprintOnSource()) {
                    gameData.setImprintedCard(permanent.getCard(), exiled.getFirst());
                }
            }
        }

        // An X the chosen objects give the ability ("X is the sacrificed creature's power") is the X its targets and
        // damage division are checked against, still before anything is paid; the ability takes it once they are.
        Integer costDerivedXValue = null;
        for (int part = 0; part < costs.size(); part++) {
            CostEffect cost = costs.get(part).cost();
            List<UUID> permanentIds = costObjects.get(part).permanentIds();
            if (cost instanceof ExileArtifactsWithTotalManaValueCost) {
                costDerivedXValue = exileArtifactsHandler().totalManaValue(gameData, permanentIds);
                GameActionException.throwIfPresent(targetLegalityService.checkActivatedAbilityTargetingAfterCostSelection(
                        gameData, playerId, ability, activationEffects, targetId, targetZone,
                        permanent.getCard(), costDerivedXValue));
            } else if (cost instanceof SacrificePermanentCost sacrifice && sacrifice.anyNumberForm()) {
                costDerivedXValue = sacrificedTotalValue(gameData, playerId, permanent, abilityEffects, sacrifice,
                        permanentIds);
                GameActionException.throwIfPresent(targetLegalityService.checkActivatedAbilityTargetingAfterCostSelection(
                        gameData, playerId, ability, abilityEffects, targetId, targetZone,
                        permanent.getCard(), costDerivedXValue));
            }
        }
        for (int part = 0; part < costs.size(); part++) {
            CostEffect cost = costs.get(part).cost();
            if (ActivationCosts.takesChosenPermanents(cost)) {
                Integer chosenX = permanentCostXValue(gameData, playerId, permanent, ability, activationEffects,
                        targetId, targetZone, asksDivision ? null : damageAssignments, cost,
                        costObjects.get(part).permanentIds());
                if (chosenX != null) {
                    costDerivedXValue = chosenX;
                }
            }
        }
        int xOnceCostsAreChosen = costDerivedXValue != null ? costDerivedXValue : effectiveXValue;
        if (asksDivision && divisionTotalFromCosts) {
            damageAssignments = ActivationTargets.leastDivision(dividedTargets,
                    activationTargets.divisionTotal(gameData, playerId, permanent, division, xOnceCostsAreChosen));
        }
        if (hasPaymentDerivedXValue || asksDivision && divisionTotalFromCosts) {
            activationTargets.validateDivision(gameData, playerId, permanent, ability, activationEffects,
                    xOnceCostsAreChosen, damageAssignments, false);
        }
        if (asksDivision && divisionTotalFromCosts && askDivision(gameData, playerId, permanent, request, division,
                dividedTargets, xOnceCostsAreChosen)) {
            return;
        }

        // Validate X for Prototype Portal-style abilities here rather than in the shared legality
        // check alone: when the same ability's exile cost just imprinted a card (re-entry after the
        // graveyard choice), the imprint only exists at this point.
        GameActionException.throwIfPresent(checkImprintedCopyXValue(gameData, permanent, abilityEffects, effectiveXValue));

        // A Phyrexian life payment is asked about only while the activation has changed nothing yet (a target chosen
        // at random is logged), so that making it again doesn't choose anew.
        boolean nothingChanged = activationStart.equals(ActivationStartState.of(gameData, playerId));
        int genericChange = additionalGenericCost - creatureManaPaymentIds.size();
        if (effectiveManaCost != null && effectiveManaCost.hasPhyrexianMana()
                && ability.getXColorRestrictions() == null
                && (nothingChanged || request.phyrexianLifeCount() != null)) {
            ManaPool activatingPool = gameData.playerManaPools.get(playerId);
            ManaSpendContext spendContext = activationContext(gameData, playerId, permanent, ability);
            int paidX = effectiveManaCost.hasX() ? effectiveXValue : 0;
            PhyrexianLife phyrexianLife = phyrexianLife(gameData, playerId, effectiveManaCost,
                    mayPayLifeToActivate(gameData, ability),
                    lifeOfCosts(costContext, costs.stream().map(ActivationCosts.KeyedCost::cost).toList(),
                            effectiveXValue),
                    settled -> settled.canPay(activatingPool, spendContext, paidX, genericChange));
            if (askPhyrexianLife(gameData, playerId, phyrexianLife, request,
                    FaceDownVisibility.ref(gameData, permanent))) {
                return;
            }
        }
        int phyrexianLifePayments;
        if (request.phyrexianLifeCount() != null) {
            phyrexianLifePayments = request.phyrexianLifeCount() > 0 ? 1 : 0;
        } else {
            phyrexianLifePayments = effectiveManaCost != null && nothingChanged
                    && paysPhyrexianWithLife(gameData, playerId, abilityPaidFor(permanent, ability),
                    effectiveManaCost, effectiveXValue, genericChange) ? 1 : 0;
        }
        if (nothingChanged && activationCosts.askCounterOrderFirst(costContext, ability,
                loyaltyCountersPut(gameData, playerId, permanent, ability, effectiveXValue), ActivationCosts.costsOf(costs),
                costObjects, xOnceCostsAreChosen, request)) {
            return;
        }
        List<UUID> chosenSacrificeIds = new ArrayList<>();
        for (int part = 0; part < costs.size(); part++) {
            if (activationCosts.sacrifices(costs.get(part).cost(), costObjects.get(part))) {
                chosenSacrificeIds.addAll(costObjects.get(part).permanentIds());
            }
        }
        if (askDeparturesFirst(gameData, player, permanent, ability, activationEffects,
                costDerivedXValue != null ? costDerivedXValue : effectiveXValue, chosenSacrificeIds,
                phyrexianLifePayments, request)) {
            return;
        }

        // Every cost is chosen and checked; the loyalty cost is the first paid (CR 601.2h via 602.2b).
        if (ability.getLoyaltyCost() != null) {
            // The counters it puts or removes trigger abilities that go on the stack above this one (CR 603.3).
            int stackSizeBeforeLoyaltyCost = gameData.stack.size();
            if (ability.isSparkAbility()) {
                paySparkCost(gameData, playerId, ability);
            } else {
                payLoyaltyCost(gameData, playerId, permanent, ability, effectiveXValue);
            }
            deferActivatedAbilityCostTriggers(gameData, stackSizeBeforeLoyaltyCost);
        }

        int creatureManaPaymentCount = creatureManaPaymentIds.size();
        if (creatureManaPaymentCount > 0) {
            int stackBeforeCreatureTaps = gameData.stack.size();
            payCost(CostContext.activation(gameData, player, permanent.getCard(), permanent.getId()),
                    tapCreaturesForManaCost, effectiveXValue, CostObjects.permanents(creatureManaPaymentIds));
            deferActivatedAbilityCostTriggers(gameData, stackBeforeCreatureTaps);
        }

        // Pay mana cost (including targeting tax if applicable)
        WaterbendCost waterbendCost = abilityEffects.stream()
                .filter(WaterbendCost.class::isInstance)
                .map(WaterbendCost.class::cast)
                .findFirst()
                .orElse(null);
        if (waterbendCost != null) {
            payWaterbendCost(gameData, playerId, permanent, ability, waterbendCost, effectiveXValue, waterbendTaps);
        }
        activationCosts.payWithMana(costContext, ActivationCosts.costsOf(ability), effectiveXValue);
        if (abilityCost != null) {
            ManaPool payingPool = gameData.playerManaPools.get(playerId);
            EnumMap<ManaColor, Integer> manaBefore = payingPool.getAllManaTotals();
            payingPool.beginSpendLog();
            ManaPayment unitsSpent;
            try {
                payManaCost(effectiveManaCost, gameData, playerId, activationContext(gameData, playerId, permanent,
                        ability), effectiveXValue, additionalGenericCost - creatureManaPaymentCount,
                        ability.getXColorRestrictions(), request.phyrexianLifeCount());
            } finally {
                unitsSpent = payingPool.endSpendLog();
            }
            recordActivationManaSpent(gameData, permanent, manaBefore, payingPool.getAllManaTotals(),
                    unitsSpent.count(ManaSourceTrait.TREASURE));
        } else if (additionalGenericCost - creatureManaPaymentCount > 0) {
            // No base mana cost but targeting tax applies — pay generic mana for the tax
            ManaPool pool = gameData.playerManaPools.get(playerId);
            ManaCost taxCost = new ManaCost("{" + (additionalGenericCost - creatureManaPaymentCount) + "}");
            ManaSpendContext taxContext = activationContext(gameData, playerId, permanent, ability);
            ManaPayment unitsSpent = pool.recordSpending(() -> taxCost.pay(pool, taxContext, 0, 0));
            gameData.abilityActivationUsedTreasureMana.put(permanent.getCard().getId(),
                    unitsSpent.count(ManaSourceTrait.TREASURE) > 0);
        } else {
            gameData.abilityActivationUsedTreasureMana.put(permanent.getCard().getId(), false);
        }

        castingCostService.getActivatedAbilityTaxByController(
                        gameData, playerId, permanent, ability, ability.isManaAbility())
                .forEach((taxingPlayerId, amount) -> ActionEvents.taxPaid(
                        gameData, playerId, taxingPlayerId, amount));

        if (costDerivedXValue != null) {
            effectiveXValue = costDerivedXValue;
        }
        List<UUID> chosenCostPermanentIds = new ArrayList<>();
        for (int part = 0; part < costs.size(); part++) {
            CostEffect cost = costs.get(part).cost();
            if (ActivationCosts.takesChosenPermanents(cost) || cost instanceof ForageCost) {
                recordCostPermanents(gameData, permanent, effectiveIndex, cost, costObjects.get(part).permanentIds(),
                        chosenCostPermanentIds);
            }
        }

        // Graveyard cards chosen through a targetless effect (Jack-o'-Lantern's ExileCardsFromGraveyardEffect)
        // are still targets, so the ability must be checked for illegal targets on resolution (CR 608.2b).
        boolean nonTargeting = !ability.isNeedsTarget() && !ability.isNeedsSpellTarget()
                && !EffectResolution.needsTarget(activationEffects, List.of(), false, false)
                && (targetIds == null || targetIds.isEmpty());
        completeActivationAndRecord(gameData, player, permanent, ability, activationEffects, effectiveIndex,
                new PaidActivation(effectiveXValue, targetId, targetZone, targetIds, damageAssignments, nonTargeting,
                        chosenCostPermanentIds, ActivationCosts.costsOf(costs), costObjects,
                        trackedExiledCardSnapshot(activationEffects, permanent)));
    }

    /** Checks {@code objects} against {@code cost} and pays it through its handler. */
    private <C extends CostEffect> PaidCost payCost(CostContext context, C cost, int xValue, CostObjects objects) {
        CostHandler<C> handler = costHandlerRegistry.handlerFor(cost);
        GameActionException.throwIfPresent(handler.check(context, cost, xValue, objects));
        return handler.pay(context, cost, xValue, objects);
    }

    private void recordTappedCostPermanent(CardEffect costEffect, Permanent source, UUID chosenPermanentId) {
        if (costEffect instanceof TapMultiplePermanentsCost) {
            source.recordTappedPermanentForAbility(chosenPermanentId);
        }
    }

    private void recordTrackedExiledCard(CardEffect costEffect, Permanent source, Permanent chosen) {
        if (costEffect instanceof CostEffect cost && cost.tracksExiledCard() && chosen != null) {
            source.setChosenCard(chosen.getCard());
        }
    }

    private Card trackedExiledCardSnapshot(List<CardEffect> abilityEffects, Permanent source) {
        boolean tracksExiledCard = abilityEffects.stream()
                .filter(CostEffect.class::isInstance)
                .map(CostEffect.class::cast)
                .anyMatch(CostEffect::tracksExiledCard);
        return tracksExiledCard ? source.getChosenCard() : null;
    }

    /**
     * Remembers the land sacrificed to pay a {@link SacrificePermanentCost} when the ability adds
     * mana of a type that land could produce (Squandered Resources) or grants landwalk of its land
     * types (Excavator). The land's card is stored on the source so the effect can still read it
     * after the land has left the battlefield.
     */
    private void recordSacrificedLandCard(GameData gameData, CardEffect costEffect, Permanent source, int abilityIndex,
                                          Permanent sacrificed) {
        if (costEffect instanceof CostEffect cost && cost.tracksSacrificedCard() && sacrificed != null) {
            source.setChosenCard(permanentRemovalService.snapshotEffectivePermanentCard(gameData, sacrificed));
        }
        if (costEffect instanceof CostEffect cost
                && cost.recordsSacrificedPermanentSnapshot() && sacrificed != null) {
            // The snapshot keeps the sacrificed creature's subtypes as they were when it was sacrificed (CR 608.2h),
            // including ones granted by a permanent that may leave before the ability resolves (Maskwood Nexus).
            Permanent snapshot = new Permanent(sacrificed);
            snapshot.setLastKnownSubtypes(Set.copyOf(gameQueryService.getEffectiveSubtypes(gameData, sacrificed)));
            source.setChosenSacrificedPermanentSnapshot(snapshot);
            source.setChosenSacrificedPower(gameQueryService.getEffectivePower(gameData, sacrificed));
            source.setChosenSacrificedToughness(gameQueryService.getEffectiveToughness(gameData, sacrificed));
            source.setChosenSacrificedColorCount(gameQueryService.getEffectiveColors(gameData, sacrificed).size());
        }
        if (!(costEffect instanceof SacrificePermanentCost sacrificeCost) || sacrificeCost.multiple()
                || sacrificed == null
                || !sacrificed.getCard().hasType(CardType.LAND)) {
            return;
        }
        List<ActivatedAbility> abilities = source.getCard().getActivatedAbilities(Zone.BATTLEFIELD);
        if (abilityIndex < 0 || abilityIndex >= abilities.size()) {
            return;
        }
        boolean recordsProducedManaTypes = abilities.get(abilityIndex).getEffects().stream()
                .anyMatch(effect -> effect instanceof AwardManaOfTypeLandsCouldProduceEffect mana
                        && mana.scope() == ManaColorLandScope.SACRIFICED_FOR_COST);
        boolean recordsLandTypes = abilities.get(abilityIndex).getEffects().stream()
                .anyMatch(GrantLandwalkOfSacrificedLandToTargetEffect.class::isInstance);
        if (recordsProducedManaTypes || recordsLandTypes) {
            source.setChosenCard(sacrificed.getCard());
        }
        if (recordsLandTypes) {
            Card snapshot = sacrificed.getCard().createRuntimeCopy();
            snapshot.setSubtypes(new ArrayList<>(gameQueryService.effectiveBasicLandTypes(gameData, sacrificed)));
            source.setChosenCard(snapshot);
        }
        if (recordsProducedManaTypes) {
            source.setChosenSacrificedPermanentSnapshot(new Permanent(sacrificed));
        }
    }

    /**
     * The activated abilities a permanent has now, in {@code abilityIndex} order
     * ({@link ActivationSources#battlefieldAbilities}).
     */
    public List<ActivatedAbility> getEffectiveActivatedAbilities(GameData gameData, Permanent permanent) {
        return activationSources.battlefieldAbilities(gameData, permanent);
    }

    private String effectiveAbilityManaCost(GameData gameData, Permanent permanent, ActivatedAbility ability) {
        if (!ability.isManaCostOfEnchantedPermanent()) {
            return ability.getManaCost();
        }
        if (!permanent.isAttached()) {
            return null;
        }
        Permanent enchantedPermanent = gameQueryService.findPermanentById(gameData, permanent.getAttachedTo());
        if (enchantedPermanent == null) {
            return null;
        }
        ManaCost enchantedManaCost = gameQueryService.getPermanentManaCost(gameData, enchantedPermanent);
        return enchantedManaCost == null ? null : enchantedManaCost.toManaCostString();
    }

    /**
     * Whether {@code playerId} pays {0} rather than {@code abilityCost}, the mana cost of a permanent's
     * {@code ability} (Advancing the Spirit). A player who pays {0} can choose no X but 0 (CR 107.3b, 601.2b, 602.2b),
     * so an announced X above 0 in that cost declines the {0} and the printed cost is paid.
     */
    private boolean paysZeroRatherThanManaCost(GameData gameData, UUID playerId, ActivatedAbility ability,
                                               String abilityCost, int xValue) {
        if (xValue > 0 && abilityCost != null && new ManaCost(abilityCost).hasX()) {
            return false;
        }
        return castingCostService.paysZeroRatherThanAbilityCost(gameData, playerId, ability);
    }

    private ManaCost effectiveAbilityManaCostForPayment(GameData gameData, Permanent permanent,
                                                        ActivatedAbility ability) {
        String abilityManaCost = effectiveAbilityManaCost(gameData, permanent, ability);
        if (abilityManaCost == null) {
            return null;
        }
        ManaCost cost = new ManaCost(abilityManaCost);
        if (ability.isPowerUpAbility()
                && EntryHistory.permanentEntered(gameData.turnHistory(), permanent)
                && gameQueryService.getPermanentManaCost(gameData, permanent) != null) {
            cost = cost.reducedBy(gameQueryService.getPermanentManaCost(gameData, permanent));
        }
        return cost;
    }

    private ManaCost applySourceChosenColorRestriction(Permanent permanent, ActivatedAbility ability,
                                                       ManaCost cost) {
        if (cost == null || !ability.isSourceChosenColorManaOnly() || permanent.getChosenColor() == null) {
            return cost;
        }
        return cost.withGenericCostsAsColor(ManaColor.valueOf(permanent.getChosenColor().name()));
    }

    /**
     * Resolves the source permanent for an activation. {@code permanentIndex} is an index into the
     * activating player's own battlefield for the common case (a player activating an ability of a
     * permanent they control). If it doesn't resolve there, the ability may be one that
     * "any player may activate" (e.g. Oona's Prowler): the index is then interpreted against every
     * other player's battlefield, and only a permanent whose ability at {@code abilityIndex} is
     * flagged {@link ActivatedAbility#isActivatableByAnyPlayer()} or
     * {@link ActivatedAbility#isActivatableOnlyByOwner()} is accepted. Returns {@code null} if nothing legal is found.
     * The client names a permanent by this index; the activation itself names it by id
     * ({@link ActivationSource.OnBattlefield}).
     */
    public Permanent findActivationSource(GameData gameData, UUID activatorId, int permanentIndex,
                                          Integer abilityIndex) {
        int idx = abilityIndex != null ? abilityIndex : 0;
        List<Permanent> own = gameData.playerBattlefields.get(activatorId);
        Permanent ownCandidate = null;
        if (own != null && permanentIndex >= 0 && permanentIndex < own.size()) {
            ownCandidate = own.get(permanentIndex);
            List<ActivatedAbility> abilities = getEffectiveActivatedAbilities(gameData, ownCandidate);
            if (idx >= 0 && idx < abilities.size()) {
                return ownCandidate;
            }
            // A printed ability can be absent from this list because the permanent has lost its
            // abilities. Keep that permanent as the intended source so activation fails locally rather
            // than selecting an opponent's unrelated "any player may activate" permanent at the same
            // battlefield index.
            if (idx >= 0 && idx < ManaAbilities.withIntrinsic(ownCandidate.getCard()).size()) {
                return ownCandidate;
            }
        }
        for (Map.Entry<UUID, List<Permanent>> entry : gameData.playerBattlefields.entrySet()) {
            if (entry.getKey().equals(activatorId)) {
                continue;
            }
            List<Permanent> battlefield = entry.getValue();
            if (permanentIndex < 0 || permanentIndex >= battlefield.size()) {
                continue;
            }
            Permanent candidate = battlefield.get(permanentIndex);
            List<ActivatedAbility> abilities = getEffectiveActivatedAbilities(gameData, candidate);
            if (idx >= 0 && idx < abilities.size()
                    && (abilities.get(idx).isActivatableByAnyPlayer()
                    || abilities.get(idx).isActivatableOnlyByOwner())) {
                return candidate;
            }
        }
        return ownCandidate;
    }

    private ActivatedAbility resolveAbility(GameData gameData, Permanent permanent, Integer abilityIndex) {
        List<ActivatedAbility> abilities = getEffectiveActivatedAbilities(gameData, permanent);
        int idx = abilityIndex != null ? abilityIndex : 0;
        if (idx < 0 || idx >= abilities.size()) {
            throw new IllegalStateException("Invalid ability index");
        }
        return abilities.get(idx);
    }

    /**
     * Pure legality query: could {@code playerId} legally activate the ability at
     * {@code abilityIndex} on {@code permanent} right now, disregarding target choice?
     * X is assumed to be the ability's minimum legal value, and "choose one that hasn't been chosen" to choose its first
     * unused mode. Mana affordability is checked against
     * {@code manaPool}, which may be hypothetical (the AI passes the pool of mana it could produce).
     * Never mutates game state.
     */
    public boolean canActivateAbility(GameData gameData, UUID playerId, Permanent permanent,
                                      int abilityIndex, ManaPool manaPool) {
        return canActivateAbility(gameData, playerId, permanent, abilityIndex, manaPool, null, null);
    }

    /**
     * Pure legality query that includes the generic cost imposed by the proposed targets.
     */
    public boolean canActivateAbility(GameData gameData, UUID playerId, Permanent permanent,
                                      int abilityIndex, ManaPool manaPool, UUID targetId,
                                      List<UUID> targetIds) {
        List<ActivatedAbility> abilities = getEffectiveActivatedAbilities(gameData, permanent);
        if (abilityIndex < 0 || abilityIndex >= abilities.size()) {
            return false;
        }
        ActivatedAbility ability = abilities.get(abilityIndex);
        int dryRunXValue = ability.isModalModesMustBeUnused() ? firstUnusedMode(permanent, ability)
                : Math.max(0, ability.getMinimumXValue());
        boolean usesCreatureManaPayment = ability.getEffects().stream()
                .anyMatch(TapCreaturesForManaCost.class::isInstance);
        List<UUID> abilityTargetIds = usesCreatureManaPayment ? List.of() : targetIds;
        int additionalGenericCost = getActivatedAbilityAdditionalGenericCost(
                gameData, playerId, permanent, ability, targetId, abilityTargetIds, dryRunXValue);
        if (checkActivationLegality(gameData, playerId, permanent, ability, abilityIndex, dryRunXValue, manaPool,
                additionalGenericCost, usesCreatureManaPayment ? targetIds : null).isPresent()) {
            return false;
        }
        if (!ability.isSoleTargetChosenByOpponent()) {
            return true;
        }
        int permanentIndex = gameData.playerBattlefields.getOrDefault(playerId, List.of()).indexOf(permanent);
        return ActivationTargets.checkOpponentChosenSoleTarget(targetId, abilityTargetIds,
                activationTargets.opponentChosenSoleTargets(gameData, playerId, permanent, ability, permanentIndex,
                        dryRunXValue)).isEmpty();
    }

    /** The first mode of {@code ability} that {@code permanent} hasn't used, or its first mode when it used them all. */
    private static int firstUnusedMode(Permanent permanent, ActivatedAbility ability) {
        ChooseOneEffect modal = ability.modalEffectAtActivation();
        return IntStream.range(0, modal.options().size())
                .filter(mode -> !permanent.getChosenModeLabels().contains(modal.options().get(mode).label()))
                .findFirst().orElse(0);
    }

    /**
     * Returns the generic cost adjustment that applies to an activated ability in the proposed
     * activation context. This is shared by dry-run legality checks, AI mana planning, and payment.
     */
    public int getActivatedAbilityAdditionalGenericCost(
            GameData gameData, UUID playerId, Permanent permanent, int abilityIndex,
            UUID targetId, List<UUID> targetIds) {
        ActivatedAbility ability = resolveAbility(gameData, permanent, abilityIndex);
        return getActivatedAbilityAdditionalGenericCost(
                gameData, playerId, permanent, ability, targetId, targetIds);
    }

    private int getActivatedAbilityAdditionalGenericCost(
            GameData gameData, UUID playerId, Permanent permanent, ActivatedAbility ability,
            UUID targetId, List<UUID> targetIds) {
        return getActivatedAbilityAdditionalGenericCost(
                gameData, playerId, permanent, ability, targetId, targetIds, 0);
    }

    private int getActivatedAbilityAdditionalGenericCost(
            GameData gameData, UUID playerId, Permanent permanent, ActivatedAbility ability,
            UUID targetId, List<UUID> targetIds, int effectiveXValue) {
        int additionalGenericCost =
                castingCostService.getTargetingSubtypeTax(gameData, playerId, targetId, targetIds, true)
                        + castingCostService.getActivatedAbilityActivationTax(
                        gameData, playerId, permanent, ability, isManaAbility(ability));
        String abilityCost = effectiveAbilityManaCost(gameData, permanent, ability);
        // With no mana cost, or {0} paid rather than it, the increases and reductions still apply to that cost
        // (CR 118.9d, 601.2f, 602.2b).
        boolean paysManaCost = abilityCost != null
                && !paysZeroRatherThanManaCost(gameData, playerId, ability, abilityCost, effectiveXValue);
        ManaCost manaCost = paysManaCost
                ? effectiveAbilityManaCostForPayment(gameData, permanent, ability) : new ManaCost("{0}");
        int genericCost = manaCost.getGenericCost() - manaCost.getUnusedReduction();
        AbilityCostReductions reductions = new AbilityCostReductions();
        additionalGenericCost += castingCostService.addOwnActivationCostModifiers(gameData, reductions, ability,
                new AmountContext(playerId, permanent, targetId, effectiveXValue, 0).withTargetIds(targetIds),
                paysManaCost);
        if (abilityCost != null) {
            castingCostService.addControllerAbilityCostReductions(
                    reductions, gameData, playerId, permanent, ability, targetId, targetIds);
        }
        castingCostService.addSymmetricAbilityCostReductions(
                reductions, gameData, permanent, ability, targetId, targetIds);
        reductions.add(castingCostService.getTargetingAbilityCostReduction(
                gameData, playerId, permanent, ability, targetId, targetIds), false);
        // The reductions lower the total cost, its increases included (CR 601.2f), down to no generic mana.
        int xAndIncreases = effectiveXValue * manaCost.getXSymbolCount() + additionalGenericCost;
        return additionalGenericCost - reductions.amountOff(
                genericCost + xAndIncreases, manaCost.getManaValue() + xAndIncreases);
    }

    private ManaCost applyActivatedAbilityManaCostReductions(
            GameData gameData, UUID playerId, Permanent permanent, ActivatedAbility ability,
            UUID targetId, int xValue, ManaCost cost) {
        if (cost == null) {
            return null;
        }
        ManaCost effectiveCost = cost;
        AmountContext context = new AmountContext(playerId, permanent, targetId, xValue, 0,
                false, null, List.of(), permanent.getCard());
        for (CardEffect effect : ability.getEffects()) {
            if (effect instanceof ActivationCostModifierEffect modifier) {
                int amount = amountEvaluationService.evaluate(gameData, modifier.amount(), context);
                ManaCost reduction = modifier.manaCostReduction(amount);
                if (reduction != null) {
                    effectiveCost = effectiveCost.reducedBy(reduction);
                }
            }
        }
        if (ability.definesXInActivationCost()) {
            effectiveCost.asAnnouncedXCost();
        }
        return effectiveCost;
    }

    /**
     * Why {@code playerId} can't activate {@code ability}, the first rule violated of every state-based
     * (target-independent) legality check, empty when they can. Changes nothing.
     * This is the single source of truth for activation legality: {@code activateAbilityInternalImpl}
     * calls it before paying any cost, and AI players query it via {@link #canActivateAbility}.
     * Spell-target and target legality are validated separately where the chosen targets are known.
     *
     * @param manaPool              pool to check mana affordability against (may be hypothetical)
     * @param additionalGenericCost extra generic mana required, e.g. targeting tax; 0 when unknown
     */
    public Optional<GameText> checkActivationLegality(GameData gameData, UUID playerId, Permanent permanent,
                                                      ActivatedAbility ability, int abilityIndex, int xValue,
                                                      ManaPool manaPool, int additionalGenericCost) {
        return checkActivationLegality(gameData, playerId, permanent, ability, abilityIndex, xValue,
                manaPool, additionalGenericCost, null);
    }

    private Optional<GameText> checkActivationLegality(GameData gameData, UUID playerId, Permanent permanent,
                                                       ActivatedAbility ability, int abilityIndex, int xValue,
                                                       ManaPool manaPool, int additionalGenericCost,
                                                       List<UUID> selectedCreatureManaPaymentIds) {
        List<CardEffect> abilityEffects = ability.getEffects();

        if (abilityEffects.stream().anyMatch(effect -> effect instanceof UnattachEquipmentEffect unattach
                && unattach.equipmentId() == null)
                && !permanent.isAttached()) {
            return Optional.of(GameText.plain("This ability can only be activated while attached"));
        }

        if (xValue < ability.getMinimumXValue()) {
            return Optional.of(GameText.plain("X must be at least " + ability.getMinimumXValue()));
        }
        if (ability.getMaximumXValue() != null) {
            int maximumX = amountEvaluationService.evaluate(
                    gameData, ability.getMaximumXValue(), new AmountContext(playerId, permanent, null, xValue, 0));
            if (xValue > maximumX) {
                return Optional.of(GameText.plain("X can't be greater than " + maximumX));
            }
        }
        if (ability.isModalModesMustBeUnused()) {
            ChooseOneEffect modal = ability.modalEffectAtActivation();
            int modeIndex = modal.decodeModeIndices(xValue).getFirst();
            String modeLabel = modal.options().get(modeIndex).label();
            if (permanent.getChosenModeLabels().contains(modeLabel)) {
                return Optional.of(GameText.plain("That mode has already been chosen"));
            }
        }
        // Who may activate it, its prohibitions, timing and limits, and the checks only a permanent meets.
        Optional<GameText> refusal =
                activationLegality.check(gameData, playerId, activationSources.ofPermanent(gameData, permanent), ability,
                abilityIndex, xValue);
        if (refusal.isPresent()) {
            return refusal;
        }

        if (ability.isSpecialAction()) {
            ManaCost specialActionCost = ability.getManaCost() == null
                    ? null : new ManaCost(ability.getManaCost());
            if (specialActionCost != null && gameQueryService.canPayBlackManaWithLife(gameData, playerId)) {
                specialActionCost = specialActionCost.withBlackManaAsPhyrexian();
            }
            ManaPool specialActionPool = manaPool != null ? manaPool : new ManaPool();
            ManaSpendContext specialActionContext = manaSpendRules.contextFor(gameData, playerId, specialActionPool,
                    new ManaPaidFor.SpecialAction());
            if (specialActionCost != null && phyrexianLife(gameData, playerId, specialActionCost, true, 0,
                    settled -> settled.canPayForSpecialAction(specialActionPool, specialActionContext)) == null) {
                return Optional.of(GameText.plain("Not enough mana to pay for this special action"));
            }
            return activationCosts.checkPayable(activationCostContext(gameData, playerId, permanent.getCard(),
                    permanent.getId()), ability, ActivationCosts.costsOf(ability), xValue);
        }

        // Every cost a handler pays, as the activation of an ability of a card in any other zone asks it.
        boolean manaAbility = isManaAbility(ability, abilityEffects);
        refusal = activationCosts.checkPayable(activationCostContext(gameData, playerId, permanent.getCard(),
                permanent.getId()), ability, ActivationCosts.costsOf(ability), xValue);
        if (refusal.isPresent()) {
            return refusal;
        }

        String abilityCost = effectiveAbilityManaCost(gameData, permanent, ability);
        if (paysZeroRatherThanManaCost(gameData, playerId, ability, abilityCost, xValue)) {
            abilityCost = null;
        }
        if (ability.isManaCostOfEnchantedPermanent() && abilityCost == null) {
            return Optional.of(GameText.plain("The enchanted permanent has no mana cost"));
        }
        refusal =
                checkCreatureManaPayment(gameData, playerId, permanent, ability, abilityCost, xValue, additionalGenericCost,
                selectedCreatureManaPaymentIds);
        if (refusal.isPresent()) {
            return refusal;
        }
        int creatureManaPaymentCount = selectedCreatureManaPaymentIds != null ? selectedCreatureManaPaymentIds.size()
                : mostCreaturesPayingMana(gameData, playerId, permanent, ability, abilityCost, xValue,
                additionalGenericCost);
        ManaCost effectiveManaCost = abilityCost == null
                ? null : effectiveAbilityManaCostForPayment(gameData, permanent, ability);
        effectiveManaCost = applyActivatedAbilityManaCostReductions(
                gameData, playerId, permanent, ability, null, xValue, effectiveManaCost);
        effectiveManaCost = applySourceChosenColorRestriction(permanent, ability, effectiveManaCost);
        refusal = activationCosts.checkPayable(activationCostContext(gameData, playerId, permanent.getCard(),
                permanent.getId()), ability, ActivationCosts.costsOf(imposedCosts(gameData, permanent, ability,
                abilityCost, effectiveManaCost)), xValue);
        if (refusal.isPresent()) {
            return refusal;
        }

        WaterbendCost waterbendCost = abilityEffects.stream()
                .filter(WaterbendCost.class::isInstance)
                .map(WaterbendCost.class::cast)
                .findFirst()
                .orElse(null);
        if (waterbendCost != null && minimumWaterbendTaps(
                gameData, playerId, permanent, ability, waterbendCost.effectiveAmount(xValue)) < 0) {
            return Optional.of(GameText.plain("Not enough mana or untapped artifacts and creatures to pay waterbend cost"));
        }

        // Mana affordability (CR 602.2b — checked before entering interactive cost choices)
        if (abilityEffects.stream().anyMatch(PayMulticoloredSourceManaCost.class::isInstance)) {
            if (manaPool == null || manaPool.getSourceManaTotal(ManaSourceTrait.MULTICOLORED) < 1
                    || manaPool.getTotalAllMana() < 2) {
                return Optional.of(GameText.plain(
                        "One mana must come from a source that could produce two or more colors"));
            }
        }
        if (abilityCost != null) {
            ManaCost preCheck = effectiveManaCost;
            if (preCheck != null && gameQueryService.canPayBlackManaWithLife(gameData, playerId)) {
                preCheck = preCheck.withBlackManaAsPhyrexian();
            }
            ManaPool affordabilityPool = manaPool;
            ManaSpendContext spendContext = manaPool == null ? ManaSpendContext.of(ManaSpendContext.Purpose.ABILITY)
                    : activationContext(gameData, playerId, manaPool, permanent, ability);
            int effectiveAdditionalGenericCost = additionalGenericCost - creatureManaPaymentCount;
            if (preCheck.hasPhyrexianMana()) {
                int paidX = preCheck.hasX() ? xValue : 0;
                Predicate<ManaCost> payable = settled -> settled.canPay(affordabilityPool, spendContext, paidX,
                        effectiveAdditionalGenericCost);
                // The cost without its Phyrexian symbols is payable, so it is life that can't pay them.
                if (phyrexianLife(gameData, playerId, preCheck, gameQueryService.canPayLifeForCosts(gameData,
                        manaAbility), 0, payable) == null && payable.test(preCheck)) {
                    return Optional.of(GameText.plain(!gameQueryService.canPayLifeForCosts(gameData, manaAbility)
                            || !gameQueryService.canPlayerLoseLife(gameData, playerId)
                            ? "Players can't pay life to activate abilities" : "Not enough life to activate ability"));
                }
            }
            int checkedX = preCheck.hasX() ? xValue : 0;
            if (preCheck.hasX() && ability.getXColorRestrictions() != null) {
                if (!preCheck.canPay(affordabilityPool, spendContext, xValue, ability.getXColorRestrictions(),
                        effectiveAdditionalGenericCost)) {
                    return Optional.of(GameText.plain("Not enough mana to activate ability"));
                }
            } else {
                if (!preCheck.canPay(affordabilityPool, spendContext, checkedX, effectiveAdditionalGenericCost)) {
                    return Optional.of(GameText.plain("Not enough mana to activate ability"));
                }
            }
        } else if (additionalGenericCost - creatureManaPaymentCount > 0) {
            // No base mana cost but targeting tax applies — validate player can pay the tax
            if (!new ManaCost("{" + (additionalGenericCost - creatureManaPaymentCount) + "}")
                    .canPay(manaPool, activationContext(gameData, playerId, manaPool, permanent, ability), 0)) {
                return Optional.of(GameText.plain("Not enough mana to activate ability"));
            }
        }

        // Imprinted-copy X requirement — unless this same ability's exile cost sets the imprint
        // during payment, in which case the check runs after that cost (checkImprintedCopyXValue)
        if (abilityEffects.stream().noneMatch(effect -> effect instanceof ExileCardsFromGraveyardCost exile
                && exile.oneFromYourGraveyard() && exile.imprintOnSource())) {
            return checkImprintedCopyXValue(gameData, permanent, abilityEffects, xValue);
        }
        return Optional.empty();
    }

    /**
     * Why X can't be {@code effectiveXValue} for an imprinted-card X-cost ability, empty when it can (Prototype Portal,
     * Elite Arcanist). Per ruling: "You may not activate the second ability if no card has been exiled with Prototype
     * Portal." X is defined by the exiled card's mana value (not chosen freely), so no imprint = can't activate.
     */
    private Optional<GameText> checkImprintedCopyXValue(GameData gameData, Permanent permanent,
                                                        List<CardEffect> abilityEffects, int effectiveXValue) {
        ImprintedCardXCostEffect imprintedCopyEffect = abilityEffects.stream()
                .filter(ImprintedCardXCostEffect.class::isInstance)
                .map(ImprintedCardXCostEffect.class::cast)
                .filter(ImprintedCardXCostEffect::requiresImprintedXCost)
                .findFirst().orElse(null);
        if (imprintedCopyEffect != null) {
            Card imprintedCard = gameData.getImprintedCard(permanent.getCard());
            if (imprintedCard == null || gameData.findExiledCard(imprintedCard.getId()) == null) {
                return Optional.of(GameText.builder().text("No card has been exiled with ")
                        .ref(FaceDownVisibility.ref(gameData, permanent)).build());
            }
            List<Card> exiledWithSource = gameData.getCardsExiledWith(permanent.getId(), permanent.getCard());
            int requiredX = exiledWithSource.size() > 1
                    ? exiledWithSource.stream().mapToInt(gameData::manaValueOf).sum()
                    : gameData.manaValueOf(imprintedCard);
            if (effectiveXValue != requiredX) {
                return Optional.of(GameText.plain("X must equal the mana value of the imprinted card (" + requiredX + ")"));
            }
        }
        return Optional.empty();
    }

    private int effectiveAbilityIndex(Integer abilityIndex) {
        return abilityIndex != null ? abilityIndex : 0;
    }

    /**
     * Completes the activation waiting on its craft materials, {@code cardIds}, once they fit the choice offered.
     */
    public void handleCraftMaterialChosen(GameData gameData, Player player,
                                          PendingInteraction.CraftMaterialChoice choice,
                                          List<UUID> cardIds) {
        if (!player.getId().equals(choice.playerId())) {
            throw new IllegalStateException("Not your turn to choose");
        }
        PendingInteraction.CraftMaterialChoice activeChoice =
                gameData.interaction.activeInteraction(PendingInteraction.CraftMaterialChoice.class);
        if (activeChoice == null || !activeChoice.equals(choice)) {
            throw new IllegalStateException("Not awaiting craft material choice");
        }
        if (cardIds == null
                || cardIds.size() < choice.minimumCards()
                || cardIds.size() > choice.maximumCards()
                || new HashSet<>(cardIds).size() != cardIds.size()
                || !choice.validCardIds().containsAll(cardIds)) {
            throw new IllegalStateException("Choose between " + choice.minimumCards() + " and "
                    + choice.maximumCards() + " valid craft materials");
        }
        abilityActivationPipeline.answerCost(gameData, player, key -> CostPayment.cardIds(key, cardIds));
    }

    private static CounterType pickCounterKind(List<CounterType> kinds, String label) {
        return kinds.stream()
                .filter(kind -> ChoiceContext.AdjustChosenCounterTypeChoice.counterLabel(kind).equals(label))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Invalid counter kind: " + label));
    }

    /**
     * The life a {@link PayLifeCost} asks of the activating player: read against that player, the source permanent
     * ("pay 3 life for each velocity counter on this enchantment"; null for a card in a graveyard or hand) and the
     * announced X.
     */
    private int lifePaymentAmount(GameData gameData, UUID playerId, Permanent permanent, PayLifeCost cost, int xValue) {
        return lifeCostHandler().amount(activationCostContext(gameData, playerId,
                permanent == null ? null : permanent.getCard(), permanent == null ? null : permanent.getId()), cost,
                xValue);
    }

    /** Any life cost, to find the life cost's handler by. */
    private static final PayLifeCost LIFE_COST_KEY = new PayLifeCost(0);

    private PayLifeCostHandler lifeCostHandler() {
        return (PayLifeCostHandler) costHandlerRegistry.handlerFor(LIFE_COST_KEY);
    }

    /**
     * The counters the loyalty or spark cost of {@code ability} puts, before any replacement applies: none for a cost
     * that removes some, or one paid with toughness.
     */
    private List<ChoiceContext.PlannedCounters> loyaltyCountersPut(GameData gameData, UUID playerId,
                                                                   Permanent permanent, ActivatedAbility ability,
                                                                   int effectiveXValue) {
        if (ability.getLoyaltyCost() == null || ability.isToughnessAsLoyalty()) {
            return List.of();
        }
        int count = ability.isSparkAbility() ? ability.getLoyaltyCost()
                : activationLegality.loyaltyCostChange(gameData, playerId, permanent, ability, effectiveXValue);
        if (count <= 0) {
            return List.of();
        }
        return List.of((ability.isSparkAbility()
                ? ChoiceContext.PlannedCounters.onPlayer(playerId, PlayerCounterType.SPARK, count, playerId)
                : new ChoiceContext.PlannedCounters(permanent.getId(), CounterType.LOYALTY, count, playerId))
                .putBy(CounterCause.COST));
    }

    private void payLoyaltyCost(GameData gameData, UUID playerId, Permanent permanent, ActivatedAbility ability, int effectiveXValue) {
        int loyaltyCost = activationLegality.loyaltyCostChange(gameData, playerId, permanent, ability, effectiveXValue);
        gameData.activationLoyaltyCountersRemoved =
                !ability.isToughnessAsLoyalty() && loyaltyCost < 0 ? -loyaltyCost : 0;
        if (ability.isToughnessAsLoyalty()) {
            permanent.setToughnessAsLoyalty(
                    gameQueryService.getToughnessAsLoyalty(permanent) + loyaltyCost);
        } else if (loyaltyCost > 0) {
            // A positive loyalty cost puts counters, so counter-placement replacements apply
            // (Vorinclex doubles the full cost, including Carth's additional +1).
            int placed = CounterPaymentSupport.decided(gameData, loyaltyCountersPut(gameData, playerId, permanent,
                    ability, effectiveXValue).getFirst()).orElseGet(() -> gameQueryService.replaceCounters(gameData,
                    permanent, CounterType.LOYALTY, loyaltyCost, playerId, CounterCause.COST));
            permanent.setCounterCount(CounterType.LOYALTY,
                    permanent.getCounterCount(CounterType.LOYALTY) + placed);
            if (placed > 0) {
                permanentCounterSupport.announceCountersPut(gameData, permanent,
                        Map.of(CounterType.LOYALTY, placed), playerId);
            }
        } else {
            permanent.setCounterCount(CounterType.LOYALTY,
                    permanent.getCounterCount(CounterType.LOYALTY) + loyaltyCost);
            gameData.reportCountersRemoved(permanent);
        }
        permanent.setLoyaltyActivationsThisTurn(permanent.getLoyaltyActivationsThisTurn() + 1);
    }

    private void paySparkCost(GameData gameData, UUID playerId, ActivatedAbility ability) {
        int sparkCost = ability.getLoyaltyCost();
        // A positive cost puts spark counters, so counter-placement replacements apply, as to a loyalty cost.
        int change = sparkCost > 0
                ? CounterPaymentSupport.decided(gameData, ChoiceContext.PlannedCounters.onPlayer(playerId,
                PlayerCounterType.SPARK, sparkCost, playerId)).orElseGet(() -> gameQueryService.replacePlayerCounters(
                gameData, playerId, PlayerCounterType.SPARK, sparkCost, playerId))
                : sparkCost;
        gameData.playerSparkCounters.put(playerId,
                gameData.playerSparkCounters.getOrDefault(playerId, 0) + change);
    }

    /**
     * The untapped artifacts and creatures {@code playerId} could tap for the waterbend cost of {@code source}'s
     * {@code ability} (CR 701.67a), without {@code source} when the ability taps it for its own {T}.
     */
    private List<UUID> waterbendCandidates(GameData gameData, UUID playerId, Permanent source,
                                           ActivatedAbility ability) {
        return permanentTapPaymentSupport.candidateIds(activationCostContext(gameData, playerId, source.getCard(),
                source.getId()), permanent -> paysForWaterbend(gameData, permanent), ability.isRequiresTap());
    }

    private boolean paysForWaterbend(GameData gameData, Permanent permanent) {
        return gameQueryService.isArtifact(gameData, permanent) || gameQueryService.isCreature(gameData, permanent);
    }

    /** The fewest permanents tapped for {@code amount} of waterbend that leave mana the pool can pay, or -1. */
    private int minimumWaterbendTaps(GameData gameData, UUID playerId, Permanent source,
                                     ActivatedAbility ability, int amount) {
        int maxTaps = Math.min(amount, waterbendCandidates(gameData, playerId, source, ability).size());
        for (int taps = 0; taps <= maxTaps; taps++) {
            if (canPayWaterbendMana(gameData, playerId, source, ability, amount - taps)) {
                return taps;
            }
        }
        return -1;
    }

    /**
     * The artifacts and creatures tapped for {@code cost}, the waterbend cost {@code key} of {@code ability}, each
     * paying for one generic mana of it (CR 701.67a), chosen before anything is paid: those {@code request} names, or
     * the only ones that can be when there is no choice.
     *
     * @return their ids, or {@code null} when the player is asked first
     */
    private List<UUID> chooseWaterbendTaps(CostContext context, Permanent source, ActivatedAbility ability,
                                           WaterbendCost cost, CostKey key, ActivationRequest request, int xValue) {
        if (request.names(key)) {
            List<UUID> named = request.payment(key).permanentIds();
            requireWaterbendTaps(context, source, ability, cost, xValue, named);
            return named;
        }
        GameData gameData = context.gameData();
        int amount = cost.effectiveAmount(xValue);
        List<UUID> candidates = waterbendCandidates(gameData, context.payerId(), source, ability);
        int minimum = minimumWaterbendTaps(gameData, context.payerId(), source, ability, amount);
        if (minimum < 0) {
            throw new IllegalStateException("Not enough mana or untapped artifacts and creatures to pay waterbend cost");
        }
        int maximum = Math.min(amount, candidates.size());
        List<UUID> fewest = List.copyOf(candidates.subList(0, minimum));
        if (maximum == 0 || minimum == candidates.size()) {
            return fewest;
        }
        String count = minimum == maximum ? String.valueOf(minimum)
                : minimum == 0 ? "up to " + maximum : minimum + " to " + maximum;
        activationCosts.askForPermanents(context, request, key, candidates, maximum, fewest, " — choose " + count
                + " untapped artifacts and creatures to tap for waterbend. Each pays for {1}.");
        return null;
    }

    /**
     * Refuses {@code permanentIds}, named to be tapped for the waterbend cost {@code cost}, unless each could be tapped
     * for it, they are no more than its generic mana and the mana pool can pay the rest.
     */
    private void requireWaterbendTaps(CostContext context, Permanent source, ActivatedAbility ability,
                                      WaterbendCost cost, int xValue, List<UUID> permanentIds) {
        int amount = cost.effectiveAmount(xValue);
        if (permanentIds.size() > amount) {
            throw new IllegalStateException("Too many permanents chosen for the waterbend cost");
        }
        GameData gameData = context.gameData();
        GameActionException.throwIfPresent(permanentTapPaymentSupport.check(context, permanentIds,
                permanent -> paysForWaterbend(gameData, permanent), ability.isRequiresTap(),
                "Waterbend can tap only artifacts or creatures"));
        if (!canPayWaterbendMana(gameData, context.payerId(), source, ability, amount - permanentIds.size())) {
            throw new IllegalStateException("Not enough mana to pay the remaining waterbend cost");
        }
    }

    private boolean canPayWaterbendMana(GameData gameData, UUID playerId, Permanent source,
                                        ActivatedAbility ability, int amount) {
        if (amount <= 0) {
            return true;
        }
        ManaPool manaPool = gameData.playerManaPools.get(playerId);
        if (manaPool == null) {
            return false;
        }
        return waterbendMana(ability, amount).canPay(manaPool,
                activationContext(gameData, playerId, manaPool, source, ability), 0);
    }

    /** {@code amount} generic mana of {@code ability}'s waterbend cost, which may be the value of its {X}. */
    private static ManaCost waterbendMana(ActivatedAbility ability, int amount) {
        ManaCost mana = new ManaCost("{" + amount + "}");
        return ability.hasXInActivationCost() ? mana.asAnnouncedXCost() : mana;
    }

    private void payWaterbendCost(GameData gameData, UUID playerId, Permanent source,
                                  ActivatedAbility ability, WaterbendCost cost,
                                  int announcedXValue, List<UUID> taps) {
        int stackBeforeWaterbendTriggers = gameData.stack.size();
        permanentTapPaymentSupport.tap(CostContext.activation(gameData,
                        new Player(playerId, gameData.playerIdToName.get(playerId)), source.getCard(), source.getId()),
                permanentTapPaymentSupport.permanents(gameData, taps), PermanentTapPaymentSupport.TapStep.WATERBEND);

        int remaining = cost.effectiveAmount(announcedXValue) - taps.size();
        if (remaining > 0) {
            payManaCost(waterbendMana(ability, remaining), gameData, playerId,
                    activationContext(gameData, playerId, source, ability), 0, 0, null, null);
        }
        ActionEvents.bent(gameData, playerId, BendingType.WATERBEND);
        if (gameData.stack.size() > stackBeforeWaterbendTriggers) {
            gameData.pendingActivatedAbilityCostTriggers.addAll(new ArrayList<>(
                    gameData.stack.subList(stackBeforeWaterbendTriggers, gameData.stack.size())));
            gameData.stack.subList(stackBeforeWaterbendTriggers, gameData.stack.size()).clear();
        }
    }

    /**
     * The most creatures {@code playerId} could tap for mana of {@code ability}'s cost ({@link
     * TapCreaturesForManaCost}), 0 when it has no such cost.
     */
    private int mostCreaturesPayingMana(GameData gameData, UUID playerId, Permanent source, ActivatedAbility ability,
                                        String abilityCost, int xValue, int additionalGenericCost) {
        if (ability.getEffects().stream().noneMatch(TapCreaturesForManaCost.class::isInstance)) {
            return 0;
        }
        int eligibleCreatures = (int) gameData.playerBattlefields.getOrDefault(playerId, List.of()).stream()
                .filter(creature -> !creature.isTapped())
                .filter(creature -> !creature.isTapRestrictedUnlessAttacking())
                .filter(creature -> !ability.isRequiresTap() || !creature.getId().equals(source.getId()))
                .filter(creature -> gameQueryService.isCreature(gameData, creature))
                .count();
        return Math.min(manaCreaturesMayPay(abilityCost, xValue, additionalGenericCost), eligibleCreatures);
    }

    /** The total mana of an ability's cost, each of which one tapped creature may pay. */
    private static int manaCreaturesMayPay(String abilityCost, int xValue, int additionalGenericCost) {
        int totalManaCost = additionalGenericCost;
        if (abilityCost != null) {
            ManaCost manaCost = new ManaCost(abilityCost);
            totalManaCost += manaCost.getManaValue() + xValue * manaCost.getXSymbolCount();
        }
        return Math.max(0, totalManaCost);
    }

    /** Why the creatures named to pay mana of {@code ability}'s cost can't, empty when they can or none are named. */
    private Optional<GameText> checkCreatureManaPayment(GameData gameData, UUID playerId, Permanent source,
                                                        ActivatedAbility ability, String abilityCost, int xValue,
                                                        int additionalGenericCost,
                                                        List<UUID> selectedCreatureManaPaymentIds) {
        TapCreaturesForManaCost cost = ability.getEffects().stream()
                .filter(TapCreaturesForManaCost.class::isInstance)
                .map(TapCreaturesForManaCost.class::cast)
                .findFirst()
                .orElse(null);
        if (cost == null || selectedCreatureManaPaymentIds == null) {
            return Optional.empty();
        }
        if (selectedCreatureManaPaymentIds.size() > manaCreaturesMayPay(abilityCost, xValue, additionalGenericCost)) {
            return Optional.of(GameText.plain("Too many creatures selected to pay the ability's mana cost"));
        }
        if (ability.isRequiresTap() && selectedCreatureManaPaymentIds.contains(source.getId())) {
            return Optional.of(GameText.plain("The source cannot pay both tap costs"));
        }
        return costHandlerRegistry.handlerFor(cost).check(
                CostContext.activation(gameData, new Player(playerId, gameData.playerIdToName.get(playerId)),
                        source.getCard(), source.getId()),
                cost, xValue, CostObjects.permanents(selectedCreatureManaPaymentIds));
    }

    /** Activating {@code ability} of {@code permanent}. */
    private static ManaPaidFor abilityPaidFor(Permanent permanent, ActivatedAbility ability) {
        return ManaPaidFor.ability(permanent, ability);
    }

    /** Pays for an ability of {@code sourceCard}, a card outside the battlefield, as that card's ability. */
    void payManaCostFor(GameData gameData, UUID playerId, ManaPaidFor paidFor,
                                           String abilityCost, int effectiveXValue,
                                           int additionalCost, Integer phyrexianLifeCount) {
        payManaCost(new ManaCost(abilityCost), gameData, playerId, abilityContext(gameData, playerId, paidFor),
                effectiveXValue, additionalCost, null, phyrexianLifeCount);
    }

    /**
     * Why, asked before anything is paid, an ability or special action {@code paidFor} can't be: its mana cost
     * {@code abilityCost}, with the X {@code effectiveXValue} and {@code additionalCost} more generic mana, the player
     * couldn't pay from their pool as it is now ({@link #payManaCostFor} pays it); Phyrexian mana counts as
     * paid with life where the pool can't pay it and the player can pay that life.
     */
    Optional<GameText> checkManaCostFor(GameData gameData, UUID playerId, ManaPaidFor paidFor, ActivatedAbility ability,
                                        String abilityCost, int effectiveXValue, int additionalCost) {
        return checkManaCostFor(gameData, playerId, paidFor, ability, abilityCost, effectiveXValue, additionalCost,
                gameData.playerManaPools.get(playerId));
    }

    /**
     * As {@link #checkManaCostFor(GameData, UUID, ManaPaidFor, ActivatedAbility, String, int, int)}, judged
     * against a copy of {@code manaPool}, which may be hypothetical; the pool itself is left as it is.
     */
    Optional<GameText> checkManaCostFor(GameData gameData, UUID playerId, ManaPaidFor paidFor, ActivatedAbility ability,
                                        String abilityCost, int effectiveXValue, int additionalCost, ManaPool manaPool) {
        ManaCost cost = costToPay(gameData, playerId, abilityCost);
        ManaPool pool = new ManaPool(manaPool);
        ManaSpendContext context = manaSpendRules.contextFor(gameData, playerId, pool, paidFor);
        if (cost.hasX() && effectiveXValue < 0) {
            return Optional.of(GameText.plain("X value cannot be negative"));
        }
        int xValue = cost.hasX() ? effectiveXValue : 0;
        if (phyrexianLife(gameData, playerId, cost, mayPayLife(gameData, paidFor, ability), 0,
                settled -> settled.canPay(pool, context, xValue, additionalCost)) == null) {
            return Optional.of(GameText.plain("Not enough mana to activate ability"));
        }
        return Optional.empty();
    }

    /** {@code playerId}'s payment from their pool for {@code paidFor}. */
    private ManaSpendContext abilityContext(GameData gameData, UUID playerId, ManaPaidFor paidFor) {
        return manaSpendRules.contextFor(gameData, playerId, paidFor);
    }

    /**
     * {@code playerId}'s payment from their pool for activating {@code ability} of {@code permanent}: mana whose
     * rider fires for it is spent first, mana whose riders can't fire last.
     */
    private ManaSpendContext activationContext(GameData gameData, UUID playerId, Permanent permanent,
                                               ActivatedAbility ability) {
        return activationContext(gameData, playerId, gameData.playerManaPools.get(playerId), permanent, ability);
    }

    /** As {@link #activationContext(GameData, UUID, Permanent, ActivatedAbility)}, from {@code pool}. */
    private ManaSpendContext activationContext(GameData gameData, UUID playerId, ManaPool pool, Permanent permanent,
                                               ActivatedAbility ability) {
        ManaSpendContext context = manaSpendRules.contextFor(gameData, playerId, pool,
                abilityPaidFor(permanent, ability));
        return pool == null ? context : context.withFiringRiders(ManaSpendRules.firingForAbility(pool,
                isManaAbility(ability, ability.getEffects())));
    }

    /**
     * Pays {@code cost}: {@code phyrexianLifeCount} of its Phyrexian symbols with 2 life each, or when {@code null}
     * those the mana can't pay beside the rest.
     */
    private void payManaCost(ManaCost cost, GameData gameData, UUID playerId, ManaSpendContext context,
                             int effectiveXValue, int additionalCost, Set<ManaColor> xColorRestrictions,
                             Integer phyrexianLifeCount) {
        if (gameQueryService.canPayBlackManaWithLife(gameData, playerId)) {
            cost = cost.withBlackManaAsPhyrexian();
        }
        ManaPool pool = gameData.playerManaPools.get(playerId);
        if (cost.hasX() && xColorRestrictions != null) {
            if (!cost.canPay(pool, context, effectiveXValue, xColorRestrictions, additionalCost)) {
                throw new IllegalStateException("Not enough mana to activate ability");
            }
            cost.pay(pool, context, effectiveXValue, xColorRestrictions, additionalCost, false);
            return;
        }

        int phyrexianLifeCost = 0;
        if (cost.hasPhyrexianMana() && phyrexianLifeCount != null) {
            int announcedX = cost.hasX() ? effectiveXValue : 0;
            cost = settledCost(cost, phyrexianLifeCount,
                    settled -> settled.canPay(pool, context, announcedX, additionalCost));
            if (cost == null) {
                throw new IllegalStateException("Not enough mana to activate ability");
            }
            phyrexianLifeCost = 2 * phyrexianLifeCount;
        }
        if (cost.hasPhyrexianMana()) {
            int restDemand = cost.hasX() ? effectiveXValue + additionalCost : additionalCost;
            phyrexianLifeCost = cost.payPhyrexianManaAuto(pool, context, restDemand);
        }
        // Phyrexian symbols were settled just above (mana taken from the pool or life owed), so the
        // restricted checks below must only demand the rest of the cost.
        ManaCost settledCost = cost.hasPhyrexianMana()
                ? cost.withoutPhyrexianSymbols(cost.getPhyrexianManaCount()) : cost;

        if (cost.hasX() && effectiveXValue < 0) {
            throw new IllegalStateException("X value cannot be negative");
        }
        int xValue = cost.hasX() ? effectiveXValue : 0;
        if (!settledCost.canPay(pool, context, xValue, additionalCost)) {
            throw new IllegalStateException("Not enough mana to activate ability");
        }
        settledCost.pay(pool, context, xValue, additionalCost);

        if (phyrexianLifeCost > 0) {
            lifeSupport.applyLifePayment(gameData, playerId, phyrexianLifeCost, "Phyrexian mana");
        }
    }

    /**
     * Records the per-color mana just spent on this permanent's activation cost, so a
     * {@code NoteManaSpentForActivationEffect} on the ability can read it back when it resolves
     * (Ice Cauldron). Keyed by card id like the imprint map, and overwritten on every activation.
     */
    private void recordActivationManaSpent(GameData gameData, Permanent permanent,
                                           EnumMap<ManaColor, Integer> before, EnumMap<ManaColor, Integer> after,
                                           int treasureManaSpent) {
        EnumMap<ManaColor, Integer> spent = new EnumMap<>(ManaColor.class);
        for (ManaColor color : ManaColor.values()) {
            int amount = before.getOrDefault(color, 0) - after.getOrDefault(color, 0);
            if (amount > 0) {
                spent.put(color, amount);
            }
        }
        gameData.abilityActivationManaSpent.put(permanent.getCard().getId(), spent);
        gameData.abilityActivationTreasureManaSpent.put(permanent.getCard().getId(), treasureManaSpent);
        gameData.abilityActivationUsedTreasureMana.put(permanent.getCard().getId(), treasureManaSpent > 0);
    }

    private ManaPool copyManaPool(ManaPool manaPool) {
        return manaPool instanceof VirtualManaPool virtualManaPool
                ? new VirtualManaPool(virtualManaPool)
                : new ManaPool(manaPool);
    }

    private static CostContext activationCostContext(GameData gameData, UUID playerId, Card source) {
        return activationCostContext(gameData, playerId, source, null);
    }

    private static CostContext activationCostContext(GameData gameData, UUID playerId, Card source,
                                                     UUID sourcePermanentId) {
        return CostContext.activation(gameData, new Player(playerId, gameData.playerIdToName.get(playerId)), source,
                sourcePermanentId);
    }

    /** Puts the abilities the costs of the activation just made triggered on the stack, above it (CR 603.3). */
    static void flushActivatedAbilityCostTriggers(GameData gameData) {
        if (!gameData.pendingActivatedAbilityCostTriggers.isEmpty()) {
            gameData.stack.addAll(gameData.pendingActivatedAbilityCostTriggers);
            gameData.pendingActivatedAbilityCostTriggers.clear();
        }
    }

    private boolean cardsAreFromSingleGraveyard(GameData gameData, List<UUID> cardIds) {
        UUID graveyardOwnerId = null;
        for (UUID cardId : cardIds) {
            UUID ownerId = findGraveyardOwner(gameData, cardId);
            if (ownerId == null) {
                return false;
            }
            if (graveyardOwnerId == null) {
                graveyardOwnerId = ownerId;
            } else if (!graveyardOwnerId.equals(ownerId)) {
                return false;
            }
        }
        return graveyardOwnerId != null;
    }

    private UUID findGraveyardOwner(GameData gameData, UUID cardId) {
        for (Map.Entry<UUID, List<Card>> entry : gameData.playerGraveyards.entrySet()) {
            if (entry.getValue().stream().anyMatch(card -> card.getId().equals(cardId))) {
                return entry.getKey();
            }
        }
        return null;
    }

    private int indexOfCard(List<Card> cards, UUID cardId) {
        for (int i = 0; i < cards.size(); i++) {
            if (cards.get(i).getId().equals(cardId)) {
                return i;
            }
        }
        return -1;
    }

    /**
     * The words naming the cards a graveyard exile cost takes, with a trailing space ("creature ", "Elf ", "instant or
     * sorcery "), or nothing for any card: a subtype or an any-of-types predicate names itself, otherwise the type.
     */
    static String graveyardExileFilterLabel(CardType requiredType, CardPredicate predicate) {
        if (predicate instanceof CardSubtypePredicate subtype) {
            return subtype.subtype().getDisplayName() + " ";
        }
        if (predicate instanceof CardAnyOfPredicate anyOf && !anyOf.predicates().isEmpty()
                && anyOf.predicates().stream().allMatch(CardTypePredicate.class::isInstance)) {
            return anyOf.predicates().stream()
                    .map(type -> ((CardTypePredicate) type).cardType().name().toLowerCase())
                    .collect(java.util.stream.Collectors.joining(" or ")) + " ";
        }
        return requiredType == null ? "" : requiredType.name().toLowerCase() + " ";
    }

    /**
     * The costs permanents impose on activating {@code ability} of {@code source}, keyed
     * {@link CostKey.Group#IMPOSED} after its own: the sacrifice tax a permanent imposes at position 0, then each
     * additional cost a permanent adds that is paid with permanents chosen one at a time.
     */
    private List<ActivationCosts.KeyedCost> imposedCosts(GameData gameData, Permanent source,
                                                         ActivatedAbility ability, String abilityCost,
                                                         ManaCost effectiveManaCost) {
        List<ActivationCosts.KeyedCost> costs = new ArrayList<>();
        CastingCostService.ImposedSacrificeRequirement imposedTax = ability.isPowerUpAbility()
                ? castingCostService.getImposedSacrificeRequirement(gameData, effectiveManaCost, false, true)
                : castingCostService.getImposedSacrificeRequirementForAbility(gameData, abilityCost);
        if (!imposedTax.isEmpty()) {
            costs.add(new ActivationCosts.KeyedCost(CostKey.of(CostKey.Group.IMPOSED, 0),
                    SacrificePermanentCost.of(imposedTax.count(), imposedTax.filter())));
        }
        List<CostEffect> additionalCosts = castingCostService.getActivatedAbilityAdditionalCosts(gameData, source);
        for (int part = 0; part < additionalCosts.size(); part++) {
            if (ActivationCosts.takesChosenPermanents(additionalCosts.get(part))) {
                costs.add(new ActivationCosts.KeyedCost(CostKey.of(CostKey.Group.IMPOSED, part + 1),
                        additionalCosts.get(part)));
            }
        }
        return costs;
    }

    /**
     * The X of an ability whose cost of chosen permanents gives it ("X is the sacrificed creature's power", the exiled
     * permanent's or the unattached Equipment's mana value), or {@code null}; a mana value the ability's targets and
     * division depend on is checked against them for each permanent chosen ({@code damageAssignments} {@code null} for
     * a division its player has yet to announce).
     */
    private Integer permanentCostXValue(GameData gameData, UUID playerId, Permanent source, ActivatedAbility ability,
                                        List<CardEffect> activationEffects, UUID targetId, Zone targetZone,
                                        Map<UUID, Integer> damageAssignments, CardEffect costEffect,
                                        List<UUID> chosenIds) {
        Integer xValue = null;
        for (UUID permanentId : chosenIds) {
            Permanent chosen = gameQueryService.findPermanentById(gameData, permanentId);
            if (chosen == null) {
                continue;
            }
            Integer costDerivedXValue = trackedSacrificedManaValue(gameData, costEffect, chosen);
            if (costDerivedXValue != null) {
                GameActionException.throwIfPresent(targetLegalityService.checkActivatedAbilityTargetingAfterCostSelection(
                        gameData, playerId, ability, activationEffects, targetId, targetZone, source.getCard(),
                        costDerivedXValue));
                if (damageAssignments != null) {
                    activationTargets.validateDivision(gameData, playerId, source, ability, activationEffects,
                            costDerivedXValue, damageAssignments, false);
                }
            }
            if (costEffect instanceof SacrificePermanentCost sacrifice && sacrifice.tracksSacrificedValue()) {
                xValue = trackedSacrificeValue(gameData, sacrifice, chosen);
            } else if (costEffect instanceof ExilePermanentCost exile && exile.trackExiledManaValue()
                    || costEffect instanceof UnattachEquipmentFromSourceCost) {
                xValue = gameQueryService.getPermanentManaValue(gameData, chosen);
            }
        }
        return xValue;
    }

    /**
     * The most X the costs of {@code ability} of {@code source} could give it if {@code playerId} activated it now: the
     * counters they remove, the permanents they sacrifice or tap, or the most a permanent they sacrifice or exile has
     * of what X is ("X is the sacrificed artifact's mana value"). 0 when no cost gives it an X.
     */
    public int mostXOfCosts(GameData gameData, UUID playerId, Permanent source, ActivatedAbility ability) {
        CostContext context = activationCostContext(gameData, playerId, source.getCard(), source.getId());
        int mostX = Integer.MAX_VALUE;
        for (CostEffect cost : ActivationCosts.costsOf(ability)) {
            Integer costX = switch (cost) {
                case RemoveXCountersFromSourceCost counters when !counters.fromGrantingEquipment() ->
                        source.getCounterCount(counters.counterType());
                case RemoveOneOrMoreCountersFromSourceCost counters -> source.getCounterCount(counters.counterType());
                case TapMultiplePermanentsCost tap when tap.count() instanceof XValue ->
                        costCandidates(context, tap).size();
                case SacrificePermanentCost sacrifice when sacrifice.xForm() -> costCandidates(context, sacrifice).size();
                case SacrificePermanentCost sacrifice when sacrifice.anyNumberForm() -> Math.min(sacrifice.count(),
                        costCandidates(context, sacrifice).size());
                case SacrificePermanentCost sacrifice when sacrifice.tracksSacrificedValue() ->
                        costCandidates(context, sacrifice).stream()
                                .mapToInt(chosen -> trackedSacrificeValue(gameData, sacrifice, chosen)).max().orElse(0);
                case ExilePermanentCost exile when exile.trackExiledManaValue() ->
                        costCandidates(context, exile).stream()
                                .mapToInt(chosen -> gameQueryService.getPermanentManaValue(gameData, chosen))
                                .max().orElse(0);
                default -> null;
            };
            if (costX != null) {
                mostX = Math.min(mostX, costX);
            }
        }
        return mostX == Integer.MAX_VALUE ? 0 : Math.max(0, mostX);
    }

    private <C extends CostEffect> List<Permanent> costCandidates(CostContext context, C cost) {
        return costHandlerRegistry.handlerFor(cost).candidates(context, cost, 0).permanentIds().stream()
                .map(permanentId -> gameQueryService.findPermanentById(context.gameData(), permanentId))
                .filter(Objects::nonNull)
                .toList();
    }

    /**
     * Records each permanent {@code chosen} for {@code cost} on the source as the ability reads it once the cost is
     * paid (the sacrificed land, the exiled card, the tapped permanent), and adds those the ability's effects refer to
     * to {@code chosenCostPermanentIds}.
     */
    private void recordCostPermanents(GameData gameData, Permanent source, int abilityIndex, CostEffect costEffect,
                                      List<UUID> chosen, List<UUID> chosenCostPermanentIds) {
        for (UUID permanentId : chosen) {
            Permanent permanent = gameQueryService.findPermanentById(gameData, permanentId);
            if (permanent == null) {
                throw new IllegalStateException("A chosen permanent is no longer on the battlefield");
            }
            recordSacrificedLandCard(gameData, costEffect, source, abilityIndex, permanent);
            recordTrackedExiledCard(costEffect, source, permanent);
            recordTappedCostPermanent(costEffect, source, permanentId);
            if (costEffect instanceof CostEffect tracked && tracked.tracksChosenPermanents()) {
                chosenCostPermanentIds.add(permanentId);
            }
        }
    }

    /**
     * The X a sacrifice of any number of permanents gives {@code source}'s ability: the total the handler reads from
     * them, counting the source's power too when the ability sacrifices it as well and it is a creature.
     */
    private int sacrificedTotalValue(GameData gameData, UUID playerId, Permanent source, List<CardEffect> abilityEffects,
                                     SacrificePermanentCost cost, List<UUID> permanentIds) {
        List<Permanent> sacrificed = new ArrayList<>(permanentIds.stream()
                .map(permanentId -> gameQueryService.findPermanentById(gameData, permanentId))
                .filter(Objects::nonNull)
                .toList());
        if (cost.trackSacrificedPower() && !cost.trackDistinctCardTypes()
                && abilityEffects.stream().anyMatch(SacrificeSelfCost.class::isInstance)
                && gameQueryService.isCreature(gameData, source)) {
            // The source is sacrificed as part of the same cost; when it is a creature at that moment its power
            // counts toward "the total power of the creatures sacrificed this way".
            sacrificed.add(source);
        }
        return sacrificePermanentCostHandler().xValueOf(
                activationCostContext(gameData, playerId, source.getCard(), source.getId()), cost, sacrificed);
    }

    /**
     * Records the activation and completes it once its costs are chosen and paid: reveals the player a cost reveals,
     * records the use of the ability and of the reductions it took, then the execution service sacrifices the cost
     * sacrifices and puts the ability on the stack.
     */
    private void completeActivationAndRecord(GameData gameData, Player player, Permanent permanent,
                                             ActivatedAbility ability, List<CardEffect> abilityEffects,
                                             int abilityIndex, PaidActivation paid) {
        String resolutionCountKey = recordAbilityActivationUse(gameData, permanent, abilityIndex, ability,
                paid.xValue());
        castingCostService.recordActivatedAbilityCostReductionUse(
                gameData, player.getId(), permanent, ability, paid.targetId(), paid.targetIds());
        activatedAbilityExecutionService.completeActivation(gameData, player, permanent, ability, abilityEffects,
                paid.withResolutionCountKey(resolutionCountKey));
    }

    /**
     * Completes the activation waiting on its payer's choice of how to forage: by sacrificing a Food or by exiling
     * three graveyard cards, the side of the forage its request names from now on (CR 701.61a).
     */
    public void handleForageCostChosen(GameData gameData, Player player, boolean sacrificeFood) {
        PendingActivation pending = AbilityActivationPipeline.pendingActivationOf(gameData, player);
        CostKey side = CostKey.alternative(CostKey.Group.ABILITY, pending.costKey().part(),
                sacrificeFood ? ActivationCosts.FORAGE_FOOD_SIDE : ActivationCosts.FORAGE_GRAVEYARD_SIDE);
        abilityActivationPipeline.answer(gameData, player, builder -> builder.pay(CostPayment.none(side)));
    }

    /**
     * Completes the activation waiting on a number: how many Phyrexian mana symbols of its mana cost are paid with
     * life, or how many counters its remove-X-counters cost removes, its X.
     */
    public void handleNumberChosen(GameData gameData, Player player, int number) {
        boolean phyrexianLife = AbilityActivationPipeline.pendingActivationOf(gameData, player).asksPhyrexianLife();
        abilityActivationPipeline.answer(gameData, player, builder -> phyrexianLife
                ? builder.phyrexianLifeCount(number) : builder.xValue(number));
    }

    /** Completes the activation waiting on the kind of the next counter one of its costs removes. */
    public void handleCounterCostKindChosen(GameData gameData, Player player,
                                            ChoiceContext.ActivationCounterKindChoice choice, String label) {
        CounterType chosen = pickCounterKind(choice.counterTypes(), label);
        PendingActivation pending = AbilityActivationPipeline.pendingActivationOf(gameData, player);
        List<CounterType> kinds = new ArrayList<>(pending.request().chosenCounterTypes());
        kinds.add(chosen);
        abilityActivationPipeline.answer(gameData, player, builder -> builder.chosenCounterTypes(kinds));
    }

    /**
     * Completes the activation waiting on the permanent or suspended card, {@code cardId}, its time-counter cost
     * removes a counter from.
     */
    public void handleTimeCounterCostChosen(GameData gameData, Player player, UUID cardId) {
        abilityActivationPipeline.answerCost(gameData, player, key -> CostPayment.card(key, cardId));
    }

    /**
     * Checks {@code permanentIds}, the permanents chosen at once for the cost of the activation waiting in
     * {@link GameData#pendingActivation} (artifacts to exile, whose total mana value its targets are checked against,
     * any number to sacrifice, or artifacts and creatures to tap for waterbend), before the choice is cleared, so a rejected answer leaves the prompt standing.
     */
    public void validateActivatedAbilityCostPermanents(GameData gameData, Player player, List<UUID> permanentIds) {
        if (permanentIds == null) {
            throw new IllegalStateException("Invalid permanent selection");
        }
        PendingActivation pending = AbilityActivationPipeline.pendingActivationOf(gameData, player);
        Permanent source = pending.request().source() instanceof ActivationSource.OnBattlefield onBattlefield
                ? gameQueryService.findPermanentById(gameData, onBattlefield.permanentId()) : null;
        ActivatedAbility ability = source == null ? null
                : resolveAbility(gameData, source, pending.request().abilityIndex());
        if (ability != null && costAt(ability.getEffects(), pending.costKey()) instanceof WaterbendCost waterbend) {
            requireWaterbendTaps(activationCostContext(gameData, player.getId(), source.getCard(), source.getId()),
                    source, ability, waterbend, pending.request().x(), permanentIds);
            return;
        }
        abilityActivationPipeline.requireAnswerPays(gameData, player, key -> CostPayment.permanents(key, permanentIds));
        if (ability == null) {
            return;
        }
        if (costAt(ability.getEffects(), pending.costKey()) instanceof ExileArtifactsWithTotalManaValueCost) {
            GameActionException.throwIfPresent(
                    targetLegalityService.checkActivatedAbilityTargetingAfterCostSelection(gameData, player.getId(),
                    ability, ability.getEffects(), pending.request().targetId(), pending.request().targetZone(),
                    source.getCard(), exileArtifactsHandler().totalManaValue(gameData, permanentIds)));
        }
    }

    /** Completes the activation waiting on the permanents chosen at once for one of its costs. */
    public void answerActivatedAbilityCostPermanents(GameData gameData, Player player, List<UUID> permanentIds) {
        abilityActivationPipeline.answerCost(gameData, player, key -> CostPayment.permanents(key, permanentIds));
    }

    /**
     * Asks the player how {@code division} divides its total, the X being {@code xValue}, among {@code targetIds}, the
     * targets {@code request} names without a division (CR 601.2d via 602.2b), and holds {@code request} in
     * {@link GameData#pendingActivation} until they answer. Doesn't ask when only one division gives each target at
     * least one.
     *
     * @return whether the player is asked
     */
    private boolean askDivision(GameData gameData, UUID playerId, Permanent permanent, ActivationRequest request,
                                AbilityDivision division, List<UUID> targetIds, int xValue) {
        int total = activationTargets.divisionTotal(gameData, playerId, permanent, division, xValue);
        if (!division.allowsPartialDistribution() && (targetIds.size() == 1 || targetIds.size() == total)) {
            return false;
        }
        gameData.pendingActivation = PendingActivation.forDivision(playerId, request);
        activationTargets.askDivision(gameData, playerId, permanent, division, targetIds, total);
        return true;
    }

    /**
     * Holds {@code request} in {@link GameData#pendingActivation}, waiting on the objects of its cost {@code key}
     * ({@code null} for its Phyrexian mana), and asks {@code playerId} for them with {@code interaction}; the
     * answer makes the activation again with them.
     */
    private void askForCost(GameData gameData, UUID playerId, ActivationRequest request, CostKey key,
                            PendingInteraction interaction) {
        gameData.pendingActivation = new PendingActivation(playerId, request, key);
        interactionHandlerRegistry.begin(gameData, interaction);
    }

    /**
     * The key of {@code cost}, one of {@code effects}, as the ability's costs are keyed ({@link CostKey#ability(int)}):
     * its position among them.
     */
    private static CostKey costKey(List<CardEffect> effects, CardEffect cost) {
        int part = 0;
        for (CardEffect effect : effects) {
            if (effect == cost) {
                return CostKey.ability(part);
            }
            if (effect instanceof CostEffect) {
                part++;
            }
        }
        throw new IllegalArgumentException("Not a cost of the ability: " + cost);
    }

    /** The cost of {@code effects} {@code key} names, or {@code null} when it names none of them. */
    private static CardEffect costAt(List<CardEffect> effects, CostKey key) {
        if (key.group() != CostKey.Group.ABILITY || key.choosesAlternative()) {
            return null;
        }
        int part = 0;
        for (CardEffect effect : effects) {
            if (effect instanceof CostEffect) {
                if (part == key.part()) {
                    return effect;
                }
                part++;
            }
        }
        return null;
    }

    /**
     * The X the cards {@code request} names for a cost give the ability, or {@code null} when none does yet: the
     * number of cards an "exile X cards from your graveyard" cost exiles, or the total mana value of the cards a cost
     * paying "a card with mana value X" takes once they are all chosen (Kozilek, the Great Distortion).
     */
    private Integer costChosenXValue(GameData gameData, UUID playerId, ActivationRequest request,
                                     List<CardEffect> effects, int xValue) {
        for (CardEffect effect : effects) {
            if (effect instanceof ExileCardsFromGraveyardCost exile && exile.xForm()
                    && request.names(costKey(effects, exile))) {
                CostPayment named = request.payment(costKey(effects, exile));
                return named.graveyardCardIndices().size() + named.cardIds().size();
            }
            if (effect instanceof HandCardCost hand && hand.trackManaValue()) {
                List<Integer> chosen = request.payment(costKey(effects, hand)).handCardIndices();
                List<Card> cards = gameData.playerHands.getOrDefault(playerId, List.of());
                if (!chosen.isEmpty() && chosen.size() >= hand.requiredCount(xValue)
                        && chosen.stream().allMatch(index -> index >= 0 && index < cards.size())) {
                    return chosen.stream().mapToInt(index -> gameData.manaValueOf(cards.get(index))).sum();
                }
            }
        }
        return null;
    }

    private ExileArtifactsWithTotalManaValueCostHandler exileArtifactsHandler() {
        return (ExileArtifactsWithTotalManaValueCostHandler) costHandlerRegistry.handlerFor(
                new ExileArtifactsWithTotalManaValueCost());
    }

    /**
     * Moves the abilities a cost's payment put on the stack above {@code stackSizeBeforeCosts} aside, to wait until the
     * ability is on the stack (CR 603.3).
     */
    static void deferActivatedAbilityCostTriggers(GameData gameData, int stackSizeBeforeCosts) {
        if (gameData.stack.size() > stackSizeBeforeCosts) {
            gameData.pendingActivatedAbilityCostTriggers.addAll(
                    new ArrayList<>(gameData.stack.subList(stackSizeBeforeCosts, gameData.stack.size())));
            gameData.stack.subList(stackSizeBeforeCosts, gameData.stack.size()).clear();
        }
    }

    /**
     * {@code permanent} as the object whose activation is recorded; a permanent that left the battlefield paying the
     * cost is still counted as itself (CR 602.5b).
     */
    private ActivationSources.ResolvedSource activatedSource(GameData gameData, UUID playerId, Permanent permanent) {
        if (gameQueryService.findPermanentById(gameData, permanent.getId()) == permanent) {
            return activationSources.ofPermanent(gameData, permanent);
        }
        return new ActivationSources.ResolvedSource(new ActivationSource.OnBattlefield(permanent.getId()),
                permanent.getCard(), null, null, playerId, ActivationSources.ownerOf(gameData, permanent, playerId),
                ActivationUseKey.ofPermanent(permanent.getId()), getEffectiveActivatedAbilities(gameData, permanent));
    }

    /** Records the use, and returns {@link ActivationLegality#recordUse}'s key of an ability counting its resolutions. */
    private String recordAbilityActivationUse(GameData gameData, Permanent permanent, int abilityIndex,
                                            ActivatedAbility ability, int xValue) {
        UUID controllerId = gameQueryService.findPermanentController(gameData, permanent.getId());
        String resolutionCountKey = activationLegality.recordUse(gameData,
                activatedSource(gameData, controllerId, permanent), ability, abilityIndex);

        if (ability.isModalModesMustBeUnused()) {
            ChooseOneEffect modal = ability.modalEffectAtActivation();
            int modeIndex = modal.decodeModeIndices(xValue).getFirst();
            permanent.getChosenModeLabels().add(modal.options().get(modeIndex).label());
        }
        return resolutionCountKey;
    }

    /**
     * Returns the mana color that a land should produce if its type has been overridden
     * by an aura (e.g. Evil Presence making it a Swamp), or {@code null} if no override applies.
     */
    private ManaColor getOverriddenLandManaColor(GameData gameData, Permanent permanent) {
        return gameQueryService.getOverriddenLandManaColor(gameData, permanent);
    }

    /**
     * Whether the ability at {@code abilityIndex} of {@code perm} is a mana ability ({@link #isManaAbility}); a
     * permanent that is {@code null} or has no activated ability has none.
     *
     * @throws IllegalStateException when {@code perm} has no ability at {@code abilityIndex}
     */
    public boolean isManaAbilityOf(GameData gameData, Permanent perm, Integer abilityIndex) {
        if (perm == null || getEffectiveActivatedAbilities(gameData, perm).isEmpty()) return false;
        return isManaAbility(resolveAbility(gameData, perm, abilityIndex));
    }

    /**
     * Returns true if an activated ability is a mana ability per CR 605.1a: no target, no spell
     * target, no loyalty cost, at least one mana-producing effect, and no cost or effect that moves
     * a card to or from a library, except for a controller-only MillEffect used as an inline
     * reflexive mana-ability rider.
     */
    public static boolean isManaAbility(ActivatedAbility ability) {
        return isManaAbility(ability, ability.getEffects());
    }

    /**
     * Classifies an ability using the supplied effects. This overload is used during activation,
     * where effects may be snapshotted or resolved from a granted ability.
     */
    public static boolean isManaAbility(ActivatedAbility ability, List<? extends CardEffect> abilityEffects) {
        if (ability.isNeedsTarget() || ability.isNeedsSpellTarget() || ability.getLoyaltyCost() != null
                || abilityEffects.stream().anyMatch(AbilityActivationService::movesCardToOrFromLibrary)) {
            return false;
        }
        List<? extends CardEffect> effects = abilityEffects.stream()
                .filter(e -> !(e instanceof CostEffect))
                .toList();
        return !effects.isEmpty() && effects.stream().anyMatch(ManaProducingEffect::addsManaWhenResolved);
    }

    private static boolean movesCardToOrFromLibrary(CardEffect effect) {
        return effect instanceof CardDrawingEffect
                || effect instanceof MillEffect
                || effect instanceof DrawCardsCost
                || effect instanceof ExileTopCardOfLibraryCost
                || effect instanceof MillControllerCost
                || effect instanceof ExileTopCardOfOwnLibraryEffect
                || effect instanceof SearchLibraryEffect
                || (effect instanceof HandCardCost handCardCost
                        && handCardCost.putsPaidCardsOnTopOfLibrary());
    }
}
