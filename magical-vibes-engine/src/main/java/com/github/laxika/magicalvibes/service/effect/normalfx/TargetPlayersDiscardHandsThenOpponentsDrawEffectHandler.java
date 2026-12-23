package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import java.util.ArrayList;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TargetPlayersDiscardHandsThenOpponentsDrawEffect;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Resolves the targeted hand discard and the resulting draws for Your Plans Mean Nothing. */
@Component
@RequiredArgsConstructor
public class TargetPlayersDiscardHandsThenOpponentsDrawEffectHandler implements NormalEffectHandlerBean {

    private final DiscardHandEffectHandler discardHandEffectHandler;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return TargetPlayersDiscardHandsThenOpponentsDrawEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        TargetPlayersDiscardHandsThenOpponentsDrawEffect discardEffect =
                (TargetPlayersDiscardHandsThenOpponentsDrawEffect) effect;
        List<UUID> targetPlayerIds = entry.targetsForEffect(discardEffect);
        if (targetPlayerIds.isEmpty()) {
            targetPlayerIds = entry.getTargetIds();
        }

        Map<UUID, Integer> discardedCounts = new LinkedHashMap<>();
        for (UUID targetPlayerId : targetPlayerIds) {
            if (!gameData.playerIds.contains(targetPlayerId)) {
                continue;
            }
            int discarded = discardHandEffectHandler.discardHand(
                    gameData, targetPlayerId, entry.getControllerId(), entry.getCard().getName());
            discardedCounts.merge(targetPlayerId, discarded, Integer::sum);
        }

        // The draws follow the discards, which may wait for their players' answers (Library of Leng).
        List<CardEffect> draws = new ArrayList<>();
        discardedCounts.forEach((playerId, discarded) -> {
            if (!playerId.equals(entry.getControllerId()) && discarded > 1) {
                draws.add(new DrawCardEffect(discarded - 1, Subjects.player(playerId)));
            }
        });
        if (discardedCounts.getOrDefault(entry.getControllerId(), 0) > 0) {
            draws.add(new DrawCardEffect(7, Subjects.you()));
        }
        if (!draws.isEmpty()) {
            entry.insertEffectsToResolve(entry.getResolvingEffectIndex() + 1, draws);
        }
    }
}
