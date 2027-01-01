package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTokenPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "RNA", collectorNumber = "188")
@CardRegistration(set = "MOC", collectorNumber = "331")
public class KnightOfTheLastBreath extends Card {

    public KnightOfTheLastBreath() {
        addActivatedAbility(new ActivatedAbility(
                false,
                "{3}",
                List.of(
                        new SacrificePermanentCost(
                                new PermanentAllOfPredicate(List.of(
                                        new PermanentIsCreaturePredicate(),
                                        new PermanentNotPredicate(new PermanentIsTokenPredicate())
                                )),
                                "another nontoken creature"),
                        CreateTokenEffect.creature("Spirit", 1, 1, List.of(CardColor.WHITE, CardColor.BLACK),
                                CardSubtype.SPIRIT)
                                .withKeywords(Keyword.FLYING)
                ),
                "{3}, Sacrifice another nontoken creature: Create a 1/1 white and black Spirit creature token with flying."
        ));

        addTrigger(Triggers.dies(ObjectRelation.THIS),
                CreateTokenEffect.creature("Spirit", 1, 1, List.of(CardColor.WHITE, CardColor.BLACK),
                        CardSubtype.SPIRIT)
                        .withAmount(3).withKeywords(Keyword.FLYING));
    }
}
