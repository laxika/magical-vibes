package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.ExertSelfCost;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "DFT", collectorNumber = "3")
public class BasriTomorrowsChampion extends Card {

    public BasriTomorrowsChampion() {
        addActivatedAbility(new ActivatedAbility(
                true,
                "{W}",
                List.of(
                        new ExertSelfCost(),
                        new CreateTokenEffect(
                                "Cat", 1, 1, CardColor.WHITE,
                                List.of(CardSubtype.CAT), Set.of(Keyword.LIFELINK), Set.of()
                        )
                ),
                "{W}, {T}, Exert Basri: Create a 1/1 white Cat creature token with lifelink."
        ));

        addTrigger(Triggers.youCycleThisCard(), new GrantKeywordEffect(
                Set.of(Keyword.HEXPROOF, Keyword.INDESTRUCTIBLE),
                Subjects.permanentsYouControl(),
                new PermanentHasSubtypePredicate(CardSubtype.CAT)));
        addActivatedAbility(AbilityZones.HAND, new ActivatedAbility(
                false,
                "{2}{W}",
                List.of(new DrawCardEffect(1)),
                "Cycling {2}{W} ({2}{W}, Discard this card: Draw a card.)"
        ));
    }
}
