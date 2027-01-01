package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import java.util.List;

public class KyrenFlamewright extends Card {

    public KyrenFlamewright() {
        addActivatedAbility(new ActivatedAbility(
                true,
                "{2}{R}",
                List.of(
                        new DiscardCardTypeCost(null, null),
                        CreateTokenEffect.creature("Elemental", 1, 1, List.of(CardColor.BLUE, CardColor.RED),
                                CardSubtype.ELEMENTAL)
                                .withAmount(2),
                        BoostEffect.creaturesYouControl(1, 0),
                        new GrantKeywordEffect(Keyword.HASTE, Subjects.creaturesYouControl())),
                "{2}{R}, {T}, Discard a card: Create two 1/1 blue and red Elemental creature tokens. "
                        + "Creatures you control get +1/+0 and gain haste until end of turn."));
    }
}
