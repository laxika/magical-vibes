package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.MustBlockEachCombatEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "MKM", collectorNumber = "158")
@CardRegistration(set = "MKM", collectorNumber = "351")
public class CulvertAmbusher extends Card {

    public CulvertAmbusher() {
        addMorph("{4}{G}");
        target(TargetFilters.creature())
                .addTrigger(Triggers.enters(ObjectRelation.THIS),
                        ApplyRuleToPermanentEffect.untilEndOfTurn(new MustBlockEachCombatEffect(), Subjects.target()))
                .addTrigger(Triggers.turnedFaceUp(null, ObjectRelation.THIS),
                        ApplyRuleToPermanentEffect.untilEndOfTurn(new MustBlockEachCombatEffect(), Subjects.target()));
    }
}
