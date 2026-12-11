package com.github.laxika.magicalvibes.service.battlefield;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.ChoosePlayerOnEnterEffect;

import java.util.List;
import java.util.UUID;

/**
 * The as-enters player choice ({@link ChoosePlayerOnEnterEffect}, CR 614.1c) every entry path reads: which players can
 * be chosen, and the choice made unasked when it is forced. {@link AsEntersInteractionService#beginPlayerChoiceAsEnters}
 * asks the rest.
 */
public final class AsEntersPlayerChoiceSupport {

    private AsEntersPlayerChoiceSupport() {
    }

    /** The face-up permanent's as-enters player choice, or {@code null}. */
    public static ChoosePlayerOnEnterEffect find(Permanent permanent) {
        if (permanent == null || permanent.isFaceDown() || permanent.getCard() == null) {
            return null;
        }
        return permanent.getCard().getStaticEffects().stream()
                .filter(ChoosePlayerOnEnterEffect.class::isInstance)
                .map(ChoosePlayerOnEnterEffect.class::cast)
                .findFirst().orElse(null);
    }

    /** The players in the game, in turn order, that {@code controllerId} can choose for {@code choice}. */
    public static List<UUID> candidates(GameData gameData, UUID controllerId, ChoosePlayerOnEnterEffect choice) {
        return gameData.orderedPlayerIds.stream()
                .filter(gameData.playerIds::contains)
                .filter(playerId -> !choice.opponentsOnly() || !playerId.equals(controllerId))
                .toList();
    }

    /** Whether the permanent has already chosen its players. */
    public static boolean isMade(Permanent permanent, ChoosePlayerOnEnterEffect choice) {
        return permanent.getChosenPlayerIds().size() >= choice.playerCount();
    }

    /**
     * Makes the permanent's as-enters player choice unasked when it has no more candidates than players to choose
     * (an opponent with one opponent): {@code true} once the choice is made, {@code false} while it still needs asking
     * or the permanent has none.
     */
    public static boolean chooseIfForced(GameData gameData, UUID controllerId, Permanent permanent) {
        ChoosePlayerOnEnterEffect choice = find(permanent);
        if (choice == null) {
            return false;
        }
        if (isMade(permanent, choice)) {
            return true;
        }
        List<UUID> candidates = candidates(gameData, controllerId, choice);
        if (candidates.size() > choice.playerCount()) {
            return false;
        }
        permanent.recordAsEntersPlayerChoice(controllerId, candidates);
        return true;
    }
}
