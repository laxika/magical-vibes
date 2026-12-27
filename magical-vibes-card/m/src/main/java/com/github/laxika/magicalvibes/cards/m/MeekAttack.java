package com.github.laxika.magicalvibes.cards.m;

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
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPowerToughnessTotalAtMostPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "ECL", collectorNumber = "151")
@CardRegistration(set = "ECL", collectorNumber = "319")
@CardRegistration(set = "ECL", collectorNumber = "388")
@CardRegistration(set = "ECL", collectorNumber = "398")
public class MeekAttack extends Card {

    public MeekAttack() {
        addActivatedAbility(new ActivatedAbility(
                false,
                "{1}{R}",
                List.of(new MayEffect(
                        SequenceEffect.of(
                                PutCardsOntoBattlefieldEffect.fromYourHand(new CardAllOfPredicate(List.of(
                                                new CardTypePredicate(CardType.CREATURE),
                                                new CardPowerToughnessTotalAtMostPredicate(5))),
                                        "a creature card with total power and toughness 5 or less"),
                                new GrantKeywordEffect(Keyword.HASTE, Subjects.returnedThisResolution(), Duration.PERMANENT),
                                RegisterDelayedStepTriggerEffect.aboutPutOntoBattlefield(Triggers.endStep(ActivePlayer.ANY),
                                        SacrificeSelfEffect.ofTriggeringPermanent())),
                        "Put a creature card with total power and toughness 5 or less from your hand onto the battlefield?"
                )),
                "{1}{R}: You may put a creature card with total power and toughness 5 or less from your hand onto the battlefield. "
                        + "That creature gains haste. At the beginning of the next end step, sacrifice that creature."
        ));
    }
}
