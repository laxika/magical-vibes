package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.model.rules.AttackHistory;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.ScopedChoices;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.amount.Comparison;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.condition.CastCondition;
import com.github.laxika.magicalvibes.model.condition.CombatCondition;
import com.github.laxika.magicalvibes.model.condition.CombinedCondition;
import com.github.laxika.magicalvibes.model.condition.AmountComparison;
import com.github.laxika.magicalvibes.model.condition.HistoryCondition;
import com.github.laxika.magicalvibes.model.condition.PlayerCondition;
import com.github.laxika.magicalvibes.model.condition.ResolutionCondition;
import com.github.laxika.magicalvibes.model.condition.SourceCondition;
import com.github.laxika.magicalvibes.model.condition.TargetCondition;
import com.github.laxika.magicalvibes.model.condition.TriggeringObjectCondition;
import com.github.laxika.magicalvibes.model.condition.TurnCondition;
import com.github.laxika.magicalvibes.model.condition.AllConditions;
import com.github.laxika.magicalvibes.model.condition.AllOf;
import com.github.laxika.magicalvibes.model.condition.AnyOf;
import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.condition.PermanentMatches;
import com.github.laxika.magicalvibes.model.condition.PlayerMatches;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.condition.PlayerComparison;
import com.github.laxika.magicalvibes.model.condition.PlayerMeets;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.service.trigger.TriggerJudge;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.turn.TurnCleanupService;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import com.github.laxika.magicalvibes.service.target.TargetLegalityService;

/**
 * The single evaluation point for every {@link Condition} in the engine.
 *
 * <p>It passes each condition to the evaluator of its family of the sealed hierarchy ({@link SourceConditionEvaluator}
 * and the others) and judges the {@link CombinedCondition}s, which are about other conditions, itself. Every one of
 * these switches is exhaustive: adding a condition without an evaluation is a compile error, never a silent
 * {@code false}. A family's evaluator has what only that family uses; what several use is here, for all of them.</p>
 *
 * <p>All evaluation contexts (stack resolution, trigger collection, ETB gating, combat triggers, static bonus
 * computation) call this service with a {@link ConditionContext} describing where the values (kicked flag, source zone,
 * x value, …) come from at that site.</p>
 */
@Service
public class ConditionEvaluationService {

    static final PermanentIsCreaturePredicate CREATURE_FILTER = new PermanentIsCreaturePredicate();

    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final TargetLegalityService targetLegalityService;
    private final SubjectResolutionService subjectResolutionService;
    private final AmountEvaluationService amountEvaluationService;

    private final SourceConditionEvaluator sourceConditions;
    private final TargetConditionEvaluator targetConditions;
    private final TriggeringObjectConditionEvaluator triggeringObjectConditions;
    private final CastConditionEvaluator castConditions;
    private final ResolutionConditionEvaluator resolutionConditions;
    private final HistoryConditionEvaluator historyConditions;
    private final CombatConditionEvaluator combatConditions;
    private final TurnConditionEvaluator turnConditions;
    private final PlayerConditionEvaluator playerConditions;

    /** For a caller that builds its own; it judges no condition that needs one of the services left out. */
    public ConditionEvaluationService(GameQueryService gameQueryService,
                                      PredicateEvaluationService predicateEvaluationService) {
        this(gameQueryService, predicateEvaluationService, null, null, null, null);
    }

