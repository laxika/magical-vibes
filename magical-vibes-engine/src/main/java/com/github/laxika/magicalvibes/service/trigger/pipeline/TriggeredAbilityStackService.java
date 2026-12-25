package com.github.laxika.magicalvibes.service.trigger.pipeline;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.EffectRegistration;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.SagaChapterTargetGroup;
import com.github.laxika.magicalvibes.model.StackDoor;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TargetGroup;
import com.github.laxika.magicalvibes.model.TemporaryGlobalTriggeredAbility;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.condition.EntryFactCondition;
import com.github.laxika.magicalvibes.model.condition.EventFactCondition;
import com.github.laxika.magicalvibes.model.effect.BattlefieldAndGraveyardCardChoosingEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.EntryFacts;
import com.github.laxika.magicalvibes.model.effect.GraveyardCardChoosingEffect;
import com.github.laxika.magicalvibes.model.effect.TargetPredicate;
import com.github.laxika.magicalvibes.model.effect.TargetSpec;
import com.github.laxika.magicalvibes.model.filter.AnyTargetPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentTruePredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilter;
import com.github.laxika.magicalvibes.model.rules.DepartedAttachments;
import com.github.laxika.magicalvibes.model.rules.PermanentChangeEvent;
import com.github.laxika.magicalvibes.model.rules.ZoneChangeCause;
import com.github.laxika.magicalvibes.model.rules.ZoneChangeEvent;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.model.trigger.ChapterTrigger;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.PermanentChangeTrigger;
import com.github.laxika.magicalvibes.model.trigger.TriggerCondition;
import com.github.laxika.magicalvibes.model.trigger.TriggerLimit;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.ZoneChangeTrigger;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.TriggeredAbilityQueueService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.ConditionContext;
import com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService;
import com.github.laxika.magicalvibes.service.effect.GraveyardTargetingSupport;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.trigger.StackedModalTriggerService;
import com.github.laxika.magicalvibes.service.trigger.TriggerTargetCollector;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

/**
 * Puts a triggered ability that the pipeline matched on the stack:
 *
 * <ul>
 *   <li>the intervening "if" is checked as it triggers, and wraps its effects so it is checked again as it
 *       resolves (CR 603.4);</li>
 *   <li>a limit stops it from triggering again: once each turn, "do this only once each turn" (CR 603.2h), which
 *       the source's controller uses up by taking the action, and once;</li>
 *   <li>effects that make abilities trigger an additional time (Teysa Karlov's, Panharmonicon-like ones) add
 *       copies.</li>
 * </ul>
 * An ability of the source's own zone change ("when this dies", "leaves the battlefield", "is put into a graveyard
 * from anywhere", "when you sacrifice this") goes on the stack through {@link #trigger}, which records the event
 * whatever its effects are ({@code ownZoneChangeRecord}) and hands it to {@link #put}. It is one stack object (CR 603.3): a modal one waits for its mode (CR 603.3c), one that
 * targets for its targets as it goes on the stack and is removed if none is legal (CR 603.3d), and any other goes on
 * the stack through {@link StackDoor#enqueue}.
 * An ability that watches another object's zone change ("whenever a creature you control dies", a relation other
 * than {@code THIS}), and one of a card's own move out of a graveyard ("when this card leaves your graveyard", "when
 * this is put onto the battlefield from your graveyard", which is recorded as such a move is), goes through
 * {@link #triggerOnce}: {@link ZoneChangeRequests#zoneChangeRequest} records the event from the ability's trigger
 * and it goes through {@link #put}.
 * APNAP ordering (CR 603.3b) happens later, in {@code TriggeredAbilityQueueService.beginTriggerOrder}.
 */
@Service
public class TriggeredAbilityStackService extends StackDoor {

    /** Where the abilities that trigger inside {@link #holding} wait, on this thread only. */
    private static final ThreadLocal<Holding> HOLDING = new ThreadLocal<>();

    private final ConditionEvaluationService conditionEvaluationService;

    private final GameQueryService gameQueryService;

    private final GraveyardTargetingSupport graveyardTargetingSupport;

    private final GameLogService gameLogService;

    private final ZoneChangeRequests zoneChangeRequests;

    private final TargetTriggers targetTriggers;

    private final TriggeredAbilityQueueService triggeredAbilityQueueService;

    private final AmountEvaluationService amountEvaluationService;

    private final PredicateEvaluationService predicateEvaluationService;

    private final TriggerTargetCollector triggerTargetCollector;

    @org.springframework.beans.factory.annotation.Autowired
    @Lazy
    private com.github.laxika.magicalvibes.service.battlefield.GraveyardTargetingService graveyardTargetingService;

    @org.springframework.beans.factory.annotation.Autowired
    @Lazy
    private AttackTriggers attackTriggers;

    public TriggeredAbilityStackService(@Lazy ConditionEvaluationService conditionEvaluationService,
                                        @Lazy GameQueryService gameQueryService,
                                        @Lazy GraveyardTargetingSupport graveyardTargetingSupport,
                                        @Lazy GameLogService gameLogService,
                                        @Lazy ZoneChangeRequests zoneChangeRequests,
                                        @Lazy TargetTriggers targetTriggers,
                                        @Lazy TriggeredAbilityQueueService triggeredAbilityQueueService,
                                        @Lazy AmountEvaluationService amountEvaluationService,
                                        @Lazy PredicateEvaluationService predicateEvaluationService,
                                        @Lazy TriggerTargetCollector triggerTargetCollector) {
        this.predicateEvaluationService = predicateEvaluationService;
        this.triggerTargetCollector = triggerTargetCollector;
        this.zoneChangeRequests = zoneChangeRequests;
        this.targetTriggers = targetTriggers;
        this.triggeredAbilityQueueService = triggeredAbilityQueueService;
        this.conditionEvaluationService = conditionEvaluationService;
        this.gameQueryService = gameQueryService;
        this.graveyardTargetingSupport = graveyardTargetingSupport;
        this.gameLogService = gameLogService;
        this.amountEvaluationService = amountEvaluationService;
    }

    /**
     * Which kind of the source's own zone change triggered the ability. The constants are in the order the abilities
     * of one event's moving objects are put on the stack, before their controllers order them (CR 603.3b).
     */
    public enum OwnZoneChange {
        /** Left the battlefield for any zone (CR 603.6c). */
        LEAVES,
        /** Arrived in a zone other than the battlefield: a graveyard from anywhere, a hand, a library, the stack. */
        ARRIVES,
        /** Put into a graveyard from the battlefield (CR 700.4). */
        DIES,
        /** Sacrificed (CR 701.21a). */
        SACRIFICED
    }

    /** The kind of the source's own zone change {@code trigger} is. */
    public static OwnZoneChange ownZoneChangeOf(ZoneChangeTrigger trigger) {
        if (trigger.causes().contains(ZoneChangeCause.SACRIFICE)) {
            return OwnZoneChange.SACRIFICED;
        }
        if (trigger.from().equals(Set.of(Zone.BATTLEFIELD))) {
            return trigger.to() == Zone.GRAVEYARD ? OwnZoneChange.DIES : OwnZoneChange.LEAVES;
        }
        return OwnZoneChange.ARRIVES;
    }

    /**
     * Triggers {@code candidate}'s ability for {@code event}, which met its trigger condition {@code trigger},
     * unless its options or wrappers keep it from triggering.
     */
    public void trigger(GameData gameData, TriggerCandidate candidate, ZoneChangeEvent event,
                        ZoneChangeTrigger trigger) {
        if (trigger.relation() != ObjectRelation.THIS || trigger.from().equals(Set.of(Zone.GRAVEYARD))) {
            triggerOnce(gameData, candidate, List.of(event), trigger);
            return;
        }
        TriggerOptions options = candidate.ability().options();
        Permanent source = candidate.sourceAsPermanent();
        ConditionContext context = ConditionContext.forPermanent(source, candidate.controllerId())
                .withGainLink(candidate.ability().gainLink());
        if (candidate.delayed() != null && event.permanent() != null) {
            // A delayed ability about the permanent that moved ("when that creature dies, if it has an egg counter on
            // it"): its "if" reads that permanent, as it last existed on the battlefield (CR 603.4, 603.10a).
            context = context.withTriggeringPermanentId(event.permanent().getId());
        }
        if (options.eventCondition() != null
                && !conditionEvaluationService.isMet(gameData, options.eventCondition(), context)) {
            return;
        }
        OwnZoneChange kind = ownZoneChangeOf(trigger);
        Card card = candidate.sourceCard();
        Permanent lastKnown = event.permanent();
        boolean creatureDied = event.died() && lastKnown != null && lastKnown.getCard().hasType(CardType.CREATURE);
        TriggeredAbilityRequest.TriggerRecord record = ownZoneChangeRecord(gameData, candidate, event);
        // A delayed ability about the permanent (CR 603.7c) has its maker's source as its own (CR 603.7d, 603.7e).
        TriggeredAbilityRequest request = new TriggeredAbilityRequest(candidate.ability(), card,
                candidate.sourcePermanent(), candidate.controllerId(), card.getName() + "'s ability",
                context, candidate.delayed() == null ? record
                : EventAbilitySupport.delayedRecord(candidate.delayed(), aboutRecord(gameData, record, event)));
        if (creatureDied) {
            // A creature dying is told apart, so "a creature you control" doublers (Delney, Streetwise Lookout) judge
            // the creature by its last-known controller and see one that died in the same event (CR 603.10a); one
            // that triggers on its sacrifice isn't caused by a creature dying (Teysa Karlov's ruling).
            request = request.withCause(new TriggerCause.CreatureDied());
            if (kind != OwnZoneChange.SACRIFICED) {
                request = request.withCreatureDying();
            }
        }
        if (put(gameData, request) && (kind == OwnZoneChange.LEAVES || kind == OwnZoneChange.ARRIVES)) {
            gameLogService.append(gameData, GameLog.abilityTriggers(card));
        }
    }

    /**
     * The record of {@code candidate}'s ability of its source's own zone change {@code event}, whatever its effects
     * are: the source as it last existed on the battlefield (its snapshot, how it was cast) and as the triggering
     * permanent with what was attached to it ("its counters", "that creature", CR 603.10a), its last-known power (the
     * event value, and at least 0 as the power an amount reads), mana value and controller, the card it left as with
     * the incarnation it has in its new zone ("return it", "if this card is in your graveyard", CR 400.7: the
     * graveyard's, or the exile zone's for "is put into exile from the battlefield") and the card its linked ability
     * exiled (CR 607.2a).
     */
    /**
     * {@code record} of a delayed ability about the permanent that moved in {@code event} ("when that creature dies
     * this turn"), whose source is the spell or ability that created it, not that permanent (CR 603.7d, 603.7e): it
     * also names the card the permanent became, in the exile it went to as that exile object (CR 400.7), and the
     * player who controlled it as it left ("that creature's controller", CR 603.10a).
     */
    private TriggeredAbilityRequest.TriggerRecord aboutRecord(GameData gameData,
                                                              TriggeredAbilityRequest.TriggerRecord record,
                                                              ZoneChangeEvent event) {
        Permanent lastKnown = event.permanent();
        Card moved = lastKnown == null ? event.card()
                : lastKnown.getOriginalCard() != null ? lastKnown.getOriginalCard() : lastKnown.getCard();
        Long exileStay = event.to() == Zone.EXILE && moved != null
                ? gameData.exileEntryVersions.getOrDefault(moved.getId(), 0L) : null;
        LeavingComponents components = LeavingComponents.of(gameData, event);
        UUID controllerId = event.controllerId();
        return entry -> {
            record.stamp(entry);
            components.stamp(entry);
            if (moved != null && entry.getTriggeringCardId() == null) {
                entry.setTriggeringCardId(moved.getId());
            }
            if (exileStay != null) {
                entry.setTriggeringCardExileEntryVersion(exileStay);
            }
            if (controllerId != null) {
                entry.setTriggeringPermanentControllerId(controllerId);
            }
        };
    }

    private TriggeredAbilityRequest.TriggerRecord ownZoneChangeRecord(GameData gameData, TriggerCandidate candidate, ZoneChangeEvent event) {
        Card card = candidate.sourceCard();
        Permanent sourceSnapshot = candidate.sourcePermanent() == null ? null
                : new Permanent(candidate.sourcePermanent());
        boolean alternateCost = candidate.sourcePermanent() != null && candidate.sourcePermanent().isAlternateCost();
        Permanent lastKnown = event.permanent();
        int power = lastKnown == null ? 0
                : lastKnown.getLastKnownPower() != null ? lastKnown.getLastKnownPower()
                : gameQueryService.ownPower(gameData, lastKnown);
        int manaValue = lastKnown != null ? gameQueryService.getPermanentManaValue(gameData, lastKnown)
                : gameData.manaValueOf(card);
        Card movedCard = event.leftBattlefield() && lastKnown != null && lastKnown.getOriginalCard() != null
                ? lastKnown.getOriginalCard() : card;
        Long graveyardStay = event.to() == Zone.GRAVEYARD ? gameData.graveyardEntryVersion(movedCard.getId()) : null;
        Card imprinted = event.leftBattlefield() ? gameData.getImprintedCard(card) : null;
        Long exileStay = event.leftBattlefield() && event.to() == Zone.EXILE && exileOnly(candidate.ability())
                ? gameData.exileEntryVersions.getOrDefault(movedCard.getId(), 0L) : null;
        // "Return it" of a dies or leaves ability finds the card in the graveyard alone, unless it is about its exile.
        // An ability that triggers on the card going there "from anywhere" is that card's alone (CR 603.6c).
        LeavingComponents components = sourceSnapshot != null
                && (event.to() == Zone.GRAVEYARD || exileStay != null)
                ? LeavingComponents.of(gameData, event) : null;
        return entry -> {
            entry.setNonTargeting(true);
            if (sourceSnapshot != null) {
                entry.setSourcePermanentSnapshot(sourceSnapshot);
                // How it was cast, for an "if" read after it left: a blitz-only death trigger.
                entry.setAlternateCost(alternateCost);
            }
            entry.setEventValue(power);
            entry.setTriggeringPermanentPowerAtTrigger(Math.max(0, power));
            entry.setDyingPermanentManaValue(manaValue);
            if (graveyardStay != null) {
                entry.setTriggeringCard(movedCard.getId(), graveyardStay);
            }
            if (event.leftBattlefield()) {
                entry.setTriggeringPermanent(lastKnown, event.attachments());
                if (components != null) {
                    components.stamp(entry);
                }
                if (imprinted != null) {
                    entry.setLinkedExiledCardId(imprinted.getId());
                }
                if (exileStay != null) {
                    // "When this is put into exile from the battlefield" refers to the exile object it just became
                    // (CR 400.7), so a later exile of the card is another object.
                    entry.setTriggeringCardExileEntryVersion(exileStay);
                }
            }
        };
    }

