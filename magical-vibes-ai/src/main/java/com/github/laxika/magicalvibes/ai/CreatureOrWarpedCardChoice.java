package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;

import java.util.List;
import java.util.UUID;

/**
 * The AI's pick for a "choose a creature you control or a warped creature card you own in exile" additional
 * cast cost: the eligible object with the greatest power, since that power is what the spell scales with.
 *
 * @param objectId the chosen permanent or exiled card id
 * @param power    the power the spell will read from it (never negative)
 */
record CreatureOrWarpedCardChoice(UUID objectId, int power) {

    /** The greatest-power eligible object for {@code playerId}, or null when nothing qualifies. */
    static CreatureOrWarpedCardChoice best(GameData gameData, GameQueryService gameQueryService, UUID playerId) {
        CreatureOrWarpedCardChoice best = null;
        for (Permanent permanent : gameData.playerBattlefields.getOrDefault(playerId, List.of())) {
            if (!gameQueryService.isCreature(gameData, permanent) || gameQueryService.cantBeChosen(gameData, permanent)
                    || !playerId.equals(gameQueryService.findPermanentController(gameData, permanent.getId()))) {
                continue;
            }
            best = better(best, permanent.getId(), gameQueryService.getEffectivePower(gameData, permanent));
        }
        for (ExiledCardEntry exiled : gameData.exiledCards) {
            Card card = exiled.card();
            if (!playerId.equals(exiled.ownerId()) || exiled.faceDown()
                    || !card.hasType(CardType.CREATURE) || !gameData.isWarpedExileStay(card.getId())) {
                continue;
            }
            best = better(best, card.getId(), card.getPower() == null ? 0 : card.getPower());
        }
        return best;
    }

    private static CreatureOrWarpedCardChoice better(CreatureOrWarpedCardChoice current, UUID objectId, int power) {
        int clamped = Math.max(0, power);
        return current == null || clamped > current.power()
                ? new CreatureOrWarpedCardChoice(objectId, clamped) : current;
    }
}
