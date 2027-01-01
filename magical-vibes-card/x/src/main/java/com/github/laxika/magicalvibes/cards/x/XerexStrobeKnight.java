package com.github.laxika.magicalvibes.cards.x;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;

import java.util.List;

@CardRegistration(set = "MOM", collectorNumber = "85")
public class XerexStrobeKnight extends Card {

    public XerexStrobeKnight() {
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(CreateTokenEffect.creature("Knight", 2, 2, List.of(CardColor.WHITE, CardColor.BLUE),
                        CardSubtype.KNIGHT)
                        .withKeywords(Keyword.VIGILANCE)),
                "{T}: Create a 2/2 white and blue Knight creature token with vigilance. Activate only if you've cast two or more spells this turn."
        ).withActivationCondition(
                Conditions.spellsCastThisTurnAtLeast(2),
                "Activate only if you've cast two or more spells this turn."
        ));
    }
}
