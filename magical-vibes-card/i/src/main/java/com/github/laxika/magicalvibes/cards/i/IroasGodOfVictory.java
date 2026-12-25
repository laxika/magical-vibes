package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingPredicate;
import com.github.laxika.magicalvibes.model.effect.RemoveCardTypeFromAttachedPermanentEffect;


@CardRegistration(set = "JOU", collectorNumber = "150")
@CardRegistration(set = "SLD", collectorNumber = "70")
@CardRegistration(set = "SLD", collectorNumber = "2215")
@CardRegistration(set = "PIO", collectorNumber = "309")
@CardRegistration(set = "C16", collectorNumber = "205")
public class IroasGodOfVictory extends Card {

    public IroasGodOfVictory() {
        addStaticEffect(new ConditionalEffect(
                new NotCondition(Conditions.devotionAtLeast(7, ManaColor.RED, ManaColor.WHITE)),
                new RemoveCardTypeFromAttachedPermanentEffect(CardType.CREATURE, Subjects.source())));
        addStaticEffect(new GrantKeywordEffect(Keyword.MENACE, Subjects.creaturesYouControl()));
        addStaticEffect(PreventDamageEffect.to(Subjects.narrowed(Subjects.creaturesYouControl(),
                new PermanentIsAttackingPredicate())));
    }
}
