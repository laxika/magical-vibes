package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.effect.PreventDamageToRecipientsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingPredicate;

@CardRegistration(set = "LRW", collectorNumber = "256")
@CardRegistration(set = "SLD", collectorNumber = "1806")
@CardRegistration(set = "SPG", collectorNumber = "145")
public class DolmenGate extends Card {

    public DolmenGate() {
        // "Prevent all combat damage that would be dealt to attacking creatures you control."
        addStaticEffect(PreventDamageToRecipientsEffect.to(Subjects.narrowed(Subjects.creaturesYouControl(),
                new PermanentIsAttackingPredicate()))
                .combatOnly());
    }
}
