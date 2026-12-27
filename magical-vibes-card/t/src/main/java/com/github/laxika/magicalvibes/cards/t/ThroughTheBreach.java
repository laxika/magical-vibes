package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.SpliceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "CHK", collectorNumber = "193")
@CardRegistration(set = "INR", collectorNumber = "175")
@CardRegistration(set = "INR", collectorNumber = "404")
@CardRegistration(set = "MP2", collectorNumber = "49")
@CardRegistration(set = "UMA", collectorNumber = "152")
public class ThroughTheBreach extends Card {

    public ThroughTheBreach() {
        // You may put a creature card from your hand onto the battlefield.
        // That creature gains haste. Sacrifice that creature at the beginning of the next end step.
        addSpellEffect(new MayEffect(
                SequenceEffect.of(
                        PutCardsOntoBattlefieldEffect.fromYourHand(new CardTypePredicate(CardType.CREATURE), "a creature card"),
                        new GrantKeywordEffect(Keyword.HASTE, Subjects.returnedThisResolution(), Duration.PERMANENT),
                        RegisterDelayedStepTriggerEffect.aboutPutOntoBattlefield(Triggers.endStep(ActivePlayer.ANY),
                                SacrificeSelfEffect.ofTriggeringPermanent())),
                "Put a creature card from your hand onto the battlefield?"
        ));

        // Splice onto Arcane {2}{R}{R}
        addStaticEffect(new SpliceEffect(CardSubtype.ARCANE, "{2}{R}{R}"));
    }
}
