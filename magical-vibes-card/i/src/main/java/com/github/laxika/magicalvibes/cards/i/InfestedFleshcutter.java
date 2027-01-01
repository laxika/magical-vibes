package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.EquipActivatedAbility;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.ToxicEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "ONE", collectorNumber = "17")
public class InfestedFleshcutter extends Card {

    public InfestedFleshcutter() {
        addStaticEffect(new StaticBoostEffect(2, 0, Subjects.attachedCreature()));

        addTrigger(Triggers.attacks(),
                CreateTokenEffect.colorlessCreature("Mite", 1, 1, CardSubtype.PHYREXIAN, CardSubtype.MITE)
                        .withTypes(CardType.ARTIFACT).withKeywords(Keyword.TOXIC)
                        .withAbilities(List.of(StaticAbility.of(SequenceEffect.of(new CantBlockEffect(), new ToxicEffect(1))))));

        addActivatedAbility(new EquipActivatedAbility("{2}{W}"));
    }
}