    /**
     * Triggers {@code candidate}'s ability of another object's zone change once for {@code events}, the zone changes of
     * one batch that met its trigger condition {@code trigger}: once for the one event of an ability that triggers for
     * each, once for all of them for "one or more" (CR 603.2c). Its event condition is judged here;
     * {@link ZoneChangeRequests#zoneChangeRequest} judges what the trigger adds to the match and records the
     * event, and it goes on the stack through {@link #put}.
     */
    public void triggerOnce(GameData gameData, TriggerCandidate candidate, List<ZoneChangeEvent> events,
                            ZoneChangeTrigger trigger) {
        TriggerOptions options = candidate.ability().options();
        ConditionContext context = triggeringContext(gameData, candidate.sourceAsPermanent(),
                candidate.controllerId(), events.getFirst()).withGainLink(candidate.ability().gainLink());
        if (options.eventCondition() != null
                && !conditionEvaluationService.isMet(gameData, options.eventCondition(), context)) {
            return;
        }
        TriggeredAbilityRequest request = zoneChangeRequests.zoneChangeRequest(gameData, candidate, trigger,
                events, context);
        if (request != null && put(gameData, request)) {
            gameLogService.append(gameData, GameLog.abilityTriggers(candidate.sourceCard()));
        }
    }

    /**
     * Triggers {@code candidate}'s ability once for {@code events}, the permanents phasing, transforming or being
     * turned face up in one batch that met its trigger condition {@code trigger}: one event for an ability that
     * triggers for each, all of them for "one or more". Its event condition is judged here, with the permanent that
     * changed as the event's object ("if it's a creature", Trail of Mystery); its collector records the event
     * ({@link ZoneChangeRequests#permanentChangeRequest}), and it goes on the stack through {@link #put}.
     */
    public void triggerPermanentChange(GameData gameData, TriggerCandidate candidate, List<PermanentChangeEvent> events,
                                       PermanentChangeTrigger trigger) {
        TriggerOptions options = candidate.ability().options();
        UUID changedId = events.getFirst().permanent().getId();
        ConditionContext context = ConditionContext.forPermanent(candidate.sourceAsPermanent(), candidate.controllerId())
                .withTargetId(changedId).withTriggeringPermanentId(changedId)
                .withGainLink(candidate.ability().gainLink());
        if (options.eventCondition() != null
                && !conditionEvaluationService.isMet(gameData, options.eventCondition(), context)) {
            return;
        }
        if (put(gameData, zoneChangeRequests.permanentChangeRequest(gameData, candidate, trigger, events,
                context))) {
            gameLogService.append(gameData, GameLog.abilityTriggers(candidate.sourceCard()));
        }
    }

    /**
     * The stack door: puts {@code request}'s ability on the stack, the same way for every ability.
     *
     * <ol>
     *   <li>Its intervening "if" is judged as it triggers, in the request's context, and wraps each effect to be judged
     *       again as it resolves (CR 603.4), but for one about the attack as declared, whose answer is fixed, and for a
     *       modal ability whose mode is chosen as it goes on the stack, which the card writes into each mode. Its limit
     *       ("triggers only once each turn", "only once", "do this only once each turn", CR 603.2h) keeps it from
     *       triggering again and is marked; effects that make it trigger an additional time add stack objects (CR
     *       603.3), unless it triggers only once each turn.</li>
     *   <li>One stack entry is built of its effects as the card wrote them (CR 603.3); a "you may" stays among them and
     *       is asked as it resolves (CR 603.5).</li>
     *   <li>The request's record stamps the event on the entry, whatever the effects are.</li>
     *   <li>A mode chosen as it triggers is announced (CR 603.3c) and its targets are chosen (CR 603.3d): the door
     *       parks the entry with the choice ({@link StackEntry#isParkedAtStackDoor()}), and the choice's handler
     *       finishes it ({@link #finishParked}). An effect with a target chooses it, unless the event names the object
     *       it acts on ("that creature", a non-targeting {@code targetId} other than the source, CR 115.10a) and the
     *       card declares no target for it. An ability with no legal choice is removed.</li>
     *   <li>An ability that chooses nothing goes to {@link StackDoor#enqueue}; its controller orders it among the
     *       others later (CR 603.3b).</li>
     * </ol>
     * The door never reads an effect's class: what it needs of an effect it asks through {@code CardEffect}.
     *
     * @return whether the ability triggered
     */
    public boolean put(GameData gameData, TriggeredAbilityRequest request) {
        return put(gameData, request, (effects, copies, randomMode) -> {
            Holding holding = HOLDING.get();
            if (holding != null && holding.gameData() == gameData) {
                holdUnchosen(gameData, holding.triggers(), request, effects, copies);
                return;
            }
            if (gameData.manaAbilityResolutionDepth > 0 || gameData.manaAbilityActivationDepth > 0) {
                holdUnchosen(gameData, gameData.pendingManaAbilityTriggers, request, effects, copies);
                return;
            }
            if (gameData.holdsTriggersForCopies()) {
                holdUnchosen(gameData, gameData.triggersHeldForCopies, request, effects, copies);
                return;
            }
            int previousCopies = gameData.beginTriggeredAbilityCopies(copies);
            try {
                gameData.routeTriggeredAbility(() -> route(gameData, request, effects, randomMode));
            } finally {
                gameData.restoreTriggeredAbilityCopies(previousCopies);
            }
        });
    }

    /**
     * Runs {@code triggering} with every ability {@link #put} triggers in {@code gameData} held in {@code triggers}, in
     * the order they trigger. They have triggered, and used up their limits, but go on the stack later, each through
     * {@link #putHeld}: the abilities combat damage triggers wait until the state-based actions it causes have been
     * performed (CR 603.3, 704.3).
     */
    public void holding(GameData gameData, List<StackEntry> triggers, Runnable triggering) {
        Holding previous = HOLDING.get();
        HOLDING.set(new Holding(gameData, triggers));
        try {
            triggering.run();
        } finally {
            if (previous == null) {
                HOLDING.remove();
            } else {
                HOLDING.set(previous);
            }
        }
    }

    /** The list {@code gameData}'s triggered abilities are held in. */
    private record Holding(GameData gameData, List<StackEntry> triggers) {
    }

    /**
     * Holds an ability in {@code holding}; it goes on the stack the next time a player would receive priority
     * (CR 603.3). One that triggered while a mana ability was activated or resolved (Sanguine Bond, triggered by
     * Pristine Talisman's life gain; Disciple of the Vault, by an artifact sacrificed for mana) waits in
     * {@link GameData#pendingManaAbilityTriggers}, which for a mana ability activated to pay a cost is until after
     * the spell or ability is put on the stack (CR 601.2g, 605.3a). One that triggered while copies made together
     * were being put on the stack waits in {@link GameData#triggersHeldForCopies} until the last of them is there,
     * and one that triggered inside {@link #holding} in its list. Its mode and targets are chosen then, as it goes there (CR 603.3c, 603.3d), so each entry, its record stamped,
     * waits unchosen for {@link #putHeld}.
     */
    private static void holdUnchosen(GameData gameData, List<StackEntry> holding, TriggeredAbilityRequest request,
                                     List<CardEffect> effects, int copies) {
        for (int copy = 0; copy < copies; copy++) {
            StackEntry entry = abilityEntry(gameData, request, effects);
            entry.setHeldUnchosen(true);
            holding.add(entry);
        }
    }

    /**
     * The stack door for a triggered mana ability (CR 605.1b), which follows the rules of every other triggered
     * ability (CR 605.4) but doesn't go on the stack: it resolves immediately after the mana ability that triggered it
     * (CR 605.4a). It triggers as {@link #put} says (its intervening "if", its limit, the additional times it triggers,
     * CR 603.2d), and each entry, its record stamped, is handed to {@code resolveAtOnce}.
     *
     * @return whether the ability triggered
     */
    public boolean putManaAbility(GameData gameData, TriggeredAbilityRequest request,
                                  Consumer<StackEntry> resolveAtOnce) {
        return put(gameData, request, (effects, copies, randomMode) -> {
            for (int copy = 0; copy < copies; copy++) {
                StackEntry entry = abilityEntry(gameData, request, effects);
                gameData.routeTriggeredAbility(() -> {
                    // A choice it asks as it resolves is the ability's own: the entry is its record.
                    handOff(gameData, entry);
                    resolveAtOnce.accept(entry);
                });
            }
        });
    }

    /**
     * The stack door for a triggered ability of a permanent tapped for mana whose record isn't complete yet: the type
     * of mana the tap produced, which its effects read, waits for the tapped permanent's own mana choice. It triggers as
     * {@link #put} says, and each entry, its record stamped, waits in {@link GameData#pendingManaAbilityTriggers}
     * ({@link StackEntry#isAwaitingProducedManaColor()}) until that choice: a triggered mana ability is then resolved at
     * once (CR 605.4a) by the choice's handler, and any other goes on the stack through {@link #putHeld}.
     *
     * @return whether the ability triggered
     */
    public boolean holdForProducedMana(GameData gameData, TriggeredAbilityRequest request) {
        return put(gameData, request, (effects, copies, randomMode) -> {
            for (int copy = 0; copy < copies; copy++) {
                StackEntry entry = abilityEntry(gameData, request, effects);
                entry.setAwaitingProducedManaColor(true);
                gameData.pendingManaAbilityTriggers.add(entry);
            }
        });
    }

    /**
     * Puts {@code held} on the stack: an ability {@link #holdForProducedMana} held until the tapped permanent's mana
     * choice completed its record, or one held because it triggered while a mana ability resolved, while copies made
     * together were being put on the stack or as combat damage was dealt ({@link #holdUnchosen}). Its mode and
     * targets are chosen as it goes there (CR 603.3c, 603.3d), and with no legal choice it is removed.
     */
    public void putHeld(GameData gameData, StackEntry held) {
        if (!held.isAwaitingProducedManaColor() && !held.isHeldUnchosen()) {
            throw new IllegalArgumentException("Not a held triggered ability: " + held.getDescription());
        }
        held.setAwaitingProducedManaColor(false);
        held.setHeldUnchosen(false);
        Permanent source = held.getSourcePermanentId() == null ? null
                : gameQueryService.findPermanentById(gameData, held.getSourcePermanentId());
        gameData.routeTriggeredAbility(() -> routeEntry(gameData, held, held.getEffectsToResolve(),
                ConditionContext.forStackEntry(held), source != null ? source : held.getSourcePermanentSnapshot(),
                false));
    }

    /**
     * The stack door for an ability whose targets were announced before it triggered: the targets announced with the
     * cycling ability whose activation triggers it ("when you cycle this card, destroy up to X target artifacts",
     * Rampaging War Mammoth), which the request's record stamps (none, for "up to" with none announced). It triggers as
     * {@link #put} says and goes on the stack with those targets; nothing is chosen for it.
     *
     * @return whether the ability triggered
     */
    public boolean putWithAnnouncedTargets(GameData gameData, TriggeredAbilityRequest request) {
        return put(gameData, request, (effects, copies, randomMode) -> {
            int previousCopies = gameData.beginTriggeredAbilityCopies(copies);
            try {
                gameData.routeTriggeredAbility(() -> {
                    StackEntry entry = abilityEntry(gameData, request, effects);
                    handOff(gameData, entry);
                    enqueue(gameData, entry);
                });
            } finally {
                gameData.restoreTriggeredAbilityCopies(previousCopies);
            }
        });
    }

    /**
     * What the door does with an ability that triggered: its effects as written, how many times it triggered, and the
     * mode chosen at random as it triggered, or {@code null}.
     */
    @FunctionalInterface
    private interface Router {
        void route(List<CardEffect> effects, int copies, ChooseOneEffect.ChooseOneOption randomMode);
    }

