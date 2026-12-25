package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.EachPlayerMayPutCardFromHandToBattlefieldEffect;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class EachPlayerMayPutCardFromHandToBattlefieldEffectHandler implements NormalEffectHandlerBean {

    private final EachPlayerMayPutCardFromHandToBattlefieldSupport support;
    private final SubjectResolutionService subjectResolutionService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return EachPlayerMayPutCardFromHandToBattlefieldEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        EachPlayerMayPutCardFromHandToBattlefieldEffect typedEffect =
                (EachPlayerMayPutCardFromHandToBattlefieldEffect) effect;
        List<UUID> players = typedEffect.players() != null
                ? new ArrayList<>(subjectResolutionService.players(gameData, entry, effect, typedEffect.players()))
                : typedEffect.startsWithController()
                ? controllerFirstOrder(gameData, entry.getControllerId())
                : apnapOrder(gameData);
        if (typedEffect.opponentsOnly()) {
            players.removeIf(playerId -> playerId.equals(entry.getControllerId()));
        }
        support.beginNextChoice(gameData, new CardChoiceContext.EachPlayerMayPut(players, List.of(), typedEffect,
                FaceDownVisibility.ref(gameData, entry).renderPublic(), false,
                typedEffect.startsWithController() ? entry.getControllerId() : null));
    }

    private List<UUID> apnapOrder(GameData gameData) {
        List<UUID> orderedPlayerIds = new ArrayList<>(gameData.orderedPlayerIds);
        int activeIndex = orderedPlayerIds.indexOf(gameData.activePlayerId);
        if (activeIndex <= 0) {
            return orderedPlayerIds;
        }
        List<UUID> rotated = new ArrayList<>(orderedPlayerIds.subList(activeIndex, orderedPlayerIds.size()));
        rotated.addAll(orderedPlayerIds.subList(0, activeIndex));
        return rotated;
    }

    private List<UUID> controllerFirstOrder(GameData gameData, UUID controllerId) {
        List<UUID> orderedPlayerIds = new ArrayList<>(gameData.orderedPlayerIds);
        int controllerIndex = orderedPlayerIds.indexOf(controllerId);
        if (controllerIndex <= 0) {
            return orderedPlayerIds;
        }
        List<UUID> rotated = new ArrayList<>(orderedPlayerIds.subList(controllerIndex, orderedPlayerIds.size()));
        rotated.addAll(orderedPlayerIds.subList(0, controllerIndex));
        return rotated;
    }
}
