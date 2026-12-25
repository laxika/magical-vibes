package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.model.effect.LosesStaticAbilitiesEffect;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;

import java.util.List;

@CardRegistration(set = "PCY", collectorNumber = "11")
public class GlitteringLynx extends Card {

    public GlitteringLynx() {
        addStaticEffect(PreventDamageEffect.to(Subjects.source()));
        addActivatedAbility(new ActivatedAbility(
                false,
                "{2}",
                List.of(ApplyRuleToPermanentEffect.untilEndOfTurn(
                        new LosesStaticAbilitiesEffect(PreventDamageEffect.class), Subjects.source())),
                "{2}: Until end of turn, this creature loses \"Prevent all damage that would be dealt to this creature.\" Any player may activate this ability."
        ).withActivatableByAnyPlayer());
    }
}
