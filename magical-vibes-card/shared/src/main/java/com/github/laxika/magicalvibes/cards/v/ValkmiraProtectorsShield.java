package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.PreventDamageToRecipientsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

public class ValkmiraProtectorsShield extends Card {

    public ValkmiraProtectorsShield() {
        addStaticEffect(PreventDamageToRecipientsEffect.toYouAnd(Subjects.permanentsYouControl())
                .fromSourcesOpponentsControl().preventing(1));
        addTrigger(Triggers.youBecomeTargetOfOpponentSpellOrAbility(),
                UnlessPaysEffect.counterUnlessPays(1));
        addTrigger(Triggers.anotherPermanentYouControlBecomesTargetOfOpponentSpellOrAbility(),
                UnlessPaysEffect.counterUnlessPays(1));
    }
}
