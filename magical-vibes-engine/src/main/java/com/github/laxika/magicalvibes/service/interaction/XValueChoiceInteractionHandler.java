package com.github.laxika.magicalvibes.service.interaction;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.AsEntersDiscardEntry;
import com.github.laxika.magicalvibes.service.ability.AbilityActivationService;
import com.github.laxika.magicalvibes.service.battlefield.AsEntersDiscardSupport;
import com.github.laxika.magicalvibes.service.input.InputCompletionService;
import com.github.laxika.magicalvibes.service.input.choice.CounterAssignmentContinuation;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import com.github.laxika.magicalvibes.service.spell.CastSessionService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;


/**
 * Handles X value choice interactions: prompts the deciding player, validates the chosen
 * value, stores it on GameData, and resumes effect resolution. The actual game logic (what
 * to do with the chosen X) lives in the effect handler that initiated the interaction
 * (e.g. UnlessPaysEffectHandler for an X chosen while paying), which re-runs and reads {@code chosenXValue}. An
 * activated ability's variable source-counter cost instead resumes through
 * {@link AbilityActivationService}.
 */
@Slf4j
@Component
public class XValueChoiceInteractionHandler implements InteractionHandler<PendingInteraction.XValueChoice> {

    private final InputCompletionService inputCompletionService;
    private final AbilityActivationService abilityActivationService;
    private final ObjectProvider<AsEntersDiscardSupport> asEntersDiscardSupport;
    private final ObjectProvider<CounterAssignmentContinuation> counterAssignment;
    private final ObjectProvider<CastSessionService> castSessionService;

    @Autowired
    public XValueChoiceInteractionHandler(InputCompletionService inputCompletionService,
                                          AbilityActivationService abilityActivationService,
                                          ObjectProvider<AsEntersDiscardSupport> asEntersDiscardSupport,
                                          ObjectProvider<CounterAssignmentContinuation> counterAssignment,
                                          ObjectProvider<CastSessionService> castSessionService) {
        this.counterAssignment = counterAssignment;
        this.castSessionService = castSessionService;
        this.asEntersDiscardSupport = asEntersDiscardSupport;
        this.inputCompletionService = inputCompletionService;
        this.abilityActivationService = abilityActivationService;
    }

    @Override
    public Class<PendingInteraction.XValueChoice> handledType() {
        return PendingInteraction.XValueChoice.class;
    }

    @Override
    public Class<? extends InteractionAnswer> answerType() {
        return InteractionAnswer.NumberChosen.class;
    }

    @Override
    public void handleAnswer(GameData gameData, Player player, PendingInteraction.XValueChoice interaction,
                             InteractionAnswer answer) {
        int chosenValue = ((InteractionAnswer.NumberChosen) answer).value();
        if (!player.getId().equals(interaction.playerId())) {
            throw new IllegalStateException("Not your turn to choose");
        }

        int maxAllowed = interaction.maxValue();
        if (chosenValue < interaction.minValue() || chosenValue > maxAllowed) {
            throw new IllegalArgumentException("Value must be between " + interaction.minValue()
                    + " and " + maxAllowed);
        }

        if (interaction.castStep() != null) {
            castSessionService.getObject().answerX(gameData, player, chosenValue, interaction.castStep());
            return;
        }
        if (interaction.distribution() != null) {
            CounterAssignmentContinuation division = counterAssignment.getObject();
            division.checkAssignment(interaction.distribution(), chosenValue);
            gameData.interaction.clearAwaitingInput();
            inputCompletionService.end(gameData,
                    division.assign(gameData, player, chosenValue, interaction.distribution()));
            return;
        }
        if (gameData.pendingActivation != null && player.getId().equals(gameData.pendingActivation.playerId())) {
            abilityActivationService.handleCounterCostXChosen(gameData, player, chosenValue);
            return;
        }
        if (interaction.graveyardCastAbility() != null) {
            var ability = interaction.graveyardCastAbility();
            if (ability.effects().stream().noneMatch(AsEntersDiscardEntry.class::isInstance)) {
                throw new IllegalStateException("An X choice for an unknown ability: " + ability);
            }
            asEntersDiscardSupport.getObject().handleCount(gameData, player, ability, chosenValue);
            return;
        }

        // Store chosen value for the effect handler to use on re-entry
        gameData.chosenXValue = chosenValue;
        gameData.interaction.clearAwaitingInput();

        // Resume the parked effect and publish only after SBA/auto-pass reach a stable point.
        inputCompletionService.sbaProcessMayAbilitiesThenAutoPass(gameData);
    }
}
