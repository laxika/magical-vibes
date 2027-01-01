package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.ScryEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSupertypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;


@CardRegistration(set = "MH1", collectorNumber = "56")
@CardRegistration(set = "HA4", collectorNumber = "6")
public class MaritLagesSlumber extends Card {

    public MaritLagesSlumber() {
        // Whenever this or another snow permanent you control enters, scry 1.
        addTrigger(Triggers.enters(new PermanentHasSupertypePredicate(CardSupertype.SNOW), ObjectRelation.YOU_CONTROL),
                new ScryEffect(1));

        // At the beginning of your upkeep, if you control ten or more snow permanents, sacrifice
        // this enchantment. If you do, create Marit Lage, a legendary 20/20 black Avatar creature
        // token with flying and indestructible.
        addTrigger(Triggers.upkeep(ActivePlayer.YOU),
                TriggerOptions.DEFAULT.withInterveningIf(
                        Conditions.controlsAtLeast(10, new PermanentHasSupertypePredicate(CardSupertype.SNOW))),
                SequenceEffect.of(new SacrificeSelfEffect(),
                        new ConditionalEffect(HappenedThisWay.sacrificed(),
                                CreateTokenEffect.creature("Marit Lage", 20, 20, CardColor.BLACK, CardSubtype.AVATAR)
                                        .legendary().withKeywords(Keyword.FLYING, Keyword.INDESTRUCTIBLE))));
    }
}
