package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CastStep;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.SpellFace;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.service.spell.StoppedCastQuestion;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * What an AI decided a cast of its own announces (CR 601.2b-601.2d): the answers it gives the engine's questions about
 * the spell itself, while the costs are answered from what each question offers. Whatever is {@code null} it left
 * undecided, and a question about it is answered like any other prompt.
 *
 * @param modes        the modes of a modal spell, in the order they are chosen
 * @param x            the value of X
 * @param targets      the targets, those of the first target group first; those an amount is divided among are in
 *                     {@code division} instead; empty for a spell cast with none
 * @param division     what each target of a division gets
 * @param creatureType the creature type the spell's targets are chosen by
 */
record CastAnnouncement(List<Integer> modes, Integer x, List<UUID> targets, Map<UUID, Integer> division,
                        CardSubtype creatureType) {

    CastAnnouncement {
        modes = modes == null ? null : List.copyOf(modes);
        targets = targets == null ? null : List.copyOf(targets);
        division = division == null ? null : Map.copyOf(division);
    }

    /**
     * This announcement with every optional mana cost declined, as one with an X has them; {@code null} when it
     * declines them already.
     */
    CastAnnouncement withoutOptionalCosts() {
        return x != null ? null : new CastAnnouncement(modes, 0, targets, division, creatureType);
    }

    /**
     * The answer to {@code asked}, the prompt of {@code question}; {@code null} when it asks for something undecided,
     * or for nothing this announces, or offers none of what was decided.
     */
    InteractionAnswer answer(StoppedCastQuestion question, PendingInteraction asked) {
        boolean targetsStep = CastStep.TARGETS.name().equals(question.step());
        return switch (asked) {
            case PendingInteraction.ColorChoice choice
                    when choice.context() instanceof ChoiceContext.CastStepChoice step -> {
                String key = switch (step.step()) {
                    // A cast is planned with the card's own characteristics, so one that may be made as though it were
                    // another card (The Colossal Dreadmaw) is made as itself, or the plan's price is another spell's.
                    case FACE -> step.answers().containsValue(SpellFace.NAMED_CARD.ordinal())
                            ? keyOf(choice, step, SpellFace.CARD.ordinal()) : null;
                    case MODES -> modes == null ? null : keyOf(choice, step, nextMode(step));
                    case TARGETS -> creatureType == null ? null : keyOf(choice, step, creatureType.ordinal());
                    // X was planned with all of the caster's mana, and what an optional cost takes X loses.
                    case KICKER, BUYBACK, REPEATS -> x == null ? null : keyOf(choice, step, 0);
                    default -> null;
                };
                yield key == null ? null : new InteractionAnswer.ListOptionChosen(key);
            }
            case PendingInteraction.ColorChoice choice
                    when choice.context() instanceof ChoiceContext.CounterDistributionAssignment amounts -> {
                Integer share = division == null ? null
                        : division.get(amounts.targetIds().get(amounts.nextTargetIndex()));
                yield share == null || !choice.keys().contains(share.toString()) ? null
                        : new InteractionAnswer.ListOptionChosen(share.toString());
            }
            case PendingInteraction.XValueChoice number when number.castStep() != null && x != null ->
                    switch (number.castStep().step()) {
                        case X -> within(number, x);
                        case REPEATS -> within(number, 0);
                        default -> null;
                    };
            case PendingInteraction.PermanentChoice choice when targetsStep && targets != null ->
                    left(choice.context()).stream().filter(choice.validIds()::contains).findFirst()
                            .map(InteractionAnswer.PermanentChosen::new).orElse(null);
            case PendingInteraction.MultiPermanentChoice choice
                    when choice.context() instanceof MultiPermanentChoiceContext.FreeCastTargetGroup group ->
                    targets == null || offersOnlyUndecidedCards(choice) ? null
                            : group(left(group.progress()), choice, group.minTargets());
            case PendingInteraction.MultiPermanentChoice choice
                    when choice.context() instanceof MultiPermanentChoiceContext.CastStepDivision among ->
                    division == null ? null : group(List.copyOf(division.keySet()), choice, among.minimumTargets());
            default -> null;
        };
    }

    /**
     * Whether {@code asked}, the prompt of {@code question}, asks for a target and offers none of those decided that
     * aren't chosen yet: the spell can't be cast as decided. Not when all of them are chosen, as when a kicker adds
     * targets.
     */
    boolean missesTarget(StoppedCastQuestion question, PendingInteraction asked) {
        if (!CastStep.TARGETS.name().equals(question.step())) {
            return false;
        }
        List<UUID> wanted = switch (asked) {
            case PendingInteraction.PermanentChoice choice when targets != null -> left(choice.context());
            case PendingInteraction.MultiPermanentChoice choice
                    when choice.context() instanceof MultiPermanentChoiceContext.FreeCastTargetGroup group
                    && group.minTargets() > 0 && targets != null -> left(group.progress());
            case PendingInteraction.MultiPermanentChoice choice
                    when choice.context() instanceof MultiPermanentChoiceContext.CastStepDivision among
                    && among.minimumTargets() > 0 && division != null -> List.copyOf(division.keySet());
            default -> List.of();
        };
        return !wanted.isEmpty() && Collections.disjoint(wanted, offered(asked));
    }

    /**
     * The next mode to choose at {@code step}: the first not chosen yet, every mode at once when only the answer
     * that pays for all of them offers the rest, or none once all are chosen.
     */
    private int nextMode(ChoiceContext.CastStepChoice step) {
        List<Integer> remaining = new ArrayList<>(modes);
        step.chosenModes().forEach(remaining::remove);
        if (remaining.isEmpty()) {
            return ChoiceContext.CastStepChoice.FINISH_MODES;
        }
        boolean payForAll = step.chosenModes().isEmpty()
                && step.answers().containsValue(ChoiceContext.CastStepChoice.ALL_MODES)
                && step.answers().values().stream().filter(mode -> mode >= 0).allMatch(modes::contains);
        return payForAll ? ChoiceContext.CastStepChoice.ALL_MODES : remaining.getFirst();
    }

    /** The key of {@code choice} that answers {@code value} and may be chosen; {@code null} when none does. */
    private static String keyOf(PendingInteraction.ColorChoice choice, ChoiceContext.CastStepChoice step, int value) {
        return choice.keys().stream()
                .filter(key -> !choice.disabledOptions().contains(key)
                        && Integer.valueOf(value).equals(step.answers().get(key)))
                .findFirst().orElse(null);
    }

    private static InteractionAnswer within(PendingInteraction.XValueChoice number, int value) {
        return new InteractionAnswer.NumberChosen(Math.clamp(value, number.minValue(), number.maxValue()));
    }

    /** The targets not chosen yet when {@code asked} is asked; one chosen for two groups is left once more. */
    private List<UUID> left(PermanentChoiceContext asked) {
        List<UUID> left = new ArrayList<>(targets);
        if (asked instanceof PermanentChoiceContext.FreeCastTargets progress) {
            progress.chosenTargets().forEach(left::remove);
        }
        return left;
    }

    /**
     * Those of {@code wanted} the group choice {@code choice} offers, none when it may take none; {@code null} when
     * they are fewer than {@code minimum}.
     */
    private static InteractionAnswer group(List<UUID> wanted, PendingInteraction.MultiPermanentChoice choice,
                                           int minimum) {
        Set<UUID> offered = offered(choice);
        List<UUID> chosen = wanted.stream().filter(offered::contains).distinct().limit(choice.maxCount()).toList();
        return chosen.size() < minimum ? null : new InteractionAnswer.PermanentsChosen(chosen);
    }

    /**
     * Whether {@code choice} offers nothing but cards in graveyards, none of them decided on: a cast plans its other
     * targets and leaves these to be chosen as they are asked.
     */
    private boolean offersOnlyUndecidedCards(PendingInteraction.MultiPermanentChoice choice) {
        return (choice.validIds() == null || choice.validIds().isEmpty())
                && (choice.validPlayerIds() == null || choice.validPlayerIds().isEmpty())
                && Collections.disjoint(targets, offered(choice));
    }

    /** Every object and player a target prompt offers. */
    private static Set<UUID> offered(PendingInteraction asked) {
        Set<UUID> offered = new HashSet<>();
        if (asked instanceof PendingInteraction.PermanentChoice choice) {
            offered.addAll(choice.validIds());
        } else if (asked instanceof PendingInteraction.MultiPermanentChoice choice) {
            for (Collection<UUID> ids : Arrays.asList(choice.validIds(), choice.validPlayerIds(),
                    choice.validCardIds())) {
                if (ids != null) {
                    offered.addAll(ids);
                }
            }
        }
        return offered;
    }
}
