package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardColorPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "MSC", collectorNumber = "548")
@CardRegistration(set = "MSC", collectorNumber = "851")
public class IronManTonyStark extends Card {

    public IronManTonyStark() {
        addStaticEffect(new StaticBoostEffect(1, 0, Subjects.creaturesYouControl(),
                        new PermanentIsAttackingPredicate()));

        addTrigger(Triggers.youCastSpell().withFilter(new CardColorPredicate(CardColor.RED)),
                CreateTokenEffect.colorlessCreature("Robot", 2, 1, CardSubtype.ROBOT, CardSubtype.HERO)
                        .withTypes(CardType.ARTIFACT).withKeywords(Keyword.FLYING));
    }
}