    private boolean put(GameData gameData, TriggeredAbilityRequest request, Router router) {
        TriggeredAbility ability = request.ability();
        TriggerOptions options = ability.options();
        TemporaryGlobalTriggeredAbility usedOnce = request.record() instanceof EventAbilitySupport.DelayedRecord delayed
                && delayed.delayed().triggersOnce() ? delayed.delayed() : null;
        if (usedOnce != null && !usedOnce.boon()) {
            // Its trigger event occurred: one with no stated duration, or a "when you next ...", triggers only this
            // once, whether or not its "if" holds as it does (CR 603.7b, 603.4).
            gameData.useDelayedAbility(usedOnce);
        }
        Condition interveningIf = options.interveningIf();
        if (interveningIf != null && !conditionEvaluationService.isMet(gameData, interveningIf, request.ifContext())) {
            return false;
        }
        if (usedOnce != null && usedOnce.boon()) {
            // A boon is used up as it triggers, so one whose "if" doesn't hold waits for an event where it does
            // (Underbridge Warlock); one with uses left stays.
            gameData.useDelayedAbility(usedOnce);
        }
        UUID limitSourceId = request.sourcePermanent() != null ? request.sourcePermanentId()
                : request.sourceCard().getId();
        if (limitReached(gameData, options.limit(), limitSourceId, ability.limitKey(), request.limitCreatureId())) {
            return false;
        }
        if (request.cause() instanceof TriggerCause.Entered && request.sourcePermanent() != null
                && gameQueryService.areOpponentPermanentETBTriggersSuppressed(gameData, request.controllerId())) {
            // "Permanents entering the battlefield don't cause abilities of permanents your opponents control to
            // trigger" (Elesh Norn, Mother of Machines).
            return false;
        }
        Written first = write(gameData, request, interveningIf);
        if (first == null) {
            return false;
        }
        int copies = options.limit() == TriggerLimit.ONCE_EACH_TURN ? 1
                : request.sourcePermanent() == null ? 1 + emblemAdditionalTriggers(gameData, request)
                : 1 + gameQueryService.countAdditionalTriggeredAbilityTriggers(gameData, request.controllerId(),
                        request.sourcePermanent(), request.attackCaused(), request.cause())
                + eventAdditionalTriggers(gameData, request);
        if (first.randomMode() == null) {
            router.route(first.effects(), copies, null);
        } else {
            // Each time the ability triggers is an ability of its own (CR 603.2d), whose mode is chosen at random as
            // it is put on the stack (CR 603.3c): an additional time chooses its mode again.
            router.route(first.effects(), 1, first.randomMode());
            for (int copy = 1; copy < copies; copy++) {
                Written next = write(gameData, request, interveningIf);
                if (next != null) {
                    router.route(next.effects(), 1, next.randomMode());
                }
            }
        }
        markLimit(gameData, options.limit(), limitSourceId, ability.limitKey(), request.limitCreatureId());
        return true;
    }

    /** The effects one instance of a triggered ability is put on the stack with, and its mode chosen at random. */
    private record Written(List<CardEffect> effects, ChooseOneEffect.ChooseOneOption randomMode) {
    }

    /**
     * The effects {@code request}'s ability is put on the stack with as it triggers: a "choose one at random" replaced
     * by the mode chosen now (CR 603.3c), an entering permanent's facts judged ({@link #asItTriggersOnEntering}), and
     * the intervening "if" carried by each effect it is checked again for (CR 603.4). {@code null} when the ability
     * doesn't trigger or is removed: no mode can be chosen, or an "if" fixed as the permanent entered isn't met.
     */
    private Written write(GameData gameData, TriggeredAbilityRequest request, Condition interveningIf) {
        TriggeredAbility ability = request.ability();
        List<CardEffect> written = new ArrayList<>(ability.effects().size());
        ChooseOneEffect.ChooseOneOption randomMode = null;
        for (EffectRegistration registration : ability.effects()) {
            List<ChooseOneEffect.ChooseOneOption> randomModes = registration.effect().modesChosenAtRandomAsItTriggers();
            if (randomModes == null) {
                written.add(registration.effect());
                continue;
            }
            ChooseOneEffect.ChooseOneOption mode = chooseRandomModeAsItTriggers(gameData, request, randomModes);
            if (mode == null) {
                // No mode can be chosen: the ability is removed from the stack (CR 603.3c).
                return null;
            }
            randomMode = mode;
            written.addAll(mode.effectsForSelection());
        }
        if (ownEntry(request)) {
            written = asItTriggersOnEntering(gameData, request, written);
            if (written.isEmpty() && !ability.effects().isEmpty()) {
                // An "if" fixed as the permanent entered that isn't met: the ability doesn't trigger (CR 603.4).
                return null;
            }
        }
        List<CardEffect> effects = new ArrayList<>(written.size());
        for (CardEffect effect : written) {
            boolean judgedOnce = interveningIf == null || EventFactCondition.isEventFact(interveningIf)
                    // A fact fixed as the object entered ("if you cast it", "if it was kicked") is judged as an
                    // entering object triggers the ability; the stack entry can't always read how it was cast.
                    || EntryFactCondition.isEntryFact(interveningIf)
                    && request.cause() instanceof TriggerCause.Entered
                    || effect.modesChosenAsItTriggers() != null;
            effects.add(judgedOnce ? effect : new ConditionalEffect(interveningIf, effect));
        }
        return new Written(effects, randomMode);
    }

    /**
     * Whether {@code request}'s ability is its source's own "when this enters" ability, triggered by that permanent
     * entering ({@link TriggerCause.Entered} of the source itself, CR 603.6a).
     */
    private static boolean ownEntry(TriggeredAbilityRequest request) {
        return request.cause() instanceof TriggerCause.Entered entering
                && java.util.Objects.equals(entering.enteringPermanentId(), request.sourcePermanentId())
                && request.ability().hasOwnEntry();
    }

    /**
     * {@code written}, the effects of an entering permanent's own ability, as the ability triggers
     * ({@link CardEffect#asItTriggersOnEntering}): a fact fixed as the permanent entered (how it was cast, judged in
     * the request's context, which the collector gives those facts; its evoke cost or tribute paid) is judged now, as
     * the stack entry can't read how the permanent was cast, and an effect it leaves out is dropped.
     */
    private List<CardEffect> asItTriggersOnEntering(GameData gameData, TriggeredAbilityRequest request,
                                                    List<CardEffect> written) {
        Permanent entering = request.sourcePermanent();
        EntryFacts facts = new EntryFacts() {
            @Override
            public boolean isMet(Condition condition) {
                return conditionEvaluationService.isMet(gameData, condition, request.ifContext());
            }

            @Override
            public boolean evoked() {
                return entering != null && entering.isEvoked();
            }

            @Override
            public boolean tributePaid() {
                return entering != null && entering.isTributePaid();
            }
        };
        List<CardEffect> judged = new ArrayList<>(written.size());
        for (CardEffect effect : written) {
            CardEffect asTriggered = effect.asItTriggersOnEntering(facts);
            if (asTriggered != null) {
                judged.add(asTriggered);
            }
        }
        return judged;
    }

    /**
     * A new stack entry of an ability a resolving spell or ability makes or made: a reflexive ability ("when you do",
     * CR 603.12) or a delayed one that has triggered (CR 603.7), with {@code sourceCard} and {@code sourcePermanentId}
     * as its source and {@code controllerId} as its controller (CR 603.7d, 603.7e). Its maker stamps on it what the
     * ability records (what the resolution that made it was about, "that creature", "that much") and hands it to
     * {@link #putMade}, which alone puts it toward the stack.
     */
    public static StackEntry madeAbility(Card sourceCard, UUID controllerId, String description,
                                         List<CardEffect> effects, int xValue, UUID sourcePermanentId) {
        return newTriggeredEntry(sourceCard, controllerId, description,
                new ArrayList<>(effects), xValue, null, sourcePermanentId, null, null, null);
    }

    /** {@link #madeAbility(Card, UUID, String, List, int, UUID)} with no X and no source permanent. */
    public static StackEntry madeAbility(Card sourceCard, UUID controllerId, String description,
                                         List<CardEffect> effects) {
        return newTriggeredEntry(sourceCard, controllerId, description,
                new ArrayList<>(effects), 0, null, null, null, null, null);
    }

    /** {@link #madeAbility(Card, UUID, String, List, int, UUID)} with no source permanent. */
    public static StackEntry madeAbility(Card sourceCard, UUID controllerId, String description,
                                         List<CardEffect> effects, int xValue) {
        return newTriggeredEntry(sourceCard, controllerId, description,
                new ArrayList<>(effects), xValue, null, null, null, null, null);
    }

    /**
     * {@link #madeAbility(Card, UUID, String, List, int, UUID)} about {@code targetId}: the object or player the
     * resolution that made it named, or {@code null}.
     */
    public static StackEntry madeAbility(Card sourceCard, UUID controllerId, String description,
                                         List<CardEffect> effects, UUID targetId, UUID sourcePermanentId) {
        return newTriggeredEntry(sourceCard, controllerId, description,
                new ArrayList<>(effects), 0, targetId, sourcePermanentId, null, null, null);
    }

    /** {@link #madeAbility(Card, UUID, String, List, UUID, UUID)} about an object in {@code targetZone}. */
    public static StackEntry madeAbility(Card sourceCard, UUID controllerId, String description,
                                         List<CardEffect> effects, UUID targetId, Zone targetZone) {
        return newTriggeredEntry(sourceCard, controllerId, description,
                new ArrayList<>(effects), 0, targetId, null, targetZone, null, null);
    }

    /** {@link #madeAbility(Card, UUID, String, List, UUID, Zone)} with a source permanent. */
    public static StackEntry madeAbility(Card sourceCard, UUID controllerId, String description,
                                         List<CardEffect> effects, UUID targetId, Zone targetZone,
                                         UUID sourcePermanentId) {
        return newTriggeredEntry(sourceCard, controllerId, description,
                new ArrayList<>(effects), 0, targetId, sourcePermanentId, targetZone, null, null);
    }

    /**
     * {@link #madeAbility(Card, UUID, String, List, int, UUID)} about the objects {@code targetIds} (the creatures a
     * delayed ability was made about), with {@code sourcePermanentId} as its source.
     */
    public static StackEntry madeAbility(Card sourceCard, UUID controllerId, String description,
                                         List<CardEffect> effects, UUID sourcePermanentId, List<UUID> targetIds) {
        return newTriggeredEntry(sourceCard, controllerId, description,
                new ArrayList<>(effects), 0, null, sourcePermanentId, null, null, targetIds);
    }

    /** {@link #madeAbility(Card, UUID, String, List)} about the cards {@code targetCardIds}. */
    public static StackEntry madeAbility(Card sourceCard, UUID controllerId, String description,
                                         List<CardEffect> effects, List<UUID> targetCardIds) {
        return newTriggeredEntry(sourceCard, controllerId, description,
                new ArrayList<>(effects), 0, null, null, null, targetCardIds, null);
    }

    /**
     * Whether {@code made}'s maker gave it its targets: a target it chose (not "that player" or "that creature" the
     * ability acts on without targeting it, CR 115.10a), several targets, or target cards.
     */
    private static boolean givenTargets(StackEntry made) {
        return made.getTargetId() != null && !made.isNonTargeting() || !made.getTargetIds().isEmpty()
                || made.getTargetCardIds() != null && !made.getTargetCardIds().isEmpty();
    }

    /** {@link #putMade(GameData, StackEntry, int)} as one stack object. */
    public void putMade(GameData gameData, StackEntry made) {
        putMade(gameData, made, 1);
    }

    /**
     * The stack door for a reflexive ability a resolving spell or ability makes ({@link #madeAbility}), which triggers
     * during the resolution that made it (CR 603.12). Its entry, stamped by its maker with what the resolution was
     * about, goes on the stack as {@link #put} puts any other: a mode chosen as it triggers is announced
     * (CR 603.3c) and its targets are chosen (CR 603.3d), and an ability with no legal choice is removed. "That player"
     * the resolution was about stands in for an effect's target only as {@link #put} judges an event's object. Targets
     * its maker gave it are its own, and nothing is chosen again. The "triggers an additional time" effects don't count
     * it: {@code copies} stack objects are put for it (a dungeon room's ability, CR 309.4c, is one per venture).
     */
    public void putMade(GameData gameData, StackEntry made, int copies) {
        putMade(gameData, made, copies, false);
    }

    /**
     * The stack door for a delayed triggered ability ({@link #madeAbility}) whose event has happened (CR 603.7): it
     * keeps the source and controller its maker gave it (CR 603.7d, 603.7e). The object or player its maker made it
     * about ("that creature", "that card", "that player", targeted or not) is what it acts on, and nothing is chosen
     * for it, as for an ability its maker marked non-targeting (it acts on the objects it records, CR 603.7c); any
     * other chooses its mode and targets as {@link #putMade} does.
     */
    public void putDelayed(GameData gameData, StackEntry made) {
        putMade(gameData, made, 1, true);
    }

