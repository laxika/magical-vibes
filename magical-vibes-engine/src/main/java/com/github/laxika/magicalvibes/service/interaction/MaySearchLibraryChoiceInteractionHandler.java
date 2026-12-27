package com.github.laxika.magicalvibes.service.interaction;

import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.input.InputCompletionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * "[Player] may search their library", asked by the search ({@link SearchLibraryEffect#mayChooseToSearch}) only of a
 * player who can: yes makes it the resolution's next step, where finding nothing still counts (CR 701.23b); no goes on
 * without searching or shuffling.
 */
@Component
@RequiredArgsConstructor
public class MaySearchLibraryChoiceInteractionHandler
        implements InteractionHandler<PendingInteraction.MaySearchLibraryChoice> {

    private final InputCompletionService inputCompletionService;
    private final GameLogService gameLogService;

    @Override
    public Class<PendingInteraction.MaySearchLibraryChoice> handledType() {
        return PendingInteraction.MaySearchLibraryChoice.class;
    }

    @Override
    public Class<? extends InteractionAnswer> answerType() {
        return InteractionAnswer.MayAbilityChosen.class;
    }

    @Override
    public void handleAnswer(GameData gameData, Player player, PendingInteraction.MaySearchLibraryChoice interaction,
                             InteractionAnswer answer) {
        if (!player.getId().equals(interaction.playerId())) {
            throw new IllegalStateException("Not your choice to search");
        }
        gameData.interaction.clearAwaitingInput();
        if (((InteractionAnswer.MayAbilityChosen) answer).accepted()) {
            gameData.pendingEffectResolutionEntry.insertEffectsToResolve(gameData.pendingEffectResolutionIndex,
                    List.of(interaction.search().chosen()));
        } else {
            gameLogService.append(gameData, GameLog.text(
                    gameData.playerIdToName.get(interaction.playerId()) + " chooses not to search their library."));
        }
        inputCompletionService.finish(gameData);
    }
}
