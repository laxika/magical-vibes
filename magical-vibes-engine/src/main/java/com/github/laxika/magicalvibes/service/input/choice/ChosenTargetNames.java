package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/** How the log names a target chosen for an ability. */
@Component
@RequiredArgsConstructor
public class ChosenTargetNames {

    private final GameQueryService gameQueryService;

    /**
     * The target {@code targetId} as the log names it: a face-down one, or a card exiled face down, only to the players
     * who may look at it (CR 708.5, 406.3).
     */
    public GameText of(GameData gameData, UUID targetId) {
        String playerName = gameData.playerIdToName.get(targetId);
        if (playerName != null) return GameText.plain(playerName);

        for (StackEntry se : gameData.stack) {
            if (se.isIdentifiedBy(targetId)) return GameText.of(FaceDownVisibility.descriptionRef(gameData, se));
        }

        for (UUID pid : gameData.orderedPlayerIds) {
            List<Permanent> battlefield = gameData.playerBattlefields.get(pid);
            if (battlefield == null) continue;
            for (Permanent p : battlefield) {
                if (p.getId().equals(targetId)) return GameText.of(FaceDownVisibility.ref(gameData, p));
            }
        }

        Card graveyardCard = gameQueryService.findCardInGraveyardById(gameData, targetId);
        if (graveyardCard != null) return GameText.plain(graveyardCard.getName());

        Card exiledCard = gameQueryService.findCardInExileById(gameData, targetId);
        if (exiledCard != null) return GameText.of(FaceDownVisibility.exiledRef(gameData, exiledCard.getId()));

        return GameText.plain(targetId.toString());
    }
}