    /**
     * The stack door for an inherent triggered ability of a rule, which has no source and is controlled by
     * {@code controllerId} (an exception to CR 113.8): the monarch's (CR 726.2), the initiative's (CR 727.2), rad
     * counters' (CR 729.1), speed's (CR 702.179d) and the planeswalking ability (CR 901.8). Its collector has judged its
     * trigger event, its intervening "if" and its limit. It is no permanent's ability, so no "triggers an additional
     * time" effect counts it, and none of these abilities targets: it goes on the stack as one object of
     * {@code effects}, with {@code record} stamped on it.
     */
    public void putInherent(GameData gameData, UUID controllerId, String description, List<CardEffect> effects,
                            TriggeredAbilityRequest.TriggerRecord record) {
        StackEntry entry = newTriggeredEntry(null, controllerId, description, new ArrayList<>(effects), 0, null, null,
                null, null, null);
        record.stamp(entry);
        // The player it acts on is the record's, named without targeting ("its controller becomes the monarch").
        if (!entry.isNonTargeting() && effects.stream().anyMatch(effect -> effect.targetSpec().declaredTarget() != null)) {
            throw new IllegalArgumentException("An inherent ability of a rule targets nothing: " + description);
        }
        int previousCopies = gameData.beginTriggeredAbilityCopies(1);
        try {
            gameData.routeTriggeredAbility(() -> {
                handOff(gameData, entry);
                enqueue(gameData, entry);
            });
        } finally {
            gameData.restoreTriggeredAbilityCopies(previousCopies);
        }
    }

    private void putMade(GameData gameData, StackEntry made, int copies, boolean delayed) {
        if (made.getEntryType() != StackEntryType.TRIGGERED_ABILITY) {
            throw new IllegalArgumentException("Not a triggered ability: " + made.getDescription());
        }
        Permanent sourcePermanent = made.getSourcePermanentId() == null ? null
                : gameQueryService.findPermanentById(gameData, made.getSourcePermanentId());
        if (sourcePermanent != null && made.getSourcePermanentSnapshot() == null) {
            // The source as it is when the ability triggers, read if it leaves before the ability resolves (CR 608.2h).
            made.setSourcePermanentSnapshot(new Permanent(sourcePermanent));
        }
        if (sourcePermanent == null) {
            sourcePermanent = made.getSourcePermanentSnapshot();
        }
        Permanent source = sourcePermanent;
        made.setMadeByResolution(true);
        if (!delayed && made.getActivePlayerId() == null) {
            // A reflexive ability names the player whose turn it is as the resolution that made it does.
            made.setActivePlayerId(gameData.activePlayerId);
        }
        int previousCopies = gameData.beginTriggeredAbilityCopies(copies);
        try {
            gameData.routeTriggeredAbility(() -> {
                if (givenTargets(made) || delayed && (made.getTargetId() != null || made.isNonTargeting())) {
                    handOff(gameData, made);
                    enqueue(gameData, made);
                    return;
                }
                routeEntry(gameData, made, made.getEffectsToResolve(), ConditionContext.forStackEntry(made), source,
                        false);
            });
        } finally {
            gameData.restoreTriggeredAbilityCopies(previousCopies);
        }
    }

    /**
     * How many additional times the effects that judge the event make {@code request}'s ability trigger: a permanent
     * entering ("if an artifact or creature entering the battlefield causes a triggered ability of a permanent you
     * control to trigger", Panharmonicon, judged on the entering permanent and its controller) and a creature dying
     * (Teysa Karlov, which counts the creatures that died at the same time, CR 603.10a).
     */
    private int eventAdditionalTriggers(GameData gameData, TriggeredAbilityRequest request) {
        int additional = 0;
        if (request.cause() instanceof TriggerCause.Entered entering) {
            additional += gameQueryService.countETBExtraTriggers(gameData, request.controllerId(),
                    entering.enteringControllerId(), entering.enteringCard());
        }
        if (request.creatureDying()) {
            additional += gameQueryService.countAdditionalCreatureDeathTriggeredAbilityTriggers(gameData,
                    request.controllerId(), request.sourcePermanent());
        }
        return additional;
    }

    /**
     * How many additional times a creature dying makes {@code request}'s ability of an emblem trigger: the effects that
     * count an emblem's creature-death abilities, judged for its controller. Nothing else makes an ability with no
     * source permanent trigger an additional time.
     */
    private int emblemAdditionalTriggers(GameData gameData, TriggeredAbilityRequest request) {
        return request.emblemAbility() && request.creatureDying()
                ? gameQueryService.countAdditionalCreatureDeathTriggeredAbilityTriggersForEmblem(gameData,
                request.controllerId()) : 0;
    }

    /**
     * The mode of a "choose one at random" chosen as {@code request}'s ability is put on the stack (CR 603.3c), at random
     * among {@code modes} that can be chosen: a mode that targets needs a legal target, unless it may have none. {@code
     * null} when none can.
     */
    public ChooseOneEffect.ChooseOneOption chooseRandomModeAsItTriggers(GameData gameData,
                                                                      TriggeredAbilityRequest request,
                                                                      List<ChooseOneEffect.ChooseOneOption> modes) {
        return chooseRandomModeAsItTriggers(gameData, request.controllerId(), request.sourceCard(),
                request.sourcePermanent(), modes);
    }

    /**
     * The mode of a "choose one at random" chosen as an ability of {@code sourceCard} (its permanent
     * {@code sourcePermanent}, or {@code null}) controlled by {@code controllerId} is put on the stack (CR 603.3c), at
     * random among {@code modes} that can be chosen; {@code null} when none can.
     */
    public ChooseOneEffect.ChooseOneOption chooseRandomModeAsItTriggers(GameData gameData, UUID controllerId,
                                                                      Card sourceCard, Permanent sourcePermanent,
                                                                      List<ChooseOneEffect.ChooseOneOption> modes) {
        List<ChooseOneEffect.ChooseOneOption> eligible = new ArrayList<>();
        for (ChooseOneEffect.ChooseOneOption mode : modes) {
            List<CardEffect> modeEffects = mode.effectsForSelection();
            boolean requiresTarget = modeEffects.stream()
                    .anyMatch(effect -> effect.targetSpec().declaredTarget() != null);
            if (!requiresTarget || mode.minTargets() == 0) {
                eligible.add(mode);
                continue;
            }
            TargetFilter targetFilter = mode.targetFilter() != null ? mode.targetFilter() : sourceCard.getTargetFilter();
            if (!triggerTargetCollector.collect(gameData, modeEffects, targetFilter, controllerId, sourceCard,
                    TriggerTargetCollector.Options.END_STEP, sourcePermanent).validTargets().isEmpty()) {
                eligible.add(mode);
            }
        }
        return eligible.isEmpty() ? null : eligible.get(ThreadLocalRandom.current().nextInt(eligible.size()));
    }

    /**
     * Builds {@code request}'s entry of {@code effects}, stamps its record, and parks it for a choice or queues it. What
     * a choice needs of the event (the attacked player or permanent, the triggering permanent and player, the event's
     * value and X) it reads from the stamped entry.
     */
    private void route(GameData gameData, TriggeredAbilityRequest request, List<CardEffect> effects,
                       ChooseOneEffect.ChooseOneOption randomMode) {
        StackEntry entry = abilityEntry(gameData, request, effects);
        if (parksForChapterTargets(gameData, request.ability(), entry, effects, randomMode)) {
            return;
        }
        routeEntry(gameData, entry, effects, request.ifContext(), request.sourcePermanent(), ownEntry(request));
    }

    /** {@code request}'s entry of {@code effects}, its record stamped. */
    private static StackEntry abilityEntry(GameData gameData, TriggeredAbilityRequest request,
                                           List<CardEffect> effects) {
        StackEntry entry = newTriggeredEntry(request.sourceCard(), request.controllerId(), request.description(),
                new ArrayList<>(effects), 0, null, request.entrySourcePermanentId(), null, null, null);
        entry.setOnceEachTurnActionKey(onceEachTurnActionKey(request.ability()));
        if (effects.stream().anyMatch(CardEffect::hasAbilityResolutionCondition)) {
            entry.setResolutionCountKey(request.ability().limitKey());
        }
        entry.setGiftAbility(request.ability().options().giftAbility());
        entry.setGrantingPermanentId(request.ability().grantingPermanentId());
        entry.setGainLink(request.ability().gainLink());
        entry.setTriggeredByAbilityTriggering(request.ability().triggersOnAbilityTriggering());
        entry.setTriggeredBySourceAttacking(request.attack() == TriggeredAbilityRequest.AttackCause.SOURCE_ATTACKED);
        if (request.ability().targetFilter() != null) {
            entry.setTargetFilter(request.ability().targetFilter());
        }
        request.record().stamp(entry);
        recordSourceStay(gameData, request, entry);
        return entry;
    }

    /**
     * Records on {@code entry} the stay in exile, a graveyard or a hand of the card whose ability functions there, unless
     * its record named one: "this card" finds nothing once the card left that zone, even if it came back, a new object
     * (CR 400.7).
     */
    private static void recordSourceStay(GameData gameData, TriggeredAbilityRequest request, StackEntry entry) {
        if (entry.getSourcePermanentId() != null || request.emblemAbility()
                || request.record() instanceof EventAbilitySupport.DelayedRecord
                || entry.getSourceGraveyardEntryVersion() != -1 || entry.getSourceExileEntryVersion() != -1
                || entry.getSourceHandEntryVersion() != -1) {
            return;
        }
        UUID cardId = request.sourceCard().getId();
        TriggeredAbility ability = request.ability();
        if (functionsIn(ability, Zone.EXILE) && gameData.findExiledCard(cardId) != null) {
            entry.setSourceExileEntryVersion(gameData.exileEntryVersions.getOrDefault(cardId, 0L));
        } else if (functionsIn(ability, Zone.GRAVEYARD) && holds(gameData.playerGraveyards, cardId)) {
            entry.setSourceGraveyardEntryVersion(gameData.graveyardEntryVersion(cardId));
        } else if (functionsIn(ability, Zone.HAND) && holds(gameData.playerHands, cardId)) {
            entry.setSourceHandEntryVersion(gameData.handEntryVersions.getOrDefault(cardId, 0L));
        }
    }

    private static boolean functionsIn(TriggeredAbility ability, Zone zone) {
        return ability.conditions().stream().anyMatch(condition -> condition.zones().functionsIn(zone));
    }

    private static boolean holds(Map<UUID, List<Card>> zone, UUID cardId) {
        return zone.values().stream().anyMatch(cards -> cards.stream().anyMatch(card -> card.getId().equals(cardId)));
    }

    /**
     * Parks {@code entry}, a Saga chapter ability's, for the targets its chapter declares ({@link
     * TriggeredAbility#chapterTargets()}: its groups, or the filters of its one target, whose "up to one" its controller
     * may decline) or its effects choose, chosen as it goes on the stack (CR 603.3d); a mode chosen at random brings
     * its own target ({@code randomMode}, Summon: Magus Sisters). A target that may be a player or a permanent, with no
     * filter of the chapter's, takes the chapter's "any target" filter and the ordinary target choice; a mode
     * announced as it triggers takes its own choice, and graveyard cards the chapter's graveyard choice. Returns whether it parked the entry; the choice's handler finishes it ({@link #finishParked}).
     */
    private boolean parksForChapterTargets(GameData gameData, TriggeredAbility ability, StackEntry entry,
                                                  List<CardEffect> effects,
                                                  ChooseOneEffect.ChooseOneOption randomMode) {
        ChapterTrigger chapter = ability.conditions().stream().map(TriggerCondition::trigger)
                .filter(ChapterTrigger.class::isInstance).map(ChapterTrigger.class::cast).findFirst().orElse(null);
        if (chapter == null || effects.size() == 1 && effects.getFirst().modesChosenAsItTriggers() != null) {
            return false;
        }
        Set<TargetFilter> filters = new LinkedHashSet<>(ability.chapterTargets().filters());
        List<SagaChapterTargetGroup> groups = ability.chapterTargets().groups();
        if (randomMode != null && randomMode.targetFilter() != null) {
            filters.add(randomMode.targetFilter());
            groups = List.of(new SagaChapterTargetGroup(randomMode.targetFilter(), randomMode.minTargets(),
                    randomMode.maxTargets()));
        }
        boolean player = effects.stream().anyMatch(effect -> effect.targetSpec().admits(TargetPredicate.Kind.PLAYER))
                || filters.stream().anyMatch(PlayerPredicateTargetFilter.class::isInstance);
        boolean permanent = effects.stream()
                .anyMatch(effect -> effect.targetSpec().admits(TargetPredicate.Kind.PERMANENT)) || !groups.isEmpty();
        Card card = entry.getCard();
        // A chapter whose permanent filter is its own targets what the filter allows; otherwise a target that may be a
        // player or a permanent takes the ordinary "any target" choice.
        boolean playerFilter = filters.stream().anyMatch(PlayerPredicateTargetFilter.class::isInstance);
        if (groups.isEmpty() && player && permanent && (filters.isEmpty() || playerFilter)) {
            entry.setTargetFilter(chapterAnyTargetFilter(effects));
            return false;
        }
        // Graveyard cards it targets, declared, or described by an effect of graveyard-card targets
        // ({@code TargetCardGroupEffect}: "return up to two target snow permanent cards from your graveyard", The Three
        // Seasons); a target a "when you do" inside an effect chooses is that ability's.
        boolean graveyard = effects.stream()
                .anyMatch(effect -> effect.targetSpec().admits(TargetPredicate.Kind.GRAVEYARD_CARD)
                        || effect instanceof com.github.laxika.magicalvibes.model.effect.TargetCardGroupEffect
                        && graveyardTargetingSupport.findTarget(List.of(effect)) != null);
        if (!player && !permanent && !graveyard) {
            return false;
        }
        handOff(gameData, entry);
        entry.setParkedAtStackDoor(true);
        if (!player && !permanent) {
            gameData.queueInteraction(new PermanentChoiceContext.SagaChapterGraveyardTarget(card,
                    entry.getControllerId(), effects, entry.getSourcePermanentId(), chapter.numeral(), entry));
            return true;
        }
        if (groups.isEmpty() && !permanent) {
            gameData.queueInteraction(new PermanentChoiceContext.SagaChapterPlayerTarget(card,
                    entry.getControllerId(), effects, entry.getSourcePermanentId(), chapter.numeral(), filters,
                    entry));
        } else {
            gameData.queueInteraction(new PermanentChoiceContext.SagaChapterTarget(card, entry.getControllerId(),
                    effects, entry.getSourcePermanentId(), chapter.numeral(), filters, groups, List.of(), 0,
                    List.of(), entry));
        }
        return true;
    }

