package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.TriggeredAbilityQueueService;
import com.github.laxika.magicalvibes.service.battlefield.ETBTokenTargetService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.trigger.TriggerTargetCollector;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

/**
 * The modes of a modal triggered ability, chosen one at a time as it goes on the stack (CR 603.3c): each pick asks for
 * the next until the ability has as many modes as it may, or "Done" ends a variable count; the chosen modes then put
 * the ability on the stack and the next queued trigger's target or mode is asked.
 */
@Component
@RequiredArgsConstructor
public class TriggeredModalChoiceContinuation implements ListChoiceContinuation<ChoiceContext.TriggeredModalChoice> {

    private final TriggerTargetCollector triggerTargetCollector;
    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final PlayerInputService playerInputService;
    private final TriggeredAbilityQueueService triggeredAbilityQueueService;
    private final ETBTokenTargetService etbTokenTargetService;

    @Override
    public Set<Class<? extends ChoiceContext.TriggeredModalChoice>> contextTypes() {
        return Set.of(ChoiceContext.TriggeredModalChoice.class);
    }

    /**
     * Refuses "no mode" once a mode is chosen or for a mandatory ability, "Done" before the required count, and a mode
     * that has no legal target now or was already chosen (CR 603.3c, 700.2d): the board may have changed since the
     * prompt listed it.
     */
    @Override
    public void validate(GameData gameData, Player player, ChoiceContext.TriggeredModalChoice ctx,
            ListAnswer answer) {
        String chosenLabel = answer.key();
        if (ChooseOneEffect.NO_MODE_LABEL.equals(chosenLabel)) {
            if (!ctx.effect().optional() || !ctx.chosenModes().isEmpty()) {
                throw new IllegalArgumentException("Invalid mode: " + chosenLabel);
            }
            return;
        }
        if (ChooseOneEffect.FINISH_MODE_SELECTION.equals(chosenLabel)) {
            if (!ctx.effect().variableModeCount()
                    || ctx.chosenModes().size() < ctx.effect().choicesRequired()) {
                throw new IllegalArgumentException("Invalid mode: " + chosenLabel);
            }
            return;
        }
        ChooseOneEffect.ChooseOneOption chosen = optionLabelled(ctx, chosenLabel);
        if (!triggerTargetCollector.hasLegalModeTargets(gameData, chosen, ctx.controllerId(), ctx.sourceCard())) {
            throw new IllegalArgumentException("Mode has no legal target: " + chosenLabel);
        }
        if (!ctx.effect().modesMayRepeat() && ctx.chosenModes().contains(chosen)) {
            throw new IllegalArgumentException("Mode already chosen: " + chosenLabel);
        }
        if (ctx.consumeModes()) {
            Permanent source = gameQueryService.findPermanentById(gameData, ctx.sourcePermanentId());
            if (source != null && source.getChosenModeLabels().contains(chosenLabel)) {
                throw new IllegalArgumentException("Mode already chosen: " + chosenLabel);
            }
        }
    }

