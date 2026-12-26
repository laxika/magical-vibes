package com.github.laxika.magicalvibes.model.effect;

import java.util.List;
import java.util.UUID;

/**
 * Prompts the player carried by the stack entry to choose one of the supplied modal options. When
 * {@code villainousChoice} is set, the choice is "faces a villainous choice" so replacement effects
 * that repeat it (The Valeyard) apply: how often the player faces it is found as they reach it, and each time is a step
 * of its own, the chosen option performed before they choose again (CR 701.55c).
 *
 * <p>With {@code players} ({@link #villainousChoiceFacedBy}) each of those players faces it, one at a time in APNAP
 * order, all of one player's chosen option performed before the next one chooses (CR 701.55d). "That player" and
 * "they" in an option are then {@code Subjects.facingPlayer()}; the entry's target is left alone, so with
 * {@code Subjects.controllerOf(Subjects.target())} inside {@code RepeatEffect.forEachTarget} ("for each of them, that
 * creature's controller faces a villainous choice — that creature ...") an option still reads its creature as
 * {@code target()}.
 *
 * @param options          the options
 * @param targetsPlayer    whether the player who chooses is the effect's target
 * @param villainousChoice whether it is a villainous choice
 * @param players          who each face the villainous choice; {@code null} for the carried player
 * @param facing           internal: who faces it in this step, and which time; {@code null} on a card
 */
public record TargetPlayerChoosesOneEffect(List<ChooseOneEffect.ChooseOneOption> options, boolean targetsPlayer,
                                           boolean villainousChoice, PlayerSubject players, Facing facing)
        implements CardEffect {

    /**
     * One player facing the villainous choice.
     *
     * @param playerId who faces it
     * @param time     which of {@code times} this step is
     * @param times    how often that player faces it; 0 until they reach it, when the replacements that repeat it apply
     */
    public record Facing(UUID playerId, int time, int times) {
    }

    public TargetPlayerChoosesOneEffect(List<ChooseOneEffect.ChooseOneOption> options) {
        this(options, false, false, null, null);
    }

    public static TargetPlayerChoosesOneEffect forTargetedPlayer(List<ChooseOneEffect.ChooseOneOption> options) {
        return new TargetPlayerChoosesOneEffect(options, true, false, null, null);
    }

    /** The carried (e.g. damaged) player faces a villainous choice between the supplied options. */
    public static TargetPlayerChoosesOneEffect forTargetedPlayerVillainousChoice(
            List<ChooseOneEffect.ChooseOneOption> options) {
        return new TargetPlayerChoosesOneEffect(options, true, true, null, null);
    }

    /**
     * "Each opponent faces a villainous choice", "that creature's controller faces a villainous choice": each of
     * {@code players}, found once, faces it in turn, as {@code Subjects.facingPlayer()}.
     */
    public static TargetPlayerChoosesOneEffect villainousChoiceFacedBy(
            PlayerSubject players, List<ChooseOneEffect.ChooseOneOption> options) {
        return new TargetPlayerChoosesOneEffect(options, false, true, players, null);
    }

    public TargetPlayerChoosesOneEffect {
        options = List.copyOf(options);
        if (players != null && (!villainousChoice || targetsPlayer || players.declaresTarget())) {
            throw new IllegalArgumentException("Only an untargeted villainous choice is faced by several players");
        }
    }

    /** This villainous choice as {@code playerId}'s own step, how often they face it not yet found. */
    public TargetPlayerChoosesOneEffect facedBy(UUID playerId) {
        return facedBy(playerId, 0, 0);
    }

    /** This villainous choice as the {@code time}th of the {@code times} times {@code playerId} faces it. */
    public TargetPlayerChoosesOneEffect facedBy(UUID playerId, int time, int times) {
        return new TargetPlayerChoosesOneEffect(options, false, true, null, new Facing(playerId, time, times));
    }

    @Override
    public TargetSpec targetSpec() {
        return targetsPlayer ? TargetSpec.benign(TargetPredicates.player()) : TargetSpec.NONE;
    }
}