    /** Builds its own amount evaluator when given none. */
    @Autowired
    public ConditionEvaluationService(GameQueryService gameQueryService,
                                      PredicateEvaluationService predicateEvaluationService,
                                      @Lazy TurnCleanupService turnCleanupService,
                                      @Lazy TargetLegalityService targetLegalityService,
                                      @Lazy SubjectResolutionService subjectResolutionService,
                                      @Lazy AmountEvaluationService amountEvaluationService) {
        this.gameQueryService = gameQueryService;
        this.predicateEvaluationService = predicateEvaluationService;
        this.targetLegalityService = targetLegalityService;
        this.subjectResolutionService = subjectResolutionService;
        this.amountEvaluationService = amountEvaluationService != null ? amountEvaluationService
                : new AmountEvaluationService(predicateEvaluationService, gameQueryService, this);
        this.sourceConditions = new SourceConditionEvaluator(this, gameQueryService, predicateEvaluationService);
        this.targetConditions = new TargetConditionEvaluator(
                this, gameQueryService, predicateEvaluationService, targetLegalityService);
        this.triggeringObjectConditions = new TriggeringObjectConditionEvaluator(
                this, gameQueryService, predicateEvaluationService, targetLegalityService);
        this.castConditions = new CastConditionEvaluator(this, gameQueryService);
        this.resolutionConditions = new ResolutionConditionEvaluator(
                this, gameQueryService, predicateEvaluationService, this.amountEvaluationService);
        this.historyConditions = new HistoryConditionEvaluator(this, gameQueryService, predicateEvaluationService);
        this.combatConditions = new CombatConditionEvaluator(this, gameQueryService);
        this.turnConditions = new TurnConditionEvaluator();
        this.playerConditions = new PlayerConditionEvaluator(
                this, gameQueryService, predicateEvaluationService, turnCleanupService);
    }

    private boolean amountComparison(GameData gameData, AmountComparison compared, ConditionContext ctx,
                                     Integer eventValue) {
        if (ctx.controllerId() == null && compared.comparison() != Comparison.AT_LEAST
                && compared.comparison() != Comparison.GREATER_THAN) {
            // The source is still entering: "you have ten or less life" says nothing while there is no "you".
            return false;
        }
        AmountContext context = amountContext(gameData, ctx, eventValue);
        return amountEvaluationService.holds(gameData, compared.amount(), compared.comparison(),
                amountEvaluationService.evaluate(gameData, compared.other(), context), context);
    }

    private boolean playerMeets(GameData gameData, PlayerMeets meets, ConditionContext ctx,
                                Integer eventValue) {
        List<UUID> players = playersInScope(gameData, meets.players(), ctx, amountContext(gameData, ctx, eventValue));
        return !players.isEmpty() && (meets.each()
                ? players.stream().allMatch(player -> isMet(gameData, meets.condition(), ctx.withControllerId(player),
                eventValue))
                : players.stream().anyMatch(player -> isMet(gameData, meets.condition(), ctx.withControllerId(player),
                eventValue)));
    }

    private boolean playerComparison(GameData gameData, PlayerComparison compared, ConditionContext ctx,
                                     Integer eventValue) {
        if (ctx.controllerId() == null) {
            return false;
        }
        AmountContext you = amountContext(gameData, ctx, eventValue);
        List<UUID> players = playersInScope(gameData, compared.players(), ctx, you);
        int meeting = players.isEmpty() ? 0
                : amountEvaluationService.countPlayersMeeting(gameData, compared, players, you);
        return meeting > 0 && (!compared.each() || meeting == players.size());
    }

    /** The players in the game a condition about {@code scope} is judged for; none when they can't be determined. */
    private List<UUID> playersInScope(GameData gameData, CountScope scope, ConditionContext ctx,
                                      AmountContext amounts) {
        if (scope == CountScope.DEFENDING_PLAYER) {
            // Also asked before an attack is declared ("can't attack unless defending player is poisoned").
            return inGame(gameData, defendingPlayer(gameData, ctx));
        }
        List<UUID> players = amountEvaluationService.playersInScope(gameData, scope, amounts);
        return players.isEmpty() && scope == CountScope.TARGET_PLAYER
                ? inGame(gameData, thatPlayer(gameData, ctx)) : players;
    }

    private static List<UUID> inGame(GameData gameData, UUID playerId) {
        return playerId != null && gameData.orderedPlayerIds.contains(playerId) ? List.of(playerId) : List.of();
    }

    /** The context a condition judged in {@code ctx} reads its amounts in; {@code eventValue} is {@code ctx}'s when null. */
    AmountContext amountContext(GameData gameData, ConditionContext ctx, Integer eventValue) {
        return AmountContext.forCondition(ctx, sourcePermanent(gameData, ctx),
                eventValue == null ? ctx.eventValue() : eventValue);
    }

    /**
     * Evaluates whether the given condition is currently met.
     */
    public boolean isMet(GameData gameData, Condition condition, ConditionContext ctx) {
        return isMet(gameData, condition, ctx, null);
    }

