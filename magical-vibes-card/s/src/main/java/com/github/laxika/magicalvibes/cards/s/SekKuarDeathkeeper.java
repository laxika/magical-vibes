package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "CSP", collectorNumber = "131")
@CardRegistration(set = "C13", collectorNumber = "210")
@CardRegistration(set = "CMM", collectorNumber = "354")
@CardRegistration(set = "CMM", collectorNumber = "591")
public class SekKuarDeathkeeper extends Card {

    private static final CreateTokenEffect CREATE_GRAVEBORN =
            CreateTokenEffect.creature("Graveborn", 3, 1, List.of(CardColor.BLACK, CardColor.RED),
                    CardSubtype.GRAVEBORN)
                    .withKeywords(Keyword.HASTE);

    public SekKuarDeathkeeper() {
        addTrigger(Triggers.nontokenCreatureDies(ObjectRelation.ANOTHER_YOU_CONTROL), CREATE_GRAVEBORN);
    }
}
