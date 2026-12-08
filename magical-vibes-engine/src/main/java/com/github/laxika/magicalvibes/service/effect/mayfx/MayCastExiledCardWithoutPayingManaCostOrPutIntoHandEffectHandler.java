package com.github.laxika.magicalvibes.service.effect.mayfx;

import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.MayCastExiledCardWithoutPayingManaCostOrPutIntoHandEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.normalfx.ExileFreeCastSupport;
import com.github.laxika.magicalvibes.service.input.InputCompletionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MayCastExiledCardWithoutPayingManaCostOrPutIntoHandEffectHandler
        implements MayEffectHandlerBean {

    private final ExileFreeCastSupport exileFreeCastSupport;
    private final GameLogService gameLogService;
    private final InputCompletionService inputCompletionService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return MayCastExiledCardWithoutPayingManaCostOrPutIntoHandEffect.class;
    }

    @Override
    public void handle(GameData gameData, Player player, boolean accepted, PendingMayAbility ability) {
        if (accepted && ability.targetCardId() != null) {
            Integer maxManaValue = ability.effects().stream()
                    .filter(MayCastExiledCardWithoutPayingManaCostOrPutIntoHandEffect.class::isInstance)
                    .map(MayCastExiledCardWithoutPayingManaCostOrPutIntoHandEffect.class::cast)
                    .map(MayCastExiledCardWithoutPayingManaCostOrPutIntoHandEffect::maxManaValue)
                    .filter(java.util.Objects::nonNull).findFirst().orElse(null);
            exileFreeCastSupport.castWithManaValueLimit(gameData, player, ability.targetCardId(), maxManaValue);
            return;
        }

        ExiledCardEntry exiled = ability.targetCardId() == null
                ? null : gameData.findExiledCard(ability.targetCardId());
        if (exiled != null) {
            exileFreeCastSupport.returnExiledCardToHand(gameData, exiled.card().getId());
            // A card exiled face down goes to the hand unrevealed, so the log every player reads doesn't name it
            // (CR 406.3).
            gameLogService.append(gameData, exiled.faceDown()
                    ? GameLog.text(player.getUsername()
                            + " declines to cast the face-down card and puts it into their hand.")
                    : GameLog.builder()
                            .text(player.getUsername() + " declines to cast ").card(exiled.card())
                            .text(" and puts it into their hand.")
                            .build());
        }
        inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
    }
}