    /** Evaluates a condition with the event value recorded by a triggering event, when present. */
    public boolean isMet(GameData gameData, Condition condition, ConditionContext ctx, int eventValue) {
        return isMet(gameData, condition, ctx, Integer.valueOf(eventValue));
    }

    private boolean isMet(GameData gameData, Condition condition, ConditionContext ctx,
                          Integer eventValue) {
        return switch (condition) {
            case CombinedCondition c -> isCombinedConditionMet(gameData, c, ctx, eventValue);
            case SourceCondition c -> sourceConditions.isMet(gameData, c, ctx);
            case TargetCondition c -> targetConditions.isMet(gameData, c, ctx);
            case TriggeringObjectCondition c -> triggeringObjectConditions.isMet(gameData, c, ctx, eventValue);
            case CastCondition c -> castConditions.isMet(gameData, c, ctx);
            case ResolutionCondition c -> resolutionConditions.isMet(gameData, c, ctx);
            case HistoryCondition c -> historyConditions.isMet(gameData, c, ctx);
            case CombatCondition c -> combatConditions.isMet(gameData, c, ctx);
            case TurnCondition c -> turnConditions.isMet(gameData, c, ctx);
            case PlayerCondition c -> playerConditions.isMet(gameData, c, ctx);
        };
    }

    private boolean isCombinedConditionMet(GameData gameData, CombinedCondition condition,
                                           ConditionContext ctx, Integer eventValue) {
        return switch (condition) {
            // A switch tries its cases in order: first what the static abilities of a board ask all the time.
            case AmountComparison c -> amountComparison(gameData, c, ctx, eventValue);
            case PlayerComparison c -> playerComparison(gameData, c, ctx, eventValue);
            case PlayerMeets c -> playerMeets(gameData, c, ctx, eventValue);
            case NotCondition c ->
                    !isMet(gameData, c.inner(), ctx, eventValue);
            case AllConditions c ->
                    c.conditions().stream().allMatch(inner -> isMet(gameData, inner, ctx, eventValue));
            case AllOf c ->
                    c.conditions().stream().allMatch(inner -> isMet(gameData, inner, ctx, eventValue));
            case AnyOf c ->
                    c.conditions().stream().anyMatch(inner -> isMet(gameData, inner, ctx, eventValue));
            case PlayerMatches c -> {
                List<UUID> players = conditionPlayers(gameData, ctx, c.player());
                yield !players.isEmpty() && players.stream().allMatch(playerId ->
                        targetLegalityService.matchesPlayerPredicate(
                                gameData, ctx.controllerId(), playerId, c.filter(), ctx.sourcePermanentId(), null,
                                ctx.gainLink()));
            }
            case PermanentMatches c -> {
                List<Permanent> permanents = conditionPermanents(gameData, ctx, c.permanent());
                yield !permanents.isEmpty() && permanents.stream()
                        .allMatch(permanent -> matchesPermanent(gameData, permanent, c.filter(), ctx));
            }
        };
    }

    /**
     * Whether the event a collector found is the trigger event of an ability with {@code options}: its event condition
     * holds (CR 603.2). The intervening "if" is the stack door's to judge.
     */
    public boolean eventConditionMet(GameData gameData, TriggerOptions options, ConditionContext ctx) {
        return options.eventCondition() == null || isMet(gameData, options.eventCondition(), ctx);
    }

    /**
     * {@link #eventConditionMet(GameData, TriggerOptions, ConditionContext)} for {@code ability}, judged under the gain
     * it came through, so a gained ability reads only the choices made for it (CR 607.5a).
     */
    public boolean eventConditionMet(GameData gameData, TriggeredAbility ability, ConditionContext ctx) {
        return eventConditionMet(gameData, ability.options(), ctx.withGainLink(ability.gainLink()));
    }

    /**
     * Whether a triggered ability with {@code options} triggers as its trigger event occurs: its intervening "if" holds
     * (CR 603.4; it is checked again as the ability resolves) and its event condition holds (CR 603.2: an event that
     * doesn't meet it isn't the ability's trigger event).
     */
    public boolean triggerConditionsMet(GameData gameData, TriggerOptions options, ConditionContext ctx) {
        return triggerConditionsMet(gameData, options, ctx, null);
    }

