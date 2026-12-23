package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.service.cost.CostContext;
import com.github.laxika.magicalvibes.service.cost.CostHandler;
import com.github.laxika.magicalvibes.service.cost.CostHandlerRegistry;
import com.github.laxika.magicalvibes.service.cost.CostObjects;
import com.github.laxika.magicalvibes.service.cost.PayLifeCostHandler;
import com.github.laxika.magicalvibes.service.cost.CounterPaymentSupport;
import com.github.laxika.magicalvibes.service.cost.GraveyardCardPaymentSupport;
import com.github.laxika.magicalvibes.service.cost.HandCardPaymentSupport;
import com.github.laxika.magicalvibes.service.cost.PaidCost;
import com.github.laxika.magicalvibes.service.cost.PermanentSacrificePaymentSupport;
import com.github.laxika.magicalvibes.service.cost.PermanentMovePaymentSupport;
import com.github.laxika.magicalvibes.service.cost.PermanentTapPaymentSupport;
import com.github.laxika.magicalvibes.service.cost.SacrificedPermanent;
import com.github.laxika.magicalvibes.service.cost.CasualtyCostHandler;
import com.github.laxika.magicalvibes.model.effect.DiscardHandCost;
import com.github.laxika.magicalvibes.service.GameActionException;
import com.github.laxika.magicalvibes.model.AnyManaSpending;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.ExileIfLeavesBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.ExilePlayPermissionEffect;
import com.github.laxika.magicalvibes.model.effect.RevealTopCardGrantFreePlayUntilEndOfTurnEffect;
import com.github.laxika.magicalvibes.model.AdventureCast;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.AlternativeCostKind;
import com.github.laxika.magicalvibes.model.BendingType;
import com.github.laxika.magicalvibes.model.BestowCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CastCostChoices;
import com.github.laxika.magicalvibes.model.CastCostScope;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.CastingCost;
import com.github.laxika.magicalvibes.model.CostAction;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.DepartureBatch;
import com.github.laxika.magicalvibes.model.DepartureIntent;
import com.github.laxika.magicalvibes.model.DiscardCardCastingCost;
import com.github.laxika.magicalvibes.model.DiscardXCardsCastingCost;
import com.github.laxika.magicalvibes.model.DisturbCast;
import com.github.laxika.magicalvibes.model.EachOpponentGainsLifeCastingCost;
import com.github.laxika.magicalvibes.model.EffectResolution;
import com.github.laxika.magicalvibes.model.ExileCardFromGraveyardCastingCost;
import com.github.laxika.magicalvibes.model.ExileCardsFromHandCastingCost;
import com.github.laxika.magicalvibes.model.ExileCast;
import com.github.laxika.magicalvibes.model.ExileNCardsFromGraveyardCastingCost;
import com.github.laxika.magicalvibes.model.ExilePermanentCastingCost;
import com.github.laxika.magicalvibes.model.ExileTopCardsFromGraveyardCastingCost;
import com.github.laxika.magicalvibes.model.ExileXCardsFromGraveyardCastingCost;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.FlashforwardCast;
import com.github.laxika.magicalvibes.model.ForetellCast;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.GraveyardCast;
import com.github.laxika.magicalvibes.model.GraveyardCastPermission;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.HarmonizeCast;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.LifeCastingCost;
import com.github.laxika.magicalvibes.model.ManaCastingCost;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaPayment;
import com.github.laxika.magicalvibes.model.ManaPaidFor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.ManaSpendContext;
import com.github.laxika.magicalvibes.model.ManaSpendPermissions;
import com.github.laxika.magicalvibes.model.ManaSourceTrait;
import com.github.laxika.magicalvibes.model.MultiTargetConstraint;
import com.github.laxika.magicalvibes.model.OmenCast;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.RemoveCountersFromControlledCreaturesCastingCost;
import com.github.laxika.magicalvibes.model.RemoveXCountersFromControlledPermanentsCastingCost;
import com.github.laxika.magicalvibes.model.ReturnPermanentsCost;
import com.github.laxika.magicalvibes.model.RevealCardsFromHandCastingCost;
import com.github.laxika.magicalvibes.model.SacrificePermanentsCost;
import com.github.laxika.magicalvibes.model.SacrificeXPermanentsCastingCost;
import com.github.laxika.magicalvibes.model.SpellTarget;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TapUntappedPermanentsCost;
import com.github.laxika.magicalvibes.model.TargetGroup;
import com.github.laxika.magicalvibes.model.TargetType;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.condition.BeholdCostPaid;
import com.github.laxika.magicalvibes.model.condition.Kicked;
import com.github.laxika.magicalvibes.model.condition.TeamworkCostPaid;
import com.github.laxika.magicalvibes.model.effect.AlternativeSpellCost;
import com.github.laxika.magicalvibes.model.effect.BeholdAndExileCost;
import com.github.laxika.magicalvibes.model.effect.BeholdCost;
import com.github.laxika.magicalvibes.model.effect.BuybackEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CardSubject;
import com.github.laxika.magicalvibes.model.effect.CastTimeCreatureTypeChoiceEffect;
import com.github.laxika.magicalvibes.model.effect.CastTimeXValueEffect;
import com.github.laxika.magicalvibes.model.effect.CastTimeXValueModifierEffect;
import com.github.laxika.magicalvibes.model.effect.CasualtyCost;
import com.github.laxika.magicalvibes.model.effect.ChooseCreatureOrRevealCreatureCardCost;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseXValueCost;
import com.github.laxika.magicalvibes.model.effect.CollectEvidenceCost;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.CounterSpellEffect;
import com.github.laxika.magicalvibes.model.effect.DealDividedDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DelveCost;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.DiscardRandomCardCost;
import com.github.laxika.magicalvibes.model.effect.DiscardXCardsCost;
import com.github.laxika.magicalvibes.model.effect.DistributeCountersAmongTargetsEffect;
import com.github.laxika.magicalvibes.model.effect.DivisionMode;
import com.github.laxika.magicalvibes.model.effect.EscalateCost;
import com.github.laxika.magicalvibes.model.effect.ExileCardFromHandCost;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.ExilePermanentCost;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.ForageCost;
import com.github.laxika.magicalvibes.model.effect.LandDropCost;
import com.github.laxika.magicalvibes.model.effect.GainControlOfTargetEffect;
import com.github.laxika.magicalvibes.model.effect.GiftEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSourceActivatedAbilitiesUntilEndOfTurnEffect;
import com.github.laxika.magicalvibes.model.effect.IncreaseOwnCastCostUnlessRevealSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.IndependentlyTargetedGraveyardCardsEffect;
import com.github.laxika.magicalvibes.model.effect.KickerEffect;
import com.github.laxika.magicalvibes.model.effect.PayLifeCost;
import com.github.laxika.magicalvibes.model.effect.PayLifeEqualToSpellManaValueCost;
import com.github.laxika.magicalvibes.model.effect.CastSpellsFromGraveyardPermission;
import com.github.laxika.magicalvibes.model.effect.GrantTriggeredAbilityToCastSpellEffect;
import com.github.laxika.magicalvibes.model.effect.PayLifeInsteadOfCommanderTaxEffect;
import com.github.laxika.magicalvibes.model.effect.PayManaCost;
import com.github.laxika.magicalvibes.model.effect.PerpetuallyBecomeCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.PreventDividedDamageEffect;
import com.github.laxika.magicalvibes.model.effect.PutCounterOnControlledCreatureCost;
import com.github.laxika.magicalvibes.model.effect.PutOpponentOwnedExiledCardIntoGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.PutTargetCardsFromGraveyardOnTopOfLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.RemoveCountersForCostReductionEffect;
import com.github.laxika.magicalvibes.model.effect.RepeatableAdditionalManaCost;
import com.github.laxika.magicalvibes.model.effect.ReturnCardFromGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnPermanentToHandCost;
import com.github.laxika.magicalvibes.model.effect.ReturnTargetCardFromExileToHandEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnTargetCardFromGraveyardOrExileToHandEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnTargetCardsFromGraveyardToBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnTargetCardsFromGraveyardToHandEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnTargetCreaturesOfChosenTypeFromGraveyardToHandEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnUpToOneOfEachFilterFromGraveyardToDestinationsEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnUpToOneOfEachFilterFromGraveyardToHandEffect;
import com.github.laxika.magicalvibes.model.effect.RevealCardFromHandCost;
import com.github.laxika.magicalvibes.model.effect.SacrificeCreaturesForCostReductionEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfIfEvokedEffect;
import com.github.laxika.magicalvibes.model.effect.ShuffleTargetCardsFromGraveyardIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.SpellCastingAbilityGrantingEffect;
import com.github.laxika.magicalvibes.model.effect.SpliceEffect;
import com.github.laxika.magicalvibes.model.effect.SpreeAdditionalManaCost;
import com.github.laxika.magicalvibes.model.effect.TapMultiplePermanentsCost;
import com.github.laxika.magicalvibes.model.effect.TargetPredicate;
import com.github.laxika.magicalvibes.model.effect.TargetSpec;
import com.github.laxika.magicalvibes.model.effect.TargetedGraveyardCardsEffect;
import com.github.laxika.magicalvibes.model.effect.WaterbendCost;
import com.github.laxika.magicalvibes.model.event.GameEventFact;
import com.github.laxika.magicalvibes.model.filter.AnyTargetPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.CardColorPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.model.filter.ControlledPermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.GraveyardCardPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsUnblockedAttackingPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.StackEntryPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.TargetFilter;
import com.github.laxika.magicalvibes.model.rules.TapEvent;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.service.CardRevealService;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameActionAvailabilityService;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.TriggeredAbilityQueueService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.battlefield.CloneService;
import com.github.laxika.magicalvibes.service.battlefield.DepartureService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.GraveyardTargetingService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.cast.CastCandidate;
import com.github.laxika.magicalvibes.service.cast.CastLegality;
import com.github.laxika.magicalvibes.service.cast.LandPlayLegality;
import com.github.laxika.magicalvibes.service.cast.CastingCostService;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.service.cast.ManaSpendRules;
import com.github.laxika.magicalvibes.service.effect.HandCastCardCharacteristicsService;
import com.github.laxika.magicalvibes.service.effect.WaterbendPaymentService;
import com.github.laxika.magicalvibes.service.effect.cost.AdditionalSpellCostService;
import com.github.laxika.magicalvibes.service.effect.normalfx.PerpetuallyBecomeCreatureEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.LifeSupport;
import com.github.laxika.magicalvibes.service.event.GameMutationCoordinator;
import com.github.laxika.magicalvibes.service.exile.ExileService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.state.StateBasedActionService;
import com.github.laxika.magicalvibes.service.target.TargetGroupAssignmentService;
import com.github.laxika.magicalvibes.service.target.TargetLegalityService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.ActionEvents;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TargetTriggers;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityStackService;
import com.github.laxika.magicalvibes.service.turn.TurnProgressionService;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import com.github.laxika.magicalvibes.model.effect.GrantedCardAbilityEffect;
import com.github.laxika.magicalvibes.model.text.ChoiceOption;
import com.github.laxika.magicalvibes.model.text.GameText;

/**
 * Casts spells and plays lands from every zone a card can be played from.
 *
 * <p><b>Costs.</b> Every cast path validates the whole cast, its non-mana additional costs included
 * ({@code AdditionalSpellCostService}), before it pays anything, and each pay method runs its validator again
 * first: payments log eagerly and nothing rewinds them, so no check may follow a payment (CR 601.2h). A cast path
 * that cannot carry a cost's payment selection (cast from exile, from the top of a library, most additional costs
 * of a graveyard cast) refuses the cast instead of casting without the cost. A finished cast invalidates the
 * player views only once the card is on the stack, its cast triggers are collected and the deferred mana-ability
 * triggers are flushed.
 *
 * <p><b>Sacrifices paid as a cost.</b> A cast from hand, the command zone, a graveyard or the top of a library asks
 * the death replacement questions (CR 616.1) of the permanents it sacrifices once its costs are validated and
 * before any is paid, and only while its mana, life, log and stack are as they were when the cast started
 * ({@code CastStartState}). The cast stops, its request is stored as a {@code GameData} replay record, and it is
 * made again once every answer is in. A prepared free cast is made while something resolves, so it is paused
 * instead ({@link #askFreeCastSacrificeAllFirst}).
 *
 * <p><b>Source zones.</b> The hand cast and land-play paths read their card through
 * {@link GameData#castingSourceCards}, which the commander cast points at the command zone and
 * {@link #playFromHandOf} at another player's hand; the caster pays from their own pool and hand and uses their own
 * land play, and plot is not available from another zone. A spell cast from another player's hand or library
 * carries {@code StackEntry.ownerIdOverride}, and a land played that way is tracked as controlled by a player who
 * isn't its owner. When the player may play from the top of several libraries, the request names the library and
 * {@code CastingPermissionService.resolveLibraryTopOwner} checks it.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SpellCastingService {

    private final CardRevealService cardRevealService;

    private final BattlefieldEntryService battlefieldEntryService;

    @Lazy private final CloneService cloneService;

    private final GraveyardTargetingService graveyardTargetingService;

    private final GameQueryService gameQueryService;

    private final PredicateEvaluationService predicateEvaluationService;

    private final ManaSpendRules manaSpendRules;

    private final GameActionAvailabilityService actionAvailabilityService;

    private final GameLogService gameLogService;

    private final CastingCostService castingCostService;

    private final CastingPermissionService castingPermissionService;

    private final CastLegality castLegality;

    private final LandPlayLegality landPlayLegality;

    private final TurnProgressionService turnProgressionService;

    private final TargetLegalityService targetLegalityService;

    @org.springframework.beans.factory.annotation.Autowired
    @org.springframework.context.annotation.Lazy
    private com.github.laxika.magicalvibes.service.battlefield.MutationSupport mutationSupport;

    private final com.github.laxika.magicalvibes.service.target.TargetGroupAssignmentService targetGroupAssignmentService;

    private final PermanentRemovalService permanentRemovalService;

    private final TargetTriggers targetTriggers;
    private final TriggeredAbilityQueueService triggeredAbilityQueueService;

    private final com.github.laxika.magicalvibes.service.graveyard.GraveyardService graveyardService;

    private final ExileService exileService;

    private final com.github.laxika.magicalvibes.service.effect.AmountEvaluationService amountEvaluationService;

    private final com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService conditionEvaluationService;

    private final AdditionalSpellCostService additionalSpellCostService;
    private final CostHandlerRegistry costHandlerRegistry;
    private final HandCardPaymentSupport handCardPaymentSupport;
    private final GraveyardCardPaymentSupport graveyardCardPaymentSupport;

    private final CastCosts castCosts;

    private final WaterbendPaymentService waterbendPaymentService;

    private final GameMutationCoordinator mutationCoordinator;

    private final StateBasedActionService stateBasedActionService;

    private final LifeSupport lifeSupport;

    private final SpellCastFinalizer spellCastFinalizer;

    @Lazy private final PlayerInputService playerInputService;

    @org.springframework.beans.factory.annotation.Autowired
    @Lazy
    private CastSessionService castSessionService;

    @org.springframework.beans.factory.annotation.Autowired
    @Lazy
    private CastAnnouncer castAnnouncer;

    @org.springframework.beans.factory.annotation.Autowired
    @Lazy
    private CastCostQuestions castCostQuestions;

    @org.springframework.beans.factory.annotation.Autowired
    private com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry interactionHandlerRegistry;

    @org.springframework.beans.factory.annotation.Autowired
    @Lazy
    private DepartureService departureService;

    /** The sacrifice costs' payment action, which sacrifices the permanents a spell's costs name. */
    @org.springframework.beans.factory.annotation.Autowired
    @Lazy
    private PermanentSacrificePaymentSupport permanentSacrificePaymentSupport;
    /** The tap costs' payment action, which taps a waterbend's artifacts and creatures. */
    @org.springframework.beans.factory.annotation.Autowired
    @org.springframework.context.annotation.Lazy
    private PermanentTapPaymentSupport permanentTapPaymentSupport;
    /** The counter costs' payment action, which removes the counters a casting cost or cost reduction names. */
    @org.springframework.beans.factory.annotation.Autowired
    @org.springframework.context.annotation.Lazy
    private CounterPaymentSupport counterPaymentSupport;
    /** The payment action of the costs that move permanents, which returns or exiles a casting cost's permanents. */
    @org.springframework.beans.factory.annotation.Autowired
    @org.springframework.context.annotation.Lazy
    private PermanentMovePaymentSupport permanentMovePaymentSupport;

    @org.springframework.beans.factory.annotation.Autowired
    @Lazy
    private com.github.laxika.magicalvibes.service.effect.normalfx.PermanentCounterSupport permanentCounterSupport;

    @org.springframework.beans.factory.annotation.Autowired
    @Lazy
    private com.github.laxika.magicalvibes.service.effect.normalfx.GraveyardReturnSupport graveyardReturnSupport;

    @org.springframework.beans.factory.annotation.Autowired
    @Lazy
    private TriggeredAbilityStackService triggeredAbilityStackService;

    record BeheldCardPayment(Card card, UUID ownerId) {}

    record BeholdPowerSnapshot(UUID permanentId, UUID cardId, int power) {}

    /**
     * Whether a permanent the casting player controls grants {@code ability} to {@code card} via a
     * {@link SpellCastingAbilityGrantingEffect} static ability. Lets casting assistance be paid on spells
     * that lack the innate ability keyword.
     */
    /**
     * Whether an effect grants {@code ability} to {@code card} as {@code playerId} casts it from the zone the cast in
     * progress takes it from (a hand, the top of a library or exile).
     */
    private boolean hasSpellCastingAbilityGrantForCard(GameData gameData, UUID playerId, Card card, Keyword ability) {
        return hasSpellCastingAbilityGrantForCard(gameData, playerId, card, ability, paymentZone(gameData, playerId));
    }

    private boolean hasSpellCastingAbilityGrantForCard(GameData gameData, UUID playerId, Card card,
                                                        Keyword ability, Zone sourceZone) {
        return gameQueryService.hasSpellCastingAbilityGrant(gameData, playerId, card, ability, sourceZone);
    }

    private void validateCasualtyPayments(GameData gameData, Player player, Card card,
                                          List<Integer> casualtyValues, List<UUID> casualtyCreatureIds,
                                          UUID sacrificePermanentId, List<UUID> convokeCreatureIds,
                                          List<UUID> conspireCreatureIds,
                                          List<UUID> alternateCostSacrificePermanentIds,
                                          List<UUID> imposedSacrificePermanentIds,
                                          List<UUID> additionalCostSacrificePermanentIds) {
        if (casualtyCreatureIds.isEmpty()) return;
        if (casualtyValues.isEmpty() || casualtyCreatureIds.size() > casualtyValues.size()) {
            throw new IllegalStateException("This spell has no matching casualty cost");
        }
        if (casualtyCreatureIds.stream().anyMatch(Objects::isNull)
                || casualtyCreatureIds.stream().distinct().count() != casualtyCreatureIds.size()) {
            throw new IllegalStateException("Casualty requires different creatures");
        }
        Set<UUID> alreadyUsed = new HashSet<>();
        if (sacrificePermanentId != null) alreadyUsed.add(sacrificePermanentId);
        alreadyUsed.addAll(convokeCreatureIds);
        alreadyUsed.addAll(conspireCreatureIds);
        alreadyUsed.addAll(alternateCostSacrificePermanentIds);
        alreadyUsed.addAll(imposedSacrificePermanentIds);
        alreadyUsed.addAll(additionalCostSacrificePermanentIds);
        if (casualtyCreatureIds.stream().anyMatch(alreadyUsed::contains)) {
            throw new IllegalStateException("A casualty creature cannot pay another cast cost");
        }
        if (!gameQueryService.canSacrificeCreaturesForCosts(gameData)) {
            throw new IllegalStateException("You can't sacrifice creatures to pay costs");
        }
        for (int i = 0; i < casualtyCreatureIds.size(); i++) {
            int requiredPower = casualtyValues.get(i);
            UUID creatureId = casualtyCreatureIds.get(i);
            additionalSpellCostService.validateSingleSacrificeCost(gameData, player, card, creatureId,
                    "a creature with power " + requiredPower,
                    permanent -> gameQueryService.isCreature(gameData, permanent)
                            && gameQueryService.getEffectivePower(gameData, permanent) >= requiredPower);
        }
    }

    private void payCasualtyCosts(GameData gameData, Player player, Card card,
                                  List<Integer> casualtyValues, List<UUID> casualtyCreatureIds) {
        CostContext context = CostContext.spellCast(gameData, player, card);
        CasualtyCostHandler handler = (CasualtyCostHandler) costHandlerRegistry.handlerFor(
                new CasualtyCost(0, true));
        for (int i = 0; i < casualtyCreatureIds.size(); i++) {
            int requiredPower = casualtyValues.get(i);
            handler.validate(context, new CasualtyCost(0, true), requiredPower,
                    CostObjects.permanents(List.of(casualtyCreatureIds.get(i))));
        }
        sacrificeIdsForSpellCost(gameData, player, card, casualtyCreatureIds);
    }

    /**
     * Pays a spell's "as an additional cost to cast this spell, put a -1/-1 counter on a creature you
     * control" cost (e.g. Scarscale Ritual) through its handler, the caster putting the counters. The creature is
     * supplied via {@code sacrificePermanentId}; it dies later via state-based actions if its toughness reaches 0.
     */
    private void payPutCounterOnControlledCreatureCost(GameData gameData, Player player, Card card,
                                                       PutCounterOnControlledCreatureCost cost, UUID creatureId,
                                                       int announcedX) {
        if (cost == null || (cost.optional() && creatureId == null)) return;
        CostHandler<PutCounterOnControlledCreatureCost> handler = costHandlerRegistry.handlerFor(cost);
        CostContext context = CostContext.spellCast(gameData, player, card);
        CostObjects creature = CostObjects.permanents(creatureId == null ? List.of() : List.of(creatureId));
        handler.validate(context, cost, announcedX, creature);
        handler.pay(context, cost, announcedX, creature);
    }

    /**
     * Pays the mana alternative of an "[A] or [B]" additional cost that was not paid with the spell's total cost (a
     * free cast, or a cast paying an alternative cost), from the mana left in the pool; any generic reduction the
     * spell's own mana cost could not absorb reduces it (CR 601.2f). Restores {@code preManaPaymentPool} if it cannot be
     * paid (CR 601.2h).
     */
    private void payAdditionalManaAfterBase(GameData gameData, Player player, Card card, PayManaCost cost,
                                            ManaPool preManaPaymentPool) {
        try {
            ManaCost extra = new ManaCost(cost.manaCost());
            ManaCost ownManaCost = gameData.manaCostOf(card);
            int baseGeneric = ownManaCost != null ? ownManaCost.getGenericCost() : 0;
            int unusedReduction = Math.max(0,
                    -castingCostService.getCastCostModifier(gameData, player.getId(), card) - baseGeneric);
            if (unusedReduction > 0 && extra.getGenericCost() > 0) {
                int reducedGeneric = Math.max(0, extra.getGenericCost() - unusedReduction);
                extra = new ManaCost(extra.toManaCostString().replaceFirst("\\{\\d+\\}",
                        reducedGeneric > 0 ? "{" + reducedGeneric + "}" : ""));
            }
            ManaPool pool = gameData.playerManaPools.get(player.getId());
            int before = pool.getTotalAllMana();
            ManaCost extraCost = extra;
            ManaSpendContext context = spellContext(gameData, player.getId(), card);
            if (!extraCost.canPay(pool, context, 0)) {
                throw new NotEnoughManaException(
                        "Not enough mana to pay " + cost.manaCost() + " for " + card.getName());
            }
            extraCost.pay(pool, context, 0);
            gameData.addSpellCastManaSpent(card.getId(), before - pool.getTotalAllMana());
            logAdditionalManaPayment(gameData, player, card, cost);
        } catch (IllegalStateException e) {
            if (preManaPaymentPool != null) {
                gameData.playerManaPools.put(player.getId(), preManaPaymentPool);
            }
            throw e;
        }
    }

    private void logAdditionalManaPayment(GameData gameData, Player player, Card card, PayManaCost cost) {
        gameLogService.append(gameData, GameLog.builder()
                .text(player.getUsername() + " pays " + cost.manaCost() + " for ")
                .card(card)
                .text(".")
                .build());
    }

    /**
     * Whether paying {@code costs}' chosen mana alternative with the spell's total cost logs "P pays {m} for C.": the
     * discard, counter and graveyard-exile alternatives logged it before they were paid with the total cost, the
     * sacrifice and tap alternatives didn't (orchestrator's decision U7 Q2: the line stays where it was logged).
     */
    private static boolean logsManaAlternativePaidWithBase(AdditionalSpellCostService.ExtractedCosts costs) {
        return costs.chosenFrom() != null && costs.chosenFrom().alternatives().stream()
                .noneMatch(alternative -> alternative instanceof SacrificePermanentCost
                        || alternative instanceof TapMultiplePermanentsCost);
    }

    private void payRemoveCountersFromControlledCreaturesCost(
            GameData gameData, Player player, Card card,
            RemoveCountersFromControlledCreaturesCastingCost cost, List<UUID> permanentIds) {
        if (cost == null) {
            return;
        }
        additionalSpellCostService.validateRemoveCountersFromControlledCreaturesCost(
                gameData, player, card, cost, permanentIds);
        counterPaymentSupport.removeNamed(CostContext.spellCast(gameData, player, card), permanentIds, List.of(),
                CounterPaymentSupport.castingCostKinds(cost.counterType()));
    }

    private void payRemoveXCountersFromControlledPermanentsCost(
            GameData gameData, Player player, Card card,
            RemoveXCountersFromControlledPermanentsCastingCost cost, int xValue, List<UUID> permanentIds) {
        if (cost == null) {
            return;
        }
        additionalSpellCostService.validateRemoveXCountersFromControlledPermanentsCost(
                gameData, player, card, cost, xValue, permanentIds);
        counterPaymentSupport.removeNamed(CostContext.spellCast(gameData, player, card), permanentIds, List.of(),
                CounterPaymentSupport.castingCostKinds(cost.counterType()));
    }

    /**
     * Pays a spell's "as an additional cost to cast this spell, discard a card" cost
     * (e.g. Seize the Spoils). {@code discardHandCardIndex} is the index into the caster's hand
     * as it was <em>before</em> the spell left the hand (i.e. the index the caller/UI sees), so it
     * is adjusted for the already-removed spell at {@code spellCardIndex}. The discarded card is
     * remembered for a kicker's "the discarded card" ({@link #stampKickerDiscardedCard}).
     */
    private void payDiscardCost(GameData gameData, Player player, Card card, DiscardCardTypeCost cost,
                                Integer discardHandCardIndex, int spellCardIndex) {
        if (cost == null) return;
        int effectiveIndex = additionalSpellCostService.validateDiscardCost(gameData, player, card, cost, discardHandCardIndex, spellCardIndex);
        PaidCost paid = payHandCardCost(gameData, player, card, cost, 0, List.of(effectiveIndex));
        gameData.pendingDiscardedCostCards.put(card.getId(), paid.lastCard());
    }

    /**
     * Stamps the card discarded to pay a kicker's discard cost onto the spell's stack entry, so an
     * "enters with counters equal to the discarded card's mana value" effect reads that card at
     * resolution rather than whichever card was discarded last. Always clears the pending record.
     */
    private void stampKickerDiscardedCard(GameData gameData, StackEntry entry, boolean kicked) {
        Card discarded = gameData.pendingDiscardedCostCards.remove(entry.getCard().getId());
        KickerEffect kickerEffect = findKickerEffect(gameData, entry.getCard());
        if (kicked && discarded != null && kickerEffect != null && kickerEffect.hasDiscardCost()) {
            entry.setDiscardedCardSnapshot(discarded.createCardCopy());
        }
    }

    /** Pays an additional cost that reveals a matching card from the caster's hand. */
    private int payRevealCardFromHandCost(GameData gameData, Player player, Card card,
                                          RevealCardFromHandCost cost, Integer handCardIndex,
                                          int spellCardIndex, int resolvedXValue) {
        if (cost == null) return resolvedXValue;
        if (cost.optional() && handCardIndex == null) return resolvedXValue;
        int effectiveIndex = additionalSpellCostService.validateRevealCardCost(
                gameData, player, card, cost, handCardIndex, spellCardIndex);
        if (effectiveIndex < 0) return resolvedXValue;
        Card toReveal = gameData.playerHands.get(player.getId()).get(effectiveIndex);
        gameLogService.append(gameData, GameLog.builder()
                .text(player.getUsername() + " reveals ")
                .card(toReveal)
                .text(" from their hand to cast ")
                .card(card)
                .text(".")
                .build());
        if (cost.trackPower()) {
            gameData.pendingRevealedPowerCostCards.put(card.getId(), toReveal);
            Integer power = gameQueryService.getEffectiveCardPower(gameData, toReveal);
            return power == null ? 0 : Math.max(0, power);
        }
        return cost.trackManaValue() ? gameData.manaValueOf(toReveal) : resolvedXValue;
    }

    /** Pays the cost by choosing a controlled creature or revealing a creature card from hand. */
    private int payChooseCreatureOrRevealCreatureCardCost(
            GameData gameData, Player player, Card card,
            ChooseCreatureOrRevealCreatureCardCost cost,
            AdditionalSpellCostService.CostSelection selection) {
        if (cost == null) return 0;
        AdditionalSpellCostService.CreatureOrRevealedCardChoice choice =
                additionalSpellCostService.validateChooseCreatureOrRevealCreatureCardCost(
                        gameData, player, card, selection);
        if (choice.permanentId() != null) {
            Permanent chosen = gameQueryService.findPermanentById(gameData, choice.permanentId());
            gameLogService.append(gameData, GameLog.builder()
                    .text(player.getUsername() + " chooses ")
                    .card(chosen.getCard())
                    .text(" to cast ")
                    .card(card)
                    .text(".")
                    .build());
            return Math.max(0, gameQueryService.getEffectivePower(gameData, chosen));
        }
        gameLogService.append(gameData, GameLog.builder()
                .text(player.getUsername() + " reveals ")
                .card(choice.card())
                .text(" from their hand to cast ")
                .card(card)
                .text(".")
                .build());
        gameData.pendingRevealedPowerCostCards.put(card.getId(), choice.card());
        Integer revealedPower = gameQueryService.getEffectiveCardPower(gameData, choice.card());
        return revealedPower == null ? 0 : Math.max(0, revealedPower);
    }

    /** Pays a fixed-count discard additional cast cost, its cards discarded as one discard event. */
    private void payDiscardCardsCost(GameData gameData, Player player, Card card, DiscardCardTypeCost cost,
                                     List<Integer> discardHandCardIndices, int spellCardIndex) {
        payHandCardCost(gameData, player, card, cost, 0, additionalSpellCostService.validateDiscardCardsCost(
                gameData, player, card, cost, discardHandCardIndices, spellCardIndex));
    }

    /**
     * Pays a hand-card cost of {@code card}'s cast through its {@link CostHandler} with the cards at {@code
     * effectiveIndices} of the hand (the spell already removed), which its validator returned.
     */
    private <C extends CostEffect> PaidCost payHandCardCost(GameData gameData, Player player, Card card, C cost,
                                                            int xValue, List<Integer> effectiveIndices) {
        List<Card> hand = gameData.playerHands.getOrDefault(player.getId(), List.of());
        List<Card> cards = effectiveIndices.stream().map(hand::get).toList();
        return costHandlerRegistry.handlerFor(cost).pay(CostContext.spellCast(gameData, player, card), cost, xValue,
                CostObjects.handCards(cards));
    }

    /** Pays the optional additional cost that exiles selected matching cards from hand. */
    private void payExileAnyNumberOfCardsFromHandCost(
            GameData gameData, Player player, Card card, ExileCardFromHandCost cost,
            List<Integer> exileHandCardIndices, int spellCardIndex) {
        if (cost == null) return;
        payHandCardCost(gameData, player, card, cost, 0,
                additionalSpellCostService.validateExileAnyNumberOfCardsFromHandCost(
                        gameData, player, card, cost, exileHandCardIndices, spellCardIndex));
    }

    /** Pays the optional additional cost that exiles selected matching cards from graveyard. */
    private void payExileAnyNumberOfCardsFromGraveyardCost(
            GameData gameData, Player player, Card card, ExileCardsFromGraveyardCost cost,
            List<Integer> exileGraveyardCardIndices) {
        if (cost == null) return;
        List<Integer> indices = additionalSpellCostService.validateExileAnyNumberOfCardsFromGraveyardCost(
                gameData, player, card, cost, exileGraveyardCardIndices);
        payGraveyardCardCost(gameData, player, card, cost, 0, indices);
    }

    /**
     * Pays a graveyard-card cost of {@code card}'s cast through its {@link CostHandler} with the cards at {@code
     * indices} of the caster's graveyard, which its validator accepted.
     */
    private <C extends CostEffect> PaidCost payGraveyardCardCost(GameData gameData, Player player, Card card, C cost,
                                                                 int xValue, List<Integer> indices) {
        List<Card> cards = additionalSpellCostService.graveyardCardsAt(gameData, player, indices, -1);
        return costHandlerRegistry.handlerFor(cost).pay(CostContext.spellCast(gameData, player, card), cost, xValue,
                CostObjects.graveyardCards(cards));
    }

    /** Pays a spell's random-discard additional cast cost (e.g. Sonic Burst), every card of it in one discard event. */
    private void payRandomDiscardCost(GameData gameData, Player player, Card card, DiscardRandomCardCost cost) {
        if (cost == null) return;
        additionalSpellCostService.validateRandomDiscardCost(gameData, player, card, cost);
        payHandCardCost(gameData, player, card, cost, 0, List.of());
    }

    /**
     * Pays the "discard X cards" additional cast cost (Abandon Hope) for the announced X, as one discard event, and
     * returns the discarded cards' total mana value when the cost tracks it, else 0; legality is re-checked by
     * {@code AdditionalSpellCostService.validateDiscardXCardsCost}, which the cast path already ran before any cost was
     * consumed.
     */
    private int payDiscardXCardsCost(GameData gameData, Player player, Card card, DiscardXCardsCost cost,
                                     int announcedX, List<Integer> discardHandCardIndices, int spellCardIndex) {
        List<Integer> effectiveIndices = additionalSpellCostService.validateDiscardXCardsCost(
                gameData, player, card, cost, announcedX, discardHandCardIndices, spellCardIndex);
        PaidCost paid = payHandCardCost(gameData, player, card, cost, announcedX, effectiveIndices);
        return paid.xValue() != null ? paid.xValue() : 0;
    }

    /** Pays escalate's discard-per-extra-mode cost, its cards discarded as one discard event. */
    private void payEscalateDiscardCost(GameData gameData, Player player, Card card, EscalateCost cost,
                                        int modesChosen, List<Integer> discardHandCardIndices, int spellCardIndex) {
        if (cost == null || !cost.discards()) return;
        List<Integer> effectiveIndices = additionalSpellCostService.validateEscalateDiscardCost(
                gameData, player, card, cost, modesChosen, discardHandCardIndices, spellCardIndex);
        List<Card> hand = gameData.playerHands.get(player.getId());
        handCardPaymentSupport.discard(CostContext.spellCast(gameData, player, card),
                effectiveIndices.stream().map(hand::get).toList(),
                line -> line.text(" to " + cost.verb() + " ").card(card).text("."));
    }

    /**
     * True when casting this card writes mode-dependent state onto it: modal spells
     * (ChooseOneEffect) rebuild the card's spell targets and cast-time target filter at cast
     * time ({@link #unwrapChooseOneEffect}). Live cards are
     * frozen and shared with AI simulation copies, so every modal cast must first swap in an
     * unfrozen {@link Card#createRuntimeCopy()} that replaces the original in the casting zone.
     */
    private static boolean isModalSpell(Card card) {
        return card.getSpellEffects().stream().anyMatch(ChooseOneEffect::isCastersModal);
    }

    /**
     * Asks the caster for the spell's "up to N target cards in graveyards" ({@code targets}), from one graveyard where
     * it says so, and within its total power cap where it has one; the answer finishes the cast. Returns {@code false}, asking nothing, when no card can be targeted:
     * the spell is cast with no target, as "up to" allows (CR 601.2c).
     */
    private boolean beginTargetGraveyardCardsChoice(GameData gameData, UUID playerId, Card card,
                                                    StackEntryType entryType, CardSubject.TargetGraveyardCards targets,
                                                    List<CardEffect> spellEffects, boolean begin) {
        if (!targetLegalityService.hasRequiredGraveyardCardTargets(gameData, card, spellEffects, playerId)) {
            throw new IllegalStateException("Not enough legal graveyard targets");
        }
        if (!gameQueryService.canGraveyardCardsBeTargeted(gameData)) {
            return false;
        }
        boolean anyTargetable = targets.scope().graveyardOwners(gameData.orderedPlayerIds, playerId).stream()
                .flatMap(ownerId -> gameData.playerGraveyards.getOrDefault(ownerId, List.of()).stream()
                        .filter(candidate -> !gameQueryService.isLandCardTargetRestricted(gameData, candidate, playerId))
                        .filter(candidate -> predicateEvaluationService.matchesCardPredicate(
                                candidate, targets.filter(), card.getId(), gameData, ownerId)))
                .findAny().isPresent();
        if (!anyTargetable) {
            return false;
        }
        if (!begin) {
            return true;
        }
        graveyardTargetingService.handleTargetGraveyardCardsSpellTargeting(gameData, playerId, card, entryType,
                targets, spellEffects);
        return true;
    }

    /**
     * Asks the caster for the spell's "X target cards from target player's graveyard" ({@code targets}, Suffer the
     * Past): exactly {@code xValue} of them, from {@code targetGraveyardOwner}'s graveyard, whichever zone the spell is
     * cast from (CR 601.2c); the answer finishes the cast. Returns {@code false}, asking nothing, when X is 0: the
     * spell has no graveyard targets and goes on the stack with only its target player.
     *
     * @throws IllegalStateException when no player is targeted, or the graveyard holds fewer than X cards the caster
     *                               can target
     */
    private boolean beginExactXTargetPlayerGraveyardCardsChoice(GameData gameData, UUID playerId,
                                                                UUID targetGraveyardOwner, Card card,
                                                                StackEntryType entryType,
                                                                CardSubject.TargetGraveyardCards targets, int xValue,
                                                                List<CardEffect> spellEffects, boolean begin) {
        if (targetGraveyardOwner == null) {
            throw new IllegalStateException("Must target a player");
        }
        if (xValue <= 0) {
            return false;
        }
        long matchingCount = gameQueryService.canGraveyardCardsBeTargeted(gameData)
                ? gameData.playerGraveyards.getOrDefault(targetGraveyardOwner, List.of()).stream()
                .filter(c -> !gameQueryService.isLandCardTargetRestricted(gameData, c, playerId))
                .filter(c -> predicateEvaluationService.matchesCardPredicate(
                        c, targets.filter(), card.getId(), gameData))
                .count()
                : 0;
        if (matchingCount < xValue) {
            throw new IllegalStateException("Not enough cards in target player's graveyard");
        }
        if (!begin) {
            return true;
        }
        graveyardTargetingService.handleExactNTargetPlayerGraveyardSpellTargeting(
                gameData, playerId, targetGraveyardOwner, card, entryType, xValue, targets.filter(), spellEffects);
        return true;
    }

    /**
     * Whether casting {@code card} with {@code effects} and {@code xValue} as X would ask {@code playerId} for graveyard
     * card targets whose number is chosen as it is cast, a target player's graveyard aside: it changes nothing. A spell that couldn't choose as many as it needs doesn't ask.
     */
    public boolean choosesGraveyardTargetsAsCast(GameData gameData, UUID playerId, Card card,
                                                 List<CardEffect> effects, int xValue) {
        try {
            return beginZoneCastGraveyardTargetChoice(gameData, playerId, card, effects, xValue, null, false);
        } catch (IllegalStateException cannotChoose) {
            return false;
        }
    }

    /**
     * Whether {@code playerId} could choose as many of the graveyard cards {@code effects} of {@code card} target as
     * they require at least, with {@code xValue} as X: a spell that can't choose them can't be cast (CR 601.2c). It
     * asks the same questions as the choice {@link #beginZoneCastGraveyardTargetChoice} begins, and changes nothing.
     * With no {@code targetId}, a spell that targets cards in a target player's graveyard is judged by the player it
     * could choose that has the most.
     */
    public boolean hasRequiredGraveyardTargets(GameData gameData, UUID playerId, Card card, List<CardEffect> effects,
                                               int xValue, UUID targetId) {
        if (targetId != null) {
            return graveyardTargetsAvailable(gameData, playerId, card, effects, xValue, targetId);
        }
        return graveyardTargetsAvailable(gameData, playerId, card, effects, xValue, null)
                || gameData.orderedPlayerIds.stream().anyMatch(targetPlayerId ->
                graveyardTargetsAvailable(gameData, playerId, card, effects, xValue, targetPlayerId));
    }

    private boolean graveyardTargetsAvailable(GameData gameData, UUID playerId, Card card, List<CardEffect> effects,
                                              int xValue, UUID targetId) {
        try {
            beginZoneCastGraveyardTargetChoice(gameData, playerId, card, effects, xValue, targetId, false);
            return true;
        } catch (IllegalStateException notEnoughTargets) {
            return false;
        }
    }

    /**
     * Begins the caster's choice of the graveyard cards {@code effects} target when their number is chosen as the
     * spell is cast ("up to N", "any number of", "X target"), for a spell cast from a zone other than its owner's hand.
     * Returns {@code false}, asking nothing, when the spell targets no such cards or none can be chosen: it is cast
     * with no graveyard target, as "up to" allows. With {@code begin} false nothing is asked: it only throws when the
     * choice couldn't be made ({@link #hasRequiredGraveyardTargets}).
     *
     * @throws IllegalStateException when the spell needs a target player it lacks, or more graveyard targets than it
     *                               can have
     */
    private boolean beginZoneCastGraveyardTargetChoice(GameData gameData, UUID playerId, Card card,
                                                       List<CardEffect> effects, int xValue, UUID targetId,
                                                       boolean begin) {
        if (!card.hasType(CardType.INSTANT) && !card.hasType(CardType.SORCERY)) {
            return false;
        }
        StackEntryType entryType = card.hasType(CardType.INSTANT)
                ? StackEntryType.INSTANT_SPELL : StackEntryType.SORCERY_SPELL;
        boolean boundGraveyardTargetGroups = card.getTargetGroups().stream()
                .anyMatch(group -> group.getFilter() instanceof GraveyardCardPredicateTargetFilter);

        ShuffleTargetCardsFromGraveyardIntoLibraryEffect shuffleTargetPlayerGraveyard = effects.stream()
                .filter(ShuffleTargetCardsFromGraveyardIntoLibraryEffect.class::isInstance)
                .map(ShuffleTargetCardsFromGraveyardIntoLibraryEffect.class::cast)
                .filter(ShuffleTargetCardsFromGraveyardIntoLibraryEffect::targetPlayer)
                .findFirst().orElse(null);
        if (shuffleTargetPlayerGraveyard != null) {
            if (targetId == null) {
                throw new IllegalStateException("Must target a player");
            }
            long matchingCount = gameData.playerGraveyards.getOrDefault(targetId, List.of()).stream()
                    .filter(c -> !gameQueryService.isLandCardTargetRestricted(gameData, c, playerId))
                    .filter(c -> predicateEvaluationService.matchesCardPredicate(
                            c, shuffleTargetPlayerGraveyard.filter(), card.getId(), gameData))
                    .count();
            if (matchingCount == 0) {
                return false;
            }
            if (!begin) {
                return true;
            }
            graveyardTargetingService.handleUpToNTargetPlayerGraveyardSpellTargeting(gameData, playerId, targetId,
                    card, entryType, shuffleTargetPlayerGraveyard.filter(),
                    shuffleTargetPlayerGraveyard.graveyardChoiceMaxTargets(), effects);
            return true;
        }

        CardSubject.TargetGraveyardCards targetGraveyardCards = EffectResolution.targetGraveyardCards(effects);
        if (targetGraveyardCards != null) {
            return targetGraveyardCards.ofTargetPlayer()
                    ? beginExactXTargetPlayerGraveyardCardsChoice(gameData, playerId, targetId, card, entryType,
                            targetGraveyardCards, xValue, effects, begin)
                    : beginTargetGraveyardCardsChoice(gameData, playerId, card, entryType, targetGraveyardCards,
                            effects, begin);
        }

        ExileCardsFromGraveyardEffect exileFromGraveyard = effects.stream()
                .filter(ExileCardsFromGraveyardEffect.class::isInstance)
                .map(ExileCardsFromGraveyardEffect.class::cast)
                .findFirst().orElse(null);
        if (exileFromGraveyard != null) {
            int graveyardTargetCount = exileFromGraveyard.maxTargetsForX(xValue);
            if (exileFromGraveyard.exactSpellGraveyardScope() != null) {
                if (graveyardTargetCount <= 0) {
                    return false;
                }
                requireGraveyardTargets(graveyardTargetCount, targetableGraveyardCardCount(gameData, playerId, card,
                        exileFromGraveyard.exactSpellGraveyardScope().graveyardOwners(gameData.orderedPlayerIds,
                                playerId), exileFromGraveyard.filter(), false));
                if (!begin) {
                    return true;
                }
                graveyardTargetingService.handleExactNGraveyardSpellTargeting(gameData, playerId, card, entryType,
                        graveyardTargetCount, exileFromGraveyard.filter(), "to exile", effects,
                        exileFromGraveyard.exactSpellGraveyardScope());
                return true;
            }
            boolean anyMatching = gameData.orderedPlayerIds.stream()
                    .flatMap(ownerId -> gameData.playerGraveyards.getOrDefault(ownerId, List.of()).stream())
                    .filter(candidate -> exileFromGraveyard.filter() == null
                            || predicateEvaluationService.matchesCardPredicate(
                            candidate, exileFromGraveyard.filter(), card.getId(), gameData))
                    .anyMatch(candidate -> !gameQueryService.isLandCardTargetRestricted(gameData, candidate, playerId));
            if (exileFromGraveyard.exactTargets() && graveyardTargetCount > 0 && !anyMatching) {
                throw new IllegalStateException("No legal graveyard cards to target");
            }
            if (!anyMatching || graveyardTargetCount <= 0) {
                return false;
            }
            if (exileFromGraveyard.exactTargets()) {
                requireGraveyardTargets(graveyardTargetCount, targetableGraveyardCardCount(gameData, playerId, card,
                        gameData.orderedPlayerIds, exileFromGraveyard.filter(), true));
            }
            if (!begin) {
                return true;
            }
            if (exileFromGraveyard.allGraveyardsForSpell() && !exileFromGraveyard.exactTargets()) {
                graveyardTargetingService.handleUpToNAllGraveyardsSpellTargeting(gameData, playerId, card,
                        entryType, exileFromGraveyard.filter(), graveyardTargetCount, effects);
            } else {
                graveyardTargetingService.handleUpToNSingleGraveyardSpellTargeting(gameData, playerId, card,
                        entryType, graveyardTargetCount, exileFromGraveyard.filter(), effects,
                        exileFromGraveyard.exactTargets());
            }
            return true;
        }

        ReturnTargetCardsFromGraveyardToBattlefieldEffect returnToBattlefield = effects.stream()
                .filter(ReturnTargetCardsFromGraveyardToBattlefieldEffect.class::isInstance)
                .map(ReturnTargetCardsFromGraveyardToBattlefieldEffect.class::cast)
                .findFirst().orElse(null);
        if (returnToBattlefield != null && !boundGraveyardTargetGroups) {
            if (returnToBattlefield.xScaled()) {
                if (xValue <= 0) {
                    return false;
                }
                requireGraveyardTargets(xValue, targetableGraveyardCardCount(gameData, playerId, card,
                        List.of(playerId), returnToBattlefield.filter(), false));
                if (!begin) {
                    return true;
                }
                graveyardTargetingService.handleExactNGraveyardSpellTargeting(gameData, playerId, card, entryType,
                        xValue, returnToBattlefield.filter(), "to the battlefield");
                return true;
            }
            List<UUID> graveyardOwners = switch (returnToBattlefield.source()) {
                case CONTROLLERS_GRAVEYARD -> List.of(playerId);
                case OPPONENT_GRAVEYARD -> gameData.orderedPlayerIds.stream()
                        .filter(ownerId -> !ownerId.equals(playerId))
                        .toList();
                case ALL_GRAVEYARDS -> gameData.orderedPlayerIds;
            };
            int maxTargets = returnToBattlefield.dynamicMaxTargets() == null
                    ? returnToBattlefield.maxTargets()
                    : Math.max(0, amountEvaluationService.evaluate(gameData, returnToBattlefield.dynamicMaxTargets(),
                    new com.github.laxika.magicalvibes.service.effect.AmountContext(playerId, null, null, xValue, 0)));
            long matchingCount = graveyardOwners.stream()
                    .flatMap(ownerId -> gameData.playerGraveyards.getOrDefault(ownerId, List.of()).stream()
                            .filter(candidate -> !returnToBattlefield.fromBattlefieldThisTurn()
                                    || com.github.laxika.magicalvibes.model.rules.DepartureHistory.cardIdsPutIntoGraveyardFromBattlefield(gameData.turnHistory())
                                    .contains(candidate.getId()))
                            .filter(candidate -> !returnToBattlefield.hasTotalManaValueCap()
                                    || gameData.manaValueOf(candidate) <= returnToBattlefield.maxTotalManaValue()))
                    .filter(candidate -> predicateEvaluationService.matchesCardPredicate(
                            candidate, returnToBattlefield.filter(), card.getId(), gameData,
                            playerId, null, null, xValue))
                    .count();
            if (matchingCount < returnToBattlefield.minTargets() || maxTargets < returnToBattlefield.minTargets()) {
                throw new IllegalStateException("Not enough legal graveyard targets");
            }
            if (matchingCount == 0 || maxTargets <= 0) {
                return false;
            }
            if (!begin) {
                return true;
            }
            graveyardTargetingService.handleUpToNGraveyardSpellTargeting(gameData, playerId, card, entryType,
                    returnToBattlefield, maxTargets, xValue, effects);
            return true;
        }

        ReturnTargetCardsFromGraveyardToHandEffect returnToHand = effects.stream()
                .filter(ReturnTargetCardsFromGraveyardToHandEffect.class::isInstance)
                .map(ReturnTargetCardsFromGraveyardToHandEffect.class::cast)
                .findFirst().orElse(null);
        if (returnToHand != null && !boundGraveyardTargetGroups && returnToHand.targetGroups().isEmpty()) {
            if (returnToHand.xScaled() || returnToHand.exactTargets()) {
                int targetCount = returnToHand.xScaled() ? xValue : returnToHand.maxTargets();
                if (targetCount <= 0) {
                    return false;
                }
                requireGraveyardTargets(targetCount, targetableGraveyardCardCount(gameData, playerId, card,
                        List.of(playerId), returnToHand.filter(), false));
                if (!begin) {
                    return true;
                }
                graveyardTargetingService.handleExactNGraveyardSpellTargeting(gameData, playerId, card, entryType,
                        targetCount, returnToHand.filter(), "to your hand", effects,
                        GraveyardSearchScope.CONTROLLERS_GRAVEYARD, null);
                return true;
            }
            int maxTargets = returnToHand.upToXTargets() ? xValue
                    : returnToHand.dynamicMaxTargets() == null ? returnToHand.maxTargets()
                    : amountEvaluationService.evaluate(gameData, returnToHand.dynamicMaxTargets(),
                    new com.github.laxika.magicalvibes.service.effect.AmountContext(playerId, null, targetId, 0, 0));
            boolean anyMatching = gameQueryService.canGraveyardCardsBeTargeted(gameData)
                    && gameData.playerGraveyards.getOrDefault(playerId, List.of()).stream()
                    .anyMatch(candidate -> predicateEvaluationService.matchesCardPredicate(
                            candidate, returnToHand.filter(), card.getId(), gameData, playerId));
            requireGraveyardTargets(returnToHand.minTargets(), targetableGraveyardCardCount(gameData, playerId, card,
                    List.of(playerId), returnToHand.filter(), false));
            if (!anyMatching || maxTargets <= 0) {
                return false;
            }
            if (!begin) {
                return true;
            }
            graveyardTargetingService.handleUpToNGraveyardSpellTargeting(gameData, playerId, card, entryType,
                    returnToHand, maxTargets, effects, returnToHand.minTargets());
            return true;
        }

        PutTargetCardsFromGraveyardOnTopOfLibraryEffect graveyardToTop = effects.stream()
                .filter(PutTargetCardsFromGraveyardOnTopOfLibraryEffect.class::isInstance)
                .map(PutTargetCardsFromGraveyardOnTopOfLibraryEffect.class::cast)
                .findFirst().orElse(null);
        if (graveyardToTop != null && !graveyardToTop.targetPlayer()
                && graveyardToTop.source() == GraveyardSearchScope.CONTROLLERS_GRAVEYARD) {
            boolean anyMatching = gameQueryService.canGraveyardCardsBeTargeted(gameData)
                    && gameData.playerGraveyards.getOrDefault(playerId, List.of()).stream()
                    .anyMatch(candidate -> predicateEvaluationService.matchesCardPredicate(
                            candidate, graveyardToTop.filter(), card.getId(), gameData));
            if (!anyMatching) {
                return false;
            }
            if (!begin) {
                return true;
            }
            if (graveyardToTop.maxTargets() == PutTargetCardsFromGraveyardOnTopOfLibraryEffect.ANY_NUMBER) {
                graveyardTargetingService.handleAnyNumberGraveyardSpellTargeting(gameData, playerId, card, entryType,
                        graveyardToTop.filter(), effects);
            } else {
                graveyardTargetingService.handleUpToNGraveyardSpellTargeting(gameData, playerId, card, entryType,
                        graveyardToTop.filter(), graveyardToTop.maxTargets(), effects);
            }
            return true;
        }
        return false;
    }

    /** Refuses a spell that must target {@code required} graveyard cards and can target only {@code available}. */
    private static void requireGraveyardTargets(int required, long available) {
        if (available < required) {
            throw new IllegalStateException("Not enough legal graveyard targets");
        }
    }

    /**
     * How many cards in {@code owners}' graveyards {@code playerId}'s spell {@code card} can target that match
     * {@code filter}: in the one graveyard that has the most when {@code singleGraveyard}, else in all of them.
     */
    private long targetableGraveyardCardCount(GameData gameData, UUID playerId, Card card, List<UUID> owners,
                                              CardPredicate filter, boolean singleGraveyard) {
        if (!gameQueryService.canGraveyardCardsBeTargeted(gameData)) {
            return 0;
        }
        long total = 0;
        for (UUID ownerId : owners) {
            long inThisGraveyard = gameData.playerGraveyards.getOrDefault(ownerId, List.of()).stream()
                    .filter(candidate -> !gameQueryService.isLandCardTargetRestricted(gameData, candidate, playerId))
                    .filter(candidate -> predicateEvaluationService.matchesCardPredicate(
                            candidate, filter, card.getId(), gameData, ownerId))
                    .count();
            total = singleGraveyard ? Math.max(total, inThisGraveyard) : total + inThisGraveyard;
        }
        return total;
    }

    private ReturnTargetCardsFromGraveyardToHandEffect restrictBargainedReturnCandidates(
            ReturnTargetCardsFromGraveyardToHandEffect effect, Map<UUID, Long> candidatesBeforeCosts) {
        if (effect == null || effect.bargainedBattlefieldMaxManaValue() == null) {
            return effect;
        }
        CardPredicate identities = new com.github.laxika.magicalvibes.model.filter.CardIdSetPredicate(
                candidatesBeforeCosts.keySet(), candidatesBeforeCosts);
        CardPredicate filter = effect.filter() == null ? identities
                : new com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate(List.of(effect.filter(), identities));
        return new ReturnTargetCardsFromGraveyardToHandEffect(filter, effect.maxTargets(), effect.dynamicMaxTargets(),
                effect.xScaled(), effect.exactTargets(), effect.minTargets(), effect.requireSharedCreatureType(),
                effect.maxOnePerCardType(), effect.unlessAnyPlayerPaysX(), effect.opponentChoosesOneForHand(),
                effect.targetGroups(), effect.targetGroupsMustShareGraveyard(), effect.returnToOwnersHand(),
                effect.bargainedBattlefieldMaxManaValue(), effect.recordsReturnedCount(), effect.declaresGraveyardTarget(),
                effect.requiredCardTypes());
    }

    /**
     * The characteristics a hand cast of {@code card} has as the face {@code modeIndex} selects: a modal double-faced
     * card's back face for mode 1, under the physical card's identity so what it perpetually has still applies; any
     * other card is itself. Only the face being cast is evaluated for whether it can be cast a given way (CR 712.8c).
     */
    /**
     * Whether the alternative cost {@code altCast} includes X (CR 107.3b): an {X} in its mana, or a part counted by X
     * (a Shoal's exiled card of mana value X, X sacrificed permanents, removed counters or exiled graveyard cards).
     */
    private static boolean alternativeCostIncludesX(AlternateHandCast altCast) {
        return altCast.costs().stream().anyMatch(cost -> switch (cost) {
            case ManaCastingCost mana -> new ManaCost(mana.manaCost()).hasX();
            case ExileCardsFromHandCastingCost exile -> exile.manaValueEqualsX();
            case SacrificeXPermanentsCastingCost ignored -> true;
            case RemoveXCountersFromControlledPermanentsCastingCost ignored -> true;
            case ExileXCardsFromGraveyardCastingCost ignored -> true;
            default -> false;
        });
    }

    private static Card modalDoubleFacedCastFace(Card card, int modeIndex) {
        return card.isModalDoubleFaced() && card.getBackFaceCard() != null && modeIndex == 1
                ? card.createRuntimeCopyWithFace(card.getBackFaceCard()) : card;
    }

    /**
     * The X a cast of {@code face} pays with. A modal double-faced card's face choice rides in the X field, so its back
     * face ({@code modalBackFace}) is cast with X 0 unless that face's own mana cost has {X}.
     */
    private static int castFaceXValue(GameData gameData, Card face, boolean modalBackFace, int xValue) {
        ManaCost cost = gameData.manaCostOf(face);
        return modalBackFace && (cost == null || !cost.hasX()) ? 0 : xValue;
    }

    private static Card selectedModalDoubleFacedLandFace(Card card, int modeIndex) {
        if (!card.isModalDoubleFaced()) {
            return card;
        }
        if (modeIndex < 0 || modeIndex > 1 || card.getBackFaceCard() == null) {
            throw new IllegalStateException("Invalid modal double-faced land face");
        }
        return modeIndex == 0 ? card : card.getBackFaceCard();
    }

    /**
     * Unwraps a {@link ConditionalEffect} so graveyard-targeting detection can see the inner effect
     * (e.g. a "if {B} was spent" reanimate on Torrent of Souls). Non-conditional effects pass through.
     */
    private static CardEffect unwrapConditional(CardEffect effect) {
        return effect instanceof ConditionalEffect conditional ? conditional.wrapped() : effect;
    }

    /**
     * Whether the spell's first target group selects graveyard cards and one of its cast-time effects is
     * bound to that group (Sevinne's Reclamation's "return target permanent card ... from your graveyard").
     * Such a group's choices are validated and carried as the target list, never as the single
     * permanent-or-player target.
     */
    private static boolean firstTargetGroupIsBoundGraveyardGroup(Card card, List<CardEffect> targetingSpellEffects) {
        List<TargetGroup> groups = card.getTargetGroups();
        if (groups.isEmpty() || !(groups.getFirst().getFilter() instanceof GraveyardCardPredicateTargetFilter)) {
            return false;
        }
        int groupIndex = groups.getFirst().getIndex();
        return EffectResolution.expandConditionalTargetingEffects(targetingSpellEffects).stream()
                .map(SpellCastingService::unwrapConditional)
                .anyMatch(effect -> card.isEffectBoundToTargetGroup(effect, groupIndex));
    }

    /**
     * Returns the card at {@code cardIndex}, swapping in an unfrozen runtime copy (replacing the
     * original in hand) first when the spell is modal — see {@link #isModalSpell}.
     */
    private static Card modalRuntimeCopyForHandCast(List<Card> hand, int cardIndex) {
        Card card = hand.get(cardIndex);
        if (isModalSpell(card)) {
            card = card.createRuntimeCopy();
            hand.set(cardIndex, card);
        }
        return card;
    }

    private int resolveCastTimeXValue(GameData gameData, Card card, UUID controllerId, int announcedXValue) {
        var declaredCastTimeAmount = card.getSpellEffects().stream()
                .filter(CastTimeXValueEffect.class::isInstance)
                .map(CastTimeXValueEffect.class::cast)
                .map(CastTimeXValueEffect::castTimeXValue)
                .filter(amount -> amount != null)
                .findFirst().orElse(null);
        int effectiveXValue = announcedXValue;
        if (declaredCastTimeAmount != null) {
            effectiveXValue = amountEvaluationService.evaluate(gameData, declaredCastTimeAmount,
                    com.github.laxika.magicalvibes.service.effect.AmountContext.forCasting(
                            controllerId, announcedXValue, card));
        } else {
            DistributeCountersAmongTargetsEffect distribution =
                    findChosenCounterDistribution(card.getCastingCostsAndSpellEffects());
            if (gameData.manaCostOf(card) != null && gameData.manaCostOf(card).hasX()
                    && distribution != null && !(distribution.total() instanceof Fixed)) {
                effectiveXValue = amountEvaluationService.evaluate(gameData, distribution.total(),
                        com.github.laxika.magicalvibes.service.effect.AmountContext.forCasting(
                                controllerId, announcedXValue, card));
            }
        }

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

    private void validateXValueCap(GameData gameData, Card card, UUID controllerId, int xValue) {
        validateXValueCap(gameData, card, controllerId, xValue, true);
    }

    /**
     * @param minimumApplies false when X only exists as part of an optional cost (Kicker {X}) that was not paid,
     *                       so the card's "X can't be 0" minimum has no X to constrain
     */
    private void validateXValueCap(GameData gameData, Card card, UUID controllerId, int xValue,
                                   boolean minimumApplies) {
        if (minimumApplies && card.getMinimumXValue() > 0 && xValue < card.getMinimumXValue()) {
            throw new IllegalStateException("X must be at least " + card.getMinimumXValue());
        }
        if (card.getXValueCap() == null) {
            return;
        }
        int cap = amountEvaluationService.evaluate(gameData, card.getXValueCap(),
                com.github.laxika.magicalvibes.service.effect.AmountContext.forCasting(
                        controllerId, xValue, card));
        if (xValue > cap) {
            throw new IllegalStateException("X can't be greater than " + cap);
        }
    }

    private static Card bestowRuntimeCopyForHandCast(List<Card> hand, int cardIndex) {
        Card card = BestowCast.auraSpellCopy(hand.get(cardIndex));
        hand.set(cardIndex, card);
        return card;
    }

    /**
     * Characteristics of a spell cast for its bestow cost: an Aura enchantment spell with "enchant
     * creature" (CR 702.103a). Its mana cost, and so its mana value, is unchanged.
     */
    private static Card prototypeRuntimeCopyForHandCast(List<Card> hand, int cardIndex) {
        Card card = hand.get(cardIndex).createRuntimeCopy();
        AlternateHandCast prototype = card.getCastingOption(AlternateHandCast.class)
                .filter(AlternateHandCast::isPrototype)
                .orElseThrow(() -> new IllegalStateException("Card does not have a prototype casting cost"));
        String manaCost = prototype.getCost(ManaCastingCost.class)
                .orElseThrow(() -> new IllegalStateException("Prototype has no mana cost"))
                .manaCost();
        card.setManaCost(manaCost);
        card.setColor(prototype.prototypeColor());
        card.setColors(List.of(prototype.prototypeColor()));
        card.setPower(prototype.prototypePower());
        card.setToughness(prototype.prototypeToughness());
        hand.set(cardIndex, card);
        return card;
    }

    private int unwrapChooseOneEffect(GameData gameData, UUID controllerId, Card card,
                                      List<CardEffect> effects, int effectiveXValue) {
        return unwrapChooseOneEffect(gameData, controllerId, card, effects, effectiveXValue,
                false, false, false);
    }

    private int unwrapChooseOneEffect(GameData gameData, UUID controllerId, Card card,
                                      List<CardEffect> effects, int effectiveXValue,
                                      boolean kicked, boolean collectEvidenceCostPaid, boolean teamworkCostPaid) {
        return unwrapChooseOneEffect(gameData, controllerId, card, effects, effectiveXValue,
                kicked, collectEvidenceCostPaid, teamworkCostPaid, null);
    }

    /**
     * {@code castFromOwnHand} says whether the card is being cast from its owner's hand; {@code null}
     * infers it from whether the card is still in the caster's hand.
     */
    private int unwrapChooseOneEffect(GameData gameData, UUID controllerId, Card card,
                                      List<CardEffect> effects, int effectiveXValue,
                                      boolean kicked, boolean collectEvidenceCostPaid, boolean teamworkCostPaid,
                                      Boolean castFromOwnHand) {
        for (int i = 0; i < effects.size(); i++) {
            if (effects.get(i) instanceof ChooseOneEffect coe && coe.chosenByCaster()) {
                boolean additionalModesAllowed = coe.additionalModesCondition() == null
                        || conditionEvaluationService.isMet(gameData, coe.additionalModesCondition(),
                        com.github.laxika.magicalvibes.service.effect.ConditionContext.forCasting(
                                controllerId, kicked, collectEvidenceCostPaid).withTeamworkCostPaid(teamworkCostPaid));
                List<Integer> chosenModeIndices = coe.decodeModeIndices(
                        effectiveXValue, coe.effectiveChoicesMax(additionalModesAllowed));
                List<ChooseOneEffect.ChooseOneOption> chosenModes = chosenModeIndices.stream()
                        .map(idx -> coe.options().get(idx))
                        .toList();
                // Only the chosen half is evaluated to see if it can be cast (CR 709.3a).
                if (gameData != null && controllerId != null && chosenModeIndices.size() == 1
                        && castingPermissionService.isSplitModeForbiddenByName(
                        gameData, controllerId, card, chosenModeIndices.getFirst())) {
                    throw new IllegalStateException("Card is not playable");
                }
                Card splitCharacteristics = selectedSplitModeCharacteristics(card, effectiveXValue);
                if (splitCharacteristics != card) {
                    card.rememberSplitWholeCard();
                    card.setName(splitCharacteristics.getName());
                }
                validateModeCastZone(gameData, controllerId, card, chosenModeIndices, chosenModes, castFromOwnHand);
                validateChosenModesHaveLegalGraveyardTargets(gameData, controllerId, chosenModes);
                validateChosenModesHaveLegalSpellTargets(gameData, chosenModes);
                List<List<CardEffect>> chosenModeEffects = chosenModes.stream()
                        .map(ChooseOneEffect.ChooseOneOption::effectsForSelection)
                        .toList();

                effects.remove(i);
                int insertAt = i;
                for (List<CardEffect> modeEffects : chosenModeEffects) {
                    effects.addAll(insertAt, modeEffects);
                    insertAt += modeEffects.size();
                }

                if (card.getRoomDoorManaCosts().size() == 2 && chosenModeIndices.size() == 1) {
                    // Only the door being cast gives the spell its name (CR 709.3b).
                    card.rememberSplitWholeCard();
                    card.setName(chosenModes.getFirst().label());
                    card.setSelectedRoomDoor(chosenModeIndices.getFirst());
                }

                // Split cards with fuse are modes with their own total cost (CR 709.3, CR 702.102c):
                // the chosen half's cost replaces the card's printed cost on the runtime copy, so
                // every downstream cost modifier / payment step sees the cost actually being paid.
                applyModeManaCost(card, chosenModeIndices, chosenModes);

                if (card.getSelectedRoomDoor() == null) {
                    card.clearRuntimeSpellTargets();
                }
                if (chosenModeIndices.stream().distinct().count() < chosenModeIndices.size()) {
                    card.setAllowSharedTargets(true);
                }
                card.setCastTimeTargetFilter(null);

                // Classic choose-one with a single target uses castTimeTargetFilter + targetId.
                // Choose-multiple, "choose one or more", and modes with custom target counts declare
                // target() slots so targets ride in targetIds uniformly.
                boolean useTargetSlots = coe.variableModeCount() || coe.choicesRequired() > 1
                        || chosenModes.stream().anyMatch(chosen ->
                        chosen.minTargets() != 1 || chosen.maxTargets() != 1);
                if (!useTargetSlots && chosenModes.size() == 1) {
                    ChooseOneEffect.ChooseOneOption chosen = chosenModes.getFirst();
                    List<CardEffect> chosenEffects = chosenModeEffects.getFirst();
                    if (chosen.targetFilters() != null) {
                        List<CardEffect> targetingEffects = modeTargetingEffects(chosenEffects, chosen.targetFilters().size());
                        for (int t = 0; t < chosen.targetFilters().size(); t++) {
                            SpellTarget spellTarget = card.target(chosen.targetFilters().get(t));
                            if (t < targetingEffects.size() || targetingEffects.size() == 1) {
                                card.registerEffectTargetIndex(
                                        targetingEffects.get(Math.min(t, targetingEffects.size() - 1)),
                                        spellTarget.getIndex());
                            }
                        }
                    } else if (chosen.targetFilter() != null) {
                        card.setCastTimeTargetFilter(chosen.targetFilter());
                    }
                } else {
                    boolean scopeModeTargets = chosenModes.size() > 1 && chosenModes.stream().anyMatch(chosen ->
                            chosen.targetFilters() != null && chosen.targetFilters().size() > 1);
                    if (scopeModeTargets) {
                        card.setAllowSharedTargets(true);
                    }
                    for (int modeIndex : dividingModesFirst(chosenModeEffects)) {
                        ChooseOneEffect.ChooseOneOption chosen = chosenModes.get(modeIndex);
                        List<CardEffect> modeEffects = chosenModeEffects.get(modeIndex);
                        if (chosen.targetFilters() != null) {
                            List<CardEffect> targetingEffects = modeTargetingEffects(modeEffects, chosen.targetFilters().size());
                            for (int t = 0; t < chosen.targetFilters().size(); t++) {
                                SpellTarget spellTarget = card.target(chosen.targetFilters().get(t));
                                // CR 115.3: only one instance of the word "target" ("two target creatures") needs
                                // distinct objects; a mode with different target clauses may share them.
                                if (scopeModeTargets && (chosen.distinctTargets()
                                        || chosen.targetFilters().stream().distinct().count() == 1)) {
                                    spellTarget.inDistinctScope(modeIndex);
                                }
                                if (t < targetingEffects.size() || targetingEffects.size() == 1) {
                                    card.registerEffectTargetIndex(
                                            targetingEffects.get(Math.min(t, targetingEffects.size() - 1)),
                                            spellTarget.getIndex());
                                }
                            }
                        } else if (chosen.targetFilter() != null
                                || needsFlatModalTargetGroup(chosen.effects())) {
                            SpellTarget spellTarget = declareModeTarget(card, chosen);
                            for (CardEffect modeEffect : modeEffects) {
                                card.registerEffectTargetIndex(modeEffect, spellTarget.getIndex());
                            }
                        }
                    }
                }
                return card.isModalDoubleFaced() ? chosenModeIndices.getFirst() : 0;
            }
        }
        return effectiveXValue;
    }

    /**
     * The positions of the chosen modes, whose effects are {@code chosenModeEffects}, in the order their target groups
     * are declared: a mode that divides an amount among its targets (CR 601.2d) first, the others in the order they are
     * chosen. A division's targets lead its spell's targets ({@code CastRequest.damageAssignments}), however many modes
     * are chosen with it; the modes still resolve in their printed order.
     */
    private static List<Integer> dividingModesFirst(List<List<CardEffect>> chosenModeEffects) {
        List<Integer> order = new ArrayList<>();
        for (int modeIndex = 0; modeIndex < chosenModeEffects.size(); modeIndex++) {
            if (chosenModeEffects.get(modeIndex).stream().anyMatch(CastAnnouncer::divides)) {
                order.add(modeIndex);
            }
        }
        for (int modeIndex = 0; modeIndex < chosenModeEffects.size(); modeIndex++) {
            if (!order.contains(modeIndex)) {
                order.add(modeIndex);
            }
        }
        return order;
    }

    /**
     * The mode effects that take the mode's declared targets, in order. A mode that mixes untargeted
     * effects (Season of the Burrow's Rabbit tokens) with targeted ones pairs each target filter with
     * the targeted effects only; when the targeted effects do not match the filters one-to-one, every
     * effect of the mode is paired positionally.
     */
    private static List<CardEffect> modeTargetingEffects(List<CardEffect> modeEffects, int filterCount) {
        List<CardEffect> targeting = modeEffects.stream()
                .filter(effect -> !TargetSpec.NONE.equals(effect.targetSpec()))
                .toList();
        return targeting.size() == filterCount ? targeting : modeEffects;
    }

    public int prepareModalSpellCast(GameData gameData, UUID controllerId, Card card,
                                     List<CardEffect> effects, int modeEncoding) {
        return unwrapChooseOneEffect(gameData, controllerId, card, effects, modeEncoding);
    }

    /**
     * As {@link #prepareModalSpellCast(GameData, UUID, Card, List, int)}, for a cast that may already
     * have taken the card out of its zone and so says itself whether it is a cast from the owner's
     * hand; {@code null} infers it from whether the card is still in the caster's hand.
     */
    public int prepareModalSpellCast(GameData gameData, UUID controllerId, Card card,
                                     List<CardEffect> effects, int modeEncoding, Boolean castFromOwnHand) {
        return prepareModalSpellCast(gameData, controllerId, card, effects, modeEncoding, castFromOwnHand, false);
    }

    /**
     * As {@link #prepareModalSpellCast(GameData, UUID, Card, List, int, Boolean)}, for a cast that says whether it
     * announced its kicker, which a modal's number of modes may depend on ("If this spell was kicked, choose any number
     * instead", CR 601.2b).
     */
    public int prepareModalSpellCast(GameData gameData, UUID controllerId, Card card,
                                     List<CardEffect> effects, int modeEncoding, Boolean castFromOwnHand,
                                     boolean kicked) {
        return unwrapChooseOneEffect(gameData, controllerId, card, effects, modeEncoding,
                kicked, false, false, castFromOwnHand);
    }

    public int prepareModalSpellCast(Card card, List<CardEffect> effects, int modeEncoding) {
        return unwrapChooseOneEffect(null, null, card, effects, modeEncoding);
    }

    /**
     * Only a split card with fuse has a mode casting both halves, and that fused mode, like any mode
     * restricted to the hand, may be chosen only when the card is cast from its owner's hand
     * (CR 702.102a).
     */
    private static void validateModeCastZone(GameData gameData, UUID controllerId, Card card,
                                             List<Integer> chosenModeIndices,
                                             List<ChooseOneEffect.ChooseOneOption> chosenModes,
                                             Boolean castFromOwnHand) {
        boolean fused = chosenModeIndices.stream().anyMatch(index -> SplitCards.isFusedMode(card, index));
        if (fused && !card.hasKeyword(Keyword.FUSE)) {
            throw new IllegalStateException("This card has no fuse ability");
        }
        if (gameData == null || (!fused && chosenModes.stream().noneMatch(ChooseOneEffect.ChooseOneOption::handOnly))) {
            return;
        }
        // A cast the session makes from a hand holds the card aside while it is announced.
        CastSource source = gameData.castSourceOf(controllerId);
        boolean fromOwnHand = castFromOwnHand != null ? castFromOwnHand
                : source != null ? source instanceof CastSource.Hand hand && controllerId.equals(hand.ownerId())
                : gameData.playerHands.getOrDefault(controllerId, List.of()).stream()
                .anyMatch(handCard -> handCard.getId().equals(card.getId()));
        if (!fromOwnHand) {
            throw new IllegalStateException("This mode can only be cast from hand");
        }
    }

    /**
     * CR 601.2c: a mode can only be chosen when every target it requires can be announced, so a mode
     * that must return a card from its controller's graveyard is refused when that graveyard holds no
     * matching card.
     */
    private void validateChosenModesHaveLegalGraveyardTargets(GameData gameData, UUID controllerId,
                                                              List<ChooseOneEffect.ChooseOneOption> chosenModes) {
        if (gameData == null) {
            return;
        }
        List<Card> graveyard = gameData.playerGraveyards.getOrDefault(controllerId, List.of());
        for (ChooseOneEffect.ChooseOneOption mode : chosenModes) {
            for (CardEffect effect : mode.effectsForSelection()) {
                if (!(effect instanceof ReturnTargetCardsFromGraveyardToHandEffect returnEffect)
                        || returnEffect.minTargets() < 1 || returnEffect.dynamicMaxTargets() != null
                        || returnEffect.xScaled() || !returnEffect.targetGroups().isEmpty()) {
                    continue;
                }
                boolean legalTargetExists = graveyard.stream().anyMatch(card -> returnEffect.filter() == null
                        || predicateEvaluationService.matchesCardPredicate(card, returnEffect.filter(), null, gameData));
                if (!legalTargetExists) {
                    throw new IllegalStateException("No legal target for the chosen mode");
                }
            }
        }
    }

    /**
     * CR 601.2c: the player must announce an appropriate object for each target the spell requires, and a
     * counter mode requires a spell on the stack, so such a mode is refused while the stack holds none. A mode
     * whose own stack-entry filter may admit abilities ("counter target loyalty ability") is satisfied by any
     * stack object; the filter itself is enforced when the target is chosen.
     */
    private void validateChosenModesHaveLegalSpellTargets(GameData gameData,
                                                          List<ChooseOneEffect.ChooseOneOption> chosenModes) {
        if (gameData == null) {
            return;
        }
        boolean spellOnStack = gameData.stack.stream()
                .anyMatch(entry -> entry.getEntryType() != StackEntryType.TRIGGERED_ABILITY
                        && entry.getEntryType() != StackEntryType.ACTIVATED_ABILITY);
        boolean anyObjectOnStack = !gameData.stack.isEmpty();
        for (ChooseOneEffect.ChooseOneOption mode : chosenModes) {
            boolean modeMaySelectAbility = mode.targetFilter() instanceof StackEntryPredicateTargetFilter;
            for (CardEffect effect : mode.effectsForSelection()) {
                if (effect instanceof CounterSpellEffect
                        && !(modeMaySelectAbility ? anyObjectOnStack : spellOnStack)) {
                    throw new IllegalStateException("No legal target for the chosen mode");
                }
            }
        }
    }

    private static void validateOptionalCostModalSelection(
            ChooseOneEffect modal,
            AdditionalSpellCostService.ExtractedCosts additionalCosts,
            AdditionalSpellCostService.CostSelection costSelection,
            int modeEncoding) {
        if (!modal.allModesWhenOptionalCostPaid()) {
            return;
        }
        boolean optionalCostPaid;
        if (additionalCosts.putCounterCost() != null && additionalCosts.putCounterCost().optional()) {
            optionalCostPaid = costSelection.sacrificePermanentId() != null;
        } else if (additionalCosts.teamworkCost() != null) {
            optionalCostPaid = costSelection.sacrificePermanentIds() != null
                    && !costSelection.sacrificePermanentIds().isEmpty();
        } else {
            return;
        }
        int chosenModeCount = modal.decodeModeIndices(modeEncoding).size();
        int requiredModeCount = optionalCostPaid ? modal.choicesMax() : modal.choicesRequired();
        if (chosenModeCount != requiredModeCount) {
            throw new IllegalStateException(optionalCostPaid
                    ? "Paying the optional cost requires choosing all modes"
                    : "Without paying the optional cost, choose exactly one mode");
        }
    }

    private void validateConditionalModalSelection(GameData gameData, UUID controllerId,
                                                    ChooseOneEffect modal, int modeEncoding,
                                                    boolean kicked, boolean collectEvidenceCostPaid,
                                                    boolean teamworkCostPaid) {
        if (modal.choicesMaxCondition() == null) {
            return;
        }
        int chosenModeCount = modal.decodeModeIndices(modeEncoding).size();
        boolean conditionMet = conditionEvaluationService.isMet(
                gameData, modal.choicesMaxCondition(),
                com.github.laxika.magicalvibes.service.effect.ConditionContext.forCasting(
                        controllerId, kicked, collectEvidenceCostPaid).withTeamworkCostPaid(teamworkCostPaid));
        int maximumAllowedModes = conditionMet ? modal.choicesMax() : modal.choicesRequired();
        if (chosenModeCount > maximumAllowedModes) {
            throw new IllegalStateException("The additional modal modes are not available");
        }
        if (conditionMet && modal.allModesWhenConditionMet() && chosenModeCount != modal.choicesMax()) {
            throw new IllegalStateException("You must choose all modes");
        }
        if (chosenModeCount < modal.choicesRequired() && !(conditionMet && modal.anyNumberWhenConditionMet())) {
            throw new IllegalStateException("Choose at least " + modal.choicesRequired() + " mode");
        }
    }

    private static void validateModalXSelection(ChooseOneEffect modal, int modeEncoding,
                                                Integer modalXValue) {
        if (!modal.choicesEqualModalXValue()) {
            return;
        }
        if (modalXValue == null || modalXValue < 0) {
            throw new IllegalStateException("This modal spell requires a paid X value");
        }
        int chosenModeCount = modal.decodeModeIndices(modeEncoding).size();
        if (chosenModeCount != modalXValue) {
            throw new IllegalStateException("Choose exactly X modes");
        }
    }

    private void validateGraveyardReturnTargets(
            GameData gameData, UUID playerId, Card card,
            ReturnTargetCardsFromGraveyardToHandEffect effect, boolean kicked, boolean giftPromised) {
        int requiredTargets = effect.minTargets();
        int targetGroupIndex = card.getEffectTargetIndex(effect);
        if (targetGroupIndex >= 0 && targetGroupIndex < card.getTargetGroups().size()) {
            TargetGroup targetGroup = card.getTargetGroups().get(targetGroupIndex);
            if (targetGroup.getFilter() instanceof GraveyardCardPredicateTargetFilter) {
                int groupMinTargets = giftPromised
                        ? targetGroup.getGiftPromisedMinTargets()
                        : kicked ? targetGroup.getKickedMinTargets() : targetGroup.getMinTargets();
                requiredTargets = Math.max(requiredTargets, groupMinTargets);
            }
        }
        if (requiredTargets <= 0 && !effect.requireSharedCreatureType()) {
            return;
        }
        List<Card> matchingCards = gameData.playerGraveyards.getOrDefault(playerId, List.of()).stream()
                .filter(graveyardCard -> predicateEvaluationService.matchesCardPredicate(
                        graveyardCard, effect.filter(), null, gameData))
                .toList();
        if (matchingCards.size() < requiredTargets) {
            throw new IllegalStateException("The chosen mode requires " + requiredTargets
                    + " matching cards in your graveyard");
        }
        for (CardType requiredType : effect.requiredCardTypes()) {
            if (matchingCards.stream().noneMatch(graveyardCard -> graveyardCard.hasType(requiredType))) {
                throw new IllegalStateException("The chosen mode requires a "
                        + requiredType.name().toLowerCase() + " card in your graveyard");
            }
        }
        if (!effect.requireSharedCreatureType()) {
            return;
        }
        boolean hasSharedPair = matchingCards.stream().anyMatch(first -> matchingCards.stream()
                .anyMatch(second -> !first.getId().equals(second.getId())
                        && gameQueryService.shareCreatureType(gameData, first, second)));
        if (!hasSharedPair) {
            throw new IllegalStateException("The chosen mode requires two creature cards that share a creature type");
        }
    }

    /**
     * Rejects a player handed to a modal mode that only targets permanents.
     * <p>
     * {@code TargetLegalityService} skips its target-type check for modal cards because the card's
     * SPELL slot still holds the raw {@code ChooseOneEffect}, which exposes no target types. Here the
     * chosen mode's effects are already unwrapped, so their {@code targetSpec()}s and any explicit
     * mode target filter answer the question — a mode that admits no player (Far's bounce) must not
     * accept one.
     */
    private static void validateModalTargetKind(GameData gameData, boolean wasModal, Card card,
                                                List<CardEffect> resolvedSpellEffects, UUID targetId) {
        if (!wasModal || targetId == null) {
            return;
        }
        Set<TargetType> allowed = EffectResolution.computeAllowedTargets(
                resolvedSpellEffects, List.of(), false, false);
        if (gameData.playerIds.contains(targetId)
                && !allowed.contains(TargetType.PLAYER)
                && !targetFilterAllowsPlayer(card.getCastTimeTargetFilter())) {
            throw new IllegalStateException("This spell cannot target players");
        }
        boolean targetsSpell = gameData.stack.stream()
                .anyMatch(entry -> entry.isIdentifiedBy(targetId));
        if (targetsSpell
                && !allowed.contains(TargetType.SPELL_ON_STACK)
                && !(card.getCastTimeTargetFilter() instanceof StackEntryPredicateTargetFilter)) {
            throw new IllegalStateException("This mode cannot target a spell on the stack");
        }
    }

    private static boolean targetFilterAllowsPlayer(TargetFilter targetFilter) {
        return targetFilter instanceof AnyTargetPredicateTargetFilter
                || targetFilter instanceof PlayerPredicateTargetFilter;
    }

    /**
     * Applies a chosen mode's own total mana cost to the card being cast, when it declares one.
     * Only single-mode selections carry a cost (split halves and the fuse mode are mutually
     * exclusive choices of one {@code ChooseOneEffect}); ordinary modals leave the cost untouched.
     * A split card's half takes all its characteristics from its oracle half, because only the half
     * being cast exists on the stack (CR 709.3b). The fuse mode keeps the whole card's combined
     * types (CR 702.102b) and pays the mode's total cost.
     */
    private static void applyModeManaCost(Card card, List<Integer> chosenModeIndices,
                                          List<ChooseOneEffect.ChooseOneOption> chosenModes) {
        if (chosenModes.size() != 1) {
            return;
        }
        com.github.laxika.magicalvibes.model.OracleData half =
                splitHalf(card, chosenModeIndices.getFirst(), chosenModes.getFirst());
        if (half != null) {
            card.applySplitHalf(half);
            return;
        }
        if (chosenModes.getFirst().spellType() != null) {
            card.setType(chosenModes.getFirst().spellType());
            card.setAdditionalTypes(Set.of());
        }
        String modeCost = chosenModes.getFirst().manaCost();
        if (modeCost != null) {
            card.setManaCost(modeCost);
            List<com.github.laxika.magicalvibes.model.CardColor> colors = new ArrayList<>();
            if (modeCost.contains("W")) colors.add(com.github.laxika.magicalvibes.model.CardColor.WHITE);
            if (modeCost.contains("U")) colors.add(com.github.laxika.magicalvibes.model.CardColor.BLUE);
            if (modeCost.contains("B")) colors.add(com.github.laxika.magicalvibes.model.CardColor.BLACK);
            if (modeCost.contains("R")) colors.add(com.github.laxika.magicalvibes.model.CardColor.RED);
            if (modeCost.contains("G")) colors.add(com.github.laxika.magicalvibes.model.CardColor.GREEN);
            card.setColors(colors);
            card.setColor(colors.isEmpty() ? null : colors.getFirst());
        }
    }

    /**
     * The oracle half of a split card that a mode casts, or null when the mode is not one half — an
     * ordinary modal, a Room door, or the fuse mode, which follows the halves (CR 709.3).
     */
    private static com.github.laxika.magicalvibes.model.OracleData splitHalf(
            Card card, int modeIndex, ChooseOneEffect.ChooseOneOption option) {
        if (card == null || option.manaCost() == null || card.getSubtypes().contains(CardSubtype.ROOM)) {
            return null;
        }
        List<com.github.laxika.magicalvibes.model.OracleData> halves = card.getSplitHalves();
        return halves.size() >= 2 && modeIndex < halves.size() ? halves.get(modeIndex) : null;
    }

    /**
     * Returns the selected split half's characteristics for casting checks: only the chosen half is
     * evaluated to see if it can be cast (CR 709.3a). Without oracle halves, falls back to the
     * half's name and the mode's own cost.
     */
    private static Card selectedSplitModeCharacteristics(Card card, int modeEncoding) {
        if (card == null || card.getName() == null || !card.getName().contains(" // ")
                || card.getSubtypes().contains(CardSubtype.ROOM)) return card;
        ChooseOneEffect modal = card.getSpellEffects().stream()
                .filter(ChooseOneEffect::isCastersModal).map(ChooseOneEffect.class::cast)
                .findFirst().orElse(null);
        if (modal == null) return card;
        List<Integer> modes = modal.decodeModeIndices(modeEncoding);
        String[] halfNames = card.getName().split(" // ");
        if (modes.size() != 1 || modes.getFirst() >= halfNames.length) return card;
        ChooseOneEffect.ChooseOneOption option = modal.options().get(modes.getFirst());
        if (option.manaCost() == null) return card;
        Card characteristics = card.createRuntimeCopy();
        characteristics.setName(halfNames[modes.getFirst()]);
        applyModeManaCost(characteristics, modes, List.of(option));
        return characteristics;
    }

    /**
     * Characteristics that decide casting timing for the chosen mode. A split card uses its chosen half
     * (CR 709.3a); a modal double-faced card whose single chosen mode declares its own cost or spell type
     * (e.g. the back face of Flamescroll Celebrant, an instant) is timed as that mode. Returns {@code card}
     * itself when the mode doesn't change its timing characteristics, otherwise a runtime copy.
     */
    public static Card selectedModeTimingCharacteristics(Card card, int modeEncoding) {
        Card split = selectedSplitModeCharacteristics(card, modeEncoding);
        if (split != card || !card.isModalDoubleFaced()) {
            return split;
        }
        ChooseOneEffect modal = card.getSpellEffects().stream()
                .filter(ChooseOneEffect::isCastersModal).map(ChooseOneEffect.class::cast)
                .findFirst().orElse(null);
        if (modal == null) {
            return card;
        }
        List<Integer> modes = modal.decodeModeIndices(modeEncoding);
        if (modes.size() != 1 || modes.getFirst() >= modal.options().size()) {
            return card;
        }
        ChooseOneEffect.ChooseOneOption option = modal.options().get(modes.getFirst());
        if (option.manaCost() == null && option.spellType() == null) {
            return card;
        }
        Card characteristics = card.createRuntimeCopy();
        applyModeManaCost(characteristics, modes, List.of(option));
        return characteristics;
    }

    private static String selectedModalManaCost(Card card, List<CardEffect> effects, int modeEncoding) {
        for (CardEffect effect : effects) {
            if (effect instanceof ChooseOneEffect modal && modal.chosenByCaster()) {
                List<Integer> selectedModes = modal.decodeModeIndices(modeEncoding);
                if (selectedModes.size() != 1) {
                    return null;
                }
                ChooseOneEffect.ChooseOneOption option = modal.options().get(selectedModes.getFirst());
                com.github.laxika.magicalvibes.model.OracleData half =
                        splitHalf(card, selectedModes.getFirst(), option);
                return half != null ? half.manaCost() : option.manaCost();
            }
        }
        return null;
    }

    private static String spreeManaSuffix(SpreeAdditionalManaCost spreeCost,
                                          List<CardEffect> effects, int modeEncoding) {
        if (spreeCost == null) {
            return "";
        }
        ChooseOneEffect modal = effects.stream()
                .filter(ChooseOneEffect::isCastersModal)
                .map(ChooseOneEffect.class::cast)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Spree cost has no modal choices"));
        return modal.decodeModeIndices(modeEncoding).stream()
                .map(index -> {
                    if (index < 0 || index >= spreeCost.modeManaCosts().size()) {
                        throw new IllegalStateException("Spree mode has no matching additional cost");
                    }
                    return spreeCost.modeManaCosts().get(index);
                })
                .reduce("", String::concat);
    }

    /**
     * Declares the cast-time target group for a chosen modal mode from its {@code targetFilter}
     * and optional min/max/X-scaled bounds (Profane Command's "up to X target creatures").
     */
    private SpellTarget declareModeTarget(Card card, ChooseOneEffect.ChooseOneOption chosen) {
        if (chosen.xScaledTargets()) {
            if (chosen.minTargets() == chosen.maxTargets() && chosen.minTargets() > 0) {
                return card.targetExactlyX(chosen.targetFilter(), chosen.maxTargets());
            }
            return card.targetX(chosen.targetFilter(), chosen.maxTargets());
        }
        if (chosen.minTargets() != 1 || chosen.maxTargets() != 1) {
            return card.target(chosen.targetFilter(), chosen.minTargets(), chosen.maxTargets());
        }
        return card.target(chosen.targetFilter());
    }

    private static boolean needsFlatModalTargetGroup(List<CardEffect> effects) {
        return effects.stream().anyMatch(effect ->
                effect.targetSpec().admits(TargetPredicate.Kind.PERMANENT)
                        || effect.targetSpec().admits(TargetPredicate.Kind.PLAYER)
                        || EffectResolution.targetsSpellOnStack(effect));
    }

    private StackEntryType cardTypeToStackEntryType(CardType type) {
        return switch (type) {
            case CREATURE -> StackEntryType.CREATURE_SPELL;
            case ENCHANTMENT -> StackEntryType.ENCHANTMENT_SPELL;
            case ARTIFACT -> StackEntryType.ARTIFACT_SPELL;
            case PLANESWALKER -> StackEntryType.PLANESWALKER_SPELL;
            case BATTLE -> StackEntryType.BATTLE_SPELL;
            case SORCERY -> StackEntryType.SORCERY_SPELL;
            case INSTANT -> StackEntryType.INSTANT_SPELL;
            case EMBLEM -> StackEntryType.SORCERY_SPELL;
            default -> throw new IllegalStateException("Unsupported card type: " + type);
        };
    }

    private StackEntryType cardTypeToStackEntryType(Card card) {
        if (!card.getType().isPermanentType()) {
            return card.getAdditionalTypes().stream()
                    .filter(CardType::isPermanentType)
                    .findFirst()
                    .map(this::cardTypeToStackEntryType)
                    .orElseGet(() -> cardTypeToStackEntryType(card.getType()));
        }
        return cardTypeToStackEntryType(card.getType());
    }

    // --- Main methods ---

    /**
     * Resumes {@code cast}, stopped for an opponent's choice of its creature target, with every choice it announced
     * (CR 601.2b, 601.2c): from the hand, the other player's hand (Sen Triplets) or the command zone it was cast
     * from, for the alternative cost it named.
     */
    public void playCardAfterOpponentChosenTarget(GameData gameData, GameData.SpellCastReplay cast, UUID targetId,
                                                  UUID chosenOpponentId) {
        completeCastAfterCostSacrificeAnswers(gameData,
                cast.withTargets(targetId, List.of()).withOpponentChosenTargetPlayerId(chosenOpponentId));
        if (gameData.pendingDeathReplacementChoiceReplay instanceof GameData.SpellCastReplay replay
                && cast.castCardId().equals(replay.castCardId())) {
            gameData.pendingDeathReplacementChoiceReplay =
                    replay.withOpponentChosenTargetPlayerId(chosenOpponentId);
        }
    }

    private static void stampOpponentChosenTargetPlayer(GameData gameData, Card card, UUID chosenOpponentId) {
        gameData.stack.stream()
                .filter(entry -> entry.isIdentifiedBy(card.getId()))
                .findFirst()
                .ifPresent(entry -> entry.setOpponentChosenTargetPlayerId(chosenOpponentId));
    }

    /**
     * Resumes {@code cast}, stopped for opponents' choices of its marked targets, with every choice it announced
     * (CR 601.2b, 601.2c): from the hand, the other player's hand (Sen Triplets) or the command zone it was cast
     * from, for the alternative cost it named.
     */
    public void playCardAfterOpponentChosenTargets(GameData gameData, GameData.SpellCastReplay cast,
                                                   List<UUID> targetIds) {
        completeCastAfterCostSacrificeAnswers(gameData, cast.withTargets(null, List.copyOf(targetIds)));
    }

    private boolean isOpponentChosenTargetSpell(Card card) {
        return card.getSpellEffects().stream()
                .filter(GainControlOfTargetEffect.class::isInstance)
                .map(GainControlOfTargetEffect.class::cast)
                .anyMatch(GainControlOfTargetEffect::opponentChoosesTarget);
    }

    private boolean beginOpponentChosenSpellTargetsIfNeeded(
            GameData gameData, Player player, Integer xValue, UUID targetId,
            List<UUID> targetIds, Card attempted, Supplier<GameData.SpellCastReplay> cast) {
        if (attempted == null || targetId != null
                || attempted.getOpponentChosenSpellTargetIndices().isEmpty()
                || targetIds == null) {
            return false;
        }

        List<Integer> opponentTargetIndices = attempted.getOpponentChosenSpellTargetIndices();
        int targetPositionCount = attempted.getMultiTargetFilters().size();
        int casterTargetCount = targetPositionCount - opponentTargetIndices.size();
        if (targetIds.size() != casterTargetCount) {
            return false;
        }

        Map<Integer, UUID> selectedTargets = new HashMap<>();
        int casterTargetIndex = 0;
        for (int positionIndex = 0; positionIndex < targetPositionCount; positionIndex++) {
            if (opponentTargetIndices.contains(positionIndex)) {
                continue;
            }
            int groupIndex = targetGroupIndexForPosition(attempted, positionIndex);
            UUID targetIdAtPosition = targetIds.get(casterTargetIndex++);
            targetLegalityService.validateSpellTargetGroup(
                    gameData, attempted, groupIndex, List.of(targetIdAtPosition),
                    player.getId(), xValue != null ? xValue : 0, false);
            selectedTargets.put(positionIndex, targetIdAtPosition);
        }

        beginOpponentChosenSpellTargetChoice(gameData, player, xValue, attempted, cast.get(), selectedTargets, 0);
        return true;
    }

    private void beginOpponentChosenSpellTargetChoice(GameData gameData, Player player, Integer xValue, Card card,
                                                      GameData.SpellCastReplay cast,
                                                      Map<Integer, UUID> selectedTargets,
                                                      int nextTargetIndex) {
        int targetPosition = card.getOpponentChosenSpellTargetIndices().get(nextTargetIndex);
        int groupIndex = targetGroupIndexForPosition(card, targetPosition);
        List<UUID> validOpponentIds = targetLegalityService.computeValidOpponentChosenTargetGroupPlayers(
                gameData, card, player.getId(), groupIndex, xValue != null ? xValue : 0, false);
        if (validOpponentIds.isEmpty()) {
            throw new IllegalStateException("No legal opponent can choose a target");
        }
        gameData.interaction.setPermanentChoiceContext(new PermanentChoiceContext.OpponentChosenSpellTargets(
                card, cast, selectedTargets, nextTargetIndex, null));
        playerInputService.beginPermanentChoice(gameData, player.getId(), validOpponentIds,
                "Choose an opponent to choose a target for " + card.getName() + ".");
    }

    private boolean hasRequiredSpellOnStackTargetGroup(Card card, List<CardEffect> targetingSpellEffects) {
        return card.getSpellTargetGroups().stream()
                .filter(group -> group.getMinTargets() > 0)
                .anyMatch(group -> targetingSpellEffects.stream()
                        .filter(effect -> card.getEffectTargetIndex(effect) == group.getIndex())
                        .anyMatch(EffectResolution::targetsSpellOnStack));
    }

    private int targetGroupIndexForPosition(Card card, int positionIndex) {
        int positionOffset = 0;
        for (TargetGroup target : card.getTargetGroups()) {
            int targetCount = target.getMaxTargets();
            if (positionIndex < positionOffset + targetCount) {
                return target.getIndex();
            }
            positionOffset += targetCount;
        }
        throw new IllegalArgumentException("Unknown spell target position");
    }

    private boolean beginOpponentChosenTargetChoiceIfNeeded(
            GameData gameData, Player player, Integer xValue, UUID targetId,
            Card attempted, Supplier<GameData.SpellCastReplay> cast) {
        if (attempted == null || targetId == null || !gameData.playerIds.contains(targetId)
                || !isOpponentChosenTargetSpell(attempted)) {
            return false;
        }
        beginOpponentChosenTargetChoice(gameData, player, xValue, attempted, cast.get());
        return true;
    }

    private void beginOpponentChosenTargetChoice(GameData gameData, Player player, Integer xValue, Card card,
                                                 GameData.SpellCastReplay cast) {
        int announcedXValue = xValue != null ? xValue : 0;
        List<UUID> validOpponentIds = targetLegalityService.computeValidOpponentChosenTargetPlayers(
                gameData, card, player.getId(), announcedXValue, false);
        if (validOpponentIds.isEmpty()) {
            throw new IllegalStateException("No legal opponent can choose a target");
        }
        gameData.interaction.setPermanentChoiceContext(
                new PermanentChoiceContext.OpponentChosenSpellTarget(card, cast, null));
        playerInputService.beginPermanentChoice(gameData, player.getId(), validOpponentIds,
                "Choose an opponent to choose a creature for " + card.getName() + ".");
    }

    /**
     * Casts {@code request}'s card from hand, the command zone or a graveyard it is cast from (CR 601.2a), with every
     * cost and choice the request announces (CR 601.2b): as an adventurer card's Adventure when it names
     * {@link CastRequest#adventure()} (CR 716.3). A request forced onto an alternative cost that names none casts an
     * adventurer card as its Adventure too, as a cast request names that cast that way, and an Omen card as its Omen
     * or plots it; one that already names the Adventure pays an alternative cost of the Adventure's instead (CR 118.9).
     * A spell whose targets opponents choose stops for their choices first (CR 601.2c). A request naming its own way of
     * casting ({@link CastRequest#namedWay()}) is cast only that way, through neither of those routes.
     */
    public void playCard(GameData gameData, Player player, CastRequest request) {
        int cardIndex = request.cardIndex();
        List<Card> hand = gameData.castingSourceCards(player.getId());
        Card attempted = hand != null && cardIndex >= 0 && cardIndex < hand.size()
                ? hand.get(cardIndex) : null;
        if (!request.namedWay() && beginsAnotherRoute(gameData, player, request, hand, attempted)) {
            return;
        }
        try {
            playCardInternal(gameData, player, request);
        } catch (IllegalArgumentException | IllegalStateException e) {
            restoreAttemptedCardAfterFailedCast(gameData, hand, attempted, cardIndex);
            throw e;
        }
    }

    /**
     * Takes {@code request} down the route of {@link #playCard(GameData, Player, CastRequest)} other than its plain
     * cast, when it has one: a forced alternative cost naming none casts an adventurer card as its Adventure
     * (CR 716.3) or an Omen card as its Omen, or plots it; a spell whose targets opponents choose stops for their
     * choices first (CR 601.2c). Returns whether it took one; {@code false} leaves the plain cast to the caller.
     */
    private boolean beginsAnotherRoute(GameData gameData, Player player, CastRequest request, List<Card> hand,
                                       Card attempted) {
        int cardIndex = request.cardIndex();
        if (request.forceAlternateCost() && !request.adventure() && gameData.castSourceOf(player.getId()) == null
                && castsAnotherFaceOrPlots(gameData, player.getId(), attempted)) {
            if (hasAdventureToCast(gameData, player.getId(), attempted)) {
                CastRequest asAdventure = request.toBuilder().forceAlternateCost(false).adventure(true).build();
                playCard(gameData, player, asAdventure.isOpen(com.github.laxika.magicalvibes.model.CastStep.FACE)
                        ? asAdventure.answering(com.github.laxika.magicalvibes.model.CastStep.FACE) : asAdventure);
                return true;
            }
            if (!request.openSteps().isEmpty()) {
                throw new IllegalArgumentException("An Omen cast or a plot can't be begun step by step");
            }
            castOmenOrPlot(gameData, player, cardIndex, request.xValue(), request.targetId(), request.targetIds(),
                    hand, attempted);
            return true;
        }
        Supplier<GameData.SpellCastReplay> cast = () -> announcedCast(gameData, player, request, attempted);
        // An Adventure's targets are the Adventure's alone (CR 716.3a): the announced one's, a granted one included.
        Card adventurerCard = adventurerCard(gameData, player.getId(), request, attempted);
        Card castFace = adventurerCard != null && adventurerCard.getBackFaceCard() != null
                ? adventurerCard.getBackFaceCard() : attempted;
        return beginOpponentChosenSpellTargetsIfNeeded(gameData, player, request.xValue(), request.targetId(),
                request.targetIds(), castFace, cast)
                || beginOpponentChosenTargetChoiceIfNeeded(gameData, player, request.xValue(), request.targetId(),
                castFace, cast);
    }

    /**
     * A request casting the hand card at {@code cardIndex} of {@code playerId}'s hand with splice (CR 702.47a), made
     * only that way ({@link CastRequest#namedWay()}): it reveals the hand cards at {@code spliceHandCardIndices} and
     * pays their splice costs with {@code spliceCostPermanentIds}, in the order those costs take them, each named under
     * the {@code SPLICE} part of the host's costs that does what its cost does ({@link CastCosts#splicePayments}).
     * The caller adds the cast's X, targets and damage assignments.
     */
    public CastRequest.Builder spliceCastRequest(GameData gameData, UUID playerId, int cardIndex,
                                                 List<Integer> spliceHandCardIndices,
                                                 List<UUID> spliceCostPermanentIds) {
        CastRequest.Builder request = CastRequest.forCard(cardIndex).namedWay(true)
                .pay(CostPayment.handCards(CastCosts.SPLICE_REVEAL, spliceHandCardIndices));
        List<Card> hand = gameData.playerHands.getOrDefault(playerId, List.of());
        Card host = cardIndex >= 0 && cardIndex < hand.size() ? hand.get(cardIndex) : null;
        if (host != null && spliceHandCardIndices != null) {
            List<SpliceEffect> spliced = spliceHandCardIndices.stream()
                    .filter(index -> index != null && index >= 0 && index < hand.size())
                    .map(index -> findMatchingSpliceEffect(hand.get(index), host))
                    .filter(Objects::nonNull).toList();
            CastCosts.splicePayments(castCosts.imposedAndKeywordCosts(gameData, playerId, host, Zone.HAND),
                    spliced, spliceCostPermanentIds).forEach(request::pay);
        }
        return request;
    }

    /**
     * Plots the card at {@code cardIndex} of {@code player}'s hand, which has plot: exiles it for its plot cost, a
     * special action taken any time its owner has priority during their own main phase while the stack is empty
     * (CR 116.2k, 702.170a).
     */
    public void plotCard(GameData gameData, Player player, int cardIndex) {
        UUID playerId = player.getId();
        if (gameData.castSourceOf(playerId) != null || playerId.equals(gameData.commandCastPlayerId)
                || gameData.isForeignHandPlay(playerId)) {
            throw new IllegalStateException("Plot is only available from your own hand");
        }
        List<Card> hand = gameData.playerHands.get(playerId);
        if (hand == null || cardIndex < 0 || cardIndex >= hand.size()) {
            throw new IllegalArgumentException("Invalid card index");
        }
        if (!hand.get(cardIndex).getKeywords().contains(Keyword.PLOT)) {
            throw new IllegalStateException("Card does not have plot");
        }
        plotCardFromHand(gameData, player, cardIndex, null, List.of());
    }

    /**
     * Whether a cast forced onto an alternative cost casts the hand card {@code attempted} as its Adventure
     * ({@link #hasAdventureToCast}) or its Omen, or plots it: a cast request names those the way it forces an
     * alternative cost. An alternative cost the cast names ({@link GameData#announcedAlternativeCostId}) and a warp
     * cost are paid by the card itself, as only one alternative cost or alternative method of casting applies to a
     * spell (CR 601.2b, 118.9a).
     */
    private boolean castsAnotherFaceOrPlots(GameData gameData, UUID playerId, Card attempted) {
        if (attempted == null || gameData.announcedAlternativeCostId != null
                || attempted.getKeywords().contains(Keyword.WARP)
                || gameData.hasGrantedCardAbility(attempted.getId(), GrantedCardAbilityEffect.Ability.WARP)) {
            return false;
        }
        return hasAdventureToCast(gameData, playerId, attempted)
                || attempted.getCastingOption(OmenCast.class).isPresent()
                || attempted.getKeywords().contains(Keyword.PLOT);
    }

    /**
     * Whether {@code playerId} may cast {@code attempted} as an Adventure: its own, or one a static effect grants it
     * while it is in their hand (Starting Town NPC).
     */
    private boolean hasAdventureToCast(GameData gameData, UUID playerId, Card attempted) {
        return HandCastCardCharacteristicsService.effectiveCardIfInHand(gameData, playerId, attempted,
                gameQueryService).getCastingOption(AdventureCast.class).isPresent();
    }

    private void castOmenOrPlot(GameData gameData, Player player, int cardIndex, Integer xValue, UUID targetId,
                                List<UUID> targetIds, List<Card> hand, Card attempted) {
        try {
            if (attempted.getCastingOption(OmenCast.class).isPresent()) {
                playOmenCard(gameData, player, cardIndex, xValue, targetId, targetIds);
                return;
            }
            if (player.getId().equals(gameData.commandCastPlayerId) || gameData.isForeignHandPlay(player.getId())) {
                throw new IllegalStateException("Plot is only available from your own hand");
            }
            plotCardFromHand(gameData, player, cardIndex, targetId, targetIds);
        } catch (IllegalArgumentException | IllegalStateException e) {
            restoreAttemptedCardAfterFailedCast(gameData, hand, attempted, cardIndex);
            throw e;
        }
    }

    /**
     * Plots again the card {@link #plotCardFromHand} stopped before paying its plot cost (a special action,
     * CR 116.2k), once every death replacement asked about the Lich's Duel Mastery its Phyrexian mana paid with life
     * would sacrifice is chosen, while the card is still in its owner's hand.
     */
    public void plotAfterLifeCostAnswers(GameData gameData, GameData.PlotReplay replay) {
        List<Card> hand = gameData.playerHands.getOrDefault(replay.player().getId(), List.of());
        for (int i = 0; i < hand.size(); i++) {
            if (hand.get(i).getId().equals(replay.cardId())) {
                plotCardFromHand(gameData, replay.player(), i, null, null);
                return;
            }
        }
        throw new IllegalStateException("The card to plot left its owner's hand");
    }

    private void plotCardFromHand(GameData gameData, Player player, int cardIndex,
                                  UUID targetId, List<UUID> targetIds) {
        if (gameData.status != GameStatus.RUNNING) {
            throw new IllegalStateException("Game is not running");
        }
        UUID playerId = player.getId();
        List<Card> hand = gameData.playerHands.get(playerId);
        if (hand == null || cardIndex < 0 || cardIndex >= hand.size()) {
            throw new IllegalArgumentException("Invalid card index");
        }
        if (!playerId.equals(gameData.activePlayerId)
                || (gameData.currentStep != TurnStep.PRECOMBAT_MAIN
                && gameData.currentStep != TurnStep.POSTCOMBAT_MAIN)
                || !gameData.stack.isEmpty()) {
            throw new IllegalStateException("A card can be plotted only at sorcery speed");
        }
        if (targetId != null || (targetIds != null && !targetIds.isEmpty())) {
            throw new IllegalStateException("Plotting a card does not use targets");
        }

        Card card = hand.get(cardIndex);
        AlternateHandCast plotOption = card.getCastingOption(AlternateHandCast.class)
                .orElseThrow(() -> new IllegalStateException("Plot cost is unavailable"));
        if (plotOption.costs().stream().anyMatch(cost -> !(cost instanceof ManaCastingCost))) {
            throw new IllegalStateException("Unsupported non-mana plot cost");
        }
        ManaCost plotCost = plotOption.getCost(ManaCastingCost.class)
                .map(cost -> new ManaCost(cost.manaCost()))
                .orElseGet(() -> new ManaCost("{0}"));
        plotCost = castingCostService.applyManaCostPaymentAlternatives(gameData, playerId, plotCost);
        int modifier = castingCostService.getPlotCostModifier(gameData, playerId, card);
        ManaPool pool = gameData.playerManaPools.get(playerId);
        if (pool == null) {
            throw new NotEnoughManaException("Not enough mana to pay plot cost");
        }
        // Plotting is a special action (CR 116.2k).
        ManaSpendContext context = paymentContext(gameData, playerId, new ManaPaidFor.SpecialAction());
        if (!plotCost.canPay(pool, context, modifier)) {
            throw new NotEnoughManaException("Not enough mana to pay plot cost");
        }
        if (plotCost.hasPhyrexianMana() && plotCost.payPhyrexianManaAuto(new ManaPool(pool), context, modifier) > 0
                && askCostSacrificesFirst(gameData, player,
                withLifePaymentSacrifice(gameData, player, Set.of(), 1))) {
            gameData.pendingDeathReplacementChoiceReplay = new GameData.PlotReplay(player, card.getId());
            mutationCoordinator.invalidateAllPlayerViews(gameData);
            return;
        }
        payManaCostWithPhyrexianAlternatives(gameData, playerId, plotCost, pool, context, modifier);

        hand.remove(cardIndex);
        markCardPlotted(gameData, playerId, card);
        gameLogService.append(gameData, GameLog.textCardText(player.getUsername() + " plots ", card, "."));
        mutationCoordinator.invalidateAllPlayerViews(gameData);
    }

    private void markCardPlotted(GameData gameData, UUID playerId, Card card) {
        gameData.addToExile(playerId, card);
        gameData.plottedCardIds.add(card.getId());
        gameData.grantExilePlayPermission(card.getId(), playerId, Duration.PERMANENT);
        gameData.setExilePlayWithoutPayingManaCost(card.getId(), true);
        ActionEvents.plotted(gameData, playerId, card);
        // Plotting is a special action, not a resolution: the plotted card's "when this card becomes plotted"
        // target choice begins here (Longhorn Sharpshooter).
        triggeredAbilityQueueService.beginStackDoorChoices(gameData);
    }

    /**
     * Word of Command makes the controlled player cast the chosen card during its resolution, which
     * ignores the usual timing restrictions of that card (CR 608.2g).
     */
    private boolean isCastDuringWordOfCommandResolution(GameData gameData, UUID playerId, Card card) {
        return gameData.wordOfCommandCastingCard
                && playerId.equals(gameData.wordOfCommandControlledPlayerId)
                && gameData.wordOfCommandCardId != null
                && gameData.wordOfCommandCardId.equals(card.getId());
    }

    /**
     * "The next time you cast an instant or sorcery spell from your hand this turn" binds to the
     * first such cast, so the spell is marked here and returns to hand as it resolves.
     */
    private void bindPendingInstantSorceryReturnToHand(GameData gameData, UUID playerId, StackEntry entry) {
        // Every activation made so far applies to this same spell; none of them carries over.
        if (gameData.bindNextInstantSorceryCastFromHandToHand(playerId)) {
            entry.setReturnToHandAfterResolving(true);
        }
    }

    /**
     * Casts the Omen of the card at {@code cardIndex} of the hand or command zone the player casts from. Whether it may
     * be cast at all is {@link CastLegality#check}'s, as for every other cast (prohibitions, the hand's restrictions,
     * timing); its targets are judged as declared and its cost by paying it, so an unaffordable Omen fails with the
     * payment's own message and leaves the card where it was.
     */
    private void playOmenCard(GameData gameData, Player player, int cardIndex, Integer xValue,
                              UUID targetId, List<UUID> targetIds) {
        if (gameData.status != GameStatus.RUNNING) {
            throw new IllegalStateException("Game is not running");
        }
        UUID playerId = player.getId();
        List<Card> hand = gameData.castingSourceCards(playerId);
        if (hand == null || cardIndex < 0 || cardIndex >= hand.size()) {
            throw new IllegalArgumentException("Invalid card index");
        }

        Card physicalCard = hand.get(cardIndex);
        Card omenCard = physicalCard.getBackFaceCard();
        if (omenCard == null || (!omenCard.hasType(CardType.SORCERY) && !omenCard.hasType(CardType.INSTANT))) {
            throw new IllegalStateException("Card does not have a castable alternate face");
        }
        int effectiveXValue = xValue != null ? xValue : 0;
        effectiveXValue = resolveCastTimeXValue(gameData, omenCard, playerId, effectiveXValue);
        boolean commandCast = playerId.equals(gameData.commandCastPlayerId);
        castLegality.check(gameData, new CastCandidate(playerId, omenCard, commandCast ? Zone.COMMAND : Zone.HAND,
                commandCast ? playerId : handOwnerOf(gameData, playerId)), effectiveXValue);
        validateXValueCap(gameData, omenCard, playerId, effectiveXValue);
        if (gameData.manaCostOf(omenCard) != null && gameData.manaCostOf(omenCard).hasX()
                && effectiveXValue < 0) {
            throw new IllegalStateException("X value cannot be negative");
        }

        List<UUID> declaredTargetIds = targetIds != null ? targetIds : List.of();
        if (targetId != null) {
            if (EffectResolution.needsSpellTarget(omenCard.getCastingCostsAndSpellEffects())) {
                targetLegalityService.validateSpellTargetOnStack(
                        gameData, targetId, omenCard.getTargetFilter(), playerId, effectiveXValue);
            } else {
                targetLegalityService.validateSpellTargeting(
                        gameData, omenCard, targetId, null, playerId, true, effectiveXValue);
            }
        }
        if (!declaredTargetIds.isEmpty()) {
            if (declaredTargetIds.size() > Math.max(1, omenCard.getMaxTargets())) {
                throw new IllegalStateException("Too many targets");
            }
            for (UUID declaredTargetId : declaredTargetIds) {
                if (EffectResolution.needsSpellTarget(omenCard.getCastingCostsAndSpellEffects())) {
                    targetLegalityService.validateSpellTargetOnStack(
                            gameData, declaredTargetId, omenCard.getTargetFilter(), playerId, effectiveXValue);
                } else {
                    targetLegalityService.validateSpellTargeting(
                            gameData, omenCard, declaredTargetId, null, playerId, true, effectiveXValue);
                }
            }
        }
        List<CardEffect> effects = omenCard.getCastingCostsAndSpellEffects();
        if (targetId == null && declaredTargetIds.isEmpty()
                && omenCard.getMinTargets() > 0) {
            throw new IllegalStateException("Spell requires a target");
        }

        paySpellManaCost(gameData, playerId, omenCard, effectiveXValue, List.of());
        int manaSpent = gameData.getSpellCastManaSpent(omenCard.getId());
        gameData.clearSpellCastManaSpent(omenCard.getId());
        gameData.addSpellCastManaSpent(physicalCard.getId(), manaSpent);
        hand.remove(cardIndex);

        StackEntryType entryType = omenCard.hasType(CardType.INSTANT)
                ? StackEntryType.INSTANT_SPELL : StackEntryType.SORCERY_SPELL;
        Zone omenTargetZone = EffectResolution.needsSpellTarget(effects) ? Zone.STACK : null;
        StackEntry entry;
        if (!declaredTargetIds.isEmpty()) {
            entry = new StackEntry(entryType, physicalCard, playerId, omenCard.getName(), effects,
                    effectiveXValue, null, null, Map.of(), omenTargetZone, List.of(), declaredTargetIds);
        } else if (targetId != null) {
            entry = new StackEntry(entryType, physicalCard, playerId, omenCard.getName(), effects,
                    effectiveXValue, targetId, null, Map.of(), omenTargetZone, List.of(), List.of());
        } else {
            entry = new StackEntry(entryType, physicalCard, playerId, omenCard.getName(), effects, effectiveXValue);
        }
        entry.setCastWithOmen(true);
        entry.setSourceZone(gameData.castingSourceZone(playerId));
        gameData.stack.add(entry);
        finishSpellCast(gameData, playerId, physicalCard);
    }

    /**
     * Pays a cost whose Phyrexian symbols have already been selected by a cost replacement, for the payment
     * {@code context} describes.
     */
    public void payManaCostWithPhyrexianAlternatives(GameData gameData, UUID playerId, ManaCost cost,
                                                     ManaPool pool, ManaSpendContext context, int xValue) {
        int phyrexianLifeCost = cost.hasPhyrexianMana()
                ? cost.payPhyrexianManaAuto(pool, context, xValue) : 0;
        cost.pay(pool, context, xValue);
        if (phyrexianLifeCost > 0) {
            lifeSupport.applyLifePayment(gameData, playerId, phyrexianLifeCost, "Phyrexian mana");
        }
    }

    public void playCardWithMorph(GameData gameData, Player player, int cardIndex, Integer xValue,
                                  UUID targetId, Map<UUID, Integer> damageAssignments, List<UUID> targetIds) {
        List<Card> hand = gameData.castingSourceCards(player.getId());
        if (hand == null || cardIndex < 0 || cardIndex >= hand.size() || hand.get(cardIndex).getMorphCost() == null) {
            throw new IllegalStateException("Card does not have morph");
        }
        playCard(gameData, player, CastRequest.forCard(cardIndex).xValue(xValue).targetId(targetId)
                .damageAssignments(damageAssignments).targetIds(targetIds).forceAlternateCost(true).build());
    }

    /**
     * Casts the card of the face-down spellmorph permanent {@code permanent} from the battlefield for its mana cost,
     * with X {@code xValue} and {@code targetId} or {@code targetIds}, through the hand's cast pipeline from the
     * battlefield ({@link CastSource.Battlefield}). The permanent leaves the battlefield as the cast completes; a cast
     * that fails leaves it there, face down.
     */
    public void playCardWithSpellmorph(GameData gameData, Player player, Permanent permanent,
                                       Integer xValue, UUID targetId, List<UUID> targetIds) {
        if (permanent == null || !permanent.isFaceDown()) {
            throw new IllegalStateException("Permanent is not face down");
        }
        Card card = permanent.getCard();
        if (!card.isSpellmorph() || (!card.hasType(CardType.INSTANT) && !card.hasType(CardType.SORCERY))) {
            throw new IllegalStateException("Card does not have spellmorph");
        }
        UUID playerId = player.getId();
        if (gameData.castSourcePlayerId != null || playerId.equals(gameData.commandCastPlayerId)
                || gameData.foreignHandPlayPlayerId != null) {
            throw new IllegalStateException("Already playing a card from another zone");
        }
        CastRequest request = CastRequest.forCard(card.getId()).xValue(xValue == null ? 0 : xValue)
                .targetId(targetId).targetIds(targetIds == null ? List.of() : targetIds).build();
        castFromSource(gameData, playerId, new CastSource.Battlefield(permanent.getId()),
                () -> playCard(gameData, player, sourceHandRequest(request)));
    }

    /** Casts a creature card from hand as a face-down 2/2 without paying its mana cost. */
    public void castCreatureFromHandFaceDown(GameData gameData, Player player, Card card) {
        UUID playerId = player.getId();
        List<Card> hand = gameData.playerHands.get(playerId);
        if (hand == null) {
            return;
        }
        int cardIndex = -1;
        for (int i = 0; i < hand.size(); i++) {
            if (hand.get(i).getId().equals(card.getId())) {
                cardIndex = i;
                break;
            }
        }
        if (cardIndex < 0 || !card.hasType(CardType.CREATURE)) {
            return;
        }

        int costIncrease = castingCostService.getCastCostModifierForFaceDownSpell(gameData, playerId, card);
        if (costIncrease > 0) {
            ManaPool pool = gameData.playerManaPools.get(playerId);
            ManaCost increaseCost = new ManaCost("{0}");
            ManaSpendContext context = spellContext(gameData, playerId, ManaSpendRules.faceDownSpell(card));
            if (!increaseCost.canPay(pool, context, 0, costIncrease)) {
                // The card stays hidden in the hand (CR 400.2).
                gameLogService.append(gameData, GameLog.text("A card in " + player.getUsername()
                        + "'s hand can't be cast face down: its cost increase can't be paid."));
                return;
            }
            increaseCost.pay(pool, context, 0, costIncrease);
            // CR 708.4: the taxes paid are those on the face-down spell's characteristics.
            notifyTaxPayment(gameData, playerId, CastingPermissionService.faceDownSpellCharacteristics(card), 0,
                    Zone.HAND, false, false);
        }

        hand.remove(cardIndex);
        StackEntry entry = new StackEntry(
                StackEntryType.CREATURE_SPELL, card, playerId, card.getName(), List.of(), 0);
        entry.setCastFaceDown(true);
        entry.setFaceDownTurnsFaceUpOnDamageOrTap(true);
        entry.setAlternateCost(true);
        entry.setSourceZone(Zone.HAND);
        gameData.stack.add(entry);
        finishSpellCast(gameData, playerId, card);
    }

    /** Validates the permanent choices for a morph face-up return cost before any cost is paid. */
    public void validateMorphAdditionalCost(GameData gameData, Player player, ReturnPermanentsCost cost,
                                             List<UUID> permanentIds) {
        List<UUID> ids = permanentIds != null ? permanentIds : List.of();
        if (ids.size() != cost.count()) {
            throw new IllegalStateException("Must return exactly " + cost.count() + " permanents");
        }
        Set<UUID> uniqueIds = new HashSet<>();
        List<Permanent> battlefield = gameData.playerBattlefields.get(player.getId());
        for (UUID permanentId : ids) {
            if (!uniqueIds.add(permanentId)) {
                throw new IllegalStateException("Each permanent may be chosen only once");
            }
            Permanent toReturn = battlefield == null ? null : battlefield.stream()
                    .filter(permanent -> permanent.getId().equals(permanentId))
                    .findFirst()
                    .orElse(null);
            if (toReturn == null) {
                throw new IllegalStateException("Return target not found on your battlefield");
            }
            if (!predicateEvaluationService.matchesPermanentPredicate(gameData, toReturn, cost.filter())) {
                throw new IllegalStateException("Return target does not match the required filter");
            }
        }
    }

    /** Returns the already-validated permanents for a morph face-up cost together. */
    public void payMorphAdditionalCost(GameData gameData, Player player, Card card, ReturnPermanentsCost cost,
                                        List<UUID> permanentIds) {
        returnForCastingCost(gameData, player, card, permanentIds);
    }


    /** Validates the permanent choices for a morph face-up sacrifice cost before any cost is paid. */
    public void validateMorphSacrificeCost(GameData gameData, Player player, UUID sourcePermanentId,
                                           SacrificePermanentsCost cost, List<UUID> permanentIds) {
        List<UUID> ids = permanentIds != null ? permanentIds : List.of();
        if (ids.size() != cost.count()) {
            throw new IllegalStateException("Must sacrifice exactly " + cost.count() + " permanents");
        }
        Set<UUID> uniqueIds = new HashSet<>();
        List<Permanent> battlefield = gameData.playerBattlefields.get(player.getId());
        for (UUID permanentId : ids) {
            if (!uniqueIds.add(permanentId)) {
                throw new IllegalStateException("Each permanent may be chosen only once");
            }
            Permanent toSacrifice = battlefield == null ? null : battlefield.stream()
                    .filter(permanent -> permanent.getId().equals(permanentId))
                    .findFirst()
                    .orElse(null);
            if (toSacrifice == null) {
                throw new IllegalStateException("Sacrifice target not found on your battlefield");
            }
            if (!predicateEvaluationService.matchesPermanentPredicate(
                    toSacrifice, cost.filter(), FilterContext.of(gameData).withSourcePermanentId(sourcePermanentId))) {
                throw new IllegalStateException("Sacrifice target does not match the required filter");
            }
        }
    }

    /** Pays the already-validated permanents for a morph face-up sacrifice cost. */
    public void payMorphSacrificeCost(GameData gameData, Player player, UUID sourcePermanentId, Card card,
                                      SacrificePermanentsCost cost, List<UUID> permanentIds) {
        sacrificeChosenForSpell(gameData, player, card, permanentIds, "a matching permanent",
                permanent -> predicateEvaluationService.matchesPermanentPredicate(
                        permanent, cost.filter(),
                        FilterContext.of(gameData).withSourcePermanentId(sourcePermanentId)));
    }

    /** Validates the discard component of a morph face-up cost before any cost is paid. */
    public void validateMorphDiscardCost(GameData gameData, Player player, Card card,
                                         DiscardCardTypeCost cost, Integer discardHandCardIndex) {
        additionalSpellCostService.validateDiscardCost(
                gameData, player, card, cost, discardHandCardIndex, -1);
    }

    /** Pays the already-validated discard component of a morph face-up cost. */
    public void payMorphDiscardCost(GameData gameData, Player player, Card card,
                                    DiscardCardTypeCost cost, Integer discardHandCardIndex) {
        int effectiveIndex = additionalSpellCostService.validateDiscardCost(
                gameData, player, card, cost, discardHandCardIndex, -1);
        handCardPaymentSupport.discard(CostContext.spellCast(gameData, player, card),
                List.of(gameData.playerHands.get(player.getId()).get(effectiveIndex)),
                line -> line.text(" to turn ").card(card).text(" face up."));
    }

    /**
     * Validates the life component of a morph face-up cost before any cost is paid: a player who can't lose life can't
     * pay life (CR 119.8). Turning a permanent face up is a special action, not a spell or an ability, so the "can't pay
     * life to cast spells or activate abilities" prohibitions don't apply.
     */
    public void validateMorphLifeCost(GameData gameData, Player player, LifeCastingCost cost) {
        UUID playerId = player.getId();
        if (!gameQueryService.canPlayerLoseLife(gameData, playerId)) {
            throw new IllegalStateException("Cannot pay life to turn the permanent face up");
        }
        if (gameData.getLife(playerId) < cost.amount()) {
            throw new IllegalStateException("Not enough life to turn the permanent face up");
        }
    }

    /** Pays the already-validated life component of a morph face-up cost. */
    public void payMorphLifeCost(GameData gameData, Player player, Card card, LifeCastingCost cost) {
        lifeSupport.applyLifePayment(gameData, player.getId(), cost.amount(), card.getName());
    }

    /**
     * A request casting the hand card at {@code cardIndex} of {@code playerId}'s hand paying its conspire costs
     * (CR 702.78a), made only that way ({@link CastRequest#namedWay()}): {@code conspireCreatureIds} name the creatures
     * tapped in pairs, one pair per instance in the order of the card's {@code CONSPIRE} parts, any creatures past the
     * last instance's pair named for that instance, for the cast to refuse. The caller adds the cast's X, targets and
     * damage assignments.
     */
    public CastRequest.Builder conspireCastRequest(GameData gameData, UUID playerId, int cardIndex,
                                                   List<UUID> conspireCreatureIds) {
        CastRequest.Builder request = CastRequest.forCard(cardIndex).namedWay(true);
        List<UUID> creatures = conspireCreatureIds == null ? List.of() : conspireCreatureIds;
        List<Card> hand = gameData.playerHands.getOrDefault(playerId, List.of());
        long instances = cardIndex >= 0 && cardIndex < hand.size()
                ? castCosts.imposedAndKeywordCosts(gameData, playerId, hand.get(cardIndex), Zone.HAND).stream()
                .filter(part -> part.key().group() == CostKey.Group.CONSPIRE).count() : 0;
        int lastInstance = (int) Math.max(0, instances - 1);
        for (int instance = 0; 2 * instance < creatures.size() && instance <= lastInstance; instance++) {
            int end = instance == lastInstance ? creatures.size() : Math.min(creatures.size(), 2 * instance + 2);
            request.pay(CostPayment.permanents(CostKey.of(CostKey.Group.CONSPIRE, instance),
                    creatures.subList(2 * instance, end)));
        }
        return request;
    }

    private static void restoreAttemptedCardAfterFailedCast(GameData gameData, List<Card> hand,
                                                             Card attempted, int cardIndex) {
        if (attempted == null || hand == null || gameData.stack.stream()
                .anyMatch(entry -> attempted.getId().equals(entry.getCard().getId()))) {
            return;
        }
        for (int i = 0; i < hand.size(); i++) {
            if (attempted.getId().equals(hand.get(i).getId())) {
                hand.set(i, attempted);
                return;
            }
        }
        gameData.pendingCommandCasts.remove(attempted.getId());
        UUID previousMove = gameData.completingCommanderZoneMove;
        gameData.completingCommanderZoneMove = attempted.getId();
        try { hand.add(Math.min(cardIndex, hand.size()), attempted); }
        finally { gameData.completingCommanderZoneMove = previousMove; }
    }

    /**
     * Casts a card, or stops the cast before any cost is paid when a permanent it sacrifices as a cost needs its
     * CR 616.1 death replacement chosen first ({@link #askCastCostSacrificesFirst}), or when it asks for its graveyard
     * targets ({@link #askHandCastGraveyardTargetsFirst}), or to ask which kind of counter its counter-removal cost
     * removes next: the card is then back where it was, the question is open, and {@link GameData.SpellCastReplay}
     * holds the request to cast again once every answer is in ({@link #completeCastAfterCostSacrificeAnswers},
     * {@link #completeHandCastWithGraveyardTargets}, {@link #completeCastCounterTypeChoice}).
     *
     * @return whether the spell was cast, false when it stopped to ask a question
     */
    private boolean playCardInternal(GameData gameData, Player player, CastRequest request) {
        int cardIndex = request.cardIndex();
        List<Card> sourceCards = gameData.castingSourceCards(player.getId());
        Card attempted = sourceCards != null && cardIndex >= 0 && cardIndex < sourceCards.size()
                ? sourceCards.get(cardIndex) : null;
        try {
            if (request.isOpen(com.github.laxika.magicalvibes.model.CastStep.FACE) && attempted != null) {
                // A cast its player begins announces its face before anything else (CR 712.8b, 716.3); a cast an
                // effect makes while it resolves announced it before its card moved.
                UUID playerId = player.getId();
                request = castAnnouncer.announcePlayerFace(gameData, playerId, attempted, request,
                        gameData.castingSourceZone(playerId),
                        face -> canCastWithTimingFromSource(gameData, playerId, face, 0));
            }
            if (!request.openSteps().isEmpty()) {
                request = castAnnouncer.announceModes(gameData, player.getId(), attempted,
                        castFace(gameData, player.getId(), request, attempted), request);
            }
            playCardInternalOnce(gameData, player, request);
            forgetResolutionCastCost(gameData, attempted);
            return true;
        } catch (NotEnoughManaException e) {
            if (!request.isOpen(com.github.laxika.magicalvibes.model.CastStep.PAYMENT)
                    || !castAnnouncer.manaAbilitiesCouldAddMana(gameData, player.getId())) {
                forgetResolutionCastCost(gameData, attempted);
                throw e;
            }
            // Its caster may activate mana abilities before paying (CR 601.2g): the cast stops, nothing paid, to ask.
            restoreAttemptedCardAfterFailedCast(gameData, sourceCards, attempted, cardIndex);
            castAnnouncer.askPayment(gameData, announcedCast(gameData, player, request, attempted), attempted);
            mutationCoordinator.invalidateAllPlayerViews(gameData);
            return false;
        } catch (IllegalArgumentException | IllegalStateException e) {
            forgetResolutionCastCost(gameData, attempted);
            throw e;
        } catch (CastStepStop stopped) {
            restoreAttemptedCardAfterFailedCast(gameData, sourceCards, attempted, cardIndex);
            if (stopped.question == null) {
                return playCardInternal(gameData, player, stopped.request);
            }
            stopped.question.accept(announcedCast(gameData, player, stopped.request, attempted));
            mutationCoordinator.invalidateAllPlayerViews(gameData);
            return false;
        } catch (CastStoppedForCounterKind stopped) {
            restoreAttemptedCardAfterFailedCast(gameData, sourceCards, attempted, cardIndex);
            CounterKindStep step = stopped.step;
            interactionHandlerRegistry.begin(gameData, new com.github.laxika.magicalvibes.model.PendingInteraction
                    .ColorChoice(player.getId(), null, null,
                    new com.github.laxika.magicalvibes.model.ChoiceContext.CastCounterTypeChoice(announcedCast(
                            gameData, player, request.toBuilder().chosenCounterTypes(step.chosen()).build(),
                            attempted)),
                    ChoiceOption.plain(step.options()), counterRemovalPrompt(gameData, step.promptPermanent())));
            mutationCoordinator.invalidateAllPlayerViews(gameData);
            return false;
        } catch (CastStoppedForAlternativeCost stopped) {
            restoreAttemptedCardAfterFailedCast(gameData, sourceCards, attempted, cardIndex);
            com.github.laxika.magicalvibes.model.PendingInteraction.ColorChoice question =
                    castAnnouncer.alternativeCostQuestion(gameData, player.getId(), stopped.face,
                            stopped.zone, new com.github.laxika.magicalvibes.model.ChoiceContext
                                    .CastAlternativeCostChoice(announcedCast(gameData, player, request, attempted),
                                    stopped.face));
            if (question == null) {
                throw new IllegalStateException("No cost to choose for the spell");
            }
            interactionHandlerRegistry.begin(gameData, question);
            mutationCoordinator.invalidateAllPlayerViews(gameData);
            return false;
        } catch (CastStoppedForUnnamedCost stopped) {
            restoreAttemptedCardAfterFailedCast(gameData, sourceCards, attempted, cardIndex);
            beginCastCostChoice(gameData, player.getId(), stopped.cost,
                    announcedCast(gameData, player, request, attempted));
            mutationCoordinator.invalidateAllPlayerViews(gameData);
            return false;
        } catch (CastStoppedForCostSacrificeAnswers | CastStoppedForGraveyardTargets stopped) {
            restoreAttemptedCardAfterFailedCast(gameData, sourceCards, attempted, cardIndex);
            GameData.SpellCastReplay replay = announcedCast(gameData, player, request, attempted);
            if (stopped instanceof CastStoppedForGraveyardTargets) {
                gameData.graveyardTargetOperation.stoppedCast = replay;
            } else {
                gameData.pendingDeathReplacementChoiceReplay = replay;
            }
            mutationCoordinator.invalidateAllPlayerViews(gameData);
            return false;
        }
    }

    /** Forgets the cost a cast of {@code attempted} an effect made while it resolves named, once that cast ends. */
    private static void forgetResolutionCastCost(GameData gameData, Card attempted) {
        if (attempted != null) {
            gameData.resolutionCastAlternativeCostIds.remove(attempted.getId());
        }
    }

    /**
     * Whether the cast of {@code physicalCard} as {@code face} from {@code zone} stops before it pays anything to ask
     * which cost it pays ({@link CastAnnouncer#alternativeCostQuestion}, CR 601.2b, 118.9a): a cast an
     * effect makes while it resolves ({@code castSource}) that pays its mana cost (not face down, not cast for nothing
     * or for another cost its permission or the exile it is cast from sets, nor for an alternative cost it already
     * names) and that has a {0} a permanent would apply by itself or an alternative cost a permanent offers it, asked
     * once per cast ({@link GameData#resolutionCastAlternativeCostIds}).
     */
    private boolean asksResolutionCastCost(GameData gameData, UUID playerId, CastSource castSource, Zone zone,
                                           Card physicalCard, Card face, boolean castingFaceDown,
                                           boolean sourceFreePlay, HandAlternativeCost chosenAlternativeCost) {
        if (castSource == null || castSource.resolution() == null || castingFaceDown || sourceFreePlay
                || chosenAlternativeCost != null || gameData.announcedAlternativeCostId != null
                || gameData.resolutionCastAlternativeCostIds.containsKey(physicalCard.getId())) {
            return false;
        }
        var exileCostModifier = zone == Zone.EXILE ? gameData.exilePlayCostModifier(physicalCard.getId()) : null;
        if (exileCostModifier != null && playerId.equals(exileCostModifier.permittedPlayerId())
                && exileCostModifier.replacementManaCost() != null) {
            return false;
        }
        return castAnnouncer.offersAlternativeCost(gameData, playerId, face, zone);
    }

    /**
     * Makes again the cast an effect made while it resolves that stopped to ask which cost it pays
     * ({@link #asksResolutionCastCost}), as naming {@code costId}: the mana cost ({@link HandAlternativeCost#MANA_COST_ID},
     * which declines a free cast), the {0} a permanent applies by itself ({@link HandAlternativeCost#FREE_CAST_ID}), or
     * an alternative cost a permanent offers. With either of the last two its X is 0, as neither has {X}
     * (CR 107.3b). The paused resolution then goes on ({@code ExileResolutionCastSupport.completeStoppedCast}). The
     * prompt is already cleared and the answer checked to come from the player making the cast.
     */
    public void completeCastAlternativeCostChoice(GameData gameData, String costId,
                                                  com.github.laxika.magicalvibes.model.ChoiceContext
                                                          .CastAlternativeCostChoice context) {
        GameData.SpellCastReplay replay = context.cast();
        gameData.resolutionCastAlternativeCostIds.put(replay.castCardId(), costId);
        if (!HandAlternativeCost.MANA_COST_ID.equals(costId)) {
            replay = replay.withRequest(requestWithoutX(context.face(), replay.request()));
        }
        completeCastAfterCostSacrificeAnswers(gameData, replay.withAlternativeCostId(
                HandAlternativeCost.FREE_CAST_ID.equals(costId) ? null : costId));
    }

    /**
     * {@code request} casting {@code face} with X 0, a modal double-faced card's back face still selected by its X
     * field (CR 712.8b) and a modal spell's modes, a split card's half among them, by theirs (CR 700.2, 709.3).
     */
    private static CastRequest requestWithoutX(Card face, CastRequest request) {
        if (request.modalXValue() != null) {
            return request.toBuilder().modalXValue(null).build();
        }
        if (face.isModalDoubleFaced() && face.getBackFaceCard() != null && request.xValue() == 1
                || CastAnnouncer.modalOf(face) != null) {
            return request;
        }
        return request.toBuilder().xValue(0).build();
    }

    /**
     * The cast of {@code request}, as {@code player} makes it now, to make again later: from the command zone,
     * another player's hand or the top of a library when it is made from there, and for the alternative cost it names.
     */
    private static GameData.SpellCastReplay announcedCast(GameData gameData, Player player, CastRequest request,
                                                          Card attempted) {
        return new GameData.SpellCastReplay(player, request, attempted == null ? null : attempted.getId(), null,
                player.getId().equals(gameData.commandCastPlayerId) ? gameData.commandCastCardId : null,
                gameData.isForeignHandPlay(player.getId()) ? gameData.foreignHandOwnerId : null,
                gameData.castSourceOf(player.getId()), gameData.announcedAlternativeCostId,
                gameData.announcedGrantedAdventure, gameData.announcedHandCastGraveyardTargets);
    }

    /**
     * Runs {@code play} — a hand cast or land play by {@code player} — against {@code handOwnerId}'s hand instead
     * of the player's own (Sen Triplets). The card moves straight from that hand to the stack or battlefield under
     * the player's control (CR 601.2a) and keeps its owner, so a spell leaves the stack to its owner's zones
     * (CR 400.3) and a land played this way stays with the player who played it (CR 110.2).
     */
    public void playFromHandOf(GameData gameData, Player player, UUID handOwnerId, Runnable play) {
        UUID playerId = player.getId();
        if (!gameData.canPlayFromHandOf(playerId, handOwnerId)) {
            throw new IllegalStateException("You can't play cards from that player's hand");
        }
        if (gameData.foreignHandPlayPlayerId != null || playerId.equals(gameData.commandCastPlayerId)) {
            throw new IllegalStateException("Already playing a card from another zone");
        }
        List<Card> ownerHand = gameData.playerHands.getOrDefault(handOwnerId, List.of());
        Set<UUID> cardIdsBefore = new HashSet<>();
        ownerHand.forEach(card -> cardIdsBefore.add(card.getId()));
        gameData.foreignHandPlayPlayerId = playerId;
        gameData.foreignHandOwnerId = handOwnerId;
        try {
            play.run();
        } finally {
            gameData.foreignHandPlayPlayerId = null;
            gameData.foreignHandOwnerId = null;
        }
        gameData.playerHands.getOrDefault(handOwnerId, List.of()).forEach(card -> cardIdsBefore.remove(card.getId()));
        if (cardIdsBefore.isEmpty()) {
            return;
        }
        for (StackEntry entry : gameData.stack) {
            Card physical = entry.getPhysicalCard();
            if (physical != null && cardIdsBefore.contains(physical.getId()) && !entry.isCopy()
                    && playerId.equals(entry.getControllerId())) {
                entry.setOwnerIdOverride(handOwnerId);
            }
        }
        for (Permanent permanent : List.copyOf(gameData.playerBattlefields.getOrDefault(playerId, List.of()))) {
            if (cardIdsBefore.contains(permanent.getOriginalCard().getId())
                    && !gameData.stolenCreatures.containsKey(permanent.getId())) {
                graveyardReturnSupport.trackStolenCreature(gameData, permanent.getId(), playerId, handOwnerId);
            }
        }
    }

    /**
     * Casts again the spell {@link #askCastCostSacrificesFirst} stopped, once every death replacement it asked
     * about is chosen; its sacrifices consume the answers. A cast that is no longer legal fails as any cast does,
     * with the card back where it was. A commander is cast again from the command zone, and a spell cast from the top
     * of a library or from exile from there. A cast made while something resolves is made again during that paused
     * resolution, which then goes on ({@code ExileResolutionCastSupport.completeStoppedCast}).
     */
    public void completeCastAfterCostSacrificeAnswers(GameData gameData, GameData.SpellCastReplay replay) {
        if (replay.castSource() != null && replay.castSource().resolution() != null) {
            castSessionService.completeResolutionCast(gameData, replay);
            return;
        }
        if (replay.castSource() != null) {
            castFromSource(gameData, replay.player().getId(), replay.castSource(),
                    () -> castAgainAfterCostSacrificeAnswers(gameData, replay));
            return;
        }
        if (replay.foreignHandOwnerId() != null) {
            playFromHandOf(gameData, replay.player(), replay.foreignHandOwnerId(),
                    () -> castAgainAfterCostSacrificeAnswers(gameData, replay));
            return;
        }
        if (replay.commandCastCardId() == null) {
            castAgainAfterCostSacrificeAnswers(gameData, replay);
            return;
        }
        UUID previousPlayerId = gameData.commandCastPlayerId;
        UUID previousCardId = gameData.commandCastCardId;
        gameData.commandCastPlayerId = replay.player().getId();
        gameData.commandCastCardId = replay.commandCastCardId();
        try {
            castAgainAfterCostSacrificeAnswers(gameData, replay);
        } finally {
            gameData.commandCastPlayerId = previousPlayerId;
            gameData.commandCastCardId = previousCardId;
        }
    }

    /**
     * Makes again the cast made while something resolves that {@code replay} holds, from its cast source, as it
     * announced it.
     *
     * @return whether the spell was cast, false when it stopped again to ask another question
     * @throws IllegalStateException when it can't be cast now
     */
    public boolean castResolutionReplay(GameData gameData, GameData.SpellCastReplay replay) {
        boolean[] cast = {false};
        castFromSource(gameData, replay.player().getId(), replay.castSource(),
                () -> cast[0] = castAgainAfterCostSacrificeAnswers(gameData, replay));
        return cast[0];
    }

    private boolean castAgainAfterCostSacrificeAnswers(GameData gameData, GameData.SpellCastReplay replay) {
        String previousAnnouncement = gameData.announcedAlternativeCostId;
        boolean previousGrantedAdventure = gameData.announcedGrantedAdventure;
        GameData.ChosenGraveyardTargets previousGraveyardTargets = gameData.announcedHandCastGraveyardTargets;
        gameData.announcedAlternativeCostId = replay.alternativeCostId();
        gameData.announcedGrantedAdventure = replay.grantedAdventure();
        gameData.announcedHandCastGraveyardTargets = replay.graveyardTargets();
        try {
            return castAgainWithItsAnnouncements(gameData, replay);
        } finally {
            gameData.announcedAlternativeCostId = previousAnnouncement;
            gameData.announcedGrantedAdventure = previousGrantedAdventure;
            gameData.announcedHandCastGraveyardTargets = previousGraveyardTargets;
        }
    }

    /**
     * Makes again the cast from hand or the command zone that stopped before paying anything to ask for its graveyard
     * targets ({@link #askHandCastGraveyardTargetsFirst}), with the targets of {@code spell}, the spell the answer put
     * together: once its costs are paid, a spell with them goes on the stack (CR 601.2c, 601.2h). A cast that is no
     * longer legal fails as any cast does, with the card back where it was.
     */
    public void completeHandCastWithGraveyardTargets(GameData gameData, GameData.SpellCastReplay replay,
                                                     StackEntry spell) {
        completeCastAfterCostSacrificeAnswers(gameData,
                replay.withGraveyardTargets(GameData.ChosenGraveyardTargets.of(spell)));
    }

    private boolean castAgainWithItsAnnouncements(GameData gameData, GameData.SpellCastReplay replay) {
        List<Card> sourceCards = gameData.castingSourceCards(replay.player().getId());
        int cardIndex = replay.request().cardIndex();
        Card attempted = sourceCards != null && cardIndex >= 0 && cardIndex < sourceCards.size()
                ? sourceCards.get(cardIndex) : null;
        if (attempted == null || !attempted.getId().equals(replay.castCardId())) {
            throw new IllegalStateException("The stopped spell is no longer where it was cast from");
        }
        boolean cast;
        try {
            cast = playCardInternal(gameData, replay.player(), replay.request());
        } catch (IllegalArgumentException | IllegalStateException e) {
            restoreAttemptedCardAfterFailedCast(gameData, sourceCards, attempted, cardIndex);
            throw e;
        }
        if (replay.opponentChosenTargetPlayerId() != null) {
            stampOpponentChosenTargetPlayer(gameData, attempted, replay.opponentChosenTargetPlayerId());
        }
        return cast;
    }

    private void playCardInternalOnce(GameData gameData, Player player, CastRequest request) {
        validateKeyedCostPayments(gameData, player, request);
        // Once the cast ends, the cast's spending permissions are put back as they were.
        CastContext.Scope scope = CastContext.Scope.open(gameData, player.getId(), request);
        CastCosts.AdditionalCostObjects additional = additionalCostObjects(gameData, player.getId(), request);
        Card beholdCostRevealedCard = registerExplicitBeholdWaiver(gameData, player, request.cardIndex(),
                additional.beholdPermanent(), additional.beholdHandCard());
        CastContext ctx = CastContext.of(gameData, player, request, scope, additional,
                paysWaterbend(request, additional), beholdCostRevealedCard);
        try {
            playCardInternalImpl(ctx);
            ctx.assistanceTaps().complete(gameData);
        } catch (RuntimeException stoppedOrFailed) {
            ctx.assistanceTaps().reverse();
            throw stoppedOrFailed;
        } finally {
            ctx.close();
        }
    }

    /**
     * The objects {@code request} names for the spell's own additional costs, each keyed to its
     * {@link CostKey.Group#ADDITIONAL} part of the face it casts ({@link CastCosts#additionalCosts}), joined per slot
     * of the cost selection their validators and payers read, with the "[A] or [B]" side they announce.
     */
    private CastCosts.AdditionalCostObjects additionalCostObjects(GameData gameData, UUID playerId,
                                                                  CastRequest request) {
        List<Card> sourceCards = gameData.castingSourceCards(playerId);
        int cardIndex = request.cardIndex();
        Card card = sourceCards != null && cardIndex >= 0 && cardIndex < sourceCards.size()
                ? sourceCards.get(cardIndex) : null;
        Card face = castFace(gameData, playerId, request, card);
        return CastCosts.additionalObjects(castCosts.additionalCosts(gameData, playerId, face),
                request.costPayments());
    }

    /**
     * Whether {@code request} pays its spell's optional waterbend cost: as its {@code waterbendPaid} says, or, when it
     * says nothing, when it names permanents for the spell's multi-permanent costs ({@code additional}), which a
     * waterbend's taps are among.
     */
    private static boolean paysWaterbend(CastRequest request, CastCosts.AdditionalCostObjects additional) {
        return request.waterbendPaid() != null ? request.waterbendPaid() : !additional.permanents().isEmpty();
    }

    /** {@link #paysWaterbend(CastRequest, CastCosts.AdditionalCostObjects)} for a cast of {@code face}. */
    private boolean paysWaterbend(GameData gameData, UUID playerId, Card face, CastRequest request) {
        return paysWaterbend(request, CastCosts.additionalObjects(castCosts.additionalCosts(gameData, playerId, face),
                request.costPayments()));
    }

    /**
     * Refuses {@code request} before anything is paid (CR 601.2h) when a payment it keys to a cost of the spell
     * ({@link com.github.laxika.magicalvibes.model.CostKey}) pays no cost the cast has or names objects its cost doesn't
     * take ({@link CastCosts#validate}). Every cast, from any zone, passes here: the face is the one the request casts
     * (an Adventure, a modal double-faced card's back face), with the alternative cost it names and the source it is
     * cast from, whose permission's costs are listed under their {@code PERMISSION} keys, the alternative cost it pays
     * ({@link #paidAlternativeCost}), whose costs are listed under their {@code ALTERNATIVE} keys, and the kicker,
     * buyback and repeatable payments it announces, whose costs are listed under their {@code KICKER}, {@code BUYBACK}
     * and {@code REPEATED} keys.
     */
    private void validateKeyedCostPayments(GameData gameData, Player player, CastRequest request) {
        List<Card> sourceCards = gameData.castingSourceCards(player.getId());
        int cardIndex = request.cardIndex();
        Card card = sourceCards != null && cardIndex >= 0 && cardIndex < sourceCards.size()
                ? sourceCards.get(cardIndex) : null;
        Card face = castFace(gameData, player.getId(), request, card);
        castCosts.validate(gameData, player.getId(), face,
                new CastCosts.CastChoices(paidAlternativeCost(gameData, player.getId(), request, face),
                        gameData.castSourceOf(player.getId()), request.kicked(), request.buyback(),
                        request.repeatedAdditionalCosts()),
                request.costPayments());
    }

    /**
     * The alternative cost {@code request} casts {@code face} for (CR 118.9a): the one the cast announced, or the only
     * one a forced cast that announces none can pay ({@link #chooseHandAlternativeCost}); {@code null} when it pays
     * none, names the mana cost, or names one {@code face} doesn't have, which the cast itself refuses.
     *
     * @throws IllegalStateException when the cast names objects for an alternative cost it can't pay, for the reason
     *                               it can't, rather than refusing the payment as one of a cost it doesn't have
     */
    private HandAlternativeCost paidAlternativeCost(GameData gameData, UUID playerId, CastRequest request, Card face) {
        if (face == null || gameData.castAnnouncesManaCost()) {
            return null;
        }
        String announced = gameData.announcedAlternativeCostId;
        boolean namesAlternativeObjects = request.costPayments().stream()
                .anyMatch(payment -> payment.key().group() == CostKey.Group.ALTERNATIVE);
        HandAlternativeCost paid;
        try {
            paid = chooseHandAlternativeCost(castAlternativeCosts(gameData, playerId, face, request.xValue()),
                    announced, announced != null || request.forceAlternateCost());
        } catch (IllegalStateException unknownOrAmbiguous) {
            if (namesAlternativeObjects) {
                throw unknownOrAmbiguous;
            }
            return null;
        }
        if (paid == null && namesAlternativeObjects) {
            throw new IllegalStateException("The spell has no alternative cost to pay");
        }
        return paid;
    }

    /**
     * The face {@code request} casts {@code card} as: its Adventure, the granted one when the cast names it
     * (CR 716.3), a modal double-faced card's back face when X names it (CR 712.8c), an aftermath card's aftermath
     * half when cast from a graveyard through its flashback (CR 702.127a), the back face of a card the effect casting it
     * casts transformed (CR 712.8a), else the card.
     */
    private Card castFace(GameData gameData, UUID playerId, CastRequest request, Card card) {
        if (card == null) {
            return null;
        }
        if (castsAftermathHalf(gameData, playerId, card)) {
            return card.graveyardCastHalf();
        }
        Card adventurerCard = adventurerCard(gameData, playerId, request, card);
        if (adventurerCard != null && adventurerCard.getBackFaceCard() != null) {
            return adventurerCard.getBackFaceCard();
        }
        if (card.isModalDoubleFaced() && card.getBackFaceCard() != null && request.xValue() == 1) {
            return card.getBackFaceCard();
        }
        CastSource source = gameData.castSourceOf(playerId);
        if (source != null && source.resolution() != null && source.resolution().castsTransformed()
                && CastAnnouncer.transformedCharacteristics(card) != null) {
            return card.getBackFaceCard();
        }
        return card;
    }

    /**
     * {@code attempted} as {@code request} casts it as its Adventure, with the Adventure the cast names (a granted one
     * included), or {@code null} when the request casts no Adventure.
     */
    private Card adventurerCard(GameData gameData, UUID playerId, CastRequest request, Card attempted) {
        if (!request.adventure() || attempted == null) {
            return null;
        }
        return gameData.announcedGrantedAdventure
                ? HandCastCardCharacteristicsService.effectiveCardWithGrantedAdventure(
                        gameData, playerId, attempted, gameQueryService)
                : HandCastCardCharacteristicsService.effectiveCardIfInHand(
                        gameData, playerId, attempted, gameQueryService);
    }

    /**
     * Records that the cast request explicitly beholds a matching permanent or reveals a matching hand
     * card for a "behold a [subtype] or pay {N}" cost, so the cost modifier waives the payment
     * ({@link GameData#castInProgress}).
     *
     * @return the hand card revealed for it, which is revealed as the spell becomes cast, or {@code null} when none is
     *         (nothing waived, or a permanent was beheld)
     */
    private Card registerExplicitBeholdWaiver(GameData gameData, Player player, int cardIndex,
                                              UUID beholdPermanentId, Integer beholdHandCardIndex) {
        gameData.castInProgress.beholdCostWaivedCardId = null;
        if (beholdPermanentId == null && beholdHandCardIndex == null) return null;
        List<Card> sourceCards = gameData.castingSourceCards(player.getId());
        if (sourceCards == null || cardIndex < 0 || cardIndex >= sourceCards.size()) return null;
        Card spell = sourceCards.get(cardIndex);
        // A spell cast from elsewhere than its caster's hand reveals a card from that hand, which it isn't in.
        boolean castFromOwnHand = gameData.castSourceOf(player.getId()) == null;
        List<Card> hand = castFromOwnHand ? sourceCards
                : gameData.playerHands.getOrDefault(player.getId(), List.of());
        int spellHandIndex = castFromOwnHand ? cardIndex : -1;
        IncreaseOwnCastCostUnlessRevealSubtypeEffect cost = spell.getStaticEffects().stream()
                .map(effect -> effect instanceof ConditionalEffect conditional ? conditional.wrapped() : effect)
                .filter(IncreaseOwnCastCostUnlessRevealSubtypeEffect.class::isInstance)
                .map(IncreaseOwnCastCostUnlessRevealSubtypeEffect.class::cast)
                .filter(IncreaseOwnCastCostUnlessRevealSubtypeEffect::explicitSelection)
                .findFirst().orElse(null);
        if (cost == null) return null;
        if (beholdHandCardIndex != null) {
            if (beholdHandCardIndex < 0 || beholdHandCardIndex >= hand.size() || beholdHandCardIndex == spellHandIndex) {
                return null;
            }
            Card revealed = hand.get(beholdHandCardIndex);
            if (gameQueryService.cardHasSubtype(revealed, cost.subtype(), gameData, player.getId())) {
                gameData.castInProgress.beholdCostWaivedCardId = spell.getId();
                return revealed;
            }
            return null;
        }
        Permanent beheld = gameQueryService.findPermanentById(gameData, beholdPermanentId);
        if (beheld != null && player.getId().equals(gameQueryService.findPermanentController(gameData, beheld.getId()))
                && gameQueryService.effectiveCreatureSubtypes(gameData, beheld).contains(cost.subtype())) {
            gameData.castInProgress.beholdCostWaivedCardId = spell.getId();
        }
        return null;
    }

    /**
     * Casts the spell {@code ctx} describes (CR 601.2). Its values are copied into locals first, which the cast then
     * reassigns and normalises as it goes. The announcement comes first (CR 601.2a, 601.2b): where the card is cast
     * from ({@link #castOrigin}), the cost reduction it sacrifices or removes counters for
     * ({@link #costReductionChoice}), the alternative cost it pays ({@link #chooseAlternativeCost}), the face it is
     * cast as and whether it may begin to be cast ({@link #chooseCastFace}, {@link CastLegality#check}) and the card
     * it puts on the stack ({@link #prepareSpell}). Then come its modes and additional costs
     * ({@link #chooseModesAndAdditionalCosts}), its targets ({@link #shapeTargets}, {@link #checkTargetLegality}), its total cost ({@link #checkTotalCost}) and
     * the payment ({@link #assist}, {@link #prepay}, {@link #payTotalCost}); a land is played instead
     * ({@link #playLand}). The spell's stack entry ({@link #permanentStackEntry}, {@link #instantOrSorceryStackEntry})
     * gets what the cast chose and paid ({@link #stampCast}) and the spell becomes cast (CR 601.2i).
     */
    private void playCardInternalImpl(CastContext ctx) {
        GameData gameData = ctx.gameData();
        Player player = ctx.player();
        Integer xValue = ctx.xValue();
        UUID targetId = ctx.targetId();
        List<UUID> targetIds = ctx.targetIds();
        List<UUID> convokeCreatureIds = ctx.convokeCreatureIds();
        List<Integer> discardHandCardIndices = ctx.additional().handCards();
        List<Integer> spliceHandCardIndices = ctx.spliceHandCardIndices();
        List<UUID> additionalCostSacrificePermanentIds = ctx.additional().permanents();
        List<String> repeatedAdditionalCosts = ctx.repeatedAdditionalCosts();
        boolean giftPromised = ctx.giftPromised();
        int effectiveXValue = xValue != null ? xValue : 0;
        if (repeatedAdditionalCosts == null) repeatedAdditionalCosts = List.of();
        if (additionalCostSacrificePermanentIds == null) additionalCostSacrificePermanentIds = List.of();
        if (targetIds == null) targetIds = List.of();
        List<UUID> castTargetIds = targetId == null || targetIds.contains(targetId)
                ? targetIds
                : new ArrayList<>(targetIds);
        if (targetId != null && !castTargetIds.contains(targetId)) {
            castTargetIds = new ArrayList<>(castTargetIds);
            castTargetIds.add(targetId);
        }
        if (convokeCreatureIds == null) convokeCreatureIds = List.of();
        if (spliceHandCardIndices == null) spliceHandCardIndices = List.of();
        if (discardHandCardIndices == null) discardHandCardIndices = List.of();
        CastOrigin origin = castOrigin(ctx);
        UUID playerId = player.getId();

        CostReductionChoice costReduction = costReductionChoice(ctx, origin, additionalCostSacrificePermanentIds,
                effectiveXValue);

        AlternativeCostChoice alternative = chooseAlternativeCost(ctx, origin, effectiveXValue);
        String chosenBattlefieldAlternativeManaCost = null;

        CastFaceChoice face = chooseCastFace(ctx, origin, alternative, effectiveXValue, targetIds);
        boolean castingFaceDown = face.castingFaceDown();
        SourceCastUse sourceUse = face.sourceUse();
        boolean sourceFreePlay = face.sourceFreePlay();
        if (sourceFreePlay) {
            chosenBattlefieldAlternativeManaCost = sourceUse.replacementManaCost();
        }

        PreparedSpell prepared = prepareSpell(ctx, origin, alternative, face, effectiveXValue, targetIds,
                spliceHandCardIndices);
        final Card card = prepared.card();
        effectiveXValue = prepared.effectiveXValue();
        SpellChoices choices = chooseModesAndAdditionalCosts(ctx, origin, alternative, face, prepared, effectiveXValue,
                targetIds, repeatedAdditionalCosts);
        targetIds = choices.targetIds();
        boolean castModalBackFace = choices.castModalBackFace();

        CastTargets targets = new CastTargets(targetId, targetIds);
        shapeTargets(ctx, prepared, choices, targets);
        targetId = targets.targetId;

        TotalCost totalCost = checkTotalCost(ctx, origin, alternative, face, prepared, choices, targets, castTargetIds,
                chosenBattlefieldAlternativeManaCost);

        checkTargetLegality(ctx, origin, face, prepared, choices, targets);

        Assistance assistance = assist(ctx, origin, alternative, prepared, choices, targets, totalCost, castTargetIds);

        Prepayment prepayment = prepay(ctx, origin, alternative, face, prepared, choices);
        Card castCharacteristics = prepayment.castCharacteristics();

        if (card.hasType(CardType.LAND) && !castingFaceDown) {
            playLand(ctx, origin, prepared, choices);
        } else if (castingFaceDown
                || castCharacteristics.hasType(CardType.CREATURE)
                || castCharacteristics.hasType(CardType.ENCHANTMENT)
                || gameQueryService.cardHasType(castCharacteristics, CardType.ARTIFACT, gameData, playerId)
                || castCharacteristics.hasType(CardType.PLANESWALKER)
                || castCharacteristics.hasType(CardType.BATTLE)) {
            // Permanent spells: pay mana (or alternate cost), put on stack, finish.
            // {X} costs (hydras, Meathook Massacre, Chimeric Mass, Nissa, …): pay and snapshot X
            // onto the stack entry. Non-X permanents ignore the X payTotalCost pays with; modal casts
            // reuse the same wire field as mode index (snapshotted for ETB ChooseOne unwrap).
            UUID stackTarget = castCharacteristics.hasType(CardType.PLANESWALKER) ? null : targetId;
            StackEntryType permanentEntryType = castingFaceDown
                    ? StackEntryType.CREATURE_SPELL
                    : cardTypeToStackEntryType(castCharacteristics);
            CastPayment payment = payTotalCost(ctx, origin, costReduction, alternative, face, prepared,
                    choices, targets, totalCost, assistance, prepayment, castTargetIds, true);
            StackEntry entry = permanentStackEntry(ctx, prepared, prepayment, targets, permanentEntryType,
                    stackTarget, payment.xOnStack());
            stampCast(gameData, entry, CastStamps.of(ctx, origin, alternative, face, prepared, choices,
                    targets.targetIds, totalCost, prepayment, payment, true));
            gameData.stack.add(entry);
            gameData.stack.stream()
                    .filter(stackEntry -> stackEntry.isIdentifiedBy(card.getId()))
                    .findFirst()
                    .ifPresent(stackEntry -> stackEntry.setGiftPromised(giftPromised));
            finishSpellCast(gameData, playerId, card, false, ctx.beholdCostRevealedCard());
        } else if (castCharacteristics.hasType(CardType.SORCERY)
                || castCharacteristics.hasType(CardType.INSTANT)
                || castCharacteristics.hasType(CardType.EMBLEM)) {
            // Sorcery/Instant spells: pay mana + sacrifice costs, handle targeting, put on stack
            StackEntryType entryType = cardTypeToStackEntryType(castCharacteristics.getType());
            CastPayment payment = payTotalCost(ctx, origin, costReduction, alternative, face, prepared,
                    choices, targets, totalCost, assistance, prepayment, castTargetIds, false);

            // What this cast chose and paid, stamped onto its spell once it is on the stack: below, or by the answer to
            // a graveyard target choice the cast stops for in instantOrSorceryStackEntry, which then makes it cast.
            CastStamps stamps = CastStamps.of(ctx, origin, alternative, face, prepared, choices, targets.targetIds,
                    totalCost, prepayment, payment, false);
            gameData.graveyardTargetOperation.handCastCompletion =
                    (castGame, spell) -> completeHandCastAfterGraveyardTargets(castGame, spell, stamps);
            StackEntry entry = instantOrSorceryStackEntry(ctx, origin, face, prepared, choices, targets, payment,
                    entryType);
            if (entry == null) {
                return; // finishSpellCast handled in handleMultipleCardsChosen
            }
            gameData.stack.add(entry);
            if (targets.targetIsGraveyardCard && targetId != null) {
                entry.setTargetGraveyardEntryVersion(gameData.graveyardEntryVersion(targetId));
            }
            gameData.graveyardTargetOperation.handCastCompletion = null;
            stampCast(gameData, entry, stamps);
            finishSpellCast(gameData, playerId, card, castModalBackFace, ctx.beholdCostRevealedCard());
        }
    }

    /**
     * Where the cast takes its card from, as it begins (CR 601.2a): checks the game is running, notes what the cast's
     * payments may change, and reads the zone and source the card is cast from. A card in its caster's own hand is
     * cast with the characteristics a static "cast as though" effect gives it unless only its printed ones are
     * affordable, and as the granted Adventure its caster names.
     */
    private CastOrigin castOrigin(CastContext ctx) {
        GameData gameData = ctx.gameData();
        Player player = ctx.player();
        int cardIndex = ctx.cardIndex();
        boolean adventure = ctx.adventure();
        if (gameData.status != GameStatus.RUNNING) {
            throw new IllegalStateException("Game is not running");
        }

        UUID playerId = player.getId();
        CastStartState castStart = CastStartState.of(gameData, playerId);
        List<Card> castSourceCards = gameData.castingSourceCards(playerId);
        if (cardIndex >= 0 && cardIndex < castSourceCards.size()) {
            gameData.forgetEarlierCastSnapshots(castSourceCards.get(cardIndex).getId());
        }

        ManaPool casterPool = gameData.playerManaPools.get(playerId);

        boolean commandCast = playerId.equals(gameData.commandCastPlayerId);
        boolean foreignHandPlay = gameData.isForeignHandPlay(playerId);
        Zone castSourceZone = gameData.castingSourceZone(playerId);
        CastSource castSource = gameData.castSourceOf(playerId);
        // The spell is not in the caster's own hand when cast from the command zone, another player's hand, the top of
        // a library or exile, so no index of the caster's hand is excluded from hand-card costs.
        int handCostIndex = commandCast || foreignHandPlay || castSource != null ? -1 : cardIndex;
        List<Card> handEarly = new ArrayList<>(gameData.castingSourceCards(playerId));
        if (cardIndex < 0 || cardIndex >= handEarly.size()) {
            throw new IllegalArgumentException("Invalid card index");
        }
        Card physicalSourceCard = handEarly.get(cardIndex);
        Card printedHandCard = null;
        if (!commandCast && !foreignHandPlay && castSourceZone == Zone.HAND) {
            Card effectiveCard = HandCastCardCharacteristicsService.effectiveCard(
                    gameData, playerId, physicalSourceCard, gameQueryService);
            ManaPool handCastPool = gameData.playerManaPools.get(playerId);
            // A static "cast as though" effect is optional: when only the printed characteristics are
            // affordable, the card is cast as printed.
            boolean printedOnlyCastable = effectiveCard != physicalSourceCard
                    && !actionAvailabilityService.isCardPlayableAsPrinted(
                            gameData, playerId, effectiveCard, handCastPool, 0)
                    && actionAvailabilityService.isCardPlayableAsPrinted(
                            gameData, playerId, physicalSourceCard, handCastPool, 0);
            if (!printedOnlyCastable) {
                printedHandCard = physicalSourceCard;
                handEarly.set(cardIndex, effectiveCard);
                physicalSourceCard = effectiveCard;
            }
            // A card with a printed Adventure that is also granted one (Starting Town NPC) has two, and its
            // caster announces which one they cast (CR 716.3, 601.2b).
            if (adventure && gameData.announcedGrantedAdventure) {
                Card original = printedHandCard != null ? printedHandCard : physicalSourceCard;
                Card granted = HandCastCardCharacteristicsService.effectiveCardWithGrantedAdventure(
                        gameData, playerId, original, gameQueryService);
                if (granted == null) {
                    throw new IllegalStateException("Card has no granted Adventure");
                }
                printedHandCard = original;
                handEarly.set(cardIndex, granted);
                physicalSourceCard = granted;
            }
        }
        if (gameData.announcedGrantedAdventure && (!adventure || commandCast || foreignHandPlay
                || castSourceZone != Zone.HAND)) {
            throw new IllegalStateException("Only an Adventure cast from your hand names a granted Adventure");
        }
        return new CastOrigin(castStart, casterPool, commandCast, castSourceZone, castSource, handCostIndex, handEarly,
                physicalSourceCard, printedHandCard);
    }

    /**
     * The permanents the cast sacrifices or removes counters from to reduce its cost, read from the face being cast,
     * and the sacrificed ones noted on {@link GameData} for the cost checks that count them.
     */
    private CostReductionChoice costReductionChoice(CastContext ctx, CastOrigin origin,
                                                    List<UUID> additionalCostSacrificePermanentIds,
                                                    int effectiveXValue) {
        GameData gameData = ctx.gameData();
        int cardIndex = ctx.cardIndex();
        UUID playerId = ctx.player().getId();
        List<Card> handEarly = origin.handEarly();
        // The creatures a spell sacrifices, or the permanents it removes counters from, to reduce its cost are the
        // optional additional cost it names under its ADDITIONAL part (Torgaar, Hierophant Bio-Titan).
        List<UUID> costReductionSacrificeIds = additionalCostSacrificePermanentIds;
        gameData.castInProgress.sacrificedPermanentIds.clear();
        // A modal double-faced card's sacrifice-for-cost-reduction belongs to the face being cast, so
        // the front face never accepts sacrifices that only the back face offers.
        Card sacrificeReductionFace = handEarly.get(cardIndex).isModalDoubleFaced()
                && handEarly.get(cardIndex).getBackFaceCard() != null && effectiveXValue == 1
                ? handEarly.get(cardIndex).getBackFaceCard() : handEarly.get(cardIndex);
        boolean hasSacrificeForCostReduction = !costReductionSacrificeIds.isEmpty()
                && sacrificeReductionFace.getStaticEffects().stream()
                        .anyMatch(SacrificeCreaturesForCostReductionEffect.class::isInstance);
        RemoveCountersForCostReductionEffect counterCostReductionEffect =
                additionalSpellCostService.findRemoveCountersForCostReductionEffect(handEarly.get(cardIndex));
        boolean hasCounterRemovalForCostReduction = !costReductionSacrificeIds.isEmpty()
                && counterCostReductionEffect != null;
        boolean hasCostReduction = hasSacrificeForCostReduction || hasCounterRemovalForCostReduction;
        if (hasSacrificeForCostReduction) {
            gameData.playerBattlefields.getOrDefault(playerId, List.of()).stream()
                    .filter(permanent -> costReductionSacrificeIds.contains(permanent.getId()))
                    .map(permanent -> permanent.getCard().getId())
                    .forEach(gameData.castInProgress.sacrificedPermanentIds::add);
        }
        return new CostReductionChoice(costReductionSacrificeIds, sacrificeReductionFace, hasSacrificeForCostReduction,
                counterCostReductionEffect, hasCounterRemovalForCostReduction, hasCostReduction);
    }

    /**
     * The alternative cost the cast pays (CR 601.2b, 118.9a), and what follows from it for every later step. A
     * battlefield or "next spell" cost chosen for a forced cast becomes the announced one here, which the attempt
     * puts back when it ends. Rejects an X other than zero with a discard or collect evidence cost.
     */
    private AlternativeCostChoice chooseAlternativeCost(CastContext ctx, CastOrigin origin, int effectiveXValue) {
        GameData gameData = ctx.gameData();
        int cardIndex = ctx.cardIndex();
        UUID playerId = ctx.player().getId();
        boolean forceAlternateCost = ctx.forceAlternateCostRequested();
        boolean adventure = ctx.adventure();
        CastRequest castRequest = ctx.request();
        CastSource castSource = origin.castSource();
        List<Card> handEarly = origin.handEarly();
        // The alternative cost of the card's own this cast pays (CR 601.2b, 118.9a): the one its caster named, else
        // the one a forced cast that names none falls back to. Another one rules out the printed one's payments and
        // every other alternative route. Naming the mana cost names none.
        String announcedAlternativeCostId = gameData.castAnnouncesManaCost() ? null
                : gameData.announcedAlternativeCostId;
        if (announcedAlternativeCostId != null) {
            forceAlternateCost = true;
        }
        // Only the face being cast is evaluated for how it can be cast (CR 712.8c), an Adventure's alone (CR 716.3a).
        Card adventureCastFace = adventure
                ? CastingPermissionService.adventureSpellCharacteristics(handEarly.get(cardIndex)) : null;
        Card handCastFace = adventureCastFace != null ? adventureCastFace
                : modalDoubleFacedCastFace(handEarly.get(cardIndex), effectiveXValue);
        HandAlternativeCost chosenAlternativeCost = chooseHandAlternativeCost(
                castAlternativeCosts(gameData, playerId, handCastFace, effectiveXValue), announcedAlternativeCostId,
                forceAlternateCost);
        HandAlternativeCost.Source chosenAlternativeCostSource = chosenAlternativeCost == null ? null
                : chosenAlternativeCost.source();
        // What the alternative cost the cast pays takes, each read from the payment of its own part (CR 601.2h).
        AlternativeCostObjects alternativeObjects = AlternativeCostObjects.of(chosenAlternativeCost, castRequest);
        List<UUID> alternateCostSacrificePermanentIds = alternativeObjects.permanents();
        boolean payingUnprintedAlternativeCost = chosenAlternativeCost != null && !chosenAlternativeCost.isPrinted();
        // A permanent's or a "next spell" permission's cost replaces the mana cost in the spell's mana payment, so the
        // cast is otherwise an ordinary one (CR 118.9).
        boolean choosingBattlefieldAlternativeCost = chosenAlternativeCost != null
                && chosenAlternativeCost.paidAsManaPayment();
        if (choosingBattlefieldAlternativeCost) {
            // A forced cast's only cost is the one the mana payment pays, as though it was named.
            gameData.announcedAlternativeCostId = chosenAlternativeCost.id();
        }
        // The card's own printed alternative cost, read from its normal characteristics, which an Adventure cast
        // doesn't have (CR 716.3a); another alternative cost the cast pays rules it out too (CR 118.9a).
        boolean readsCardPrintedAlternativeCost = !payingUnprintedAlternativeCost && !adventure;
        boolean hasBestowCost = handEarly.get(cardIndex).getCastingOption(BestowCast.class).isPresent();
        boolean usingBestowCost = hasBestowCost && chosenAlternativeCostSource == HandAlternativeCost.Source.BESTOW;
        boolean usingGrantedProwl = chosenAlternativeCostSource == HandAlternativeCost.Source.GRANTED_PROWL;
        boolean usingGrantedBlitz = chosenAlternativeCostSource == HandAlternativeCost.Source.GRANTED_BLITZ;
        boolean usingGrantedAlternateCast = chosenAlternativeCostSource == HandAlternativeCost.Source.PERPETUAL
                || chosenAlternativeCostSource == HandAlternativeCost.Source.GRANTED_EVOKE
                || chosenAlternativeCostSource == HandAlternativeCost.Source.GRANTED_WEB_SLINGING;
        boolean usingGrantedEvoke = usingGrantedAlternateCast && chosenAlternativeCost.evoke();
        boolean usingGrantedFreerunning =
                chosenAlternativeCostSource == HandAlternativeCost.Source.GRANTED_FREERUNNING;
        boolean usingGrantedDiscardAlternativeCost =
                chosenAlternativeCostSource == HandAlternativeCost.Source.GRANTED_DISCARD;
        if (usingGrantedDiscardAlternativeCost && effectiveXValue != 0
                && gameData.baseManaCostOf(handCastFace) != null
                && gameData.baseManaCostOf(handCastFace).contains("X")) {
            throw new IllegalStateException("X must be zero when discarding instead of paying the mana cost");
        }
        CollectEvidenceCost collectEvidenceAlternativeCost =
                chosenAlternativeCostSource == HandAlternativeCost.Source.GRANTED_COLLECT_EVIDENCE
                        ? (CollectEvidenceCost) chosenAlternativeCost.nonManaCost() : null;
        boolean usingCollectEvidenceAlternativeCost = collectEvidenceAlternativeCost != null;
        if (usingCollectEvidenceAlternativeCost && effectiveXValue != 0
                && gameData.baseManaCostOf(handCastFace) != null
                && gameData.baseManaCostOf(handCastFace).contains("X")) {
            throw new IllegalStateException("X must be zero when collecting evidence instead of paying the mana cost");
        }
        Integer alternativeCostDiscardHandCardIndex = usingGrantedDiscardAlternativeCost
                ? alternativeObjects.discardFirst() : null;
        boolean usingAlternateCost = usingBestowCost
                || forceAlternateCost && !choosingBattlefieldAlternativeCost
                || usingGrantedProwl
                || usingGrantedBlitz
                || usingGrantedAlternateCast
                || usingGrantedFreerunning
                || usingCollectEvidenceAlternativeCost
                || usingGrantedDiscardAlternativeCost;
        // A resolution cast for the card's own alternative cost (a reverse miracle) has that cost paid too (CR 118.9).
        boolean paysOwnResolutionAlternativeCost = castSource != null && castSource.resolution() != null
                && castSource.resolution().ownAlternativeCost();
        // "If its [spectacle, awaken, surge, ...] cost was paid" (CastForAlternateCost) and evoke's sacrifice read the
        // card's own alternative cost; another one the card has doesn't pay it (CR 118.9a).
        boolean usingPrintedAlternativeCost = usingAlternateCost && !payingUnprintedAlternativeCost;
        // A card's own graveyard cast cost (mayhem, escape) is its own alternative cost too, though the spell's mana
        // payment pays it: "if its [mayhem] cost was paid" reads it (CR 702.187b).
        boolean paysCardsOwnAlternativeCost = usingPrintedAlternativeCost
                || chosenAlternativeCostSource == HandAlternativeCost.Source.GRAVEYARD_CAST;
        boolean usingWarpAlternativeCost = chosenAlternativeCostSource == HandAlternativeCost.Source.GRANTED_WARP;
        // A spell cast for an alternative cost it doesn't have printed on it doesn't have that cost paid for "if its
        // [keyword] cost was paid"; bestow is its own.
        boolean grantedAlternativeCostPaid = usingAlternateCost && payingUnprintedAlternativeCost && !usingBestowCost;
        return new AlternativeCostChoice(chosenAlternativeCost, chosenAlternativeCostSource, alternativeObjects,
                alternateCostSacrificePermanentIds, payingUnprintedAlternativeCost, choosingBattlefieldAlternativeCost,
                readsCardPrintedAlternativeCost, usingBestowCost, usingGrantedProwl, usingGrantedBlitz,
                usingGrantedAlternateCast, usingGrantedEvoke, usingGrantedFreerunning,
                usingGrantedDiscardAlternativeCost, collectEvidenceAlternativeCost, usingCollectEvidenceAlternativeCost,
                alternativeCostDiscardHandCardIndex, usingAlternateCost, paysOwnResolutionAlternativeCost,
                usingPrintedAlternativeCost, paysCardsOwnAlternativeCost, usingWarpAlternativeCost,
                grantedAlternativeCostPaid);
    }

    /**
     * The face the cast puts on the stack and the permission it is cast under (CR 601.2a, 712.8c): face down,
     * a modal double-faced card's back, transformed, an aftermath half or a bestowed Aura. Checks the cast's timing,
     * its source's permission, the life a resolution cast's price includes, the hand and commander restrictions and
     * flash, and notes a flash surcharge the cast pays. Stops the cast to ask its alternative cost, an unnamed source
     * cost or its open announcement steps before any of the restriction checks.
     */
    private CastFaceChoice chooseCastFace(CastContext ctx, CastOrigin origin, AlternativeCostChoice alternative,
                                          int effectiveXValue, List<UUID> targetIds) {
        GameData gameData = ctx.gameData();
        Player player = ctx.player();
        int cardIndex = ctx.cardIndex();
        Integer xValue = ctx.xValue();
        Integer modalXValue = ctx.modalXValue();
        boolean adventure = ctx.adventure();
        CastRequest castRequest = ctx.request();
        UUID playerId = ctx.player().getId();
        ManaPool casterPool = origin.casterPool();
        boolean commandCast = origin.commandCast();
        Zone castSourceZone = origin.castSourceZone();
        CastSource castSource = origin.castSource();
        List<Card> handEarly = origin.handEarly();
        HandAlternativeCost chosenAlternativeCost = alternative.chosenAlternativeCost();
        HandAlternativeCost.Source chosenAlternativeCostSource = alternative.chosenAlternativeCostSource();
        boolean payingUnprintedAlternativeCost = alternative.payingUnprintedAlternativeCost();
        boolean choosingBattlefieldAlternativeCost = alternative.choosingBattlefieldAlternativeCost();
        boolean readsCardPrintedAlternativeCost = alternative.readsCardPrintedAlternativeCost();
        boolean usingBestowCost = alternative.usingBestowCost();
        boolean usingAlternateCost = alternative.usingAlternateCost();
        Card physicalHandCard = handEarly.get(cardIndex);
        Map<UUID, Long> graveyardCandidatesBeforeCosts = gameData.playerGraveyards
                .getOrDefault(playerId, List.of()).stream().collect(java.util.stream.Collectors.toMap(
                        Card::getId, candidate -> gameData.graveyardEntryVersion(candidate.getId())));
        targetLegalityService.validateGraveyardChoicePowerLimit(
                gameData, physicalHandCard, targetIds, physicalHandCard.getCastingCostsAndSpellEffects());
        if (casterPool != null && gameQueryService.canSpendManaAsAnyColorToCastCard(
                gameData, playerId, physicalHandCard)) {
            manaSpendRules.allowForCast(gameData, playerId,
                    ManaSpendPermissions.of(AnyManaSpending.AS_THOUGH_ANY_COLOR));
        }
        boolean castingFaceDown = usingAlternateCost && readsCardPrintedAlternativeCost
                && physicalHandCard.getMorphCost() != null;
        if (castingFaceDown && !(castSource != null
                ? canCastWithTimingFromSource(gameData, playerId,
                        CastingPermissionService.faceDownSpellCharacteristics(physicalHandCard), 0)
                : castingPermissionService.canCastFaceDownWithTiming(gameData, playerId, physicalHandCard))) {
            throw new IllegalStateException("Card is not playable");
        }
        boolean selectingModalBackFace = physicalHandCard.isModalDoubleFaced()
                && physicalHandCard.getBackFaceCard() != null
                && effectiveXValue == 1;
        // A cast transformed (CR 702.146a, More Than Meets the Eye) is its back face alone (CR 712.8a, 712.8c): its
        // printed alternative cost says so, the disturb cost of a cast from a graveyard, or the effect casting it
        // (a defeated Siege's, CR 310.12b).
        boolean castingTransformedByEffect = castSource != null && castSource.resolution() != null
                && castSource.resolution().castsTransformed()
                && CastAnnouncer.transformedCharacteristics(physicalHandCard) != null;
        boolean castingTransformedAlternateCost = usingAlternateCost && readsCardPrintedAlternativeCost
                && physicalHandCard.getCastingOption(AlternateHandCast.class)
                .map(AlternateHandCast::castTransformed)
                .orElse(false)
                || chosenAlternativeCostSource == HandAlternativeCost.Source.DISTURB
                && physicalHandCard.getBackFaceCard() != null
                || castingTransformedByEffect;
        if (adventure && (physicalHandCard.getBackFaceCard() == null
                || physicalHandCard.getCastingOption(AdventureCast.class).isEmpty())) {
            throw new IllegalStateException("Card does not have an Adventure face");
        }
        // An aftermath half cast from a graveyard is that half alone (CR 702.127a, 709.3a).
        boolean castingAftermathHalf = castsAftermathHalf(gameData, playerId, physicalHandCard);
        Card handCardForTiming = adventure
                ? physicalHandCard.getBackFaceCard()
                : selectingModalBackFace || castingTransformedAlternateCost
                ? physicalHandCard.getBackFaceCard()
                : castingAftermathHalf ? physicalHandCard.graveyardCastHalf()
                : physicalHandCard;
        if (usingBestowCost) {
            handCardForTiming = bestowRuntimeCopyForHandCast(new ArrayList<>(List.of(physicalHandCard)), 0);
            if (!canCastWithTimingFromSource(gameData, playerId, handCardForTiming, 0)) {
                throw new IllegalStateException("Card is not playable");
            }
        }
        Integer sourcePermissionX = modalXValue != null ? modalXValue
                : selectingModalBackFace ? Integer.valueOf(0) : xValue;
        // A spell may begin to be cast only if the zone it is cast from lets the face be cast from it, nothing
        // prohibits it and now is a time it may be cast (CR 601.3), judged by the face, half or Adventure cast
        // (CR 709.3a, 712.8c, 716.3a) before any choice the cast announces; its targets and costs are judged with what
        // it announces. A cast from the hand or the command zone asks it first; a cast from another zone once its
        // source has found the card and the permission that lets it be cast from there. A land played isn't cast.
        boolean judgedAsSpell = !(handCardForTiming.hasType(CardType.LAND) && !castingFaceDown);
        CastCandidate candidate = new CastCandidate(playerId, castingFaceDown
                ? CastingPermissionService.faceDownSpellCharacteristics(physicalHandCard)
                : selectedModeTimingCharacteristics(handCardForTiming, effectiveXValue),
                castSource != null ? castSourceZone : commandCast ? Zone.COMMAND : Zone.HAND,
                castSource instanceof CastSource.Hand hand ? hand.ownerId()
                        : castSource != null ? playerId : handOwnerOf(gameData, playerId), castSource);
        int legalityX = castSource == null ? effectiveXValue : sourcePermissionX == null ? 0 : sourcePermissionX;
        Runnable checkCastLegality = () -> {
            if (judgedAsSpell) {
                castLegality.check(gameData, candidate, legalityX);
            }
        };
        if (castSource == null) {
            checkCastLegality.run();
        }
        if (!judgedAsSpell && handCardForTiming.isCastOnlyFromGraveyard() && castSourceZone != Zone.GRAVEYARD) {
            throw new IllegalStateException("Card cannot be cast from hand");
        }
        SourceCastUse sourceUse = castSource == null ? null : checkSourceCast(gameData, player, castSource,
                castingFaceDown ? CastingPermissionService.faceDownSpellCharacteristics(physicalHandCard)
                        : handCardForTiming, castingFaceDown, chosenAlternativeCost,
                sourcePermissionX == null ? 0 : sourcePermissionX, sourcePermissionX, castRequest, checkCastLegality);
        // The life a resolution cast's price includes is paid with it, so its caster must be able to pay it (CR 119.4).
        int priceLife = resolutionPriceLife(gameData, playerId);
        if (priceLife > 0 && (gameData.getLife(playerId) < priceLife
                || !gameQueryService.canPlayerLoseLife(gameData, playerId)
                || !gameQueryService.canPayLifeForCosts(gameData))) {
            throw new IllegalStateException("Not enough life to pay the cast's cost");
        }
        if (asksResolutionCastCost(gameData, playerId, castSource, castSourceZone, physicalHandCard,
                handCardForTiming, castingFaceDown, sourceUse != null && sourceUse.freePlay(),
                chosenAlternativeCost)) {
            throw new CastStoppedForAlternativeCost(handCardForTiming, castSourceZone);
        }
        if (!castRequest.openSteps().isEmpty()) {
            String resolutionCastCostId = gameData.resolutionCastAlternativeCostIds.get(physicalHandCard.getId());
            castAnnouncer.announceCosts(gameData, playerId, castSourceZone, physicalHandCard, handCardForTiming,
                    castRequest, castingFaceDown, !castingFaceDown && (sourceUse == null || !sourceUse.freePlay())
                            && chosenAlternativeCost == null && (resolutionCastCostId == null
                            || HandAlternativeCost.MANA_COST_ID.equals(resolutionCastCostId)),
                    !castingFaceDown && sourceUse != null && sourceUse.freePlay() && chosenAlternativeCost == null
                            && priceIncludesX(sourceUse.replacementManaCost())
                            ? sourceUse.replacementManaCost() : null);
        }
        if (castSource != null && !castingFaceDown) {
            UnnamedCastCost unnamed = unnamedSourceCastCost(gameData, playerId, handCardForTiming, castRequest);
            if (unnamed != null) {
                throw new CastStoppedForUnnamedCost(unnamed);
            }
        }
        boolean sourceFreePlay = sourceUse != null && sourceUse.freePlay();
        // A free play, or life or energy paid rather than the mana cost, pays no mana for the spell's own cost.
        boolean ownManaCostUnpaid = sourceFreePlay || choosingBattlefieldAlternativeCost
                && chosenAlternativeCost.cast().getCost(ManaCastingCost.class).isEmpty();
        if (!commandCast && castSource == null && handCardForTiming.hasType(CardType.LAND) && !castingFaceDown) {
            landPlayLegality.check(gameData, new CastCandidate(playerId, handCardForTiming, Zone.HAND,
                    handOwnerOf(gameData, playerId)));
        }
        // A cast made while an effect resolves ignores only the timing its card type sets (CR 608.2g; Electrodominance's
        // ruling): the card's own "cast this spell only during ..." still applies.
        boolean resolutionCast = isResolutionCast(gameData, playerId);

        // A flash permission that comes with the printed alternative cost doesn't come with another one. A cast made
        // while an effect resolves needs no flash, so it needs no alternative cost for one either.
        if (!resolutionCast && (!usingAlternateCost || payingUnprintedAlternativeCost)
                && castingPermissionService.flashTimingRequiresAlternateCast(
                gameData, playerId, handEarly.get(cardIndex))
                && !(castSource instanceof CastSource.LibraryTop
                && castingPermissionService.hasTopLibraryFlashGrant(gameData, playerId, handCardForTiming))) {
            throw new IllegalStateException("Card is not playable");
        }
        // The card's own "as though it had flash if you pay {N} more" adds {N} to whatever cost the cast pays when it is
        // what lets the card be cast now (CR 601.2f).
        if (!resolutionCast && !castingFaceDown
                && castingPermissionService.flashSurcharge(gameData, playerId, handCardForTiming) > 0
                && !(castSource instanceof CastSource.LibraryTop
                && castingPermissionService.hasTopLibraryFlashGrant(gameData, playerId, handCardForTiming))) {
            gameData.castInProgress.flashSurchargeCardId = handCardForTiming.getId();
        }

        // A commander an effect casts while it resolves was checked against that effect above.
        if (commandCast && castSource == null && (handCardForTiming.hasType(CardType.LAND)
                || !gameQueryService.canCastSpellFromZone(gameData, handCardForTiming, Zone.COMMAND, playerId))) {
            throw new IllegalStateException("Commander cannot be cast now");
        }
        return new CastFaceChoice(physicalHandCard, graveyardCandidatesBeforeCosts, castingFaceDown,
                selectingModalBackFace, castingTransformedByEffect, castingTransformedAlternateCost,
                castingAftermathHalf, handCardForTiming, sourceUse, sourceFreePlay, ownManaCostUnpaid);
    }

    /**
     * The player whose hand {@code playerId} casts or plays from now: another player's while Sen Triplets lets them play
     * from it, otherwise their own.
     */
    private static UUID handOwnerOf(GameData gameData, UUID playerId) {
        return gameData.isForeignHandPlay(playerId) ? gameData.foreignHandOwnerId : playerId;
    }

    /**
     * The card the cast puts on the stack: a bestow, prototype, evoke or splice runtime copy, the Adventure, modal back
     * face, transformed face or aftermath half it casts, with the hand-cast option the alternative cost it pays comes
     * from. Checks the targets an alternative cost needs or allows and the targets a gift allows, then works out X and
     * checks the timing of the chosen face again.
     */
    private PreparedSpell prepareSpell(CastContext ctx, CastOrigin origin, AlternativeCostChoice alternative,
                                   CastFaceChoice face, int effectiveXValue, List<UUID> targetIds,
                                   List<Integer> spliceHandCardIndices) {
        GameData gameData = ctx.gameData();
        int cardIndex = ctx.cardIndex();
        UUID targetId = ctx.targetId();
        boolean kicked = ctx.kicked();
        boolean adventure = ctx.adventure();
        boolean giftPromised = ctx.giftPromised();
        UUID playerId = ctx.player().getId();
        Card physicalSourceCard = origin.physicalSourceCard();
        HandAlternativeCost chosenAlternativeCost = alternative.chosenAlternativeCost();
        HandAlternativeCost.Source chosenAlternativeCostSource = alternative.chosenAlternativeCostSource();
        boolean payingUnprintedAlternativeCost = alternative.payingUnprintedAlternativeCost();
        boolean choosingBattlefieldAlternativeCost = alternative.choosingBattlefieldAlternativeCost();
        boolean readsCardPrintedAlternativeCost = alternative.readsCardPrintedAlternativeCost();
        boolean usingBestowCost = alternative.usingBestowCost();
        boolean usingGrantedEvoke = alternative.usingGrantedEvoke();
        boolean usingGrantedDiscardAlternativeCost = alternative.usingGrantedDiscardAlternativeCost();
        boolean usingCollectEvidenceAlternativeCost = alternative.usingCollectEvidenceAlternativeCost();
        boolean usingAlternateCost = alternative.usingAlternateCost();
        boolean usingPrintedAlternativeCost = alternative.usingPrintedAlternativeCost();
        boolean paysCardsOwnAlternativeCost = alternative.paysCardsOwnAlternativeCost();
        boolean usingWarpAlternativeCost = alternative.usingWarpAlternativeCost();
        Card physicalHandCard = face.physicalHandCard();
        boolean castingFaceDown = face.castingFaceDown();
        boolean selectingModalBackFace = face.selectingModalBackFace();
        boolean castingTransformedByEffect = face.castingTransformedByEffect();
        boolean castingTransformedAlternateCost = face.castingTransformedAlternateCost();
        boolean castingAftermathHalf = face.castingAftermathHalf();
        List<Card> hand = gameData.castingSourceCards(playerId);
        List<Card> effectiveHand = new ArrayList<>(hand);
        effectiveHand.set(cardIndex, physicalHandCard);
        Card bestowOriginalCard = usingBestowCost ? physicalSourceCard : null;
        boolean usingPrototypeCost = usingAlternateCost && !usingBestowCost && readsCardPrintedAlternativeCost
                && physicalHandCard.getCastingOption(AlternateHandCast.class)
                .map(AlternateHandCast::isPrototype)
                .orElse(false);
        Card preparedCard = usingBestowCost
                ? bestowRuntimeCopyForHandCast(effectiveHand, cardIndex)
                : usingPrototypeCost
                ? prototypeRuntimeCopyForHandCast(effectiveHand, cardIndex)
                : modalRuntimeCopyForHandCast(effectiveHand, cardIndex);
        if (usingGrantedEvoke) {
            // Evoke's triggered half (CR 702.74a); a plain "rather than pay this spell's mana cost" has none.
            preparedCard = preparedCard.createRuntimeCopy();
            preparedCard.addTrigger(Triggers.enters(ObjectRelation.THIS), new SacrificeSelfIfEvokedEffect());
            effectiveHand.set(cardIndex, preparedCard);
        }
        if (!spliceHandCardIndices.isEmpty()) {
            preparedCard = preparedCard.createRuntimeCopy();
            preparedCard.setAllowSharedTargets(true);
            effectiveHand.set(cardIndex, preparedCard);
        }
        boolean playingModalBackLand = selectingModalBackFace
                && preparedCard.getBackFaceCard().hasType(CardType.LAND);
        final Card card = adventure || playingModalBackLand ? preparedCard.getBackFaceCard()
                : (chosenAlternativeCostSource == HandAlternativeCost.Source.DISTURB || castingTransformedByEffect)
                && castingTransformedAlternateCost
                ? preparedCard.createRuntimeCopyWithFace(preparedCard.getBackFaceCard())
                : castingAftermathHalf ? preparedCard.createRuntimeCopyWithFace(preparedCard.graveyardCastHalf())
                : preparedCard;
        final String printedManaCost = card == null ? null : printedManaCostOf(card);
        if (card == null) {
            throw new IllegalStateException("Card does not have an Adventure face");
        }
        AlternateHandCast alternateHandCast = usingWarpAlternativeCost
                ? new AlternateHandCast(List.of(new ManaCastingCost("{0}")))
                : usingBestowCost || usingCollectEvidenceAlternativeCost || choosingBattlefieldAlternativeCost
                ? null
                : payingUnprintedAlternativeCost
                ? chosenAlternativeCost.cast()
                : card.getCastingOption(AlternateHandCast.class).orElse(null);
        // Only one alternative cost applies to a spell (CR 118.9a). These are paid instead of the hand-cast option
        // above, so with any of them that option's cost wasn't the one paid.
        boolean payingAlternateHandCast = usingAlternateCost && alternateHandCast != null
                && !choosingBattlefieldAlternativeCost && !usingBestowCost
                && !usingGrantedDiscardAlternativeCost && !usingCollectEvidenceAlternativeCost;
        // A cast using web-slinging (CR 702.188a): the card's own, or the one a permanent gives it.
        final boolean castUsingWebSlinging = payingAlternateHandCast
                && (chosenAlternativeCostSource == HandAlternativeCost.Source.GRANTED_WEB_SLINGING
                || !payingUnprintedAlternativeCost && card.getKeywords().contains(Keyword.WEB_SLINGING));
        final AlternativeCostKind alternativeCostKind = !payingAlternateHandCast ? null
                // CR 702.152a: a blitz cost, printed or granted (Henzie).
                : alternateHandCast.blitz() ? AlternativeCostKind.BLITZ
                // CR 702.109a: the dash cost is a dash card's own alternative cost, not a granted one.
                : card.getKeywords().contains(Keyword.DASH)
                        && alternateHandCast == card.getCastingOption(AlternateHandCast.class).orElse(null)
                ? AlternativeCostKind.DASH
                : null;
        if (usingAlternateCost) {
            int declaredTargetCount = targetIds.size() + (targetId == null ? 0 : 1);
            if (usingPrintedAlternativeCost
                    && declaredTargetCount < card.getMinTargetsWhenCastForAlternateCost()) {
                throw new IllegalStateException("Spell requires additional targets when cast for its alternate cost");
            }
            Optional.ofNullable(alternateHandCast)
                    .map(AlternateHandCast::alternateTargetFilter)
                    .ifPresent(card::setCastTimeTargetFilter);
            if (alternateHandCast != null && alternateHandCast.mutate()) {
                if (!targetIds.isEmpty()) {
                    throw new IllegalStateException("Mutate requires exactly one target creature");
                }
                mutationSupport.validateCastTarget(gameData, card, playerId, targetId);
            }
        }
        if (!paysCardsOwnAlternativeCost && card.getSpellTargetGroups().stream()
                .anyMatch(group -> card.isTargetGroupOnlyForAlternateCost(group.getIndex()))) {
            int ordinaryMaxTargets = card.getSpellTargetGroups().stream()
                    .mapToInt(group -> card.isTargetGroupOnlyForAlternateCost(group.getIndex())
                            ? 0 : group.getMaxTargets())
                    .sum();
            boolean unboundCounterTarget = card.getSpellEffects().stream()
                    .anyMatch(effect -> effect instanceof CounterSpellEffect && !card.hasEffectTargetIndex(effect));
            if (unboundCounterTarget) {
                ordinaryMaxTargets++;
            }
            if (targetIds.size() + (targetId == null ? 0 : 1) > ordinaryMaxTargets) {
                throw new IllegalStateException("These targets require the alternate casting cost");
            }
        }
        gameData.endSpellChanges(card.getId());
        boolean hasGiftChoice = card.getStaticEffects().stream()
                .anyMatch(GiftEffect.class::isInstance);
        if (giftPromised && !hasGiftChoice) {
            throw new IllegalStateException("Gift was promised for a card without Gift");
        }
        if (hasGiftChoice && !giftPromised && targetId != null) {
            // Targets a spell asks for only if its gift was promised are ignored when it isn't
            // (Wildfire Howl's "1 damage to any target"). The multi-target validation already caps a
            // target list; a lone target bypasses it, so the cap is checked here.
            int maxTargetsWithoutGift = card.getStaticEffects().stream()
                    .filter(GiftEffect.class::isInstance)
                    .map(GiftEffect.class::cast)
                    .mapToInt(GiftEffect::maxTargetsWithoutGift)
                    .min()
                    .orElse(Integer.MAX_VALUE);
            if (targetIds.size() + 1 > maxTargetsWithoutGift) {
                throw new IllegalStateException("These targets require the gift to be promised");
            }
        }
        effectiveXValue = resolveCastTimeXValue(gameData, card, playerId, effectiveXValue);
        boolean xOnlyInUnpaidKicker = !kicked && (gameData.manaCostOf(card) == null
                || !gameData.manaCostOf(card).hasX()) && findKickerEffect(gameData, card) != null;
        validateXValueCap(gameData, card, playerId, effectiveXValue, !xOnlyInUnpaidKicker);
        // A split card's chosen half decides the timing (e.g. an instant half of a sorcery // instant card).
        Card timingCharacteristics = selectedModeTimingCharacteristics(card, effectiveXValue);
        if (!castingFaceDown && !isCastDuringWordOfCommandResolution(gameData, playerId, card)
                && !canCastWithTimingFromSource(gameData, playerId, timingCharacteristics, effectiveXValue)) {
            throw new IllegalStateException("Card is not playable");
        }
        return new PreparedSpell(hand, bestowOriginalCard, preparedCard, playingModalBackLand, card, printedManaCost,
                alternateHandCast, castUsingWebSlinging, alternativeCostKind, effectiveXValue);
    }

    /**
     * The modes and additional costs of the spell (CR 601.2b): takes the spell's additional costs out of its effects,
     * checks the casualty creatures, reveals the spliced cards, prices escalate, tiered, spree, multikicker and other
     * repeated costs, and records the objects the additional costs name. Then unwraps the chosen modes, which may
     * change X, extracts the additional costs again for the chosen alternative, picks the face cast, checks that a
     * chosen mode with its own cost can be paid, applies overload, works out the final X and checks the announced
     * division of damage (CR 601.2d) and the restrictions that read X.
     *
     * @param effectiveXValue         the cast's X as announced, before the modes are unwrapped
     * @param targetIds               the announced targets, which a divided-damage spell with more target groups
     *                                prefixes with the targets its damage is divided among
     * @param repeatedAdditionalCosts the announced repetitions of a repeatable cost, cleared once multikicker's
     *                                payments are checked against the extra targets
     */
    private SpellChoices chooseModesAndAdditionalCosts(CastContext ctx, CastOrigin origin,
                                                       AlternativeCostChoice alternative, CastFaceChoice face,
                                                       PreparedSpell prepared, int effectiveXValue,
                                                       List<UUID> targetIds, List<String> repeatedAdditionalCosts) {
        GameData gameData = ctx.gameData();
        Player player = ctx.player();
        UUID playerId = player.getId();
        UUID targetId = ctx.targetId();
        Map<UUID, Integer> damageAssignments = ctx.damageAssignments();
        boolean kicked = ctx.kicked();
        Integer modalXValue = ctx.modalXValue();
        boolean overloaded = ctx.overloaded();
        boolean adventure = ctx.adventure();
        CastRequest castRequest = ctx.request();
        UUID sacrificePermanentId = ctx.additional().permanent();
        List<Integer> exileGraveyardCardIndices = ctx.additional().graveyardCards();
        Integer discardHandCardIndex = ctx.additional().handCard();
        UUID beholdPermanentId = ctx.additional().beholdPermanent();
        Integer beholdHandCardIndex = ctx.additional().beholdHandCard();
        CardSubtype beholdChosenSubtype = ctx.beholdChosenSubtype();
        UUID chosenAdditionalCostObjectId = ctx.chosenAdditionalCostObjectId();
        Map<Integer, Integer> additionalCostSides = ctx.additional().sides();
        List<UUID> convokeCreatureIds = ctx.convokeCreatureIds() == null ? List.of() : ctx.convokeCreatureIds();
        List<UUID> conspireCreatureIds = ctx.conspireCreatureIds() == null ? List.of() : ctx.conspireCreatureIds();
        List<Integer> spliceHandCardIndices = ctx.spliceHandCardIndices() == null
                ? List.of() : ctx.spliceHandCardIndices();
        List<UUID> imposedSacrificePermanentIds = ctx.imposedSacrificePermanentIds() == null
                ? List.of() : ctx.imposedSacrificePermanentIds();
        List<UUID> additionalCostSacrificePermanentIds = ctx.additional().permanents() == null
                ? List.of() : ctx.additional().permanents();
        List<Integer> discardHandCardIndices = ctx.additional().handCards() == null
                ? List.of() : ctx.additional().handCards();
        List<UUID> beholdPermanentIds = ctx.additional().beholdPermanents() == null
                ? List.of() : ctx.additional().beholdPermanents();
        List<Integer> beholdHandCardIndices = ctx.additional().beholdHandCards() == null
                ? List.of() : ctx.additional().beholdHandCards();
        Zone castSourceZone = origin.castSourceZone();
        CastSource castSource = origin.castSource();
        int handCostIndex = origin.handCostIndex();
        Card physicalSourceCard = origin.physicalSourceCard();
        AlternativeCostObjects alternativeObjects = alternative.alternativeObjects();
        List<UUID> alternateCostSacrificePermanentIds = alternative.alternateCostSacrificePermanentIds();
        boolean choosingBattlefieldAlternativeCost = alternative.choosingBattlefieldAlternativeCost();
        CollectEvidenceCost collectEvidenceAlternativeCost = alternative.collectEvidenceAlternativeCost();
        boolean usingCollectEvidenceAlternativeCost = alternative.usingCollectEvidenceAlternativeCost();
        boolean usingAlternateCost = alternative.usingAlternateCost();
        boolean paysCardsOwnAlternativeCost = alternative.paysCardsOwnAlternativeCost();
        boolean castingFaceDown = face.castingFaceDown();
        boolean selectingModalBackFace = face.selectingModalBackFace();
        boolean castingTransformedAlternateCost = face.castingTransformedAlternateCost();
        boolean sourceFreePlay = face.sourceFreePlay();
        Card preparedCard = prepared.preparedCard();
        boolean playingModalBackLand = prepared.playingModalBackLand();
        final Card card = prepared.card();
        List<Integer> dividedDamageTargetGroupSizes = List.of();
        int extraTargetCount = Math.max(0, targetIds.size() - 1);
        int perTargetCost = card.getAdditionalCostPerExtraTarget() * extraTargetCount;
        boolean hasXCost = gameData.manaCostOf(card) != null && gameData.manaCostOf(card).hasX();
        String perTargetManaCost = repeatAdditionalTargetManaCost(card, extraTargetCount);
        List<CardEffect> filteredSpellEffects = new ArrayList<>(card.getCastingCostsAndSpellEffects());
        if (castSourceZone != Zone.GRAVEYARD) {
            filteredSpellEffects.removeIf(effect -> effect instanceof ExileCardsFromGraveyardCost cost
                    && cost.onlyFromGraveyard());
            filteredSpellEffects.removeIf(effect -> effect instanceof BeholdCost cost
                    && !cost.optional() && !cost.chosenCreatureType());
        }
        boolean hasCreatureSpellAdditionalCountersCost = additionalSpellCostService
                .hasCreatureSpellAdditionalCountersCost(gameData, playerId, card);
        List<CardEffect> preliminarySpellEffects = new ArrayList<>(filteredSpellEffects);
        Card zeroCostFace = modalDoubleFacedCastFace(card, effectiveXValue);
        boolean includeBaseManaReduction = usingAlternateCost
                || castFaceXValue(gameData, zeroCostFace, zeroCostFace != card, effectiveXValue) != 0
                || !castingCostService.hasAlternativeZeroCostFromBattlefield(
                        gameData, playerId, zeroCostFace, castSourceZone);
        AdditionalSpellCostService.ExtractedCosts additionalCosts =
                additionalSpellCostService.extractAndRemove(gameData, playerId, card, preliminarySpellEffects,
                        includeBaseManaReduction);
        List<Integer> grantedCasualtyValues = castingCostService.spellCastingAbilityGrantValues(
                gameData, playerId, card, Keyword.CASUALTY, castSourceZone);
        List<Integer> casualtyValues = new ArrayList<>();
        List<UUID> casualtyCreatureIds = new ArrayList<>();
        for (CostPayment casualty : castRequest.costPayments()) {
            if (casualty.key().group() != CostKey.Group.CASUALTY || casualty.isEmpty()) {
                continue;
            }
            if (casualty.key().part() >= grantedCasualtyValues.size() || casualty.permanentId() == null) {
                throw new IllegalStateException("This spell has no matching casualty cost");
            }
            casualtyValues.add(grantedCasualtyValues.get(casualty.key().part()));
            casualtyCreatureIds.add(casualty.permanentId());
        }
        validateCasualtyPayments(gameData, player, card, casualtyValues, casualtyCreatureIds,
                sacrificePermanentId, convokeCreatureIds, conspireCreatureIds,
                alternateCostSacrificePermanentIds, imposedSacrificePermanentIds,
                additionalCostSacrificePermanentIds);
        List<SpliceEffect> pendingSpliceCosts = resolveAndAppendSpliceEffects(
                gameData, playerId, gameData.playerHands.get(playerId), card, handCostIndex, spliceHandCardIndices, filteredSpellEffects);
        List<UUID> spliceCostPermanentIds = pendingSpliceCosts.isEmpty() ? List.of()
                : CastCosts.splicePermanents(castCosts.imposedAndKeywordCosts(gameData, playerId, card,
                        castSourceZone), castRequest.costPayments(), pendingSpliceCosts, card.getName());
        if (card.getAdditionalCostPerExtraTarget() > 0
                && additionalCosts.repeatableManaCost() != null
                && additionalCosts.repeatableManaCost().multikicker()
                && !repeatedAdditionalCosts.isEmpty()) {
            additionalSpellCostService.repeatedAdditionalCostSuffix(
                    card, additionalCosts.repeatableManaCost(), repeatedAdditionalCosts);
            if (repeatedAdditionalCosts.size() != extraTargetCount) {
                throw new IllegalStateException("Each multikicker payment requires one additional target");
            }
            repeatedAdditionalCosts = List.of();
        }
        int escalateModeCount = additionalCosts.hasEscalate()
                ? additionalSpellCostService.countChosenModes(card, effectiveXValue) : 0;
        String tieredManaSuffix = additionalSpellCostService.tieredManaSuffix(
                additionalCosts.tieredManaCost(), effectiveXValue);
        String escalateManaSuffix = tieredManaSuffix
                + additionalSpellCostService.escalateManaSuffix(
                card, additionalCosts.escalateCost(), escalateModeCount)
                + additionalSpellCostService.repeatedAdditionalCostSuffix(
                        card, additionalCosts.repeatableManaCost(), repeatedAdditionalCosts)
                + spreeManaSuffix(additionalCosts.spreeAdditionalManaCost(),
                        filteredSpellEffects, effectiveXValue);
        // "Destroy target artifact. For each additional payment, destroy another target artifact":
        // the announced X is the number of targets the payments buy, so it must match the payments
        // actually made (one base target plus one per repetition). Only a target group whose count is
        // exactly X is bound to the payments; an X that merely caps the targets (Strength of the
        // Tajuru) or sets an amount, and spells whose repeatable cost buys no targets (Taste of
        // Paradise), leave the announced X unconstrained.
        if (additionalCosts.repeatableManaCost() != null
                && card.getTargetGroups().stream().anyMatch(spellTarget -> spellTarget.isXScaled()
                && spellTarget.getMinTargets() == spellTarget.getMaxTargets())
                && effectiveXValue != 1 + repeatedAdditionalCosts.size()) {
            throw new IllegalStateException("X must be " + (1 + repeatedAdditionalCosts.size())
                    + " for the additional costs paid");
        }
        AdditionalSpellCostService.CostSelection costSelection = new AdditionalSpellCostService.CostSelection(
                sacrificePermanentId,
                exileGraveyardCardIndices,
                discardHandCardIndex, discardHandCardIndices, escalateModeCount, handCostIndex,
                additionalCostSacrificePermanentIds, beholdPermanentId, beholdHandCardIndex,
                beholdPermanentIds, beholdHandCardIndices, beholdChosenSubtype,
                chosenAdditionalCostObjectId, additionalCostSides);
        boolean collectEvidenceCostPaid = isCollectEvidenceCostPaid(additionalCosts, costSelection);
        boolean teamworkCostPaid = isTeamworkCostPaid(additionalCosts, costSelection);
        if (usingCollectEvidenceAlternativeCost) {
            additionalSpellCostService.validateCollectEvidenceCost(gameData, player, card,
                    collectEvidenceAlternativeCost, alternativeObjects.graveyardExiles());
        }
        if (additionalCosts.beholdSelectionCost() != null
                && additionalCosts.beholdSelectionCost().alternativeManaCost() != null
                && !isBeholdCostPaid(additionalCosts, costSelection)) {
            escalateManaSuffix += additionalCosts.beholdSelectionCost().alternativeManaCost();
        }
        BeholdPowerSnapshot beholdPowerSnapshot = snapshotBeholdPower(gameData, player, additionalCosts, costSelection);

        // A permission to cast a modal card from outside the game may let it choose one more mode; a split card's
        // halves are no modes of a modal spell (CR 709.3), nor a modal double-faced card's faces (CR 712.8b).
        if (castSource instanceof CastSource.OutsideGame outside && !SplitCards.isSplitCard(card)
                && !CastAnnouncer.selectsFace(card)
                && gameData.mayChooseAdditionalModeFromOutsideGame(outside.cardId())) {
            expandOutsideGameModalModeSelection(filteredSpellEffects);
        }
        // Handle modal spells (Choose one): unwrap at cast time per MTG CR 700.2a
        boolean wasModal = filteredSpellEffects.stream().anyMatch(ChooseOneEffect::isCastersModal);
        int modeEncoding = effectiveXValue;
        filteredSpellEffects.stream()
                .filter(ChooseOneEffect::isCastersModal)
                .map(ChooseOneEffect.class::cast)
                .forEach(modal -> {
                    validateConditionalModalSelection(gameData, playerId, modal, modeEncoding,
                            kicked, collectEvidenceCostPaid, teamworkCostPaid);
                    validateModalXSelection(modal, modeEncoding, modalXValue);
                });
        int modalModeCount = filteredSpellEffects.stream()
                 .filter(ChooseOneEffect::isCastersModal)
                 .map(ChooseOneEffect.class::cast)
                 .findFirst()
                 .map(modal -> modal.decodeModeIndices(modeEncoding).size())
                 .orElse(0);
         String selectedModeManaCost = selectedModalManaCost(card, filteredSpellEffects, modeEncoding);
        // A split half keeps its own cost on the stack (CR 709.3b), so only other cost-bearing modes
        // restore the printed cost.
        boolean preservePrintedModeManaCost = filteredSpellEffects.stream()
                .filter(ChooseOneEffect::isCastersModal).map(ChooseOneEffect.class::cast)
                .anyMatch(modal -> modal.decodeModeIndices(modeEncoding).size() == 1
                        && modal.options().get(modal.decodeModeIndices(modeEncoding).getFirst()).manaCost() != null
                        && modal.options().get(modal.decodeModeIndices(modeEncoding).getFirst()).spellType() == null
                        && splitHalf(card, modal.decodeModeIndices(modeEncoding).getFirst(),
                        modal.options().get(modal.decodeModeIndices(modeEncoding).getFirst())) == null);
        AdditionalSpellCostService.ExtractedCosts modalSelectionCosts = additionalCosts;
        filteredSpellEffects.stream()
                .filter(ChooseOneEffect::isCastersModal)
                .map(ChooseOneEffect.class::cast)
                .forEach(modal -> validateOptionalCostModalSelection(
                        modal, modalSelectionCosts, costSelection, modeEncoding));
        effectiveXValue = unwrapChooseOneEffect(gameData, playerId, card, filteredSpellEffects, effectiveXValue,
                kicked, collectEvidenceCostPaid, teamworkCostPaid);
        if (physicalSourceCard.getName().contains(" // ")
                && !physicalSourceCard.getName().equals(card.getName())
                && !castingPermissionService.isSpellCastingAllowed(gameData, playerId, card)) {
            throw new IllegalStateException("Card is not playable");
        }
        if (!castingFaceDown && !isCastDuringWordOfCommandResolution(gameData, playerId, card)
                && !canCastWithTimingFromSource(gameData, playerId, card, effectiveXValue)) {
            throw new IllegalStateException("Card is not playable");
        }
        additionalCosts = additionalSpellCostService.withChosenAlternative(additionalSpellCostService.extractAndRemove(
                gameData, playerId, card, filteredSpellEffects, includeBaseManaReduction), costSelection, card);
        // Alternate-cost text changes are fixed as the spell is cast. Resolve those branches before
        // announcing targets so specialized selectors (e.g. graveyard card choices) use the chosen
        // mode's actual filter.
        filteredSpellEffects = EffectResolution.resolveAlternateCostEffects(filteredSpellEffects,
                paysCardsOwnAlternativeCost);
        DealDividedDamageEffect castTimeDividedDamage = findChosenDividedDamageEffect(filteredSpellEffects);
        if (castTimeDividedDamage != null && damageAssignments != null && !damageAssignments.isEmpty()
                && card.getTargetGroups().size() > 1) {
            List<UUID> damageTargetIds = List.copyOf(damageAssignments.keySet());
            int otherTargetCount = targetIds.size();
            List<UUID> combinedTargetIds = new ArrayList<>(damageTargetIds);
            combinedTargetIds.addAll(targetIds);
            targetIds = List.copyOf(combinedTargetIds);
            dividedDamageTargetGroupSizes = List.of(damageTargetIds.size(), otherTargetCount);
        }
        boolean castModalBackFace = castingTransformedAlternateCost
                || (selectingModalBackFace && !playingModalBackLand && modeEncoding == 1);
        // The face being cast, under the card's identity: a permanent's alternative cost and the cost changes paid with
        // it are judged by that face alone (CR 712.8c).
        // An Adventure cast from exile or a library's top keeps the card's identity too, so the cost change its
        // permission put on the card applies to it (CR 716.3a).
        Card castFace = castModalBackFace && card.getBackFaceCard() != null
                ? card.createRuntimeCopyWithFace(card.getBackFaceCard())
                : adventure && castSource != null && card != preparedCard
                ? preparedCard.createRuntimeCopyWithFace(card) : card;
        // A mode that brought its own total cost (a split card's half, or its fuse mode) was never
        // the cost the playability pre-check cleared — that check only needs *some* mode to be
        // affordable — so the mode actually chosen has to be paid for here, unless the cast names a permanent's cost
        // for the face being cast or a permanent lets it be cast for free (CR 118.9), which is validated below. A cast
        // from exile had no pre-check; its payment decides, spending mana as its permission lets it.
        int modeXValue = castFaceXValue(gameData, castFace, castModalBackFace, effectiveXValue);
        if (!(castSource instanceof CastSource.Exile || castSource instanceof CastSource.OutsideGame
                || castSource instanceof CastSource.Graveyard || castSource instanceof CastSource.Library
                || castSource instanceof CastSource.Hand || castSource instanceof CastSource.GraveyardResolution
                || castSource instanceof CastSource.Command || castSource instanceof CastSource.Revealed)
                && !usingAlternateCost && selectedModeManaCost != null
                && !choosingBattlefieldAlternativeCost
                && !sourceFreePlay && (modeXValue != 0 || !castingCostService.hasAlternativeZeroCostFromBattlefield(
                        gameData, playerId, castFace, castSourceZone))) {
            ManaPool modePool = gameData.playerManaPools.get(playerId);
            ManaCost modeCost = gameData.manaCostOf(castFace);
            int modeAdditionalCost = castingCostService.getCastCostModifier(
                    gameData, playerId, castFace, modeXValue, null, kicked, collectEvidenceCostPaid);
            ManaSpendContext modeContext = spellContext(gameData, playerId,
                    ManaPaidFor.Spell.of(castFace, kicked && !castFace.hasKeyword(Keyword.BARGAIN), modeXValue));
            List<ManaColor> modePlannedConvoke = planConvokeContributions(gameData, playerId, castFace,
                    convokeCreatureIds, modeCost, modeAdditionalCost);
            boolean modeAffordable = modePlannedConvoke.isEmpty()
                    ? modeCost == null || modeCost.canPay(modePool, modeContext, modeAdditionalCost)
                    : modeCost == null || modeCost.canPayWithConvoke(modePool, modeContext, modeAdditionalCost,
                            modePlannedConvoke);
            if (!modeAffordable) {
                throw new NotEnoughManaException("Not enough mana to pay " + gameData.baseManaCostOf(castFace)
                        + " for " + castFace.getName());
            }
        }
        // Overload (CR 702.96a) rewrites "target" to "each" as the spell is cast, so the resolved
        // effect list — not the card's printed union targeting — decides whether a target is needed.
        if (overloaded) {
            filteredSpellEffects = EffectResolution.resolveEffects(filteredSpellEffects, kicked, true, null);
        }
        // The mode selection is carried by xValue (consumed above). For a modal spell that also has an
        // {X} cost (e.g. Alabaster Potion), the real X paid is threaded separately via modalXValue so it
        // drives mana payment / XValue resolution — while non-{X} modal spells keep X = 0 as before.
        if (wasModal && modalXValue != null) {
            effectiveXValue = modalXValue;
        } else if (modalXValue != null && card.isModalDoubleFaced()) {
            // A modal double-faced card's xValue chooses its face, so the face it is cast as announces its X beside
            // it when that face's mana cost has {X} (CR 712.8c).
            Card xFace = selectingModalBackFace && !playingModalBackLand && card.getBackFaceCard() != null
                    ? card.getBackFaceCard() : card;
            ManaCost xFaceCost = gameData.manaCostOf(xFace);
            if (xFaceCost != null && xFaceCost.hasX()) {
                if (modalXValue < 0) {
                    throw new IllegalStateException("X can't be negative");
                }
                effectiveXValue = modalXValue;
            }
        }
        effectiveXValue = additionalSpellCostService.resolveXValue(
                additionalCosts, costSelection, effectiveXValue);
        if ((additionalCosts.returnAnyNumberCost() != null || card.hasXScaledTargets()
                || castTimeDividedDamage != null && !(castTimeDividedDamage.totalDamage() instanceof Fixed))
                && castTimeDividedDamage != null) {
            // Ruling 2004-10-04 (Infernal Harvest): with X greater than 0 the damage must be divided
            // among at least one target, so choosing zero targets is not allowed.
            // Same ruling for X-totalled divided damage with no X-scaled target count (Rolling Thunder).
            boolean xTotalledDivision = castTimeDividedDamage.totalDamage() instanceof XValue
                    && !castTimeDividedDamage.allowsZeroTargetsWithPositiveTotal();
            if ((additionalCosts.returnAnyNumberCost() != null || xTotalledDivision) && effectiveXValue > 0
                    && (damageAssignments == null || damageAssignments.isEmpty())) {
                throw new IllegalStateException("Incorrect number of targets for X");
            }
            // A sacrifice cost that tracks mana value sets X to the chosen permanent's mana value when paid,
            // so the division total is checked against that value rather than the unpaid X.
            int dividedTotalX = effectiveXValue;
            SacrificePermanentCost trackedSacrifice = additionalCosts.sacrificePermanentCost();
            if (trackedSacrifice != null && trackedSacrifice.trackSacrificedManaValue()
                    && sacrificePermanentId != null) {
                Permanent sacrificed = gameQueryService.findPermanentById(gameData, sacrificePermanentId);
                if (sacrificed != null) {
                    dividedTotalX = gameQueryService.getPermanentManaValue(gameData, sacrificed);
                }
            }
            DealDividedDamageEffect validatedDividedDamage = findChosenDividedDamageEffectForCast(
                    gameData, playerId, filteredSpellEffects, dividedTotalX, kicked);
            validateDividedDamageAssignments(gameData, card, playerId, dividedTotalX, targetId,
                    damageAssignments == null ? Map.of() : damageAssignments,
                    validatedDividedDamage != null ? validatedDividedDamage : castTimeDividedDamage);
        }
        if (castingPermissionService.isOpponentsSpellMatchingPredicateRestricted(
                gameData, playerId, card, effectiveXValue)
                || castingPermissionService.isSpellRestrictedByResolvedFilter(
                gameData, playerId, card, effectiveXValue)
                || castingPermissionService.isSpellCastingRestrictedByMostRecentSpell(
                gameData, card, effectiveXValue)) {
            throw new IllegalStateException("Card is not playable");
        }
        return new SpellChoices(extraTargetCount, perTargetCost, hasXCost, perTargetManaCost, filteredSpellEffects,
                hasCreatureSpellAdditionalCountersCost, additionalCosts, casualtyValues, casualtyCreatureIds,
                pendingSpliceCosts, spliceCostPermanentIds, repeatedAdditionalCosts, escalateManaSuffix, costSelection,
                collectEvidenceCostPaid, teamworkCostPaid, beholdPowerSnapshot, wasModal, modeEncoding, modalModeCount,
                preservePrintedModeManaCost, targetIds, dividedDamageTargetGroupSizes, castModalBackFace, castFace,
                effectiveXValue);
    }

    /**
     * The shape of the spell's targets (CR 601.2c): picks the spell's effects for the chosen kicker, overload and
     * teamwork branches, moves the announced targets into the places the spell's effects and target groups read them
     * from, resolves the ids of targeted spells on the stack, works out whether the spell targets spells, permanents
     * or both, and checks a chosen creature type, the targets an enter-the-battlefield ability would choose and the
     * graveyard cards a return-to-hand spell targets. Then prices the targets: the cost changes they bring and what a
     * hand alternative cost adds for them (CR 601.2f).
     *
     * @param targets the announced targets, rearranged and filled in place
     */
    private void shapeTargets(CastContext ctx, PreparedSpell prepared, SpellChoices choices, CastTargets targets) {
        GameData gameData = ctx.gameData();
        UUID playerId = ctx.player().getId();
        Map<UUID, Integer> damageAssignments = ctx.damageAssignments();
        boolean kicked = ctx.kicked();
        boolean overloaded = ctx.overloaded();
        boolean giftPromised = ctx.giftPromised();
        CardSubtype chosenCreatureType = ctx.chosenCreatureType();
        final Card card = prepared.card();
        List<CardEffect> filteredSpellEffects = choices.filteredSpellEffects();
        boolean wasModal = choices.wasModal();
        int perTargetCost = choices.perTargetCost();
        String perTargetManaCost = choices.perTargetManaCost();
        String escalateManaSuffix = choices.escalateManaSuffix();
        UUID targetId = targets.targetId;
        List<UUID> targetIds = targets.targetIds;
        List<Integer> variableMixedTargetGroupSizes = targets.variableMixedTargetGroupSizes;
        // Kicker can add a target to a spell that is otherwise targetless (e.g. Unstable Footing),
        // so cast-time targeting must use the branch selected by the kicker choice. The raw effect
        // list remains on the stack entry so resolution can still evaluate other conditions there.
        List<CardEffect> targetingSpellEffects = EffectResolution.resolveEffects(
                filteredSpellEffects, kicked, overloaded, null, choices.teamworkCostPaid());
        if (targetId != null && targetIds.isEmpty() && !wasModal
                && gameQueryService.findGraveyardOwnerById(gameData, targetId) != null
                && firstTargetGroupIsBoundGraveyardGroup(card, targetingSpellEffects)) {
            // A lone graveyard card announced as the single target is the first entry of the target
            // list, which is how a graveyard target group's choices are validated and carried.
            targetIds = List.of(targetId);
            targetId = null;
        }
        validateCastTimeCreatureTypeChoice(gameData, playerId, targetId, targetIds,
                targetingSpellEffects, chosenCreatureType);
        rejectEnterTheBattlefieldTargets(card, targetId, targetIds);
        boolean unwrappedNeedsSpellTarget = targetingSpellEffects.stream()
                .anyMatch(EffectResolution::targetsSpellOnStack);
        if (unwrappedNeedsSpellTarget) {
            targetId = StackEntry.resolveTargetableId(gameData.stack, targetId);
            targetIds = targetIds.stream()
                    .map(id -> StackEntry.resolveTargetableId(gameData.stack, id)).toList();
        }
        if (wasModal && unwrappedNeedsSpellTarget && targetId == null && targetIds.size() == 1
                && card.getTargetGroups().isEmpty() && card.getMaxTargets() <= 1) {
            targetId = targetIds.getFirst();
            targetIds = List.of();
        }
        // ETB triggered abilities choose targets after a permanent enters; this helper only sees
        // the spell's effects and therefore does not make ETB targets cast-time requirements.
        boolean modalHasBattlefieldOrPlayerTarget = wasModal && card.getSelectedRoomDoor() == null
                && card.getTargetGroups().stream()
                .map(TargetGroup::getFilter)
                .anyMatch(filter -> filter != null
                        && !(filter instanceof StackEntryPredicateTargetFilter)
                        && !(filter instanceof GraveyardCardPredicateTargetFilter));
        TargetFilter castTimeTargetFilter = card.getCastTimeTargetFilter();
        modalHasBattlefieldOrPlayerTarget |= wasModal && castTimeTargetFilter != null
                && !(castTimeTargetFilter instanceof StackEntryPredicateTargetFilter)
                && !(castTimeTargetFilter instanceof GraveyardCardPredicateTargetFilter);
        // An instant or sorcery whose required target only its target group declares ("Target permanent.", Indicate;
        // Intuition's "target opponent", read by its steps) still has to be cast with that target (CR 601.2c). An
        // overloaded spell requires no targets (CR 702.96b), so its "target" group no longer asks for one.
        boolean targetOnlyThroughTargetGroup = !wasModal && !overloaded
                && EffectResolution.requiresTargetOnlyThroughTargetGroup(
                card, targetingSpellEffects, card.getTargetFilter(kicked));
        boolean unwrappedNeedsTarget = EffectResolution.needsSpellCastTarget(
                targetingSpellEffects, card.isAuraThatRequiresAttachment(), card.isEnchantPlayer())
                || modalHasBattlefieldOrPlayerTarget || targetOnlyThroughTargetGroup;
        boolean allSpellTargetsAlsoAllowPermanents = unwrappedNeedsSpellTarget
                && targetingSpellEffects.stream()
                .filter(EffectResolution::targetsSpellOnStack)
                .allMatch(effect -> effect.targetSpec().admits(TargetPredicate.Kind.PERMANENT));
        // Targets multiple distinct spells on the stack. Two shapes qualify:
        //  - a modal mode that declares more than one spell target() slot (Choreographed Sparks' "both":
        //    one instant/sorcery spell + one creature spell);
        //  - a non-modal "counter up to N target spells" (Double Negative): a single spell-on-stack
        //    target group with max > 1 (bound to a CounterSpellEffect) and no permanent/player
        //    targets. In both cases the chosen targets ride in the flat targetIds list.
        boolean multipleSpellTargets = unwrappedNeedsSpellTarget && (wasModal
                ? !unwrappedNeedsTarget && targetId == null && !targetIds.isEmpty()
                        && !allSpellTargetsAlsoAllowPermanents
                : !unwrappedNeedsTarget && card.getMaxTargets() > 1);

        // A "spell or permanent" single-target chooser (e.g. Glamerdye) can target either zone. Infer
        // which one this cast is using from the actual target id so the right validation/entry path runs.
        boolean mixedSpellOrPermanentTarget = unwrappedNeedsSpellTarget && unwrappedNeedsTarget
                && !multipleSpellTargets && targetIds.isEmpty();
        boolean mixedSpellAndPermanentTargets = unwrappedNeedsSpellTarget && unwrappedNeedsTarget
                && !multipleSpellTargets && !targetIds.isEmpty();
        boolean firstDeclaredGroupTargetsSpell = card.getTargetGroups().stream()
                .filter(group -> group.getIndex() == 0)
                .findFirst()
                .map(group -> targetingSpellEffects.stream()
                        .filter(effect -> card.getEffectTargetIndex(effect) == group.getIndex())
                        .anyMatch(EffectResolution::targetsSpellOnStack))
                .orElse(false);
        boolean variableMixedTargetGroups = firstDeclaredGroupTargetsSpell
                && card.getTargetGroups().size() == 2
                && card.getTargetGroups().getFirst().getMaxTargets() > 1
                && card.getTargetGroups().get(1).getMaxTargets() > 1
                && card.getTargetGroups().getFirst().getFilter() instanceof StackEntryPredicateTargetFilter
                && card.getTargetGroups().get(1).getFilter() instanceof PermanentPredicateTargetFilter;
        int variableMixedStackTargetCount = 0;
        if (variableMixedTargetGroups) {
            List<UUID> allTargetIds = new ArrayList<>();
            if (targetId != null) {
                allTargetIds.add(targetId);
            }
            allTargetIds.addAll(targetIds);
            List<UUID> stackTargetIds = allTargetIds.stream()
                    .filter(candidateId -> targetLegalityService.isStackEntryOnStack(gameData, candidateId))
                    .toList();
            List<UUID> permanentTargetIds = allTargetIds.stream()
                    .filter(candidateId -> !targetLegalityService.isStackEntryOnStack(gameData, candidateId))
                    .toList();
            targetIds = new ArrayList<>(stackTargetIds);
            targetIds.addAll(permanentTargetIds);
            variableMixedStackTargetCount = stackTargetIds.size();
            variableMixedTargetGroupSizes = List.of(stackTargetIds.size(), permanentTargetIds.size());
            targetId = null;
        }
        if (mixedSpellAndPermanentTargets && targetId == null && !variableMixedTargetGroups) {
            UUID selectedStackTargetId = targetIds.stream()
                    .filter(candidateId -> targetLegalityService.isStackEntryOnStack(gameData, candidateId))
                    .findFirst()
                    .orElse(null);
            if (selectedStackTargetId != null) {
                targetId = selectedStackTargetId;
                targetIds = targetIds.stream()
                        .filter(candidateId -> !candidateId.equals(selectedStackTargetId))
                        .toList();
            } else if (hasRequiredSpellOnStackTargetGroup(card, targetingSpellEffects)) {
                throw new IllegalStateException("Spell requires a target");
            }
        }
        boolean targetingSpellOnStack = variableMixedTargetGroups
                ? true
                : allSpellTargetsAlsoAllowPermanents
                ? targetLegalityService.isStackEntryOnStack(gameData, targetId)
                : mixedSpellOrPermanentTarget
                ? targetLegalityService.isStackEntryOnStack(gameData, targetId)
                : mixedSpellAndPermanentTargets
                ? targetLegalityService.isStackEntryOnStack(gameData, targetId)
                : unwrappedNeedsSpellTarget;
        if (mixedSpellOrPermanentTarget && targetId == null && !variableMixedTargetGroups) {
            throw new IllegalStateException("Spell requires a target");
        }

        filteredSpellEffects.stream()
                .filter(ReturnTargetCardsFromGraveyardToHandEffect.class::isInstance)
                .map(ReturnTargetCardsFromGraveyardToHandEffect.class::cast)
                .findFirst()
                .ifPresent(effect -> validateGraveyardReturnTargets(
                        gameData, playerId, card, effect, kicked && findKickerEffect(gameData, card) != null, giftPromised));

        // Compute targeting tax from effects like Kopala, Warden of Waves and Kaervek's Torch. It changes whichever
        // cost is paid, an alternative cost included (CR 601.2f), so the alternative cost's checks below read it too.
        // A divided-damage spell announces its targets through the damage assignment.
        List<UUID> targetingCostTargetIds = targetIds.isEmpty() && targetId == null
                && damageAssignments != null && !damageAssignments.isEmpty()
                ? List.copyOf(damageAssignments.keySet()) : targetIds;
        int targetingTax = castingCostService.getTargetingSpellCostModifier(
                gameData, playerId, card, targetId, targetingCostTargetIds)
                + castingCostService.getTargetingStackEntryTax(gameData, targetId, targetingCostTargetIds);
        // A hand alternative cost pays the chosen targets' cost changes, "for each target beyond the first" included,
        // with escalate's mana (CR 601.2f, 118.9d).
        int handAlternativeCostTargetIncrease = targetingTax + perTargetCost;
        String handAlternativeCostManaSuffix = perTargetManaCost + escalateManaSuffix;
        targets.targetId = targetId;
        targets.targetIds = targetIds;
        targets.variableMixedTargetGroupSizes = variableMixedTargetGroupSizes;
        targets.targetingSpellEffects = targetingSpellEffects;
        targets.unwrappedNeedsSpellTarget = unwrappedNeedsSpellTarget;
        targets.unwrappedNeedsTarget = unwrappedNeedsTarget;
        targets.allSpellTargetsAlsoAllowPermanents = allSpellTargetsAlsoAllowPermanents;
        targets.multipleSpellTargets = multipleSpellTargets;
        targets.mixedSpellAndPermanentTargets = mixedSpellAndPermanentTargets;
        targets.firstDeclaredGroupTargetsSpell = firstDeclaredGroupTargetsSpell;
        targets.variableMixedTargetGroups = variableMixedTargetGroups;
        targets.variableMixedStackTargetCount = variableMixedStackTargetCount;
        targets.targetingSpellOnStack = targetingSpellOnStack;
        targets.targetingCostTargetIds = targetingCostTargetIds;
        targets.targetingTax = targetingTax;
        targets.handAlternativeCostTargetIncrease = handAlternativeCostTargetIncrease;
        targets.handAlternativeCostManaSuffix = handAlternativeCostManaSuffix;
    }

    /**
     * Whether the spell's targets are legal, checked once its total cost is known to be affordable (CR 601.2c,
     * 601.2e): checks targeted spells on the stack, works out whether the spell targets graveyard, exile or hand
     * cards and where its single target is, checks the required targets, an early division of prevention (CR
     * 601.2d), the primary target, an Aura's lone enchant target, a chosen mode's target and the minimum and distinct
     * targets, sorts the target list into optional target groups, then checks the target groups, a flagbearer's
     * redirection and a flash permission that depends on the targets, and that the graveyard holds enough cards for
     * the X or exact-count graveyard targets. An instant or sorcery whose graveyard targets the server picks asks for
     * them here and stops the cast with {@link CastStoppedForGraveyardTargets}.
     *
     * @param targets the shaped targets, whose target list may be reordered into its groups and which records what
     *                the check learns
     */
    private void checkTargetLegality(CastContext ctx, CastOrigin origin, CastFaceChoice face, PreparedSpell prepared,
                                     SpellChoices choices, CastTargets targets) {
        GameData gameData = ctx.gameData();
        UUID playerId = ctx.player().getId();
        Map<UUID, Integer> damageAssignments = ctx.damageAssignments();
        boolean kicked = ctx.kicked();
        boolean giftPromised = ctx.giftPromised();
        boolean adventure = ctx.adventure();
        CardSubtype chosenCreatureType = ctx.chosenCreatureType();
        CastStartState castStart = origin.castStart();
        Card physicalSourceCard = origin.physicalSourceCard();
        boolean castingFaceDown = face.castingFaceDown();
        Map<UUID, Long> graveyardCandidatesBeforeCosts = face.graveyardCandidatesBeforeCosts();
        final Card card = prepared.card();
        List<CardEffect> filteredSpellEffects = choices.filteredSpellEffects();
        AdditionalSpellCostService.ExtractedCosts additionalCosts = choices.additionalCosts();
        AdditionalSpellCostService.CostSelection costSelection = choices.costSelection();
        boolean wasModal = choices.wasModal();
        Card castFace = choices.castFace();
        List<String> repeatedAdditionalCosts = choices.repeatedAdditionalCosts();
        int effectiveXValue = choices.effectiveXValue();
        UUID targetId = targets.targetId;
        List<UUID> targetIds = targets.targetIds;
        List<CardEffect> targetingSpellEffects = targets.targetingSpellEffects;
        boolean unwrappedNeedsSpellTarget = targets.unwrappedNeedsSpellTarget;
        boolean unwrappedNeedsTarget = targets.unwrappedNeedsTarget;
        boolean multipleSpellTargets = targets.multipleSpellTargets;
        boolean mixedSpellAndPermanentTargets = targets.mixedSpellAndPermanentTargets;
        boolean variableMixedTargetGroups = targets.variableMixedTargetGroups;
        int variableMixedStackTargetCount = targets.variableMixedStackTargetCount;
        boolean targetingSpellOnStack = targets.targetingSpellOnStack;
        // Validate spell target (targeting a spell on the stack)
        if (unwrappedNeedsSpellTarget && targetingSpellOnStack) {
            if (variableMixedTargetGroups) {
                targetLegalityService.validateVariableMixedSpellAndPermanentTargets(
                        gameData, card,
                        targetIds.subList(0, variableMixedStackTargetCount),
                        targetIds.subList(variableMixedStackTargetCount, targetIds.size()),
                        playerId, effectiveXValue, kicked, giftPromised);
            } else if (multipleSpellTargets) {
                targetLegalityService.validateMultiSpellTargetsOnStack(
                        gameData, card, targetIds, playerId, kicked, giftPromised);
            } else if (targetId != null || hasRequiredSpellOnStackTargetGroup(card, targetingSpellEffects)) {
                // An optional spell target ("up to one target creature spell") may be declined.
                TargetFilter stackTargetFilter = card.getTargetFilter() instanceof StackEntryPredicateTargetFilter
                        ? card.getTargetFilter()
                        : card.getTargetGroups().stream().map(TargetGroup::getFilter)
                        .filter(StackEntryPredicateTargetFilter.class::isInstance).findFirst().orElse(null);
                targetLegalityService.validateSpellTargetOnStack(
                        gameData, targetId, stackTargetFilter, playerId, effectiveXValue, kicked,
                        giftPromised);
            }
        }

        // For modal spells, graveyard-targeting is determined by the chosen mode's unwrapped effects
        // (the raw SPELL slot holds only the ChooseOneEffect, which reports no graveyard targeting).
        List<CardEffect> graveyardTargetingSource = EffectResolution
                .expandConditionalTargetingEffects(targetingSpellEffects);

        ReturnCardFromGraveyardEffect graveyardReturnEffect = (ReturnCardFromGraveyardEffect) graveyardTargetingSource.stream()
                .map(SpellCastingService::unwrapConditional)
                .filter(e -> e instanceof ReturnCardFromGraveyardEffect returnEffect
                        && returnEffect.targetGraveyard())
                .findFirst().orElse(null);
        boolean hasBoundGraveyardTargetGroup = graveyardTargetingSource.stream()
                .map(SpellCastingService::unwrapConditional)
                .filter(e -> e.targetSpec().admits(TargetPredicate.Kind.GRAVEYARD_CARD))
                .anyMatch(e -> card.getEffectTargetIndex(e) >= 0);
        boolean hasGraveyardTargetGroup = card.getTargetGroups().stream()
                .anyMatch(group -> group.getFilter() instanceof GraveyardCardPredicateTargetFilter);
        if (!targetIds.isEmpty() && hasGraveyardTargetGroup) {
            targetLegalityService.validateGraveyardChoicePowerLimit(
                    gameData, card, targetIds, targetingSpellEffects);
        }
        boolean needsSingleGraveyardTargeting = graveyardReturnEffect != null && !hasBoundGraveyardTargetGroup;

        // Detect any effect that targets a graveyard card
        boolean needsGraveyardEffectTargeting = !needsSingleGraveyardTargeting && !hasBoundGraveyardTargetGroup
                && graveyardTargetingSource.stream().anyMatch(e -> e.targetSpec().admits(TargetPredicate.Kind.GRAVEYARD_CARD));
        boolean needsHandTargeting = targetingSpellEffects.stream()
                .anyMatch(e -> e.targetSpec().admits(TargetPredicate.Kind.HAND_CARD));
        boolean needsImmediateGraveyardEffectTargeting = graveyardTargetingSource.stream()
                .filter(e -> !(e instanceof ReturnTargetCardsFromGraveyardToBattlefieldEffect)
                        && !(e instanceof ReturnUpToOneOfEachFilterFromGraveyardToHandEffect)
                        && !(e instanceof ReturnUpToOneOfEachFilterFromGraveyardToDestinationsEffect)
                        && !(e instanceof ReturnTargetCreaturesOfChosenTypeFromGraveyardToHandEffect)
                        && !(e instanceof TargetedGraveyardCardsEffect)
                        && !(e instanceof ExileCardsEffect exile && exile.allowZeroTargets()))
                .anyMatch(e -> e.targetSpec().admits(TargetPredicate.Kind.GRAVEYARD_CARD));
        Set<GraveyardSearchScope> graveyardScopes = graveyardTargetingSource.stream()
                .flatMap(e -> e.targetSpec().graveyardScope().stream())
                .collect(java.util.stream.Collectors.toSet());
        boolean canTargetAnyGraveyard = graveyardScopes.contains(GraveyardSearchScope.ALL_GRAVEYARDS);
        boolean targetsControllersGraveyardOnly =
                graveyardScopes.contains(GraveyardSearchScope.CONTROLLERS_GRAVEYARD);

        // Detect effects that target cards in exile (e.g. Runic Repetition and Darkpact).
        CardEffect exileTargetingEffect = targetingSpellEffects.stream()
                .filter(e -> e.targetSpec().admits(TargetPredicate.Kind.EXILED_CARD))
                .findFirst().orElse(null);
        ReturnTargetCardFromExileToHandEffect exileReturnEffect =
                exileTargetingEffect instanceof ReturnTargetCardFromExileToHandEffect returnEffect
                        ? returnEffect : null;
        ReturnTargetCardFromGraveyardOrExileToHandEffect graveyardOrExileReturnEffect =
                graveyardTargetingSource.stream()
                        .filter(e -> e instanceof ReturnTargetCardFromGraveyardOrExileToHandEffect)
                        .map(e -> (ReturnTargetCardFromGraveyardOrExileToHandEffect) e)
                        .findFirst().orElse(null);
        boolean needsGraveyardOrExileTargeting = graveyardOrExileReturnEffect != null;
        Zone graveyardOrExileTargetZone = null;
        boolean needsExileTargeting = exileTargetingEffect != null;
        boolean targetIsExiledCard = targetId != null && gameData.findExiledCard(targetId) != null;
        boolean hasGraveyardTargetInTargetIds = targetIds.stream().anyMatch(candidateId ->
                gameData.orderedPlayerIds.stream()
                        .flatMap(ownerId -> gameData.playerGraveyards.getOrDefault(ownerId, List.of()).stream())
                        .anyMatch(graveyardCard -> graveyardCard.getId().equals(candidateId)));
        boolean targetIsGraveyardCard = targetId != null
                && gameQueryService.findGraveyardOwnerById(gameData, targetId) != null;
        boolean hasExileTargetInTargetIds = targetIds.stream().anyMatch(candidateId ->
                gameData.orderedPlayerIds.stream()
                        .flatMap(ownerId -> gameData.getPlayerExiledCards(ownerId).stream())
                        .anyMatch(exiledCard -> exiledCard.getId().equals(candidateId)));

        if (!castingFaceDown && targetId == null && targetIds.isEmpty()
                && unwrappedNeedsTarget && !unwrappedNeedsSpellTarget
                && (card.getMaxTargets() == 0
                || card.getEffectiveMinTargets(effectiveXValue, kicked, giftPromised) > 0)
                && !EffectResolution.needsDamageDistribution(targetingSpellEffects)
                && !(kicked && findKickedDividedDamageEffect(filteredSpellEffects) != null)
                && !needsExileTargeting && !needsGraveyardOrExileTargeting
                && !needsSingleGraveyardTargeting && !needsGraveyardEffectTargeting) {
            throw new IllegalStateException("Spell requires a target");
        }

        if (!castingFaceDown && !targetingSpellOnStack) {
            PreventDividedDamageEffect earlyPreventDivided = targetingSpellEffects.stream()
                    .filter(PreventDividedDamageEffect.class::isInstance)
                    .map(PreventDividedDamageEffect.class::cast)
                    .findFirst().orElse(null);
            if (earlyPreventDivided != null) {
                validateDividedPreventionAssignments(gameData, card, playerId,
                        damageAssignments == null ? Map.of() : damageAssignments, earlyPreventDivided);
            }
        }

        UUID validatedTargetId = targetId;

        // Validate target if specified (can be a permanent or a player)
        if (targetId != null && !targetingSpellOnStack && !castingFaceDown) {
            if (needsGraveyardOrExileTargeting) {
                graveyardOrExileTargetZone = findOwnedGraveyardOrExileTargetZone(gameData, playerId, targetId);
                if (graveyardOrExileTargetZone == null) {
                    throw new IllegalStateException("Target must be an instant or sorcery in your graveyard or an exiled card with flashback you own");
                }
                targetLegalityService.validateEffectTargetInZone(
                        gameData, card, targetId, graveyardOrExileTargetZone);
            } else if (needsExileTargeting && targetIsExiledCard) {
                if (exileReturnEffect != null && exileReturnEffect.ownedOnly()) {
                    boolean inControllersExile = gameData.getPlayerExiledCards(playerId)
                            .stream()
                            .anyMatch(c -> c.getId().equals(validatedTargetId));
                    if (!inControllersExile) {
                        throw new IllegalStateException("Target must be an exiled card you own");
                    }
                }
                targetLegalityService.validateEffectTargetInZone(gameData, card, targetingSpellEffects,
                        targetId, Zone.EXILE, effectiveXValue, playerId);
            } else if (needsSingleGraveyardTargeting) {
                String filterLabel = CardPredicateUtils.describeFilter(graveyardReturnEffect.filter());
                if (graveyardReturnEffect.source() == GraveyardSearchScope.CONTROLLERS_GRAVEYARD) {
                    boolean inControllersGraveyard = gameData.playerGraveyards
                            .getOrDefault(playerId, List.of())
                            .stream()
                            .anyMatch(c -> c.getId().equals(validatedTargetId));
                    if (!inControllersGraveyard) {
                        throw new IllegalStateException("Target must be a " + filterLabel + " in your graveyard");
                    }
                } else if (graveyardReturnEffect.source() == GraveyardSearchScope.OPPONENT_GRAVEYARD) {
                    boolean inControllersGraveyard = gameData.playerGraveyards
                            .getOrDefault(playerId, List.of())
                            .stream()
                            .anyMatch(c -> c.getId().equals(validatedTargetId));
                    if (inControllersGraveyard) {
                        throw new IllegalStateException("Target must be in an opponent's graveyard");
                    }
                }
                if (card.getMaxTargets() > 0) {
                    // Mixed graveyard + permanent targeting: validate only graveyard effects
                    // (use the modal-unwrapped effect list + paid X so MV≤X / MV=X gates fire)
                    targetLegalityService.validateGraveyardEffectTargetOnly(
                            gameData, card, graveyardTargetingSource, targetId, effectiveXValue, playerId);
                } else {
                    targetLegalityService.validateEffectTargetInZone(gameData, card, graveyardTargetingSource,
                            targetId, Zone.GRAVEYARD, effectiveXValue, playerId);
                }
            } else if (needsGraveyardEffectTargeting && targetIsGraveyardCard) {
                boolean inControllersGraveyard = gameData.playerGraveyards
                        .getOrDefault(playerId, List.of())
                        .stream()
                        .anyMatch(c -> c.getId().equals(validatedTargetId));
                if (targetsControllersGraveyardOnly) {
                    if (!inControllersGraveyard) {
                        throw new IllegalStateException("Target must be in your graveyard");
                    }
                } else if (!canTargetAnyGraveyard && inControllersGraveyard) {
                    throw new IllegalStateException("Target must be in an opponent's graveyard");
                }
                if (card.getMaxTargets() > 0) {
                    // Mixed graveyard + permanent targeting: validate only graveyard effects
                    targetLegalityService.validateGraveyardEffectTargetOnly(
                            gameData, card, graveyardTargetingSource, targetId, effectiveXValue, playerId);
                } else {
                    targetLegalityService.validateEffectTargetInZone(gameData, card, graveyardTargetingSource,
                            targetId, Zone.GRAVEYARD, effectiveXValue, playerId);
                }
            } else {
                validateModalTargetKind(gameData, wasModal, card, filteredSpellEffects, targetId);
                int primaryTargetPosition = mixedSpellAndPermanentTargets ? 0 : targetIds.size();
                List<CardEffect> primaryTargetEffects = effectsForTargetPosition(
                        card, targetingSpellEffects, primaryTargetPosition);
                targetLegalityService.validateSpellTargeting(gameData, card, primaryTargetEffects,
                        targetId, null, playerId, unwrappedNeedsTarget, effectiveXValue, kicked,
                        giftPromised, choices.teamworkCostPaid());
            }
        } else if (!castingFaceDown && unwrappedNeedsTarget && needsGraveyardOrExileTargeting) {
            throw new IllegalStateException("Must target an instant or sorcery in your graveyard or an exiled card with flashback you own");
        } else if (!castingFaceDown && unwrappedNeedsTarget && needsExileTargeting && !hasExileTargetInTargetIds) {
            if (exileReturnEffect != null) {
                String exileFilterLabel = CardPredicateUtils.describeFilter(exileReturnEffect.filter());
                throw new IllegalStateException(exileReturnEffect.ownedOnly()
                        ? "Must target an exiled " + exileFilterLabel + " you own"
                        : "Must target an exiled " + exileFilterLabel);
            }
            throw new IllegalStateException("Must target a card in exile");
        } else if (!castingFaceDown && unwrappedNeedsTarget && needsSingleGraveyardTargeting && !hasGraveyardTargetInTargetIds) {
            // "Up to one" graveyard targets (Yawgmoth) may be omitted; mandatory ones (Crawl) may not,
            // even when the spell also has optional permanent target groups.
            if (!graveyardReturnEffect.upTo()) {
                String filterLabel = CardPredicateUtils.describeFilter(graveyardReturnEffect.filter());
                throw new IllegalStateException("Must target a " + filterLabel + " in your graveyard");
            }
        } else if (!castingFaceDown && unwrappedNeedsTarget && needsImmediateGraveyardEffectTargeting
                && !hasGraveyardTargetInTargetIds && !targetingSpellOnStack) {
            // Non-ReturnCard graveyard targets with no permanent groups still require a target.
            if (card.getMaxTargets() == 0) {
                throw new IllegalStateException("Must target a card in a graveyard");
            }
        }

        if (card.isAura() && targetIds.size() > 1
                && card.getCastingCostsAndSpellEffects().stream()
                .noneMatch(effect -> effect.targetSpec().declaredTarget() != null)) {
            throw new IllegalStateException("An Aura spell requires only its enchant target");
        }

        if (wasModal && card.getCastTimeTargetFilter() != null
                && targetId == null && !targetIds.isEmpty()) {
            if (targetIds.size() != 1) {
                throw new IllegalStateException("The chosen mode requires exactly one target");
            }
            if (card.getCastTimeTargetFilter() instanceof GraveyardCardPredicateTargetFilter) {
                targetLegalityService.validateGraveyardEffectTargetOnly(
                        gameData, card, targetingSpellEffects, targetIds.getFirst(), effectiveXValue, playerId);
            } else {
                targetLegalityService.validateSpellTargeting(
                        gameData, card, targetingSpellEffects, targetIds.getFirst(), null,
                        playerId, true, effectiveXValue, kicked, giftPromised, choices.teamworkCostPaid());
            }
        }

        if (unwrappedNeedsTarget && !card.isAura() && targetId != null && targetIds.isEmpty()
                && effectiveMinTargetsForEffects(
                card, targetingSpellEffects, effectiveXValue, kicked, giftPromised) > 1) {
            throw new IllegalStateException("Spell requires additional targets");
        }
        // The graveyard card is carried in targetId here, so a required permanent group (no graveyard
        // group in the spell target list) must still be supplied in targetIds (CR 601.2c).
        if (targetIsGraveyardCard && needsSingleGraveyardTargeting && !hasGraveyardTargetGroup
                && targetIds.isEmpty() && effectiveMinTargetsForEffects(
                card, targetingSpellEffects, effectiveXValue, kicked, giftPromised) > 0) {
            throw new IllegalStateException("Spell requires additional targets");
        }

        // Validate multi-target permanent targeting (skip when the targets are spells on the stack)
        if (kicked && targetId != null && !card.isAllowSharedTargets() && targetIds.contains(targetId)) {
            throw new IllegalStateException("All targets must be different");
        }
        List<Integer> modalTargetGroupSizes = List.of();
        List<TargetGroup> modalGroups = card.getTargetGroups();
        if (!wasModal && targetId == null && modalGroups.size() > 1
                && modalGroups.stream().allMatch(group -> group.getMinTargets() == 0 && group.getMaxTargets() >= 1
                && TargetGroupAssignmentService.isPermanentGroupFilter(group.getFilter()))
                // A full list is positional (one target per group, in group order); only a partial
                // list of "you control" groups has to be matched to the group it fits.
                && (targetIds.size() < modalGroups.size() || modalGroups.stream().noneMatch(
                group -> group.getFilter() instanceof ControlledPermanentPredicateTargetFilter))) {
            var assignment = targetGroupAssignmentService.assignOptionalPermanentGroups(
                    gameData, card, playerId, targetIds)
                    .orElseThrow(() -> new IllegalStateException("Targets cannot fill the declared target groups"));
            targetIds = assignment.orderedTargetIds();
            modalTargetGroupSizes = assignment.groupSizes();
        }
        if (!wasModal && targetId == null && modalGroups.size() > 1 && !targetIds.isEmpty()
                && modalGroups.stream().allMatch(group -> group.getMinTargets() == 0 && group.getMaxTargets() == 1
                && group.getFilter() instanceof GraveyardCardPredicateTargetFilter)) {
            var graveyardAssignment = targetGroupAssignmentService.assignOptionalGraveyardGroups(
                    gameData, card, playerId, targetIds, effectiveXValue);
            if (graveyardAssignment.isPresent()) {
                targetIds = graveyardAssignment.get().orderedTargetIds();
                modalTargetGroupSizes = graveyardAssignment.get().groupSizes();
            }
        }
        if (wasModal && targetId == null && modalGroups.size() > 1
                && modalGroups.stream().filter(group ->
                        group.getMinTargets() < group.getMaxTargets()).count() == 1) {
            int fixedTargets = modalGroups.stream()
                    .filter(group -> group.getMinTargets() == group.getMaxTargets())
                    .mapToInt(TargetGroup::getMinTargets).sum();
            List<Integer> sizes = new ArrayList<>();
            for (TargetGroup group : modalGroups) {
                sizes.add(group.getMinTargets() == group.getMaxTargets()
                        ? group.getMinTargets() : targetIds.size() - fixedTargets);
            }
            modalTargetGroupSizes = List.copyOf(sizes);
        }
        validateBeholdConditionalTargetGroups(card, targetId, targetIds,
                isBeholdCostPaid(additionalCosts, costSelection));
        if (!variableMixedTargetGroups && kicked && targetId != null && card.getTargetGroups().size() > 1
                && !multipleSpellTargets) {
            targetLegalityService.validateSpellTargetGroupsAfterPrimary(
                    gameData, card, targetIds, playerId, effectiveXValue, true);
        } else if (!variableMixedTargetGroups && card.getMaxTargets() > 0 && !multipleSpellTargets
                && (!targetIds.isEmpty() || (needsSingleGraveyardTargeting && targetId == null) || (targetId == null
                && (card.getMultiTargetConstraint() == MultiTargetConstraint.ONE_PER_CONTROLLER_IF_ABLE
                || card.getMultiTargetConstraint() == MultiTargetConstraint.ONE_PER_OPPONENT
                || card.getMultiTargetConstraint() == MultiTargetConstraint.ONE_PER_OPPONENT_IF_ABLE)
                && card.getCastingCostsAndSpellEffects().stream().anyMatch(
                        effect -> effect.targetSpec().declaredTarget() != null)))) {
            if (!modalTargetGroupSizes.isEmpty()) {
                targetLegalityService.validateMultiSpellTargets(
                        gameData, card, targetIds, playerId, effectiveXValue, kicked, giftPromised,
                        targetingSpellEffects, modalTargetGroupSizes);
            } else if (!choices.dividedDamageTargetGroupSizes().isEmpty()) {
                targetLegalityService.validateMultiSpellTargets(
                        gameData, card, targetIds, playerId, effectiveXValue, kicked,
                        targetingSpellEffects, choices.dividedDamageTargetGroupSizes());
            } else if (mixedSpellAndPermanentTargets) {
                List<UUID> permanentTargetIds = targetIds;
                if (needsSingleGraveyardTargeting) {
                    // A chosen mode's graveyard card is not a declared target group, so it is checked
                    // against that effect and kept out of the permanent group validation.
                    permanentTargetIds = new ArrayList<>();
                    for (UUID candidateId : targetIds) {
                        UUID graveyardOwnerId = gameQueryService.findGraveyardOwnerById(gameData, candidateId);
                        if (graveyardOwnerId == null) {
                            permanentTargetIds.add(candidateId);
                            continue;
                        }
                        if (graveyardReturnEffect.source() == GraveyardSearchScope.CONTROLLERS_GRAVEYARD
                                && !playerId.equals(graveyardOwnerId)) {
                            throw new IllegalStateException("Target must be a "
                                    + CardPredicateUtils.describeFilter(graveyardReturnEffect.filter())
                                    + " in your graveyard");
                        }
                        targetLegalityService.validateGraveyardEffectTargetOnly(
                                gameData, card, graveyardTargetingSource, candidateId, effectiveXValue, playerId);
                    }
                }
                if (!permanentTargetIds.isEmpty()) {
                    targetLegalityService.validateMixedSpellAndPermanentTargets(
                            gameData, card, permanentTargetIds, playerId, effectiveXValue, giftPromised,
                            targetingSpellEffects);
                }
            } else {
                targetLegalityService.validateMultiSpellTargets(
                        gameData, card, targetIds, playerId, effectiveXValue, kicked, giftPromised,
                        targetingSpellEffects);
            }
        }

        // Validate permanent targets for spells that also target a spell on the stack (e.g. Lost in the Mist)
        if (unwrappedNeedsSpellTarget && unwrappedNeedsTarget && !targetIds.isEmpty()
                && !mixedSpellAndPermanentTargets && !variableMixedTargetGroups) {
            for (UUID permTargetId : targetIds) {
                targetLegalityService.validateSpellTargeting(
                        gameData, card, permTargetId, null, playerId, true, 0, false, giftPromised);
            }
        }

        targetLegalityService.validateFlagbearerTargetChoiceForSpellCast(
                gameData, card, targetingSpellEffects, targetId, targetIds, playerId, effectiveXValue, kicked);

        if (!castingPermissionService.isFlashCastTargetPermissionSatisfied(
                gameData, playerId, card, targetId, targetIds)) {
            throw new IllegalStateException("Card is not playable");
        }

        // "Exile X target creature cards from your graveyard": X can't exceed the cards there to target.
        ExileCardsFromGraveyardEffect exactXGraveyardExile = filteredSpellEffects.stream()
                .filter(ExileCardsFromGraveyardEffect.class::isInstance)
                .map(ExileCardsFromGraveyardEffect.class::cast)
                .filter(effect -> effect.xScaled() && effect.exactSpellGraveyardScope() != null)
                .findFirst().orElse(null);
        ReturnTargetCardsFromGraveyardToBattlefieldEffect returnToBattlefieldEffect =
                filteredSpellEffects.stream()
                        .filter(ReturnTargetCardsFromGraveyardToBattlefieldEffect.class::isInstance)
                        .map(ReturnTargetCardsFromGraveyardToBattlefieldEffect.class::cast)
                        .findFirst().orElse(null);
        if (exactXGraveyardExile != null && effectiveXValue > 0) {
            int neededCount = exactXGraveyardExile.maxTargetsForX(effectiveXValue);
            long matchingCount = exactXGraveyardExile.exactSpellGraveyardScope()
                    .graveyardOwners(gameData.orderedPlayerIds, playerId).stream()
                    .mapToLong(ownerId -> gameData.playerGraveyards.getOrDefault(ownerId, List.of()).stream()
                            .filter(c -> exactXGraveyardExile.filter() == null
                                    || predicateEvaluationService.matchesCardPredicate(
                                    c, exactXGraveyardExile.filter(), card.getId(), gameData, ownerId))
                            .count())
                    .sum();
            if (neededCount > matchingCount) {
                throw new IllegalStateException("Not enough "
                        + CardPredicateUtils.describeFilter(exactXGraveyardExile.filter())
                        + "s in graveyard (need " + neededCount + ", have " + matchingCount + ")");
            }
        }
        if (returnToBattlefieldEffect != null && returnToBattlefieldEffect.xScaled() && effectiveXValue > 0) {
            Set<UUID> trackedIds = returnToBattlefieldEffect.fromBattlefieldThisTurn()
                    ? com.github.laxika.magicalvibes.model.rules.DepartureHistory.cardIdsPutIntoGraveyardFromBattlefield(gameData.turnHistory())
                    : null;
            long matchingCount = gameData.playerGraveyards.getOrDefault(playerId, List.of()).stream()
                    .filter(c -> trackedIds == null || trackedIds.contains(c.getId()))
                    .filter(c -> predicateEvaluationService.matchesCardPredicate(
                            c, returnToBattlefieldEffect.filter(), card.getId(), gameData, playerId))
                    .count();
            if (effectiveXValue > matchingCount) {
                throw new IllegalStateException("Not enough matching creature cards in graveyard (need "
                        + effectiveXValue + ", have " + matchingCount + ")");
            }
        }
        // "Two target creature cards in your graveyard": exactly that many must be there to target (CR 601.2c).
        CardSubject.TargetGraveyardCards requiredGraveyardTargets =
                EffectResolution.targetGraveyardCards(filteredSpellEffects);
        if (requiredGraveyardTargets != null && requiredGraveyardTargets.minTargets() > 0
                && !targetLegalityService.hasRequiredGraveyardCardTargets(gameData, card, filteredSpellEffects, playerId)) {
            throw new IllegalStateException("Not enough legal graveyard targets");
        }
        ReturnTargetCardsFromGraveyardToHandEffect xScaledToHandEffect =
                card.getSpellEffects().stream()
                        .filter(ReturnTargetCardsFromGraveyardToHandEffect.class::isInstance)
                        .map(ReturnTargetCardsFromGraveyardToHandEffect.class::cast)
                        .filter(ReturnTargetCardsFromGraveyardToHandEffect::xScaled)
                        .findFirst().orElse(null);
        // Targets are chosen from the zone as it existed before paying additional costs.
        List<UUID> graveyardIdsBeforeCosts = xScaledToHandEffect == null ? List.of()
                : gameData.playerGraveyards.getOrDefault(playerId, List.of()).stream().map(Card::getId).toList();
        if (xScaledToHandEffect != null && effectiveXValue > 0) {
            var matchingCards = gameData.playerGraveyards.getOrDefault(playerId, List.of()).stream()
                    .filter(c -> predicateEvaluationService.matchesCardPredicate(
                            c, xScaledToHandEffect.filter(), card.getId(), gameData))
                    .toList();
            long matchingCount = card.getMultiTargetConstraint() == MultiTargetConstraint.DIFFERENT_MANA_VALUES
                    ? matchingCards.stream().map(gameData::manaValueOf).distinct().count()
                    : matchingCards.size();
            if (effectiveXValue > matchingCount) {
                throw new IllegalStateException("Not enough matching cards in graveyard (need "
                        + effectiveXValue + ", have " + matchingCount + ")");
            }
        }
        ReturnTargetCardsFromGraveyardToHandEffect exactToHandEffect =
                filteredSpellEffects.stream()
                        .filter(ReturnTargetCardsFromGraveyardToHandEffect.class::isInstance)
                        .map(ReturnTargetCardsFromGraveyardToHandEffect.class::cast)
                        .filter(ReturnTargetCardsFromGraveyardToHandEffect::exactTargets)
                        .findFirst().orElse(null);
        if (exactToHandEffect != null) {
            long matchingCount = gameData.playerGraveyards.getOrDefault(playerId, List.of()).stream()
                    .filter(c -> predicateEvaluationService.matchesCardPredicate(
                            c, exactToHandEffect.filter(), card.getId(), gameData))
                    .count();
            if (exactToHandEffect.maxTargets() > matchingCount) {
                throw new IllegalStateException("Not enough matching cards in graveyard (need "
                        + exactToHandEffect.maxTargets() + ", have " + matchingCount + ")");
            }
        }

        // CR 601.2c: an instant or sorcery whose graveyard targets the server's choice asks for asks for them now,
        // before any cost is paid, and is cast again with them chosen.
        if (!(card.hasType(CardType.LAND) && !castingFaceDown) && !castingFaceDown
                && !castFace.hasType(CardType.CREATURE) && !castFace.hasType(CardType.ENCHANTMENT)
                && !gameQueryService.cardHasType(castFace, CardType.ARTIFACT, gameData, playerId)
                && !castFace.hasType(CardType.PLANESWALKER) && !castFace.hasType(CardType.BATTLE)
                && (castFace.hasType(CardType.SORCERY) || castFace.hasType(CardType.INSTANT)
                || castFace.hasType(CardType.EMBLEM))
                && askHandCastGraveyardTargetsFirst(gameData, playerId, castStart)) {
            HandCastGraveyardTargets graveyardTargets = handCastGraveyardTargets(gameData, playerId, card,
                    cardTypeToStackEntryType(castFace.getType()), filteredSpellEffects, targetId, targetIds,
                    effectiveXValue, kicked, findKickerEffect(gameData, card), giftPromised, chosenCreatureType,
                    unwrappedNeedsSpellTarget, targetingSpellOnStack, physicalSourceCard, adventure,
                    repeatedAdditionalCosts, graveyardIdsBeforeCosts, graveyardCandidatesBeforeCosts,
                    returnToBattlefieldEffect);
            if (graveyardTargets != null && graveyardTargets.choiceBegun()) {
                throw new CastStoppedForGraveyardTargets();
            }
        }
        targets.targetIds = targetIds;
        targets.hasBoundGraveyardTargetGroup = hasBoundGraveyardTargetGroup;
        targets.needsSingleGraveyardTargeting = needsSingleGraveyardTargeting;
        targets.needsGraveyardEffectTargeting = needsGraveyardEffectTargeting;
        targets.needsHandTargeting = needsHandTargeting;
        targets.needsGraveyardOrExileTargeting = needsGraveyardOrExileTargeting;
        targets.graveyardOrExileTargetZone = graveyardOrExileTargetZone;
        targets.needsExileTargeting = needsExileTargeting;
        targets.targetIsExiledCard = targetIsExiledCard;
        targets.hasGraveyardTargetInTargetIds = hasGraveyardTargetInTargetIds;
        targets.targetIsGraveyardCard = targetIsGraveyardCard;
        targets.modalTargetGroupSizes = modalTargetGroupSizes;
        targets.returnToBattlefieldEffect = returnToBattlefieldEffect;
        targets.graveyardIdsBeforeCosts = graveyardIdsBeforeCosts;
    }

    /**
     * Whether the spell's total cost can be paid, checked once its targets are shaped and before their legality is
     * checked (CR 601.2f, 601.2g): checks a hand alternative cost's non-mana parts (X, opponents gaining life,
     * prowl, its availability condition, sacrifices, life, taps, returns, sneak, cards exiled, discarded or revealed
     * and graveyard exiles) and whether its mana can be paid; works out the targeting life tax and the reductions
     * delve, exiling cards and tapping creatures give; checks a bestow cost; and checks whether the mana cost, a
     * battlefield or named alternative cost (which it picks), X, convoke and creature-only or basic-land-only mana
     * can pay the spell, or the escalate mana of a spell cast without paying its mana cost. Throws
     * {@link NotEnoughManaException} when the mana falls short and {@link IllegalStateException} for any other cost
     * that can't be paid; {@code playCardInternal} stops at the payment step only for the first.
     *
     * <p>The pricing values the target phase works out ({@code targetingTax}, the targets a cost change reads and
     * what a hand alternative cost adds for them) stay on {@link CastTargets}: the target phase computes them before
     * this check runs.
     *
     * @param castTargetIds                        the targets as the cast announced them, before they were shaped
     * @param chosenBattlefieldAlternativeManaCost the replacement mana cost a free-play source already set, or null
     */
    private TotalCost checkTotalCost(CastContext ctx, CastOrigin origin, AlternativeCostChoice alternative,
                                     CastFaceChoice face, PreparedSpell prepared, SpellChoices choices,
                                     CastTargets targets, List<UUID> castTargetIds,
                                     String chosenBattlefieldAlternativeManaCost) {
        GameData gameData = ctx.gameData();
        Player player = ctx.player();
        UUID playerId = player.getId();
        boolean kicked = ctx.kicked();
        List<UUID> convokeCreatureIds = ctx.convokeCreatureIds() == null ? List.of() : ctx.convokeCreatureIds();
        Zone castSourceZone = origin.castSourceZone();
        int handCostIndex = origin.handCostIndex();
        HandAlternativeCost chosenAlternativeCost = alternative.chosenAlternativeCost();
        AlternativeCostObjects alternativeObjects = alternative.alternativeObjects();
        boolean choosingBattlefieldAlternativeCost = alternative.choosingBattlefieldAlternativeCost();
        boolean usingBestowCost = alternative.usingBestowCost();
        boolean usingGrantedDiscardAlternativeCost = alternative.usingGrantedDiscardAlternativeCost();
        CollectEvidenceCost collectEvidenceAlternativeCost = alternative.collectEvidenceAlternativeCost();
        boolean usingCollectEvidenceAlternativeCost = alternative.usingCollectEvidenceAlternativeCost();
        Integer alternativeCostDiscardHandCardIndex = alternative.alternativeCostDiscardHandCardIndex();
        boolean usingAlternateCost = alternative.usingAlternateCost();
        boolean usingWarpAlternativeCost = alternative.usingWarpAlternativeCost();
        SourceCastUse sourceUse = face.sourceUse();
        boolean sourceFreePlay = face.sourceFreePlay();
        final Card card = prepared.card();
        AlternateHandCast alternateHandCast = prepared.alternateHandCast();
        int perTargetCost = choices.perTargetCost();
        boolean hasXCost = choices.hasXCost();
        String perTargetManaCost = choices.perTargetManaCost();
        AdditionalSpellCostService.ExtractedCosts additionalCosts = choices.additionalCosts();
        String escalateManaSuffix = choices.escalateManaSuffix();
        AdditionalSpellCostService.CostSelection costSelection = choices.costSelection();
        boolean collectEvidenceCostPaid = choices.collectEvidenceCostPaid();
        boolean castModalBackFace = choices.castModalBackFace();
        Card castFace = choices.castFace();
        int effectiveXValue = choices.effectiveXValue();
        UUID targetId = targets.targetId;
        List<UUID> targetIds = targets.targetIds;
        List<UUID> targetingCostTargetIds = targets.targetingCostTargetIds;
        int targetingTax = targets.targetingTax;
        int handAlternativeCostTargetIncrease = targets.handAlternativeCostTargetIncrease;
        String handAlternativeCostManaSuffix = targets.handAlternativeCostManaSuffix;
        UUID sneakAttackTargetId = null;
        // Validate alternate casting cost if used (e.g. Demon of Death's Gate)
        if (usingAlternateCost) {
            if (usingBestowCost) {
                // Bestow's mana cost and required Aura target are validated below.
            } else if (usingGrantedDiscardAlternativeCost) {
                castingCostService.validateDiscardAlternativeCost(gameData, playerId, castFace,
                        alternativeCostDiscardHandCardIndex, handCostIndex);
            } else if (usingCollectEvidenceAlternativeCost) {
                additionalSpellCostService.validateCollectEvidenceCost(gameData, player, card,
                        collectEvidenceAlternativeCost, alternativeObjects.graveyardExiles());
            } else {
            AlternateHandCast altCast = Optional.ofNullable(alternateHandCast)
                    .orElseThrow(() -> new IllegalStateException("Card does not have an alternate casting cost"));

            // CR 107.3b: an alternative cost without X leaves 0 the only legal X.
            ManaCost castFaceManaCost = gameData.manaCostOf(castFace);
            if (!altCast.isPrototype() && !alternativeCostIncludesX(altCast)
                    && castFaceManaCost != null && castFaceManaCost.hasX()
                    && castFaceXValue(gameData, castFace, castModalBackFace, effectiveXValue) != 0) {
                throw new IllegalStateException("X must be 0 when paying an alternative cost without X");
            }

            if (altCast.getCost(EachOpponentGainsLifeCastingCost.class).isPresent()
                    && gameData.orderedPlayerIds.stream().anyMatch(opponentId ->
                    !opponentId.equals(playerId) && !gameQueryService.canPlayerGainLife(gameData, opponentId))) {
                throw new IllegalStateException("Each opponent must be able to gain life to pay the alternate cost");
            }

            // Prowl: the alternate cost may only be used if the caster dealt combat damage to a
            // player this turn with a creature of the required subtype.
            if (!altCast.prowlDamageSubtypes().isEmpty()
                    && !castingCostService.prowlConditionMet(gameData, playerId, altCast.prowlDamageSubtypes())) {
                throw new IllegalStateException("Prowl cost is not available — no combat damage dealt with the required creature type this turn");
            }

            // General availability gate (e.g. Qasali Ambusher's "if a creature is attacking you and
            // you control a Forest and a Plains").
            if (altCast.availabilityCondition() != null
                    && !conditionEvaluationService.isMet(gameData, altCast.availabilityCondition(),
                            com.github.laxika.magicalvibes.service.effect.ConditionContext.forCasting(playerId))) {
                throw new IllegalStateException("Alternate casting cost is not available — its condition is not met");
            }

            var sacCost = altCast.getCost(SacrificePermanentsCost.class);
            List<UUID> sacrificeIds = alternativeObjects.sacrifices();
            if (sacCost.isPresent()) {
                if (new HashSet<>(sacrificeIds).size() != sacrificeIds.size()) {
                    throw new IllegalStateException("Cannot sacrifice the same permanent more than once");
                }
                if (sacrificeIds.size() != sacCost.get().count()) {
                    throw new IllegalStateException("Must sacrifice exactly " + sacCost.get().count() + " permanents");
                }
                List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
                for (UUID sacId : sacrificeIds) {
                    Permanent toSacrifice = battlefield.stream()
                            .filter(p -> p.getId().equals(sacId))
                            .findFirst()
                            .orElse(null);
                    if (toSacrifice == null) {
                        throw new IllegalStateException("Sacrifice target not found on your battlefield");
                    }
                    if (!gameQueryService.canChooseToSacrificeForCosts(gameData, toSacrifice)) {
                        throw new IllegalStateException("Players can't sacrifice this permanent to cast the alternate cost");
                    }
                    if (!predicateEvaluationService.matchesPermanentPredicate(gameData, toSacrifice, sacCost.get().filter())) {
                        throw new IllegalStateException("Sacrifice target does not match the required filter");
                    }
                }
            }

            var lifeCost = altCast.getCost(LifeCastingCost.class);
            if (lifeCost.isPresent()) {
                int currentLife = gameData.getLife(playerId);
                if (currentLife < lifeCost.get().amount()) {
                    throw new IllegalStateException("Not enough life to pay alternate cost");
                }
            }

            var tapCost = altCast.getCost(TapUntappedPermanentsCost.class);
            if (tapCost.isPresent()) {
                int requiredCount = tapCost.get().count();
                List<UUID> tapIds = alternativeObjects.taps();
                if (tapIds.size() != requiredCount) {
                    throw new IllegalStateException("Must tap exactly " + requiredCount + " permanents");
                }
                List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
                if (new HashSet<>(tapIds).size() != tapIds.size()) {
                    throw new IllegalStateException("Cannot tap the same permanent more than once");
                }
                for (UUID tapId : tapIds) {
                    Permanent toTap = battlefield.stream()
                            .filter(p -> p.getId().equals(tapId))
                            .findFirst()
                            .orElse(null);
                    if (toTap == null) {
                        throw new IllegalStateException("Tap target not found on your battlefield");
                    }
                    if (toTap.isTapped()) {
                        throw new IllegalStateException("Permanent is already tapped");
                    }
                    if (!predicateEvaluationService.matchesPermanentPredicate(toTap, tapCost.get().filter(),
                            FilterContext.of(gameData).withSourceControllerId(playerId))) {
                        throw new IllegalStateException("Tap target does not match the required filter");
                    }
                }
            }

            var returnCost = altCast.getCost(ReturnPermanentsCost.class);
            if (returnCost.isPresent()) {
                int requiredCount = returnCost.get().count();
                List<UUID> returnIds = alternativeObjects.returns();
                if (returnIds.size() != requiredCount) {
                    throw new IllegalStateException("Must return exactly " + requiredCount + " permanents");
                }
                List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
                if (new HashSet<>(returnIds).size() != returnIds.size()) {
                    throw new IllegalStateException("Cannot return the same permanent more than once");
                }
                for (UUID returnId : returnIds) {
                    Permanent toReturn = battlefield == null ? null : battlefield.stream()
                            .filter(p -> p.getId().equals(returnId))
                            .findFirst()
                            .orElse(null);
                    if (toReturn == null) {
                        throw new IllegalStateException("Return target not found on your battlefield");
                    }
                    if (!predicateEvaluationService.matchesPermanentPredicate(gameData, toReturn, returnCost.get().filter())) {
                        throw new IllegalStateException("Return target does not match the required filter");
                    }
                }
            }

            if (altCast.sneak()) {
                sneakAttackTargetId = validateSneakCast(gameData, playerId, alternativeObjects.returns());
            }

            var exileHandCost = altCast.getCost(ExileCardsFromHandCastingCost.class);
            if (exileHandCost.isPresent()) {
                validateExileFromHandAlternateCost(gameData, playerId, card, exileHandCost.get(),
                        alternativeObjects.handExiles(), handCostIndex, effectiveXValue);
            }

            validateAlternateDiscardCosts(gameData, playerId, card, altCast.getCosts(DiscardCardCastingCost.class),
                    alternativeObjects.discards(), handCostIndex);

            var revealHandCost = altCast.getCost(RevealCardsFromHandCastingCost.class);
            if (revealHandCost.isPresent()) {
                validateRevealFromHandAlternateCost(gameData, playerId, card, revealHandCost.get(),
                        alternativeObjects.revealed(), handCostIndex);
            }

            var exileGraveyardCost = altCast.getCost(ExileTopCardsFromGraveyardCastingCost.class);
            if (exileGraveyardCost.isPresent()) {
                findTopMatchingGraveyardCards(gameData, playerId, card, exileGraveyardCost.get());
            }

            var chosenGraveyardExileCost = altCast.getCost(ExileCardFromGraveyardCastingCost.class);
            if (chosenGraveyardExileCost.isPresent()) {
                validateChosenGraveyardExileCost(gameData, playerId, card,
                        chosenGraveyardExileCost.get(), alternativeObjects.graveyardExile());
            }

            // The total cost is the alternative cost with escalate's mana and the cost changes, the chosen targets'
            // included (CR 601.2f, 118.9d).
            var manaCost = altCast.getCost(ManaCastingCost.class);
            if (manaCost.isEmpty()) {
                payFreeCastManaPortion(gameData, playerId, card, effectiveXValue,
                        castingCostService.handAlternativeCostWithoutManaIncrease(
                                gameData, playerId, card, altCast, effectiveXValue, handAlternativeCostTargetIncrease),
                        handAlternativeCostManaSuffix, false);
            }
            if (manaCost.isPresent()) {
                ManaPool pool = gameData.playerManaPools.get(playerId);
                ManaCost cost = castingCostService.applyColoredManaCostReductions(
                        gameData, playerId, card, new ManaCost(manaCost.get().manaCost()
                                + handAlternativeCostManaSuffix),
                        castTargetIds);
                if (cost.hasX() && effectiveXValue < 0) {
                    throw new IllegalStateException("X value cannot be negative");
                }
                ManaCost sacrificedManaCost = computeSacrificedManaCost(
                        gameData, altCast, alternativeObjects.sacrifices());
                int faceDownCostReduction = card.getMorphCost() != null
                        ? castingCostService.getCastCostModifierForFaceDownSpell(gameData, playerId, card) : 0;
                // A face-down morph cast is priced once, as a face-down spell (faceDownCostReduction); the alternate-cost
                // modifier would apply the real card's reductions on top of it.
                int alternateCostModifier = card.getMorphCost() != null ? handAlternativeCostTargetIncrease
                        : alternativeManaCostModifier(gameData, playerId, card, altCast,
                                manaCost.get().manaCost() + handAlternativeCostManaSuffix,
                                cost, effectiveXValue, handAlternativeCostTargetIncrease,
                                computeEmergeManaReduction(gameData, altCast, alternativeObjects.sacrifices()),
                                sacrificedManaCost);
                ManaSpendContext context = spellContext(gameData, playerId, card.getMorphCost() != null
                        ? ManaSpendRules.faceDownSpell(card)
                        : ManaPaidFor.Spell.of(card, kicked && !card.hasKeyword(Keyword.BARGAIN), effectiveXValue));
                boolean canPay = altCast.reduceManaBySacrificedManaCost()
                        ? manaCost.get().treasureManaOnly()
                                ? pool.canPayWithTreasureManaAfterReduction(cost, context, sacrificedManaCost)
                                : cost.canPayAfterReduction(pool, context, sacrificedManaCost, alternateCostModifier)
                        : manaCost.get().treasureManaOnly()
                                ? pool.canPayWithTreasureMana(cost, context, alternateCostXArgument(cost,
                                        effectiveXValue, computeEmergeManaReduction(gameData, altCast,
                                                alternativeObjects.sacrifices()))
                                        + faceDownCostReduction + alternateCostModifier)
                                : cost.canPay(pool, context, alternateCostXArgument(cost, effectiveXValue,
                                        computeEmergeManaReduction(gameData, altCast, alternativeObjects.sacrifices()))
                                        + faceDownCostReduction + alternateCostModifier);
                if (!canPay) {
                    throw new NotEnoughManaException("Not enough mana to pay alternate casting cost");
                }
            }
            }
        }

        int targetingLifeTax = castingCostService.getTargetingLifeTax(
                gameData, playerId, targetId, targetingCostTargetIds);
        // A non-mana alternative cost a permanent offers still pays the spell's cost increases and escalate's mana
        // (CR 118.9d).
        if (usingGrantedDiscardAlternativeCost || usingCollectEvidenceAlternativeCost) {
            payFreeCastManaPortion(gameData, playerId, castFace, 0,
                    castingCostService.getTotalCostChange(gameData, playerId, castFace, 0, null, "",
                            targetingTax + (hasXCost ? 0 : perTargetCost)),
                    perTargetManaCost + escalateManaSuffix, false);
        }
        if (targetingLifeTax > 0 && targetingLifeTax > gameData.getLife(playerId)) {
            throw new IllegalStateException("Not enough life to pay the targeting life cost");
        }
        int selectedDelveReduction = additionalSpellCostService.delveReduction(
                additionalCosts, costSelection.exileGraveyardCardIndices());
        int exileFromHandCostReduction = additionalCosts.exileAnyNumberOfCardsFromHandCost() == null
                ? 0
                : costSelection.discardHandCardIndices().size()
                * additionalCosts.exileAnyNumberOfCardsFromHandCost().genericReductionPerCard();
        int exileFromGraveyardCostReduction = additionalCosts.exileAnyNumberOfCardsFromGraveyardCost() == null
                ? 0
                : (costSelection.exileGraveyardCardIndices() == null
                        ? 0 : costSelection.exileGraveyardCardIndices().size())
                * additionalCosts.exileAnyNumberOfCardsFromGraveyardCost().genericReductionPerCard();
        // A creature tapped for harmonize reduces the total cost by its power as a tapped creature for a spell's own
        // "tap creatures" cost does (CR 702.180a).
        int tapCreaturesCostReduction = (additionalCosts.tapCreaturesForManaCost() == null
                ? 0
                : costSelection.sacrificePermanentIds().size()) + harmonizeTapReduction(gameData, sourceUse);

        if (usingBestowCost) {
            validateBestowManaCost(gameData, playerId, card, targetingTax, escalateManaSuffix);
        }

        // The face being cast is the one whose cost is checked (CR 712.8c).
        int castFaceXValue = castFaceXValue(gameData, castFace, castModalBackFace, effectiveXValue);
        if (!usingAlternateCost && !sourceFreePlay && (castFaceXValue != 0
                || !castingCostService.hasAlternativeZeroCostFromBattlefield(gameData, playerId, castFace))) {
            // Check if a non-zero alternative cost from the battlefield is affordable (e.g. Jodah)
            ManaPool pool = gameData.playerManaPools.get(playerId);
            List<UUID> affordabilityTargetIds = !targetIds.isEmpty()
                    ? targetIds : targetId != null ? List.of(targetId) : List.of();
            int targetBasedCostReduction = castingCostService.computeTargetBasedCostReduction(
                    gameData, playerId, castFace, affordabilityTargetIds);
            // The chosen targets' and the additional costs' changes count toward a minimum total cost (CR 601.2f).
            int changeOutsideModifiers = targetingTax + (hasXCost ? 0 : perTargetCost) - targetBasedCostReduction
                    - exileFromHandCostReduction - exileFromGraveyardCostReduction - tapCreaturesCostReduction;
            // A cost change that depends on where the spell is cast from reads the zone it comes from.
            int additionalCost = castingCostService.getTotalCostChange(gameData, playerId, castFace, castFaceXValue,
                    castSourceZone, kicked, collectEvidenceCostPaid, null, changeOutsideModifiers);
            boolean usingBattlefieldAlternativeCost = false;
            ManaSpendContext spendContext = spellContext(gameData, playerId,
                    ManaPaidFor.Spell.of(castFace, kicked && !castFace.hasKeyword(Keyword.BARGAIN), castFaceXValue));
            String ownManaCost = gameData.baseManaCostOf(castFace);
            String manaCostString = ownManaCost != null
                    ? ownManaCost + perTargetManaCost + escalateManaSuffix : escalateManaSuffix;
            // A disturbed back face has no mana cost of its own (CR 702.146a): its disturb cost is still paid.
            if (!manaCostString.isEmpty() || choosingBattlefieldAlternativeCost
                    && chosenAlternativeCost.exileManaCost() != null) {
                // The permanent's or "next spell" permission's cost the cast names, never one it doesn't
                // (CR 601.2b, 118.9a).
                if (choosingBattlefieldAlternativeCost) {
                    // A cast from exile's foretell, flashforward or waterbend cost is its mana, which the spell's
                    // mana payment pays as it pays a replacement mana cost (CR 118.9d).
                    CastingCostService.AlternativeCostSelection alternativeCost =
                            chosenAlternativeCost.exileManaCost() != null
                            ? new CastingCostService.AlternativeCostSelection(
                                    exileAlternativeManaCost(chosenAlternativeCost, sourceUse), false)
                            : castingCostService.namedAlternativeCostSelection(gameData, playerId, castFace, pool,
                                    paid -> castingCostService.getTotalCostChange(gameData, playerId,
                                            castFace, castFaceXValue, null, kicked, collectEvidenceCostPaid,
                                            paid, changeOutsideModifiers), castSourceZone);
                    if (alternativeCost == null) {
                        throw new IllegalStateException("Cannot pay the alternative cost");
                    }
                    usingBattlefieldAlternativeCost = true;
                    chosenBattlefieldAlternativeManaCost = alternativeCost.manaCost();
                    usingWarpAlternativeCost = alternativeCost.castsWithWarp();
                    // CR 107.3b: a mana alternative cost without {X} forces X to be 0, unless the rest of it
                    // includes X (a flashback cost's discard X cards).
                    if (alternativeCost.manaCost() != null
                            && !(sourceUse instanceof GraveyardCastUse graveyardUse
                            && graveyardUse.costsIncludeX())
                            && !new ManaCost(alternativeCost.manaCost()).hasX()
                            && gameData.manaCostOf(castFace) != null
                            && gameData.manaCostOf(castFace).hasX()
                            && castFaceXValue != 0) {
                        throw new IllegalStateException("X must be 0 when paying the alternative cost");
                    }
                    // CR 107.3b: a life-for-mana-value alternative cost doesn't include {X}, so X must be 0.
                    if (alternativeCost.nonManaCost() instanceof PayLifeEqualToSpellManaValueCost
                            && gameData.manaCostOf(castFace) != null
                            && gameData.manaCostOf(castFace).hasX()
                            && castFaceXValue != 0) {
                        throw new IllegalStateException("X must be 0 when paying life instead of the mana cost");
                    }
                }
            }

            if (!usingBattlefieldAlternativeCost) {
            // For X-cost spells, validate that player can pay colored + generic + xValue + any cost increases
            if (gameData.baseManaCostOf(castFace) != null) {
                ManaCost cost = castingCostService.applyColoredManaCostReductions(
                        gameData, playerId, castFace, new ManaCost(gameData.baseManaCostOf(castFace) + escalateManaSuffix), castTargetIds);
                if (cost.hasX()) {
                    if (castFaceXValue < 0) {
                        throw new IllegalStateException("X value cannot be negative");
                    }
                    int totalAdditionalCost = additionalCost + perTargetCost;
                    List<ManaColor> plannedConvoke = planConvokeContributions(gameData, playerId, castFace,
                            convokeCreatureIds, cost, castFaceXValue + totalAdditionalCost);
                    if (!plannedConvoke.isEmpty()) {
                        // Convoke on an {X} spell (Chord of Calling): tapped creatures pay part of
                        // the colored cost and of X, so the plain pool check would reject it.
                        if (!cost.canPayWithConvoke(pool, spendContext, castFaceXValue + totalAdditionalCost,
                                plannedConvoke)) {
                            throw new NotEnoughManaException("Not enough mana to pay for X=" + castFaceXValue);
                        }
                    } else if (castFace.hasXColorRestriction()) {
                        if (!cost.canPay(pool, spendContext, castFaceXValue, castFace.getXColorRestrictions(),
                                totalAdditionalCost - selectedDelveReduction)) {
                            throw new NotEnoughManaException("Not enough mana to pay for X=" + castFaceXValue);
                        }
                    } else if (!cost.canPay(pool, spendContext, castFaceXValue,
                            totalAdditionalCost - selectedDelveReduction)) {
                        throw new NotEnoughManaException("Not enough mana to pay for X=" + castFaceXValue);
                    }
                } else if (!escalateManaSuffix.isEmpty()) {
                    List<ManaColor> plannedConvoke = planConvokeContributions(
                            gameData, playerId, castFace, convokeCreatureIds, cost, additionalCost);
                    boolean canPay = plannedConvoke.isEmpty()
                            ? cost.canPay(pool, spendContext, 0, additionalCost - selectedDelveReduction)
                            : cost.canPayWithConvoke(pool, spendContext, additionalCost, plannedConvoke);
                    if (!canPay) {
                        throw new NotEnoughManaException("Not enough mana to pay additional cost");
                    }
                }
            }

            // Validate creature-only mana restriction (e.g. Myr Superion)
            if (castFace.isRequiresCreatureMana()) {
                ManaCost creatureCost = castingCostService.applyColoredManaCostReductions(
                        gameData, playerId, castFace, new ManaCost(gameData.baseManaCostOf(castFace) + escalateManaSuffix), castTargetIds);
                int additionalCostForCreature = castingCostService.getCastCostModifier(
                        gameData, playerId, castFace, castFaceXValue, null, kicked, collectEvidenceCostPaid);
                if (!creatureCost.canPayCreatureOnly(pool, spendContext, additionalCostForCreature)) {
                    throw new IllegalStateException("Can only spend mana produced by creatures to cast this spell");
                }
            }
            if (castFace.isRequiresBasicLandMana()) {
                ManaCost basicLandCost = castingCostService.applyColoredManaCostReductions(
                        gameData, playerId, castFace, new ManaCost(gameData.baseManaCostOf(castFace) + escalateManaSuffix), castTargetIds);
                int additionalCostForBasicLand = castingCostService.getCastCostModifier(
                        gameData, playerId, castFace, castFaceXValue);
                if (!basicLandCost.canPayBasicLandOnly(pool, spendContext, castFaceXValue,
                        additionalCostForBasicLand)) {
                    throw new IllegalStateException("Can only spend mana produced by basic lands to cast this spell");
                }
            }
            }
        } else if (!usingAlternateCost && !escalateManaSuffix.isEmpty()) {
            // Free cast from battlefield (e.g. As Foretold): mana cost is waived, but escalate is still paid.
            ManaPool pool = gameData.playerManaPools.get(playerId);
            int additionalCost = castingCostService.getTotalCostChange(gameData, playerId, castFace, castFaceXValue,
                    castSourceZone, kicked, collectEvidenceCostPaid, "", targetingTax);
            ManaCost escalateOnly = new ManaCost(escalateManaSuffix);
            if (!escalateOnly.canPay(pool, spellContext(gameData, playerId,
                    ManaPaidFor.Spell.of(castFace, kicked && !castFace.hasKeyword(Keyword.BARGAIN), castFaceXValue)),
                    0, additionalCost)) {
                throw new NotEnoughManaException("Not enough mana to pay escalate cost");
            }
        }
        return new TotalCost(targetingLifeTax, exileFromHandCostReduction,
                exileFromGraveyardCostReduction, tapCreaturesCostReduction, sneakAttackTargetId,
                chosenBattlefieldAlternativeManaCost, usingWarpAlternativeCost);
    }

    /**
     * Pays the parts of the spell's cost that tapping its caster's permanents pays before any mana is paid
     * (CR 601.2h): checks the convoke or improvise sources and taps them, working out the mana they pay and whether
     * that mana also covers the kicker or buyback mana, then checks the conspire creatures and taps them. What the
     * chosen targets take off the total cost is worked out first: that cost is locked in before any part of it is paid,
     * so tapping a target changes nothing about it (CR 601.2f).
     */
    private Assistance assist(CastContext ctx, CastOrigin origin, AlternativeCostChoice alternative,
                              PreparedSpell prepared, SpellChoices choices, CastTargets targets, TotalCost totalCost,
                              List<UUID> castTargetIds) {
        GameData gameData = ctx.gameData();
        UUID playerId = ctx.player().getId();
        boolean kicked = ctx.kicked();
        boolean buyback = ctx.buyback();
        CastAssistanceTaps assistanceTaps = ctx.assistanceTaps();
        CastRequest castRequest = ctx.request();
        List<UUID> convokeCreatureIds = ctx.convokeCreatureIds() == null ? List.of() : ctx.convokeCreatureIds();
        List<UUID> conspireCreatureIds = ctx.conspireCreatureIds() == null ? List.of() : ctx.conspireCreatureIds();
        boolean usingAlternateCost = alternative.usingAlternateCost();
        final Card card = prepared.card();
        int targetBasedCostReduction = castingCostService.computeTargetBasedCostReduction(gameData, playerId,
                choices.castFace(), !targets.targetIds.isEmpty() ? targets.targetIds
                        : targets.targetId != null ? List.of(targets.targetId) : List.of());
        // Validate and apply convoke or improvise
        List<ManaColor> convokeContributions = List.of();
        boolean kickerManaFoldedIntoSpellCost = false;
        String buybackManaFoldedIntoSpellCost = "";
        boolean hasConvoke = card.getKeywords().contains(Keyword.CONVOKE)
                || hasSpellCastingAbilityGrantForCard(gameData, playerId, card, Keyword.CONVOKE);
        boolean hasImprovise = card.getKeywords().contains(Keyword.IMPROVISE)
                || hasSpellCastingAbilityGrantForCard(gameData, playerId, card, Keyword.IMPROVISE);
        if (!convokeCreatureIds.isEmpty() && !hasConvoke && !hasImprovise) {
            throw new IllegalStateException(card.getName() + " doesn't have convoke");
        }
        if (!convokeCreatureIds.isEmpty() && (hasConvoke || hasImprovise)) {
            KickerEffect convokeKicker = findKickerEffect(gameData, card);
            boolean convokePaysKicker = kicked && convokeKicker != null && convokeKicker.hasManaCost()
                    && !usingAlternateCost && !new ManaCost(convokeKicker.cost()).hasX();
            kickerManaFoldedIntoSpellCost = convokePaysKicker;
            // Buyback is an additional cost, so its mana is part of the total cost convoke can pay (CR 601.2f).
            BuybackEffect convokeBuyback = buyback ? findBuybackEffect(card) : null;
            if (convokeBuyback != null && convokeBuyback.hasManaCost()
                    && !convokeBuyback.hasLifeCost() && !convokeBuyback.hasSacrificeCost()) {
                buybackManaFoldedIntoSpellCost = convokeBuyback.cost();
            }
            ConvokedCost convoked = convokedCost(ctx, origin, choices, targets, totalCost, castTargetIds,
                    targetBasedCostReduction,
                    (convokePaysKicker ? convokeKicker.cost() : "") + buybackManaFoldedIntoSpellCost);
            List<ManaColor> contributions = collectConvokeContributions(gameData, playerId, card, convokeCreatureIds,
                    hasConvoke, hasImprovise, convoked.cost(), convoked.additionalGeneric());
            requireEachContributionNeeded(card, convoked, contributions);
            List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
            List<Permanent> validatedSources = convokeCreatureIds.stream()
                    .map(creatureId -> battlefield.stream().filter(p -> p.getId().equals(creatureId)).findFirst().orElseThrow())
                    .toList();
            assistanceTaps.tap(validatedSources);
            convokeContributions = contributions;
        }

        // Validate and apply conspire (CR 702.78a, 702.78b): each instance of conspire is paid separately,
        // under its own CONSPIRE part, by tapping two untapped creatures you control that each share a
        // color with this spell. Conspire is an additional cost, so the normal mana cost is still paid
        // below. Paying it records one pending copy per instance paid (gameData.conspiredSpellCopyCounts),
        // queuing a "copy it, you may choose a new target for the copy" trigger per instance above the
        // spell when spell-cast triggers are collected in finishSpellCast().
        if (!conspireCreatureIds.isEmpty()) {
            int conspireInstances = (card.getKeywords().contains(Keyword.CONSPIRE) ? 1 : 0)
                    + castingCostService.spellCastingAbilityGrantValues(gameData, playerId, card, Keyword.CONSPIRE, Zone.HAND).size();
            if (conspireInstances == 0) {
                throw new IllegalStateException(card.getName() + " doesn't have conspire");
            }
            List<List<UUID>> conspirePayments = CastCosts.conspirePayments(castRequest.costPayments()).stream()
                    .filter(paid -> !paid.isEmpty()).toList();
            if (conspirePayments.stream().anyMatch(paid -> paid.size() != 2)
                    || conspireCreatureIds.stream().distinct().count() != conspireCreatureIds.size()) {
                throw new IllegalStateException("Conspire requires two different untapped creatures you control");
            }
            Set<CardColor> spellColors = gameQueryService.getEffectiveCardColors(gameData, card);
            if (spellColors.isEmpty()) {
                throw new IllegalStateException(card.getName() + " is colorless and can't be cast with conspire");
            }
            List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
            List<Permanent> conspireCreatures = new ArrayList<>();
            for (UUID creatureId : conspireCreatureIds) {
                Permanent creature = battlefield.stream()
                        .filter(p -> p.getId().equals(creatureId))
                        .findFirst()
                        .orElse(null);
                if (creature == null) {
                    throw new IllegalStateException("Conspire creature not found on your battlefield");
                }
                if (!gameQueryService.isCreature(gameData, creature)) {
                    throw new GameActionException(GameText.of(FaceDownVisibility.ref(gameData, creature),
                            " is not a creature"));
                }
                if (creature.isTapped()) {
                    throw new GameActionException(GameText.of(FaceDownVisibility.ref(gameData, creature),
                            " is already tapped"));
                }
                if (creature.isTapRestrictedUnlessAttacking()) {
                    throw new GameActionException(GameText.of(FaceDownVisibility.ref(gameData, creature),
                            " can't become tapped unless it is attacking"));
                }
                if (gameQueryService.cantBeChosen(gameData, creature)) {
                    throw new GameActionException(GameText.of(FaceDownVisibility.ref(gameData, creature),
                            " can't be chosen"));
                }
                if (spellColors != null && !spellColors.isEmpty()) {
                    Set<CardColor> creatureColors = gameQueryService.getEffectiveColors(gameData, creature);
                    if (spellColors.stream().noneMatch(creatureColors::contains)) {
                        throw new GameActionException(GameText.of(FaceDownVisibility.ref(gameData, creature),
                                " does not share a color with " + card.getName()));
                    }
                }
                conspireCreatures.add(creature);
            }
            assistanceTaps.tap(conspireCreatures);
            assistanceTaps.conspire(card.getId(), conspirePayments.size());
        }
        return new Assistance(convokeContributions, kickerManaFoldedIntoSpellCost, buybackManaFoldedIntoSpellCost,
                targetBasedCostReduction);
    }

    /**
     * The costs and checks of a cast that come before its mana is paid (CR 601.2h): checks a granted discard
     * alternative cost against the additional costs, notes the buyback mana as the spell's minimum mana offset,
     * checks buyback life, pays a land's play cost, checks and asks about a commander tax paid with life (which
     * {@link #payTotalCost} pays once the mana is), removes the card from its source list (the first change a normal
     * cast can't undo), reads the optional cost objects, notes a command-zone cast, notes the stack size before the
     * casting costs and checks a buyback discard.
     */
    private Prepayment prepay(CastContext ctx, CastOrigin origin, AlternativeCostChoice alternative,
                              CastFaceChoice face, PreparedSpell prepared, SpellChoices choices) {
        GameData gameData = ctx.gameData();
        Player player = ctx.player();
        UUID playerId = player.getId();
        int cardIndex = ctx.cardIndex();
        boolean kicked = ctx.kicked();
        boolean buyback = ctx.buyback();
        CastRequest castRequest = ctx.request();
        CastStartState castStart = origin.castStart();
        boolean commandCast = origin.commandCast();
        int handCostIndex = origin.handCostIndex();
        boolean usingGrantedDiscardAlternativeCost = alternative.usingGrantedDiscardAlternativeCost();
        Integer alternativeCostDiscardHandCardIndex = alternative.alternativeCostDiscardHandCardIndex();
        boolean castingFaceDown = face.castingFaceDown();
        List<Card> hand = prepared.hand();
        final Card card = prepared.card();
        AdditionalSpellCostService.ExtractedCosts additionalCosts = choices.additionalCosts();
        AdditionalSpellCostService.CostSelection costSelection = choices.costSelection();
        List<String> repeatedAdditionalCosts = choices.repeatedAdditionalCosts();
        Card castFace = choices.castFace();
        if (usingGrantedDiscardAlternativeCost) {
            validateAlternativeCostDiscardDoesNotOverlapAdditionalCosts(
                    additionalCosts, costSelection, alternativeCostDiscardHandCardIndex, card);
        }
        BuybackEffect buybackEffect = findBuybackEffect(card);
        gameData.castInProgress.minimumManaOffset = buyback && buybackEffect != null && buybackEffect.hasManaCost()
                ? new ManaCost(buybackEffect.cost()).getManaValue() : 0;
        if (buyback && buybackEffect != null && buybackEffect.hasLifeCost()) {
            additionalSpellCostService.validatePayLifeCost(gameData, player, card, buybackEffect.lifeCost());
        }
        if (card.hasType(CardType.LAND) && !castingFaceDown) {
            payLandPlayCost(gameData, playerId, card);
        }
        if (commandCast) {
            validateCommanderTaxLifePayment(gameData, playerId, card);
            // The tax paid with life is paid before the other costs are validated, so its Lich's Duel Mastery
            // sacrifice is asked here, before anything is paid (CR 601.2h, CR 119.4).
            askCastCostSacrificesFirst(gameData, player, castStart, Set.of(),
                    commanderTaxLife(gameData, card) > 0 ? 1 : 0);
        }
        hand.remove(cardIndex);
        OptionalCostObjects optionalObjects = optionalCostObjects(gameData, playerId, card, castRequest, kicked,
                buyback, repeatedAdditionalCosts, handCostIndex);
        if (commandCast) gameData.pendingCommandCasts.put(card.getId(), gameData.commandCastCardId);
        int stackBeforeCastingCosts = gameData.stack.size();
        if (buyback && buybackEffect != null && buybackEffect.hasDiscardCost()) {
            if (buybackEffect.hasRandomDiscardCost()) {
                if (gameData.playerHands.get(playerId).size() < buybackEffect.discardCount()) {
                    throw new IllegalStateException("Must discard a card at random to pay buyback cost");
                }
            } else {
                additionalSpellCostService.validateDiscardXCardsCost(
                        gameData, player, card, new DiscardXCardsCost(), buybackEffect.discardCount(),
                        optionalObjects.buybackDiscards(gameData), -1);
            }
        }
        AdditionalSpellCostService.CostSelection paymentCostSelection = usingGrantedDiscardAlternativeCost
                ? adjustCostSelectionAfterAlternativeCostDiscard(costSelection, alternativeCostDiscardHandCardIndex)
                : costSelection;
        // The spell is the physical card with the face being cast up (CR 712.8c): what the payment records and what the
        // stack holds keep the card's identity.
        Card castCharacteristics = castFace;
        return new Prepayment(buybackEffect, optionalObjects, stackBeforeCastingCosts, paymentCostSelection,
                castCharacteristics);
    }

    /**
     * Plays a land: it doesn't use the stack and goes straight onto the battlefield (CR 305.1), unless a clone
     * replacement asks what it enters as first; then its entry abilities run, it counts as played and priority
     * moves on.
     */
    private void playLand(CastContext ctx, CastOrigin origin, PreparedSpell prepared, SpellChoices choices) {
        GameData gameData = ctx.gameData();
        Player player = ctx.player();
        UUID playerId = player.getId();
        Zone castSourceZone = origin.castSourceZone();
        Card preparedCard = prepared.preparedCard();
        boolean playingModalBackLand = prepared.playingModalBackLand();
        final Card card = prepared.card();
        int effectiveXValue = choices.effectiveXValue();
        // Lands bypass the stack — go directly onto battlefield
        Card landFace = selectedModalDoubleFacedLandFace(card, effectiveXValue);
        Permanent permanent = new Permanent(playingModalBackLand ? preparedCard : card);
        permanent.setCard(landFace);
        gameLogService.append(gameData, GameLog.playerPlays(player.getUsername(), landFace));
        log.info("Game {} - {} plays {}", gameData.id, player.getUsername(), landFace.getName());
        permanent.setEnteredFromZone(castSourceZone);
        if (cloneService.prepareCloneReplacementEffect(gameData, playerId, landFace, null, effectiveXValue, true)) {
            gameData.cloneOperation.preparedPermanent = permanent;
            return;
        }
        battlefieldEntryService.putLandOntoBattlefield(gameData, playerId, permanent, castSourceZone);

        // A land whose entry is replaced by "sacrifice an untapped [land] instead" (Balduvian
        // Trading Post) parks the entry on a permanent choice; ETB effects and auto-pass must
        // wait until that choice resumes the entry, which is when that land is played. Playing a land puts it onto
        // the battlefield (CR 305.1): a land on it is played even while its entering still asks for a choice.
        boolean landEntered = !gameData.interaction.isAwaitingInput()
            || gameData.playerBattlefields.getOrDefault(playerId, List.of()).contains(permanent);
        if (!gameData.interaction.isAwaitingInput()) {
            // Process ETB effects for lands (e.g. Glimmerpost)
            battlefieldEntryService.processLandETBEffects(gameData, playerId, landFace);
        }
        if (landEntered) {
            ActionEvents.landPlayed(gameData, playerId, landFace);
        }
        if (!gameData.interaction.isAwaitingInput()) {
            turnProgressionService.resolveAutoPass(gameData);
        }
    }

    /**
     * Checks and pays a spell's total cost (CR 601.2f, 601.2h), for a permanent spell and an instant or sorcery alike:
     * the target-based cost reduction, then every non-mana additional, splice, kicker and buyback cost up front, so an
     * unpayable one stops the cast before anything is paid; then asks which permanents its costs sacrifice, checks and
     * prices waterbend and the sacrifice and counter cost reductions, checks delve, snapshots the pool for converge,
     * sunburst and the colors spent, pays the alternative or mana cost, then kicker, buyback and splice; only then the
     * assistance and waterbend taps, the cost reductions' sacrifices and counter removals and a commander tax paid
     * with life, so a cast its mana can't pay is reversed with none of them paid (CR 734.1); then the additional
     * costs, casualty, the repeatable costs, behold, the per-target life cost, the imposed sacrifice tax, the targeting
     * life tax and the source permission's costs, records converge and the colors spent, defers the cast-cost
     * triggers and restores a modal spell's printed mana cost.
     *
     * <p>The two kinds still differ in the order and the formulas of several steps; each difference is a check of
     * {@code permanentSpell}, which is {@code true} when the spell is cast as a permanent spell (face down, or with a
     * permanent card type). Only a permanent spell pays a behold-and-exile cost; an instant's or sorcery's payment has
     * no beheld card, and its phyrexian life and alternative-cost sacrificed toughness are 0.
     */
    private CastPayment payTotalCost(CastContext ctx, CastOrigin origin, CostReductionChoice costReduction,
            AlternativeCostChoice alternative, CastFaceChoice face, PreparedSpell prepared, SpellChoices choices,
            CastTargets targets, TotalCost totalCost, Assistance assistance, Prepayment prepayment,
            List<UUID> castTargetIds, boolean permanentSpell) {
        GameData gameData = ctx.gameData();
        Player player = ctx.player();
        UUID playerId = ctx.player().getId();
        Integer phyrexianLifeCount = ctx.phyrexianLifeCount();
        boolean kicked = ctx.kicked();
        List<Integer> discardHandCardIndices = ctx.additional().handCards() == null ? List.of()
                : ctx.additional().handCards();
        List<UUID> imposedSacrificePermanentIds = ctx.imposedSacrificePermanentIds() == null ? List.of()
                : ctx.imposedSacrificePermanentIds();
        boolean buyback = ctx.buyback();
        boolean waterbendPaid = ctx.waterbendPaid();
        CastAssistanceTaps assistanceTaps = ctx.assistanceTaps();
        CastStartState castStart = origin.castStart();
        Zone castSourceZone = origin.castSourceZone();
        int handCostIndex = origin.handCostIndex();
        List<UUID> costReductionSacrificeIds = costReduction.costReductionSacrificeIds();
        Card sacrificeReductionFace = costReduction.sacrificeReductionFace();
        boolean hasSacrificeForCostReduction = costReduction.hasSacrificeForCostReduction();
        RemoveCountersForCostReductionEffect counterCostReductionEffect = costReduction.counterCostReductionEffect();
        boolean hasCounterRemovalForCostReduction = costReduction.hasCounterRemovalForCostReduction();
        AlternativeCostObjects alternativeObjects = alternative.alternativeObjects();
        boolean usingBestowCost = alternative.usingBestowCost();
        boolean usingGrantedDiscardAlternativeCost = alternative.usingGrantedDiscardAlternativeCost();
        boolean usingCollectEvidenceAlternativeCost = alternative.usingCollectEvidenceAlternativeCost();
        boolean usingAlternateCost = alternative.usingAlternateCost();
        boolean castingFaceDown = face.castingFaceDown();
        SourceCastUse sourceUse = face.sourceUse();
        boolean ownManaCostUnpaid = face.ownManaCostUnpaid();
        final Card card = prepared.card();
        final String printedManaCost = prepared.printedManaCost();
        AlternateHandCast alternateHandCast = prepared.alternateHandCast();
        int effectiveXValue = choices.effectiveXValue();
        int perTargetCost = choices.perTargetCost();
        boolean hasXCost = choices.hasXCost();
        String perTargetManaCost = choices.perTargetManaCost();
        AdditionalSpellCostService.ExtractedCosts additionalCosts = choices.additionalCosts();
        List<Integer> casualtyValues = choices.casualtyValues();
        List<UUID> casualtyCreatureIds = choices.casualtyCreatureIds();
        // A permanent spell, e.g. an instant creature, skips splice costs (refactors entry 100).
        List<SpliceEffect> pendingSpliceCosts = permanentSpell ? List.of() : choices.pendingSpliceCosts();
        List<UUID> spliceCostPermanentIds = permanentSpell ? List.of() : choices.spliceCostPermanentIds();
        List<String> repeatedAdditionalCosts = choices.repeatedAdditionalCosts();
        String escalateManaSuffix = choices.escalateManaSuffix();
        AdditionalSpellCostService.CostSelection costSelection = choices.costSelection();
        boolean collectEvidenceCostPaid = choices.collectEvidenceCostPaid();
        boolean castModalBackFace = choices.castModalBackFace();
        Card castFace = choices.castFace();
        UUID targetId = targets.targetId;
        List<UUID> targetIds = targets.targetIds;
        int targetingTax = targets.targetingTax;
        int targetingLifeTax = totalCost.targetingLifeTax();
        int exileFromHandCostReduction = totalCost.exileFromHandCostReduction();
        int exileFromGraveyardCostReduction = totalCost.exileFromGraveyardCostReduction();
        int tapCreaturesCostReduction = totalCost.tapCreaturesCostReduction();
        String chosenBattlefieldAlternativeManaCost = totalCost.chosenBattlefieldAlternativeManaCost();
        List<ManaColor> convokeContributions = assistance.convokeContributions();
        boolean kickerManaFoldedIntoSpellCost = assistance.kickerManaFoldedIntoSpellCost();
        String buybackManaFoldedIntoSpellCost = assistance.buybackManaFoldedIntoSpellCost();
        BuybackEffect buybackEffect = prepayment.buybackEffect();
        OptionalCostObjects optionalObjects = prepayment.optionalObjects();
        int stackBeforeCastingCosts = prepayment.stackBeforeCastingCosts();
        AdditionalSpellCostService.CostSelection paymentCostSelection = prepayment.paymentCostSelection();
        Card castCharacteristics = prepayment.castCharacteristics();
        Integer webSlingingReturnedCreatureManaValue = null;
        int resolvedXValue = effectiveXValue;
        List<UUID> costReductionTargetIds = !targetIds.isEmpty() ? targetIds
                : (targetId != null ? List.of(targetId) : List.of());
        int perTargetLifeCost = card.getAdditionalLifeCostPerTarget() * costReductionTargetIds.size();
        if (perTargetLifeCost > 0 && (perTargetLifeCost > gameData.getLife(playerId)
                || !gameQueryService.canPlayerLoseLife(gameData, playerId))) {
            throw new IllegalStateException("Not enough life to pay the per-target life cost");
        }
        int targetSubtypeCostReduction = assistance.targetBasedCostReduction();
        boolean needsConvergeValue;
        java.util.EnumMap<ManaColor, Integer> colorsSpentSnapshot = null;
        java.util.EnumMap<ManaColor, Integer> convergeSnapshot = null;
        // An instant or sorcery snapshots the pool before its checks, not at payment (refactors entry 100).
        if (!permanentSpell) {
            needsConvergeValue = needsConvergeValue(gameData, card);
            colorsSpentSnapshot = gameData.playerManaPools.get(playerId).getAllManaTotals();
            convergeSnapshot = needsConvergeValue
                    ? gameData.playerManaPools.get(playerId).getColoredManaTotals()
                    : null;
        }
        // CR 601.2h: a cast either completes or leaves the game state untouched — reject an
        // unpayable non-mana additional cost up front, before any cost is consumed. A throw
        // later in the pay chain would keep the mana (and costs) already paid.
        KickerEffect kickerEffect = findKickerEffect(gameData, card);
        int collectEvidenceMinimumManaValue = additionalSpellCostService
                .resolveCollectEvidenceMinimumManaValue(
                        gameData, additionalCosts.collectEvidenceCost(), targetId, targetIds);
        validateCardFlashAdditionalCost(gameData, player, card, additionalCosts, costSelection);
        boolean waterbendCostPaid = isWaterbendCostPaid(additionalCosts, waterbendPaid);
        additionalSpellCostService.validateAll(gameData, player, card, additionalCosts, costSelection,
                additionalCosts.tieredManaCost() != null ? choices.modeEncoding() : effectiveXValue,
                waterbendCostPaid, collectEvidenceMinimumManaValue, ownManaCostUnpaid);
        additionalSpellCostService.validateRepeatableGraveyardExileCost(
                gameData, player, card, additionalCosts.repeatableManaCost(), repeatedAdditionalCosts,
                optionalObjects.repeatedExiles(gameData));
        // Only a permanent spell pre-checks its repeatable hand discard (refactors entry 100).
        if (permanentSpell) {
            additionalSpellCostService.validateRepeatableHandDiscardCost(
                    gameData, player, card, additionalCosts.repeatableManaCost(), repeatedAdditionalCosts,
                    optionalObjects.repeatedDiscards(gameData), -1);
        }
        AdditionalSpellCostService.ChosenCreatureOrWarpedCard chosenObject =
                additionalCosts.chosenCreatureOrWarpedCardCost() == null ? null
                        : additionalSpellCostService.validateChosenCreatureOrWarpedCard(
                                gameData, player, card, costSelection.chosenObjectId());
        // CR 708.4: a cost counted from the spell's mana symbols sees only the face-down spell, which has none.
        Card imposedTaxCard = castingFaceDown ? CastingPermissionService.faceDownSpellCharacteristics(card) : card;
        // A permanent spell checks the imposed tax before delve, splice and discard X (refactors entry 100).
        if (permanentSpell) {
            validateImposedSacrificeTax(gameData, player, imposedTaxCard, imposedSacrificePermanentIds);
        }
        int delveReduction = 0;
        // An instant or sorcery checks delve here, before the cost reductions (refactors entry 100).
        if (!permanentSpell) {
            delveReduction = checkDelve(gameData, player, card, additionalCosts, costSelection,
                    castingCostService.maximumDelveReduction(
                            gameData, playerId, card, resolvedXValue + perTargetCost,
                            castingCostService.getCastCostModifier(
                                    gameData, playerId, card, resolvedXValue, null, kicked, collectEvidenceCostPaid)
                                    - targetSubtypeCostReduction - tapCreaturesCostReduction + targetingTax,
                            chosenBattlefieldAlternativeManaCost));
        }
        validateSpliceCosts(gameData, player, card, pendingSpliceCosts, spliceCostPermanentIds);
        if (additionalCosts.discardXCardsCost() != null) {
            additionalSpellCostService.validateDiscardXCardsCost(gameData, player, card,
                    additionalCosts.discardXCardsCost(), resolvedXValue, discardHandCardIndices, handCostIndex);
        }
        if (!permanentSpell) {
            validateImposedSacrificeTax(gameData, player, imposedTaxCard, imposedSacrificePermanentIds);
        }
        validateKickerAndBuybackCosts(gameData, player, card, kicked, kickerEffect, buyback, buybackEffect,
                optionalObjects);

        askCastCostSacrificesFirst(gameData, player, castStart, withSourceSacrifices(
                sourceUse, castCostSacrificeIds(
                gameData, player, card, additionalCosts, paymentCostSelection,
                optionalObjects,
                hasSacrificeForCostReduction ? costReductionSacrificeIds : List.of(),
                usingAlternateCost && !usingBestowCost
                        && !usingGrantedDiscardAlternativeCost && !usingCollectEvidenceAlternativeCost
                        ? alternateHandCast : null,
                alternativeObjects.sacrifices(), casualtyCreatureIds, imposedSacrificePermanentIds,
                pendingSpliceCosts, spliceCostPermanentIds)), castLifePayments(gameData, player,
                // A permanent spell's life payments count no X life and add the kicker and buyback mana folded into
                // its convoke cost (refactors entry 100).
                castCharacteristics, additionalCosts, paymentCostSelection, permanentSpell ? 0 : resolvedXValue,
                kicked ? kickerEffect : null, buyback ? buybackEffect : null, !usingAlternateCost,
                phyrexianLifeCount, resolvedXValue,
                castingCostService.getCastCostModifier(gameData, playerId, card) + targetingTax
                        + (hasXCost ? 0 : perTargetCost),
                perTargetManaCost + alternativeAdditionalManaSuffix(additionalCosts, paymentCostSelection)
                        + (permanentSpell && kickerManaFoldedIntoSpellCost ? kickerEffect.cost() : "")
                        + (permanentSpell ? buybackManaFoldedIntoSpellCost : "") + escalateManaSuffix,
                usingAlternateCost && !usingBestowCost
                        && !usingGrantedDiscardAlternativeCost && !usingCollectEvidenceAlternativeCost
                        ? alternateHandCast : null,
                (perTargetLifeCost > 0 ? 1 : 0) + (targetingLifeTax > 0 ? 1 : 0)
                        + sourceLifePayments(gameData, playerId, sourceUse)));
        // Only a permanent spell clears the previous cast's grants (refactors entry 100).
        if (permanentSpell) {
            // Clear the previous cast's grants before this cast's payment can grant new counters.
            gameData.clearSpellEntryGrants(card.getId());
        }
        int waterbendAdditionalGenericCost = waterbendCostPaid
                ? additionalCosts.waterbendCost().effectiveAmount(resolvedXValue) : 0;
        // The waterbend taps, the sacrifices and the counter removals that reduce the cost are checked and priced now
        // but paid only once the mana is: a cast its mana can't pay is reversed with none of them paid (CR 601.2h,
        // 734.1), and its total cost is locked in before any of them changes the game (CR 601.2f).
        List<Permanent> waterbendTaps = waterbendTaps(gameData, player, card, additionalCosts.waterbendCost(),
                // A permanent spell taps from its own cost selection (refactors entry 100).
                (permanentSpell ? costSelection : paymentCostSelection).sacrificePermanentIds(),
                resolvedXValue, waterbendCostPaid);
        convokeContributions = appendManaContributions(convokeContributions,
                java.util.Collections.nCopies(waterbendTaps.size(), null));

        List<Permanent> costReductionSacrifices = hasSacrificeForCostReduction
                ? validateSacrificeCreaturesForCostReduction(
                        gameData, player, sacrificeReductionFace, costReductionSacrificeIds)
                : List.of();
        int sacrificeCostReduction = hasSacrificeForCostReduction
                ? (int) costReductionSacrifices.stream().distinct().count()
                        * sacrificeCreaturesForCostReductionEffect(sacrificeReductionFace).reductionPerCreature()
                : 0;
        int counterCostReduction = 0;
        if (hasCounterRemovalForCostReduction) {
            counterCostReduction = removeCountersForCostReduction(
                    gameData, player, card, counterCostReductionEffect, costReductionSacrificeIds);
        }
        // A permanent spell checks delve here, after the cost reductions (refactors entry 100).
        if (permanentSpell) {
            delveReduction = checkDelve(gameData, player, card, additionalCosts, costSelection,
                    castingCostService.maximumDelveReduction(
                            gameData, playerId, card, resolvedXValue,
                            castingCostService.getCastCostModifier(
                                    gameData, playerId, card, effectiveXValue, null, kicked, collectEvidenceCostPaid)
                                    - sacrificeCostReduction - counterCostReduction - targetSubtypeCostReduction
                                    - tapCreaturesCostReduction + targetingTax, chosenBattlefieldAlternativeManaCost));
        }
        ManaPool preManaPaymentPool = (kicked && kickerEffect != null && kickerEffect.hasManaCost())
                || (kicked && kickerEffect != null && kickerEffect.hasForageCost()
                && optionalObjects.forageFood() == null && optionalObjects.forageExiles().isEmpty())
                || (buyback && buybackEffect != null)
                || !pendingSpliceCosts.isEmpty()
                || additionalCosts.lifeOrManaCost() != null
                || additionalCosts.additionalManaCost() != null
                ? new ManaPool(gameData.playerManaPools.get(playerId)) : null;
        // Converge or Sunburst on a permanent: snapshot the pool before payment so the number
        // of distinct colors spent can be counted after it, then carry that count as the stack
        // entry's X — which is what a static "enters with" EnterWithCountersEffect(XValue)
        // reads. Sunburst still needs this snapshot when the card also has a real {X} cost.
        if (permanentSpell) {
            needsConvergeValue = needsConvergeValue(gameData, card);
            convergeSnapshot = needsConvergeValue
                    ? gameData.playerManaPools.get(playerId).getColoredManaTotals()
                    : null;
            // Keep the distinct colored payment available to spell-cast triggers such as
            // Magmablood Archaic, even when the spell itself has no ColorSpentToCast condition.
            colorsSpentSnapshot = gameData.playerManaPools.get(playerId).getAllManaTotals();
        }
        // Only a permanent spell records the toughness its alternative cost sacrificed (refactors entry 100).
        int alternateCostSacrificedToughness = permanentSpell && usingAlternateCost
                ? computeAlternateCostSacrificedToughness(
                        gameData, alternateHandCast, alternativeObjects.sacrifices())
                : 0;
        int phyrexianManaPaidWithLife = 0;
        String spliceManaCost = usingAlternateCost ? "" : spliceManaCostSuffix(pendingSpliceCosts);
        boolean spliceManaPaidWithSpellCost = false;
        if (usingAlternateCost) {
            webSlingingReturnedCreatureManaValue = payAlternativeCost(ctx, origin, alternative, face, prepared,
                    choices, targets, resolvedXValue, castTargetIds);
        } else if (permanentSpell) {
            // A permanent spell with {X} drops the per-target generic mana (refactors entry 100).
            phyrexianManaPaidWithLife = paySpellManaCost(gameData, playerId, castCharacteristics, castFace,
                    castFaceXValue(gameData, castFace, castModalBackFace, resolvedXValue), convokeContributions,
                    phyrexianLifeCount, kicked,
                    sacrificeCostReduction + counterCostReduction + delveReduction + targetSubtypeCostReduction
                            + exileFromHandCostReduction + exileFromGraveyardCostReduction
                            + tapCreaturesCostReduction, targetingTax,
                    (hasXCost ? 0 : perTargetCost) + waterbendAdditionalGenericCost,
                    perTargetManaCost + alternativeAdditionalManaSuffix(additionalCosts, paymentCostSelection)
                            + (kickerManaFoldedIntoSpellCost ? kickerEffect.cost() : "")
                            + buybackManaFoldedIntoSpellCost,
                    escalateManaSuffix, collectEvidenceCostPaid, castTargetIds,
                    chosenBattlefieldAlternativeManaCost);
        } else {
            int spellCostReduction = targetSubtypeCostReduction + sacrificeCostReduction + counterCostReduction
                    + delveReduction + exileFromHandCostReduction + exileFromGraveyardCostReduction
                    + tapCreaturesCostReduction;
            String nonSpliceAdditionalMana = perTargetManaCost
                    + alternativeAdditionalManaSuffix(additionalCosts, paymentCostSelection)
                    + (kickerManaFoldedIntoSpellCost ? kickerEffect.cost() : "")
                    + buybackManaFoldedIntoSpellCost;
            // The generic mana paid per target beyond the first rides in X when the mana paid has the X, else is
            // paid beside a price without X that replaces the mana cost, as an additional cost is (CR 118.9d).
            int perTargetInX = hasXCost && (chosenBattlefieldAlternativeManaCost == null
                    || new ManaCost(chosenBattlefieldAlternativeManaCost).hasX()) ? perTargetCost : 0;
            try {
                paySpellManaCost(gameData, playerId, castCharacteristics, castFace,
                        castFaceXValue(gameData, castFace, castModalBackFace, resolvedXValue)
                                + perTargetInX, convokeContributions,
                        phyrexianLifeCount, kicked, spellCostReduction, targetingTax,
                        perTargetCost - perTargetInX + waterbendAdditionalGenericCost,
                        nonSpliceAdditionalMana + spliceManaCost,
                        escalateManaSuffix, collectEvidenceCostPaid, castTargetIds,
                        chosenBattlefieldAlternativeManaCost);
                spliceManaPaidWithSpellCost = !spliceManaCost.isEmpty();
            } catch (IllegalStateException unaffordableTotal) {
                if (spliceManaCost.isEmpty() || preManaPaymentPool == null) {
                    throw unaffordableTotal;
                }
                // The splice mana could not be folded into the total cost: pay the spell alone and
                // let the splice payment report which part cannot be afforded.
                gameData.playerManaPools.put(playerId, new ManaPool(preManaPaymentPool));
                paySpellManaCost(gameData, playerId, castCharacteristics, castFace,
                        castFaceXValue(gameData, castFace, castModalBackFace, resolvedXValue)
                                + perTargetInX, convokeContributions,
                        phyrexianLifeCount, kicked, spellCostReduction, targetingTax,
                        perTargetCost - perTargetInX + waterbendAdditionalGenericCost,
                        nonSpliceAdditionalMana,
                        escalateManaSuffix, collectEvidenceCostPaid, castTargetIds,
                        chosenBattlefieldAlternativeManaCost);
            }
        }
        if (kicked && kickerEffect != null) {
            payKickerCost(gameData, player, card,
                    kickerManaFoldedIntoSpellCost ? kickerEffect.withoutManaCost() : kickerEffect,
                    optionalObjects, preManaPaymentPool, resolvedXValue);
        }
        if (buyback && buybackEffect != null && buybackManaFoldedIntoSpellCost.isEmpty()) {
            payBuybackCost(gameData, player, card, buybackEffect, optionalObjects, preManaPaymentPool);
        }
        paySpliceCosts(gameData, player, card, pendingSpliceCosts, spliceCostPermanentIds,
                preManaPaymentPool, spliceManaPaidWithSpellCost);
        // The convoke, improvise, conspire and waterbend taps and the cost reductions' sacrifices and counter removals
        // are paid once the mana is: a cast its mana can't pay is reversed with none of them paid (CR 734.1).
        assistanceTaps.complete(gameData);
        payWaterbendTaps(gameData, player, card, waterbendCostPaid, waterbendTaps);
        if (hasSacrificeForCostReduction) {
            sacrificeForSpellCost(gameData, player, card, costReductionSacrifices);
        }
        if (hasCounterRemovalForCostReduction) {
            payRemoveCountersForCostReduction(gameData, player, card, counterCostReductionEffect,
                    costReductionSacrificeIds);
        }
        if (origin.commandCast()) {
            payCommanderTaxWithLife(gameData, playerId, card);
        }
        AdditionalCostPayment additionalCostPayment = payAdditionalCosts(
                gameData, player, card, additionalCosts, paymentCostSelection,
                // A permanent spell's additional costs pay no X life (refactors entry 100).
                permanentSpell ? 0 : resolvedXValue, preManaPaymentPool, resolvedXValue,
                collectEvidenceMinimumManaValue,
                !usingAlternateCost);
        // A permanent spell pays casualty before its repeatable costs (refactors entry 100).
        if (permanentSpell) {
            payCasualty(gameData, player, card, casualtyValues, casualtyCreatureIds, castSourceZone);
        }
        payRepeatableGraveyardExileCost(
                gameData, player, card, additionalCosts.repeatableManaCost(), repeatedAdditionalCosts,
                optionalObjects.repeatedExiles(gameData));
        payRepeatableHandDiscardCost(
                gameData, player, card, additionalCosts.repeatableManaCost(), repeatedAdditionalCosts,
                optionalObjects.repeatedDiscards(gameData), -1);
        // Only an instant or sorcery takes the X an additional cost set (refactors entry 100).
        if (!permanentSpell) {
            resolvedXValue = additionalCostPayment.resolvedXValue();
            payCasualty(gameData, player, card, casualtyValues, casualtyCreatureIds, castSourceZone);
        }
        BeheldCardPayment beholdPayment = null;
        // Only a permanent spell adds creature-spell counters and pays behold (refactors entry 100).
        if (permanentSpell) {
            addCreatureSpellAdditionalCounters(gameData, card, repeatedAdditionalCosts,
                    choices.hasCreatureSpellAdditionalCountersCost());
            beholdPayment = payBeholdCost(
                    gameData, player, card, additionalCosts.beholdCost(), costSelection);
        }
        payPerTargetLifeCost(gameData, player, card, perTargetLifeCost);
        payImposedSacrificeTax(gameData, player, imposedTaxCard, imposedSacrificePermanentIds);
        payTargetingLifeCost(gameData, player, card, targetingLifeTax);
        paySourcePermissionCosts(gameData, player, card, sourceUse);
        resolvedXValue = recordManaSpent(gameData, playerId, card, convergeSnapshot, colorsSpentSnapshot,
                convokeContributions, resolvedXValue);
        deferSpellCastCostTriggers(gameData, stackBeforeCastingCosts);
        if (choices.preservePrintedModeManaCost()) card.setManaCost(printedManaCost);
        return new CastPayment(additionalCostPayment, kickerEffect, waterbendCostPaid, chosenObject, beholdPayment,
                phyrexianManaPaidWithLife, alternateCostSacrificedToughness, webSlingingReturnedCreatureManaValue,
                resolvedXValue, convokeContributions);
    }

    /**
     * The stack entry of a permanent spell, once its total cost is paid (CR 601.2h): an Aura enchanting a card in a
     * hand or a graveyard carries that zone, an Aura with targets for its enters ability carries them past the one it
     * enchants, a permanent spell with several targets carries them all, and any other carries its lone target.
     * {@code permanentEntryType} and {@code stackTarget} were read before its costs were paid; {@code stackX} is the X
     * the payment left for it.
     */
    private StackEntry permanentStackEntry(CastContext ctx, PreparedSpell prepared, Prepayment prepayment,
                                           CastTargets targets, StackEntryType permanentEntryType, UUID stackTarget,
                                           int stackX) {
        UUID playerId = ctx.player().getId();
        Card card = prepared.card();
        Card castCharacteristics = prepayment.castCharacteristics();
        Card stackCard = castCharacteristics;
        UUID targetId = targets.targetId;
        List<UUID> targetIds = targets.targetIds;
        boolean needsHandTargeting = targets.needsHandTargeting;
        boolean needsSingleGraveyardTargeting = targets.needsSingleGraveyardTargeting;
        boolean needsGraveyardEffectTargeting = targets.needsGraveyardEffectTargeting;
        if (card.isAura() && needsHandTargeting) {
            return new StackEntry(
                    permanentEntryType, stackCard, playerId, castCharacteristics.getName(),
                    List.of(), stackX, targetId, null, Map.of(), Zone.HAND, List.of(), List.of()
            );
        } else if (card.isAura() && (needsSingleGraveyardTargeting || needsGraveyardEffectTargeting)) {
            // Reanimation Aura (e.g. Animate Dead): the target is a creature card in a graveyard.
            // Mark the stack entry's target zone as GRAVEYARD so resolution reanimates the enchanted
            // card and attaches the Aura to it (StackResolutionService.resolveEnchantmentSpell), and
            // so on-resolution fizzle checks look in the graveyard rather than on the battlefield.
            return new StackEntry(
                    permanentEntryType, stackCard, playerId, castCharacteristics.getName(),
                    List.of(), stackX, targetId, null, Map.of(), Zone.GRAVEYARD, List.of(), List.of()
            );
        } else if (!targetIds.isEmpty() && card.isAura()) {
            // Aura with ETB targeting (e.g. New Horizons): first target is the aura attachment,
            // remaining targets are for ETB effects
            UUID auraTarget = targetIds.getFirst();
            List<UUID> etbTargets = targetIds.size() > 1
                    ? new ArrayList<>(targetIds.subList(1, targetIds.size())) : List.of();
            return new StackEntry(
                    permanentEntryType, stackCard, playerId, castCharacteristics.getName(),
                    List.of(), stackX, auraTarget, null, Map.of(), null, List.of(), etbTargets
            );
        } else if (!targetIds.isEmpty()) {
            // Multi-target creature (e.g. Burning Sun's Avatar ETB with multiple targets)
            return new StackEntry(
                    permanentEntryType, stackCard, playerId, castCharacteristics.getName(),
                    List.of(), stackX, targetIds
            );
        } else {
            return new StackEntry(
                    permanentEntryType, stackCard, playerId, castCharacteristics.getName(),
                    List.of(), stackX, stackTarget, null
            );
        }
    }

    /**
     * The stack entry of an instant or sorcery, once its total cost is paid (CR 601.2h), shaped by what it targets:
     * graveyard cards chosen through the server's graveyard target choice, divided damage or counters, spells on the
     * stack, kicked targets, cards in graveyards or exile, or permanents and players. Its divided damage and counter
     * assignments are checked here, after its costs are paid. Returns {@code null} when the cast stopped to ask for
     * its graveyard targets (CR 601.2c): the answer puts the spell on the stack and makes it cast.
     *
     * @throws IllegalStateException when its damage or counter assignments, or its graveyard targets, aren't legal
     */
    private StackEntry instantOrSorceryStackEntry(CastContext ctx, CastOrigin origin, CastFaceChoice face,
                                                  PreparedSpell prepared, SpellChoices choices, CastTargets targets,
                                                  CastPayment payment, StackEntryType entryType) {
        GameData gameData = ctx.gameData();
        UUID playerId = ctx.player().getId();
        boolean kicked = ctx.kicked();
        Map<UUID, Integer> damageAssignments = ctx.damageAssignments();
        boolean giftPromised = ctx.giftPromised();
        CardSubtype chosenCreatureType = ctx.chosenCreatureType();
        boolean adventure = ctx.adventure();
        Card physicalSourceCard = origin.physicalSourceCard();
        Map<UUID, Long> graveyardCandidatesBeforeCosts = face.graveyardCandidatesBeforeCosts();
        Card card = prepared.card();
        int effectiveXValue = choices.effectiveXValue();
        List<CardEffect> filteredSpellEffects = choices.filteredSpellEffects();
        AdditionalSpellCostService.ExtractedCosts additionalCosts = choices.additionalCosts();
        List<String> repeatedAdditionalCosts = choices.repeatedAdditionalCosts();
        UUID targetId = targets.targetId;
        List<UUID> targetIds = targets.targetIds;
        List<Integer> variableMixedTargetGroupSizes = targets.variableMixedTargetGroupSizes;
        List<CardEffect> targetingSpellEffects = targets.targetingSpellEffects;
        boolean unwrappedNeedsSpellTarget = targets.unwrappedNeedsSpellTarget;
        boolean unwrappedNeedsTarget = targets.unwrappedNeedsTarget;
        boolean allSpellTargetsAlsoAllowPermanents = targets.allSpellTargetsAlsoAllowPermanents;
        boolean multipleSpellTargets = targets.multipleSpellTargets;
        boolean firstDeclaredGroupTargetsSpell = targets.firstDeclaredGroupTargetsSpell;
        boolean variableMixedTargetGroups = targets.variableMixedTargetGroups;
        boolean targetingSpellOnStack = targets.targetingSpellOnStack;
        boolean hasBoundGraveyardTargetGroup = targets.hasBoundGraveyardTargetGroup;
        boolean needsSingleGraveyardTargeting = targets.needsSingleGraveyardTargeting;
        boolean needsGraveyardEffectTargeting = targets.needsGraveyardEffectTargeting;
        boolean needsGraveyardOrExileTargeting = targets.needsGraveyardOrExileTargeting;
        Zone graveyardOrExileTargetZone = targets.graveyardOrExileTargetZone;
        boolean needsExileTargeting = targets.needsExileTargeting;
        boolean targetIsExiledCard = targets.targetIsExiledCard;
        boolean hasGraveyardTargetInTargetIds = targets.hasGraveyardTargetInTargetIds;
        boolean targetIsGraveyardCard = targets.targetIsGraveyardCard;
        List<Integer> modalTargetGroupSizes = targets.modalTargetGroupSizes;
        ReturnTargetCardsFromGraveyardToBattlefieldEffect returnToBattlefieldEffect = targets.returnToBattlefieldEffect;
        List<UUID> graveyardIdsBeforeCosts = targets.graveyardIdsBeforeCosts;
        int resolvedXValue = payment.xOnStack();
        KickerEffect kickerEffect = payment.kickerEffect();
        HandCastGraveyardTargets graveyardTargets = gameData.announcedHandCastGraveyardTargets != null
                ? new HandCastGraveyardTargets(spellWithChosenGraveyardTargets(
                        gameData.announcedHandCastGraveyardTargets, entryType, card, playerId, resolvedXValue,
                        effectiveXValue))
                : handCastGraveyardTargets(gameData, playerId, card, entryType, filteredSpellEffects, targetId,
                        targetIds, resolvedXValue, kicked, kickerEffect, giftPromised, chosenCreatureType,
                        unwrappedNeedsSpellTarget, targetingSpellOnStack, physicalSourceCard, adventure,
                        repeatedAdditionalCosts, graveyardIdsBeforeCosts, graveyardCandidatesBeforeCosts,
                        returnToBattlefieldEffect);
        if (graveyardTargets != null && graveyardTargets.choiceBegun()) {
            return null; // finishSpellCast handled in handleMultipleCardsChosen
        }
        if (graveyardTargets != null) {
            return graveyardTargets.spell();
        } else if (kicked && damageAssignments != null && !damageAssignments.isEmpty()
                && findKickedDividedDamageEffect(filteredSpellEffects) != null) {
            // Kicked spell with divided damage among any targets (e.g. Fight with Fire)
            DealDividedDamageEffect dividedEffect = findKickedDividedDamageEffect(filteredSpellEffects);
            int expectedTotal = ((Fixed) dividedEffect.totalDamage()).value();
            int totalDamage = damageAssignments.values().stream().mapToInt(Integer::intValue).sum();
            if (totalDamage != expectedTotal) {
                throw new IllegalStateException("Damage assignments must sum to " + expectedTotal);
            }
            // Each announced assignment target (CR 601.2d) has to be legal for the effect. The
            // restriction is evaluated from what the effect declares rather than re-implemented,
            // so this cast-time gate cannot drift from enumeration, and it is layer-aware
            // (CR 613.1d): a planeswalker a type-replacing effect turned into a land is no
            // longer an any target (CR 115.4).
            PermanentPredicate assignmentRestriction =
                    dividedEffect.targetSpec().targetPredicate().permanentRestriction().orElseThrow();
            FilterContext assignmentContext = new FilterContext(gameData, card.getId(), playerId, null, null);
            for (Map.Entry<UUID, Integer> assignment : damageAssignments.entrySet()) {
                UUID target = assignment.getKey();
                boolean isPlayer = gameData.playerIds.contains(target);
                if (!isPlayer) {
                    Permanent perm = gameQueryService.findPermanentById(gameData, target);
                    if (perm == null) {
                        throw new IllegalStateException("Invalid target");
                    }
                    if (!predicateEvaluationService.matchesPermanentPredicate(
                            perm, assignmentRestriction, assignmentContext)) {
                        throw new IllegalStateException(
                                "Target must be a creature, planeswalker, battle, or player");
                    }
                    targetLegalityService.checkSpellPermanentTargetableReason(gameData, perm, card, playerId,
                            List.of(dividedEffect), null)
                            .ifPresent(reason -> { throw new GameActionException(reason); });
                }
                if (assignment.getValue() <= 0) {
                    throw new IllegalStateException("Each damage assignment must be positive");
                }
            }
            return new StackEntry(
                    entryType, card, playerId, card.getName(),
                    filteredSpellEffects, resolvedXValue, null, damageAssignments
            );
        } else if (findChosenCounterDistribution(filteredSpellEffects) != null) {
            // "Distribute X counters among any number of target creatures" (Spoils of War; Grove's
            // Bounty's announced X). X is evaluated from game state and the announced X as the spell is cast; each target needs at least one
            // counter, so X is also the effective cap on the number of targets. X = 0 means no
            // legal division exists, so the spell is cast with no targets and resolves doing
            // nothing. Per-target amounts ride on damageAssignments, like divided damage.
            DistributeCountersAmongTargetsEffect distributeCounters =
                    findChosenCounterDistribution(filteredSpellEffects);
            int expectedTotal = amountEvaluationService.evaluate(gameData, distributeCounters.total(),
                    com.github.laxika.magicalvibes.service.effect.AmountContext.forCasting(playerId,
                            resolvedXValue));
            Map<UUID, Integer> counterAssignments =
                    damageAssignments == null ? Map.of() : damageAssignments;
            if (counterAssignments.isEmpty() && expectedTotal > 0
                    && !distributeCounters.allowsNoTargets()) {
                throw new IllegalStateException("At least one counter assignment is required");
            }
            int assignedTotal = counterAssignments.values().stream().mapToInt(Integer::intValue).sum();
            if (!counterAssignments.isEmpty() && assignedTotal != expectedTotal) {
                throw new IllegalStateException("Counter assignments must sum to " + expectedTotal);
            }
            FilterContext assignmentContext = FilterContext.of(gameData)
                    .withSourceCardId(card.getId())
                    .withSourceControllerId(playerId);
            for (Map.Entry<UUID, Integer> assignment : counterAssignments.entrySet()) {
                Permanent target = gameQueryService.findPermanentById(gameData, assignment.getKey());
                if (target == null || distributeCounters.targetRestriction() == null
                        && !gameQueryService.isCreature(gameData, target)) {
                    throw new IllegalStateException("All targets must be creatures");
                }
                if (card.getTargetFilter() != null) {
                    predicateEvaluationService.validateTargetFilter(
                            card.getTargetFilter(), target, assignmentContext);
                }
                if (distributeCounters.targetRestriction() != null
                        && !predicateEvaluationService.matchesPermanentPredicate(
                        target, distributeCounters.targetRestriction(), assignmentContext)) {
                    throw new IllegalStateException("Target is not a legal target");
                }
                targetLegalityService.validatePermanentTargetableBySpell(
                        gameData, card, assignment.getKey(), playerId);
                if (assignment.getValue() <= 0) {
                    throw new IllegalStateException("Each counter assignment must be positive");
                }
            }
            boolean hasGraveyardTarget = targetIsGraveyardCard || hasGraveyardTargetInTargetIds;
            return new StackEntry(
                    entryType, card, playerId, card.getName(),
                    filteredSpellEffects, resolvedXValue, targetId,
                    null, counterAssignments,
                    hasGraveyardTarget ? Zone.GRAVEYARD : null,
                    hasGraveyardTarget ? graveyardTargetIds(gameData, targetId, targetIds) : List.of(),
                    targetIds
            );
        } else if (EffectResolution.needsDamageDistribution(targetingSpellEffects)) {
            // Validate damage assignments for damage distribution spells. Empty assignments are
            // legal only when the total damage/prevention is 0 (X=0) — sum checks below reject
            // empty when the total is positive.
            if (damageAssignments == null) {
                damageAssignments = Map.of();
            }

            PreventDividedDamageEffect preventDivided = targetingSpellEffects.stream()
                    .filter(PreventDividedDamageEffect.class::isInstance)
                    .map(PreventDividedDamageEffect.class::cast)
                    .findFirst().orElse(null);
            if (preventDivided != null) {
                // "Prevent the next N damage ... to any number of targets, divided as you choose"
                // (Remedy). Per-target shield amounts ride on damageAssignments; each target needs
                // at least 1, so N is the effective cap on the number of targets.
                validateDividedPreventionAssignments(gameData, card, playerId,
                        damageAssignments, preventDivided);
            } else {
                DealDividedDamageEffect dividedEffect =
                        findChosenDividedDamageEffectForCast(
                                gameData, playerId, filteredSpellEffects, resolvedXValue, kicked);

                if (dividedEffect != null) {
                    validateDividedDamageTargetability(gameData, card, playerId,
                            damageAssignments, dividedEffect);
                }

                int totalDamage = damageAssignments.values().stream().mapToInt(Integer::intValue).sum();

                if (dividedEffect != null && dividedEffect.totalDamage() instanceof Fixed fixedTotal) {
                    // Fixed-damage divided damage spell (e.g. Ignite Disorder, Pyrotechnics).
                    // A fixed amount must be divided among at least one target (Pyrotechnics ruling
                    // 2014-11-24); only an X-scaled target count with X = 0 allows choosing none.
                    boolean zeroTargetsChosen = damageAssignments.isEmpty() && dividedEffect.maxTargets() == 0
                            && resolvedXValue == 0
                            && card.getTargetGroups().stream().anyMatch(st -> st.isXScaled());
                    if (totalDamage != fixedTotal.value() && !zeroTargetsChosen) {
                        throw new IllegalStateException("Damage assignments must sum to " + fixedTotal.value());
                    }
                    boolean canTargetPlayers = dividedEffect.canTargetPlayers();
                    // Unbounded (maxTargets 0) among any number of targets: each target needs at
                    // least 1 damage, so the total damage is the effective cap (Pyrotechnics).
                    // A player target group belongs to a separate effect (Fiery Justice's
                    // "target opponent gains 5 life"), so it must not cap the damage targets.
                    boolean cardTargetGroupIsDamage = card.getMaxTargets() > 0
                            && !(card.getTargetFilter() instanceof PlayerPredicateTargetFilter);
                    int maxTargets = dividedEffect.maxTargets() > 0 ? dividedEffect.maxTargets()
                            : (cardTargetGroupIsDamage ? card.getMaxTargets() : fixedTotal.value());
                    if (damageAssignments.size() > maxTargets) {
                        throw new IllegalStateException("Too many targets");
                    }
                    for (Map.Entry<UUID, Integer> assignment : damageAssignments.entrySet()) {
                        boolean isPlayer = gameData.playerIds.contains(assignment.getKey());
                        if (isPlayer) {
                            if (!canTargetPlayers) {
                                throw new IllegalStateException("All targets must be creatures");
                            }
                        } else {
                            Permanent target = gameQueryService.findPermanentById(gameData, assignment.getKey());
                            if (target == null || !isValidDividedDamagePermanentTarget(gameData, target,
                                    dividedEffect)) {
                                throw new IllegalStateException("All targets must be creatures");
                            }
                            if (card.getTargetFilter() != null
                                    && !(card.getTargetFilter() instanceof PlayerPredicateTargetFilter)) {
                                predicateEvaluationService.validateTargetFilter(gameData, card.getTargetFilter(), target);
                            }
                            if (dividedEffect.targetRestriction() != null
                                    && !predicateEvaluationService.matchesPermanentPredicate(
                                    gameData, target, dividedEffect.targetRestriction())) {
                                throw new IllegalStateException("Illegal target for divided damage");
                            }
                        }
                        if (assignment.getValue() <= 0) {
                            throw new IllegalStateException("Each damage assignment must be positive");
                        }
                    }
                } else if (dividedEffect != null
                        && !(dividedEffect.totalDamage() instanceof Fixed)) {
                    // Dynamic total divided as you choose among any number of targets, read as the spell is
                    // cast: for its madness cost when a resolution cast names it (Avacyn's Judgment, CR 702.35a).
                    int expectedTotal = amountEvaluationService.evaluate(gameData,
                            dividedEffect.totalDamage(),
                            com.github.laxika.magicalvibes.service.effect.AmountContext.forCasting(playerId,
                                    resolvedXValue, castForMadnessCost(gameData, playerId)));
                    // CR 601.2d: the division must go among one or more targets, so with a positive total
                    // (X > 0, Fire Covenant) choosing zero targets is illegal. Zero targets only fit a
                    // total of zero, which the sum check below already accepts.
                    boolean zeroTargetsChosen = damageAssignments.isEmpty()
                            && dividedEffect.allowsZeroTargetsWithPositiveTotal();
                    if (totalDamage != expectedTotal && !zeroTargetsChosen) {
                        throw new IllegalStateException("Damage assignments must sum to " + expectedTotal);
                    }
                    if (dividedEffect.maxTargets() > 0
                            && damageAssignments.size() > dividedEffect.maxTargets()) {
                        throw new IllegalStateException("Too many targets");
                    }
                    for (Map.Entry<UUID, Integer> assignment : damageAssignments.entrySet()) {
                        UUID assignedTargetId = assignment.getKey();
                        boolean isPlayer = gameData.playerIds.contains(assignedTargetId);
                        if (isPlayer) {
                            if (!dividedEffect.canTargetPlayers()) {
                                throw new IllegalStateException("All targets must be creatures");
                            }
                        } else {
                            Permanent target = gameQueryService.findPermanentById(gameData, assignedTargetId);
                            if (target == null) {
                                throw new IllegalStateException("Invalid target");
                            }
                            if (!isValidDividedDamagePermanentTarget(gameData, target, dividedEffect)) {
                                throw new IllegalStateException("All targets must be creatures");
                            }
                            if (dividedEffect.targetRestriction() != null
                                    && !predicateEvaluationService.matchesPermanentPredicate(
                                    gameData, target, dividedEffect.targetRestriction())) {
                                throw new IllegalStateException("Illegal target for divided damage");
                            }
                        }
                        if (assignment.getValue() <= 0) {
                            throw new IllegalStateException("Each damage assignment must be positive");
                        }
                    }
                } else {
                    // Damage divided among target creatures — restriction comes from
                    // DealDividedDamageEffect.targetRestriction (Hail of Arrows: attacking;
                    // Fire Covenant: any creature; Rock Slide: attacking/blocking without flying).
                    // Dynamic totals such as Volcanic Wind's battlefield creature count are
                    // evaluated in the same cast-time context as X-based totals.
                    int expectedTotal = dividedEffect == null
                            ? resolvedXValue
                            : amountEvaluationService.evaluate(gameData,
                                    dividedEffect.totalDamage(),
                                    com.github.laxika.magicalvibes.service.effect.AmountContext
                                            .forCasting(playerId, resolvedXValue));
                    if (totalDamage != expectedTotal) {
                        throw new IllegalStateException("Damage assignments must sum to " + expectedTotal);
                    }
                    for (Map.Entry<UUID, Integer> assignment : damageAssignments.entrySet()) {
                        Permanent target = gameQueryService.findPermanentById(gameData, assignment.getKey());
                        if (target == null || !gameQueryService.isCreature(gameData, target)) {
                            throw new IllegalStateException("All targets must be creatures");
                        }
                        if (dividedEffect != null && dividedEffect.targetRestriction() != null
                                && !predicateEvaluationService.matchesPermanentPredicate(
                                        gameData, target, dividedEffect.targetRestriction())) {
                            throw new IllegalStateException("Illegal target for divided damage");
                        }
                        if (assignment.getValue() <= 0) {
                            throw new IllegalStateException("Each damage assignment must be positive");
                        }
                    }
                }
            }
            // A divided-damage spell may also target a player with a separate effect ("Target
            // opponent gains 5 life" — Fiery Justice). That target rides on targetId, is
            // validated against the card's player filter here, and is carried on the stack
            // entry alongside the damage assignments.
            if (card.getTargetFilter() instanceof PlayerPredicateTargetFilter playerFilter) {
                targetLegalityService.validateSpellPlayerTarget(gameData, targetId, playerId, card, playerFilter);
            }
            if (choices.dividedDamageTargetGroupSizes().isEmpty()) {
                return new StackEntry(
                        entryType, card, playerId, card.getName(),
                        filteredSpellEffects, resolvedXValue, targetId, damageAssignments
                );
            } else {
                StackEntry dividedEntry = new StackEntry(
                        entryType, card, playerId, card.getName(), filteredSpellEffects,
                        resolvedXValue, targetId, null, damageAssignments, null, List.of(), targetIds);
                dividedEntry.setTargetGroupSizes(choices.dividedDamageTargetGroupSizes());
                return dividedEntry;
            }
        } else if (unwrappedNeedsSpellTarget && targetingSpellOnStack) {
            if (variableMixedTargetGroups) {
                StackEntry entry = new StackEntry(
                        entryType, card, playerId, card.getName(),
                        filteredSpellEffects, resolvedXValue, null,
                        null, Map.of(), Zone.STACK, List.of(), targetIds
                );
                entry.setTargetGroupSizes(variableMixedTargetGroupSizes);
                return entry;
            } else if (multipleSpellTargets) {
                // Spell targets multiple distinct spells on the stack (e.g. Choreographed Sparks'
                // "both" mode). Each spell target is resolved by its mapped effect via targetIds.
                return new StackEntry(
                        entryType, card, playerId, card.getName(),
                        filteredSpellEffects, resolvedXValue, null,
                        null, Map.of(), Zone.STACK, List.of(), targetIds
                );
            } else if (unwrappedNeedsTarget && !targetIds.isEmpty()) {
                // Spell targets both a spell on the stack and permanent(s) (e.g. Lost in the Mist);
                // a chosen mode's graveyard card also rides in targetCardIds so it is rechecked as a card
                StackEntry entry = new StackEntry(
                        entryType, card, playerId, card.getName(),
                        filteredSpellEffects, resolvedXValue, targetId,
                        null, Map.of(), Zone.STACK,
                        needsSingleGraveyardTargeting ? graveyardTargetIds(gameData, null, targetIds) : List.of(),
                        targetIds
                );
                entry.setPrimaryTargetStoredSeparately(
                        firstDeclaredGroupTargetsSpell || allSpellTargetsAlsoAllowPermanents);
                return entry;
            } else {
                return new StackEntry(
                        entryType, card, playerId, card.getName(),
                        filteredSpellEffects, resolvedXValue, targetId,
                        null, Map.of(), Zone.STACK, List.of(), List.of()
                );
            }
        } else if (kicked && targetId != null && !targetIds.isEmpty()) {
            // Kicked spell with primary target + additional kicked target(s)
            // (e.g. Goblin Barrage: primary = creature, kicked = player)
            List<UUID> kickedTargetIds = targetIds;
            // The primary target belongs in the flat list only when the first declared group
            // actually consumes it. A zero-sized first group is an indexing placeholder for a
            // primary target stored on the entry itself (for example, Orim's Thunder).
            if (card.getTargetGroups().size() > 1
                    && card.getTargetGroups().getFirst().getKickedMaxTargets() > 0) {
                kickedTargetIds = new ArrayList<>();
                kickedTargetIds.add(targetId);
                kickedTargetIds.addAll(targetIds);
            }
            StackEntry kickedEntry = new StackEntry(
                    entryType, card, playerId, card.getName(),
                    filteredSpellEffects, resolvedXValue, targetId,
                    null, Map.of(), null, List.of(), kickedTargetIds
            );
            kickedEntry.setPrimaryTargetStoredSeparately(false);
            return kickedEntry;
        } else if (!targetIds.isEmpty()
                && card.getMultiTargetConstraint() == MultiTargetConstraint.AT_MOST_ONE_PER_COLOR
                && needsGraveyardEffectTargeting && targetId == null) {
            var assignment = targetGroupAssignmentService.assignDistinctColors(gameData, targetIds)
                    .orElseThrow(() -> new IllegalStateException("Must choose at most one card for each color"));
            StackEntry entry = new StackEntry(
                    entryType, card, playerId, card.getName(), filteredSpellEffects, resolvedXValue,
                    null, null, Map.of(), Zone.GRAVEYARD,
                    assignment.orderedTargetIds(), assignment.orderedTargetIds());
            entry.setTargetGroupSizes(assignment.groupSizes());
            return entry;
        } else if (!targetIds.isEmpty()
                && (needsSingleGraveyardTargeting || needsGraveyardEffectTargeting || hasBoundGraveyardTargetGroup)
                && targetId != null) {
            // Combined graveyard + permanent targeting (e.g. Yawgmoth's Vile Offering)
            List<UUID> graveyardTargetIds = graveyardTargetIds(gameData, targetId, targetIds);
            return new StackEntry(
                    entryType, card, playerId, card.getName(),
                    filteredSpellEffects, resolvedXValue, targetId,
                    null, Map.of(), Zone.GRAVEYARD, graveyardTargetIds, targetIds
            );
        } else if (targetId != null && !targetIds.isEmpty() && additionalCosts.sacrificeAllCost() == null) {
            // Preserve a separately transported target alongside modal target groups (e.g.
            // Grab the Reins entwined: targetIds contains group 0's control target, while
            // targetId contains group 1's damage target).
            StackEntry entry = new StackEntry(
                    entryType, card, playerId, card.getName(),
                    filteredSpellEffects, resolvedXValue, targetId,
                    null, Map.of(), targetingSpellOnStack ? Zone.STACK : null,
                    List.of(), targetIds
            );
            entry.setPrimaryTargetStoredSeparately(
                    firstDeclaredGroupTargetsSpell || allSpellTargetsAlsoAllowPermanents);
            return entry;
        } else if (!targetIds.isEmpty()
                && (needsSingleGraveyardTargeting || needsGraveyardEffectTargeting || hasBoundGraveyardTargetGroup)
                && additionalCosts.sacrificeAllCost() == null) {
            List<UUID> graveyardTargetIds = graveyardTargetIds(gameData, null, targetIds);
            // A spell's lone target, a graveyard card, is its target as a single-target spell's is, so a copy of it
            // may choose a new one (CR 707.10c).
            boolean loneGraveyardTarget = targetIds.size() == 1 && modalTargetGroupSizes.isEmpty()
                    && card.getMaxTargets() <= 1 && graveyardTargetIds.equals(targetIds);
            StackEntry graveyardEntry = new StackEntry(
                    entryType, card, playerId, card.getName(),
                    filteredSpellEffects, resolvedXValue, loneGraveyardTarget ? targetIds.getFirst() : null,
                    null, Map.of(), Zone.GRAVEYARD, graveyardTargetIds,
                    loneGraveyardTarget ? List.of() : targetIds
            );
            if (!modalTargetGroupSizes.isEmpty()) {
                graveyardEntry.setTargetGroupSizes(modalTargetGroupSizes);
            }
            return graveyardEntry;
        } else if (!targetIds.isEmpty() && additionalCosts.sacrificeAllCost() == null) {
            // Multi-target spell (e.g. "one or two target creatures each get +2/+1")
            StackEntry multiTargetEntry = new StackEntry(
                    entryType, card, playerId, card.getName(),
                    filteredSpellEffects, resolvedXValue, targetIds
            );
            if (!modalTargetGroupSizes.isEmpty()) {
                multiTargetEntry.setTargetGroupSizes(modalTargetGroupSizes);
            }
            return multiTargetEntry;
        } else if (needsGraveyardOrExileTargeting) {
            return new StackEntry(
                    entryType, card, playerId, card.getName(),
                    filteredSpellEffects, resolvedXValue, targetId, null,
                    Map.of(), graveyardOrExileTargetZone, List.of(), List.of()
            );
        } else if (needsExileTargeting && targetIsExiledCard) {
            return new StackEntry(
                    entryType, card, playerId, card.getName(),
                    filteredSpellEffects, resolvedXValue, targetId, null,
                    Map.of(), Zone.EXILE, List.of(), List.of()
            );
        } else if (needsSingleGraveyardTargeting || needsGraveyardEffectTargeting) {
            return new StackEntry(
                    entryType, card, playerId, card.getName(),
                    filteredSpellEffects, resolvedXValue, targetId, null,
                    Map.of(), targetIsGraveyardCard ? Zone.GRAVEYARD : null, List.of(), List.of()
            );
        } else {
            return new StackEntry(
                    entryType, card, playerId, card.getName(),
                    filteredSpellEffects, resolvedXValue, targetId, null
            );
        }
    }


    /**
     * Checks the kicker's life, forage, sacrifice, tap, return and discard costs of a kicked spell and the buyback's
     * sacrifice cost before anything is paid (CR 601.2h).
     */
    private void validateKickerAndBuybackCosts(GameData gameData, Player player, Card card, boolean kicked,
                                               KickerEffect kickerEffect, boolean buyback, BuybackEffect buybackEffect,
                                               OptionalCostObjects optionalObjects) {
        if (kicked && kickerEffect != null && kickerEffect.hasLifeCost()) {
            additionalSpellCostService.validatePayLifeCost(gameData, player, card, kickerEffect.lifeCost());
        }
        if (kicked && kickerEffect != null && kickerEffect.hasForageCost()) {
            additionalSpellCostService.validateForageCost(
                    gameData, player, card, kickerEffect.forageCost(),
                    new AdditionalSpellCostService.CostSelection(
                            optionalObjects.forageFood(), optionalObjects.forageExiles(gameData), null, null,
                            0, -1, List.of()), -1);
        }
        if (kicked && kickerEffect != null && kickerEffect.hasSacrificeCost()) {
            validateKickerSacrificeCost(gameData, player, card, kickerEffect, optionalObjects.kickerSacrifice(),
                    optionalObjects.kickerSacrifices());
        }
        if (kicked && kickerEffect != null && kickerEffect.hasTapCost()) {
            additionalSpellCostService.validateSingleTapCost(gameData, player, card,
                    kickerEffect.tapPredicate(), optionalObjects.kickerTap());
        }
        if (kicked && kickerEffect != null && kickerEffect.hasReturnCost()) {
            additionalSpellCostService.validateReturnPermanentToHandCost(gameData, player, card,
                    new ReturnPermanentToHandCost(kickerEffect.returnPredicate()), optionalObjects.kickerReturn());
        }
        if (kicked && kickerEffect != null && kickerEffect.hasDiscardCost()) {
            additionalSpellCostService.validateDiscardCost(gameData, player, card,
                    new DiscardCardTypeCost(kickerEffect.discardPredicate(), kickerEffect.discardDescription()),
                    optionalObjects.kickerDiscard(gameData), -1);
        }
        if (buyback && buybackEffect != null && buybackEffect.hasSacrificeCost()) {
            validateBuybackSacrificeCost(gameData, player, card, buybackEffect, optionalObjects.buybackSacrifice(),
                    optionalObjects.buybackSacrifices());
        }
    }

    /**
     * Whether the spell needs the pool snapshotted for converge or sunburst: it has sunburst or an effect counting the
     * colors spent on it, or converge without an {X} in its mana cost.
     */
    private static boolean needsConvergeValue(GameData gameData, Card card) {
        return card.getKeywords().contains(Keyword.SUNBURST)
                || EffectResolution.hasColorsSpentCounterEffect(card)
                || (EffectResolution.hasConvergeEffect(card)
                        && (gameData.manaCostOf(card) == null || !gameData.manaCostOf(card).hasX()));
    }

    /**
     * Pays the alternative cost the spell is cast for (bestow, a granted discard, collecting evidence or a card's own
     * alternative cost) and reports the cost increases paid with it. Returns the mana value of the creature returned
     * for web-slinging, or {@code null}.
     */
    private Integer payAlternativeCost(CastContext ctx, CastOrigin origin, AlternativeCostChoice alternative,
            CastFaceChoice face, PreparedSpell prepared, SpellChoices choices, CastTargets targets, int resolvedXValue,
            List<UUID> castTargetIds) {
        GameData gameData = ctx.gameData();
        Player player = ctx.player();
        UUID playerId = ctx.player().getId();
        boolean kicked = ctx.kicked();
        int handCostIndex = origin.handCostIndex();
        AlternativeCostObjects alternativeObjects = alternative.alternativeObjects();
        boolean usingBestowCost = alternative.usingBestowCost();
        boolean usingGrantedDiscardAlternativeCost = alternative.usingGrantedDiscardAlternativeCost();
        CollectEvidenceCost collectEvidenceAlternativeCost = alternative.collectEvidenceAlternativeCost();
        boolean usingCollectEvidenceAlternativeCost = alternative.usingCollectEvidenceAlternativeCost();
        Integer alternativeCostDiscardHandCardIndex = alternative.alternativeCostDiscardHandCardIndex();
        boolean castingFaceDown = face.castingFaceDown();
        final Card card = prepared.card();
        AlternateHandCast alternateHandCast = prepared.alternateHandCast();
        final boolean castUsingWebSlinging = prepared.castUsingWebSlinging();
        int perTargetCost = choices.perTargetCost();
        boolean hasXCost = choices.hasXCost();
        String perTargetManaCost = choices.perTargetManaCost();
        String escalateManaSuffix = choices.escalateManaSuffix();
        boolean collectEvidenceCostPaid = choices.collectEvidenceCostPaid();
        Card castFace = choices.castFace();
        int targetingTax = targets.targetingTax;
        int handAlternativeCostTargetIncrease = targets.handAlternativeCostTargetIncrease;
        String handAlternativeCostManaSuffix = targets.handAlternativeCostManaSuffix;
        Integer webSlingingReturnedCreatureManaValue = null;
        if (usingBestowCost) {
            payBestowCastingCost(gameData, player, card, targetingTax, escalateManaSuffix);
        } else if (usingGrantedDiscardAlternativeCost) {
            payFreeCastManaPortion(gameData, playerId, castFace, 0,
                    castingCostService.getTotalCostChange(gameData, playerId, castFace, 0, null, "",
                            targetingTax + (hasXCost ? 0 : perTargetCost)),
                    perTargetManaCost + escalateManaSuffix, true);
            payGrantedDiscardAlternativeCost(gameData, player, castFace,
                    alternativeCostDiscardHandCardIndex, handCostIndex);
        } else if (usingCollectEvidenceAlternativeCost) {
            payFreeCastManaPortion(gameData, playerId, castFace, 0,
                    castingCostService.getTotalCostChange(gameData, playerId, castFace, 0, null, "",
                            targetingTax + (hasXCost ? 0 : perTargetCost)),
                    perTargetManaCost + escalateManaSuffix, true);
            payCollectEvidenceCost(gameData, player, card, collectEvidenceAlternativeCost,
                    alternativeObjects.graveyardExiles());
        } else {
            webSlingingReturnedCreatureManaValue = payAlternateCastingCost(gameData, player, card, alternateHandCast,
                    castUsingWebSlinging, alternativeObjects, handCostIndex, resolvedXValue, kicked,
                    handAlternativeCostTargetIncrease,
                    handAlternativeCostManaSuffix);
        }
        // An alternative cost, with mana (dash, evoke, blitz, bestow) or without (a sacrifice, a discard,
        // collecting evidence), still pays the spell's cost increases, the chosen targets' included (CR 118.9d,
        // 601.2f), and the taxes among them are paid as they are with its mana cost. A bestowed spell is judged
        // as the Aura spell it is (CR 702.103b), a face-down one by its face-down characteristics (CR 708.4).
        notifyTaxPayment(gameData, playerId, castingFaceDown
                        ? CastingPermissionService.faceDownSpellCharacteristics(castFace) : castFace,
                resolvedXValue, paymentZone(gameData, playerId), kicked, collectEvidenceCostPaid,
                castTargetIds);
        return webSlingingReturnedCreatureManaValue;
    }

    /**
     * Records the spell's converge count and the colors and mana spent on it, from the pool snapshots taken before its
     * mana was paid, and returns the X its stack entry carries: the converge count when its mana cost has no {X}, or
     * the mana spent where the card deals damage equal to it, else {@code resolvedXValue}.
     */
    private int recordManaSpent(GameData gameData, UUID playerId, Card card,
                                java.util.EnumMap<ManaColor, Integer> convergeSnapshot,
                                java.util.EnumMap<ManaColor, Integer> colorsSpentSnapshot,
                                List<ManaColor> convokeContributions, int resolvedXValue) {
        if (convergeSnapshot != null) {
            ManaPool pool = gameData.playerManaPools.get(playerId);
            int converge = ManaPool.countDistinctColoredManaSpent(
                    convergeSnapshot, pool.getColoredManaTotals(), convokeContributions);
            gameData.setSpellCastConvergeValue(card.getId(), converge);
            if (gameData.manaCostOf(card) == null || !gameData.manaCostOf(card).hasX()) {
                resolvedXValue = converge;
            }
        }
        if (colorsSpentSnapshot != null) {
            ManaPool pool = gameData.playerManaPools.get(playerId);
            gameData.setSpellCastColorsSpent(card.getId(), ManaPool.coloredManaColorsSpent(
                    colorsSpentSnapshot, pool.getColoredManaTotals(), List.of()));
            gameData.setSpellCastManaSpentByColor(card.getId(), ManaPool.manaSpentByColorIncludingColorless(
                    colorsSpentSnapshot, pool.getAllManaTotals(), List.of()));
        }
        if (EffectResolution.hasManaSpentToCastDamageEffect(card)) {
            resolvedXValue = gameData.getSpellCastManaSpent(card.getId());
        }
        return resolvedXValue;
    }

    /**
     * Checks the delve cost's chosen graveyard cards against {@code maximumDelveReduction}, the most generic mana delve
     * may pay (CR 702.66a), and returns the generic mana they pay.
     */
    private int checkDelve(GameData gameData, Player player, Card card,
                           AdditionalSpellCostService.ExtractedCosts additionalCosts,
                           AdditionalSpellCostService.CostSelection costSelection, int maximumDelveReduction) {
        if (additionalCosts.delveCost() != null) {
            additionalSpellCostService.validateDelveCost(gameData, player, card, additionalCosts.delveCost(),
                    costSelection.exileGraveyardCardIndices(), maximumDelveReduction);
        }
        return additionalSpellCostService.delveReduction(additionalCosts,
                costSelection.exileGraveyardCardIndices());
    }

    /**
     * Pays the spell's casualty costs and counts the copies the paid casualty abilities still active on the spell
     * create, adding them to the spell's casualty copy count.
     */
    private void payCasualty(GameData gameData, Player player, Card card, List<Integer> casualtyValues,
                             List<UUID> casualtyCreatureIds, Zone castSourceZone) {
        UUID playerId = player.getId();
        payCasualtyCosts(gameData, player, card, casualtyValues, casualtyCreatureIds);
        if (!casualtyCreatureIds.isEmpty()) {
            List<Integer> remainingCasualtyValues = new ArrayList<>(castingCostService.spellCastingAbilityGrantValues(
                    gameData, playerId, card, Keyword.CASUALTY, castSourceZone));
            int activePaidCasualties = 0;
            for (int i = 0; i < casualtyCreatureIds.size(); i++) {
                if (remainingCasualtyValues.remove(casualtyValues.get(i))) activePaidCasualties++;
            }
            if (activePaidCasualties > 0) {
                gameData.casualtySpellCopyCounts.merge(card.getId(), activePaidCasualties, Integer::sum);
            }
        }
    }

    /**
     * Rejects targets supplied for a permanent spell whose only targets belong to its ETB abilities.
     * Those abilities choose their targets as they are put on the stack (CR 603.3d), so a target named
     * while casting would only be mistaken for a target of the spell (CR 601.2c).
     */
    /**
     * The alternative cost a graveyard cast for {@code alternateManaCost} is. "You may cast this card from your graveyard
     * using its blitz ability" (Sabin, Master Monk; Tenacious Underdog) is written as a graveyard cast for the blitz
     * mana cost, so that cast pays the blitz cost (CR 702.152a); any other is some other alternative cost.
     */
    private static AlternativeCostKind graveyardAlternativeCostKind(Card card, String alternateManaCost) {
        boolean blitz = card.getCastingOption(AlternateHandCast.class)
                .filter(AlternateHandCast::blitz)
                .flatMap(option -> option.getCost(ManaCastingCost.class))
                .map(ManaCastingCost::manaCost)
                .filter(alternateManaCost::equals)
                .isPresent();
        return blitz ? AlternativeCostKind.BLITZ : AlternativeCostKind.OTHER;
    }

    private static void rejectEnterTheBattlefieldTargets(Card card, UUID targetId, List<UUID> targetIds) {
        if (targetId == null && (targetIds == null || targetIds.isEmpty())
                || !EffectResolution.targetsOnlyWithEtbAbilities(card)) {
            return;
        }
        throw new IllegalStateException(card.getName() + " has no targets as it is cast; its enters-the-battlefield"
                + " abilities choose their targets when they trigger");
    }

    private void validateCastTimeCreatureTypeChoice(GameData gameData, UUID playerId, UUID targetId,
                                                    List<UUID> targetIds, List<CardEffect> effects,
                                                    CardSubtype chosenCreatureType) {
        boolean requiresChoice = effects.stream()
                .filter(CastTimeCreatureTypeChoiceEffect.class::isInstance)
                .map(CastTimeCreatureTypeChoiceEffect.class::cast)
                .anyMatch(CastTimeCreatureTypeChoiceEffect::requiresCastTimeCreatureTypeChoice);
        if (!requiresChoice) {
            return;
        }
        if (chosenCreatureType == null || !gameQueryService.isCreatureSubtype(chosenCreatureType)) {
            throw new IllegalStateException("Must choose a creature type");
        }

        PermanentPredicate chosenTypeFilter = new PermanentAllOfPredicate(List.of(
                new PermanentIsCreaturePredicate(),
                new PermanentHasSubtypePredicate(chosenCreatureType)));
        ReturnTargetCreaturesOfChosenTypeFromGraveyardToHandEffect chosenTypeGraveyardEffect = effects.stream()
                .filter(ReturnTargetCreaturesOfChosenTypeFromGraveyardToHandEffect.class::isInstance)
                .map(ReturnTargetCreaturesOfChosenTypeFromGraveyardToHandEffect.class::cast)
                .findFirst().orElse(null);
        List<UUID> announcedTargets = !targetIds.isEmpty()
                ? targetIds
                : targetId != null ? List.of(targetId) : List.of();
        for (UUID announcedTarget : announcedTargets) {
            Card graveyardCard = gameQueryService.findCardInGraveyardById(gameData, announcedTarget);
            if (chosenTypeGraveyardEffect != null && graveyardCard != null) {
                UUID graveyardOwnerId = gameQueryService.findGraveyardOwnerById(gameData, announcedTarget);
                if (!playerId.equals(graveyardOwnerId)
                        || !predicateEvaluationService.matchesCardPredicate(
                        graveyardCard, chosenTypeGraveyardEffect.filter(chosenCreatureType),
                        null, gameData, graveyardOwnerId)) {
                    throw new IllegalStateException("Targets must have the chosen creature type");
                }
                continue;
            }
            Permanent target = gameQueryService.findPermanentById(gameData, announcedTarget);
            if (target == null || !predicateEvaluationService.matchesPermanentPredicate(
                    gameData, target, chosenTypeFilter)) {
                throw new IllegalStateException("Targets must have the chosen creature type");
            }
        }
    }

    private static List<CardEffect> effectsForTargetPosition(Card card, List<CardEffect> effects,
                                                             int targetPosition) {
        List<CardEffect> positionEffects = effects.stream()
                .filter(effect -> card.getEffectTargetIndex(effect) == targetPosition
                        || card.getEffectTargetIndex(effect) < 0)
                .toList();
        return positionEffects.isEmpty() ? effects : positionEffects;
    }

    // --- Additional cast-cost payment (validated up front by AdditionalSpellCostService) ---

    private void deferSpellCastCostTriggers(GameData gameData, int stackBeforeCastingCosts) {
        if (gameData.stack.size() <= stackBeforeCastingCosts) return;

        gameData.pendingSpellCastCostTriggers.addAll(
                new ArrayList<>(gameData.stack.subList(stackBeforeCastingCosts, gameData.stack.size())));
        gameData.stack.subList(stackBeforeCastingCosts, gameData.stack.size()).clear();
    }

    private void validateAlternativeCostDiscardDoesNotOverlapAdditionalCosts(
            AdditionalSpellCostService.ExtractedCosts costs,
            AdditionalSpellCostService.CostSelection selection,
            Integer alternativeCostDiscardHandCardIndex, Card card) {
        if (alternativeCostDiscardHandCardIndex == null) {
            return;
        }
        if (costs.discardCost() != null
                && alternativeCostDiscardHandCardIndex.equals(selection.discardHandCardIndex())) {
            throw new IllegalStateException("The same card cannot pay an alternative cost discard and an "
                    + "additional discard cost for " + card.getName());
        }
        if (costs.discardXCardsCost() != null || costs.escalateCost() != null && costs.escalateCost().discards()) {
            if (selection.discardHandCardIndices() != null
                    && selection.discardHandCardIndices().contains(alternativeCostDiscardHandCardIndex)) {
                throw new IllegalStateException("The same card cannot pay an alternative cost discard and an "
                        + "additional discard cost for " + card.getName());
            }
        }
    }

    private AdditionalSpellCostService.CostSelection adjustCostSelectionAfterAlternativeCostDiscard(
            AdditionalSpellCostService.CostSelection selection, Integer alternativeCostDiscardHandCardIndex) {
        if (alternativeCostDiscardHandCardIndex == null) {
            return selection;
        }
        Integer discardHandCardIndex = adjustAfterHandRemoval(
                selection.discardHandCardIndex(), alternativeCostDiscardHandCardIndex);
        List<Integer> discardHandCardIndices = selection.discardHandCardIndices() == null
                ? null
                : selection.discardHandCardIndices().stream()
                        .map(index -> adjustAfterHandRemoval(index, alternativeCostDiscardHandCardIndex))
                        .toList();
        return new AdditionalSpellCostService.CostSelection(
                selection.sacrificePermanentId(),
                selection.exileGraveyardCardIndices(), discardHandCardIndex, discardHandCardIndices,
                selection.escalateModeCount(), selection.spellCardIndex(), selection.sacrificePermanentIds(),
                selection.beholdPermanentId(), selection.beholdHandCardIndex(), selection.beholdPermanentIds(),
                selection.beholdHandCardIndices(), selection.beholdChosenSubtype(),
                selection.chosenObjectId(), selection.announcedSides());
    }

    private Integer adjustAfterHandRemoval(Integer handCardIndex, int removedHandCardIndex) {
        if (handCardIndex == null) {
            return null;
        }
        return handCardIndex > removedHandCardIndex ? handCardIndex - 1 : handCardIndex;
    }

    /**
     * Pays every additional cast cost extracted from the spell, in the canonical order matching
     * {@code AdditionalSpellCostService.validateAll}. Only called after that validation passed,
     * so no throw in here can strand a partially paid cast.
     */
    private boolean isPutCounterCostPaid(AdditionalSpellCostService.ExtractedCosts costs,
                                         AdditionalSpellCostService.CostSelection selection) {
        return costs.putCounterCost() != null && selection.sacrificePermanentId() != null;
    }

    private boolean isCollectEvidenceCostPaid(AdditionalSpellCostService.ExtractedCosts costs,
                                              AdditionalSpellCostService.CostSelection selection) {
        return costs.collectEvidenceCost() != null
                && selection.exileGraveyardCardIndices() != null
                && !selection.exileGraveyardCardIndices().isEmpty();
    }

    /**
     * A target group whose only effects are "if this spell's additional cost was paid" conditionals
     * (Hulk's Thunderclap's "destroy target noncreature artifact or noncreature enchantment") is
     * chosen only when the behold cost was paid, and then must be chosen (CR 601.2c); the group is the
     * trailing one, so its targets are those past the fixed groups before it.
     */
    private void validateBeholdConditionalTargetGroups(Card card, UUID targetId, List<UUID> targetIds,
                                                       boolean beholdPaid) {
        List<TargetGroup> groups = card.getSpellTargetGroups();
        int total = targetIds.size() + (targetId != null && !targetIds.contains(targetId) ? 1 : 0);
        int offset = 0;
        for (TargetGroup group : groups) {
            List<CardEffect> bound = card.getCastingCostsAndSpellEffects().stream()
                    .filter(effect -> card.isEffectBoundToTargetGroup(effect, group.getIndex()))
                    .toList();
            boolean beholdConditional = !bound.isEmpty() && bound.stream().allMatch(effect ->
                    effect instanceof ConditionalEffect conditional
                            && conditional.condition() instanceof BeholdCostPaid);
            if (beholdConditional && group.getIndex() == groups.size() - 1) {
                int chosen = Math.max(0, total - offset);
                if (!beholdPaid && chosen > 0) {
                    throw new IllegalStateException("This target can only be chosen if the additional cost was paid");
                }
                if (beholdPaid && chosen < 1 && group.getMaxTargets() > 0) {
                    throw new IllegalStateException("A target is required when the additional cost was paid");
                }
            }
            offset += group.getMaxTargets();
        }
    }

    private boolean isBeholdCostPaid(AdditionalSpellCostService.ExtractedCosts costs,
                                     AdditionalSpellCostService.CostSelection selection) {
        if (costs.beholdSelectionCost() == null) {
            return false;
        }
        return (selection.beholdPermanentIds() != null && !selection.beholdPermanentIds().isEmpty())
                || (selection.beholdHandCardIndices() != null && !selection.beholdHandCardIndices().isEmpty());
    }

    private BeholdPowerSnapshot snapshotBeholdPower(GameData gameData, Player player,
                                                    AdditionalSpellCostService.ExtractedCosts costs,
                                                    AdditionalSpellCostService.CostSelection selection) {
        if (costs.beholdSelectionCost() == null || !isBeholdCostPaid(costs, selection)) {
            return null;
        }
        List<UUID> permanentIds = selection.beholdPermanentIds() != null
                ? selection.beholdPermanentIds() : List.of();
        if (!permanentIds.isEmpty()) {
            Permanent permanent = gameQueryService.findPermanentById(gameData, permanentIds.getFirst());
            if (permanent != null) {
                return new BeholdPowerSnapshot(permanent.getId(), null, Math.max(0,
                        gameQueryService.getEffectivePower(gameData, permanent)));
            }
        }

        List<Integer> handIndices = selection.beholdHandCardIndices() != null
                ? selection.beholdHandCardIndices() : List.of();
        if (!handIndices.isEmpty()) {
            int selectedIndex = handIndices.getFirst();
            int effectiveIndex = selectedIndex;
            List<Card> hand = gameData.playerHands.get(player.getId());
            if (hand != null && effectiveIndex >= 0 && effectiveIndex < hand.size()) {
                Card beheldCard = hand.get(effectiveIndex);
                return new BeholdPowerSnapshot(null, beheldCard.getId(),
                        beheldCard.getPower() == null ? 0 : Math.max(0, beheldCard.getPower()));
            }
        }
        return null;
    }

    private void stampRevealedPowerCostCard(GameData gameData, StackEntry entry) {
        Card revealed = gameData.pendingRevealedPowerCostCards.remove(entry.getCard().getId());
        if (revealed == null) return;
        entry.setRevealedPowerCostCard(revealed);
        Integer power = gameQueryService.getEffectiveCardPower(gameData, revealed);
        entry.setRevealedPowerCostCardLastKnownPower(power == null ? 0 : Math.max(0, power));
    }

    private boolean isRevealCardFromHandCostPaid(AdditionalSpellCostService.ExtractedCosts costs,
                                                 AdditionalSpellCostService.CostSelection selection) {
        return costs.revealCardCost() != null && selection.discardHandCardIndex() != null;
    }

    private boolean isWaterbendCostPaid(AdditionalSpellCostService.ExtractedCosts costs,
                                        boolean waterbendPaid) {
        return costs.waterbendCost() != null
                && (!costs.waterbendCost().optional() || waterbendPaid);
    }

    private boolean isTeamworkCostPaid(AdditionalSpellCostService.ExtractedCosts costs,
                                       AdditionalSpellCostService.CostSelection selection) {
        return costs.teamworkCost() != null
                && selection.sacrificePermanentIds() != null
                && !selection.sacrificePermanentIds().isEmpty();
    }

    private void validateCardFlashAdditionalCost(GameData gameData, Player player, Card card,
                                                 AdditionalSpellCostService.ExtractedCosts costs,
                                                 AdditionalSpellCostService.CostSelection selection) {
        boolean usingCardFlash = castingPermissionService.isUsingCardFlashPermission(gameData, player.getId(), card);
        if (usingCardFlash
                && card.getFlashCastCondition() instanceof TeamworkCostPaid
                && !isTeamworkCostPaid(costs, selection)) {
            throw new IllegalStateException("Must pay teamwork to cast " + card.getName() + " at instant speed");
        }
        BeholdCost beholdCost = costs.beholdSelectionCost();
        if (beholdCost == null
                || !beholdCost.optional()
                || !usingCardFlash) {
            return;
        }
        if (!isBeholdCostPaid(costs, selection)) {
            throw new IllegalStateException("Must behold a " + beholdCost.subtype().name().toLowerCase()
                    + " to cast " + card.getName() + " at instant speed");
        }
        additionalSpellCostService.validateBeholdCost(gameData, player, card, beholdCost, selection);
    }

    /**
     * CR 616.1: before a prepared free cast pays its "sacrifice all [permanents] you control" cost, asks the death
     * replacement questions of those permanents. The cast is made while something resolves, so it is paused, not
     * stopped and made again; nothing is asked inside a rerun window, whose completion asks as the permanents leave.
     *
     * @return whether a question was asked
     */
    public boolean askFreeCastSacrificeAllFirst(GameData gameData, StackEntry entry) {
        if (gameData.deathReplacementsCanRerunEffect) {
            return false;
        }
        SacrificePermanentCost cost = entry.getEffectsToResolve().stream()
                .filter(SacrificePermanentCost.class::isInstance)
                .map(SacrificePermanentCost.class::cast)
                .filter(SacrificePermanentCost::allForm)
                .findFirst()
                .orElse(null);
        if (cost == null) {
            return false;
        }
        List<DepartureIntent> intents = gameData.playerBattlefields
                .getOrDefault(entry.getControllerId(), List.of()).stream()
                .filter(permanent -> predicateEvaluationService.matchesPermanentPredicate(
                        gameData, permanent, cost.filter()))
                .map(permanent -> DepartureIntent.sacrifice(permanent.getId()))
                .toList();
        if (intents.isEmpty()) {
            return false;
        }
        UUID previousCauseControllerId = gameData.currentlyResolvingControllerId;
        try {
            gameData.currentlyResolvingControllerId = entry.getControllerId();
            return departureService.askBeforePayment(gameData, DepartureBatch.of(intents));
        } finally {
            gameData.currentlyResolvingControllerId = previousCauseControllerId;
        }
    }

    /**
     * Records each convoking creature's card on the spell so that effects resolving after a
     * convoker has left the battlefield can still read its creature types (last-known information).
     */
    private void rememberConvokeCreatureCards(GameData gameData, StackEntry entry, List<UUID> convokeCreatureIds) {
        if (convokeCreatureIds == null) {
            return;
        }
        for (UUID convokerId : convokeCreatureIds) {
            Permanent convoker = gameQueryService.findPermanentById(gameData, convokerId);
            if (convoker != null) {
                entry.rememberLastKnownPermanentCard(convokerId, convoker.getCard());
            }
        }
    }

    /**
     * The chosen mana alternative of an "[A] or [B]" additional cost, paid as part of the total cost (CR 601.2f);
     * {@code costs} have their alternative chosen ({@code AdditionalSpellCostService.withChosenAlternative}).
     */
    private static String alternativeAdditionalManaSuffix(AdditionalSpellCostService.ExtractedCosts costs,
                                                           AdditionalSpellCostService.CostSelection selection) {
        return costs.additionalManaCost() != null ? costs.additionalManaCost().manaCost() : "";
    }

    private AdditionalCostPayment payAdditionalCosts(GameData gameData, Player player, Card card,
                                                     AdditionalSpellCostService.ExtractedCosts extractedCosts,
                                                     AdditionalSpellCostService.CostSelection selection,
                                                     int resolvedXValue, ManaPool preManaPaymentPool,
                                                     int announcedXValue,
                                                     Integer collectEvidenceMinimumManaValue,
                                                     boolean alternativeManaPaidWithBase) {
        AdditionalSpellCostService.ExtractedCosts costs = additionalSpellCostService.withChosenAlternative(extractedCosts, selection, card);
        if (costs.beholdSelectionCost() != null && selection.beholdHandCardIndices() != null
                && !selection.beholdHandCardIndices().isEmpty()) {
            List<Card> hand = gameData.playerHands.getOrDefault(player.getId(), List.of());
            List<Card> revealed = selection.beholdHandCardIndices().stream()
                    .map(index -> selection.spellCardIndex() >= 0 && index > selection.spellCardIndex()
                            ? index - 1 : index)
                    .map(hand::get).toList();
            for (Card beheld : revealed) {
                gameLogService.append(gameData, GameLog.builder()
                        .text(player.getUsername() + " reveals ")
                        .card(beheld)
                        .text(" from their hand to cast ")
                        .card(card)
                        .text(".")
                        .build());
            }
            cardRevealService.revealMatchingHandCardsToAllPlayers(gameData, player.getId(), revealed);
        }
        if (costs.landDropCost()) {
            LandDropCost landDrop = new LandDropCost();
            CostContext context = CostContext.spellCast(gameData, player, card);
            costHandlerRegistry.handlerFor(landDrop).validate(context, landDrop, 0, CostObjects.NONE);
            costHandlerRegistry.handlerFor(landDrop).pay(context, landDrop, 0, CostObjects.NONE);
        }
        if (costs.payLifeCost() != null) {
            paySpellLifeCost(gameData, player, card, costs.payLifeCost(), resolvedXValue);
        }
        payLifeOrManaCost(gameData, player, card, costs.lifeOrManaCost(), selection, preManaPaymentPool);
        // The spell's separate sacrifice costs are one sacrifice: the permanents leave as one event (CR 603.10a).
        int xBeforeSacrifices = resolvedXValue;
        SacrificeCostPayment sacrificeCostPayment = permanentSacrificePaymentSupport.together(gameData, () -> {
            SacrificeCostPayment single = payAllSacrificeCosts(gameData, player, card,
                    selection.sacrificePermanentId(), costs, xBeforeSacrifices, announcedXValue);
            paySacrificeChosenPermanentsCost(gameData, player, card, costs.sacrificeMultiplePermanentsCost(),
                    selection.sacrificePermanentIds());
            paySacrificeChosenPermanentsCost(gameData, player, card, costs.sacrificeFractionRoundedUpCost(),
                    selection.sacrificePermanentIds());
            payEscalateSacrificeCost(gameData, player, card, costs.escalateCost(),
                    selection.escalateModeCount(), selection.sacrificePermanentIds());
            Integer anyNumberX = paySacrificeChosenPermanentsCost(gameData, player, card,
                    costs.sacrificeAnyNumberCost(), selection.sacrificePermanentIds());
            return anyNumberX == null ? single : single.withResolvedXValue(anyNumberX);
        });
        resolvedXValue = sacrificeCostPayment.resolvedXValue();
        ExiledCostPayment exiledCostPayment = payExilePermanentCost(
                gameData, player, card, costs.exilePermanentCost(), selection.sacrificePermanentId());
        payEscalateTapCost(gameData, player, card, costs.escalateCost(),
                selection.escalateModeCount(), selection.sacrificePermanentIds());
        List<UUID> tappedPermanentIds = List.of();
        if (costs.tapAnyNumberCost() != null) {
            resolvedXValue = payTapCost(gameData, player, card, costs.tapAnyNumberCost(),
                    selection.sacrificePermanentIds(), 0).xValue();
        }
        if (costs.tapCreaturesForManaCost() != null) {
            payTapCost(gameData, player, card, costs.tapCreaturesForManaCost(), selection.sacrificePermanentIds(), 0);
        }
        if (costs.tapMultipleCost() != null) {
            tappedPermanentIds = payTapCost(gameData, player, card, costs.tapMultipleCost(),
                    selection.sacrificePermanentIds(), announcedXValue).permanentIds();
        }
        if (costs.teamworkCost() != null && selection.sacrificePermanentIds() != null
                && !selection.sacrificePermanentIds().isEmpty()) {
            payTapCost(gameData, player, card, costs.teamworkCost(), selection.sacrificePermanentIds(), 0);
        }
        if (costs.returnAnyNumberCost() != null) {
            resolvedXValue = payReturnAnyNumberOfPermanentsToHandCost(gameData, player, card,
                    costs.returnAnyNumberCost(), selection.sacrificePermanentIds());
        }
        if (costs.returnPermanentToHand() != null) {
            payReturnPermanentToHandCost(gameData, player, card, costs.returnPermanentToHand(),
                    selection.sacrificePermanentId());
        }
        if (costs.additionalManaCost() != null) {
            if (!alternativeManaPaidWithBase) {
                payAdditionalManaAfterBase(gameData, player, card, costs.additionalManaCost(), preManaPaymentPool);
            } else if (logsManaAlternativePaidWithBase(costs)) {
                logAdditionalManaPayment(gameData, player, card, costs.additionalManaCost());
            }
        }
        payForageCost(gameData, player, card, costs.forageCost(), selection);
        payPutCounterOnControlledCreatureCost(gameData, player, card, costs.putCounterCost(), selection.sacrificePermanentId(),
                announcedXValue);
        payPutOpponentOwnedExiledCardIntoGraveyardCost(gameData, player, card,
                costs.putOpponentOwnedExiledCardIntoGraveyardCost(), selection.chosenObjectId());
        resolvedXValue = payExileXCardsFromGraveyardCost(gameData, player, card, costs.exileXCardsCost(), selection.exileGraveyardCardIndices(), resolvedXValue);
        payCollectEvidenceCost(gameData, player, card, costs.collectEvidenceCost(),
                selection.exileGraveyardCardIndices(), collectEvidenceMinimumManaValue);
        PaidCost exiledNCards = payExileNCardsFromGraveyardCost(gameData, player, card, costs.exileNCardsCost(),
                selection.exileGraveyardCardIndices());
        if (costs.exileNCardsCost() != null && exiledNCards.xValue() != null) {
            // One card from the graveyard sets the spell's X: its power (as it last existed there) or its mana value.
            if (costs.exileNCardsCost().trackExiledPower()) {
                Card exiled = exiledNCards.lastCard();
                exiledCostPayment = new ExiledCostPayment(exiled.getId(), exiled);
            }
            resolvedXValue = exiledNCards.xValue();
        }
        List<UUID> delvedCardIds = payDelveCost(
                gameData, player, card, costs.delveCost(), selection.exileGraveyardCardIndices());
        payExileAnyNumberOfCardsFromHandCost(gameData, player, card,
                costs.exileAnyNumberOfCardsFromHandCost(), selection.discardHandCardIndices(),
                selection.spellCardIndex());
        payExileAnyNumberOfCardsFromGraveyardCost(gameData, player, card,
                costs.exileAnyNumberOfCardsFromGraveyardCost(), selection.exileGraveyardCardIndices());
        if (costs.chooseCreatureOrRevealCreatureCardCost() != null) {
            resolvedXValue = payChooseCreatureOrRevealCreatureCardCost(
                    gameData, player, card, costs.chooseCreatureOrRevealCreatureCardCost(), selection);
        }
        resolvedXValue = payRevealCardFromHandCost(gameData, player, card, costs.revealCardCost(),
                selection.discardHandCardIndex(), selection.spellCardIndex(), resolvedXValue);
        if (costs.discardCost() != null && costs.discardCost().count() == 1) {
            payDiscardCost(gameData, player, card, costs.discardCost(), selection.discardHandCardIndex(), selection.spellCardIndex());
        } else if (costs.discardCost() != null) {
            payDiscardCardsCost(gameData, player, card, costs.discardCost(),
                    selection.discardHandCardIndices(), selection.spellCardIndex());
        }
        payRandomDiscardCost(gameData, player, card, costs.discardRandomCost());
        if (costs.discardHand()) {
            payDiscardHandCost(gameData, player, card);
        }
        if (costs.discardXCardsCost() != null) {
            int discardedManaValue = payDiscardXCardsCost(gameData, player, card, costs.discardXCardsCost(), resolvedXValue,
                    selection.discardHandCardIndices(), selection.spellCardIndex());
            if (costs.discardXCardsCost().trackManaValue()) {
                resolvedXValue = discardedManaValue;
            }
        }
        payEscalateDiscardCost(gameData, player, card, costs.escalateCost(),
                selection.escalateModeCount(), selection.discardHandCardIndices(), selection.spellCardIndex());
        SacrificeCostPayment effectiveSacrificePayment = sacrificeCostPayment;
        return new AdditionalCostPayment(resolvedXValue, effectiveSacrificePayment.sacrificedCardId(),
                effectiveSacrificePayment.sacrificedCardSnapshot(),
                effectiveSacrificePayment.sacrificedPermanentSnapshot(),
                effectiveSacrificePayment.sacrificedPower(), effectiveSacrificePayment.sacrificedToughness(),
                costs.casualtyCost() != null && selection.sacrificePermanentId() != null,
                exiledCostPayment.cardId(),
                exiledCostPayment.cardSnapshot(), tappedPermanentIds, delvedCardIds);
    }

    /**
     * Pays a spell's "exile a [permanent] you control" additional cost through its handler: the permanent is exiled
     * linked to the spell's card, so a permanent spell's "until this leaves the battlefield" or "cards exiled with it"
     * finds it (Fear of Abduction), and its last characteristics are kept for the spell's effects (Soul Exchange's
     * Thrull check).
     */
    private ExiledCostPayment payExilePermanentCost(GameData gameData, Player player, Card card,
                                                    ExilePermanentCost cost, UUID permanentId) {
        if (cost == null) {
            return new ExiledCostPayment(null, null);
        }
        PaidCost paid = payPermanentsCost(gameData, player, card, cost,
                permanentId == null ? List.of() : List.of(permanentId));
        Card exiled = paid.lastCard();
        if (exiled == null) {
            throw new IllegalStateException("Permanent is no longer on the battlefield");
        }
        return new ExiledCostPayment(exiled.getId(), exiled);
    }

    /** Checks {@code permanentIds} against {@code cost}, one of the spell's costs, and pays it through its handler. */
    private <C extends CostEffect> PaidCost payPermanentsCost(GameData gameData, Player player, Card card, C cost,
                                                              List<UUID> permanentIds) {
        CostHandler<C> handler = costHandlerRegistry.handlerFor(cost);
        CostContext context = CostContext.spellCast(gameData, player, card);
        CostObjects objects = CostObjects.permanents(permanentIds);
        handler.validate(context, cost, 0, objects);
        return handler.pay(context, cost, 0, objects);
    }

    /**
     * The caster returns {@code permanentIds}, a casting cost's (an alternative cost's, a morph's or a splice's), to
     * their owners' hands together (CR 603.2c, 603.10a), each logged as returned "for" {@code card}.
     */
    private void returnForCastingCost(GameData gameData, Player player, Card card, List<UUID> permanentIds) {
        permanentMovePaymentSupport.move(CostContext.spellCast(gameData, player, card),
                permanentMovePaymentSupport.permanents(gameData, permanentIds),
                PermanentMovePaymentSupport.Destination.HAND, null);
    }


    private void payPutOpponentOwnedExiledCardIntoGraveyardCost(
            GameData gameData, Player player, Card card,
            PutOpponentOwnedExiledCardIntoGraveyardCost cost, UUID exiledCardId) {
        if (cost == null) {
            return;
        }
        ExiledCardEntry exiledCard = additionalSpellCostService
                .validatePutOpponentOwnedExiledCardIntoGraveyardCost(gameData, player, card, exiledCardId);
        costHandlerRegistry.handlerFor(cost).pay(CostContext.spellCast(gameData, player, card), cost, 0,
                CostObjects.exiledCards(List.of(exiledCard.card())));
    }

    private BeheldCardPayment payBeholdCost(GameData gameData, Player player, Card card,
                                            BeholdAndExileCost cost,
                                            AdditionalSpellCostService.CostSelection selection) {
        if (cost == null) {
            return null;
        }
        Card beheldCard = additionalSpellCostService.validateBeholdCost(gameData, player, card, cost, selection);
        UUID ownerId = player.getId();
        if (selection.beholdPermanentId() != null) {
            Permanent permanent = gameQueryService.findPermanentById(gameData, selection.beholdPermanentId());
            ownerId = gameData.stolenCreatures.getOrDefault(permanent.getId(), player.getId());
            if (!permanentRemovalService.removePermanentToExile(gameData, permanent)) {
                throw new IllegalStateException("Beheld permanent is no longer on the battlefield");
            }
        } else {
            List<Card> hand = gameData.playerHands.get(player.getId());
            if (!hand.remove(beheldCard)) {
                throw new IllegalStateException("Beheld hand card changed before payment");
            }
            exileService.exileCard(gameData, ownerId, beheldCard);
        }
        gameLogService.append(gameData, GameLog.builder()
                .text(player.getUsername() + " exiles ")
                .card(beheldCard)
                .text(" to behold it for ")
                .card(card)
                .text(".")
                .build());
        return new BeheldCardPayment(beheldCard, ownerId);
    }

    /**
     * CR 601.2c, 601.2h: whether the cast from hand in progress asks for the graveyard targets the server's choice
     * asks for before it pays anything ({@link #handCastGraveyardTargets}). When the choice begins, the cast stops
     * ({@link CastStoppedForGraveyardTargets}) with the card back in hand; the answer puts together the spell with
     * the chosen targets and makes the cast again with them ({@link #completeHandCastWithGraveyardTargets}), so it
     * pays its costs and puts that spell on the stack. Nothing is asked when the targets are already chosen
     * ({@link GameData#announcedHandCastGraveyardTargets}), or when the cast couldn't be made again: something has
     * already changed since it started, or it is made while something resolves outside the cast session, whose
     * resolution the stopped cast would outlive. It then asks for them once its costs are paid. A cast an effect makes
     * from exile while it resolves ({@link #isResolutionCast}) does stop: that resolution waits for its replay.
     */
    private static boolean askHandCastGraveyardTargetsFirst(GameData gameData, UUID playerId,
                                                            CastStartState castStart) {
        return gameData.announcedHandCastGraveyardTargets == null
                && (isResolutionCast(gameData, playerId)
                || gameData.resolvingEntry == null && gameData.pendingEffectResolutionEntry == null)
                && castStart.equals(CastStartState.of(gameData, playerId));
    }

    /**
     * The spell a cast from hand puts on the stack with the graveyard targets {@code chosen} it chose before paying
     * anything ({@link #askHandCastGraveyardTargetsFirst}). Its X is the one its paid costs left ({@code xValue})
     * where the choice carried the X announced ({@code announcedXValue}) rather than a number of targets.
     */
    private static StackEntry spellWithChosenGraveyardTargets(GameData.ChosenGraveyardTargets chosen,
                                                              StackEntryType entryType, Card card, UUID playerId,
                                                              int xValue, int announcedXValue) {
        return chosen.spell(entryType, card, playerId, chosen.xValue() == announcedXValue ? xValue : chosen.xValue());
    }

    /**
     * What the graveyard-target part of a cast from hand did ({@link #handCastGraveyardTargets}): began the caster's
     * choice of the graveyard cards the spell targets ({@link #CHOICE_BEGUN}), or made the spell to put on the stack
     * with no such choice to make.
     */
    private record HandCastGraveyardTargets(StackEntry spell) {
        static final HandCastGraveyardTargets CHOICE_BEGUN = new HandCastGraveyardTargets(null);

        boolean choiceBegun() {
            return spell == null;
        }
    }

    /**
     * For a cast from hand of {@code card}, an instant or sorcery, whose graveyard targets are chosen through the
     * server's graveyard target choice ("up to N", "any number of", "X target", a chosen creature type, one of each,
     * independent groups, a shuffle into a target player's library): begins that choice, or, when there is nothing to
     * choose, makes the spell to put on the stack with no graveyard target. Returns {@code null} when the spell has no
     * such targets. The cast asks it before paying anything, with the values it announced
     * ({@link #askHandCastGraveyardTargetsFirst}), and again once its costs are paid when it didn't stop then.
     *
     * @throws IllegalStateException when the spell needs a target player it lacks, or graveyard targets it can't have
     */
    private HandCastGraveyardTargets handCastGraveyardTargets(GameData gameData, UUID playerId, Card card,
            StackEntryType entryType, List<CardEffect> filteredSpellEffects, UUID targetId, List<UUID> targetIds,
            int resolvedXValue, boolean kicked, KickerEffect kickerEffect, boolean giftPromised,
            CardSubtype chosenCreatureType, boolean unwrappedNeedsSpellTarget, boolean targetingSpellOnStack,
            Card physicalSourceCard, boolean adventure, List<String> repeatedAdditionalCosts,
            List<UUID> graveyardIdsBeforeCosts, Map<UUID, Long> graveyardCandidatesBeforeCosts,
            ReturnTargetCardsFromGraveyardToBattlefieldEffect returnToBattlefieldEffect) {
        // "Up to N target cards in graveyards" named by the spell's steps (Turn the Earth, Deliver Unto Evil)
        CardSubject.TargetGraveyardCards targetGraveyardCards =
                EffectResolution.targetGraveyardCards(filteredSpellEffects);

        // Check for "up to N target cards from graveyard" spells (e.g. Morbid Plunder)
        ReturnTargetCardsFromGraveyardToHandEffect graveyardToHandEffect =
                restrictBargainedReturnCandidates((ReturnTargetCardsFromGraveyardToHandEffect) filteredSpellEffects.stream()
                        .filter(ReturnTargetCardsFromGraveyardToHandEffect.class::isInstance)
                        .findFirst().orElse(null), graveyardCandidatesBeforeCosts);

        ReturnTargetCreaturesOfChosenTypeFromGraveyardToHandEffect chosenTypeGraveyardToHandEffect =
                filteredSpellEffects.stream()
                        .filter(ReturnTargetCreaturesOfChosenTypeFromGraveyardToHandEffect.class::isInstance)
                        .map(ReturnTargetCreaturesOfChosenTypeFromGraveyardToHandEffect.class::cast)
                        .findFirst().orElse(null);

        ReturnUpToOneOfEachFilterFromGraveyardToHandEffect oneOfEachFilterGraveyardEffect =
                (ReturnUpToOneOfEachFilterFromGraveyardToHandEffect) filteredSpellEffects.stream()
                        .filter(ReturnUpToOneOfEachFilterFromGraveyardToHandEffect.class::isInstance)
                        .findFirst().orElse(null);

        IndependentlyTargetedGraveyardCardsEffect independentGraveyardTargets =
                (IndependentlyTargetedGraveyardCardsEffect) EffectResolution
                        .expandConditionalTargetingEffects(filteredSpellEffects).stream()
                        .filter(IndependentlyTargetedGraveyardCardsEffect.class::isInstance)
                        .findFirst().orElse(null);

        // Check for "any number of target cards from graveyard" spells (e.g. Frantic Salvage)
        PutTargetCardsFromGraveyardOnTopOfLibraryEffect graveyardToTopEffect =
                (PutTargetCardsFromGraveyardOnTopOfLibraryEffect) card.getSpellEffects().stream()
                        .filter(PutTargetCardsFromGraveyardOnTopOfLibraryEffect.class::isInstance)
                        .findFirst().orElse(null);

        // Check for "target player shuffles up to N cards from their graveyard" spells (e.g. Memory's Journey)
        ShuffleTargetCardsFromGraveyardIntoLibraryEffect shuffleGraveyardCardsEffect = filteredSpellEffects.stream()
                .filter(ShuffleTargetCardsFromGraveyardIntoLibraryEffect.class::isInstance)
                .map(ShuffleTargetCardsFromGraveyardIntoLibraryEffect.class::cast)
                .filter(ShuffleTargetCardsFromGraveyardIntoLibraryEffect::targetPlayer)
                .findFirst().orElse(null);

        // Check for "any number of target creature cards from your graveyard" spells (e.g. Piper's Melody)
        ShuffleTargetCardsFromGraveyardIntoLibraryEffect shuffleOwnGraveyardCardsEffect = filteredSpellEffects.stream()
                .filter(ShuffleTargetCardsFromGraveyardIntoLibraryEffect.class::isInstance)
                .map(ShuffleTargetCardsFromGraveyardIntoLibraryEffect.class::cast)
                .filter(shuffle -> !shuffle.targetPlayer())
                .findFirst().orElse(null);

        // Check for "exile up to N target cards from a single graveyard" spells (e.g. Scarab Feast)
        ExileCardsFromGraveyardEffect exileFromGraveyardEffect =
                (ExileCardsFromGraveyardEffect) filteredSpellEffects.stream()
                        .filter(ExileCardsFromGraveyardEffect.class::isInstance)
                        .findFirst().orElse(null);

        if (graveyardToHandEffect != null && shuffleGraveyardCardsEffect != null) {
            gameData.graveyardTargetOperation.card = card;
            gameData.graveyardTargetOperation.controllerId = playerId;
            gameData.graveyardTargetOperation.effects = new ArrayList<>(filteredSpellEffects);
            gameData.graveyardTargetOperation.entryType = entryType;
            gameData.graveyardTargetOperation.xValue = resolvedXValue;
            gameData.graveyardTargetOperation.targetPlayerId = targetId;
            gameData.graveyardTargetOperation.pendingSpellGraveyardChoiceEffects =
                    new ArrayList<>(List.of(graveyardToHandEffect, shuffleGraveyardCardsEffect));
            gameData.graveyardTargetOperation.activeSpellGraveyardChoiceEffect = null;
            gameData.graveyardTargetOperation.spellGraveyardCardIdsByEffect.clear();
            if (graveyardTargetingService.beginNextSpellGraveyardChoice(gameData)) {
                return HandCastGraveyardTargets.CHOICE_BEGUN;
            }
            gameData.graveyardTargetOperation.pendingSpellGraveyardChoiceEffects = List.of();
            gameData.graveyardTargetOperation.activeSpellGraveyardChoiceEffect = null;
            gameData.graveyardTargetOperation.spellGraveyardCardIdsByEffect.clear();
            return new HandCastGraveyardTargets(new StackEntry(
                    entryType, card, playerId, card.getName(),
                    filteredSpellEffects, 0, targetId,
                    null, Map.of(), null, List.of(), List.of()
            ));
        } else if (targetGraveyardCards != null && !targetGraveyardCards.ofTargetPlayer()) {
            if (beginTargetGraveyardCardsChoice(gameData, playerId, card, entryType, targetGraveyardCards,
                    filteredSpellEffects, true)) {
                return HandCastGraveyardTargets.CHOICE_BEGUN; // finishSpellCast handled in handleMultipleCardsChosen
            }
            return new HandCastGraveyardTargets(new StackEntry(
                    entryType, card, playerId, card.getName(),
                    filteredSpellEffects, 0, null,
                    null, Map.of(), null, List.of(), List.of()
            ));
        } else if (shuffleOwnGraveyardCardsEffect != null) {
            UUID spellCounterTargetId = (unwrappedNeedsSpellTarget && targetingSpellOnStack) ? targetId : null;
            List<UUID> permanentTargetIds = new ArrayList<>(targetIds);
            if (targetId != null && gameQueryService.findPermanentById(gameData, targetId) != null
                    && !permanentTargetIds.contains(targetId)) {
                permanentTargetIds.addFirst(targetId);
            }
            long matchingCount = gameData.playerGraveyards.getOrDefault(playerId, List.of()).stream()
                    .filter(c -> predicateEvaluationService.matchesCardPredicate(
                            c, shuffleOwnGraveyardCardsEffect.filter(), card.getId(), gameData))
                    .count();
            if (matchingCount > 0 && gameQueryService.canGraveyardCardsBeTargeted(gameData)) {
                gameData.graveyardTargetOperation.spellCounterTargetId = spellCounterTargetId;
                gameData.graveyardTargetOperation.permanentTargetIds = permanentTargetIds;
                if (shuffleOwnGraveyardCardsEffect.maxTargets()
                        == ShuffleTargetCardsFromGraveyardIntoLibraryEffect.ANY_NUMBER) {
                    graveyardTargetingService.handleAnyNumberGraveyardSpellTargeting(gameData, playerId, card,
                            entryType, shuffleOwnGraveyardCardsEffect.filter(), filteredSpellEffects);
                } else {
                    graveyardTargetingService.handleUpToNGraveyardSpellTargeting(gameData, playerId, card,
                            entryType, shuffleOwnGraveyardCardsEffect.filter(),
                            shuffleOwnGraveyardCardsEffect.maxTargets(), filteredSpellEffects);
                }
                return HandCastGraveyardTargets.CHOICE_BEGUN; // finishSpellCast handled in handleMultipleCardsChosen
            }
            // No matching cards in your graveyard — put the spell on the stack with 0 targets
            return new HandCastGraveyardTargets(new StackEntry(
                    entryType, card, playerId, card.getName(),
                    filteredSpellEffects, 0, spellCounterTargetId,
                    null, Map.of(), spellCounterTargetId != null ? Zone.STACK : null, List.of(),
                    permanentTargetIds
            ));
        } else if (shuffleGraveyardCardsEffect != null) {
            // A modal spell can pair this effect with a spell-countering mode. In that case
            // targetId carries the spell on the stack and the target player is one of the
            // chosen modal target groups in targetIds (Quandrix Command).
            UUID spellCounterTargetId = (unwrappedNeedsSpellTarget && targetingSpellOnStack)
                    ? targetId : null;
            UUID targetGraveyardOwner = targetIds.stream()
                    .filter(gameData.playerIds::contains)
                    .findFirst()
                    .orElse(targetId);
            if (targetGraveyardOwner == null) {
                throw new IllegalStateException("Must target a player");
            }
            // Other modal targets (a creature of a paired mode, the countered spell) ride in targetIds
            // and must survive onto the stack entry; a lone player target is carried by targetId.
            boolean carriesOtherModalTargets = spellCounterTargetId != null
                    || targetIds.stream().anyMatch(id -> !gameData.playerIds.contains(id));
            List<UUID> carriedTargetIds = carriesOtherModalTargets ? new ArrayList<>(targetIds) : List.of();
            long matchingCount = gameData.playerGraveyards.getOrDefault(targetGraveyardOwner, List.of()).stream()
                    .filter(c -> !gameQueryService.isLandCardTargetRestricted(gameData, c, playerId))
                    .filter(c -> predicateEvaluationService.matchesCardPredicate(c, shuffleGraveyardCardsEffect.filter(), card.getId(), gameData))
                    .count();
            if (matchingCount > 0) {
                gameData.graveyardTargetOperation.spellCounterTargetId = spellCounterTargetId;
                gameData.graveyardTargetOperation.permanentTargetIds = carriesOtherModalTargets
                        ? carriedTargetIds : null;
                graveyardTargetingService.handleUpToNTargetPlayerGraveyardSpellTargeting(gameData, playerId,
                        targetGraveyardOwner, card, entryType, shuffleGraveyardCardsEffect.filter(),
                        shuffleGraveyardCardsEffect.graveyardChoiceMaxTargets(), filteredSpellEffects);
                return HandCastGraveyardTargets.CHOICE_BEGUN; // finishSpellCast handled in handleMultipleCardsChosen
            }
            // No matching cards in target player's graveyard — put spell on stack with 0 targets
            StackEntry shuffleEntry = new StackEntry(
                    entryType, card, playerId, card.getName(),
                    filteredSpellEffects, 0,
                    spellCounterTargetId != null ? spellCounterTargetId : targetGraveyardOwner,
                    null, Map.of(), spellCounterTargetId != null ? Zone.STACK : null, List.of(),
                    carriedTargetIds
            );
            // The target player is already one of the flat modal targets, so group 0 must read
            // the flat list rather than the player held in targetId.
            if (spellCounterTargetId == null && carriedTargetIds.contains(targetGraveyardOwner)) {
                shuffleEntry.setPrimaryTargetStoredSeparately(false);
            }
            return new HandCastGraveyardTargets(shuffleEntry);
        } else if (targetGraveyardCards != null) {
            if (beginExactXTargetPlayerGraveyardCardsChoice(gameData, playerId, targetId, card,
                    entryType, targetGraveyardCards, resolvedXValue, filteredSpellEffects, true)) {
                return HandCastGraveyardTargets.CHOICE_BEGUN; // finishSpellCast handled in handleMultipleCardsChosen
            }
            return new HandCastGraveyardTargets(new StackEntry(
                    entryType, card, playerId, card.getName(),
                    filteredSpellEffects, 0, targetId,
                    null, Map.of(), null, List.of(), List.of()
            ));
        } else if (oneOfEachFilterGraveyardEffect != null) {
            long matchingCount = gameData.playerGraveyards.getOrDefault(playerId, List.of()).stream()
                    .filter(c -> oneOfEachFilterGraveyardEffect.filters().stream().anyMatch(filter ->
                            predicateEvaluationService.matchesCardPredicate(c, filter, card.getId(), gameData)))
                    .count();
            if (matchingCount > 0) {
                graveyardTargetingService.handleUpToOneOfEachFilterGraveyardSpellTargeting(
                        gameData, playerId, card, entryType, oneOfEachFilterGraveyardEffect, filteredSpellEffects);
                return HandCastGraveyardTargets.CHOICE_BEGUN;
            }
            return new HandCastGraveyardTargets(new StackEntry(
                    entryType, card, playerId, card.getName(),
                    filteredSpellEffects, 0, null,
                    null, Map.of(), null, List.of(), List.of()
            ));
        } else if (independentGraveyardTargets != null) {
            gameData.graveyardTargetOperation.card = card;
            gameData.graveyardTargetOperation.controllerId = playerId;
            gameData.graveyardTargetOperation.effects = new ArrayList<>(filteredSpellEffects);
            gameData.graveyardTargetOperation.entryType = entryType;
            gameData.graveyardTargetOperation.xValue = resolvedXValue;
            gameData.graveyardTargetOperation.anyNumber = true;
            gameData.graveyardTargetOperation.independentTargetGroupIndex = 0;
            gameData.graveyardTargetOperation.independentTargetCardIds.clear();
            gameData.graveyardTargetOperation.independentTargetGroupSizes.clear();
            if (graveyardTargetingService.beginIndependentGraveyardSpellTargeting(
                    gameData, playerId, independentGraveyardTargets)) {
                return HandCastGraveyardTargets.CHOICE_BEGUN;
            }
            StackEntry spellEntry = new StackEntry(
                    entryType, card, playerId, card.getName(), filteredSpellEffects, resolvedXValue,
                    null, null, Map.of(), null, List.of(), List.of());
            spellEntry.setTargetCardGroupSizes(List.copyOf(
                    gameData.graveyardTargetOperation.independentTargetGroupSizes));
            gameData.graveyardTargetOperation.card = null;
            gameData.graveyardTargetOperation.controllerId = null;
            gameData.graveyardTargetOperation.effects = null;
            gameData.graveyardTargetOperation.entryType = null;
            gameData.graveyardTargetOperation.xValue = 0;
            gameData.graveyardTargetOperation.anyNumber = false;
            gameData.graveyardTargetOperation.independentTargetGroupIndex = -1;
            gameData.graveyardTargetOperation.independentTargetCardIds.clear();
            gameData.graveyardTargetOperation.independentTargetGroupSizes.clear();
            return new HandCastGraveyardTargets(spellEntry);
        } else if (oneOfEachFilterGraveyardEffect != null) {
            long matchingCount = gameData.playerGraveyards.getOrDefault(playerId, List.of()).stream()
                    .filter(c -> oneOfEachFilterGraveyardEffect.filters().stream().anyMatch(filter ->
                            predicateEvaluationService.matchesCardPredicate(c, filter, card.getId(), gameData)))
                    .count();
            if (matchingCount > 0) {
                graveyardTargetingService.handleUpToOneOfEachFilterGraveyardSpellTargeting(
                        gameData, playerId, card, entryType, oneOfEachFilterGraveyardEffect, filteredSpellEffects);
                return HandCastGraveyardTargets.CHOICE_BEGUN;
            }
            return new HandCastGraveyardTargets(new StackEntry(
                    entryType, card, playerId, card.getName(),
                    filteredSpellEffects, 0, null,
                    null, Map.of(), null, List.of(), List.of()
            ));
        } else if (chosenTypeGraveyardToHandEffect != null) {
            CardPredicate targetFilter = chosenTypeGraveyardToHandEffect.filter(chosenCreatureType);
            long matchingCount = gameData.playerGraveyards.getOrDefault(playerId, List.of()).stream()
                    .filter(c -> predicateEvaluationService.matchesCardPredicate(
                            c, targetFilter, card.getId(), gameData, playerId))
                    .count();
            if (matchingCount > 0) {
                gameData.graveyardTargetOperation.chosenCreatureType = chosenCreatureType;
                graveyardTargetingService.handleUpToNGraveyardSpellTargeting(gameData, playerId, card,
                        entryType, targetFilter, chosenTypeGraveyardToHandEffect.maxTargets(), filteredSpellEffects);
                return HandCastGraveyardTargets.CHOICE_BEGUN;
            }
            return new HandCastGraveyardTargets(new StackEntry(
                    entryType, card, playerId, card.getName(),
                    filteredSpellEffects, 0, null,
                    null, Map.of(), null, List.of(), List.of()
            ));
        } else if (graveyardToHandEffect != null && graveyardToHandEffect.upToXTargets()) {
            // "Return up to X target cards from your graveyard to your hand": X is locked
            // in during casting, while the caster may choose any number from zero through X.
            if (resolvedXValue > 0) {
                long matchingCount = gameData.playerGraveyards.getOrDefault(playerId, List.of()).stream()
                        .filter(c -> predicateEvaluationService.matchesCardPredicate(
                                c, graveyardToHandEffect.filter(), card.getId(), gameData, playerId))
                        .count();
                if (matchingCount > 0) {
                    graveyardTargetingService.handleUpToNGraveyardSpellTargeting(
                            gameData, playerId, card, entryType, graveyardToHandEffect,
                            resolvedXValue, filteredSpellEffects);
                    gameData.graveyardTargetOperation.xValue = resolvedXValue;
                    return HandCastGraveyardTargets.CHOICE_BEGUN; // finishSpellCast handled in handleMultipleCardsChosen
                }
            }
            // X=0 or no matching cards: put the spell on the stack with zero targets.
            return new HandCastGraveyardTargets(new StackEntry(
                    entryType, card, playerId, card.getName(),
                    filteredSpellEffects, resolvedXValue, null,
                    null, Map.of(), null, List.of(), List.of()
            ));
        } else if (graveyardToHandEffect != null && graveyardToHandEffect.xScaled()) {
            // "Return X target creature cards from your graveyard to your hand" (Shattered
            // Crypt): exactly X targets, chosen before the spell goes on the stack. X rides on
            // the resulting stack entry so riders such as "you lose X life" read the same X.
            if (resolvedXValue > 0) {
                graveyardTargetingService.handleExactNGraveyardSpellTargeting(
                        gameData, playerId, card, entryType, resolvedXValue,
                        graveyardToHandEffect.filter(), "to your hand", filteredSpellEffects,
                        GraveyardSearchScope.CONTROLLERS_GRAVEYARD, graveyardIdsBeforeCosts);
                return HandCastGraveyardTargets.CHOICE_BEGUN; // finishSpellCast handled in handleMultipleCardsChosen
            }
            // X=0: no targets, but the spell still resolves (losing 0 life)
            return new HandCastGraveyardTargets(new StackEntry(
                    entryType, card, playerId, card.getName(),
                    filteredSpellEffects, 0, null,
                    null, Map.of(), null, List.of(), List.of()
            ));
        } else if (graveyardToHandEffect != null && graveyardToHandEffect.exactTargets()) {
            graveyardTargetingService.handleExactNGraveyardSpellTargeting(
                    gameData, playerId, card, entryType, graveyardToHandEffect.maxTargets(),
                    graveyardToHandEffect.filter(), "to your hand", filteredSpellEffects,
                    GraveyardSearchScope.CONTROLLERS_GRAVEYARD, null);
            if (graveyardToHandEffect.unlessAnyPlayerPaysX()) {
                // "unless any player pays {X}" reads the X chosen for the spell, not the target count.
                gameData.graveyardTargetOperation.spellXValueOverride = resolvedXValue;
            }
            return HandCastGraveyardTargets.CHOICE_BEGUN; // finishSpellCast handled in graveyard targeting callback
        } else if (graveyardToHandEffect != null) {
            // A modal "both" mode may pair the graveyard return with a spell-on-stack counter
            // (Soul Manipulation): carry the counter's spell target through the interactive
            // graveyard choice so it survives onto the resulting stack entry's targetId.
            UUID spellCounterTargetId = (unwrappedNeedsSpellTarget && targetingSpellOnStack) ? targetId : null;
            long matchingCount = !gameQueryService.canGraveyardCardsBeTargeted(gameData) ? 0
                    : gameData.playerGraveyards.getOrDefault(playerId, List.of()).stream()
                    .filter(c -> predicateEvaluationService.matchesCardPredicate(
                            c, graveyardToHandEffect.filter(), card.getId(), gameData, playerId))
                    .count();
            // "Up to X target cards … where X is [something about target opponent] as you cast
            // this spell" (Reap): X is locked in here, once the player target is known.
            int graveyardMaxTargets = graveyardToHandEffect.dynamicMaxTargets() == null
                    ? graveyardToHandEffect.maxTargets()
                    : amountEvaluationService.evaluate(gameData, graveyardToHandEffect.dynamicMaxTargets(),
                            new com.github.laxika.magicalvibes.service.effect.AmountContext(
                                    playerId, null, targetId, 0, 0));
            int graveyardMinTargets = graveyardToHandEffect.minTargets();
            int targetGroupIndex = card.getEffectTargetIndex(graveyardToHandEffect);
            if (targetGroupIndex >= 0 && targetGroupIndex < card.getTargetGroups().size()) {
                TargetGroup targetGroup = card.getTargetGroups().get(targetGroupIndex);
                if (targetGroup.getFilter() instanceof GraveyardCardPredicateTargetFilter) {
                    boolean kickedTargetGroup = kicked && kickerEffect != null;
                    graveyardMinTargets = Math.max(graveyardMinTargets,
                            giftPromised
                                    ? targetGroup.getGiftPromisedMinTargets()
                                    : kickedTargetGroup
                                    ? targetGroup.getKickedMinTargets()
                                    : targetGroup.getMinTargets());
                    graveyardMaxTargets = Math.min(graveyardMaxTargets,
                            targetLegalityService.getEffectiveMaxTargetsForGroup(
                                    gameData, card, playerId, null, targetGroup,
                                    kickedTargetGroup, giftPromised));
                }
            }
            if (matchingCount > 0 && graveyardMaxTargets > 0) {
                gameData.graveyardTargetOperation.spellCounterTargetId = spellCounterTargetId;
                gameData.graveyardTargetOperation.permanentTargetIds = new ArrayList<>(targetIds);
                if (graveyardToHandEffect.dynamicMaxTargets() != null && targetId != null
                        && gameData.playerIds.contains(targetId)) {
                    // The player whose permanents set X (Reap) stays a target of the spell.
                    gameData.graveyardTargetOperation.targetPlayerId = targetId;
                }
                gameData.graveyardTargetOperation.physicalCard = physicalSourceCard;
                gameData.graveyardTargetOperation.castWithAdventure = adventure;
                gameData.graveyardTargetOperation.giftPromised = giftPromised;
                gameData.graveyardTargetOperation.kicked = kicked && kickerEffect != null;
                gameData.graveyardTargetOperation.repeatedAdditionalCosts = List.copyOf(repeatedAdditionalCosts);
                graveyardTargetingService.handleUpToNGraveyardSpellTargeting(gameData, playerId, card,
                        entryType, graveyardToHandEffect,
                        graveyardMaxTargets, filteredSpellEffects, graveyardMinTargets);
                return HandCastGraveyardTargets.CHOICE_BEGUN; // finishSpellCast handled in handleMultipleCardsChosen
            }
            // No matching cards — put spell on stack with 0 graveyard targets (the return fizzles),
            // preserving any spell-on-stack counter target (Zone.STACK) so the counter still resolves.
            return new HandCastGraveyardTargets(new StackEntry(
                    entryType, card, playerId, card.getName(),
                    filteredSpellEffects, 0, spellCounterTargetId,
                    null, Map.of(), spellCounterTargetId != null ? Zone.STACK : null, List.of(), targetIds
            ));
        } else if (graveyardToTopEffect != null) {
            long matchingCount = 0;
            if (!gameQueryService.canGraveyardCardsBeTargeted(gameData)) {
                matchingCount = 0;
            } else if (graveyardToTopEffect.targetPlayer()) {
                if (targetId == null || !gameData.playerIds.contains(targetId)) {
                    throw new IllegalStateException("Target must be a player");
                }
                matchingCount = gameData.playerGraveyards.getOrDefault(targetId, List.of()).stream()
                        .filter(c -> !gameQueryService.isLandCardTargetRestricted(gameData, c, playerId))
                        .filter(c -> predicateEvaluationService.matchesCardPredicate(c,
                                graveyardToTopEffect.filter(), card.getId(), gameData))
                        .count();
            } else if (graveyardToTopEffect.source() == GraveyardSearchScope.ALL_GRAVEYARDS) {
                for (UUID pid : gameData.orderedPlayerIds) {
                    matchingCount += gameData.playerGraveyards.getOrDefault(pid, List.of()).stream()
                            .filter(c -> !gameQueryService.isLandCardTargetRestricted(gameData, c, playerId))
                            .filter(c -> predicateEvaluationService.matchesCardPredicate(c, graveyardToTopEffect.filter(), card.getId(), gameData))
                            .count();
                }
            } else if (graveyardToTopEffect.source() == GraveyardSearchScope.OPPONENT_GRAVEYARD) {
                for (UUID pid : gameData.orderedPlayerIds) {
                    if (pid.equals(playerId)) {
                        continue;
                    }
                    matchingCount += gameData.playerGraveyards.getOrDefault(pid, List.of()).stream()
                            .filter(c -> !gameQueryService.isLandCardTargetRestricted(gameData, c, playerId))
                            .filter(c -> predicateEvaluationService.matchesCardPredicate(c, graveyardToTopEffect.filter(), card.getId(), gameData))
                            .count();
                }
            } else {
                matchingCount = gameData.playerGraveyards.getOrDefault(playerId, List.of()).stream()
                        .filter(c -> predicateEvaluationService.matchesCardPredicate(c, graveyardToTopEffect.filter(), card.getId(), gameData))
                        .count();
            }
            if (matchingCount > 0) {
                if (graveyardToTopEffect.targetPlayer()) {
                    int maxTargetsCap = graveyardToTopEffect.maxTargets()
                            == PutTargetCardsFromGraveyardOnTopOfLibraryEffect.ANY_NUMBER
                            ? Integer.MAX_VALUE : graveyardToTopEffect.maxTargets();
                    graveyardTargetingService.handleUpToNTargetPlayerGraveyardSpellTargeting(
                            gameData, playerId, targetId, card, entryType,
                            graveyardToTopEffect.filter(), maxTargetsCap, filteredSpellEffects);
                } else if (graveyardToTopEffect.source() == GraveyardSearchScope.ALL_GRAVEYARDS) {
                    int maxTargetsCap = graveyardToTopEffect.maxTargets()
                            == PutTargetCardsFromGraveyardOnTopOfLibraryEffect.ANY_NUMBER
                            ? Integer.MAX_VALUE : graveyardToTopEffect.maxTargets();
                    graveyardTargetingService.handleUpToNSingleGraveyardSpellTargeting(gameData, playerId, card,
                            entryType, graveyardToTopEffect.filter(), maxTargetsCap, filteredSpellEffects);
                } else if (graveyardToTopEffect.source() == GraveyardSearchScope.OPPONENT_GRAVEYARD) {
                    graveyardTargetingService.handleUpToNOpponentGraveyardSpellTargeting(gameData, playerId, card,
                            entryType, graveyardToTopEffect.filter(), graveyardToTopEffect.maxTargets(),
                            filteredSpellEffects);
                } else if (graveyardToTopEffect.maxTargets() == PutTargetCardsFromGraveyardOnTopOfLibraryEffect.ANY_NUMBER) {
                    graveyardTargetingService.handleAnyNumberGraveyardSpellTargeting(gameData, playerId, card,
                            entryType, graveyardToTopEffect.filter());
                } else {
                    graveyardTargetingService.handleUpToNGraveyardSpellTargeting(gameData, playerId, card,
                            entryType, graveyardToTopEffect.filter(), graveyardToTopEffect.maxTargets(),
                            filteredSpellEffects);
                }
                return HandCastGraveyardTargets.CHOICE_BEGUN; // finishSpellCast handled in handleMultipleCardsChosen
            }
            // No matching cards — put spell on stack with 0 targets (still draws, etc.)
            return new HandCastGraveyardTargets(new StackEntry(
                    entryType, card, playerId, card.getName(),
                    filteredSpellEffects, 0, graveyardToTopEffect.targetPlayer() ? targetId : null,
                    null, Map.of(), null, List.of(), List.of()
            ));
        } else if (exileFromGraveyardEffect != null
                && exileFromGraveyardEffect.exactSpellGraveyardScope() != null) {
            int graveyardTargetCount = exileFromGraveyardEffect.maxTargetsForX(resolvedXValue);
            if (graveyardTargetCount > 0) {
                graveyardTargetingService.handleExactNGraveyardSpellTargeting(gameData, playerId, card,
                        entryType, graveyardTargetCount, exileFromGraveyardEffect.filter(), "to exile",
                        filteredSpellEffects, exileFromGraveyardEffect.exactSpellGraveyardScope());
                return HandCastGraveyardTargets.CHOICE_BEGUN; // finishSpellCast handled in the graveyard targeting callback
            }
            // X=0: no targets, the spell resolves exiling nothing.
            return new HandCastGraveyardTargets(new StackEntry(
                    entryType, card, playerId, card.getName(),
                    filteredSpellEffects, 0, null,
                    null, null, null, List.of(), List.of()
            ));
        } else if (exileFromGraveyardEffect != null) {
            long matchingCount = 0;
            for (UUID pid : gameData.orderedPlayerIds) {
                matchingCount += gameData.playerGraveyards.getOrDefault(pid, List.of()).stream()
                        .filter(candidate -> exileFromGraveyardEffect.filter() == null
                                || predicateEvaluationService.matchesCardPredicate(
                                candidate, exileFromGraveyardEffect.filter(), card.getId(), gameData))
                        .filter(candidate -> !gameQueryService.isLandCardTargetRestricted(
                                gameData, candidate, playerId))
                        .count();
            }
            int graveyardMaxTargets = exileFromGraveyardEffect.xScaled()
                    ? exileFromGraveyardEffect.maxTargetsForX(resolvedXValue)
                    : exileFromGraveyardEffect.maxTargets();
            if (exileFromGraveyardEffect.exactTargets() && graveyardMaxTargets > 0 && matchingCount == 0) {
                throw new IllegalStateException("No legal graveyard cards to target");
            }
            if (matchingCount > 0 && graveyardMaxTargets > 0) {
                gameData.graveyardTargetOperation.permanentTargetIds = new ArrayList<>(targetIds);
                gameData.graveyardTargetOperation.targetPlayerId = targetId;
                if (exileFromGraveyardEffect.allGraveyardsForSpell()
                        && !exileFromGraveyardEffect.exactTargets()) {
                    graveyardTargetingService.handleUpToNAllGraveyardsSpellTargeting(gameData, playerId, card,
                            entryType, exileFromGraveyardEffect.filter(), graveyardMaxTargets, filteredSpellEffects);
                } else {
                    graveyardTargetingService.handleUpToNSingleGraveyardSpellTargeting(gameData, playerId, card,
                            entryType, graveyardMaxTargets, exileFromGraveyardEffect.filter(), filteredSpellEffects,
                            exileFromGraveyardEffect.exactTargets());
                }
                return HandCastGraveyardTargets.CHOICE_BEGUN; // finishSpellCast handled in handleMultipleCardsChosen
            }
            // No cards in any graveyard — put spell on stack with 0 targets (resolves doing nothing)
            return new HandCastGraveyardTargets(new StackEntry(
                    entryType, card, playerId, card.getName(),
                    filteredSpellEffects, 0, targetId,
                    null, Map.of(), null, List.of(), targetIds
            ));
        } else if (returnToBattlefieldEffect != null && !targetIds.isEmpty()
                && card.getTargetGroups().stream().anyMatch(group ->
                group.getFilter() instanceof GraveyardCardPredicateTargetFilter)) {
            return new HandCastGraveyardTargets(new StackEntry(
                    entryType, card, playerId, card.getName(), filteredSpellEffects, resolvedXValue,
                    null, null, Map.of(), Zone.GRAVEYARD, List.copyOf(targetIds), List.of()));
        } else if (returnToBattlefieldEffect != null && !returnToBattlefieldEffect.xScaled()) {
            int targetXValue = resolvedXValue;
            List<UUID> graveyardOwners = switch (returnToBattlefieldEffect.source()) {
                case CONTROLLERS_GRAVEYARD -> List.of(playerId);
                case OPPONENT_GRAVEYARD -> gameData.orderedPlayerIds.stream()
                        .filter(ownerId -> !ownerId.equals(playerId))
                        .toList();
                case ALL_GRAVEYARDS -> gameData.orderedPlayerIds;
            };
            int maxTargets = returnToBattlefieldEffect.dynamicMaxTargets() == null
                    ? returnToBattlefieldEffect.maxTargets()
                    : Math.max(0, amountEvaluationService.evaluate(gameData,
                    returnToBattlefieldEffect.dynamicMaxTargets(),
                    new com.github.laxika.magicalvibes.service.effect.AmountContext(
                            playerId, null, null, resolvedXValue, 0)));
            int returnTargetGroupIndex = card.getEffectTargetIndex(returnToBattlefieldEffect);
            GraveyardCardPredicateTargetFilter returnTargetFilter = returnTargetGroupIndex >= 0
                    && returnTargetGroupIndex < card.getTargetGroups().size()
                    && card.getTargetGroups().get(returnTargetGroupIndex).getFilter()
                    instanceof GraveyardCardPredicateTargetFilter filter
                    ? filter : null;
            long matchingCount = graveyardOwners.stream()
                    .flatMap(ownerId -> gameData.playerGraveyards.getOrDefault(ownerId, List.of()).stream()
                            .filter(c -> !returnToBattlefieldEffect.fromBattlefieldThisTurn()
                                    || com.github.laxika.magicalvibes.model.rules.DepartureHistory.cardIdsPutIntoGraveyardFromBattlefield(gameData.turnHistory())
                                    .contains(c.getId()))
                            .filter(c -> !returnToBattlefieldEffect.hasTotalManaValueCap()
                                    || gameData.manaValueOf(c) <= returnToBattlefieldEffect.maxTotalManaValue())
                            .filter(c -> returnTargetFilter == null
                                    || returnTargetFilter.minimumPoisonCounters() == null
                                    || ownerId.equals(playerId)
                                    || gameData.playerPoisonCounters.getOrDefault(ownerId, 0)
                                    >= returnTargetFilter.minimumPoisonCounters()))
                    .filter(c -> predicateEvaluationService.matchesCardPredicate(
                            c, returnToBattlefieldEffect.filter(), card.getId(), gameData,
                            playerId, null, null, targetXValue))
                    .count();
            if (matchingCount < returnToBattlefieldEffect.minTargets()
                    || maxTargets < returnToBattlefieldEffect.minTargets()) {
                throw new IllegalStateException("Not enough legal graveyard targets");
            }
            if (matchingCount > 0 && maxTargets > 0) {
                graveyardTargetingService.handleUpToNGraveyardSpellTargeting(
                        gameData, playerId, card, entryType, returnToBattlefieldEffect,
                        maxTargets, targetXValue, filteredSpellEffects);
                return HandCastGraveyardTargets.CHOICE_BEGUN;
            }
            // With no graveyard card to target, the spell keeps the X it was cast with (Agadeem's Awakening).
            return new HandCastGraveyardTargets(new StackEntry(
                    entryType, card, playerId, card.getName(),
                    filteredSpellEffects, resolvedXValue, null,
                    null, null, null, List.of(), List.of()
            ));
        } else if (returnToBattlefieldEffect != null && resolvedXValue > 0) {
            graveyardTargetingService.handleExactNGraveyardSpellTargeting(
                    gameData, playerId, card, entryType, resolvedXValue,
                    returnToBattlefieldEffect.filter(), "to the battlefield");
            return HandCastGraveyardTargets.CHOICE_BEGUN;
        } else if (returnToBattlefieldEffect != null) {
            return new HandCastGraveyardTargets(new StackEntry(
                    entryType, card, playerId, card.getName(),
                    filteredSpellEffects, 0, null,
                    null, null, null, List.of(), List.of()
            ));
        }
        return null;
    }

    /**
     * Stamps on {@code entry}, the spell a cast made, what that cast chose and paid ({@code cast}): its convoking
     * creatures, physical card, alternative cost, costs paid, overload, chosen objects and modes, the zone and source
     * it was cast from, and the "next instant or sorcery you cast from your hand" rider it takes. A permanent spell is
     * stamped before it goes on the stack, an instant or sorcery once it is there.
     *
     * <p>A stamp that only one kind of spell gets is guarded by {@code cast.permanentSpell()} and cites refactors entry
     * 100. The others run for both: those only one kind of spell ever sets are a no-op for the other, because the
     * value they stamp is then always 0, {@code false} or {@code null}.
     */
    private void stampCast(GameData gameData, StackEntry entry, CastStamps cast) {
        Card card = cast.card();
        UUID playerId = cast.playerId();
        boolean permanentSpell = cast.permanentSpell();
        AlternateHandCast alternateHandCast = cast.alternateHandCast();
        // An instant or sorcery remembers its convoking creatures first, a permanent spell last (refactors entry 100).
        if (!permanentSpell) {
            entry.setConvokeCreatureIds(cast.convokeCreatureIds());
            rememberConvokeCreatureCards(gameData, entry, cast.convokeCreatureIds());
        }
        // The physical card is the printed card in hand: a card cast as a static-effect copy returns
        // to its owner's hand as printed when it leaves the battlefield. Permanent spells only (refactors entry 100).
        entry.setPhysicalCard(permanentSpell && cast.printedHandCard() != null
                ? cast.printedHandCard() : cast.physicalSourceCard());
        entry.setPhyrexianManaPaidWithLife(cast.phyrexianManaPaidWithLife());
        // Only a permanent spell records an alternative cost here, with its kind (refactors entry 100).
        if (permanentSpell) {
            entry.setAlternateCost(cast.alternateCostPaid());
            if (cast.alternativeCostKind() != null) {
                entry.setAlternativeCost(cast.alternativeCostKind());
            }
            entry.setGrantedAlternativeCost(cast.grantedAlternativeCostPaid());
        }
        entry.setCastWithMutate(cast.usingAlternateCost() && alternateHandCast != null && alternateHandCast.mutate());
        entry.setSacrificedToughness(cast.alternateCostSacrificedToughness());
        // Only a permanent spell is stamped with sneak, warp and web-slinging (refactors entry 100).
        if (permanentSpell) {
            if (cast.usingAlternateCost() && !cast.payingUnprintedAlternativeCost() && isSneakAlternateCost(card)) {
                entry.setEntersTapped(true);
                entry.setAttackedTargetId(cast.sneakAttackTargetId());
            }
            entry.setCastWithWarp(cast.usingWarpAlternativeCost()
                    || (cast.usingAlternateCost() && !cast.payingUnprintedAlternativeCost()
                    && card.getKeywords().contains(Keyword.WARP)));
            entry.setWebSlingingReturnedCreatureManaValue(cast.webSlingingReturnedCreatureManaValue());
            if (cast.sneakAttackTargetId() != null) {
                entry.setSneak(true);
                entry.setEntersTapped(true);
                entry.setAttackedTargetId(cast.sneakAttackTargetId());
            }
        }
        // Only an instant or sorcery fixes the controller its first target sets (refactors entry 100).
        if (!permanentSpell && card.getMultiTargetConstraint() == MultiTargetConstraint.CONTROLLED_BY_FIRST_TARGET
                && !cast.targetIds().isEmpty()) {
            entry.setRequiredTargetControllerId(
                    gameQueryService.findPermanentController(gameData, cast.targetIds().getFirst()));
        }
        if (card.isTargetControllersFixedAtCast()) {
            for (UUID chosenTargetId : cast.targetIds()) {
                UUID chosenTargetController = gameQueryService.findPermanentController(gameData, chosenTargetId);
                if (chosenTargetController != null) {
                    entry.getTargetControllersAtCast().put(chosenTargetId, chosenTargetController);
                }
            }
        }
        // Only an instant or sorcery records that it was cast as an Adventure (refactors entry 100).
        if (!permanentSpell && cast.adventure()) {
            entry.setCastWithAdventure(true);
        }
        if (permanentSpell) {
            // A permanent spell records any back face as cast transformed (refactors entry 100).
            entry.setCastTransformed(cast.castModalBackFace());
        } else if (cast.castModalBackFace() && cast.physicalSourceCard() != null
                && !cast.physicalSourceCard().isModalDoubleFaced()) {
            // A transforming double-faced card's back face is on the stack transformed (CR 712.8a), a modal one's isn't.
            entry.setCastTransformed(true);
        }
        if (cast.kickerAnnounced()) {
            entry.setKicked(true);
        }
        if (cast.buybackAnnounced()) {
            entry.setBuyback(true);
        }
        if (cast.castingFaceDown()) {
            entry.setCastFaceDown(true);
            entry.setCastWithDisguise(cast.physicalHandCard().hasKeyword(Keyword.DISGUISE));
        }
        // Evoke (CR 702.75): a permanent cast for its alternate (evoke) cost is flagged so its
        // "when it enters, sacrifice it" ETB trigger fires. Harmless for non-evoke alternate
        // casts (e.g. Demon of Death's Gate), which have no evoke sacrifice ETB effect.
        // Permanent spells only (refactors entry 100).
        if (permanentSpell && cast.usingAlternateCost() && !cast.usingBestowCost()
                && !cast.usingGrantedBlitz()
                && (!cast.payingUnprintedAlternativeCost() || cast.chosenAlternativeCost().evoke())
                && !cast.usingCollectEvidenceAlternativeCost() && card.getMorphCost() == null) {
            entry.setEvoked(true);
            // Prowl (CR 702.75): flag the entry so a creature's "if its prowl cost was paid" ETB
            // trigger can gate on it. Only set for actual prowl alternate casts.
            if (alternateHandCast != null && !alternateHandCast.prowlDamageSubtypes().isEmpty()) {
                entry.setProwl(true);
            }
            if (alternateHandCast != null && alternateHandCast.spectacle()) {
                entry.setSpectacle(true);
            }
        }
        if (cast.usingBestowCost()) {
            entry.setBestowOriginalCard(cast.bestowOriginalCard());
        }
        AdditionalCostPayment additionalCostPayment = cast.additionalCostPayment();
        if (additionalCostPayment.tappedPermanentId() != null) {
            entry.setChosenPermanentId(additionalCostPayment.tappedPermanentId());
            // "The creature tapped to pay this spell's additional cost" is Subjects.paidAsCost().
            entry.setChosenCostPermanentIds(additionalCostPayment.tappedPermanentIds());
        }
        entry.setDelvedCardIds(additionalCostPayment.delvedCardIds());
        entry.setDelvedCards(delvedCardsOf(gameData, additionalCostPayment.delvedCardIds()));
        stampSacrificedCostSnapshot(entry, additionalCostPayment);
        if (cast.additionalCosts().chooseCreatureOrRevealCreatureCardCost() != null) {
            UUID chosenPermanentId = cast.paymentCostSelection().beholdPermanentId();
            if (chosenPermanentId == null
                    && cast.paymentCostSelection().beholdPermanentIds() != null
                    && cast.paymentCostSelection().beholdPermanentIds().size() == 1) {
                chosenPermanentId = cast.paymentCostSelection().beholdPermanentIds().getFirst();
            }
            entry.setChosenPermanentId(chosenPermanentId);
            if (chosenPermanentId != null) {
                entry.setTriggeringPermanentPowerAtTrigger(additionalCostPayment.resolvedXValue());
            }
        }
        if (additionalCostPayment.sacrificedCardSnapshot() != null) {
            entry.setSacrificedCard(additionalCostPayment.sacrificedCardSnapshot());
        }
        if (additionalCostPayment.exiledCostCardId() != null) {
            entry.setExiledCostCardId(additionalCostPayment.exiledCostCardId());
            entry.setExiledCostCardSnapshot(additionalCostPayment.exiledCostCardSnapshot());
        }
        entry.setPutCounterCostPaid(isPutCounterCostPaid(cast.additionalCosts(), cast.paymentCostSelection()));
        entry.setCollectEvidenceCostPaid(
                isCollectEvidenceCostPaid(cast.additionalCosts(), cast.paymentCostSelection()));
        entry.setBeholdCostPaid(isBeholdCostPaid(cast.additionalCosts(), cast.paymentCostSelection()));
        // Only an instant or sorcery records the power of what it beheld (refactors entry 100).
        if (!permanentSpell && cast.beholdPowerSnapshot() != null) {
            entry.setBeholdPower(cast.beholdPowerSnapshot().power());
            entry.setBeholdPermanentId(cast.beholdPowerSnapshot().permanentId());
            entry.setBeholdCardId(cast.beholdPowerSnapshot().cardId());
            if (cast.beholdPowerSnapshot().cardId() != null) {
                entry.setBeholdCardHandEntryVersion(
                        gameData.handEntryVersions.getOrDefault(cast.beholdPowerSnapshot().cardId(), 0L));
            }
        }
        entry.setRevealCardFromHandCostPaid(
                isRevealCardFromHandCostPaid(cast.additionalCosts(), cast.paymentCostSelection()));
        stampRevealedPowerCostCard(gameData, entry);
        stampKickerDiscardedCard(gameData, entry, cast.kicked());
        entry.setCasualtyCostPaid(additionalCostPayment.casualtyCostPaid());
        entry.setWaterbendCostPaid(cast.waterbendCostPaid());
        entry.setTeamworkCostPaid(isTeamworkCostPaid(cast.additionalCosts(), cast.paymentCostSelection()));
        if (!cast.repeatedAdditionalCosts().isEmpty()) {
            entry.setRepeatedAdditionalCosts(List.copyOf(cast.repeatedAdditionalCosts()));
        } else if (cast.extraTargetCount() > 0 && card.getAdditionalCostPerExtraTarget() > 0
                && cast.additionalCosts().repeatableManaCost() != null
                && cast.additionalCosts().repeatableManaCost().multikicker()) {
            entry.setRepeatedAdditionalCosts(java.util.Collections.nCopies(
                    cast.extraTargetCount(), cast.additionalCosts().repeatableManaCost().manaCosts().getFirst()));
        }
        // Prowl (CR 702.76a): flag the sorcery/instant entry so a "if this spell's prowl cost was
        // paid" SPELL effect can gate on it (e.g. Notorious Throng's extra turn).
        // Instants and sorceries only (refactors entry 100).
        if (!permanentSpell && cast.alternateCostPaid()) {
            entry.setAlternateCost(true);
            entry.setGrantedAlternativeCost(cast.grantedAlternativeCostPaid());
            if (alternateHandCast != null && !alternateHandCast.prowlDamageSubtypes().isEmpty()) {
                entry.setProwl(true);
            }
            if (alternateHandCast != null && alternateHandCast.spectacle()) {
                entry.setSpectacle(true);
            }
        }
        // Overload (CR 702.96a): flag the entry so the "target"→"each" text change is applied
        // again when the spell resolves.
        if (cast.overloaded()) {
            entry.setOverloaded(true);
        }
        entry.setBeholdChosenSubtype(cast.beholdChosenSubtype());
        entry.setChosenSubtype(cast.chosenCreatureType());
        stampChosenObject(entry, cast.chosenObject());
        entry.setSourceZone(cast.castSourceZone());
        if (cast.castSourceZone() == Zone.HAND && !entry.isReturnToHandAfterResolving()
                && (card.hasType(CardType.INSTANT) || card.hasType(CardType.SORCERY))) {
            bindPendingInstantSorceryReturnToHand(gameData, playerId, entry);
        }
        if (cast.sourceUse() != null) {
            stampSourceCast(gameData, playerId, entry, card, cast.sourceUse());
        }
        // Mirage flash clause: the permanent this becomes is sacrificed at the next cleanup step
        // if the spell was cast any time a sorcery couldn't have been cast. Permanent spells only
        // (refactors entry 100).
        if (permanentSpell) {
            entry.setCastWhenSorceryCouldNotBeCast(
                    castingPermissionService.isUsingCleanupSacrificeFlashPermission(
                            gameData, playerId, card));
        }
        if (cast.beholdPayment() != null) {
            entry.setBeheldCard(cast.beholdPayment().card());
            entry.setBeheldCardOwnerId(cast.beholdPayment().ownerId());
        }
        if (cast.wasModal()) {
            entry.setModalModeCount(cast.modalModeCount());
        }
        if (permanentSpell) {
            entry.setConvokeCreatureIds(cast.convokeCreatureIds());
            rememberConvokeCreatureCards(gameData, entry, cast.convokeCreatureIds());
        }
        entry.setGiftPromised(cast.giftPromised());
    }

    /**
     * Finishes a cast from hand that stopped to ask for its graveyard targets (CR 601.2c) once its spell is on the
     * stack with them: the spell gets what the cast chose and paid ({@link #stampCast}) and becomes cast
     * (CR 601.2i); the caller then completes the input that chose them.
     */
    private void completeHandCastAfterGraveyardTargets(GameData gameData, StackEntry spell, CastStamps cast) {
        stampCast(gameData, spell, cast);
        // The card the cast chose to reveal for a reveal-or-pay cost isn't revealed on this path (refactors entry 100).
        spellBecomesCast(gameData, cast.playerId(), cast.card(), cast.castModalBackFace(), null);
    }

    private void stampChosenObject(StackEntry entry,
                                   AdditionalSpellCostService.ChosenCreatureOrWarpedCard chosenObject) {
        if (chosenObject == null) {
            return;
        }
        entry.setChosenPermanentId(chosenObject.permanentId());
        entry.setChosenPermanentPowerAtLastKnown(chosenObject.power());
        entry.setChosenObjectCard(chosenObject.card());
    }

    /** The life a commander's {@link PayLifeInsteadOfCommanderTaxEffect} charges for this cast, or zero. */
    private int commanderTaxLife(GameData gameData, Card card) {
        for (CardEffect effect : card.getStaticEffects()) {
            if (effect instanceof PayLifeInsteadOfCommanderTaxEffect replacement) {
                return replacement.lifePerPreviousCast()
                        * (gameData.commanderTaxByCardId.getOrDefault(gameData.commandCastCardId, 0) / 2);
            }
        }
        return 0;
    }

    private void validateCommanderTaxLifePayment(GameData gameData, UUID playerId, Card card) {
        int life = commanderTaxLife(gameData, card);
        if (life > 0 && (gameData.getLife(playerId) < life
                || !gameQueryService.canPlayerLoseLife(gameData, playerId)
                || !gameQueryService.canPayLifeForCosts(gameData))) {
            throw new IllegalStateException("Not enough life to pay for " + card.getName());
        }
    }

    private void payCommanderTaxWithLife(GameData gameData, UUID playerId, Card card) {
        int life = commanderTaxLife(gameData, card);
        if (life > 0) {
            lifeSupport.applyLifePayment(gameData, playerId, life, card.getName());
        }
    }

    /**
     * Pays a spell's "pay [amount] life" additional cast cost (Fumarole's 3, Fire Covenant's X) with the X announced as
     * it is cast (CR 107.3a, 601.2f). Legality (life total at least the amount, CR 119.4) is checked by
     * {@code AdditionalSpellCostService.validateSpellLifeCost} before any cost is consumed.
     */
    private void paySpellLifeCost(GameData gameData, Player player, Card card, PayLifeCost cost, int announcedX) {
        costHandlerRegistry.handlerFor(cost).pay(CostContext.spellCast(gameData, player, card), cost, announcedX,
                CostObjects.NONE);
    }

    /**
     * Pays a fixed life payment of a cast (a kicker life cost, the life half of an "or pay life" cost). Legality (life
     * total at least N, CR 119.4) is checked by {@code AdditionalSpellCostService} before any cost is consumed.
     */
    private void payLifeCost(GameData gameData, Player player, Card card, PayLifeCost cost) {
        paySpellLifeCost(gameData, player, card, cost, 0);
    }

    private void payLifeOrManaCost(GameData gameData, Player player, Card card,
                                   AdditionalSpellCostService.LifeOrManaCost cost,
                                   AdditionalSpellCostService.CostSelection selection, ManaPool preManaPaymentPool) {
        if (cost == null) {
            return;
        }
        try {
            ManaPool pool = gameData.playerManaPools.get(player.getId());
            var payment = additionalSpellCostService.chooseLifeOrManaPayment(gameData, player.getId(), card,
                    cost, selection, preManaPaymentPool == null ? pool : preManaPaymentPool);
            ManaCost extra = new ManaCost(payment.manaCost());
            int before = pool.getTotalAllMana();
            ManaSpendContext context = spellContext(gameData, player.getId(), card);
            if (!extra.canPay(pool, context, 0)) {
                throw new NotEnoughManaException(
                        "Not enough mana to pay " + payment.manaCost() + " for " + card.getName());
            }
            extra.pay(pool, context, 0);
            gameData.addSpellCastManaSpent(card.getId(), before - pool.getTotalAllMana());
            if (payment.lifeAmount() > 0) {
                payLifeCost(gameData, player, card, new PayLifeCost(payment.lifeAmount()));
            }
            gameLogService.append(gameData, GameLog.builder()
                    .text(player.getUsername() + " pays " + payment.manaCost() + " for ")
                    .card(card)
                    .text(".")
                    .build());
        } catch (IllegalStateException e) {
            if (preManaPaymentPool != null) {
                gameData.playerManaPools.put(player.getId(), preManaPaymentPool);
            }
            throw e;
        }
    }

    /**
     * Pays the "this spell costs N life more to cast for each target" cost increase (Phyrexian
     * Purge). Affordability is checked before any cost is consumed, in the cast branch that
     * computes the amount from the chosen target count.
     */
    private void payPerTargetLifeCost(GameData gameData, Player player, Card card, int amount) {
        if (amount <= 0) {
            return;
        }
        lifeSupport.applyLifePayment(gameData, player.getId(), amount, card.getName());
    }

    private void payTargetingLifeCost(GameData gameData, Player player, Card card, int amount) {
        if (amount <= 0) return;
        UUID playerId = player.getId();
        int currentLife = gameData.getLife(playerId);
        if (currentLife < amount) {
            throw new IllegalStateException("Not enough life to pay the targeting life cost");
        }
        lifeSupport.applyLifePayment(gameData, playerId, amount, card.getName());
    }

    /**
     * Validates a battlefield-imposed per-mana-symbol sacrifice tax (Drought) before any cost is
     * paid. Requires exactly {@code requirement.count()} distinct matching permanents.
     */
    private void validateImposedSacrificeTax(GameData gameData, Player player, Card card,
                                             List<UUID> imposedSacrificePermanentIds) {
        CastingCostService.ImposedSacrificeRequirement req =
                castingCostService.getImposedSacrificeRequirementForSpell(gameData, card);
        if (req.isEmpty()) {
            return;
        }
        List<UUID> ids = imposedSacrificePermanentIds != null ? imposedSacrificePermanentIds : List.of();
        if (ids.size() != req.count()) {
            throw new IllegalStateException("Must sacrifice " + req.count()
                    + " permanent(s) (" + req.description() + ") to cast " + card.getName());
        }
        if (ids.stream().distinct().count() != ids.size()) {
            throw new IllegalStateException("Duplicate sacrifice targets for imposed tax");
        }
        for (UUID id : ids) {
            additionalSpellCostService.validateSingleSacrificeCost(gameData, player, card, id,
                    req.description(),
                    p -> predicateEvaluationService.matchesPermanentPredicate(gameData, p, req.filter()));
        }
    }

    private void payImposedSacrificeTax(GameData gameData, Player player, Card card,
                                        List<UUID> imposedSacrificePermanentIds) {
        CastingCostService.ImposedSacrificeRequirement req =
                castingCostService.getImposedSacrificeRequirementForSpell(gameData, card);
        if (req.isEmpty()) return;
        sacrificeChosenForSpell(gameData, player, card, imposedSacrificePermanentIds, req.description(),
                p -> predicateEvaluationService.matchesPermanentPredicate(gameData, p, req.filter()));
    }

    /**
     * Pays a spell's sacrifice costs that name one permanent or take all matching ones through their handlers:
     * casualty, the single permanent and all matching permanents. The first permanent sacrificed is the spell's
     * sacrificed permanent; a cost that tracks the sacrificed permanent's mana value, power or toughness sets X, power
     * never below 0 (CR 107.1b).
     */
    private SacrificeCostPayment payAllSacrificeCosts(GameData gameData, Player player, Card card,
                                                      UUID sacrificePermanentId,
                                                      AdditionalSpellCostService.ExtractedCosts costs,
                                                      int resolvedXValue, int announcedXValue) {
        CostContext context = CostContext.spellCast(gameData, player, card);
        SacrificedPermanent first = null;
        int sacrificedPower = 0;
        int sacrificedToughness = 0;
        boolean recordSnapshot = false;
        if (costs.casualtyCost() != null && sacrificePermanentId != null) {
            first = payCost(context, costs.casualtyCost(), announcedXValue, CostObjects.permanents(
                    List.of(sacrificePermanentId))).firstSacrificed();
        }
        if (costs.sacrificePermanentCost() != null
                && (!costs.sacrificePermanentCost().optional() || sacrificePermanentId != null)) {
            SacrificePermanentCost sacPermCost = costs.sacrificePermanentCost();
            // A required sacrifice with nothing chosen is named by the handler's check.
            SacrificedPermanent stats = payCost(context, sacPermCost, 0,
                    CostObjects.permanents(sacrificePermanentId == null ? List.of() : List.of(sacrificePermanentId)))
                    .firstSacrificed();
            if (first == null) {
                first = stats;
                recordSnapshot = sacPermCost.recordsSacrificedPermanentSnapshot();
            }
            if (stats != null) {
                if (sacPermCost.trackSacrificedManaValue()) {
                    resolvedXValue = stats.manaValue();
                }
                if (sacPermCost.trackSacrificedPower()) {
                    // CR 107.1b — a negative power can't make X negative
                    resolvedXValue = Math.max(0, stats.power());
                    sacrificedPower = stats.power();
                }
                if (sacPermCost.trackSacrificedToughness()) {
                    resolvedXValue = stats.toughness();
                    sacrificedToughness = stats.toughness();
                }
            }
        }
        if (costs.sacrificeAllCost() != null) {
            PaidCost paid = payCost(context, costs.sacrificeAllCost(), 0, CostObjects.NONE);
            if (costs.sacrificeAllCost().trackSacrificedPower()) {
                resolvedXValue = paid.xValue();
            }
        }
        return new SacrificeCostPayment(resolvedXValue, first == null ? null : first.cardId(),
                first == null ? null : first.card(), recordSnapshot ? first.permanentSnapshot() : null,
                sacrificedPower, sacrificedToughness);
    }

    /**
     * Pays a spell's sacrifice cost of several chosen permanents ({@code cost}: a count of them, half of them rounded
     * up, or any number of them) through its handler, which checks them first. Returns the X the cost gives, if any.
     */
    private Integer paySacrificeChosenPermanentsCost(GameData gameData, Player player, Card card,
                                                     SacrificePermanentCost cost, List<UUID> sacrificePermanentIds) {
        if (cost == null) {
            return null;
        }
        return payCost(CostContext.spellCast(gameData, player, card), cost, 0,
                CostObjects.permanents(sacrificePermanentIds != null ? sacrificePermanentIds : List.of())).xValue();
    }

    /** Pays {@code cost} through its handler with {@code objects}, which the handler checks first. */
    private <C extends CostEffect> PaidCost payCost(CostContext context, C cost, int xValue, CostObjects objects) {
        CostHandler<C> handler = costHandlerRegistry.handlerFor(cost);
        handler.validate(context, cost, xValue, objects);
        return handler.pay(context, cost, xValue, objects);
    }

    /** Pays an escalate or entwine cost paid by sacrificing permanents, once per payment owed. */
    private void payEscalateSacrificeCost(GameData gameData, Player player, Card card,
                                          EscalateCost cost, int modesChosen,
                                          List<UUID> sacrificePermanentIds) {
        if (cost == null || !cost.sacrifices()) {
            return;
        }
        int required = cost.permanentsPerPayment() * additionalSpellCostService.escalatePayments(
                card, cost, modesChosen);
        if (required == 0) {
            return;
        }
        sacrificeChosenForSpell(gameData, player, card, sacrificePermanentIds, "a matching permanent",
                p -> predicateEvaluationService.matchesPermanentPredicate(
                        gameData, p, cost.consumedPermanentFilter()));
    }

    /** Pays an escalate or entwine cost paid by tapping permanents, once per payment owed, as one batch of taps. */
    private void payEscalateTapCost(GameData gameData, Player player, Card card,
                                    EscalateCost cost, int modesChosen, List<UUID> tapPermanentIds) {
        if (cost == null || !cost.taps()) {
            return;
        }
        int required = cost.permanentsPerPayment() * additionalSpellCostService.escalatePayments(
                card, cost, modesChosen);
        CostContext context = CostContext.spellCast(gameData, player, card);
        TapMultiplePermanentsCost tap = new TapMultiplePermanentsCost(required, cost.consumedPermanentFilter());
        CostObjects objects = CostObjects.permanents(tapPermanentIds);
        costHandlerRegistry.handlerFor(tap).validate(context, tap, 0, objects);
        tapForCastingCost(gameData, player, card,
                permanentTapPaymentSupport.permanents(gameData, objects.permanentIds()), " to escalate ");
    }

    /**
     * Pays a spell's tap cost through its handler, one batch of taps, and returns the payment: the permanents tapped
     * and, for a cost that taps any number, their number as the spell's X.
     */
    private <C extends CostEffect> PaidCost payTapCost(GameData gameData, Player player, Card card, C cost,
                                                      List<UUID> tapPermanentIds, int announcedXValue) {
        return payCost(CostContext.spellCast(gameData, player, card), cost, announcedXValue,
                CostObjects.permanents(tapPermanentIds));
    }

    /**
     * The artifacts and creatures {@code waterbendPermanentIds} names that the spell's waterbend cost taps, checked
     * against the cost; none when the cast doesn't pay waterbend. Each pays one generic mana of it (CR 701.67a).
     */
    private List<Permanent> waterbendTaps(GameData gameData, Player player, Card card, WaterbendCost cost,
                                          List<UUID> waterbendPermanentIds, int announcedXValue,
                                          boolean waterbendPaid) {
        if (cost == null || !waterbendPaid) {
            return List.of();
        }
        return additionalSpellCostService.validateWaterbendCost(
                gameData, player, card, cost, waterbendPermanentIds, announcedXValue);
    }

    /**
     * Taps {@code taps} for the spell's waterbend cost when it pays one; its caster has then waterbent, however the
     * cost was paid (CR 701.67c).
     */
    private void payWaterbendTaps(GameData gameData, Player player, Card card, boolean waterbendPaid,
                                  List<Permanent> taps) {
        if (!waterbendPaid) {
            return;
        }
        permanentTapPaymentSupport.tap(CostContext.spellCast(gameData, player, card), taps,
                PermanentTapPaymentSupport.TapStep.WATERBEND);
        ActionEvents.bent(gameData, player.getId(), BendingType.WATERBEND);
    }

    private List<ManaColor> appendManaContributions(List<ManaColor> existing, List<ManaColor> additions) {
        if (additions.isEmpty()) {
            return existing;
        }
        List<ManaColor> combined = new ArrayList<>(existing);
        combined.addAll(additions);
        return java.util.Collections.unmodifiableList(combined);
    }

    /**
     * Pays the "return any number of permanents you control to their owner's hand" additional cast cost (Infernal
     * Harvest) through its handler, the permanents leaving together, and returns the number returned, which becomes
     * the spell's X value so a companion effect can scale with it.
     */
    private int payReturnAnyNumberOfPermanentsToHandCost(GameData gameData, Player player, Card card,
                                                         ReturnPermanentToHandCost cost,
                                                         List<UUID> returnPermanentIds) {
        Integer returned = payPermanentsCost(gameData, player, card, cost,
                returnPermanentIds == null ? List.of() : returnPermanentIds).xValue();
        return returned == null ? 0 : returned;
    }

    /** Pays the "return a permanent you control to its owner's hand" additional cast cost through its handler. */
    private void payReturnPermanentToHandCost(GameData gameData, Player player, Card card,
                                               ReturnPermanentToHandCost cost, UUID returnPermanentId) {
        payPermanentsCost(gameData, player, card, cost, returnPermanentId == null ? List.of()
                : List.of(returnPermanentId));
    }

    record AdditionalCostPayment(int resolvedXValue, UUID sacrificedCardId,
                                         Card sacrificedCardSnapshot,
                                         Permanent sacrificedPermanentSnapshot, int sacrificedPower,
                                         int sacrificedToughness, boolean casualtyCostPaid,
                                         UUID exiledCostCardId,
                                         Card exiledCostCardSnapshot, List<UUID> tappedPermanentIds,
                                         List<UUID> delvedCardIds) {

        /** The first permanent tapped to pay the spell's tap cost, the stack entry's chosen permanent. */
        UUID tappedPermanentId() {
            return tappedPermanentIds.isEmpty() ? null : tappedPermanentIds.getFirst();
        }
    }

    private record SacrificeCostPayment(int resolvedXValue, UUID sacrificedCardId,
                                        Card sacrificedCardSnapshot,
                                        Permanent sacrificedPermanentSnapshot, int sacrificedPower,
                                        int sacrificedToughness) {

        SacrificeCostPayment withResolvedXValue(int xValue) {
            return new SacrificeCostPayment(xValue, sacrificedCardId, sacrificedCardSnapshot,
                    sacrificedPermanentSnapshot, sacrificedPower, sacrificedToughness);
        }
    }

    private void stampSacrificedCostSnapshot(StackEntry entry, AdditionalCostPayment payment) {
        if (payment.sacrificedCardId() == null) return;
        entry.setSacrificedCardId(payment.sacrificedCardId());
        entry.setSacrificedCardSnapshot(payment.sacrificedCardSnapshot());
        entry.setSacrificedPermanentSnapshot(payment.sacrificedPermanentSnapshot());
        entry.setSacrificedPower(payment.sacrificedPower());
        entry.setSacrificedToughness(payment.sacrificedToughness());
    }

    private record ExiledCostPayment(UUID cardId, Card cardSnapshot) {}

    /**
     * The creatures and artifacts a cast from hand taps for convoke, improvise or conspire (CR 702.51a, 702.126a,
     * 702.78a). They are tapped as they are validated, so no other cost of the cast can tap them too, but they become
     * tapped as a game event, and the conspire copies are recorded, only once the cast can no longer stop before its
     * costs to ask its sacrifices' death replacements ({@link #askCastCostSacrificesFirst}), since tapping them is
     * paying part of the total cost (CR 601.2h). A cast that stops or fails before then untaps them: nothing was paid.
     */
    static final class CastAssistanceTaps {
        private final List<Permanent> tapped = new ArrayList<>();
        private final Set<UUID> turnedFaceUp = new HashSet<>();
        private UUID conspiredCardId;
        private int conspireInstances;

        void tap(List<Permanent> sources) {
            for (Permanent source : sources) {
                boolean faceDown = source.isFaceDown();
                source.tap();
                if (faceDown && !source.isFaceDown()) {
                    turnedFaceUp.add(source.getId());
                }
                tapped.add(source);
            }
        }

        void conspire(UUID cardId, int instances) {
            conspiredCardId = cardId;
            conspireInstances = instances;
        }

        /**
         * Lets the taps happen: each source becomes tapped (CR 603.2), any "whenever enchanted permanent becomes
         * tapped" trigger waiting to go on the stack above the spell as the spell's cast finishes (CR 603.3,
         * {@code GameData.pendingManaAbilityTriggers}), and each conspire cost paid records its copy.
         */
        void complete(GameData gameData) {
            if (!tapped.isEmpty()) {
                int stackBeforeTriggers = gameData.stack.size();
                gameData.beginPermanentTapTriggerBatch();
                try {
                    for (Permanent source : tapped) {
                        gameData.rulesEvents.occur(new TapEvent.BecameTapped(source, null, true));
                    }
                } finally {
                    gameData.endPermanentTapTriggerBatch();
                }
                if (gameData.stack.size() > stackBeforeTriggers) {
                    List<StackEntry> deferred = new ArrayList<>(
                            gameData.stack.subList(stackBeforeTriggers, gameData.stack.size()));
                    gameData.stack.subList(stackBeforeTriggers, gameData.stack.size()).clear();
                    gameData.pendingManaAbilityTriggers.addAll(deferred);
                }
            }
            if (conspiredCardId != null) {
                gameData.conspiredSpellCopyCounts.merge(conspiredCardId, conspireInstances, Integer::sum);
            }
            clear();
        }

        /**
         * Takes back the taps of a cast that didn't pay: each source is untapped as it was, and one a masked
         * creature's tap turned face up is face down again, as {@code RulesEventPipeline} keeps a prevented one.
         */
        void reverse() {
            for (Permanent source : tapped) {
                source.reverseTap();
                if (turnedFaceUp.contains(source.getId())) {
                    source.setFaceDown(2, 2, Set.of(CardType.CREATURE));
                    source.setPendingAutomaticTurnFaceUp(false);
                }
            }
            clear();
        }

        private void clear() {
            tapped.clear();
            turnedFaceUp.clear();
            conspiredCardId = null;
            conspireInstances = 0;
        }
    }

    /** Stops a cast, before any of its costs is paid, to ask its sacrifices' death replacements first. */
    private static final class CastStoppedForCostSacrificeAnswers extends RuntimeException {
        CastStoppedForCostSacrificeAnswers() {
            super(null, null, false, false);
        }
    }

    /**
     * Thrown by a cast stopped, before it pays anything, to ask which kind of counter its counter-removal cost removes
     * from the next creature ({@link CounterKindStep#promptPermanent()}).
     */
    private static final class CastStoppedForCounterKind extends RuntimeException {
        private final transient CounterKindStep step;

        private CastStoppedForCounterKind(CounterKindStep step) {
            super(null, null, false, false);
            this.step = step;
        }
    }

    /**
     * Thrown by a cast from outside its caster's hand stopped, before it pays anything, to ask for the object its only
     * additional cost takes, which the cast left unnamed ({@link #unnamedSourceCastCost}).
     */
    private static final class CastStoppedForUnnamedCost extends RuntimeException {
        private final transient UnnamedCastCost cost;

        private CastStoppedForUnnamedCost(UnnamedCastCost cost) {
            super(null, null, false, false);
            this.cost = cost;
        }
    }

    /**
     * The object a cast's single sacrifice, discard or behold (that part's {@code ADDITIONAL} key) or single
     * sacrifice, tap or discard of its cast permission (that part's {@code PERMISSION} key), named by {@code key},
     * takes, still to be named: {@code candidates} are the permanents (and, for a behold, the
     * hand cards) that may pay it, {@code handIndices} the hand cards a discard may take.
     */
    private record UnnamedCastCost(CostKey key, List<UUID> candidates, List<Integer> handIndices, String prompt) {
    }

    /**
     * Stops a cast an effect makes while it resolves, before it pays anything, to ask which cost it pays
     * ({@link #asksResolutionCastCost}): {@code face} is the face it casts, from {@code zone}.
     */
    private static final class CastStoppedForAlternativeCost extends RuntimeException {
        private final transient Card face;
        private final transient Zone zone;

        CastStoppedForAlternativeCost(Card face, Zone zone) {
            super(null, null, false, false);
            this.face = face;
            this.zone = zone;
        }
    }

    /**
     * Stops a cast, from whichever zone, before any of its costs is paid, to ask for the graveyard cards it targets
     * ({@link #askHandCastGraveyardTargetsFirst}).
     */
    private static final class CastStoppedForGraveyardTargets extends RuntimeException {
        CastStoppedForGraveyardTargets() {
            super(null, null, false, false);
        }
    }

    /**
     * What a cast's payments change, read as the cast starts. A cast may stop to ask its sacrifices' death
     * replacements only while none of it has changed, so stopping it changes nothing but the card's place.
     */
    record CastStartState(int logSize, int mana, int life, int stackSize) {
        static CastStartState of(GameData gameData, UUID playerId) {
            ManaPool pool = gameData.playerManaPools.get(playerId);
            return new CastStartState(gameData.gameLog.size(), pool == null ? 0 : pool.getTotalAllMana(),
                    gameData.getLife(playerId), gameData.stack.size());
        }
    }

    /**
     * CR 616.1 and CR 601.2h: once a cast's costs are validated and before any is paid, asks the death replacement
     * questions of every permanent it sacrifices as a cost. When one is asked, the cast stops
     * ({@link CastStoppedForCostSacrificeAnswers}) and is cast again with the same request once every answer is in;
     * its sacrifices then consume the answers. The caller catches the stop and stores the replay for its cast path
     * (a cast from hand or the command zone, from a graveyard, from the top of a library). Nothing is asked for a
     * cast that has already paid or logged something (a commander's tax paid with life, for instance), as it can't be
     * stopped and made again.
     */
    private void askCastCostSacrificesFirst(GameData gameData, Player player, CastStartState castStart,
                                            Set<UUID> sacrificeIds) {
        askCastCostSacrificesFirst(gameData, player, castStart, sacrificeIds, 0);
    }

    /**
     * {@link #askCastCostSacrificesFirst(GameData, Player, CastStartState, Set)} for a cast that also makes
     * {@code lifePayments} separate life payments: paying life is losing it (CR 119.4), so the Lich's Duel Masteries
     * those payments would sacrifice instead ({@link #withLifePaymentSacrifice}) are asked about with the cost's
     * sacrifices.
     */
    private void askCastCostSacrificesFirst(GameData gameData, Player player, CastStartState castStart,
                                            Set<UUID> sacrificeIds, int lifePayments) {
        Set<UUID> asked = withLifePaymentSacrifice(gameData, player, sacrificeIds, lifePayments);
        if (asked.isEmpty() || !castStart.equals(CastStartState.of(gameData, player.getId()))) {
            return;
        }
        if (askCostSacrificesFirst(gameData, player, asked)) {
            throw new CastStoppedForCostSacrificeAnswers();
        }
    }

    /**
     * {@code sacrificeIds} and the Lich's Duel Mastery sacrifices that {@code lifePayments} separate life payments by
     * {@code player} would cause instead of losing that life (CR 119.4,
     * {@link LifeSupport#successiveLifeLossSacrifices}).
     */
    private Set<UUID> withLifePaymentSacrifice(GameData gameData, Player player, Set<UUID> sacrificeIds,
                                               int lifePayments) {
        List<DepartureIntent> sacrifices = lifePayments > 0
                ? lifeSupport.successiveLifeLossSacrifices(gameData, player.getId(), lifePayments) : List.of();
        if (sacrifices.isEmpty()) {
            return sacrificeIds;
        }
        Set<UUID> ids = new java.util.LinkedHashSet<>(sacrificeIds);
        sacrifices.forEach(sacrifice -> ids.add(sacrifice.permanentId()));
        return ids;
    }

    /**
     * How many separate life payments a validated cast from hand makes as part of its total cost, read from the same
     * request fields its payments read: a "pay X life" or "pay N life" additional cost, an "or pay life" cost paid
     * with life, kicker and buyback life costs, its mana cost's Phyrexian symbols paid with life
     * ({@link #phyrexianLifePayment}, when {@code paysManaCost}), an alternative cost's life ({@code alternateCast})
     * and {@code otherPayments} (a targeting or per-target life cost).
     */
    private int castLifePayments(GameData gameData, Player player, Card card,
                                 AdditionalSpellCostService.ExtractedCosts extractedCosts,
                                 AdditionalSpellCostService.CostSelection selection, int xLife, KickerEffect kicker,
                                 BuybackEffect buybackEffect, boolean paysManaCost, Integer phyrexianLifeCount,
                                 int xValue, int additionalGenericCost, String additionalManaCost,
                                 AlternateHandCast alternateCast, int otherPayments) {
        AdditionalSpellCostService.ExtractedCosts costs = additionalSpellCostService.withChosenAlternative(extractedCosts, selection, card);
        int life = gameData.getLife(player.getId());
        int payments = otherPayments;
        if (alternateCast != null
                && alternateCast.getCost(LifeCastingCost.class).map(LifeCastingCost::amount).orElse(0) > 0) {
            payments++;
        }
        if (costs.payLifeCost() != null && ((PayLifeCostHandler) costHandlerRegistry.handlerFor(costs.payLifeCost()))
                .amount(CostContext.spellCast(gameData, player, card), costs.payLifeCost(), xLife) > 0) {
            payments++;
        }
        if (costs.lifeOrManaCost() != null && costs.lifeOrManaCost().paysLife(selection)) {
            payments++;
        }
        if (kicker != null && kicker.hasLifeCost() && kicker.lifeCost().fixedAmount() > 0) {
            payments++;
        }
        if (buybackEffect != null && buybackEffect.hasLifeCost()
                && buybackEffect.lifeCost().fixedAmount() > 0) {
            payments++;
        }
        if (paysManaCost && gameData.baseManaCostOf(card) != null && phyrexianLifePayment(gameData, player.getId(),
                new ManaPaidFor.Spell(card), gameData.baseManaCostOf(card) + additionalManaCost, phyrexianLifeCount,
                xValue, additionalGenericCost) > 0) {
            payments++;
        }
        if (paysManaCost && paysLifeEqualToManaValueInsteadOfManaCost(gameData, player.getId(), card,
                additionalGenericCost)) {
            payments++;
        }
        return payments;
    }

    /**
     * Whether the mana payment of a cast from hand pays a permanent's or a "next spell" permission's "pay life equal
     * to its mana value rather than pay its mana cost" ({@link #computeSpellManaPaymentInternal}): the cast names it
     * and the pool can pay {@code additionalGenericCost} with it. Leaving out cost reductions the payment applies later
     * only makes it look less payable, so a Lich's Duel Mastery question this predicts may go unused, never unasked.
     */
    private boolean paysLifeEqualToManaValueInsteadOfManaCost(GameData gameData, UUID playerId, Card card,
                                                              int additionalGenericCost) {
        ManaPool pool = gameData.playerManaPools.get(playerId);
        if (pool == null || gameData.manaValueOf(card) <= 0) {
            return false;
        }
        CastingCostService.AlternativeCostSelection alternative = castingCostService
                .namedAlternativeCostSelection(gameData, playerId, card, pool, additionalGenericCost,
                        paymentZone(gameData, playerId));
        return alternative != null && alternative.nonManaCost() instanceof AlternativeSpellCost nonManaCost
                && nonManaCost.kind() == AlternativeSpellCost.Kind.PAY_LIFE_EQUAL_TO_SPELL_MANA_VALUE;
    }

    /**
     * The life the Phyrexian symbols of {@code manaCost} (with black mana payable with life, K'rrik) would be paid
     * with now: twice {@code phyrexianLifeCount} when the player chose it, or what the automatic payment
     * ({@link ManaCost#payPhyrexianManaAuto}) takes from life on a copy of the pool, which keeps the mana the rest of
     * the cost and {@code additionalGenericCost} need. Leaving out cost reductions the payment applies later only
     * makes this pay more with life, so a Lich's Duel Mastery question it predicts may go unused, never unasked.
     */
    private int phyrexianLifePayment(GameData gameData, UUID playerId, ManaPaidFor paidFor, String manaCost,
                                     Integer phyrexianLifeCount, int xValue, int additionalGenericCost) {
        return manaCost == null ? 0 : phyrexianLifePayment(gameData, playerId, paidFor, new ManaCost(manaCost),
                phyrexianLifeCount, xValue, additionalGenericCost);
    }

    private int phyrexianLifePayment(GameData gameData, UUID playerId, ManaPaidFor paidFor, ManaCost manaCost,
                                     Integer phyrexianLifeCount, int xValue, int additionalGenericCost) {
        ManaCost cost = manaCost;
        if (gameQueryService.canPayBlackManaWithLife(gameData, playerId)) {
            cost = cost.withBlackManaAsPhyrexian();
        }
        if (!cost.hasPhyrexianMana()) {
            return 0;
        }
        if (phyrexianLifeCount != null) {
            return 2 * Math.max(0, Math.min(phyrexianLifeCount, cost.getPhyrexianManaCount()));
        }
        ManaPool pool = gameData.playerManaPools.get(playerId);
        if (pool == null) {
            return 2 * cost.getPhyrexianManaCount();
        }
        int restDemand = Math.max(0, (cost.hasX() ? xValue : 0) + additionalGenericCost);
        return cost.payPhyrexianManaAuto(new ManaPool(pool), paymentContext(gameData, playerId, paidFor), restDemand);
    }

    /**
     * CR 616.1 and CR 702.37e: once the costs of turning a face-down permanent face up are validated and before any
     * is paid, asks the death replacement questions of the permanents its morph cost sacrifices. When one is asked,
     * the caller stops and turns it face up again once every answer is in; the sacrifices then consume the answers.
     *
     * @return whether a question was asked
     */
    public boolean askMorphSacrificeCostFirst(GameData gameData, Player player, List<UUID> sacrificeIds) {
        return askCostSacrificesFirst(gameData, player, new java.util.LinkedHashSet<>(sacrificeIds));
    }

    /**
     * CR 616.1 and CR 702.37e: once the costs of turning a face-down permanent face up are validated and before any
     * is paid (or revealed), asks the death replacement questions of the Lich's Duel Masteries its life payments would
     * sacrifice instead (paying life is losing it, CR 119.4): a morph cost's life ({@code lifeCost}) and the Phyrexian
     * symbols of {@code faceUpManaCost} paid with life ({@link #phyrexianLifePayment}). When one is asked, the caller
     * stops and turns it face up again once every answer is in; the life payments' sacrifices then consume the
     * answers.
     *
     * @return whether a question was asked
     */
    public boolean askTurnFaceUpLifeCostsFirst(GameData gameData, Player player, LifeCastingCost lifeCost,
                                               String faceUpManaCost, int xValue) {
        int payments = (lifeCost != null && lifeCost.amount() > 0 ? 1 : 0)
                + (faceUpManaCost != null
                        && phyrexianLifePayment(gameData, player.getId(), ManaPaidFor.turnFaceUp(null, null),
                        faceUpManaCost, null, xValue, 0) > 0 ? 1 : 0);
        Set<UUID> asked = withLifePaymentSacrifice(gameData, player, Set.of(), payments);
        return !asked.isEmpty() && askCostSacrificesFirst(gameData, player, asked);
    }

    /**
     * Asks, through {@link DepartureService#askBeforePayment}, the death replacement questions of the permanents
     * {@code player} controls among {@code sacrificeIds}, unless the payment can't be stopped and made again: while
     * something resolves, a resolution is parked or a rerun window is open, except for a cast the cast session makes
     * during a resolution ({@link CastSource#resolution()}), which it makes again once they are answered
     * ({@link CastSessionService#completeResolutionCast}).
     *
     * @return whether a question was asked
     */
    private boolean askCostSacrificesFirst(GameData gameData, Player player, Set<UUID> sacrificeIds) {
        boolean sessionResolutionCast = gameData.castSource != null && gameData.castSource.resolution() != null;
        if (sacrificeIds.isEmpty() || !sessionResolutionCast && (gameData.currentlyResolvingControllerId != null
                || gameData.pendingEffectResolutionEntry != null || gameData.deathReplacementsCanRerunEffect)) {
            return false;
        }
        List<Permanent> battlefield = gameData.playerBattlefields.getOrDefault(player.getId(), List.of());
        List<DepartureIntent> intents = sacrificeIds.stream()
                .filter(id -> battlefield.stream().anyMatch(permanent -> permanent.getId().equals(id)))
                .map(DepartureIntent::sacrifice)
                .toList();
        if (intents.isEmpty()) {
            return false;
        }
        UUID previousCauseControllerId = gameData.currentlyResolvingControllerId;
        try {
            gameData.currentlyResolvingControllerId = player.getId();
            return departureService.askBeforePayment(gameData, DepartureBatch.of(intents));
        } finally {
            gameData.currentlyResolvingControllerId = previousCauseControllerId;
        }
    }

    /**
     * The permanents a validated cast will sacrifice to pay its costs, read from the same request fields its
     * payments read: its additional costs ({@link #payAdditionalCosts}), the kicker's and buyback's sacrifices and a
     * forage kicker's Food named under their own keys ({@link OptionalCostObjects}), creatures sacrificed to reduce
     * its cost, an alternative cost's
     * sacrifices, casualty, a sacrifice tax imposed by a permanent (Drought) and splice sacrifices.
     */
    private Set<UUID> castCostSacrificeIds(GameData gameData, Player player, Card card,
                                           AdditionalSpellCostService.ExtractedCosts extractedCosts,
                                           AdditionalSpellCostService.CostSelection selection,
                                           OptionalCostObjects optionalObjects,
                                           List<UUID> costReductionSacrificeIds, AlternateHandCast alternateCast,
                                           List<UUID> alternateCostSacrificePermanentIds,
                                           List<UUID> casualtyCreatureIds, List<UUID> imposedSacrificePermanentIds,
                                           List<SpliceEffect> spliceCosts, List<UUID> spliceCostPermanentIds) {
        AdditionalSpellCostService.ExtractedCosts chosenCosts =
                additionalSpellCostService.withChosenAlternative(extractedCosts, selection, card);
        Set<UUID> ids = new java.util.LinkedHashSet<>();
        UUID chosenId = selection.sacrificePermanentId();
        List<UUID> chosenIds = selection.sacrificePermanentIds() != null ? selection.sacrificePermanentIds() : List.of();
        if (chosenId != null && (chosenCosts.casualtyCost() != null || chosenCosts.forageCost() != null)) {
            ids.add(chosenId);
        }
        if (chosenId != null && chosenCosts.sacrificePermanentCost() != null) {
            ids.add(chosenId);
        }
        if (chosenCosts.sacrificeAllCost() != null) {
            gameData.playerBattlefields.getOrDefault(player.getId(), List.of()).stream()
                    .filter(permanent -> predicateEvaluationService.matchesPermanentPredicate(
                            gameData, permanent, chosenCosts.sacrificeAllCost().filter()))
                    .forEach(permanent -> ids.add(permanent.getId()));
        }
        if (chosenCosts.sacrificeMultiplePermanentsCost() != null || chosenCosts.sacrificeAnyNumberCost() != null
                || chosenCosts.sacrificeFractionRoundedUpCost() != null
                || chosenCosts.escalateCost() != null && chosenCosts.escalateCost().sacrifices()
                        && additionalSpellCostService.escalatePayments(
                                card, chosenCosts.escalateCost(), selection.escalateModeCount()) > 0) {
            ids.addAll(chosenIds);
        }
        ids.addAll(optionalObjects.sacrificedPermanents());
        ids.addAll(costReductionSacrificeIds);
        if (alternateCast != null && alternateCast.getCost(SacrificePermanentsCost.class).isPresent()
                && alternateCostSacrificePermanentIds != null) {
            ids.addAll(alternateCostSacrificePermanentIds);
        }
        if (casualtyCreatureIds != null) {
            ids.addAll(casualtyCreatureIds);
        }
        if (imposedSacrificePermanentIds != null && !imposedSacrificePermanentIds.isEmpty()
                && !castingCostService.getImposedSacrificeRequirementForSpell(gameData, card).isEmpty()) {
            ids.addAll(imposedSacrificePermanentIds);
        }
        int permanentIndex = 0;
        for (SpliceEffect splice : spliceCosts) {
            for (CastingCost cost : splice.costs()) {
                int count = cost instanceof SacrificePermanentsCost sacrificeCost ? sacrificeCost.count()
                        : cost instanceof TapUntappedPermanentsCost tapCost ? tapCost.count() : 0;
                for (int i = 0; i < count && permanentIndex < spliceCostPermanentIds.size(); i++) {
                    UUID id = spliceCostPermanentIds.get(permanentIndex++);
                    if (cost instanceof SacrificePermanentsCost) {
                        ids.add(id);
                    }
                }
            }
        }
        ids.remove(null);
        return ids;
    }

    /**
     * Adds the permanents {@code costs} sacrifice, taken in order from {@code selected} the way their payment takes
     * them: each sacrifice cost takes its count, and a cost exiling a permanent takes one.
     */
    private static void addCastingCostSacrificeIds(Set<UUID> ids, List<CastingCost> costs, List<UUID> selected) {
        int index = 0;
        for (CastingCost cost : costs) {
            if (cost instanceof SacrificePermanentsCost sacrificeCost) {
                for (int i = 0; i < sacrificeCost.count() && index < selected.size(); i++) {
                    ids.add(selected.get(index++));
                }
            } else if (cost instanceof ExilePermanentCastingCost) {
                index++;
            }
        }
    }

    /**
     * The caster sacrifices {@code permanents} together to pay a cost of {@code sourceCard}, the spell being cast
     * ({@link PermanentSacrificePaymentSupport#sacrifice}); a death replacement answered before the payment
     * ({@link #askCastCostSacrificesFirst}) is applied as they leave.
     */
    private PaidCost sacrificeForSpellCost(GameData gameData, Player player, Card sourceCard,
                                           List<Permanent> permanents) {
        return permanentSacrificePaymentSupport.sacrifice(CostContext.spellCast(gameData, player, sourceCard),
                permanents.stream().filter(Objects::nonNull).toList());
    }

    /** {@link #sacrificeForSpellCost} of the permanents {@code permanentIds} names, those still on the battlefield. */
    private PaidCost sacrificeIdsForSpellCost(GameData gameData, Player player, Card sourceCard,
                                              List<UUID> permanentIds) {
        return sacrificeForSpellCost(gameData, player, sourceCard, permanentIds.stream()
                .map(id -> gameQueryService.findPermanentById(gameData, id))
                .toList());
    }

    /**
     * Pays a cost that sacrifices the permanents {@code sacrificePermanentIds} names: each is checked as the spell's
     * cost requires ({@code typeDescription}, {@code typeCheck}), then they are all sacrificed together, as one event
     * (CR 603.10a).
     */
    private PaidCost sacrificeChosenForSpell(GameData gameData, Player player, Card sourceCard,
                                             List<UUID> sacrificePermanentIds, String typeDescription,
                                             Predicate<Permanent> typeCheck) {
        List<Permanent> toSacrifice = new ArrayList<>();
        for (UUID id : sacrificePermanentIds) {
            toSacrifice.add(additionalSpellCostService.validateSingleSacrificeCost(gameData, player, sourceCard,
                    id, typeDescription, typeCheck));
        }
        return sacrificeForSpellCost(gameData, player, sourceCard, toSacrifice);
    }

    private void payDiscardHandCost(GameData gameData, Player player, Card sourceCard) {
        DiscardHandCost cost = new DiscardHandCost();
        costHandlerRegistry.handlerFor(cost).pay(CostContext.spellCast(gameData, player, sourceCard), cost, 0,
                CostObjects.NONE);
    }

    /** Pays a forage (CR 701.61a): the Food the selection names, else the three graveyard cards it names. */
    private void payForageCost(GameData gameData, Player player, Card card, ForageCost cost,
                               AdditionalSpellCostService.CostSelection selection) {
        if (cost == null) {
            return;
        }
        CostContext context = CostContext.spellCast(gameData, player, card);
        CostObjects objects = additionalSpellCostService.forageObjects(gameData, player, selection, -1);
        costHandlerRegistry.handlerFor(cost).validate(context, cost, 0, objects);
        costHandlerRegistry.handlerFor(cost).pay(context, cost, 0, objects);
    }

    private static SacrificeCreaturesForCostReductionEffect sacrificeCreaturesForCostReductionEffect(
            Card reductionFace) {
        return reductionFace.getStaticEffects().stream()
                .filter(SacrificeCreaturesForCostReductionEffect.class::isInstance)
                .map(SacrificeCreaturesForCostReductionEffect.class::cast)
                .findFirst().orElseThrow();
    }

    /** The permanents chosen to reduce {@code reductionFace}'s cost, each checked to be one it may sacrifice. */
    private List<Permanent> validateSacrificeCreaturesForCostReduction(GameData gameData, Player player,
                                                                       Card reductionFace, List<UUID> sacrificeIds) {
        SacrificeCreaturesForCostReductionEffect effect = sacrificeCreaturesForCostReductionEffect(reductionFace);
        UUID playerId = player.getId();
        List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
        List<Permanent> toSacrificeAll = new ArrayList<>();

        for (UUID sacId : sacrificeIds) {
            Permanent toSacrifice = battlefield.stream()
                    .filter(p -> p.getId().equals(sacId))
                    .findFirst().orElse(null);
            if (toSacrifice == null) {
                throw new IllegalStateException("Sacrifice target not found on battlefield");
            }
            UUID controllerId = gameQueryService.findPermanentController(gameData, sacId);
            if (!playerId.equals(controllerId)) {
                throw new IllegalStateException("Can only sacrifice permanents you control");
            }
            if (!predicateEvaluationService.matchesPermanentPredicate(gameData, toSacrifice, effect.filter())) {
                throw new IllegalStateException("Permanent is not eligible to reduce this spell's cost");
            }
            toSacrificeAll.add(toSacrifice);
        }
        return toSacrificeAll;
    }

    /**
     * The generic mana removing a counter from each of {@code permanentIds} takes off the spell's cost, once they are
     * checked against {@code effect}; {@link #payRemoveCountersForCostReduction} removes them.
     */
    private int removeCountersForCostReduction(
            GameData gameData, Player player, Card card,
            RemoveCountersForCostReductionEffect effect, List<UUID> permanentIds) {
        List<UUID> selectedPermanentIds = permanentIds == null ? List.of() : permanentIds;
        additionalSpellCostService.validateRemoveCountersForCostReduction(
                gameData, player, card, effect, selectedPermanentIds);
        return selectedPermanentIds.size() * effect.reductionPerCounter();
    }

    /** Removes the counters {@link #removeCountersForCostReduction} priced, one from each of {@code permanentIds}. */
    private void payRemoveCountersForCostReduction(
            GameData gameData, Player player, Card card,
            RemoveCountersForCostReductionEffect effect, List<UUID> permanentIds) {
        counterPaymentSupport.removeNamed(CostContext.spellCast(gameData, player, card),
                permanentIds == null ? List.of() : permanentIds,
                List.of(), CounterPaymentSupport.castingCostKinds(effect.counterType()));
    }

    private int payExileXCardsFromGraveyardCost(GameData gameData, Player player, Card card,
                                                 ExileCardsFromGraveyardCost cost, List<Integer> selectedIndices, int resolvedXValue) {
        if (cost == null) return resolvedXValue;
        // A cast naming no card for the cost exiles none (X = 0)
        List<Integer> indices = selectedIndices == null ? List.of() : selectedIndices;
        additionalSpellCostService.validateExileXCardsFromGraveyardCost(gameData, player, card, cost, indices);
        return payGraveyardCardCost(gameData, player, card, cost, indices.size(), indices).xValue();
    }

    private void payCollectEvidenceCost(GameData gameData, Player player, Card card,
                                         CollectEvidenceCost cost,
                                         List<Integer> exileGraveyardCardIndices) {
        payCollectEvidenceCost(gameData, player, card, cost, exileGraveyardCardIndices, null);
    }

    private void payCollectEvidenceCost(GameData gameData, Player player, Card card,
                                         CollectEvidenceCost cost,
                                         List<Integer> exileGraveyardCardIndices,
                                         Integer collectEvidenceMinimumManaValue) {
        if (cost == null || exileGraveyardCardIndices == null || exileGraveyardCardIndices.isEmpty()) {
            return;
        }
        int minimumManaValue = cost.usesTargetManaValue()
                ? requireResolvedCollectEvidenceMinimum(collectEvidenceMinimumManaValue, card)
                : cost.minimumManaValue();
        additionalSpellCostService.validateCollectEvidenceCost(
                gameData, player, card, cost, exileGraveyardCardIndices, minimumManaValue);
        payGraveyardCardCost(gameData, player, card, cost, minimumManaValue, exileGraveyardCardIndices);
    }

    private int requireResolvedCollectEvidenceMinimum(Integer resolvedMinimum, Card card) {
        if (resolvedMinimum == null) {
            throw new IllegalStateException("Target-based evidence threshold was not resolved for " + card.getName());
        }
        return resolvedMinimum;
    }

    private PaidCost payExileNCardsFromGraveyardCost(GameData gameData, Player player, Card card,
                                                     ExileCardsFromGraveyardCost cost,
                                                     List<Integer> exileGraveyardCardIndices) {
        if (cost == null) return PaidCost.NOTHING;
        additionalSpellCostService.validateExileNCardsFromGraveyardCost(gameData, player, card, cost, exileGraveyardCardIndices, -1);
        return payGraveyardCardCost(gameData, player, card, cost, 0, exileGraveyardCardIndices);
    }

    private void payRepeatableGraveyardExileCost(
            GameData gameData, Player player, Card card, RepeatableAdditionalManaCost repeatableCost,
            List<String> repeatedAdditionalCosts, List<Integer> exileGraveyardCardIndices) {
        if (repeatableCost == null || repeatableCost.repeatedGraveyardCardCount() == 0
                || repeatedAdditionalCosts == null || repeatedAdditionalCosts.isEmpty()) {
            return;
        }
        ExileCardsFromGraveyardCost expandedCost = new ExileCardsFromGraveyardCost(
                Math.multiplyExact(repeatableCost.repeatedGraveyardCardCount(), repeatedAdditionalCosts.size()), null);
        payExileNCardsFromGraveyardCost(gameData, player, card, expandedCost, exileGraveyardCardIndices);
    }

    private void payRepeatableHandDiscardCost(
            GameData gameData, Player player, Card card, RepeatableAdditionalManaCost repeatableCost,
            List<String> repeatedAdditionalCosts, List<Integer> discardHandCardIndices, int spellCardIndex) {
        if (repeatableCost == null || repeatableCost.repeatedHandCardCount() == 0) {
            return;
        }
        int paymentCount = repeatedAdditionalCosts == null ? 0 : repeatedAdditionalCosts.size();
        int discardCount = Math.multiplyExact(repeatableCost.repeatedHandCardCount(), paymentCount);
        if (discardCount == 0) {
            return;
        }
        payDiscardCardsCost(gameData, player, card, new DiscardCardTypeCost(null, null, discardCount),
                discardHandCardIndices, spellCardIndex);
    }

    private List<Integer> validateEscapeExileCost(GameData gameData, Player player, Card card,
                                                   List<Card> sourceGraveyard, int sourceGraveyardIndex,
                                                   int escapeExileCount, ExileCardsFromGraveyardCost additionalCost,
                                                   List<Integer> exileGraveyardCardIndices) {
        List<Integer> indices = exileGraveyardCardIndices == null ? List.of() : exileGraveyardCardIndices;
        int additionalCostCount = additionalCost == null ? 0 : additionalCost.count();
        int requiredCount = escapeExileCount + additionalCostCount;
        if (indices.size() != requiredCount) {
            throw new IllegalStateException("Must choose exactly " + requiredCount
                    + " graveyard cards to pay the escape cost for " + card.getName());
        }
        if (indices.stream().distinct().count() != indices.size()) {
            throw new IllegalStateException("Duplicate graveyard card indices");
        }

        List<Card> graveyard = gameData.playerGraveyards.get(player.getId());
        if (graveyard == null) {
            throw new IllegalStateException("Your graveyard is unavailable");
        }
        int excludedGraveyardIndex = sourceGraveyard == graveyard ? sourceGraveyardIndex : -1;
        int effectiveSize = graveyard.size() - (excludedGraveyardIndex >= 0 ? 1 : 0);
        if (effectiveSize < requiredCount) {
            throw new IllegalStateException("Not enough other cards in graveyard to pay the escape cost");
        }

        int matchingAdditionalCostCards = 0;
        for (int index : indices) {
            if (index < 0 || index >= effectiveSize) {
                throw new IllegalStateException("Invalid graveyard card chosen for the escape cost of "
                        + card.getName());
            }
            int actualIndex = excludedGraveyardIndex >= 0 && index >= excludedGraveyardIndex
                    ? index + 1 : index;
            Card selected = graveyard.get(actualIndex);
            if (selected.getId().equals(card.getId())) {
                throw new IllegalStateException("A spell cannot exile itself for its escape cost");
            }
            if (additionalCost != null
                    && (additionalCost.requiredType() == null || selected.hasType(additionalCost.requiredType()))
                    && (additionalCost.predicate() == null
                    || predicateEvaluationService.matchesCardPredicate(selected, additionalCost.predicate(), null, gameData))) {
                matchingAdditionalCostCards++;
            }
        }
        if (matchingAdditionalCostCards < additionalCostCount) {
            throw new IllegalStateException("The selected cards do not satisfy the additional graveyard cost of "
                    + card.getName());
        }
        return List.copyOf(indices);
    }

    private void validateFlashbackGraveyardExileCost(GameData gameData, Player player, Card card,
                                                      List<Card> sourceGraveyard, int sourceGraveyardIndex,
                                                      Optional<FlashbackCast> flashbackOpt, int xValue,
                                                      List<Integer> exileGraveyardCardIndices) {
        var cost = flashbackOpt.flatMap(flashback ->
                flashback.getCost(ExileXCardsFromGraveyardCastingCost.class)).orElse(null);
        if (cost == null) return;

        List<Integer> indices = exileGraveyardCardIndices == null ? List.of() : exileGraveyardCardIndices;
        if (xValue < 0) {
            throw new IllegalStateException("X must not be negative");
        }
        if (indices.size() != xValue) {
            throw new IllegalStateException("Must exile exactly " + xValue + " cards from your graveyard to cast "
                    + card.getName() + " with flashback");
        }
        if (indices.stream().distinct().count() != indices.size()) {
            throw new IllegalStateException("Duplicate cards chosen for the flashback cost of " + card.getName());
        }

        UUID playerId = player.getId();
        List<Card> graveyard = gameData.playerGraveyards.get(playerId);
        if (graveyard == null) {
            throw new IllegalStateException("Your graveyard is unavailable");
        }
        boolean sourceIsCasterGraveyard = sourceGraveyard == graveyard;
        for (int index : indices) {
            if (index < 0 || index >= graveyard.size()) {
                throw new IllegalStateException("Invalid graveyard card chosen for the flashback cost of "
                        + card.getName());
            }
            if ((sourceIsCasterGraveyard && index == sourceGraveyardIndex)
                    || graveyard.get(index).getId().equals(card.getId())) {
                throw new IllegalStateException("A spell cannot exile itself for its flashback cost");
            }
            Card selected = graveyard.get(index);
            if (cost.predicate() != null
                    && !predicateEvaluationService.matchesCardPredicate(selected, cost.predicate(), selected.getId(), gameData)) {
                String label = cost.label() == null ? "a matching" : "a " + cost.label();
                throw new IllegalStateException("Each card exiled for the flashback cost must be " + label);
            }
        }
    }

    /**
     * Checks the permanents {@code tapPermanentIds} that {@code flashback}'s "tap N untapped permanents" cost taps:
     * exactly N untapped permanents {@code playerId} controls that match its filter, each named once; none when it has
     * no such cost.
     *
     * @return the permanents it taps
     */
    private List<Permanent> validateFlashbackTapCost(GameData gameData, UUID playerId, FlashbackCast flashback,
                                                     List<UUID> tapPermanentIds) {
        TapUntappedPermanentsCost tapCost = flashback.getCost(TapUntappedPermanentsCost.class).orElse(null);
        if (tapCost == null) {
            return List.of();
        }
        if (tapPermanentIds.size() != tapCost.count()) {
            throw new IllegalStateException("Must tap exactly " + tapCost.count() + " permanents");
        }
        Set<UUID> selectedIds = new HashSet<>();
        List<Permanent> permanentsToTap = new ArrayList<>();
        List<Permanent> battlefield = gameData.playerBattlefields.getOrDefault(playerId, List.of());
        for (UUID tapId : tapPermanentIds) {
            Permanent toTap = battlefield.stream()
                    .filter(permanent -> permanent.getId().equals(tapId))
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException("Tap target not found on your battlefield"));
            if (toTap.isTapped() || !selectedIds.add(tapId)) {
                throw new IllegalStateException("Permanent is already tapped or selected to be tapped");
            }
            if (!predicateEvaluationService.matchesPermanentPredicate(toTap, tapCost.filter(),
                    FilterContext.of(gameData).withSourceControllerId(playerId))) {
                throw new IllegalStateException("Tap target does not match the required filter");
            }
            permanentsToTap.add(toTap);
        }
        return permanentsToTap;
    }

    private void validateFlashbackPermanentSacrificeCosts(
            GameData gameData, Player player, Optional<FlashbackCast> flashbackOpt,
            int xValue, UUID sacrificePermanentId, List<UUID> additionalCostSacrificePermanentIds) {
        if (flashbackOpt.isEmpty()) {
            return;
        }
        List<SacrificePermanentsCost> sacrificeCosts = flashbackOpt.get().getCosts(SacrificePermanentsCost.class);
        List<SacrificeXPermanentsCastingCost> xSacrificeCosts =
                flashbackOpt.get().getCosts(SacrificeXPermanentsCastingCost.class);
        if (sacrificeCosts.isEmpty() && xSacrificeCosts.isEmpty()) {
            return;
        }
        if (xValue < 0) {
            throw new IllegalStateException("X must not be negative");
        }

        List<UUID> selectedIds = new ArrayList<>();
        if (sacrificePermanentId != null) {
            selectedIds.add(sacrificePermanentId);
        }
        if (additionalCostSacrificePermanentIds != null) {
            selectedIds.addAll(additionalCostSacrificePermanentIds);
        }
        int requiredCount = sacrificeCosts.stream().mapToInt(SacrificePermanentsCost::count).sum()
                + xSacrificeCosts.size() * xValue;
        if (selectedIds.size() != requiredCount) {
            throw new IllegalStateException("Must sacrifice exactly " + requiredCount
                    + " permanents for the flashback cost");
        }
        if (new HashSet<>(selectedIds).size() != selectedIds.size()) {
            throw new IllegalStateException("Duplicate permanents cannot be sacrificed");
        }

        int selectedIndex = 0;
        UUID playerId = player.getId();
        for (CastingCost castingCost : flashbackOpt.get().costs()) {
            int count;
            PermanentPredicate filter;
            if (castingCost instanceof SacrificePermanentsCost sacrificeCost) {
                count = sacrificeCost.count();
                filter = sacrificeCost.filter();
            } else if (castingCost instanceof SacrificeXPermanentsCastingCost xSacrificeCost) {
                count = xValue;
                filter = xSacrificeCost.filter();
            } else {
                continue;
            }
            for (int i = 0; i < count; i++) {
                UUID permanentId = selectedIds.get(selectedIndex++);
                Permanent permanent = gameQueryService.findPermanentById(gameData, permanentId);
                if (permanent == null || !playerId.equals(gameQueryService.findPermanentController(gameData, permanentId))) {
                    throw new IllegalStateException("Sacrifice target is not on your battlefield");
                }
                if (!gameQueryService.canChooseToSacrificeForCosts(gameData, permanent)) {
                    throw new IllegalStateException("Players can't sacrifice this permanent to cast from the graveyard");
                }
                if (!predicateEvaluationService.matchesPermanentPredicate(permanent,
                        filter, FilterContext.of(gameData).withSourceControllerId(playerId))) {
                    throw new IllegalStateException("Sacrifice target does not match the required filter");
                }
            }
        }
    }

    private void payFlashbackPermanentSacrificeCosts(
            GameData gameData, Player player, Card card, FlashbackCast flashback,
            int xValue, List<UUID> sacrificePermanentIds) {
        int selectedIndex = 0;
        List<UUID> toSacrifice = new ArrayList<>();
        for (CastingCost castingCost : flashback.costs()) {
            int count;
            if (castingCost instanceof SacrificePermanentsCost sacrificeCost) {
                count = sacrificeCost.count();
            } else if (castingCost instanceof SacrificeXPermanentsCastingCost) {
                count = xValue;
            } else {
                continue;
            }
            for (int i = 0; i < count; i++) {
                toSacrifice.add(sacrificePermanentIds.get(selectedIndex++));
            }
        }
        sacrificeIdsForSpellCost(gameData, player, card, toSacrifice);
    }

    private void payFlashbackGraveyardExileCost(GameData gameData, Player player, Card card,
                                                 List<Card> sourceGraveyard, int sourceGraveyardIndex,
                                                 Optional<FlashbackCast> flashbackOpt, int xValue,
                                                 List<Integer> exileGraveyardCardIndices) {
        var cost = flashbackOpt.flatMap(flashback ->
                flashback.getCost(ExileXCardsFromGraveyardCastingCost.class)).orElse(null);
        if (cost == null || xValue == 0) return;

        validateFlashbackGraveyardExileCost(gameData, player, card, sourceGraveyard, sourceGraveyardIndex,
                flashbackOpt, xValue, exileGraveyardCardIndices);
        // The flashback cost's cards are named against the graveyard the spell is cast from, without the spell.
        List<Card> cards = additionalSpellCostService.graveyardCardsAt(gameData, player, exileGraveyardCardIndices,
                -1);
        graveyardCardPaymentSupport.exile(CostContext.spellCast(gameData, player, card), cards,
                line -> line.text(" for the flashback cost of ").card(card).text("."));
    }

    private List<UUID> payDelveCost(GameData gameData, Player player, Card card, DelveCost cost,
                               List<Integer> exileGraveyardCardIndices) {
        return payDelveCost(gameData, player, card, cost, exileGraveyardCardIndices, -1);
    }

    private List<UUID> payDelveCost(GameData gameData, Player player, Card card, DelveCost cost,
                               List<Integer> exileGraveyardCardIndices, int excludedGraveyardIndex) {
        if (cost == null) return List.of();
        additionalSpellCostService.validateDelveCost(gameData, player, card, cost, exileGraveyardCardIndices);
        List<Integer> indices = exileGraveyardCardIndices == null ? List.of() : exileGraveyardCardIndices;
        if (indices.isEmpty()) return List.of();
        if (indices.contains(excludedGraveyardIndex)) {
            throw new IllegalStateException("The card being cast cannot be exiled for delve");
        }
        List<Card> exiledCards = graveyardCardPaymentSupport.exileLinkedToSpell(
                CostContext.spellCast(gameData, player, card),
                additionalSpellCostService.graveyardCardsAt(gameData, player, indices, -1),
                line -> line.text(" for delve on ").card(card).text("."));
        return exiledCards.stream().map(Card::getId).toList();
    }

    private List<Card> delvedCardsOf(GameData gameData, List<UUID> delvedCardIds) {
        List<Card> delvedCards = new ArrayList<>();
        for (UUID cardId : delvedCardIds) {
            ExiledCardEntry exiled = gameData.findExiledCard(cardId);
            if (exiled != null) {
                delvedCards.add(exiled.card());
            }
        }
        return delvedCards;
    }

    // --- Play with flashback from graveyard ---

    /**
     * Casts {@code request}'s card from a graveyard (CR 601.2a): the card at its {@code cardIndex} of the caster's
     * graveyard, or the card {@code cardId} in the caster's graveyard or another graveyard a permission lets them
     * cast from, with every cost and choice the request announces (CR 601.2b).
     */
    public void playFlashbackSpell(GameData gameData, Player player, CastRequest request) {
        List<Card> graveyard;
        int graveyardCardIndex;
        if (request.cardId() != null) {
            GraveyardCardLocation location = findGraveyardCardLocation(gameData, player.getId(), request.cardId());
            if (location == null) {
                location = findFlashbackableOtherGraveyardCardLocation(gameData, player.getId(), request.cardId());
            }
            if (location == null) {
                throw new IllegalStateException("Card is not in your graveyard");
            }
            graveyard = location.graveyard();
            graveyardCardIndex = location.index();
        } else {
            graveyard = gameData.playerGraveyards.get(player.getId());
            graveyardCardIndex = request.cardIndex();
        }
        if (graveyard == null || graveyardCardIndex < 0 || graveyardCardIndex >= graveyard.size()) {
            throw new IllegalArgumentException("Invalid graveyard card index");
        }
        Card graveyardCard = graveyard.get(graveyardCardIndex);
        CastRequest graveyardRequest = graveyardAdventureRequest(gameData, player.getId(), graveyardCard, request);
        GraveyardCastPermission permission = graveyardCastPermission(gameData, player.getId(), graveyardCard,
                graveyardRequest);
        castFromGraveyard(gameData, player, resolveGraveyardOwner(gameData, graveyard, graveyardCard.getId()),
                graveyardCard, permission, graveyardRequest);
    }

    private List<UUID> graveyardTargetIds(GameData gameData, UUID primaryTargetId, List<UUID> declaredTargetIds) {
        List<UUID> graveyardTargetIds = new ArrayList<>();
        for (UUID targetId : declaredTargetIds) {
            if (gameQueryService.findCardInGraveyardById(gameData, targetId) != null
                    && !graveyardTargetIds.contains(targetId)) {
                graveyardTargetIds.add(targetId);
            }
        }
        if (primaryTargetId != null
                && gameQueryService.findCardInGraveyardById(gameData, primaryTargetId) != null
                && !graveyardTargetIds.contains(primaryTargetId)) {
            graveyardTargetIds.add(primaryTargetId);
        }
        return graveyardTargetIds;
    }

    /**
     * Plays the land card {@code graveyardCardId} from a graveyard, a special action rather than a cast (CR 116.2a,
     * 305.1), as the face X = {@code xValue} selects (a modal double-faced card's land back face at 1, CR 712.9),
     * when a permission lets {@code player} play that face from there now.
     */
    public void playGraveyardLand(GameData gameData, Player player, UUID graveyardCardId, Integer xValue) {
        if (gameData.status != GameStatus.RUNNING) {
            throw new IllegalStateException("Game is not running");
        }
        UUID playerId = player.getId();
        UUID graveyardOwnerId = gameQueryService.findGraveyardOwnerById(gameData, graveyardCardId);
        List<Card> graveyard = graveyardOwnerId == null
                ? null : gameData.playerGraveyards.get(graveyardOwnerId);
        int cardIndex = -1;
        if (graveyard != null) {
            for (int i = 0; i < graveyard.size(); i++) {
                if (graveyard.get(i).getId().equals(graveyardCardId)) {
                    cardIndex = i;
                    break;
                }
            }
        }
        if (cardIndex < 0) {
            throw new IllegalArgumentException("Invalid graveyard card id");
        }
        Card card = graveyard.get(cardIndex);
        int faceSelection = xValue != null ? xValue : 0;
        Card face = card.createRuntimeCopyWithFace(selectedModalDoubleFacedLandFace(card, faceSelection));
        face.setOwnerId(card.getOwnerId());
        if (!actionAvailabilityService.canPlayGraveyardLand(gameData, playerId, face, graveyardOwnerId)) {
            throw new IllegalStateException("Card is not playable from graveyard");
        }
        playGraveyardLandFromLocation(gameData, player, graveyard, cardIndex, faceSelection);
    }

    private void playGraveyardLandFromLocation(GameData gameData, Player player, List<Card> graveyard,
                                               int cardIndex, int xValue) {
        UUID playerId = player.getId();
        if (graveyard == null || cardIndex < 0 || cardIndex >= graveyard.size()) {
            throw new IllegalArgumentException("Invalid graveyard card index");
        }
        Card graveyardCard = graveyard.get(cardIndex);
        Card landFace = selectedModalDoubleFacedLandFace(graveyardCard, xValue);
        if (!landFace.hasType(CardType.LAND)) {
            throw new IllegalStateException("Only lands can be played from graveyard");
        }
        payLandPlayCost(gameData, playerId, landFace);
        Card permissionFace = graveyardCard.createRuntimeCopyWithFace(landFace);
        permissionFace.setOwnerId(graveyardCard.getOwnerId());
        boolean entersTapped = gameData.graveyardPlayEntersTapped(graveyardCard.getId());
        UUID graveyardOwnerId = resolveGraveyardOwner(gameData, graveyard, graveyardCard.getId());
        Optional<CastingPermissionService.GraveyardLandPermission> graveyardLandPermission =
                castingPermissionService.findGraveyardLandPermission(gameData, playerId, permissionFace);
        graveyardLandPermission.ifPresent(permission ->
                castingPermissionService.markGraveyardLandPermissionUsed(
                        gameData, playerId, permission.sourcePermanentId()));
        permanentRemovalService.removeCardFromGraveyardById(gameData, graveyardCard.getId());
        Permanent permanent = new Permanent(graveyardCard);
        permanent.setCard(landFace);
        permanent.setEnteredFromGraveyardOwnerId(graveyardOwnerId);
        if (graveyardLandPermission.isPresent()
                && graveyardLandPermission.get().permission().exileIfLeavesBattlefield()) {
            gameData.grantAbilityToPermanent(landFace.getName(),
                    graveyardLandPermission.get().sourcePermanentId(), playerId, ExileIfLeavesBattlefieldEffect.ability(),
                    permanent.getId(), com.github.laxika.magicalvibes.model.effect.Duration.PERMANENT);
        }
        if (graveyardLandPermission.isPresent()
                && graveyardLandPermission.get().permission().entryTriggeredAbilityGrant() != null) {
            var grant = graveyardLandPermission.get().permission().entryTriggeredAbilityGrant();
            gameData.grantAbilityToPermanent(landFace.getName(),
                    graveyardLandPermission.get().sourcePermanentId(), playerId, grant.grantedAbility(),
                    permanent.getId(), com.github.laxika.magicalvibes.model.effect.Duration.PERMANENT);
        }
        if (entersTapped) {
            permanent.tap();
        }
        battlefieldEntryService.putLandOntoBattlefield(gameData, playerId, permanent, Zone.GRAVEYARD);

        gameLogService.append(gameData,
                GameLog.playerPlays(player.getUsername(), landFace, " from graveyard."));

        log.info("Game {} - {} plays {} from graveyard", gameData.id, player.getUsername(), landFace.getName());

        // Playing a land puts it onto the battlefield (CR 305.1): it is played even while its entering still asks
        // for a choice, and a land whose entry waits on one is played as that choice completes the entry.
        boolean landEntered = !gameData.interaction.isAwaitingInput()
                || gameData.playerBattlefields.getOrDefault(playerId, List.of()).contains(permanent);
        if (!gameData.interaction.isAwaitingInput()) {
            battlefieldEntryService.processLandETBEffects(gameData, playerId, landFace);
        }
        if (landEntered) {
            ActionEvents.landPlayed(gameData, playerId, landFace, Zone.GRAVEYARD);
        }
        if (!gameData.interaction.isAwaitingInput()) {
            turnProgressionService.resolveAutoPass(gameData);
        }
    }

    private UUID resolveGraveyardOwner(GameData gameData, List<Card> graveyard, UUID cardId) {
        UUID ownerId = gameQueryService.findGraveyardOwnerById(gameData, cardId);
        if (ownerId != null) {
            return ownerId;
        }
        return gameData.playerGraveyards.entrySet().stream()
                .filter(entry -> entry.getValue() == graveyard
                        || entry.getValue() != null && entry.getValue().stream()
                        .anyMatch(card -> card.getId().equals(cardId)))
                .map(Map.Entry::getKey)
                .findFirst()
                .orElse(null);
    }

    // --- Play from exile ---

    public boolean canPlayLandForMadness(GameData gameData, UUID playerId, Card card) {
        return castingPermissionService.canPlayLandForMadness(gameData, playerId, card);
    }

    /** Plays a land discarded with madness, whose alternate timing ignores normal land timing. */
    public boolean playLandFromMadness(GameData gameData, Player player, UUID exileCardId) {
        return playLandFromExileDuringResolution(gameData, player, exileCardId);
    }

    /** Plays an exiled land when a resolving effect permits it, retaining land-play restrictions. */
    public boolean playLandFromExileDuringResolution(GameData gameData, Player player, UUID exileCardId) {
        if (gameData.status != GameStatus.RUNNING) {
            throw new IllegalStateException("Game is not running");
        }
        ExiledCardEntry exiledEntry = gameData.findExiledCard(exileCardId);
        if (exiledEntry == null
                || !castingPermissionService.canPlayLandForMadness(
                gameData, player.getId(), exiledEntry.card())) {
            return false;
        }

        Card card = exiledEntry.card();
        boolean entersTapped = gameData.exilePlayPermission(exileCardId).filter(ExilePlayPermissionEffect::entersTapped).isPresent();
        commitExileCast(gameData, player.getId(), exileCardId,
                false, false, false, false, false, card);
        Card landFace = selectedModalDoubleFacedLandFace(card, 0);

        Permanent permanent = new Permanent(card);
        permanent.setCard(landFace);
        if (entersTapped) {
            permanent.tap();
        }
        permanent.setEnteredFromExile(true);
        gameLogService.append(gameData,
                GameLog.playerPlays(player.getUsername(), landFace,
                        " from exile."));
        log.info("Game {} - {} plays {} from exile for its madness cost",
                gameData.id, player.getUsername(), landFace.getName());
        battlefieldEntryService.putLandOntoBattlefield(gameData, player.getId(), permanent, Zone.EXILE);

        // Playing a land puts it onto the battlefield (CR 305.1): it is played even while its entering still asks
        // for a choice, and a land whose entry waits on one is played as that choice completes the entry.
        boolean landEntered = !gameData.interaction.isAwaitingInput()
                || gameData.playerBattlefields.getOrDefault(player.getId(), List.of()).contains(permanent);
        if (!gameData.interaction.isAwaitingInput()) {
            battlefieldEntryService.processLandETBEffects(gameData, player.getId(), landFace);
        }
        if (landEntered) {
            ActionEvents.landPlayed(gameData, player.getId(), landFace, Zone.EXILE, exiledEntry);
        }
        return true;
    }

    /**
     * Casts the exiled card {@code request.cardId()}, or a card of the caster's outside the game that a permission lets
     * them play this turn, through the hand's cast pipeline ({@link #playCard(GameData, Player, CastRequest)}) from
     * exile ({@link CastSource.Exile}) or from outside the game ({@link CastSource.OutsideGame}), with every cost and
     * choice the request announces (CR 601.2b), as its Adventure (CR 716.3) or a modal double-faced card's back face
     * (X = 1, CR 712.8c). The card stays where it was until the cast is complete, so a cast that stops or fails leaves
     * it there with its permissions (CR 734.1). The cost a cast from exile names nothing else for is the one a
     * permission forces: a flashforward cast's flashforward cost, a waterbend answer's waterbend {X}, a foretold
     * card's foretell cost, life a permission takes rather than the mana cost. A land is played instead, a special
     * action rather than a cast (CR 116.2a, {@link #playLandFromExile}).
     */
    public void playCardFromExile(GameData gameData, Player player, CastRequest request) {
        if (gameData.status != GameStatus.RUNNING) {
            throw new IllegalStateException("Game is not running");
        }
        UUID playerId = player.getId();
        UUID cardId = request.cardId();
        ExiledCardEntry entry = gameData.findExiledCard(cardId);
        Card card = entry != null ? entry.card() : outsideGameCard(gameData, playerId, cardId);
        if (card == null) {
            throw new IllegalStateException(gameData.mayPlayFromOutsideGame(cardId)
                    ? "Card not found outside the game" : "Card not found in exile");
        }
        if (exileCastFace(card, request).hasType(CardType.LAND)) {
            playLandFromExile(gameData, player, card, entry, request.xValue());
            return;
        }
        if (gameData.castSourcePlayerId != null || playerId.equals(gameData.commandCastPlayerId)
                || gameData.foreignHandPlayPlayerId != null) {
            throw new IllegalStateException("Already playing a card from another zone");
        }
        CastSource source = entry != null ? new CastSource.Exile(cardId, gameData.exileCastZone(cardId))
                : new CastSource.OutsideGame(cardId, null);
        String previousAnnouncement = gameData.announcedAlternativeCostId;
        try {
            castFromSource(gameData, playerId, source, () -> {
                if (gameData.announcedAlternativeCostId == null && entry != null) {
                    gameData.announcedAlternativeCostId = forcedExileAlternativeCostId(gameData, playerId, entry,
                            request);
                }
                playCard(gameData, player, exileHandRequest(gameData, playerId, card, request));
            });
        } finally {
            gameData.announcedAlternativeCostId = previousAnnouncement;
        }
    }

    /**
     * Plays {@code physicalCard}, a land card in exile ({@code entry}) or outside the game ({@code entry} null), as a
     * permission to play it from there allows: a special action, not a cast (CR 116.2a, 305.1), taken only when a
     * land may be played (CR 305.2), with the face {@code modeEncoding} selects (its land back face with X = 1,
     * CR 712.9). The card leaves exile (it becomes a new object, CR 400.7) or the sideboard, the permission it used is
     * used up, and it enters the battlefield, tapped when the permission says so.
     */
    private void playLandFromExile(GameData gameData, Player player, Card physicalCard, ExiledCardEntry entry,
                                   int modeEncoding) {
        UUID playerId = player.getId();
        UUID cardId = physicalCard.getId();
        boolean fromOutsideGame = entry == null;
        Card landCharacteristics = modeEncoding == 1 && !gameData.foretoldCardIds.contains(cardId)
                && CastingPermissionService.modalBackLandCharacteristics(physicalCard) != null
                ? CastingPermissionService.modalBackLandCharacteristics(physicalCard) : physicalCard;
        landPlayLegality.check(gameData, new CastCandidate(playerId, landCharacteristics,
                fromOutsideGame ? Zone.OUTSIDE_GAME : Zone.EXILE));
        boolean directPermission = !fromOutsideGame && castingPermissionService.exilePlayPermissionAdmits(
                gameData, playerId, cardId, landCharacteristics, false);
        boolean collectionCounterPermission = !fromOutsideGame
                && castingPermissionService.hasCollectionCounterPermission(gameData, playerId, cardId);
        boolean sourceFreeCast = !fromOutsideGame
                && castingPermissionService.hasFreeCastFromExiledWithSource(gameData, playerId, cardId);
        payLandPlayCost(gameData, playerId, landCharacteristics);
        Zone sourceZone = fromOutsideGame ? Zone.OUTSIDE_GAME : gameData.exileCastZone(cardId);
        boolean copy = !fromOutsideGame && gameData.discordCopySourcePermanents.containsKey(cardId);
        boolean entersTapped = !fromOutsideGame && gameData.exilePlayPermission(cardId)
                .filter(ExilePlayPermissionEffect::entersTapped).isPresent();
        commitExileCast(gameData, playerId, cardId, sourceFreeCast, collectionCounterPermission, copy,
                directPermission, fromOutsideGame, landCharacteristics);
        Card landFace = selectedModalDoubleFacedLandFace(physicalCard, modeEncoding);
        Permanent permanent = new Permanent(physicalCard);
        permanent.setCard(landFace);
        if (entersTapped) {
            permanent.tap();
        }
        permanent.setEnteredFromExile(!fromOutsideGame);
        gameLogService.append(gameData, GameLog.playerPlays(player.getUsername(), landFace,
                fromOutsideGame ? " from outside the game." : " from exile."));
        log.info("Game {} - {} plays {} from {}", gameData.id, player.getUsername(), landFace.getName(),
                fromOutsideGame ? "outside the game" : "exile");
        permanent.setEnteredFromZone(sourceZone);
        if (cloneService.prepareCloneReplacementEffect(gameData, playerId, landFace, null, modeEncoding, true)) {
            gameData.cloneOperation.preparedPermanent = permanent;
            return;
        }
        // A sideboard card is outside the game (CR 400.11a): it enters from there, not from exile.
        battlefieldEntryService.putLandOntoBattlefield(gameData, playerId, permanent,
                fromOutsideGame ? Zone.OUTSIDE_GAME : Zone.EXILE);
        // Playing a land puts it onto the battlefield (CR 305.1): it is played even while its entering still asks
        // for a choice, and a land whose entry waits on one is played as that choice completes the entry.
        boolean landEntered = !gameData.interaction.isAwaitingInput()
                || gameData.playerBattlefields.getOrDefault(playerId, List.of()).contains(permanent);
        if (!gameData.interaction.isAwaitingInput()) {
            battlefieldEntryService.processLandETBEffects(gameData, playerId, landFace);
        }
        if (landEntered) {
            ActionEvents.landPlayed(gameData, playerId, landFace, sourceZone, copy ? null : entry);
        }
        if (!gameData.interaction.isAwaitingInput()) {
            turnProgressionService.resolveAutoPass(gameData);
        }
    }

    /**
     * The characteristics {@code card}, in exile, is cast or played with as {@code request} names them: its
     * Adventure's (CR 716.3a), its modal double-faced back face's when X = 1 selects it (CR 712.8c, 712.9) or its own.
     */
    private static Card exileCastFace(Card card, CastRequest request) {
        if (request.adventure()) {
            Card adventureFace = CastingPermissionService.adventureSpellCharacteristics(card);
            return adventureFace != null ? adventureFace : card;
        }
        if (request.xValue() == 1) {
            Card backFace = CastingPermissionService.modalBackFaceSpellCharacteristics(card);
            if (backFace == null) {
                backFace = CastingPermissionService.modalBackLandCharacteristics(card);
            }
            if (backFace != null) {
                return backFace;
            }
        }
        return card;
    }

    /**
     * The alternative cost a cast from exile that names none pays because a permission or the request forces it
     * (CR 601.2b, 118.9a): the flashforward cost a flashforward cast names, waterbend {X} when the request answers
     * waterbending and a permission offers it, a foretold card's foretell cost (CR 702.143a), life equal to its mana
     * value a permission takes rather than its mana cost; else none.
     */
    private String forcedExileAlternativeCostId(GameData gameData, UUID playerId, ExiledCardEntry entry,
                                                CastRequest request) {
        UUID cardId = entry.card().getId();
        if (request.flashforwardCast()) {
            return HandAlternativeCost.Source.FLASHFORWARD.id();
        }
        if (paysWaterbend(gameData, playerId, entry.card(), request)
                && castingPermissionService.hasWaterbendCastFromExiledWithSourcePermission(gameData, playerId, cardId)) {
            return HandAlternativeCost.Source.EXILE_WATERBEND.id();
        }
        boolean freeCast = gameData.exilePlayWithoutPayingManaCost(cardId)
                || castingPermissionService.hasFreeCastFromExiledWithSource(gameData, playerId, cardId);
        if (!request.adventure() && !freeCast && foretellCastable(gameData, playerId, entry)) {
            return HandAlternativeCost.Source.FORETELL.id();
        }
        if (!request.adventure() && !freeCast && exileLifePermission(gameData, playerId, cardId)) {
            return HandAlternativeCost.Source.PERMISSION_LIFE.id();
        }
        return null;
    }

    /**
     * {@code request} as the hand's cast pipeline reads it for a cast of the exiled card {@code card}: the card at index
     * 0 of the cast's slot ({@link GameData#castSourceSlot}), the choices its {@link CastCostChoices} name moved onto
     * the fields a hand cast names them with ({@link #sourceHandRequest}), and a waterbend answer that pays a
     * permission's waterbend {X} (whose taps the request keys to that alternative cost's part) no longer read as paying
     * the spell's own optional waterbend.
     */
    private CastRequest exileHandRequest(GameData gameData, UUID playerId, Card card, CastRequest request) {
        boolean permissionWaterbend = paysWaterbend(gameData, playerId, card, request) && castingPermissionService
                .hasWaterbendCastFromExiledWithSourcePermission(gameData, playerId, card.getId());
        CastRequest named = request;
        if (request.targetId() != null && request.targetIds().isEmpty() && card.getMaxTargets() > 1) {
            // A spell with several targets names them in targetIds, where their number is checked against its X.
            named = named.toBuilder().targetId(null).targetIds(List.of(request.targetId())).build();
        }
        if (permissionWaterbend) {
            named = named.toBuilder().waterbendPaid(false).build();
        }
        return sourceHandRequest(named.toBuilder().flashforwardCast(false).build());
    }

    /**
     * The source {@code playerId}'s cast of the card at {@code graveyardCardIndex} of their graveyard, as
     * {@code request} announces it, would be cast from, with the permission it would use ({@link
     * #graveyardCastPermission}); {@code null} when no permission applies, several do and the cast names none, or a
     * cast is already in progress. What the costs of that permission are, and so the keys a cast names objects for
     * them by, follows from it ({@link CastCosts#permissionCosts}).
     */
    public CastSource.Graveyard graveyardCastSource(GameData gameData, UUID playerId, int graveyardCardIndex,
                                                    CastRequest request) {
        List<Card> graveyard = gameData.playerGraveyards.getOrDefault(playerId, List.of());
        if (graveyardCardIndex < 0 || graveyardCardIndex >= graveyard.size()) {
            return null;
        }
        Card card = graveyard.get(graveyardCardIndex);
        try {
            CastRequest graveyardRequest = graveyardAdventureRequest(gameData, playerId, card, request);
            GraveyardCastPermission permission = graveyardCastPermission(gameData, playerId, card, graveyardRequest);
            CastSource.Graveyard source = castingPermissionService.graveyardCastSource(gameData, playerId, playerId,
                    graveyardPermissionFace(gameData, card, graveyardRequest), permission);
            return graveyardCastFace(card, graveyardRequest) != card ? source.asBackFace() : source;
        } catch (IllegalStateException | IllegalArgumentException refused) {
            return null;
        }
    }

    /**
     * {@code request}, a cast of {@code card} from a graveyard, cast as the card's Adventure (CR 716.3) when it says so,
     * when it names the permission that casts only the Adventure ({@link GraveyardCastPermission.Kind#ADVENTURE}), or
     * when it names no permission and a permission lets the Adventure be cast but none lets the card itself be: the
     * Adventure's characteristics alone are checked against the permission (CR 716.3a; Kess, Bösium Strip).
     */
    private CastRequest graveyardAdventureRequest(GameData gameData, UUID playerId, Card card, CastRequest request) {
        Card adventure = CastingPermissionService.adventureSpellCharacteristics(card);
        if (request.adventure() || adventure == null) {
            return request;
        }
        String announcedId = gameData.announcedCastPermissionId;
        boolean adventureCast = announcedId != null
                ? GraveyardCastPermission.Kind.ADVENTURE.id().equals(announcedId)
                : graveyardCastPermissionsFor(gameData, playerId, card, false).isEmpty()
                && !graveyardCastPermissionsFor(gameData, playerId, adventure, true).isEmpty();
        return adventureCast ? request.toBuilder().adventure(true).build() : request;
    }

    /**
     * The characteristics {@code card}, in a graveyard, is cast with as {@code request} names them: its Adventure's
     * (CR 716.3a; {@code null} when it has no instant or sorcery Adventure), its modal double-faced back face's when
     * X = 1 selects it (CR 712.8c), or its own. An aftermath half is cast through the card's flashback, which the card
     * itself has, so its permission is the card's.
     */
    private static Card graveyardCastFace(Card card, CastRequest request) {
        if (request.adventure()) {
            return CastingPermissionService.adventureSpellCharacteristics(card);
        }
        Card backFace = request.xValue() == 1 ? CastingPermissionService.modalBackFaceSpellCharacteristics(card) : null;
        return backFace != null ? backFace : card;
    }

    /**
     * The characteristics the permission to cast {@code card} from a graveyard is judged with: those of the face
     * {@code request} names ({@link #graveyardCastFace}), or, for a card with bestow cast at a single target, those of
     * the Aura spell it is cast bestowed as, which alone are evaluated (CR 702.103d).
     */
    private Card graveyardPermissionFace(GameData gameData, Card card, CastRequest request) {
        Card face = graveyardCastFace(card, request);
        return face == card && request.targetId() != null && request.targetIds().isEmpty()
                && card.getCastingOption(BestowCast.class).isPresent()
                && !gameQueryService.graveyardCardsHaveLostAllAbilities(gameData)
                ? BestowCast.auraSpellCopy(card) : face;
    }

    /**
     * The permissions that let {@code playerId} cast {@code face}, a graveyard card's characteristics, from there: all
     * of them for its Adventure ({@code adventure}), and for any other face those that don't cast only the Adventure.
     */
    private List<GraveyardCastPermission> graveyardCastPermissionsFor(GameData gameData, UUID playerId, Card face,
                                                                      boolean adventure) {
        return castingPermissionService.graveyardCastPermissions(gameData, playerId, face).stream()
                .filter(permission -> adventure || permission.kind() != GraveyardCastPermission.Kind.ADVENTURE)
                .toList();
    }

    /**
     * The graveyard cast permission {@code request}'s cast of {@code card} uses: the one it names
     * ({@link GameData#announcedCastPermissionId}; a permanent type it chooses for a slot names the permanent's
     * "cast a permanent spell of each type" permission, Muldrotha's), else the only one that applies. A cast that names
     * none when several apply is refused before anything is paid, as the player chooses which one they use and only one
     * alternative cost can apply (CR 601.2b, 118.9a). A land isn't cast: it is played ({@link #playGraveyardLand}).
     */
    private GraveyardCastPermission graveyardCastPermission(GameData gameData, UUID playerId, Card card,
                                                            CastRequest request) {
        if (card.hasType(CardType.LAND)) {
            throw new IllegalStateException("Card cannot be cast from graveyard");
        }
        if (gameData.castSourcePlayerId != null) {
            throw new IllegalStateException("Already playing a card from another zone");
        }
        Card face = graveyardPermissionFace(gameData, card, request);
        if (face == null) {
            throw new IllegalStateException("Card does not have a castable Adventure face");
        }
        List<GraveyardCastPermission> permissions = graveyardCastPermissionsFor(gameData, playerId, face,
                request.adventure());
        String namedId = gameData.announcedCastPermissionId;
        if (request.chosenGraveyardType() != null) {
            String slotId = GraveyardCastPermission.Kind.PERMANENT_CAST.id();
            if (namedId != null && !namedId.equals(slotId)) {
                throw new IllegalStateException("A permanent type is chosen only for a cast through a permission "
                        + "to cast a permanent spell of each type");
            }
            namedId = slotId;
        }
        if (namedId != null) {
            String id = namedId;
            if (GraveyardCastPermission.Kind.fromId(id).isEmpty()) {
                throw new IllegalArgumentException("Unknown graveyard cast permission: " + id);
            }
            return permissions.stream().filter(candidate -> candidate.id().equals(id)).findFirst()
                    .orElseThrow(() -> new IllegalStateException(
                            "That permission doesn't let this card be cast from the graveyard"));
        }
        if (permissions.isEmpty()) {
            throw new IllegalStateException(request.adventure()
                    ? "Card does not have permission to be cast as an Adventure"
                    : "Card cannot be cast from graveyard");
        }
        if (permissions.size() > 1) {
            throw new IllegalStateException("Name the permission to cast it from the graveyard with: "
                    + permissions.stream().map(GraveyardCastPermission::id).collect(Collectors.joining(", ")));
        }
        return permissions.getFirst();
    }

    /**
     * The graveyard cast {@code card} has of its own for {@code playerId}: its printed one (escape, mayhem, "you may
     * cast this card from your graveyard"), else the mayhem a permanent of theirs grants it (Green Goblin).
     */
    private Optional<GraveyardCast> ownGraveyardCastOption(GameData gameData, UUID playerId, Card card) {
        return card.getCastingOption(GraveyardCast.class)
                .or(() -> castingPermissionService.findMayhemCastOption(gameData, playerId, card));
    }

    /**
     * The mana cost {@code card}'s own graveyard cast {@code option} has {@code playerId} pay rather than its mana cost
     * (CR 118.9): the option's own (escape, mayhem, a blitz or warp from a graveyard), or for a mayhem a permanent
     * grants the card, the card's mana cost, as that mayhem cost is equal to it (Green Goblin); {@code null} when the
     * option pays the mana cost itself.
     */
    private static String ownGraveyardCastManaCost(GameData gameData, Card card, GraveyardCast option) {
        if (option.alternateManaCost() != null) {
            return option.alternateManaCost();
        }
        return card.getCastingOption(GraveyardCast.class).isEmpty() ? gameData.baseManaCostOf(card) : null;
    }

    /**
     * Whether {@code cost}, a part of a card's flashback cost, is one a cast through the hand's cast pipeline pays: its
     * mana as the alternative cost ({@link HandAlternativeCost.Source#FLASHBACK}), every other part as a cost of the
     * permission ({@link #paySourcePermissionCosts}).
     */
    private static boolean isGraveyardPermissionCost(CastingCost cost) {
        return cost instanceof ManaCastingCost || cost instanceof LifeCastingCost
                || cost instanceof SacrificePermanentsCost || cost instanceof SacrificeXPermanentsCastingCost
                || cost instanceof TapUntappedPermanentsCost || cost instanceof DiscardCardCastingCost
                || cost instanceof DiscardXCardsCastingCost || cost instanceof ExileXCardsFromGraveyardCastingCost
                || cost instanceof RemoveXCountersFromControlledPermanentsCastingCost;
    }

    /**
     * Casts {@code card}, in {@code ownerId}'s graveyard, through the hand's cast pipeline from there ({@link
     * CastSource.Graveyard}) with {@code permission}, as {@code request} announces it: a flashback (CR 702.34a) pays
     * its cost as the alternative cost ({@link HandAlternativeCost.Source#FLASHBACK}, CR 118.9a), jump-start and
     * retrace the spell's mana cost and a discard (CR 702.133a, 702.81a), disturb casts the card transformed for its
     * disturb cost ({@link HandAlternativeCost.Source#DISTURB}, CR 702.146a), the spell being its back face alone (CR
     * 712.8c), the card's own graveyard cast pays its cost ({@link HandAlternativeCost.Source#GRAVEYARD_CAST}, CR
     * 702.138a, 702.187b) or its mana cost and that option's additional costs, harmonize pays its harmonize cost
     * ({@link HandAlternativeCost.Source#HARMONIZE}) and taps up to one creature, whose power reduces the total cost
     * (CR 702.180a), a filtered permission pays the escape, sneak or life it grants or the mana cost, and any other
     * permission pays the mana cost with that permission's riders ({@link
     * CastingPermissionService#graveyardCastSource}). A cast through a permission that pays the mana cost may pay a
     * discard a permanent offers rather than it (Dream Halls, {@link HandAlternativeCost.Source#GRANTED_DISCARD}) when
     * the cast announces that alternative cost, its discarded card keyed to the cost's part, and a card with bestow cast at a single target that way is cast bestowed
     * ({@link HandAlternativeCost.Source#BESTOW}).
     */
    private void castFromGraveyard(GameData gameData, Player player, UUID ownerId, Card card,
                                   GraveyardCastPermission permission, CastRequest request) {
        UUID playerId = player.getId();
        if (playerId.equals(gameData.commandCastPlayerId) || gameData.foreignHandPlayPlayerId != null) {
            throw new IllegalStateException("Already playing a card from another zone");
        }
        String previousAnnouncement = gameData.announcedAlternativeCostId;
        Card face = graveyardCastFace(card, request);
        CastSource.Graveyard source = castingPermissionService.graveyardCastSource(gameData, playerId, ownerId,
                graveyardPermissionFace(gameData, card, request), permission);
        if (face != card) {
            source = source.asBackFace();
        }
        refuseUnpayableGraveyardCast(gameData, playerId, card, permission);
        if ((request.kicked() || request.costChoices().kicked()) && findKickerEffect(gameData, face) == null) {
            // A kicker can be announced only for a spell that has one (CR 601.2b); an Adventure has only its own
            // characteristics (CR 716.3b).
            throw new IllegalStateException(face.getName() + " has no kicker");
        }
        try {
            String permissionCostId = permission.kind() == GraveyardCastPermission.Kind.FILTERED_PERMISSION
                    ? filteredPermissionAlternativeCostId(source.grant())
                    : paysFlashbackCost(permission.kind())
                    ? HandAlternativeCost.Source.FLASHBACK.id()
                    : permission.kind() == GraveyardCastPermission.Kind.DISTURB
                    ? HandAlternativeCost.Source.DISTURB.id()
                    : isHarmonize(permission.kind())
                    ? HandAlternativeCost.Source.HARMONIZE.id()
                    : permission.kind() == GraveyardCastPermission.Kind.GRAVEYARD_CAST
                    && ownGraveyardCastOption(gameData, playerId, card)
                    .map(option -> ownGraveyardCastManaCost(gameData, card, option)).isPresent()
                    ? HandAlternativeCost.Source.GRAVEYARD_CAST.id() : null;
            boolean discardInstead = HandAlternativeCost.Source.GRANTED_DISCARD.id().equals(previousAnnouncement);
            if (discardInstead && (permissionCostId != null || grantsEscape(source))) {
                // Only one alternative cost applies to a spell (CR 118.9a).
                throw new IllegalStateException("The graveyard casting permission requires a different alternative cost");
            }
            // A card with bestow cast at a single target through a permission that pays its mana cost is cast bestowed,
            // as the Aura spell (CR 702.103b).
            boolean bestowed = !discardInstead && permissionCostId == null && !grantsEscape(source)
                    && card.getCastingOption(BestowCast.class).isPresent() && request.targetId() != null
                    && request.targetIds().isEmpty()
                    && permission.kind() != GraveyardCastPermission.Kind.JUMP_START
                    && permission.kind() != GraveyardCastPermission.Kind.RETRACE;
            gameData.announcedAlternativeCostId = discardInstead ? HandAlternativeCost.Source.GRANTED_DISCARD.id()
                    : bestowed ? HandAlternativeCost.Source.BESTOW.id() : permissionCostId;
            CastRequest handRequest = graveyardHandRequest(gameData, playerId, ownerId, card, request);
            castFromSource(gameData, playerId, source,
                    () -> playCard(gameData, player, sourceHandRequest(handRequest)));
        } finally {
            gameData.announcedAlternativeCostId = previousAnnouncement;
        }
    }

    /**
     * Refuses, before anything moves, a cast of {@code card} from a graveyard through {@code permission} that can't be
     * made: a flashback an effect grants, or a harmonize, whose cost is the mana cost of a card
     * that has none (CR 118.6), a flashback cost with a part the cast can't pay, and a disturb with no back face to
     * cast or no mana in its cost (CR 702.146a). A payment for a cost the permission doesn't have is refused with the
     * cast's other keyed payments ({@link CastCosts#validate}).
     */
    private void refuseUnpayableGraveyardCast(GameData gameData, UUID playerId, Card card,
                                              GraveyardCastPermission permission) {
        GraveyardCastPermission.Kind kind = permission.kind();
        Optional<FlashbackCast> flashback = switch (kind) {
            case FLASHBACK -> card.effectiveFlashbackCast();
            case STATIC_FLASHBACK -> castingPermissionService.findGrantedFlashback(gameData, playerId, card);
            case GRANTED_FLASHBACK -> Optional.ofNullable(permission.manaCost()).map(FlashbackCast::new);
            default -> Optional.empty();
        };
        if (paysFlashbackCost(kind) && flashback.isEmpty()
                || kind == GraveyardCastPermission.Kind.GRANTED_HARMONIZE && gameData.baseManaCostOf(card) == null) {
            throw new IllegalStateException("That cost is the mana cost of a card without one, so it can't be paid");
        }
        if (flashback.isPresent()
                && !flashback.get().costs().stream().allMatch(SpellCastingService::isGraveyardPermissionCost)) {
            throw new IllegalStateException("That flashback cost can't be paid");
        }
        if (kind == GraveyardCastPermission.Kind.DISTURB && (card.getBackFaceCard() == null
                || card.getCastingOption(DisturbCast.class)
                .flatMap(disturb -> disturb.getCost(ManaCastingCost.class)).isEmpty())) {
            throw new IllegalStateException("This card can't be cast transformed with disturb");
        }
    }

    /**
     * Whether the grant of the graveyard cast {@code source} casts the card with escape, an alternative cost even when
     * it is the card's mana cost (CR 702.138a): a filtered permission's or an effect's escape for the card.
     */
    private static boolean grantsEscape(CastSource.Graveyard source) {
        return source.grant() instanceof CastSpellsFromGraveyardPermission filtered && filtered.escape()
                || source.grant() instanceof GameData.GraveyardCardCastPermission cardGrant && cardGrant.escape();
    }

    /**
     * The id of the alternative cost a cast through the filtered graveyard permission {@code grant} pays rather than
     * the card's mana cost: the mana of the escape or sneak it grants ({@link HandAlternativeCost.Source#GRAVEYARD_PERMISSION},
     * CR 702.138a, 702.190a) or life equal to the spell's mana value ({@link HandAlternativeCost.Source#PERMISSION_LIFE},
     * Eye of Duskmantle); {@code null} when it pays the mana cost (Underworld Breach's escape among them).
     */
    private static String filteredPermissionAlternativeCostId(CardEffect grant) {
        if (!(grant instanceof CastSpellsFromGraveyardPermission permission)) {
            return null;
        }
        if (permission.alternateManaCost() != null) {
            return HandAlternativeCost.Source.GRAVEYARD_PERMISSION.id();
        }
        return permission.alternateCost() instanceof PayLifeEqualToSpellManaValueCost
                ? HandAlternativeCost.Source.PERMISSION_LIFE.id() : null;
    }

    /** Whether a cast through a graveyard permission of kind {@code kind} pays a flashback cost (CR 702.34a). */
    private static boolean paysFlashbackCost(GraveyardCastPermission.Kind kind) {
        return kind == GraveyardCastPermission.Kind.FLASHBACK || kind == GraveyardCastPermission.Kind.STATIC_FLASHBACK
                || kind == GraveyardCastPermission.Kind.GRANTED_FLASHBACK;
    }

    /**
     * {@code request}, a graveyard cast of {@code card} from {@code ownerId}'s graveyard, with the cards its delve
     * exiles from the caster's own graveyard (its {@link CostKey.Group#ADDITIONAL} part) counted as that graveyard is
     * once the card has left it (CR 601.2a), the card itself not one of them.
     */
    private CastRequest graveyardHandRequest(GameData gameData, UUID playerId, UUID ownerId, Card card,
                                             CastRequest request) {
        List<Card> graveyard = gameData.playerGraveyards.get(ownerId);
        int cardIndex = graveyard == null ? -1 : graveyard.indexOf(card);
        if (!playerId.equals(ownerId) || cardIndex < 0) {
            return request;
        }
        List<CostPayment> payments = request.costPayments();
        for (CastCosts.PayableCost part : castCosts.additionalCosts(gameData, playerId, card)) {
            CostPayment delve = part.cost() instanceof DelveCost ? CostPayment.find(payments, part.key()) : null;
            if (delve == null) {
                continue;
            }
            if (delve.graveyardCardIndices().contains(cardIndex)) {
                throw new IllegalStateException("The card being cast cannot be exiled for delve");
            }
            payments = CostPayment.with(payments, CostPayment.graveyardCards(part.key(), delve.graveyardCardIndices()
                    .stream().map(index -> index > cardIndex ? index - 1 : index).toList()));
        }
        return request.toBuilder().costPayments(payments).build();
    }

    /**
     * Checks, while {@code card} is still in {@code source}'s graveyard, that its caster {@code playerId} may cast it
     * from there through the permission {@code source} names (CR 601.3): spells can be cast from graveyards, this card
     * can, and the permission still lets it be cast, judged for a bestowed cast with the Aura spell's characteristics
     * alone (CR 702.103d).
     */
    private void checkGraveyardCastPermission(GameData gameData, UUID playerId, CastSource.Graveyard source,
                                              Card card) {
        if (!gameQueryService.canPlayerCastSpellsFromZone(gameData, playerId, Zone.GRAVEYARD)) {
            throw new IllegalStateException("Spells can't be cast from graveyards");
        }
        Card face = source.backFace() ? backFaceCastCharacteristics(card)
                : HandAlternativeCost.Source.BESTOW.id().equals(gameData.announcedAlternativeCostId)
                && card.getCastingOption(BestowCast.class).isPresent() ? BestowCast.auraSpellCopy(card) : card;
        if (face == null || !gameQueryService.canCastSpellFromZone(gameData, face, Zone.GRAVEYARD, playerId)) {
            throw new IllegalStateException("Card can't be cast from the graveyard");
        }
        if (castingPermissionService.graveyardCastPermissions(gameData, playerId, face).stream()
                .noneMatch(permission -> permission.id().equals(source.permissionId()))) {
            throw new IllegalStateException("That permission doesn't let this card be cast from the graveyard");
        }
    }

    /**
     * Whether the cast in progress by {@code playerId} casts {@code card}'s aftermath half: it is cast from a graveyard
     * through the card's own flashback, which only that half has (CR 702.127a).
     */
    private static boolean castsAftermathHalf(GameData gameData, UUID playerId, Card card) {
        return gameData.castSourceOf(playerId) instanceof CastSource.Graveyard graveyard
                && GraveyardCastPermission.Kind.FLASHBACK.id().equals(graveyard.permissionId())
                && card.graveyardCastHalf() != card;
    }

    /** The characteristics {@code card} is cast with as its back face: its Adventure's, else its modal back face's. */
    private static Card backFaceCastCharacteristics(Card card) {
        Card adventure = CastingPermissionService.adventureSpellCharacteristics(card);
        return adventure != null ? adventure : CastingPermissionService.modalBackFaceSpellCharacteristics(card);
    }

    /**
     * Runs {@code cast}, a cast through the hand's cast pipeline by {@code playerId}, from {@code source}: the
     * pipeline reads its card from there ({@link GameData#castingSourceCards}). A cast from exile, from outside the game
     * or from the battlefield reads its card through a slot ({@link GameData#castSourceSlot}). An exiled card leaves
     * exile as the cast begins (CR 601.2a, {@link GameData#takeOutExiledCastCard}) and its entry goes back where it was
     * when the cast stops or fails (CR 734.1); a card outside the game or a spellmorph permanent stays where it is until
     * the cast completes, as taking it out has no inverse: a card outside a subgame may come from an ancestor game
     * ({@code OutsideGameCards}), and a permanent leaving the battlefield is a departure. Mana only a spell cast from
     * exile, or only that card, may be spent on is spendable during a cast from exile, what is left of it going back
     * to where it was afterwards.
     */
    private void castFromSource(GameData gameData, UUID playerId, CastSource source, Runnable cast) {
        if (source instanceof CastSource.Graveyard graveyard) {
            gameData.playerGraveyards.getOrDefault(graveyard.ownerId(), List.of()).stream()
                    .filter(candidate -> candidate.getId().equals(graveyard.cardId())).findFirst()
                    .ifPresent(card -> checkGraveyardCastPermission(gameData, playerId, graveyard, card));
        }
        UUID previousPlayerId = gameData.castSourcePlayerId;
        CastSource previousSource = gameData.castSource;
        List<Card> previousSlot = gameData.castSourceSlot;
        ExiledCardEntry previousExiledEntry = gameData.castSourceExiledEntry;
        int previousExiledIndex = gameData.castSourceExiledIndex;
        gameData.castSourceExiledEntry = null;
        gameData.castSourcePlayerId = playerId;
        gameData.castSource = source;
        if (source instanceof CastSource.OutsideGame outside) {
            Card card = outsideGameCard(gameData, outside.sideboardOwner(playerId), outside.cardId());
            gameData.castSourceSlot = new ArrayList<>(card == null ? List.of() : List.of(card));
        } else if (source instanceof CastSource.Battlefield battlefield) {
            Permanent permanent = gameQueryService.findPermanentById(gameData, battlefield.permanentId());
            gameData.castSourceSlot = new ArrayList<>(permanent == null ? List.of() : List.of(permanent.getCard()));
        }
        if (source instanceof CastSource.Graveyard graveyard) {
            List<Card> cards = gameData.playerGraveyards.getOrDefault(graveyard.ownerId(), List.of());
            Card card = cards.stream().filter(candidate -> candidate.getId().equals(graveyard.cardId()))
                    .findFirst().orElse(null);
            gameData.castSourceSlot = new ArrayList<>(card == null ? List.of() : List.of(card));
            if (card != null) {
                // The card leaves its graveyard as the cast begins (CR 601.2a).
                gameData.takeOutGraveyardCastCard(graveyard.ownerId(), card);
            }
        }
        if (source instanceof CastSource.Library library) {
            Card card = libraryCard(gameData, library);
            gameData.castSourceSlot = new ArrayList<>(card == null ? List.of() : List.of(card));
            if (card != null) {
                // The card leaves its library as the cast begins (CR 601.2a).
                gameData.takeOutLibraryCastCard(library.ownerId(), card);
            }
        }
        // A commander is cast from the command zone as its owner's own commander cast is, staying there until the cast
        // is made (CR 903.8).
        UUID previousCommandCastPlayerId = gameData.commandCastPlayerId;
        UUID previousCommandCastCardId = gameData.commandCastCardId;
        if (source instanceof CastSource.Command command) {
            gameData.commandCastPlayerId = playerId;
            gameData.commandCastCardId = command.cardId();
        }
        if (source instanceof CastSource.Revealed revealed) {
            // A revealed card is held outside every zone; the cast reads it from the slot alone.
            gameData.castSourceSlot = new ArrayList<>(List.of(revealed.card()));
        }
        if (source instanceof CastSource.Hand hand) {
            Card card = handCard(gameData, hand.ownerId(), hand.cardId());
            gameData.castSourceSlot = new ArrayList<>(card == null ? List.of() : List.of(card));
            if (card != null) {
                // The card leaves its hand as the cast begins (CR 601.2a).
                gameData.takeOutHandCastCard(hand.ownerId(), card);
            }
        }
        if (source instanceof CastSource.GraveyardResolution graveyard) {
            Card card = graveyardCard(gameData, graveyard.ownerId(), graveyard.cardId());
            gameData.castSourceSlot = new ArrayList<>(card == null ? List.of() : List.of(card));
            if (card != null) {
                // The card leaves its graveyard as the cast begins (CR 601.2a).
                gameData.takeOutGraveyardCastCard(graveyard.ownerId(), card);
            }
        }
        if (source instanceof CastSource.Exile exile) {
            ExiledCardEntry entry = gameData.findExiledCard(exile.cardId());
            gameData.castSourceSlot = new ArrayList<>(entry == null ? List.of() : List.of(entry.card()));
            if (entry != null) {
                // The card leaves exile as the cast begins (CR 601.2a); what it had there stays until the cast
                // completes.
                gameData.takeOutExiledCastCard(entry);
            }
        }
        try {
            cast.run();
        } finally {
            // A cast that stopped or failed puts the same entry or card back where it was (CR 734.1).
            gameData.putBackExiledCastCard();
            gameData.putBackGraveyardCastCard();
            gameData.putBackLibraryCastCard();
            gameData.putBackHandCastCard();
            gameData.castSourceExiledEntry = previousExiledEntry;
            gameData.castSourceExiledIndex = previousExiledIndex;
            gameData.commandCastPlayerId = previousCommandCastPlayerId;
            gameData.commandCastCardId = previousCommandCastCardId;
            gameData.castSourcePlayerId = previousPlayerId;
            gameData.castSource = previousSource;
            gameData.castSourceSlot = previousSlot;
        }
    }

    /**
     * Casts the exiled card, or card outside the game, {@code request} names while something resolves (CR 608.2g), as
     * {@code resolution} lets it be cast, through the hand's cast pipeline from exile ({@link CastSource.Exile}) or from
     * outside the game ({@link CastSource.OutsideGame}). A request that leaves its face open has it announced first,
     * before the card moves (CR 712.8b, {@link CastAnnouncer#announceFace}); the steps it leaves open after that are
     * asked as the pipeline reaches them. A cast that stops before paying anything to ask a question is kept as a
     * {@link GameData.SpellCastReplay}, the paused resolution waiting.
     *
     * @return whether the spell was cast, false when it stopped to ask something first
     * @throws IllegalStateException when it can't be cast
     */
    public boolean castDuringResolution(GameData gameData, Player player, CastRequest request,
                                        CastSource.ResolutionCast resolution) {
        return castDuringResolution(gameData, player, request,
                resolutionSource(gameData, player.getId(), request.cardId(), resolution));
    }

    /**
     * The source a cast of the exiled card, or card outside the game, {@code cardId} made while something resolves is
     * cast from, as {@code resolution} lets it be cast.
     *
     * @throws IllegalStateException when the card is in neither place
     */
    public CastSource resolutionSource(GameData gameData, UUID playerId, UUID cardId,
                                       CastSource.ResolutionCast resolution) {
        if (gameData.findExiledCard(cardId) != null) {
            return new CastSource.Exile(cardId, gameData.exileCastZone(cardId), resolution);
        }
        if (outsideGameCard(gameData, playerId, cardId) != null) {
            return new CastSource.OutsideGame(cardId, resolution);
        }
        throw new IllegalStateException("Card not found in exile");
    }

    /**
     * The card a resolution cast from {@code source} casts: the exiled card, the card outside the game or the card in
     * a library; {@code null} when it isn't there.
     */
    public Card resolutionCastCard(GameData gameData, UUID playerId, CastSource source) {
        return switch (source) {
            case CastSource.Exile exile -> {
                ExiledCardEntry entry = gameData.findExiledCard(exile.cardId());
                yield entry == null ? null : entry.card();
            }
            case CastSource.OutsideGame outside -> outsideGameCard(gameData, outside.sideboardOwner(playerId),
                    outside.cardId());
            case CastSource.Library library -> libraryCard(gameData, library);
            case CastSource.Hand hand -> zoneResolutionCard(gameData, hand);
            case CastSource.GraveyardResolution graveyard -> zoneResolutionCard(gameData, graveyard);
            case CastSource.Command command -> commandZoneCard(gameData, playerId, command.cardId());
            case CastSource.Revealed revealed -> revealed.card();
            default -> throw new IllegalArgumentException("Not a resolution cast source: " + source);
        };
    }

    /**
     * As {@link #castDuringResolution(GameData, Player, CastRequest, CastSource.ResolutionCast)}, from {@code source}:
     * an exiled card, a card outside the game or a card in a library ({@link CastSource.Library}), whose resolution
     * says how it is cast.
     */
    public boolean castDuringResolution(GameData gameData, Player player, CastRequest request, CastSource source) {
        Card card = resolutionCastCard(gameData, player.getId(), source);
        if (card == null) {
            throw new IllegalStateException("Card not found where it is cast from");
        }
        ExiledCardEntry entry = source instanceof CastSource.Exile ? gameData.findExiledCard(request.cardId()) : null;
        CastRequest announced = request.openSteps().isEmpty() ? request
                : castAnnouncer.announceFace(gameData, player, card, request, source);
        if (announced == null) {
            return false;
        }
        if (exileCastFace(card, announced).hasType(CardType.LAND)) {
            throw new IllegalStateException("A land can't be cast");
        }
        boolean[] cast = {false};
        String previousAnnouncement = gameData.announcedAlternativeCostId;
        try {
            castFromSource(gameData, player.getId(), source, () -> {
                // A permission's life payment or a foretold card's foretell cost is the one cost it allows, and so is
                // the life an effect lets the card be cast for (CR 118.9).
                gameData.announcedAlternativeCostId = paysLifeForResolutionCast(source)
                        ? HandAlternativeCost.Source.PERMISSION_LIFE.id()
                        : entry == null ? null : forcedExileAlternativeCostId(gameData, player.getId(), entry, announced);
                cast[0] = castFromSourceSlot(gameData, player, atCommandZoneIndex(gameData, player.getId(), source,
                        exileHandRequest(gameData, player.getId(), card, announced)));
            });
        } finally {
            gameData.announcedAlternativeCostId = previousAnnouncement;
        }
        return cast[0];
    }

    /**
     * {@code request} for a commander cast from {@code source}, a command zone, at the card's position there, which the
     * cast reads as its owner's own commander cast does; {@code request} as it is for any other source.
     */
    private static CastRequest atCommandZoneIndex(GameData gameData, UUID playerId, CastSource source,
                                                  CastRequest request) {
        if (!(source instanceof CastSource.Command command)) {
            return request;
        }
        List<Card> commandZone = gameData.playerCommandZones.getOrDefault(playerId, List.of());
        for (int i = 0; i < commandZone.size(); i++) {
            if (commandZone.get(i).getId().equals(command.cardId())) {
                return request.toBuilder().cardIndex(i).build();
            }
        }
        throw new IllegalStateException("Commander not found in the command zone");
    }

    /**
     * Casts the card in the cast source's slot ({@link GameData#castingSourceCards}) as {@code request} announces it,
     * the card back where it was when the cast fails.
     *
     * @return whether the spell was cast, false when it stopped before paying anything to ask a question
     */
    private boolean castFromSourceSlot(GameData gameData, Player player, CastRequest request) {
        List<Card> slot = gameData.castingSourceCards(player.getId());
        Card attempted = slot != null && !slot.isEmpty() ? slot.getFirst() : null;
        try {
            return playCardInternal(gameData, player, request);
        } catch (IllegalArgumentException | IllegalStateException e) {
            restoreAttemptedCardAfterFailedCast(gameData, slot, attempted, request.cardIndex());
            throw e;
        }
    }

    /**
     * Whether the cast in progress by {@code playerId} is one an effect makes while it resolves (CR 608.2g): it meets
     * no timing of its own, and no player gets priority after it.
     */
    private static boolean isResolutionCast(GameData gameData, UUID playerId) {
        CastSource source = gameData.castSourceOf(playerId);
        return source != null && source.resolution() != null;
    }

    /** The card {@code cardId} outside the game that {@code playerId} owns (CR 400.11a), or {@code null}. */
    private static Card outsideGameCard(GameData gameData, UUID playerId, UUID cardId) {
        return com.github.laxika.magicalvibes.service.OutsideGameCards.view(gameData, playerId).stream()
                .filter(card -> card.getId().equals(cardId)).findFirst().orElse(null);
    }

    private static void expandOutsideGameModalModeSelection(List<CardEffect> effects) {
        for (int i = 0; i < effects.size(); i++) {
            if (effects.get(i) instanceof ChooseOneEffect modal) {
                effects.set(i, withAdditionalMode(modal));
            }
        }
    }

    /**
     * {@code modal} with one more mode its caster may choose ("if you cast a modal spell this way, you may choose an
     * additional mode", Your Wish Is My Command); unchanged when it isn't chosen by its caster, is budgeted or already
     * lets every mode be chosen.
     */
    public static ChooseOneEffect withAdditionalMode(ChooseOneEffect modal) {
        if (!modal.chosenByCaster() || modal.isBudgeted() || modal.choicesMax() >= modal.options().size()) {
            return modal;
        }
        return new ChooseOneEffect(modal.options(), modal.optional(), modal.choicesRequired(),
                Math.min(modal.options().size(), modal.choicesMax() + 1), modal.allModesWhenOptionalCostPaid(),
                modal.modesMayRepeat(), null, modal.modeCosts(), modal.modeBudget(), modal.choicesEqualModalXValue());
    }

    /**
     * Whether the caster's mana pool could pay the total cost of a spell cast "without paying its mana cost" (CR 118.9)
     * or for {@code baseGenericCost} generic mana rather than its mana cost: that mana plus its cost increases, less
     * its reductions, never less than {0} (CR 601.2f, 118.9d), those of its chosen targets {@code targetIds} included
     * (Icefall Regent), with the spell's own mana restrictions. Pays nothing.
     */
    public boolean canPayFreeCastCostIncreases(GameData gameData, UUID playerId, Card card, Zone sourceZone,
                                               int baseGenericCost, List<UUID> targetIds) {
        int additionalCost = freeCastCostIncrease(gameData, playerId, card, sourceZone, baseGenericCost, targetIds);
        try {
            payFreeCastManaPortion(gameData, playerId, card, sourceZone, additionalCost, false);
            return true;
        } catch (IllegalStateException unpayable) {
            return false;
        }
    }

    /**
     * The generic mana a free cast's total cost is (CR 601.2f, 118.9d): {@code baseGenericCost} with the spell's cost
     * increases, less its reductions, those of its chosen targets {@code targetIds} included.
     */
    private int freeCastCostIncrease(GameData gameData, UUID playerId, Card card, Zone sourceZone,
                                    int baseGenericCost, List<UUID> targetIds) {
        return baseGenericCost + castingCostService.getTotalCostChange(gameData, playerId, card, 0, sourceZone,
                baseGenericCost > 0 ? "{" + baseGenericCost + "}" : "", targetIds.isEmpty() ? 0
                        : castingCostService.getTargetingSpellCostModifier(gameData, playerId, card, null, targetIds));
    }

    private void payFreeCastManaPortion(GameData gameData, UUID playerId, Card card, int effectiveXValue,
                                       int additionalCost, String manaSuffix, boolean pay) {
        payFreeCastManaPortion(gameData, playerId, ManaPaidFor.Spell.of(card, false, effectiveXValue),
                additionalCost, manaSuffix, pay);
    }

    /**
     * As {@link #payFreeCastManaPortion(GameData, UUID, Card, int, int, String, boolean)}, with no X and no extra
     * mana, for {@code card} cast from {@code sourceZone}: restricted mana judges the cast from there.
     */
    private void payFreeCastManaPortion(GameData gameData, UUID playerId, Card card, Zone sourceZone,
                                       int additionalCost, boolean pay) {
        payFreeCastManaPortion(gameData, playerId, ManaPaidFor.Spell.of(card, false, 0)
                .withCast(ManaSpendRules.castFacts(gameData, playerId, sourceZone)), additionalCost, "", pay);
    }

    private void payFreeCastManaPortion(GameData gameData, UUID playerId, ManaPaidFor.Spell spell,
                                       int additionalCost, String manaSuffix, boolean pay) {
        Card card = spell.card();
        ManaCost freeCost = castingCostService.costWithoutOwnMana(gameData, playerId, card, manaSuffix);
        if (additionalCost <= 0 && freeCost.getManaValue() == 0) return;

        ManaPool pool = gameData.playerManaPools.get(playerId);
        ManaSpendContext spendContext = spellContext(gameData, playerId, spell);
        if (!freeCost.canPay(pool, spendContext, 0, additionalCost)) {
            throw new NotEnoughManaException("Not enough mana to pay spell cost increase");
        }
        if (!pay) {
            return;
        }
        int before = pool.getTotalAllMana();
        freeCost.pay(pool, spendContext, 0, additionalCost);
        gameData.addSpellCastManaSpent(card.getId(), before - pool.getTotalAllMana());
    }

    /** Commits a successful cast by moving the card out of exile and consuming its permissions. */
    private void commitExileCast(GameData gameData, UUID playerId, UUID exileCardId,
                                 boolean sourceFreeCast, boolean collectionCounterPermission,
                                 boolean copy, boolean directExilePlayPermission, boolean fromOutsideGame, Card spell) {
        if (fromOutsideGame) {
            List<Card> sideboard = com.github.laxika.magicalvibes.service.OutsideGameCards.view(gameData, playerId);
            boolean removed = sideboard != null && sideboard.removeIf(card -> card.getId().equals(exileCardId));
            if (!removed) {
                throw new IllegalStateException("Outside-game play permission is no longer available");
            }
            gameData.spendPlayFromOutsideGame(exileCardId);
            return;
        }
        if (directExilePlayPermission && !copy
                && !gameData.hasExilePlayPermissionRemaining(exileCardId)) {
            throw new IllegalStateException("Exile play limit has been reached");
        }
        if (collectionCounterPermission
                && !castingPermissionService.consumeCollectionCounterPermission(
                        gameData, playerId, exileCardId)) {
            throw new IllegalStateException("Collection-counter exile cast permission is no longer available");
        }
        if (sourceFreeCast
                && !castingPermissionService.consumeFreeCastFromExiledWithSource(
                        gameData, playerId, exileCardId)) {
            throw new IllegalStateException("Exile cast permission is no longer available");
        }
        if (!sourceFreeCast && !copy) {
            ExiledCardEntry exiledEntry = gameData.findExiledCard(exileCardId);
            if (exiledEntry != null) {
                castingPermissionService.markOncePerTurnExileCastPermissionUsed(
                        gameData, playerId, exiledEntry.card());
            }
            castingPermissionService.consumeTemporaryCastFromExiledWithSource(
                    gameData, playerId, exileCardId);
        }
        if (directExilePlayPermission && !copy
                && !gameData.consumeExileSpellTypePermission(exileCardId, spell)) {
            throw new IllegalStateException("A spell of this card type has already been cast with this permission");
        }
        if (directExilePlayPermission && !copy
                && !gameData.consumeExilePlayPermission(exileCardId)) {
            throw new IllegalStateException("Exile play limit has been reached");
        }
        gameData.removeFromExile(exileCardId);
    }

    /**
     * Discord, Lord of Disharmony: "If you cast a spell this way, copy this ability if Discord is on the
     * battlefield." The copy is put onto the stack under the casting player's control as part of casting,
     * so it depends only on Discord still being on the battlefield, not on who controls it or whether it
     * has lost its abilities.
     */
    private void queueDiscordCopyAbility(GameData gameData, UUID casterId, UUID castCardId) {
        UUID discordId = gameData.discordCopySourcePermanents.remove(castCardId);
        if (discordId == null) {
            return;
        }
        Permanent discord = gameQueryService.findPermanentById(gameData, discordId);
        if (discord == null) {
            return;
        }
        // The copy (CR 707.10) is made by Discord's ability as the spell is cast, with Discord as its source: it goes on
        // the stack through the door as an ability an earlier resolution made, choosing nothing.
        StackEntry abilityCopy = TriggeredAbilityStackService.madeAbility(discord.getCard(), casterId,
                FaceDownVisibility.ref(gameData, discord).renderPublic() + "'s ability",
                List.of(new com.github.laxika.magicalvibes.model.effect.DiscordRandomCardCopyEffect()), 0,
                discord.getId());
        abilityCopy.setNonTargeting(true);
        triggeredAbilityStackService.putDelayed(gameData, abilityCopy);
        gameLogService.append(gameData, GameLog.abilityTriggers(discord.getCard()));
    }

    /**
     * If the just-cast exiled card was a prepared permanent's prepare-spell copy, unprepares that
     * permanent (clearing its prepared designation and link). No-op when no permanent is linked.
     */
    private void unprepareSourceOfCastSpell(GameData gameData, UUID exileCardId) {
        for (List<Permanent> battlefield : gameData.playerBattlefields.values()) {
            for (Permanent perm : battlefield) {
                if (perm.isPrepared() && exileCardId.equals(perm.getPreparedSpellCardId())) {
                    perm.setPrepared(false);
                    perm.setPreparedSpellCardId(null);
                    return;
                }
            }
        }
    }

    private void validateExileCounterCost(GameData gameData, Player player, Card card, int count,
                                          List<UUID> selectedPermanentIds) {
        if (count <= 0) return;
        if (selectedPermanentIds == null || selectedPermanentIds.size() != count) {
            throw new IllegalStateException("Must choose exactly " + count
                    + " creatures to remove counters from for " + card.getName());
        }
        Map<UUID, Integer> selectedCounts = new HashMap<>();
        for (UUID permanentId : selectedPermanentIds) {
            Permanent permanent = gameQueryService.findPermanentById(gameData, permanentId);
            boolean controlled = gameData.playerBattlefields.getOrDefault(player.getId(), List.of()).stream()
                    .anyMatch(controlledPermanent -> controlledPermanent.getId().equals(permanentId));
            if (permanent == null || !controlled || !gameQueryService.isCreature(gameData, permanent)) {
                throw new IllegalStateException("Each counter must be removed from a creature you control");
            }
            selectedCounts.merge(permanentId, 1, Integer::sum);
            if (gameQueryService.removableCounterTotal(gameData, permanent) < selectedCounts.get(permanentId)) {
                throw new GameActionException(GameText.builder().text("Not enough counters on ")
                        .ref(FaceDownVisibility.ref(gameData, permanent)).build());
            }
        }
    }

    private void payExileCounterCost(GameData gameData, Player player, Card card, int count,
                                     List<UUID> selectedPermanentIds) {
        payExileCounterCost(gameData, player, card, count, selectedPermanentIds, List.of());
    }

    private void payExileCounterCost(GameData gameData, Player player, Card card, int count,
                                     List<UUID> selectedPermanentIds, List<CounterType> chosenTypes) {
        if (count <= 0) return;
        counterPaymentSupport.removeNamed(CostContext.spellCast(gameData, player, card), selectedPermanentIds,
                chosenTypes, CounterPaymentSupport.castingCostKinds(null));
    }

    /** "Choose a counter to remove from {permanent}.", naming a face-down permanent to who may look at it (CR 708.6). */
    private static GameText counterRemovalPrompt(GameData gameData, Permanent permanent) {
        return GameText.builder().text("Choose a counter to remove from ")
                .ref(FaceDownVisibility.ref(gameData, permanent)).text(".").build();
    }

    /**
     * The counter kinds chosen so far for a "remove a counter from a creature you control" cost, one per selected
     * permanent (a permanent named twice gives two counters), extended with every kind that is the only one left on
     * its permanent; {@code promptPermanent} is the next permanent whose kind the caster must choose (CR 601.2h: the
     * caster pays the cost, so the caster picks which counter), with {@code options} its kinds, or null once every
     * kind is known. Only removable counters count ({@link GameQueryService#removableCounterCount}): a stun counter
     * an opponent's Fear of Sleep Paralysis keeps on the permanent can't pay the cost (CR 118.3).
     */
    private record CounterKindStep(List<CounterType> chosen, Permanent promptPermanent, List<String> options) {
    }

    private CounterKindStep nextCounterKindStep(GameData gameData, List<UUID> counterPermanentIds,
                                                List<CounterType> chosenSoFar) {
        List<CounterType> chosen = new ArrayList<>(chosenSoFar);
        Map<UUID, Map<CounterType, Integer>> selectedByType = new HashMap<>();
        for (int index = 0; index < chosen.size(); index++) {
            UUID permanentId = counterPermanentIds.get(index);
            Permanent permanent = gameQueryService.findPermanentById(gameData, permanentId);
            CounterType type = chosen.get(index);
            int selected = selectedByType.computeIfAbsent(permanentId, ignored -> new HashMap<>())
                    .merge(type, 1, Integer::sum);
            if (permanent == null || type == CounterType.ANY || type == CounterType.SILVER
                    || gameQueryService.removableCounterCount(gameData, permanent, type) < selected) {
                throw new IllegalStateException("Selected counters are no longer available");
            }
        }
        while (chosen.size() < counterPermanentIds.size()) {
            int index = chosen.size();
            UUID permanentId = counterPermanentIds.get(index);
            Permanent permanent = gameQueryService.findPermanentById(gameData, permanentId);
            Map<CounterType, Integer> available = new java.util.LinkedHashMap<>();
            for (CounterType type : gameQueryService.removableCounterKinds(gameData, permanent, 1)) {
                available.put(type, gameQueryService.removableCounterCount(gameData, permanent, type));
            }
            for (int previous = 0; previous < index; previous++) {
                if (counterPermanentIds.get(previous).equals(permanentId)) {
                    available.computeIfPresent(chosen.get(previous), (type, amount) -> amount - 1);
                }
            }
            available.entrySet().removeIf(entry -> entry.getValue() <= 0);
            if (available.isEmpty()) throw new IllegalStateException("Selected counters are no longer available");
            long remainingFromPermanent = counterPermanentIds.subList(index, counterPermanentIds.size())
                    .stream().filter(permanentId::equals).count();
            int remainingCounters = available.values().stream().mapToInt(Integer::intValue).sum();
            if (available.size() == 1 || remainingFromPermanent == remainingCounters) {
                chosen.add(available.keySet().iterator().next());
                continue;
            }
            return new CounterKindStep(List.copyOf(chosen), permanent,
                    available.keySet().stream().map(Enum::name).toList());
        }
        return new CounterKindStep(List.copyOf(chosen), null, List.of());
    }

    /**
     * Plays or casts the top card of {@code request.libraryOwnerId()}'s library, or of the first library open to the
     * player when it names none (Windriddle Palaces). A land is played ({@link #playLandFromLibraryTop}) and a card a
     * permission lets its player plot is plotted ({@link #plotFromLibraryTop}); neither is a cast (CR 116.2k). A spell
     * is cast through the hand's cast pipeline ({@link #playCard(GameData, Player, CastRequest)}) from the top of that
     * library ({@link CastSource.LibraryTop}): the card leaves it as the cast begins and goes back on top when the cast
     * stops or fails (CR 601.2a, 734.1), and the cast announces every cost and choice the request names (CR 601.2b),
     * as its Adventure (CR 716.3a), its modal double-faced back face (X = 1, CR 712.8c) or face down
     * ({@link CastRequest#castFaceDown()}). The choices the request names in its {@link CastCostChoices} are read as
     * the hand cast's own ({@link #sourceHandRequest}).
     */
    public void playCardFromLibraryTop(GameData gameData, Player player, CastRequest request) {
        if (gameData.status != GameStatus.RUNNING) {
            throw new IllegalStateException("Game is not running");
        }
        UUID playerId = player.getId();
        if (gameData.castSourcePlayerId != null || playerId.equals(gameData.commandCastPlayerId)
                || gameData.foreignHandPlayPlayerId != null) {
            throw new IllegalStateException("Already playing a card from another zone");
        }
        UUID libraryOwnerId = castingPermissionService.resolveLibraryTopOwner(
                gameData, playerId, request.libraryOwnerId());
        List<Card> library = libraryOwnerId == null ? null : gameData.playerDecks.get(libraryOwnerId);
        if (library == null || library.isEmpty()) {
            throw new IllegalStateException("Library is empty");
        }
        Card physicalCard = library.getFirst();
        boolean castFaceDown = request.castFaceDown();
        if (castFaceDown && physicalCard.getMorphCost() == null) {
            throw new IllegalStateException("Card cannot be cast face down");
        }
        if (castFaceDown && request.adventure()) {
            throw new IllegalStateException("A face-down spell can't be cast as an Adventure");
        }
        int modeEncoding = request.xValue();
        Card face = libraryTopFace(physicalCard, castFaceDown, request.adventure(), modeEncoding);
        if (face.hasType(CardType.LAND)) {
            playLandFromLibraryTop(gameData, player, library, libraryOwnerId, physicalCard, face, modeEncoding);
            return;
        }
        if (!castFaceDown && !request.adventure()
                && castingPermissionService.canPlotNonlandCardsFromTopOfLibrary(gameData, playerId, face)) {
            plotFromLibraryTop(gameData, player, library, face);
            return;
        }
        String previousAnnouncement = gameData.announcedAlternativeCostId;
        try {
            castFromSource(gameData, playerId, new CastSource.LibraryTop(libraryOwnerId), () -> {
                if (gameData.announcedAlternativeCostId == null) {
                    // A face-down cast pays the card's own face-down cost; a cast only a "pay life rather than its
                    // mana cost" permission allows names that permission's cost (CR 601.2b, 118.9a).
                    gameData.announcedAlternativeCostId = castFaceDown ? HandAlternativeCost.PRINTED_ID
                            : paysOnlyLibraryTopLife(gameData, playerId, face)
                            ? HandAlternativeCost.Source.PERMISSION_LIFE.id() : null;
                }
                playCard(gameData, player, sourceHandRequest(request));
            });
        } finally {
            gameData.announcedAlternativeCostId = previousAnnouncement;
        }
    }

    /**
     * The characteristics {@code physicalCard}, on top of a library, is played or cast with: its face-down ones, its
     * Adventure's (CR 716.3a), its modal double-faced back face's when {@code modeEncoding} selects it (CR 712.8c,
     * 712.9) or its own.
     */
    private static Card libraryTopFace(Card physicalCard, boolean castFaceDown, boolean adventure, int modeEncoding) {
        if (castFaceDown) {
            return CastingPermissionService.faceDownSpellCharacteristics(physicalCard);
        }
        if (adventure) {
            Card adventureFace = CastingPermissionService.adventureSpellCharacteristics(physicalCard);
            if (adventureFace == null) {
                throw new IllegalStateException("Card does not have a castable Adventure face");
            }
            return adventureFace;
        }
        if (modeEncoding == 1) {
            Card backFace = CastingPermissionService.modalBackFaceSpellCharacteristics(physicalCard);
            if (backFace == null) {
                backFace = CastingPermissionService.modalBackLandCharacteristics(physicalCard);
            }
            if (backFace != null) {
                return backFace;
            }
        }
        return physicalCard;
    }

    /**
     * Whether the only permission that lets {@code playerId} cast {@code face} from the top of a library is one to
     * pay life equal to its mana value rather than its mana cost (Bolas's Citadel): no free-play permission and no
     * permission to pay its mana cost covers it.
     */
    private boolean paysOnlyLibraryTopLife(GameData gameData, UUID playerId, Card face) {
        return castingPermissionService.canCastFromTopOfLibraryByPayingLifeEqualToManaValue(gameData, playerId, face)
                && !castingPermissionService.hasLibraryTopCardFreePlayPermission(gameData, playerId, face)
                && !castingPermissionService.canCastFromTopOfLibraryNormally(gameData, playerId, face);
    }

    /**
     * {@code request} as the hand's cast pipeline reads it for a cast from the top of a library, from
     * exile or from a graveyard: the card at index 0 of the cards the cast reads, face down as the card's own
     * alternative cost, and the choices the request names in its {@link CastCostChoices} moved onto the fields a hand
     * cast names them with. Its cost payments, each keyed to the cost it pays, pass through as they are.
     */
    private static CastRequest sourceHandRequest(CastRequest request) {
        CastCostChoices choices = request.costChoices();
        CastRequest.Builder cast = request.toBuilder().cardIndex(0).costChoices(CastCostChoices.NONE)
                .forceAlternateCost(request.forceAlternateCost() || request.castFaceDown())
                .kicked(request.kicked() || choices.kicked());
        if (request.repeatedAdditionalCosts().isEmpty()) {
            cast.repeatedAdditionalCosts(choices.repeatedAdditionalCosts());
        }
        if (request.modalXValue() == null) {
            cast.modalXValue(choices.modalXValue());
        }
        return cast.build();
    }


    /**
     * Plays the land {@code landFace} of {@code physicalCard}, the top card of {@code libraryOwnerId}'s library, as a
     * permission to play lands from there allows: a special action, not a cast (CR 116.2a). A land played from another
     * player's library enters under its player's control and stays its owner's (CR 110.2).
     */
    private void playLandFromLibraryTop(GameData gameData, Player player, List<Card> library, UUID libraryOwnerId,
                                        Card physicalCard, Card landCharacteristics, int modeEncoding) {
        UUID playerId = player.getId();
        Card landFace = landCharacteristics;
        landPlayLegality.check(gameData, new CastCandidate(playerId, landFace, Zone.LIBRARY));
        boolean freeTopPlay = castingPermissionService.hasLibraryTopCardFreePlayPermission(gameData, playerId,
                landFace);
        Optional<UUID> oncePerTurnTopLibraryPermission = !freeTopPlay
                ? castingPermissionService.findOncePerTurnTopLibraryPermissionSource(gameData, playerId, landFace)
                : Optional.empty();
        payLandPlayCost(gameData, playerId, landFace);

        library.removeFirst();
        if (oncePerTurnTopLibraryPermission.isPresent()) {
            castingPermissionService.markOncePerTurnTopLibraryLandPermissionUsed(gameData, playerId, landFace);
        }
        if (freeTopPlay) {
            gameData.floatingEffectsOnPlayer(playerId, RevealTopCardGrantFreePlayUntilEndOfTurnEffect.class)
                    .forEach(gameData::endFloatingEffect);
        }
        // The permanent takes the face it is played with, not the characteristics judged above (CR 712.9).
        landFace = selectedModalDoubleFacedLandFace(physicalCard, modeEncoding);
        Permanent permanent = new Permanent(physicalCard);
        permanent.setCard(landFace);
        gameLogService.append(gameData,
                GameLog.playerPlays(player.getUsername(), landFace, " from the top of their library."));
        log.info("Game {} - {} plays {} from library top", gameData.id, player.getUsername(), landFace.getName());
        permanent.setEnteredFromZone(Zone.LIBRARY);
        if (cloneService.prepareCloneReplacementEffect(gameData, playerId, landFace, null, modeEncoding, true)) {
            gameData.cloneOperation.preparedPermanent = permanent;
            return;
        }
        battlefieldEntryService.putLandOntoBattlefield(gameData, playerId, permanent, Zone.LIBRARY);
        if (!playerId.equals(libraryOwnerId) && gameData.playerIds.contains(libraryOwnerId)
                && !gameData.stolenCreatures.containsKey(permanent.getId())
                && gameData.playerBattlefields.getOrDefault(playerId, List.of()).contains(permanent)) {
            graveyardReturnSupport.trackStolenCreature(gameData, permanent.getId(), playerId, libraryOwnerId);
        }
        // Playing a land puts it onto the battlefield (CR 305.1): it is played even while its entering still asks
        // for a choice, and a land whose entry waits on one is played as that choice completes the entry.
        boolean landEntered = !gameData.interaction.isAwaitingInput()
                || gameData.playerBattlefields.getOrDefault(playerId, List.of()).contains(permanent);
        if (!gameData.interaction.isAwaitingInput()) {
            battlefieldEntryService.processLandETBEffects(gameData, playerId, landFace);
        }
        if (landEntered) {
            ActionEvents.landPlayed(gameData, playerId, landFace, Zone.LIBRARY);
        }
        if (!gameData.interaction.isAwaitingInput()) {
            turnProgressionService.resolveAutoPass(gameData);
        }
    }

    /**
     * Plots {@code card}, the top card of {@code library}, as a permission to plot nonland cards from there allows: a
     * special action like plotting from hand (CR 116.2k, 702.170a), taken only at sorcery speed, paying its plot cost.
     */
    private void plotFromLibraryTop(GameData gameData, Player player, List<Card> library, Card card) {
        UUID playerId = player.getId();
        if (!playerId.equals(gameData.activePlayerId)
                || (gameData.currentStep != TurnStep.PRECOMBAT_MAIN
                && gameData.currentStep != TurnStep.POSTCOMBAT_MAIN)
                || !gameData.stack.isEmpty()) {
            throw new IllegalStateException("A card can be plotted only at sorcery speed");
        }
        ManaPool pool = gameData.playerManaPools.get(playerId);
        // Plotting is a special action (CR 116.2k).
        ManaSpendContext context = paymentContext(gameData, playerId, new ManaPaidFor.SpecialAction());
        ManaCost plotCost = libraryTopPlotCost(gameData, playerId, card, pool, context);
        if (pool == null) {
            throw new NotEnoughManaException("Not enough mana to pay plot cost");
        }
        if (!plotCost.canPay(pool, context, 0)) {
            throw new NotEnoughManaException("Not enough mana to pay plot cost");
        }
        askCastCostSacrificesFirst(gameData, player, CastStartState.of(gameData, playerId), Set.of(),
                plotCost.hasPhyrexianMana() && plotCost.payPhyrexianManaAuto(new ManaPool(pool), context, 0) > 0
                        ? 1 : 0);
        payManaCostWithPhyrexianAlternatives(gameData, playerId, plotCost, pool, context, 0);
        library.removeFirst();
        markCardPlotted(gameData, playerId, card);
        gameLogService.append(gameData, GameLog.textCardText(
                player.getUsername() + " plots ", card, " from the top of their library."));
        mutationCoordinator.invalidateAllPlayerViews(gameData);
    }

    /**
     * How a spell cast from the top of a library through the hand's cast pipeline uses the permission that lets it
     * be cast from there: {@code libraryOwnerId}'s library, its free play ("without paying its mana cost"), the
     * normal-cost permission it uses ({@code null} for a free play, life paid rather than its mana cost, or the card's
     * own permission), and that permission's additional costs: the sacrifices {@code sacrificeIds} pay and the counters
     * removed from {@code counterPermanentIds}, of the kinds {@code counterKinds}.
     */
    private record LibraryTopCastUse(UUID libraryOwnerId, boolean freePlay,
                                     CastingPermissionService.TopLibraryCastPermission permission,
                                     List<CastingCost> additionalCosts, List<UUID> sacrificeIds,
                                     int counterCost, List<UUID> counterPermanentIds,
                                     List<CounterType> counterKinds) implements SourceCastUse {
        private LibraryTopCastUse {
            additionalCosts = List.copyOf(additionalCosts);
            sacrificeIds = List.copyOf(sacrificeIds);
            counterPermanentIds = List.copyOf(counterPermanentIds);
            counterKinds = List.copyOf(counterKinds);
        }
    }

    /**
     * Checks that {@code playerId} may cast {@code face} (the characteristics the card is cast with, its face-down
     * ones when {@code castingFaceDown}) from the top of {@code top}'s library now, other than its timing, and says how
     * the cast uses its permission ({@link LibraryTopCastUse}): no effect stops spells being cast from libraries, a
     * permission covers it for the alternative cost the cast pays or its mana cost (CR 601.2b, 118.9a), and the
     * spell-casting restrictions allow it. A free play or life paid rather than its mana cost has X = 0 (CR 107.3b). A
     * counter-removal cost whose counter kinds aren't all chosen stops the cast to ask for the next one.
     */
    private LibraryTopCastUse checkLibraryTopCast(GameData gameData, Player player, CastSource.LibraryTop top,
                                                  Card face, boolean castingFaceDown,
                                                  HandAlternativeCost chosenAlternativeCost, int xValue,
                                                  Integer permissionXValue, CastRequest request,
                                                  Runnable checkCastLegality) {
        UUID playerId = player.getId();
        if (!gameQueryService.canPlayerCastSpellsFromZone(gameData, playerId, Zone.LIBRARY)) {
            throw new IllegalStateException("Spells can't be cast from libraries");
        }
        if (!gameQueryService.canCastSpellFromZone(gameData, face, Zone.LIBRARY, playerId)) {
            throw new IllegalStateException("Card can't be cast from the library");
        }
        checkCastLegality.run();
        boolean payingLife = chosenAlternativeCost != null
                && chosenAlternativeCost.source() == HandAlternativeCost.Source.PERMISSION_LIFE;
        boolean freePlay = !castingFaceDown && chosenAlternativeCost == null && !gameData.castAnnouncesManaCost()
                && castingPermissionService.hasLibraryTopCardFreePlayPermission(gameData, playerId, face);
        if (payingLife && !castingPermissionService.canCastFromTopOfLibraryByPayingLifeEqualToManaValue(
                gameData, playerId, face)) {
            throw new IllegalStateException("Top card is not castable from library");
        }
        if (payingLife && (gameData.getLife(playerId) < gameData.manaValueOf(face)
                || !gameQueryService.canPlayerLoseLife(gameData, playerId)
                || !gameQueryService.canPayLifeForCosts(gameData))) {
            throw new IllegalStateException("Not enough life to cast the top card from the library");
        }
        if (!payingLife && !freePlay && !castingPermissionService.canCastFromTopOfLibraryNormally(
                gameData, playerId, face, permissionXValue)) {
            throw new IllegalStateException("Top card is not castable from library");
        }
        if ((payingLife || freePlay) && xValue != 0 && gameData.manaCostOf(face) != null
                && gameData.manaCostOf(face).hasX()) {
            throw new IllegalStateException("X must be 0 when the spell's mana cost isn't paid");
        }
        if (castingPermissionService.spendsManaAsThoughAnyColorFromLibraryTop(gameData, playerId, face)) {
            // Xanathar: "spend mana as though it were mana of any color", so not on {C} (CR 107.4c).
            manaSpendRules.allowForCast(gameData, playerId,
                    ManaSpendPermissions.of(AnyManaSpending.AS_THOUGH_ANY_COLOR));
        }
        if (payingLife || freePlay) {
            return new LibraryTopCastUse(top.libraryOwnerId(), freePlay, null, List.of(), List.of(), 0, List.of(),
                    List.of());
        }
        CastingPermissionService.TopLibraryCastPermission permission = castingPermissionService
                .findTopLibraryCastPermission(gameData, playerId, face, permissionXValue);
        List<CastingCost> additionalCosts = castingPermissionService.findTopLibraryAdditionalCosts(
                gameData, playerId, face);
        List<CastCosts.PayableCost> parts = castCosts.permissionCosts(gameData, playerId, face, top);
        List<UUID> sacrificeIds = CastCosts.objectsFor(parts, request.costPayments(), SacrificePermanentsCost.class)
                .permanents();
        castingCostService.validateTopLibraryAdditionalCosts(gameData, playerId, face, additionalCosts, sacrificeIds);
        int counterCost = castingPermissionService.findAdditionalCounterCostFromTopOfLibrary(gameData, playerId, face)
                .orElse(0);
        List<UUID> counterIds = CastCosts.objectsFor(parts, request.costPayments(), CastCosts.CounterRemoval.class,
                RemoveCountersFromControlledCreaturesCastingCost.class).permanents();
        List<CounterType> counterKinds = sourceCounterKinds(gameData, player, face, counterCost, counterIds, request);
        return new LibraryTopCastUse(top.libraryOwnerId(), false, permission, additionalCosts, sacrificeIds,
                counterCost, counterIds, counterKinds);
    }

    /**
     * How a spell cast through the hand's cast pipeline from the top of a library or from exile uses the permission
     * that lets it be cast from there (CR 601.3): whether it is a free play ("without paying its mana cost"), and the
     * counters the permission's counter-removal cost removes from {@code counterPermanentIds}, of the kinds
     * {@code counterKinds}. {@link #checkSourceCast} makes it as the cast begins, {@link #paySourcePermissionCosts}
     * pays its costs and {@link #stampSourceCast} stamps the spell with what the cast took.
     */
    sealed interface SourceCastUse permits LibraryTopCastUse, ExileCastUse, OutsideGameCastUse,
            BattlefieldCastUse, GraveyardCastUse, ZoneCardCastUse {
        boolean freePlay();

        int counterCost();

        List<UUID> counterPermanentIds();

        List<CounterType> counterKinds();

        /** The mana cost the cast pays in place of the spell's: {0} for a free play, else none. */
        default String replacementManaCost() {
            return freePlay() ? "{0}" : null;
        }
    }

    /**
     * Checks that {@code player} may cast {@code face} from {@code source} now and says how the cast uses the
     * permission that lets it ({@link #checkLibraryTopCast}, {@link #checkExileCast}). Each source finds the card and
     * its permission, then runs {@code checkCastLegality} ({@link CastLegality#check}: prohibitions and timing) before
     * it asks anything about the permission's costs.
     */
    private SourceCastUse checkSourceCast(GameData gameData, Player player, CastSource source, Card face,
                                          boolean castingFaceDown, HandAlternativeCost chosenAlternativeCost,
                                          int xValue, Integer permissionXValue, CastRequest request,
                                          Runnable checkCastLegality) {
        return switch (source) {
            case CastSource.LibraryTop top -> checkLibraryTopCast(gameData, player, top, face, castingFaceDown,
                    chosenAlternativeCost, xValue, permissionXValue, request, checkCastLegality);
            case CastSource.Exile exile -> checkExileCast(gameData, player, exile, face, chosenAlternativeCost,
                    xValue, request, checkCastLegality);
            case CastSource.OutsideGame outside -> checkOutsideGameCast(gameData, player, outside, face, xValue,
                    request, checkCastLegality);
            case CastSource.Graveyard graveyard -> refuseGraveyardCardNamedTwice(gameData, player.getId(),
                    checkGraveyardCast(gameData, player, graveyard, face, xValue, request, checkCastLegality),
                    request);
            case CastSource.Battlefield battlefield -> thenCheck(checkBattlefieldCast(gameData, player, battlefield,
                    face, xValue), checkCastLegality);
            case CastSource.Library library -> thenCheck(checkLibraryCast(gameData, player, library, face, xValue,
                    request), checkCastLegality);
            case CastSource.Hand hand -> thenCheck(checkZoneResolutionCast(gameData, player, hand, hand.ownerId(),
                    face, xValue, request), checkCastLegality);
            case CastSource.GraveyardResolution graveyard -> thenCheck(checkZoneResolutionCast(gameData, player,
                    graveyard, graveyard.ownerId(), face, xValue, request), checkCastLegality);
            case CastSource.Command command -> thenCheck(checkZoneResolutionCast(gameData, player, command,
                    player.getId(), face, xValue, request), checkCastLegality);
            case CastSource.Revealed revealed -> thenCheck(checkRevealedCast(gameData, player, revealed, face,
                    xValue, request), checkCastLegality);
        };
    }

    /** {@code use}, once {@code checkCastLegality} has passed: a source that asks nothing about its costs. */
    private static SourceCastUse thenCheck(SourceCastUse use, Runnable checkCastLegality) {
        checkCastLegality.run();
        return use;
    }

    /** The card {@code cardId} in {@code playerId}'s command zone, or {@code null} when it isn't there. */
    private static Card commandZoneCard(GameData gameData, UUID playerId, UUID cardId) {
        return gameData.playerCommandZones.getOrDefault(playerId, List.of()).stream()
                .filter(card -> card.getId().equals(cardId)).findFirst().orElse(null);
    }

    /** The card {@code cardId} in {@code ownerId}'s hand, or {@code null} when it isn't there. */
    private static Card handCard(GameData gameData, UUID ownerId, UUID cardId) {
        return gameData.playerHands.getOrDefault(ownerId, List.of()).stream()
                .filter(card -> card.getId().equals(cardId)).findFirst().orElse(null);
    }

    /** The card {@code cardId} in {@code ownerId}'s graveyard, or {@code null} when it isn't there. */
    private static Card graveyardCard(GameData gameData, UUID ownerId, UUID cardId) {
        return gameData.playerGraveyards.getOrDefault(ownerId, List.of()).stream()
                .filter(card -> card.getId().equals(cardId)).findFirst().orElse(null);
    }

    /**
     * The card a resolution cast from a hand or a graveyard ({@code source}) casts: the one taken out for the cast in
     * progress, else the one still there; {@code null} when it is neither.
     */
    private static Card zoneResolutionCard(GameData gameData, CastSource source) {
        return switch (source) {
            case CastSource.Hand hand -> gameData.castSourceHandCard != null
                    && gameData.castSourceHandCard.getId().equals(hand.cardId())
                    ? gameData.castSourceHandCard : handCard(gameData, hand.ownerId(), hand.cardId());
            case CastSource.GraveyardResolution graveyard -> gameData.castSourceGraveyardCard != null
                    && gameData.castSourceGraveyardCard.getId().equals(graveyard.cardId())
                    ? gameData.castSourceGraveyardCard
                    : graveyardCard(gameData, graveyard.ownerId(), graveyard.cardId());
            case CastSource.Command command -> commandZoneCard(gameData, gameData.castSourcePlayerId,
                    command.cardId());
            default -> throw new IllegalArgumentException("Not a hand or graveyard resolution cast: " + source);
        };
    }

    /** The card {@code source} names in its owner's library, or {@code null} when it isn't there. */
    private static Card libraryCard(GameData gameData, CastSource.Library source) {
        return gameData.playerDecks.getOrDefault(source.ownerId(), List.of()).stream()
                .filter(card -> card.getId().equals(source.cardId())).findFirst().orElse(null);
    }

    /**
     * How a spell cast from a library while an effect resolves uses that effect: {@code card}, the card in
     * {@code ownerId}'s library, which leaves it as the cast completes; {@code priceManaCost} the generic mana it is
     * cast for instead of its mana cost ({@link CastSource.ResolutionCast#replacementManaCost}), {@code null} when it
     * pays its mana cost.
     */
    private record ZoneCardCastUse(Card card, UUID ownerId, String priceManaCost, Zone zone)
            implements SourceCastUse {
        @Override
        public boolean freePlay() {
            return priceManaCost != null;
        }

        @Override
        public String replacementManaCost() {
            return priceManaCost;
        }

        @Override
        public int counterCost() {
            return 0;
        }

        @Override
        public List<UUID> counterPermanentIds() {
            return List.of();
        }

        @Override
        public List<CounterType> counterKinds() {
            return List.of();
        }
    }

    /**
     * Whether {@code price}, a mana cost a resolution cast pays instead of the spell's, includes {X}: the spell's X is
     * then announced and paid with it (Bonfire of the Damned's miracle {X}{R}), else it is 0 (CR 107.3b).
     */
    static boolean priceIncludesX(String price) {
        return price != null && new ManaCost(price).hasX();
    }

    /**
     * Checks that {@code player} may cast {@code face}, the characteristics their card in a library is cast with, while
     * the effect that lets them resolves (CR 608.2g): the spell-casting restrictions, but no timing; a spell cast for a
     * price rather than its mana cost has X 0 unless the price includes X (CR 107.3b).
     */
    private ZoneCardCastUse checkLibraryCast(GameData gameData, Player player, CastSource.Library source, Card face,
                                            int xValue, CastRequest request) {
        UUID playerId = player.getId();
        Card card = gameData.castSourceLibraryCard != null
                && gameData.castSourceLibraryCard.getId().equals(source.cardId())
                ? gameData.castSourceLibraryCard : libraryCard(gameData, source);
        if (card == null) {
            throw new IllegalStateException("Card not found in the library");
        }
        // A split card is judged by the half the cast chooses (CR 709.3a).
        face = selectedSplitModeCharacteristics(face, request.xValue());
        String priceManaCost = source.resolution().replacementManaCost();
        if (priceManaCost != null && !priceIncludesX(priceManaCost) && xValue != 0
                && gameData.manaCostOf(face) != null && gameData.manaCostOf(face).hasX()) {
            throw new IllegalStateException("X must be 0 when the spell's mana cost isn't paid");
        }
        return new ZoneCardCastUse(card, source.ownerId(), priceManaCost, Zone.LIBRARY);
    }

    /**
     * As {@link #checkLibraryCast}, for {@code player}'s cast of a card revealed from {@code source}'s owner's library
     * and held outside every zone ({@link CastSource.Revealed}): cast from that library, its spell its owner's.
     */
    private ZoneCardCastUse checkRevealedCast(GameData gameData, Player player, CastSource.Revealed source, Card face,
                                              int xValue, CastRequest request) {
        face = selectedSplitModeCharacteristics(face, request.xValue());
        String priceManaCost = source.resolution().replacementManaCost();
        if (priceManaCost != null && !priceIncludesX(priceManaCost) && xValue != 0
                && gameData.manaCostOf(face) != null && gameData.manaCostOf(face).hasX()) {
            throw new IllegalStateException("X must be 0 when the spell's mana cost isn't paid");
        }
        return new ZoneCardCastUse(source.card(), source.ownerId(), priceManaCost, Zone.LIBRARY);
    }

    /**
     * As {@link #checkLibraryCast}, for {@code player}'s cast of a card in {@code ownerId}'s hand or graveyard
     * ({@code source}) while the effect that lets them resolves (CR 608.2g): the spell-casting restrictions and its zone
     * restrictions, but no timing; a spell cast for a price rather than its mana cost has X 0 unless the price includes
     * X, and so has one cast for life (CR 107.3b).
     */
    private ZoneCardCastUse checkZoneResolutionCast(GameData gameData, Player player, CastSource source, UUID ownerId,
                                                    Card face, int xValue, CastRequest request) {
        UUID playerId = player.getId();
        Zone zone = source.zone();
        Card card = zoneResolutionCard(gameData, source);
        if (card == null) {
            throw new IllegalStateException("Card not found in the " + zone.name().toLowerCase());
        }
        face = selectedSplitModeCharacteristics(face, request.xValue());
        if (!gameQueryService.canCastSpellFromZone(gameData, face, zone, playerId, ownerId)
                || zone == Zone.HAND && face.isCastOnlyFromGraveyard()) {
            throw new IllegalStateException("Card is not playable");
        }
        String priceManaCost = source.resolution().replacementManaCost();
        if ((priceManaCost != null && !priceIncludesX(priceManaCost) || paysLifeForResolutionCast(source))
                && xValue != 0 && gameData.manaCostOf(face) != null && gameData.manaCostOf(face).hasX()) {
            throw new IllegalStateException("X must be 0 when the spell's mana cost isn't paid");
        }
        if (source.resolution().anyManaType()) {
            // "You may spend mana as though it were mana of any type to cast that spell" (CR 609.4b).
            manaSpendRules.allowForCast(gameData, playerId,
                    ManaSpendPermissions.of(AnyManaSpending.AS_THOUGH_ANY_COLOR));
        }
        return new ZoneCardCastUse(card, ownerId, priceManaCost, zone);
    }

    /**
     * {@code use}, once checked that no card its permission's cost exiles from its caster's graveyard is one the
     * spell's own additional costs exile too (their {@link CostKey.Group#ADDITIONAL} payments in {@code request}): a
     * card exiled for one cost has left the graveyard and can't pay another, so the total cost can't be paid
     * (CR 601.2h).
     */
    private GraveyardCastUse refuseGraveyardCardNamedTwice(GameData gameData, UUID playerId, GraveyardCastUse use,
                                                           CastRequest request) {
        if (use == null || use.graveyardExiles().isEmpty()) {
            return use;
        }
        List<Card> graveyard = gameData.playerGraveyards.getOrDefault(playerId, List.of());
        List<Integer> ownExiles = request.costPayments().stream()
                .filter(payment -> payment.key().group() == CostKey.Group.ADDITIONAL)
                .flatMap(payment -> payment.graveyardCardIndices().stream()).toList();
        for (int index : ownExiles) {
            if (index >= 0 && index < graveyard.size()
                    && use.graveyardExiles().stream().anyMatch(card -> card == graveyard.get(index))) {
                throw new IllegalStateException("A graveyard card can pay only one of the spell's costs");
            }
        }
        return use;
    }

    /**
     * How a spell is cast from a graveyard: {@code card}, the card that left {@code ownerId}'s graveyard as the cast
     * began, through the permission of kind {@code kind}. It pays the alternative cost that permission names, and the
     * parts of a flashback cost other than its mana ({@code flashback}, {@code null} when there are none) with X
     * {@code xValue}: the life, the sacrifices of {@code sacrificeIds}, the taps of {@code tapIds} (harmonize's
     * creature too), the discards of {@code discards}, the exile of {@code graveyardExiles} from its caster's graveyard
     * (escape's too) and the counters removed from {@code counterIds} ({@link #paySourcePermissionCosts}). A cast
     * through the card's own graveyard cast ({@code ownCast}, its own or a granted mayhem) pays that option's
     * additional costs the same way: its life, its sacrifices and the permanents it exiles ({@code sacrificeIds}, in
     * the option's cost order), its discards, its graveyard exiles and its counters. A cast through a filtered
     * permission ({@code source}'s grant) pays that permission's additional costs so too (the attacker a sneak returns
     * among {@code sacrificeIds}, the cards its escape exiles as {@code graveyardExiles}); a sneak's spell enters
     * attacking {@code sneakAttackTargetId}, what the returned creature attacked (CR 702.190a).
     */
    private record GraveyardCastUse(CastSource.Graveyard source, Card card, GraveyardCastPermission.Kind kind,
                                    FlashbackCast flashback, int xValue, List<UUID> sacrificeIds, List<UUID> tapIds,
                                    List<Card> discards, List<Card> graveyardExiles, List<UUID> counterIds,
                                    GraveyardCast ownCast, CardType slotType, UUID sneakAttackTargetId)
            implements SourceCastUse {
        private GraveyardCastUse {
            sacrificeIds = List.copyOf(sacrificeIds);
            tapIds = List.copyOf(tapIds);
            discards = List.copyOf(discards);
            graveyardExiles = List.copyOf(graveyardExiles);
            counterIds = List.copyOf(counterIds);
        }

        /** One using no permanent type slot ({@code slotType}). */
        GraveyardCastUse(CastSource.Graveyard source, Card card, GraveyardCastPermission.Kind kind,
                         FlashbackCast flashback, int xValue, List<UUID> sacrificeIds, List<UUID> tapIds,
                         List<Card> discards, List<Card> graveyardExiles, List<UUID> counterIds,
                         GraveyardCast ownCast) {
            this(source, card, kind, flashback, xValue, sacrificeIds, tapIds, discards, graveyardExiles, counterIds,
                    ownCast, null, null);
        }

        /** One paying no cost but the alternative cost its permission names. */
        GraveyardCastUse(CastSource.Graveyard source, Card card, GraveyardCastPermission.Kind kind) {
            this(source, card, kind, null, 0, List.of(), List.of(), List.of(), List.of(), List.of(), null, null, null);
        }

        /** The filtered permission it uses ({@code source}'s grant), or {@code null} for another permission. */
        CastSpellsFromGraveyardPermission filteredPermission() {
            return kind == GraveyardCastPermission.Kind.FILTERED_PERMISSION
                    && source.grant() instanceof CastSpellsFromGraveyardPermission permission ? permission : null;
        }

        /**
         * The additional costs its permission adds, which {@code sacrificeIds} pays in order: the card's own graveyard
         * cast's or a filtered permission's; else {@code null}.
         */
        List<CastingCost> permissionCosts() {
            if (ownCast != null) {
                return ownCast.additionalCosts();
            }
            CastSpellsFromGraveyardPermission filtered = filteredPermission();
            return filtered == null ? null : filtered.additionalCosts();
        }

        /** The owner of the graveyard the card was cast from. */
        UUID ownerId() {
            return source.ownerId();
        }

        /** The separate life payments its permission's costs make (CR 119.4). */
        int lifePayments() {
            List<CastingCost> costs = permissionCosts();
            if (costs != null) {
                return (int) costs.stream()
                        .filter(cost -> cost instanceof LifeCastingCost life && life.amount() > 0).count();
            }
            return flashback != null && flashback.getCost(LifeCastingCost.class)
                    .map(LifeCastingCost::amount).orElse(0) > 0 ? 1 : 0;
        }

        /**
         * The permanents its permission's costs sacrifice: {@code sacrificeIds} less those an own cast or a filtered
         * permission exiles or returns.
         */
        List<UUID> sacrificedIds() {
            List<CastingCost> costs = permissionCosts();
            if (costs == null) {
                return sacrificeIds;
            }
            List<UUID> sacrificed = new ArrayList<>();
            int index = 0;
            for (CastingCost cost : costs) {
                if (cost instanceof SacrificePermanentsCost sacrifice) {
                    for (int i = 0; i < sacrifice.count() && index < sacrificeIds.size(); i++) {
                        sacrificed.add(sacrificeIds.get(index++));
                    }
                } else if (cost instanceof ExilePermanentCastingCost) {
                    index++;
                } else if (cost instanceof ReturnPermanentsCost returned) {
                    index += returned.count();
                }
            }
            return sacrificed;
        }

        /** Whether its permission's costs include X (CR 107.3b): X sacrifices, discards, exiles or counters. */
        boolean costsIncludeX() {
            return flashback != null && flashback.costs().stream().anyMatch(cost ->
                    cost instanceof SacrificeXPermanentsCastingCost || cost instanceof DiscardXCardsCastingCost
                            || cost instanceof ExileXCardsFromGraveyardCastingCost
                            || cost instanceof RemoveXCountersFromControlledPermanentsCastingCost);
        }

        /** Whether an effect's permission for this one card lets it be cast without paying its mana cost. */
        @Override
        public boolean freePlay() {
            return kind == GraveyardCastPermission.Kind.CARD_PERMISSION
                    && source.grant() instanceof GameData.GraveyardCardCastPermission grant
                    && grant.withoutPayingManaCost();
        }

        @Override
        public int counterCost() {
            return 0;
        }

        @Override
        public List<UUID> counterPermanentIds() {
            return List.of();
        }

        @Override
        public List<CounterType> counterKinds() {
            return List.of();
        }
    }

    /**
     * Checks that {@code player} may cast {@code face}, the characteristics their card from a graveyard is cast with,
     * now: the card left the graveyard as the cast began (its permission was checked there,
     * {@link #checkGraveyardCastPermission}), and the spell-casting restrictions and the spell's timing allow it
     * (CR 702.34a: flashback changes only where the card is cast from).
     */
    private GraveyardCastUse checkGraveyardCast(GameData gameData, Player player, CastSource.Graveyard source,
                                                Card face, int xValue, CastRequest request,
                                                Runnable checkCastLegality) {
        UUID playerId = player.getId();
        Card card = gameData.castSourceGraveyardCard;
        if (card == null || !card.getId().equals(source.cardId())) {
            throw new IllegalStateException("Card is not in the graveyard");
        }
        face = selectedSplitModeCharacteristics(face, request.xValue());
        checkCastLegality.run();
        GraveyardCastPermission.Kind kind = GraveyardCastPermission.Kind.fromId(source.permissionId())
                .orElseThrow(() -> new IllegalStateException("Unknown graveyard cast permission"));
        FlashbackCast flashback = kind == GraveyardCastPermission.Kind.FLASHBACK
                ? card.effectiveFlashbackCast().filter(option -> !option.costs().stream()
                        .allMatch(ManaCastingCost.class::isInstance)).orElse(null)
                : null;
        if (kind == GraveyardCastPermission.Kind.JUMP_START || kind == GraveyardCastPermission.Kind.RETRACE) {
            return checkGraveyardDiscardPermission(gameData, player, source, card, face, kind, request);
        }
        if (kind == GraveyardCastPermission.Kind.GRAVEYARD_CAST) {
            return checkOwnGraveyardCastCosts(gameData, player, source, card, face, request);
        }
        if (isHarmonize(kind)) {
            // Up to one untapped creature its caster controls, chosen as the harmonize cost is (CR 702.180b).
            List<UUID> tapIds = CastCosts.objectsFor(castCosts.permissionCosts(gameData, playerId, face, source),
                    request.costPayments(), CastCosts.HarmonizeTap.class).permanents();
            validateHarmonizeTapCost(gameData, player, tapIds);
            return new GraveyardCastUse(source, card, kind, null, 0, List.of(), tapIds, List.of(),
                    List.of(), List.of(), null);
        }
        if (kind == GraveyardCastPermission.Kind.PERMANENT_CAST) {
            return new GraveyardCastUse(source, card, kind, null, 0, List.of(), List.of(), List.of(), List.of(),
                    List.of(), null, permanentTypeSlot(gameData, source, card, request.chosenGraveyardType()), null);
        }
        if (kind == GraveyardCastPermission.Kind.FILTERED_PERMISSION) {
            return checkFilteredPermissionCosts(gameData, player, source, card, face, xValue, request);
        }
        if (kind == GraveyardCastPermission.Kind.CARD_PERMISSION || kind == GraveyardCastPermission.Kind.PLAY_PERMISSION) {
            return checkGrantRiderCosts(gameData, player, source, card, kind, request);
        }
        if (flashback == null) {
            return new GraveyardCastUse(source, card, kind);
        }
        return checkFlashbackPermissionCosts(gameData, player, source, card, face, flashback, xValue, request);
    }

    /**
     * Checks, before anything is paid (CR 601.2h), the parts of {@code card}'s flashback cost other than its mana that
     * {@code request} pays with X {@code xValue}: the life can be paid, and the objects it names (each keyed to its
     * part, {@link CastCosts#permissionCosts}) are the ones the cost takes. A single sacrifice or a single discard (of
     * a spell that targets nothing) that it leaves unnamed stops the cast to ask for it ({@link
     * #unnamedSourceCastCost}).
     */
    private GraveyardCastUse checkFlashbackPermissionCosts(GameData gameData, Player player,
                                                           CastSource.Graveyard source, Card card, Card face,
                                                           FlashbackCast flashback, int xValue, CastRequest request) {
        UUID playerId = player.getId();
        List<CastCosts.PayableCost> parts = castCosts.permissionCosts(gameData, playerId, face, source);
        List<CostPayment> payments = request.costPayments();
        List<UUID> sacrificeIds = CastCosts.objectsFor(parts, payments, SacrificePermanentsCost.class,
                SacrificeXPermanentsCastingCost.class).permanents();
        List<Integer> discardIndices = CastCosts.objectsFor(parts, payments, DiscardCardCastingCost.class,
                DiscardXCardsCastingCost.class).handCards();
        UnnamedCastCost unnamed = unnamedPermissionCost(gameData, playerId, face, parts, sacrificeIds,
                discardIndices, "with flashback");
        if (unnamed != null) {
            throw new CastStoppedForUnnamedCost(unnamed);
        }
        if (flashback.getCost(LifeCastingCost.class).isPresent()
                && !castingCostService.canPayFlashbackLifeCost(gameData, playerId, flashback)) {
            throw new IllegalStateException("Cannot pay flashback life cost");
        }
        validateFlashbackPermanentSacrificeCosts(gameData, player, Optional.of(flashback), xValue, null,
                sacrificeIds);
        List<UUID> tapIds = CastCosts.objectsFor(parts, payments, TapUntappedPermanentsCost.class).permanents();
        UnnamedCastCost unnamedTap = tapIds.isEmpty() ? unnamedFlashbackTap(gameData, playerId, face, parts) : null;
        if (unnamedTap != null) {
            throw new CastStoppedForUnnamedCost(unnamedTap);
        }
        validateFlashbackTapCost(gameData, playerId, flashback, tapIds);
        validateFlashbackDiscardCost(gameData, player, card, flashback, xValue, null, discardIndices);
        List<Integer> exileIndices = CastCosts.objectsFor(parts, payments, ExileXCardsFromGraveyardCastingCost.class)
                .graveyardCards();
        validateFlashbackGraveyardExileCost(gameData, player, card, null, -1, Optional.of(flashback), xValue,
                exileIndices);
        RemoveXCountersFromControlledPermanentsCastingCost counterCost =
                flashback.getCost(RemoveXCountersFromControlledPermanentsCastingCost.class).orElse(null);
        List<UUID> counterIds = CastCosts.objectsFor(parts, payments,
                RemoveXCountersFromControlledPermanentsCastingCost.class).permanents();
        if (counterCost != null) {
            additionalSpellCostService.validateRemoveXCountersFromControlledPermanentsCost(gameData, player, card,
                    counterCost, xValue, counterIds);
        }
        List<Card> hand = gameData.playerHands.getOrDefault(playerId, List.of());
        List<Card> graveyard = gameData.playerGraveyards.getOrDefault(playerId, List.of());
        boolean discards = !flashback.getCosts(DiscardCardCastingCost.class).isEmpty()
                || flashback.getCost(DiscardXCardsCastingCost.class).isPresent();
        boolean exiles = flashback.getCost(ExileXCardsFromGraveyardCastingCost.class).isPresent();
        boolean sacrifices = !flashback.getCosts(SacrificePermanentsCost.class).isEmpty()
                || !flashback.getCosts(SacrificeXPermanentsCastingCost.class).isEmpty();
        return new GraveyardCastUse(source, card, GraveyardCastPermission.Kind.FLASHBACK, flashback,
                xValue, sacrifices ? sacrificeIds : List.of(),
                flashback.getCost(TapUntappedPermanentsCost.class).isPresent() ? tapIds : List.of(),
                discards ? discardIndices.stream().map(hand::get).toList() : List.of(),
                exiles ? exileIndices.stream().map(graveyard::get).toList() : List.of(),
                counterCost != null ? counterIds : List.of(), null);
    }

    /**
     * Checks, before anything is paid (CR 601.2h), what a cast of {@code card} as {@code face} with X {@code xValue}
     * through the filtered graveyard permission {@code source} grants (Lurrus, Kess, Underworld Breach, Ninja Teen)
     * takes: the spell with its announced X still matches the permission's filter, as its mana value on the stack
     * counts X (CR 202.3e; Lurrus's ruling); life equal to its mana value paid rather than its mana cost can be paid
     * and leaves X 0 (CR 107.3b); the permission's additional costs are payable with the objects {@code request} names
     * (each keyed to its part, {@link CastCosts#permissionCosts}); its escape exiles the named number of other cards
     * from its caster's graveyard (CR 702.138a); and a sneak returns an unblocked attacker whose attack the spell joins
     * (CR 702.190a).
     */
    private GraveyardCastUse checkFilteredPermissionCosts(GameData gameData, Player player,
                                                          CastSource.Graveyard source, Card card, Card face,
                                                          int xValue, CastRequest request) {
        UUID playerId = player.getId();
        if (!(source.grant() instanceof CastSpellsFromGraveyardPermission permission)) {
            throw new IllegalStateException("Card cannot be cast from graveyard");
        }
        ManaCost manaCost = gameData.manaCostOf(face);
        boolean hasX = manaCost != null && manaCost.hasX();
        boolean payingLife = permission.alternateCost() instanceof PayLifeEqualToSpellManaValueCost;
        if (payingLife && hasX && xValue != 0) {
            throw new IllegalStateException("X must be 0 when paying life instead of the mana cost");
        }
        if (payingLife && (gameData.getLife(playerId) < gameData.manaValueOf(face)
                || !gameQueryService.canPlayerLoseLife(gameData, playerId)
                || !gameQueryService.canPayLifeForCosts(gameData))) {
            throw new IllegalStateException("Cannot pay life alternative cost");
        }
        if (hasX && xValue > 0) {
            Card spellWithAnnouncedX = face.createRuntimeCopy();
            spellWithAnnouncedX.setManaCost(gameData.baseManaCostOf(face).replace("{X}", "{" + xValue + "}"));
            Permanent granting = source.grantSourceId() == null ? null
                    : gameQueryService.findPermanentById(gameData, source.grantSourceId());
            if (!predicateEvaluationService.matchesCardPredicate(spellWithAnnouncedX, permission.filter(),
                    granting == null ? null : granting.getOriginalCard().getId(), gameData,
                    source.ownerId() == null ? playerId : source.ownerId(),
                    granting == null ? null : granting.getId(), null)) {
                throw new IllegalStateException(
                        "The announced X makes the spell ineligible for this graveyard permission");
            }
        }
        List<CastingCost> costs = permission.additionalCosts();
        List<CastCosts.PayableCost> parts = castCosts.permissionCosts(gameData, playerId, face, source);
        List<UUID> permanentIds = CastCosts.objectsFor(parts, request.costPayments(), SacrificePermanentsCost.class,
                ExilePermanentCastingCost.class, ReturnPermanentsCost.class).permanents();
        List<Integer> discardIndices = CastCosts.objectsFor(parts, request.costPayments(),
                DiscardCardCastingCost.class).handCards();
        if (!costs.isEmpty()) {
            validateGraveyardCastAdditionalCosts(gameData, player, costs, null, discardIndices,
                    permanentIds.isEmpty() ? null : permanentIds.getFirst(),
                    permanentIds.isEmpty() ? List.of() : permanentIds.subList(1, permanentIds.size()));
        }
        List<Card> graveyard = gameData.playerGraveyards.getOrDefault(playerId, List.of());
        List<Card> exiles = List.of();
        if (permission.additionalGraveyardExileCount() > 0) {
            exiles = validateEscapeExileCost(gameData, player, card, List.of(), -1,
                    permission.additionalGraveyardExileCount(), null,
                    CastCosts.objectsFor(parts, request.costPayments(), CastCosts.EscapeExile.class).graveyardCards())
                    .stream().map(graveyard::get).toList();
        }
        UUID sneakAttackTargetId = null;
        if (permission.sneak()) {
            sneakAttackTargetId = findSneakAttackTargetId(gameData,
                    permanentIds.isEmpty() ? null : permanentIds.getFirst());
            if (sneakAttackTargetId == null) {
                throw new IllegalStateException("Sneak requires an attacking creature with a legal attack target");
            }
        }
        List<Card> hand = gameData.playerHands.getOrDefault(playerId, List.of());
        boolean discards = costs.stream().anyMatch(DiscardCardCastingCost.class::isInstance);
        return new GraveyardCastUse(source, card, GraveyardCastPermission.Kind.FILTERED_PERMISSION, null, xValue,
                permanentIds, List.of(), discards ? discardIndices.stream().map(hand::get).toList() : List.of(),
                exiles, List.of(), null, null, sneakAttackTargetId);
    }

    /**
     * Checks, before anything is paid (CR 601.2h), the costs the grant of {@code source} (an effect's permission for
     * {@code card}, or the turn's play permission) adds to the cast through it, of kind {@code kind}: the other cards
     * an escape exiles from its caster's graveyard (CR 702.138a) and the forage the play permission adds (a Food
     * sacrificed or three graveyard cards exiled, CR 701.61a), with the objects {@code request} names (keyed to its
     * part, {@link CastCosts#permissionCosts}). Mana is spendable on the spell as the grant lets it be (CR 118.14).
     */
    private GraveyardCastUse checkGrantRiderCosts(GameData gameData, Player player, CastSource.Graveyard source,
                                                  Card card, GraveyardCastPermission.Kind kind, CastRequest request) {
        UUID playerId = player.getId();
        if (graveyardManaSpending(source).isAny()) {
            manaSpendRules.allowForCast(gameData, playerId,
                    ManaSpendPermissions.of(AnyManaSpending.AS_THOUGH_ANY_COLOR));
        }
        List<Card> graveyard = gameData.playerGraveyards.getOrDefault(playerId, List.of());
        CastCosts.PartObjects named = CastCosts.objectsFor(castCosts.permissionCosts(gameData, playerId, card, source),
                request.costPayments(), CastCosts.EscapeExile.class, CastCosts.Forage.class);
        List<Integer> exileIndices = named.graveyardCards();
        List<UUID> foodIds = List.of();
        List<Card> exiles = List.of();
        if (source.grant() instanceof GameData.GraveyardCardCastPermission grant
                && grant.additionalGraveyardExileCount() > 0) {
            exiles = validateEscapeExileCost(gameData, player, card, List.of(), -1,
                    grant.additionalGraveyardExileCount(), null, exileIndices).stream().map(graveyard::get).toList();
        }
        if (source.grant() instanceof GameData.GraveyardCastFilterPermission grant && grant.additionalCost() != null) {
            UUID foodId = named.permanents().isEmpty() ? null : named.permanents().getFirst();
            additionalSpellCostService.validateForageCost(gameData, player, card, grant.additionalCost(),
                    forageSelection(foodId, exileIndices), -1);
            foodIds = foodId == null ? List.of() : List.of(foodId);
            exiles = foodId == null ? exileIndices.stream().map(graveyard::get).toList() : List.of();
        }
        return new GraveyardCastUse(source, card, kind, null, 0, foodIds, List.of(), List.of(), exiles, List.of(),
                null);
    }

    /** The forage a cast pays: sacrificing the Food {@code foodId}, else exiling the graveyard cards {@code exiles}. */
    private static AdditionalSpellCostService.CostSelection forageSelection(UUID foodId, List<Integer> exiles) {
        return new AdditionalSpellCostService.CostSelection(foodId, foodId == null ? exiles : List.of(), null, null, 0,
                -1, List.of(), null, null, List.of(), List.of(), null);
    }

    /**
     * How the grant of the graveyard cast {@code source} lets mana be spent on the spell: of any type for an effect's
     * permission that says so, as its play permission says for the turn's play permission (CR 118.14).
     */
    private static AnyManaSpending graveyardManaSpending(CastSource.Graveyard source) {
        if (source.grant() instanceof GameData.GraveyardCardCastPermission grant) {
            return grant.anyManaType() ? AnyManaSpending.ANY_TYPE : AnyManaSpending.NONE;
        }
        return source.grant() instanceof GameData.GraveyardCastFilterPermission grant ? grant.manaSpending()
                : AnyManaSpending.NONE;
    }

    /**
     * The permanent type of {@code card} whose slot a cast through a permanent's "cast a permanent spell of each
     * permanent type from your graveyard" ({@code source}'s grant source, Muldrotha) uses this turn: {@code chosen}, a
     * nonland permanent type of the card whose slot is still unused, else the first such type the card has.
     */
    private static CardType permanentTypeSlot(GameData gameData, CastSource.Graveyard source, Card card,
                                              CardType chosen) {
        Set<CardType> used = gameData.permanentTypesCastFromGraveyardThisTurn
                .getOrDefault(source.grantSourceId(), Set.of());
        if (chosen != null) {
            if (!card.hasType(chosen) || !chosen.isPermanentType() || chosen == CardType.LAND
                    || used.contains(chosen)) {
                throw new IllegalStateException("Invalid chosen graveyard type: " + chosen);
            }
            return chosen;
        }
        return Stream.concat(Stream.of(card.getType()), card.getAdditionalTypes().stream())
                .filter(type -> type != null && type.isPermanentType() && type != CardType.LAND
                        && !used.contains(type))
                .findFirst().orElse(null);
    }

    /**
     * Checks, before anything is paid (CR 601.2h), the additional costs of {@code card}'s own graveyard cast (its own
     * or a granted mayhem, {@link #ownGraveyardCastOption}) that {@code request} pays: the life can be paid, and the
     * objects it names (each keyed to its part, {@link CastCosts#permissionCosts}) are the ones the costs take: the
     * permanents it sacrifices or exiles, the cards it discards, the cards it exiles from its caster's graveyard
     * (counted after the card left it) and the creatures it removes counters from. A single sacrifice, or a single
     * discard of a spell ({@code face}) that targets nothing, that it leaves unnamed stops the cast to ask for it
     * ({@link #unnamedPermissionCost}).
     */
    private GraveyardCastUse checkOwnGraveyardCastCosts(GameData gameData, Player player,
                                                        CastSource.Graveyard source, Card card, Card face,
                                                        CastRequest request) {
        UUID playerId = player.getId();
        GraveyardCast option = ownGraveyardCastOption(gameData, playerId, card)
                .orElseThrow(() -> new IllegalStateException("Card cannot be cast from graveyard"));
        List<CastCosts.PayableCost> parts = castCosts.permissionCosts(gameData, playerId, face, source);
        List<CostPayment> payments = request.costPayments();
        List<UUID> permanentIds = CastCosts.objectsFor(parts, payments, SacrificePermanentsCost.class,
                ExilePermanentCastingCost.class).permanents();
        List<Integer> discardIndices = CastCosts.objectsFor(parts, payments, DiscardCardCastingCost.class)
                .handCards();
        List<Integer> exileIndices = CastCosts.objectsFor(parts, payments, ExileNCardsFromGraveyardCastingCost.class)
                .graveyardCards();
        List<UUID> counterIds = CastCosts.objectsFor(parts, payments,
                RemoveCountersFromControlledCreaturesCastingCost.class).permanents();
        UnnamedCastCost unnamed = option.getCosts(ExilePermanentCastingCost.class).isEmpty()
                ? unnamedPermissionCost(gameData, playerId, face, parts, permanentIds, discardIndices,
                        "from the graveyard")
                : null;
        if (unnamed != null) {
            throw new CastStoppedForUnnamedCost(unnamed);
        }
        validateGraveyardCastAdditionalCosts(gameData, playerId, card, option, null, discardIndices, exileIndices);
        validateGraveyardCastPermanentSacrificeCosts(gameData, player, card, option, null, permanentIds, List.of());
        RemoveCountersFromControlledCreaturesCastingCost counterCost =
                option.getCost(RemoveCountersFromControlledCreaturesCastingCost.class).orElse(null);
        if (counterCost != null) {
            additionalSpellCostService.validateRemoveCountersFromControlledCreaturesCost(gameData, player, card,
                    counterCost, counterIds);
        }
        List<Card> hand = gameData.playerHands.getOrDefault(playerId, List.of());
        List<Card> graveyard = gameData.playerGraveyards.getOrDefault(playerId, List.of());
        return new GraveyardCastUse(source, card, GraveyardCastPermission.Kind.GRAVEYARD_CAST, null, 0,
                permanentIds, List.of(),
                option.getCosts(DiscardCardCastingCost.class).isEmpty() ? List.of()
                        : discardIndices.stream().map(hand::get).toList(),
                option.getCost(ExileNCardsFromGraveyardCastingCost.class).isPresent()
                        ? exileIndices.stream().map(graveyard::get).toList() : List.of(),
                counterCost != null ? counterIds : List.of(), option);
    }

    /**
     * Checks, before anything is paid (CR 601.2h), the card {@code request} discards for jump-start (any card,
     * CR 702.133a) or retrace (a land card, CR 702.81a), the additional cost of a cast of {@code card} through
     * {@code kind}. A spell ({@code face}) that targets nothing and names no card stops to ask for it when one can pay
     * it ({@link #unnamedSourceCastCost}).
     */
    private GraveyardCastUse checkGraveyardDiscardPermission(GameData gameData, Player player,
                                                             CastSource.Graveyard source, Card card, Card face,
                                                             GraveyardCastPermission.Kind kind, CastRequest request) {
        List<CastCosts.PayableCost> parts = castCosts.permissionCosts(gameData, player.getId(), face, source);
        List<Integer> named = CastCosts.objectsFor(parts, request.costPayments(), CastCosts.PermissionDiscard.class)
                .handCards();
        List<Card> hand = gameData.playerHands.getOrDefault(player.getId(), List.of());
        if (named.isEmpty() && !EffectResolution.needsTarget(face)
                && !EffectResolution.needsSpellTarget(face.getCastingCostsAndSpellEffects())) {
            List<Integer> candidates = java.util.stream.IntStream.range(0, hand.size()).boxed()
                    .filter(index -> kind == GraveyardCastPermission.Kind.JUMP_START
                            || hand.get(index).hasType(CardType.LAND))
                    .toList();
            if (!candidates.isEmpty()) {
                throw new CastStoppedForUnnamedCost(new UnnamedCastCost(parts.getFirst().key(), List.of(),
                        candidates, "Choose a card to discard to cast " + face.getName() + " with "
                        + kind.label().toLowerCase(java.util.Locale.ROOT) + "."));
            }
        }
        Integer index = named.size() == 1 ? named.getFirst() : null;
        if (kind == GraveyardCastPermission.Kind.JUMP_START) {
            validateJumpStartDiscardCost(gameData, player, card, index);
        } else {
            additionalSpellCostService.validateRetraceDiscardCost(gameData, player, card, index);
        }
        return new GraveyardCastUse(source, card, kind, null, 0, List.of(), List.of(),
                List.of(hand.get(index)), List.of(), List.of(), null);
    }

    /**
     * The single permanent a flashback cost of {@code face} taps ("tap an untapped [permanent] you control") when the
     * cast names none, to be asked of its caster {@code playerId} among the untapped ones that match (CR 601.2b), under
     * the key of its part among the permission's {@code parts}; else {@code null}.
     */
    private UnnamedCastCost unnamedFlashbackTap(GameData gameData, UUID playerId, Card face,
                                                List<CastCosts.PayableCost> parts) {
        CastCosts.PayableCost part = parts.stream()
                .filter(candidate -> candidate.cost() instanceof TapUntappedPermanentsCost tap && tap.count() == 1)
                .findFirst().orElse(null);
        if (part == null) {
            return null;
        }
        TapUntappedPermanentsCost tap = (TapUntappedPermanentsCost) part.cost();
        List<UUID> candidates = gameData.playerBattlefields.getOrDefault(playerId, List.of()).stream()
                .filter(permanent -> !permanent.isTapped() && predicateEvaluationService.matchesPermanentPredicate(
                        permanent, tap.filter(), FilterContext.of(gameData).withSourceControllerId(playerId)))
                .map(Permanent::getId).toList();
        return candidates.isEmpty() ? null : new UnnamedCastCost(part.key(), candidates, List.of(),
                "Choose a permanent to tap to cast " + face.getName() + " with flashback.");
    }

    /**
     * The single sacrifice, or the single discard of a spell ({@code face}) that targets nothing, among the costs of a
     * graveyard permission ({@code parts}: a flashback cost, the card's own graveyard cast) that the cast leaves
     * unnamed ({@code sacrificeIds}, {@code discardIndices} empty), when some object can pay it, under the key of its
     * part; else {@code null}. The cast must name it (CR 601.2b), so it stops before anything is paid to ask for it;
     * the prompt says the spell is cast {@code how}.
     */
    private UnnamedCastCost unnamedPermissionCost(GameData gameData, UUID playerId, Card face,
                                                  List<CastCosts.PayableCost> parts, List<UUID> sacrificeIds,
                                                  List<Integer> discardIndices, String how) {
        List<CastCosts.PayableCost> sacrifices = parts.stream()
                .filter(part -> part.cost() instanceof SacrificePermanentsCost).toList();
        if (sacrificeIds.isEmpty() && sacrifices.size() == 1
                && ((SacrificePermanentsCost) sacrifices.getFirst().cost()).count() == 1
                && parts.stream().noneMatch(part -> part.cost() instanceof SacrificeXPermanentsCastingCost)) {
            SacrificePermanentsCost sacrifice = (SacrificePermanentsCost) sacrifices.getFirst().cost();
            List<UUID> candidates = gameData.playerBattlefields.getOrDefault(playerId, List.of()).stream()
                    .filter(permanent -> predicateEvaluationService.matchesPermanentPredicate(permanent,
                            sacrifice.filter(), FilterContext.of(gameData).withSourceControllerId(playerId))
                            && gameQueryService.canChooseToSacrificeForCosts(gameData, permanent))
                    .map(Permanent::getId).toList();
            return candidates.isEmpty() ? null : new UnnamedCastCost(sacrifices.getFirst().key(), candidates,
                    List.of(), "Choose a permanent to sacrifice to cast " + face.getName() + " " + how + ".");
        }
        List<CastCosts.PayableCost> discards = parts.stream()
                .filter(part -> part.cost() instanceof DiscardCardCastingCost).toList();
        if (discardIndices.isEmpty() && discards.size() == 1
                && ((DiscardCardCastingCost) discards.getFirst().cost()).count() == 1
                && parts.stream().noneMatch(part -> part.cost() instanceof DiscardXCardsCastingCost)
                && !EffectResolution.needsTarget(face)
                && !EffectResolution.needsSpellTarget(face.getCastingCostsAndSpellEffects())) {
            CardPredicate predicate = ((DiscardCardCastingCost) discards.getFirst().cost()).predicate();
            List<Card> hand = gameData.playerHands.getOrDefault(playerId, List.of());
            List<Integer> indices = java.util.stream.IntStream.range(0, hand.size()).boxed()
                    .filter(index -> predicate == null || predicateEvaluationService.matchesCardPredicate(
                            hand.get(index), predicate, hand.get(index).getId(), gameData))
                    .toList();
            return indices.isEmpty() ? null : new UnnamedCastCost(discards.getFirst().key(), List.of(), indices,
                    "Choose a card to discard to cast " + face.getName() + " " + how + ".");
        }
        return null;
    }

    /**
     * Completes the move of {@code use}'s card from its graveyard to the stack as {@code spell}, just put there: the card
     * is a new object (CR 400.7), its zone of origin and owner (CR 108.3) are stamped, and a spell cast with flashback or
     * jump-start is exiled instead of going anywhere else when it leaves the stack (CR 702.34a, 702.133a); one cast with
     * retrace isn't (CR 702.81a). One cast with disturb is marked so, its back face being exiled instead of going to a
     * graveyard as its own text says.
     */
    private void stampGraveyardCast(GameData gameData, UUID playerId, StackEntry spell, GraveyardCastUse use) {
        gameData.forgetGraveyardCastCard();
        stampGraveyardPermissionUse(gameData, playerId, spell, use);
        permanentRemovalService.completeGraveyardDeparture(gameData, use.ownerId(), use.card());
        if (spell.getPhysicalCard() == null) {
            spell.setPhysicalCard(use.card());
        }
        spell.setSourceZone(Zone.GRAVEYARD);
        if (!playerId.equals(use.ownerId())) {
            spell.setOwnerIdOverride(use.ownerId());
        }
        if (use.kind() == GraveyardCastPermission.Kind.DISTURB) {
            spell.setCastWithDisturb(true);
        } else if (use.kind() == GraveyardCastPermission.Kind.GRAVEYARD_CAST) {
            stampOwnGraveyardCast(gameData, spell, use);
        } else {
            spell.setCastWithFlashback(paysFlashbackCost(use.kind())
                    || use.kind() == GraveyardCastPermission.Kind.JUMP_START
                    || isHarmonize(use.kind()));
        }
    }

    /**
     * Uses up, as the cast of {@code spell} from a graveyard completes, the permission it used ({@code use}), and stamps
     * the spell with that permission's riders; a cast that stops or fails before this uses nothing (CR 601.2i, 734.1).
     * An effect's permission for this one card ends, may exile the spell instead of putting it into a graveyard, and
     * may have its source gain the card's activated abilities; the turn's "you may play [cards] from your graveyard"
     * permission puts its counters and subtype on a permanent spell, exiles an instant or sorcery spell instead of
     * putting it into a graveyard and has a permanent enter tapped as it says, and a single-use one ends; Muldrotha's
     * permission uses the slot of the permanent type the spell was cast as; one cast through Bösium Strip's permission is
     * exiled instead of being put into a graveyard. These read the card's grants before it stops being the object in
     * the graveyard (CR 400.7).
     */
    private void stampGraveyardPermissionUse(GameData gameData, UUID playerId, StackEntry spell,
                                             GraveyardCastUse use) {
        Card card = use.card();
        boolean permanentSpell = card.getType() != null && card.getType().isPermanentType()
                && card.getType() != CardType.LAND;
        switch (use.kind()) {
            case CARD_PERMISSION -> {
                // Its source's "when you cast it" ability triggers once the spell has become cast (CR 601.2i).
                int stackBeforeRiders = gameData.stack.size();
                GameData.GraveyardCardCastPermission permission = consumeGraveyardCardCastPermission(gameData,
                        playerId, card, use.source().grant() instanceof GameData.GraveyardCardCastPermission grant
                                ? grant : null, gameData.graveyardCardCastGrants(card.getId()));
                deferSpellCastCostTriggers(gameData, stackBeforeRiders);
                if (permission != null && permission.exileInsteadOfGraveyard()) {
                    spell.setExileInsteadOfGraveyard(true);
                }
                if (use.source().grant() instanceof GameData.GraveyardCardCastPermission grant && grant.escape()) {
                    spell.setCastWithEscape(true);
                }
            }
            case TOP_OF_GRAVEYARD -> spell.setExileInsteadOfGraveyard(true);
            case PLAY_PERMISSION -> {
                if (use.source().grant() instanceof GameData.GraveyardCastFilterPermission permission) {
                    if (permanentSpell && permission.singleUse()) {
                        if (permission.entryCounterType() != null) {
                            spell.addEnteringCounters(permission.entryCounterType(), 1);
                        }
                        if (permission.grantedSubtype() != null) {
                            gameData.spellGrantedSubtypesOnEntry
                                    .computeIfAbsent(card.getId(), ignored -> ConcurrentHashMap.newKeySet())
                                    .add(permission.grantedSubtype());
                        }
                    }
                    if (permanentSpell && permission.enterWithCounter() != null
                            && permission.enterWithCounterCount() > 0) {
                        spell.setEnteringCounterCount(permission.enterWithCounter(),
                                permission.enterWithCounterCount());
                    }
                    if (!permanentSpell && permission.exileInsteadOfGraveyard()) {
                        spell.setExileInsteadOfGraveyard(true);
                    }
                    castingPermissionService.consumeGraveyardCastFilterPermission(gameData, permission);
                }
                if (permanentSpell && gameData.graveyardPlayEntersTapped(card.getId())) {
                    spell.setEntersTapped(true);
                }
            }
            case FILTERED_PERMISSION -> stampFilteredPermissionUse(gameData, playerId, spell, use);
            case PERMANENT_CAST -> {
                if (use.source().grantSourceId() != null && use.slotType() != null) {
                    gameData.permanentTypesCastFromGraveyardThisTurn
                            .computeIfAbsent(use.source().grantSourceId(), ignored -> ConcurrentHashMap.newKeySet())
                            .add(use.slotType());
                }
            }
            default -> {
            }
        }
    }

    /**
     * Uses up, as the cast of {@code spell} completes, the filtered permission {@code use} cast it through (a
     * once-each-turn permission of a permanent or plane is spent for the turn, CR 601.2i), and stamps the spell with
     * that permission's riders: cast with escape (CR 702.138c) or sneak, entering tapped and attacking what the
     * returned creature attacked (CR 702.190a), for an alternative cost; a permanent spell entering tapped or with
     * counters, gaining the permission's triggered ability or "exile it if it would leave the battlefield" (or
     * perpetually becoming a creature, Mischievous Lookout); an instant or sorcery exiled instead of being put into a
     * graveyard (Kess).
     */
    private void stampFilteredPermissionUse(GameData gameData, UUID playerId, StackEntry spell,
                                            GraveyardCastUse use) {
        CastSpellsFromGraveyardPermission permission = use.filteredPermission();
        if (permission == null) {
            return;
        }
        if (use.source().grantSourceId() != null) {
            castingPermissionService.markFilteredGraveyardPermissionUsed(gameData, playerId,
                    use.source().grantSourceId());
        }
        Card spellCard = spell.getCard();
        boolean permanentSpell = spellCard.getType() != null && spellCard.getType().isPermanentType()
                && spellCard.getType() != CardType.LAND;
        if (permission.escape()) {
            spell.setCastWithEscape(true);
        }
        if (permission.alternateManaCost() != null || permission.alternateCost() != null) {
            spell.setAlternateCost(true);
        }
        if (permission.sneak()) {
            spell.setSneak(true);
            spell.setEntersTapped(true);
            spell.setAttackedTargetId(use.sneakAttackTargetId());
        }
        if (!permanentSpell) {
            if (permission.exileAfterResolution()) {
                spell.setExileInsteadOfGraveyard(true);
            }
            return;
        }
        if (permission.entersTapped()) {
            spell.setEntersTapped(true);
        }
        if (permission.enterWithCounter() != null) {
            spell.setEnteringCounterCount(permission.enterWithCounter(), permission.enterWithCounterCount());
        }
        GrantTriggeredAbilityToCastSpellEffect grant = permission.entryTriggeredAbilityGrant();
        if (grant != null && grant.grantedEffect() instanceof PerpetuallyBecomeCreatureEffect become) {
            // The change is made as the spell is cast, so it stays with the card if the spell is countered.
            PerpetuallyBecomeCreatureEffectHandler.become(gameData, use.card().getId(), become.power(),
                    become.toughness(), become.subtype());
        } else if (grant != null) {
            spell.addPersistentAbilityOnEntry(grant.grantedAbility());
        }
        if (permission.exileIfLeavesBattlefield()) {
            spell.addPersistentAbilityOnEntry(ExileIfLeavesBattlefieldEffect.ability());
        }
    }

    /**
     * Stamps {@code spell}, cast from a graveyard through its card's own graveyard cast ({@code use}), with what that
     * cast is: escaped, with the cards its escape cost exiled (CR 702.138b); exiled rather than put anywhere else when
     * the option says so; a blitz when it pays the card's blitz cost (CR 702.152a); with warp when the card has it
     * (CR 702.185a).
     */
    private static void stampOwnGraveyardCast(GameData gameData, StackEntry spell, GraveyardCastUse use) {
        GraveyardCast option = use.ownCast();
        spell.setCastWithEscape(option.escape());
        spell.setEscapeExiledCardIds(use.graveyardExiles().stream().map(Card::getId).toList());
        if (option.exileAfterResolution()) {
            spell.setExileInsteadOfGraveyard(true);
        }
        String alternativeManaCost = ownGraveyardCastManaCost(gameData, use.card(), option);
        if (alternativeManaCost != null) {
            spell.setAlternativeCost(graveyardAlternativeCostKind(use.card(), alternativeManaCost));
        }
        spell.setCastWithWarp(use.card().hasKeyword(Keyword.WARP));
    }

    /**
     * How a spell cast from outside the game uses what lets it be cast from there: {@code card}, the card in
     * {@code ownerId}'s sideboard, which leaves it as the cast completes. It pays its own costs.
     */
    private record OutsideGameCastUse(Card card, String priceManaCost, UUID ownerId) implements SourceCastUse {
        @Override
        public boolean freePlay() {
            return priceManaCost != null;
        }

        @Override
        public String replacementManaCost() {
            return priceManaCost;
        }

        @Override
        public int counterCost() {
            return 0;
        }

        @Override
        public List<UUID> counterPermanentIds() {
            return List.of();
        }

        @Override
        public List<CounterType> counterKinds() {
            return List.of();
        }
    }

    /**
     * Checks that {@code player} may cast {@code face}, the characteristics their card outside the game is cast with,
     * now: a permission to play it from outside the game this turn, or an effect that lets them cast it while it
     * resolves (CR 608.2g), and the spell-casting restrictions; a player's own cast meets its timing too.
     */
    private OutsideGameCastUse checkOutsideGameCast(GameData gameData, Player player, CastSource.OutsideGame source,
                                                    Card face, int xValue, CastRequest request,
                                                    Runnable checkCastLegality) {
        UUID playerId = player.getId();
        UUID ownerId = source.sideboardOwner(playerId);
        Card card = outsideGameCard(gameData, ownerId, source.cardId());
        if (card == null) {
            throw new IllegalStateException("Card not found outside the game");
        }
        boolean resolution = source.resolution() != null;
        // A cast an effect makes while it resolves has that effect as its permission (CR 608.2g).
        if (!resolution && !gameData.mayPlayFromOutsideGame(source.cardId())) {
            throw new IllegalStateException("No permission to play this card from outside the game");
        }
        // A split card is judged by the half the cast chooses (CR 709.3a).
        face = selectedSplitModeCharacteristics(face, request.xValue());
        checkCastLegality.run();
        String priceManaCost = resolution ? source.resolution().replacementManaCost() : null;
        if (priceManaCost != null && !priceIncludesX(priceManaCost) && xValue != 0
                && gameData.manaCostOf(face) != null && gameData.manaCostOf(face).hasX()) {
            throw new IllegalStateException("X must be 0 when the spell's mana cost isn't paid");
        }
        return new OutsideGameCastUse(card, priceManaCost, ownerId);
    }

    /**
     * How a spellmorph card is cast from the battlefield: {@code permanent}, the face-down permanent it is, leaves the
     * battlefield as the cast completes. It pays its mana cost.
     */
    private record BattlefieldCastUse(Permanent permanent) implements SourceCastUse {
        @Override
        public boolean freePlay() {
            return false;
        }

        @Override
        public int counterCost() {
            return 0;
        }

        @Override
        public List<UUID> counterPermanentIds() {
            return List.of();
        }

        @Override
        public List<CounterType> counterKinds() {
            return List.of();
        }
    }

    /**
     * Checks that {@code player} may cast {@code face}, the instant or sorcery card of the face-down spellmorph
     * permanent they control, from the battlefield now: the permanent still has its spellmorph ability, and the
     * spell-casting restrictions and the spell's timing allow it.
     */
    private BattlefieldCastUse checkBattlefieldCast(GameData gameData, Player player, CastSource.Battlefield source,
                                                    Card face, int xValue) {
        UUID playerId = player.getId();
        Permanent permanent = gameQueryService.findPermanentById(gameData, source.permanentId());
        if (permanent == null || !permanent.isFaceDown()
                || !gameData.playerBattlefields.getOrDefault(playerId, List.of()).contains(permanent)) {
            throw new IllegalStateException("Permanent is not a face-down permanent you control");
        }
        Card card = permanent.getCard();
        if (!card.isSpellmorph() || (!card.hasType(CardType.INSTANT) && !card.hasType(CardType.SORCERY))) {
            throw new IllegalStateException("Card does not have spellmorph");
        }
        if (gameQueryService.hasLostAllAbilities(gameData, permanent)) {
            throw new IllegalStateException("Permanent has lost its spellmorph ability");
        }
        return new BattlefieldCastUse(permanent);
    }

    /**
     * The kinds of counter a permission's counter-removal cost of {@code counterCost} removes from
     * {@code counterIds}, as far as {@code request} chose them; a kind still to be chosen stops the cast to ask for it
     * (CR 601.2h).
     */
    private List<CounterType> sourceCounterKinds(GameData gameData, Player player, Card face, int counterCost,
                                                 List<UUID> counterIds, CastRequest request) {
        validateExileCounterCost(gameData, player, face, counterCost, counterIds);
        if (counterCost <= 0) {
            return List.of();
        }
        CounterKindStep step = nextCounterKindStep(gameData, counterIds, request.chosenCounterTypes());
        if (step.promptPermanent() != null) {
            throw new CastStoppedForCounterKind(step);
        }
        return step.chosen();
    }

    /**
     * How a spell cast from exile through the hand's cast pipeline uses the permissions that let it be cast from there:
     * {@code entry} is the card's exile entry, {@code zone} the zone it is cast from (exile, or a copy's creation zone,
     * CR 707.12); the permissions it uses up as the cast completes ({@code directPermission}, a free cast from a
     * source, a collection counter's); whether it is a copy (Discord's) or a prepared permanent's spell copy; its free
     * play; its counter-removal cost; the foretell, flashforward or waterbend cost it pays, with the permanents
     * waterbending taps; the counter it enters with from its source; and where the spell goes instead of its owner's
     * graveyard.
     */
    private record ExileCastUse(UUID cardId, ExiledCardEntry entry, Zone zone, boolean directPermission,
                                boolean sourceFreeCast, boolean collectionCounterPermission, boolean copy,
                                boolean preparedSpellCopy, boolean freePlay, int counterCost,
                                List<UUID> counterPermanentIds, List<CounterType> counterKinds,
                                boolean foretell, Map<UUID, Integer> foretellTurnsTaken, boolean flashforward,
                                boolean waterbend, List<UUID> waterbendPermanentIds, CounterType entryCounterType,
                                boolean exileInsteadOfGraveyard, boolean putOnBottomOfOwnersLibrary,
                                String priceManaCost)
            implements SourceCastUse {
        private ExileCastUse {
            counterPermanentIds = List.copyOf(counterPermanentIds);
            counterKinds = List.copyOf(counterKinds);
            foretellTurnsTaken = Map.copyOf(foretellTurnsTaken);
            waterbendPermanentIds = List.copyOf(waterbendPermanentIds);
        }

        @Override
        public String replacementManaCost() {
            return priceManaCost != null ? priceManaCost : SourceCastUse.super.replacementManaCost();
        }
    }

    /**
     * Checks that {@code player} may cast {@code face} (the characteristics the card is cast with) from exile now,
     * other than its timing, and says how the cast uses its permissions ({@link ExileCastUse}): the card can be cast
     * from exile, a permission covers it (a play or cast permission, its own exile cast or flashforward, its foretell
     * by its owner after the turn it was foretold, a plotted card's at sorcery speed on a later turn, CR 601.3) for the
     * alternative cost the cast names, and the spell-casting restrictions allow it. A free play or life paid rather
     * than its mana cost has X = 0 (CR 107.3b). A permission with a limited number of uses must still have one.
     */
    private ExileCastUse checkExileCast(GameData gameData, Player player, CastSource.Exile source, Card face,
                                        HandAlternativeCost chosenAlternativeCost, int xValue, CastRequest request,
                                        Runnable checkCastLegality) {
        UUID playerId = player.getId();
        UUID cardId = source.cardId();
        ExiledCardEntry entry = gameData.findExiledCard(cardId);
        if (entry == null) {
            throw new IllegalStateException("Card not found in exile");
        }
        Card card = entry.card();
        // A split card is judged by the half the cast chooses (CR 709.3a).
        face = selectedSplitModeCharacteristics(face, request.xValue());
        HandAlternativeCost.Source alternative = chosenAlternativeCost == null ? null : chosenAlternativeCost.source();
        boolean foretell = alternative == HandAlternativeCost.Source.FORETELL;
        boolean flashforward = alternative == HandAlternativeCost.Source.FLASHFORWARD;
        boolean waterbend = alternative == HandAlternativeCost.Source.EXILE_WATERBEND;
        boolean payingLife = alternative == HandAlternativeCost.Source.PERMISSION_LIFE;
        boolean hasFlashforwardOption = card.getCastingOption(FlashforwardCast.class).isPresent();
        CastSource.ResolutionCast resolution = source.resolution();
        if (resolution == null && !hasFlashforwardOption
                && !gameQueryService.canCastSpellFromZone(gameData, face, Zone.EXILE, playerId)) {
            throw new IllegalStateException("Card can't be cast from exile");
        }
        boolean adventure = request.adventure();
        boolean directPermission = castingPermissionService.exilePlayPermissionAdmits(
                gameData, playerId, cardId, face, adventure);
        OptionalInt sourceCounterCost = castingPermissionService.findAdditionalCounterCostFromSource(
                gameData, playerId, cardId);
        boolean sourceFreeCast = castingPermissionService.hasFreeCastFromExiledWithSource(gameData, playerId, cardId);
        boolean sourceCastPermission = castingPermissionService.hasCastFromExiledWithSourcePermission(
                gameData, playerId, cardId);
        boolean collectionCounterPermission = castingPermissionService.hasCollectionCounterPermission(
                gameData, playerId, cardId);
        if (waterbend && !castingPermissionService.hasWaterbendCastFromExiledWithSourcePermission(
                gameData, playerId, cardId)) {
            throw new IllegalStateException("No permission to waterbend for this exiled card");
        }
        if (flashforward && !hasFlashforwardOption) {
            throw new IllegalStateException("Card has no flashforward cost");
        }
        if (foretell && !foretellCastable(gameData, playerId, entry)) {
            throw new IllegalStateException("The foretold card can't be cast now");
        }
        if (payingLife && !exileLifePermission(gameData, playerId, cardId)) {
            throw new IllegalStateException("No permission to pay life for this exiled card");
        }
        if (resolution == null && gameData.plottedCardIds.contains(cardId)) {
            if (gameData.turnNumber <= entry.exiledTurnNumber()) {
                throw new IllegalStateException("A plotted card cannot be cast on the turn it became plotted");
            }
            if (!playerId.equals(gameData.activePlayerId)
                    || (gameData.currentStep != TurnStep.PRECOMBAT_MAIN
                    && gameData.currentStep != TurnStep.POSTCOMBAT_MAIN)
                    || !gameData.stack.isEmpty()) {
                throw new IllegalStateException("A plotted card can be cast only at sorcery speed");
            }
        }
        // The card's own "you may cast this card from exile" belongs to its owner, and a card exiled face down has no
        // characteristics, so no abilities of its own (CR 406.3a).
        boolean ownExileCast = card.getCastingOption(ExileCast.class)
                .filter(option -> playerId.equals(entry.ownerId()) && !entry.faceDown()
                        && (!option.onlyIfExiledByOwnHandAbility()
                        || ExileCast.OWN_HAND_ABILITY_LINK.equals(entry.abilityLink())))
                .isPresent();
        // An effect that instructs or allows the cast as it resolves is the permission (CR 608.2g).
        boolean hasPermission = resolution != null || directPermission || sourceCounterCost.isPresent()
                || sourceCastPermission
                || collectionCounterPermission || waterbend || foretell || flashforward || ownExileCast;
        if (!hasPermission) {
            throw new IllegalStateException("No permission to play this exiled card");
        }
        // Checked before a counter-removal cost asks which counters it removes.
        checkCastLegality.run();
        String priceManaCost = resolution == null ? null : resolution.replacementManaCost();
        boolean freePlay = chosenAlternativeCost == null && !gameData.castAnnouncesManaCost()
                && (gameData.exilePlayWithoutPayingManaCost(cardId) || sourceFreeCast || priceManaCost != null);
        if ((freePlay && !priceIncludesX(priceManaCost) || payingLife || waterbend) && xValue != 0
                && gameData.manaCostOf(face) != null && gameData.manaCostOf(face).hasX()) {
            throw new IllegalStateException("X must be 0 when the spell's mana cost isn't paid");
        }
        boolean copy = gameData.discordCopySourcePermanents.containsKey(cardId)
                || resolution != null && resolution.copy();
        if (directPermission && !copy) {
            if (!gameData.hasExilePlayPermissionRemaining(cardId)) {
                throw new IllegalStateException("Exile play limit has been reached");
            }
            if (!gameData.hasExileSpellTypePermission(cardId, face)) {
                throw new IllegalStateException(
                        "A spell of this card type has already been cast with this permission");
            }
        }
        int counterCost = directPermission ? 0 : sourceCounterCost.orElse(0);
        List<UUID> counterIds = CastCosts.objectsFor(castCosts.permissionCosts(gameData, playerId, face, source),
                request.costPayments(), CastCosts.CounterRemoval.class).permanents();
        List<CounterType> counterKinds = sourceCounterKinds(gameData, player, face, counterCost, counterIds, request);
        List<UUID> waterbendIds = waterbend ? CastCosts.objectsFor(CastCosts.alternativeCostParts(chosenAlternativeCost),
                request.costPayments(), CostKey.Group.ALTERNATIVE, CostAction.TAP).permanents() : List.of();
        if (waterbend) {
            validateExileWaterbendTaps(gameData, playerId, waterbendIds, gameData.manaValueOf(face));
        }
        applyExileManaSpending(gameData, playerId, cardId);
        boolean preparedSpellCopy = gameData.playerBattlefields.values().stream().flatMap(List::stream)
                .anyMatch(permanent -> cardId.equals(permanent.getPreparedSpellCardId()));
        return new ExileCastUse(cardId, entry, source.zone(), directPermission, sourceFreeCast && !waterbend,
                collectionCounterPermission, copy, preparedSpellCopy, freePlay, counterCost, counterIds,
                counterKinds, foretell, gameData.foretoldCardTurnsTaken.getOrDefault(cardId, Map.of()), flashforward,
                waterbend, waterbendIds,
                castingPermissionService.findEntryCounterTypeFromExiledWithSource(gameData, playerId, cardId)
                        .orElse(null),
                gameData.exilesInsteadOfGraveyard(cardId),
                resolution != null && resolution.putOnBottomOfOwnersLibrary()
                        || castingPermissionService.putsExileCastOnBottomOfOwnersLibrary(gameData, playerId, cardId),
                freePlay ? priceManaCost : null);
    }

    /** Whether {@code playerId} may cast the foretold card of {@code entry} for its foretell cost now (CR 702.143a). */
    private static boolean foretellCastable(GameData gameData, UUID playerId, ExiledCardEntry entry) {
        return gameData.foretoldCardIds.contains(entry.card().getId()) && playerId.equals(entry.ownerId())
                && gameData.turnNumber > entry.exiledTurnNumber();
    }

    /**
     * Whether a permission lets {@code playerId} cast the exiled card {@code cardId} by paying life equal to its mana
     * value rather than its mana cost (Bismuth Mindrender, Eye of Duskmantle).
     */
    public boolean exileLifePermission(GameData gameData, UUID playerId, UUID cardId) {
        return castingPermissionService.hasManaValueLifeAlternativeFromExile(gameData, playerId, cardId)
                || castingPermissionService.hasManaValueLifeAlternativeFromExiledWithSource(gameData, playerId, cardId)
                || castingPermissionService.hasExilePlayForLifeEqualToManaValuePermission(gameData, playerId, cardId);
    }

    /**
     * Lets the cast in progress spend mana as the permission to cast the exiled card {@code cardId} allows: as though
     * it were mana of any color or of any type (CR 118.14), snow mana as mana of any color. Mana of any type that pays
     * a {C} symbol, which spending mana as any color leaves to colorless mana, is applied in the spell's mana payment
     * ({@link #exileManaSpending}).
     */
    private void applyExileManaSpending(GameData gameData, UUID playerId, UUID cardId) {
        if (castingPermissionService.hasSnowManaAsAnyColorPermission(gameData, playerId, cardId)) {
            manaSpendRules.allowForCast(gameData, playerId, ManaSpendPermissions.snowManaAsAnyColor());
        }
        if (castingPermissionService.anyManaSpending(gameData, playerId, cardId).isAny()) {
            manaSpendRules.allowForCast(gameData, playerId,
                    ManaSpendPermissions.of(AnyManaSpending.AS_THOUGH_ANY_COLOR));
        }
    }

    /**
     * The way the permission to cast the exiled card, or the grant of the permission to cast the graveyard card, of the
     * cast in progress lets mana be spent on it ({@link #graveyardManaSpending}), of any type for a cast an effect makes
     * that says so (CR 609.4b), or {@link AnyManaSpending#NONE} for another cast.
     */
    private AnyManaSpending exileManaSpending(GameData gameData, UUID playerId) {
        return switch (gameData.castSourceOf(playerId)) {
            case CastSource.Exile exile -> castingPermissionService.anyManaSpending(gameData, playerId, exile.cardId());
            case CastSource.Graveyard graveyard -> graveyardManaSpending(graveyard);
            case CastSource source when source.resolution() != null && source.resolution().anyManaType() ->
                    AnyManaSpending.ANY_TYPE;
            case null, default -> AnyManaSpending.NONE;
        };
    }

    /**
     * Checks the permanents {@code permanentIds} that waterbending {X}, X {@code amount}, taps for a cast from exile:
     * untapped artifacts and creatures {@code playerId} controls, no more than X, each named once.
     */
    private void validateExileWaterbendTaps(GameData gameData, UUID playerId, List<UUID> permanentIds, int amount) {
        List<UUID> eligible = waterbendPaymentService.untappedArtifactsAndCreatures(gameData, playerId);
        if (permanentIds.size() > amount || permanentIds.stream().distinct().count() != permanentIds.size()
                || !eligible.containsAll(permanentIds)) {
            throw new IllegalStateException("Invalid permanents chosen for the waterbend cost");
        }
    }

    /**
     * The mana a cast from exile pays for the foretell, flashforward or waterbend cost it names ({@code cost}): for
     * waterbend {X}, X less one for each artifact or creature it taps, which pay only the waterbend's generic mana, never
     * a kicker's or a cost increase's (CR 701.67a, 701.67b).
     */
    private static String exileAlternativeManaCost(HandAlternativeCost cost, SourceCastUse sourceUse) {
        if (cost.source() == HandAlternativeCost.Source.EXILE_WATERBEND && sourceUse instanceof ExileCastUse use) {
            int amount = Integer.parseInt(cost.exileManaCost().replaceAll("[^0-9]", ""));
            return "{" + Math.max(0, amount - use.waterbendPermanentIds().size()) + "}";
        }
        return cost.exileManaCost();
    }

    /** Taps the permanents a cast from exile's waterbend cost names ({@link #exileAlternativeManaCost}). */
    private void tapExileWaterbendPermanents(GameData gameData, Player player, Card card, ExileCastUse use) {
        permanentTapPaymentSupport.tap(CostContext.spellCast(gameData, player, card),
                permanentTapPaymentSupport.permanents(gameData, use.waterbendPermanentIds()),
                PermanentTapPaymentSupport.TapStep.WATERBEND);
        ActionEvents.bent(gameData, player.getId(), BendingType.WATERBEND);
    }

    /**
     * Pays the additional costs of the permission a spell cast from the top of a library or from exile uses
     * ({@code use}): the life a resolution cast's price includes, the permanents a library permission's sacrifice
     * takes, the permanents waterbending taps and the counters a permission removes (CR 601.2h). The triggers removing them makes wait for the spell to become cast.
     */
    private void paySourcePermissionCosts(GameData gameData, Player player, Card card, SourceCastUse use) {
        if (use == null) {
            return;
        }
        // The life a resolution cast's price includes besides its mana (a madness cost's, CR 702.35b, 601.2h).
        int priceLife = resolutionPriceLife(gameData, player.getId());
        if (priceLife > 0) {
            lifeSupport.applyLifePayment(gameData, player.getId(), priceLife, card.getName());
        }
        if (use instanceof LibraryTopCastUse top) {
            int selectedIndex = 0;
            List<Permanent> toSacrifice = new ArrayList<>();
            for (CastingCost cost : top.additionalCosts()) {
                if (!(cost instanceof SacrificePermanentsCost sacrificeCost)) continue;
                for (int i = 0; i < sacrificeCost.count(); i++) {
                    UUID permanentId = top.sacrificeIds().get(selectedIndex++);
                    toSacrifice.add(additionalSpellCostService.validateSingleSacrificeCost(gameData, player, card,
                            permanentId, "a matching permanent",
                            permanent -> predicateEvaluationService.matchesPermanentPredicate(
                                    gameData, permanent, sacrificeCost.filter())));
                }
            }
            sacrificeForSpellCost(gameData, player, card, toSacrifice);
        }
        if (use instanceof ExileCastUse exile && exile.waterbend()) {
            tapExileWaterbendPermanents(gameData, player, card, exile);
        }
        if (use instanceof GraveyardCastUse graveyard && graveyard.flashback() != null) {
            int stackBeforeFlashbackCosts = gameData.stack.size();
            payFlashbackPermissionCosts(gameData, player, card, graveyard);
            deferSpellCastCostTriggers(gameData, stackBeforeFlashbackCosts);
        } else if (use instanceof GraveyardCastUse graveyard && graveyard.ownCast() != null) {
            int stackBeforeOwnCosts = gameData.stack.size();
            payOwnGraveyardCastCosts(gameData, player, card, graveyard);
            deferSpellCastCostTriggers(gameData, stackBeforeOwnCosts);
        } else if (use instanceof GraveyardCastUse graveyard && (graveyard.filteredPermission() != null
                || graveyard.kind() == GraveyardCastPermission.Kind.CARD_PERMISSION
                || graveyard.kind() == GraveyardCastPermission.Kind.PLAY_PERMISSION)) {
            int stackBeforeGrantCosts = gameData.stack.size();
            payGrantedPermissionCosts(gameData, player, card, graveyard);
            deferSpellCastCostTriggers(gameData, stackBeforeGrantCosts);
        } else if (use instanceof GraveyardCastUse graveyard && isHarmonize(graveyard.kind())) {
            int stackBeforeTaps = gameData.stack.size();
            tapForPermissionCost(gameData, player, card, graveyard.tapIds());
            deferSpellCastCostTriggers(gameData, stackBeforeTaps);
        } else if (use instanceof GraveyardCastUse graveyard && !graveyard.discards().isEmpty()) {
            int index = gameData.playerHands.getOrDefault(player.getId(), List.of())
                    .indexOf(graveyard.discards().getFirst());
            if (index < 0) {
                throw new IllegalStateException("The card chosen to discard is no longer in hand");
            }
            if (graveyard.kind() == GraveyardCastPermission.Kind.JUMP_START) {
                payJumpStartDiscardCost(gameData, player, card, index);
            } else {
                payRetraceDiscardCost(gameData, player, card, index);
            }
        }
        int stackBeforeCounterCost = gameData.stack.size();
        payExileCounterCost(gameData, player, card, use.counterCost(), use.counterPermanentIds(),
                use.counterKinds());
        deferSpellCastCostTriggers(gameData, stackBeforeCounterCost);
    }

    /**
     * Pays the parts of a flashback cost other than its mana that the cast from a graveyard {@code use} checked
     * ({@link #checkFlashbackPermissionCosts}): its life, sacrifices, taps, discards, graveyard exiles and counters
     * (CR 702.34a, 601.2h). The cards it discards and exiles are found where they are now, as the spell's other costs
     * may have moved cards in hand.
     */
    private void payFlashbackPermissionCosts(GameData gameData, Player player, Card card, GraveyardCastUse use) {
        UUID playerId = player.getId();
        FlashbackCast flashback = use.flashback();
        flashback.getCost(LifeCastingCost.class).ifPresent(cost ->
                lifeSupport.applyLifePayment(gameData, playerId, cost.amount(), card.getName()));
        if (!use.sacrificeIds().isEmpty()) {
            payFlashbackPermanentSacrificeCosts(gameData, player, card, flashback, use.xValue(), use.sacrificeIds());
        }
        tapForPermissionCost(gameData, player, card, use.tapIds());
        if (!use.discards().isEmpty()) {
            List<Card> hand = gameData.playerHands.getOrDefault(playerId, List.of());
            List<Integer> indices = use.discards().stream().map(hand::indexOf).toList();
            if (indices.contains(-1)) {
                throw new IllegalStateException("A card chosen for the flashback cost is no longer in hand");
            }
            Optional<DiscardXCardsCastingCost> discardX = flashback.getCost(DiscardXCardsCastingCost.class);
            if (discardX.isPresent()) {
                payDiscardXCardsCost(gameData, player, card, new DiscardXCardsCost(discardX.get().predicate(),
                        discardX.get().label(), false, false), use.xValue(), indices, -1);
            } else {
                payGraveyardDiscardCosts(gameData, player, card, flashback.costs(), null, indices);
            }
        }
        if (!use.graveyardExiles().isEmpty()) {
            List<Card> graveyard = gameData.playerGraveyards.getOrDefault(playerId, List.of());
            List<Integer> indices = use.graveyardExiles().stream().map(graveyard::indexOf).toList();
            if (indices.contains(-1)) {
                throw new IllegalStateException("A card chosen for the flashback cost is no longer in the graveyard");
            }
            payFlashbackGraveyardExileCost(gameData, player, card, null, -1, Optional.of(flashback), use.xValue(),
                    indices);
        }
        if (!use.counterIds().isEmpty()) {
            payRemoveXCountersFromControlledPermanentsCost(gameData, player, card,
                    flashback.getCost(RemoveXCountersFromControlledPermanentsCastingCost.class).orElseThrow(),
                    use.xValue(), use.counterIds());
        }
    }

    /**
     * Pays the additional costs of the card's own graveyard cast that the cast from a graveyard {@code use} checked
     * ({@link #checkOwnGraveyardCastCosts}): its life, discards and graveyard exiles, its sacrifices and the permanents
     * it exiles, and its counters (CR 601.2h). The cards it discards and exiles are found where they are now, as the
     * spell's other costs may have moved cards.
     */
    private void payOwnGraveyardCastCosts(GameData gameData, Player player, Card card, GraveyardCastUse use) {
        UUID playerId = player.getId();
        List<Card> hand = gameData.playerHands.getOrDefault(playerId, List.of());
        List<Integer> discardIndices = use.discards().stream().map(hand::indexOf).toList();
        if (discardIndices.contains(-1)) {
            throw new IllegalStateException("A card chosen for the graveyard cast cost is no longer in hand");
        }
        List<Card> graveyard = gameData.playerGraveyards.getOrDefault(playerId, List.of());
        List<Integer> exileIndices = use.graveyardExiles().stream().map(graveyard::indexOf).toList();
        if (exileIndices.contains(-1)) {
            throw new IllegalStateException("A card chosen for the graveyard cast cost is no longer in the graveyard");
        }
        payGraveyardCastAdditionalCosts(gameData, player, card, use.ownCast(), null, discardIndices, exileIndices);
        payGraveyardCastPermanentSacrificeCosts(gameData, player, card, use.ownCast(), null, use.sacrificeIds(),
                List.of());
        payRemoveCountersFromControlledCreaturesCost(gameData, player, card,
                use.ownCast().getCost(RemoveCountersFromControlledCreaturesCastingCost.class).orElse(null),
                use.counterIds());
    }

    /**
     * Pays the costs of the granted permission the cast from a graveyard {@code use} checked: a filtered permission's
     * additional costs (life, sacrifices, discards, a sneak's returned attacker,
     * {@link #checkFilteredPermissionCosts}), the forage the turn's play permission adds and the other cards an escape
     * exiles from its caster's graveyard ({@link #checkGrantRiderCosts}, CR 601.2h). The cards it discards and exiles
     * are found where they are now, as the spell's other costs may have moved cards.
     */
    private void payGrantedPermissionCosts(GameData gameData, Player player, Card card, GraveyardCastUse use) {
        UUID playerId = player.getId();
        if (use.source().grant() instanceof GameData.GraveyardCastFilterPermission grant
                && grant.additionalCost() != null) {
            List<Card> graveyard = gameData.playerGraveyards.getOrDefault(playerId, List.of());
            List<Integer> exileIndices = use.graveyardExiles().stream().map(graveyard::indexOf).toList();
            if (exileIndices.contains(-1)) {
                throw new IllegalStateException("A card chosen to forage is no longer in the graveyard");
            }
            payForageCost(gameData, player, card, grant.additionalCost(),
                    forageSelection(use.sacrificeIds().isEmpty() ? null : use.sacrificeIds().getFirst(), exileIndices));
            return;
        }
        List<CastingCost> costs = use.filteredPermission() == null ? List.of()
                : use.filteredPermission().additionalCosts();
        if (!costs.isEmpty()) {
            List<Card> hand = gameData.playerHands.getOrDefault(playerId, List.of());
            List<Integer> discardIndices = use.discards().stream().map(hand::indexOf).toList();
            if (discardIndices.contains(-1)) {
                throw new IllegalStateException("A card chosen for the graveyard cast cost is no longer in hand");
            }
            List<UUID> permanentIds = use.sacrificeIds();
            payGraveyardCastAdditionalCosts(gameData, player, card, costs, null, discardIndices,
                    permanentIds.isEmpty() ? null : permanentIds.getFirst(),
                    permanentIds.isEmpty() ? List.of() : permanentIds.subList(1, permanentIds.size()));
        }
        if (!use.graveyardExiles().isEmpty()) {
            List<Card> graveyard = gameData.playerGraveyards.getOrDefault(playerId, List.of());
            List<Integer> exileIndices = use.graveyardExiles().stream().map(graveyard::indexOf).toList();
            if (exileIndices.contains(-1)) {
                throw new IllegalStateException("A card chosen for the escape cost is no longer in the graveyard");
            }
            payExileNCardsFromGraveyardCost(gameData, player, card,
                    new ExileCardsFromGraveyardCost(exileIndices.size(), null), exileIndices);
        }
    }

    /**
     * Taps the permanents {@code tapIds} as a cost of the permission that lets {@code card} be cast from a graveyard
     * (a flashback cost's tap, harmonize's creature): each becomes tapped (CR 701.26a) and the log says what for.
     */
    private void tapForPermissionCost(GameData gameData, Player player, Card card, List<UUID> tapIds) {
        tapForCastingCost(gameData, player, card, permanentTapPaymentSupport.permanents(gameData, tapIds), " for ");
    }

    /**
     * Taps {@code permanents} as one batch to pay a cost of casting {@code card} that has no handler (a permission's,
     * a splice's, a kicker's or an alternative cost's tap), each logged "[player] taps [permanent][why][card]."
     */
    private void tapForCastingCost(GameData gameData, Player player, Card card, List<Permanent> permanents,
                                   String why) {
        permanentTapPaymentSupport.tap(CostContext.spellCast(gameData, player, card), permanents,
                new PermanentTapPaymentSupport.TapStep() {
                    @Override
                    public GameLog.Builder endLogLine(CostContext context, Permanent tapped, GameLog.Builder line) {
                        return line.text(why).card(card).text(".");
                    }
                });
    }

    /** Stamps {@code spell} with what its cast took from the top of a library or from exile ({@code use}). */
    private void stampSourceCast(GameData gameData, UUID playerId, StackEntry spell, Card card, SourceCastUse use) {
        CastSource.ResolutionCast resolution = gameData.castSource == null ? null : gameData.castSource.resolution();
        switch (use) {
            case LibraryTopCastUse top -> stampLibraryTopCast(gameData, playerId, spell, card, top);
            case ExileCastUse exile -> stampExileCast(gameData, playerId, spell, card, exile);
            case OutsideGameCastUse outside -> {
                // The card leaves its sideboard and the permission that let it is used up. Its caster brought it into
                // the game, so a card from another player's sideboard is the caster's from now on (CR 108.3).
                commitExileCast(gameData, outside.ownerId(), outside.card().getId(), false, false, false, false, true,
                        card);
                if (spell.getPhysicalCard() == null) {
                    spell.setPhysicalCard(outside.card());
                }
                spell.setSourceZone(Zone.OUTSIDE_GAME);
                gameData.bringIntoGame(outside.card(), playerId);
                if (!playerId.equals(outside.ownerId())) {
                    spell.setOwnerIdOverride(playerId);
                }
            }
            case GraveyardCastUse graveyard -> stampGraveyardCast(gameData, playerId, spell, graveyard);
            case ZoneCardCastUse library -> {
                // The card left its library, hand or graveyard for the stack; a card of another player's stays theirs
                // (CR 108.3).
                switch (library.zone()) {
                    case HAND -> gameData.forgetHandCastCard();
                    case GRAVEYARD -> gameData.forgetGraveyardCastCard();
                    // The commander left its command zone as its owner's commander cast does.
                    case COMMAND -> { }
                    default -> gameData.forgetLibraryCastCard();
                }
                if (spell.getPhysicalCard() == null) {
                    spell.setPhysicalCard(library.card());
                }
                spell.setSourceZone(library.zone());
                if (!playerId.equals(library.ownerId())) {
                    spell.setOwnerIdOverride(library.ownerId());
                }
            }
            case BattlefieldCastUse battlefield -> {
                spell.setSourceZone(Zone.BATTLEFIELD);
                if (!permanentRemovalService.removePermanentToStack(gameData, battlefield.permanent())) {
                    throw new IllegalStateException("Spellmorph permanent is no longer on the battlefield");
                }
            }
        }
        if (resolution != null && resolution.exiledInsteadOfGraveyard()) {
            // "If that spell would be put into a graveyard, exile it instead."
            spell.setExileInsteadOfGraveyard(true);
        }
        if (resolution != null && resolution.castForMadness()) {
            spell.setMadness(true);
        }
    }

    /**
     * Stamps {@code spell}, just put on the stack from exile, with what that cast took from there, and completes the
     * cast's move out of exile: the card leaves exile and the permissions it used are used up
     * ({@link #commitExileCast}); its zone of origin, its owner (CR 108.3), whether it is a copy, the foretell or
     * flashforward cost it paid, the counter it enters with from its source, and where it goes instead of its owner's
     * graveyard. Discord's copy ability is put on the stack, and a prepared permanent whose spell copy it is unprepares.
     */
    private void stampExileCast(GameData gameData, UUID playerId, StackEntry spell, Card card, ExileCastUse use) {
        commitExileCast(gameData, playerId, use.cardId(), use.sourceFreeCast(), use.collectionCounterPermission(),
                use.copy(), use.directPermission(), false, card);
        if (spell.getPhysicalCard() == null) {
            spell.setPhysicalCard(use.entry().card());
        }
        if (!use.copy()) {
            gameData.castFromExileEntries.put(use.cardId(), use.entry());
        }
        spell.setSourceZone(use.zone());
        if (!playerId.equals(use.entry().ownerId())) {
            spell.setOwnerIdOverride(use.entry().ownerId());
        }
        if (use.entryCounterType() != null && card.hasType(CardType.CREATURE)) {
            spell.addEnteringCounters(use.entryCounterType(), 1);
        }
        boolean copy = use.copy() || use.preparedSpellCopy();
        spell.setCopy(copy);
        spell.setCastCopy(copy);
        spell.setCastAsPrepareSpell(use.preparedSpellCopy());
        spell.setCastForForetell(use.foretell());
        if (use.foretell()) {
            spell.setForetellControllerTurnsAtExile(use.entry().controllerTurnsTakenAtExile());
            spell.setForetellTurnsTakenAtExile(use.foretellTurnsTaken());
        }
        spell.setCastWithFlashforward(use.flashforward());
        spell.setExileInsteadOfGraveyard(use.exileInsteadOfGraveyard());
        spell.setPutOnBottomOfOwnersLibraryInsteadOfGraveyard(use.putOnBottomOfOwnersLibrary() || use.flashforward());
        queueDiscordCopyAbility(gameData, playerId, use.cardId());
        unprepareSourceOfCastSpell(gameData, use.cardId());
    }

    /**
     * Stamps {@code spell}, just put on the stack from the top of a library, with what that cast took from there: the
     * library is its zone of origin, its owner owns the spell (CR 108.3), the normal-cost permission it used is marked
     * used and gives its keywords and counters, and a free play ends.
     */
    private void stampLibraryTopCast(GameData gameData, UUID playerId, StackEntry spell, Card card,
                                     LibraryTopCastUse use) {
        spell.setSourceZone(Zone.LIBRARY);
        if (!playerId.equals(use.libraryOwnerId())) {
            spell.setOwnerIdOverride(use.libraryOwnerId());
        }
        if (use.permission() != null) {
            spell.getGrantedKeywordsOnEntry().addAll(use.permission().grantedKeywords());
            castingPermissionService.markTopLibraryCastPermissionUsed(gameData, card, use.permission());
        }
        if (use.freePlay()) {
            gameData.floatingEffectsOnPlayer(playerId, RevealTopCardGrantFreePlayUntilEndOfTurnEffect.class)
                    .forEach(gameData::endFloatingEffect);
        }
    }

    /** Whether {@code cost} is a single sacrifice, discard or behold, or an X choice ({@link #unnamedSourceCastCost}). */
    private static boolean asksForUnnamedCost(CostEffect cost) {
        return cost instanceof ChooseXValueCost
                || cost instanceof DiscardCardTypeCost discard && discard.count() == 1
                || cost instanceof BeholdAndExileCost
                || cost instanceof SacrificePermanentCost sacrifice && !sacrifice.multiple() && !sacrifice.optional();
    }

    /**
     * The single sacrifice, discard or behold that {@code request}, a cast of {@code face} from outside its caster's
     * hand, leaves unnamed when it is the spell's only additional cost, or {@code null}. The cast must name it
     * (CR 601.2b), and a client casting from exile, from outside the game or from the battlefield doesn't yet, so the
     * cast stops before paying anything to ask for it and is made again with the answer
     * ({@link #completeCastCostChoice}). Nothing is asked when no object can pay it: the cast then fails as a hand
     * cast naming nothing does. A discard is asked only for a spell that targets nothing, whose targets the question
     * would come before.
     */
    private UnnamedCastCost unnamedSourceCastCost(GameData gameData, UUID playerId, Card face, CastRequest request) {
        List<CastCosts.PayableCost> parts = castCosts.additionalCosts(gameData, playerId, face);
        // A side of an "[A] or [B]" cost the cast announced without naming its object (CR 601.2b).
        for (CastCosts.PayableCost part : parts) {
            if (part.key().choosesAlternative() && request.names(part.key()) && request.payment(part.key()).isEmpty()
                    && part.cost() instanceof CostEffect cost) {
                UnnamedCastCost unnamed = unnamedObject(gameData, playerId, face, part.key(), cost,
                        !request.openSteps().isEmpty()
                                && !request.isOpen(com.github.laxika.magicalvibes.model.CastStep.TARGETS));
                if (unnamed != null) {
                    return unnamed;
                }
            }
        }
        List<CostEffect> costs = face.getCastingCosts();
        if (costs.stream().noneMatch(SpellCastingService::asksForUnnamedCost)) {
            return null;
        }
        for (CostEffect cost : costs) {
            CostKey key = parts.stream().filter(part -> part.cost() == cost).map(CastCosts.PayableCost::key)
                    .findFirst().orElse(null);
            if (key == null || request.names(key)) {
                continue;
            }
            UnnamedCastCost unnamed = unnamedObject(gameData, playerId, face, key, cost, false);
            if (unnamed != null) {
                return unnamed;
            }
        }
        return null;
    }

    /**
     * The question for the object {@code cost}, a single sacrifice, discard or behold keyed {@code key}, takes for the
     * cast of {@code face}, or {@code null} when it is none of those or no object can pay it. A discard is asked only
     * for a spell that targets nothing, whose targets the question would come before, unless
     * {@code targetsAnnounced}.
     */
    private UnnamedCastCost unnamedObject(GameData gameData, UUID playerId, Card face, CostKey key, CostEffect cost,
                                          boolean targetsAnnounced) {
        if (cost instanceof SacrificePermanentCost sacrifice && !sacrifice.multiple() && !sacrifice.optional()
                || cost instanceof BeholdAndExileCost) {
            CostCandidates question = castCostQuestions.singleObject(gameData, playerId, face, key, cost);
            return question == null || question.available() == 0 ? null
                    : new UnnamedCastCost(key, question.objectIds(), List.of(), question.prompt());
        }
        if (cost instanceof DiscardCardTypeCost discard && discard.count() == 1 && (targetsAnnounced
                || !EffectResolution.needsTarget(face)
                && !EffectResolution.needsSpellTarget(face.getCastingCostsAndSpellEffects()))) {
            List<Integer> indices = additionalSpellCostService.validDiscardCostIndices(gameData, playerId, face,
                    discard);
            return indices.isEmpty() ? null : new UnnamedCastCost(key, List.of(), indices,
                    "Choose a card to discard to cast " + face.getName() + ".");
        }
        return null;
    }

    /**
     * Asks {@code playerId} for the object {@code cost}, a stopped cast's unnamed additional cost, takes: a permanent
     * (or hand card) choice for a sacrifice or behold, a choice of a card in hand for a discard. The answer makes
     * {@code replay}'s cast again with it named ({@link #completeCastCostChoice}).
     */
    private void beginCastCostChoice(GameData gameData, UUID playerId, UnnamedCastCost cost,
                                     GameData.SpellCastReplay replay) {
        if (!cost.handIndices().isEmpty()) {
            playerInputService.beginDiscardChoice(gameData, playerId, cost.handIndices(), cost.prompt(), 1,
                    com.github.laxika.magicalvibes.model.DiscardFollowUp.castCostChoice(replay, cost.key()));
            return;
        }
        gameData.interaction.setPermanentChoiceContext(new PermanentChoiceContext.CastCostChoice(replay,
                cost.key()));
        playerInputService.beginPermanentChoice(gameData, playerId, cost.candidates(), cost.prompt());
    }

    /**
     * Makes again the cast {@code replay} holds, stopped to ask for the object its unnamed single sacrifice, discard
     * or behold, or its permission's single sacrifice, tap or discard, takes ({@link #unnamedSourceCastCost}), with
     * {@code chosenId} (a permanent, or a card in hand for a behold) or the hand card at {@code handIndex} named for
     * {@code key} (CR 601.2b). A cast that is no longer
     * legal fails as any cast does, with the card back where it was.
     */
    public void completeCastCostChoice(GameData gameData, GameData.SpellCastReplay replay, CostKey key,
                                       UUID chosenId, Integer handIndex) {
        CostPayment payment;
        if (handIndex != null) {
            payment = CostPayment.handCard(key, handIndex);
        } else if (gameQueryService.findPermanentById(gameData, chosenId) == null
                && handIndexOf(gameData, replay.player().getId(), chosenId) >= 0) {
            payment = CostPayment.handCard(key, handIndexOf(gameData, replay.player().getId(), chosenId));
        } else {
            payment = CostPayment.permanent(key, chosenId);
        }
        completeCastAfterCostSacrificeAnswers(gameData,
                replay.withRequest(replay.request().toBuilder().pay(payment).build()));
    }

    /** The index of the card {@code cardId} in {@code playerId}'s hand, or -1 when it isn't there. */
    private static int handIndexOf(GameData gameData, UUID playerId, UUID cardId) {
        List<Card> hand = gameData.playerHands.getOrDefault(playerId, List.of());
        for (int i = 0; i < hand.size(); i++) {
            if (hand.get(i).getId().equals(cardId)) {
                return i;
            }
        }
        return -1;
    }

    /**
     * Makes again the cast that stopped to ask which kind of counter its counter-removal cost removes from the next
     * creature, with {@code kind} added to the kinds chosen so far.
     */
    public void completeCastCounterTypeChoice(GameData gameData,
                                              com.github.laxika.magicalvibes.model.ChoiceContext.CastCounterTypeChoice
                                                      choice, String kind) {
        GameData.SpellCastReplay cast = choice.cast();
        List<CounterType> chosen = new ArrayList<>(cast.request().chosenCounterTypes());
        chosen.add(CounterType.valueOf(kind));
        completeCastAfterCostSacrificeAnswers(gameData,
                cast.withRequest(cast.request().toBuilder().chosenCounterTypes(chosen).build()));
    }

    private void payLandPlayCost(GameData gameData, UUID playerId, Card card) {
        ManaCost cost = gameData.manaCostOf(card);
        if (cost == null) {
            return;
        }
        ManaPool pool = gameData.playerManaPools.get(playerId);
        if (pool == null) {
            throw new NotEnoughManaException("Not enough mana to play land");
        }
        // Playing a land is a special action (CR 116.2a).
        ManaSpendContext context = paymentContext(gameData, playerId, new ManaPaidFor.SpecialAction());
        if (!cost.canPay(pool, context, 0)) {
            throw new NotEnoughManaException("Not enough mana to play land");
        }
        cost.pay(pool, context, 0);
    }

    /**
     * Pays {@code card}'s mana cost with X {@code effectiveXValue} for a spell cast with nothing else announced that
     * changes it: no kicker, cost reduction, targeting tax or additional mana.
     */
    public void paySpellManaCost(GameData gameData, UUID playerId, Card card, int effectiveXValue,
                                 List<ManaColor> convokeContributions) {
        paySpellManaCost(gameData, playerId, card, card, effectiveXValue, convokeContributions, null, false, 0, 0, 0,
                "", "", false, List.of(), null);
    }

    /**
     * The generic mana the effect letting {@code playerId} cast a graveyard card makes the spell cost more unless it
     * targets a creature its caster controls (Mavinda), a part of its total cost (CR 601.2f).
     */
    private int graveyardGrantCostIncrease(GameData gameData, UUID playerId, List<UUID> castTargetIds) {
        return gameData.castSourceOf(playerId) instanceof CastSource.Graveyard cardGrant
                && cardGrant.grant() instanceof GameData.GraveyardCardCastPermission grant
                && grant.additionalGenericCost() > 0
                && !targetsCreatureControlledBy(gameData, playerId, null, castTargetIds)
                ? grant.additionalGenericCost() : 0;
    }

    /**
     * Pays the mana cost of {@code card}, the spell put on the stack, as {@code castFace}, the face being cast under the
     * physical card's identity: the cost and the changes to it are that face's (CR 712.8c), while what the payment
     * records is kept for {@code card}. A cast from a graveyard through a permission that accepts only mana from
     * abilities that made their caster lose life spends that mana alone; one through an effect's permission that makes
     * it cost more unless it targets a creature its caster controls pays that more.
     */
    private int paySpellManaCost(GameData gameData, UUID playerId, Card card, Card castFace, int effectiveXValue,
                                 List<ManaColor> convokeContributions, Integer phyrexianLifeCount,
                                 boolean kicked, int extraCostReduction, int targetingTax,
                                 int additionalGenericCost, String additionalManaCost,
                                 String escalateManaSuffix, boolean collectEvidenceCostPaid,
                                 List<UUID> castTargetIds, String replacementManaCost) {
        additionalGenericCost += graveyardGrantCostIncrease(gameData, playerId, castTargetIds);
        if (!(gameData.castSourceOf(playerId) instanceof CastSource.Graveyard graveyard
                && GraveyardCastPermission.Kind.FILTERED_PERMISSION.id().equals(graveyard.permissionId())
                && graveyard.grant() instanceof CastSpellsFromGraveyardPermission permission
                && permission.requiresLifeLossAbilityMana())) {
            return payManaCostFromPool(gameData, playerId, card, castFace, effectiveXValue, convokeContributions,
                    phyrexianLifeCount, kicked, extraCostReduction, targetingTax, additionalGenericCost,
                    additionalManaCost, escalateManaSuffix, collectEvidenceCostPaid, castTargetIds,
                    replacementManaCost);
        }
        // Only mana from abilities that made their caster lose life may be spent (Yawgmoth's Day Planner): the payment
        // draws on that mana alone, which is then taken out of the caster's pool.
        ManaPool pool = gameData.playerManaPools.get(playerId);
        ManaPool lifeLossPool = pool.lifeLossAbilityManaPool();
        int paid;
        ManaPayment spent;
        gameData.playerManaPools.put(playerId, lifeLossPool);
        lifeLossPool.beginSpendLog();
        try {
            paid = payManaCostFromPool(gameData, playerId, card, castFace, effectiveXValue, convokeContributions,
                    phyrexianLifeCount, kicked, extraCostReduction, targetingTax, additionalGenericCost,
                    additionalManaCost, escalateManaSuffix, collectEvidenceCostPaid, castTargetIds,
                    replacementManaCost);
        } finally {
            spent = lifeLossPool.endSpendLog();
            gameData.playerManaPools.put(playerId, pool);
        }
        pool.spendUnits(spent, spellContext(gameData, playerId, castFace));
        return paid;
    }

    /** {@link #paySpellManaCost}'s payment from the caster's mana pool as it is. */
    private int payManaCostFromPool(GameData gameData, UUID playerId, Card card, Card castFace, int effectiveXValue,
                                    List<ManaColor> convokeContributions, Integer phyrexianLifeCount,
                                    boolean kicked, int extraCostReduction, int targetingTax,
                                    int additionalGenericCost, String additionalManaCost,
                                    String escalateManaSuffix, boolean collectEvidenceCostPaid,
                                    List<UUID> castTargetIds, String replacementManaCost) {
        ManaPool pool = gameData.playerManaPools.get(playerId);
        SpellManaPayment payment;
        ManaPayment unitsSpent;
        pool.beginSpendLog();
        try {
            payment = computeSpellManaPayment(gameData, playerId, castFace, effectiveXValue, convokeContributions,
                    phyrexianLifeCount, kicked, extraCostReduction, targetingTax, additionalGenericCost,
                    additionalManaCost, escalateManaSuffix, costChangeZone(gameData, playerId, castFace),
                    exileManaSpending(gameData, playerId) == AnyManaSpending.ANY_TYPE
                            && hasColorlessSymbol(gameData, castFace),
                    collectEvidenceCostPaid, replacementManaCost, castTargetIds);
        } finally {
            unitsSpent = pool.endSpendLog();
        }
        notifyTaxPayment(gameData, playerId, castFace, effectiveXValue, costChangeZone(gameData, playerId, castFace),
                kicked, collectEvidenceCostPaid, castTargetIds);
        gameData.addSpellCastManaSpent(card.getId(), payment.manaSpent());
        recordSpentManaSources(gameData, card, unitsSpent);
        return payment.phyrexianManaPaidWithLife();
    }

    /**
     * Pays a spell's mana cost for a cast from a zone other than the caster's hand. The source zone
     * is supplied so zone-restricted alternative costs are applied correctly. Identical to
     * {@link #paySpellManaCost(GameData, UUID, Card, int, List)} otherwise.
     */
    public int paySpellManaCostFromNonHandZone(GameData gameData, UUID playerId, Card card, int effectiveXValue,
                                                Zone sourceZone) {
        return paySpellManaCostFromNonHandZone(gameData, playerId, card, effectiveXValue, sourceZone, false);
    }

    public int paySpellManaCostFromNonHandZone(GameData gameData, UUID playerId, Card card, int effectiveXValue,
                                                 Zone sourceZone, boolean anyManaType) {
        return paySpellManaCostFromNonHandZone(
                gameData, playerId, card, effectiveXValue, sourceZone, List.of(), anyManaType, null);
    }

    public int paySpellManaCostFromNonHandZone(GameData gameData, UUID playerId, Card card,
                                                int effectiveXValue, Zone sourceZone,
                                                boolean anyManaType, String replacementManaCost) {
        return paySpellManaCostFromNonHandZone(gameData, playerId, card, effectiveXValue, sourceZone,
                List.of(), anyManaType, replacementManaCost);
    }

    /**
     * As {@link #paySpellManaCostFromNonHandZone(GameData, UUID, Card, int, Zone, boolean, String)}, also paying
     * {@code additionalManaCost}, an additional mana cost announced as the spell is cast such as the chosen tier's
     * cost (CR 702.183a). An additional cost is still paid when the mana cost itself is replaced or waived.
     */
    public int paySpellManaCostFromNonHandZone(GameData gameData, UUID playerId, Card card,
                                                int effectiveXValue, Zone sourceZone, boolean anyManaType,
                                                String replacementManaCost, String additionalManaCost) {
        return paySpellManaCostFromNonHandZone(gameData, playerId, card, effectiveXValue, sourceZone,
                List.of(), anyManaType, replacementManaCost, false, additionalManaCost);
    }

    /** Whether the spell's mana cost has a {C} symbol, the one symbol the two any-mana wordings treat apart. */
    private static boolean hasColorlessSymbol(GameData gameData, Card card) {
        ManaCost cost = gameData.manaCostOf(card);
        return cost != null && cost.getColoredCosts().containsKey(ManaColor.COLORLESS);
    }

    private int paySpellManaCostFromNonHandZone(GameData gameData, UUID playerId, Card card,
                                                int effectiveXValue, Zone sourceZone,
                                                List<ManaColor> convokeContributions,
                                                boolean anyManaType, String replacementManaCost) {
        return paySpellManaCostFromNonHandZone(gameData, playerId, card, effectiveXValue, sourceZone,
                convokeContributions, anyManaType, replacementManaCost, false);
    }

    private int paySpellManaCostFromNonHandZone(GameData gameData, UUID playerId, Card card,
                                                int effectiveXValue, Zone sourceZone,
                                                List<ManaColor> convokeContributions,
                                                boolean anyManaType, String replacementManaCost, boolean castFaceDown) {
        return paySpellManaCostFromNonHandZone(gameData, playerId, card, effectiveXValue, sourceZone,
                convokeContributions, anyManaType, replacementManaCost, castFaceDown, null);
    }

    private int paySpellManaCostFromNonHandZone(GameData gameData, UUID playerId, Card card,
                                                int effectiveXValue, Zone sourceZone,
                                                List<ManaColor> convokeContributions,
                                                boolean anyManaType, String replacementManaCost, boolean castFaceDown,
                                                String additionalManaCost) {
        return paySpellManaCostFromNonHandZone(gameData, playerId, card, effectiveXValue, sourceZone,
                convokeContributions, AnyManaSpending.of(anyManaType, false), replacementManaCost, castFaceDown,
                additionalManaCost);
    }

    private int paySpellManaCostFromNonHandZone(GameData gameData, UUID playerId, Card card,
                                                int effectiveXValue, Zone sourceZone,
                                                List<ManaColor> convokeContributions,
                                                AnyManaSpending manaSpending, String replacementManaCost,
                                                boolean castFaceDown, String additionalManaCost) {
        ManaPool pool = gameData.playerManaPools.get(playerId);
        int faceDownCostAdjustment = castFaceDown
                ? castingCostService.getCastCostModifier(gameData, playerId, card, effectiveXValue, sourceZone)
                - castingCostService.getCastCostModifierForFaceDownSpell(gameData, playerId, card, sourceZone)
                : 0;
        SpellManaPayment payment;
        ManaPayment unitsSpent;
        // A {C} symbol can be paid only with colorless mana (CR 107.4c), so an any-color permission
        // converts only the colored symbols; the generic shortcut, any type's, lets any mana pay {C} (CR 118.14).
        boolean anyManaType = manaSpending.isAny();
        boolean anyColorForColoredSymbols = manaSpending == AnyManaSpending.AS_THOUGH_ANY_COLOR
                && hasColorlessSymbol(gameData, card);
        ManaSpendPermissions castPermissionsBefore = anyColorForColoredSymbols
                ? manaSpendRules.allowForCast(gameData, playerId,
                        ManaSpendPermissions.of(AnyManaSpending.AS_THOUGH_ANY_COLOR))
                : gameData.castSpendPermissions.get(playerId);
        pool.beginSpendLog();
        try {
            payment = computeSpellManaPayment(gameData, playerId, card, effectiveXValue, convokeContributions,
                    null, false, faceDownCostAdjustment, 0, 0, additionalManaCost, "", sourceZone,
                    anyManaType && !anyColorForColoredSymbols, false, replacementManaCost, List.of(), castFaceDown);
        } finally {
            ManaSpendRules.restoreCastPermissions(gameData, playerId, castPermissionsBefore);
            unitsSpent = pool.endSpendLog();
        }
        notifyTaxPayment(gameData, playerId, card, effectiveXValue, sourceZone, false, false);
        gameData.addSpellCastManaSpent(card.getId(), payment.manaSpent());
        recordSpentManaSources(gameData, card, unitsSpent);
        return payment.phyrexianManaPaidWithLife();
    }

    private void notifyTaxPayment(GameData gameData, UUID payingPlayerId, Card card, int xValue,
                                  Zone sourceZone, boolean kicked, boolean collectEvidenceCostPaid) {
        notifyTaxPayment(gameData, payingPlayerId, card, xValue, sourceZone, kicked, collectEvidenceCostPaid,
                List.of());
    }

    /**
     * Fires "opponent pays a tax" triggers for each opponent whose spell-cost increase was paid, including
     * targeting taxes ("spells your opponents cast that target ~ cost {N} more", Icefall Regent) for the
     * announced targets.
     */
    private void notifyTaxPayment(GameData gameData, UUID payingPlayerId, Card card, int xValue,
                                  Zone sourceZone, boolean kicked, boolean collectEvidenceCostPaid,
                                  List<UUID> castTargetIds) {
        Map<UUID, Integer> taxes = new HashMap<>(castingCostService.getOpponentSpellTaxByController(
                gameData, payingPlayerId, card, xValue, sourceZone, kicked, collectEvidenceCostPaid));
        castingCostService.getTargetingSubtypeTaxByController(
                        gameData, payingPlayerId, null, castTargetIds, false)
                .forEach((taxingPlayerId, amount) -> taxes.merge(taxingPlayerId, amount, Integer::sum));
        taxes.forEach((taxingPlayerId, amount) -> ActionEvents.taxPaid(
                gameData, payingPlayerId, taxingPlayerId, amount));
    }

    /**
     * Notes what produced the mana a spell's cost spent: how much came from creatures, snow sources (per
     * color), Treasures, other artifacts, Caves and Deserts, and which watched permanents produced some.
     *
     * @param unitsSpent the units the payment spent from the caster's pool
     */
    private void recordSpentManaSources(GameData gameData, Card card, ManaPayment unitsSpent) {
        UUID cardId = card.getId();
        gameData.setSpellCastCreatureManaSpent(cardId, unitsSpent.count(ManaSourceTrait.CREATURE));
        EnumMap<ManaColor, Integer> snowSpent = unitsSpent.countByColor(ManaSourceTrait.SNOW);
        gameData.setSpellCastSnowManaSpent(cardId, unitsSpent.count(ManaSourceTrait.SNOW));
        gameData.setSpellCastSnowManaSpentByColor(cardId, snowSpent);
        int treasureSpent = unitsSpent.count(ManaSourceTrait.TREASURE);
        gameData.addSpellCastTreasureManaSpent(cardId, treasureSpent);
        gameData.setSpellCastCaveManaSpent(cardId, unitsSpent.count(ManaSourceTrait.CAVE));
        gameData.setSpellCastDesertManaSpent(cardId, unitsSpent.count(ManaSourceTrait.DESERT));
        if (treasureSpent > 0) {
            gameData.markSpellCastUsedTreasureMana(cardId);
        }
        gameData.addSpellCastArtifactManaSpent(cardId,
                treasureSpent + unitsSpent.count(ManaSourceTrait.ARTIFACT));
        unitsSpent.spellCastTriggerSources().forEach((sourceId, spent) -> {
            gameData.addSpellCastManaSource(cardId, sourceId);
            gameData.addSpellCastManaSourceAmount(cardId, sourceId, spent);
        });
    }

    private String repeatAdditionalTargetManaCost(Card card, int extraTargetCount) {
        String perTargetCost = card.getAdditionalManaCostPerExtraTarget();
        if (perTargetCost == null || perTargetCost.isEmpty() || extraTargetCount == 0) {
            return "";
        }
        return perTargetCost.repeat(extraTargetCount);
    }

    /**
     * The mana contributions the selected permanents would make via convoke or improvise. Convoke
     * sources contribute their color when possible; improvise-only artifacts contribute generic
     * mana. They are chosen to pay {@code cost}, the mana of the spell's total cost, with
     * {@code additionalGeneric} more generic mana (CR 702.51a). Throws if a source is missing, not a
     * legal source, or already tapped.
     */
    private List<ManaColor> collectConvokeContributions(GameData gameData, UUID playerId, Card card,
                                                         List<UUID> convokeCreatureIds,
                                                         boolean hasConvoke, boolean hasImprovise,
                                                         ManaCost cost, int additionalGeneric) {
        if (new HashSet<>(convokeCreatureIds).size() != convokeCreatureIds.size()) {
            throw new IllegalStateException("A permanent cannot be tapped twice to pay for convoke or improvise");
        }
        List<ManaColor> contributions = new ArrayList<>();
        List<Set<ManaColor>> convokeColors = new ArrayList<>();
        Map<ManaColor, Integer> remainingColored = new EnumMap<>(ManaColor.class);
        if (cost != null) {
            remainingColored.putAll(cost.getColoredCosts());
        }
        List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
        for (UUID creatureId : convokeCreatureIds) {
            Permanent creature = battlefield.stream()
                    .filter(p -> p.getId().equals(creatureId))
                    .findFirst()
                    .orElse(null);
            if (creature == null) {
                throw new IllegalStateException(hasConvoke
                        ? "Convoke creature not found on your battlefield"
                        : "Improvise artifact not found on your battlefield");
            }
            boolean isCreature = gameQueryService.isCreature(gameData, creature);
            boolean isArtifact = gameQueryService.isArtifact(gameData, creature);
            if ((!hasConvoke || !isCreature) && (!hasImprovise || !isArtifact)) {
                throw new GameActionException(GameText.of(FaceDownVisibility.ref(gameData, creature),
                        (hasConvoke && !hasImprovise ? " is not a creature" : " is not an artifact")));
            }
            if (creature.isTapped()) {
                throw new GameActionException(GameText.of(FaceDownVisibility.ref(gameData, creature),
                        " is already tapped"));
            }
            if (creature.isTapRestrictedUnlessAttacking()) {
                throw new GameActionException(GameText.of(FaceDownVisibility.ref(gameData, creature),
                        " can't become tapped unless it is attacking"));
            }
            if (gameQueryService.cantBeChosen(gameData, creature)) {
                throw new GameActionException(GameText.of(FaceDownVisibility.ref(gameData, creature),
                        " can't be chosen"));
            }
            if (hasImprovise && isArtifact && (!hasConvoke || !isCreature)) {
                contributions.add(null);
                convokeColors.add(Set.of());
                continue;
            }
            Set<CardColor> creatureColors = gameQueryService.getEffectiveColors(gameData, creature);
            convokeColors.add(creatureColors.stream()
                    .map(color -> ManaColor.fromCode(color.getCode()))
                    .filter(java.util.Objects::nonNull).collect(java.util.stream.Collectors.toSet()));
            ManaColor contribution = creatureColors == null || creatureColors.isEmpty()
                    ? null
                    : creatureColors.stream()
                            .map(color -> ManaColor.fromCode(color.getCode()))
                            .filter(java.util.Objects::nonNull)
                            .filter(color -> remainingColored.getOrDefault(color, 0) > 0)
                            .findFirst()
                            .orElse(null);
            if (contribution != null) {
                remainingColored.merge(contribution, -1, Integer::sum);
            }
            if (contribution == null) {
                CardColor creatureColor = gameQueryService.getEffectiveColor(gameData, creature);
                contribution = creatureColor != null ? ManaColor.fromCode(creatureColor.getCode()) : null;
                if (contribution == null && creatureColors != null) {
                    contribution = creatureColors.stream()
                            .map(color -> ManaColor.fromCode(color.getCode()))
                            .filter(java.util.Objects::nonNull)
                            .findFirst().orElse(null);
                }
            }
            contributions.add(contribution);
        }
        // A spell that can't be paid with mana (Hogaak) can only be paid by convoke and delve, so
        // floating mana never counts toward the convoke payment.
        ManaPool pool = card.isRequiresNoMana() ? new ManaPool() : gameData.playerManaPools.get(playerId);
        List<ManaColor> chosen = cost == null ? null
                : com.github.laxika.magicalvibes.service.cast.ConvokePaymentSupport.choose(
                        cost, pool, spellContext(gameData, playerId, card), additionalGeneric, convokeColors);
        return chosen == null ? contributions : chosen;
    }

    /**
     * The mana part of a spell's total cost convoke and improvise may pay (CR 702.51a, 702.51b): {@code cost},
     * {@code null} for a spell with no mana cost and nothing else to pay, with {@code additionalGeneric} more generic
     * mana, less when negative.
     */
    private record ConvokedCost(ManaCost cost, int additionalGeneric) {
    }

    /**
     * The total cost (CR 601.2f) the convoke or improvise sources of the cast help pay: the price an effect or a named
     * alternative cost has it pay, else its mana cost, with the mana of its additional costs,
     * {@code foldedAdditionalMana} (its kicker and buyback) among them, the announced X, its cost increases and its
     * reductions. The mana delve and the reductions paid for by a sacrifice or a counter take off isn't known yet; the
     * payment refuses more sources than the cost they leave has mana.
     */
    private ConvokedCost convokedCost(CastContext ctx, CastOrigin origin, SpellChoices choices, CastTargets targets,
                                      TotalCost totalCost, List<UUID> castTargetIds, int targetBasedCostReduction,
                                      String foldedAdditionalMana) {
        GameData gameData = ctx.gameData();
        UUID playerId = ctx.player().getId();
        Card castFace = choices.castFace();
        AdditionalSpellCostService.ExtractedCosts additionalCosts = choices.additionalCosts();
        CastSource castSource = gameData.castSourceOf(playerId);
        String price = totalCost.chosenBattlefieldAlternativeManaCost() != null
                ? totalCost.chosenBattlefieldAlternativeManaCost()
                : castSource == null || castSource.resolution() == null ? null
                : castSource.resolution().replacementManaCost();
        String ownManaCost = gameData.baseManaCostOf(castFace);
        String mana = (price != null ? price : ownManaCost != null ? ownManaCost : "") + choices.perTargetManaCost()
                + alternativeAdditionalManaSuffix(additionalCosts, choices.costSelection()) + foldedAdditionalMana
                + spliceManaCostSuffix(choices.pendingSpliceCosts()) + choices.escalateManaSuffix();
        if (mana.isEmpty() && price == null) {
            return new ConvokedCost(null, 0);
        }
        ManaCost cost = castingCostService.applyColoredManaCostReductions(gameData, playerId, castFace,
                new ManaCost(mana.isEmpty() ? "{0}" : mana), castTargetIds);
        int x = castFaceXValue(gameData, castFace, choices.castModalBackFace(), choices.effectiveXValue());
        int waterbend = isWaterbendCostPaid(additionalCosts, ctx.waterbendPaid())
                ? additionalCosts.waterbendCost().effectiveAmount(x) : 0;
        int changeOutsideModifiers = targets.targetingTax + choices.perTargetCost() + waterbend
                + graveyardGrantCostIncrease(gameData, playerId, castTargetIds) - targetBasedCostReduction
                - totalCost.exileFromHandCostReduction() - totalCost.exileFromGraveyardCostReduction()
                - totalCost.tapCreaturesCostReduction();
        int change = castingCostService.getTotalCostChange(gameData, playerId, castFace, x, origin.castSourceZone(),
                ctx.kicked(), choices.collectEvidenceCostPaid(), price, changeOutsideModifiers);
        return new ConvokedCost(cost, change + (cost.hasX() ? x * cost.getXSymbolCount() : 0));
    }

    /**
     * Refuses {@code contributions} that tap more creatures or artifacts than {@code convoked} has mana for: each one
     * pays for one mana of the total cost rather than adding mana (CR 702.51a, 702.51b), so one the others leave nothing
     * for can't be tapped, whatever mana its caster has.
     */
    private static void requireEachContributionNeeded(Card card, ConvokedCost convoked,
                                                      List<ManaColor> contributions) {
        if (convoked.cost() == null) {
            return;
        }
        for (int i = 0; i < contributions.size(); i++) {
            List<ManaColor> withoutCreature = new ArrayList<>(contributions);
            withoutCreature.remove(i);
            if (convoked.cost().canPayWithConvoke(new ManaPool(), convoked.additionalGeneric(), withoutCreature)) {
                throw new IllegalStateException("Cannot convoke more creatures than the spell's total cost for "
                        + card.getName());
            }
        }
    }

    /**
     * Casting-assistance contributions previewed before the cast is committed, for affordability
     * checks of {@code cost} with {@code additionalGeneric} more generic mana. Returns an empty list when
     * the card has no assistance keyword or no sources were offered.
     */
    private List<ManaColor> planConvokeContributions(GameData gameData, UUID playerId, Card card,
                                                     List<UUID> convokeCreatureIds, ManaCost cost,
                                                     int additionalGeneric) {
        if (convokeCreatureIds == null || convokeCreatureIds.isEmpty()) return List.of();
        boolean hasConvoke = card.getKeywords().contains(Keyword.CONVOKE)
                || hasSpellCastingAbilityGrantForCard(gameData, playerId, card, Keyword.CONVOKE);
        boolean hasImprovise = card.getKeywords().contains(Keyword.IMPROVISE)
                || hasSpellCastingAbilityGrantForCard(gameData, playerId, card, Keyword.IMPROVISE);
        if (!hasConvoke && !hasImprovise) {
            return List.of();
        }
        return collectConvokeContributions(gameData, playerId, card, convokeCreatureIds, hasConvoke, hasImprovise, cost,
                additionalGeneric);
    }

    private record SpellManaPayment(int manaSpent, int phyrexianManaPaidWithLife) {
    }

    private SpellManaPayment computeSpellManaPayment(GameData gameData, UUID playerId, Card card, int effectiveXValue,
                                        List<ManaColor> convokeContributions, Integer phyrexianLifeCount,
                                        boolean kicked, int extraCostReduction, int targetingTax,
                                        int additionalGenericCost, String additionalManaCost,
                                        String escalateManaSuffix, Zone sourceZone) {
        return computeSpellManaPayment(gameData, playerId, card, effectiveXValue, convokeContributions,
                phyrexianLifeCount, kicked, extraCostReduction, targetingTax, additionalGenericCost,
                additionalManaCost, escalateManaSuffix, sourceZone, false, false);
    }

    private SpellManaPayment computeSpellManaPayment(GameData gameData, UUID playerId, Card card, int effectiveXValue,
                                        List<ManaColor> convokeContributions, Integer phyrexianLifeCount,
                                        boolean kicked, int extraCostReduction, int targetingTax,
                                        int additionalGenericCost, String additionalManaCost,
                                        String escalateManaSuffix, Zone sourceZone,
                                        boolean anyManaType, boolean collectEvidenceCostPaid) {
        return computeSpellManaPayment(gameData, playerId, card, effectiveXValue, convokeContributions,
                phyrexianLifeCount, kicked, extraCostReduction, targetingTax, additionalGenericCost,
                additionalManaCost, escalateManaSuffix, sourceZone, anyManaType, collectEvidenceCostPaid, null);
    }

    private SpellManaPayment computeSpellManaPayment(GameData gameData, UUID playerId, Card card, int effectiveXValue,
                                        List<ManaColor> convokeContributions, Integer phyrexianLifeCount,
                                        boolean kicked, int extraCostReduction, int targetingTax,
                                        int additionalGenericCost, String additionalManaCost,
                                        String escalateManaSuffix, Zone sourceZone,
                                        boolean anyManaType, boolean collectEvidenceCostPaid,
                                        String replacementManaCost) {
        return computeSpellManaPayment(gameData, playerId, card, effectiveXValue, convokeContributions,
                phyrexianLifeCount, kicked, extraCostReduction, targetingTax, additionalGenericCost,
                additionalManaCost, escalateManaSuffix, sourceZone, anyManaType, collectEvidenceCostPaid,
                replacementManaCost, List.of());
    }

    private SpellManaPayment computeSpellManaPayment(GameData gameData, UUID playerId, Card card, int effectiveXValue,
                                        List<ManaColor> convokeContributions, Integer phyrexianLifeCount,
                                        boolean kicked, int extraCostReduction, int targetingTax,
                                        int additionalGenericCost, String additionalManaCost,
                                        String escalateManaSuffix, Zone sourceZone,
                                        boolean anyManaType, boolean collectEvidenceCostPaid,
                                        String replacementManaCost, List<UUID> castTargetIds) {
        return computeSpellManaPayment(gameData, playerId, card, effectiveXValue, convokeContributions,
                phyrexianLifeCount, kicked, extraCostReduction, targetingTax, additionalGenericCost,
                additionalManaCost, escalateManaSuffix, sourceZone, anyManaType, collectEvidenceCostPaid,
                replacementManaCost, castTargetIds, false);
    }

    /** As the overload above, for a spell cast face down when {@code castFaceDown} (CR 708.4). */
    private SpellManaPayment computeSpellManaPayment(GameData gameData, UUID playerId, Card card, int effectiveXValue,
                                        List<ManaColor> convokeContributions, Integer phyrexianLifeCount,
                                        boolean kicked, int extraCostReduction, int targetingTax,
                                        int additionalGenericCost, String additionalManaCost,
                                        String escalateManaSuffix, Zone sourceZone,
                                        boolean anyManaType, boolean collectEvidenceCostPaid,
                                        String replacementManaCost, List<UUID> castTargetIds, boolean castFaceDown) {
        final Zone effectiveSourceZone = playerId.equals(gameData.commandCastPlayerId) ? Zone.COMMAND : sourceZone;
        // Every payment made for this spell may spend the restricted mana units it meets, and spends first the mana
        // whose riders fire for it.
        ManaSpendContext spendContext = spellContext(gameData, playerId, (castFaceDown
                ? ManaSpendRules.faceDownSpell(card)
                : ManaPaidFor.Spell.of(card, kicked && !card.hasKeyword(Keyword.BARGAIN), effectiveXValue))
                .withCast(ManaSpendRules.castFacts(gameData, playerId, effectiveSourceZone)));
        return computeSpellManaPaymentInternal(gameData, playerId, card, effectiveXValue,
                convokeContributions, phyrexianLifeCount, kicked, extraCostReduction, targetingTax,
                additionalGenericCost, additionalManaCost, escalateManaSuffix, effectiveSourceZone,
                anyManaType, collectEvidenceCostPaid, replacementManaCost, castTargetIds, spendContext);
    }

    /** {@code playerId}'s payment from their pool for {@code paidFor} ({@link ManaSpendRules#contextFor}). */
    private ManaSpendContext paymentContext(GameData gameData, UUID playerId, ManaPaidFor paidFor) {
        return ManaSpendRules.contextFor(manaSpendRules, gameData, playerId, paidFor);
    }

    /** {@code playerId}'s payment from their pool for {@code spell}. */
    private ManaSpendContext spellContext(GameData gameData, UUID playerId, ManaPaidFor.Spell spell) {
        return paymentContext(gameData, playerId, spell);
    }

    /** {@code playerId}'s payment from their pool for casting {@code card}. */
    private ManaSpendContext spellContext(GameData gameData, UUID playerId, Card card) {
        return spellContext(gameData, playerId, new ManaPaidFor.Spell(card));
    }

    /**
     * The mana cost printed on {@code card}, restored on the runtime copy after the cost of a chosen mode was set on it;
     * the perpetual stores are keyed apart from it.
     */
    private static String printedManaCostOf(Card card) {
        return card.getManaCost();
    }

    /**
     * Pays {@code alternativeCost}, a permanent's or a "next spell" permission's alternative cost, rather than
     * {@code card}'s mana cost: its life, energy or mana, with the spell's additional mana costs and
     * {@code additionalCost} more generic mana, which an alternative cost still pays (CR 118.9d).
     */
    private SpellManaPayment payAlternativeCostSelection(GameData gameData, UUID playerId, Card card, ManaPool pool,
                                                         ManaSpendContext spendContext,
                                                         int before, int additionalCost, String additionalCostsMana,
                                                         boolean blackManaLifePaymentPermission,
                                                         CastingCostService.AlternativeCostSelection alternativeCost) {
        if (alternativeCost.nonManaCost() instanceof AlternativeSpellCost nonManaCost
                && nonManaCost.kind()
                == AlternativeSpellCost.Kind.PAY_LIFE_EQUAL_TO_SPELL_MANA_VALUE) {
            payCostWithoutOwnMana(gameData, playerId, card, pool, spendContext, additionalCost, additionalCostsMana);
            lifeSupport.applyLifePayment(gameData, playerId, gameData.manaValueOf(card),
                    card.getName());
            castingCostService.consumeAlternativeCost(alternativeCost, gameData);
            return new SpellManaPayment(before - pool.getTotalAllMana(), 0);
        }
        if (alternativeCost.nonManaCost() instanceof AlternativeSpellCost nonManaCost
                && nonManaCost.kind() == AlternativeSpellCost.Kind.PAY_ENERGY) {
            payCostWithoutOwnMana(gameData, playerId, card, pool, spendContext, additionalCost, additionalCostsMana);
            int currentEnergy = gameData.playerEnergyCounters.getOrDefault(playerId, 0);
            if (currentEnergy < nonManaCost.fixedAmount()) {
                throw new IllegalStateException("Not enough energy to pay alternative spell cost");
            }
            gameData.setPlayerEnergyCounters(playerId, currentEnergy - nonManaCost.fixedAmount());
            gameLogService.append(gameData, GameLog.text(gameData.playerIdToName
                    .getOrDefault(playerId, "Player") + " pays " + nonManaCost.fixedAmount()
                    + " energy counter(s) to cast " + card.getName() + "."));
            castingCostService.consumeAlternativeCost(alternativeCost, gameData);
            return new SpellManaPayment(before - pool.getTotalAllMana(), 0);
        }
        ManaCost altCost = castingCostService.applyColoredManaCostReductions(
                gameData, playerId, card, new ManaCost(alternativeCost.manaCost() + additionalCostsMana));
        if (blackManaLifePaymentPermission) {
            altCost = altCost.withBlackManaAsPhyrexian();
        }
        if (!altCost.canPay(pool, spendContext, 0, additionalCost)) {
            throw new NotEnoughManaException("Not enough mana to pay additional spell costs");
        }
        altCost.pay(pool, spendContext, 0, additionalCost);
        castingCostService.consumeAlternativeCost(alternativeCost, gameData);
        return new SpellManaPayment(before - pool.getTotalAllMana(), 0);
    }

    /**
     * Pays the mana of the total cost of {@code card} cast for life or energy: its additional mana costs and its cost
     * increases, less its reductions (CR 118.9d, 601.2f).
     */
    private void payCostWithoutOwnMana(GameData gameData, UUID playerId, Card card, ManaPool pool,
                                       ManaSpendContext spendContext, int additionalCost, String additionalCostsMana) {
        ManaCost cost = castingCostService.costWithoutOwnMana(gameData, playerId, card, additionalCostsMana);
        if (!cost.canPay(pool, spendContext, 0, additionalCost)) {
            throw new NotEnoughManaException("Not enough mana to pay additional spell costs");
        }
        cost.pay(pool, spendContext, 0, additionalCost);
    }

    private SpellManaPayment computeSpellManaPaymentInternal(GameData gameData, UUID playerId, Card card, int effectiveXValue,
                                        List<ManaColor> convokeContributions, Integer phyrexianLifeCount,
                                        boolean kicked, int extraCostReduction, int targetingTax,
                                        int additionalGenericCost, String additionalManaCost,
                                        String escalateManaSuffix, Zone sourceZone,
                                        boolean anyManaType, boolean collectEvidenceCostPaid,
                                        String replacementManaCost, List<UUID> castTargetIds,
                                        ManaSpendContext spendContext) {
        gameData.unusedSpellCostReduction = 0;
        String suffix = escalateManaSuffix != null ? escalateManaSuffix : "";
        String ownManaCost = gameData.baseManaCostOf(card);
        String baseMana = ownManaCost != null ? ownManaCost : "";
        boolean hasExileManaCostOverride = false;
        if (replacementManaCost != null) {
            baseMana = replacementManaCost;
            hasExileManaCostOverride = true;
        } else if (sourceZone == Zone.EXILE || gameData.castCopyCreationZones.containsKey(card.getId())) {
            // A copy waiting in exile keeps its cast's replacement cost although it is cast from its creation zone.
            var exilePlayCostModifier = gameData.exilePlayCostModifier(card.getId());
            if (exilePlayCostModifier != null
                    && playerId.equals(exilePlayCostModifier.permittedPlayerId())
                    && exilePlayCostModifier.replacementManaCost() != null) {
                baseMana = exilePlayCostModifier.replacementManaCost();
                hasExileManaCostOverride = true;
            }
        }
        String extraMana = additionalManaCost != null ? additionalManaCost : "";
        String additionalCostsMana = extraMana + suffix;
        String totalMana = baseMana + additionalCostsMana;
        if (ownManaCost != null && totalMana.isEmpty()
                && !gameData.perpetualManaCostIncreases.containsKey(card.getId())) {
            return new SpellManaPayment(0, 0);
        }
        // A spell that can't be cast with mana (Hogaak) is paid only by convoke and delve, so floating
        // mana never counts toward its cost.
        ManaPool pool = card.isRequiresNoMana() ? new ManaPool() : gameData.playerManaPools.get(playerId);
        int before = pool.getTotalAllMana();
        // The total starts from the cost the cast pays, a replacement mana cost being one (CR 601.2f, 118.9d); the
        // chosen targets' and the additional costs' changes count toward a minimum total cost.
        int changeOutsideModifiers = -extraCostReduction + targetingTax + additionalGenericCost;
        ToIntFunction<String> additionalCostFor = paidManaCost -> castingCostService.getTotalCostChange(
                gameData, playerId, card, effectiveXValue, sourceZone, kicked, collectEvidenceCostPaid,
                paidManaCost, changeOutsideModifiers);
        String paidReplacementManaCost = hasExileManaCostOverride ? baseMana : null;
        int additionalCost = additionalCostFor.applyAsInt(paidReplacementManaCost);

        // Alternative zero cost (e.g. Rooftop Storm, As Foretold): skip the mana cost, but escalate
        // is still paid (CR 702.124c — free cast waives the mana cost, not additional costs).
        if (!hasExileManaCostOverride && effectiveXValue == 0
                && castingCostService.consumeFreeCastFromBattlefield(gameData, playerId, card, sourceZone)) {
            ManaCost additionalCosts = castingCostService.applyColoredManaCostReductions(
                    gameData, playerId, card, new ManaCost(additionalCostsMana), castTargetIds);
            int freeCastAdditionalCost = additionalCostFor.applyAsInt("");
            if (!additionalCosts.canPay(pool, spendContext, 0, freeCastAdditionalCost)) {
                throw new NotEnoughManaException("Not enough mana to pay additional spell costs");
            }
            additionalCosts.pay(pool, spendContext, 0, freeCastAdditionalCost);
            return new SpellManaPayment(before - pool.getTotalAllMana(), 0);
        }
        castingCostService.discardNextSpellFreeCastPermission(gameData, playerId, card);

        // Phyrexian symbols the player chose to pay with life are no longer mana the reductions can
        // remove (CR 601.2b fixes the choice before CR 601.2f totals the cost), so set them aside first.
        ManaCost printedCost = new ManaCost(totalMana);
        int phyrexianSymbolsPaidWithLife = phyrexianLifeCount == null
                ? 0 : Math.max(0, Math.min(phyrexianLifeCount, printedCost.getPhyrexianManaCount()));
        ManaCost cost = castingCostService.applyColoredManaCostReductions(
                gameData, playerId, card, printedCost.withoutPhyrexianSymbols(phyrexianSymbolsPaidWithLife),
                castTargetIds);
        if (convokeContributions != null
                && convokeContributions.size() > cost.getManaValue() - cost.getGenericCost()
                + Math.max(0, cost.getGenericCost() - cost.getUnusedReduction() + additionalCost
                + effectiveXValue * cost.getXSymbolCount())) {
            throw new IllegalStateException("Cannot convoke or improvise more mana than the spell's total cost");
        }
        boolean blackManaLifePaymentPermission = gameQueryService.canPayBlackManaWithLife(gameData, playerId);
        if (blackManaLifePaymentPermission) {
            cost = cost.withBlackManaAsPhyrexian();
        }

        if (!hasExileManaCostOverride && CastingCostService.announcesManaPaymentAlternativeCost(gameData)) {
            // The permanent's or "next spell" permission's cost the cast names, paid rather than the mana cost
            // (CR 118.9); a cast pays one only when it names it (CR 601.2b, 118.9a).
            CastingCostService.AlternativeCostSelection named = castingCostService.namedAlternativeCostSelection(
                    gameData, playerId, card, pool, additionalCostFor, sourceZone);
            if (named == null) {
                throw new IllegalStateException("Cannot pay the alternative cost");
            }
            return payAlternativeCostSelection(gameData, playerId, card, pool, spendContext, before,
                    additionalCostFor.applyAsInt(named.paidManaCost()), additionalCostsMana,
                    blackManaLifePaymentPermission, named);
        }
        boolean hasPayableManaCost = ownManaCost != null || hasExileManaCostOverride;
        if (hasPayableManaCost && card.isRequiresCreatureMana()) {
            if (!cost.canPayCreatureOnly(pool, spendContext, additionalCost)) {
                throw new IllegalStateException("Can only spend mana produced by creatures to cast this spell");
            }
            cost.payCreatureOnly(pool, spendContext, additionalCost);
            return new SpellManaPayment(before - pool.getTotalAllMana(), phyrexianSymbolsPaidWithLife);
        }
        if (hasPayableManaCost && card.isRequiresBasicLandMana()) {
            if (!cost.canPayBasicLandOnly(pool, spendContext, effectiveXValue, additionalCost)) {
                throw new IllegalStateException("Can only spend mana produced by basic lands to cast this spell");
            }
            cost.payBasicLandOnly(pool, spendContext, effectiveXValue, additionalCost);
            return new SpellManaPayment(before - pool.getTotalAllMana(), phyrexianSymbolsPaidWithLife);
        }

        // Vizier of the Menagerie: eligible spells (e.g. creature spells) may be paid with mana of any
        // type — pay the whole cost as generic. Convoke handles its own colour selection, so defer to
        // the normal path when creatures were tapped for it.
        boolean pendingAnyManaType = gameData.hasPendingAnyManaTypeForNextSpellThisTurn(playerId);
        boolean battlefieldAnyManaType = castingPermissionService.canSpendAnyManaTypeFromBattlefield(
                gameData, playerId, card);
        boolean cardAnyManaType = castingPermissionService.canSpendAnyManaTypeFromCard(card);
        // A purely generic cost is paid with colorless mana without the any-type permission, so the
        // permission is kept for a later spell that actually needs a colored mana conversion.
        boolean usesPendingAnyManaType = pendingAnyManaType && !anyManaType && !battlefieldAnyManaType
                && !baseMana.isEmpty() && !cost.getColoredCosts().isEmpty();
        if (hasPayableManaCost && (convokeContributions == null || convokeContributions.isEmpty())
                && (anyManaType || cardAnyManaType || battlefieldAnyManaType || usesPendingAnyManaType)
                && !(blackManaLifePaymentPermission && cost.hasPhyrexianMana())) {
            if (usesPendingAnyManaType && !additionalCostsMana.isEmpty()) {
                return payBaseManaCostWithPendingAnyManaType(gameData, playerId, card, baseMana,
                        additionalCostsMana, effectiveXValue, additionalCost, before, pool, spendContext);
            }
            if (!cost.canPayAsGeneric(pool, effectiveXValue, additionalCost)) {
                throw new NotEnoughManaException("Not enough mana to pay spell");
            }
            cost.payAsGeneric(pool, spendContext, effectiveXValue, additionalCost);
            if (gameData.hasPendingAnyManaTypeForNextSpellThisTurn(playerId)) {
                gameData.markSpellPaidUsingPendingAnyManaType(card.getId());
            }
        return new SpellManaPayment(before - pool.getTotalAllMana(), phyrexianSymbolsPaidWithLife);
    }

        // Check if we should use a non-zero alternative cost from the battlefield (e.g. Jodah)
        // Use the alternative cost if the normal cost can't be paid but the alternative can
        boolean normallyPayable;
        if (!hasPayableManaCost) {
            normallyPayable = false;
        } else if (convokeContributions != null && !convokeContributions.isEmpty()) {
            normallyPayable = cost.canPayWithConvoke(pool, spendContext,
                    additionalCost + effectiveXValue * cost.getXSymbolCount(), convokeContributions);
        } else if (cost.hasX() && card.hasXColorRestriction()) {
            normallyPayable = cost.canPay(pool, spendContext, effectiveXValue, card.getXColorRestrictions(),
                    additionalCost);
        } else {
            normallyPayable = cost.canPay(pool, spendContext, cost.hasX() ? effectiveXValue : 0, additionalCost);
        }
        if (!normallyPayable) {
            if (hasExileManaCostOverride) {
                throw new NotEnoughManaException("Not enough mana to pay spell");
            }
            if (targetingTax > 0) {
                throw new NotEnoughManaException("Not enough mana to pay targeting tax");
            }
            if (additionalGenericCost > 0) {
                throw new NotEnoughManaException("Not enough mana to pay additional generic cost");
            }
            if (!extraMana.isEmpty()) {
                throw new NotEnoughManaException("Not enough mana to pay additional mana cost");
            }
            if (!suffix.isEmpty()) {
                throw new NotEnoughManaException("Not enough mana to pay escalate cost");
            }
            throw new NotEnoughManaException("Not enough mana to pay spell");
        }

        // Pay Phyrexian mana first so colored mana is reserved for Phyrexian symbols before
        // generic costs consume it. Without an explicit player choice, use mana only where the
        // rest of the cost stays payable, falling back to life otherwise (playability assumes
        // life is always an option).
        int previewLifeCost = 2 * phyrexianSymbolsPaidWithLife;
        // A payment made outside a cast (an Omen's) opens a scope of its own for the passes below to price through.
        boolean ownCostScope = gameData.castInProgress == null;
        if (ownCostScope) {
            gameData.castInProgress = new CastCostScope();
        }
        int costModifierOffset = gameData.castInProgress.minimumManaOffset;
        for (int pass = 0; pass < 3; pass++) {
            previewLifeCost = 2 * phyrexianSymbolsPaidWithLife;
            if (cost.hasPhyrexianMana()) {
                ManaPool previewPool = new ManaPool(pool);
                if (phyrexianLifeCount != null) {
                    previewLifeCost += cost.payPhyrexianMana(previewPool, spendContext,
                            phyrexianLifeCount - phyrexianSymbolsPaidWithLife);
                } else {
                    int restDemand = cost.hasX() ? effectiveXValue + additionalCost : additionalCost;
                    previewLifeCost = cost.payPhyrexianManaAuto(previewPool, spendContext, restDemand);
                }
            }
            // Life paid for Phyrexian mana isn't mana, so a minimum-total-cost effect (Trinisphere) must be
            // satisfied by other mana: re-derive the cost modifier with those symbols removed and settle
            // any change in how many symbols the player pays with life.
            int lifeOffset = costModifierOffset - previewLifeCost / 2;
            if (lifeOffset == gameData.castInProgress.minimumManaOffset) {
                break;
            }
            gameData.castInProgress.minimumManaOffset = lifeOffset;
            additionalCost = additionalCostFor.applyAsInt(paidReplacementManaCost);
        }
        gameData.castInProgress.minimumManaOffset = costModifierOffset;
        if (ownCostScope) {
            gameData.castInProgress = null;
        }
        if (previewLifeCost > 0 && (gameData.getLife(playerId) < previewLifeCost
                || !gameQueryService.canPlayerLoseLife(gameData, playerId)
                || !gameQueryService.canPayLifeForCosts(gameData))) {
            throw new IllegalStateException("Cannot pay life for Phyrexian mana");
        }

        int phyrexianLifeCost = 2 * phyrexianSymbolsPaidWithLife;
        if (cost.hasPhyrexianMana()) {
            if (phyrexianLifeCount != null) {
                phyrexianLifeCost += cost.payPhyrexianMana(pool, spendContext,
                        phyrexianLifeCount - phyrexianSymbolsPaidWithLife);
            } else {
                int restDemand = cost.hasX() ? effectiveXValue + additionalCost : additionalCost;
                phyrexianLifeCost = cost.payPhyrexianManaAuto(pool, spendContext, restDemand);
            }
        }

        if (convokeContributions != null && !convokeContributions.isEmpty()) {
            // X is part of the generic demand convoke can help pay (Chord of Calling).
            cost.payWithConvoke(pool, spendContext, additionalCost + effectiveXValue * cost.getXSymbolCount(),
                    convokeContributions);
        } else if (cost.hasX() && card.hasXColorRestriction()) {
            var spentOnX = cost.pay(pool, spendContext, effectiveXValue,
                    card.getXColorRestrictions(), additionalCost, false);
            gameData.setSpellCastManaSpentOnX(card.getId(), spentOnX);
        } else {
            cost.pay(pool, spendContext, cost.hasX() ? effectiveXValue : 0, additionalCost);
        }

        if (phyrexianLifeCost > 0) {
            lifeSupport.applyLifePayment(gameData, playerId, phyrexianLifeCost, "Phyrexian mana");
        }

        if (kicked && !cost.hasX() && additionalCost < 0) {
            gameData.unusedSpellCostReduction = Math.max(0, -additionalCost - cost.getGenericCost());
        }

        // A creature tapped for convoke pays for the spell rather than mana being paid, so it adds no mana spent
        // (CR 702.51a).
        return new SpellManaPayment(before - pool.getTotalAllMana(), phyrexianLifeCost / 2);
    }

    private SpellManaPayment payBaseManaCostWithPendingAnyManaType(
            GameData gameData, UUID playerId, Card card, String baseMana, String additionalCostsMana,
            int effectiveXValue, int additionalCost, int before, ManaPool pool, ManaSpendContext spendContext) {
        ManaCost baseCost = castingCostService.applyColoredManaCostReductions(
                gameData, playerId, card, new ManaCost(baseMana));
        ManaCost additionalCostMana = castingCostService.applyColoredManaCostReductions(
                gameData, playerId, card, new ManaCost(additionalCostsMana));

        ManaPool paymentPool = new ManaPool(pool);
        if (!additionalCostMana.canPay(paymentPool, spendContext, effectiveXValue)) {
            throw new NotEnoughManaException("Not enough mana to pay spell");
        }
        additionalCostMana.pay(paymentPool, spendContext, effectiveXValue);
        if (!baseCost.canPayAsGeneric(paymentPool, effectiveXValue, additionalCost)) {
            throw new NotEnoughManaException("Not enough mana to pay spell");
        }

        additionalCostMana.pay(pool, spendContext, effectiveXValue);
        baseCost.payAsGeneric(pool, spendContext, effectiveXValue, additionalCost);
        gameData.markSpellPaidUsingPendingAnyManaType(card.getId());
        return new SpellManaPayment(before - pool.getTotalAllMana(), 0);
    }

    /**
     * The spell's "distribute N counters among any number of target creatures" effect, whose
     * per-target amounts the controller announces onto {@code StackEntry.damageAssignments}.
     */
    private DistributeCountersAmongTargetsEffect findChosenCounterDistribution(List<CardEffect> effects) {
        for (CardEffect e : effects) {
            if (e instanceof DistributeCountersAmongTargetsEffect d && d.mode() == DivisionMode.CHOSEN) {
                return d;
            }
        }
        return null;
    }

    private int effectiveMinTargetsForEffects(Card card, List<CardEffect> effects, int xValue,
                                              boolean kicked, boolean giftPromised) {
        Set<Integer> targetGroupIndices = effects.stream()
                .mapToInt(card::getEffectTargetIndex)
                .filter(index -> index >= 0)
                .boxed()
                .collect(java.util.stream.Collectors.toSet());
        return card.getTargetGroups().stream()
                .filter(target -> !card.bindsEffectToTargetGroup(target.getIndex())
                        || targetGroupIndices.contains(target.getIndex()))
                .mapToInt(target -> {
                    int min = giftPromised
                            ? target.getGiftPromisedMinTargets()
                            : kicked ? target.getKickedMinTargets() : target.getMinTargets();
                    if (!target.isXScaled()) {
                        return min;
                    }
                    return target.isExactlyXScaled() ? xValue : Math.min(xValue, min);
                })
                .sum();
    }

    private void validateDividedPreventionAssignments(GameData gameData, Card card, UUID playerId,
                                                       Map<UUID, Integer> damageAssignments,
                                                       PreventDividedDamageEffect preventDivided) {
        int expectedPrevention = amountEvaluationService.evaluate(gameData,
                preventDivided.amount(),
                com.github.laxika.magicalvibes.service.effect.AmountContext.forCasting(playerId));
        int totalPrevention = damageAssignments.values().stream().mapToInt(Integer::intValue).sum();
        if (!damageAssignments.isEmpty() && totalPrevention != expectedPrevention) {
            throw new IllegalStateException("Prevention assignments must sum to " + expectedPrevention);
        }
        if (damageAssignments.size() > expectedPrevention) {
            throw new IllegalStateException("Too many targets");
        }
        targetLegalityService.validateFlagbearerTargetChoiceForDividedAssignments(
                gameData, card, List.of(preventDivided), damageAssignments.keySet(), playerId);
        PermanentPredicate assignmentRestriction = preventDivided.targetSpec().targetPredicate()
                .permanentRestriction().orElseThrow();
        FilterContext assignmentContext = new FilterContext(gameData, card.getId(), playerId, null, null);
        for (Map.Entry<UUID, Integer> assignment : damageAssignments.entrySet()) {
            if (!gameData.playerIds.contains(assignment.getKey())) {
                Permanent target = gameQueryService.findPermanentById(gameData, assignment.getKey());
                if (target == null) {
                    throw new IllegalStateException("Invalid target");
                }
                if (!predicateEvaluationService.matchesPermanentPredicate(
                        target, assignmentRestriction, assignmentContext)) {
                    throw new IllegalStateException("Target must be a creature, planeswalker, battle, or player");
                }
                targetLegalityService.checkSpellPermanentTargetableReason(gameData, target, card, playerId,
                                List.of(preventDivided), null)
                        .ifPresent(reason -> { throw new GameActionException(reason); });
            }
            if (assignment.getValue() <= 0) {
                throw new IllegalStateException("Each prevention assignment must be positive");
            }
        }
    }

    private DealDividedDamageEffect findChosenDividedDamageEffect(List<CardEffect> effects) {
        for (CardEffect e : effects) {
            if (e instanceof DealDividedDamageEffect d
                    && d.mode() == DivisionMode.CHOSEN && !d.etbAssignments()) {
                return d;
            }
            if (e instanceof ConditionalEffect conditional) {
                DealDividedDamageEffect nested =
                        findChosenDividedDamageEffect(List.of(conditional.wrapped()));
                if (nested != null) {
                    return nested;
                }
            }
            if (e instanceof ConditionalReplacementEffect conditional) {
                if (conditional.baseEffect() != null) {
                    DealDividedDamageEffect nested =
                            findChosenDividedDamageEffect(List.of(conditional.baseEffect()));
                    if (nested != null) {
                        return nested;
                    }
                }
                if (conditional.upgradedEffect() != null) {
                    DealDividedDamageEffect nested =
                            findChosenDividedDamageEffect(List.of(conditional.upgradedEffect()));
                    if (nested != null) {
                        return nested;
                    }
                }
            }
        }
        return null;
    }

    private DealDividedDamageEffect findChosenDividedDamageEffectForCast(
            GameData gameData, UUID playerId, List<CardEffect> effects, int xValue, boolean kicked) {
        for (CardEffect e : effects) {
            if (e instanceof DealDividedDamageEffect d
                    && d.mode() == DivisionMode.CHOSEN && !d.etbAssignments()) {
                return d;
            }
            if (e instanceof ConditionalEffect conditional) {
                DealDividedDamageEffect nested = findChosenDividedDamageEffectForCast(
                        gameData, playerId, List.of(conditional.wrapped()), xValue, kicked);
                if (nested != null) {
                    return nested;
                }
            }
            if (e instanceof ConditionalReplacementEffect conditional) {
                CardEffect selected = conditionEvaluationService.isMet(
                        gameData, conditional.condition(),
                        com.github.laxika.magicalvibes.service.effect.ConditionContext
                                .forCasting(playerId, kicked, false).withXValue(xValue))
                        ? conditional.upgradedEffect() : conditional.baseEffect();
                if (selected != null) {
                    DealDividedDamageEffect nested = findChosenDividedDamageEffectForCast(
                            gameData, playerId, List.of(selected), xValue, kicked);
                    if (nested != null) {
                        return nested;
                    }
                }
            }
        }
        return null;
    }

    /**
     * Whether {@code playerId}'s cast being made is a resolution cast for its card's madness cost (CR 702.35a), which
     * an amount it divides may read (Avacyn's Judgment).
     */
    static boolean castForMadnessCost(GameData gameData, UUID playerId) {
        CastSource source = gameData.castSourceOf(playerId);
        return source != null && source.resolution() != null && source.resolution().castForMadness();
    }

    private void validateDividedDamageAssignments(GameData gameData, Card card, UUID playerId,
                                                  int resolvedXValue, UUID targetId,
                                                  Map<UUID, Integer> assignments,
                                                  DealDividedDamageEffect dividedEffect) {
        if (card.hasXScaledTargets()
                && (assignments.size() < card.getEffectiveMinTargets(resolvedXValue)
                || assignments.size() > card.getEffectiveMaxTargets(resolvedXValue))) {
            throw new IllegalStateException("Incorrect number of targets for X");
        }
        validateDividedDamageTargetability(gameData, card, playerId, assignments, dividedEffect);
        validateDividedDamageAmountsAndTypes(gameData, card, playerId, resolvedXValue, targetId,
                assignments, dividedEffect);
    }

    private void validateDividedDamageTargetability(GameData gameData, Card card, UUID playerId,
                                                     Map<UUID, Integer> assignments,
                                                     DealDividedDamageEffect dividedEffect) {
        for (UUID assignedTargetId : assignments.keySet()) {
            if (gameData.playerIds.contains(assignedTargetId)) {
                targetLegalityService.validateSpellPlayerTarget(gameData, assignedTargetId, playerId, card,
                        new com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter(
                                new com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate(
                                        com.github.laxika.magicalvibes.model.filter.PlayerRelation.ANY),
                                "Target must be a player"));
            }
            Permanent target = gameQueryService.findPermanentById(gameData, assignedTargetId);
            if (target != null) {
                targetLegalityService.checkSpellPermanentTargetableReason(gameData, target, card, playerId,
                                List.of(dividedEffect), null)
                        .ifPresent(reason -> { throw new GameActionException(reason); });
            }
        }
    }

    private void validateDividedDamageAmountsAndTypes(GameData gameData, Card card, UUID playerId,
                                                      int resolvedXValue, UUID targetId,
                                                      Map<UUID, Integer> assignments,
                                                      DealDividedDamageEffect dividedEffect) {
        if (assignments.isEmpty() && (card.hasXScaledTargets()
                || !card.getTargetGroups().isEmpty() && card.getMinTargets() == 0)) {
            return;
        }
        int totalDamage = assignments.values().stream().mapToInt(Integer::intValue).sum();
        if (dividedEffect.totalDamage() instanceof Fixed fixedTotal) {
            if (totalDamage != fixedTotal.value()) {
                throw new IllegalStateException("Damage assignments must sum to " + fixedTotal.value());
            }
            if (!dividedEffect.canTargetPlayers()) {
                for (UUID assignedTargetId : assignments.keySet()) {
                    Permanent target = gameQueryService.findPermanentById(gameData, assignedTargetId);
                    if (target == null || !isValidDividedDamagePermanentTarget(gameData, target, dividedEffect)) {
                        throw new IllegalStateException("All targets must be creatures");
                    }
                    if (dividedEffect.targetRestriction() != null
                            && !predicateEvaluationService.matchesPermanentPredicate(
                            gameData, target, dividedEffect.targetRestriction())) {
                        throw new IllegalStateException("Illegal target for divided damage");
                    }
                }
            } else {
                for (UUID assignedTargetId : assignments.keySet()) {
                    if (gameData.playerIds.contains(assignedTargetId)) {
                        continue;
                    }
                    Permanent target = gameQueryService.findPermanentById(gameData, assignedTargetId);
                    if (target == null || !isValidDividedDamagePermanentTarget(gameData, target, dividedEffect)) {
                        throw new IllegalStateException("All targets must be creatures");
                    }
                    if (card.getTargetFilter() != null
                            && !(card.getTargetFilter() instanceof PlayerPredicateTargetFilter)) {
                        predicateEvaluationService.validateTargetFilter(gameData, card.getTargetFilter(), target);
                    }
                    if (dividedEffect.targetRestriction() != null
                            && !predicateEvaluationService.matchesPermanentPredicate(
                            gameData, target, dividedEffect.targetRestriction())) {
                        throw new IllegalStateException("Illegal target for divided damage");
                    }
                }
            }
            int maxTargets = dividedEffect.maxTargets() > 0
                    ? dividedEffect.maxTargets() : fixedTotal.value();
            if (assignments.size() > maxTargets) {
                throw new IllegalStateException("Too many targets");
            }
        } else if (!(dividedEffect.totalDamage() instanceof Fixed)) {
            int expectedTotal = amountEvaluationService.evaluate(gameData, dividedEffect.totalDamage(),
                    com.github.laxika.magicalvibes.service.effect.AmountContext.forCasting(playerId, resolvedXValue,
                            castForMadnessCost(gameData, playerId)));
            // "Any number of targets" (unbounded) may choose zero targets, which deals nothing; the
            // division of CR 601.2d only applies to targets that were actually chosen.
            boolean zeroTargetsChosen = assignments.isEmpty() && dividedEffect.maxTargets() == 0
                    && card.getMinTargets() == 0;
            if (totalDamage != expectedTotal && !zeroTargetsChosen) {
                throw new IllegalStateException("Damage assignments must sum to " + expectedTotal);
            }
            if (dividedEffect.maxTargets() > 0 && assignments.size() > dividedEffect.maxTargets()) {
                throw new IllegalStateException("Too many targets");
            }
            for (Map.Entry<UUID, Integer> assignment : assignments.entrySet()) {
                UUID assignedTargetId = assignment.getKey();
                boolean isPlayer = gameData.playerIds.contains(assignedTargetId);
                if (isPlayer) {
                    if (!dividedEffect.canTargetPlayers()) {
                        throw new IllegalStateException("All targets must be creatures");
                    }
                } else {
                    Permanent target = gameQueryService.findPermanentById(gameData, assignedTargetId);
                    if (target == null) {
                        throw new IllegalStateException("Invalid target");
                    }
                    if (!isValidDividedDamagePermanentTarget(gameData, target, dividedEffect)) {
                        throw new IllegalStateException("All targets must be creatures");
                    }
                    if (dividedEffect.targetRestriction() != null
                            && !predicateEvaluationService.matchesPermanentPredicate(
                            gameData, target, dividedEffect.targetRestriction())) {
                        throw new IllegalStateException("Illegal target for divided damage");
                    }
                }
                if (assignment.getValue() <= 0) {
                    throw new IllegalStateException("Each damage assignment must be positive");
                }
            }
        } else {
            if (totalDamage != resolvedXValue) {
                throw new IllegalStateException("Damage assignments must sum to X (" + resolvedXValue + ")");
            }
            for (UUID assignedTargetId : assignments.keySet()) {
                Permanent target = gameQueryService.findPermanentById(gameData, assignedTargetId);
                if (target == null || !isValidDividedDamagePermanentTarget(gameData, target, dividedEffect)) {
                    throw new IllegalStateException("All targets must be creatures");
                }
                if (dividedEffect.targetRestriction() != null
                        && !predicateEvaluationService.matchesPermanentPredicate(
                        gameData, target, dividedEffect.targetRestriction())) {
                    throw new IllegalStateException("Illegal target for divided damage");
                }
            }
        }
        for (int amount : assignments.values()) {
            if (amount <= 0) {
                throw new IllegalStateException("Each damage assignment must be positive");
            }
        }
        if (card.getTargetFilter() instanceof PlayerPredicateTargetFilter playerFilter) {
            targetLegalityService.validateSpellPlayerTarget(gameData, targetId, playerId, playerFilter);
        }
    }

    private boolean isValidDividedDamagePermanentTarget(GameData gameData, Permanent target,
                                                        DealDividedDamageEffect dividedEffect) {
        return gameQueryService.isCreature(gameData, target)
                || (dividedEffect.canTargetPlaneswalkers()
                || dividedEffect.canTargetPlayers()) && gameQueryService.isPlaneswalker(gameData, target)
                || dividedEffect.canTargetPlayers() && gameQueryService.isBattle(gameData, target);
    }

    private DealDividedDamageEffect findKickedDividedDamageEffect(List<CardEffect> effects) {
        for (CardEffect e : effects) {
            if (e instanceof ConditionalReplacementEffect kre && kre.condition() instanceof Kicked
                    && kre.upgradedEffect() instanceof DealDividedDamageEffect ddae) {
                return ddae;
            }
        }
        return null;
    }

    /** The kicker {@code card} is cast with, its own or perpetually granted ({@link GameData#kickerOf}). */
    private static KickerEffect findKickerEffect(GameData gameData, Card card) {
        return gameData.kickerOf(card);
    }

    private BuybackEffect findBuybackEffect(Card card) {
        return card.getStaticEffects().stream()
                .filter(e -> e instanceof BuybackEffect)
                .map(e -> (BuybackEffect) e)
                .findFirst().orElse(null);
    }

    /**
     * Pays the buyback cost right after the base mana payment. On a mana shortfall the whole mana
     * payment is rolled back from {@code preManaPaymentPool} (the snapshot taken before the base
     * payment).
     */
    private void payBuybackCost(GameData gameData, Player player, Card card, BuybackEffect buybackEffect,
                                OptionalCostObjects objects, ManaPool preManaPaymentPool) {
        try {
            int manaSpent = 0;
            if (buybackEffect.hasManaCost()) {
                ManaCost buybackCost = new ManaCost(buybackEffect.cost());
                ManaPool pool = gameData.playerManaPools.get(player.getId());
                int costModifier = castingCostService.getBuybackCostModifier(gameData, player.getId(), card);
                ManaSpendContext context = spellContext(gameData, player.getId(), card);
                if (!buybackCost.canPay(pool, context, costModifier)) {
                    throw new NotEnoughManaException("Not enough mana to pay buyback cost");
                }
                int before = pool.getTotalAllMana();
                buybackCost.pay(pool, context, costModifier);
                manaSpent = before - pool.getTotalAllMana();
            }
            if (buybackEffect.hasLifeCost()) {
                payBuybackLifeCost(gameData, player, card, buybackEffect.lifeCost());
            }
            if (buybackEffect.hasSacrificeCost()) {
                payBuybackSacrificeCost(gameData, player, card, buybackEffect, objects.buybackSacrifice(),
                        objects.buybackSacrifices());
            }
            if (buybackEffect.hasDiscardCost()) {
                if (buybackEffect.hasRandomDiscardCost()) {
                    payRandomBuybackDiscardCost(gameData, player, card, buybackEffect.discardCount());
                } else {
                    payDiscardXCardsCost(gameData, player, card, new DiscardXCardsCost(),
                            buybackEffect.discardCount(), objects.buybackDiscards(gameData), -1);
                }
            }
            gameData.addSpellCastManaSpent(card.getId(), manaSpent);
        } catch (IllegalStateException e) {
            if (preManaPaymentPool != null) {
                gameData.playerManaPools.put(player.getId(), preManaPaymentPool);
            }
            throw e;
        }
    }

    private void payBuybackLifeCost(GameData gameData, Player player, Card card, PayLifeCost cost) {
        CostContext context = CostContext.spellCast(gameData, player, card);
        costHandlerRegistry.handlerFor(cost).validate(context, cost, 0, CostObjects.NONE);
        costHandlerRegistry.handlerFor(cost).pay(context, cost, 0, CostObjects.NONE);
    }

    private void payRandomBuybackDiscardCost(GameData gameData, Player player, Card card, int count) {
        CostContext context = CostContext.spellCast(gameData, player, card);
        List<Card> pool = new ArrayList<>(handCardPaymentSupport.handCards(context, null));
        if (pool.size() < count) {
            throw new IllegalStateException("Must discard a card at random to pay buyback cost");
        }
        List<Card> chosen = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            chosen.add(pool.remove(ThreadLocalRandom.current().nextInt(pool.size())));
        }
        handCardPaymentSupport.discard(context, chosen,
                line -> line.text(" at random as a buyback cost for ").card(card).text("."));
    }

    /**
     * Resolves splice (CR 702.47): validates each chosen hand card has a matching {@link SpliceEffect},
     * appends that card's SPELL effects onto the host spell, and returns the splice costs to pay.
     * Indices are pre-removal hand indices (same convention as discard-as-cost). Cards remain in hand.
     */
    private List<SpliceEffect> resolveAndAppendSpliceEffects(GameData gameData, UUID playerId, List<Card> hand,
                                                             Card hostSpell, int spellCardIndex,
                                                             List<Integer> spliceHandCardIndices,
                                                             List<CardEffect> filteredSpellEffects) {
        if (spliceHandCardIndices.isEmpty()) {
            return List.of();
        }
        if (!(hostSpell.hasType(CardType.INSTANT) || hostSpell.hasType(CardType.SORCERY))) {
            throw new IllegalStateException("Splice can only be used when casting an instant or sorcery");
        }
        Set<Integer> seen = new HashSet<>();
        List<SpliceEffect> costs = new ArrayList<>();
        List<String> splicedNames = new ArrayList<>();
        Set<Keyword> splicedKeywords = EnumSet.noneOf(Keyword.class);
        for (Integer rawIndex : spliceHandCardIndices) {
            if (rawIndex == null || rawIndex == spellCardIndex || !seen.add(rawIndex)) {
                throw new IllegalStateException("Invalid splice card index");
            }
            // Hand still contains the spell at this point (unless it is cast from elsewhere, spellCardIndex -1);
            // adjust as if it were already removed.
            int effectiveIndex = spellCardIndex >= 0 && rawIndex > spellCardIndex ? rawIndex - 1 : rawIndex;
            List<Card> remaining = new ArrayList<>(hand);
            if (spellCardIndex >= 0) {
                remaining.remove(spellCardIndex);
            }
            if (effectiveIndex < 0 || effectiveIndex >= remaining.size()) {
                throw new IllegalStateException("Invalid splice card index");
            }
            Card spliceCard = remaining.get(effectiveIndex);
            SpliceEffect splice = findMatchingSpliceEffect(spliceCard, hostSpell);
            if (splice == null) {
                throw new IllegalStateException(spliceCard.getName() + " cannot be spliced onto " + hostSpell.getName());
            }
            List<CardEffect> splicedEffects = new ArrayList<>(spliceCard.getCastingCostsAndSpellEffects());
            splicedEffects.addAll(splice.splicedEffects());
            additionalSpellCostService.extractAndRemove(splicedEffects);
            hostSpell.appendSpellTargetingFrom(spliceCard);
            if (!spliceCard.getTargetGroups().isEmpty()) {
                // The spliced text has its own "target" words (CR 702.47c), so it may target an
                // object the host spell also targets (CR 115.3).
                hostSpell.setAllowSharedTargets(true);
            }
            filteredSpellEffects.addAll(splicedEffects);
            costs.add(splice);
            splicedNames.add(spliceCard.getName());
            splicedKeywords.addAll(splice.splicedKeywords());
            gameLogService.append(gameData, GameLog.builder()
                    .text(gameData.playerIdToName.get(playerId) + " splices ")
                    .card(spliceCard)
                    .text(" onto ")
                    .card(hostSpell)
                    .text(".")
                    .build());
        }
        gameData.setSpellCastSplicedNames(hostSpell.getId(), splicedNames);
        gameData.setSpellCastSplicedKeywords(hostSpell.getId(), splicedKeywords);
        return costs;
    }

    private SpliceEffect findMatchingSpliceEffect(Card spliceCard, Card hostSpell) {
        return spliceCard.getStaticEffects().stream()
                .filter(SpliceEffect.class::isInstance)
                .map(SpliceEffect.class::cast)
                .filter(s -> s.appliesTo(hostSpell))
                .findFirst()
                .orElse(null);
    }

    private void validateSpliceCosts(GameData gameData, Player player, Card hostSpell,
                                     List<SpliceEffect> spliceCosts,
                                     List<UUID> splicePermanentIds) {
        List<UUID> ids = splicePermanentIds != null ? splicePermanentIds : List.of();
        int requiredPermanentIds = 0;
        int requiredSacrificeIds = 0;
        for (SpliceEffect splice : spliceCosts) {
            for (CastingCost cost : splice.costs()) {
                if (cost instanceof SacrificePermanentsCost sacrificeCost) {
                    requiredPermanentIds += sacrificeCost.count();
                    requiredSacrificeIds += sacrificeCost.count();
                } else if (cost instanceof TapUntappedPermanentsCost tapCost) {
                    requiredPermanentIds += tapCost.count();
                } else if (cost instanceof ReturnPermanentsCost returnCost) {
                    requiredPermanentIds += returnCost.count();
                } else if (cost instanceof EachOpponentGainsLifeCastingCost) {
                    if (gameData.orderedPlayerIds.stream().anyMatch(opponentId ->
                            !opponentId.equals(player.getId())
                                    && !gameQueryService.canPlayerGainLife(gameData, opponentId))) {
                        throw new IllegalStateException(
                                "Each opponent must be able to gain life to pay the splice cost");
                    }
                } else if (!(cost instanceof ManaCastingCost)
                        && !(cost instanceof ExileTopCardsFromGraveyardCastingCost)) {
                    throw new IllegalStateException("Unsupported splice cost component: "
                            + cost.getClass().getSimpleName());
                }
            }
        }
        if (ids.size() != requiredPermanentIds) {
            String message = requiredPermanentIds > 0 && requiredPermanentIds == requiredSacrificeIds
                    ? "Must sacrifice " + requiredPermanentIds + " permanents for the splice cost of "
                    + hostSpell.getName()
                    : "Must choose " + requiredPermanentIds + " permanents for the splice cost of "
                    + hostSpell.getName();
            throw new IllegalStateException(message);
        }
        if (ids.stream().distinct().count() != ids.size()) {
            throw new IllegalStateException("Duplicate permanents chosen for the splice cost of "
                    + hostSpell.getName());
        }

        int idIndex = 0;
        for (SpliceEffect splice : spliceCosts) {
            for (CastingCost cost : splice.costs()) {
                if (cost instanceof SacrificePermanentsCost sacrificeCost) {
                    for (int i = 0; i < sacrificeCost.count(); i++) {
                        UUID permanentId = ids.get(idIndex++);
                        additionalSpellCostService.validateSingleSacrificeCost(gameData, player, hostSpell,
                                permanentId, "a matching permanent",
                                permanent -> predicateEvaluationService.matchesPermanentPredicate(
                                        gameData, permanent, sacrificeCost.filter()));
                    }
                } else if (cost instanceof TapUntappedPermanentsCost tapCost) {
                    for (int i = 0; i < tapCost.count(); i++) {
                        additionalSpellCostService.validateSingleTapCost(gameData, player, hostSpell,
                                tapCost.filter(), ids.get(idIndex++));
                    }
                } else if (cost instanceof ReturnPermanentsCost returnCost) {
                    for (int i = 0; i < returnCost.count(); i++) {
                        validateSpliceReturnCost(gameData, player, hostSpell, returnCost.filter(), ids.get(idIndex++));
                    }
                }
            }
        }
    }

    /**
     * The splice mana costs as one mana string. They are part of the spell's total cost, so a cost
     * reduction such as Long-Forgotten Gohei's can apply to their generic mana as well.
     */
    private String spliceManaCostSuffix(List<SpliceEffect> spliceCosts) {
        StringBuilder suffix = new StringBuilder();
        for (SpliceEffect splice : spliceCosts) {
            for (CastingCost cost : splice.costs()) {
                if (cost instanceof ManaCastingCost manaCost) {
                    suffix.append(manaCost.manaCost());
                }
            }
        }
        return suffix.toString();
    }

    private void paySpliceCosts(GameData gameData, Player player, Card hostSpell,
                                List<SpliceEffect> spliceCosts, List<UUID> splicePermanentIds,
                                ManaPool preManaPaymentPool, boolean manaPaidWithSpellCost) {
        if (spliceCosts.isEmpty()) {
            return;
        }
        UUID playerId = player.getId();
        List<UUID> permanentIds = splicePermanentIds != null ? splicePermanentIds : List.of();
        try {
            int graveyardExileTotal = spliceCosts.stream().mapToInt(SpliceEffect::exileFromGraveyardCount).sum();
            validateSpliceGraveyardExileCost(gameData, player, hostSpell, graveyardExileTotal);
            for (SpliceEffect splice : spliceCosts) {
                for (CastingCost cost : splice.costs()) {
                    if (cost instanceof ManaCastingCost manaCost && !manaPaidWithSpellCost) {
                        ManaCost mana = new ManaCost(manaCost.manaCost());
                        ManaPool pool = gameData.playerManaPools.get(playerId);
                        ManaSpendContext context = spellContext(gameData, playerId, hostSpell);
                        if (!mana.canPay(pool, context, 0)) {
                            throw new NotEnoughManaException("Not enough mana to pay splice cost");
                        }
                        int before = pool.getTotalAllMana();
                        mana.pay(pool, context, 0);
                        gameData.addSpellCastManaSpent(hostSpell.getId(), before - pool.getTotalAllMana());
                    }
                }
            }

            int permanentIndex = 0;
            for (SpliceEffect splice : spliceCosts) {
                for (CastingCost cost : splice.costs()) {
                    if (cost instanceof SacrificePermanentsCost sacrificeCost) {
                        sacrificeChosenForSpell(gameData, player, hostSpell,
                                permanentIds.subList(permanentIndex, permanentIndex + sacrificeCost.count()),
                                "a matching permanent",
                                permanent -> predicateEvaluationService.matchesPermanentPredicate(
                                        gameData, permanent, sacrificeCost.filter()));
                        permanentIndex += sacrificeCost.count();
                    } else if (cost instanceof TapUntappedPermanentsCost tapCost) {
                        List<Permanent> toTap = new ArrayList<>();
                        for (int i = 0; i < tapCost.count(); i++) {
                            toTap.add(additionalSpellCostService.validateSingleTapCost(
                                    gameData, player, hostSpell, tapCost.filter(), permanentIds.get(permanentIndex++)));
                        }
                        tapForCastingCost(gameData, player, hostSpell, toTap, " to splice onto ");
                    } else if (cost instanceof ReturnPermanentsCost returnCost) {
                        List<UUID> toReturn = new ArrayList<>();
                        for (int i = 0; i < returnCost.count(); i++) {
                            toReturn.add(validateSpliceReturnCost(gameData, player, hostSpell,
                                    returnCost.filter(), permanentIds.get(permanentIndex++)).getId());
                        }
                        returnForCastingCost(gameData, player, hostSpell, toReturn);
                    }
                }
            }
            paySpliceGraveyardExileCost(gameData, player, hostSpell, graveyardExileTotal);
            for (SpliceEffect splice : spliceCosts) {
                for (CastingCost cost : splice.costs()) {
                    if (cost instanceof EachOpponentGainsLifeCastingCost lifeCost) {
                        for (UUID otherPlayerId : gameData.orderedPlayerIds) {
                            if (!otherPlayerId.equals(playerId)) {
                                lifeSupport.applyGainLife(gameData, otherPlayerId, lifeCost.amount(),
                                        hostSpell.getName());
                            }
                        }
                    }
                }
            }
        } catch (IllegalStateException e) {
            if (preManaPaymentPool != null) {
                gameData.playerManaPools.put(playerId, preManaPaymentPool);
            }
            throw e;
        }
    }

    /**
     * Validates the "exile N cards from your graveyard" splice cost (Horobi's Whisper) before any
     * cost is consumed. {@code count} is the total across every spliced card that has such a cost.
     */
    private void validateSpliceGraveyardExileCost(GameData gameData, Player player, Card hostSpell, int count) {
        if (count <= 0) {
            return;
        }
        List<Card> graveyard = gameData.playerGraveyards.get(player.getId());
        if (graveyard == null || graveyard.size() < count) {
            throw new IllegalStateException("Not enough cards in graveyard to splice onto " + hostSpell.getName());
        }
    }

    /**
     * Pays the "exile N cards from your graveyard" splice cost. The oldest cards are taken because
     * splice has no client-side choice UI; see {@link SpliceEffect} for why the pick is deterministic.
     */
    private void paySpliceGraveyardExileCost(GameData gameData, Player player, Card hostSpell, int count) {
        if (count <= 0) {
            return;
        }
        List<Card> graveyard = gameData.playerGraveyards.get(player.getId());
        graveyardCardPaymentSupport.exile(CostContext.spellCast(gameData, player, hostSpell),
                List.copyOf(graveyard.subList(0, count)),
                line -> line.text(" to splice onto ").card(hostSpell).text("."));
    }

    /**
     * Validates the "return a matching permanent you control to its owner's hand" splice cost
     * (Veil of Secrecy) without mutating anything.
     */
    private Permanent validateSpliceReturnCost(GameData gameData, Player player, Card hostSpell,
                                               PermanentPredicate filter, UUID permanentId) {
        if (permanentId == null) {
            throw new IllegalStateException("A permanent must be chosen to return for the splice cost");
        }
        Permanent permanent = gameQueryService.findPermanentById(gameData, permanentId);
        if (permanent == null) {
            throw new IllegalStateException("Permanent to return not found on battlefield");
        }
        if (!player.getId().equals(gameQueryService.findPermanentController(gameData, permanentId))) {
            throw new IllegalStateException("Can only return permanents you control to splice onto " + hostSpell.getName());
        }
        if (!predicateEvaluationService.matchesPermanentPredicate(gameData, permanent, filter)) {
            throw new IllegalStateException("Permanent does not match the splice cost of " + hostSpell.getName());
        }
        return permanent;
    }

    /**
     * Pays the kicker cost right after the base mana payment. The kicker's mana affordability can
     * only be checked against the pool as it stands after the base payment, so on a kicker
     * shortfall the whole mana payment is rolled back from {@code preManaPaymentPool} (a snapshot
     * taken before the base payment; null when the kicker has no mana component) — the failed
     * cast rewinds instead of eating the base mana (CR 601.2h). The kicker's sacrifice component
     * is pre-validated by the caller and paid only after the kicker mana succeeded.
     */
    private void validateKickerSacrificeCost(GameData gameData, Player player, Card card,
                                              KickerEffect kickerEffect, UUID sacrificePermanentId,
                                              List<UUID> sacrificePermanentIds) {
        if (kickerEffect.sacrificeCount() == 1) {
            additionalSpellCostService.validateSingleSacrificeCost(gameData, player, card, sacrificePermanentId,
                    kickerEffect.sacrificeDescription(),
                    p -> predicateEvaluationService.matchesPermanentPredicate(gameData, p, kickerEffect.sacrificePredicate()));
            return;
        }
        additionalSpellCostService.validateSacrificeCost(gameData, player, card,
                SacrificePermanentCost.of(kickerEffect.sacrificeCount(), kickerEffect.sacrificePredicate()),
                sacrificePermanentIds);
    }

    /**
     * The objects a cast names for the costs of its kicker, its buyback and its repeatable costs' payments, each read
     * from its own part's payment ({@link CastCosts#optionalCosts}) on every route. The hand and graveyard cards are
     * kept as the cards named when the cast is announced (CR 601.2b): a cost paid before theirs may move cards, so
     * each is validated and paid at the index it then has in its zone, never counting the card being cast.
     */
    record OptionalCostObjects(UUID playerId, List<UUID> kickerSacrifices, UUID kickerTap, UUID kickerReturn,
                                       List<Card> kickerDiscards, UUID forageFood, List<Card> forageExiles,
                                       List<UUID> buybackSacrifices, List<Card> buybackDiscards,
                                       List<Card> repeatedDiscards, List<Card> repeatedExiles) {

        /** The one permanent the kicker's sacrifice names, or {@code null} when it names none or several. */
        UUID kickerSacrifice() {
            return kickerSacrifices.size() == 1 ? kickerSacrifices.getFirst() : null;
        }

        /** The one permanent buyback's sacrifice names, or {@code null} when it names none or several. */
        UUID buybackSacrifice() {
            return buybackSacrifices.size() == 1 ? buybackSacrifices.getFirst() : null;
        }

        /** Where the hand card the kicker's discard names is now, or {@code null} when it names none. */
        Integer kickerDiscard(GameData gameData) {
            List<Integer> indices = indicesIn(gameData.playerHands.getOrDefault(playerId, List.of()),
                    kickerDiscards);
            return indices.isEmpty() ? null : indices.getFirst();
        }

        List<Integer> forageExiles(GameData gameData) {
            return indicesIn(gameData.playerGraveyards.getOrDefault(playerId, List.of()), forageExiles);
        }

        List<Integer> buybackDiscards(GameData gameData) {
            return indicesIn(gameData.playerHands.getOrDefault(playerId, List.of()), buybackDiscards);
        }

        List<Integer> repeatedDiscards(GameData gameData) {
            return indicesIn(gameData.playerHands.getOrDefault(playerId, List.of()), repeatedDiscards);
        }

        List<Integer> repeatedExiles(GameData gameData) {
            return indicesIn(gameData.playerGraveyards.getOrDefault(playerId, List.of()), repeatedExiles);
        }

        /** The kicker's and buyback's permanents that leave the battlefield to pay them. */
        List<UUID> sacrificedPermanents() {
            List<UUID> ids = new ArrayList<>(kickerSacrifices);
            if (forageFood != null) {
                ids.add(forageFood);
            }
            ids.addAll(buybackSacrifices);
            return ids;
        }

        private static List<Integer> indicesIn(List<Card> zone, List<Card> cards) {
            List<Integer> indices = new ArrayList<>();
            for (Card named : cards) {
                for (int i = 0; i < zone.size(); i++) {
                    if (zone.get(i) == named) {
                        indices.add(i);
                        break;
                    }
                }
            }
            return indices;
        }
    }

    /**
     * The objects {@code request} names for the costs of {@code card}'s kicker when {@code kicked}, its buyback when
     * {@code buyback} and its repeatable costs' {@code repeatedAdditionalCosts}, under their {@code KICKER},
     * {@code BUYBACK} and {@code REPEATED} keys. A hand index counts the hand with the card being cast at
     * {@code spellHandIndex} in it (-1 when it isn't), which has left it by now; an index naming that card or no card
     * names nothing, which the cost's validation refuses.
     */
    private OptionalCostObjects optionalCostObjects(GameData gameData, UUID playerId, Card card, CastRequest request,
                                                    boolean kicked, boolean buyback,
                                                    List<String> repeatedAdditionalCosts, int spellHandIndex) {
        List<CastCosts.PayableCost> parts = castCosts.optionalCosts(gameData, card, kicked, buyback,
                repeatedAdditionalCosts);
        List<CostPayment> payments = request == null ? List.of() : request.costPayments();
        List<Card> hand = gameData.playerHands.getOrDefault(playerId, List.of());
        List<Card> graveyard = gameData.playerGraveyards.getOrDefault(playerId, List.of());
        CastCosts.PartObjects forage = CastCosts.objectsFor(parts, payments, CostKey.Group.KICKER, CostAction.FORAGE);
        CastCosts.PartObjects repeated = CastCosts.objectsWhere(parts, payments,
                part -> part.key().group() == CostKey.Group.REPEATED);
        return new OptionalCostObjects(playerId,
                CastCosts.objectsFor(parts, payments, CostKey.Group.KICKER, CostAction.SACRIFICE).permanents(),
                first(CastCosts.objectsFor(parts, payments, CostKey.Group.KICKER, CostAction.TAP).permanents()),
                first(CastCosts.objectsFor(parts, payments, CostKey.Group.KICKER, CostAction.RETURN_TO_HAND)
                        .permanents()),
                handCards(hand, CastCosts.objectsFor(parts, payments, CostKey.Group.KICKER, CostAction.DISCARD)
                        .handCards(), spellHandIndex),
                first(forage.permanents()), graveyardCards(graveyard, forage.graveyardCards()),
                CastCosts.objectsFor(parts, payments, CostKey.Group.BUYBACK, CostAction.SACRIFICE).permanents(),
                handCards(hand, CastCosts.objectsFor(parts, payments, CostKey.Group.BUYBACK, CostAction.DISCARD)
                        .handCards(), spellHandIndex),
                handCards(hand, repeated.handCards(), spellHandIndex),
                graveyardCards(graveyard, repeated.graveyardCards()));
    }

    private static UUID first(List<UUID> ids) {
        return ids.isEmpty() ? null : ids.getFirst();
    }

    /**
     * The cards of {@code hand}, from which the card being cast at {@code spellHandIndex} has been removed, that
     * {@code indices}, counted with it, name; an index naming that card or no card is left out.
     */
    private static List<Card> handCards(List<Card> hand, List<Integer> indices, int spellHandIndex) {
        List<Card> cards = new ArrayList<>();
        for (int index : indices) {
            if (index == spellHandIndex) {
                continue;
            }
            int position = spellHandIndex >= 0 && index > spellHandIndex ? index - 1 : index;
            if (position >= 0 && position < hand.size()) {
                cards.add(hand.get(position));
            }
        }
        return cards;
    }

    private static List<Card> graveyardCards(List<Card> graveyard, List<Integer> indices) {
        return indices.stream().filter(index -> index >= 0 && index < graveyard.size()).map(graveyard::get).toList();
    }

    private void payKickerCost(GameData gameData, Player player, Card card, KickerEffect kickerEffect,
                               OptionalCostObjects objects, ManaPool preManaPaymentPool, int kickerXValue) {
        try {
            gameData.addSpellCastManaSpent(card.getId(), computeKickerManaPayment(gameData, player, card, kickerEffect,
                    objects, kickerXValue));
        } catch (IllegalStateException e) {
            if (preManaPaymentPool != null) {
                gameData.playerManaPools.put(player.getId(), preManaPaymentPool);
            }
            throw e;
        }
    }

    private int computeKickerManaPayment(GameData gameData, Player player, Card card, KickerEffect kickerEffect,
                                         OptionalCostObjects objects, int kickerXValue) {
        UUID playerId = player.getId();
        int manaSpent = 0;

        // Pay mana cost if any
        if (kickerEffect.hasManaCost()) {
            ManaCost kickerCost = new ManaCost(kickerEffect.cost());
            int xValue = kickerCost.hasX() ? kickerXValue : 0;
            if (xValue < 0) {
                throw new IllegalStateException("X value cannot be negative");
            }
            ManaPool pool = gameData.playerManaPools.get(playerId);
            int before = pool.getTotalAllMana();
            // The kicker is part of the spell's total cost (CR 601.2f): its mana is judged against the kicked spell
            // with the X announced for it, which its mana value counts on the stack (CR 202.3e).
            ManaSpendContext context = spellContext(gameData, playerId, ManaPaidFor.Spell.of(card, true, kickerXValue));
            if (kickerCost.hasX() && kickerEffect.hasXColorRestriction()) {
                if (kickerEffect.xUsesEachColorAtMostOnce()
                        && xValue > countAvailableColors(pool, kickerEffect.xColorRestrictions())) {
                    throw new IllegalStateException("No more than one mana of each color may be spent on kicker X");
                }
                if (!kickerCost.canPay(pool, context, xValue, kickerEffect.xColorRestrictions(), 0)) {
                    throw new NotEnoughManaException("Not enough colored mana to pay kicker X");
                }
                kickerCost.pay(pool, context, xValue, kickerEffect.xColorRestrictions(), 0,
                        kickerEffect.xUsesEachColorAtMostOnce());
            } else if (!kickerCost.hasX() && gameData.unusedSpellCostReduction > 0) {
                int unusedReduction = gameData.unusedSpellCostReduction;
                if (!kickerCost.canPay(pool, context, 0, -unusedReduction)) {
                    throw new NotEnoughManaException("Not enough mana to pay kicker cost");
                }
                kickerCost.pay(pool, context, 0, -unusedReduction);
            } else {
                if (!kickerCost.canPay(pool, context, xValue)) {
                    throw new NotEnoughManaException("Not enough mana to pay kicker cost");
                }
                kickerCost.pay(pool, context, xValue);
            }
            manaSpent = before - pool.getTotalAllMana();
        }

        if (kickerEffect.hasLifeCost()) {
            payLifeCost(gameData, player, card, kickerEffect.lifeCost());
        }

        // Pay sacrifice cost if any
        if (kickerEffect.hasSacrificeCost()) {
            if (kickerEffect.sacrificeCount() == 1) {
                sacrificeChosenForSpell(gameData, player, card, java.util.Collections.singletonList(objects.kickerSacrifice()),
                        kickerEffect.sacrificeDescription(),
                        p -> predicateEvaluationService.matchesPermanentPredicate(gameData, p, kickerEffect.sacrificePredicate()));
            } else {
                sacrificeChosenForSpell(gameData, player, card, objects.kickerSacrifices(), "a matching permanent",
                        p -> predicateEvaluationService.matchesPermanentPredicate(gameData, p,
                                kickerEffect.sacrificePredicate()));
            }
        }
        if (kickerEffect.hasTapCost()) {
            Permanent tapped = additionalSpellCostService.validateSingleTapCost(
                    gameData, player, card, kickerEffect.tapPredicate(), objects.kickerTap());
            tapForCastingCost(gameData, player, card, List.of(tapped), " to pay kicker cost for ");
        }
        if (kickerEffect.hasReturnCost()) {
            payReturnPermanentToHandCost(gameData, player, card,
                    new ReturnPermanentToHandCost(kickerEffect.returnPredicate()), objects.kickerReturn());
        }
        if (kickerEffect.hasDiscardCost()) {
            payDiscardCost(gameData, player, card,
                    new DiscardCardTypeCost(kickerEffect.discardPredicate(), kickerEffect.discardDescription()),
                    objects.kickerDiscard(gameData), -1);
        }
        if (kickerEffect.hasForageCost()) {
            payForageCost(gameData, player, card, kickerEffect.forageCost(),
                    new AdditionalSpellCostService.CostSelection(
                            objects.forageFood(), objects.forageExiles(gameData), null, null, 0, -1, List.of()));
        }
        return manaSpent;
    }

    private int countAvailableColors(ManaPool pool, Set<ManaColor> colors) {
        int count = 0;
        for (ManaColor color : colors) {
            if (pool.get(color) > 0) {
                count++;
            }
        }
        return count;
    }

    /**
     * Consumes the one-shot graveyard cast permission the card was cast with and applies its rider:
     * Havengul Lich queues the "gains all activated abilities of that card" trigger. Returns the
     * consumed permission, or {@code null} if the card was not cast via such a permission.
     */
    private GameData.GraveyardCardCastPermission consumeGraveyardCardCastPermission(
            GameData gameData, UUID playerId, Card castCard,
            GameData.GraveyardCardCastPermission capturedPermission,
            List<GameData.GraveyardCardCastPermission> capturedGrants) {
        GameData.GraveyardCardCastPermission permission = capturedPermission;
        gameData.endFloatingEffectsOnCard(castCard.getId(), Zone.GRAVEYARD);
        List<GameData.GraveyardCardCastPermission> riders = new ArrayList<>();
        for (GameData.GraveyardCardCastPermission grant : capturedGrants) {
            if (grant.copySourceActivatedAbilities() && playerId.equals(grant.castingPlayerId())) {
                riders.add(grant);
            }
        }
        if (riders.isEmpty() && permission != null && permission.copySourceActivatedAbilities()) {
            riders.add(permission);
        }

        for (GameData.GraveyardCardCastPermission rider : riders) {
            UUID sourcePermanentId = rider.sourcePermanentId();
            Permanent source = gameQueryService.findPermanentById(gameData, sourcePermanentId);
            Card sourceCard = source != null ? source.getCard() : castCard;
            // "When you cast it this turn, this creature gains all activated abilities of that card until end of turn"
            // (Havengul Lich): a delayed triggered ability with the Lich as its source (CR 603.7e).
            triggeredAbilityStackService.putDelayed(gameData, TriggeredAbilityStackService.madeAbility(sourceCard,
                    playerId, sourceCard.getName() + "'s ability",
                    List.of(new GrantSourceActivatedAbilitiesUntilEndOfTurnEffect(
                            new ArrayList<>(castCard.getActivatedAbilities(Zone.BATTLEFIELD)),
                            castCard.getName())),
                    0, sourcePermanentId));
        }
        return permission;
    }

    private GraveyardCardLocation findGraveyardCardLocation(GameData gameData, UUID playerId, UUID cardId) {
        if (cardId == null) {
            return null;
        }
        List<Card> graveyard = gameData.playerGraveyards.get(playerId);
        if (graveyard == null) {
            return null;
        }
        for (int i = 0; i < graveyard.size(); i++) {
            if (cardId.equals(graveyard.get(i).getId())) {
                return new GraveyardCardLocation(graveyard, i);
            }
        }
        return null;
    }

    /**
     * Finds a card in another player's graveyard that the caster may cast from there. A flashback card
     * qualifies through the other-graveyard grant (Shaman's Trance); any other card qualifies only through
     * a graveyard-cast filter permission that covers other graveyards (The Great Work chapter III).
     */
    private GraveyardCardLocation findFlashbackableOtherGraveyardCardLocation(GameData gameData, UUID playerId,
                                                                             UUID cardId) {
        if (cardId == null) {
            return null;
        }
        for (Map.Entry<UUID, List<Card>> entry : gameData.playerGraveyards.entrySet()) {
            if (entry.getKey().equals(playerId)) {
                continue;
            }
            List<Card> graveyard = entry.getValue();
            for (int i = 0; i < graveyard.size(); i++) {
                Card card = graveyard.get(i);
                if (cardId.equals(card.getId())
                        && ((card.effectiveFlashbackCast().isPresent()
                                && castingPermissionService.hasGraveyardPlayPermission(gameData, card, playerId))
                        || castingPermissionService.findGraveyardCastFilterPermission(gameData, card, playerId)
                                .isPresent()
                        || castingPermissionService.canCastViaFilteredGraveyardPermission(gameData, playerId, card)
                        || castingPermissionService.hasGrantedGraveyardCardCastPermission(gameData, card, playerId))) {
                    return new GraveyardCardLocation(graveyard, i);
                }
            }
        }
        return null;
    }

    private record GraveyardCardLocation(List<Card> graveyard, int index) {}

    /**
     * Pays retrace's additional cost (CR 702.81): discard a land card from the caster's hand.
     * {@code discardHandCardIndex} indexes directly into the caster's hand (the retraced spell
     * itself is in the graveyard, so no index adjustment is needed). Fires discard triggers.
     */
    private void payRetraceDiscardCost(GameData gameData, Player player, Card card, Integer discardHandCardIndex) {
        additionalSpellCostService.validateRetraceDiscardCost(gameData, player, card, discardHandCardIndex);
        payGraveyardDiscardCost(gameData, player, card, discardHandCardIndex, "to retrace ");
    }

    private void validateJumpStartDiscardCost(GameData gameData, Player player, Card card,
                                               Integer discardHandCardIndex) {
        List<Card> hand = gameData.playerHands.get(player.getId());
        if (discardHandCardIndex == null || hand == null
                || discardHandCardIndex < 0 || discardHandCardIndex >= hand.size()) {
            throw new IllegalStateException("Must discard a card to jump-start " + card.getName());
        }
    }

    private void addCreatureSpellAdditionalCounters(GameData gameData, Card card,
                                                    List<String> repeatedAdditionalCosts,
                                                    boolean applies) {
        if (!applies || repeatedAdditionalCosts == null) {
            return;
        }
        int counters = (int) repeatedAdditionalCosts.stream()
                .filter("{1}"::equals)
                .count();
        if (counters > 0) {
            gameData.spellAdditionalEnterCounters.merge(card.getId(), counters, Integer::sum);
        }
    }

    private void payJumpStartDiscardCost(GameData gameData, Player player, Card card,
                                         Integer discardHandCardIndex) {
        validateJumpStartDiscardCost(gameData, player, card, discardHandCardIndex);
        payGraveyardDiscardCost(gameData, player, card, discardHandCardIndex, "to jump-start ");
    }

    private void payGraveyardDiscardCost(GameData gameData, Player player, Card card,
                                         int discardHandCardIndex, String reason) {
        handCardPaymentSupport.discard(CostContext.spellCast(gameData, player, card),
                List.of(gameData.playerHands.get(player.getId()).get(discardHandCardIndex)),
                line -> line.text(reason).card(card).text("."));
    }

    private void validateGraveyardCastAdditionalCosts(GameData gameData, UUID playerId, Card card,
                                                       GraveyardCast graveyardCast,
                                                       Integer discardHandCardIndex,
                                                       List<Integer> discardHandCardIndices,
                                                       List<Integer> exileGraveyardCardIndices) {
        graveyardCast.getCost(LifeCastingCost.class).ifPresent(lifeCost -> {
            if (gameData.getLife(playerId) < lifeCost.amount()) {
                throw new IllegalStateException("Not enough life to pay graveyard cast cost");
            }
        });
        validateGraveyardDiscardCosts(gameData, playerId, graveyardCast.additionalCosts(),
                discardHandCardIndex, discardHandCardIndices);
        graveyardCast.getCost(ExileNCardsFromGraveyardCastingCost.class).ifPresent(exileCost -> {
            List<Integer> indices = exileGraveyardCardIndices == null ? List.of() : exileGraveyardCardIndices;
            if (exileCost.anyNumber() ? indices.size() < exileCost.count() : indices.size() != exileCost.count()) {
                throw new IllegalStateException("Must exile " + (exileCost.anyNumber() ? "at least " : "exactly ")
                        + exileCost.count() + " cards from your graveyard to cast " + card.getName()
                        + " from the graveyard");
            }
            if (indices.stream().distinct().count() != indices.size()) {
                throw new IllegalStateException("Duplicate cards chosen for the graveyard cast of " + card.getName());
            }
            List<Card> graveyard = gameData.playerGraveyards.getOrDefault(playerId, List.of());
            for (int index : indices) {
                if (index < 0 || index >= graveyard.size()) {
                    throw new IllegalStateException("Invalid graveyard card chosen for the cost of " + card.getName());
                }
                Card selected = graveyard.get(index);
                if (selected.getId().equals(card.getId())) {
                    throw new IllegalStateException("A spell cannot exile itself for its graveyard cast cost");
                }
                if (exileCost.predicate() != null
                        && !predicateEvaluationService.matchesCardPredicate(
                        selected, exileCost.predicate(), selected.getId(), gameData)) {
                    String label = exileCost.label() == null ? "a matching" : "a " + exileCost.label();
                    throw new IllegalStateException("Each card exiled for the graveyard cast cost must be " + label);
                }
            }
            if (exileCost.minCardTypes() > 0) {
                Set<CardType> cardTypes = EnumSet.noneOf(CardType.class);
                for (int index : indices) {
                    Card selected = graveyard.get(index);
                    if (selected.getType() != null) {
                        cardTypes.add(selected.getType());
                    }
                    cardTypes.addAll(selected.getAdditionalTypes());
                }
                if (cardTypes.size() < exileCost.minCardTypes()) {
                    throw new IllegalStateException("The cards exiled for the graveyard cast cost must have "
                            + exileCost.minCardTypes() + " or more card types among them");
                }
            }
        });
    }

    private void validateGraveyardCastAdditionalCosts(GameData gameData, Player player,
                                                       List<CastingCost> additionalCosts,
                                                       Integer discardHandCardIndex,
                                                       List<Integer> discardHandCardIndices,
                                                       UUID sacrificePermanentId,
                                                       List<UUID> additionalCostSacrificePermanentIds) {
        UUID playerId = player.getId();
        List<UUID> selectedIds = new ArrayList<>();
        if (sacrificePermanentId != null) {
            selectedIds.add(sacrificePermanentId);
        }
        if (additionalCostSacrificePermanentIds != null) {
            selectedIds.addAll(additionalCostSacrificePermanentIds);
        }
        int requiredPermanentCostCount = additionalCosts.stream()
                .filter(SacrificePermanentsCost.class::isInstance)
                .mapToInt(cost -> ((SacrificePermanentsCost) cost).count())
                .sum()
                + (int) additionalCosts.stream()
                .filter(ExilePermanentCastingCost.class::isInstance)
                .count();
        if (requiredPermanentCostCount > 0) {
            if (selectedIds.size() != requiredPermanentCostCount) {
                throw new IllegalStateException("Must choose exactly " + requiredPermanentCostCount
                        + " permanents to cast from the graveyard");
            }
            if (new HashSet<>(selectedIds).size() != selectedIds.size()) {
                throw new IllegalStateException("Duplicate permanents cannot be sacrificed");
            }
        }

        validateGraveyardDiscardCosts(gameData, player.getId(), additionalCosts,
                discardHandCardIndex, discardHandCardIndices);

        int selectedIndex = 0;
        for (CastingCost cost : additionalCosts) {
            if (cost instanceof LifeCastingCost lifeCost) {
                if (!gameQueryService.canPayLifeForCosts(gameData, playerId)) {
                    throw new IllegalStateException("Cannot pay life as a cost");
                }
                if (gameData.getLife(playerId) < lifeCost.amount()) {
                    throw new IllegalStateException("Not enough life to pay graveyard cast cost");
                }
            } else if (cost instanceof DiscardCardCastingCost) {
                // The discard selection was validated as a group above.
            } else if (cost instanceof ReturnPermanentsCost returnCost) {
                validateMorphAdditionalCost(gameData, player, returnCost,
                        sacrificePermanentId == null ? List.of() : List.of(sacrificePermanentId));
            } else if (cost instanceof SacrificePermanentsCost sacrificeCost) {
                for (int i = 0; i < sacrificeCost.count(); i++) {
                    UUID permanentId = selectedIds.get(selectedIndex++);
                    Permanent permanent = gameQueryService.findPermanentById(gameData, permanentId);
                    if (permanent == null
                            || !playerId.equals(gameQueryService.findPermanentController(gameData, permanentId))) {
                        throw new IllegalStateException("Sacrifice target is not on your battlefield");
                    }
                    if (!gameQueryService.canChooseToSacrificeForCosts(gameData, permanent)) {
                        throw new IllegalStateException("Players can't sacrifice this permanent to cast from the graveyard");
                    }
                    if (!predicateEvaluationService.matchesPermanentPredicate(
                            permanent, sacrificeCost.filter(),
                            FilterContext.of(gameData).withSourceControllerId(playerId))) {
                        throw new IllegalStateException("Sacrifice target does not match the required filter");
                    }
                }
            } else if (cost instanceof ExilePermanentCastingCost exileCost) {
                UUID permanentId = selectedIds.get(selectedIndex++);
                Permanent permanent = gameQueryService.findPermanentById(gameData, permanentId);
                if (permanent == null
                        || !playerId.equals(gameQueryService.findPermanentController(gameData, permanentId))) {
                    throw new IllegalStateException("Exile target is not on your battlefield");
                }
                if (!predicateEvaluationService.matchesPermanentPredicate(
                        permanent, exileCost.filter(),
                        FilterContext.of(gameData).withSourceControllerId(playerId))) {
                    throw new IllegalStateException("Exile target does not match the required filter");
                }
            } else {
                throw new IllegalStateException("Cannot pay this graveyard cast cost");
            }
        }
    }

    private void validateGraveyardDiscardCosts(GameData gameData, UUID playerId,
                                               List<CastingCost> additionalCosts,
                                               Integer discardHandCardIndex,
                                               List<Integer> discardHandCardIndices) {
        List<Integer> selectedIndices = selectedGraveyardDiscardIndices(
                discardHandCardIndex, discardHandCardIndices);
        int requiredCount = additionalCosts.stream()
                .filter(DiscardCardCastingCost.class::isInstance)
                .mapToInt(cost -> ((DiscardCardCastingCost) cost).count())
                .sum();
        if (requiredCount == 0) {
            return;
        }
        if (selectedIndices.size() != requiredCount) {
            throw new IllegalStateException("Must discard exactly " + requiredCount
                    + " cards to cast from the graveyard");
        }
        if (selectedIndices.stream().distinct().count() != selectedIndices.size()) {
            throw new IllegalStateException("Duplicate cards cannot be discarded to cast from the graveyard");
        }
        List<Card> hand = gameData.playerHands.getOrDefault(playerId, List.of());
        int selectionIndex = 0;
        for (CastingCost cost : additionalCosts) {
            if (!(cost instanceof DiscardCardCastingCost discardCost)) {
                continue;
            }
            for (int i = 0; i < discardCost.count(); i++) {
                int handIndex = selectedIndices.get(selectionIndex++);
                if (handIndex < 0 || handIndex >= hand.size()) {
                    throw new IllegalStateException("Invalid card chosen to discard for the graveyard cast");
                }
                Card selected = hand.get(handIndex);
                if (discardCost.predicate() != null
                        && !predicateEvaluationService.matchesCardPredicate(
                        selected, discardCost.predicate(), selected.getId(), gameData)) {
                    String label = discardCost.label() == null ? "a matching card" : discardCost.label();
                    throw new IllegalStateException("Each discarded card must be " + label);
                }
            }
        }
    }

    private List<Integer> selectedGraveyardDiscardIndices(Integer discardHandCardIndex,
                                                          List<Integer> discardHandCardIndices) {
        List<Integer> selectedIndices = new ArrayList<>();
        if (discardHandCardIndex != null) {
            selectedIndices.add(discardHandCardIndex);
        }
        if (discardHandCardIndices != null) {
            selectedIndices.addAll(discardHandCardIndices);
        }
        return selectedIndices;
    }

    private List<UUID> payGraveyardCastAdditionalCosts(GameData gameData, Player player, Card card,
                                                  GraveyardCast graveyardCast,
                                                  Integer discardHandCardIndex,
                                                  List<Integer> discardHandCardIndices,
                                                  List<Integer> exileGraveyardCardIndices) {
        UUID playerId = player.getId();
        ExileNCardsFromGraveyardCastingCost exileCost =
                graveyardCast.getCost(ExileNCardsFromGraveyardCastingCost.class).orElse(null);
        if (exileCost != null) {
            validateGraveyardCastAdditionalCosts(gameData, playerId, card, graveyardCast,
                    discardHandCardIndex, discardHandCardIndices, exileGraveyardCardIndices);
        }
        graveyardCast.getCost(LifeCastingCost.class).ifPresent(lifeCost -> {
            lifeSupport.applyLifePayment(gameData, playerId, lifeCost.amount(), card.getName());
        });
        payGraveyardDiscardCosts(gameData, player, card, graveyardCast.additionalCosts(),
                discardHandCardIndex, discardHandCardIndices);
        if (exileCost != null) {
            List<Card> exiledCards = graveyardCardPaymentSupport.exile(
                    CostContext.spellCast(gameData, player, card),
                    additionalSpellCostService.graveyardCardsAt(gameData, player, exileGraveyardCardIndices, -1),
                    line -> line.text(" to cast ").card(card).text(" from the graveyard."));
            return exiledCards.stream().map(Card::getId).toList();
        }
        return List.of();
    }

    private void payGraveyardCastAdditionalCosts(GameData gameData, Player player, Card card,
                                                  List<CastingCost> additionalCosts,
                                                  Integer discardHandCardIndex,
                                                  List<Integer> discardHandCardIndices,
                                                  UUID sacrificePermanentId,
                                                  List<UUID> additionalCostSacrificePermanentIds) {
        UUID playerId = player.getId();
        List<UUID> selectedIds = new ArrayList<>();
        if (sacrificePermanentId != null) {
            selectedIds.add(sacrificePermanentId);
        }
        if (additionalCostSacrificePermanentIds != null) {
            selectedIds.addAll(additionalCostSacrificePermanentIds);
        }
        int selectedIndex = 0;
        for (CastingCost cost : additionalCosts) {
            if (cost instanceof LifeCastingCost lifeCost) {
                // Paying life is losing it (CR 119.4): its loss and its payment trigger.
                lifeSupport.applyLifePayment(gameData, playerId, lifeCost.amount(), card.getName());
            } else if (cost instanceof DiscardCardCastingCost) {
                // Discard costs are paid together below so pre-removal hand indices remain stable.
            } else if (cost instanceof ReturnPermanentsCost returnCost) {
                payMorphAdditionalCost(gameData, player, card, returnCost,
                        sacrificePermanentId == null ? List.of() : List.of(sacrificePermanentId));
            } else if (cost instanceof SacrificePermanentsCost sacrificeCost) {
                sacrificeIdsForSpellCost(gameData, player, card,
                        selectedIds.subList(selectedIndex, selectedIndex + sacrificeCost.count()));
                selectedIndex += sacrificeCost.count();
            } else {
                throw new IllegalStateException("Cannot pay this graveyard cast cost");
            }
        }
        payGraveyardDiscardCosts(gameData, player, card, additionalCosts,
                discardHandCardIndex, discardHandCardIndices);
    }

    private void payGraveyardDiscardCosts(GameData gameData, Player player, Card card,
                                           List<CastingCost> additionalCosts,
                                           Integer discardHandCardIndex,
                                           List<Integer> discardHandCardIndices) {
        List<Integer> selectedIndices = selectedGraveyardDiscardIndices(
                discardHandCardIndex, discardHandCardIndices);
        int requiredCount = additionalCosts.stream()
                .filter(DiscardCardCastingCost.class::isInstance)
                .mapToInt(cost -> ((DiscardCardCastingCost) cost).count())
                .sum();
        if (requiredCount == 0) {
            return;
        }
        List<Card> hand = gameData.playerHands.get(player.getId());
        handCardPaymentSupport.discard(CostContext.spellCast(gameData, player, card),
                selectedIndices.stream().map(hand::get).toList(),
                line -> line.text(" to cast ").card(card).text(" from the graveyard."));
    }

    private boolean targetsCreatureControlledBy(GameData gameData, UUID controllerId,
                                                 UUID targetId, List<UUID> targetIds) {
        List<UUID> allTargets = new ArrayList<>();
        if (targetId != null) {
            allTargets.add(targetId);
        }
        if (targetIds != null) {
            allTargets.addAll(targetIds);
        }
        return allTargets.stream().anyMatch(candidateId -> {
            Permanent target = gameQueryService.findPermanentById(gameData, candidateId);
            return target != null
                    && gameQueryService.isCreature(gameData, target)
                    && controllerId.equals(gameQueryService.findPermanentController(gameData, candidateId));
        });
    }

    private void validateHarmonizeTapCost(GameData gameData, Player player, List<UUID> tapPermanentIds) {
        List<UUID> selectedIds = tapPermanentIds == null ? List.of() : tapPermanentIds;
        if (selectedIds.size() > 1) {
            throw new IllegalStateException("Harmonize can tap at most one creature");
        }
        if (selectedIds.isEmpty()) {
            return;
        }
        UUID permanentId = selectedIds.getFirst();
        Permanent permanent = gameQueryService.findPermanentById(gameData, permanentId);
        if (permanent == null || !player.getId().equals(gameQueryService.findPermanentController(gameData, permanentId))) {
            throw new IllegalStateException("Harmonize creature is not on your battlefield");
        }
        if (!gameQueryService.isCreature(gameData, permanent) || permanent.isTapped()) {
            throw new IllegalStateException("Harmonize requires an untapped creature you control");
        }
        if (gameQueryService.cantBeChosen(gameData, permanent)) {
            throw new GameActionException(GameText.of(FaceDownVisibility.ref(gameData, permanent), " can't be chosen"));
        }
    }

    private int harmonizeTapPower(GameData gameData, List<UUID> tapPermanentIds) {
        if (tapPermanentIds == null || tapPermanentIds.isEmpty()) {
            return 0;
        }
        Permanent permanent = gameQueryService.findPermanentById(gameData, tapPermanentIds.getFirst());
        return Math.max(0, gameQueryService.getEffectivePower(gameData, permanent));
    }

    private void validateGraveyardCastPermanentSacrificeCosts(
            GameData gameData, Player player, Card card, GraveyardCast graveyardCast,
            UUID sacrificePermanentId, List<UUID> additionalCostSacrificePermanentIds,
            List<UUID> tapPermanentIds) {
        List<UUID> selectedIds = selectedGraveyardCastSacrificeIds(
                sacrificePermanentId,
                graveyardCast.getCost(RemoveCountersFromControlledCreaturesCastingCost.class).isPresent()
                        ? List.of() : additionalCostSacrificePermanentIds,
                tapPermanentIds);
        int requiredPermanentCostCount = graveyardCast.additionalCosts().stream()
                .filter(SacrificePermanentsCost.class::isInstance)
                .mapToInt(cost -> ((SacrificePermanentsCost) cost).count())
                .sum()
                + (int) graveyardCast.additionalCosts().stream()
                .filter(ExilePermanentCastingCost.class::isInstance)
                .count();
        if (selectedIds.size() != requiredPermanentCostCount) {
            throw new IllegalStateException("Must choose exactly " + requiredPermanentCostCount
                    + " permanents for the graveyard cast");
        }
        if (new HashSet<>(selectedIds).size() != selectedIds.size()) {
            throw new IllegalStateException("Duplicate permanents cannot be sacrificed");
        }
        if (!gameQueryService.canPayLifeForCosts(gameData, player.getId())
                && graveyardCast.additionalCosts().stream().anyMatch(LifeCastingCost.class::isInstance)) {
            throw new IllegalStateException("Cannot pay life or sacrifice creatures as a cost");
        }

        UUID playerId = player.getId();
        if (graveyardCast.additionalCosts().stream()
                .filter(LifeCastingCost.class::isInstance)
                .map(LifeCastingCost.class::cast)
                .anyMatch(cost -> gameData.getLife(playerId) < cost.amount())) {
            throw new IllegalStateException("Not enough life to pay graveyard cast cost");
        }

        int selectedIndex = 0;
        for (CastingCost cost : graveyardCast.additionalCosts()) {
            if (cost instanceof SacrificePermanentsCost sacrificeCost) {
                for (int i = 0; i < sacrificeCost.count(); i++) {
                    UUID permanentId = selectedIds.get(selectedIndex++);
                    Permanent permanent = gameQueryService.findPermanentById(gameData, permanentId);
                    if (permanent == null || !playerId.equals(gameQueryService.findPermanentController(gameData, permanentId))) {
                        throw new IllegalStateException("Sacrifice target is not on your battlefield");
                    }
                    if (!gameQueryService.canChooseToSacrificeForCosts(gameData, permanent)) {
                        throw new IllegalStateException("Players can't sacrifice this permanent to cast from the graveyard");
                    }
                    if (!predicateEvaluationService.matchesPermanentPredicate(permanent,
                            sacrificeCost.filter(), FilterContext.of(gameData).withSourceControllerId(playerId))) {
                        throw new IllegalStateException("Sacrifice target does not match the required filter");
                    }
                }
            } else if (cost instanceof ExilePermanentCastingCost exileCost) {
                UUID permanentId = selectedIds.get(selectedIndex++);
                Permanent permanent = gameQueryService.findPermanentById(gameData, permanentId);
                if (permanent == null
                        || !playerId.equals(gameQueryService.findPermanentController(gameData, permanentId))) {
                    throw new IllegalStateException("Exile target is not on your battlefield");
                }
                if (!predicateEvaluationService.matchesPermanentPredicate(
                        permanent, exileCost.filter(),
                        FilterContext.of(gameData).withSourceControllerId(playerId))) {
                    throw new IllegalStateException("Exile target does not match the required filter");
                }
            } else if (!(cost instanceof LifeCastingCost)
                    && !(cost instanceof DiscardCardCastingCost)
                    && !(cost instanceof RemoveCountersFromControlledCreaturesCastingCost)
                    && !(cost instanceof ExileNCardsFromGraveyardCastingCost)) {
                throw new IllegalStateException("Cannot pay this graveyard cast cost");
            }
        }
    }

    /**
     * Validates a flashback cost's discards: "discard X cards" (Conflagrate) against the announced X, and a fixed
     * "discard a card" (Twinned Vision) against the chosen hand cards, the first of which may come in the single
     * discard index.
     */
    private void validateFlashbackDiscardCost(GameData gameData, Player player, Card card,
                                              FlashbackCast flashback, int xValue,
                                              Integer discardHandCardIndex,
                                              List<Integer> discardHandCardIndices) {
        validateGraveyardDiscardCosts(gameData, player.getId(), flashback.costs(),
                discardHandCardIndex, discardHandCardIndices);
        flashback.getCost(DiscardXCardsCastingCost.class).ifPresent(discardCost ->
                additionalSpellCostService.validateDiscardXCardsCost(
                        gameData, player, card,
                        new DiscardXCardsCost(discardCost.predicate(), discardCost.label(), false, false), xValue,
                        discardHandCardIndices, -1));
    }

    private void payGraveyardCastPermanentSacrificeCosts(
            GameData gameData, Player player, Card card, GraveyardCast graveyardCast,
            UUID sacrificePermanentId, List<UUID> additionalCostSacrificePermanentIds,
            List<UUID> tapPermanentIds) {
        List<UUID> sacrificePermanentIds = selectedGraveyardCastSacrificeIds(
                sacrificePermanentId,
                graveyardCast.getCost(RemoveCountersFromControlledCreaturesCastingCost.class).isPresent()
                        ? List.of() : additionalCostSacrificePermanentIds,
                tapPermanentIds);
        int selectedIndex = 0;
        for (CastingCost cost : graveyardCast.additionalCosts()) {
            if (cost instanceof SacrificePermanentsCost sacrificeCost) {
                sacrificeIdsForSpellCost(gameData, player, card,
                        sacrificePermanentIds.subList(selectedIndex, selectedIndex + sacrificeCost.count()));
                selectedIndex += sacrificeCost.count();
            } else if (cost instanceof ExilePermanentCastingCost) {
                permanentMovePaymentSupport.move(CostContext.spellCast(gameData, player, card),
                        permanentMovePaymentSupport.permanents(gameData,
                                List.of(sacrificePermanentIds.get(selectedIndex++))),
                        PermanentMovePaymentSupport.Destination.EXILE,
                        null);
            }
        }
    }

    private List<UUID> selectedGraveyardCastSacrificeIds(
            UUID sacrificePermanentId, List<UUID> additionalCostSacrificePermanentIds,
            List<UUID> tapPermanentIds) {
        if (additionalCostSacrificePermanentIds != null && !additionalCostSacrificePermanentIds.isEmpty()) {
            return additionalCostSacrificePermanentIds;
        }
        if (tapPermanentIds != null && !tapPermanentIds.isEmpty()) {
            return tapPermanentIds;
        }
        return sacrificePermanentId == null ? List.of() : List.of(sacrificePermanentId);
    }

    /**
     * Checks the bestow cost with escalate's mana ({@code escalateManaSuffix}) and the cost changes, the chosen target's
     * {@code targetingTax} included: one total cost (CR 601.2f).
     */
    private void validateBestowManaCost(GameData gameData, UUID playerId, Card card, int targetingTax,
                                        String escalateManaSuffix) {
        BestowCast bestowCast = card.getCastingOption(BestowCast.class)
                .orElseThrow(() -> new IllegalStateException("Card does not have a bestow cost"));
        ManaCastingCost manaCost = bestowCast.getCost(ManaCastingCost.class)
                .orElseThrow(() -> new IllegalStateException("Bestow cost has no mana component"));
        ManaCost cost = castingCostService.applyColoredManaCostReductions(
                gameData, playerId, card, new ManaCost(manaCost.manaCost() + escalateManaSuffix));
        int additionalCost = castingCostService.getCastCostModifier(gameData, playerId, card) + targetingTax;
        if (!cost.canPay(gameData.playerManaPools.get(playerId), spellContext(gameData, playerId, card),
                additionalCost)) {
            throw new NotEnoughManaException("Not enough mana to pay bestow cost");
        }
    }

    private void payBestowCastingCost(GameData gameData, Player player, Card card, int targetingTax,
                                      String escalateManaSuffix) {
        BestowCast bestowCast = card.getCastingOption(BestowCast.class)
                .orElseThrow(() -> new IllegalStateException("Card does not have a bestow cost"));
        ManaCastingCost manaCost = bestowCast.getCost(ManaCastingCost.class)
                .orElseThrow(() -> new IllegalStateException("Bestow cost has no mana component"));
        ManaPool pool = gameData.playerManaPools.get(player.getId());
        int before = pool.getTotalAllMana();
        ManaCost cost = castingCostService.applyColoredManaCostReductions(
                gameData, player.getId(), card, new ManaCost(manaCost.manaCost() + escalateManaSuffix));
        cost.pay(pool, spellContext(gameData, player.getId(), card),
                castingCostService.getCastCostModifier(gameData, player.getId(), card) + targetingTax);
        gameData.addSpellCastManaSpent(card.getId(), before - pool.getTotalAllMana());
        gameLogService.append(gameData, GameLog.textCardText(
                player.getUsername() + " pays " + manaCost.manaCost() + " for ", card, "."));
    }

    /**
     * Checks a sneak cast (CR 702.190a), whose alternative cost returns {@code returnedPermanentIds}' first permanent,
     * an unblocked attacker of {@code playerId}'s, during the declare blockers step of their turn, and returns the
     * player or planeswalker that attacker is attacking.
     */
    private UUID validateSneakCast(GameData gameData, UUID playerId, List<UUID> returnedPermanentIds) {
        if (gameData.currentStep != TurnStep.DECLARE_BLOCKERS
                || !playerId.equals(gameData.activePlayerId)) {
            throw new IllegalStateException("Sneak may only be used during declare blockers on your turn");
        }
        if (returnedPermanentIds.isEmpty()) {
            throw new IllegalStateException("Sneak requires an unblocked attacker to return");
        }

        UUID returnedPermanentId = returnedPermanentIds.getFirst();
        Permanent attacker = gameData.playerBattlefields.getOrDefault(playerId, List.of()).stream()
                .filter(permanent -> permanent.getId().equals(returnedPermanentId))
                .findFirst()
                .orElse(null);
        if (attacker == null || !predicateEvaluationService.matchesPermanentPredicate(
                gameData, attacker, new PermanentIsUnblockedAttackingPredicate())) {
            throw new IllegalStateException("Sneak requires an unblocked attacker you control");
        }
        if (attacker.getAttackTarget() == null) {
            throw new IllegalStateException("Sneak requires an attacking creature with a legal attack target");
        }
        return attacker.getAttackTarget();
    }

    /**
     * Pays {@code alternateHandCast} rather than {@code card}'s mana cost. When the cast is one using web-slinging
     * ({@code castUsingWebSlinging}: the card's own, or one a permanent gives it, CR 702.188a), returns the mana value
     * of the creature it returns, as that creature last existed on the battlefield, for "the mana value of the returned
     * creature" (Scarlet Spider); otherwise {@code null}. {@code targetCostIncrease} is the generic mana the chosen
     * targets add to it and {@code escalateManaSuffix} the other mana added to it, a "for each target beyond the first"
     * mana cost included (CR 601.2f).
     */
    private Integer payAlternateCastingCost(GameData gameData, Player player, Card card,
                                            AlternateHandCast alternateHandCast, boolean castUsingWebSlinging,
                                            AlternativeCostObjects objects, int spellCardIndex, int xValue,
                                            boolean kicked, int targetCostIncrease, String escalateManaSuffix) {
        Integer returnedCreatureManaValue = castUsingWebSlinging
                ? returnedPermanentManaValue(gameData, player.getId(), alternateHandCast, objects.returns())
                : null;
        gameData.addSpellCastManaSpent(card.getId(),
                computeAlternateCastingManaPayment(gameData, player, card, alternateHandCast, objects,
                        spellCardIndex, xValue, kicked, targetCostIncrease, escalateManaSuffix));
        return returnedCreatureManaValue;
    }

    /**
     * The mana value of the one permanent {@code alternateHandCast} returns to its owner's hand, the first of
     * {@code returnedPermanentIds}, or {@code null} when it returns none.
     */
    private Integer returnedPermanentManaValue(GameData gameData, UUID playerId, AlternateHandCast alternateHandCast,
                                               List<UUID> returnedPermanentIds) {
        if (alternateHandCast == null) {
            return null;
        }
        ReturnPermanentsCost returnCost = alternateHandCast.getCost(ReturnPermanentsCost.class).orElse(null);
        if (returnCost == null || returnCost.count() != 1 || returnedPermanentIds.isEmpty()) {
            return null;
        }
        UUID returnedPermanentId = returnedPermanentIds.getFirst();
        Permanent returnedPermanent = gameData.playerBattlefields.getOrDefault(playerId, List.of()).stream()
                .filter(permanent -> permanent.getId().equals(returnedPermanentId))
                .findFirst()
                .orElse(null);
        return returnedPermanent == null ? null : gameQueryService.getPermanentManaValue(gameData, returnedPermanent);
    }

    private UUID findSneakAttackTargetId(GameData gameData, UUID returnedPermanentId) {
        if (returnedPermanentId == null) {
            return null;
        }
        Permanent returnedPermanent = gameQueryService.findPermanentById(gameData, returnedPermanentId);
        return returnedPermanent == null ? null : returnedPermanent.getAttackTarget();
    }

    /**
     * The alternative cost of {@code card}'s a hand cast pays ({@link GameQueryService#handAlternativeCosts}): the one
     * its caster announced as {@code announcedId} (CR 601.2b; only one applies, CR 118.9a). A forced cast that names
     * none pays the only one the card has, and is refused when it has several; with none it is another kind of forced
     * cast (a face-down one). {@code null} when the cast names none and isn't forced: it pays the printed one only when
     * its payment (a sacrifice, a card from hand) says so.
     */
    private HandAlternativeCost chooseHandAlternativeCost(List<HandAlternativeCost> costs, String announcedId,
                                                          boolean forceAlternateCost) {
        if (announcedId != null) {
            return costs.stream()
                    .filter(cost -> cost.id().equals(announcedId))
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException("Card does not have that alternative cost"));
        }
        if (!forceAlternateCost || costs.isEmpty()) {
            return null;
        }
        if (costs.size() > 1) {
            throw new IllegalStateException("Name the alternative cost the spell is cast for");
        }
        return costs.getFirst();
    }

    /**
     * Every alternative cost {@code card} can be cast for by {@code playerId} from where the cast in progress takes it
     * ({@link GameQueryService#handAlternativeCosts}): from the top of a library, from exile or from a graveyard, those
     * that reach that zone, and the life equal to its mana value a permission to cast it from there lets its caster pay
     * (Bolas's Citadel, Eye of Duskmantle); from exile also a foretold card's foretell cost (CR 702.143a), the card's
     * flashforward cost and the waterbend {X} a permission offers ({@link #exileAlternativeCosts}); from a graveyard
     * also the flashback, disturb, harmonize or own graveyard cast cost of the permission the cast uses, or the escape
     * or sneak mana a filtered permission grants.
     */
    /**
     * Whether the effect casting from {@code source} lets the card be cast by paying life equal to its mana value
     * rather than its mana cost ({@link CastSource.ResolutionCast#paysLifeEqualToManaValue}).
     */
    private static boolean paysLifeForResolutionCast(CastSource source) {
        return source.resolution() != null && source.resolution().paysLifeEqualToManaValue();
    }

    private List<HandAlternativeCost> castAlternativeCosts(GameData gameData, UUID playerId, Card card, int xValue) {
        CastSource source = gameData.castSourceOf(playerId);
        if (source == null) {
            return gameQueryService.handAlternativeCosts(gameData, playerId, card, xValue);
        }
        List<HandAlternativeCost> costs = new ArrayList<>(
                gameQueryService.handAlternativeCosts(gameData, playerId, card, xValue, source.zone()));
        if (card == null) {
            return costs;
        }
        boolean lifePermission = switch (source) {
            case CastSource.LibraryTop top -> castingPermissionService
                    .canCastFromTopOfLibraryByPayingLifeEqualToManaValue(gameData, playerId, card);
            case CastSource.Exile exile -> exileLifePermission(gameData, playerId, exile.cardId());
            case CastSource.OutsideGame outside -> false;
            case CastSource.Battlefield battlefield -> false;
            case CastSource.Library library -> false;
            case CastSource.Hand hand -> paysLifeForResolutionCast(hand);
            case CastSource.GraveyardResolution graveyard -> paysLifeForResolutionCast(graveyard);
            case CastSource.Command command -> paysLifeForResolutionCast(command);
            case CastSource.Revealed revealed -> paysLifeForResolutionCast(revealed);
            case CastSource.Graveyard graveyard -> graveyard.grant() instanceof CastSpellsFromGraveyardPermission
                    permission && permission.alternateCost() instanceof PayLifeEqualToSpellManaValueCost;
        };
        if (lifePermission) {
            costs.add(HandAlternativeCost.permissionLife(gameData.manaValueOf(card),
                    new PayLifeEqualToSpellManaValueCost()));
        }
        if (source instanceof CastSource.Exile exile) {
            costs.addAll(exileAlternativeCosts(gameData, playerId, exile.cardId(), card, xValue));
        }
        if (source instanceof CastSource.Graveyard graveyard) {
            graveyardFlashbackManaCost(gameData, playerId, graveyard, card).ifPresent(manaCost -> costs.add(
                    HandAlternativeCost.exileMana(HandAlternativeCost.Source.FLASHBACK, manaCost)));
            graveyardDisturbManaCost(gameData, graveyard).ifPresent(manaCost -> costs.add(
                    HandAlternativeCost.exileMana(HandAlternativeCost.Source.DISTURB, manaCost)));
            graveyardHarmonizeManaCost(gameData, graveyard).ifPresent(manaCost -> costs.add(
                    HandAlternativeCost.exileMana(HandAlternativeCost.Source.HARMONIZE, manaCost)));
            ownGraveyardCastManaCost(gameData, playerId, graveyard).ifPresent(manaCost ->
                    costs.add(HandAlternativeCost.exileMana(HandAlternativeCost.Source.GRAVEYARD_CAST, manaCost)));
            if (graveyard.grant() instanceof CastSpellsFromGraveyardPermission permission
                    && permission.alternateManaCost() != null) {
                costs.add(HandAlternativeCost.exileMana(HandAlternativeCost.Source.GRAVEYARD_PERMISSION,
                        permission.alternateManaCost()));
            }
        }
        return costs;
    }

    /**
     * The costs a permission or the card itself lets {@code playerId} pay rather than the mana cost of the exiled card
     * {@code cardId}, cast as {@code face}: its foretell cost when its owner casts it after the turn it was foretold
     * (CR 702.143a; a modal double-faced card foretold without a foretell cost of its own casts its back face for that
     * face's mana cost less {2}), its flashforward cost, and waterbending {X}, X its mana value, when a permission offers
     * it.
     */
    private List<HandAlternativeCost> exileAlternativeCosts(GameData gameData, UUID playerId, UUID cardId, Card face,
                                                            int xValue) {
        ExiledCardEntry entry = gameData.findExiledCard(cardId);
        if (entry == null) {
            return List.of();
        }
        Card card = entry.card();
        List<HandAlternativeCost> costs = new ArrayList<>();
        if (foretellCastable(gameData, playerId, entry) && face.getCastingOption(AdventureCast.class).isEmpty()
                && !isAdventureFace(card, face)) {
            ManaCost foretellCost = gameData.foretoldCardCosts.get(cardId);
            if (card.isModalDoubleFaced() && card.getBackFaceCard() != null && face != card && xValue == 1
                    && card.getCastingOption(ForetellCast.class).isEmpty()) {
                String backFaceManaCost = gameData.baseManaCostOf(card.getBackFaceCard());
                foretellCost = backFaceManaCost == null ? null
                        : new ManaCost(backFaceManaCost).reducedBy(new ManaCost("{2}"))
                        .withoutUnusedReduction();
            }
            if (foretellCost != null) {
                costs.add(HandAlternativeCost.exileMana(HandAlternativeCost.Source.FORETELL,
                        foretellCost.toManaCostString()));
            }
        }
        card.getCastingOption(FlashforwardCast.class)
                .flatMap(option -> option.getCost(ManaCastingCost.class))
                .ifPresent(cost -> costs.add(HandAlternativeCost.exileMana(HandAlternativeCost.Source.FLASHFORWARD,
                        cost.manaCost())));
        if (castingPermissionService.hasWaterbendCastFromExiledWithSourcePermission(gameData, playerId, cardId)) {
            costs.add(HandAlternativeCost.exileMana(HandAlternativeCost.Source.EXILE_WATERBEND,
                    "{" + gameData.manaValueOf(face) + "}"));
        }
        return costs;
    }

    /**
     * The mana flashback cost of the card cast from a graveyard through {@code source}'s permission (CR 702.34a): the
     * card's own ({0} for one whose cost has no mana, Dread Return's), the one a permanent grants it, or the one of the
     * flashback an effect granted it ({@link CastingPermissionService#grantedFlashbackManaCost}); empty for a permission
     * that isn't a flashback.
     */
    private Optional<String> graveyardFlashbackManaCost(GameData gameData, UUID playerId, CastSource.Graveyard source,
                                                        Card card) {
        Card graveyardCard = gameData.castSourceGraveyardCard != null
                && gameData.castSourceGraveyardCard.getId().equals(source.cardId())
                ? gameData.castSourceGraveyardCard : card;
        return switch (GraveyardCastPermission.Kind.fromId(source.permissionId()).orElse(null)) {
            case FLASHBACK -> graveyardCard.effectiveFlashbackCast()
                    .map(flashback -> flashback.getCost(ManaCastingCost.class).map(ManaCastingCost::manaCost)
                            .orElse("{0}"));
            case STATIC_FLASHBACK -> castingPermissionService.findStaticGrantedFlashback(gameData, playerId, graveyardCard)
                    .flatMap(flashback -> flashback.getCost(ManaCastingCost.class)).map(ManaCastingCost::manaCost);
            case GRANTED_FLASHBACK -> Optional.ofNullable(
                    castingPermissionService.grantedFlashbackManaCost(gameData, graveyardCard));
            case null, default -> Optional.empty();
        };
    }

    /**
     * The disturb cost of the card cast from a graveyard through {@code source}'s permission when that permission is
     * its disturb (CR 702.146a); else empty.
     */
    private static Optional<String> graveyardDisturbManaCost(GameData gameData, CastSource.Graveyard source) {
        Card graveyardCard = gameData.castSourceGraveyardCard;
        if (graveyardCard == null || !graveyardCard.getId().equals(source.cardId())
                || !GraveyardCastPermission.Kind.DISTURB.id().equals(source.permissionId())) {
            return Optional.empty();
        }
        return graveyardCard.getCastingOption(DisturbCast.class)
                .flatMap(disturb -> disturb.getCost(ManaCastingCost.class)).map(ManaCastingCost::manaCost);
    }

    /**
     * The harmonize cost of the card cast from a graveyard through {@code source}'s permission when that permission is
     * a harmonize (CR 702.180a): its printed harmonize's own, or its mana cost for the harmonize an effect granted it
     * (Songcrafter Mage), the two being distinct abilities the cast names between; else empty.
     */
    private static Optional<String> graveyardHarmonizeManaCost(GameData gameData, CastSource.Graveyard source) {
        Card graveyardCard = gameData.castSourceGraveyardCard;
        if (graveyardCard == null || !graveyardCard.getId().equals(source.cardId())) {
            return Optional.empty();
        }
        if (GraveyardCastPermission.Kind.GRANTED_HARMONIZE.id().equals(source.permissionId())) {
            return Optional.ofNullable(gameData.baseManaCostOf(graveyardCard));
        }
        if (!GraveyardCastPermission.Kind.HARMONIZE.id().equals(source.permissionId())) {
            return Optional.empty();
        }
        return graveyardCard.getCastingOption(HarmonizeCast.class)
                .flatMap(harmonize -> harmonize.getCost(ManaCastingCost.class).map(ManaCastingCost::manaCost));
    }

    /** Whether a cast through a graveyard permission of kind {@code kind} is a harmonize, printed or granted. */
    private static boolean isHarmonize(GraveyardCastPermission.Kind kind) {
        return kind == GraveyardCastPermission.Kind.HARMONIZE || kind == GraveyardCastPermission.Kind.GRANTED_HARMONIZE;
    }

    /**
     * The mana cost {@code playerId} pays rather than the mana cost of the card cast from a graveyard through
     * {@code source}'s permission, when that permission is the card's own graveyard cast (escape, mayhem, a blitz or
     * warp from a graveyard, {@link #ownGraveyardCastManaCost}) and it has one; else empty.
     */
    private Optional<String> ownGraveyardCastManaCost(GameData gameData, UUID playerId, CastSource.Graveyard source) {
        Card graveyardCard = gameData.castSourceGraveyardCard;
        if (graveyardCard == null || !graveyardCard.getId().equals(source.cardId())
                || !GraveyardCastPermission.Kind.GRAVEYARD_CAST.id().equals(source.permissionId())) {
            return Optional.empty();
        }
        return ownGraveyardCastOption(gameData, playerId, graveyardCard)
                .map(option -> ownGraveyardCastManaCost(gameData, graveyardCard, option));
    }

    /**
     * The generic mana the creature a harmonize cast taps ({@code use}) reduces the spell's total cost by: that
     * creature's power, as the total cost is determined (CR 702.180a, 601.2f); 0 for any other cast.
     */
    private int harmonizeTapReduction(GameData gameData, SourceCastUse use) {
        return use instanceof GraveyardCastUse graveyard && isHarmonize(graveyard.kind())
                ? harmonizeTapPower(gameData, graveyard.tapIds()) : 0;
    }

    /** Whether {@code face} is the Adventure of the adventurer card {@code card} (CR 716.3a). */
    private static boolean isAdventureFace(Card card, Card face) {
        return face != card && card.getCastingOption(AdventureCast.class).isPresent()
                && card.getBackFaceCard() != null && face.getName().equals(card.getBackFaceCard().getName());
    }

    /**
     * The zone a spell cast through the hand's cast pipeline pays its costs as cast from: the zone of the cast source
     * in progress ({@link GameData#castSourceOf}), else the hand, a commander's cast included.
     */
    private static Zone paymentZone(GameData gameData, UUID playerId) {
        CastSource source = gameData.castSourceOf(playerId);
        return source != null ? source.zone() : Zone.HAND;
    }

    /**
     * The zone the cost changes of {@code card}'s cast by {@code playerId} read it as cast from: the cast's
     * ({@link #paymentZone}), but none for a cast from a graveyard through another permission than the card's own
     * graveyard cast, as a cost increase that comes with that permission ("if you pay {1} more", Risen Executioner)
     * doesn't apply then.
     */
    private static Zone costChangeZone(GameData gameData, UUID playerId, Card card) {
        if (gameData.castSourceOf(playerId) instanceof CastSource.Graveyard graveyard
                && !GraveyardCastPermission.Kind.GRAVEYARD_CAST.id().equals(graveyard.permissionId())
                && card.getCastingOption(GraveyardCast.class).isPresent()) {
            return null;
        }
        return paymentZone(gameData, playerId);
    }

    /**
     * The separate life payments the costs of the permission a cast from outside the hand uses make ({@code use}), and
     * the life the price of a cast {@code playerId} makes while an effect resolves includes (CR 119.4).
     */
    private static int sourceLifePayments(GameData gameData, UUID playerId, SourceCastUse use) {
        return (use instanceof GraveyardCastUse graveyard ? graveyard.lifePayments() : 0)
                + (resolutionPriceLife(gameData, playerId) > 0 ? 1 : 0);
    }

    /**
     * The life the price of the cast {@code playerId} makes while an effect resolves includes besides its mana
     * ({@link CastSource.ResolutionCast#priceLife}: a madness cost's), or 0.
     */
    private static int resolutionPriceLife(GameData gameData, UUID playerId) {
        CastSource source = gameData.castSourceOf(playerId);
        return source == null || source.resolution() == null ? 0 : source.resolution().priceLife();
    }

    /**
     * {@code sacrificeIds} with the permanents the library-top permission's sacrifice or the flashback cost of a cast
     * from a graveyard {@code use} takes.
     */
    private static Set<UUID> withSourceSacrifices(SourceCastUse use, Set<UUID> sacrificeIds) {
        if (use instanceof GraveyardCastUse graveyard && !graveyard.sacrificedIds().isEmpty()) {
            Set<UUID> ids = new java.util.LinkedHashSet<>(sacrificeIds);
            ids.addAll(graveyard.sacrificedIds());
            return ids;
        }
        if (!(use instanceof LibraryTopCastUse top) || top.sacrificeIds().isEmpty()) {
            return sacrificeIds;
        }
        Set<UUID> ids = new java.util.LinkedHashSet<>(sacrificeIds);
        addCastingCostSacrificeIds(ids, top.additionalCosts(), top.sacrificeIds());
        return ids;
    }

    /**
     * Whether {@code playerId} may cast {@code card}, with {@code xValue} chosen, now: from the top of a library during
     * a cast from there, a permission to cast it from there letting it be cast as though it had flash too; from a
     * graveyard through a sneak a permission grants, any time an instant could be cast in its caster's declare blockers
     * step, the only time that permission applies (CR 702.190a).
     */
    private boolean canCastWithTimingFromSource(GameData gameData, UUID playerId, Card card, int xValue) {
        if (isResolutionCast(gameData, playerId)) {
            return true;
        }
        if (gameData.castSourceOf(playerId) instanceof CastSource.Graveyard graveyard
                && GraveyardCastPermission.Kind.FILTERED_PERMISSION.id().equals(graveyard.permissionId())
                && graveyard.grant() instanceof CastSpellsFromGraveyardPermission permission && permission.sneak()) {
            return true;
        }
        boolean activePlayer = playerId.equals(gameData.activePlayerId);
        boolean mainPhase = gameData.currentStep == TurnStep.PRECOMBAT_MAIN
                || gameData.currentStep == TurnStep.POSTCOMBAT_MAIN;
        return gameData.castSourceOf(playerId) instanceof CastSource.LibraryTop
                ? castingPermissionService.canCastWithTimingFromLibraryTop(gameData, playerId, card, activePlayer,
                        mainPhase, gameData.stack.isEmpty(), xValue)
                : castingPermissionService.canCastWithTiming(gameData, playerId, card, activePlayer, mainPhase,
                        gameData.stack.isEmpty(), xValue);
    }

    private boolean isSneakAlternateCost(Card card) {
        return card.getKeywords().contains(Keyword.SNEAK)
                && card.getCastingOption(AlternateHandCast.class)
                .map(AlternateHandCast::sneak)
                .orElse(false);
    }

    private void payGrantedDiscardAlternativeCost(GameData gameData, Player player, Card card,
                                                      Integer discardHandCardIndex, int spellCardIndex) {
        int effectiveIndex = castingCostService.validateDiscardAlternativeCost(
                gameData, player.getId(), card, discardHandCardIndex, spellCardIndex);
        handCardPaymentSupport.discard(CostContext.spellCast(gameData, player, card),
                List.of(gameData.playerHands.get(player.getId()).get(effectiveIndex)), false);
    }

    /**
     * The single "extra generic" argument {@link ManaCost#canPay(ManaPool, int)} / {@link ManaCost#pay(ManaPool, int)}
     * take. For an alternate cost with {@code X} in it (Street Spasm's overload {X}{X}{R}{R}) it is
     * the chosen X, which the cost multiplies by its {X} symbol count (CR 107.3b); otherwise it is
     * the negated emerge reduction. No alternate cost combines the two.
     */
    /**
     * The generic change to {@code altCast}'s mana, {@code paidManaCost} ({@code cost} with its colored reductions),
     * the payment adds itself: {@link CastingCostService#alternativeManaCostChange} with {@code targetCostIncrease}.
     * Emerge's and a sacrificed permanent's reductions are applied by the payment, but a minimum total cost
     * (Trinisphere) still sees them among the changes before it (CR 601.2f).
     */
    private int alternativeManaCostModifier(GameData gameData, UUID playerId, Card card, AlternateHandCast altCast,
                                            String paidManaCost, ManaCost cost, int xValue, int targetCostIncrease,
                                            int emergeReduction, ManaCost sacrificedManaCost) {
        int reductionsPaidSeparately = (altCast.reduceManaBySacrificedManaCost() && sacrificedManaCost != null
                ? sacrificedManaCost.getManaValue() : 0)
                - alternateCostXArgument(cost, 0, emergeReduction);
        return castingCostService.alternativeManaCostChange(gameData, playerId, card, altCast, paidManaCost, xValue,
                targetCostIncrease - reductionsPaidSeparately) + reductionsPaidSeparately;
    }

    private int alternateCostXArgument(ManaCost cost, int xValue, int emergeReduction) {
        return cost.hasX() ? xValue : -emergeReduction;
    }

    /** Emerge (CR 702.119a): total cost reduced by generic mana equal to sacrificed permanents' mana values. */
    private int computeEmergeManaReduction(GameData gameData, AlternateHandCast altCast, List<UUID> sacrificePermanentIds) {
        if (!altCast.reduceManaBySacrificedManaValue()) {
            return 0;
        }
        int reduction = 0;
        for (UUID sacId : sacrificePermanentIds) {
            Permanent toSacrifice = gameQueryService.findPermanentById(gameData, sacId);
            if (toSacrifice != null) {
                reduction += gameQueryService.getPermanentManaValue(gameData, toSacrifice);
            }
        }
        return reduction;
    }

    /** Snapshots the sacrificed creature's toughness before an alternate-cost payment removes it. */
    private int computeAlternateCostSacrificedToughness(
            GameData gameData, AlternateHandCast altCast, List<UUID> sacrificePermanentIds) {
        if (altCast == null || sacrificePermanentIds.isEmpty()
                || altCast.getCost(SacrificePermanentsCost.class).isEmpty()) {
            return 0;
        }
        Permanent sacrificed = gameQueryService.findPermanentById(gameData, sacrificePermanentIds.getFirst());
        return sacrificed == null ? 0 : Math.max(0, gameQueryService.getEffectiveToughness(gameData, sacrificed));
    }

    private ManaCost libraryTopPlotCost(GameData gameData, UUID playerId, Card card, ManaPool pool,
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
            ManaCost adjusted = castingCostService.applyManaCostPaymentAlternatives(gameData, playerId, candidate);
            if (pool != null && adjusted.canPay(pool, context, 0)) {
                return adjusted;
            }
        }
        return castingCostService.applyManaCostPaymentAlternatives(gameData, playerId, candidates.getFirst());
    }

    private ManaCost computeSacrificedManaCost(GameData gameData, AlternateHandCast altCast,
                                                List<UUID> sacrificePermanentIds) {
        if (!altCast.reduceManaBySacrificedManaCost() || sacrificePermanentIds.isEmpty()) {
            return null;
        }
        Permanent sacrificed = gameQueryService.findPermanentById(gameData, sacrificePermanentIds.getFirst());
        if (sacrificed == null) {
            return new ManaCost("{0}");
        }
        Card sacrificedOriginal = sacrificed.getOriginalCard();
        ManaCost sacrificedCost = gameData.manaCostOf(sacrificed.getCard(),
                sacrificedOriginal != null ? sacrificedOriginal.getId() : sacrificed.getCard().getId());
        return sacrificedCost == null ? new ManaCost("{0}") : sacrificedCost;
    }

    private int computeAlternateCastingManaPayment(GameData gameData, Player player, Card card,
                                                   AlternateHandCast altCast, AlternativeCostObjects objects,
                                                   int spellCardIndex, int xValue, boolean kicked,
                                                   int targetCostIncrease, String escalateManaSuffix) {
        List<UUID> sacrificePermanentIds = objects.sacrifices();
        if (altCast == null) {
            throw new IllegalStateException("Card does not have an alternate casting cost");
        }
        UUID playerId = player.getId();
        int faceDownCostModifier = card.getMorphCost() == null ? 0
                : castingCostService.getCastCostModifier(gameData, playerId, card, xValue, true);

        // Snapshot emerge reduction before sacrifice (creature must still be on the battlefield
        // when its mana value is read — CR 702.119a).
        int emergeReduction = computeEmergeManaReduction(gameData, altCast, sacrificePermanentIds);
        ManaCost sacrificedManaCost = computeSacrificedManaCost(gameData, altCast, sacrificePermanentIds);

        LifeCastingCost alternateLifeCost = altCast.getCost(LifeCastingCost.class).orElse(null);
        if (alternateLifeCost != null
                && (!gameQueryService.canPayLifeForCosts(gameData)
                || !gameQueryService.canPlayerLoseLife(gameData, playerId))) {
            throw new IllegalStateException("Cannot pay life as a casting cost");
        }
        if (alternateLifeCost != null && gameData.getLife(playerId) < alternateLifeCost.amount()) {
            throw new IllegalStateException("Not enough life to pay alternate casting cost");
        }

        // Sacrifice all required permanents
        if (altCast.getCost(SacrificePermanentsCost.class).isPresent()) {
            sacrificeIdsForSpellCost(gameData, player, card, sacrificePermanentIds);
        }

        // Pay life
        altCast.getCost(LifeCastingCost.class).ifPresent(cost -> {
            lifeSupport.applyLifePayment(gameData, playerId, cost.amount(), card.getName());
        });

        // Have each other player gain life for the alternate cost.
        altCast.getCost(EachOpponentGainsLifeCastingCost.class).ifPresent(lifeCost -> {
            for (UUID otherPlayerId : gameData.orderedPlayerIds) {
                if (!otherPlayerId.equals(playerId)) {
                    lifeSupport.applyGainLife(gameData, otherPlayerId, lifeCost.amount(), card.getName());
                }
            }
        });

        // Tap untapped permanents
        var tapCost = altCast.getCost(TapUntappedPermanentsCost.class);
        if (tapCost.isPresent()) {
            tapForCastingCost(gameData, player, card,
                    permanentTapPaymentSupport.permanents(gameData, objects.taps()), " for ");
        }

        // Return permanents to their owner's hand
        var returnCost = altCast.getCost(ReturnPermanentsCost.class);
        if (returnCost.isPresent()) {
            returnForCastingCost(gameData, player, card, objects.returns());
        }

        // Exile card(s) from hand (spell already removed — adjust index like discard additional costs)
        var exileHandCost = altCast.getCost(ExileCardsFromHandCastingCost.class);
        if (exileHandCost.isPresent()) {
            List<Integer> effectiveIndices = validateExileFromHandAlternateCost(gameData, playerId, card,
                    exileHandCost.get(), objects.handExiles(), spellCardIndex, xValue);
            List<Card> hand = gameData.playerHands.get(playerId);
            for (int effectiveIndex : effectiveIndices) {
                Card toExile = hand.remove(effectiveIndex);
                exileService.exileCard(gameData, playerId, toExile);
                gameLogService.append(gameData, GameLog.builder()
                        .text(player.getUsername() + " exiles ")
                        .card(toExile)
                        .text(" from their hand for ")
                        .card(card)
                        .text(".")
                        .build());
                log.info("Game {} - {} exiles {} from hand as alternate casting cost",
                        gameData.id, player.getUsername(), toExile.getName());
            }
        }

        List<AlternateDiscardSelection> discardSelections = validateAlternateDiscardCosts(
                gameData, playerId, card, altCast.getCosts(DiscardCardCastingCost.class),
                objects.discards(), spellCardIndex);
        discardSelections = new ArrayList<>(discardSelections);
        discardSelections.sort((left, right) -> Integer.compare(right.handIndex(), left.handIndex()));
        List<Card> hand = gameData.playerHands.get(playerId);
        List<Card> altDiscards = new ArrayList<>();
        for (AlternateDiscardSelection selection : discardSelections) {
            int effectiveIndex = validateDiscardFromHandAlternateCost(gameData, playerId, card,
                    selection.cost(), selection.handIndex(), spellCardIndex);
            altDiscards.add(hand.get(effectiveIndex));
        }
        handCardPaymentSupport.discard(CostContext.spellCast(gameData, player, card), altDiscards,
                line -> line.text(" from their hand for ").card(card).text("."));

        var revealHandCost = altCast.getCost(RevealCardsFromHandCastingCost.class);
        if (revealHandCost.isPresent()) {
            if (revealHandCost.get().revealEntireHand()) {
                cardRevealService.revealHandToAllPlayers(gameData, playerId);
            } else {
                int effectiveIndex = validateRevealFromHandAlternateCost(gameData, playerId, card,
                        revealHandCost.get(), objects.revealed(), spellCardIndex);
                Card toReveal = gameData.playerHands.get(playerId).get(effectiveIndex);
                gameLogService.append(gameData, GameLog.builder()
                        .text(player.getUsername() + " reveals ")
                        .card(toReveal)
                        .text(" from their hand for ")
                        .card(card)
                        .text(".")
                        .build());
                cardRevealService.revealToAllPlayers(gameData, playerId,
                        GameEventFact.RevealZone.HAND, List.of(toReveal));
            }
        }

        // Exile the top matching cards of the caster's graveyard (determined, not chosen)
        var exileGraveyardCost = altCast.getCost(ExileTopCardsFromGraveyardCastingCost.class);
        if (exileGraveyardCost.isPresent()) {
            List<Card> toExile = findTopMatchingGraveyardCards(gameData, playerId, card, exileGraveyardCost.get());
            for (Card graveyardCard : toExile) {
                permanentRemovalService.removeCardFromGraveyardById(gameData, graveyardCard.getId());
                exileService.exileCard(gameData, playerId, graveyardCard);
                gameLogService.append(gameData, GameLog.builder()
                        .text(player.getUsername() + " exiles ")
                        .card(graveyardCard)
                        .text(" from their graveyard for ")
                        .card(card)
                        .text(".")
                        .build());
            }
            log.info("Game {} - {} exiles {} cards from graveyard as alternate casting cost",
                    gameData.id, player.getUsername(), toExile.size());
        }

        var chosenGraveyardExileCost = altCast.getCost(ExileCardFromGraveyardCastingCost.class);
        if (chosenGraveyardExileCost.isPresent()) {
            Card graveyardCard = validateChosenGraveyardExileCost(gameData, playerId, card,
                    chosenGraveyardExileCost.get(), objects.graveyardExile());
            permanentRemovalService.removeCardFromGraveyardById(gameData, graveyardCard.getId());
            exileService.exileCard(gameData, playerId, graveyardCard);
            gameLogService.append(gameData, GameLog.builder()
                    .text(player.getUsername() + " exiles ")
                    .card(graveyardCard)
                    .text(" from their graveyard for ")
                    .card(card)
                    .text(".")
                    .build());
        }

        // Pay mana (for alternate costs that include a mana component)
        var manaCostOpt = altCast.getCost(ManaCastingCost.class);
        if (manaCostOpt.isEmpty()) {
            // CR 118.9d: an alternative cost without mana (a free one, an exiled card, a sacrifice) still pays the
            // spell's cost increases and the chosen targets' changes, with escalate's mana (CR 601.2f).
            ManaPool freeCastPool = gameData.playerManaPools.get(playerId);
            int freeCastBefore = freeCastPool.getTotalAllMana();
            payFreeCastManaPortion(gameData, playerId, card, xValue,
                    castingCostService.handAlternativeCostWithoutManaIncrease(
                            gameData, playerId, card, altCast, xValue, targetCostIncrease),
                    escalateManaSuffix == null ? "" : escalateManaSuffix, true);
            return freeCastBefore - freeCastPool.getTotalAllMana();
        }
        ManaPool pool = gameData.playerManaPools.get(playerId);
        int before = pool.getTotalAllMana();
        String paidManaCost = manaCostOpt.get().manaCost()
                + (escalateManaSuffix == null ? "" : escalateManaSuffix);
        ManaCost cost = castingCostService.applyColoredManaCostReductions(
                gameData, playerId, card, new ManaCost(paidManaCost));
        // A face-down morph cast is priced once, as a face-down spell (faceDownCostReduction); the alternate-cost
        // modifier would apply the real card's reductions on top of it. The chosen targets' cost changes apply to the
        // alternative cost too (CR 601.2f).
        int alternateCostModifier = card.getMorphCost() != null ? targetCostIncrease
                : alternativeManaCostModifier(gameData, playerId, card, altCast, paidManaCost, cost, xValue,
                        targetCostIncrease, emergeReduction, sacrificedManaCost);
        ManaSpendContext context = spellContext(gameData, playerId, card.getMorphCost() != null
                ? ManaSpendRules.faceDownSpell(card)
                : ManaPaidFor.Spell.of(card, kicked && !card.hasKeyword(Keyword.BARGAIN), xValue));
        if (altCast.reduceManaBySacrificedManaCost()) {
            if (manaCostOpt.get().treasureManaOnly()) {
                pool.payWithTreasureManaAfterReduction(cost, context, sacrificedManaCost);
            } else {
                cost.payAfterReduction(pool, context, sacrificedManaCost, alternateCostModifier);
            }
        } else {
            int faceDownCostReduction = card.getMorphCost() != null
                    ? castingCostService.getCastCostModifierForFaceDownSpell(gameData, playerId, card) : 0;
            int costArgument = alternateCostXArgument(cost, xValue, emergeReduction) + faceDownCostReduction
                    + alternateCostModifier;
            if (manaCostOpt.get().treasureManaOnly()) {
                pool.payWithTreasureMana(cost, context, costArgument);
            } else {
                cost.pay(pool, context, costArgument);
            }
        }
        int manaSpent = before - pool.getTotalAllMana();
        String payment = player.getUsername() + " pays " + manaCostOpt.get().manaCost() + " for ";
        // CR 708.4: a morph card cast for this cost is face down already, though not on the stack yet.
        gameLogService.append(gameData, card.getMorphCost() != null
                ? GameLog.text(payment + StackEntry.FACE_DOWN_SPELL + ".")
                : GameLog.textCardText(payment, card, "."));
        return manaSpent;
    }

    private Card validateChosenGraveyardExileCost(GameData gameData, UUID playerId, Card spell,
                                                   ExileCardFromGraveyardCastingCost cost,
                                                   Integer graveyardCardIndex) {
        List<Card> graveyard = gameData.playerGraveyards.get(playerId);
        if (graveyardCardIndex == null || graveyard == null
                || graveyardCardIndex < 0 || graveyardCardIndex >= graveyard.size()) {
            throw new IllegalStateException("Must choose a card from your graveyard to exile");
        }
        Card chosen = graveyard.get(graveyardCardIndex);
        if (cost.predicate() != null
                && !predicateEvaluationService.matchesCardPredicate(
                        chosen, cost.predicate(), spell.getId(), gameData, playerId)) {
            throw new IllegalStateException("Chosen graveyard card is not " + cost.label());
        }
        return chosen;
    }

    /**
     * Validates exile-from-hand alternate casting cost. The supplied indices are into the
     * pre-removal hand (including the spell at {@code spellCardIndex}); the returned indices are
     * into the current hand after the spell has been removed, in descending order for safe removal.
     */
    private boolean matchesExileFromHandCostCard(GameData gameData, Card card, CardPredicate predicate) {
        if (predicate instanceof CardColorPredicate colorPredicate) {
            return gameQueryService.getEffectiveCardColors(gameData, card).contains(colorPredicate.color());
        }
        return predicateEvaluationService.matchesCardPredicate(card, predicate, card.getId(), gameData);
    }

    /**
     * Checks the hand cards at {@code requestedIndices} (indices of the hand with the spell still in it) pay
     * {@code cost}, a pitch cost exiling cards from hand, and returns their indices in the hand as it is now, highest
     * first.
     */
    private List<Integer> validateExileFromHandAlternateCost(GameData gameData, UUID playerId, Card card,
                                                             ExileCardsFromHandCastingCost cost,
                                                             List<Integer> requestedIndices,
                                                             int spellCardIndex, int xValue) {
        String label = cost.label() != null ? cost.label() + " card" : "a card";
        List<Card> hand = gameData.playerHands.get(playerId);

        if (hand == null || requestedIndices.size() != cost.count()
                || requestedIndices.stream().anyMatch(index -> index == null)
                || requestedIndices.stream().distinct().count() != requestedIndices.size()) {
            throw new IllegalStateException("Must exile " + cost.count() + " " + label
                    + (cost.count() == 1 ? "" : "s") + " from your hand to cast " + card.getName());
        }

        boolean spellStillInHand = spellCardIndex >= 0 && spellCardIndex < hand.size()
                && hand.get(spellCardIndex) == card;
        int preRemovalHandSize = hand.size() + (spellStillInHand || spellCardIndex < 0 ? 0 : 1);
        List<Integer> effectiveIndices = new ArrayList<>();
        for (Integer requestedIndex : requestedIndices) {
            if (requestedIndex < 0 || requestedIndex >= preRemovalHandSize || requestedIndex == spellCardIndex) {
                throw new IllegalStateException("Must exile " + cost.count() + " " + label
                        + (cost.count() == 1 ? "" : "s") + " from your hand to cast " + card.getName());
            }
            int validationIndex = spellStillInHand || spellCardIndex < 0 ? requestedIndex
                    : requestedIndex > spellCardIndex ? requestedIndex - 1 : requestedIndex;
            Card toExile = hand.get(validationIndex);
            if (cost.predicate() != null
                    && !matchesExileFromHandCostCard(gameData, toExile, cost.predicate())) {
                throw new IllegalStateException("Exiled card must be " + label);
            }
            // Shoal cycle: the exiled card's mana value must be the X chosen for the spell.
            if (cost.manaValueEqualsX() && gameData.manaValueOf(toExile) != xValue) {
                throw new IllegalStateException("Exiled card must have mana value " + xValue);
            }
            effectiveIndices.add(spellCardIndex >= 0 && requestedIndex > spellCardIndex
                    ? requestedIndex - 1 : requestedIndex);
        }
        effectiveIndices.sort((first, second) -> Integer.compare(second, first));
        return effectiveIndices;
    }

    /**
     * Checks the hand cards at {@code handCardIndices} pay {@code costs}, an alternative cost's discards, one card per
     * discard in the order of its parts, and pairs each discard with its card.
     */
    private List<AlternateDiscardSelection> validateAlternateDiscardCosts(
            GameData gameData, UUID playerId, Card card, List<DiscardCardCastingCost> costs,
            List<Integer> handCardIndices, int spellCardIndex) {
        if (costs.isEmpty()) {
            return List.of();
        }
        if (handCardIndices.size() != costs.size()
                || handCardIndices.stream().distinct().count() != handCardIndices.size()) {
            throw new IllegalStateException("Must choose one card for each discard cost to cast " + card.getName());
        }
        List<AlternateDiscardSelection> selections = new ArrayList<>();
        for (int i = 0; i < costs.size(); i++) {
            int handCardIndex = handCardIndices.get(i);
            validateDiscardFromHandAlternateCost(gameData, playerId, card, costs.get(i),
                    handCardIndex, spellCardIndex);
            selections.add(new AlternateDiscardSelection(costs.get(i), handCardIndex));
        }
        return selections;
    }

    private int validateDiscardFromHandAlternateCost(GameData gameData, UUID playerId, Card card,
                                                    DiscardCardCastingCost cost,
                                                    Integer discardHandCardIndex, int spellCardIndex) {
        String label = cost.label() != null ? cost.label() : "a card";
        List<Card> hand = gameData.playerHands.get(playerId);
        if (discardHandCardIndex == null || discardHandCardIndex == spellCardIndex || hand == null) {
            throw new IllegalStateException("Must discard " + label + " from your hand to cast " + card.getName());
        }
        boolean spellStillInHand = spellCardIndex >= 0 && spellCardIndex < hand.size()
                && hand.get(spellCardIndex) == card;
        int effectiveIndex = (!spellStillInHand && spellCardIndex >= 0 && discardHandCardIndex > spellCardIndex)
                ? discardHandCardIndex - 1
                : discardHandCardIndex;
        if (spellStillInHand && (discardHandCardIndex < 0 || discardHandCardIndex >= hand.size())) {
            throw new IllegalStateException("Must discard " + label + " from your hand to cast " + card.getName());
        }
        if (!spellStillInHand && (effectiveIndex < 0 || effectiveIndex >= hand.size())) {
            throw new IllegalStateException("Must discard " + label + " from your hand to cast " + card.getName());
        }
        Card toDiscard = hand.get(spellStillInHand ? discardHandCardIndex : effectiveIndex);
        if (cost.predicate() != null
                && !predicateEvaluationService.matchesCardPredicate(toDiscard, cost.predicate(), toDiscard.getId(), gameData)) {
            throw new IllegalStateException("Discarded card must be " + label);
        }
        return spellStillInHand ? discardHandCardIndex : effectiveIndex;
    }

    private record AlternateDiscardSelection(DiscardCardCastingCost cost, int handIndex) {
    }

    /**
     * The objects a cast names for the alternative cost it pays, each kind read from the payments of that cost's own
     * parts ({@link CastCosts#alternativeCostParts}, CR 601.2h), in the order of its parts: the permanents it
     * sacrifices, taps and returns to hand, the hand cards it discards and exiles, the hand card it reveals and the
     * graveyard cards it exiles. Empty for a cast paying no alternative cost.
     */
    record AlternativeCostObjects(List<UUID> sacrifices, List<UUID> taps, List<UUID> returns,
                                          List<Integer> discards, List<Integer> handExiles, List<Integer> reveals,
                                          List<Integer> graveyardExiles) {

        static AlternativeCostObjects of(HandAlternativeCost alternative, CastRequest request) {
            List<CastCosts.PayableCost> parts = alternative == null ? List.of()
                    : CastCosts.alternativeCostParts(alternative);
            List<CostPayment> payments = request.costPayments();
            return new AlternativeCostObjects(
                    CastCosts.objectsFor(parts, payments, CostKey.Group.ALTERNATIVE, CostAction.SACRIFICE)
                            .permanents(),
                    CastCosts.objectsFor(parts, payments, CostKey.Group.ALTERNATIVE, CostAction.TAP).permanents(),
                    CastCosts.objectsFor(parts, payments, CostKey.Group.ALTERNATIVE, CostAction.RETURN_TO_HAND)
                            .permanents(),
                    CastCosts.objectsFor(parts, payments, CostKey.Group.ALTERNATIVE, CostAction.DISCARD)
                            .handCards(),
                    CastCosts.objectsFor(parts, payments, CostKey.Group.ALTERNATIVE, CostAction.EXILE_FROM_HAND)
                            .handCards(),
                    CastCosts.objectsFor(parts, payments, CostKey.Group.ALTERNATIVE, CostAction.REVEAL).handCards(),
                    CastCosts.objectsFor(parts, payments, CostKey.Group.ALTERNATIVE,
                            CostAction.EXILE_FROM_GRAVEYARD).graveyardCards());
        }

        /** Every permanent it names: those it sacrifices, then those it taps, then those it returns. */
        List<UUID> permanents() {
            List<UUID> permanents = new ArrayList<>(sacrifices);
            permanents.addAll(taps);
            permanents.addAll(returns);
            return List.copyOf(permanents);
        }

        /** The first card it discards, or {@code null}. */
        Integer discardFirst() {
            return discards.isEmpty() ? null : discards.getFirst();
        }

        /** The card it reveals from hand, or {@code null}. */
        Integer revealed() {
            return reveals.isEmpty() ? null : reveals.getFirst();
        }

        /** The one graveyard card it exiles, or {@code null} when it names none or several. */
        Integer graveyardExile() {
            return graveyardExiles.size() == 1 ? graveyardExiles.getFirst() : null;
        }
    }

    private int validateRevealFromHandAlternateCost(GameData gameData, UUID playerId, Card card,
                                                    RevealCardsFromHandCastingCost cost,
                                                    Integer handCardIndex, int spellCardIndex) {
        String label = cost.label() != null ? cost.label() + " card" : "a card";
        List<Card> hand = gameData.playerHands.get(playerId);
        if (cost.revealEntireHand()) {
            if (hand == null) {
                throw new IllegalStateException("Must reveal your hand to cast " + card.getName());
            }
            return -1;
        }
        boolean spellStillInHand = spellCardIndex >= 0 && spellCardIndex < (hand == null ? 0 : hand.size())
                && hand.get(spellCardIndex) == card;
        if (handCardIndex == null || hand == null || (spellStillInHand && handCardIndex == spellCardIndex)) {
            throw new IllegalStateException("Must reveal " + label + " from your hand to cast " + card.getName());
        }
        int effectiveIndex = !spellStillInHand && spellCardIndex >= 0 && handCardIndex > spellCardIndex
                ? handCardIndex - 1 : handCardIndex;
        if (effectiveIndex < 0 || effectiveIndex >= hand.size()) {
            throw new IllegalStateException("Must reveal " + label + " from your hand to cast " + card.getName());
        }
        Card toReveal = hand.get(effectiveIndex);
        if (cost.predicate() != null
                && !predicateEvaluationService.matchesCardPredicate(toReveal, cost.predicate(), toReveal.getId(), gameData)) {
            throw new IllegalStateException("Revealed card must be " + label);
        }
        return effectiveIndex;
    }

    /**
     * Resolves the cards an {@link ExileTopCardsFromGraveyardCastingCost} would exile: the topmost
     * matching cards of the caster's graveyard, top first (the graveyard list's tail is its top).
     * Throws if there are not enough matching cards, so this doubles as the cost's validation.
     */
    private List<Card> findTopMatchingGraveyardCards(GameData gameData, UUID playerId, Card card,
                                                     ExileTopCardsFromGraveyardCastingCost cost) {
        List<Card> graveyard = gameData.playerGraveyards.get(playerId);
        List<Card> matching = new ArrayList<>();
        if (graveyard != null) {
            for (int i = graveyard.size() - 1; i >= 0 && matching.size() < cost.count(); i--) {
                Card candidate = graveyard.get(i);
                if (cost.predicate() == null
                        || predicateEvaluationService.matchesCardPredicate(candidate, cost.predicate(), candidate.getId(), gameData)) {
                    matching.add(candidate);
                }
            }
        }
        if (matching.size() < cost.count()) {
            String label = cost.label() != null ? cost.label() + " cards" : "cards";
            throw new IllegalStateException("Must exile the top " + cost.count() + " " + label
                    + " of your graveyard to cast " + card.getName());
        }
        return matching;
    }

    private Zone findOwnedGraveyardOrExileTargetZone(GameData gameData, UUID playerId, UUID targetId) {
        boolean inGraveyard = gameData.playerGraveyards.getOrDefault(playerId, List.of()).stream()
                .anyMatch(card -> card.getId().equals(targetId));
        if (inGraveyard) {
            return Zone.GRAVEYARD;
        }
        boolean inExile = gameData.getPlayerExiledCards(playerId).stream()
                .anyMatch(card -> card.getId().equals(targetId));
        return inExile ? Zone.EXILE : null;
    }

    public void finishSpellCast(GameData gameData, UUID playerId, Card card) {
        finishSpellCast(gameData, playerId, card, false, null);
    }

    /**
     * @param castModalBackFace  the spell was cast as the back face of a modal double-faced card, so
     *                           its spell-cast triggers see the back face's characteristics
     * @param beholdRevealedCard the hand card the cast chose to reveal for the spell's explicit reveal-or-pay cost,
     *                           revealed as it becomes cast, or {@code null}
     */
    private void finishSpellCast(GameData gameData, UUID playerId, Card card, boolean castModalBackFace,
                                 Card beholdRevealedCard) {
        spellBecomesCast(gameData, playerId, card, castModalBackFace, beholdRevealedCard);
        stateBasedActionService.performStateBasedActions(gameData);
        mutationCoordinator.invalidateAllPlayerViews(gameData);
        // No player receives priority after a spell cast while something resolves (CR 608.2g).
        if (!isResolutionCast(gameData, playerId)) {
            turnProgressionService.resolveAutoPass(gameData);
        }
    }

    /**
     * CR 601.2i: the spell from {@code playerId}'s hand just put on the stack as {@code card}, which waited for its
     * graveyard targets to be chosen and which an effect offered (a miracle), so no hand-cast stamps wait for it,
     * becomes cast, as {@link #finishSpellCast} makes any other spell cast; the caller then completes the input that
     * chose them.
     */
    public void spellFromHandBecomesCast(GameData gameData, UUID playerId, Card card) {
        spellBecomesCast(gameData, playerId, card, false, null);
    }

    /**
     * CR 601.2i: the spell just put on the stack as {@code card} becomes cast ({@link SpellCastFinalizer}): its entry
     * is the spell on top of the stack, cast from the zone the entry names, else from the hand. It reveals
     * {@code beholdRevealedCard}, when not {@code null}, for the spell's explicit reveal-or-pay cost.
     */
    private void spellBecomesCast(GameData gameData, UUID playerId, Card card, boolean castModalBackFace,
                                  Card beholdRevealedCard) {
        StackEntry castEntry = null;
        if (!gameData.stack.isEmpty()) {
            StackEntry latestEntry = gameData.stack.getLast();
            if (latestEntry.getCard() != null && latestEntry.getCard().getId().equals(card.getId())) {
                castEntry = latestEntry;
            }
        }
        Zone castZone = castEntry != null && castEntry.getSourceZone() != null ? castEntry.getSourceZone() : Zone.HAND;
        spellCastFinalizer.becomesCast(gameData, new SpellCastFinalizer.BecomesCast(
                playerId, card, castEntry, castZone, castModalBackFace, null, null, beholdRevealedCard));
    }

    private void validateBuybackSacrificeCost(GameData gameData, Player player, Card card,
                                              BuybackEffect buybackEffect, UUID sacrificePermanentId,
                                              List<UUID> additionalCostSacrificePermanentIds) {
        Predicate<Permanent> typeCheck = p -> predicateEvaluationService.matchesPermanentPredicate(
                gameData, p, buybackEffect.sacrificePredicate());
        if (buybackEffect.sacrificeCount() == 1) {
            additionalSpellCostService.validateSingleSacrificeCost(gameData, player, card,
                    sacrificePermanentId, buybackEffect.sacrificeDescription(), typeCheck);
        } else {
            additionalSpellCostService.validateMultipleSacrificeCost(gameData, player, card,
                    buybackEffect.sacrificeCount(), buybackEffect.sacrificeDescription(), typeCheck,
                    additionalCostSacrificePermanentIds);
        }
    }

    private void payBuybackSacrificeCost(GameData gameData, Player player, Card card,
                                         BuybackEffect buybackEffect, UUID sacrificePermanentId,
                                         List<UUID> additionalCostSacrificePermanentIds) {
        Predicate<Permanent> typeCheck = p -> predicateEvaluationService.matchesPermanentPredicate(
                gameData, p, buybackEffect.sacrificePredicate());
        sacrificeChosenForSpell(gameData, player, card, buybackEffect.sacrificeCount() == 1
                        ? java.util.Collections.singletonList(sacrificePermanentId) : additionalCostSacrificePermanentIds,
                buybackEffect.sacrificeDescription(), typeCheck);
    }
}
