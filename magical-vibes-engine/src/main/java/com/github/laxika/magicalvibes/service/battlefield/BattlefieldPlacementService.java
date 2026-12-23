package com.github.laxika.magicalvibes.service.battlefield;

import com.github.laxika.magicalvibes.model.PlayerSourceDamagePrevention;
import com.github.laxika.magicalvibes.model.effect.ExileUncastEnteringCreaturesEffect;
import com.github.laxika.magicalvibes.model.effect.ShuffleCreaturesEnteringFromExileEffect;
import com.github.laxika.magicalvibes.model.effect.ControlledCreaturesEnterWithAdditionalCountersThisTurnEffect;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.rules.AttachmentEvent;
import com.github.laxika.magicalvibes.model.rules.CounterChangeEvent;
import com.github.laxika.magicalvibes.model.rules.ZoneChangeCause;
import com.github.laxika.magicalvibes.model.action.DelayedPermanentAction;
import com.github.laxika.magicalvibes.model.action.DelayedPermanentActionKind;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.BattlefieldEntryRequest;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.effect.AmplifyEffect;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.ExileXCreatureCardsFromGraveyardOnEnterWithCountersEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardsToSourceEffect;
import com.github.laxika.magicalvibes.model.ExiledCardsControlLossWatch;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.SaturatingMath;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.TargetSpellDamagePreventionShield;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.PendingMysticReflection;
import com.github.laxika.magicalvibes.model.TextReplacement;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSourceChosenSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.condition.OpponentDealtDamageThisTurn;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.EnterWithKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.EnterWithTokenAttachedEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.ControlledPermanentsEnterUntappedEffect;
import com.github.laxika.magicalvibes.model.effect.CreaturesEnterAsCopyOfSourceEffect;
import com.github.laxika.magicalvibes.model.effect.EnterPermanentsOfTypesTappedEffect;
import com.github.laxika.magicalvibes.model.effect.EnterBattlefieldOnDiscardEffect;
import com.github.laxika.magicalvibes.model.effect.EnterWithCountersEffect;
import com.github.laxika.magicalvibes.model.effect.UnleashEffect;
import com.github.laxika.magicalvibes.model.effect.RiotEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.TextChangeEffect;
import com.github.laxika.magicalvibes.model.effect.EntersTappedEffect;
import com.github.laxika.magicalvibes.model.effect.BecomeColorsEffect;
import com.github.laxika.magicalvibes.model.effect.NextControlledEnchantmentCreatureEntryWithAdditionalCountersEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterMysticReflectionEffect;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.model.effect.ControlledCreaturesEnterWithAdditionalCountersEffect;
import com.github.laxika.magicalvibes.model.effect.ControlledCreaturesEnterWithSourcePowerCountersEffect;
import com.github.laxika.magicalvibes.model.effect.ControlledPermanentEntryCharacteristicsEffect;
import com.github.laxika.magicalvibes.model.effect.ControlledPermanentEntryReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.GraveyardEnterWithAdditionalCountersEffect;
import com.github.laxika.magicalvibes.model.effect.GrantColorEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.MayPayLifeOrEntersTappedEffect;
import com.github.laxika.magicalvibes.model.effect.EntryCostReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.NumberChoiceEffect;
import com.github.laxika.magicalvibes.model.effect.RevealSubtypeOrEntersTappedEffect;
import com.github.laxika.magicalvibes.model.effect.RevealSubtypeOrEntersWithCountersEffect;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.DiscardFollowUp;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.duration.DurationClock;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.ConditionContext;
import com.github.laxika.magicalvibes.service.effect.EntryReplacementHandlerRegistry;
import com.github.laxika.magicalvibes.service.effect.LandEquilibriumSupport;
import com.github.laxika.magicalvibes.service.effect.TextChangeTransformer;
import com.github.laxika.magicalvibes.service.effect.UncastEnteringCreatureExileSupport;
import com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService;
import com.github.laxika.magicalvibes.service.effect.normalfx.AscendEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.PerpetualCardBattlefieldEffectSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.StoriedEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.TokenCreationReplacementSupport;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.CardsInGraveyard;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.amount.Sum;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.library.LibraryShuffleHelper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import com.github.laxika.magicalvibes.model.effect.SetBasePowerToughnessEffect;
import com.github.laxika.magicalvibes.model.effect.AsEntersGraveyardExileEffect;
import com.github.laxika.magicalvibes.model.text.ChoiceOption;

/**
 * Puts one permanent onto the battlefield, behind the {@code BattlefieldEntryService} facade.
 *
 * <p>{@link #place} first offers every choice that is made before the permanent enters (CR 614.12a): the "enter
 * as a copy" choice an entry wasn't offered yet ({@code CloneService.beginEntryCopyChoice}), amplify, unleash,
 * riot, as-enters discards, devour, the as-enters sacrifices, counter removals and graveyard exiles
 * ({@link PreEntryChoiceSupport}) and the creature's position. Each pauses the {@link BattlefieldEntryRequest} and the
 * answer resumes it, so the entry keeps its spell metadata and its triggers are collected after it.
 *
 * <p>Permanents of one simultaneous batch are placed one at a time. The caller takes
 * {@link #snapshotEnterTappedTypes} once before the batch and passes the members already placed as
 * {@code simultaneouslyEntered}; the batch is hidden from every battlefield while the entering member's
 * replacement effects are determined (CR 614.12), so no batch member affects how another enters.
 */
@Slf4j
@Component
public class BattlefieldPlacementService {
    @Autowired @Lazy
    private BattlefieldEntryBatchSupport battlefieldEntryBatchSupport;

    @Autowired @Lazy
    private CloneService cloneService;

    @Autowired @Lazy
    private DurationClock durationClock;

    @Autowired @Lazy
    private AsEntersDiscardSupport asEntersDiscardSupport;
    @Autowired @Lazy
    private PreEntryChoiceSupport preEntryChoiceSupport;

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final PlayerInputService playerInputService;
    private final PermanentCopierService permanentCopierService;
    private final AmountEvaluationService amountEvaluationService;
    private final ConditionEvaluationService conditionEvaluationService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final EntryReplacementHandlerRegistry entryReplacementHandlerRegistry;
    private com.github.laxika.magicalvibes.service.effect.normalfx.PermanentControlSupport permanentControlSupport;
    private com.github.laxika.magicalvibes.service.aura.AuraAttachmentService auraAttachmentService;
    private AscendEffectHandler ascendEffectHandler;
    private StoriedEffectHandler storiedEffectHandler;
    private final com.github.laxika.magicalvibes.service.effect.normalfx.PermanentCounterSupport permanentCounterSupport;
    private com.github.laxika.magicalvibes.service.effect.normalfx.SacrificeAllPermanentsAsEntersEffectHandler sacrificeAllPermanentsAsEntersEffectHandler;
    private final com.github.laxika.magicalvibes.service.graveyard.GraveyardService graveyardService;
    private final PermanentRemovalService permanentRemovalService;
    private final com.github.laxika.magicalvibes.service.effect.normalfx.BecomeDayAsEntersEffectHandler becomeDayAsEntersEffectHandler;
    private com.github.laxika.magicalvibes.service.effect.normalfx.NoteControllerLifeTotalEffectHandler noteControllerLifeTotalEffectHandler;
    private LandEquilibriumSupport landEquilibriumSupport;
    @Autowired
    @Lazy
    private CreaturePositioningSupport creaturePositioningSupport;
    @Autowired
    @Lazy
    private ResolvedPermanentSpellEntrySupport resolvedPermanentSpellEntrySupport;
    private com.github.laxika.magicalvibes.service.effect.normalfx.ChooseOpponentGainsControlOfSourceEffectHandler opponentEntryControlHandler;
    private com.github.laxika.magicalvibes.service.effect.EffectResolutionService effectResolutionService;
    private com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry interactionHandlerRegistry;

    @Autowired
    void setOpponentEntryControlHandler(
            @Lazy com.github.laxika.magicalvibes.service.effect.normalfx.ChooseOpponentGainsControlOfSourceEffectHandler handler) {
        this.opponentEntryControlHandler = handler;
    }

    @Autowired
    void setEffectResolutionService(@Lazy com.github.laxika.magicalvibes.service.effect.EffectResolutionService service) {
        this.effectResolutionService = service;
    }

    @Autowired
    void setInteractionHandlerRegistry(@Lazy com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry registry) {
        this.interactionHandlerRegistry = registry;
    }

    @Autowired
    public BattlefieldPlacementService(GameQueryService gameQueryService,
                                       GameLogService gameLogService,
                                       PlayerInputService playerInputService,
                                       PermanentCopierService permanentCopierService,
                                       AmountEvaluationService amountEvaluationService,
                                       ConditionEvaluationService conditionEvaluationService,
                                       PredicateEvaluationService predicateEvaluationService,
                                       EntryReplacementHandlerRegistry entryReplacementHandlerRegistry,
                                       @Lazy com.github.laxika.magicalvibes.service.effect.normalfx.PermanentCounterSupport permanentCounterSupport,
                                       com.github.laxika.magicalvibes.service.graveyard.GraveyardService graveyardService,
                                       @Lazy PermanentRemovalService permanentRemovalService,
                                       com.github.laxika.magicalvibes.service.effect.normalfx.BecomeDayAsEntersEffectHandler becomeDayAsEntersEffectHandler) {
        this.gameQueryService = gameQueryService;
        this.gameLogService = gameLogService;
        this.playerInputService = playerInputService;
        this.permanentCopierService = permanentCopierService;
        this.amountEvaluationService = amountEvaluationService;
        this.conditionEvaluationService = conditionEvaluationService;
        this.predicateEvaluationService = predicateEvaluationService;
        this.entryReplacementHandlerRegistry = entryReplacementHandlerRegistry;
        this.permanentCounterSupport = permanentCounterSupport;
        this.graveyardService = graveyardService;
        this.permanentRemovalService = permanentRemovalService;
        this.becomeDayAsEntersEffectHandler = becomeDayAsEntersEffectHandler;
    }

    public BattlefieldPlacementService(GameQueryService gameQueryService,
                                       GameLogService gameLogService,
                                       PlayerInputService playerInputService,
                                       PermanentCopierService permanentCopierService,
                                       AmountEvaluationService amountEvaluationService,
                                       ConditionEvaluationService conditionEvaluationService,
                                       PredicateEvaluationService predicateEvaluationService,
                                       @Lazy com.github.laxika.magicalvibes.service.effect.normalfx.PermanentCounterSupport permanentCounterSupport,
                                       com.github.laxika.magicalvibes.service.graveyard.GraveyardService graveyardService,
                                       @Lazy PermanentRemovalService permanentRemovalService,
                                       com.github.laxika.magicalvibes.service.effect.normalfx.BecomeDayAsEntersEffectHandler becomeDayAsEntersEffectHandler) {
        this(gameQueryService, gameLogService, playerInputService, permanentCopierService,
                amountEvaluationService, conditionEvaluationService,
                predicateEvaluationService, new EntryReplacementHandlerRegistry(List.of()),
                permanentCounterSupport, graveyardService, permanentRemovalService,
                becomeDayAsEntersEffectHandler);
    }

    @Autowired
    void setPermanentControlSupport(
            @Lazy com.github.laxika.magicalvibes.service.effect.normalfx.PermanentControlSupport support) {
        this.permanentControlSupport = support;
    }

    @Autowired
    void setAuraAttachmentService(@Lazy com.github.laxika.magicalvibes.service.aura.AuraAttachmentService service) {
        this.auraAttachmentService = service;
    }

    @Autowired
    void setAscendEffectHandler(@Lazy AscendEffectHandler handler) {
        this.ascendEffectHandler = handler;
    }

    @Autowired
    void setStoriedEffectHandler(@Lazy StoriedEffectHandler handler) {
        this.storiedEffectHandler = handler;
    }

    @Autowired
    void setNoteControllerLifeTotalEffectHandler(
            @Lazy com.github.laxika.magicalvibes.service.effect.normalfx.NoteControllerLifeTotalEffectHandler handler) {
        this.noteControllerLifeTotalEffectHandler = handler;
    }

    @Autowired
    void setSacrificeAllPermanentsAsEntersEffectHandler(
            @Lazy com.github.laxika.magicalvibes.service.effect.normalfx.SacrificeAllPermanentsAsEntersEffectHandler handler) {
        this.sacrificeAllPermanentsAsEntersEffectHandler = handler;
    }

    @Autowired
    @Lazy
    private com.github.laxika.magicalvibes.service.effect.entryfx.LoseLifeEqualToLifeTotalAsEntersEffectHandler
            loseLifeAsEntersHandler;

    @Autowired
    void setLandEquilibriumSupport(@Lazy LandEquilibriumSupport support) {
        this.landEquilibriumSupport = support;
    }

