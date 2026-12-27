package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "BRO", collectorNumber = "126")
public class ArmsRace extends Card {

    public ArmsRace() {
        addActivatedAbility(new ActivatedAbility(
                false,
                "{3}{R}",
                List.of(new MayEffect(
                        SequenceEffect.of(
                                PutCardsOntoBattlefieldEffect.fromYourHand(new CardTypePredicate(CardType.ARTIFACT), "an artifact card"),
                                new GrantKeywordEffect(Keyword.HASTE, Subjects.returnedThisResolution(), Duration.PERMANENT),
                                RegisterDelayedStepTriggerEffect.aboutPutOntoBattlefield(Triggers.endStep(ActivePlayer.ANY),
                                        SacrificeSelfEffect.ofTriggeringPermanent())),
                        "Put an artifact card from your hand onto the battlefield?"
                )),
                "{3}{R}: You may put an artifact card from your hand onto the battlefield. "
                        + "That artifact gains haste. Sacrifice it at the beginning of the next end step."
        ));
    }
}
