package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTokenPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "TMT", collectorNumber = "106")
@CardRegistration(set = "TMT", collectorNumber = "271")
public class RavenousRobots extends Card {

    public RavenousRobots() {
        addTrigger(Triggers.youCastSpell().withFilter(new CardTypePredicate(CardType.ARTIFACT)),
                CreateTokenEffect.colorlessCreature("Robot", 1, 1, CardSubtype.ROBOT).withTypes(CardType.ARTIFACT));

        addActivatedAbility(new ActivatedAbility(
                true,
                "{R}",
                List.of(new GrantKeywordEffect(Keyword.HASTE, Subjects.creaturesYouControl(),
                        new PermanentIsTokenPredicate())),
                "{R}, {T}: Creature tokens you control gain haste until end of turn."
        ));
    }
}
