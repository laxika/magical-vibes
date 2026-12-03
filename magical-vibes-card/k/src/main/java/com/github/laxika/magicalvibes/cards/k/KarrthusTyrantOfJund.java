package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GainControlOfTargetEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UntapPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "ARB", collectorNumber = "117")
@CardRegistration(set = "SLD", collectorNumber = "1250")
@CardRegistration(set = "2XM", collectorNumber = "205")
public class KarrthusTyrantOfJund extends Card {

    public KarrthusTyrantOfJund() {
        // When Karrthus enters, gain control of all Dragons, then untap all Dragons.
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                GainControlOfTargetEffect.of(Subjects.narrowed(Subjects.allPermanents(),
                        new PermanentHasSubtypePredicate(CardSubtype.DRAGON)), Duration.PERMANENT),
                new UntapPermanentsEffect(Subjects.controlledBy(Subjects.eachPlayer(),
                        new PermanentHasSubtypePredicate(CardSubtype.DRAGON))));

        // Other Dragon creatures you control have haste.
        addStaticEffect(new GrantKeywordEffect(Keyword.HASTE, Subjects.otherCreaturesYouControl(),
                new PermanentHasSubtypePredicate(CardSubtype.DRAGON)));
    }
}
