package com.github.laxika.magicalvibes.service.battlefield;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.DepartureBatch;
import com.github.laxika.magicalvibes.model.DepartureCause;
import com.github.laxika.magicalvibes.model.DepartureIntent;
import com.github.laxika.magicalvibes.model.DepartureResult;
import com.github.laxika.magicalvibes.model.DepartureSnapshot;
import com.github.laxika.magicalvibes.model.Destination;
import com.github.laxika.magicalvibes.model.replacement.HeldMove;
import com.github.laxika.magicalvibes.model.replacement.MoveOutcome;
import com.github.laxika.magicalvibes.model.DepartureStage;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.rules.DepartedAttachments;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.GrantedTriggeredAbilitySupport;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import com.github.laxika.magicalvibes.service.trigger.DyingCreatureAttachmentSnapshot;
import com.github.laxika.magicalvibes.service.trigger.pipeline.ActionEvents;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Moves one {@link DepartureBatch} of permanents off the battlefield as a single event (CR 603.10a), answering
 * every question about how each of them leaves while all of them are still on the battlefield.
 *
 * <p>{@link #depart} runs four stages:
 * <ol>
 *   <li><b>Gather</b> ({@link DepartureStage#GATHER}): for destroyed permanents, indestructible (CR 702.12b) and
 *       the destruction replacements of CR 614.8 (regeneration, shield counters, Umbra armor, ...). A permanent
 *       with several asks its controller in APNAP order (CR 101.4). The permanents they save stay; the
 *       replacements themselves are applied only when the batch is performed, so nothing changes while any
 *       question of the batch is open.</li>
 *   <li><b>Choose</b> ({@link DepartureStage#CHOOSE}): for every permanent still leaving, its controller picks one
 *       of its competing death replacements (CR 616.1), or answers its lone "may" replacement, in APNAP order.</li>
 *   <li><b>Perform</b> ({@link DepartureStage#PERFORM}): the destruction replacements are applied, last-known
 *       information of every departing permanent is taken, then they all leave together, each with its chosen
 *       replacement. Two or more departing permanents are one leave-the-battlefield batch, so a "whenever one or
 *       more ... leave" watcher that leaves with them still sees the others leave.</li>
 *   <li><b>Report</b> ({@link DepartureStage#REPORT}): a {@link DepartureResult} per intent.</li>
 * </ol>
 *
 * <p>While a question is open, {@link #depart} returns {@link Outcome.Pending}: nothing has left, and the batch
 * waits in {@link GameData#pendingDepartureBatch} with the asked permanents in
 * {@link DepartureBatch#awaitingAnswerIds()}. The answer handlers record each answer on that batch
 * ({@link #recordDestructionAnswer}, {@link #recordOutcome}); once
 * none is outstanding, the caller passes the pending batch to {@link #depart} again and it resumes at its stage.
 * Because the batch is data in {@code GameData} and names its permanents by id, a simulation copy taken while a
 * question is open resumes on its own battlefield.
 */
@Service
public class DepartureService {

    /** What {@link #depart} did with a batch. */
    public sealed interface Outcome {

        /**
         * A question is open. Nothing in the batch has left the battlefield; the batch waits in
         * {@link GameData#pendingDepartureBatch} until it is answered.
         */
        record Pending() implements Outcome {}

        /**
         * The batch was performed.
         *
         * @param results     one result per intent, in the batch's intent order
         * @param survivorIds permanents a destruction replacement (indestructible, regeneration, ...) kept on
         *                    the battlefield
         */
        record Done(List<DepartureResult> results, Set<UUID> survivorIds) implements Outcome {
            public Done {
                results = List.copyOf(results);
                survivorIds = Set.copyOf(survivorIds);
            }
        }
    }

    /** Called for each permanent of a batch as it is performed, right after it left or failed to leave. */
    @FunctionalInterface
    public interface AfterEach {
        /**
         * @param permanent the permanent as it was on the battlefield
         * @param snapshot  its last-known information, or {@code null} when the event couldn't touch it
         * @param leftFor   the zone it left for, which a replacement effect may have changed, or {@code null} if it
         *                  stayed on the battlefield
         */
        void departed(DepartureIntent intent, Permanent permanent, DepartureSnapshot snapshot, Zone leftFor);
    }

    /**
     * What a caller runs while its batch is performed. Hooks are not part of the batch: a caller stopped for a
     * question passes them again when it is run again.
     *
     * @param beforePerform runs once every question is answered, before anything leaves or is saved
     * @param afterEach     runs for each permanent that didn't survive, in intent order, inside the event
     */
    public record Hooks(Runnable beforePerform, AfterEach afterEach) {
        public static final Hooks NONE = new Hooks(() -> { }, (intent, permanent, snapshot, leftFor) -> { });

        public static Hooks afterEach(AfterEach afterEach) {
            return new Hooks(NONE.beforePerform(), afterEach);
        }
    }

    private record Departing(DepartureIntent intent, Permanent permanent, UUID controllerId) {}

    private final GameQueryService gameQueryService;
    private final PermanentRemovalService permanentRemovalService;
    private final GraveyardService graveyardService;
    private final GrantedTriggeredAbilitySupport grantedTriggeredAbilitySupport;
    private final GameLogService gameLogService;

    public DepartureService(@Lazy GameQueryService gameQueryService,
                            @Lazy PermanentRemovalService permanentRemovalService,
                            @Lazy GraveyardService graveyardService,
                            @Lazy GrantedTriggeredAbilitySupport grantedTriggeredAbilitySupport,
                            GameLogService gameLogService) {
        this.gameQueryService = gameQueryService;
        this.permanentRemovalService = permanentRemovalService;
        this.graveyardService = graveyardService;
        this.grantedTriggeredAbilitySupport = grantedTriggeredAbilitySupport;
        this.gameLogService = gameLogService;
    }

    /**
     * Runs {@code batch} from its stage: a new batch from {@link DepartureBatch#of}, or the pending batch once
     * its questions are answered. Returns {@link Outcome.Pending} while a question is open (the batch is then
     * the pending batch), and {@link Outcome.Done} once every permanent in it has left or stayed.
     *
     * <p>A batch without a state-based intent comes from a resolving effect or a choice completion, which can't
     * wait in the middle. It asks its questions only while that caller can be stopped and run again
     * ({@link GameData#deathReplacementsCanRerunEffect}): it then stays pending, the window is closed,
     * {@link GameData#rerunCurrentEffectAfterInteraction} is set and {@link DeathReplacementChoicePending} is
     * thrown, so the caller is parked and resolved (or completed) again once every answer is in. The rerun builds
     * the same batch, and this method continues the answered pending batch in its place. When the caller can't be
     * stopped, the batch is performed at once and what needs an answer is held: a permanent that leaves is in no zone
     * ({@link GameData#heldMoves}) and one that several effects would keep from being destroyed stays
     * ({@link GameData#heldDestructions}), until the players have been asked, before anything else happens
     * ({@code HeldMoveService}). Such a batch therefore never returns {@link Outcome.Pending}; see {@link #departNow}.
     */
    public Outcome depart(GameData gameData, DepartureBatch batch) {
        return depart(gameData, batch, Hooks.NONE);
    }

    /** {@link #depart(GameData, DepartureBatch)}, running {@code hooks} while the batch is performed. */
    public Outcome depart(GameData gameData, DepartureBatch batch, Hooks hooks) {
        boolean stateBased = batch.isStateBased();
        boolean owned = stateBased || batch.isOwnedByResolutionStep();
        if (!batch.canAskQuestions()) {
            batch = batch.withStage(DepartureStage.PERFORM);
        } else if (!owned) {
            DepartureBatch answered = answeredRerunBatch(gameData, batch);
            if (answered != null) {
                batch = answered;
                owned = true;
            }
        }
        if (batch.isAwaitingAnswer()) {
            gameData.pendingDepartureBatch = batch;
            return new Outcome.Pending();
        }
        boolean canAsk = owned
                || gameData.deathReplacementsCanRerunEffect && (owned || gameData.pendingDepartureBatch == null);
        if (batch.stage() == DepartureStage.GATHER) {
            batch = gather(gameData, batch, canAsk);
            if (batch.isAwaitingAnswer()) {
                return paused(gameData, batch);
            }
        }
        if (batch.stage() == DepartureStage.CHOOSE) {
            batch = choose(gameData, batch, canAsk);
            if (batch.isAwaitingAnswer()) {
                return paused(gameData, batch);
            }
        }
        if (owned) {
            gameData.pendingDepartureBatch = null;
        }
        Map<UUID, List<UUID>> cardIds = new HashMap<>();
        batch = perform(gameData, batch, cardIds, hooks);
        return new Outcome.Done(report(gameData, batch, cardIds), batch.survivorIds());
    }

    /**
     * {@link #depart(GameData, DepartureBatch, Hooks)} for a batch without a state-based intent, which is either
     * performed at once or stops its caller with {@link DeathReplacementChoicePending}.
     */
    public Outcome.Done departNow(GameData gameData, DepartureBatch batch, Hooks hooks) {
        if (depart(gameData, batch, hooks) instanceof Outcome.Done done) {
            return done;
        }
        throw new IllegalStateException("A state-based departure batch can't be performed at once");
    }

    /**
     * Drops an answered pending batch that no rerun took over, once the window its caller was stopped in has
     * closed without stopping it again (the effect fizzled, or chose differently), so it doesn't hold up later
     * state-based checks. A batch owned by a resolution step is never dropped here and never taken over by a rerun;
     * see {@link #discardOrphanedStepBatch}.
     */
    public static void discardAnsweredRerunBatch(GameData gameData) {
        DepartureBatch pending = gameData.pendingDepartureBatch;
        if (pending != null && !pending.isAwaitingAnswer() && !pending.isStateBased()
                && !pending.isOwnedByResolutionStep()) {
            gameData.pendingDepartureBatch = null;
        }
    }

    /**
     * Drops an answered batch owned by a resolution step whose stack entry will never resume it: the entry is neither
     * the parked resolution nor on the stack any more (it was removed while parked, or the resolution was abandoned).
     * Otherwise the batch would stay pending and hold up every later state-based check. A batch with a question still
     * open is kept until that question is answered.
     */
    public static void discardOrphanedStepBatch(GameData gameData) {
        DepartureBatch pending = gameData.pendingDepartureBatch;
        if (pending == null || !pending.isOwnedByResolutionStep() || pending.isAwaitingAnswer()) {
            return;
        }
        UUID ownerId = pending.ownerStackEntryId();
        StackEntry parked = gameData.pendingEffectResolutionEntry;
        if (parked != null && parked.isIdentifiedBy(ownerId)) {
            return;
        }
        if (gameData.stack.stream().anyMatch(entry -> entry.isIdentifiedBy(ownerId))) {
            return;
        }
        gameData.pendingDepartureBatch = null;
    }

    /**
     * Asks, before a cost is paid, every CR 616.1 question the sacrifices of {@code batch} need (CR 601.2h: the
     * player pays the costs in any order, so the payment can stop here). Nothing has left when this returns. When a
     * question is opened, the batch waits in {@link GameData#pendingDepartureBatch} and the caller must stop before
     * paying anything else and store a {@link GameData.DeathReplacementChoiceReplay}; once every answer is in, the replay takes
     * the answers with {@link #takeAnswersForPayment} and pays again, and the sacrifices consume them. A permanent
     * whose answer is already waiting for that payment is not asked again.
     *
     * @return {@code true} when a question is open
     */
    public boolean askBeforePayment(GameData gameData, DepartureBatch batch) {
        if (gameData.pendingDepartureBatch != null || gameData.pendingDeathReplacementChoiceReplay != null) {
            return false;
        }
        List<DepartureIntent> unanswered = batch.intents().stream()
                .filter(intent -> !gameData.chosenDeathReplacementsForRerun.containsKey(intent.permanentId()))
                .toList();
        if (unanswered.isEmpty()) {
            return false;
        }
        return choose(gameData, DepartureBatch.of(unanswered).withStage(DepartureStage.CHOOSE), true)
                .isAwaitingAnswer();
    }

    /**
     * Asks, before an event that can't be stopped and run again performs {@code batch} as part of a replacement it
     * applies (CR 616.1f: "destroy it instead" of damage), every question the batch needs: its destruction
     * replacements, then its CR 616.1 death replacements. Nothing has changed when this returns. When a question is
     * opened, the batch waits in {@link GameData#pendingDepartureBatch} and the caller must pause its event; once
     * {@link #continueAskingBeforeEvent} reports every answer in, the caller performs the same batch through
     * {@link #departNow}, which continues the answered batch in its place. An earlier event's answered batch that is
     * still waiting to be performed (all combat damage is dealt at once, CR 510.2) is set aside in
     * {@link GameData#answeredEventDepartureBatches} so this one can ask; nothing is asked while a question is open or
     * a replay window's answers are waiting.
     *
     * @return {@code true} when a question is open
     */
    public boolean askBeforeEvent(GameData gameData, DepartureBatch batch) {
        DepartureBatch earlier = gameData.pendingDepartureBatch;
        if (earlier != null && gameData.pendingDeathReplacementChoiceReplay == null && !earlier.isAwaitingAnswer()
                && !earlier.isStateBased() && !earlier.isOwnedByResolutionStep()
                && !earlier.intents().equals(batch.intents())) {
            gameData.answeredEventDepartureBatches.add(earlier);
            gameData.pendingDepartureBatch = null;
        }
        if (gameData.pendingDepartureBatch != null || gameData.pendingDeathReplacementChoiceReplay != null
                || batch.intents().stream().anyMatch(intent ->
                gameData.chosenDeathReplacementsForRerun.containsKey(intent.permanentId()))) {
            return false;
        }
        return askAhead(gameData, batch);
    }

    /**
     * Drops the answered batch {@link #askBeforeEvent} asked for {@code intent} alone when the event it was asked for
     * didn't perform it (the replacement no longer applied), so it doesn't hold up later state-based checks.
     */
    public static void discardAnsweredEventBatch(GameData gameData, DepartureIntent intent) {
        gameData.answeredEventDepartureBatches.removeIf(batch -> batch.intents().equals(List.of(intent)));
        DepartureBatch pending = gameData.pendingDepartureBatch;
        if (pending != null && !pending.isAwaitingAnswer() && !pending.isStateBased()
                && !pending.isOwnedByResolutionStep() && pending.intents().equals(List.of(intent))) {
            gameData.pendingDepartureBatch = null;
        }
    }

    /**
     * Goes on asking the batch {@link #askBeforeEvent} opened once its open questions are answered (a destruction
     * replacement answered in the gather stage can leave a death replacement to choose).
     *
     * @return {@code true} while a question of the batch is open; {@code false} once the answered batch is ready to
     *         be performed, or when no batch is pending
     */
    public boolean continueAskingBeforeEvent(GameData gameData) {
        DepartureBatch pending = gameData.pendingDepartureBatch;
        if (pending == null) {
            return false;
        }
        return pending.isAwaitingAnswer() || askAhead(gameData, pending);
    }

    /**
     * Asks, one at a time and in APNAP order, about the destructions held because several effects would replace each and
     * nobody could be asked as it happened ({@link GameData#heldDestructions}), and applies what was chosen. One whose
     * replacements have since been used up destroys the permanent after all.
     *
     * @return {@code true} while a question is open
     */
    public boolean continueHeldDestructions(GameData gameData) {
        while (!gameData.heldDestructions.isEmpty()) {
            List<Departing> waiting = inApnapOrder(gameData, locate(gameData,
                    DepartureBatch.of(gameData.heldDestructions), intent -> true));
            if (waiting.isEmpty()) {
                gameData.heldDestructions.clear();
                return false;
            }
            DepartureIntent held = waiting.getFirst().intent();
            DepartureBatch batch = DepartureBatch.of(List.of(held));
            boolean asked = gameData.pendingDepartureBatch != null
                    && gameData.pendingDepartureBatch.intents().equals(batch.intents());
            if (asked ? continueAskingBeforeEvent(gameData) : askBeforeEvent(gameData, batch)) {
                return true;
            }
            gameData.heldDestructions.remove(held);
            departNow(gameData, batch, stepHooks(gameData, batch));
            if (gameData.heldDestructions.contains(held)) {
                throw new IllegalStateException("Another departure is pending, so nobody can be asked about " + held);
            }
        }
        return false;
    }

    private boolean askAhead(GameData gameData, DepartureBatch batch) {
        if (batch.stage() == DepartureStage.GATHER) {
            batch = gather(gameData, batch, true);
            if (batch.isAwaitingAnswer()) {
                return true;
            }
        }
        if (batch.stage() == DepartureStage.CHOOSE) {
            batch = choose(gameData, batch, true);
            if (batch.isAwaitingAnswer()) {
                return true;
            }
        }
        if (gameData.pendingDepartureBatch != null) {
            gameData.pendingDepartureBatch = batch;
        }
        return false;
    }

    /**
     * Moves the answers of the answered batch {@link #askBeforePayment} asked into
     * {@link GameData#chosenDeathReplacementsForRerun}, for the payment that is made again to consume, and drops the
     * batch.
     *
     * @return the permanents that were answered for
     */
    public static Set<UUID> takeAnswersForPayment(GameData gameData) {
        DepartureBatch pending = gameData.pendingDepartureBatch;
        if (pending == null || pending.isAwaitingAnswer() || pending.isStateBased()
                || pending.isOwnedByResolutionStep()) {
            return Set.of();
        }
        gameData.pendingDepartureBatch = null;
        gameData.chosenDeathReplacementsForRerun.putAll(pending.outcomes());
        return Set.copyOf(pending.outcomes().keySet());
    }

    /**
     * Departs {@code batch} as {@code step}, the effect of {@code entry} being resolved, and records its results on
     * the entry's resolution scratchpad ({@link StackEntry#recordDepartures}) for the next steps to read.
     *
     * <p>While {@code step} is the resolution step itself ({@link GameData#stepDepartureEffect}: not an effect
     * another handler dispatches, and only the step's first departure), no other batch is pending and the step isn't
     * already waiting on another prompt, a CR 616.1
     * question ends the step: the batch is owned by {@code entry} and left pending, nothing has moved, and
     * {@link Outcome.Pending} is returned. The handler must then return at once; it is not run again.
     * {@code EffectResolutionService} parks the resolution at the next step, and once every answer is in
     * {@link #finishStepDeparture} performs the batch, records its results and lets the resolution go on. Otherwise
     * the batch is departed through {@link #departNow} (asked and run again inside a marked handler's window, or
     * performed at once).
     *
     * <p>Whatever must happen as each permanent leaves is done here, the same way whether the batch was paused or
     * not, since the handler isn't there when it resumes: a sacrificed permanent is logged and fires its "whenever
     * you sacrifice" triggers, and a destroyed one is logged. An Aura left attached to nothing stays on the
     * battlefield until the next state-based check puts it into its owner's graveyard (CR 704.5m), so a later step of
     * the same resolution can still attach it elsewhere ("sacrifice it and attach this Aura to a creature you
     * control"). Anything else a later step needs it reads from the recorded {@link DepartureResult}s.
     */
    public Outcome departAsStep(GameData gameData, StackEntry entry, CardEffect step, DepartureBatch batch) {
        // A step already waiting on another prompt (a damage replacement it dealt, say) is parked for that prompt,
        // so its departure can't end it as well.
        boolean endsStep = step != null && gameData.stepDepartureEffect == step
                && gameData.pendingDepartureBatch == null && gameData.heldDestructions.isEmpty()
                && !gameData.interaction.isAwaitingInput();
        gameData.stepDepartureEffect = null;
        if (!endsStep) {
            Outcome.Done done = departNow(gameData, batch, stepHooks(gameData, batch));
            finishStep(entry, done);
            return done;
        }
        Outcome outcome = depart(gameData, batch.ownedBy(entry.getTargetableId()), stepHooks(gameData, batch));
        if (outcome instanceof Outcome.Done done) {
            finishStep(entry, done);
        }
        return outcome;
    }

    /** Whether the pending departure batch belongs to a step of {@code entry} (see {@link #departAsStep}). */
    public static boolean awaitsStepDeparture(GameData gameData, StackEntry entry) {
        DepartureBatch pending = gameData.pendingDepartureBatch;
        return pending != null && pending.isOwnedByResolutionStep()
                && entry.isIdentifiedBy(pending.ownerStackEntryId());
    }

    /**
     * Resumes the departure a step of {@code entry} ended on (see {@link #departAsStep}) before its resolution goes
     * on with the next step: performs the batch from its stage and records its results on {@code entry}. Returns
     * {@code false} while a question of the batch is still open, so the resolution stays parked.
     */
    public boolean finishStepDeparture(GameData gameData, StackEntry entry) {
        if (!awaitsStepDeparture(gameData, entry)) {
            return true;
        }
        DepartureBatch pending = gameData.pendingDepartureBatch;
        if (depart(gameData, pending, stepHooks(gameData, pending)) instanceof Outcome.Done done) {
            finishStep(entry, done);
            return true;
        }
        return false;
    }

    /**
     * The hooks of a step departure: they log indestructible survivors, sacrifices and destructions and record each
     * sacrifice for "whenever you sacrifice" triggers. They are built again each time the batch is departed or
     * resumed and never stored on the batch, which is plain data.
     */
    private Hooks stepHooks(GameData gameData, DepartureBatch batch) {
        return new Hooks(() -> {
            for (Departing departing : locate(gameData, batch, intent -> intent.cause() == DepartureCause.DESTROY)) {
                if (gameQueryService.hasKeyword(gameData, departing.permanent(), Keyword.INDESTRUCTIBLE)) {
                    gameLogService.append(gameData, GameLog.isIndestructible(departing.permanent().getCard()));
                }
            }
        }, (intent, permanent, snapshot, leftFor) -> {
            if (leftFor == null) {
                return;
            }
            if (intent.cause() == DepartureCause.SACRIFICE) {
                ActionEvents.sacrificed(gameData, snapshot.controllerId(), permanent.getCard());
                gameLogService.append(gameData, GameLog.playerSacrifices(
                        gameData.playerIdToName.get(snapshot.controllerId()), permanent.getCard()));
            } else if (intent.cause() == DepartureCause.DESTROY) {
                gameLogService.append(gameData, GameLog.isDestroyed(permanent.getCard()));
            }
        });
    }

    private static void finishStep(StackEntry entry, Outcome.Done done) {
        entry.recordDepartures(done.results());
    }

    /**
     * The answered pending batch a rerun of the caller that asked it continues, or the answered batch an earlier event
     * set aside with the same intents, or {@code null}. A stale pending one with other intents is dropped.
     */
    private static DepartureBatch answeredRerunBatch(GameData gameData, DepartureBatch batch) {
        for (DepartureBatch setAside : gameData.answeredEventDepartureBatches) {
            if (setAside.intents().equals(batch.intents())) {
                gameData.answeredEventDepartureBatches.remove(setAside);
                return setAside;
            }
        }
        DepartureBatch pending = gameData.pendingDepartureBatch;
        if (pending == null || pending.isAwaitingAnswer() || pending.isStateBased()
                || pending.isOwnedByResolutionStep()) {
            return null;
        }
        if (pending.intents().equals(batch.intents())) {
            return pending;
        }
        gameData.pendingDepartureBatch = null;
        return null;
    }

    private static Outcome paused(GameData gameData, DepartureBatch batch) {
        if (batch.isStateBased() || batch.isOwnedByResolutionStep()) {
            return new Outcome.Pending();
        }
        gameData.deathReplacementsCanRerunEffect = false;
        gameData.rerunCurrentEffectAfterInteraction = true;
        throw new DeathReplacementChoicePending();
    }

    /**
     * Records the destruction replacement {@code permanentId}'s controller chose for the pending batch.
     * Returns {@code false} when the pending batch did not ask about it.
     */
    public boolean recordDestructionAnswer(GameData gameData, UUID permanentId, String option) {
        DepartureBatch pending = gameData.pendingDepartureBatch;
        if (pending == null || !pending.awaitingAnswerIds().contains(permanentId)) {
            return false;
        }
        gameData.pendingDepartureBatch = pending.withDestructionAnswer(permanentId, option);
        answeredForRerun(gameData, pending);
        return true;
    }

    /**
     * Records {@code chosen}, what {@code permanentId}'s controller chose to become of it, for the pending batch.
     * Returns {@code false} when the pending batch did not ask about it.
     */
    public boolean recordOutcome(GameData gameData, UUID permanentId, MoveOutcome chosen) {
        DepartureBatch pending = gameData.pendingDepartureBatch;
        if (pending == null || !pending.awaitingAnswerIds().contains(permanentId)) {
            return false;
        }
        Permanent permanent = findOnBattlefield(gameData, permanentId);
        if (permanent != null) {
            gameLogService.append(gameData, PermanentRemovalService.choiceLogLine(permanent.getCard(), chosen));
        }
        gameData.pendingDepartureBatch = pending.withOutcome(permanentId, chosen);
        answeredForRerun(gameData, pending);
        return true;
    }

    /**
     * The resolving effect a batch without a state-based intent stopped was parked to resolve again; it must not
     * rerun twice. A stopped choice completion is completed again instead and leaves the parked effect alone, and so
     * does the answer for a held destruction.
     */
    private static void answeredForRerun(GameData gameData, DepartureBatch batch) {
        if (!batch.isStateBased() && !batch.isOwnedByResolutionStep() && gameData.heldDestructions.isEmpty()
                && gameData.pendingDeathReplacementChoiceReplay == null) {
            gameData.rerunCurrentEffectAfterInteraction = false;
        }
    }

    /**
     * Gathering changes nothing until its questions are asked, which happens once the query scope closes: each
     * permanent's destruction replacement lookups scan the whole board, so unscoped they cost one board fingerprint
     * and static-bonus assembly per permanent looked at.
     */
    private DepartureBatch gather(GameData gameData, DepartureBatch batch, boolean canAsk) {
        Map<Departing, Map<String, GameText>> questions = new LinkedHashMap<>();
        DepartureBatch gathered = gameQueryService.withQueryScope(gameData,
                () -> gatherInScope(gameData, batch, canAsk, questions));
        if (!questions.isEmpty()) {
            gameData.pendingDepartureBatch = gathered;
            questions.forEach((departing, options) ->
                    graveyardService.askDepartureDestructionReplacement(gameData, departing.permanent(), options));
        }
        return gathered;
    }

    private DepartureBatch gatherInScope(GameData gameData, DepartureBatch batch, boolean canAsk,
                                         Map<Departing, Map<String, GameText>> questions) {
        DepartureBatch gathering = batch;
        List<Departing> destroyed = locate(gameData, gathering, intent -> intent.cause().isDestruction())
                .stream().filter(departing -> !isUnaffected(gameData, departing)).toList();
        if (canAsk) {
            for (Departing departing : inApnapOrder(gameData, destroyed)) {
                if (gathering.destructionAnswers().containsKey(departing.intent().permanentId())
                        || isIndestructible(gameData, departing)) {
                    continue;
                }
                Map<String, GameText> options = destructionReplacementOptions(gameData, departing);
                if (options.size() > 1) {
                    questions.put(departing, options);
                    batch = batch.awaitingAnswer(departing.intent().permanentId());
                }
            }
        }
        if (!questions.isEmpty()) {
            return batch;
        }
        // Nothing is applied yet: a permanent a replacement will keep survives, and the replacements are applied
        // when the batch is performed, so a caller stopped for a later question has still changed nothing.
        for (Departing departing : destroyed) {
            if (isIndestructible(gameData, departing)
                    || batch.destructionAnswers().containsKey(departing.intent().permanentId())
                    || !destructionReplacementOptions(gameData, departing).isEmpty()) {
                batch = batch.survivor(departing.intent().permanentId());
            }
        }
        return batch.withStage(DepartureStage.CHOOSE);
    }

    /** CR 122.1c: shield counters replace only destruction by an effect, not by a state-based action. */
    private Map<String, GameText> destructionReplacementOptions(GameData gameData, Departing departing) {
        DepartureIntent intent = departing.intent();
        return graveyardService.destructionReplacementOptions(gameData, departing.permanent(),
                !intent.cantBeRegenerated(), intent.cause() == DepartureCause.DESTROY);
    }

    /** Applies the destruction replacement that keeps {@code departing}; returns whether one still did. */
    private boolean applyDestructionReplacement(GameData gameData, DepartureBatch batch, Departing departing) {
        if (isIndestructible(gameData, departing)) {
            return true;
        }
        DepartureIntent intent = departing.intent();
        String answer = batch.destructionAnswers().get(intent.permanentId());
        if (answer != null) {
            graveyardService.applyDestructionReplacement(gameData, departing.permanent(), answer);
            return true;
        }
        if (destructionReplacementOptions(gameData, departing).size() > 1) {
            // Its caller couldn't be asked. Whichever applies keeps it on the battlefield, so the choice can wait.
            gameData.heldDestructions.add(intent);
            return true;
        }
        return intent.cause() == DepartureCause.DESTROY
                ? graveyardService.tryReplaceDestruction(gameData, departing.permanent(), !intent.cantBeRegenerated())
                : graveyardService.tryRegenerate(gameData, departing.permanent());
    }

    /**
     * Whether the batch can't touch the permanent at all ({@link PermanentRemovalService#canDepart}): nothing is
     * asked about it and it stays.
     */
    private boolean isUnaffected(GameData gameData, Departing departing) {
        return !permanentRemovalService.canDepart(gameData, departing.permanent(), departing.intent());
    }

    private boolean isIndestructible(GameData gameData, Departing departing) {
        return gameQueryService.hasKeyword(gameData, departing.permanent(), Keyword.INDESTRUCTIBLE);
    }

    private DepartureBatch choose(GameData gameData, DepartureBatch batch, boolean canAsk) {
        // A caller that asked its deaths ahead of the batch the older way (askDeathReplacementsBeforeRemoval) has
        // its answers waiting for the rerun; they answer the batch's question too.
        for (DepartureIntent intent : batch.intents()) {
            MoveOutcome earlier = gameData.chosenDeathReplacementsForRerun.remove(intent.permanentId());
            if (earlier != null && !batch.survivorIds().contains(intent.permanentId())) {
                batch = batch.withOutcome(intent.permanentId(), earlier);
            }
        }
        if (!canAsk) {
            return batch.withStage(DepartureStage.PERFORM);
        }
        // Finding the questions changes nothing and scans the whole board per permanent, so it shares one query
        // scope; they are asked once it closes.
        DepartureBatch choosing = batch;
        Map<Permanent, List<MoveOutcome>> questions = new LinkedHashMap<>();
        batch = gameQueryService.withQueryScope(gameData, () -> chooseInScope(gameData, choosing, questions));
        if (questions.isEmpty()) {
            return batch.withStage(DepartureStage.PERFORM);
        }
        gameData.pendingDepartureBatch = batch;
        questions.forEach((permanent, outcomes) ->
                permanentRemovalService.askMoveOutcome(gameData, permanent, outcomes, true));
        return batch;
    }

    private DepartureBatch chooseInScope(GameData gameData, DepartureBatch batch,
                                         Map<Permanent, List<MoveOutcome>> questions) {
        DepartureBatch choosing = batch;
        for (Departing departing : inApnapOrder(gameData, locate(gameData, choosing, intent ->
                intent.toGraveyard() && !choosing.survivorIds().contains(intent.permanentId())
                        && !choosing.outcomes().containsKey(intent.permanentId())))) {
            if (isUnaffected(gameData, departing)) {
                continue;
            }
            List<MoveOutcome> outcomes = permanentRemovalService.moveOutcomes(gameData, departing.permanent(),
                    departing.intent().destination());
            if (outcomes.size() > 1) {
                questions.put(departing.permanent(), outcomes);
                batch = batch.awaitingAnswer(departing.intent().permanentId());
            } else {
                batch = batch.withOutcome(departing.intent().permanentId(), outcomes.getFirst());
            }
        }
        return askLifeLossSacrifices(gameData, batch, questions);
    }

    /**
     * CR 616.1f for a face-up plane's "instead exile it and that creature's controller loses N life" (The Doctor's
     * Tomb): the loss is part of the modified event, so the Lich's Duel Mastery sacrifice that replaces it
     * ({@link PermanentRemovalService#lifeLossSacrifice}) has its own replacements chosen in this choose stage, once
     * what becomes of the dying creature is known. The Mastery is not one of the batch's intents; its answer waits in
     * the batch and is handed to its sacrifice when the batch is performed.
     */
    private DepartureBatch askLifeLossSacrifices(GameData gameData, DepartureBatch batch,
                                                 Map<Permanent, List<MoveOutcome>> questions) {
        Set<UUID> leavingIds = new HashSet<>();
        batch.intents().forEach(intent -> leavingIds.add(intent.permanentId()));
        for (Departing departing : inApnapOrder(gameData, locate(gameData, batch, DepartureIntent::toGraveyard))) {
            MoveOutcome outcome = batch.outcomes().get(departing.intent().permanentId());
            Permanent mastery = outcome == null ? null
                    : permanentRemovalService.lifeLossSacrifice(gameData, departing.controllerId(), outcome);
            if (mastery == null || leavingIds.contains(mastery.getId())
                    || batch.outcomes().containsKey(mastery.getId())
                    || batch.awaitingAnswerIds().contains(mastery.getId())) {
                continue;
            }
            List<MoveOutcome> outcomes =
                    permanentRemovalService.moveOutcomes(gameData, mastery, Destination.graveyard());
            if (outcomes.size() > 1) {
                questions.put(mastery, outcomes);
                batch = batch.awaitingAnswer(mastery.getId());
            }
        }
        return batch;
    }

    private DepartureBatch perform(GameData gameData, DepartureBatch batch, Map<UUID, List<UUID>> cardIds,
                                   Hooks hooks) {
        // Something now changes, so a caller stopped later can't be run again from the start.
        if (batch.canAskQuestions() || !locate(gameData, batch, intent -> true).isEmpty()) {
            gameData.deathReplacementsCanRerunEffect = false;
        }
        // An answer for a permanent that isn't leaving with the batch (a Lich's Duel Mastery a plane's life loss
        // sacrifices) waits for that permanent's own departure, which consumes it.
        Set<UUID> intentIds = new HashSet<>();
        batch.intents().forEach(intent -> intentIds.add(intent.permanentId()));
        batch.outcomes().forEach((permanentId, answer) -> {
            if (!intentIds.contains(permanentId)) {
                gameData.chosenDeathReplacementsForRerun.put(permanentId, answer);
            }
        });
        hooks.beforePerform().run();
        // A creature that regenerates leaves combat in the same event, so who was in combat with a leaving one is read
        // before that.
        Map<UUID, Set<UUID>> combatOpponents = new HashMap<>();
        locate(gameData, batch, intent -> true).forEach(leaving -> combatOpponents.put(leaving.permanent().getId(),
                LastKnownInformation.combatOpponents(gameData, leaving.permanent())));
        DepartureBatch saving = batch;
        for (Departing survivor : locate(gameData, saving,
                intent -> saving.survivorIds().contains(intent.permanentId()))) {
            if (!applyDestructionReplacement(gameData, saving, survivor)) {
                batch = batch.withoutSurvivor(survivor.intent().permanentId());
            }
        }
        DepartureBatch performing = batch;
        List<Departing> departing = locate(gameData, performing,
                intent -> !performing.survivorIds().contains(intent.permanentId()));
        // One the choose stage didn't settle (it goes somewhere else than a graveyard, or its caller couldn't be asked)
        // can have several outcomes left: it is held as it leaves.
        Map<UUID, List<MoveOutcome>> outcomes = new HashMap<>();
        batch.outcomes().forEach((permanentId, outcome) -> outcomes.put(permanentId, List.of(outcome)));
        // Taking the snapshots changes nothing on the battlefield (it fills new last-known copies), so every
        // leaving permanent's layered reads share one query scope.
        List<DepartureSnapshot> snapshots = gameQueryService.withQueryScope(gameData, () -> {
            List<DepartureSnapshot> taken = new ArrayList<>();
            for (Departing leaving : departing) {
                if (!isUnaffected(gameData, leaving)) {
                    outcomes.computeIfAbsent(leaving.intent().permanentId(), id -> permanentRemovalService
                            .moveOutcomes(gameData, leaving.permanent(), leaving.intent().destination()));
                }
            }
            for (Departing leaving : departing) {
                if (isUnaffected(gameData, leaving)) {
                    continue;
                }
                Permanent permanent = leaving.permanent();
                // One an enclosing event is moving too is judged as it was before that event (CR 603.10a).
                DepartureSnapshot enclosing = gameData.leavingTogether.get(permanent.getId());
                taken.add(enclosing != null ? enclosing
                        : snapshot(gameData, leaving, combatOpponents.get(permanent.getId())));
                List<UUID> ids = new ArrayList<>(2);
                if (permanent.getOriginalCard() != null) {
                    ids.add(permanent.getOriginalCard().getId());
                }
                ids.add(permanent.getCard().getId());
                cardIds.put(leaving.intent().permanentId(), ids);
            }
            return taken;
        });
        for (DepartureSnapshot snapshot : snapshots) {
            batch = batch.withSnapshot(snapshot);
        }
        batch = batch.withStage(DepartureStage.PERFORM);

        Map<UUID, DepartureSnapshot> enclosing = Map.copyOf(gameData.leavingTogether);
        gameData.leavingTogether.putAll(batch.snapshots());
        // Leaving together, so "whenever one or more ... leave" watchers that also leave still see the others leave.
        boolean leaveBatch = departing.size() > 1;
        if (leaveBatch) {
            permanentRemovalService.beginPermanentLeaveBatch(gameData);
            // One event, so a player who sacrifices several of them sacrificed "one or more permanents" once.
            gameData.simultaneousSacrificeDepth++;
        }
        permanentRemovalService.holdExileReturns(gameData);
        // What the caller does as each one leaves (a sacrifice, say) triggers together with its leaving (CR 603.3b).
        gameData.rulesEvents.beginBatch();
        try {
            for (Departing leaving : departing) {
                DepartureSnapshot snapshot = batch.snapshots().get(leaving.intent().permanentId());
                Zone leftFor = snapshot == null ? null : permanentRemovalService.depart(gameData,
                        leaving.permanent(), leaving.intent(),
                        outcomes.get(leaving.intent().permanentId()));
                hooks.afterEach().departed(leaving.intent(), leaving.permanent(), snapshot, leftFor);
            }
        } finally {
            // The batch's zone changes are matched against triggers as it ends, while the snapshots above still
            // show what left together, so look-back abilities see it (CR 603.10a).
            gameData.rulesEvents.endBatch();
            if (leaveBatch) {
                permanentRemovalService.endPermanentLeaveBatch(gameData);
                if (--gameData.simultaneousSacrificeDepth == 0) {
                    gameData.sacrificeBoonBatchPlayerIds.clear();
                }
            }
            gameData.leavingTogether.clear();
            gameData.leavingTogether.putAll(enclosing);
            permanentRemovalService.releaseExileReturns(gameData);
        }
        return batch.withStage(DepartureStage.REPORT);
    }

    private DepartureSnapshot snapshot(GameData gameData, Departing departing, Set<UUID> combatOpponentIds) {
        Permanent permanent = departing.permanent();
        Permanent lastKnown = new Permanent(permanent);
        lastKnown.setLastKnownLostPrintedAbilities(gameQueryService.hasLostPrintedAbilities(gameData, permanent));
        lastKnown.setLastKnownBonus(gameQueryService.computeStaticBonus(gameData, permanent));
        LastKnownInformation.recordPowerAndToughness(gameQueryService, gameData, lastKnown, permanent);
        LastKnownInformation.recordDamageKeywords(gameQueryService, gameData, lastKnown, permanent);
        lastKnown.setLastKnownCombatOpponentIds(combatOpponentIds);
        permanentRemovalService.recordLastKnownAttachmentCounts(gameData, lastKnown);
        for (StackEntry stackEntry : gameData.stack) {
            Permanent stackSource = stackEntry.getSourcePermanentSnapshot();
            if (permanent.getId().equals(stackEntry.getSourcePermanentId())
                    && stackSource != null && stackSource.getLastKnownPower() == null) {
                stackSource.setLastKnownPower(lastKnown.getLastKnownPower());
                stackSource.setLastKnownToughness(lastKnown.getLastKnownToughness());
            }
        }
        lastKnown.setLastKnownToken(gameQueryService.isToken(gameData, permanent));
        lastKnown.setCard(permanentRemovalService.snapshotEffectivePermanentCard(gameData, permanent));
        permanentRemovalService.snapshotEffectiveSubtypes(gameData, lastKnown);
        List<TriggeredAbility> grantedAbilities =
                grantedTriggeredAbilitySupport.grantedZoneChangeAbilities(gameData, permanent);
        // What was attached to it as it left, for "all Equipment that were attached to it" (CR 608.2h).
        DepartedAttachments attachments = DyingCreatureAttachmentSnapshot.capture(gameData, gameQueryService,
                        permanent.getId())
                .toDepartedAttachments();
        boolean creature = gameQueryService.isCreature(gameData, permanent);
        return new DepartureSnapshot(lastKnown, departing.controllerId(),
                gameData.defaultControllerOf(permanent.getId()), creature, Map.of(
                Keyword.PERSIST, gameQueryService.triggerKeywordInstances(gameData, permanent, Keyword.PERSIST),
                Keyword.UNDYING, gameQueryService.triggerKeywordInstances(gameData, permanent, Keyword.UNDYING)),
                grantedAbilities, attachments);
    }

    private List<DepartureResult> report(GameData gameData, DepartureBatch batch, Map<UUID, List<UUID>> cardIds) {
        List<DepartureResult> results = new ArrayList<>(batch.intents().size());
        for (DepartureIntent intent : batch.intents()) {
            UUID permanentId = intent.permanentId();
            DepartureSnapshot snapshot = batch.snapshots().get(permanentId);
            if (snapshot == null) {
                // Never snapshotted (indestructible): it stayed, read as it is now; its mana value still counts for
                // "each of those permanents" (Seeds of Innocence).
                Permanent stayedPermanent = findOnBattlefield(gameData, permanentId);
                boolean stayed = stayedPermanent != null;
                results.add(new DepartureResult(permanentId, stayed ? Zone.BATTLEFIELD : null, null, null, null, null,
                        false, false, stayed ? gameQueryService.findPermanentController(gameData, permanentId) : null,
                        Set.of(), Set.of(),
                        stayed ? gameQueryService.getPermanentManaValue(gameData, stayedPermanent) : null));
                continue;
            }
            Integer power = snapshot.creature() ? snapshot.permanent().getLastKnownPower() : null;
            Integer toughness = snapshot.creature() ? snapshot.permanent().getLastKnownToughness() : null;
            Integer manaValue = gameQueryService.getPermanentManaValue(gameData, snapshot.permanent());
            if (findOnBattlefield(gameData, permanentId) != null) {
                results.add(new DepartureResult(permanentId, Zone.BATTLEFIELD, null, null, power, toughness,
                        false, false, snapshot.controllerId(), lastKnownCardTypes(snapshot),
                        lastKnownSubtypes(snapshot), manaValue, snapshot.attachments()));
                continue;
            }
            HeldMove held = gameData.heldMoves.stream().filter(move -> move.departed() != null
                    && move.departed().permanent().getId().equals(permanentId)).findFirst().orElse(null);
            Location location = held != null
                    ? new Location(held.outcomes().getFirst().destination().zone(), held.ownerId(), null)
                    : cardIds.getOrDefault(permanentId, List.of()).stream()
                    .map(cardId -> locateCard(gameData, cardId))
                    .filter(found -> found != null)
                    .findFirst()
                    .orElse(null);
            results.add(new DepartureResult(permanentId, location == null ? null : location.zone(),
                    location == null ? null : location.ownerId(), location == null ? null : location.cardId(),
                    power, toughness, intent.cause().isDestruction(), intent.cause() == DepartureCause.SACRIFICE,
                    snapshot.controllerId(), lastKnownCardTypes(snapshot), lastKnownSubtypes(snapshot), manaValue,
                    snapshot.attachments()));
        }
        return results;
    }

    /** The card types of the snapshot's last-known card, which holds its effective types (CR 608.2h). */
    private static Set<CardType> lastKnownCardTypes(DepartureSnapshot snapshot) {
        Card card = snapshot.permanent().getCard();
        Set<CardType> types = EnumSet.noneOf(CardType.class);
        if (card == null) {
            return types;
        }
        if (card.getType() != null) {
            types.add(card.getType());
        }
        types.addAll(card.getAdditionalTypes());
        return types;
    }

    /** The snapshot's effective subtypes, recorded when it was taken (CR 608.2h). */
    private static Set<CardSubtype> lastKnownSubtypes(DepartureSnapshot snapshot) {
        Set<CardSubtype> subtypes = snapshot.permanent().getLastKnownSubtypes();
        return subtypes == null ? Set.of() : subtypes;
    }

    private record Location(Zone zone, UUID ownerId, UUID cardId) {}

    private static Location locateCard(GameData gameData, UUID cardId) {
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (containsCard(gameData.playerGraveyards.get(playerId), cardId)) {
                return new Location(Zone.GRAVEYARD, playerId, cardId);
            }
        }
        ExiledCardEntry exiled = gameData.findExiledCard(cardId);
        if (exiled != null) {
            return new Location(Zone.EXILE, exiled.ownerId(), cardId);
        }
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (containsCard(gameData.playerHands.get(playerId), cardId)) {
                return new Location(Zone.HAND, playerId, cardId);
            }
            if (containsCard(gameData.playerDecks.get(playerId), cardId)) {
                return new Location(Zone.LIBRARY, playerId, cardId);
            }
            if (containsCard(gameData.playerCommandZones.get(playerId), cardId)) {
                return new Location(Zone.COMMAND, playerId, cardId);
            }
        }
        return null;
    }

    private static boolean containsCard(List<Card> zone, UUID cardId) {
        return zone != null && zone.stream().anyMatch(card -> card.getId().equals(cardId));
    }

    /** The intents matching {@code filter} whose permanent is still on the battlefield, in intent order. */
    private static List<Departing> locate(GameData gameData, DepartureBatch batch, Predicate<DepartureIntent> filter) {
        List<Departing> located = new ArrayList<>();
        for (DepartureIntent intent : batch.intents()) {
            if (!filter.test(intent)) {
                continue;
            }
            for (UUID playerId : gameData.orderedPlayerIds) {
                Permanent permanent = findIn(gameData.playerBattlefields.get(playerId), intent.permanentId());
                if (permanent != null) {
                    located.add(new Departing(intent, permanent, playerId));
                    break;
                }
            }
        }
        return located;
    }

    private static Permanent findOnBattlefield(GameData gameData, UUID permanentId) {
        for (UUID playerId : gameData.orderedPlayerIds) {
            Permanent permanent = findIn(gameData.playerBattlefields.get(playerId), permanentId);
            if (permanent != null) {
                return permanent;
            }
        }
        return null;
    }

    private static Permanent findIn(List<Permanent> battlefield, UUID permanentId) {
        if (battlefield == null) {
            return null;
        }
        for (Permanent permanent : battlefield) {
            if (permanent.getId().equals(permanentId)) {
                return permanent;
            }
        }
        return null;
    }

    /** Orders {@code departing} by its controllers in APNAP order (CR 101.4), keeping intent order per player. */
    private static List<Departing> inApnapOrder(GameData gameData, List<Departing> departing) {
        int playerCount = gameData.orderedPlayerIds.size();
        int activeIndex = Math.max(0, gameData.orderedPlayerIds.indexOf(gameData.activePlayerId));
        List<Departing> ordered = new ArrayList<>(departing);
        ordered.sort(Comparator.comparingInt(leaving -> Math.floorMod(
                gameData.orderedPlayerIds.indexOf(leaving.controllerId()) - activeIndex, playerCount)));
        return ordered;
    }
}
