package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.MustAttackEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.SurveilEffect;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.Set;

@CardRegistration(set = "SLD", collectorNumber = "2048")
@CardRegistration(set = "SLD", collectorNumber = "2053")
@CardRegistration(set = "MH2", collectorNumber = "121")
@CardRegistration(set = "MB2", collectorNumber = "56")
public class DragonsRageChanneler extends Card {

    public DragonsRageChanneler() {
        addTrigger(Triggers.youCastSpell().withFilter(new CardNotPredicate(new CardTypePredicate(CardType.CREATURE))),
                new SurveilEffect(1));

        addStaticEffect(new ConditionalEffect(
                Conditions.delirium(), new StaticBoostEffect(2, 2, Set.of(Keyword.FLYING), Subjects.source())));
        addStaticEffect(new ConditionalEffect(Conditions.delirium(), new MustAttackEffect()));
    }
}
