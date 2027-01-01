package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.ToxicEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "ONE", collectorNumber = "4")
public class BasilicaShepherd extends Card {

    public BasilicaShepherd() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                CreateTokenEffect.colorlessCreature("Mite", 1, 1, CardSubtype.PHYREXIAN, CardSubtype.MITE).withAmount(2)
                        .withTypes(CardType.ARTIFACT).withKeywords(Keyword.TOXIC)
                        .withAbilities(List.of(StaticAbility.of(SequenceEffect.of(new CantBlockEffect(), new ToxicEffect(1))))));
    }
}