    /**
     * Ends with nothing while the next mode is asked or the next queued trigger's choice is open; "no mode" and a
     * finished ability with nothing more to ask end as the default does.
     */
    @Override
    public Epilogue apply(GameData gameData, Player player, ChoiceContext.TriggeredModalChoice ctx,
            ListAnswer answer) {
        String chosenLabel = answer.key();
        if (ChooseOneEffect.NO_MODE_LABEL.equals(chosenLabel)) {
            return Epilogue.MAY_THEN_AUTO_PASS;
        }
        List<ChooseOneEffect.ChooseOneOption> chosenModes = new ArrayList<>(ctx.chosenModes());
        if (!ChooseOneEffect.FINISH_MODE_SELECTION.equals(chosenLabel)) {
            chosenModes.add(optionLabelled(ctx, chosenLabel));
        }
        boolean selectionComplete = ChooseOneEffect.FINISH_MODE_SELECTION.equals(chosenLabel)
                || chosenModes.size() >= ctx.effect().choicesMax();
        if (!selectionComplete) {
            playerInputService.beginTriggeredModalChoice(gameData, ctx.controllerId(), ctx.sourceCard(),
                    ctx.effect(), ctx.sourcePermanentId(), ctx.modesResetEachTurn(), ctx.consumeModes(),
                    chosenModes, ctx.triggeringCardId(), ctx.attackedTargetId(), ctx.triggeringPermanentId(),
                    ctx.rememberLastChosenMode(), ctx.triggerRecord());
            return Epilogue.NONE;
        }
        if (ctx.consumeModes() || ctx.modesResetEachTurn()) {
            Permanent source = gameQueryService.findPermanentById(gameData, ctx.sourcePermanentId());
            if (source != null) {
                if (ctx.consumeModes()) {
                    chosenModes.forEach(mode -> source.getChosenModeLabels().add(mode.label()));
                } else {
                    chosenModes.forEach(mode -> source.getChosenModeLabelsThisTurn().add(mode.label()));
                }
            }
        }
        if (ctx.rememberLastChosenMode()) {
            Permanent source = gameQueryService.findPermanentById(gameData, ctx.sourcePermanentId());
            if (source != null && chosenModes.size() == 1) {
                source.setChosenMode(chosenModes.getFirst().label());
            }
        }
        gameLogService.append(gameData, GameLog.textCardText(
                player.getUsername() + " chooses "
                        + chosenModes.stream().map(ChooseOneEffect.ChooseOneOption::label).toList()
                        + " for ", ctx.sourceCard(), "."));
        // CR 608.2c: the chosen modes are followed in the order written on the card, not the order picked.
        List<ChooseOneEffect.ChooseOneOption> modesInPrintedOrder = new ArrayList<>(chosenModes);
        modesInPrintedOrder.sort(Comparator.comparingInt(mode -> ctx.effect().options().indexOf(mode)));
        triggeredAbilityQueueService.queueChosenTriggeredModalTrigger(gameData, ctx.sourceCard(), ctx.controllerId(),
                ctx.sourcePermanentId(), modesInPrintedOrder, ctx.attackedTargetId(), ctx.triggerRecord());

        if (gameData.hasPendingInteraction(PermanentChoiceContext.ETBTokenMultiTargetTrigger.class)) {
            etbTokenTargetService.processNextETBTokenMultiTargetTrigger(gameData);
        } else if (gameData.hasPendingInteraction(PermanentChoiceContext.EntersTriggerTarget.class)) {
            triggeredAbilityQueueService.processNextEntersTriggerTarget(gameData);
        } else if (gameData.hasPendingInteraction(PermanentChoiceContext.AttackTriggerTarget.class)) {
            // The chosen mode's target of an ability about an attack or a damaged player, chosen before the next
            // ability's mode (CR 603.3c, 603.3d).
            triggeredAbilityQueueService.processNextAttackTriggerTarget(gameData);
        } else if (gameData.hasPendingInteraction(PermanentChoiceContext.SpellGraveyardTargetTrigger.class)) {
            triggeredAbilityQueueService.processNextSpellGraveyardTargetTrigger(gameData);
        } else if (gameData.hasPendingInteraction(PermanentChoiceContext.ETBSpellTargetTrigger.class)) {
            etbTokenTargetService.processNextETBSpellTargetTrigger(gameData);
        } else if (gameData.hasPendingInteraction(PermanentChoiceContext.TriggeredModalTrigger.class)) {
            triggeredAbilityQueueService.processNextTriggeredModalTrigger(gameData);
        }
        return gameData.interaction.isAwaitingInput() ? Epilogue.NONE : Epilogue.MAY_THEN_AUTO_PASS;
    }

    private static ChooseOneEffect.ChooseOneOption optionLabelled(ChoiceContext.TriggeredModalChoice ctx,
            String label) {
        return ctx.effect().options().stream()
                .filter(o -> o.label().equals(label))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Invalid mode: " + label));
    }
}