    /**
     * The "target opponent or planeswalker" filter of a chapter ability whose target may be a player or a permanent: the
     * permanent its effect may target, and the players of its effect's relation.
     */
    private static TargetFilter chapterAnyTargetFilter(List<CardEffect> effects) {
        PermanentPredicate permanentPredicate = effects.stream()
                .filter(effect -> effect.targetSpec().admits(TargetPredicate.Kind.PERMANENT))
                .findFirst()
                .flatMap(effect -> effect.targetSpec().targetPredicate().permanentRestriction())
                .orElse(new PermanentTruePredicate());
        PlayerRelation relation = effects.stream()
                .filter(effect -> effect.targetSpec().admits(TargetPredicate.Kind.PLAYER))
                .map(CardEffect::targetPlayerRelation)
                .findFirst()
                .orElse(PlayerRelation.ANY);
        return new AnyTargetPredicateTargetFilter(permanentPredicate, new PlayerRelationPredicate(relation),
                "target opponent or planeswalker");
    }

    /**
     * Routes {@code entry}, an ability's stamped entry of {@code effects}: parks it for the mode or targets chosen as it
     * goes on the stack, or queues it. {@code ifContext} judges a "choose both instead" condition; {@code
     * sourcePermanent} is the ability's source, or {@code null}; {@code entering} tells an entering permanent's own
     * ability.
     */
    private void routeEntry(GameData gameData, StackEntry entry, List<CardEffect> effects, ConditionContext ifContext,
                            Permanent sourcePermanent, boolean entering) {
        parkOrEnqueue(gameData, entry, effects, ifContext, sourcePermanent, entering);
        notifyAttackingSourceTriggered(gameData, entry);
    }

    private void parkOrEnqueue(GameData gameData, StackEntry entry, List<CardEffect> effects,
                               ConditionContext ifContext, Permanent sourcePermanent, boolean entering) {
        Card card = entry.getCard();
        UUID controllerId = entry.getControllerId();
        aimAtTriggeringSpell(gameData, entry, effects);
        handOff(gameData, entry);
        ChooseOneEffect modes = null;
        for (CardEffect effect : effects) {
            if (effect.modesChosenAsItTriggers() != null) {
                if (effects.size() != 1) {
                    throw new IllegalStateException("A mode chosen as an ability triggers is the ability's one "
                            + "effect: " + card.getName());
                }
                modes = effect.modesChosenAsItTriggers();
            }
        }
        // A "choose one" whose mode can't be announced once the ability is on the stack (a mode that targets a
        // graveyard card, "choose up to", "choose both instead") is announced as the ability goes there (CR 603.3c).
        if (modes == null && effects.size() == 1 && effects.getFirst().modal() != null
                && !StackedModalTriggerService.announcesMode(effects.getFirst().modal())) {
            modes = effects.getFirst().modal();
        }
        List<CardEffect> choosing = effects.stream().filter(effect -> !effect.targetsChosenByReflexiveAbility())
                .toList();
        // A permanent that left the battlefield is the event's (its own departure, or another's: "whenever a creature
        // you control dies", "when the haunted creature dies").
        boolean departure = entry.getTriggeringPermanentSnapshot() != null
                && gameQueryService.findPermanentById(gameData, entry.getTriggeringPermanentSnapshot().getId()) == null;
        TargetPredicate.GraveyardCards randomGraveyardTarget = randomGraveyardTarget(choosing);
        if (modes != null) {
            entry.setParkedAtStackDoor(true);
            PermanentChoiceContext.TriggeredModalTrigger modeChoice = new PermanentChoiceContext.TriggeredModalTrigger(
                    card, controllerId, modes, entry.getSourcePermanentId(), false, false, null,
                    entry.getAttackedTargetId(), entry.getTriggeringPermanentId(), false, null)
                    .withTriggerRecord(entry);
            // "Choose one. If [condition], you may choose both instead": the condition is judged as the ability
            // triggers, with its source and controller.
            if (modes.choicesMaxCondition() != null && !conditionEvaluationService.isMet(gameData,
                    modes.choicesMaxCondition(), ifContext)) {
                modeChoice = modeChoice.withModeCount(modes.choicesRequired(), modes.choicesRequired());
            } else if (modes.choicesMaxCondition() != null && modes.allModesWhenConditionMet()) {
                // "If [condition], choose all of them instead" (CR 700.2b): every mode, judged as it triggers.
                modeChoice = modeChoice.withModeCount(modes.choicesMax(), modes.choicesMax());
            }
            // "Choose up to X" (Riku of Many Paths): X is read as the ability goes on the stack, from its record; with
            // no mode to choose, the ability is removed (CR 700.2b).
            DynamicAmount maximum = effects.size() == 1 ? effects.getFirst().maximumModesChosenAsItTriggers() : null;
            if (maximum != null) {
                int maximumModes = Math.min(modes.choicesMax(), Math.max(0, amountEvaluationService.evaluate(
                        gameData, maximum, AmountContext.forStackEntry(entry, sourcePermanent))));
                if (maximumModes == 0) {
                    gameLogService.append(gameData, GameLog.cardThen(card,
                            "'s triggered ability has no modes to choose."));
                    return;
                }
                modeChoice = modeChoice.withModeCount(0, maximumModes);
            }
            gameData.queueInteraction(modeChoice);
        } else if (choosing.stream().anyMatch(CardEffect::targetChosenByAnOpponent)) {
            // "Any target of an opponent's choice" (Karplusan Minotaur): the target choice has no chooser yet; its
            // controller chooses which of their opponents makes it as it is taken from the queue.
            entry.setParkedAtStackDoor(true);
            gameData.queueInteraction(new PermanentChoiceContext.AttackTriggerTarget(card, controllerId, effects,
                    entry.getSourcePermanentId(), null, entry.getAttackedTargetId(), entry.getTriggeringPermanentId(),
                    entry.getXValue(), entry.getEventValue(), entry.getTriggeringPlayerId(),
                    entry.getSourceGraveyardEntryVersion()).withTriggerRecord(entry));
        } else if (choosing.stream().anyMatch(CardEffect::choosesSecondTargetAgainstFirst)) {
            // Two targets chosen one after the other, the second judged against the first ("target creature you
            // control and target creature an opponent controls with power less than or equal to that creature's
            // power", Spawnbroker).
            entry.setParkedAtStackDoor(true);
            gameData.queueInteraction(new PermanentChoiceContext.PucasMischiefOwnTarget(
                    card, controllerId, effects, entry.getSourcePermanentId(), entry));
        } else if (targetPlayersGraveyardChoice(choosing) != null) {
            // A target player, then target cards in that player's graveyard ("target player shuffles any number of
            // target cards from their graveyard into their library", Loaming Shaman), chosen one after the other once
            // no other choice is being made.
            entry.setParkedAtStackDoor(true);
            GraveyardCardChoosingEffect choice = targetPlayersGraveyardChoice(choosing);
            gameData.queueInteraction(new PermanentChoiceContext.SpellGraveyardTargetTrigger(card, controllerId,
                    effects, null, 0, entry.getXValue(), 0, null, false, null, entry.getSourcePermanentId())
                    .withTriggerRecord(entry)
                    .deferring(onParkedRecord((game, record) ->
                            graveyardTargetingService.beginTargetPlayerGraveyardChoice(game, record, choice))));
        } else if (battlefieldAndGraveyardChoice(choosing) != null) {
            // Permanents and graveyard cards chosen in one selection across both zones ("up to three other target
            // creatures from the battlefield and/or creature cards from graveyards", Angel of Serenity; Savior of
            // Ollenbock's "whenever this creature trains"), which begins once no other choice is being made.
            entry.setParkedAtStackDoor(true);
            BattlefieldAndGraveyardCardChoosingEffect choice = battlefieldAndGraveyardChoice(choosing);
            gameData.queueInteraction(new PermanentChoiceContext.SpellGraveyardTargetTrigger(card, controllerId,
                    effects, null, 0, entry.getXValue(), 0, null, false, null, entry.getSourcePermanentId())
                    .withTriggerRecord(entry)
                    .deferring(onParkedRecord((game, record) ->
                            graveyardTargetingService.beginBattlefieldAndGraveyardChoice(game, record, choice))));
        } else if (randomGraveyardTarget != null) {
            putWithRandomPick(gameData, entry, effects,
                    (game, ability) -> putWithRandomGraveyardTarget(game, ability, randomGraveyardTarget));
        } else if (choosing.stream().anyMatch(CardEffect::targetChosenAtRandom)) {
            putWithRandomPick(gameData, entry, effects,
                    (game, ability) -> putWithRandomTarget(game, sourceOf(game, ability), ability, choosing));
        } else if (choosing.stream().anyMatch(effect -> choosesGraveyardCard(effect)
                || choosesDeclaredGraveyardCards(card, effect))
                && !targetGroupsOf(card, entry, choosing).isEmpty()
                && (targetGroupsOf(card, entry, choosing).size() > 1 || card.getMultiTargetConstraint() != null)) {
            // A graveyard card and other targets of the card's groups ("up to one other target creature you control …
            // up to one target creature card from your graveyard", Betor, Ancestor's Voice), or graveyard cards under
            // the card's constraint between its targets ("up to one … from each opponent's graveyard", Orzhova):
            // walked group by group.
            entry.setParkedAtStackDoor(true);
            int firstGroup = targetGroupsOf(card, entry, choosing).getFirst().getIndex();
            gameData.queueInteraction(new PermanentChoiceContext.ETBTokenMultiTargetTrigger(
                    card, controllerId, effects, entry.getSourcePermanentId(), List.of(), firstGroup, 0,
                    java.util.Collections.nCopies(firstGroup, 0), entry.getXValue(),
                    List.copyOf(entry.getRepeatedAdditionalCosts()))
                    .withEventValue(entry.getEventValue()).withTriggerRecord(entry));
        } else if (choosing.stream().anyMatch(effect -> choosesGraveyardCard(effect)
                || choosesDeclaredGraveyardCards(card, effect)
                // An ability a resolution made chooses the graveyard cards its effect describes as it goes on the
                // stack ("when you do, return up to that many target … cards from your graveyard", Loamcrafter Faun),
                // and so does an entering permanent's own ability ("return up to two target land cards from your
                // graveyard to your hand", Tilling Treefolk).
                || choosesDescribedGraveyardCard(effect, departure || entry.isMadeByResolution() || entering))
                && choosing.stream().noneMatch(TriggeredAbilityStackService::choosesBattlefieldOrPlayer)) {
            entry.setParkedAtStackDoor(true);
            gameData.queueInteraction(new PermanentChoiceContext.SpellGraveyardTargetTrigger(
                    card, controllerId, effects, graveyardOwner(gameData, entry, choosing), 0, entry.getXValue(),
                    graveyardChoiceMaxTargets(gameData, entry, choosing, sourcePermanent),
                    entry.getTriggeringPermanentPowerAtTrigger(),
                    entry.isAlternateCost(), entry.getTriggeringPermanentId(), entry.getSourcePermanentId(),
                    entry.getOnceEachTurnActionKey(), entry.getAttackingPermanentSnapshots(),
                    graveyardTargetMaxManaValue(gameData, entry, choosing, sourcePermanent, entering), null)
                    .withTriggeringSpell(entry.getTriggeringSpellSnapshot())
                    .withTriggerRecord(entry));
        } else if (choosesTarget(gameData, card, entry, choosing)) {
            entry.setParkedAtStackDoor(true);
            List<TargetGroup> groups = targetGroupsOf(card, entry, choosing);
            // One target that may be a permanent or a graveyard card ("up to one target creature or creature card in a
            // graveyard", Taskmaster, Mercenary Mimic) is chosen in one choice, which offers both.
            boolean mixedGraveyardTarget = groups.size() == 1
                    && !(groups.getFirst().getFilter()
                    instanceof com.github.laxika.magicalvibes.model.filter.GraveyardCardPredicateTargetFilter)
                    && choosing.stream()
                    .anyMatch(effect -> effect.targetSpec().admits(TargetPredicate.Kind.GRAVEYARD_CARD));
            if ((choosesTargetsGroupByGroup(card, groups, choosing)
                    || choosing.stream().anyMatch(CardEffect::dividesAmongTargetsAsItGoesOnTheStack))
                    && !mixedGraveyardTarget) {
                // The groups are walked from the ability's first; earlier groups are another ability's.
                int firstGroup = groups.isEmpty() ? 0 : groups.getFirst().getIndex();
                // A group sized by the costs paid ("for each time it was kicked") reads them from the record.
                gameData.queueInteraction(new PermanentChoiceContext.ETBTokenMultiTargetTrigger(
                        card, controllerId, effects, entry.getSourcePermanentId(), List.of(), firstGroup, 0,
                        java.util.Collections.nCopies(firstGroup, 0), entry.getXValue(),
                        List.copyOf(entry.getRepeatedAdditionalCosts()))
                        .withEventValue(entry.getEventValue()).withTriggerRecord(entry));
            } else {
                gameData.queueInteraction(new PermanentChoiceContext.AttackTriggerTarget(card, controllerId, effects,
                        entry.getSourcePermanentId(), targetChooser(gameData, card, entry, choosing),
                        entry.getAttackedTargetId(), entry.getTriggeringPermanentId(), entry.getXValue(),
                        entry.getEventValue(), entry.getTriggeringPlayerId(), entry.getSourceGraveyardEntryVersion())
                        .withTriggerRecord(entry));
            }
        } else {
            enqueue(gameData, entry);
        }
    }

