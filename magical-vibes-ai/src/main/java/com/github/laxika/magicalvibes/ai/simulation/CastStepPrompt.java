package com.github.laxika.magicalvibes.ai.simulation;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastStep;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.service.spell.StoppedCastQuestion;

import java.util.Set;

/**
 * The cast-session question the active interaction asks: {@code step} the step it asks ({@link CastStep} name, or one
 * of {@link StoppedCastQuestion}'s questions outside the steps), {@code spell} the spell as it is being cast, and
 * {@code interaction} the prompt itself, read through {@link StoppedCastQuestion}.
 */
record CastStepPrompt(String step, Card spell, PendingInteraction interaction) {

    /**
     * The steps whose answers change what the spell does, so the MCTS player's answers to them are search decisions:
     * its face, modes, cost way, kicker, buyback, X and targets. Every other step is answered by
     * {@link CastStepPolicy}.
     */
    private static final Set<String> BRANCHING_STEPS = Set.of(CastStep.FACE.name(), CastStep.MODES.name(),
            CastStep.COST_WAY.name(), CastStep.KICKER.name(), CastStep.BUYBACK.name(), CastStep.X.name(),
            CastStep.TARGETS.name());

    /** The cast-session question {@code gameData}'s active interaction asks, or {@code null} when it asks none. */
    static CastStepPrompt of(GameData gameData) {
        PendingInteraction asked = gameData.interaction.activeInteraction();
        if (asked == null) {
            return null;
        }
        StoppedCastQuestion question = StoppedCastQuestion.of(gameData);
        return question == null ? null : new CastStepPrompt(question.step(), question.spell(gameData), asked);
    }

    /**
     * Whether this is a question the MCTS player's search decides: a branching step asked in a shape the simulator
     * enumerates answers for (a list of keys, a number, or a target pick). A division's targets are asked with their
     * amounts and are answered by policy.
     */
    boolean branching() {
        if (!BRANCHING_STEPS.contains(step)) {
            return false;
        }
        return switch (interaction) {
            case PendingInteraction.ColorChoice ignored -> !CastStep.TARGETS.name().equals(step);
            case PendingInteraction.XValueChoice x -> x.castStep() != null;
            case PendingInteraction.PermanentChoice ignored -> CastStep.TARGETS.name().equals(step);
            case PendingInteraction.MultiPermanentChoice choice ->
                    choice.context() instanceof MultiPermanentChoiceContext.FreeCastTargetGroup;
            default -> false;
        };
    }
}
