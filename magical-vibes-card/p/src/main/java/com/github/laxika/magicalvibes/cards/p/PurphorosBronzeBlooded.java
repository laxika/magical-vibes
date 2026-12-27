package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.RemoveCardTypeFromAttachedPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardColorPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "THB", collectorNumber = "150")
@CardRegistration(set = "THB", collectorNumber = "265")
public class PurphorosBronzeBlooded extends Card {

    public PurphorosBronzeBlooded() {
        addStaticEffect(new ConditionalEffect(
                new NotCondition(Conditions.devotionAtLeast(5, ManaColor.RED)),
                new RemoveCardTypeFromAttachedPermanentEffect(CardType.CREATURE, Subjects.source())));
        addStaticEffect(new GrantKeywordEffect(Keyword.HASTE, Subjects.otherCreaturesYouControl()));

        addActivatedAbility(new ActivatedAbility(
                false,
                "{2}{R}",
                List.of(new MayEffect(
                        SequenceEffect.of(
                                PutCardsOntoBattlefieldEffect.fromYourHand(new CardAnyOfPredicate(List.of(
                                                new CardAllOfPredicate(List.of(
                                                        new CardColorPredicate(CardColor.RED),
                                                        new CardTypePredicate(CardType.CREATURE))),
                                                new CardAllOfPredicate(List.of(
                                                        new CardTypePredicate(CardType.ARTIFACT),
                                                        new CardTypePredicate(CardType.CREATURE))))),
                                        "a red creature card or an artifact creature card"),
                                RegisterDelayedStepTriggerEffect.aboutPutOntoBattlefield(Triggers.endStep(ActivePlayer.ANY),
                                        SacrificeSelfEffect.ofTriggeringPermanent())),
                        "Put a red creature card or an artifact creature card from your hand onto the battlefield?"
                )),
                "{2}{R}: You may put a red creature card or an artifact creature card from your hand onto the battlefield. "
                        + "Sacrifice it at the beginning of the next end step."
        ));
    }
}
