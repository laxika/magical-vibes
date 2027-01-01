package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.EquipActivatedAbility;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "OGW", collectorNumber = "162")
public class CaptainsClaws extends Card {

    public CaptainsClaws() {
        addStaticEffect(new StaticBoostEffect(1, 0, Subjects.attachedCreature()));
        addTrigger(Triggers.attacks(),
                CreateTokenEffect.creature("Kor Ally", 1, 1, CardColor.WHITE, CardSubtype.KOR, CardSubtype.ALLY)
                        .tappedAndAttacking());
        addActivatedAbility(new EquipActivatedAbility("{1}"));
    }
}
