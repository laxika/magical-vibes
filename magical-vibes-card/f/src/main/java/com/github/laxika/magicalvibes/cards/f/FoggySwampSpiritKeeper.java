package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.effect.CantBeBlockedByCreaturesMatchingPredicateEffect;
import com.github.laxika.magicalvibes.model.effect.CanBlockOnlyIfAttackerMatchesPredicateEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "TLA", collectorNumber = "222")
public class FoggySwampSpiritKeeper extends Card {

    public FoggySwampSpiritKeeper() {
        addTrigger(Triggers.youDrawSecondCardEachTurn(),
                CreateTokenEffect.colorlessCreature("Spirit", 1, 1, CardSubtype.SPIRIT)
                        .withAbilities(List.of(
                        StaticAbility.of(SequenceEffect.of(
                        new CanBlockOnlyIfAttackerMatchesPredicateEffect(
                                new PermanentHasSubtypePredicate(CardSubtype.SPIRIT), "Spirit creatures"),
                        new CantBeBlockedByCreaturesMatchingPredicateEffect(
                                new PermanentNotPredicate(new PermanentHasSubtypePredicate(CardSubtype.SPIRIT))))))));
    }
}
