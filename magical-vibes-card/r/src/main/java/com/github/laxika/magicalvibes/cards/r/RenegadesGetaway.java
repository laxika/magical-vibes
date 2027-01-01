package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;

import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "AER", collectorNumber = "69")
public class RenegadesGetaway extends Card {

    public RenegadesGetaway() {
        addSpellEffect(new GrantKeywordEffect(Keyword.INDESTRUCTIBLE, Subjects.target()));
        addSpellEffect(CreateTokenEffect.colorlessCreature("Servo", 1, 1, CardSubtype.SERVO)
                .withTypes(CardType.ARTIFACT));
    }
}
