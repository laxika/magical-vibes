package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.MakeCreatureUnblockableEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "RIX", collectorNumber = "32")
public class AquaticIncursion extends Card {

    public AquaticIncursion() {
        var merfolk = new PermanentHasSubtypePredicate(CardSubtype.MERFOLK);

        addTrigger(Triggers.enters(ObjectRelation.THIS),
                CreateTokenEffect.creature("Merfolk", 1, 1, CardColor.BLUE, CardSubtype.MERFOLK).withAmount(2)
                        .withKeywords(Keyword.HEXPROOF));

        addActivatedAbility(new ActivatedAbility(false, "{3}{U}",
                List.of(MakeCreatureUnblockableEffect.targetPermanent(merfolk)),
                "{3}{U}: Target Merfolk can't be blocked this turn.",
                new PermanentPredicateTargetFilter(merfolk, "Target must be a Merfolk")));
    }
}