    public void place(GameData gameData, BattlefieldEntryRequest request) {
        if (cloneService != null && cloneService.beginEntryCopyChoice(gameData, request.withControllerId(
                resolveEnteringController(gameData, request.controllerId(), request.permanent())))) return;
        if (beginEnterAsCopyOrderChoice(gameData, request)) return;
        if (beginMysticReflectionOrderChoice(gameData, request)) return;
        if (beginAmplifyChoice(gameData, request)) return;
        if (beginUnleashChoice(gameData, request)) return;
        if (beginRiotChoices(gameData, request)) return;
        if (asEntersDiscardSupport.begin(gameData, request)) return;
        if (loseLifeAsEntersHandler != null && loseLifeAsEntersHandler.askBeforeEntering(gameData, request)) return;
        if (beginPreEntryChoices(gameData, request)) return;
        if (creaturePositioningSupport != null && creaturePositioningSupport.beginEntryChoice(gameData, request)) return;
        UUID controllerId = request.controllerId();
        Permanent permanent = request.permanent();
        gameData.setImprintedCard(permanent.getOriginalCard(), null);
        Set<CardType> enterTappedTypes = request.enterTappedTypes();
        List<Permanent> simultaneouslyEntered = request.simultaneouslyEntered();
        int xValue = request.xValue();
        boolean kicked = request.kicked();
        List<String> repeatedAdditionalCosts = request.repeatedAdditionalCosts();
        EnterBattlefieldOnDiscardEffect discardReplacement = request.discardReplacement();
        gameData.restoreBombardmentCardForBattlefield(permanent);
        controllerId = resolveEnteringController(gameData, controllerId, permanent);
        if (!permanent.isTokenKindReplacementsApplied()) {
            TokenCreationReplacementSupport.replaceCreatureTokenIfApplicable(gameData, controllerId, permanent,
                    source -> gameQueryService.hasLostPrintedAbilities(gameData, source));
        }
        applyMysticReflectionReplacement(gameData, permanent, simultaneouslyEntered);
        if (!permanent.isFaceDown() && !gameData.losesAllAbilitiesByEffect(permanent.getId())) {
            becomeDayAsEntersEffectHandler.applyDayboundEntryFace(gameData, permanent);
        }
        if (applyExileUncastEnteringCreature(gameData, controllerId, permanent, simultaneouslyEntered)) {
            return;
        }
        if (applyShuffleCreatureEnteringFromExile(gameData, controllerId, permanent, request.sourceStackEntry())) {
            return;
        }
        if (keepCardThatCantEnterFromExile(gameData, controllerId, permanent)) {
            return;
        }
        if (!applyRequiredGraveyardExileReplacement(gameData, controllerId, permanent, xValue)) {
            return;
        }
        if (!applyEntryCostReplacement(gameData, controllerId, permanent)) {
            return;
        }
        ZoneChangeCounterSupport.restore(gameData, permanent);
        Map<CounterType, Integer> countersBeforeEntry = new EnumMap<>(permanent.getCounters());
        Map<UUID, List<Permanent>> hidden = hideSimultaneouslyEntered(gameData, simultaneouslyEntered);
        LandEquilibriumSupport.ReplacementPlan landEquilibriumPlan = null;
        RevealSubtypeOrEntersTappedEffect conditionalRevealEffect = null;
        RevealSubtypeOrEntersWithCountersEffect conditionalRevealWithCountersEffect = null;
        boolean instructedToEnterTapped = permanent.isTapped();
        permanent.enterUntapped();
        try {
            if (sacrificeAllPermanentsAsEntersEffectHandler != null
                    && !permanent.isFaceDown()
                    && !losesNonManaAbilitiesAsLandEnters(gameData, controllerId, permanent)) {
                sacrificeAllPermanentsAsEntersEffectHandler.applyIfPresent(gameData, controllerId, permanent);
            }
            carrySpellTextReplacements(gameData, permanent, controllerId);
            carrySpellColorOverride(gameData, controllerId, permanent);
            applyCreaturesEnterAsCopyReplacementEffect(gameData, controllerId, permanent);
            PerpetualCardBattlefieldEffectSupport.applyStored(gameData, controllerId, permanent);
            applyRandomNumberChoiceOnEnter(permanent);
            AsEntersPlayerChoiceSupport.chooseIfForced(gameData, controllerId, permanent);
            conditionalRevealEffect = findActiveConditionalRevealEffect(gameData, controllerId, permanent);
            conditionalRevealWithCountersEffect = findActiveConditionalRevealWithCountersEffect(
                    gameData, controllerId, permanent);
            applyEnterTappedEffects(gameData, controllerId, permanent, enterTappedTypes);
            applySelfEnterTapped(gameData, controllerId, permanent);
            applyConditionalEnterTapped(gameData, controllerId, permanent, xValue);
            applyStaticEnterTappedEffects(gameData, controllerId, permanent);
            applyFloatedEnterTappedEffects(gameData, controllerId, permanent);
            RevealSubtypeOrEntersTappedEffect unrevealedEntryTappedEffect = conditionalRevealEffect != null
                    ? conditionalRevealEffect : findDirectRevealSubtypeOrEntersTappedEffect(gameData, permanent);
            if (unrevealedEntryTappedEffect != null
                    && !canRevealSubtypeOnEntry(gameData, controllerId, unrevealedEntryTappedEffect)
                    && !entersUntappedWithoutReveal(gameData, controllerId, permanent, unrevealedEntryTappedEffect)) {
                permanent.tap();
            }
            boolean enteredTappedBeforeUntappedReplacement = permanent.isTapped();
            if (instructedToEnterTapped) permanent.tap();
            applyEnterUntappedEffects(gameData, controllerId, permanent);
            if (permanent.getChosenTappedEntryState() != null) {
                if (permanent.getChosenTappedEntryState()) permanent.tap();
                else permanent.enterUntapped();
            } else if (enteredTappedBeforeUntappedReplacement && !permanent.isTapped()) {
                interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(
                        controllerId, null, null, new com.github.laxika.magicalvibes.model.ChoiceContext.TappedEntryStateChoice(request),
                        ChoiceOption.plain(List.of("Tapped", "Untapped")), tappedEntryPrompt(gameData, permanent)));
                return;
            }
            if (!permanent.isFaceDown() && permanent.getCard().hasType(CardType.BATTLE)
                    && permanent.getCard().getDefense() != null
                    && permanent.getProtectorPlayerId() == null
                    && permanent.getCard().getSubtypes().contains(CardSubtype.SIEGE)) {
                permanent.setProtectorPlayerId(gameQueryService.getOpponentId(gameData, controllerId));
            }
            EntryCounters entryCounters = new EntryCounters();
            applyEnterWithCounters(gameData, controllerId, permanent, xValue, kicked,
                    repeatedAdditionalCosts, request.convokeCreatureCount(), request.enterWithCounters(),
                    request.sourceStackEntry(), entryCounters);
            if (Boolean.TRUE.equals(request.unleashChoice())) {
                entryCounters.add(CounterType.PLUS_ONE_PLUS_ONE, 1);
            }
            if (request.riotCounters() != null) {
                entryCounters.add(CounterType.PLUS_ONE_PLUS_ONE, request.riotCounters());
            }
            if (request.riotHaste()) {
                grantOnEntry(gameData, controllerId, permanent, new GrantKeywordEffect(Keyword.HASTE, Subjects.target()));
            }
            applySpellEntryCounters(gameData, permanent, request.sourceStackEntry(), entryCounters);
            applySpellGrantedSubtypes(gameData, controllerId, permanent);
            applySpellCastCharacteristics(gameData, permanent, request.sourceStackEntry());
            applyEntryReplacementEffects(gameData, controllerId, permanent, xValue, kicked, repeatedAdditionalCosts);
            applyEnterWithKeywords(gameData, controllerId, permanent, xValue, kicked, repeatedAdditionalCosts);
            applyControlledPermanentEntryCharacteristics(gameData, controllerId, permanent);
            if (discardReplacement != null) {
                entryCounters.add(discardReplacement.counterType(), discardReplacement.counterCount());
            }
            applyGraveyardEnterWithAdditionalCounters(gameData, controllerId, permanent, simultaneouslyEntered,
                    entryCounters);
            applyControlledPermanentEntryReplacements(gameData, controllerId, permanent, entryCounters);
            applyControlledCreaturesEnterWithAdditionalCounters(gameData, controllerId, permanent, simultaneouslyEntered,
                    entryCounters);
            applyAdditionalEnterCountersThisTurn(gameData, controllerId, permanent, entryCounters);
            applyNextEnchantmentCreatureEntryCounters(gameData, controllerId, permanent, simultaneouslyEntered,
                    entryCounters);
            applyControlledCreaturesEnterWithSourcePowerCounters(gameData, controllerId, permanent, entryCounters);
            applyInstructedAndIntrinsicEntryCounters(controllerId, permanent, entryCounters);
            putEntryCounters(gameData, controllerId, permanent, entryCounters);
            if (!permanent.isFaceDown() && !gameData.losesAllAbilitiesByEffect(permanent.getId())) {
                becomeDayAsEntersEffectHandler.applyIfPresent(gameData, permanent);
            }
            if (noteControllerLifeTotalEffectHandler != null && !permanent.isFaceDown()) {
                noteControllerLifeTotalEffectHandler.applyIfPresent(gameData, controllerId, permanent);
            }
            if (landEquilibriumSupport != null) {
                landEquilibriumPlan = landEquilibriumSupport.findPlan(gameData, controllerId, permanent);
            }
        } finally {
            restoreHiddenBattlefields(gameData, hidden);
        }
        if (beginEntryCounterReplacementOrder(gameData, request, controllerId, countersBeforeEntry,
                conditionalRevealEffect, conditionalRevealWithCountersEffect)) {
            return;
        }
        completePlacement(gameData, request, controllerId, countersBeforeEntry, landEquilibriumPlan,
                conditionalRevealEffect, conditionalRevealWithCountersEffect);
    }

    /**
     * Puts the prepared {@code request} permanent onto the battlefield once every replacement that
     * modifies how it enters has been applied, then runs its entry bookkeeping and triggers.
     * {@code countersBeforeEntry} are the counters it had before its entry replacements applied.
     */
    private void completePlacement(GameData gameData, BattlefieldEntryRequest request, UUID controllerId,
                                   Map<CounterType, Integer> countersBeforeEntry,
                                   LandEquilibriumSupport.ReplacementPlan landEquilibriumPlan,
                                   RevealSubtypeOrEntersTappedEffect conditionalRevealEffect,
                                   RevealSubtypeOrEntersWithCountersEffect conditionalRevealWithCountersEffect) {
        UUID puttingPlayerId = request.controllerId();
        Permanent permanent = request.permanent();
        List<Permanent> simultaneouslyEntered = request.simultaneouslyEntered();
        int counterCountBeforeEntry = countersBeforeEntry.values().stream().mapToInt(Integer::intValue).sum();
        int plusOnePlusOneCountersBeforeEntry = countersBeforeEntry.getOrDefault(CounterType.PLUS_ONE_PLUS_ONE, 0);
        int counterCountAfterEntry = permanent.getCounters().values().stream().mapToInt(Integer::intValue).sum();
        int plusOnePlusOneCountersAfterEntry = permanent.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE);
        // What other players put on it as it entered (a paid tribute) is theirs to report; the rest is its controller's.
        Map<UUID, Map<CounterType, Integer>> putByOtherPlayers = permanent.takeEntryCountersPlacedByOtherPlayers();
        Map<CounterType, Integer> putByOthers = new EnumMap<>(CounterType.class);
        putByOtherPlayers.values().forEach(counters -> counters.forEach((counterType, count) ->
                putByOthers.merge(counterType, count, Integer::sum)));
        int countersPutByOthers = putByOthers.values().stream().mapToInt(Integer::intValue).sum();
        int plusOnePlusOneCountersPutByOthers = putByOthers.getOrDefault(CounterType.PLUS_ONE_PLUS_ONE, 0);
        boolean enteringCreature = gameQueryService.isCreature(gameData, permanent);
        // A permanent that enters with counters has them put on it (CR 122.6), by its controller unless they were
        // another player's (CR 122.6a).
        if (counterCountAfterEntry - counterCountBeforeEntry > countersPutByOthers) {
            permanentCounterSupport.recordCountersPut(gameData, permanent, controllerId, null, controllerId,
                    enteringCreature);
        }
        int ownPlusOnePlusOneCounters = plusOnePlusOneCountersAfterEntry - plusOnePlusOneCountersBeforeEntry
                - plusOnePlusOneCountersPutByOthers;
        if (ownPlusOnePlusOneCounters > 0 || (plusOnePlusOneCountersPutByOthers == 0
                && plusOnePlusOneCountersBeforeEntry > 0 && plusOnePlusOneCountersAfterEntry > 0)) {
            permanentCounterSupport.recordCountersPut(gameData, permanent, controllerId,
                    CounterType.PLUS_ONE_PLUS_ONE, controllerId, enteringCreature);
            permanentCounterSupport.recordPlusOnePlusOneCounterPlacedOnControlledPermanent(
                    gameData, permanent, controllerId, Math.max(1, ownPlusOnePlusOneCounters));
        }
        putByOtherPlayers.forEach((placingPlayerId, counters) -> {
            permanentCounterSupport.recordCountersPut(gameData, permanent, controllerId, null, placingPlayerId,
                    enteringCreature);
            int plusOnePlusOneCounters = counters.getOrDefault(CounterType.PLUS_ONE_PLUS_ONE, 0);
            if (plusOnePlusOneCounters > 0) {
                permanentCounterSupport.recordCountersPut(gameData, permanent, controllerId,
                        CounterType.PLUS_ONE_PLUS_ONE, placingPlayerId, enteringCreature);
                permanentCounterSupport.recordPlusOnePlusOneCounterPlacedOnControlledPermanent(
                        gameData, permanent, controllerId, plusOnePlusOneCounters, placingPlayerId);
            }
        });
        // CR 613.7d: an object receives its timestamp as it enters a zone.
        permanent.setTimestamp(gameData.nextTimestamp());
        // The counters it was readied with and lost again before it entered (an enter-as-copy resetting them) were
        // never removed from a permanent.
        permanent.drainUnreportedRemovedCounters();
        // CR 400.7: the entering permanent is a new object, so it forgets mana noted by its previous object.
        gameData.notedMana.remove(permanent.getCard().getId());
        gameData.playerBattlefields.get(controllerId).add(permanent);
        // Its characteristics as it entered, which the turn history keeps ("a creature entered this turn").
        Card enteredCharacteristics = permanent.getCard().createRuntimeCopy();
        java.util.Set<CardType> entryTypes = gameQueryService.getEffectiveCardTypes(gameData, permanent);
        enteredCharacteristics.setType(entryTypes.stream().findFirst().orElse(null));
        enteredCharacteristics.setAdditionalTypes(entryTypes.stream()
                .filter(type -> type != enteredCharacteristics.getType())
                .collect(java.util.stream.Collectors.toSet()));
        enteredCharacteristics.setSubtypes(java.util.Arrays.stream(CardSubtype.values())
                .filter(subtype -> gameQueryService.hasEffectiveSubtype(gameData, permanent, subtype))
                .toList());
        enteredCharacteristics.setKeywords(java.util.Arrays.stream(Keyword.values())
                .filter(keyword -> gameQueryService.hasKeyword(gameData, permanent, keyword))
                .collect(java.util.stream.Collectors.toCollection(() -> EnumSet.noneOf(Keyword.class))));
        enteredCharacteristics.freeze();
        boolean token = permanent.getCard().isToken();
        // A copy of a permanent spell becomes a token but is never "created" (CR 608.3f).
        boolean copiedPermanentSpellToken = token && request.sourceStackEntry() != null
                && request.sourceStackEntry().isCopy();
        // The player who creates a token is its owner (CR 111.2), as is the player who put a copied spell on the stack.
        UUID enteringOwnerId = token ? puttingPlayerId : gameData.ownerOf(permanent.getOriginalCard());
        ZoneChangeCause previousCause = copiedPermanentSpellToken
                ? gameData.rulesEvents.setCause(permanent.getId(), ZoneChangeCause.OTHER) : null;
        gameData.rulesEvents.entered(permanent, enteringOwnerId, controllerId, enteredCharacteristics);
        if (copiedPermanentSpellToken) {
            gameData.rulesEvents.restoreCause(permanent.getId(), previousCause);
        }
        if (creaturePositioningSupport != null) {
            creaturePositioningSupport.applyChosenPosition(gameData, controllerId, permanent);
        }
        applyEnterWithAttachedTokens(gameData, controllerId, permanent);
        if (permanent.getCard().getOwnEntryEffects().stream()
                .anyMatch(effect -> effect instanceof ExileTopCardsToSourceEffect exile
                        && exile.toGraveyardOnControlLoss())) {
            gameData.exiledCardsToGraveyardOnControlLossWatch.put(permanent.getId(),
                    new ExiledCardsControlLossWatch(controllerId, permanent.getCard()));
        }
        permanentCounterSupport.fireLoyaltyCountersPutOnPlaneswalkerTriggers(
                gameData, permanent, controllerId, permanent.getCounterCount(CounterType.LOYALTY));
        for (Map.Entry<CounterType, Integer> counter : new EnumMap<>(permanent.getCounters()).entrySet()) {
            int previousCount = countersBeforeEntry.getOrDefault(counter.getKey(), 0);
            int placed = counter.getValue() - previousCount;
            if (placed > 0) {
                permanentCounterSupport.notifySelfCountersPlaced(
                        gameData, null, permanent, counter.getKey(), previousCount, placed);
            }
        }
        gameData.updateShields(TargetSpellDamagePreventionShield.class, shield ->
                shield.sourcePermanentId() == null
                        && permanent.getCard().getId().equals(shield.spellCardId())
                        ? new TargetSpellDamagePreventionShield(null, shield.lifeGainPlayerId(),
                                permanent.getId(), shield.requiredColors())
                        : shield);
        UUID spellCardId = permanent.getCard().getId();
        for (FloatingContinuousEffect fe : gameData.shieldEffects(PlayerSourceDamagePrevention.class)) {
            PlayerSourceDamagePrevention prevention = (PlayerSourceDamagePrevention) fe.effect();
            if (prevention.sourceIds().contains(spellCardId)) {
                gameData.reduceShield(fe, prevention.alsoNaming(permanent.getId()));
            }
        }
        if (permanent.getCard().isAura() && permanent.getAttachedTo() != null) {
            gameData.rulesEvents.occur(new AttachmentEvent.AuraAttached(permanent, permanent.getAttachedTo()));
        }
        if (ascendEffectHandler != null) {
            ascendEffectHandler.checkPermanentAscend(gameData, controllerId);
        }
        if (storiedEffectHandler != null) {
            storiedEffectHandler.checkPermanentStoried(gameData, controllerId);
        }
        int countersPlacedOnEntry = counterCountAfterEntry - counterCountBeforeEntry - countersPutByOthers;
        if (countersPlacedOnEntry > 0) {
            int loreCountersPlacedOnEntry = permanent.getCounterCount(CounterType.LORE)
                    - countersBeforeEntry.getOrDefault(CounterType.LORE, 0)
                    - putByOthers.getOrDefault(CounterType.LORE, 0);
            for (int i = 0; i < loreCountersPlacedOnEntry; i++) {
                gameData.rulesEvents.occur(CounterChangeEvent.of(CounterChangeEvent.Kind.YOU_PUT_LORE_COUNTER,
                        permanent, controllerId, CounterType.LORE, 1));
            }
            gameData.rulesEvents.occur(CounterChangeEvent.ofPlayer(CounterChangeEvent.Kind.YOU_PUT_COUNTERS,
                    controllerId, countersPlacedOnEntry));
            for (Map.Entry<CounterType, Integer> counter : permanent.getCounters().entrySet()) {
                int added = counter.getValue() - countersBeforeEntry.getOrDefault(counter.getKey(), 0)
                        - putByOthers.getOrDefault(counter.getKey(), 0);
                if (added > 0) {
                    permanentCounterSupport.fireYouPutCountersOnAnotherCreatureTriggers(
                            gameData, permanent, counter.getKey(), added, controllerId);
                }
            }
        }
        putByOtherPlayers.forEach((placingPlayerId, counters) -> {
            gameData.rulesEvents.occur(CounterChangeEvent.ofPlayer(CounterChangeEvent.Kind.YOU_PUT_COUNTERS,
                    placingPlayerId, counters.values().stream().mapToInt(Integer::intValue).sum()));
            counters.forEach((counterType, count) -> permanentCounterSupport
                    .fireYouPutCountersOnAnotherCreatureTriggers(gameData, permanent, counterType, count,
                            placingPlayerId));
        });
        int ownPlusOneCountersOnEntry = permanent.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)
                - countersBeforeEntry.getOrDefault(CounterType.PLUS_ONE_PLUS_ONE, 0)
                - plusOnePlusOneCountersPutByOthers;
        if (ownPlusOneCountersOnEntry > 0 || (plusOnePlusOneCountersPutByOthers == 0
                && permanent.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE) > 0)) {
            permanentCounterSupport.firePlusOnePlusOneCounterTriggers(
                    gameData, permanent, controllerId, simultaneouslyEntered, Math.max(1, ownPlusOneCountersOnEntry));
        }
        putByOtherPlayers.forEach((placingPlayerId, counters) -> {
            int plusOnePlusOneCounters = counters.getOrDefault(CounterType.PLUS_ONE_PLUS_ONE, 0);
            if (plusOnePlusOneCounters > 0) {
                permanentCounterSupport.firePlusOnePlusOneCounterTriggers(
                        gameData, permanent, placingPlayerId, simultaneouslyEntered, plusOnePlusOneCounters);
            }
        });
        // "Whenever a -1/-1 counter is put on a creature" (Flourishing Defenses) also sees a creature
        // that enters with -1/-1 counters (e.g. Leech Bonder, or persist) — CR ruling.
        permanentCounterSupport.fireMinusOneMinusOneCounterPutOnCreatureTriggers(
                gameData, permanent, permanent.getCounterCount(CounterType.MINUS_ONE_MINUS_ONE));
        for (Map.Entry<CounterType, Integer> counter : permanent.getCounters().entrySet()) {
            if (counter.getKey() == CounterType.PLUS_ONE_PLUS_ONE
                    || counter.getKey() == CounterType.MINUS_ONE_MINUS_ONE) {
                continue;
            }
            int added = counter.getValue() - countersBeforeEntry.getOrDefault(counter.getKey(), 0)
                    - putByOthers.getOrDefault(counter.getKey(), 0);
            if (counter.getKey() == CounterType.TIME && added > 0) {
                gameData.rulesEvents.occur(CounterChangeEvent.of(CounterChangeEvent.Kind.YOU_PUT_TIME_COUNTERS,
                        permanent, controllerId, CounterType.TIME, added));
            }
            permanentCounterSupport.fireCounterPutOnControlledCreatureTriggers(
                        gameData, permanent, added, controllerId);
        }
        putByOtherPlayers.forEach((placingPlayerId, counters) -> counters.forEach((counterType, count) -> {
            if (counterType != CounterType.PLUS_ONE_PLUS_ONE && counterType != CounterType.MINUS_ONE_MINUS_ONE) {
                permanentCounterSupport.fireCounterPutOnControlledCreatureTriggers(
                        gameData, permanent, count, placingPlayerId);
            }
        }));
        for (Map.Entry<CounterType, Integer> counter : permanent.getCounters().entrySet()) {
            int ownCounters = counter.getValue() - putByOthers.getOrDefault(counter.getKey(), 0);
            if (ownCounters > 0) {
                permanentCounterSupport.fireOpponentPutsCountersOnControlledCreatureTriggers(
                        gameData, permanent, counter.getKey(), ownCounters, controllerId);
            }
        }
        permanent.setEnteredBattlefieldTurnNumber(gameData.turnNumber);
        for (UUID playerId : gameData.playerIds) {
            Set<UUID> enteredSinceTurnEnded = gameData.permanentsEnteredSincePlayerLastTurnEnded
                    .computeIfAbsent(playerId, k -> ConcurrentHashMap.newKeySet());
            enteredSinceTurnEnded.add(enteredCharacteristics.getId());
            enteredSinceTurnEnded.add(permanent.getCard().getId());
            enteredSinceTurnEnded.add(permanent.getOriginalCard().getId());
        }
        gameData.recordNontokenPermanentPutOntoBattlefield(puttingPlayerId, permanent.getCard());
        // Delayed "sacrifice this token at the beginning of the next end step" (Choreographed Sparks).
        if (permanent.getCard().isSacrificeAtEndStep()
                || gameData.spellsSacrificedAtEndStepOnEntry.remove(permanent.getCard().getId())) {
            // A non-token card cast this way (Strago and Relm) gains "At the beginning of the end step,
            // sacrifice this creature", which keeps triggering at each end step until it is sacrificed.
            if (permanent.getCard().isToken()) {
                DelayedPermanentActions.scheduleOwn(gameData, controllerId, permanent,
                        new DelayedPermanentAction(permanent.getId(), DelayedPermanentActionKind.SACRIFICE_AT_END_STEP),
                        ActivePlayer.ANY);
            } else {
                gameData.grantAbilityToPermanent(FaceDownVisibility.ref(gameData, permanent).renderPublic(),
                        permanent.getId(), controllerId,
                        new TriggeredAbility(Triggers.endStep(ActivePlayer.ANY), new SacrificeSelfEffect()),
                        permanent.getId(), Duration.PERMANENT);
            }
        }
        // CR 702.152a — a spell cast for a blitz cost creates the delayed "sacrifice at the beginning of the next
        // end step" trigger as it resolves, independent of any ETB trigger.
        if (permanent.isBlitzCostPaid()) {
            DelayedPermanentActions.scheduleOwn(gameData, controllerId, permanent,
                    new DelayedPermanentAction(permanent.getId(), DelayedPermanentActionKind.SACRIFICE_AT_END_STEP),
                    ActivePlayer.ANY);
        }
        // A resolving permanent spell's cast context, here so an entry resumed after a pre-entry choice gets it too.
        if (request.sourceStackEntry() != null && resolvedPermanentSpellEntrySupport != null) {
            resolvedPermanentSpellEntrySupport.applyCastContext(gameData, controllerId, permanent,
                    request.sourceStackEntry());
        }
        // "As this enters, you may reveal a [subtype] card from your hand; if you don't, it enters
        // tapped." Must run after the permanent is on the battlefield so we can reference/tap it.
        applyRevealSubtypeOrEntersTapped(gameData, controllerId, permanent, conditionalRevealEffect);
        applyRevealSubtypeOrEntersWithCounters(gameData, controllerId, permanent,
                conditionalRevealWithCountersEffect);
        applyMayPayLifeOrEntersTapped(gameData, controllerId, permanent);
        if (landEquilibriumSupport != null) {
            landEquilibriumSupport.applyPlan(gameData, controllerId, permanent,
                    landEquilibriumPlan, request.landPlayZone());
        }
    }

    /**
     * CR 616.1: when replacement effects whose order changes the result modified the counters the
     * permanent enters with, its controller orders them before it enters. Those counters were
     * already placed in battlefield order; each answer corrects its placement, and the entry then
     * completes. A permanent entering simultaneously with others keeps the battlefield order.
     */
    private boolean beginEntryCounterReplacementOrder(GameData gameData, BattlefieldEntryRequest request,
                                                      UUID controllerId, Map<CounterType, Integer> countersBeforeEntry,
                                                      RevealSubtypeOrEntersTappedEffect revealEffect,
                                                      RevealSubtypeOrEntersWithCountersEffect revealWithCountersEffect) {
        Permanent permanent = request.permanent();
        List<ChoiceContext.EntryCounterPlacement> placements =
                List.copyOf(permanent.getPendingEntryCounterPlacements());
        permanent.getPendingEntryCounterPlacements().clear();
        if (placements.isEmpty() || !request.simultaneouslyEntered().isEmpty()) {
            return false;
        }
        var first = placements.getFirst();
        beginEntryCounterChoice(gameData, new ChoiceContext.EntryCounterReplacementOrder(request, controllerId,
                countersBeforeEntry, revealEffect, revealWithCountersEffect, placements, first.count(),
                first.replacements()));
        return true;
    }

    /**
     * "Choose whether {permanent} enters tapped or untapped.", naming a face-down permanent only to who may look at it
     * (CR 708.6).
     */
    private static GameText tappedEntryPrompt(GameData gameData, Permanent permanent) {
        return GameText.builder().text("Choose whether ").ref(FaceDownVisibility.ref(gameData, permanent))
                .text(" enters tapped or untapped.").build();
    }

    private void beginEntryCounterChoice(GameData gameData, ChoiceContext.EntryCounterReplacementOrder order) {
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(
                order.controllerId(), null, null, order,
                order.remaining().stream().map(ChoiceContext.CounterReplacement::option).toList(),
                GameText.builder().text("Choose the counter replacement effect to apply next to the counters ")
                        .ref(FaceDownVisibility.ref(gameData, order.request().permanent()))
                        .text(" enters with.").build()));
    }

    /**
     * Applies the chosen replacement to the entering permanent's first unordered counter placement.
     * Returns {@code true} once every placement is ordered and the permanent is on the battlefield;
     * otherwise the next choice has begun.
     */
    public boolean resolveEntryCounterReplacementOrder(GameData gameData,
                                                       ChoiceContext.EntryCounterReplacementOrder order,
                                                       String key) {
        var placement = order.placements().getFirst();
        CounterType type = placement.type();
        var remaining = new ArrayList<>(order.remaining());
        var selected = remaining.stream().filter(replacement -> replacement.key().equals(key)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Invalid counter replacement effect"));
        remaining.remove(selected);
        int count = gameQueryService.applyCounterReplacement(gameData, type, order.count(), selected);
        if (count > 0 && gameQueryService.counterReplacementOrderMatters(gameData, type, count, remaining)) {
            beginEntryCounterChoice(gameData, new ChoiceContext.EntryCounterReplacementOrder(order.request(),
                    order.controllerId(), order.countersBeforeEntry(), order.revealEffect(),
                    order.revealWithCountersEffect(), order.placements(), count, remaining));
            return false;
        }
        for (var replacement : remaining) {
            count = gameQueryService.applyCounterReplacement(gameData, type, count, replacement);
        }
        Permanent permanent = order.request().permanent();
        int placed = gameQueryService.limitCounters(gameData, permanent, order.controllerId(), type, count);
        permanent.setCounterCount(type,
                Math.max(0, permanent.getCounterCount(type) + placed - placement.placedCount()));
        if (placement.placingPlayerId() != null && !placement.placingPlayerId().equals(order.controllerId())) {
            permanent.recordEntryCountersPlacedBy(placement.placingPlayerId(), type, placed - placement.placedCount());
        }
        log.info("Game {} - {} enters with {} {} counter(s) after its controller ordered the replacements",
                gameData.id, permanent.getCard().getName(), placed, type);
        var later = order.placements().subList(1, order.placements().size());
        if (!later.isEmpty()) {
            beginEntryCounterChoice(gameData, new ChoiceContext.EntryCounterReplacementOrder(order.request(),
                    order.controllerId(), order.countersBeforeEntry(), order.revealEffect(),
                    order.revealWithCountersEffect(), later, later.getFirst().count(),
                    later.getFirst().replacements()));
            return false;
        }
        completePlacement(gameData, order.request(), order.controllerId(), order.countersBeforeEntry(),
                landEquilibriumSupport == null ? null
                        : landEquilibriumSupport.findPlan(gameData, order.controllerId(), permanent),
                order.revealEffect(), order.revealWithCountersEffect());
        return true;
    }

    /** Determines native entry choices while the batch's physical cards remain in their old zones. */
    public boolean prepareNativeBatchChoices(GameData gameData, BattlefieldEntryRequest request) {
        if (loseLifeAsEntersHandler != null && loseLifeAsEntersHandler.askBeforeEntering(gameData, request)) return true;
        if (beginAmplifyChoice(gameData, request) || beginUnleashChoice(gameData, request)
                || beginRiotChoices(gameData, request)) return true;
        UUID controllerId = resolveEnteringController(gameData, request.controllerId(), request.permanent());
        if (!applyRequiredGraveyardExileReplacement(gameData, controllerId, request.permanent(), request.xValue())
                || !applyEntryCostReplacement(gameData, controllerId, request.permanent())) return true;
        request.permanent().setEntryCostResolved(true);
        if (request.permanent().getChosenTappedEntryState() != null) return beginNativeSacrificeChoices(gameData, request);
        Permanent preview = new Permanent(request.permanent());
        preview.enterUntapped();
        applyEnterTappedEffects(gameData, controllerId, preview, request.enterTappedTypes());
        applySelfEnterTapped(gameData, controllerId, preview);
        applyConditionalEnterTapped(gameData, controllerId, preview, request.xValue());
        applyStaticEnterTappedEffects(gameData, controllerId, preview);
        applyFloatedEnterTappedEffects(gameData, controllerId, preview);
        boolean entersTapped = preview.isTapped();
        if (request.permanent().isTapped()) preview.tap();
        applyEnterUntappedEffects(gameData, controllerId, preview);
        if (entersTapped && !preview.isTapped()) {
            interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(controllerId, null, null,
                    new com.github.laxika.magicalvibes.model.ChoiceContext.TappedEntryStateChoice(request),
                    ChoiceOption.plain(List.of("Tapped", "Untapped")), tappedEntryPrompt(gameData, request.permanent())));
            return true;
        }
        return beginNativeSacrificeChoices(gameData, request);
    }

    private boolean beginNativeSacrificeChoices(GameData gameData, BattlefieldEntryRequest request) {
        if (asEntersDiscardSupport.begin(gameData, request)) {
            return true;
        }
        if (beginPreEntryChoices(gameData, request)) {
            return true;
        }
        return creaturePositioningSupport != null && creaturePositioningSupport.beginEntryChoice(gameData, request);
    }

    private void applyRandomNumberChoiceOnEnter(Permanent permanent) {
        if (permanent.isFaceDown()) return;

        NumberChoiceEffect numberChoice = permanent.getCard().getStaticEffects().stream()
                .filter(NumberChoiceEffect.class::isInstance)
                .map(NumberChoiceEffect.class::cast)
                .findFirst()
                .orElse(null);
        if (numberChoice != null && numberChoice.chooseRandomly()) {
            permanent.setChosenNumber(ThreadLocalRandom.current().nextInt(
                    numberChoice.minNumber(), numberChoice.maxNumber() + 1));
        }
    }

    private boolean beginAmplifyChoice(GameData gameData, BattlefieldEntryRequest request) {
        Permanent permanent = request.permanent();
        if (permanent.isFaceDown() || gameData.losesAllAbilitiesByEffect(permanent.getId())
                || permanent.getAmplifyRevealedCards() != null) return false;
        AmplifyEffect amplify = permanent.getCard().getStaticEffects().stream()
                .filter(AmplifyEffect.class::isInstance).map(AmplifyEffect.class::cast)
                .findFirst().orElse(null);
        if (amplify == null) return false;
        List<UUID> validIds = gameQueryService.withEnteringPermanent(gameData, request.controllerId(), permanent,
                () -> gameData.playerHands.getOrDefault(request.controllerId(), List.of()).stream()
                        .filter(card -> !card.getId().equals(permanent.getCard().getId()))
                        .filter(card -> predicateEvaluationService.matchesCardPredicate(
                                card, amplify.filter(), permanent.getCard().getId(), gameData,
                                request.controllerId(), null, null, null, permanent))
                        .map(Card::getId).toList());
        if (validIds.isEmpty()) {
            permanent.setAmplifyRevealedCards(0);
            return false;
        }
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.RevealAnyNumberOfCardsFromHandChoice(
                request.controllerId(), validIds, GameText.of(FaceDownVisibility.ref(gameData, permanent)), null,
                request));
        return true;
    }

    private void applyMysticReflectionReplacement(GameData gameData, Permanent permanent,
                                                   List<Permanent> simultaneouslyEntered) {
        if (simultaneouslyEntered.isEmpty()) {
            gameData.activeMysticReflectionsForEntryBatch.clear();
        }
        if (!permanent.getCard().hasType(CardType.CREATURE)
                && !permanent.getCard().hasType(CardType.PLANESWALKER)) {
            return;
        }
        if (gameData.activeMysticReflectionsForEntryBatch.isEmpty()) {
            List<FloatingContinuousEffect> pending = pendingMysticReflectionEffects(gameData);
            pending.forEach(floating -> {
                gameData.activeMysticReflectionsForEntryBatch.add(
                        ((RegisterMysticReflectionEffect) floating.effect()).reflection());
                gameData.endFloatingEffect(floating);
            });
        }
        List<PendingMysticReflection> reflections = List.copyOf(gameData.activeMysticReflectionsForEntryBatch);
        UUID lastApplied = permanent.getChosenEnterAsCopySourceId();
        if (lastApplied != null && reflections.stream()
                .anyMatch(reflection -> lastApplied.equals(reflection.targetPermanentId()))) {
            // The entering permanent's controller chose which replacement applies last (CR 616.1);
            // it overwrites the copiable values every earlier one set.
            reflections = reflections.stream()
                    .filter(reflection -> lastApplied.equals(reflection.targetPermanentId()))
                    .toList();
        }
        for (PendingMysticReflection reflection : reflections) {
            boolean wasToken = permanent.getCard().isToken();
            Permanent liveTarget = gameQueryService.findPermanentById(gameData, reflection.targetPermanentId());
            Card copiedValues = mysticReflectionCopiedValues(liveTarget, reflection);
            Card reflected = permanent.getCard().createRuntimeCopyWithFace(copiedValues);
            // The tokens are still tokens; only their copiable characteristics become the chosen creature's.
            reflected.setToken(wasToken);
            permanent.setCard(reflected);
        }
        if (!reflections.isEmpty() && !permanent.getCard().hasType(CardType.PLANESWALKER)) {
            // A planeswalker spell's loyalty counters belong to a planeswalker; the copy is not one, so it enters
            // without them (its instructed starting loyalty is dropped as its entry counters are put) and, as a
            // creature, is summoning sick.
            permanent.setCounterCount(CounterType.LOYALTY, 0);
            permanent.setSummoningSick(true);
        }
    }

    /**
     * The Mystic Reflection replacement effects (CR 614.1c) no entry has applied yet, oldest first: each is a floating
     * effect that ends as an entry event applies it (and at cleanup).
     */
    private List<FloatingContinuousEffect> pendingMysticReflectionEffects(GameData gameData) {
        return gameData.floatingEffectsOfTypes(RegisterMysticReflectionEffect.class);
    }

    private Card mysticReflectionCopiedValues(Permanent liveTarget, PendingMysticReflection reflection) {
        if (liveTarget != null) {
            return liveTarget.getCard();
        }
        return reflection.targetPermanent() != null
                ? reflection.targetPermanent().getCard() : reflection.lastKnownTargetCard();
    }

    /**
     * CR 616.1: when several Mystic Reflection replacements would apply to the same entering creature or
     * planeswalker, its controller chooses which one applies last. Asked before any of them is consumed,
     * and only when the replacements would copy differently named permanents.
     */
    private boolean beginMysticReflectionOrderChoice(GameData gameData, BattlefieldEntryRequest request) {
        Permanent entering = request.permanent();
        if (entering.getChosenEnterAsCopySourceId() != null || interactionHandlerRegistry == null
                || (!entering.getCard().hasType(CardType.CREATURE)
                && !entering.getCard().hasType(CardType.PLANESWALKER))) {
            return false;
        }
        List<PendingMysticReflection> reflections =
                request.simultaneouslyEntered().isEmpty() || gameData.activeMysticReflectionsForEntryBatch.isEmpty()
                        ? pendingMysticReflectionEffects(gameData).stream()
                        .map(floating -> ((RegisterMysticReflectionEffect) floating.effect()).reflection()).toList()
                        : gameData.activeMysticReflectionsForEntryBatch;
        Map<String, UUID> targetIdByCopiedName = new java.util.LinkedHashMap<>();
        for (PendingMysticReflection reflection : reflections) {
            Card copied = mysticReflectionCopiedValues(
                    gameQueryService.findPermanentById(gameData, reflection.targetPermanentId()), reflection);
            targetIdByCopiedName.putIfAbsent(copied.getName(), reflection.targetPermanentId());
        }
        if (targetIdByCopiedName.size() < 2) {
            return false;
        }
        UUID controllerId = resolveEnteringController(gameData, request.controllerId(), entering);
        // Answered by the copied creature's id; the copy is of the values the reflection recorded, read by name.
        List<ChoiceOption> options = new ArrayList<>();
        targetIdByCopiedName.forEach((name, targetId) ->
                options.add(new ChoiceOption(targetId.toString(), GameText.plain(name))));
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(controllerId, null, null,
                new com.github.laxika.magicalvibes.model.ChoiceContext.EnterAsCopyOrderChoice(
                        request.withControllerId(controllerId), List.copyOf(targetIdByCopiedName.values())),
                options, GameText.builder().text("Choose the creature ").ref(FaceDownVisibility.ref(gameData, entering))
                        .text(" enters as a copy of (the replacement effect applied last).").build()));
        return true;
    }

    /** Obtains the unleash replacement choice before entry costs or battlefield triggers run. */
    private boolean beginUnleashChoice(GameData gameData, BattlefieldEntryRequest request) {
        Permanent permanent = request.permanent();
        UUID controllerId = request.controllerId();
        if (request.unleashChoice() != null || permanent.isFaceDown()) {
            return false;
        }
        boolean unleash = permanent.getCard().getStaticEffects().stream()
                .anyMatch(e -> e instanceof UnleashEffect)
                || gameQueryService.getGrantedEffects(gameData, permanent, controllerId).stream()
                .anyMatch(e -> e instanceof UnleashEffect);
        if (!unleash || gameQueryService.hasLostPrintedAbilitiesAsEntering(gameData, controllerId, permanent)
                || gameQueryService.cantHaveCountersForController(gameData, permanent, controllerId)) {
            return false;
        }
        gameData.pendingMayAbilities.add(new PendingMayAbility(
                permanent.getCard(),
                controllerId,
                List.of(new UnleashEffect(request)),
                GameText.builder()
                        .ref(FaceDownVisibility.ref(gameData, permanent))
                        .text(" — Unleash: have it enter with a +1/+1 counter?"
                                + " (It can't block as long as it has one.)")
                        .build(),
                null,
                null,
                permanent.getId()));
        playerInputService.processNextMayAbility(gameData);
        return true;
    }

    private boolean beginRiotChoices(GameData gameData, BattlefieldEntryRequest request) {
        if (request.riotCounters() != null) return false;
        Permanent permanent = request.permanent();
        UUID controllerId = request.controllerId();
        List<Permanent> simultaneouslyEntered = request.simultaneouslyEntered();
        boolean grantedRiot = gameData.spellsGrantedRiotOnEntry.remove(permanent.getCard().getId());
        boolean creature = permanent.getCard().hasType(CardType.CREATURE);
        int ownRiot = creature && !permanent.isFaceDown()
                && !gameQueryService.hasLostPrintedAbilitiesAsEntering(gameData, controllerId, permanent)
                ? (int) permanent.getCard().getStaticEffects().stream()
                .filter(RiotEffect.class::isInstance).count() : 0;
        int filteredBattlefieldRiot = creature
                ? (int) gameQueryService.activeStaticEffects(gameData, controllerId, GrantKeywordEffect.class).stream()
                .filter(active -> !active.source().getId().equals(permanent.getId()))
                .filter(active -> simultaneouslyEntered.stream()
                        .noneMatch(batchMember -> batchMember.getId().equals(active.source().getId())))
                .filter(active -> {
                    GrantKeywordEffect grant = active.effect();
                    return grant.keywords().contains(Keyword.RIOT)
                            && grant.subject() instanceof PermanentSubject.ControlledBy
                            && gameQueryService.staticSubjectNames(gameData, active.source(), controllerId,
                            controllerId, permanent, grant.subject(),
                            SubjectResolutionService.StaticReads.knownCreature());
                })
                .map(GameQueryService.ActiveStaticEffect::effect)
                .filter(grant -> (grant.filter() == null
                        || predicateEvaluationService.matchesPermanentPredicate(
                                gameData, permanent, grant.filter()))).count() : 0;
        int choices = ownRiot + (grantedRiot ? 1 : 0) + filteredBattlefieldRiot;
        if (choices == 0) {
            return false;
        }
        gameData.pendingMayAbilities.add(new PendingMayAbility(
                permanent.getCard(),
                controllerId,
                List.of(new RiotEffect(request, choices, 0, false)),
                GameText.builder()
                        .ref(FaceDownVisibility.ref(gameData, permanent))
                        .text(" — Riot: have it enter with a +1/+1 counter?" + " (Otherwise it gains haste.)")
                        .build(),
                null,
                null,
                permanent.getId()));
        playerInputService.processNextMayAbility(gameData);
        return true;
    }

    /**
     * CR 614.12: how a permanent enters is determined against "continuous effects that
     * <em>already exist</em> and would apply to the permanent". Permanents entering in the same
     * simultaneous batch are not yet on the battlefield when that determination happens, so their
     * static and replacement abilities must not apply — a Bramblewood Paragon entering alongside a
     * Warrior does not give that Warrior a +1/+1 counter.
     *
     * <p>The engine places a batch one permanent at a time, so by the time the second member enters
     * the first is physically on the battlefield. This hides every batch-mate from all battlefields
     * for the duration of the replacement-effect window, which makes them invisible to every
     * source scan and every condition evaluated in that window at once, rather than requiring each
     * applier to filter them individually. Batch-mates may sit on different players' battlefields
     * (Warp World has every player entering permanents at the same time), so this searches all of
     * them.
     *
     * <p>Returns per-player snapshots for {@link #restoreHiddenBattlefields}; empty when the batch
     * is empty, which is the case for every single-permanent entry.
     *
     * @see #restoreHiddenBattlefields
     */
    private Map<UUID, List<Permanent>> hideSimultaneouslyEntered(GameData gameData, List<Permanent> simultaneouslyEntered) {
        if (simultaneouslyEntered.isEmpty()) return Map.of();

        Map<UUID, List<Permanent>> snapshots = new HashMap<>();
        gameData.playerBattlefields.forEach((playerId, battlefield) -> {
            List<Permanent> snapshot = List.copyOf(battlefield);
            if (battlefield.removeAll(simultaneouslyEntered)) {
                snapshots.put(playerId, snapshot);
            }
        });
        return snapshots;
    }

    /**
     * Puts the batch-mates hidden by {@link #hideSimultaneouslyEntered} back. Restores each
     * affected battlefield from its snapshot rather than re-adding the removed permanents, because
     * re-adding would append them at the end and reorder the battlefield; order is the CR 613.7
     * equal-timestamp tiebreak, the order triggers reach the stack, and the index the wire protocol
     * addresses permanents by.
     */
    private void restoreHiddenBattlefields(GameData gameData, Map<UUID, List<Permanent>> snapshots) {
        snapshots.forEach((playerId, snapshot) -> {
            List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
            battlefield.clear();
            battlefield.addAll(snapshot);
        });
    }

    /**
     * Gather Specimens control-changing replacement effect (CR 614.1): "If a creature would enter the
     * battlefield under an opponent's control this turn, it enters under your control instead." Returns
     * the effective controller for the entering permanent — the gatherer when a creature would enter
     * under one of their opponents' control, otherwise the intended controller unchanged. Idempotent:
     * once a permanent is already assigned to the gatherer, they are not their own opponent.
     */
    public UUID resolveEnteringController(GameData gameData, UUID controllerId, Permanent permanent) {
        if (opponentEntryControlHandler != null) {
            controllerId = opponentEntryControlHandler.resolveEnteringController(gameData, controllerId, permanent);
        }
        if (permanent.getCard().isToken()) {
            return gameQueryService.resolveTokenCreationController(
                    gameData, controllerId, permanent.getCard().hasType(CardType.CREATURE));
        }
        if (!permanent.getCard().hasType(CardType.CREATURE)) {
            return controllerId;
        }
        return gameQueryService.resolveGatherSpecimensController(gameData, controllerId);
    }

    /**
     * Applies creature-entry exile replacements, including Hallowed Moonlight's turn-scoped
     * replacement and a permanent's own uncast-or-unpaid replacement. Returns {@code true} when the
     * entering permanent was replaced and must not be placed, in which case it never enters and no
     * enters-the-battlefield trigger fires.
     *
     * <p>An entering token is exiled too, but a token outside the battlefield ceases to exist
     * (CR 111.7), so it is simply dropped rather than added to the exile zone. Mistcaller's narrower
     * "nontoken creature" wording is tracked separately and leaves entering tokens alone.
     */
    private boolean applyExileUncastEnteringCreature(GameData gameData, UUID controllerId, Permanent permanent,
                                                      List<Permanent> simultaneouslyEntered) {
        Card card = permanent.getCard();
        if (!exileUncastEnteringCreatureApplies(gameData, controllerId, permanent, simultaneouslyEntered)) {
            return false;
        }
        if (!card.isToken()) {
            Card physicalCard = permanent.getOriginalCard();
            UUID ownerId = physicalCard.getOwnerId() != null ? physicalCard.getOwnerId() : controllerId;
            gameData.addToExile(ownerId, physicalCard);
        }
        gameLogService.append(gameData, GameLog.cardThen(card, " is exiled instead of entering the battlefield."));
        log.info("Game {} - {} exiled instead of entering due to an entry replacement", gameData.id, card.getName());
        return true;
    }

    /**
     * Whether a creature-entry exile replacement (Containment Priest, Hallowed Moonlight, a permanent's own
     * uncast-or-unpaid replacement) would exile the entering permanent instead of letting it enter.
     */
    private boolean exileUncastEnteringCreatureApplies(GameData gameData, UUID controllerId, Permanent permanent,
                                                       List<Permanent> simultaneouslyEntered) {
        Card card = permanent.getCard();
        Map<UUID, List<Permanent>> hidden = hideSimultaneouslyEntered(gameData, simultaneouslyEntered);
        try {
            if (!isCreatureAsEntering(gameData, controllerId, permanent)) return false;
            boolean selfReplacementApplies = UncastEnteringCreatureExileSupport.hasSelfEntryReplacement(permanent)
                    && !hasLostAbilitiesAsEntering(gameData, controllerId, permanent)
                    && enterAsCopyCandidates(gameData, controllerId, permanent).isEmpty();
            return selfReplacementApplies
                    || (!permanent.isCast() && (uncastEnteringCreatureExiledThisTurn(gameData, card)
                    || UncastEnteringCreatureExileSupport.hasActiveStaticReplacement(gameData, card, gameQueryService)));
        } finally {
            restoreHiddenBattlefields(gameData, hidden);
        }
    }

    /**
     * Asks the entering permanent's pre-entry sacrifice, counter-removal and exile choices (CR 614.12a), unless a
     * creature-entry exile replacement will exile it instead: its controller orders the replacements (CR 616.1e) and
     * the engine applies the exile first, so the entry and every choice that modifies it never happen.
     */
    private boolean beginPreEntryChoices(GameData gameData, BattlefieldEntryRequest request) {
        UUID controllerId = resolveEnteringController(gameData, request.controllerId(), request.permanent());
        if (exileUncastEnteringCreatureApplies(gameData, controllerId, request.permanent(),
                request.simultaneouslyEntered())) {
            return false;
        }
        return preEntryChoiceSupport.begin(gameData, request);
    }

    /** Whether continuous effects (e.g. Humility) would strip the entering permanent of its abilities as it enters. */
    private boolean hasLostAbilitiesAsEntering(GameData gameData, UUID controllerId, Permanent permanent) {
        List<Permanent> battlefield = gameData.playerBattlefields.get(controllerId);
        List<Permanent> preview = new ArrayList<>(battlefield);
        preview.add(permanent);
        Object previousBoardCache = gameData.layeredBoardCache;
        gameData.playerBattlefields.put(controllerId, preview);
        try {
            return gameQueryService.withFreshQueryScope(gameData,
                    () -> gameQueryService.hasLostAllAbilities(gameData, permanent));
        } finally {
            gameData.playerBattlefields.put(controllerId, battlefield);
            gameData.layeredBoardCache = previousBoardCache;
        }
    }

    /** Evaluates the creature's characteristics in isolation as though it were on the battlefield. */
    private boolean isCreatureAsEntering(GameData gameData, UUID controllerId, Permanent permanent) {
        List<Permanent> battlefield = gameData.playerBattlefields.get(controllerId);
        List<Permanent> preview = new ArrayList<>(battlefield);
        preview.add(permanent);
        Object previousBoardCache = gameData.layeredBoardCache;
        gameData.playerBattlefields.put(controllerId, preview);
        try {
            return gameQueryService.withFreshQueryScope(gameData,
                    () -> gameQueryService.isCreature(gameData, permanent, controllerId));
        } finally {
            gameData.playerBattlefields.put(controllerId, battlefield);
            gameData.layeredBoardCache = previousBoardCache;
        }
    }

    /**
     * Whether a resolved Hallowed Moonlight or Mistcaller still makes this card, entering without having been cast,
     * be exiled instead (CR 614.1): the nontoken variant leaves tokens alone.
     */
    private static boolean uncastEnteringCreatureExiledThisTurn(GameData gameData, Card card) {
        return gameData.floatingEffectsOfTypes(ExileUncastEnteringCreaturesEffect.class).stream()
                .anyMatch(fe -> !((ExileUncastEnteringCreaturesEffect) fe.effect()).nontokenOnly() || !card.isToken());
    }

    /** Don't Blink replacement effect: creatures entering from exile are shuffled into their owners' libraries instead. */
    private boolean applyShuffleCreatureEnteringFromExile(GameData gameData, UUID controllerId, Permanent permanent,
                                                           StackEntry sourceStackEntry) {
        if (gameData.floatingEffectsOfTypes(ShuffleCreaturesEnteringFromExileEffect.class).isEmpty()
                || !isCreatureAsEntering(gameData, controllerId, permanent)) {
            return false;
        }
        boolean enteredFromExile = permanent.isEnteredFromExile()
                || permanent.getEnteredFromZone() == Zone.EXILE
                || (permanent.isCast() && permanent.getCastFromZone() == Zone.EXILE);
        if (!enteredFromExile) {
            return false;
        }

        Card card = permanent.getCard();
        if (!card.isToken()) {
            Card physicalCard = permanent.getOriginalCard();
            UUID ownerId = sourceStackEntry != null && sourceStackEntry.getOwnerId() != null
                    ? sourceStackEntry.getOwnerId()
                    : physicalCard.getOwnerId() != null ? physicalCard.getOwnerId() : controllerId;
            gameData.removeFromExile(physicalCard.getId());
            List<Card> library = gameData.playerDecks.get(ownerId);
            if (library != null && library.stream().noneMatch(existing -> existing.getId().equals(physicalCard.getId()))) {
                library.add(physicalCard);
                if (gameData.exileEntryShuffleBatchOwners != null) {
                    gameData.exileEntryShuffleBatchOwners.add(ownerId);
                } else {
                    LibraryShuffleHelper.shuffleLibrary(gameData, ownerId);
                }
            }
            if (sourceStackEntry != null) {
                sourceStackEntry.setSpellDispositionHandled(true);
            }
        }
        gameLogService.append(gameData, GameLog.cardThen(card,
                " is shuffled into its owner's library instead of entering the battlefield."));
        log.info("Game {} - {} shuffled into its owner's library instead of entering", gameData.id, card.getName());
        return true;
    }

    /**
     * A card coming straight from exile that a {@code CardsCantEnterBattlefieldFromZonesEffect} bars from entering
     * from exile (Bad Wolf Bay's "cards can't enter from exile this turn") stays in exile. A path that put the card
     * aside before placing it gets it back in exile; a token is not a card, and a spell cast from exile enters from
     * the stack.
     */
    private boolean keepCardThatCantEnterFromExile(GameData gameData, UUID controllerId, Permanent permanent) {
        Card physicalCard = permanent.getOriginalCard() != null ? permanent.getOriginalCard() : permanent.getCard();
        boolean fromExile = permanent.isEnteredFromExile() || permanent.getEnteredFromZone() == Zone.EXILE;
        if (physicalCard.isToken() || !fromExile || permanent.isCast()
                || !gameQueryService.isCardBlockedFromEnteringFromZone(gameData, physicalCard, Zone.EXILE)) {
            return false;
        }
        if (gameData.findExiledCard(physicalCard.getId()) == null) {
            UUID ownerId = physicalCard.getOwnerId() != null ? physicalCard.getOwnerId() : controllerId;
            gameData.addToExile(ownerId, physicalCard);
        }
        gameLogService.append(gameData, GameLog.cardThen(physicalCard,
                " can't enter the battlefield from exile; it stays in exile."));
        log.info("Game {} - {} can't enter the battlefield from exile", gameData.id, physicalCard.getName());
        return true;
    }

    /**
     * CR 400.7a: a text change made to a spell (e.g. Glamerdye targeting a permanent spell) carries
     * onto the permanent that spell resolves into. The replacements were recorded keyed by the
     * spell's card id; the entering permanent shares that card id, so each becomes a layer-3 floating
     * effect on it (CR 613.1c) with the timestamp the change was made with (CR 613.7), lasting until end
     * of turn or, with no stated duration, for the rest of the game (CR 611.2a).
     */
    private void carrySpellTextReplacements(GameData gameData, Permanent permanent, UUID controllerId) {
        List<TextReplacement> replacements = gameData.spellTextReplacements.remove(permanent.getCard().getId());
        if (replacements == null) {
            return;
        }
        for (TextReplacement replacement : replacements) {
            gameData.putFloatingEffect(FloatingContinuousEffect.onPermanent(null, null, controllerId,
                    new TextChangeEffect(replacement.fromWord(), replacement.toWord()), permanent.getId(),
                    replacement.untilEndOfTurn() ? Duration.UNTIL_END_OF_TURN : Duration.PERMANENT)
                    .withTimestamp(replacement.timestamp()));
        }
    }

    /**
     * CR 400.7a: a color set on a permanent spell (e.g. Purelace targeting a creature spell "becomes
     * white", or Ersatz Gnomes' "becomes colorless") carries onto the permanent that spell resolves
     * into. The override was recorded keyed by the spell's card id — an empty set meaning colorless;
     * the entering permanent shares that card id, so seed its colors and float an indefinite layer-5
     * color setter (as {@code BecomeColorsEffectHandler} does for a permanent).
     */
    private void carrySpellColorOverride(GameData gameData, UUID controllerId, Permanent permanent) {
        UUID cardId = permanent.getCard().getId();
        Set<CardColor> colors = gameData.spellColorOverrides.remove(cardId);
        Set<CardColor> temporaryColors = gameData.spellColorUntilEndOfTurn(cardId).orElse(null);
        gameData.endSpellColorUntilEndOfTurn(cardId);
        if (colors == null && temporaryColors == null) {
            return;
        }
        if (colors != null) {
            gameData.addFloatingEffect(new FloatingContinuousEffect(UUID.randomUUID(),
                    FaceDownVisibility.ref(gameData, permanent).renderPublic(), null, controllerId,
                    new BecomeColorsEffect(colors), permanent.getId(), null, null, Duration.PERMANENT, 0));
        }
        if (temporaryColors != null) {
            gameData.addFloatingEffect(new FloatingContinuousEffect(UUID.randomUUID(),
                    FaceDownVisibility.ref(gameData, permanent).renderPublic(), null, controllerId,
                    new BecomeColorsEffect(temporaryColors), permanent.getId(), null, null,
                    Duration.UNTIL_END_OF_TURN, 0));
        }
    }

    /**
     * Lorwyn dual-land replacement effect (e.g. Ancient Amphitheater): if the controller can't
     * reveal a card of the required subtype, the permanent enters tapped; otherwise the controller
     * is prompted with a "you may reveal" choice (declining taps the permanent). The prompt reuses
     * the pending-may-ability pipeline; the answer is handled in
     * {@code MayAbilityHandlerService.handleMayAbilityChosen}.
     */
    private RevealSubtypeOrEntersTappedEffect findActiveConditionalRevealEffect(
            GameData gameData, UUID controllerId, Permanent permanent) {
        if (permanent.isFaceDown() || gameData.losesAllAbilitiesByEffect(permanent.getId())) {
            return null;
        }
        ConditionContext ctx = ConditionContext.forPermanent(permanent, controllerId);
        return permanent.getCard().getStaticEffects().stream()
                .filter(e -> e instanceof ConditionalReplacementEffect conditional
                        && conditional.upgradedEffect() instanceof RevealSubtypeOrEntersTappedEffect
                        && conditionEvaluationService.isMet(gameData, conditional.condition(), ctx))
                .map(e -> (ConditionalReplacementEffect) e)
                .map(conditional -> (RevealSubtypeOrEntersTappedEffect) conditional.upgradedEffect())
                .findFirst().orElse(null);
    }

    private void applyRevealSubtypeOrEntersTapped(GameData gameData, UUID controllerId, Permanent permanent,
                                                  RevealSubtypeOrEntersTappedEffect activeConditionalEffect) {
        if (permanent.isFaceDown() || gameData.losesAllAbilitiesByEffect(permanent.getId())) {
            return;
        }
        RevealSubtypeOrEntersTappedEffect effect = null;
        for (CardEffect staticEffect : permanent.getCard().getStaticEffects()) {
            if (staticEffect instanceof RevealSubtypeOrEntersTappedEffect revealEffect) {
                effect = revealEffect;
                break;
            }
            if (staticEffect instanceof ConditionalReplacementEffect conditional
                    && conditional.upgradedEffect() instanceof RevealSubtypeOrEntersTappedEffect revealEffect
                    && revealEffect == activeConditionalEffect) {
                    effect = revealEffect;
                    break;
            }
        }
        if (effect == null) {
            return;
        }
        RevealSubtypeOrEntersTappedEffect activeEffect = effect;
        String subtypeDescription = activeEffect.subtypes().stream()
                .map(CardSubtype::getDisplayName)
                .collect(Collectors.joining(" or "));
        if (!canRevealSubtypeOnEntry(gameData, controllerId, activeEffect)) {
            log.info("Game {} - {} enters tapped (no {} card to reveal)",
                    gameData.id, permanent.getCard().getName(), subtypeDescription);
            return;
        }
        gameData.pendingMayAbilities.add(new PendingMayAbility(
                permanent.getCard(),
                controllerId,
                List.of(activeEffect),
                GameText.builder()
                        .ref(FaceDownVisibility.ref(gameData, permanent))
                        .text(" — Reveal a " + subtypeDescription
                                + " card from your hand? (If you don't, it enters tapped.)")
                        .build(),
                null,
                null,
                permanent.getId()));
        playerInputService.processNextMayAbility(gameData);
    }

    private RevealSubtypeOrEntersTappedEffect findDirectRevealSubtypeOrEntersTappedEffect(GameData gameData,
                                                                                         Permanent permanent) {
        if (permanent.isFaceDown() || gameData.losesAllAbilitiesByEffect(permanent.getId())) {
            return null;
        }
        return permanent.getCard().getStaticEffects().stream()
                .filter(RevealSubtypeOrEntersTappedEffect.class::isInstance)
                .map(RevealSubtypeOrEntersTappedEffect.class::cast)
                .findFirst().orElse(null);
    }

    private boolean entersUntappedWithoutReveal(GameData gameData, UUID controllerId, Permanent permanent,
                                                RevealSubtypeOrEntersTappedEffect effect) {
        return effect.entersUntappedIf() != null
                && conditionEvaluationService.isMet(gameData, effect.entersUntappedIf(),
                ConditionContext.forPermanent(permanent, controllerId));
    }

    private boolean canRevealSubtypeOnEntry(GameData gameData, UUID controllerId,
                                            RevealSubtypeOrEntersTappedEffect effect) {
        List<Card> hand = gameData.playerHands.get(controllerId);
        return hand != null && hand.stream()
                .anyMatch(card -> effect.subtypes().stream().anyMatch(subtype ->
                        gameQueryService.cardHasSubtype(card, subtype, gameData, controllerId)));
    }

    private RevealSubtypeOrEntersWithCountersEffect findActiveConditionalRevealWithCountersEffect(
            GameData gameData, UUID controllerId, Permanent permanent) {
        if (permanent.isFaceDown()) {
            return null;
        }
        ConditionContext ctx = ConditionContext.forPermanent(permanent, controllerId);
        return permanent.getCard().getStaticEffects().stream()
                .filter(e -> e instanceof ConditionalReplacementEffect conditional
                        && conditional.upgradedEffect() instanceof RevealSubtypeOrEntersWithCountersEffect
                        && conditionEvaluationService.isMet(gameData, conditional.condition(), ctx))
                .map(ConditionalReplacementEffect.class::cast)
                .map(conditional -> (RevealSubtypeOrEntersWithCountersEffect) conditional.upgradedEffect())
                .findFirst().orElse(null);
    }

    private void applyRevealSubtypeOrEntersWithCounters(
            GameData gameData, UUID controllerId, Permanent permanent,
            RevealSubtypeOrEntersWithCountersEffect activeConditionalEffect) {
        if (permanent.isFaceDown()) {
            return;
        }
        RevealSubtypeOrEntersWithCountersEffect effect = null;
        for (CardEffect staticEffect : permanent.getCard().getStaticEffects()) {
            if (staticEffect instanceof RevealSubtypeOrEntersWithCountersEffect revealEffect) {
                effect = revealEffect;
                break;
            }
            if (staticEffect instanceof ConditionalReplacementEffect conditional
                    && conditional.upgradedEffect() instanceof RevealSubtypeOrEntersWithCountersEffect revealEffect
                    && revealEffect == activeConditionalEffect) {
                effect = revealEffect;
                break;
            }
        }
        if (effect == null) {
            return;
        }
        RevealSubtypeOrEntersWithCountersEffect activeEffect = effect;
        List<Card> hand = gameData.playerHands.get(controllerId);
        boolean canReveal = hand != null && hand.stream()
                .anyMatch(card -> card.getSubtypes().stream().anyMatch(activeEffect.subtypes()::contains));
        if (!canReveal) {
            return;
        }
        String subtypeDescription = activeEffect.subtypes().stream()
                .map(CardSubtype::getDisplayName)
                .collect(Collectors.joining(" or "));
        String counterDescription = activeEffect.counterType() == CounterType.PLUS_ONE_PLUS_ONE
                ? "+1/+1" : activeEffect.counterType().name().toLowerCase().replace('_', ' ');
        gameData.pendingMayAbilities.add(new PendingMayAbility(
                permanent.getCard(),
                controllerId,
                List.of(activeEffect),
                GameText.builder()
                        .ref(FaceDownVisibility.ref(gameData, permanent))
                        .text(" — Reveal a " + subtypeDescription
                                + " card from your hand? (If you do, it enters with a " + counterDescription
                                + " counter.)")
                        .build(),
                null,
                null,
                permanent.getId()));
        playerInputService.processNextMayAbility(gameData);
    }

    private void applyMayPayLifeOrEntersTapped(GameData gameData, UUID controllerId, Permanent permanent) {
        if (permanent.isFaceDown() || gameData.losesAllAbilitiesByEffect(permanent.getId())) {
            return;
        }
        MayPayLifeOrEntersTappedEffect effect = permanent.getCard().getStaticEffects().stream()
                .filter(e -> e instanceof MayPayLifeOrEntersTappedEffect)
                .map(MayPayLifeOrEntersTappedEffect.class::cast)
                .findFirst().orElse(null);
        if (effect == null) {
            return;
        }

        boolean canPay = gameQueryService.canPlayerLoseLife(gameData, controllerId)
                && gameData.getLife(controllerId) >= effect.lifeCost();
        if (!canPay) {
            permanent.tap();
            log.info("Game {} - {} enters tapped (controller cannot pay {} life)", gameData.id,
                    permanent.getCard().getName(), effect.lifeCost());
            return;
        }

        gameData.pendingMayAbilities.add(new PendingMayAbility(
                permanent.getCard(),
                controllerId,
                List.of(effect),
                GameText.builder()
                        .ref(FaceDownVisibility.ref(gameData, permanent))
                        .text(" — Pay " + effect.lifeCost() + " life? (If you don't, it enters tapped.)")
                        .build(),
                null,
                null,
                permanent.getId()));
        playerInputService.processNextMayAbility(gameData);
    }

    /**
     * CR 614.1c — "Creatures you control enter as a copy of this creature."
     * If the entering permanent is a creature and the controller has a permanent with
     * {@link CreaturesEnterAsCopyOfSourceEffect}, the entering creature becomes a copy
     * of that source permanent. This is mandatory (not a "may" ability).
     *
     * <p>With {@code copyEnchantedCreature} the copied permanent is the creature the source Aura is
     * attached to instead (Infinite Reflection); an unattached source does nothing. {@code nontokenOnly}
     * skips entering tokens, while {@code tokenOnly} skips nontoken creatures.
     */
    private void applyCreaturesEnterAsCopyReplacementEffect(GameData gameData, UUID controllerId, Permanent entering) {
        List<EnterAsCopyCandidate> candidates = enterAsCopyCandidates(gameData, controllerId, entering);
        if (candidates.isEmpty()) {
            return;
        }
        // With several effects the controller orders them (CR 616.1) and the last one applied wins,
        // so the chosen source is the one whose copy the creature ends up as.
        EnterAsCopyCandidate applied = candidates.stream()
                .filter(candidate -> candidate.source().getId().equals(entering.getChosenEnterAsCopySourceId()))
                .findFirst().orElse(candidates.getFirst());
        permanentCopierService.applyCloneCopy(entering, applied.copied(), null, null);
        // Reset any counters that were pre-set by the original card's "enters with"
        // replacement effects — the creature now enters as Essence, which has no such
        // effects, so those counters should not apply.
        entering.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 0);
        entering.setCounterCount(CounterType.CHARGE, 0);
        entering.setCounterCount(CounterType.WISH, 0);
    }

    private record EnterAsCopyCandidate(Permanent source, Permanent copied) {}

    private List<EnterAsCopyCandidate> enterAsCopyCandidates(GameData gameData, UUID controllerId,
                                                             Permanent entering) {
        List<EnterAsCopyCandidate> candidates = new ArrayList<>();
        if (!entering.getCard().hasType(CardType.CREATURE)) {
            return candidates;
        }
        List<Permanent> battlefield = gameData.playerBattlefields.get(controllerId);
        if (battlefield == null) return candidates;

        for (Permanent source : battlefield) {
            CreaturesEnterAsCopyOfSourceEffect effect = source.getCard().getStaticEffects().stream()
                    .filter(e -> e instanceof CreaturesEnterAsCopyOfSourceEffect)
                    .map(e -> (CreaturesEnterAsCopyOfSourceEffect) e)
                    .findFirst().orElse(null);
            if (effect == null
                    || !gameQueryService.hasActiveStaticEffect(gameData, source, CreaturesEnterAsCopyOfSourceEffect.class)) {
                continue;
            }
            if (effect.nontokenOnly() && entering.getCard().isToken()) {
                continue;
            }
            if (effect.tokenOnly() && !entering.getCard().isToken()) {
                continue;
            }
            Permanent copied = source;
            if (effect.copyEnchantedCreature()) {
                copied = source.getAttachedTo() == null ? null
                        : gameQueryService.findPermanentById(gameData, source.getAttachedTo());
                if (copied == null || copied.getId().equals(entering.getId())) {
                    continue;
                }
            }
            candidates.add(new EnterAsCopyCandidate(source, copied));
        }
        return candidates;
    }

    /**
     * CR 616.1 — when several "enters as a copy" effects apply and they would produce different
     * copies, the entering creature's controller chooses the order; the last effect applied decides
     * what it becomes, so the prompt asks which copy that is.
     */
    private boolean beginEnterAsCopyOrderChoice(GameData gameData, BattlefieldEntryRequest request) {
        Permanent entering = request.permanent();
        if (entering.getChosenEnterAsCopySourceId() != null || interactionHandlerRegistry == null) {
            return false;
        }
        UUID controllerId = resolveEnteringController(gameData, request.controllerId(), entering);
        Map<String, UUID> sourceIdByCopiedName = new java.util.LinkedHashMap<>();
        Map<UUID, Permanent> copiedBySourceId = new java.util.HashMap<>();
        for (EnterAsCopyCandidate candidate : enterAsCopyCandidates(gameData, controllerId, entering)) {
            if (sourceIdByCopiedName.putIfAbsent(candidate.copied().getCard().getName(),
                    candidate.source().getId()) == null) {
                copiedBySourceId.put(candidate.source().getId(), candidate.copied());
            }
        }
        if (sourceIdByCopiedName.size() < 2) {
            return false;
        }
        // Answered by the copy effect's source id; each option names the creature it copies, a face-down one only to
        // who may look at it (CR 708.6).
        List<ChoiceOption> options = sourceIdByCopiedName.values().stream()
                .map(sourceId -> new ChoiceOption(sourceId.toString(),
                        GameText.of(FaceDownVisibility.ref(gameData, copiedBySourceId.get(sourceId)))))
                .toList();
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(controllerId, null, null,
                new com.github.laxika.magicalvibes.model.ChoiceContext.EnterAsCopyOrderChoice(
                        request.withControllerId(controllerId), List.copyOf(sourceIdByCopiedName.values())),
                options, GameText.builder().text("Choose the creature ").ref(FaceDownVisibility.ref(gameData, entering))
                        .text(" enters as a copy of (the copy effect applied last).").build()));
        return true;
    }

    /**
     * An indefinite grant made as the permanent enters ("it enters with haste", "it's a black Zombie in addition to
     * its other colors and types", CR 614.1c): a continuous effect on the permanent with its own timestamp
     * (CR 613.7b) that applies in the layered pass.
     */
    private void grantOnEntry(GameData gameData, UUID controllerId, Permanent permanent, CardEffect effect) {
        gameData.addEffectOnPermanent(FaceDownVisibility.ref(gameData, permanent).renderPublic(), permanent.getId(),
                controllerId, effect,
                permanent.getId(), Duration.PERMANENT);
    }

    /**
     * The card types that enter tapped because of static abilities on the battlefield now. A caller entering
     * several permanents in one event takes this once, before the first enters, so a member of the batch doesn't
     * make a later member enter tapped.
     */
    public Set<CardType> snapshotEnterTappedTypes(GameData gameData) {
        Set<CardType> enterTappedTypes = EnumSet.noneOf(CardType.class);

        for (GameQueryService.ActiveStaticEffect<CardEffect> active
                : gameQueryService.activeStaticEffects(gameData, CardEffect.class)) {
            CardEffect effect = active.effect();
            EnterPermanentsOfTypesTappedEffect enterTapped;
            if (effect instanceof EnterPermanentsOfTypesTappedEffect direct) {
                enterTapped = direct;
            } else if (effect instanceof ConditionalReplacementEffect conditional
                    && conditional.upgradedEffect() instanceof EnterPermanentsOfTypesTappedEffect conditionalEffect
                    && conditionEvaluationService.isMet(gameData, conditional.condition(),
                    ConditionContext.forStaticEffect(active.source(), active.controllerId()))) {
                enterTapped = conditionalEffect;
            } else {
                continue;
            }
            if (!enterTapped.everyPlayersByTypeAlone()) {
                continue;
            }
            enterTappedTypes.addAll(enterTapped.cardTypes());
        }
        if (gameData.planechase != null) {
            gameData.planechase.faceUp.forEach(planar -> planar.getCard().getStaticEffects().stream()
                    .filter(EnterPermanentsOfTypesTappedEffect.class::isInstance)
                    .map(EnterPermanentsOfTypesTappedEffect.class::cast)
                    .filter(EnterPermanentsOfTypesTappedEffect::everyPlayersByTypeAlone)
                    .forEach(enterTapped -> enterTappedTypes.addAll(enterTapped.cardTypes())));
        }
        return enterTappedTypes;
    }

    private void applyEnterTappedEffects(GameData gameData, UUID controllerId, Permanent enteringPermanent,
                                         Set<CardType> enterTappedTypes) {
        if (enterTappedTypes == null || enterTappedTypes.isEmpty()) {
            return;
        }
        if (entersWithAnyType(gameData, controllerId, enteringPermanent, enterTappedTypes)) {
            enteringPermanent.tap();
        }
    }

    /**
     * Whether the entering permanent has one of {@code types} as it would exist on the battlefield, the continuous
     * effects that would apply to it counted (CR 614.12): a noncreature artifact under March of the Machines is a
     * creature.
     */
    private boolean entersWithAnyType(GameData gameData, UUID controllerId, Permanent enteringPermanent,
                                      Set<CardType> types) {
        return types.stream().anyMatch(type ->
                gameQueryService.entersWithCardType(gameData, controllerId, enteringPermanent, type));
    }

    /**
     * "[Permanents] enter untapped" (CR 614.1c): an active {@link ControlledPermanentsEnterUntappedEffect}, printed or
     * the upgrade of a {@link ConditionalReplacementEffect} whose condition holds (Archelos, Lagoon Mystic), whose
     * players name the entering permanent's controller and whose filter matches the entering permanent. Entering
     * untapped changes how the permanent enters; it never becomes untapped, so a stun counter it enters with stays on
     * it (CR 122.1d replaces only becoming untapped).
     */
    private void applyEnterUntappedEffects(GameData gameData, UUID enteringControllerId, Permanent enteringPermanent) {
        for (GameQueryService.ActiveStaticEffect<CardEffect> active
                : gameQueryService.activeStaticEffects(gameData, CardEffect.class)) {
            CardEffect effect = active.effect();
            ControlledPermanentsEnterUntappedEffect enterUntapped = null;
            if (effect instanceof ControlledPermanentsEnterUntappedEffect direct) {
                enterUntapped = direct;
            } else if (effect instanceof ConditionalReplacementEffect conditional
                    && conditional.upgradedEffect() instanceof ControlledPermanentsEnterUntappedEffect conditionalEffect
                    && conditionEvaluationService.isMet(gameData, conditional.condition(),
                    ConditionContext.forStaticEffect(active.source(), active.controllerId()))) {
                enterUntapped = conditionalEffect;
            }
            if (enterUntapped != null
                    && SubjectResolutionService.namesPlayer(gameData, active.source(), active.controllerId(),
                    enteringControllerId, enterUntapped.players())
                    && entersMatching(gameData, enteringControllerId, enteringPermanent, enterUntapped.filter(),
                    FilterContext.of(gameData))) {
                enteringPermanent.enterUntapped();
                return;
            }
        }
    }

    /**
     * The static "[permanents] enter tapped" replacements that a batch can't take once before it enters (a filter, a
     * cast-only one, or one for some players only): each applies when its players name the entering permanent's
     * controller, judged against its source and the source's controller, and the permanent matches, a filter being
     * judged with that source.
     */
    private void applyStaticEnterTappedEffects(GameData gameData, UUID enteringControllerId, Permanent enteringPermanent) {
        for (GameQueryService.ActiveStaticEffect<EnterPermanentsOfTypesTappedEffect> active
                : gameQueryService.activeStaticEffects(gameData, EnterPermanentsOfTypesTappedEffect.class)) {
            EnterPermanentsOfTypesTappedEffect enterTapped = active.effect();
            if (!enterTapped.everyPlayersByTypeAlone()
                    && SubjectResolutionService.namesPlayer(gameData, active.source(), active.controllerId(),
                    enteringControllerId, enterTapped.players())
                    && matchesEnterTappedEffect(gameData, enteringControllerId, enteringPermanent, enterTapped,
                    FilterContext.of(gameData).withSourcePermanentSnapshot(active.source())
                            .withSourcePermanentId(active.source().getId())
                            .withSourceCardId(active.source().getCard().getId())
                            .withSourceControllerId(active.controllerId()))) {
                enteringPermanent.tap();
            }
        }
    }

    /**
     * "[Permanents] enter tapped this turn" floated on the entering permanent's controller (Due Respect, Nahiri's
     * Lithoforming): a rule change, so it covers permanents that enter after it began (CR 611.2c).
     */
    private void applyFloatedEnterTappedEffects(GameData gameData, UUID enteringControllerId, Permanent enteringPermanent) {
        for (FloatingContinuousEffect floating : gameData.floatingEffectsOnPlayer(enteringControllerId,
                EnterPermanentsOfTypesTappedEffect.class)) {
            if (matchesEnterTappedEffect(gameData, enteringControllerId, enteringPermanent,
                    (EnterPermanentsOfTypesTappedEffect) floating.effect(), FilterContext.of(gameData))) {
                enteringPermanent.tap();
                return;
            }
        }
    }

    private boolean matchesEnterTappedEffect(GameData gameData, UUID enteringControllerId, Permanent enteringPermanent,
                                             EnterPermanentsOfTypesTappedEffect enterTapped, FilterContext filterContext) {
        if (enterTapped.castOnly() && enteringPermanent.getCastFromZone() == null) {
            return false;
        }
        if (enterTapped.filter() != null) {
            return entersMatching(gameData, enteringControllerId, enteringPermanent, enterTapped.filter(),
                    filterContext);
        }
        if (enteringPermanent.isFaceDown()) {
            // A face-down permanent is a 2/2 creature with no other types (CR 708.2).
            return enterTapped.cardTypes().contains(CardType.CREATURE);
        }
        return entersWithAnyType(gameData, enteringControllerId, enteringPermanent, enterTapped.cardTypes());
    }

    /**
     * Whether the entering permanent matches {@code filter} as it would exist on the battlefield under
     * {@code controllerId}, the continuous effects that would apply to it counted (CR 614.12): a creature entering
     * under Xenograft's controller with Phyrexian chosen is Phyrexian. One already on the battlefield is read as it is.
     */
    private boolean entersMatching(GameData gameData, UUID controllerId, Permanent enteringPermanent,
                                   PermanentPredicate filter, FilterContext filterContext) {
        if (controllerId == null || gameQueryService.findPermanentById(gameData, enteringPermanent.getId()) != null) {
            return predicateEvaluationService.matchesPermanentPredicate(enteringPermanent, filter, filterContext);
        }
        return gameQueryService.withEnteringPermanent(gameData, controllerId, enteringPermanent,
                () -> predicateEvaluationService.matchesPermanentPredicate(enteringPermanent, filter, filterContext));
    }

    private boolean losesNonManaAbilitiesAsLandEnters(GameData gameData, UUID controllerId, Permanent permanent) {
        if (!permanent.getCard().hasType(CardType.LAND)) {
            return false;
        }
        return gameQueryService.hasLostPrintedAbilitiesAsEntering(gameData, controllerId, permanent);
    }

    /**
     * "If this permanent would enter, sacrifice a [permanent] instead. If you do, put it onto the
     * battlefield. If you don't, put it into its owner's graveyard." (Balduvian Trading Post.)
     *
     * <p>Returns {@code false} when the permanent must not be placed right now — either it went to
     * the graveyard (no legal sacrifice available) or the controller is being prompted to choose
     * one, in which case entry resumes in {@link #completeSacrificePermanentToEnter} or
     * {@link #completeSacrificePermanentsToEnter}.
     */
    private boolean applyEntryCostReplacement(GameData gameData, UUID controllerId, Permanent permanent) {
        if (permanent.isFaceDown() || gameData.losesAllAbilitiesByEffect(permanent.getId()) || losesNonManaAbilitiesAsLandEnters(gameData, controllerId, permanent)) {
            return true;
        }
        if (permanent.isEntryCostPaid()) {
            return true;
        }
        if (permanent.isEntryCostResolved()) {
            return true;
        }
        EntryCostReplacementEffect effect = permanent.getCard().getStaticEffects().stream()
                .filter(EntryCostReplacementEffect.class::isInstance)
                .map(EntryCostReplacementEffect.class::cast)
                .findFirst().orElse(null);
        if (effect == null) {
            return true;
        }
        if (effect.kind() == EntryCostReplacementEffect.Kind.DISCARD_CARD) {
            return applyDiscardCardToEnter(gameData, controllerId, permanent, effect);
        }
        if (effect.kind() == EntryCostReplacementEffect.Kind.LAND_CASUALTY) {
            return applyLandCasualtyToEnter(gameData, controllerId, permanent, effect);
        }

        List<UUID> sacrificeable = gameData.playerBattlefields.getOrDefault(controllerId, List.of()).stream()
                .filter(p -> predicateEvaluationService.matchesPermanentPredicate(gameData, p, effect.permanentFilter()))
                .filter(p -> !gameQueryService.cantBeChosenToSacrifice(gameData, p))
                .map(Permanent::getId)
                .toList();
        if (sacrificeable.size() < effect.count()) {
            putEnteringPermanentIntoGraveyard(gameData, controllerId, permanent, effect);
            return false;
        }
        if (effect.count() > 1) {
            playerInputService.beginMultiPermanentChoice(gameData, controllerId,
                    new ArrayList<>(sacrificeable), effect.count(),
                    new MultiPermanentChoiceContext.SacrificePermanentsToEnter(
                            controllerId, permanent, effect.count()),
                    GameText.builder().ref(FaceDownVisibility.ref(gameData, permanent))
                            .text(" — Sacrifice " + effect.description() + " to have ")
                            .ref(FaceDownVisibility.ref(gameData, permanent))
                            .text(" enter (choose none to decline).").build());
            return false;
        }
        gameData.interaction.setPermanentChoiceContext(
                new PermanentChoiceContext.SacrificePermanentToEnter(controllerId, permanent));
        playerInputService.beginAnyTargetChoice(gameData, controllerId, sacrificeable, List.of(controllerId),
                GameText.builder().ref(FaceDownVisibility.ref(gameData, permanent))
                        .text(" — Sacrifice " + effect.description() + "? (Choose yourself to decline; ")
                        .ref(FaceDownVisibility.ref(gameData, permanent))
                        .text(" is then put into its owner's graveyard.)").build());
        return false;
    }

    private boolean applyLandCasualtyToEnter(GameData gameData, UUID controllerId, Permanent permanent,
                                              EntryCostReplacementEffect effect) {
        List<UUID> sacrificeable = gameData.playerBattlefields.getOrDefault(controllerId, List.of()).stream()
                .filter(p -> predicateEvaluationService.matchesPermanentPredicate(gameData, p, effect.permanentFilter()))
                .filter(p -> !gameQueryService.cantBeChosenToSacrifice(gameData, p))
                .map(Permanent::getId)
                .toList();
        if (sacrificeable.isEmpty()) {
            return true;
        }

        gameData.interaction.setPermanentChoiceContext(
                new PermanentChoiceContext.LandCasualty(controllerId, permanent));
        playerInputService.beginAnyTargetChoice(gameData, controllerId, sacrificeable, List.of(controllerId),
                GameText.builder().ref(FaceDownVisibility.ref(gameData, permanent))
                        .text(" — Land casualty: sacrifice " + effect.description()
                                + "? (Choose yourself to decline.)").build());
        return false;
    }

    private boolean applyRequiredGraveyardExileReplacement(GameData gameData, UUID controllerId,
                                                           Permanent permanent, int xValue) {
        if (permanent.isFaceDown() || gameData.losesAllAbilitiesByEffect(permanent.getId())) {
            return true;
        }
        ExileXCreatureCardsFromGraveyardOnEnterWithCountersEffect effect = permanent.getCard()
                .getStaticEffects().stream()
                .filter(ExileXCreatureCardsFromGraveyardOnEnterWithCountersEffect.class::isInstance)
                .map(ExileXCreatureCardsFromGraveyardOnEnterWithCountersEffect.class::cast)
                .findFirst().orElse(null);
        if (effect == null || xValue <= 0 || permanent.isEntryChoiceAnswered(AsEntersGraveyardExileEffect.class)) {
            // Once its exile choice is answered the cards are exiled, so it could.
            return true;
        }

        long creatureCardCount = gameData.playerGraveyards.getOrDefault(controllerId, List.of()).stream()
                .filter(card -> card.hasType(CardType.CREATURE))
                .count();
        if (creatureCardCount >= xValue) {
            return true;
        }

        putEnteringPermanentIntoGraveyard(gameData, controllerId, permanent, null);
        return false;
    }

    private boolean applyDiscardCardToEnter(GameData gameData, UUID controllerId, Permanent permanent,
                                             EntryCostReplacementEffect effect) {
        List<Card> hand = gameData.playerHands.getOrDefault(controllerId, List.of());
        List<Integer> discardable = new ArrayList<>();
        for (int i = 0; i < hand.size(); i++) {
            if (predicateEvaluationService.matchesCardPredicate(
                    hand.get(i), effect.cardFilter(), permanent.getCard().getId(), gameData)) {
                discardable.add(i);
            }
        }
        if (discardable.isEmpty()) {
            putEnteringPermanentIntoGraveyard(gameData, controllerId, permanent, effect);
            return false;
        }

        playerInputService.beginDiscardChoice(gameData, controllerId, discardable,
                GameText.builder().ref(FaceDownVisibility.ref(gameData, permanent)).text(" — Discard "
                        + effect.description() + " to have it enter (choose no card to decline).").build(), 1,
                DiscardFollowUp.enteringPermanent(permanent, controllerId), (CardType) null, true);
        return false;
    }

    /**
     * Resumes a {@link PermanentChoiceContext.SacrificePermanentToEnter} choice: {@code null} means
     * the controller declined (the card goes to its owner's graveyard), otherwise the chosen
     * permanent has already been sacrificed by the caller and the parked permanent now enters.
     */
    public void completeSacrificePermanentToEnter(GameData gameData, UUID controllerId, Permanent permanent, boolean sacrificed) {
        if (!sacrificed) {
            putEnteringPermanentIntoGraveyard(gameData, controllerId, permanent, null);
            return;
        }
        permanent.setEntryCostPaid(true);
        if (battlefieldEntryBatchSupport.completeNativeChoice(gameData, permanent)) return;
        place(gameData, defaultRequest(gameData, controllerId, permanent));
    }

    /** Resumes land casualty after the controller's optional sacrifice choice. */
    public void completeLandCasualtyToEnter(GameData gameData, UUID controllerId, Permanent permanent,
                                             boolean sacrificed) {
        permanent.setEntryCostResolved(true);
        if (sacrificed) {
            permanent.setEntryCostPaid(true);
        }
        if (battlefieldEntryBatchSupport.completeNativeChoice(gameData, permanent)) return;
        place(gameData, defaultRequest(gameData, controllerId, permanent));
        if (sacrificed && gameQueryService.findPermanentById(gameData, permanent.getId()) != null) {
            createLandCasualtyCopy(gameData, controllerId, permanent);
        }
    }

    /**
     * Creates the token copy of a land that entered with its land casualty cost paid, without using the stack: its
     * record resolves inside whatever is under way, so a token-creation replacement it offers (Esix) resumes it once
     * answered.
     */
    private void createLandCasualtyCopy(GameData gameData, UUID controllerId, Permanent permanent) {
        CreateTokenCopyOfTargetPermanentEffect copyEffect = CreateTokenCopyOfTargetPermanentEffect.sourceCopy();
        StackEntry copyEntry = StackEntry.carrier(permanent.getCard(), controllerId,
                FaceDownVisibility.ref(gameData, permanent).renderPublic() + "'s land casualty",
                new ArrayList<>(List.of(copyEffect)), null,
                permanent.getId());
        effectResolutionService.resolveNestedInCurrentResolution(gameData, copyEntry);
    }

    public void completeSacrificePermanentsToEnter(GameData gameData, UUID controllerId, Permanent permanent,
                                                   boolean sacrificed) {
        if (!sacrificed) {
            putEnteringPermanentIntoGraveyard(gameData, controllerId, permanent, null);
            return;
        }
        permanent.setEntryCostPaid(true);
        if (battlefieldEntryBatchSupport.completeNativeChoice(gameData, permanent)) return;
        place(gameData, defaultRequest(gameData, controllerId, permanent));
    }

    public void completeDiscardCardToEnter(GameData gameData, UUID controllerId, Permanent permanent,
                                           boolean discarded) {
        if (!discarded) {
            putEnteringPermanentIntoGraveyard(gameData, controllerId, permanent, null);
            return;
        }
        permanent.setEntryCostPaid(true);
        if (battlefieldEntryBatchSupport.completeNativeChoice(gameData, permanent)) return;
        place(gameData, defaultRequest(gameData, controllerId, permanent));
    }

    private BattlefieldEntryRequest defaultRequest(
            GameData gameData, UUID controllerId, Permanent permanent) {
        return new BattlefieldEntryRequest(controllerId, permanent, snapshotEnterTappedTypes(gameData),
                List.of(), 0, false, List.of());
    }

    private void putEnteringPermanentIntoGraveyard(GameData gameData, UUID controllerId, Permanent permanent,
                                                    EntryCostReplacementEffect effect) {
        battlefieldEntryBatchSupport.removeRejectedCardFromOrigin(gameData, permanent);
        Card card = permanent.getOriginalCard();
        UUID ownerId = card.getOwnerId() != null ? card.getOwnerId() : controllerId;
        graveyardService.addCardToGraveyard(gameData, ownerId, card);
        gameLogService.append(gameData, GameLog.cardThen(card, " is put into its owner's graveyard instead of entering."));
        log.info("Game {} - {} put into graveyard instead of entering ({})", gameData.id, card.getName(),
                effect == null ? "declined" : "no " + effect.description());
        battlefieldEntryBatchSupport.completeRejectedEntry(gameData, permanent);
    }

    private void applySelfEnterTapped(GameData gameData, UUID controllerId, Permanent enteringPermanent) {
        if (enteringPermanent.isFaceDown()) return;
        if (gameQueryService.hasLostPrintedAbilitiesAsEntering(gameData, controllerId, enteringPermanent)) {
            return;
        }
        // A perpetual "This permanent enters tapped" grant is the physical card's, never a copy's (CR 707.2).
        Card physical = enteringPermanent.getOriginalCard() != null
                ? enteringPermanent.getOriginalCard() : enteringPermanent.getCard();
        boolean entersTapped = enteringPermanent.getCard().getStaticEffects().stream()
                .anyMatch(e -> e instanceof EntersTappedEffect)
                || gameData.perpetualStaticEffects(physical.getId()).stream()
                .anyMatch(e -> e instanceof EntersTappedEffect);
        if (entersTapped) {
            enteringPermanent.tap();
        }
    }

    /**
     * "This permanent enters tapped unless …" replacement effects (check lands, fast lands,
     * slow lands). Each is a {@link ConditionalReplacementEffect} wrapping an
     * {@link EntersTappedEffect}: the wrapped condition is the <em>negated</em> unless-clause
     * (true when the permanent should enter tapped). The condition is evaluated relative to the
     * entering permanent's controller; since the permanent is not yet on the battlefield (added
     * after this method), "other lands" / "matching permanents" counts naturally exclude it.
     * None of them applies to a permanent entering face down (CR 708.3).
     */
    private void applyConditionalEnterTapped(GameData gameData, UUID controllerId, Permanent enteringPermanent, int xValue) {
        if (enteringPermanent.isFaceDown()) return;
        if (gameQueryService.hasLostPrintedAbilitiesAsEntering(gameData, controllerId, enteringPermanent)) {
            return;
        }
        for (CardEffect effect : enteringPermanent.getCard().getStaticEffects()) {
            if (effect instanceof ConditionalReplacementEffect conditional
                    && conditional.upgradedEffect() instanceof EntersTappedEffect) {
                ConditionContext ctx = ConditionContext.forPermanent(enteringPermanent, controllerId).withXValue(xValue);
                if (conditionEvaluationService.isMet(gameData, conditional.condition(), ctx)) {
                    enteringPermanent.tap();
                }
            }
        }
    }

    /**
     * Replacement effect (MTG Rule 614.1c): "This permanent enters the battlefield with
     * [count] [type] counters on it." Evaluates each {@link EnterWithCountersEffect} on the
     * entering permanent — either bare or wrapped in a {@link ConditionalEffect} ("if kicked",
     * "Raid —") — and gathers the counters into {@code entryCounters}, which are put on the permanent
     * before it is added to the battlefield, so ETB triggers and static/CDA evaluation already see them
     * (CR 614.12).
     *
     * <p>The permanent is not on the battlefield yet, so battlefield-counting amounts naturally
     * exclude it ("for each <em>other</em> [subtype] you control", e.g. Unbreathing Horde).</p>
     */
    private void applyEnterWithCounters(GameData gameData, UUID controllerId, Permanent permanent,
                                        int xValue, boolean kicked, List<String> repeatedAdditionalCosts,
                                        int convokeCreatureCount,
                                        EnterWithCountersEffect additionalEnterWithCounters,
                                        StackEntry sourceStackEntry, EntryCounters entryCounters) {
        Card card = permanent.getCard();
        if (!permanent.isFaceDown()
                && !gameQueryService.hasLostPrintedAbilitiesAsEntering(gameData, controllerId, permanent)) {
            // A perpetual "this creature enters with ..." grant is the physical card's, never a copy's (CR 707.2).
            List<CardEffect> entryEffects = new ArrayList<>(card.getStaticEffects());
            entryEffects.addAll(gameData.perpetualStaticEffects(
                    (permanent.getOriginalCard() != null ? permanent.getOriginalCard() : card).getId()));
            for (CardEffect effect : entryEffects) {
                EnterWithCountersEffect enterWith;
                if (effect instanceof AmplifyEffect amplify) {
                    enterWith = new EnterWithCountersEffect(CounterType.PLUS_ONE_PLUS_ONE,
                            new Fixed(amplify.countersPerCard() * (permanent.getAmplifyRevealedCards() == null
                                    ? 0 : permanent.getAmplifyRevealedCards())));
                } else if (effect instanceof EnterWithCountersEffect direct) {
                    enterWith = direct;
                } else if (effect instanceof ConditionalEffect conditional
                        && conditional.wrapped() instanceof EnterWithCountersEffect wrapped) {
                    ConditionContext conditionContext = new ConditionContext(controllerId, null, permanent,
                            card, kicked, false, permanent.isProwl(), permanent.isMadness(), false, false,
                            permanent.getCastFromZone(), xValue, null, null, false,
                            false, false, null, null, null, repeatedAdditionalCosts,
                            permanent.isAlternateCost(), false, false, false, false, false, 0, false,
                            false, permanent.isRevealCardFromHandCostPaid(), permanent.isControlledDragonAsCast());
                    if (!conditionEvaluationService.isMet(gameData, conditional.condition(), conditionContext)) {
                        continue;
                    }
                    enterWith = wrapped;
                } else {
                    continue;
                }

                if (!matchesEnterWithCountersPredicate(gameData, controllerId, card, enterWith)) continue;
                applyEnterWithCountersEffect(gameData, controllerId, permanent, enterWith, xValue,
                        repeatedAdditionalCosts, convokeCreatureCount, card, sourceStackEntry, entryCounters);
            }
        }

        if (additionalEnterWithCounters != null
                && matchesEnterWithCountersPredicate(gameData, controllerId, card, additionalEnterWithCounters)) {
            applyEnterWithCountersEffect(gameData, controllerId, permanent, additionalEnterWithCounters,
                    xValue, repeatedAdditionalCosts, convokeCreatureCount, card, sourceStackEntry, entryCounters);
        }

        applyGrantedBloodthirst(gameData, controllerId, permanent, entryCounters);
        applySpellGrantedSunburst(gameData, permanent, entryCounters);
        applySpellGrantedHaste(gameData, controllerId, permanent);
    }

    /**
     * Sunburst granted to a spell while it was on the stack (Solar Array) — CR 702.44a: the permanent enters
     * with a +1/+1 counter (creature) or charge counter (otherwise) for each color of mana spent to cast it.
     * Cards that print Sunburst place their counters through their own enter-with-counters effect.
     */
    private void applySpellGrantedSunburst(GameData gameData, Permanent permanent, EntryCounters entryCounters) {
        if (gameData.floatingEffectsOnPermanent(permanent.getId(), GrantKeywordEffect.class).stream()
                .noneMatch(floating -> ((GrantKeywordEffect) floating.effect()).keywords().contains(Keyword.SUNBURST))
                || permanent.getCard().getKeywords().contains(Keyword.SUNBURST)) {
            return;
        }
        int colorsSpent = gameData.getSpellCastColorsSpent(permanent.getOriginalCard().getId()).size();
        entryCounters.add(permanent.getCard().hasType(CardType.CREATURE)
                ? CounterType.PLUS_ONE_PLUS_ONE : CounterType.CHARGE, colorsSpent);
    }

    /**
     * "If this creature was kicked, it enters with ... and with fear" (CR 614.1c): grants the keyword
     * as the permanent enters, evaluating an optional {@link ConditionalEffect} gate against the cast.
     */
    private void applyEnterWithKeywords(GameData gameData, UUID controllerId, Permanent permanent,
                                        int xValue, boolean kicked, List<String> repeatedAdditionalCosts) {
        if (permanent.isFaceDown()
                || gameQueryService.hasLostPrintedAbilitiesAsEntering(gameData, controllerId, permanent)) {
            return;
        }
        for (CardEffect effect : permanent.getCard().getStaticEffects()) {
            EnterWithKeywordEffect enterWith;
            if (effect instanceof EnterWithKeywordEffect direct) {
                enterWith = direct;
            } else if (effect instanceof ConditionalEffect conditional
                    && conditional.wrapped() instanceof EnterWithKeywordEffect wrapped) {
                ConditionContext conditionContext = new ConditionContext(controllerId, null, permanent,
                        permanent.getCard(), kicked, false, permanent.isProwl(), permanent.isMadness(), false,
                        false, permanent.getCastFromZone(), xValue, null, null, false,
                        false, false, null, null, null, repeatedAdditionalCosts,
                        permanent.isAlternateCost(), false, false, false, false, false, 0, false,
                        false, permanent.isRevealCardFromHandCostPaid(), permanent.isControlledDragonAsCast());
                if (!conditionEvaluationService.isMet(gameData, conditional.condition(), conditionContext)) {
                    continue;
                }
                enterWith = wrapped;
            } else {
                continue;
            }
            grantOnEntry(gameData, controllerId, permanent,
                    new GrantKeywordEffect(enterWith.keyword(), Subjects.target()));
        }
    }

    /**
     * "This creature enters with a token copy of [Aura] attached to it" (CR 614.1c): once the permanent is on
     * the battlefield, creates the Aura token(s) and attaches them, before any ETB trigger is collected.
     */
    private void applyEnterWithAttachedTokens(GameData gameData, UUID controllerId, Permanent permanent) {
        if (permanent.isFaceDown() || permanentControlSupport == null || auraAttachmentService == null
                || gameQueryService.hasLostPrintedAbilitiesAsEntering(gameData, controllerId, permanent)) {
            return;
        }
        for (CardEffect effect : new ArrayList<>(permanent.getCard().getStaticEffects())) {
            if (!(effect instanceof EnterWithTokenAttachedEffect enterWith)) {
                continue;
            }
            CreateTokenEffect blueprint = enterWith.token();
            AmountContext context = AmountContext.forStaticEffect(permanent, controllerId);
            int amount = amountEvaluationService.evaluate(gameData, blueprint.amount(), context);
            if (amount <= 0 || !gameQueryService.isCreature(gameData, permanent)) {
                continue;
            }
            int power = amountEvaluationService.evaluate(gameData, blueprint.power(), context);
            int toughness = amountEvaluationService.evaluate(gameData, blueprint.toughness(), context);
            List<UUID> createdIds = permanentControlSupport.applyCreateToken(gameData, controllerId, blueprint,
                    amount, permanent.getCard().getSetCode(), power, toughness);
            for (UUID createdId : createdIds) {
                Permanent aura = gameQueryService.findPermanentById(gameData, createdId);
                if (aura == null) {
                    continue;
                }
                Card withCost = aura.getCard().createRuntimeCopy();
                withCost.setManaCost(enterWith.manaCost());
                aura.exchangeCard(withCost);
                if (!auraAttachmentService.canEnchant(gameData, aura.getCard(), controllerId, permanent)) {
                    continue;
                }
                durationClock.sourceUnattached(gameData, aura.getId());
                aura.setAttachedTo(permanent.getId());
                aura.setTimestamp(gameData.nextTimestamp());
                gameData.rulesEvents.occur(new AttachmentEvent.AuraAttached(aura, permanent.getId()));
            }
        }
    }

    private void applyEntryReplacementEffects(GameData gameData, UUID controllerId,
                                              Permanent permanent, int xValue, boolean kicked,
                                              List<String> repeatedAdditionalCosts) {
        if (permanent.isFaceDown() || gameData.losesAllAbilitiesByEffect(permanent.getId())) {
            return;
        }
        for (CardEffect effect : permanent.getCard().getStaticEffects()) {
            entryReplacementHandlerRegistry.apply(gameData, controllerId, permanent, effect, xValue, kicked,
                    repeatedAdditionalCosts);
        }
    }

    private void applyEnterWithCountersEffect(GameData gameData, UUID controllerId, Permanent permanent,
                                              EnterWithCountersEffect enterWith, int xValue,
                                              List<String> repeatedAdditionalCosts, int convokeCreatureCount,
                                              Card sourceCard, StackEntry sourceStackEntry,
                                              EntryCounters entryCounters) {
        // Sunburst / Converge counters read the distinct colors spent on the casting, not the paid X,
        // which is separate even when the card also has an {X} cost.
        int counterX = enterWith.countColorsSpent()
                ? gameData.getSpellCastConvergeValue(sourceCard.getId())
                : xValue;
        int count = amountEvaluationService.evaluate(gameData, enterWith.count(),
                new AmountContext(controllerId, permanent, null, counterX, 0, false, null,
                        repeatedAdditionalCosts == null ? List.of() : repeatedAdditionalCosts, sourceCard,
                        sourceStackEntry, null, null, 0, 0, List.of(), false, convokeCreatureCount,
                        List.of()));
        count += enteredFromGraveyardSelfCount(gameData, controllerId, permanent, sourceCard, enterWith.count());
        entryCounters.add(enterWith.type(), count);
    }

    /**
     * Counts the entering card itself for each graveyard term of an enters-with-counters amount
     * (the card is still in its graveyard as it enters, per the Unbreathing Horde ruling). Looks
     * through {@link Sum} terms, so "each other Zombie you control and each Zombie card in your
     * graveyard" counts the Horde itself when it returns from a graveyard.
     */
    private int enteredFromGraveyardSelfCount(GameData gameData, UUID controllerId, Permanent permanent,
                                              Card sourceCard, DynamicAmount amount) {
        if (amount instanceof Sum sum) {
            int total = 0;
            for (DynamicAmount term : sum.amounts()) {
                total += enteredFromGraveyardSelfCount(gameData, controllerId, permanent, sourceCard, term);
            }
            return total;
        }
        if (amount instanceof CardsInGraveyard graveyardCount
                && !graveyardCount.excludeSourceCard()
                && permanent.getEnteredFromGraveyardOwnerId() != null
                && (graveyardCount.scope() == CountScope.ANY_PLAYER
                || graveyardCount.scope() == CountScope.CONTROLLER
                && permanent.getEnteredFromGraveyardOwnerId().equals(controllerId))
                && predicateEvaluationService.matchesCardPredicate(
                sourceCard, graveyardCount.filter(), null, gameData,
                permanent.getEnteredFromGraveyardOwnerId())) {
            return 1;
        }
        return 0;
    }

    private boolean matchesEnterWithCountersPredicate(GameData gameData, UUID controllerId, Card card,
                                                      EnterWithCountersEffect enterWith) {
        return enterWith.cardPredicate() == null
                || predicateEvaluationService.matchesCardPredicate(
                card, enterWith.cardPredicate(), null, gameData, controllerId);
    }

    /**
     * The counters a permanent enters with, gathered from every source of them as it enters: its own
     * enters-with abilities, what was granted to its spell, and the replacement effects of other
     * permanents, cards and players (CR 614.1c). It enters with all of them at once, so they are one
     * event of counters being put on it (CR 122.6): {@link #putEntryCounters} applies each kind's
     * counter replacements once (Hardened Scales adds one counter, not one per source) and reports one
     * placement of each kind.
     */
    private static final class EntryCounters {
        private final Map<CounterType, Integer> counts = new EnumMap<>(CounterType.class);
        /** The counters other players put on it as it enters (a paid tribute), by player: each one's own placement. */
        private final Map<UUID, Map<CounterType, Integer>> putByOtherPlayers = new LinkedHashMap<>();

        void add(CounterType counterType, int count) {
            if (counterType != null && count > 0) {
                counts.merge(counterType, count, SaturatingMath::add);
            }
        }

        void addPutBy(UUID placingPlayerId, CounterType counterType, int count) {
            if (counterType != null && count > 0) {
                putByOtherPlayers.computeIfAbsent(placingPlayerId, ignored -> new EnumMap<>(CounterType.class))
                        .merge(counterType, count, SaturatingMath::add);
            }
        }

        boolean isEmpty() {
            return counts.isEmpty() && putByOtherPlayers.isEmpty();
        }
    }

    /**
     * Adds the counters the entering {@code permanent} was instructed to enter with ({@link
     * Permanent#enterWithCounters}: a return's or a cast permission's counters, an entry replacement's own; those
     * another player puts, {@link Permanent#enterWithCountersPutBy}, as that player's placement), and the
     * loyalty or defense counters a planeswalker or battle enters with for its printed number (CR 306.5b, 310.4b)
     * unless it already has them (an enter-as-copy's) or an instructed starting loyalty replaces them.
     */
    private void applyInstructedAndIntrinsicEntryCounters(UUID controllerId, Permanent permanent,
                                                          EntryCounters entryCounters) {
        permanent.takeEntryCountersPutByOtherPlayers().forEach((placingPlayerId, counters) ->
                counters.forEach((counterType, count) -> {
                    if (placingPlayerId.equals(controllerId)) {
                        entryCounters.add(counterType, count);
                    } else {
                        entryCounters.addPutBy(placingPlayerId, counterType, count);
                    }
                }));
        Map<CounterType, Integer> instructed = permanent.takeInstructedEntryCounters();
        Card card = permanent.getCard();
        boolean planeswalker = !permanent.isFaceDown() && card.hasType(CardType.PLANESWALKER);
        // An instructed starting loyalty is the planeswalker's: one entering as a copy of a nonplaneswalker, or face
        // down, enters without it.
        instructed.forEach((counterType, count) -> {
            if (counterType != CounterType.LOYALTY || planeswalker) {
                entryCounters.add(counterType, count);
            }
        });
        if (permanent.isFaceDown()) {
            return;
        }
        if (planeswalker && card.getLoyalty() != null
                && !instructed.containsKey(CounterType.LOYALTY)
                && permanent.getCounterCount(CounterType.LOYALTY) == 0) {
            entryCounters.add(CounterType.LOYALTY, card.getLoyalty());
        }
        if (card.hasType(CardType.BATTLE) && card.getDefense() != null
                && permanent.getCounterCount(CounterType.DEFENSE) == 0) {
            entryCounters.add(CounterType.DEFENSE, card.getDefense());
        }
    }

    /**
     * Puts the gathered {@code entryCounters} on the entering {@code permanent}, none if it can't have
     * counters (Solemnity), each kind with its counter replacements applied once; the counters another player puts
     * are that player's own placement of each kind, judged by the replacements that ask who puts counters, and are
     * recorded on the permanent for {@link #completePlacement} to report as theirs.
     */
    private void putEntryCounters(GameData gameData, UUID controllerId, Permanent permanent,
                                  EntryCounters entryCounters) {
        if (entryCounters.isEmpty()
                || gameQueryService.cantHaveCountersForController(gameData, permanent, controllerId)) {
            return;
        }
        entryCounters.counts.forEach((counterType, count) ->
                putEntryCounters(gameData, controllerId, permanent, counterType, count, controllerId));
        entryCounters.putByOtherPlayers.forEach((placingPlayerId, counters) -> counters.forEach((counterType, count) ->
                putEntryCounters(gameData, controllerId, permanent, counterType, count, placingPlayerId)));
    }

    private void putEntryCounters(GameData gameData, UUID controllerId, Permanent permanent,
                                  CounterType counterType, int count, UUID placingPlayerId) {
        if (counterType == CounterType.MINUS_ONE_MINUS_ONE
                && gameQueryService.cantHaveMinusOneMinusOneCounters(gameData, permanent)) {
            count = 0;
        } else if (counterType == CounterType.PLUS_ONE_PLUS_ONE
                && gameQueryService.cantHavePlusOnePlusOneCounters(gameData, permanent, controllerId)) {
            count = 0;
        }
        boolean putByOtherPlayer = !placingPlayerId.equals(controllerId);
        count = putByOtherPlayer
                ? gameQueryService.replaceCounters(gameData, permanent, controllerId, counterType, count,
                        placingPlayerId)
                : gameQueryService.replaceCounters(gameData, permanent, controllerId, counterType, count);
        if (count > 0) {
            permanent.setCounterCount(counterType, permanent.getCounterCount(counterType) + count);
            if (putByOtherPlayer) {
                permanent.recordEntryCountersPlacedBy(placingPlayerId, counterType, count);
            }
            // CR 613.7c: each counter receives a timestamp as it's put on an object (a keyword counter's layer order).
            permanent.setCounterTimestamp(counterType, gameData.nextTimestamp());
            log.info("Game {} - {} enters with {} {} counter(s)",
                    gameData.id, permanent.getCard().getName(), count, counterType);
            if (counterType == CounterType.PLUS_ONE_PLUS_ONE) {
                permanentCounterSupport.firePlusOnePlusOneCountersPutOnAnotherCreatureTriggers(
                        gameData, permanent, count, placingPlayerId);
            }
        }
    }

    /**
     * Haste granted by the mana that paid for the creature spell (Generator Servant). The grant is
     * keyed by card id and consumed here, so it applies only to the permanent that spell becomes; it
     * wears off with the permanent's other until-end-of-turn keyword grants.
     */
    private void applySpellGrantedHaste(GameData gameData, UUID controllerId, Permanent permanent) {
        if (gameData.spellsGrantedHasteOnEntry.remove(permanent.getCard().getId())) {
            if (gameData.spellsGrantedPermanentHasteOnEntry.remove(permanent.getCard().getId())) {
                grantOnEntry(gameData, controllerId, permanent, new GrantKeywordEffect(Keyword.HASTE, Subjects.target()));
            } else {
                gameData.addEffectOnPermanent(FaceDownVisibility.ref(gameData, permanent).renderPublic(), null,
                        controllerId, new GrantKeywordEffect(Keyword.HASTE, Subjects.target()), permanent.getId(),
                        Duration.UNTIL_END_OF_TURN);
            }
            log.info("Game {} - {} enters with haste (paid for with haste-granting mana)",
                    gameData.id, permanent.getCard().getName());
        }
    }

    /**
     * Entry counters granted to the spell by abilities that resolved while it was on the stack ("that creature enters
     * with an additional +1/+1 counter on it"), held by its {@code sourceStackEntry}. An amount the grant counts as the
     * permanent enters (Torgal, A Fine Hound) is counted here.
     */
    private void applySpellEntryCounters(GameData gameData, Permanent permanent, StackEntry sourceStackEntry,
                                         EntryCounters entryCounters) {
        if (sourceStackEntry == null) {
            return;
        }
        sourceStackEntry.getGrantedEntryCounters().forEach(entryCounters::add);
        for (StackEntry.EntryCounterAmount amount : sourceStackEntry.getGrantedEntryCounterAmounts()) {
            entryCounters.add(amount.counterType(), amountEvaluationService.evaluate(gameData, amount.amount(),
                    AmountContext.forEnteringPermanent(amount.controllerId(), permanent, 0)));
        }
    }

    private void applySpellGrantedSubtypes(GameData gameData, UUID controllerId, Permanent permanent) {
        Set<CardSubtype> granted = gameData.spellGrantedSubtypesOnEntry.remove(permanent.getCard().getId());
        if (granted == null) return;
        for (CardSubtype subtype : granted) {
            grantOnEntry(gameData, controllerId, permanent, new GrantSubtypeEffect(subtype, Subjects.target()));
        }
    }

    private void applySpellCastCharacteristics(GameData gameData, Permanent permanent,
                                               StackEntry sourceStackEntry) {
        if (sourceStackEntry == null) return;
        sourceStackEntry.getGrantedColorsOnEntry().forEach(color -> gameData.addEffectOnPermanent(sourceStackEntry,
                new GrantColorEffect(color, Subjects.target()), permanent.getId(), Duration.PERMANENT));
        sourceStackEntry.getGrantedSubtypesOnEntry().forEach(subtype -> gameData.addEffectOnPermanent(sourceStackEntry,
                new GrantSubtypeEffect(subtype, Subjects.target()), permanent.getId(), Duration.PERMANENT));
        if (sourceStackEntry.getBasePowerOverrideOnEntry() != null
                || sourceStackEntry.getBaseToughnessOverrideOnEntry() != null) {
            gameData.addEffectOnPermanent(sourceStackEntry, new SetBasePowerToughnessEffect(
                    sourceStackEntry.getBasePowerOverrideOnEntry(), sourceStackEntry.getBaseToughnessOverrideOnEntry(),
                    Subjects.target(), Duration.PERMANENT), permanent.getId(), Duration.PERMANENT);
        }
    }

    /**
     * Bloodthirst granted to the spell while it was on the stack (Bloodlord of Vaasgoth). Bloodthirst
     * is a static ability — "If an opponent was dealt damage this turn, this permanent enters with N
     * +1/+1 counters on it" (CR 702.54a) — so the grant resolves here as an as-enters replacement,
     * separately from any bloodthirst printed on the card (CR 702.54c).
     */
    private void applyGrantedBloodthirst(GameData gameData, UUID controllerId, Permanent permanent,
                                         EntryCounters entryCounters) {
        int granted = permanent.getGrantedBloodthirst();
        if (granted <= 0) return;

        ConditionContext conditionContext = new ConditionContext(controllerId, null, permanent,
                permanent.getCard(), false, false, false, false, permanent.getCastFromZone(), 0, null, null, false);
        if (!conditionEvaluationService.isMet(gameData, new OpponentDealtDamageThisTurn(1), conditionContext)) {
            return;
        }

        entryCounters.add(CounterType.PLUS_ONE_PLUS_ONE, granted);
    }

    /**
     * CR 614.12 lookahead: determines whether a permanent <em>about to enter the battlefield</em>
     * would have the given subtype once all static effects are applied. This considers:
     * <ol>
     *   <li>The permanent's natural subtypes (from its card).</li>
     *   <li>Transient and granted subtypes already on the permanent.</li>
     *   <li>The Changeling keyword (natural or granted by static effects).</li>
     *   <li>Static effects from permanents already on the battlefield (e.g., Xenograft,
     *       Conspiracy, lord effects that grant subtypes).</li>
     * </ol>
     *
     * <p>Per CR 614.12, when multiple permanents enter simultaneously they <em>cannot</em>
     * see each other. The {@code simultaneouslyEntered} parameter lists permanents that were
     * already placed on the battlefield as part of the same simultaneous batch and must be
     * <em>excluded</em> from the lookahead.
     *
     * <p>Convenience wrapper for a single-subtype question. The work happens in
     * {@link #resolveEnteringSubtypes}, which answers for every subtype at once; a caller that
     * tests several subtypes against the same entering permanent should resolve once and reuse
     * the result rather than calling this in a loop.
     *
     * @param gameData               current game state
     * @param entering               the permanent about to enter the battlefield
     * @param controllerId           the controller under whose control it will enter
     * @param simultaneouslyEntered  permanents already on the battlefield from this simultaneous
     *                               batch that should be excluded from the lookahead; may be empty
     * @param subtype                the subtype to check for
     * @return {@code true} if the permanent would have the subtype on the battlefield
     */
    public boolean permanentWouldHaveSubtype(GameData gameData, Permanent entering, UUID controllerId,
                                              List<Permanent> simultaneouslyEntered, CardSubtype subtype) {
        return hasSubtype(resolveEnteringSubtypes(gameData, entering, controllerId, simultaneouslyEntered), subtype);
    }

    /**
     * Every subtype an entering permanent would have once static effects are applied, as resolved
     * by a single {@link #resolveEnteringSubtypes} pass. {@code changeling} stands for "every
     * creature type" (CR 702.73a) instead of being expanded into {@code subtypes}, because that
     * full set is not enumerable here; {@link #hasSubtype} applies it.
     */
    private record EnteringSubtypes(Set<CardSubtype> subtypes, boolean changeling) {}

    private boolean hasSubtype(EnteringSubtypes resolved, CardSubtype subtype) {
        if (resolved.subtypes().contains(subtype)) return true;
        return resolved.changeling() && gameQueryService.isCreatureSubtype(subtype);
    }

    /**
     * Runs the CR 614.12 lookahead once, collecting the entering permanent's natural, transient and
     * already-granted subtypes plus everything the battlefield's static effects would grant it.
     *
     * <p><strong>This mutates the controller's live battlefield list.</strong> It temporarily
     * splices the entering permanent in (and removes any {@code simultaneouslyEntered} permanents),
     * runs {@link GameQueryService#computeStaticBonus}, then restores the list from a snapshot in a
     * {@code finally} block. Two consequences for callers: it must run on the game thread like
     * every other entry-time step, and <em>no caller may be iterating a battlefield list when it
     * calls this</em> — doing so throws {@link java.util.ConcurrentModificationException}. Both
     * counter callers therefore gather their matching effects first and resolve afterwards.
     * That splice is also why this lives here rather than on the read-only
     * {@link GameQueryService}.
     *
     * <p>Removing {@code simultaneouslyEntered} here is redundant when called from the entry
     * funnel, which has already hidden the whole batch from every battlefield
     * ({@link #hideSimultaneouslyEntered}). It is kept so the public
     * {@link #permanentWouldHaveSubtype} is correct when called standalone, and it is a harmless
     * no-op otherwise — both layers restore from their own snapshot, so they nest safely.
     *
     * <p>The restore replays a snapshot rather than inverting each mutation, because
     * {@code addAll} is not the inverse of {@code removeAll}: it would re-append the excluded
     * permanents at the end and permanently reorder the battlefield. Order is load-bearing —
     * it is the CR 613.7 equal-timestamp tiebreak in {@code LayerSystemService}, the order
     * triggers reach the stack, and the index the wire protocol addresses permanents by.
     */
    private EnteringSubtypes resolveEnteringSubtypes(GameData gameData, Permanent entering, UUID controllerId,
                                                      List<Permanent> simultaneouslyEntered) {
        Set<CardSubtype> subtypes = EnumSet.noneOf(CardSubtype.class);
        // A face-down permanent has only the subtypes the effect that turned it face down lists (CR 708.2a).
        subtypes.addAll(entering.isFaceDown() ? entering.getFaceDownSubtypes() : entering.getCard().getSubtypes());
        for (TextReplacement replacement : gameData.textReplacements(entering.getId())) {
            CardSubtype from = TextChangeTransformer.creatureTypeForWord(replacement.fromWord());
            CardSubtype to = TextChangeTransformer.creatureTypeForWord(replacement.toWord());
            if (from != null && to != null && subtypes.remove(from)) {
                subtypes.add(to);
            }
        }
        for (FloatingContinuousEffect fe : gameData.floatingEffectsOnPermanent(entering.getId(), GrantSubtypeEffect.class)) {
            subtypes.add(((GrantSubtypeEffect) fe.effect()).subtype());
        }
        boolean changeling = !entering.isFaceDown() && !gameData.losesAllAbilitiesByEffect(entering.getId())
                && entering.getCard().hasKeyword(Keyword.CHANGELING);

        List<Permanent> bf = gameData.playerBattlefields.get(controllerId);
        List<Permanent> snapshot = List.copyOf(bf);
        bf.add(entering);
        bf.removeAll(simultaneouslyEntered);
        try {
            GameQueryService.StaticBonus bonus = gameQueryService.computeStaticBonus(gameData, entering);
            subtypes.addAll(bonus.grantedSubtypes());
            // A static effect might grant Changeling
            changeling |= bonus.keywords().contains(Keyword.CHANGELING);
        } finally {
            bf.clear();
            bf.addAll(snapshot);
        }
        return new EnteringSubtypes(subtypes, changeling);
    }

    /**
     * Replacement effect (MTG Rule 614.1c): checks the controller's graveyard for cards with
     * {@link GraveyardEnterWithAdditionalCountersEffect} and adds +1/+1 counters to matching
     * creatures as they enter the battlefield. Judges creature-ness and subtypes as the permanent would
     * exist on the battlefield (CR 614.12), through {@link #isCreatureAsEntering} and
     * {@link #resolveEnteringSubtypes}.
     *
     * @param simultaneouslyEntered permanents to exclude from lookahead (see CR 614.12)
     */
    private void applyGraveyardEnterWithAdditionalCounters(GameData gameData, UUID controllerId,
                                                            Permanent permanent, List<Permanent> simultaneouslyEntered,
                                                            EntryCounters entryCounters) {
        if (gameQueryService.cantHaveCountersForController(gameData, permanent, controllerId)) return;
        // The ability functions from the graveyard, so it is lost with the graveyard's abilities (Yixlid Jailer).
        if (gameQueryService.graveyardCardsHaveLostAllAbilities(gameData)) return;

        List<Card> graveyard = gameData.playerGraveyards.get(controllerId);
        if (graveyard == null || graveyard.isEmpty()) return;

        List<GraveyardEnterWithAdditionalCountersEffect> effects = graveyard.stream()
                .flatMap(card -> card.getStaticEffects().stream())
                .filter(GraveyardEnterWithAdditionalCountersEffect.class::isInstance)
                .map(GraveyardEnterWithAdditionalCountersEffect.class::cast)
                .toList();
        if (effects.isEmpty() || !isCreatureAsEntering(gameData, controllerId, permanent)) return;

        EnteringSubtypes resolved = resolveEnteringSubtypes(gameData, permanent, controllerId, simultaneouslyEntered);
        int additionalCounters = effects.stream()
                .filter(effect -> hasSubtype(resolved, effect.subtype()))
                .mapToInt(GraveyardEnterWithAdditionalCountersEffect::count)
                .sum();

        entryCounters.add(CounterType.PLUS_ONE_PLUS_ONE, additionalCounters);
    }

    /**
     * Replacement effect (MTG Rule 614.1c): checks the controller's battlefield for permanents with
     * {@link ControlledCreaturesEnterWithAdditionalCountersEffect} and adds +1/+1 counters to matching
     * creatures as they enter. "Other" is implicit — the entering permanent is not yet on the
     * battlefield, and a source entering simultaneously does not apply its effect (CR 614.12).
     *
     * @param simultaneouslyEntered permanents to exclude from subtype lookahead (see CR 614.12)
     */
    private void applyControlledCreaturesEnterWithAdditionalCounters(GameData gameData, UUID controllerId,
                                                                     Permanent permanent, List<Permanent> simultaneouslyEntered,
                                                                     EntryCounters entryCounters) {
        if (gameQueryService.cantHaveCountersForController(gameData, permanent, controllerId)) return;

        List<Permanent> battlefield = gameData.playerBattlefields.get(controllerId);
        if (battlefield == null || battlefield.isEmpty()) return;

        record SourcedCounters(Permanent source, CardSubtype subtype, DynamicAmount count,
                               boolean allCreatures, boolean creaturesOnly) {}
        List<SourcedCounters> effects = gameQueryService.activeStaticEffects(gameData, controllerId,
                        ControlledCreaturesEnterWithAdditionalCountersEffect.class)
                .stream()
                .filter(active -> active.source() != permanent)
                .filter(active -> !gameQueryService.hasLostAllAbilities(gameData, active.source()))
                .map(active -> new SourcedCounters(
                        active.source(),
                        active.effect().subtype() != null
                                ? active.effect().subtype() : active.source().getChosenSubtype(),
                        active.effect().count(),
                        active.effect().allCreatures(),
                        active.effect().allCreatures() || active.effect().creaturesOfSubtypeOnly()))
                .filter(sourced -> sourced.allCreatures() || sourced.subtype() != null)
                .toList();
        // "Each other creature" and "each other [type] creature you control" count only a permanent that is a creature
        // as it would exist on the battlefield (CR 614.12), so a noncreature Kindred permanent of the type gets none;
        // "each other Vampire you control" counts it.
        if (effects.stream().anyMatch(SourcedCounters::creaturesOnly)
                && !isCreatureAsEntering(gameData, controllerId, permanent)) {
            effects = effects.stream().filter(sourced -> !sourced.creaturesOnly()).toList();
        }
        if (effects.isEmpty()) return;

        EnteringSubtypes resolved = resolveEnteringSubtypes(gameData, permanent, controllerId, simultaneouslyEntered);
        int additionalCounters = effects.stream()
                .filter(sourced -> sourced.allCreatures() || hasSubtype(resolved, sourced.subtype()))
                .mapToInt(sourced -> amountEvaluationService.evaluate(gameData, sourced.count(),
                        new AmountContext(controllerId, sourced.source(), null, 0, 0)))
                .sum();

        entryCounters.add(CounterType.PLUS_ONE_PLUS_ONE, additionalCounters);
    }

    private void applyControlledPermanentEntryReplacements(GameData gameData, UUID controllerId,
                                                           Permanent permanent, EntryCounters entryCounters) {
        if (gameQueryService.cantHaveCountersForController(gameData, permanent, controllerId)) return;

        Map<CounterType, Integer> additionalCounters = new EnumMap<>(CounterType.class);
        for (GameQueryService.ActiveStaticEffect<ControlledPermanentEntryReplacementEffect> active
                : gameQueryService.activeStaticEffects(gameData, controllerId,
                ControlledPermanentEntryReplacementEffect.class)) {
            Permanent source = active.source();
            ControlledPermanentEntryReplacementEffect replacement = active.effect();
            FilterContext sourceContext = FilterContext.of(gameData)
                    .withSourceCardId(source.getCard().getId())
                    .withSourceControllerId(controllerId)
                    .withSourcePermanentSnapshot(source)
                    .withSourcePermanentId(source.getId());
            // Judged as it would exist on the battlefield, with its own static abilities (CR 614.12): a Metallic Mimic
            // that chose Human is a Human for "each other non-Human creature".
            if (entersMatching(gameData, controllerId, permanent, replacement.enteringPermanentPredicate(),
                    sourceContext)) {
                DynamicAmount dynamicAmount = replacement.additionalCounterAmount();
                if (dynamicAmount == null) {
                    replacement.additionalCounters(gameData, source, permanent).forEach(
                            (counterType, replacementCount) -> additionalCounters.merge(
                                    counterType, Math.max(0, replacementCount), Integer::sum));
                } else {
                    CounterType counterType = replacement.counterType();
                    if (replacement.amountReadsEnteringPermanent() && !permanent.isCast()) {
                        // Not entering as its cast spell: a new object (CR 400.7) no mana was spent to cast, whatever
                        // an earlier spell of its card (one countered, say) had recorded.
                        gameData.clearSpellCastTreasureManaSpent(permanent.getOriginalCard().getId());
                        gameData.clearSpellCastArtifactManaSpent(permanent.getOriginalCard().getId());
                    }
                    AmountContext amountContext = replacement.amountReadsEnteringPermanent()
                            ? AmountContext.forEnteringPermanent(controllerId, permanent, 0)
                            : new AmountContext(controllerId, source, null, 0, 0);
                    int replacementCount = amountEvaluationService.evaluate(gameData, dynamicAmount, amountContext);
                    if (counterType != null) {
                        additionalCounters.merge(counterType, Math.max(0, replacementCount), Integer::sum);
                    }
                }
            }
        }

        additionalCounters.forEach(entryCounters::add);
    }

    private void applyControlledPermanentEntryCharacteristics(GameData gameData, UUID controllerId,
                                                               Permanent permanent) {
        for (GameQueryService.ActiveStaticEffect<ControlledPermanentEntryCharacteristicsEffect> active
                : gameQueryService.activeStaticEffects(gameData, controllerId,
                ControlledPermanentEntryCharacteristicsEffect.class)) {
            Permanent source = active.source();
            ControlledPermanentEntryCharacteristicsEffect characteristics = active.effect();
            FilterContext sourceContext = FilterContext.of(gameData)
                    .withSourceCardId(source.getCard().getId())
                    .withSourceControllerId(controllerId)
                    .withSourcePermanentSnapshot(source)
                    .withSourcePermanentId(source.getId())
                    .withEnteringControllerId(controllerId);
            if (!predicateEvaluationService.matchesPermanentPredicate(
                    permanent, characteristics.enteringPermanentPredicate(), sourceContext)) {
                continue;
            }

            // "As a permanent you control enters, it becomes ...": an "as ... enters" ability that sets power and
            // toughness (and more), so the permanent enters with these as copiable values (CR 707.2), applied in
            // layer 1 (CR 613.1a); a copy of it takes them too.
            Card converted = permanent.getCard().createRuntimeCopy();
            Set<CardType> additionalTypes = EnumSet.noneOf(CardType.class);
            additionalTypes.addAll(converted.getAdditionalTypes());
            characteristics.addedCardTypes().stream()
                    .filter(type -> type != converted.getType())
                    .forEach(additionalTypes::add);
            List<CardSubtype> subtypes = new ArrayList<>(converted.getSubtypes());
            characteristics.addedSubtypes().stream()
                    .filter(subtype -> !subtypes.contains(subtype))
                    .forEach(subtypes::add);
            converted.setAdditionalTypes(additionalTypes);
            converted.setSubtypes(subtypes);
            if (characteristics.basePower() != null) {
                converted.setPower(characteristics.basePower());
            }
            if (characteristics.baseToughness() != null) {
                converted.setToughness(characteristics.baseToughness());
            }
            permanent.setCard(converted);
        }
    }

    /**
     * Replacement effect (MTG Rule 614.1c) recorded on the game state for the rest of the turn
     * (Zameck Guildmage): each creature entering under {@code controllerId}'s control gets the
     * recorded number of additional +1/+1 counters. Unlike the battlefield-static variant this
     * keeps working after the source leaves, and applies to every creature — not just "other" ones.
     */
    private void applyAdditionalEnterCountersThisTurn(GameData gameData, UUID controllerId, Permanent permanent,
                                                      EntryCounters entryCounters) {
        if (!permanent.getCard().hasType(CardType.CREATURE)) return;

        if (gameQueryService.cantHaveCountersForController(gameData, permanent, controllerId)) return;

        int additionalCounters = gameData.floatingEffectsOnPlayer(controllerId,
                        ControlledCreaturesEnterWithAdditionalCountersThisTurnEffect.class).stream()
                .mapToInt(fe -> ((ControlledCreaturesEnterWithAdditionalCountersThisTurnEffect) fe.effect()).count())
                .sum();
        entryCounters.add(CounterType.PLUS_ONE_PLUS_ONE, additionalCounters);
    }

    private void applyNextEnchantmentCreatureEntryCounters(GameData gameData, UUID controllerId,
                                                            Permanent permanent,
                                                            List<Permanent> simultaneouslyEntered,
                                                            EntryCounters entryCounters) {
        if (simultaneouslyEntered.isEmpty()) {
            gameData.activeAdditionalCountersForEnchantmentCreatureEntryBatch.clear();
        }
        if (!gameQueryService.isCreature(gameData, permanent)
                || !gameQueryService.isEnchantment(gameData, permanent)) {
            return;
        }

        Integer additionalCounters = gameData.activeAdditionalCountersForEnchantmentCreatureEntryBatch
                .get(controllerId);
        if (additionalCounters == null) {
            List<FloatingContinuousEffect> pending = gameData.floatingEffectsOnPlayer(controllerId,
                    NextControlledEnchantmentCreatureEntryWithAdditionalCountersEffect.class);
            if (pending.isEmpty()) return;
            additionalCounters = 0;
            for (FloatingContinuousEffect floating : pending) {
                additionalCounters += ((NextControlledEnchantmentCreatureEntryWithAdditionalCountersEffect)
                        floating.effect()).count();
                gameData.endFloatingEffect(floating);
            }
            gameData.activeAdditionalCountersForEnchantmentCreatureEntryBatch.put(controllerId,
                    additionalCounters);
        }
        entryCounters.add(CounterType.PLUS_ONE_PLUS_ONE, additionalCounters);
    }

    /**
     * Replacement effect (MTG Rule 614.1c) for Master Biomancer: each other creature the source's
     * controller controls enters with additional +1/+1 counters equal to the source's power and with
     * an extra subtype in addition to its other types. "Other" is implicit — the entering permanent
     * is not on the battlefield yet.
     * <p>
     * The subtype grant is applied even when counters can't be placed (Solemnity), since the two
     * halves of the replacement are independent.
     */
    private void applyControlledCreaturesEnterWithSourcePowerCounters(GameData gameData, UUID controllerId,
                                                                      Permanent permanent,
                                                                      EntryCounters entryCounters) {
        if (!gameQueryService.isCreature(gameData, permanent)) return;

        int additionalCounters = 0;
        for (GameQueryService.ActiveStaticEffect<ControlledCreaturesEnterWithSourcePowerCountersEffect> active
                : gameQueryService.activeStaticEffects(gameData, controllerId,
                ControlledCreaturesEnterWithSourcePowerCountersEffect.class)) {
            ControlledCreaturesEnterWithSourcePowerCountersEffect e = active.effect();
            grantOnEntry(gameData, controllerId, permanent, new GrantSubtypeEffect(e.addedSubtype(), Subjects.target()));
            additionalCounters += Math.max(0, gameQueryService.getEffectivePower(gameData, active.source()));
        }

        entryCounters.add(CounterType.PLUS_ONE_PLUS_ONE, additionalCounters);
    }
}
