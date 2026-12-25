package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.GrantActivatedAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.SetBasePowerToughnessEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;

import java.util.List;

@CardRegistration(set = "WOE", collectorNumber = "132")
@CardRegistration(set = "WOE", collectorNumber = "347")
@CardRegistration(set = "FDC", collectorNumber = "158")
public class GoddricCloakedReveler extends Card {

    public GoddricCloakedReveler() {
        Condition celebration = Conditions.permanentsEnteredThisTurnAtLeast(2,
                new CardNotPredicate(new CardTypePredicate(CardType.LAND)));

        ConditionalEffect becomesDragon = new ConditionalEffect(
                celebration, new GrantSubtypeEffect(CardSubtype.DRAGON, Subjects.source(), true));
        addStaticEffect(becomesDragon);
        addStaticEffect(new ConditionalEffect(
                celebration, new SetBasePowerToughnessEffect(4, 4, Subjects.source())
                        .partOfSameAbilityAs(becomesDragon)));
        addStaticEffect(new ConditionalEffect(
                celebration, new GrantKeywordEffect(Keyword.FLYING, Subjects.source())
                        .partOfSameAbilityAs(becomesDragon)));
        addStaticEffect(new ConditionalEffect(
                celebration,
                new GrantActivatedAbilityEffect(
                        new ActivatedAbility(
                                false,
                                "{R}",
                                List.of(BoostEffect.permanentsYouControl(
                                        1, 0, new PermanentHasSubtypePredicate(CardSubtype.DRAGON))),
                                "{R}: Dragons you control get +1/+0 until end of turn."),
                        Subjects.source())
                        .partOfSameAbilityAs(becomesDragon)));
    }
}