    /** {@link #triggerConditionsMet(GameData, TriggerOptions, ConditionContext)} with the event's value. */
    public boolean triggerConditionsMet(GameData gameData, TriggerOptions options, ConditionContext ctx,
                                        int eventValue) {
        return triggerConditionsMet(gameData, options, ctx, Integer.valueOf(eventValue));
    }

    /**
     * {@link #triggerConditionsMet(GameData, TriggerOptions, ConditionContext)} for {@code ability}, judged under the
     * gain it came through, so a gained ability reads only the choices made for it (CR 607.5a).
     */
    public boolean triggerConditionsMet(GameData gameData, TriggeredAbility ability, ConditionContext ctx) {
        return triggerConditionsMet(gameData, ability.options(), ctx.withGainLink(ability.gainLink()), null);
    }

    /** {@link #triggerConditionsMet(GameData, TriggeredAbility, ConditionContext)} with the event's value. */
    public boolean triggerConditionsMet(GameData gameData, TriggeredAbility ability, ConditionContext ctx,
                                        int eventValue) {
        return triggerConditionsMet(gameData, ability.options(), ctx.withGainLink(ability.gainLink()),
                Integer.valueOf(eventValue));
    }

    /**
     * A {@link TriggerJudge} of the abilities a collector reads against {@code ctx}: whether each one's intervening "if"
     * and event condition hold ({@link #triggerConditionsMet(GameData, TriggeredAbility, ConditionContext)}), each
     * judged under the gain it came through.
     */
    public TriggerJudge judge(GameData gameData, ConditionContext ctx) {
        return ability -> triggerConditionsMet(gameData, ability.options(), ctx.withGainLink(ability.gainLink()), null);
    }

    /** {@link #judge(GameData, ConditionContext)} with the event's value. */
    public TriggerJudge judge(GameData gameData, ConditionContext ctx, int eventValue) {
        return ability -> triggerConditionsMet(gameData, ability.options(), ctx.withGainLink(ability.gainLink()),
                eventValue);
    }

    private boolean triggerConditionsMet(GameData gameData, TriggerOptions options, ConditionContext ctx,
                                         Integer eventValue) {
        return (options.interveningIf() == null || isMet(gameData, options.interveningIf(), ctx, eventValue))
                && (options.eventCondition() == null || isMet(gameData, options.eventCondition(), ctx, eventValue));
    }

    /**
     * Creature check for condition evaluation. Inside static bonus computation
     * ({@link GameQueryService#isStaticEvaluationActive()}) the fully layered
     * {@link GameQueryService#isCreature} would recurse back into static assembly, so the
     * recursion-safe static filter matcher is used instead — the same contract
     * {@link #matchesPermanent} follows for permanent predicates.
     */
    boolean isCreatureForCondition(GameData gameData, Permanent permanent) {
        return GameQueryService.isStaticEvaluationActive()
                ? predicateEvaluationService.matchesStaticLeaf(permanent, CREATURE_FILTER)
                : gameQueryService.isCreature(gameData, permanent);
    }

    /**
     * What {@code source} chose for the abilities the condition is judged for: those gained with the judged ability
     * ({@link ConditionContext#gainLink()}), or its own (CR 607.5a).
     */
    static ScopedChoices sourceChoices(Permanent source, ConditionContext ctx) {
        return source.choicesFor(ctx.gainLink());
    }

    Permanent sourcePermanent(GameData gameData, ConditionContext ctx) {
        if (ctx.staticEvaluation() && ctx.sourcePermanent() != null) {
            // The permanent whose static ability is being applied: searching the battlefields finds the same one.
            return ctx.sourcePermanent();
        }
        if (ctx.sourcePermanentId() != null) {
            Permanent live = gameQueryService.findPermanentById(gameData, ctx.sourcePermanentId());
            if (live != null) return live;
        }
        if (ctx.sourcePermanent() == null && ctx.sourcePermanentId() != null) {
            // The source left the battlefield: use its last known information (CR 608.2h).
            return gameData.turnRecords.departedPermanentSnapshots.values().stream()
                    .filter(snapshot -> snapshot.getId().equals(ctx.sourcePermanentId()))
                    .findFirst().orElse(null);
        }
        return ctx.sourcePermanent();
    }

