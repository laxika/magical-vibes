package com.github.laxika.magicalvibes.service.input;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.effect.ChoosePlayerOnEnterEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.AsEntersPlayerChoiceSupport;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * The as-enters player choice ({@code ChoosePlayerOnEnterEffect}) answered by choosing players: checking the answer,
 * recording the chosen players on the entering permanent and going on with its entry abilities. Shared by the
 * permanent choice continuation that answers it with one player and the multi-permanent choice that answers it with
 * several.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PermanentChoiceBattlefieldHandlerService {

    private final InputCompletionService inputCompletionService;

    private final GameQueryService gameQueryService;

    private final BattlefieldEntryService battlefieldEntryService;

    private final GameLogService gameLogService;

    /**
     * Checks an answer to an as-enters player choice ({@code ChoosePlayerOnEnterEffect}) without changing anything:
     * exactly as many different players as the effect names, each one it may choose. A multi-player prompt is
     * checked with this before its input is cleared, so a wrong answer leaves the choice awaited.
     *
     * @return the entering permanent's player-choice effect
     * @throws IllegalStateException when the entering permanent is gone or the answer is not a legal choice
     */
    public ChoosePlayerOnEnterEffect validateChosenPlayersAsEnter(GameData gameData, List<UUID> chosenPlayerIds,
                                                                  PermanentChoiceContext.ChoosePlayerAsEnter context) {
        Permanent entering = gameQueryService.findPermanentById(gameData, context.enteringPermanentId());
        if (entering == null) {
            throw new IllegalStateException("Entering permanent no longer exists");
        }
        ChoosePlayerOnEnterEffect choice = AsEntersPlayerChoiceSupport.find(entering);
        if (choice == null) {
            throw new IllegalStateException("Entering permanent has no player to choose");
        }
        List<UUID> candidates = AsEntersPlayerChoiceSupport.candidates(gameData, context.controllerId(), choice);
        if (chosenPlayerIds == null || chosenPlayerIds.size() != choice.playerCount()
                || chosenPlayerIds.stream().distinct().count() != chosenPlayerIds.size()
                || !candidates.containsAll(chosenPlayerIds)) {
            throw new IllegalStateException(choice.opponentsOnly()
                    ? "Choose " + choice.playerCount() + " different opponent(s)"
                    : "Choose " + choice.playerCount() + " different player(s)");
        }
        return choice;
    }

    /**
     * The answer to an as-enters player choice ({@code ChoosePlayerOnEnterEffect}) made by choosing several players:
     * {@link #recordChosenPlayersAsEnter}, then the answer ends with state-based actions unless the entry asked
     * something more.
     */
    public void handleChoosePlayersAsEnter(GameData gameData, List<UUID> chosenPlayerIds,
                                           PermanentChoiceContext.ChoosePlayerAsEnter context) {
        recordChosenPlayersAsEnter(gameData, chosenPlayerIds, context);
        if (!gameData.interaction.isAwaitingInput()) {
            inputCompletionService.sbaProcessMayAbilitiesThenAutoPass(gameData);
        }
    }

    /**
     * Records the chosen players of an as-enters player choice ({@code ChoosePlayerOnEnterEffect}) on the entering
     * permanent, announces a choice that isn't secret, and goes on with its entry abilities. The caller ends the
     * answer.
     */
    public void recordChosenPlayersAsEnter(GameData gameData, List<UUID> chosenPlayerIds,
                                           PermanentChoiceContext.ChoosePlayerAsEnter context) {
        ChoosePlayerOnEnterEffect choice = validateChosenPlayersAsEnter(gameData, chosenPlayerIds, context);
        Permanent entering = gameQueryService.findPermanentById(gameData, context.enteringPermanentId());

        entering.recordAsEntersPlayerChoice(context.controllerId(), chosenPlayerIds);
        List<String> chosenNames = chosenPlayerIds.stream().map(gameData.playerIdToName::get).toList();
        if (!choice.secret()) {
            gameLogService.append(gameData, GameLog.cardThen(entering.getCard(),
                    " chooses " + String.join(" and ", chosenNames) + "."));
        }
        log.info("Game {} - {} chooses {}", gameData.id, entering.getCard().getName(), chosenNames);
        // What the entering permanent notes from the chosen opponent (Favored Enemy) is noted now.
        battlefieldEntryService.beginPlayerChoiceAsEnters(gameData, context.controllerId(), context.card(),
                entering, context.targetId(), context.wasCastFromHand(), context.etbMode(), context.xValue(),
                context.kicked(), context.targetIds(), context.repeatedAdditionalCosts(),
                context.convokeCreatureIds());

        battlefieldEntryService.processCreatureETBEffects(
                gameData, context.controllerId(), context.card(), context.targetId(), context.wasCastFromHand(),
                context.etbMode(), context.xValue(), context.kicked(), context.targetIds(),
                context.repeatedAdditionalCosts(), context.convokeCreatureIds());
    }
}
