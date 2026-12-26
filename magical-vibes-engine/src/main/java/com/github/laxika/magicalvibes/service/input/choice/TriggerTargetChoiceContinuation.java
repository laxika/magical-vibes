package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.TriggeredAbilityQueueService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.trigger.StackedModalTriggerService;
import com.github.laxika.magicalvibes.service.trigger.TriggerChoiceKind;
import com.github.laxika.magicalvibes.service.trigger.TriggerChoiceService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * The target, attachment or chooser picked for a triggered ability or spell waiting at the stack door, as it is put
 * on the stack (CR 603.3d): the answer finishes the parked ability (or records the choice on the stacked object) and
 * ends, and the ending begins the next choice.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TriggerTargetChoiceContinuation implements PermanentChoiceContinuation<PermanentChoiceContext> {

    private final ChosenTargetNames chosenTargetNames;
    private final TriggeredAbilityQueueService triggeredAbilityQueueService;
    private final TriggerChoiceService triggerChoiceService;
    private final StackedModalTriggerService stackedModalTriggerService;
    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;

    @Override
    public Set<Class<? extends PermanentChoiceContext>> contextTypes() {
        return Set.of(PermanentChoiceContext.TriggerTargetChoice.class,
                PermanentChoiceContext.DayNightTransformAttachment.class,
                PermanentChoiceContext.StackedModalTriggerTarget.class,
                PermanentChoiceContext.ModeChoosingOpponent.class);
    }

    /**
     * Refuses, for "any target of an opponent's choice" (Karplusan Minotaur), a chooser who is the ability's controller
     * or no longer in the game.
     */
    @Override
    public void validate(GameData gameData, Player player, PermanentChoiceContext context, UUID chosenId) {
        if (context instanceof PermanentChoiceContext.TriggerTargetChoice(StackEntry trigger)
                && TriggerChoiceKind.of(trigger) == TriggerChoiceKind.CHOOSER
                && (chosenId.equals(trigger.getControllerId()) || !gameData.orderedPlayerIds.contains(chosenId))) {
            throw new IllegalStateException("Invalid player choice");
        }
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, PermanentChoiceContext context, UUID chosenId) {
        return switch (context) {
            case PermanentChoiceContext.TriggerTargetChoice(StackEntry trigger) -> {
                if (TriggerChoiceKind.of(trigger) == TriggerChoiceKind.CHOOSER) {
                    triggerChoiceService.chooseChooser(gameData, trigger, chosenId);
                } else {
                    triggerChoiceService.chooseTargets(gameData, trigger, List.of(chosenId));
                }
                yield Epilogue.FINISH;
            }
            case PermanentChoiceContext.DayNightTransformAttachment dnta -> {
                attachDayNightAura(gameData, chosenId, dnta);
                // Each is attached as it transforms, before a resolution that transformed several goes on.
                triggeredAbilityQueueService.processNextDayNightTriggerTarget(gameData);
                yield endUnlessAsking(gameData);
            }
            case PermanentChoiceContext.StackedModalTriggerTarget stackedModalTarget -> {
                stackedModalTriggerService.recordTargetChosen(gameData, chosenId, stackedModalTarget);
                yield Epilogue.FINISH;
            }
            case PermanentChoiceContext.ModeChoosingOpponent modeChoosingOpponent -> {
                stackedModalTriggerService.recordModeChooser(gameData, chosenId, modeChoosingOpponent);
                yield Epilogue.FINISH;
            }
            default -> throw new IllegalStateException("Not a trigger target choice: " + context);
        };
    }

    /** The ending of an answer that went on to its next step: none when that asks a player. */
    private static Epilogue endUnlessAsking(GameData gameData) {
        return gameData.interaction.isAwaitingInput() ? Epilogue.NONE : Epilogue.FINISH;
    }

    /** Attaches an Aura that enchants a player to the chosen player as day and night transform it. */
    private void attachDayNightAura(GameData gameData, UUID chosenId,
                                    PermanentChoiceContext.DayNightTransformAttachment dnta) {
        Permanent permanent = gameQueryService.findPermanentById(gameData, dnta.permanentId());
        if (permanent != null && permanent.getCard().isAura() && permanent.getCard().isEnchantPlayer()) {
            permanent.setAttachedTo(chosenId);
            permanent.setTimestamp(gameData.nextTimestamp());
            gameLogService.append(gameData, GameLog.builder().card(permanent.getCard()).text(" attaches to ")
                    .text(chosenTargetNames.of(gameData, chosenId)).text(".").build());
        }
    }
}