    /**
     * Matches a permanent against a predicate. Static bonus computation must use the
     * recursion-safe static filter matcher (the general matcher can re-enter static bonus
     * computation via e.g. creature checks); every other context uses the general matcher.
     */
    boolean matchesPermanent(GameData gameData, Permanent permanent, PermanentPredicate filter,
                             ConditionContext ctx) {
        // Pass source card/controller so ownership and "is source" predicates work in conditions
        // (e.g. Gisela's "own and control Gisela and Bruna" intervening-if).
        FilterContext filterContext = FilterContext.of(gameData)
                .withSourceControllerId(ctx.controllerId())
                .withSourcePermanentSnapshot(ctx.sourcePermanent())
                // The object, not only its card: a source that left and came back is another permanent (CR 400.7).
                .withSourcePermanentId(ctx.sourcePermanentId())
                .withXValue(ctx.xValue())
                .withMadness(ctx.madness())
                .withGainLink(ctx.gainLink());
        if (ctx.sourceCard() != null) {
            filterContext = filterContext.withSourceCardId(ctx.sourceCard().getId());
        } else if (ctx.sourcePermanent() != null) {
            filterContext = filterContext.withSourceCardId(ctx.sourcePermanent().getOriginalCard().getId());
        }
        if (GameQueryService.isStaticEvaluationActive()) {
            return predicateEvaluationService.matchesStaticFilter(permanent, filter, filterContext);
        }
        return predicateEvaluationService.matchesPermanentPredicate(permanent, filter, filterContext);
    }

    /**
     * The defending player a condition of an attacking creature names (CR 508.5, 802.2a): the player the attack it is
     * judged for is aimed at ({@link ConditionContext#withAttackedTargetId}: an attack trigger's event, or the target an
     * attack restriction is checked against), else the one the source creature is attacking, the attacked
     * planeswalker's controller or battle's protector. Once that permanent has left combat or the battlefield, it is the
     * player the resolving ability recorded as it triggered (CR 508.5, 608.2h). With neither (an activation condition
     * of a creature that isn't attacking, Kjeldoran Guard), it is the active player's first opponent.
     */
    private UUID defendingPlayer(GameData gameData, ConditionContext ctx) {
        UUID attacked = ctx.attackedTargetId();
        if (attacked == null && ctx.sourcePermanent() != null && ctx.sourcePermanent().isAttacking()) {
            attacked = ctx.sourcePermanent().getAttackTarget();
        }
        if (attacked != null) {
            StackEntry resolving = ctx.resolvingEntry();
            if (resolving != null && resolving.getDefendingPlayerId() != null
                    && attacked.equals(resolving.getAttackedTargetId())) {
                return resolving.getDefendingPlayerId();
            }
            return gameQueryService.defendingPlayerOfAttackTarget(gameData, attacked);
        }
        UUID attackingPlayerId = gameData.activePlayerId != null ? gameData.activePlayerId : ctx.controllerId();
        return attackingPlayerId == null ? null : gameQueryService.getOpponentId(gameData, attackingPlayerId);
    }

    /**
     * The permanent {@code permanentId} named as it last existed on the battlefield (CR 608.2h), or {@code null}: its
     * departure snapshot with its layered characteristics (a Soldier through Maskwood Nexus, an artifact through
     * Liquimetal Coating, snow from Rimefeather Owl), since its layer state is gone; a snapshot taken without them as
     * it is.
     */
    public static Permanent lastKnownPermanent(GameData gameData, UUID permanentId) {
        Permanent departed = gameData.turnRecords.departedPermanentSnapshots.values().stream()
                .filter(snapshot -> permanentId.equals(snapshot.getId()))
                .findFirst().orElse(null);
        if (departed == null || departed.getLastKnownCard() == null) {
            return departed;
        }
        Permanent lastKnown = new Permanent(departed);
        lastKnown.setCard(departed.getLastKnownCard());
        return lastKnown;
    }

