package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.effect.PokeyTheScallywaggEffect;
import com.github.laxika.magicalvibes.model.effect.RollWithAdvantageEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/** Produces a random twenty-sided die result. */
@Component
public class D20RollService {

    @Autowired
    private GameQueryService gameQueryService;

    @Autowired
    private CoinFlipService coinFlipService;

    public int roll() {
        return ThreadLocalRandom.current().nextInt(1, 21);
    }

    /** Rolls a d20 while applying each advantage replacement effect controlled by the player. */
    public int roll(GameData gameData, UUID rollingPlayerId) {
        return rollResult(gameData, rollingPlayerId).result();
    }

    /** Rolls a d20, retaining whether Pokey replaced it with a coin flip for trigger handling. */
    public D20RollResult rollResult(GameData gameData, UUID rollingPlayerId) {
        return rollResult(gameData, rollingPlayerId, 1);
    }

    /** Rolls {@code baseDiceCount} d20s, and any the player's extra-die effects add, and keeps the highest result. */
    public D20RollResult rollResult(GameData gameData, UUID rollingPlayerId, int baseDiceCount) {
        if (baseDiceCount < 1) {
            throw new IllegalArgumentException("At least one d20 must be rolled");
        }
        if (pokeyReplacesRoll(gameData, rollingPlayerId)) {
            // Each d20 of the roll is replaced with its own flip (Pokey ruling), and the highest is kept.
            boolean anyHeads = coinFlipService.flipCoinsWithoutPokey(gameData, rollingPlayerId, baseDiceCount).stream()
                    .anyMatch(CoinFlipService.CoinFlipResult::heads);
            return new D20RollResult(anyHeads ? 20 : 1, false);
        }
        if (gameData != null && coinFlipService != null) {
            coinFlipService.closeChoiceWindow(gameData);
        }

        int diceCount = baseDiceCount;
        if (gameData != null && rollingPlayerId != null && gameQueryService != null) {
            diceCount += gameQueryService.countPlayerControlledStaticEffects(
                    gameData, rollingPlayerId, RollWithAdvantageEffect.class);
        }

        int result = 0;
        for (int i = 0; i < diceCount; i++) {
            result = Math.max(result, roll());
        }
        return new D20RollResult(result, true);
    }

    /**
     * Has each of {@code playerIds} roll one d20, as one roll per player ("each player rolls a d20"). The rolls Pokey,
     * the Scallywagg replaces with coin flips are flipped first, before any d20 is rolled, so a Krark's Thumb choice
     * on one of those flips can still stop the resolving effect without a d20 already rolled being rolled again.
     *
     * @return the results in the order of {@code playerIds}
     */
    public List<D20RollResult> rollEach(GameData gameData, List<UUID> playerIds) {
        List<UUID> pokeyPlayers = playerIds.stream()
                .filter(playerId -> pokeyReplacesRoll(gameData, playerId))
                .toList();
        List<CoinFlipService.CoinFlipResult> flips = coinFlipService == null || gameData == null
                ? List.of() : coinFlipService.flipEachWithoutPokey(gameData, pokeyPlayers);
        List<D20RollResult> results = new ArrayList<>(playerIds.size());
        for (UUID playerId : playerIds) {
            int flipIndex = pokeyPlayers.indexOf(playerId);
            results.add(flipIndex >= 0
                    ? new D20RollResult(flips.get(flipIndex).heads() ? 20 : 1, false)
                    : new D20RollResult(roll(gameData, playerId), true));
        }
        return results;
    }

    private boolean pokeyReplacesRoll(GameData gameData, UUID rollingPlayerId) {
        return gameData != null && rollingPlayerId != null
                && gameQueryService != null && coinFlipService != null
                && gameQueryService.countPlayerControlledStaticEffects(
                        gameData, rollingPlayerId, PokeyTheScallywaggEffect.class) > 0;
    }

    public record D20RollResult(int result, boolean wasD20Roll) {
    }
}