    /**
     * Aims {@code entry} at "that spell or ability" when one of {@code effects} acts only on a spell or ability on the
     * stack ("counter it unless its controller pays", ward, "copy that spell"): the spell or ability its event was about,
     * its record's triggering spell, which it acts on without targeting it (CR 115.10a), unless the record names
     * another object than a player.
     */
    private static void aimAtTriggeringSpell(GameData gameData, StackEntry entry, List<CardEffect> effects) {
        if (entry.getTriggeringSpellSnapshot() == null
                || entry.getTargetId() != null && !gameData.playerIds.contains(entry.getTargetId())
                || effects.stream().noneMatch(TriggeredAbilityStackService::actsOnlyOnASpell)) {
            return;
        }
        entry.setTargetId(entry.getTriggeringSpellSnapshot().getTargetableId());
        entry.setTargetZone(Zone.STACK);
        entry.setNonTargeting(true);
    }

    /** Whether {@code effect} acts only on a spell or ability on the stack. */
    private static boolean actsOnlyOnASpell(CardEffect effect) {
        TargetSpec spec = effect.targetSpec();
        return spec.admits(TargetPredicate.Kind.SPELL) && !spec.admits(TargetPredicate.Kind.PERMANENT)
                && !spec.admits(TargetPredicate.Kind.PLAYER);
    }

    /**
     * Tells the "a creature you control attacking causes a triggered ability of that creature to trigger" watchers
     * (Firebender Ascension) that {@code entry} is such an ability of its still attacking source, once for each time it
     * triggered. It has triggered whether or not its choices, still to be made when it is parked, can be made
     * (CR 603.2); the stack object it then becomes is told to them by {@link #finishParked}.
     */
    private void notifyAttackingSourceTriggered(GameData gameData, StackEntry entry) {
        if (!entry.isTriggeredBySourceAttacking() || entry.getSourcePermanentId() == null) {
            return;
        }
        Permanent source = gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
        if (source != null && source.isAttacking()) {
            for (StackEntry triggered : triggeredObjects(gameData, entry)) {
                attackTriggers.triggerAttackingSourceAbility(gameData, source, triggered);
            }
        }
    }

    /** The ability of {@code entry} for each time it triggered: its stack objects, or {@code entry} each time while parked. */
    private static List<StackEntry> triggeredObjects(GameData gameData, StackEntry entry) {
        int copies = gameData.activeTriggeredAbilityCopies();
        int index = copies == 1 ? -1 : gameData.stack.indexOf(entry);
        return index >= 0 && index + copies <= gameData.stack.size()
                ? List.copyOf(gameData.stack.subList(index, index + copies))
                : java.util.Collections.nCopies(copies, entry);
    }

    /** The source of {@code ability} in {@code gameData}: the permanent, or as it last existed. */
    private Permanent sourceOf(GameData gameData, StackEntry ability) {
        Permanent source = ability.getSourcePermanentId() == null ? null
                : gameQueryService.findPermanentById(gameData, ability.getSourcePermanentId());
        return source != null ? source : ability.getSourcePermanentSnapshot();
    }

    /**
     * A target choice that waits in the queue ({@code SpellGraveyardTargetTrigger.deferring}): it takes the waiting
     * ability from the queue of the game it is begun in and hands {@code targeting} the record it holds there, as a
     * copied game has a record of its own.
     */
    private static Consumer<GameData> onParkedRecord(BiConsumer<GameData, StackEntry> targeting) {
        return game -> targeting.accept(game, game.pollPendingInteraction(
                PermanentChoiceContext.SpellGraveyardTargetTrigger.class).triggerRecord());
    }

    /**
     * Whether {@code effect} may also choose a permanent or player target, beside a graveyard card ("target creature or
     * creature card in a graveyard", Taskmaster, Mercenary Mimic): its target choice offers both.
     */
    private static boolean choosesBattlefieldOrPlayer(CardEffect effect) {
        return effect.targetSpec().admits(TargetPredicate.Kind.PERMANENT)
                || effect.targetSpec().admits(TargetPredicate.Kind.PLAYER);
    }

    /** The choice across the battlefield and graveyards one of {@code effects} makes ({@link CardEffect#battlefieldAndGraveyardChoice}), or {@code null}. */
    private static BattlefieldAndGraveyardCardChoosingEffect battlefieldAndGraveyardChoice(List<CardEffect> effects) {
        for (CardEffect effect : effects) {
            BattlefieldAndGraveyardCardChoosingEffect choice = effect.battlefieldAndGraveyardChoice();
            if (choice != null) {
                return choice;
            }
        }
        return null;
    }

    /**
     * The graveyard cards one of {@code effects} chooses in the graveyard of the player it targets
     * ({@link CardEffect#graveyardCardChoice} of an effect whose target is a player), or {@code null}.
     */
    private static GraveyardCardChoosingEffect targetPlayersGraveyardChoice(List<CardEffect> effects) {
        for (CardEffect effect : effects) {
            TargetSpec spec = effect.targetSpec();
            if (effect.graveyardCardChoice() != null && spec.admits(TargetPredicate.Kind.PLAYER)
                    && !spec.admits(TargetPredicate.Kind.PERMANENT)
                    && !spec.admits(TargetPredicate.Kind.GRAVEYARD_CARD)) {
                return effect.graveyardCardChoice();
            }
        }
        return null;
    }

    /**
     * Whether {@code card} binds {@code effect}, which declares no target of its own, to a target group of graveyard
     * cards: the group's declaration is the ability's graveyard target ("for each opponent, choose up to one target
     * creature card in that player's graveyard. Put those cards onto the battlefield", The Moonbase), chosen as the
     * ability goes on the stack (CR 603.3d).
     */
    private static boolean choosesDeclaredGraveyardCards(Card card, CardEffect effect) {
        int group = card.getEffectTargetIndex(effect);
        return effect.targetSpec().declaredTarget() == null && group >= 0 && group < card.getTargetGroups().size()
                && card.getTargetGroups().get(group).getFilter()
                instanceof com.github.laxika.magicalvibes.model.filter.GraveyardCardPredicateTargetFilter;
    }

    /** Whether {@code effect} chooses a graveyard card as its ability goes on the stack (CR 603.3d). */
    private static boolean choosesGraveyardCard(CardEffect effect) {
        return effect.targetSpec().admits(TargetPredicate.Kind.GRAVEYARD_CARD) || effect.graveyardCardChoice() != null;
    }

    /**
     * Whether {@code effect}, an effect of an ability a permanent leaving the battlefield triggered, an ability a
     * resolution made or an entering permanent's own ability ({@code departure}), returns target graveyard cards it
     * describes itself and chooses them as the
     * ability goes on the stack (CR 603.3d): "return any number of target Spirit cards from your graveyard" (Iname, Life
     * Aspect), "return target creature card from your graveyard" when the haunted creature dies (Exhumer Thrull).
     */
    private boolean choosesDescribedGraveyardCard(CardEffect effect, boolean departure) {
        return departure && graveyardTargetingSupport.findTarget(List.of(effect)) != null;
    }

    /**
     * The graveyard {@code effects} choose from when the event names it: "that player's graveyard" of an ability whose
     * event is about one opponent, its triggering player (an opponent's graveyard, or graveyard cards whose effect names
     * no graveyard of its own), and "defending player's graveyard" of a choice that says so. {@code null} for the
     * graveyards the effects' scope says, "an opponent's graveyard" or "a graveyard" of an attack among them.
     */
    private static UUID graveyardOwner(GameData gameData, StackEntry entry, List<CardEffect> effects) {
        UUID player = null;
        for (CardEffect effect : effects) {
            GraveyardSearchScope scope = effect.targetSpec().graveyardScope().orElse(null);
            GraveyardCardChoosingEffect choice = effect.graveyardCardChoice();
            if (choice != null && choice.choosesFromEventPlayersGraveyard()) {
                player = entry.getDefendingPlayerId() != null ? entry.getDefendingPlayerId()
                        : entry.getTriggeringPlayerId();
                break;
            }
            if ((scope == GraveyardSearchScope.OPPONENT_GRAVEYARD || choice != null && scope == null)
                    && entry.getTriggeringPlayerId() != null) {
                player = entry.getTriggeringPlayerId();
            }
        }
        return player != null && gameData.playerIds.contains(player) && !player.equals(entry.getControllerId())
                ? player : null;
    }

    /**
     * The most cards a graveyard choice of {@code effects} takes when it isn't a declared target (Rysorian Badger's "up
     * to two"), or a described target's count read as the ability goes on the stack, or 0 for the count the effects
     * declare.
     */
    private int graveyardChoiceMaxTargets(GameData gameData, StackEntry entry, List<CardEffect> effects,
                                          Permanent sourcePermanent) {
        for (CardEffect effect : effects) {
            GraveyardCardChoosingEffect choice = effect.graveyardCardChoice();
            if (choice != null && !effect.targetSpec().admits(TargetPredicate.Kind.GRAVEYARD_CARD)) {
                return choice.graveyardChoiceMaxTargets();
            }
        }
        // "Up to X target cards" an effect describes (Rot Hulk; Marshal's Anthem's "for each time it was kicked"):
        // X is read as the ability goes on the stack, from its record.
        GraveyardTargetingSupport.Target described = graveyardTargetingSupport.findTarget(effects);
        if (described != null && described.maximumTargetCount() != null) {
            return Math.max(0, amountEvaluationService.evaluate(gameData, described.maximumTargetCount(),
                    AmountContext.forStackEntry(entry, sourcePermanent)));
        }
        return 0;
    }

    /** The graveyard target of {@code effects} chosen at random ("chosen at random", Power Pack), or {@code null}. */
    private static TargetPredicate.GraveyardCards randomGraveyardTarget(List<CardEffect> effects) {
        return effects.stream()
                .filter(CardEffect::targetChosenAtRandom)
                .map(effect -> effect.targetSpec().declaredTarget())
                .filter(TargetPredicate.GraveyardCards.class::isInstance)
                .map(TargetPredicate.GraveyardCards.class::cast)
                .findFirst().orElse(null);
    }

    /**
     * Puts an ability whose target is picked at random on the stack by {@code put}: at once, or, while a spell or
     * ability is resolving, once that is over, so the pick is among what is legal then (CR 603.3, 603.3d).
     */
    private void putWithRandomPick(GameData gameData, StackEntry entry, List<CardEffect> effects,
                                   BiConsumer<GameData, StackEntry> put) {
        if (!gameData.isMidResolution()) {
            put.accept(gameData, entry);
            return;
        }
        entry.setParkedAtStackDoor(true);
        gameData.queueInteraction(new PermanentChoiceContext.SpellGraveyardTargetTrigger(entry.getCard(),
                entry.getControllerId(), effects, null, 0, entry.getXValue(), 0, null, false, null,
                entry.getSourcePermanentId())
                .withTriggerRecord(entry)
                .deferring(onParkedRecord((game, record) -> {
                    StackEntry ability = record.copyForNewStackObject();
                    ability.setParkedAtStackDoor(false);
                    put.accept(game, ability);
                    if (game.stack.contains(ability)) {
                        tellTriggeringAbility(game, record, ability);
                    }
                })));
    }

    /**
     * Puts {@code entry} on the stack with its graveyard target picked at random among the legal ones as it goes there
     * (CR 603.3d); without a legal one the ability is removed.
     */
    private void putWithRandomGraveyardTarget(GameData gameData, StackEntry entry,
                                              TargetPredicate.GraveyardCards target) {
        Card card = entry.getCard();
        List<Card> candidates = new ArrayList<>();
        for (UUID owner : target.scope().graveyardOwners(gameData.orderedPlayerIds, entry.getControllerId())) {
            for (Card graveyardCard : gameQueryService.targetableGraveyardCards(gameData, owner,
                    entry.getControllerId())) {
                if (predicateEvaluationService.matchesCardPredicate(graveyardCard, target.inner(),
                        entry.getSourceObjectCardId(),
                        gameData, owner)) {
                    candidates.add(graveyardCard);
                }
            }
        }
        if (candidates.isEmpty()) {
            return;
        }
        Card chosen = candidates.get(ThreadLocalRandom.current().nextInt(candidates.size()));
        entry.setTargetId(chosen.getId());
        entry.setTargetZone(Zone.GRAVEYARD);
        entry.setNonTargeting(true);
        enqueue(gameData, entry);
        gameLogService.append(gameData, GameLog.cardThen(card,
                "'s ability targets " + chosen.getName() + " at random."));
    }

