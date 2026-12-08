package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.SubstituteTokenInstructions;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfChosenCreatureEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Resolves Esix's non-targeting creature choice and reuses the shared token-copy pipeline. */
@Component
@RequiredArgsConstructor
public class CreateTokenCopyOfChosenCreatureEffectHandler implements NormalEffectHandlerBean {

    private final CreateTokenCopyOfTargetPermanentEffectHandler tokenCopyHandler;
    private final GameLogService gameLogService;
    private final GameQueryService gameQueryService;
    private final PlayerInputService playerInputService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return CreateTokenCopyOfChosenCreatureEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        resolveFor(gameData, entry, (CreateTokenCopyOfChosenCreatureEffect) effect, entry.getControllerId(),
                SubstituteTokenInstructions.NONE);
    }

    /**
     * Esix's replacement: {@code tokenControllerId}, the player who would have created the replaced tokens, chooses
     * the creature and creates the copies, with the replaced creation's {@code instructions}.
     */
    public void resolveFor(GameData gameData, StackEntry entry, CreateTokenCopyOfChosenCreatureEffect copyEffect,
                           UUID tokenControllerId, SubstituteTokenInstructions instructions) {
        List<UUID> creatureIds = creatureIds(gameData, copyEffect.excludedPermanentId());
        if (creatureIds.isEmpty() || copyEffect.amount() <= 0) {
            gameLogService.append(gameData, GameLog.cardThen(entry.getCard(),
                    " resolves but there is no other creature to copy."));
            return;
        }

        gameData.interaction.setPermanentChoiceContext(new PermanentChoiceContext.EsixCreatureChoice(
                tokenControllerId, entry.getCard(), entry, copyEffect.amount(),
                copyEffect.excludedPermanentId(), instructions));
        playerInputService.beginPermanentChoice(gameData, tokenControllerId, creatureIds,
                GameText.builder().ref(FaceDownVisibility.ref(gameData, entry))
                        .text(" — Choose a creature other than Esix to copy.").build());
    }

    public void completeChoice(GameData gameData, UUID permanentId,
                               PermanentChoiceContext.EsixCreatureChoice context) {
        if (!creatureIds(gameData, context.excludedPermanentId()).contains(permanentId)) {
            return;
        }
        Permanent chosen = gameQueryService.findPermanentById(gameData, permanentId);
        tokenCopyHandler.createSubstitutes(gameData, context.resolvingEntry(), chosen, context.amount(),
                context.controllerId(), context.instructions());
    }

    private List<UUID> creatureIds(GameData gameData, UUID excludedPermanentId) {
        List<UUID> ids = new ArrayList<>();
        for (UUID playerId : gameData.orderedPlayerIds) {
            for (Permanent permanent : gameData.playerBattlefields.getOrDefault(playerId, List.of())) {
                if (!permanent.getId().equals(excludedPermanentId)
                        && gameQueryService.isCreature(gameData, permanent)
                        && !gameQueryService.cantBeChosen(gameData, permanent)) {
                    ids.add(permanent.getId());
                }
            }
        }
        return ids;
    }
}
