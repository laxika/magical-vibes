package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.condition.CastForAlternateCost;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokensAttackingEffect;


@CardRegistration(set = "TMT", collectorNumber = "12")
@CardRegistration(set = "TMT", collectorNumber = "223")
public class TheLastRoninsTechnique extends Card {

    public TheLastRoninsTechnique() {
        addSneak("{1}{W}");

        CreateTokenEffect regularTokens =
                CreateTokenEffect.creature("Ninja Turtle Spirit", 1, 1, CardColor.WHITE,
                        CardSubtype.NINJA, CardSubtype.TURTLE, CardSubtype.SPIRIT)
                        .withAmount(3);
        CreateTokenEffect attackingTokens =
                CreateTokenEffect.creature("Ninja Turtle Spirit", 1, 1, CardColor.WHITE,
                        CardSubtype.NINJA, CardSubtype.TURTLE, CardSubtype.SPIRIT)
                        .tappedAndAttacking();

        addSpellEffect(new ConditionalEffect(
                new NotCondition(new CastForAlternateCost()), regularTokens));
        addSpellEffect(new ConditionalEffect(
                new CastForAlternateCost(), new CreateTokensAttackingEffect(3, attackingTokens)));
    }
}
