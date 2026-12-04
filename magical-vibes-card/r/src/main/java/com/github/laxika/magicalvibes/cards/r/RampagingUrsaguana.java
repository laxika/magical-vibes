package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.Scaled;
import com.github.laxika.magicalvibes.model.amount.TimesSourceAttacked;
import com.github.laxika.magicalvibes.model.effect.DynamicStaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "YMKM", collectorNumber = "18")
public class RampagingUrsaguana extends Card {

    public RampagingUrsaguana() {
        addMorph("{2}{G}{G}");
        // Ward {2}. While face down (disguised) the engine grants ward {2} to the permanent.
        addTrigger(Triggers.becomesTargetOfOpponentSpellOrAbility(), UnlessPaysEffect.counterUnlessPays(2));
        Scaled twicePerAttack = new Scaled(TimesSourceAttacked.thisGame(), 2);
        addStaticEffect(new DynamicStaticBoostEffect(twicePerAttack, twicePerAttack, Subjects.source()));
    }
}