    /**
     * Puts {@code entry} on the stack with its target, a permanent or player ("target opponent chosen at random",
     * Witch Hunt), picked at random among the legal ones as it goes there (CR 603.3d); without a legal one the ability is
     * removed. The pick is a target like a chosen one: "becomes the target" abilities trigger (CR 601.2c) and targeting
     * an opponent or what one controls is a crime (CR 700.13).
     */
    private void putWithRandomTarget(GameData gameData, Permanent sourcePermanent, StackEntry entry,
                                     List<CardEffect> effects) {
        Card card = entry.getCard();
        List<CardEffect> randomlyTargeting = effects.stream().filter(CardEffect::targetChosenAtRandom).toList();
        // The ability's own target filter, else the one the card declares for its effects.
        TargetFilter targetFilter = entry.getTargetFilter() != null ? entry.getTargetFilter()
                : triggeredAbilityQueueService.targetFilterForTriggeredEffects(card, randomlyTargeting);
        List<UUID> candidates = triggerTargetCollector.collect(gameData, randomlyTargeting, targetFilter,
                entry.getControllerId(), card, TriggerTargetCollector.Options.END_STEP,
                sourcePermanent).validTargets();
        if (candidates.isEmpty()) {
            gameLogService.append(gameData, GameLog.cardThen(card, "'s ability has no valid targets."));
            return;
        }
        UUID chosen = candidates.get(ThreadLocalRandom.current().nextInt(candidates.size()));
        entry.setTargetId(chosen);
        entry.setNonTargeting(false);
        if (targetFilter != null) {
            entry.setTargetFilter(targetFilter);
        }
        enqueue(gameData, entry);
        Permanent targetPermanent = gameData.playerIdToName.containsKey(chosen) ? null
                : gameQueryService.findPermanentById(gameData, chosen);
        GameText targetName = gameData.playerIdToName.containsKey(chosen)
                ? GameText.plain(gameData.playerIdToName.get(chosen))
                : targetPermanent != null ? GameText.of(FaceDownVisibility.ref(gameData, targetPermanent))
                : GameText.plain("a permanent");
        gameLogService.append(gameData, GameLog.builder().card(card).text("'s ability randomly targets ")
                .text(targetName).text(".").build());
        if (!gameData.stack.isEmpty() && gameData.stack.getLast() == entry) {
            targetTriggers.checkBecomesTargetOfAbilityTriggers(gameData);
            ActionEvents.crimeCommitted(gameData, entry);
        }
    }

    /**
     * Who chooses the target of {@code entry}'s ability: the defending player for a card whose combat ability's target
     * is "of defending player's choice" (the entry's triggering player, else its defending player), the active player
     * for an effect, or a target filter (the ability's own, else the card's), whose target the active player chooses
     * ("target creature of that player's choice"), else its controller.
     */
    private static UUID targetChooser(GameData gameData, Card card, StackEntry entry, List<CardEffect> effects) {
        if (entry.getTriggeringPermanentControllerId() != null
                && effects.stream().anyMatch(CardEffect::targetChosenByTriggeringPermanentController)) {
            return entry.getTriggeringPermanentControllerId();
        }
        if (card.isCombatTriggerTargetChosenByDefendingPlayer()) {
            UUID defender = entry.getTriggeringPlayerId() != null ? entry.getTriggeringPlayerId()
                    : entry.getDefendingPlayerId();
            if (defender != null) {
                return defender;
            }
        }
        TargetFilter targetFilter = entry.getTargetFilter() != null ? entry.getTargetFilter() : card.getTargetFilter();
        if ((effects.stream().anyMatch(CardEffect::targetChosenByActivePlayer)
                || targetFilter != null && targetFilter.activePlayerChoosesTarget())
                && gameData.activePlayerId != null) {
            return gameData.activePlayerId;
        }
        return entry.getControllerId();
    }

    /**
     * The card's target groups {@code effects} choose, in order: those bound to them and the bare groups (no effect
     * bound) that belong to them, a bare group belonging to the ability of the next bound group after it ("target
     * attacking creature you control fights up to one target creature you don't control", Gimli's Reckless Might, whose
     * fight reads the first group by index); bound to none, the bare groups. An Aura's first group is what it enchants
     * (CR 303.4a), no ability's target.
     */
    private static List<TargetGroup> targetGroupsOf(Card card, StackEntry entry, List<CardEffect> effects) {
        List<TargetGroup> groups = targetGroupsOf(card, effects);
        if (!entry.isMadeByResolution() || groups.stream().anyMatch(group ->
                card.bindsEffectToTargetGroup(group.getIndex()))) {
            return groups;
        }
        // An ability a resolution made bound to no group has no bare group of its card as its target: its targets are
        // its effects' own.
        return List.of();
    }

    private static List<TargetGroup> targetGroupsOf(Card card, List<CardEffect> effects) {
        List<TargetGroup> bare = card.getTargetGroups().stream()
                .filter(group -> !card.bindsEffectToTargetGroup(group.getIndex()))
                .filter(group -> !(card.isAura() && group.getIndex() == 0))
                .toList();
        List<TargetGroup> groups = card.getTargetGroups().stream()
                .filter(group -> effects.stream().anyMatch(effect ->
                        card.isEffectBoundToTargetGroup(effect, group.getIndex()))
                        || bare.contains(group) && nextBoundGroupIsOf(card, group.getIndex(), effects))
                .toList();
        return groups.stream().anyMatch(group -> card.bindsEffectToTargetGroup(group.getIndex())) ? groups : bare;
    }

    /**
     * Whether the bound group a bare group at {@code groupIndex} belongs to is bound to one of {@code effects}: the first
     * bound group after it, else, with none after it, the last one before it ("have target opponent gain control of
     * target permanent you control", Iroh, Tea Master, whose effect is bound to the player's group). False with none.
     */
    private static boolean nextBoundGroupIsOf(Card card, int groupIndex, List<CardEffect> effects) {
        TargetGroup previous = null;
        for (TargetGroup group : card.getTargetGroups()) {
            if (!card.bindsEffectToTargetGroup(group.getIndex())) {
                continue;
            }
            if (group.getIndex() > groupIndex) {
                return effects.stream().anyMatch(effect -> card.isEffectBoundToTargetGroup(effect, group.getIndex()));
            }
            previous = group;
        }
        // An Aura's bare group is what it enchants (a bestowed creature's), no ability's target.
        TargetGroup owner = previous;
        return owner != null && !card.isAura()
                && effects.stream().anyMatch(effect -> card.isEffectBoundToTargetGroup(effect, owner.getIndex()));
    }

    /**
     * Whether the targets of {@code groups}, an ability's target groups, are chosen group by group: two or
     * more groups, a group with a dynamic count, one "up to one target" group that may target a player, which may be
     * left empty (choosing its controller among players is a target, not a refusal; an "up to one" permanent target is
     * one choice that choosing oneself declines), a group whose count or filter a kicker changes, or an Aura's group
     * after what it enchants, which its effects read by position (Super-Soldier Serum's Equipment). Otherwise the targets of one group of more than
     * one target are announced together in one choice (CR 601.2c), which enforces the card's constraint between them.
     */
    private static boolean choosesTargetsGroupByGroup(Card card, List<TargetGroup> groups, List<CardEffect> effects) {
        boolean mayTargetPlayer = effects.stream().anyMatch(effect -> effect.targetSpec().admits(TargetPredicate.Kind.PLAYER))
                || groups.stream().anyMatch(group -> group.getFilter() instanceof PlayerPredicateTargetFilter
                || group.getFilter() instanceof AnyTargetPredicateTargetFilter);
        return groups.size() > 1 || groups.stream().anyMatch(group -> group.getDynamicMinTargets() != null
                || group.getDynamicMaxTargets() != null
                || group.getMinTargets() == 0 && group.getMaxTargets() == 1 && mayTargetPlayer
                || kickedGroup(group))
                || card.isAura() && !groups.isEmpty() && groups.getFirst().getIndex() > 0;
    }

    /**
     * Whether {@code group} takes other targets when its spell was kicked ("when this enters, if it was kicked, tap up
     * to two target creatures", Kitesail Cleric): its count and filter are read from the source as it entered, group by
     * group.
     */
    private static boolean kickedGroup(TargetGroup group) {
        return group.getKickedMinTargets() != group.getMinTargets()
                || group.getKickedMaxTargets() != group.getMaxTargets()
                || !java.util.Objects.equals(group.getKickedFilter(), group.getFilter());
    }

    /**
     * Whether {@code entry}'s ability chooses a permanent, player or exiled card target as it goes on the stack
     * (CR 603.3d): an effect admits one, and either the event names no object the effect could act on, or the card
     * declares the effect's target. An object the event names ("that creature", "that player": a non-targeting
     * {@code targetId} other than the ability's source) is what an effect whose target could be that object, and whose
     * target the card doesn't declare, acts on without targeting it (CR 115.10a); "target player or planeswalker" can't
     * be the creature the event names, so it is chosen.
     */
    private boolean choosesTarget(GameData gameData, Card card, StackEntry entry, List<CardEffect> effects) {
        // An effect bound to a target group of this ability alone reads its targets by position, whatever kind it
        // declares ("exchange control of the two target creatures", Glen Elendra).
        // A spell target is chosen unless the ability is aimed at the spell its event was about, its event was about a
        // spell an effect acting only on a spell acts on ("that spell", CR 115.10a), or the event names its object.
        boolean aimedAtSpell = entry.getTargetZone() == Zone.STACK || entry.getTriggeringSpellSnapshot() != null
                || entry.isNonTargeting() && entry.getTargetId() != null;
        List<CardEffect> targeting = effects.stream().filter(effect ->
                effect.targetSpec().admits(TargetPredicate.Kind.PERMANENT)
                        || effect.targetSpec().admits(TargetPredicate.Kind.PLAYER)
                        || effect.targetSpec().admits(TargetPredicate.Kind.EXILED_CARD)
                        || !aimedAtSpell && effect.targetSpec().admits(TargetPredicate.Kind.SPELL)
                        // The group an effect of an ability a resolution made is bound to is that ability's target,
                        // though the effect that made it is bound to it too (Swashbuckler Extraordinaire).
                        || entry.isMadeByResolution() && declaresTarget(card, effect)
                        || targetsOwnGroup(card, effect, effects)).toList();
        if (targeting.isEmpty()) {
            return false;
        }
        // The source named as the event's object is "that creature" only when it is also the event's permanent (a lone
        // attacking Noble Hierarch's own exalted); otherwise the record names the source as itself.
        boolean eventNamesObject = entry.isNonTargeting() && entry.getTargetId() != null
                && (!entry.getTargetId().equals(entry.getSourcePermanentId())
                || entry.getTargetId().equals(entry.getTriggeringPermanentId()));
        // An ability with a target filter of its own (an emblem's or a granted ability's "target opponent") declares
        // its target.
        if (!eventNamesObject || entry.getTargetFilter() != null) {
            return true;
        }
        return targeting.stream().anyMatch(effect -> declaresTarget(card, effect)
                || !namedObjectFits(gameData, entry, effect));
    }

    /**
     * Whether {@code card} binds {@code effect} to a target group no other ability of the card has an effect bound to:
     * the group is the ability's own target, which its effect reads by position. A group several abilities of the card
     * share ("target nontoken creature" of Dance of Many's enters, leaves and upkeep abilities) is the target of the one
     * whose effect declares it, and an Aura's first group is what it enchants.
     */
    private static boolean targetsOwnGroup(Card card, CardEffect effect, List<CardEffect> abilityEffects) {
        if (!declaresTarget(card, effect)) {
            return false;
        }
        int group = card.getEffectTargetIndex(effect);
        java.util.stream.Stream<CardEffect> otherEffects = java.util.stream.Stream.concat(
                java.util.stream.Stream.concat(card.getCastingCostsAndSpellEffects().stream(),
                        card.getStaticEffects().stream()),
                card.getTriggeredAbilities().stream()
                        .filter(other -> other.effects().stream().map(EffectRegistration::effect)
                                .noneMatch(abilityEffects::contains))
                        .flatMap(other -> other.effects().stream().map(EffectRegistration::effect)));
        return otherEffects.noneMatch(other -> card.isEffectBoundToTargetGroup(other, group));
    }

    /**
     * Whether {@code card} declares {@code effect}'s target with {@code target(...)}: an effect bound to an Aura's first
     * group acts on what the Aura enchants (CR 303.4a) or its controller, which the ability doesn't target ("enchanted
     * permanent's controller sacrifices …", Strangling Grasp; "deals 2 damage to that player", Insubordination).
     */
    private static boolean declaresTarget(Card card, CardEffect effect) {
        return card.hasEffectTargetIndex(effect) && !(card.isAura() && card.getEffectTargetIndex(effect) == 0);
    }

    /**
     * Whether the object the event names ({@code entry}'s non-targeting target) is what {@code effect} acts on: the
     * effect could target only objects of its kind (a player, or a permanent of its type, its restriction judged for
     * the ability's controller). An effect that could also target another kind ("any target", "target permanent or
     * player") names a target of its own.
     */
    private boolean namedObjectFits(GameData gameData, StackEntry entry, CardEffect effect) {
        UUID namedId = entry.getTargetId();
        TargetSpec spec = effect.targetSpec();
        boolean player = gameData.playerIds.contains(namedId);
        for (TargetPredicate.Kind kind : TargetPredicate.Kind.values()) {
            if (spec.admits(kind) && kind != (player ? TargetPredicate.Kind.PLAYER : TargetPredicate.Kind.PERMANENT)) {
                return false;
            }
        }
        if (player) {
            return spec.admits(TargetPredicate.Kind.PLAYER);
        }
        if (!spec.admits(TargetPredicate.Kind.PERMANENT)) {
            return false;
        }
        Permanent named = gameQueryService.findPermanentById(gameData, namedId);
        PermanentPredicate restriction = effect.targetSpec().targetPredicate().permanentRestriction().orElse(null);
        // The restriction is the ability's: "an opponent controls" is judged for its controller.
        return named == null || restriction == null
                || predicateEvaluationService.matchesPermanentPredicate(named, restriction, FilterContext.of(gameData)
                .withSourceControllerId(entry.getControllerId())
                .withSourceCardId(entry.getCard() == null ? null : entry.getCard().getId())
                .withSourcePermanentId(entry.getSourcePermanentId()));
    }

