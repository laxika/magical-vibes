package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.Metalcraft;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "MBS", collectorNumber = "60")
public class ConcussiveBolt extends Card {

    public ConcussiveBolt() {
        addSpellEffect(DealDamageEffect.toTargetPlayerOrPlaneswalker(4));
        addSpellEffect(new ConditionalEffect(new Metalcraft(),
                GrantStaticEffectToPlayerEffect.untilEndOfTurn(new CantBlockEffect(Subjects.controlledBy(
                        Subjects.allOf(Subjects.targetPlayerDeclaredElsewhere(),
                                Subjects.controllerOf(Subjects.target())))))));
    }
}
