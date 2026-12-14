package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.FightTargetsEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class FightTargetsEffectHandler implements NormalEffectHandlerBean {

    private final FightSupport fightSupport;
    private final GameQueryService gameQueryService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return FightTargetsEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (FightTargetsEffect) effect;

        int firstTargetGroup = firstTargetGroup(entry, e);
        int secondTargetGroup = secondTargetGroup(entry, e);
        if (e.useBoundTargetGroupAndNext()) {
            int boundTargetGroup = boundTargetGroup(entry, e);
            if (boundTargetGroup < 0) {
                return;
            }
            firstTargetGroup = boundTargetGroup;
            secondTargetGroup = boundTargetGroup + 1;
        }

        List<UUID> firstGroup = entry.targetsForGroup(firstTargetGroup);
        List<UUID> secondGroup = entry.targetsForGroup(secondTargetGroup);
        if (firstGroup.isEmpty() || secondGroup.isEmpty()) {
            return; // Optional target not chosen ("up to one") — no fight happens
        }

        fightSupport.fight(gameData, entry,
                gameQueryService.findPermanentById(gameData, firstGroup.getFirst()),
                gameQueryService.findPermanentById(gameData, secondGroup.getFirst()));
    }

    private int firstTargetGroup(StackEntry entry, FightTargetsEffect effect) {
        if (effect.firstTargetGroup() >= 0) {
            return effect.firstTargetGroup();
        }
        return boundTargetGroup(entry, effect);
    }

    private int secondTargetGroup(StackEntry entry, FightTargetsEffect effect) {
        if (effect.secondTargetGroup() >= 0) {
            return effect.secondTargetGroup();
        }
        int firstGroup = boundTargetGroup(entry, effect);
        return firstGroup < 0 ? -1 : firstGroup + 1;
    }

    private int boundTargetGroup(StackEntry entry, FightTargetsEffect effect) {
        var targetingCard = entry.getTargetingCard();
        return targetingCard == null ? -1 : targetingCard.getEffectTargetIndex(effect);
    }
}
