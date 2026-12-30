package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.SpellCastTimingRestriction;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "INV", collectorNumber = "238")
@CardRegistration(set = "C17", collectorNumber = "166")
public class CauldronDance extends Card {

    public CauldronDance() {
        setSpellCastTimingRestriction(SpellCastTimingRestriction.ONLY_DURING_COMBAT);

        addSpellEffect(PutCardsOntoBattlefieldEffect.targetFromYourGraveyard(new CardTypePredicate(CardType.CREATURE)));
        addSpellEffect(new GrantKeywordEffect(Keyword.HASTE, Subjects.returned(), Duration.PERMANENT));
        addSpellEffect(RegisterDelayedStepTriggerEffect.aboutPutOntoBattlefield(Triggers.endStep(ActivePlayer.ANY),
                                new ReturnToHandEffect(Subjects.returnedThisResolution())));

        addSpellEffect(new MayEffect(
                SequenceEffect.of(
                        PutCardsOntoBattlefieldEffect.fromYourHand(new CardTypePredicate(CardType.CREATURE), "a creature card",
                                put -> put.enteringWith(new GrantKeywordEffect(
                                        Keyword.HASTE, Subjects.target(), Duration.PERMANENT))),
                        RegisterDelayedStepTriggerEffect.aboutPutOntoBattlefield(Triggers.endStep(ActivePlayer.ANY),
                                SacrificeSelfEffect.ofTriggeringPermanent())),
                "Put a creature card from your hand onto the battlefield?"));
    }
}
