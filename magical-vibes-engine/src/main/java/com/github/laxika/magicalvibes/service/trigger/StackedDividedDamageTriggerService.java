package com.github.laxika.magicalvibes.service.trigger;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DealDividedDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DistributeCountersAmongCreaturesOnDeathEffect;
import com.github.laxika.magicalvibes.model.effect.DistributeCountersAmongTargetsEffect;
import com.github.laxika.magicalvibes.model.effect.DivisionMode;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PreventDividedDamageEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.normalfx.DistributeCountersAmongCreaturesOnDeathEffectHandler;
import com.github.laxika.magicalvibes.service.input.InputCompletionService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.ActionEvents;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TargetTriggers;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * Announces the targets and division of divided triggered abilities that trigger sources put onto
 * the stack without one: "deals N damage divided as you choose among one, two, or three targets"
 * ({@link DealDividedDamageEffect} with {@code etbAssignments} and no target restriction — Inferno
 * Titan, Gang of Devils, Gandalf, Spark Starter) and "prevent the next N damage … to any number of
 * targets, divided as you choose" ({@link PreventDividedDamageEffect} with {@code etbAssignments} —
 * Angel of Salvation), and the death triggers' "distribute N counters among any number of target
 * creatures" ({@link DistributeCountersAmongCreaturesOnDeathEffect}, also inside a "you may"
 * {@link MayEffect} — Jugan, the Rising Star, Quirion Beastcaller, Grand Ossuary). Each is found also behind a
 * "you may", an "if" or an earlier step: "you may sacrifice an artifact. If you do, [this] deals N damage divided as
 * you choose among any number of targets" is a {@link DealDividedDamageEffect} in a {@link ConditionalEffect} after
 * the sacrifice step of a {@link SequenceEffect} in a {@link MayEffect} (Kuldotha Flamefiend), its targets and
 * division announced now, its sacrifice chosen as it resolves; its targets are checked before that choice, and with
 * every one illegal it doesn't resolve, so nothing is asked or sacrificed (CR 608.2b). As with a spell, the controller
 * chooses one to {@code maxTargets} targets and divides the amount, each target getting at least one, before any
 * player receives priority (CR 601.2c-d, 603.3d); an ability with no legal target is removed from the stack. "Any
 * number of targets" may be zero targets, which divides nothing (CR 115.6): always for the death triggers' counter
 * distributions and the prevention, and for a damage division that allows it
 * ({@code allowsZeroTargetsWithPositiveTotal}); such an ability stays on the stack with no targets. The amount is
 * evaluated against the stack entry, so a death trigger's total reads the dying creature as it last existed.
 *
 * <p>The division is always announced here, as the ability is put on the stack: nothing staged before the ability
 * triggered (a cast that came with the permanent spell, a test's preset) is taken over. The enters abilities whose
 * card declares target groups (Fury, Bogardan Hellkite, Verdurous Gearhulk) choose their targets through those
 * groups and divide among them as they are put on the stack too, in {@code ETBTokenTargetService}.</p>
 */
@Slf4j
@Service
public class StackedDividedDamageTriggerService {

    private final TriggerTargetCollector triggerTargetCollector;
    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final AmountEvaluationService amountEvaluationService;
    private final PlayerInputService playerInputService;
    private final InputCompletionService inputCompletionService;
    private final TargetTriggers targetTriggers;

    public StackedDividedDamageTriggerService(TriggerTargetCollector triggerTargetCollector,
                                              GameQueryService gameQueryService,
                                              GameLogService gameLogService,
                                              AmountEvaluationService amountEvaluationService,
                                              @Lazy PlayerInputService playerInputService,
                                              @Lazy InputCompletionService inputCompletionService,
                                              @Lazy TargetTriggers targetTriggers) {
        this.triggerTargetCollector = triggerTargetCollector;
        this.gameQueryService = gameQueryService;
        this.gameLogService = gameLogService;
        this.amountEvaluationService = amountEvaluationService;
        this.playerInputService = playerInputService;
        this.inputCompletionService = inputCompletionService;
        this.targetTriggers = targetTriggers;
    }

    /**
     * As {@link #announceNextDivision(GameData, Predicate)}, for what no batch of triggered abilities asks about: a spell, or an
     * ability whose order is settled.
     */
    public boolean announceNextDivision(GameData gameData) {
        return !gameData.stack.isEmpty() && announceNextDivision(gameData, entry -> !entry.isUnorderedTrigger());
    }

    /**
     * Announces the division of every stack entry still waiting for one, from the bottom of the
     * stack up: an entry with no legal target is removed (or, when it may choose no target, announces none), and the
     * first entry that needs its controller's choice begins the target choice.
     *
     * @param announced which entries are looked at
     * @return {@code true} if a target choice is now awaiting input
     */
    public boolean announceNextDivision(GameData gameData, Predicate<StackEntry> announced) {
        for (StackEntry entry : List.copyOf(gameData.stack)) {
            if (!announced.test(entry)) {
                continue;
            }
            Division divided = unannouncedDivision(entry);
            if (divided == null) {
                continue;
            }
            Permanent source = sourceOf(gameData, entry);
            int total = amountEvaluationService.evaluate(gameData, divided.total(),
                    AmountContext.forStackEntry(entry, source));
            List<UUID> validTargets = validTargets(gameData, entry, source, divided, total);
            if (validTargets.isEmpty() && divided.allowsNoTargets()) {
                announce(gameData, entry, Map.of());
                continue;
            }
            if (validTargets.isEmpty()) {
                gameData.stack.remove(entry);
                gameLogService.append(gameData, GameLog.cardThen(entry.getCard(),
                        "'s triggered ability has no legal targets and is removed from the stack."));
                log.info("Game {} - {} divided-damage trigger removed (no legal targets)",
                        gameData.id, entry.getCard().getName());
                continue;
            }
            List<UUID> validPlayers = validTargets.stream().filter(gameData.playerIds::contains).toList();
            List<UUID> validPermanents = validTargets.stream()
                    .filter(id -> !gameData.playerIds.contains(id))
                    .toList();
            int maxTargets = divided.maxTargets() > 0 ? Math.min(divided.maxTargets(), total) : total;
            maxTargets = Math.min(maxTargets, validTargets.size());
            playerInputService.beginMultiPermanentOrPlayerChoice(gameData, divided.choosingPlayerId(),
                    validPermanents, validPlayers, maxTargets,
                    new MultiPermanentChoiceContext.StackedDividedDamageTargets(
                            entry.getTargetableId(), entry.getCard(), divided.choosingPlayerId(), total,
                            divided.prevention(), divided.counterType(), divided.allowsNoTargets()),
                    entry.getCard().getName() + "'s ability — Choose up to " + maxTargets
                            + " targets to divide " + total + " " + divided.amountName() + " among.");
            log.info("Game {} - {} divided-damage trigger awaiting targets", gameData.id, entry.getCard().getName());
            return true;
        }
        return false;
    }

    /**
     * Records the chosen targets; no target divides nothing, a single target takes all the damage, while several
     * targets go on to the per-target division.
     */
    public void handleTargetsChosen(GameData gameData, List<UUID> targetIds,
                                    MultiPermanentChoiceContext.StackedDividedDamageTargets ctx) {
        if (targetIds.size() > ctx.total()) {
            throw new IllegalStateException("Each target must receive at least 1 of the divided amount");
        }
        StackEntry entry = findEntry(gameData, ctx.stackEntryId());
        if (entry == null) {
            inputCompletionService.finish(gameData);
            return;
        }
        if (targetIds.isEmpty()) {
            if (!ctx.allowsNoTargets()) {
                throw new IllegalStateException("At least one target must be selected");
            }
            announce(gameData, entry, Map.of());
            inputCompletionService.finish(gameData);
            return;
        }
        if (targetIds.size() == 1) {
            announce(gameData, entry, Map.of(targetIds.getFirst(), ctx.total()));
            inputCompletionService.finish(gameData);
            return;
        }
        playerInputService.beginCounterDistributionAssignmentChoice(gameData, ctx.controllerId(),
                new ChoiceContext.CounterDistributionAssignment(
                        ctx.sourceCard(), ctx.controllerId(), entry.getEffectsToResolve(),
                        entry.getSourcePermanentId(), ctx.counterType(), targetIds, Map.of(), ctx.total(), 0,
                        false, null, ctx.stackEntryId()));
    }

    /** Records the finished division on the stack entry it was announced for. */
    public void announceDivision(GameData gameData, UUID stackEntryId, Map<UUID, Integer> assignments) {
        StackEntry entry = findEntry(gameData, stackEntryId);
        if (entry != null) {
            announce(gameData, entry, assignments);
        }
    }

    private void announce(GameData gameData, StackEntry entry, Map<UUID, Integer> assignments) {
        entry.announceDamageAssignments(assignments);
        GameText.Builder divided = GameText.builder();
        String separator = "";
        for (Map.Entry<UUID, Integer> assignment : assignments.entrySet()) {
            divided.text(separator + assignment.getValue() + " to ").append(targetName(gameData, assignment.getKey()));
            separator = ", ";
        }
        GameText division = divided.build();
        gameLogService.append(gameData, assignments.isEmpty()
                ? GameLog.cardThen(entry.getCard(), "'s ability chooses no targets.")
                : GameLog.builder().card(entry.getCard()).text("'s ability divides its amount: ").text(division)
                        .text(".").build());
        log.info("Game {} - {} divided-damage trigger announced {}", gameData.id, entry.getCard().getName(), division);
        targetTriggers.checkBecomesTargetOfAbilityTriggers(gameData, entry);
        ActionEvents.crimeCommitted(gameData, entry);
        targetTriggers.checkTargetChoiceTriggers(gameData, entry);
    }

    private List<UUID> validTargets(GameData gameData, StackEntry entry, Permanent source, Division divided,
                                    int total) {
        return total <= 0 ? List.of() : triggerTargetCollector.collect(
                gameData, List.of(divided.targetingEquivalent()), null, divided.choosingPlayerId(), entry.getCard(),
                TriggerTargetCollector.Options.ATTACK, source).validTargets();
    }

    private static Division unannouncedDivision(StackEntry entry) {
        if (entry.getEntryType() != StackEntryType.TRIGGERED_ABILITY || entry.isDivisionAnnounced()
                || !entry.getDamageAssignments().isEmpty()) {
            return null;
        }
        return firstDivision(entry, entry.getEffectsToResolve());
    }

    private static Division firstDivision(StackEntry entry, List<CardEffect> effects) {
        for (CardEffect effect : effects) {
            Division division = divisionOf(entry, effect);
            if (division != null) {
                return division;
            }
        }
        return null;
    }

    /**
     * The division {@code effect} announces as its ability is put on the stack, looking through the wrappers whose
     * choice or condition is made as it resolves: a "you may" ({@link MayEffect}, either half), a "you may [cost]. If
     * you do" ({@link UnlessPaysEffect}, either branch), an "if" ({@link ConditionalEffect}) and the steps of a
     * {@link SequenceEffect}. The targets and division are chosen first all the same (CR 601.2d via CR 603.3d).
     */
    private static Division divisionOf(StackEntry entry, CardEffect effect) {
        return switch (effect) {
            case MayEffect may -> firstDivision(entry, presentOf(may.wrapped(), may.elseEffect()));
            case UnlessPaysEffect unless -> firstDivision(entry, presentOf(unless.ifPaid(), unless.ifNotPaid()));
            case ConditionalEffect conditional -> divisionOf(entry, conditional.wrapped());
            case SequenceEffect sequence -> firstDivision(entry, sequence.steps());
            case DistributeCountersAmongCreaturesOnDeathEffect counters -> new Division(counters.total(), 0,
                    DistributeCountersAmongTargetsEffect.chosenAmongTargetCreatures(
                            counters.counterType(), counters.total(),
                            counters.controlledCreaturesOnly()
                                    ? new PermanentControlledBySourceControllerPredicate() : null),
                    false, counters.counterType(),
                    DistributeCountersAmongCreaturesOnDeathEffectHandler.distributingPlayerId(counters, entry),
                    true);
            case DealDividedDamageEffect divided when divided.mode() == DivisionMode.CHOSEN
                    && divided.etbAssignments() && divided.targetRestriction() == null ->
                    new Division(divided.totalDamage(), divided.maxTargets(),
                            DealDividedDamageEffect.chosenAmongAnyTargets(divided.totalDamage()), false, null,
                            entry.getControllerId(), divided.allowsZeroTargetsWithPositiveTotal());
            case DistributeCountersAmongTargetsEffect counters when counters.mode() == DivisionMode.CHOSEN
                    && counters.etbAssignments() && counters.targetRestriction() == null ->
                    new Division(counters.total(), 0,
                            DistributeCountersAmongTargetsEffect.chosenAmongTargetCreatures(
                                    counters.counterType(), counters.total()), false, counters.counterType(),
                            entry.getControllerId(), false);
            case PreventDividedDamageEffect prevention when prevention.etbAssignments() ->
                    new Division(prevention.amount(), 0,
                            new PreventDividedDamageEffect(prevention.amount()), true, null,
                            entry.getControllerId(), true);
            default -> null;
        };
    }

    private static List<CardEffect> presentOf(CardEffect first, CardEffect second) {
        return Stream.of(first, second).filter(Objects::nonNull).toList();
    }

    /**
     * The divided part of a stacked trigger awaiting its announcement.
     *
     * @param total               the amount to divide
     * @param maxTargets          the most targets it may be divided among, {@code 0} for any number
     * @param targetingEquivalent the cast-time form of the effect, whose declared any-target spec
     *                            selects the legal targets
     * @param prevention          whether the amount is damage prevention rather than damage
     * @param counterType         the counters distributed, {@code null} for damage or prevention
     * @param choosingPlayerId    the player who chooses the targets and the division, and relative to
     *                            whom "you control" is judged: the ability's controller, or the dying
     *                            creature's controller for Grand Ossuary
     * @param allowsNoTargets     whether "any number of targets" may be no target at all, which divides nothing
     *                            (CR 115.6; Kuldotha Flamefiend, Orca, Siege Demon, Jugan, Quirion Beastcaller,
     *                            Grand Ossuary, Angel of Salvation), as opposed to "one, two, or three targets"
     */
    private record Division(DynamicAmount total, int maxTargets, CardEffect targetingEquivalent,
                            boolean prevention, CounterType counterType, UUID choosingPlayerId,
                            boolean allowsNoTargets) {

        String amountName() {
            if (counterType != null) {
                return counterType.name().toLowerCase().replace('_', ' ') + " counters";
            }
            return prevention ? "damage prevention" : "damage";
        }
    }

    private Permanent sourceOf(GameData gameData, StackEntry entry) {
        Permanent source = entry.getSourcePermanentId() == null
                ? null : gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
        return source != null ? source : entry.getSourcePermanentSnapshot();
    }

    private GameText targetName(GameData gameData, UUID targetId) {
        Permanent permanent = gameQueryService.findPermanentById(gameData, targetId);
        return permanent != null ? GameText.of(FaceDownVisibility.ref(gameData, permanent))
                : GameText.plain(gameData.playerIdToName.get(targetId));
    }

    private static StackEntry findEntry(GameData gameData, UUID stackEntryId) {
        return gameData.stack.stream()
                .filter(entry -> entry.isIdentifiedBy(stackEntryId))
                .findFirst()
                .orElse(null);
    }
}
