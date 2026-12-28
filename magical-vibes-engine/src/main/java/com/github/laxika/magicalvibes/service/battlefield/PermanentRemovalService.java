package com.github.laxika.magicalvibes.service.battlefield;

import com.github.laxika.magicalvibes.model.Destination;
import com.github.laxika.magicalvibes.model.DepartureSnapshot;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.TemporaryGlobalTriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.duration.DurationClock;
import com.github.laxika.magicalvibes.service.effect.DelayedExiledCardReturns;
import com.github.laxika.magicalvibes.service.trigger.pipeline.LeavingComponents;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityStackService;
import com.github.laxika.magicalvibes.service.effect.ConditionContext;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TriggerCause;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityRequest;
import com.github.laxika.magicalvibes.model.Card;
import org.springframework.beans.factory.ObjectProvider;
import com.github.laxika.magicalvibes.service.event.VisualCueService;
import com.github.laxika.magicalvibes.service.effect.LayerSystemService;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.DepartureBatch;
import com.github.laxika.magicalvibes.model.DepartureCause;
import com.github.laxika.magicalvibes.model.DepartureIntent;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.rules.DepartedAttachments;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.rules.ZoneChangeCause;
import com.github.laxika.magicalvibes.model.event.VisualCueType;
import com.github.laxika.magicalvibes.model.action.PendingExileReturn;
import com.github.laxika.magicalvibes.model.effect.ExileAllPermanentsUntilSourceLeavesEffect;
import com.github.laxika.magicalvibes.model.effect.AnimateNoncreatureArtifactsEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PersistReturnEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetCreaturesUntilSourceLeavesEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentUntilSourceLeavesEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.filter.CardIdSetPredicate;
import com.github.laxika.magicalvibes.model.ResolutionResults;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.service.DamagePreventionService;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.aura.AuraAttachmentService;
import com.github.laxika.magicalvibes.service.effect.EffectHandler;
import com.github.laxika.magicalvibes.service.effect.EffectHandlerRegistry;
import com.github.laxika.magicalvibes.service.effect.normalfx.LifeSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.UnattachTriggerSupport;
import com.github.laxika.magicalvibes.service.exile.ExileService;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.library.LibraryShuffleHelper;
import com.github.laxika.magicalvibes.service.trigger.DyingCreatureAttachmentSnapshot;
import com.github.laxika.magicalvibes.service.turn.PhasingService;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import com.github.laxika.magicalvibes.service.trigger.pipeline.ActionEvents;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.EnumSet;
import java.util.Set;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;
import com.github.laxika.magicalvibes.model.effect.CardRevealedInHandEffect;
import com.github.laxika.magicalvibes.model.effect.CardCantBePlayedFromHandEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.model.effect.QueueReflexiveAbilityEffect;
import com.github.laxika.magicalvibes.model.replacement.HeldMove;
import com.github.laxika.magicalvibes.model.replacement.MoveOutcome;
import com.github.laxika.magicalvibes.model.replacement.MoveRider;
import com.github.laxika.magicalvibes.model.replacement.ZoneMoveEvent;
import com.github.laxika.magicalvibes.service.replacement.HeldMoveService;
import com.github.laxika.magicalvibes.service.replacement.ZoneMoveReplacementService;

/**
 * Handles removing permanents from the battlefield and moving them to their destination zones
 * (graveyard, hand, library, or exile). Applies replacement effects (CR 614.6), processes death
 * triggers, handles stolen-creature ownership, and manages related cleanup such as orphaned auras,
 * sacrifice-on-unattach, exile-return-on-leave, and source-linked animations.
 *
 * <p><b>All battlefield removal must go through this service</b> to ensure cross-cutting cleanup
 * is applied consistently. Never call {@code battlefield.remove()} directly from other services.
 */
@Slf4j
@Component
public class PermanentRemovalService {

    /** Undying (CR 702.93a), the ability a permanent with the keyword has once for each instance of it. */
    private static final TriggeredAbility UNDYING_ABILITY = new TriggeredAbility(
            Triggers.dies(ObjectRelation.THIS), PersistReturnEffect.undying());

    /** Persist (CR 702.79a), the ability a permanent with the keyword has once for each instance of it. */
    private static final TriggeredAbility PERSIST_ABILITY = new TriggeredAbility(
            Triggers.dies(ObjectRelation.THIS), new PersistReturnEffect());

    private final GraveyardService graveyardService;
    private final BattlefieldEntryService battlefieldEntryService;
    private final DamagePreventionService damagePreventionService;
    private final AuraAttachmentService auraAttachmentService;
    private final GameQueryService gameQueryService;
    private final ObjectProvider<LayerSystemService> layerSystemServiceProvider;
    private final GameLogService gameLogService;
    private final ExileService exileService;
    private final DurationClock durationClock;
    private final CreatureControlService creatureControlService;
    private final UnattachTriggerSupport unattachTriggerSupport;
    private final LifeSupport lifeSupport;
    private final PlayerInputService playerInputService;
    private final EffectHandlerRegistry effectHandlerRegistry;
    private final PhasingService phasingService;
    private final VisualCueService visualCueService;
    @org.springframework.beans.factory.annotation.Autowired @Lazy
    private com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry interactionHandlerRegistry;
    @org.springframework.beans.factory.annotation.Autowired
    @org.springframework.context.annotation.Lazy
    private com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityStackService triggeredAbilityStackService;
    @org.springframework.beans.factory.annotation.Autowired @Lazy
    private BattlefieldEntryBatchSupport battlefieldEntryBatchSupport;
    @org.springframework.beans.factory.annotation.Autowired @Lazy
    private DepartureService departureService;
    @org.springframework.beans.factory.annotation.Autowired @Lazy
    private ZoneMoveReplacementService zoneMoveReplacementService;

    public PermanentRemovalService(GraveyardService graveyardService,
                                   BattlefieldEntryService battlefieldEntryService,
                                   DamagePreventionService damagePreventionService,
                                   AuraAttachmentService auraAttachmentService,
                                   GameQueryService gameQueryService,
                                   ObjectProvider<LayerSystemService> layerSystemServiceProvider,
                                   GameLogService gameLogService,
                                   ExileService exileService,
                                   @Lazy DurationClock durationClock,
                                   @Lazy CreatureControlService creatureControlService,
                                   UnattachTriggerSupport unattachTriggerSupport,
                                   @Lazy LifeSupport lifeSupport,
                                   @Lazy PlayerInputService playerInputService,
                                   EffectHandlerRegistry effectHandlerRegistry,
                                   PhasingService phasingService,
                                   VisualCueService visualCueService) {
        this.graveyardService = graveyardService;
        this.battlefieldEntryService = battlefieldEntryService;
        this.damagePreventionService = damagePreventionService;
        this.auraAttachmentService = auraAttachmentService;
        this.gameQueryService = gameQueryService;
        this.layerSystemServiceProvider = layerSystemServiceProvider;
        this.gameLogService = gameLogService;
        this.exileService = exileService;
        this.durationClock = durationClock;
        this.creatureControlService = creatureControlService;
        this.unattachTriggerSupport = unattachTriggerSupport;
        this.lifeSupport = lifeSupport;
        this.playerInputService = playerInputService;
        this.effectHandlerRegistry = effectHandlerRegistry;
        this.phasingService = phasingService;
        this.visualCueService = visualCueService;
    }

    /**
     * Opens a scope in which permanents leave the battlefield together (CR 603.2c). The outermost one is an isolated
     * rules event batch, matched as it ends even inside a resolving effect's batch, while the snapshots of what left
     * are still published (CR 603.10a). Inside a simultaneous event's batch
     * ({@link GameData#beginSimultaneousEventBatch}) it joins that batch instead, since they leave in the same event as
     * what the event's other steps move; its snapshots are then held until that batch is matched
     * ({@link GameData#holdLeaveSnapshots}).
     */
    public void beginPermanentLeaveBatch(GameData gameData) {
        if (gameData.permanentLeaveNotificationDepth == 0) {
            gameData.permanentLeaveBatchJoined = gameData.rulesEvents.isJoinableBatchOpen();
            if (gameData.permanentLeaveBatchJoined) {
                gameData.rulesEvents.beginBatch();
            } else {
                gameData.rulesEvents.beginIsolatedBatch();
            }
        } else {
            gameData.rulesEvents.beginBatch();
        }
        gameData.permanentLeaveNotificationDepth++;
        holdExileReturns(gameData);
    }

    public void endPermanentLeaveBatch(GameData gameData) {
        if (gameData.permanentLeaveNotificationDepth <= 0) {
            return;
        }
        gameData.permanentLeaveNotificationDepth--;
        if (gameData.permanentLeaveNotificationDepth > 0) {
            gameData.rulesEvents.endBatch();
        } else if (gameData.permanentLeaveBatchJoined) {
            gameData.permanentLeaveBatchJoined = false;
            gameData.holdLeaveSnapshots();
            gameData.rulesEvents.endBatch();
        } else {
            gameData.rulesEvents.endIsolatedBatch();
        }
        releaseExileReturns(gameData);
    }

    /**
     * Puts {@code target} into {@code destination} as a one-permanent {@link DepartureBatch}.
     *
     * @return {@code true} if it went there; {@code false} if it stayed, or was exiled instead (CR 614.6)
     */
    public boolean removePermanentTo(GameData gameData, Permanent target, Destination destination) {
        return departAlone(gameData, new DepartureIntent(target.getId(), DepartureCause.OTHER, destination))
                == destination.zone();
    }

    /** {@link #removePermanentTo} its owner's hand. */
    public boolean removePermanentToHand(GameData gameData, Permanent target) {
        return removePermanentTo(gameData, target, Destination.hand());
    }

    /** {@link #removePermanentTo} exile. */
    public boolean removePermanentToExile(GameData gameData, Permanent target) {
        return removePermanentTo(gameData, target, Destination.exile());
    }

    /** Puts {@code target} into its owner's graveyard; returns whether it left the battlefield, wherever it went. */
    public boolean removePermanentToGraveyard(GameData gameData, Permanent target) {
        return departAlone(gameData, new DepartureIntent(target.getId(), DepartureCause.OTHER)) != null;
    }

    /**
     * Records on {@code permanent} how many Auras and Equipment are attached to it right now, so
     * a snapshot taken before it leaves can later answer "as long as it is equipped" from last-known
     * information (CR 608.2h).
     */
    public void recordLastKnownAttachmentCounts(GameData gameData, Permanent permanent) {
        final int[] attachmentCounts = {0, 0};
        gameData.forEachPermanent((owner, attachment) -> {
            if (!permanent.getId().equals(attachment.getAttachedTo())) return;
            if (gameQueryService.hasEffectiveSubtype(gameData, attachment, CardSubtype.AURA)) attachmentCounts[0]++;
            if (gameQueryService.hasEffectiveSubtype(gameData, attachment, CardSubtype.EQUIPMENT)) attachmentCounts[1]++;
        });
        permanent.setLastKnownAuraCount(attachmentCounts[0]);
        permanent.setLastKnownEquipmentCount(attachmentCounts[1]);
    }

    /**
     * Its controller sacrifices {@code target} (CR 701.21a) as a one-permanent {@link DepartureBatch}, and has
     * sacrificed a permanent ({@link ActionEvents#sacrificed}) when it left.
     *
     * @return {@code true} if it left the battlefield
     */
    public boolean sacrificePermanentToGraveyard(GameData gameData, Permanent target) {
        UUID controllerId = gameQueryService.findPermanentController(gameData, target.getId());
        DepartureIntent intent = DepartureIntent.sacrifice(target.getId());
        boolean removed = departAlone(gameData, intent) != null;
        if (removed) {
            ActionEvents.sacrificed(gameData, controllerId, target.getCard());
        }
        return removed;
    }

    /**
     * Performs {@code intent} as a {@link DepartureBatch} of its own through {@link DepartureService#departNow}.
     *
     * @return the zone it left for, or {@code null} if it stayed
     */
    private Zone departAlone(GameData gameData, DepartureIntent intent) {
        Zone[] leftFor = {null};
        departureService.departNow(gameData, DepartureBatch.of(List.of(intent)),
                DepartureService.Hooks.afterEach((departed, permanent, snapshot, zone) -> leftFor[0] = zone));
        return leftFor[0];
    }

