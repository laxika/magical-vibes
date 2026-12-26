package com.github.laxika.magicalvibes.ai.simulation;

import com.github.laxika.magicalvibes.model.CastStep;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.service.cast.CastOption;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;

import java.util.List;
import java.util.UUID;

/**
 * Represents a discrete action the AI can take during MCTS simulation.
 * Each variant maps to a specific game operation (play card, declare attackers, etc.).
 */
public sealed interface SimulationAction {

    /**
     * Begins casting a spell, naming only the card, the zone it is cast from and the cost it pays: {@code handIndex}
     * indexes the acting player's own hand, unless {@code commandCardId} names a commander cast from the command zone
     * or {@code handOwnerId} names the other player whose hand the card is cast from (Sen Triplets);
     * {@code alternativeCostId} is {@code null} for the mana cost. Every other choice of the cast is then asked by the
     * engine's cast session, step by step (CR 601.2b-601.2h), and answered by {@link AnswerCastStep} or by the
     * simulator's policy.
     */
    record BeginCast(int handIndex, UUID commandCardId, UUID handOwnerId, String alternativeCostId)
            implements SimulationAction {
        public BeginCast(int handIndex) { this(handIndex, null, null, null); }
    }

    /**
     * Begins casting the card {@code option} names from a graveyard, exile, outside the game or the top of a library,
     * as the face and through the route it names; the cast then goes on step by step like {@link BeginCast}'s. A
     * library option casts whatever card is on top of that library in the simulated game: the card the option was
     * found with while its player can see it, a random one deeper in the search. An option that plays a land from the
     * top of a library plays it at once, and only that card.
     */
    record BeginZoneCast(CastOption option) implements SimulationAction {}

    /**
     * Answers the cast step {@code step} the engine asks of a cast in progress with {@code answer}, one of the step's
     * own legal options.
     */
    record AnswerCastStep(CastStep step, InteractionAnswer answer) implements SimulationAction {

        /** Whether {@code asked}, a question of the same step in the real game, offers this answer. */
        public boolean isOfferedBy(PendingInteraction asked) {
            return switch (asked) {
                case PendingInteraction.ColorChoice choice -> answer instanceof InteractionAnswer.ListOptionChosen chosen
                        && CastStepPolicy.enabledKeys(choice).contains(chosen.key());
                case PendingInteraction.XValueChoice choice -> answer instanceof InteractionAnswer.NumberChosen chosen
                        && chosen.value() >= choice.minValue() && chosen.value() <= choice.maxValue();
                case PendingInteraction.PermanentChoice choice ->
                        answer instanceof InteractionAnswer.PermanentChosen chosen
                                && choice.validIds().contains(chosen.permanentId());
                case PendingInteraction.MultiPermanentChoice choice ->
                        answer instanceof InteractionAnswer.PermanentsChosen chosen
                                && chosen.permanentIds().size() <= choice.maxCount()
                                && CastStepPolicy.allIds(choice).containsAll(chosen.permanentIds());
                default -> false;
            };
        }
    }

    record PassPriority() implements SimulationAction {}

    record DeclareAttackers(List<Integer> attackerIndices) implements SimulationAction {}

    record DeclareBlockers(List<int[]> blockerAssignments) implements SimulationAction {}

    /** {@code mode}: the encoded mode a "choose one" ability announces ({@code AbilityPlay}), or null. */
    record ActivateAbility(UUID permanentId, int abilityIndex, Integer mode, UUID targetId) implements SimulationAction {}

    record ChooseCard(int cardIndex) implements SimulationAction {}

    record ChoosePermanent(UUID permanentId) implements SimulationAction {}

    record ChooseColor(String color) implements SimulationAction {}

    record MayAbilityChoice(boolean accept) implements SimulationAction {}
}
