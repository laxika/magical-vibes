package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "TLA", collectorNumber = "129")
public class CrescentIslandTemple extends Card {

    public CrescentIslandTemple() {
        PermanentCount shrinesYouControl =
                new PermanentCount(new PermanentHasSubtypePredicate(CardSubtype.SHRINE), CountScope.CONTROLLER);

        addTrigger(Triggers.enters(ObjectRelation.THIS), monkToken(CardType.CREATURE, shrinesYouControl));
        addTrigger(Triggers.enters(
                        new PermanentAllOfPredicate(List.of(
                                Triggers.ENCHANTMENT,
                                new PermanentHasSubtypePredicate(CardSubtype.SHRINE))),
                        ObjectRelation.ANOTHER_YOU_CONTROL),
                monkToken());
    }

    private static CreateTokenEffect monkToken() {
        return CreateTokenEffect.creature("Monk", 1, 1, CardColor.RED, CardSubtype.MONK).withKeywords(Keyword.PROWESS);
    }

    private static CreateTokenEffect monkToken(CardType primaryType, PermanentCount amount) {
        return CreateTokenEffect.noncreature(primaryType, "Monk", List.of(CardColor.RED), CardSubtype.MONK)
                .withAmount(amount).withPowerToughness(1, 1).withKeywords(Keyword.PROWESS);
    }
}
