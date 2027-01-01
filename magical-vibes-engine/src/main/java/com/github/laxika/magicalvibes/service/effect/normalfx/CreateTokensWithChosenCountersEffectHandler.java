package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokensWithChosenCountersEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class CreateTokensWithChosenCountersEffectHandler implements NormalEffectHandlerBean, GoesOnAfterCreation {

    private final GameQueryService gameQueryService;
    private final PlayerInputService playerInputService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return CreateTokensWithChosenCountersEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        CreateTokenEffectHandler.createThenGoOn(entry,
                ((CreateTokensWithChosenCountersEffect) effect).tokenTemplate(), effect);
    }

    @Override
    public void goOnAfterCreation(GameData gameData, StackEntry entry, CardEffect effect, List<UUID> createdIds) {
        List<UUID> createdTokenIds = createdIds.stream()
                .filter(tokenId -> gameQueryService.findPermanentById(gameData, tokenId) != null)
                .toList();
        if (!createdTokenIds.isEmpty()) {
            playerInputService.beginCreateTokenCounterChoice(
                    gameData, entry.getControllerId(), entry.getCard(), createdTokenIds,
                    ((CreateTokensWithChosenCountersEffect) effect).counterTypes());
        }
    }
}