    /**
     * Counts the declared attackers that left the battlefield after the attack was declared, using their
     * last known attack target (for example Mangara, the Diplomat's ruling on attackers that die while the
     * trigger is on the stack). Attackers that are still on the battlefield, including phased-out ones, are
     * judged by their current status instead and are not counted here.
     */
    public long countDepartedDeclaredAttackersAtController(GameData gameData, ConditionContext ctx,
                                                           boolean includePlaneswalkers,
                                                           List<Permanent> declaredAttackerSnapshots) {
        UUID controllerId = ctx.controllerId();
        if (controllerId == null || declaredAttackerSnapshots == null || declaredAttackerSnapshots.isEmpty()) {
            return 0;
        }
        Set<UUID> remaining = new HashSet<>();
        gameData.forEachPermanent((owner, permanent) -> remaining.add(permanent.getId()));
        gameData.phasedOutPermanents.values().forEach(list -> list.forEach(p -> remaining.add(p.getId())));
        Set<UUID> controlledPlaneswalkerIds = includePlaneswalkers
                ? gameData.playerBattlefields.getOrDefault(controllerId, List.of()).stream()
                        .filter(permanent -> gameQueryService.isPlaneswalker(gameData, permanent))
                        .map(Permanent::getId)
                        .collect(java.util.stream.Collectors.toSet())
                : Set.of();
        return declaredAttackerSnapshots.stream()
                .filter(snapshot -> !remaining.contains(snapshot.getId()))
                .filter(snapshot -> controllerId.equals(snapshot.getAttackTarget())
                        || controlledPlaneswalkerIds.contains(snapshot.getAttackTarget()))
                .count();
    }

    /** Whether {@code attackingPlayerId} attacked the player {@code defendingPlayerId} during their own last turn. */
    static boolean attackedDuringLastTurn(GameData gameData, UUID attackingPlayerId, UUID defendingPlayerId) {
        return AttackHistory.playersWhoAttackedPlayer(gameData.pastTurns.lastTurnOf(attackingPlayerId),
                defendingPlayerId).contains(attackingPlayerId);
    }

    /**
     * The players a condition's {@code subject} names: "you" is the condition's controller wherever it is checked; any
     * other subject is resolved through the stack entry the condition is judged for, as that entry's effects resolve
     * it, or, with no entry, for the condition's source permanent when the subject reads no stack entry. None when
     * neither can name them.
     */
    List<UUID> conditionPlayers(GameData gameData, ConditionContext ctx, PlayerSubject subject) {
        if (subject instanceof PlayerSubject.You) {
            return ctx.controllerId() == null ? List.of() : List.of(ctx.controllerId());
        }
        if (ctx.resolvingEntry() != null) {
            return subjectResolutionService.players(gameData, ctx.resolvingEntry(), null, subject);
        }
        Permanent source = sourcePermanent(gameData, ctx);
        return source != null && !subject.needsStackEntry()
                ? subjectResolutionService.players(gameData, source, subject)
                : List.of();
    }

    /**
     * The permanents a condition's {@code subject} names, each as it is on the battlefield or, once it has left, as it
     * last existed there (CR 608.2h): resolved through the stack entry the condition is judged for, as that entry's
     * effects resolve it, or, with no entry, for the condition's source permanent when the subject reads no stack entry.
     */
    private List<Permanent> conditionPermanents(GameData gameData, ConditionContext ctx, PermanentSubject subject) {
        if (ctx.resolvingEntry() == null) {
            Permanent source = sourcePermanent(gameData, ctx);
            return source != null && !subject.needsStackEntry()
                    ? subjectResolutionService.permanents(gameData, source, subject)
                    : List.of();
        }
        List<Permanent> permanents = new ArrayList<>();
        for (UUID id : subjectResolutionService.permanentIds(gameData, ctx.resolvingEntry(), null, subject)) {
            Permanent permanent = gameQueryService.findPermanentById(gameData, id);
            if (permanent == null) {
                permanent = lastKnownPermanent(gameData, id);
            }
            if (permanent != null) {
                permanents.add(permanent);
            }
        }
        return permanents;
    }

    /**
     * "That player" of a trigger event about a permanent: the context's target when it is a player, else the
     * controller of the context's triggering permanent (as the trigger pipeline judges a "whenever a land an opponent
     * controls enters" ability's intervening "if": Archaeomancer's Map, Tunnel Ignus).
     */
    UUID thatPlayer(GameData gameData, ConditionContext ctx) {
        if (ctx.targetId() != null && gameData.playerIds.contains(ctx.targetId())) {
            return ctx.targetId();
        }
        return ctx.triggeringPermanentId() == null ? null
                : gameQueryService.findPermanentController(gameData, ctx.triggeringPermanentId());
    }
}
