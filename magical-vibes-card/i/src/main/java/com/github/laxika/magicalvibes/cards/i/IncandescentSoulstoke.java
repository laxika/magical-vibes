package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasAnySubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "LRW", collectorNumber = "178")
@CardRegistration(set = "MM2", collectorNumber = "119")
@CardRegistration(set = "ECC", collectorNumber = "94")
public class IncandescentSoulstoke extends Card {

    public IncandescentSoulstoke() {
        // Other Elemental creatures you control get +1/+1.
        addStaticEffect(new StaticBoostEffect(1, 1, Subjects.otherCreaturesYouControl(),
                new PermanentHasAnySubtypePredicate(Set.of(CardSubtype.ELEMENTAL))));

        // {1}{R}, {T}: You may put an Elemental creature card from your hand onto the battlefield.
        // That creature gains haste until end of turn. Sacrifice it at the beginning of the next end step.
        addActivatedAbility(new ActivatedAbility(
                true,
                "{1}{R}",
                List.of(new MayEffect(
                        SequenceEffect.of(
                                PutCardsOntoBattlefieldEffect.fromYourHand(new CardAllOfPredicate(List.of(
                                                new CardTypePredicate(CardType.CREATURE),
                                                new CardSubtypePredicate(CardSubtype.ELEMENTAL))),
                                        "an Elemental creature card"),
                                new GrantKeywordEffect(Keyword.HASTE, Subjects.returnedThisResolution()),
                                RegisterDelayedStepTriggerEffect.aboutPutOntoBattlefield(Triggers.endStep(ActivePlayer.ANY),
                                        SacrificeSelfEffect.ofTriggeringPermanent())),
                        "Put an Elemental creature card from your hand onto the battlefield?"
                )),
                "{1}{R}, {T}: You may put an Elemental creature card from your hand onto the battlefield. "
                        + "That creature gains haste until end of turn. Sacrifice it at the beginning of the next end step."
        ));
    }
}