    /**
     * Performs one intent of a {@link DepartureBatch} (see {@link DepartureService}): moves {@code target} off the
     * battlefield to where its one outcome sends it. With several {@code outcomes} its controller wasn't asked, so its
     * cards are held outside every zone until they have chosen ({@link HeldMoveService}), and then {@link #arrive}.
     *
     * @return the zone it left for, or {@code null} if it stayed on the battlefield; of a held one, a zone it can go to
     */
    public Zone depart(GameData gameData, Permanent target, DepartureIntent intent, List<MoveOutcome> outcomes) {
        if (!canDepart(gameData, target, intent)) {
            return null;
        }
        ZoneChangeCause previousCause = gameData.rulesEvents.setCause(target.getId(), ZoneChangeCause.of(intent.cause()));
        try {
            Zone leftFor = leave(gameData, target, intent, outcomes);
            if (leftFor != null) {
                emitLeaveCue(gameData, target, intent);
            }
            return leftFor;
        } finally {
            gameData.rulesEvents.restoreCause(target.getId(), previousCause);
        }
    }

    /**
     * What can become of {@code target} when it is put into {@code destination} from the battlefield, once replacement
     * effects have changed where it goes (CR 616.1): one outcome when no choice could matter. Changes nothing. What
     * replaces a move to exile is applied as the cards arrive there.
     */
    public List<MoveOutcome> moveOutcomes(GameData gameData, Permanent target, Destination destination) {
        if (destination instanceof Destination.Exile) {
            return List.of(new MoveOutcome("0", GameText.empty(), destination, List.of()));
        }
        UUID controllerId = gameData.leavingTogether.containsKey(target.getId())
                ? gameData.controllerAsItLeft(target.getId())
                : gameQueryService.findPermanentController(gameData, target.getId());
        UUID ownerId = destination instanceof Destination.Graveyard graveyard && graveyard.playerId() != null
                ? graveyard.playerId() : resolvePermanentOwner(gameData, target, controllerId);
        return zoneMoveReplacementService.outcomes(gameData,
                ZoneMoveEvent.ofPermanent(target, ownerId, controllerId, destination));
    }

    /**
     * Whether {@code intent} can touch {@code target} at all: its controller's own effects may be unable to destroy,
     * sacrifice or exile it, and triggered abilities may be unable to sacrifice or exile creature tokens. Neither
     * stops a move to a hand or library.
     */
    public boolean canDepart(GameData gameData, Permanent target, DepartureIntent intent) {
        if (intent.cause() == DepartureCause.SACRIFICE) {
            return canBeSacrificedOrExiled(gameData, target);
        }
        if (intent.destination() instanceof Destination.Exile) {
            return canBeSacrificedOrExiled(gameData, target);
        }
        return intent.cause() != DepartureCause.DESTROY
                || !gameQueryService.cantBeAffectedByOwnEffects(gameData, target, gameData.causingControllerId());
    }

    private boolean canBeSacrificedOrExiled(GameData gameData, Permanent target) {
        return canBeSacrificedOrExiled(gameQueryService, gameData, target);
    }

    /** Whether what is moving {@code target} now can sacrifice it or put it into exile. */
    public static boolean canBeSacrificedOrExiled(GameQueryService gameQueryService, GameData gameData,
                                                  Permanent target) {
        return gameQueryService.triggeredAbilityCanMoveCreatureToken(gameData, target)
                && !gameQueryService.cantBeAffectedByOwnEffects(gameData, target, gameData.causingControllerId());
    }

    /**
     * Moves a permanent to its graveyard as the result of destruction after the caller has
     * applied destruction-specific replacement checks such as indestructible and regeneration.
     */
    public boolean destroyPermanentToGraveyard(GameData gameData, Permanent target) {
        return departAlone(gameData, DepartureIntent.destroyAfterDestructionReplacements(target.getId())) != null;
    }

    /**
     * Moves {@code target} off the battlefield to where its one outcome sends it, or holds it.
     *
     * @return the zone it left for, or {@code null} if it wasn't on the battlefield
     */
    private Zone leave(GameData gameData, Permanent target, DepartureIntent intent, List<MoveOutcome> outcomes) {
        // Until a held one arrives, its departure names a zone it can go to, never the graveyard while another is left.
        Zone leavesFor = outcomes.getFirst().destination().zone();
        gameData.rulesEvents.beginBatch();
        try {
            // Taken before it leaves, while the effect that makes it a token still applies.
            boolean effectMadeToken = markDynamicToken(gameData, target);
            if (intent.toGraveyard()) {
                snapshotEffectiveSubtypes(gameData, target);
            }
            boolean deathTriggersSuppressed = gameQueryService.areCreatureDeathTriggersSuppressed(gameData, target);
            Optional<RemovedPermanentInfo> removed =
                    removeFromBattlefield(gameData, target, leavesFor);
            if (removed.isEmpty()) {
                return null;
            }
            UUID controllerId = removed.get().controllerId();
            UUID ownerId = intent.destination() instanceof Destination.Graveyard graveyard
                    && graveyard.playerId() != null ? graveyard.playerId() : removed.get().ownerId();
            HeldMove.Departed departed = new HeldMove.Departed(target,
                    gameData.leavingTogether.get(target.getId()), intent.destination(), effectMadeToken,
                    deathTriggersSuppressed);
            if (outcomes.size() == 1) {
                placeAndTrigger(gameData, departed, ownerId, controllerId, outcomes.getFirst());
            } else {
                gameData.rulesEvents.awaitArrival(target.getOriginalCard().getId());
                gameData.heldMoves.add(new HeldMove(target.getOriginalCard(), ownerId, controllerId,
                        intent.destination().zone(), outcomes, null, departed));
            }
            handleExileReturnOnLeave(gameData, target, controllerId, removed.get().hadPrintedAbilities());
            return leavesFor;
        } finally {
            gameData.rulesEvents.endBatch();
        }
    }

    /** Puts the cards of the permanent {@code held} describes where its controller, who has now chosen, sends them. */
    public void arrive(GameData gameData, HeldMove held) {
        HeldMove.Departed departed = held.departed();
        UUID permanentId = departed.permanent().getId();
        gameData.leavingTogether.put(permanentId, departed.snapshot());
        gameData.rulesEvents.beginBatch();
        try {
            placeAndTrigger(gameData, departed, held.ownerId(), departed.snapshot().controllerId(), held.chosen());
            // A commander on its way to a hand or library waits once more, for its owner (CR 903.9b).
            if (gameData.heldMoves.stream().noneMatch(other -> other.card().getId().equals(held.card().getId()))) {
                gameData.rulesEvents.departureSettled(held.card().getId(), held.chosen().destination().zone());
            }
        } finally {
            gameData.rulesEvents.endBatch();
            gameData.leavingTogether.remove(permanentId);
        }
    }

    /** {@link #placeDeparted}, with the persist and undying of a permanent that died. */
    private void placeAndTrigger(GameData gameData, HeldMove.Departed departed, UUID ownerId, UUID controllerId,
                                 MoveOutcome outcome) {
        Permanent target = departed.permanent();
        if (!placeDeparted(gameData, target, ownerId, controllerId, departed.intended(), outcome,
                departed.effectMadeToken())) {
            return;
        }
        DepartureSnapshot leaving = departed.snapshot();
        if (!departed.deathTriggersSuppressed()) {
            collectUndyingTrigger(gameData, target, controllerId,
                    leaving.triggerKeywordInstances().getOrDefault(Keyword.UNDYING, 0), leaving.creature());
            collectPersistTriggers(gameData, target, controllerId,
                    leaving.triggerKeywordInstances().getOrDefault(Keyword.PERSIST, 0), leaving.creature());
        }
        recordEnchantedPermanentDeparture(gameData, target.getId(), controllerId);
    }

    /**
     * Puts the cards that represented {@code target}, which has just left the battlefield, where {@code outcome} sends
     * them, every component of a melded or merged permanent alike (CR 713.8d, 731.3d), and does what else it does.
     *
     * @return whether a card was put into a graveyard
     */
    public boolean placeDeparted(GameData gameData, Permanent target, UUID ownerId, UUID controllerId,
                                 Destination intended, MoveOutcome outcome, boolean effectMadeToken) {
        if (outcome.destination() instanceof Destination.Unplaced) {
            return false;
        }
        List<Card> cards = target.cardsLeavingBattlefield();
        boolean replaced = !outcome.destination().equals(intended);
        if (replaced) {
            for (Card card : cards) {
                gameData.endExileInsteadOfGraveyard(card.getId());
                gameLogService.append(gameData, ZoneMoveReplacementService.logLine(card, intended.zone(), outcome));
            }
        }
        boolean died = placeCards(gameData, target, cards, ownerId, outcome, effectMadeToken);
        if (replaced && outcome.destination().equals(Destination.libraryToShuffle())) {
            LibraryShuffleHelper.shuffleLibrary(gameData, ownerId);
        }
        applyRiders(gameData, target, controllerId, outcome);
        return died;
    }

    /** What {@code outcome} does besides moving {@code target}'s cards, once for the permanent. */
    private void applyRiders(GameData gameData, Permanent target, UUID controllerId, MoveOutcome outcome) {
        for (MoveRider rider : outcome.riders()) {
            switch (rider) {
                case MoveRider.ExtraTurn ignored -> {
                    gameData.addExtraTurn(controllerId);
                    gameLogService.append(gameData, GameLog.text(gameData.playerIdToName.get(controllerId)
                            + " takes an extra turn after this one."));
                }
                case MoveRider.LifeLoss loss ->
                        lifeSupport.applyLifeLoss(gameData, controllerId, loss.amount(), loss.sourceName());
                case MoveRider.OpponentReplacement replacement -> applyOpponentReplacement(gameData, target,
                        replacement, outcome.destination() instanceof Destination.Exile);
                case MoveRider.ReturnAtNextEndStep ignored -> returnAtNextEndStep(gameData, target, controllerId);
                case MoveRider.Counters ignored -> { }
                case MoveRider.Revealed ignored -> { }
                case MoveRider.InHandUntilOwnersNextTurn ignored -> { }
                case MoveRider.Rebound ignored -> throw onlyOfASpell(rider);
                case MoveRider.Plotted ignored -> throw onlyOfASpell(rider);
                case MoveRider.ReturnToHandAtNextEndStep ignored -> throw onlyOfASpell(rider);
            }
        }
    }

    private static IllegalStateException onlyOfASpell(MoveRider rider) {
        return new IllegalStateException("Only a spell's card is moved with " + rider);
    }

