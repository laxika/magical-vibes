package com.github.laxika.magicalvibes.service.input;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.filter.TargetFilter;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.trigger.TriggerTargetLegality;
import java.util.Optional;
import java.util.UUID;
import com.github.laxika.magicalvibes.service.target.TargetabilityService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * The message for an object or player a choice of one didn't offer.
 */
@Service
@RequiredArgsConstructor
public class PermanentChoiceTriggerHandlerService {

    private final TargetabilityService targetabilityService;

    /**
     * The message for a target answer that wasn't among the offered choices: when the answer is a player
     * the trigger's source can't target, the reason (protection, hexproof, ...) is reported. Otherwise the
     * declared target filter's own error message, when it has one, follows the "Invalid permanent" text.
     */
    public String rejectedChoiceMessage(GameData gameData, PermanentChoiceContext context, UUID chosenId) {
        TriggerTargetLegality.TargetInstruction instruction =
                context instanceof PermanentChoiceContext.TriggerTargetChoice(StackEntry parked)
                        ? TriggerTargetLegality.nextInstructionOf(parked) : null;
        if (context instanceof PermanentChoiceContext.TriggerTargetChoice(StackEntry trigger)
                && gameData.playerIds.contains(chosenId)) {
            Optional<GameText> reason = targetabilityService.playerReason(gameData, chosenId,
                    targetabilityService.triggeredAbility(gameData, trigger.getCard(), trigger.getSourcePermanentId(),
                            trigger.getControllerId(), instruction.effects(), null));
            if (reason.isPresent()) {
                return reason.get().renderPublic();
            }
        }
        TargetFilter declaredFilter = instruction == null ? null : instruction.targetFilter();
        String restriction = null;
        if (declaredFilter instanceof com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter playerFilter
                && gameData.playerIds.contains(chosenId)) {
            // A player the trigger's own target restriction excludes (e.g. "target opponent").
            restriction = playerFilter.errorMessage();
        } else if (declaredFilter instanceof com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter permanentFilter
                && !gameData.playerIds.contains(chosenId)) {
            // A permanent the trigger's own target restriction excludes (e.g. "another nonland permanent").
            restriction = permanentFilter.errorMessage();
        }
        String message = "Invalid permanent: " + chosenId;
        return restriction == null ? message : message + ". " + restriction;
    }
}
