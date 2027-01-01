package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.ReduceOwnCastCostEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardSupertypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "ELD", collectorNumber = "9")
@CardRegistration(set = "ELD", collectorNumber = "336")
@CardRegistration(set = "DMC", collectorNumber = "98")
public class TheCircleOfLoyalty extends Card {

    public TheCircleOfLoyalty() {
        // Affinity for Knights.
        addStaticEffect(new ReduceOwnCastCostEffect(
                new PermanentCount(new PermanentHasSubtypePredicate(CardSubtype.KNIGHT), CountScope.CONTROLLER)));

        // Creatures you control get +1/+1.
        addStaticEffect(new StaticBoostEffect(1, 1, Subjects.creaturesYouControl()));

        CreateTokenEffect knightToken = CreateTokenEffect.creature("Knight", 2, 2, CardColor.WHITE, CardSubtype.KNIGHT)
                .withKeywords(Keyword.VIGILANCE);

        // Whenever you cast a legendary spell, create a 2/2 white Knight creature token with vigilance.
        addTrigger(Triggers.youCastSpell().withFilter(new CardSupertypePredicate(CardSupertype.LEGENDARY)),
                knightToken);

        // {3}{W}, {T}: Create a 2/2 white Knight creature token with vigilance.
        addActivatedAbility(new ActivatedAbility(
                true, "{3}{W}", List.of(knightToken),
                "{3}{W}, {T}: Create a 2/2 white Knight creature token with vigilance."));
    }
}
