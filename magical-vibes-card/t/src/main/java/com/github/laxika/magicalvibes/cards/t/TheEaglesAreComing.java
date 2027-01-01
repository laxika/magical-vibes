package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.KickerEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedCreateTokenAtNextUpkeepEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.filter.OwnedPermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

import java.util.List;

@CardRegistration(set = "HOB", collectorNumber = "12")
public class TheEaglesAreComing extends Card {

    public TheEaglesAreComing() {
        addStaticEffect(new KickerEffect("{2}{W}{W}"));

        OwnedPermanentPredicateTargetFilter creatureYouOwn = new OwnedPermanentPredicateTargetFilter(
                new PermanentAllOfPredicate(List.of(new PermanentIsCreaturePredicate())),
                "Target must be a creature you own");
        targetWhenKicked(creatureYouOwn, 1, 1, 0, 99)
                .addSpellEffect(ReturnToHandEffect.target())
                .addSpellEffect(new ConditionalEffect(HappenedThisWay.returned(),
                        RegisterDelayedCreateTokenAtNextUpkeepEffect.atAnyPlayerNextUpkeep(
                                CreateTokenEffect.creature("Bird Soldier", 4, 4, CardColor.WHITE,
                                        CardSubtype.BIRD, CardSubtype.SOLDIER)
                                        .withAmount(new AmountThisWay(StepKind.RETURN)).withKeywords(Keyword.FLYING))));
    }
}
