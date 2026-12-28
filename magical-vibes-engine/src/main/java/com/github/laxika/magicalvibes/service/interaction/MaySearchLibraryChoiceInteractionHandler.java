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
 * "[Player] may search their library" and "search your library and/or graveyard", asked by the search
 * ({@link SearchLibraryEffect#mayChooseToSearch}, {@link SearchLibraryEffect#andOrIn}) only of a player who can search
 * the library: yes makes the search the resolution's next step, where finding nothing still counts (CR 701.23b); no goes
 * on without searching or shuffling the library, with the search of the other zones if there are any.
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
        boolean searches = ((InteractionAnswer.MayAbilityChosen) answer).accepted();
        if (!searches) {
            gameLogService.append(gameData, GameLog.text(
                    gameData.playerIdToName.get(interaction.playerId()) + " chooses not to search their library."));
        }
        SearchLibraryEffect next = searches ? interaction.search().chosen() : interaction.search().declined();
        if (next != null) {
            gameData.pendingEffectResolutionEntry.insertEffectsToResolve(gameData.pendingEffectResolutionIndex,
                    List.of(next));
        }
        inputCompletionService.finish(gameData);
    }
}
