package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.amount.Sum;
import com.github.laxika.magicalvibes.model.effect.ChoosePlayerOnEnterEffect;
import com.github.laxika.magicalvibes.model.effect.SetPowerToughnessToAmountEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

@CardRegistration(set = "ICE", collectorNumber = "43")
@CardRegistration(set = "ME2", collectorNumber = "24")
public class LostOrderOfJarkeld extends Card {

    public LostOrderOfJarkeld() {
        // As this creature enters, choose an opponent.
        // Lost Order of Jarkeld's power and toughness are each equal to 1 plus the
        // number of creatures the chosen player controls.
        // The choice is remembered on the permanent, so a change of control keeps the original player.
        addStaticEffect(ChoosePlayerOnEnterEffect.opponent());
        var pt = new Sum(
                new Fixed(1),
                new PermanentCount(new PermanentIsCreaturePredicate(), CountScope.CHOSEN_PLAYER));
        addStaticEffect(new SetPowerToughnessToAmountEffect(pt, pt));
    }
}
