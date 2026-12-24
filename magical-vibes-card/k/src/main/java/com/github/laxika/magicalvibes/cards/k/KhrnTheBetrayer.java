package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ChooseOpponentGainsControlOfSourceEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.MustAttackEffect;
import com.github.laxika.magicalvibes.model.effect.MustBlockEachCombatEffect;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.PreventionRider;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "40K", collectorNumber = "79")
public class KhrnTheBetrayer extends Card {

    public KhrnTheBetrayer() {
        // Berzerker — attacks or blocks each combat if able.
        addStaticEffect(new MustAttackEffect());
        addStaticEffect(new MustBlockEachCombatEffect());

        // Sigil of Corruption — draw two cards when you lose control of Khârn.
        addTrigger(Triggers.youLoseControlOfThis(), new DrawCardEffect(2));
        addTrigger(Triggers.leavesBattlefield(ObjectRelation.THIS), new DrawCardEffect(2));

        // The Betrayer — prevent damage to Khârn and immediately give it to an opponent.
        addStaticEffect(PreventDamageEffect.to(Subjects.source()).andThen(
                PreventionRider.of(new ChooseOpponentGainsControlOfSourceEffect()).countingUnpreventable()));
    }
}
