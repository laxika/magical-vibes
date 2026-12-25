package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/** "Put a card (or two cards) your opponents own from exile into their owners' graveyards." */
@Component
@RequiredArgsConstructor
public class OpponentsExiledCardsSupport {

    private final GraveyardService graveyardService;
    private final GameLogService gameLogService;

    /**
     * The cards {@code controllerId} may pick when choosing {@code count} of them: each face-up card an opponent owns,
     * and each face-down pile (what exiled the cards and when) as up to {@code count} indistinguishable picks, whose
     * cards are chosen at random from the pile when the answer comes (2015-08-25 ruling).
     */
    public static List<Card> offer(GameData gameData, UUID controllerId, int count) {
        List<Card> offered = new ArrayList<>();
        synchronized (gameData.exiledCards) {
            List<ExiledCardEntry> faceDownOffered = new ArrayList<>();
            for (ExiledCardEntry exiled : gameData.exiledCards) {
                if (!gameData.playerIds.contains(exiled.ownerId()) || controllerId.equals(exiled.ownerId())) {
                    continue;
                }
                if (exiled.faceDown()) {
                    if (faceDownOffered.stream().filter(other -> samePile(other, exiled)).count() >= count) {
                        continue;
                    }
                    faceDownOffered.add(exiled);
                }
                offered.add(exiled.card());
            }
        }
        return offered;
    }

    /**
     * Moves the picked cards of {@link #offer} together, each into its owner's graveyard. A face-down pick names only
     * its pile: the card that moves is chosen at random from it, two picks of one pile taking two different cards.
     */
    public void putIntoGraveyards(GameData gameData, Player player, List<UUID> pickedIds) {
        List<ExiledCardEntry> moving = new ArrayList<>();
        for (UUID pickedId : pickedIds) {
            ExiledCardEntry pick = gameData.findExiledCard(pickedId);
            moving.add(pick.faceDown() ? randomOfPile(gameData, pick, moving) : pick);
        }
        gameData.rulesEvents.together(() -> {
            for (ExiledCardEntry exiled : moving) {
                gameData.removeFromExile(exiled.card().getId());
                graveyardService.addCardToGraveyard(gameData, exiled.ownerId(), exiled.card(), Zone.EXILE);
                gameLogService.append(gameData, GameLog.textCardText(
                        player.getUsername() + " puts ", exiled.card(), " from exile into its owner's graveyard."));
            }
        });
    }

    private static ExiledCardEntry randomOfPile(GameData gameData, ExiledCardEntry pick, List<ExiledCardEntry> taken) {
        synchronized (gameData.exiledCards) {
            List<ExiledCardEntry> pile = gameData.exiledCards.stream()
                    .filter(exiled -> samePile(pick, exiled))
                    .filter(exiled -> taken.stream()
                            .noneMatch(other -> other.card().getId().equals(exiled.card().getId())))
                    .toList();
            return pile.get(ThreadLocalRandom.current().nextInt(pile.size()));
        }
    }

    /**
     * Face-down exiled cards are grouped by what exiled them and when (2015-08-25 ruling); cards of one group are
     * indistinguishable to the chooser.
     */
    private static boolean samePile(ExiledCardEntry a, ExiledCardEntry b) {
        return a.faceDown() && b.faceDown()
                && Objects.equals(a.ownerId(), b.ownerId())
                && Objects.equals(a.sourcePermanentId(), b.sourcePermanentId())
                && Objects.equals(a.exilerId(), b.exilerId())
                && a.exiledTurnNumber() == b.exiledTurnNumber()
                && Objects.equals(a.abilityLink(), b.abilityLink());
    }
}
