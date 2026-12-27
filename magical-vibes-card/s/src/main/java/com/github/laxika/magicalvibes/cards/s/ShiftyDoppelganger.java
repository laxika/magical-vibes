package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ExileSelfCost;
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

@CardRegistration(set = "ODY", collectorNumber = "101")
public class ShiftyDoppelganger extends Card {

    public ShiftyDoppelganger() {
        addActivatedAbility(new ActivatedAbility(
                false,
                "{3}{U}",
                List.of(
                        new ExileSelfCost(),
                        new MayEffect(
                                SequenceEffect.of(
                                        PutCardsOntoBattlefieldEffect.fromYourHand(new CardTypePredicate(CardType.CREATURE), "a creature card"),
                                        new GrantKeywordEffect(Keyword.HASTE, Subjects.returnedThisResolution()),
                                        RegisterDelayedStepTriggerEffect.aboutPutOntoBattlefield(
                                                Triggers.endStep(ActivePlayer.ANY),
                                                SacrificeSelfEffect.ofTriggeringPermanent(),
                                                new ConditionalEffect(HappenedThisWay.sacrificed(),
                                                        new PutCardsOntoBattlefieldEffect(
                                                                Subjects.cardsThisWay(StepKind.EXILE))
                                                                .underControlOf(Subjects.you())))),
                                "Put a creature card from your hand onto the battlefield?"
                        )
                ),
                "{3}{U}, Exile Shifty Doppelganger: You may put a creature card from your hand onto "
                        + "the battlefield. If you do, that creature gains haste until end of turn. "
                        + "At the beginning of the next end step, sacrifice that creature. If you do, "
                        + "return this card to the battlefield."
        ));
    }
}