    /**
     * The door's one continuation: finishes {@code record}, an ability this door parked while its controller made a
     * choice as it went on the stack ({@link StackEntry#isParkedAtStackDoor()}), with {@code choice} (the mode's
     * effects, the targets chosen, or none chosen for an optional target). The ability goes on the stack as a new stack
     * object with everything the record holds; once it has a target, the abilities that trigger on a permanent or player
     * becoming the target of an ability trigger, and choosing an opponent's target is a crime (CR 700.13).
     *
     * @return the stack entry put on the stack
     */
    public StackEntry finishParked(GameData gameData, StackEntry record, Consumer<StackEntry> choice) {
        return finishParked(gameData, record, record, choice);
    }

    private StackEntry finishParked(GameData gameData, StackEntry record, StackEntry withChosenCard,
                                    Consumer<StackEntry> choice) {
        if (!record.isParkedAtStackDoor()) {
            throw new IllegalStateException("Not parked at the stack door: " + record.getDescription());
        }
        StackEntry entry = withChosenCard.copyForNewStackObject();
        entry.setParkedAtStackDoor(false);
        choice.accept(entry);
        entry.tieTargetsToPlayers(targetId -> gameQueryService.findPermanentController(gameData, targetId));
        enqueue(gameData, entry);
        tellTriggeringAbility(gameData, record, entry);
        if (entry.hasAnyTarget() && !gameData.stack.isEmpty() && gameData.stack.getLast() == entry) {
            targetTriggers.checkBecomesTargetOfAbilityTriggers(gameData);
            ActionEvents.crimeCommitted(gameData, entry);
        }
        return entry;
    }

    /**
     * {@link #finishParked(GameData, StackEntry, Consumer)} for a choice made on {@code card}, the runtime copy of the
     * record's card that declares the targets of the modes chosen as the ability went on the stack (CR 603.3c): the
     * ability goes on the stack with that copy as its card, so each chosen mode's effects keep their own target group.
     */
    public StackEntry finishParked(GameData gameData, StackEntry record, Card card, Consumer<StackEntry> choice) {
        if (card == null || card == record.getCard()) {
            return finishParked(gameData, record, choice);
        }
        return finishParked(gameData, record, parkedOn(record, card), choice);
    }

    /**
     * Tells an ability that triggered on {@code record} triggering ("copy that ability", "counter that ability unless
     * its controller pays") that it went on the stack as {@code ability}: one that wasn't told yet, as {@code record}
     * goes there once for each time it triggered.
     */
    private static void tellTriggeringAbility(GameData gameData, StackEntry record, StackEntry ability) {
        for (StackEntry waiting : gameData.stack) {
            if (waiting.awaitsTriggeringAbility(record)) {
                waiting.followTriggeringAbility(record, ability);
                return;
            }
        }
    }

    /** Whether {@code record}, the record a choice was made with, belongs to an ability this door parked. */
    public static boolean parkedAtDoor(StackEntry record) {
        return record != null && record.isParkedAtStackDoor();
    }

    /** Whether every leaves-the-battlefield condition of {@code ability} is a move to exile. */
    private static boolean exileOnly(TriggeredAbility ability) {
        return ability.conditions().stream().map(TriggerCondition::trigger)
                .filter(ZoneChangeTrigger.class::isInstance).map(ZoneChangeTrigger.class::cast)
                .filter(ZoneChangeTrigger::leavesTheBattlefieldAbility)
                .allMatch(trigger -> trigger.to() == Zone.EXILE);
    }

    /**
     * The mana value limit of the graveyard target of {@code effects} when the record's triggering permanent has left
     * the battlefield: evaluated with that permanent as it last existed as the amount's source, so it looks back at
     * the others that left with it (CR 603.10a; Soulshift X counts the Kodama, "with lesser mana value" is the dying
     * object's). {@code null} otherwise, and when the effects have no such limit; the choice then reads the record.
     */
    /**
     * The mana value limit of {@code entry}'s graveyard target: an entering permanent's own ability's, read with its
     * record and source as it entered, a departed source's as it last existed, else the one the maker of an ability a
     * resolution made fixed on its record ("less than or equal to this creature's power").
     */
    private Integer graveyardTargetMaxManaValue(GameData gameData, StackEntry entry, List<CardEffect> effects,
                                                Permanent sourcePermanent, boolean entering) {
        if (entering) {
            // An entering permanent's own ability reads it as it entered ("with mana value X or less, where X is the
            // amount of mana spent to cast this", Astelli Reclaimer).
            var target = graveyardTargetingSupport.findTarget(effects);
            return target == null || target.maximumManaValue() == null ? null
                    : amountEvaluationService.evaluate(gameData, target.maximumManaValue(),
                    AmountContext.forStackEntry(entry, sourcePermanent));
        }
        Integer departed = departedGraveyardTargetMaxManaValue(gameData, entry, effects);
        return departed != null || !entry.isMadeByResolution() ? departed : entry.getGraveyardTargetMaxManaValue();
    }

    private Integer departedGraveyardTargetMaxManaValue(GameData gameData, StackEntry entry, List<CardEffect> effects) {
        Permanent departed = entry.getTriggeringPermanentSnapshot();
        if (departed == null || gameQueryService.findPermanentById(gameData, departed.getId()) != null) {
            return null;
        }
        var target = graveyardTargetingSupport.findTarget(effects);
        if (target == null || target.maximumManaValue() == null) {
            return null;
        }
        return amountEvaluationService.evaluateAtDeath(gameData, target.maximumManaValue(), entry.getControllerId(),
                departed, entry);
    }

    /**
     * The context an intervening "if" is checked in as the ability triggers (CR 603.4): its source and controller,
     * and the permanent that moved, for "if that creature's power is greater than this creature's": with its
     * last-known power when it left the battlefield, and its power as the game sees it now when it entered.
     */
    private ConditionContext triggeringContext(GameData gameData, Permanent source, UUID controllerId,
                                               ZoneChangeEvent event) {
        ConditionContext context = ConditionContext.forPermanent(source, controllerId);
        Permanent moved = event.permanent();
        if (moved == null) {
            return context;
        }
        Permanent entered = event.leftBattlefield() ? null : gameQueryService.findPermanentById(gameData, moved.getId());
        int power = entered != null ? gameQueryService.getEffectivePower(gameData, entered)
                : moved.getLastKnownPower() != null ? moved.getLastKnownPower()
                : gameQueryService.ownPower(gameData, moved);
        return context.withTriggeringPermanentId(moved.getId())
                .withTriggeringPermanentPowerAtTrigger(Math.max(0, power));
    }

    /**
     * Whether {@code departed}, a permanent's last-known copy, passes {@code filter} as it last existed on the
     * battlefield (CR 603.10a), as the pipeline judges a departure: for the readers outside it (a face-up plane's
     * "whenever a white creature dies", Agyrem).
     */
    public static boolean departedFilterMatches(PredicateEvaluationService predicates, PermanentPredicate filter,
                                                Permanent departed, DepartedAttachments attachments,
                                                FilterContext context) {
        return TriggerMatcher.departedFilterMatches(predicates, filter, departed, attachments, context);
    }

    /**
     * Whether {@code limit} stops the ability keyed {@code key} of the source {@code sourceId} from triggering again:
     * it triggered already this turn ("triggers only once each turn") or ever ("triggers only once"), or that
     * ability's "do this only once each turn" action was taken this turn (CR 603.2h; {@link #markActionTaken}). Every
     * limit is the ability's own: another limited ability of the same source keeps its own.
     */
    public static boolean limitReached(GameData gameData, TriggerLimit limit, UUID sourceId, String key) {
        return switch (limit) {
            case NONE -> false;
            case ONCE_EACH_TURN -> gameData.turnRecords.keyedTriggersFired
                    .getOrDefault(sourceId, Set.of()).contains(key);
            // Taking the action (accepting it) marks the ability.
            case DO_ONLY_ONCE_EACH_TURN -> actionTaken(gameData, sourceId, key);
            case ONCE -> gameData.keyedOnceOnlyTriggersFired.getOrDefault(sourceId, Set.of()).contains(key);
            case ONCE_EACH_TURN_FOR_EACH_CREATURE -> throw new IllegalStateException(
                    "Once each turn for each creature is judged only for an event that names the creature");
            // "For the first time each turn" counts the turn's events, which the collectors of those events judge.
            case FIRST_TIME_EACH_TURN -> false;
        };
    }

    /**
     * Marks the ability keyed {@code key} of the source {@code sourceId} as having triggered, for {@code limit}; "do
     * this only once each turn" is marked as the action is taken instead.
     */
    public static void markLimit(GameData gameData, TriggerLimit limit, UUID sourceId, String key) {
        switch (limit) {
            case ONCE_EACH_TURN -> gameData.turnRecords.keyedTriggersFired
                    .computeIfAbsent(sourceId, ignored -> ConcurrentHashMap.newKeySet()).add(key);
            case ONCE -> gameData.keyedOnceOnlyTriggersFired
                    .computeIfAbsent(sourceId, ignored -> ConcurrentHashMap.newKeySet()).add(key);
            case NONE, DO_ONLY_ONCE_EACH_TURN, FIRST_TIME_EACH_TURN -> {
            }
        }
    }

    /**
     * The key a stack entry of {@code ability} carries when taking its action uses up the ability's "do this only once
     * each turn" (CR 603.2h): the ability's limit key, or {@code null} for an ability with another limit or none.
     */
    public static String onceEachTurnActionKey(TriggeredAbility ability) {
        return ability.options().limit() == TriggerLimit.DO_ONLY_ONCE_EACH_TURN ? ability.limitKey() : null;
    }

    /**
     * Whether the "do this only once each turn" action of the ability keyed {@code key} of the source
     * {@code sourceId} was taken this turn (CR 603.2h).
     */
    public static boolean actionTaken(GameData gameData, UUID sourceId, String key) {
        return key != null && sourceId != null
                && gameData.turnRecords.keyedTriggersFired.getOrDefault(sourceId, Set.of()).contains(key);
    }

    /**
     * Records that the "do this only once each turn" action of the ability keyed {@code key} of the source
     * {@code sourceId} is taken (CR 603.2h): that ability doesn't trigger again this turn. Nothing for a {@code null}
     * key or source.
     */
    public static void markActionTaken(GameData gameData, UUID sourceId, String key) {
        if (key == null || sourceId == null) {
            return;
        }
        gameData.turnRecords.keyedTriggersFired
                .computeIfAbsent(sourceId, ignored -> ConcurrentHashMap.newKeySet()).add(key);
    }

    /** {@link #markActionTaken(GameData, UUID, String)} for {@code entry}'s source and ability. */
    public static void markActionTaken(GameData gameData, StackEntry entry) {
        markActionTaken(gameData, entry.getSourcePermanentId(), entry.getOnceEachTurnActionKey());
    }

    /** {@link #actionTaken(GameData, UUID, String)} for {@code entry}'s source and ability. */
    public static boolean actionTaken(GameData gameData, StackEntry entry) {
        return actionTaken(gameData, entry.getSourcePermanentId(), entry.getOnceEachTurnActionKey());
    }

    /**
     * Whether {@code limit} stops the ability keyed {@code key} of the source {@code sourceId} from triggering again for
     * an event that names the creature {@code creatureId}: "once each turn for each creature" as
     * {@link #markLimit(GameData, TriggerLimit, UUID, String, UUID)} marked the creature for the source, every other
     * limit as {@link #limitReached(GameData, TriggerLimit, UUID, String)} says.
     */
    public static boolean limitReached(GameData gameData, TriggerLimit limit, UUID sourceId, String key,
                                       UUID creatureId) {
        if (limit == TriggerLimit.ONCE_EACH_TURN_FOR_EACH_CREATURE && creatureId != null) {
            return gameData.turnRecords.oncePerCreatureTriggersFired.getOrDefault(sourceId, Set.of()).contains(creatureId);
        }
        return limitReached(gameData, limit, sourceId, key);
    }

    /**
     * Marks the ability keyed {@code key} of the source {@code sourceId} as having triggered, for {@code limit}, for an
     * event that names the creature {@code creatureId}: "once each turn for each creature" marks the creature for the
     * source, every other limit as {@link #markLimit(GameData, TriggerLimit, UUID, String)} says.
     */
    public static void markLimit(GameData gameData, TriggerLimit limit, UUID sourceId, String key, UUID creatureId) {
        if (limit == TriggerLimit.ONCE_EACH_TURN_FOR_EACH_CREATURE && creatureId != null) {
            gameData.turnRecords.oncePerCreatureTriggersFired
                    .computeIfAbsent(sourceId, ignored -> ConcurrentHashMap.newKeySet()).add(creatureId);
            return;
        }
        markLimit(gameData, limit, sourceId, key);
    }
}
