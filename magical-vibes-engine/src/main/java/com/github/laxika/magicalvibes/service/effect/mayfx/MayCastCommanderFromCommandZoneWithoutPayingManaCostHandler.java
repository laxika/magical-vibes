package com.github.laxika.magicalvibes.service.effect.mayfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.MayCastCommanderFromCommandZoneWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.service.input.InputCompletionService;
import com.github.laxika.magicalvibes.service.input.MayCastHandlerService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/** Handles accepting or declining Geode Golem's command-zone free-cast offer. */
@Slf4j
@Component
@RequiredArgsConstructor
public class MayCastCommanderFromCommandZoneWithoutPayingManaCostHandler implements MayEffectHandlerBean {

    private final MayCastHandlerService mayCastHandlerService;
    private final GameLogService gameLogService;
    private final InputCompletionService inputCompletionService;
    private final GameQueryService gameQueryService;
    private final CastingPermissionService castingPermissionService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return MayCastCommanderFromCommandZoneWithoutPayingManaCostEffect.class;
    }

    @Override
    public void handle(GameData gameData, Player player, boolean accepted, PendingMayAbility ability) {
        Card card = ability.sourceCard();
        if (!accepted) {
            gameLogService.append(gameData, GameLog.textCardText(
                    player.getUsername() + " declines to cast ", card, " from the command zone."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        List<Card> commandZone = gameData.playerCommandZones.get(player.getId());
        if (commandZone == null || commandZone.stream().noneMatch(c -> c.getId().equals(card.getId()))) {
            gameLogService.append(gameData, GameLog.cardThen(card,
                    " is no longer in the command zone."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        if (card.isCastOnlyFromGraveyard()
                || !gameQueryService.canCastSpellFromZone(gameData, card, Zone.COMMAND, player.getId())) {
            gameLogService.append(gameData, GameLog.cardThen(card,
                    " can't be cast from the command zone."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        // CR 608.2g, CR 601.3: a cast during this resolution is stopped by any "can't cast" that applies.
        if (!castingPermissionService.canCastDuringResolution(gameData, player.getId(), card)) {
            gameLogService.append(gameData, GameLog.cardThen(card,
                    " can't be cast right now and stays in the command zone."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        mayCastHandlerService.castCommanderThroughSession(gameData, player, card,
                MayCastCommanderFromCommandZoneWithoutPayingManaCostEffect.class);
    }
}