    private void returnAtNextEndStep(GameData gameData, Permanent target, UUID controllerId) {
        for (Card card : target.cardsLeavingBattlefield()) {
            if (!isToken(gameData, card) && gameData.findExiledCard(card.getId()) != null) {
                gameData.addDelayedAbility(TemporaryGlobalTriggeredAbility.atNextStep(
                        controllerId, card,
                        new TriggeredAbility(Triggers.endStep(ActivePlayer.ANY),
                                new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.EXILE))),
                        null, null, null,
                        DelayedExiledCardReturns.exiled(gameData, List.of(card.getId()))));
            }
        }
    }

    /**
     * Puts {@code cards}, which represented {@code target}, where {@code outcome} sends them. A token goes to a hand,
     * exile or command zone and ceases to exist at the next state-based check (CR 111.7), but is never put into a
     * library, whose cards are counted, ordered and drawn before that. A card that was a token only by a continuous
     * effect isn't put into exile either: the effects that return exiled cards tell tokens by their card. Both wait
     * in {@link GameData#tokensAwaitingCease} for that check.
     *
     * @return whether they were put into a graveyard
     */
    private boolean placeCards(GameData gameData, Permanent target, List<Card> cards, UUID ownerId,
                               MoveOutcome outcome, boolean effectMadeToken) {
        Destination destination = outcome.destination();
        if (effectMadeToken && (destination instanceof Destination.Exile || destination instanceof Destination.Library)) {
            clearDynamicToken(gameData, target);
            gameData.tokensAwaitingCease.addAll(cards);
            return false;
        }
        switch (destination) {
            case Destination.Graveyard ignored -> {
                cards.forEach(card -> graveyardService.putIntoGraveyard(gameData,
                        ownerOfComponent(gameData, target, card, ownerId), card));
                if (target.isMergedByMutation()) {
                    queueComponentOrders(gameData, cards, ownerId, Zone.GRAVEYARD, null);
                }
            }
            case Destination.Hand ignored -> cards.forEach(card -> {
                UUID cardOwnerId = ownerOfComponent(gameData, target, card, ownerId);
                gameData.addCardToHand(cardOwnerId, card);
                outcome.riders(MoveRider.InHandUntilOwnersNextTurn.class)
                        .forEach(rider -> markInHandUntilOwnersNextTurn(gameData, cardOwnerId, card, rider));
            });
            case Destination.CommandZone ignored -> cards.forEach(card -> gameData.playerCommandZones
                    .computeIfAbsent(ownerOfComponent(gameData, target, card, ownerId), id -> new ArrayList<>())
                    .add(card));
            case Destination.Exile exile -> cards.forEach(card -> {
                UUID cardOwnerId = ownerOfComponent(gameData, target, card, ownerId);
                if (exile.faceDown()) {
                    exileService.exileCardFaceDown(gameData, cardOwnerId, card, exile.exiledWithId());
                } else if (exile.exiledWithId() != null) {
                    exileService.exileCard(gameData, cardOwnerId, card, exile.exiledWithId());
                } else {
                    exileService.exileCard(gameData, cardOwnerId, card);
                }
                outcome.riders(MoveRider.Counters.class).forEach(counters ->
                        gameData.addExiledCardCounters(card.getId(), counters.type(), counters.count()));
            });
            case Destination.Library library -> placeInLibrary(gameData, target, cards, ownerId, library);
            case Destination.Unplaced ignored ->
                    throw new IllegalArgumentException("Its cards aren't placed here: " + destination);
        }
        return destination instanceof Destination.Graveyard;
    }

    private UUID ownerOfComponent(GameData gameData, Permanent target, Card card, UUID permanentOwnerId) {
        return card.getId().equals(target.getOriginalCard().getId())
                ? permanentOwnerId : ownerOfCard(gameData, card, permanentOwnerId);
    }

    /**
     * Puts the nontoken {@code cards} together at one place of their owners' libraries, each owner ordering theirs.
     * The tokens among them wait in {@link GameData#tokensAwaitingCease} instead.
     */
    private void placeInLibrary(GameData gameData, Permanent target, List<Card> cards, UUID ownerId,
                                Destination.Library destination) {
        Map<UUID, List<Card>> cardsByOwner = new LinkedHashMap<>();
        for (Card card : cards) {
            if (isToken(gameData, card)) {
                gameData.tokensAwaitingCease.add(card);
            } else {
                cardsByOwner.computeIfAbsent(ownerOfComponent(gameData, target, card, ownerId),
                        ignored -> new ArrayList<>()).add(card);
            }
        }
        boolean fromTop = destination.position() == Destination.Library.Position.FROM_TOP;
        cardsByOwner.forEach((cardOwnerId, owned) -> {
            List<Card> library = gameData.playerDecks.get(cardOwnerId);
            library.addAll(fromTop ? Math.min(destination.index(), library.size()) : library.size(), owned);
        });
        if (destination.position() != Destination.Library.Position.ANYWHERE) {
            queueComponentOrders(gameData, cards, ownerId, Zone.LIBRARY, fromTop ? destination.index() : null);
        }
    }

    /** Asks {@code target}'s controller which of {@code outcomes} happens before it leaves the battlefield (CR 616.1). */
    public void askMoveOutcome(GameData gameData, Permanent target, List<MoveOutcome> outcomes,
                               boolean inDepartureBatch) {
        zoneMoveReplacementService.ask(gameData, gameQueryService.findPermanentController(gameData, target.getId()),
                target.getId(), new ChoiceContext.ZoneMoveChoice(new ChoiceContext.ZoneMoveChoice.Subject.OfPermanent(
                        target.getId(), inDepartureBatch), outcomes),
                GameText.builder().text("Choose which replacement effect applies to ")
                        .ref(FaceDownVisibility.ref(gameData, target)).text(" dying.").build());
    }

    /**
     * Whether putting {@code permanent} into a graveyard from the battlefield needs its controller's answer first
     * (CR 616.1). The departure batch asks exactly these. Changes nothing.
     */
    public boolean hasDeathReplacementQuestion(GameData gameData, Permanent permanent) {
        return moveOutcomes(gameData, permanent, Destination.graveyard()).size() > 1;
    }

    /**
     * CR 616.1 for deaths a resolving effect causes: while that effect has changed nothing yet
     * ({@link GameData#deathReplacementsCanRerunEffect}), asks each controller of a permanent in {@code dying} whose
     * replacements have several outcomes which one happens, in APNAP order, then stops the effect with
     * {@link DeathReplacementChoicePending} so it is resolved again once every answer is in. The permanents stay on
     * the battlefield until then, and the rerun's deaths consume the answers. Does nothing when no such choice is
     * needed or the effect has already changed the game.
     */
    public void askDeathReplacementsBeforeRemoval(GameData gameData, List<Permanent> dying) {
        if (!gameData.deathReplacementsCanRerunEffect) {
            return;
        }
        boolean prompted = false;
        for (Permanent permanent : inApnapOrder(gameData, dying)) {
            if (gameData.chosenDeathReplacementsForRerun.containsKey(permanent.getId())) {
                continue;
            }
            List<MoveOutcome> outcomes = moveOutcomes(gameData, permanent, Destination.graveyard());
            if (outcomes.size() > 1) {
                askMoveOutcome(gameData, permanent, outcomes, false);
                prompted = true;
            }
        }
        if (prompted) {
            gameData.deathReplacementsCanRerunEffect = false;
            gameData.rerunCurrentEffectAfterInteraction = true;
            throw new DeathReplacementChoicePending();
        }
    }

    /**
     * Returns {@code true} while a death replacement asked ahead of a stopped effect or choice
     * completion (see {@link #askDeathReplacementsBeforeRemoval}), or a question of the pending departure batch
     * (see {@link DepartureService#depart}), is still waiting for its answer.
     */
    public boolean awaitsDeathReplacementChoiceBeforeRerun(GameData gameData) {
        PendingInteraction.ColorChoice active = gameData.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        return gameData.pendingDepartureBatch != null && gameData.pendingDepartureBatch.isAwaitingAnswer()
                || isRerunDeathReplacementChoice(active)
                || gameData.pendingInteractions.stream().anyMatch(PermanentRemovalService::isRerunDeathReplacementChoice);
    }

    private static boolean isRerunDeathReplacementChoice(PendingInteraction interaction) {
        return interaction instanceof PendingInteraction.ColorChoice choice
                && choice.context() instanceof ChoiceContext.ZoneMoveChoice move
                && move.subject() instanceof ChoiceContext.ZoneMoveChoice.Subject.OfPermanent permanent
                && !permanent.inDepartureBatch();
    }

    private List<Permanent> inApnapOrder(GameData gameData, List<Permanent> permanents) {
        int playerCount = gameData.orderedPlayerIds.size();
        int activeIndex = Math.max(0, gameData.orderedPlayerIds.indexOf(gameData.activePlayerId));
        List<Permanent> apnapOrder = new ArrayList<>(permanents);
        apnapOrder.sort(java.util.Comparator.comparingInt(permanent -> Math.floorMod(gameData.orderedPlayerIds
                .indexOf(gameQueryService.findPermanentController(gameData, permanent.getId())) - activeIndex,
                playerCount)));
        return apnapOrder;
    }

    /**
     * Records {@code chosen}, what becomes of the permanent {@code permanentId}, asked ahead of a stopped effect
     * or choice completion (see {@link #askDeathReplacementsBeforeRemoval}), for its rerun to consume. A choice
     * asked for a departure batch is answered through {@link DepartureService#recordOutcome} instead.
     */
    public void recordOutcomeForRerun(GameData gameData, UUID permanentId, MoveOutcome chosen) {
        if (gameData.pendingDeathReplacementChoiceReplay == null) {
            // The effect waiting on this answer was parked to resolve again; it must not rerun twice.
            // A stopped choice completion is completed again instead and leaves the parked effect alone.
            gameData.rerunCurrentEffectAfterInteraction = false;
        }
        Permanent target = gameQueryService.findPermanentById(gameData, permanentId);
        if (target == null) {
            return;
        }
        gameLogService.append(gameData, choiceLogLine(target.getCard(), chosen));
        gameData.chosenDeathReplacementsForRerun.put(target.getId(), chosen);
    }

    /**
     * The public log line of a replacement choice: the chosen option's label as {@link GameText}, so a
     * face-down source it names is named only to who could look at it, never the string the chooser was shown.
     */
    static GameLogEntry choiceLogLine(Card moving, MoveOutcome chosen) {
        return GameLog.builder().card(moving).text(": its controller chooses \"").text(chosen.label())
                .text("\" as the replacement effect.").build();
    }

    /**
     * What an opponent's "exile it instead" does besides exiling {@code dying}: life for its controller, then its
     * effect, unless that is an ability that triggers "when you do" and the creature wasn't {@code exiled} after all.
     */
    private void applyOpponentReplacement(GameData gameData, Permanent dying,
                                          MoveRider.OpponentReplacement replacement, boolean exiled) {
        if (replacement.effect().lifeGainOnExile() > 0) {
            lifeSupport.applyGainLife(gameData, replacement.controllerId(),
                    replacement.effect().lifeGainOnExile(), replacement.sourceCard().getName());
        }
        CardEffect effect = replacement.effect().whenExiledEffect();
        boolean asked = effect instanceof UnlessPaysEffect || effect instanceof MayEffect;
        if (effect == null || !exiled && (asked || effect instanceof QueueReflexiveAbilityEffect)) {
            return;
        }
        if (asked) {
            // "When you do, you may pay {2}. If you do, …" (Valentin, Dean of the Vein): a reflexive ability the
            // replacement made (CR 603.12), its "you may" asked as it resolves (CR 603.5).
            StackEntry reflexive = TriggeredAbilityStackService.madeAbility(replacement.sourceCard(),
                    replacement.controllerId(), replacement.sourceCard().getName() + "'s ability",
                    List.of(effect), 0, replacement.sourcePermanentId());
            reflexive.setNonTargeting(true);
            triggeredAbilityStackService.putMade(gameData, reflexive);
            return;
        }
        EffectHandler handler = effectHandlerRegistry.getHandler(effect);
        if (handler == null) {
            log.warn("No handler for opponent-exile rider: {}", effect.getClass().getSimpleName());
            return;
        }
        // The replacement's own record, never put on the stack: its rider makes the "when you do" ability.
        StackEntry carrier = StackEntry.carrier(replacement.sourceCard(), replacement.controllerId(),
                replacement.sourceCard().getName() + "'s replacement effect", new ArrayList<>(List.of(effect)), 0,
                replacement.sourcePermanentId());
        carrier.setEventValue(Math.max(0, dying.getLastKnownPower() == null ? 0 : dying.getLastKnownPower()));
        handler.resolve(gameData, carrier, effect);
    }

    /**
     * The abilities other permanents grant {@code permanent} that trigger on its own zone change, as they were
     * before the first member of a simultaneous event left the battlefield.
     */
    private List<TriggeredAbility> grantedZoneChangeAbilities(GameData gameData, Permanent permanent) {
        return gameData.leavingTogether.get(permanent.getId()).grantedZoneChangeAbilities();
    }

    /** {@code permanent} as it was before the event it is leaving in. */
    private static Permanent snapshotOfLeaving(GameData gameData, Permanent permanent) {
        return gameData.leavingTogether.get(permanent.getId()).permanent();
    }

    /**
     * "That land", "that creature": a permanent an ability triggered on that leaves the battlefield before the ability
     * resolves is read as it last existed there (CR 608.2h), its types and subtypes included.
     */
    private static void rememberLastKnownTriggeringPermanent(StackEntry entry, Permanent target, Card lastKnownCard) {
        if (target.getId().equals(entry.getTriggeringPermanentId())) {
            entry.setTriggeringPermanentLastKnownCard(lastKnownCard);
        }
    }

    void snapshotEffectiveSubtypes(GameData gameData, Permanent permanent) {
        Set<CardSubtype> subtypes = gameQueryService.withQueryScope(gameData, () -> {
            Set<CardSubtype> effective = java.util.EnumSet.noneOf(CardSubtype.class);
            for (CardSubtype subtype : CardSubtype.values()) {
                if (gameQueryService.hasEffectiveSubtype(gameData, permanent, subtype)) {
                    effective.add(subtype);
                }
            }
            return Set.copyOf(effective);
        });
        permanent.setLastKnownSubtypes(subtypes);
    }

    private void markInHandUntilOwnersNextTurn(GameData gameData, UUID ownerId, Card card,
                                               MoveRider.InHandUntilOwnersNextTurn rider) {
        if (gameData.playerHands.getOrDefault(ownerId, List.of()).stream()
                .noneMatch(held -> held.getId().equals(card.getId()))) {
            return;
        }
        if (rider.revealed()) {
            gameData.addFloatingEffect(FloatingContinuousEffect.onCard(rider.sourceName(), rider.sourceId(), ownerId,
                    new CardRevealedInHandEffect(), card.getId(), Zone.HAND, Duration.UNTIL_YOUR_NEXT_TURN));
        }
        if (rider.unplayable()) {
            gameData.addFloatingEffect(FloatingContinuousEffect.onCard(rider.sourceName(), rider.sourceId(), ownerId,
                    new CardCantBePlayedFromHandEffect(), card.getId(), Zone.HAND, Duration.UNTIL_YOUR_NEXT_TURN));
        }
    }

    /**
     * Exiles a permanent whose entry was replaced by "exile it instead" while it was being placed
     * (an Upgrade permanent with no artifact to cover). It never entered the battlefield, so no
     * leaves-the-battlefield event happens and nothing counts it as exiled from the battlefield.
     *
     * @return {@code true} if the permanent was found on a battlefield and exiled
     */
    public boolean exileInsteadOfEntering(GameData gameData, Permanent target) {
        for (UUID playerId : gameData.orderedPlayerIds) {
            List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
            if (battlefield == null || !battlefield.remove(target)) {
                continue;
            }
            gameData.rulesEvents.retractEntry(target.getId());
            Card physicalCard = target.getOriginalCard();
            if (!physicalCard.isToken()) {
                exileService.exileCard(gameData, ownerOfCard(gameData, physicalCard, playerId), physicalCard);
            }
            return true;
        }
        return false;
    }

    /**
     * Puts every permanent in {@code permanents} on the bottom of its owner's library as one event, then runs the one
     * {@link #removeOrphanedAuras} pass the whole sweep needs.
     *
     * @return the permanents that were actually put there, in the given order
     */
    public List<Permanent> removeAllToLibraryBottom(GameData gameData, List<Permanent> permanents) {
        List<Permanent> moved = new ArrayList<>();
        departureService.departNow(gameData, DepartureBatch.moving(permanents, Destination.libraryBottom()),
                DepartureService.Hooks.afterEach((intent, permanent, snapshot, leftFor) -> {
                    if (leftFor == Zone.LIBRARY) {
                        moved.add(permanent);
                    }
                }));
        removeOrphanedAuras(gameData);
        return moved;
    }

    /**
     * Shuffles {@code target} into its owner's library, which is shuffled even when it was exiled instead
     * (CR 701.24c).
     *
     * @return {@code true} if it went to the library
     */
    public boolean shufflePermanentIntoOwnerLibrary(GameData gameData, Permanent target) {
        return !shufflePermanentsIntoOwnersLibraries(gameData, List.of(target)).isEmpty();
    }

    /**
     * {@link #shufflePermanentIntoOwnerLibrary} for each of {@code targets}, which leave the battlefield as one event.
     *
     * @return those that went to a library
     */
    public List<Permanent> shufflePermanentsIntoOwnersLibraries(GameData gameData, List<Permanent> targets) {
        List<UUID> ownerIds = targets.stream().map(target -> gameData.defaultControllerOf(target.getId())).toList();
        List<Permanent> arrived = new ArrayList<>();
        departureService.departNow(gameData, DepartureBatch.moving(targets, Destination.libraryToShuffle()),
                DepartureService.Hooks.afterEach((intent, permanent, snapshot, leftFor) -> {
                    if (leftFor == Zone.LIBRARY) {
                        arrived.add(permanent);
                    }
                }));
        ownerIds.forEach(ownerId -> LibraryShuffleHelper.shuffleLibrary(gameData, ownerId));
        return arrived;
    }

    /**
     * Removes all auras whose enchanted permanent is no longer on the battlefield. An Aura whose move to the
     * graveyard has a CR 616.1 question ({@link #hasDeathReplacementQuestion}) stays: it can't be asked here, so
     * the state-based check puts it into the graveyard in its departure batch (CR 704.5m), which asks first.
     *
     * @param gameData the current game state
     * @return {@code true} if any attachment changed (the SBA loop must re-check)
     */
    public boolean removeOrphanedAuras(GameData gameData) {
        if (gameData.effectResolutionDepth > 0 || gameData.deferPlayerLossCheck) {
            return false;
        }
        var result = auraAttachmentService.removeOrphanedAuras(gameData,
                aura -> hasDeathReplacementQuestion(gameData, aura));
        holdExileReturns(gameData);
        for (var removal : result.removals()) {
            emitLeaveCue(gameData, removal.permanent(), VisualCueType.DIED, VisualCueService.Source.none());
            handleExileReturnOnLeave(gameData, removal.permanent(), removal.controllerId(), true);
        }
        releaseExileReturns(gameData);
        return result.anyChange();
    }

    /**
     * The Auras the attachment sweeps would put into a graveyard (CR 704.5m) but leave on the battlefield because
     * that move has a CR 616.1 question ({@link #hasDeathReplacementQuestion}): the state-based check departs them
     * in its batch, which asks before they leave. Changes nothing.
     */
    public List<Permanent> aurasLeftForStateBasedDepartures(GameData gameData) {
        return gameQueryService.withQueryScope(gameData, () ->
                auraAttachmentService.aurasPutIntoGraveyardByAttachmentSweeps(gameData).stream()
                        .filter(aura -> hasDeathReplacementQuestion(gameData, aura))
                        .toList());
    }

    /**
     * State-based attachment legality (CR 704.5m for Auras, CR 704.5n for Equipment and Fortifications): puts illegally attached auras into
     * their owners' graveyards and unattaches illegally attached equipment. An Aura whose move to the graveyard
     * has a CR 616.1 question is left for the state-based departure batch, as in {@link #removeOrphanedAuras}.
     *
     * @return {@code true} if any attachment changed (the SBA loop must re-check)
     */
    public boolean enforceAttachmentLegality(GameData gameData) {
        var result = auraAttachmentService.enforceAttachmentLegality(gameData,
                aura -> hasDeathReplacementQuestion(gameData, aura));
        holdExileReturns(gameData);
        for (var removal : result.removals()) {
            emitLeaveCue(gameData, removal.permanent(), VisualCueType.DIED, VisualCueService.Source.none());
            handleExileReturnOnLeave(gameData, removal.permanent(), removal.controllerId(), true);
        }
        releaseExileReturns(gameData);
        return result.anyChange();
    }

    /**
     * Attempts to destroy a permanent, respecting indestructible and regeneration.
     * If destroyed, the permanent is sent to the graveyard and orphaned auras are cleaned up.
     *
     * @param gameData the current game state
     * @param target   the permanent to destroy
     * @return {@code true} if the permanent was destroyed, {@code false} if it survived
     *         (indestructible or regenerated)
     */
    public boolean tryDestroyPermanent(GameData gameData, Permanent target) {
        return tryDestroyPermanent(gameData, target, false);
    }

    /**
     * Attempts to destroy a permanent, respecting indestructible and optionally bypassing
     * regeneration (e.g. "destroy target creature. It can't be regenerated.").
     * If destroyed, the permanent is sent to the graveyard and orphaned auras are cleaned up.
     *
     * @param gameData            the current game state
     * @param target              the permanent to destroy
     * @param cannotBeRegenerated if {@code true}, regeneration shields are ignored
     * @return {@code true} if the permanent was destroyed, {@code false} if it survived
     */
    public boolean tryDestroyPermanent(GameData gameData, Permanent target, boolean cannotBeRegenerated) {
        return tryDestroyPermanent(gameData, target, cannotBeRegenerated, true);
    }

    /** Allows a resolving effect to reattach an Aura before orphaned attachments are cleaned up. */
    public boolean tryDestroyPermanent(GameData gameData, Permanent target, boolean cannotBeRegenerated,
                                       boolean cleanUpAttachments) {
        try {
            return destroyPermanent(gameData, target, cannotBeRegenerated, cleanUpAttachments);
        } finally {
            // Indestructible, shield counters and regeneration change the game without removing
            // anything, so a later death of the same effect can no longer stop it and resolve it again.
            gameData.deathReplacementsCanRerunEffect = false;
        }
    }

    /**
     * Destroys {@code target} as a one-permanent {@link DepartureBatch} (see {@link DepartureService}), so its
     * destruction replacements (indestructible, shield counters, regeneration, ...) and its CR 616.1 death
     * replacements are settled before it leaves, asked while the caller can be stopped and run again.
     */
    private boolean destroyPermanent(GameData gameData, Permanent target, boolean cannotBeRegenerated,
                                     boolean cleanUpAttachments) {
        boolean[] destroyed = {false};
        departureService.departNow(gameData,
                DepartureBatch.of(List.of(DepartureIntent.destroy(target.getId(), cannotBeRegenerated))),
                new DepartureService.Hooks(() -> {
                    if (gameQueryService.hasKeyword(gameData, target, Keyword.INDESTRUCTIBLE)) {
                        gameLogService.append(gameData, GameLog.isIndestructible(target.getCard()));
                    }
                }, (intent, permanent, snapshot, leftFor) -> destroyed[0] = snapshot != null));
        if (destroyed[0] && cleanUpAttachments) {
            removeOrphanedAuras(gameData);
        }
        return destroyed[0];
    }

    /**
     * Removes a card from any player's graveyard by its ID and cleans up the
     * creature-death tracking set for the current turn.
     *
     * @param gameData the current game state
     * @param cardId   the ID of the card to remove
     */
    public void removeCardFromGraveyardById(GameData gameData, UUID cardId) {
        for (UUID playerId : gameData.orderedPlayerIds) {
            List<Card> graveyard = gameData.playerGraveyards.get(playerId);
            if (graveyard == null) continue;
            Card leaving = graveyard.stream().filter(c -> c.getId().equals(cardId)).findFirst().orElse(null);
            if (graveyard.removeIf(c -> c.getId().equals(cardId))) {
                completeGraveyardDeparture(gameData, playerId, leaving);
                return;
            }
        }
    }

    /**
     * Completes the departure of {@code card}, already taken out of {@code ownerId}'s graveyard: it is a new object
     * (CR 400.7), so it is no longer one put there from the battlefield or discarded this turn, and what watches cards
     * leaving a graveyard learns of it.
     */
    public void completeGraveyardDeparture(GameData gameData, UUID ownerId, Card card) {
        UUID cardId = card.getId();
        graveyardService.notifyCardLeftGraveyard(gameData, ownerId, card);
    }

    public void addCardToHandFromGraveyard(GameData gameData, UUID graveyardOwnerId, UUID handOwnerId,
                                           Card card) {
        graveyardService.addCardToHandFromGraveyard(gameData, graveyardOwnerId, handOwnerId, card);
    }

    /** Removes a card from a graveyard and records that this departure was an exile. */
    public void removeCardFromGraveyardByIdForExile(GameData gameData, UUID cardId) {
        for (UUID playerId : gameData.orderedPlayerIds) {
            List<Card> graveyard = gameData.playerGraveyards.get(playerId);
            if (graveyard == null) continue;
            Card leaving = graveyard.stream().filter(c -> c.getId().equals(cardId)).findFirst().orElse(null);
            if (graveyard.removeIf(c -> c.getId().equals(cardId))) {
                gameData.endFloatingEffectsOnCard(cardId, Zone.GRAVEYARD);
                graveyardService.notifyCardsExiledFromGraveyard(gameData, playerId, leaving);
                return;
            }
        }
    }

    /**
     * Removes {@code cards} from {@code ownerId}'s graveyard to be exiled as one event, with what
     * {@link #removeCardFromGraveyardByIdForExile} clears for a card that left (CR 400.7).
     */
    public void removeCardsFromGraveyardForExile(GameData gameData, UUID ownerId, List<Card> cards) {
        List<Card> graveyard = gameData.playerGraveyards.get(ownerId);
        if (graveyard == null || cards.isEmpty()) {
            return;
        }
        List<Card> leaving = graveyard.stream()
                .filter(held -> cards.stream().anyMatch(card -> card.getId().equals(held.getId())))
                .toList();
        graveyard.removeAll(leaving);
        for (Card card : leaving) {
            gameData.endFloatingEffectsOnCard(card.getId(), Zone.GRAVEYARD);
        }
        graveyardService.notifyCardsExiledFromGraveyard(gameData, ownerId, leaving);
    }

    /**
     * The Lich's Duel Mastery that the life loss {@code outcome} brings with a permanent of {@code controllerId}'s
     * (The Doctor's Tomb: "instead exile it and that creature's controller loses N life") would sacrifice instead
     * (CR 614.6), or {@code null}. Its own death replacements are chosen inside the same replacement process, before
     * anything happens (CR 616.1f).
     */
    public Permanent lifeLossSacrifice(GameData gameData, UUID controllerId, MoveOutcome outcome) {
        if (outcome.riders(MoveRider.LifeLoss.class).stream().noneMatch(loss -> loss.amount() > 0)
                || !gameQueryService.canPlayerLoseLife(gameData, controllerId)) {
            return null;
        }
        var sacrifice = lifeSupport.lifeLossSacrifice(gameData, controllerId);
        return sacrifice == null ? null : gameQueryService.findPermanentById(gameData, sacrifice.permanentId());
    }

    private record RemovedPermanentInfo(UUID controllerId, UUID ownerId, boolean hadPrintedAbilities, Card lastKnownCard) {}

    /** Captures a permanent's effective types, subtypes, colors, and keywords before departure. */
    public Card snapshotEffectivePermanentCard(GameData gameData, Permanent permanent) {
        var layerSystemService = layerSystemServiceProvider.getObject();
        var pass = layerSystemService.beginPass(gameData);
        try {
            return snapshotEffectivePermanentCardInPass(gameData, permanent);
        } finally {
            layerSystemService.endPass(pass);
        }
    }

    private Card snapshotEffectivePermanentCardInPass(GameData gameData, Permanent permanent) {
        Card lastKnownCard = permanent.getCard().createRuntimeCopy();
        java.util.EnumSet<CardType> lastKnownTypes = java.util.EnumSet.noneOf(CardType.class);
        if (gameQueryService.isCreature(gameData, permanent)) lastKnownTypes.add(CardType.CREATURE);
        if (gameQueryService.isLand(gameData, permanent)) lastKnownTypes.add(CardType.LAND);
        if (gameQueryService.isArtifact(gameData, permanent)) lastKnownTypes.add(CardType.ARTIFACT);
        if (gameQueryService.isEnchantment(gameData, permanent)) lastKnownTypes.add(CardType.ENCHANTMENT);
        if (gameQueryService.isPlaneswalker(gameData, permanent)) lastKnownTypes.add(CardType.PLANESWALKER);
        if (gameQueryService.isBattle(gameData, permanent)) lastKnownTypes.add(CardType.BATTLE);
        if (gameQueryService.isKindred(gameData, permanent)) lastKnownTypes.add(CardType.KINDRED);
        if (!lastKnownTypes.isEmpty()) {
            lastKnownCard.setType(lastKnownTypes.iterator().next());
            lastKnownCard.setAdditionalTypes(lastKnownTypes);
        }
        List<CardSubtype> lastKnownSubtypes = new ArrayList<>();
        for (CardSubtype subtype : CardSubtype.values()) {
            if (gameQueryService.hasEffectiveSubtype(gameData, permanent, subtype)) {
                lastKnownSubtypes.add(subtype);
            }
        }
        lastKnownCard.setSubtypes(lastKnownSubtypes);
        java.util.EnumSet<com.github.laxika.magicalvibes.model.CardSupertype> lastKnownSupertypes =
                java.util.EnumSet.noneOf(com.github.laxika.magicalvibes.model.CardSupertype.class);
        for (var supertype : com.github.laxika.magicalvibes.model.CardSupertype.values()) {
            if (gameQueryService.hasEffectiveSupertype(gameData, permanent, supertype)) {
                lastKnownSupertypes.add(supertype);
            }
        }
        lastKnownCard.setSupertypes(lastKnownSupertypes);
        List<CardColor> lastKnownColors = List.copyOf(gameQueryService.getEffectiveColors(gameData, permanent));
        lastKnownCard.setColors(lastKnownColors);
        lastKnownCard.setColor(lastKnownColors.isEmpty() ? null : lastKnownColors.getFirst());
        var bonus = gameQueryService.computeStaticBonus(gameData, permanent);
        java.util.EnumSet<Keyword> keywords = java.util.EnumSet.noneOf(Keyword.class);
        for (Keyword keyword : Keyword.values()) {
            if (gameQueryService.hasKeyword(permanent, bonus, keyword)) keywords.add(keyword);
        }
        lastKnownCard.setKeywords(keywords);
        return lastKnownCard;
    }

    private boolean hadPrintedAbilitiesBeforeRemoval(GameData gameData, Permanent permanent) {
        Permanent snapshot = snapshotOfLeaving(gameData, permanent);
        return !snapshot.isFaceDown() && !gameData.losesAllAbilitiesByEffect(snapshot);
    }

    private void recordLostPrintedAbilityWatchersBeforeLeave(GameData gameData, Permanent target) {
        gameData.lostPrintedAbilityWatcherIdsBeforeLeave.clear();
        // One query scope for the scan; the recorded ids are read by the trigger pipeline as the departure's event
        // ends, not by the layers: an ability lost to the leaving permanent's own static ability (Humility) wasn't
        // there to trigger (CR 603.10a).
        gameQueryService.withQueryScope(gameData, () -> {
            gameData.forEachPermanent((playerId, perm) -> {
                if (!perm.getId().equals(target.getId())
                        && gameQueryService.hasLostPrintedAbilities(gameData, perm)) {
                    gameData.lostPrintedAbilityWatcherIdsBeforeLeave.add(perm.getId());
                }
            });
            return null;
        });
    }

    /**
     * Records the Auras and Equipment attached to {@code target} just before it leaves the battlefield (CR 608.2h) on
     * every stack entry that targets it or names it as its non-targeting "that creature", and on every delayed step
     * ability that is about it, whatever their effects are: "destroy all Equipment attached to that creature"
     * (Corrosive Ooze) reads them once the creature is gone.
     */
    private void rememberAttachmentsOfDepartingPermanent(GameData gameData, Permanent target) {
        DepartedAttachments attachments = DyingCreatureAttachmentSnapshot.capture(gameData, gameQueryService, target.getId())
                .toDepartedAttachments();
        if (attachments.auraCardIds().isEmpty() && attachments.equipmentPermanentIds().isEmpty()) {
            return;
        }
        synchronized (gameData.temporaryGlobalTriggeredAbilities) {
            gameData.temporaryGlobalTriggeredAbilities.replaceAll(delayed ->
                    delayed.waitsForStep() && target.getId().equals(delayed.watchedPermanentId())
                            ? delayed.withReferents(delayed.referents().withPermanentAttachments(attachments))
                            : delayed);
        }
        for (StackEntry entry : gameData.stackEntriesAndTriggerRecords()) {
            if (target.getId().equals(entry.getTargetId())
                    || entry.getDeclaredTargetIds().contains(target.getId())) {
                entry.rememberLastKnownPermanentAttachments(target.getId(), attachments);
            }
        }
    }

    /**
     * Emits the visual cue of what {@code intent} did to {@code target}, which has left. Replacements that send it
     * elsewhere keep the cue of the original event: a destroyed creature exiled instead is still {@code DESTROYED}.
     */
    private void emitLeaveCue(GameData gameData, Permanent target, DepartureIntent intent) {
        VisualCueType type = switch (intent.destination()) {
            case Destination.Hand ignored -> VisualCueType.RETURNED_TO_HAND;
            case Destination.Exile ignored -> VisualCueType.EXILED;
            case Destination.Graveyard ignored -> switch (intent.cause()) {
                case DESTROY -> VisualCueType.DESTROYED;
                case SACRIFICE -> VisualCueType.SACRIFICED;
                default -> VisualCueType.DIED;
            };
            default -> null;
        };
        if (type != null) {
            emitLeaveCue(gameData, target, type, type == VisualCueType.DIED
                    ? VisualCueService.Source.none() : visualCueService.resolvingSource(gameData));
        }
    }

    /** Shows {@code target} leaving, unless it is back already. */
    private void emitLeaveCue(GameData gameData, Permanent target, VisualCueType type,
                              VisualCueService.Source source) {
        if (!gameData.simulation && gameQueryService.findPermanentById(gameData, target.getId()) == null) {
            visualCueService.emit(gameData, type, source, target.getId(), null, null);
        }
    }

    /** Removes {@code target} from the battlefield on its way to {@code destination} and runs its leave cleanup. */
    private Optional<RemovedPermanentInfo> removeFromBattlefield(GameData gameData, Permanent target, Zone destination) {
        gameData.deathReplacementsCanRerunEffect = false;
        for (UUID playerId : gameData.orderedPlayerIds) {
            List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
            if (battlefield != null && battlefield.contains(target)) {
                for (StackEntry entry : gameData.stackEntriesAndTriggerRecords()) {
                    if (target.getId().equals(entry.getTriggeringPermanentId())) {
                        entry.rememberRemovedPermanentController(target.getId(), playerId);
                    }
                }
                Permanent removalSnapshot = snapshotOfLeaving(gameData, target);
                boolean hadPrintedAbilities = hadPrintedAbilitiesBeforeRemoval(gameData, target);
                recordLostPrintedAbilityWatchersBeforeLeave(gameData, target);
                // As it was before anything left in the same event (CR 603.10a, 608.2h), which keywords that shape
                // damage it deals afterwards included: one an attachment granted, not one a counter couldn't give it.
                target.setLastKnownPower(removalSnapshot.getLastKnownPower());
                target.setLastKnownToughness(removalSnapshot.getLastKnownToughness());
                target.setLastKnownStationPowerBonus(removalSnapshot.getLastKnownStationPowerBonus());
                target.setLastKnownColors(gameData.colorsOf(removalSnapshot.getCard()));
                rememberAttachmentsOfDepartingPermanent(gameData, target);
                recordLastKnownAttachmentCounts(gameData, target);
                target.setLastKnownKeywords(removalSnapshot.getLastKnownKeywords());
                target.setLastKnownCombatOpponentIds(removalSnapshot.getLastKnownCombatOpponentIds());
                Card lastKnownCard = removalSnapshot.getCard();
                Set<CardType> lastKnownCardTypes = EnumSet.noneOf(CardType.class);
                lastKnownCardTypes.addAll(lastKnownCard.getAdditionalTypes());
                if (lastKnownCard.getType() != null) {
                    lastKnownCardTypes.add(lastKnownCard.getType());
                }
                target.setLastKnownCardTypes(Set.copyOf(lastKnownCardTypes));
                List<StackEntry> snapshotEntries = gameData.stackEntriesAndTriggerRecords();
                for (StackEntry resolving : java.util.Arrays.asList(
                        gameData.resolvingEntry, gameData.pendingEffectResolutionEntry)) {
                    if (resolving != null && target.getId().equals(resolving.getSourcePermanentId())
                            && !snapshotEntries.contains(resolving)) {
                        // The source leaves while its own ability resolves (it is sacrificed by an earlier
                        // step): the later steps read it as it last existed (CR 608.2h).
                        Permanent sourceSnapshot = new Permanent(target);
                        sourceSnapshot.setCard(lastKnownCard);
                        resolving.setSourcePermanentSnapshot(sourceSnapshot);
                        resolving.setSourcePermanentControllerId(playerId);
                    }
                }
                for (StackEntry entry : snapshotEntries) {
                    for (Permanent attacker : entry.getAttackingPermanentSnapshots()) {
                        if (target.getId().equals(attacker.getId())) {
                            attacker.setLastKnownPower(target.getLastKnownPower());
                        }
                    }
                    rememberLastKnownTriggeringPermanent(entry, target, lastKnownCard);
                    if (target.getId().equals(entry.getSourcePermanentId())) {
                        Permanent sourceSnapshot = new Permanent(target);
                        sourceSnapshot.setCard(lastKnownCard);
                        entry.setSourcePermanentSnapshot(sourceSnapshot);
                    }
                    if (entry.getAttachedPermanentSnapshot() != null
                            && target.getId().equals(entry.getAttachedPermanentSnapshot().getId())) {
                        entry.setAttachedPermanentSnapshot(new Permanent(target));
                        entry.setTriggeringPermanentPowerAtTrigger(target.getLastKnownPower());
                        entry.setTriggeringPermanentControllerId(playerId);
                    }
                    if (target.getId().equals(entry.getTargetId())
                            || entry.getDeclaredTargetIds().contains(target.getId())) {
                        entry.rememberLastKnownPermanentCard(target.getId(), lastKnownCard);
                        entry.getLastKnownPermanentPowers().put(target.getId(), target.getLastKnownPower());
                        entry.getLastKnownPermanentToughnesses().put(target.getId(), target.getLastKnownToughness());
                        entry.getLastKnownTargetColors().put(target.getId(),
                                Set.copyOf(gameQueryService.getEffectiveColors(gameData, target)));
                    }
                }
                snapshotBeheldPower(gameData, target);
                snapshotTriggeringPermanentKeywords(gameData, target);
                snapshotChosenPermanentStats(gameData, target);
                boolean wasCreature = gameQueryService.isCreature(gameData, target);
                boolean wasLand = gameQueryService.isLand(gameData, target);
                unattachTriggerSupport.triggerDestroyOnUnattachIfNeeded(gameData, target, target.getAttachedTo(), playerId);
                List<StackEntry> watchingEntries = new ArrayList<>(gameData.stackEntriesAndTriggerRecords());
                watchingEntries.addAll(gameData.pendingManaAbilityTriggers);
                // The entry resolving now and a parked one read it as it last existed too: a triggering permanent
                // that leaves while its own ability resolves (CR 608.2h).
                for (StackEntry resolving : java.util.Arrays.asList(
                        gameData.resolvingEntry, gameData.pendingEffectResolutionEntry)) {
                    if (resolving != null && !watchingEntries.contains(resolving)) {
                        watchingEntries.add(resolving);
                    }
                }
                // The Auras and Equipment attached to it as it leaves, for every entry it is the source of (CR 608.2h).
                List<UUID> sourceAttachmentIds = attachedAurasAndEquipment(gameData, target.getId());
                for (StackEntry entry : watchingEntries) {
                    for (Permanent chosenCostSnapshot : entry.getChosenCostPermanentSnapshots()) {
                        if (target.getId().equals(chosenCostSnapshot.getId())) {
                            chosenCostSnapshot.setCard(lastKnownCard);
                            chosenCostSnapshot.setLastKnownSubtypes(Set.copyOf(lastKnownCard.getSubtypes()));
                        }
                    }
                    if (target.getId().equals(entry.getTargetId())
                            || entry.getDeclaredTargetIds().contains(target.getId())) {
                        entry.rememberRemovedPermanentController(target.getId(), playerId);
                        entry.getLastKnownPermanentPowers().put(target.getId(), target.getLastKnownPower());
                        entry.getLastKnownPermanentToughnesses().put(target.getId(), target.getLastKnownToughness());
                    }
                    if (target.getId().equals(entry.getTriggeringPermanentId())) {
                        entry.getLastKnownPermanentPowers().put(target.getId(), target.getLastKnownPower());
                        entry.getLastKnownPermanentToughnesses().put(target.getId(), target.getLastKnownToughness());
                    }
                    // The defending player recorded as the ability triggered stays it: a planeswalker or battle that
                    // changed hands since was removed from combat then (CR 506.4, 508.5).
                    if (target.getId().equals(entry.getAttackedTargetId()) && entry.getDefendingPlayerId() == null) {
                        if (gameQueryService.isBattle(gameData, target)) {
                            entry.setDefendingPlayerId(target.getProtectorPlayerId());
                        } else if (gameQueryService.isPlaneswalker(gameData, target)) {
                            entry.setDefendingPlayerId(playerId);
                        }
                    }
                    entry.getLastKnownPermanentCounters().put(target.getId(),
                            new java.util.EnumMap<>(target.getCounters()));
                    rememberLastKnownTriggeringPermanent(entry, target, lastKnownCard);
                    if (target.getId().equals(entry.getSourcePermanentId())) {
                        Permanent sourceSnapshot = new Permanent(target);
                        sourceSnapshot.setCard(lastKnownCard);
                        entry.setSourcePermanentSnapshot(sourceSnapshot);
                        entry.setSourcePermanentControllerId(playerId);
                        entry.setSourceAttachmentIds(sourceAttachmentIds);
                    }
                    if (target.getId().equals(entry.getTriggeringPermanentId())) {
                        entry.rememberLastKnownPermanentCard(target.getId(), lastKnownCard);
                        entry.getRemovedPermanentControllers().put(target.getId(), playerId);
                        // As it last existed, with what left in the same event still applying (CR 608.2h).
                        entry.setTriggeringPermanentPowerAtTrigger(target.getLastKnownPower());
                        entry.setTriggeringPermanentToughnessAtTrigger(target.getLastKnownToughness());
                    }
                }
                List<TriggeredAbility> grantedZoneChangeAbilities = grantedZoneChangeAbilities(gameData, target);
                boolean deathTriggersSuppressed = gameQueryService.areCreatureDeathTriggersSuppressed(gameData, target);
                battlefield.remove(target);
                ZoneChangeCounterSupport.preserve(gameData, target);
                preserveBlockedStatusWhenBlockerLeaves(gameData, target);
                return Optional.of(processRemovalCleanup(gameData, target, playerId, wasCreature, wasLand,
                        hadPrintedAbilities, lastKnownCard, target.getLastKnownPower(), destination, grantedZoneChangeAbilities,
                        deathTriggersSuppressed));
            }
        }
        return Optional.empty();
    }

    /** The ids of the Auras and Equipment attached to the permanent {@code permanentId}. */
    private List<UUID> attachedAurasAndEquipment(GameData gameData, UUID permanentId) {
        List<UUID> attachmentIds = new ArrayList<>();
        gameData.forEachPermanent((attachmentController, attachment) -> {
            if (permanentId.equals(attachment.getAttachedTo())
                    && (gameQueryService.hasEffectiveSubtype(gameData, attachment, CardSubtype.AURA)
                    || gameQueryService.hasEffectiveSubtype(gameData, attachment, CardSubtype.EQUIPMENT))) {
                attachmentIds.add(attachment.getId());
            }
        });
        return attachmentIds;
    }

    /**
     * Records {@code target}'s keywords as it leaves the battlefield on every stack entry that names it as its
     * triggering permanent or as the permanent that dealt its event's damage, which read it as it last existed there
     * (CR 608.2h): "it deals that much damage" with the lifelink it had.
     */
    private void snapshotTriggeringPermanentKeywords(GameData gameData, Permanent target) {
        Set<Keyword> keywords = null;
        for (StackEntry entry : gameData.stackEntriesAndTriggerRecords()) {
            boolean triggering = target.getId().equals(entry.getTriggeringPermanentId());
            boolean dealer = entry.getEventDamageSource() != null
                    && target.getId().equals(entry.getEventDamageSource().getId());
            if (!triggering && !dealer) continue;
            if (keywords == null) {
                keywords = EnumSet.noneOf(Keyword.class);
                for (Keyword keyword : Keyword.values()) {
                    if (gameQueryService.hasKeyword(gameData, target, keyword)) keywords.add(keyword);
                }
            }
            if (triggering) entry.setTriggeringPermanentKeywordsAtLeave(EnumSet.copyOf(keywords));
            if (dealer) entry.setEventDamageSourceKeywordsAtLeave(EnumSet.copyOf(keywords));
        }
    }

    /** The beheld {@code target}'s last known power, on every stack entry that beheld it, as it leaves (CR 608.2h). */
    private static void snapshotBeheldPower(GameData gameData, Permanent target) {
        for (StackEntry entry : gameData.stackEntriesAndTriggerRecords()) {
            if (target.getId().equals(entry.getBeholdPermanentId())) {
                entry.setBeholdPower(Math.max(0, target.getLastKnownPower()));
            }
        }
    }

    /**
     * The last known power, toughness and station bonus of {@code target}, on every stack entry it was tapped or chosen
     * for, as it leaves (CR 608.2h). The power stays negative if it was: a station bonus is added to it.
     */
    private static void snapshotChosenPermanentStats(GameData gameData, Permanent target) {
        for (StackEntry entry : gameData.stackEntriesAndTriggerRecords()) {
            if (target.getId().equals(entry.getChosenPermanentId())) {
                entry.setChosenPermanentPowerAtLastKnown(target.getLastKnownPower());
                entry.setChosenPermanentToughnessAtLastKnown(target.getLastKnownToughness());
                entry.setChosenPermanentStationPowerBonusAtLastKnown(target.getLastKnownStationPowerBonus());
            }
        }
    }

    private void preserveBlockedStatusWhenBlockerLeaves(GameData gameData, Permanent blocker) {
        if (!blocker.isBlocking()) {
            return;
        }
        for (UUID attackerId : blocker.getBlockingTargetIds()) {
            Permanent attacker = gameQueryService.findPermanentById(gameData, attackerId);
            if (attacker != null && attacker.isAttacking()) {
                attacker.setBlockedWithoutBlockers(true);
            }
        }
    }

    /**
     * Performs all leaving-the-battlefield cleanup for a permanent that has already been removed
     * from the battlefield list. This is the single point where structural cleanup happens, and
     * where the departure's rules event is emitted (see {@link #emitDeparture}).
     */
    private RemovedPermanentInfo processRemovalCleanup(
            GameData gameData, Permanent target, UUID controllerId, boolean wasCreature, boolean wasLand,
            boolean hadPrintedAbilities, Card lastKnownCard, int powerAtDeparture, Zone destination,
            List<TriggeredAbility> grantedZoneChangeAbilities, boolean deathTriggersSuppressed) {
        Permanent departureSnapshot = new Permanent(target);
        departureSnapshot.setLastKnownLostPrintedAbilities(!hadPrintedAbilities);
        departureSnapshot.setLastKnownPower(powerAtDeparture);
        departureSnapshot.setLastKnownSupertypes(Set.copyOf(gameData.supertypesOf(lastKnownCard)));
        departureSnapshot.setLastKnownCard(lastKnownCard);
        departureSnapshot.setLastKnownToken(isToken(gameData, target.getOriginalCard()));
        emitDeparture(gameData, target, controllerId, destination,
                grantedZoneChangeAbilities, deathTriggersSuppressed);
        gameData.turnRecords.departedPermanentSnapshots.put(target.getCard().getId(), departureSnapshot);
        gameData.turnRecords.departedPermanentSnapshots.put(target.getOriginalCard().getId(), departureSnapshot);
        gameData.turnRecords.departedPermanentControllerIds.put(target.getCard().getId(), controllerId);
        gameData.turnRecords.departedPermanentControllerIds.put(target.getOriginalCard().getId(), controllerId);
        for (StackEntry entry : gameData.stackEntriesAndTriggerRecords()) {
            if (target.getId().equals(entry.getTriggeringPermanentId())) {
                // "That creature's controller" is the creature's last known controller (CR 608.2h), whatever the effects.
                entry.getRemovedPermanentControllers().put(target.getId(), controllerId);
            }
        }
        target.getCard().getStaticEffects().stream()
                .filter(AnimateNoncreatureArtifactsEffect.class::isInstance)
                .map(AnimateNoncreatureArtifactsEffect.class::cast)
                .filter(AnimateNoncreatureArtifactsEffect::losesAllAbilities)
                .findFirst()
                // The effect of the static ability continues with the timestamp it had on the battlefield
                // (CR 613.7a), so abilities granted after it entered are not removed by it.
                .ifPresent(effect -> gameData.putFloatingEffect(new FloatingContinuousEffect(
                        UUID.randomUUID(), FaceDownVisibility.ref(gameData, target).renderPublic(), null, controllerId,
                        effect, null, null, new PermanentIsArtifactPredicate(),
                        Duration.UNTIL_END_OF_TURN, target.getTimestamp())));
        UUID ownerId = resolvePermanentOwner(gameData, target, controllerId);
        gameData.turnRecords.departedPermanentOwnerIds.put(target.getId(), ownerId);
        gameData.stolenCreatures.remove(target.getId());
        // Its "for as long as" effects end as it leaves (CR 611.2b); a departing Aura's copy reverts with them.
        List<FloatingContinuousEffect> endedBySourceLeaving = durationClock.sourceLeft(gameData, target.getId());
        gameData.expireControlEffectsForDepartedPermanent(target.getId());
        // The effects on it end as it leaves (CR 400.7); its departure, emitted above, still reads them (CR 603.10a).
        durationClock.affectedLeft(gameData, target.getId());
        creatureControlService.reconcileControl(gameData);
        logSourceLinkedAnimationsEnded(gameData, target, endedBySourceLeaving);
        handlePreparedSpellCleanup(gameData, target);
        clearSoulbondPairing(gameData, target);
        return new RemovedPermanentInfo(controllerId, ownerId, hadPrintedAbilities, lastKnownCard);
    }

    /**
     * Emits the zone change of {@code target} leaving the battlefield for {@code destination}. Its snapshot is the
     * one {@link DepartureService} took before its batch left (CR 603.10a). {@code grantedZoneChangeAbilities} are the
     * "when this dies" abilities other permanents granted it just before it left, and
     * {@code deathTriggersSuppressed} whether a Hushbringer-like effect kept its death from causing triggers.
     */
    private void emitDeparture(GameData gameData, Permanent target, UUID controllerId, Zone destination,
                               List<TriggeredAbility> grantedZoneChangeAbilities,
                               boolean deathTriggersSuppressed) {
        Permanent lastKnown = new Permanent(snapshotOfLeaving(gameData, target));
        // A creature a continuous effect made a token leaves as one (CR 111.7), though its card isn't one.
        lastKnown.setLastKnownToken(lastKnown.isLastKnownToken() || isToken(gameData, target.getOriginalCard()));
        Set<UUID> cardIds = new LinkedHashSet<>();
        cardIds.add(target.getOriginalCard().getId());
        cardIds.add(target.getCard().getId());
        target.cardsLeavingBattlefield().forEach(card -> cardIds.add(card.getId()));
        gameData.rulesEvents.departed(lastKnown, target.getOriginalCard(), cardIds,
                resolvePermanentOwner(gameData, target, controllerId), controllerId, destination,
                List.copyOf(grantedZoneChangeAbilities), deathTriggersSuppressed,
                DyingCreatureAttachmentSnapshot.capture(gameData, gameQueryService, target.getId()).toDepartedAttachments(),
                hauntingCardIds(gameData, target.getId()));
    }

    /** The cards in exile that haunt the permanent {@code permanentId} (CR 702.55b). */
    private static List<UUID> hauntingCardIds(GameData gameData, UUID permanentId) {
        List<UUID> cardIds = new ArrayList<>();
        gameData.hauntingCardToPermanentId.forEach((cardId, hauntedId) -> {
            if (permanentId.equals(hauntedId)) {
                cardIds.add(cardId);
            }
        });
        return cardIds;
    }

    private UUID resolvePermanentOwner(GameData gameData, Permanent permanent, UUID controllerId) {
        UUID trackedOwnerId = gameData.stolenCreatures.get(permanent.getId());
        if (trackedOwnerId != null) {
            return trackedOwnerId;
        }
        UUID cardOwnerId = gameData.ownerOf(permanent.getOriginalCard());
        return cardOwnerId != null ? cardOwnerId : controllerId;
    }

    private void clearSoulbondPairing(GameData gameData, Permanent target) {
        UUID partnerId = target.getPairedWithId();
        if (partnerId == null) {
            return;
        }
        target.setPairedWithId(null);
        Permanent partner = gameQueryService.findPermanentById(gameData, partnerId);
        if (partner != null && target.getId().equals(partner.getPairedWithId())) {
            partner.setPairedWithId(null);
        }
    }

    private void collectUndyingTrigger(GameData gameData, Permanent dyingPermanent, UUID controllerId,
                                       int undyingInstances, boolean wasCreature) {
        if (undyingInstances == 0) return;
        if (dyingPermanent.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE) > 0) return;
        for (int instance = 0; instance < undyingInstances; instance++) {
            putDyingKeywordAbility(gameData, UNDYING_ABILITY, dyingPermanent, controllerId, "undying", wasCreature);
        }
        log.info("Game {} - {} undying triggers ({} instance(s))", gameData.id,
                dyingPermanent.getOriginalCard().getName(), undyingInstances);
    }

    private void collectPersistTriggers(GameData gameData, Permanent dyingPermanent, UUID controllerId,
                                        int persistInstances, boolean wasCreature) {
        if (persistInstances == 0 || dyingPermanent.getCounterCount(CounterType.MINUS_ONE_MINUS_ONE) > 0) return;
        for (int instance = 0; instance < persistInstances; instance++) {
            putDyingKeywordAbility(gameData, PERSIST_ABILITY, dyingPermanent, controllerId, "persist", wasCreature);
        }
    }

    /**
     * Puts one instance of {@code ability}, a "when this permanent is put into a graveyard" keyword ability of {@code dyingPermanent}
     * (undying, persist), on the stack through the stack door as its own dies abilities go there: its intervening
     * "if" was judged on the permanent as it last existed (CR 603.10a), and when it was a creature its dying makes the
     * "triggers an additional time" effects count it (CR 603.2d). It returns the card it left as, in the graveyard stay it went to
     * (CR 400.7).
     */
    private void putDyingKeywordAbility(GameData gameData, TriggeredAbility ability, Permanent dyingPermanent,
                                        UUID controllerId, String keyword, boolean wasCreature) {
        Card dyingCard = dyingPermanent.getOriginalCard();
        long graveyardStay = gameData.graveyardEntryVersion(dyingCard.getId());
        LeavingComponents components = LeavingComponents.of(gameData, dyingPermanent, Zone.GRAVEYARD);
        Permanent severalCards = components.isEmpty() ? null : new Permanent(dyingPermanent);
        TriggeredAbilityRequest request = new TriggeredAbilityRequest(ability, dyingCard, dyingPermanent,
                controllerId, FaceDownVisibility.ref(gameData, dyingCard).renderPublic() + "'s " + keyword + " ability",
                ConditionContext.forPermanent(dyingPermanent, controllerId), entry -> {
                    entry.setNonTargeting(true);
                    entry.setTriggeringCard(dyingCard.getId(), graveyardStay);
                    if (severalCards != null) {
                        // "Return it" returns every card a melded or merged creature became.
                        entry.setSourcePermanentSnapshot(severalCards);
                        components.stamp(entry);
                    }
                });
        if (wasCreature) {
            request = request.withCause(new TriggerCause.CreatureDied()).withCreatureDying();
        }
        if (triggeredAbilityStackService.put(gameData, request)) {
            gameLogService.append(gameData, GameLog.cardThen(dyingCard, "'s " + keyword + " ability triggers."));
        }
    }

    /**
     * Logs each permanent that is no longer a creature because {@code removedPermanent}, the source of its "for as long
     * as this remains on the battlefield" animation (Awakener Druid), left: its animation is among the effects
     * {@code ended} as it left, and no other such animation still applies to it.
     */
    private void logSourceLinkedAnimationsEnded(GameData gameData, Permanent removedPermanent,
                                                List<FloatingContinuousEffect> ended) {
        ended.stream()
                .filter(PermanentRemovalService::isSourceLinkedAnimation)
                .map(FloatingContinuousEffect::affectedPermanentId)
                .distinct()
                .map(id -> gameQueryService.findPermanentById(gameData, id))
                .filter(java.util.Objects::nonNull)
                .filter(animated -> gameData.floatingEffectsOnPermanent(animated.getId(),
                        com.github.laxika.magicalvibes.model.effect.SetBasePowerToughnessEffect.class).stream()
                        .noneMatch(PermanentRemovalService::isSourceLinkedAnimation))
                .forEach(animated -> {
                    gameLogService.append(gameData, GameLog.cardThen(animated.getCard(), " is no longer a creature."));
                    log.info("Game {} - {} reverts to non-creature (source {} left battlefield)",
                            gameData.id, animated.getCard().getName(), removedPermanent.getCard().getName());
                });
    }

    /** Whether {@code effect} is the P/T of a "for as long as this remains on the battlefield" animation. */
    private static boolean isSourceLinkedAnimation(FloatingContinuousEffect effect) {
        return effect.sourcePermanentId() != null
                && Duration.WHILE_SOURCE_ON_BATTLEFIELD.equals(effect.duration())
                && effect.effect() instanceof com.github.laxika.magicalvibes.model.effect.SetBasePowerToughnessEffect;
    }

    /**
     * "Prepared" (Secrets of Strixhaven): a prepare-spell copy only exists in exile while its
     * prepared permanent is on the battlefield. When that permanent leaves, the exiled copy ceases
     * to exist and its play permission is removed.
     */
    private void handlePreparedSpellCleanup(GameData gameData, Permanent removedPermanent) {
        if (!removedPermanent.isPrepared()) return;
        UUID prepareCopyId = removedPermanent.getPreparedSpellCardId();
        if (prepareCopyId != null) {
            gameData.removeFromExile(prepareCopyId);
            gameData.endExilePlayPermission(prepareCopyId);
        }
        removedPermanent.setPrepared(false);
        removedPermanent.setPreparedSpellCardId(null);
    }

    /**
     * Ends what the removed permanent kept in exile: puts its leaves-the-battlefield ability that returns the exiled
     * cards on the stack if it had one as it left (CR 603.10a), and returns the cards exiled until it leaves (CR 610.3),
     * once everything leaving with it has left (CR 610.3d).
     */
    private void handleExileReturnOnLeave(GameData gameData, Permanent removedPermanent, UUID controllerId,
                                        boolean hadPrintedAbilities) {
        Set<UUID> stillHauntingCardIds = new java.util.HashSet<>();
        gameData.hauntingCardToPermanentId.entrySet().removeIf(entry -> {
            boolean haunted = removedPermanent.getId().equals(entry.getValue());
            if (haunted) {
                stillHauntingCardIds.add(entry.getKey());
            }
            return haunted;
        });
        List<PendingExileReturn> registered = new ArrayList<>(Objects.requireNonNullElse(
                gameData.exileReturnOnPermanentLeave.remove(removedPermanent.getId()), List.of()));
        List<PendingExileReturn> hauntReturns = registered.stream()
                .filter(pending -> stillHauntingCardIds.contains(pending.card().getId())
                        && pending.card().getTriggerEffects(Triggers.dies(ObjectRelation.THIS)).stream()
                        .anyMatch(com.github.laxika.magicalvibes.model.effect.ExileSourcePermanentHauntingTargetEffect.class::isInstance))
                .toList();
        // "When that creature leaves the battlefield, return this card from exile to the battlefield under its
        // owner's control": a delayed triggered ability about the card in the exile it is in now, which it
        // doesn't find once the card has left that exile (CR 603.7c, 400.7).
        for (PendingExileReturn haunt : hauntReturns) {
            ResolutionResults exiled = PendingExileReturns.exiledNow(gameData, List.of(haunt.card()));
            if (exiled == null) {
                continue;
            }
            StackEntry made = TriggeredAbilityStackService.madeAbility(
                    haunt.card(), haunt.controllerId(), haunt.card().getName() + "'s leaves-the-battlefield ability",
                    List.of(new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.EXILE))));
            made.readStepResults(exiled);
            triggeredAbilityStackService.putDelayed(gameData, made);
        }
        registered.removeAll(hauntReturns);

        Card source = removedPermanent.getCard();
        // Only what the exiling ability linked to the ability it has now exiled (CR 607.2a, 707.7).
        List<PendingExileReturn> linked = registered.stream()
                .filter(pending -> pending.throughLeavesAbility()
                        && Objects.equals(pending.copyScopeId(), source.getCopyScopeId()))
                .toList();
        if (hadPrintedAbilities && returnsExiledCardsThroughLeavesAbility(source)) {
            // The "when this leaves the battlefield, return the exiled card(s)" ability linked to the exile, one object
            // of all its returns; as a leaves-the-battlefield ability it triggers as the source leaves (CR 603.6c),
            // with nothing to return if nothing was exiled. It is about the exiled cards in the exile they are in now:
            // one that leaves it before the ability resolves is a new object it doesn't return (CR 400.7).
            List<PendingExileReturn> stillExiled = linked.stream()
                    .filter(pending -> pending.isStillExiled(gameData))
                    .toList();
            StackEntry made = TriggeredAbilityStackService.madeAbility(
                    source, controllerId,
                    FaceDownVisibility.ref(gameData, removedPermanent).renderPublic()
                    + "'s leaves-the-battlefield ability",
                    leavesTriggerReturnEffects(stillExiled));
            ResolutionResults exiled = PendingExileReturns.exiledNow(gameData, stillExiled.stream()
                    .map(PendingExileReturn::card)
                    .toList());
            if (exiled != null) {
                made.readStepResults(exiled);
            }
            triggeredAbilityStackService.putDelayed(gameData, made);
        }

        // The "until this leaves the battlefield" durations end whatever the permanent has become. An effect exiling
        // its own source with the others registers more of them after the source has left.
        List<PendingExileReturn> untilItLeaves = new ArrayList<>(registered);
        untilItLeaves.removeIf(PendingExileReturn::throughLeavesAbility);
        if (!untilItLeaves.isEmpty()) {
            gameData.exileReturnOnPermanentLeave.put(removedPermanent.getId(), untilItLeaves);
        }
        gameData.departedExileReturnSourceIds.add(removedPermanent.getId());
        returnCardsOfDepartedSources(gameData);
        phasingService.phaseInWhenSourceLeaves(gameData, removedPermanent.getId());
    }

    /**
     * Opens a simultaneous departure: the cards exiled "until this leaves the battlefield" by the permanents that leave
     * in it return together once all of it has left (CR 610.3d), as the outermost one is released with
     * {@link #releaseExileReturns}.
     */
    public void holdExileReturns(GameData gameData) {
        gameData.exileReturnHoldDepth++;
    }

    /** Closes a departure opened with {@link #holdExileReturns}; the outermost one returns the held cards. */
    public void releaseExileReturns(GameData gameData) {
        gameData.exileReturnHoldDepth--;
        returnCardsOfDepartedSources(gameData);
    }

    private void returnCardsOfDepartedSources(GameData gameData) {
        if (gameData.exileReturnHoldDepth > 0) {
            return;
        }
        List<EndedExile> ended = new ArrayList<>();
        for (UUID sourceId : List.copyOf(gameData.departedExileReturnSourceIds)) {
            List<PendingExileReturn> pendingReturns = gameData.exileReturnOnPermanentLeave.remove(sourceId);
            if (pendingReturns != null) {
                pendingReturns.stream().filter(pending -> !pending.throughLeavesAbility())
                        .forEach(pending -> ended.add(new EndedExile(sourceId, pending)));
            }
        }
        gameData.departedExileReturnSourceIds.clear();
        returnTogether(gameData, ended);
    }

    /** A card whose exile ended: as the permanent {@code sourcePermanentId} left, or {@code null} for another event. */
    private record EndedExile(UUID sourcePermanentId, PendingExileReturn pending) {
    }

    /** Whether {@code effect} exiles cards that a separate leaves-the-battlefield ability of its card returns. */
    private static boolean exilesForLeavesAbility(CardEffect effect) {
        return switch (effect) {
            case ExileTargetPermanentUntilSourceLeavesEffect exile -> exile.returnsOnSourceLeavesTrigger();
            case ExileAllPermanentsUntilSourceLeavesEffect exile -> exile.returnsOnSourceLeavesTrigger();
            case com.github.laxika.magicalvibes.model.effect.ChooseCardsFromTargetHandEffect hand ->
                    hand.returnOnSourceLeave() && hand.returnsOnSourceLeavesTrigger()
                            && hand.destination() == com.github.laxika.magicalvibes.model.effect.HandChoiceDestination.EXILE;
            case ExileTargetCreaturesUntilSourceLeavesEffect ignored -> true;
            case com.github.laxika.magicalvibes.model.effect.ChampionCreatureEffect ignored -> true;
            case com.github.laxika.magicalvibes.model.effect.BeholdAndExileCost ignored -> true;
            default -> false;
        };
    }

    /**
     * Whether {@code card} has a leaves-the-battlefield ability that returns what another of its abilities exiled:
     * Fiend Hunter, Tidehollow Sculler, Angel of Serenity, a champion (CR 702.72a). It triggers as its permanent leaves
     * even when nothing has been exiled (CR 603.6c). A card that exiles "until" it leaves has no such ability.
     */
    private static boolean returnsExiledCardsThroughLeavesAbility(Card card) {
        return java.util.stream.Stream.of(
                        card.getOwnEntryEffects().stream(),
                        card.getTriggeredEffects().stream(),
                        card.getActivatedAbilities(Zone.BATTLEFIELD).stream()
                                .flatMap(ability -> ability.getEffects().stream()),
                        card.getCastingCosts().stream())
                .flatMap(effects -> effects)
                .flatMap(FaceDownVisibility::unwrapped)
                .anyMatch(PermanentRemovalService::exilesForLeavesAbility);
    }

    /**
     * The effects of a leaves-the-battlefield ability that returns the cards its source exiled, read as
     * {@code Subjects.cardsThisWay(StepKind.EXILE)}: "return the exiled card to the battlefield under its owner's
     * control" ({@link PutCardsOntoBattlefieldEffect}, all of them together, tapped where the exile said so) and "return
     * the exiled card to its owner's hand" ({@link PutCardsIntoHandEffect}). Each group names its own cards when the
     * returns differ.
     */
    private static List<CardEffect> leavesTriggerReturnEffects(List<PendingExileReturn> pendingReturns) {
        Map<LeavesTriggerReturn, Set<UUID>> groups = new java.util.EnumMap<>(LeavesTriggerReturn.class);
        for (PendingExileReturn pending : pendingReturns) {
            LeavesTriggerReturn group = pending.returnToHand() ? LeavesTriggerReturn.TO_HAND
                    : pending.returnTapped() ? LeavesTriggerReturn.TAPPED : LeavesTriggerReturn.UNTAPPED;
            Set<UUID> ids = groups.computeIfAbsent(group, ignored -> new LinkedHashSet<>());
            ids.add(pending.card().getId());
        }
        List<CardEffect> effects = new ArrayList<>();
        groups.forEach((group, ids) -> {
            var cards = groups.size() == 1 ? Subjects.cardsThisWay(StepKind.EXILE)
                    : Subjects.cardsThisWay(StepKind.EXILE, new CardIdSetPredicate(ids));
            effects.add(switch (group) {
                case TO_HAND -> new PutCardsIntoHandEffect(cards);
                case TAPPED -> new PutCardsOntoBattlefieldEffect(cards).enteringTapped();
                case UNTAPPED -> new PutCardsOntoBattlefieldEffect(cards);
            });
        });
        return effects;
    }

    /** Where a leaves-the-battlefield ability returns an exiled card: its owner's hand, or the battlefield. */
    private enum LeavesTriggerReturn {
        UNTAPPED, TAPPED, TO_HAND
    }

    /** Returns cards exiled until an opponent of the new monarch becomes monarch. */
    public void returnExileReturnsOnOpponentBecomesMonarch(GameData gameData, UUID monarchPlayerId) {
        List<PendingExileReturn> pendingReturns = new ArrayList<>();
        gameData.exileReturnOnOpponentBecomesMonarch.entrySet().removeIf(entry -> {
            if (entry.getKey().equals(monarchPlayerId)) {
                return false;
            }
            pendingReturns.addAll(entry.getValue());
            return true;
        });
        returnTogether(gameData, pendingReturns.stream()
                .map(pending -> new EndedExile(null, pending))
                .toList());
    }

    /**
     * Returns the cards whose exile ended in one event to the zones they came from, those that enter the battlefield
     * as one entry batch (CR 610.3d), each with its own as-enters choices and Saga lore counter. A card that left the
     * exile stay its return is about is a new object and stays where it is (CR 400.7), and a token can't come back
     * (CR 111.8).
     */
    private void returnTogether(GameData gameData, List<EndedExile> endedExiles) {
        List<com.github.laxika.magicalvibes.model.BattlefieldEntryCard> entering = new ArrayList<>();
        for (EndedExile ended : endedExiles) {
            PendingExileReturn pending = ended.pending();
            Card exiledCard = pending.card();
            UUID ownerId = pending.controllerId();
            ExiledCardEntry exiled = gameData.findExiledCard(exiledCard.getId());
            if (exiled == null || !pending.isStillExiled(gameData)
                    || isToken(gameData, exiledCard) && !exiledCard.isTokenCard()) {
                log.info("Game {} - Exiled card {} is no longer in that exile, return skipped",
                        gameData.id, exiledCard.getName());
                continue;
            }
            if (!pending.returnToGraveyard() && !pending.returnToHand()) {
                entering.add(new com.github.laxika.magicalvibes.model.BattlefieldEntryCard(
                        ownerId, exiled.ownerId(), exiled.card(), Zone.EXILE, null)
                        .withTapped(pending.returnTapped())
                        .withReturnedWhenSourceLeft(ended.sourcePermanentId())
                        .putBy(pending.returnedBy()));
                continue;
            }
            gameData.removeFromExile(exiledCard.getId());
            String playerName = gameData.playerIdToName.get(ownerId);
            if (pending.returnToGraveyard()) {
                graveyardService.addCardToGraveyard(gameData, ownerId, exiledCard, Zone.EXILE);
                gameLogService.append(gameData,
                        GameLog.cardThen(exiledCard, " returns to " + playerName + "'s graveyard."));
            } else {
                gameData.addCardToHand(ownerId, exiledCard);
                gameLogService.append(gameData,
                        GameLog.cardThen(exiledCard, " returns to " + playerName + "'s hand."));
            }
            log.info("Game {} - {} returns from exile for {}", gameData.id, exiledCard.getName(), playerName);
        }
        if (!entering.isEmpty()) {
            battlefieldEntryBatchSupport.begin(gameData, entering);
        }
    }

    /** Gives each owner the relative order of the components which reached their ordered zone. */
    private void queueComponentOrders(GameData gameData, List<Card> components, UUID fallbackOwnerId,
                                      Zone destination, Integer position) {
        Map<UUID, List<Card>> cardsByOwner = new java.util.LinkedHashMap<>();
        Map<UUID, List<Card>> zones = destination == Zone.GRAVEYARD ? gameData.playerGraveyards : gameData.playerDecks;
        for (Card card : components) {
            if (isToken(gameData, card)) continue;
            UUID ownerId = ownerOfCard(gameData, card, fallbackOwnerId);
            List<Card> zone = zones.getOrDefault(ownerId, List.of());
            if (zone.stream().anyMatch(present -> present.getId().equals(card.getId()))) {
                cardsByOwner.computeIfAbsent(ownerId, ignored -> new ArrayList<>()).add(card);
            }
        }
        cardsByOwner.forEach((ownerId, cards) -> {
            if (cards.size() < 2) return;
            String zoneName = destination == Zone.GRAVEYARD ? "graveyard" : "library";
            var choice = new com.github.laxika.magicalvibes.model.PendingInteraction.LibraryReorder(
                    ownerId, List.copyOf(cards), false, ownerId,
                    "Choose the relative order of the merged permanent's cards in your " + zoneName + ".",
                    0, null, false, false, destination, position);
            if (!gameData.interaction.isAwaitingInput()) {
                interactionHandlerRegistry.begin(gameData, choice);
            } else {
                gameData.pendingInteractions.addLast(choice);
            }
        });
    }

    private UUID ownerOfCard(GameData gameData, Card card, UUID fallback) {
        UUID ownerId = gameData.ownerOf(card);
        return ownerId == null ? fallback : ownerId;
    }

    /**
     * Records a non-token card that has token status from a continuous effect, one that left before it in the same
     * event included (CR 603.10a).
     */
    private boolean markDynamicToken(GameData gameData, Permanent target) {
        Permanent batchSnapshot = snapshotOfLeaving(gameData, target);
        if (target.isMergedByMutation() || target.getCard().isToken()
                || !batchSnapshot.isLastKnownToken() && !gameQueryService.isToken(gameData, target)) {
            return false;
        }
        for (Card leaving : target.cardsLeavingBattlefield()) {
            gameData.dynamicTokenCardIds.add(leaving.getId());
        }
        return true;
    }

    private void clearDynamicToken(GameData gameData, Permanent target) {
        target.cardsLeavingBattlefield().forEach(card -> gameData.dynamicTokenCardIds.remove(card.getId()));
    }

    private boolean isToken(GameData gameData, Card card) {
        return card != null && (card.isToken() || gameData.dynamicTokenCardIds.contains(card.getId()));
    }

    /**
     * Records on the triggered abilities already on the stack whose source is an Aura enchanting the permanent that
     * dies the permanent's last-known controller (CR 608.2h) and the Aura as it is now, whatever their effects are:
     * "enchanted permanent's controller" can no longer be read from the permanent once it has left.
     */
    private static void recordEnchantedPermanentDeparture(GameData gameData, UUID dyingPermanentId,
                                                          UUID dyingPermanentControllerId) {
        Map<UUID, Permanent> auras = new LinkedHashMap<>();
        gameData.forEachPermanent((playerId, perm) -> auras.put(perm.getId(), perm));
        gameData.leavingTogether.forEach((id, leaving) -> auras.putIfAbsent(id, leaving.permanent()));
        for (Permanent perm : auras.values()) {
            if (!dyingPermanentId.equals(perm.getAttachedTo())
                    || perm.getCard().getSubtypes().contains(CardSubtype.EQUIPMENT)) {
                continue;
            }
            for (StackEntry pending : gameData.stack) {
                if (pending.getEntryType() == StackEntryType.TRIGGERED_ABILITY
                        && perm.getId().equals(pending.getSourcePermanentId())) {
                    pending.rememberRemovedPermanentController(dyingPermanentId, dyingPermanentControllerId);
                    if (pending.getSourcePermanentSnapshot() == null) {
                        pending.setSourcePermanentSnapshot(new Permanent(perm));
                    }
                }
            }
        }
    }
}
