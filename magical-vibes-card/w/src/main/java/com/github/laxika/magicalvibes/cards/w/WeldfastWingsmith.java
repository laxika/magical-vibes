package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "KLD", collectorNumber = "69")
@CardRegistration(set = "KLR", collectorNumber = "72")
public class WeldfastWingsmith extends Card {

    public WeldfastWingsmith() {
        // Whenever an artifact you control enters, this creature gains flying until end of turn.
        addTrigger(Triggers.enters(Triggers.ARTIFACT, ObjectRelation.YOU_CONTROL),
                new GrantKeywordEffect(Keyword.FLYING, Subjects.source()));
    }
}
