package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;

import java.util.List;

@CardRegistration(set = "KLD", collectorNumber = "239")
@CardRegistration(set = "KLR", collectorNumber = "276")
public class Whirlermaker extends Card {

    public Whirlermaker() {
        addActivatedAbility(new ActivatedAbility(
                true,
                "{4}",
                List.of(CreateTokenEffect.colorlessCreature("Thopter", 1, 1, CardSubtype.THOPTER)
                        .withTypes(CardType.ARTIFACT).withKeywords(Keyword.FLYING)),
                "{4}, {T}: Create a 1/1 colorless Thopter artifact creature token with flying."
        ));
    }
}
