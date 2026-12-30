package com.github.laxika.magicalvibes.service.outcome;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.DepartureIntent;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.ReplaceControllerLossWithGameResetEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.DrawService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.StaticAbilitiesInForce.InForce;
import com.github.laxika.magicalvibes.service.effect.normalfx.LifeSupport;
import com.github.laxika.magicalvibes.service.library.LibraryShuffleHelper;
import com.github.laxika.magicalvibes.service.library.ZoneToLibraryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Lich's Mirror's loss replacement (CR 603/104): if a player who controls a permanent with
 * {@link ReplaceControllerLossWithGameResetEffect} would lose the game, instead they shuffle their
 * hand, their graveyard, and all permanents they own into their library, then draw seven cards and
 * their life total becomes 20.
 *
 * <p>Every {@link LossReason} is replaceable here — the enum's constants are exactly the four
 * events the official ruling lists ("as a state-based action for having 0 or less life … for
 * having tried to draw a card from an empty library … for having ten or more poison counters …
 * because an ability (such as the one from Immortal Coil) states that you do so").
 *
 * <p>The source permanent is itself owned by that player, so it is shuffled away as part of the
 * reset — the replacement can only fire once. Poison counters are intentionally left untouched
 * (per the ruling): a player saved from a ten-poison loss loses again at the next state-based
 * check because the Mirror is now gone.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class GameResetLossReplacer implements LossReplacer {

    private static final int RESET_HAND_SIZE = 7;
    private static final int RESET_LIFE_TOTAL = 20;

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final ZoneToLibraryService zoneToLibraryService;
    private final LifeSupport lifeSupport;
    @Autowired
    @Lazy
    private DrawService drawService;

    /**
     * The first Mirror only: every Mirror's reset is the same event (the reset never moves the Mirror for being its
     * source), so several give the player no choice that matters.
     */
    @Override
    public List<Permanent> sources(GameData gameData, UUID losingPlayerId, LossReason reason) {
        return gameQueryService.staticAbilitiesInForce()
                .controlledBy(gameData, losingPlayerId, ReplaceControllerLossWithGameResetEffect.class).stream()
                .map(InForce::permanent)
                .filter(Objects::nonNull)
                .limit(1)
                .toList();
    }

    @Override
    public boolean replace(GameData gameData, UUID losingPlayerId, Permanent mirror, LossReason reason) {
        if (masterySurvivesReset(gameData, losingPlayerId)
                && LossReplacer.askBeforeLifeTotal(lifeSupport, gameData, losingPlayerId, reason, RESET_LIFE_TOTAL,
                mirror)) {
            return true;
        }

        String playerName = gameData.playerIdToName.get(losingPlayerId);
        GameText mirrorName = GameText.of(FaceDownVisibility.ref(gameData, mirror));
        gameLogService.append(gameData, GameLog.builder().text(playerName + " would lose the game — ").text(mirrorName)
                .text(" resets the game instead.").build());
        log.info("Game {} - {} loss ({}) replaced by {}", gameData.id, playerName, reason, mirrorName);

        List<Card> library = gameData.playerDecks.computeIfAbsent(
                losingPlayerId, id -> Collections.synchronizedList(new ArrayList<>()));

        zoneToLibraryService.moveOwnedPermanentsIntoLibraries(gameData, List.of(losingPlayerId));
        zoneToLibraryService.moveHandAndGraveyardIntoLibrary(gameData, losingPlayerId);

        LibraryShuffleHelper.shuffleLibrary(gameData, losingPlayerId);

        // A prior empty-library draw put this player in the loss set; clearing it stops the
        // subsequent state-based check from finishing the game after the reset. If one of the
        // seven draws below still can't be completed, drawCards puts them straight back.
        gameData.playersAttemptedDrawFromEmptyLibrary.remove(losingPlayerId);

        int drawn = drawCards(gameData, losingPlayerId, library);

        // CR 119.5: the total *becomes* 20 by gaining or losing exactly that much life, so this
        // goes through LifeSupport rather than writing playerLifeTotals — "other cards that
        // interact with life gain or life loss will interact with this effect accordingly", and a
        // player who can't gain life keeps their old total and loses at the next check.
        lifeSupport.applySetLifeTotal(gameData, losingPlayerId, RESET_LIFE_TOTAL);

        gameLogService.append(gameData, GameLog.text(
                playerName + " draws " + drawn + (drawn == 1 ? " card" : " cards")
                        + " and their life total becomes " + gameData.getLife(losingPlayerId) + "."));
        return true;
    }

    /**
     * Whether the Lich's Duel Mastery whose sacrifice would replace the reset's life loss stays on the battlefield
     * through the reset: one the player owns is shuffled into their library before their life total changes.
     */
    private boolean masterySurvivesReset(GameData gameData, UUID playerId) {
        DepartureIntent sacrifice = lifeSupport.lifeLossSacrifice(gameData, playerId);
        return sacrifice != null
                && !playerId.equals(gameData.stolenCreatures.getOrDefault(sacrifice.permanentId(), playerId));
    }

    /**
     * Draws up to seven cards, stopping at the first draw that can't be completed.
     *
     * <p>A failed draw re-arms the empty-library loss (CR 704.5b) instead of being silently
     * skipped: per the ruling, a player whose owned permanents plus hand, graveyard and library
     * come to fewer than seven cards "will be unable to complete at least one of those draws and
     * will lose the game the next time state-based actions are checked".
     *
     * @return how many cards were actually drawn
     */
    private int drawCards(GameData gameData, UUID playerId, List<Card> library) {
        for (int drawn = 0; drawn < RESET_HAND_SIZE; drawn++) {
            if (library.isEmpty()) {
                gameData.playersAttemptedDrawFromEmptyLibrary.add(playerId);
                gameLogService.append(gameData, GameLog.text(
                        gameData.playerIdToName.get(playerId) + " has no cards to draw."));
                return drawn;
            }
            drawService.resolveDrawCard(gameData, playerId);
        }
        return RESET_HAND_SIZE;
    }
}
