package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.SpliceEffect;


@CardRegistration(set = "MH1", collectorNumber = "31")
public class SplicersSkill extends Card {

    public SplicersSkill() {
        addSpellEffect(
                CreateTokenEffect.colorlessCreature("Phyrexian Golem", 3, 3, CardSubtype.PHYREXIAN, CardSubtype.GOLEM)
                        .withTypes(CardType.ARTIFACT));
        addStaticEffect(SpliceEffect.ontoInstantOrSorcery("{3}{W}"));
    }
}
