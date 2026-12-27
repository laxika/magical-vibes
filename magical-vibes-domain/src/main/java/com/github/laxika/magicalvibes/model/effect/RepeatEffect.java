package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.MayChoicePlayer;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.condition.Condition;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Performs the wrapped effect again and again, each time as a separate resolution of that effect, so each repetition
 * is its own event ("incubate 3, X times": each incubate action creates its own token and is replaced on its own).
 * How often, and what each repetition is about, is its {@link Loop}:
 * <ul>
 *   <li>{@link Times}: the evaluated number of times ({@code new RepeatEffect(times, effect)});</li>
 *   <li>{@link AddingUp}: the evaluated number of times, the repetitions' {@link StepKind} steps adding up to one
 *       step a later step reads ("manifest dread X times, then put X +1/+1 counters on each of those creatures":
 *       {@link #addingUp});</li>
 *   <li>{@link ForEachTarget}: once for each target of its target group, that target being {@code target()} in
 *       that repetition, the targets taken in turn order ("for each of them, ...": {@link #forEachTarget});</li>
 *   <li>{@link MayRepeat}: once, then again each time its controller chooses to after a repetition ("you may repeat
 *       this process any number of times": {@link #youMayRepeat}), or each time they pay for it ("you may pay {G}. If
 *       you do, repeat this process": {@link #youMayPayToRepeat}).</li>
 *   <li>{@link ForEachPlayer}: once for each player its subject names, in turn order from the active player, that
 *       player being {@code Subjects.triggeringPlayer()} ("that player") in their run; each run reads only its own
 *       steps' results, and after the last run what the runs did adds up ({@link #forEachPlayer}).</li>
 *   <li>{@link UntilNoOne}: once, then again after each repetition whose step of its kind happened, the repetitions'
 *       steps of that kind adding up ("repeat this process until no one pays life": {@link #untilNoOne}).</li>
 * </ul>
 * {@link BoundTo}, {@link AddingUpEnds}, {@link ForPlayer}, {@link ForEachPlayerEnds}, {@link UntilNoOneAgain} and
 * {@link ForAccepted} are the steps a resolving loop puts in its place; no card builds them.
 *
 * @param loop   how often the effect is performed
 * @param effect the effect performed each time; {@code null} only for {@link AddingUpEnds}, {@link ForEachPlayerEnds}
 *               and the {@link BoundTo} that ends a {@link ForEachTarget} loop
 */
public record RepeatEffect(Loop loop, CardEffect effect) implements CardEffect {

    /** How often a {@link RepeatEffect} performs its effect. */
    public sealed interface Loop
            permits Times, AddingUp, ForEachTarget, MayRepeat, ForEachPlayer, UntilNoOne, BoundTo, AddingUpEnds,
            ForPlayer, ForEachPlayerEnds, UntilNoOneAgain, ForAccepted {
    }

    /** The evaluated number of times. */
    public record Times(DynamicAmount times) implements Loop {

        public Times {
            Objects.requireNonNull(times, "times");
        }
    }

    /**
     * The evaluated number of times, each repetition's {@code kind} step added to the one before, so that after the
     * last one {@code thisWay(kind)} is every repetition's ("those creatures"); a later step of that kind replaces it
     * as usual.
     */
    public record AddingUp(DynamicAmount times, StepKind kind) implements Loop {

        public AddingUp {
            Objects.requireNonNull(times, "times");
            Objects.requireNonNull(kind, "kind");
        }
    }

    /**
     * Once for each legal target of the loop's target group, one target after another: players and the permanents
     * they control in turn order from the active player, targets of the same player in the order they were chosen.
     */
    public record ForEachTarget() implements Loop {
    }

    /**
     * Once, then again each time its controller answers yes to {@code prompt} after a repetition; asked only while
     * {@code offeredWhile} holds (a repetition that could do nothing isn't offered), or always when it is
     * {@code null}. With a {@code manaCost} the controller pays it to repeat ("you may pay {G}. If you do, repeat this
     * process"). {@code decider} is who chooses, normally the controller ("that opponent may repeat this process as many
     * times as they choose").
     */
    public record MayRepeat(String prompt, Condition offeredWhile, String manaCost, MayChoicePlayer decider)
            implements Loop {

        public MayRepeat {
            Objects.requireNonNull(prompt, "prompt");
            Objects.requireNonNull(decider, "decider");
        }
    }

    /**
     * Once for each player {@code players} names as the loop begins (the set found once, CR 608.2h; a player it names
     * twice, the controller of two of "those permanents", still once), one player after
     * another in turn order from the active player (CR 101.4: "each player chooses a creature type and returns any
     * number of cards of that type", Grave Sifter, has each player make all their choices before the next player
     * makes theirs). In a player's run that player is {@code Subjects.triggeringPlayer()}, and the run's steps read
     * only what the steps before the loop and the run's own earlier steps did ({@code StackEntry.beginPlayerRun});
     * after the last run, each step kind any run recorded is every run's outcome added up, so a step after the loop
     * acts on all the runs' results at once ("then all return together").
     *
     * @param first whose run is first, the others following in turn order ("starting with you, each player may put
     *              ..."); the active player's unless the effect says otherwise
     */
    public record ForEachPlayer(PlayerSubject players, ChoosePermanentsEffect.FirstChooser first) implements Loop {

        public ForEachPlayer {
            Objects.requireNonNull(first, "first");
            Objects.requireNonNull(players, "players");
            if (players.declaresTarget()) {
                throw new IllegalArgumentException("A run for each player names no target: " + players);
            }
        }
    }

    /**
     * Once, then again each time the repetition just done did something of {@code kind} (its {@code kind} step
     * happened), so the loop ends after the first repetition in which nobody did ("starting with you, each player may
     * pay any amount of life. Repeat this process until no one pays life": a repetition is every player's turn to pay,
     * and one player paying nothing doesn't end it, Plague of Vermin's ruling). After the loop {@code thisWay(kind)}
     * is every repetition's step added up ("for each 1 life they paid this way").
     */
    public record UntilNoOne(StepKind kind) implements Loop {

        public UntilNoOne {
            Objects.requireNonNull(kind, "kind");
        }
    }

    /**
     * After a repetition of an {@link UntilNoOne} loop: when its {@code kind} step happened the effect is done again,
     * else the loop ends with the {@code kind} step being {@code soFar}, the earlier repetitions' added up, plus this
     * one's.
     */
    public record UntilNoOneAgain(StepKind kind, StepOutcome soFar) implements Loop {

        public UntilNoOneAgain {
            Objects.requireNonNull(kind, "kind");
            Objects.requireNonNull(soFar, "soFar");
        }
    }

    /** One run of a {@link ForEachPlayer} loop: {@code playerId} becomes "that player", then the effect is done. */
    public record ForPlayer(UUID playerId) implements Loop {

        public ForPlayer {
            Objects.requireNonNull(playerId, "playerId");
        }
    }

    /**
     * One time of a repeated "each of them [does X] unless they pay" ({@code UnlessPaysEffect.repeated}): the players
     * who paid for that time become the entry's accepted players, then X is done to the others.
     */
    public record ForAccepted(List<UUID> playerIds) implements Loop {

        public ForAccepted {
            playerIds = List.copyOf(playerIds);
        }
    }

    /** Ends a {@link ForEachPlayer} loop: the runs' results add up and "that player" is what it was before the loop. */
    public record ForEachPlayerEnds() implements Loop {
    }

    /**
     * One repetition of a {@link ForEachTarget} loop: the entry's target becomes {@code targetId}, and so does the
     * target every step of the repetition reads that no target group binds (a step spliced in by one of them, such as
     * a villainous choice's option, too), then the effect is performed; with no effect it ends the loop, the entry's
     * target going back to what it was.
     */
    public record BoundTo(UUID targetId) implements Loop {
    }

    /** Ends an {@link AddingUp} loop: from here a {@code kind} step replaces the one before again. */
    public record AddingUpEnds(StepKind kind) implements Loop {

        public AddingUpEnds {
            Objects.requireNonNull(kind, "kind");
        }
    }

    public RepeatEffect {
        Objects.requireNonNull(loop, "loop");
        if (effect == null && !(loop instanceof AddingUpEnds) && !(loop instanceof BoundTo)
                && !(loop instanceof ForEachPlayerEnds)) {
            throw new IllegalArgumentException("A repeat performs an effect: " + loop);
        }
    }

    /** Performs {@code effect} the evaluated number of times. */
    public RepeatEffect(DynamicAmount times, CardEffect effect) {
        this(new Times(times), Objects.requireNonNull(effect, "effect"));
    }

    /**
     * Performs {@code effect} the evaluated number of times, its {@code kind} steps adding up to one ("manifest dread X
     * times, then ... each of those creatures": {@code thisWay(MANIFEST)} after it is every manifested creature).
     */
    public static RepeatEffect addingUp(DynamicAmount times, StepKind kind, CardEffect effect) {
        return new RepeatEffect(new AddingUp(times, kind), Objects.requireNonNull(effect, "effect"));
    }

    /**
     * "For each of them, [effect]": performs {@code effect}, which targets, once for each target of the group this is
     * bound to, that target being {@code target()} each time.
     */
    public static RepeatEffect forEachTarget(CardEffect effect) {
        return new RepeatEffect(new ForEachTarget(), Objects.requireNonNull(effect, "effect"));
    }

    /**
     * "Each player [does A and B]", each player doing all of it before the next one starts: performs {@code effect}
     * once for each player {@code players} names, in turn order from the active player, that player being
     * {@code Subjects.triggeringPlayer()} in their run ({@link ForEachPlayer}).
     */
    public static RepeatEffect forEachPlayer(PlayerSubject players, CardEffect effect) {
        return new RepeatEffect(new ForEachPlayer(players, ChoosePermanentsEffect.FirstChooser.ACTIVE_PLAYER),
                Objects.requireNonNull(effect, "effect"));
    }

    /**
     * "Starting with you, each player [does A and B]": {@link #forEachPlayer} for every player, the controller's run
     * first and the others following in turn order.
     */
    public static RepeatEffect forEachPlayerStartingWithYou(CardEffect effect) {
        return new RepeatEffect(new ForEachPlayer(Subjects.eachPlayer(), ChoosePermanentsEffect.FirstChooser.YOU),
                Objects.requireNonNull(effect, "effect"));
    }

    /**
     * "[Effect]. Repeat this process until no one [does it]": performs {@code effect} again after each repetition
     * whose {@code kind} step happened; after the loop {@code thisWay(kind)} is all of them added up
     * ({@link UntilNoOne}).
     */
    public static RepeatEffect untilNoOne(StepKind kind, CardEffect effect) {
        return new RepeatEffect(new UntilNoOne(kind), Objects.requireNonNull(effect, "effect"));
    }

    /** "[Effect]. You may repeat this process any number of times.": asked after each repetition. */
    public static RepeatEffect youMayRepeat(CardEffect effect, String prompt) {
        return youMayRepeat(effect, prompt, null);
    }

    /**
     * "[Effect]. You may repeat this process any number of times.", asked after each repetition only while
     * {@code offeredWhile} holds.
     */
    public static RepeatEffect youMayRepeat(CardEffect effect, String prompt, Condition offeredWhile) {
        return new RepeatEffect(new MayRepeat(prompt, offeredWhile, null, MayChoicePlayer.CONTROLLER),
                Objects.requireNonNull(effect, "effect"));
    }

    /** This "you may repeat this process" with {@code decider} choosing ("that opponent may repeat this process"). */
    public RepeatEffect decidedBy(MayChoicePlayer decider) {
        if (!(loop instanceof MayRepeat may) || may.manaCost() != null) {
            throw new IllegalStateException("Only a free \"may repeat\" is another player's choice: " + loop);
        }
        return new RepeatEffect(new MayRepeat(may.prompt(), may.offeredWhile(), null, decider), effect);
    }

    /**
     * "[Effect]. You may pay {@code manaCost}. If you do, repeat this process.", asked after each repetition the
     * controller could pay for.
     */
    public static RepeatEffect youMayPayToRepeat(String manaCost, CardEffect effect) {
        return new RepeatEffect(new MayRepeat("Pay " + manaCost + " to repeat this process?", null,
                Objects.requireNonNull(manaCost, "manaCost"), MayChoicePlayer.CONTROLLER), Objects.requireNonNull(effect, "effect"));
    }

    /** A {@link ForEachTarget} loop declares the targets of the effect it performs for each of them. */
    @Override
    public TargetSpec targetSpec() {
        return loop instanceof ForEachTarget ? effect.targetSpec() : TargetSpec.NONE;
    }

    @Override
    public boolean hasOptionalTarget() {
        return loop instanceof ForEachTarget && effect.hasOptionalTarget();
    }
}
