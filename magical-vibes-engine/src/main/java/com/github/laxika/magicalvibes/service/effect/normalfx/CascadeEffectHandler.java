package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.amount.TargetSpellManaValue;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CascadeEffect;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Resolves {@link CascadeEffect} as its steps, for the mana value of the spell that has cascade. */
@Component
@RequiredArgsConstructor
public class CascadeEffectHandler implements NormalEffectHandlerBean {

    private final AmountEvaluationService amountEvaluationService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return CascadeEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        // A cascade granted by a cast trigger compares with the triggering spell's mana value, as it last existed on the
        // stack once it has left (CR 608.2h); a spell's own cascade with its own (CR 702.85a).
        int manaValue = entry.getTriggeringCardId() != null
                ? amountEvaluationService.evaluate(gameData, new TargetSpellManaValue(),
                        AmountContext.forStackEntry(entry, null))
                : gameData.spellManaValueOf(entry.getCard(), entry.getXValue());
        entry.spliceSequenceSteps(entry.getResolvingEffectIndex(), CascadeEffect.steps(manaValue), false);
    }
}
