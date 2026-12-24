package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.NextDamageDoublingShield;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DoubleNextDamageEffect;
import com.github.laxika.magicalvibes.service.GameLogService;

import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class DoubleNextDamageEffectHandler implements NormalEffectHandlerBean {

    private final SubjectResolutionService subjectResolutionService;
    private final DamageSourceChoiceSupport damageSourceChoiceSupport;
    private final GameLogService gameLogService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return DoubleNextDamageEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var doubling = (DoubleNextDamageEffect) effect;
        for (UUID sourceId : subjectResolutionService.damageSourceIds(gameData, entry, effect, doubling.source())) {
            gameData.addShield(new NextDamageDoublingShield(sourceId, doubling.combatOnly()));
            Card sourceCard = damageSourceChoiceSupport.sourceCard(gameData, sourceId);
            if (sourceCard != null) {
                gameData.addWaitingDamageSource(sourceId, sourceCard);
                gameLogService.append(gameData, GameLog.textCardText("The next time ", sourceCard,
                        " would deal " + (doubling.combatOnly() ? "combat " : "")
                                + "damage this turn, it deals double that damage instead."));
            }
        }
    }
}
