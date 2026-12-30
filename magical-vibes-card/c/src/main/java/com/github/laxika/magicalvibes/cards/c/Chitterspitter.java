package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTokenPredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "MH2", collectorNumber = "153")
@CardRegistration(set = "BLC", collectorNumber = "211")
public class Chitterspitter extends Card {

    public Chitterspitter() {
        addTrigger(Triggers.upkeep(ActivePlayer.YOU), UnlessPaysEffect.youMayPay(
                new SacrificePermanentCost(new PermanentIsTokenPredicate(), "token", false),
                PutCountersEffect.onSelf(CounterType.ACORN)));

        addStaticEffect(new StaticBoostEffect(
                1, 1, Subjects.creaturesYouControl(),
                new PermanentHasSubtypePredicate(CardSubtype.SQUIRREL), CounterType.ACORN, false));

        addActivatedAbility(new ActivatedAbility(
                true,
                "{G}",
                List.of(new CreateTokenEffect(
                        "Squirrel", 1, 1, CardColor.GREEN,
                        List.of(CardSubtype.SQUIRREL), Set.of(), Set.of())),
                "{G}, {T}: Create a 1/1 green Squirrel creature token."));
    }
}
