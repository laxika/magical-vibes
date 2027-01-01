package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.ControlledPermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTokenPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "WOE", collectorNumber = "35")
public class ThreeBlindMice extends Card {

    public ThreeBlindMice() {
        addTrigger(Triggers.chapter(1), CreateTokenEffect.creature("Mouse", 1, 1, CardColor.WHITE, CardSubtype.MOUSE));

        target(new ControlledPermanentPredicateTargetFilter(
                new PermanentIsTokenPredicate(), "Target must be a token you control"))
                .addTrigger(Triggers.chapter(2), CreateTokenCopyOfTargetPermanentEffect.ofTarget());

        target(new ControlledPermanentPredicateTargetFilter(
                new PermanentIsTokenPredicate(), "Target must be a token you control"))
                .addTrigger(Triggers.chapter(3), CreateTokenCopyOfTargetPermanentEffect.ofTarget());

        addTrigger(Triggers.chapter(4),
                BoostEffect.creaturesYouControl(1, 1),
                new GrantKeywordEffect(Keyword.VIGILANCE, Subjects.creaturesYouControl()));
    }
}
