package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DoubleDamageToOpponentsAndTheirPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.PreventDamageToRecipientsEffect;
import com.github.laxika.magicalvibes.model.effect.PreventedAmount;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "AVR", collectorNumber = "209")
@CardRegistration(set = "A25", collectorNumber = "204")
@CardRegistration(set = "SLD", collectorNumber = "218")
@CardRegistration(set = "C15", collectorNumber = "219")
@CardRegistration(set = "CMM", collectorNumber = "338")
@CardRegistration(set = "CMM", collectorNumber = "579")
@CardRegistration(set = "CMM", collectorNumber = "682")
@CardRegistration(set = "MKC", collectorNumber = "211")
@CardRegistration(set = "CM2", collectorNumber = "9")
public class GiselaBladeOfGoldnight extends Card {

    public GiselaBladeOfGoldnight() {
        addStaticEffect(new DoubleDamageToOpponentsAndTheirPermanentsEffect());
        addStaticEffect(PreventDamageToRecipientsEffect.toYouAnd(Subjects.permanentsYouControl())
                .preventing(new PreventedAmount.HalfRoundedUp()));
    }
}
