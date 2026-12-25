package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasKeywordPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "ORI", collectorNumber = "161")
@CardRegistration(set = "GNT", collectorNumber = "41")
public class SeismicElemental extends Card {

    public SeismicElemental() {
        // When this creature enters, creatures without flying can't block this turn.
        addTrigger(Triggers.enters(ObjectRelation.THIS), GrantStaticEffectToPlayerEffect.untilEndOfTurn(
                new CantBlockEffect(Subjects.controlledBy(Subjects.eachPlayer(),
                        new PermanentNotPredicate(new PermanentHasKeywordPredicate(Keyword.FLYING))))));
    }
}
