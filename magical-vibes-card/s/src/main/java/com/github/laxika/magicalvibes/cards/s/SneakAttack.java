package com.github.laxika.magicalvibes.cards.s;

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

@CardRegistration(set = "USG", collectorNumber = "218")
@CardRegistration(set = "EMA", collectorNumber = "148")
@CardRegistration(set = "SLD", collectorNumber = "2178")
@CardRegistration(set = "2XM", collectorNumber = "145")
@CardRegistration(set = "WOT", collectorNumber = "50")
@CardRegistration(set = "WOT", collectorNumber = "79")
@CardRegistration(set = "WOT", collectorNumber = "99")
@CardRegistration(set = "DMR", collectorNumber = "139")
public class SneakAttack extends Card {

    public SneakAttack() {
        addActivatedAbility(new ActivatedAbility(
                false,
                "{R}",
                List.of(new MayEffect(
                        SequenceEffect.of(
                                PutCardsOntoBattlefieldEffect.fromYourHand(new CardTypePredicate(CardType.CREATURE), "a creature card"),
                                new GrantKeywordEffect(Keyword.HASTE, Subjects.returnedThisResolution(), Duration.PERMANENT),
                                RegisterDelayedStepTriggerEffect.aboutPutOntoBattlefield(Triggers.endStep(ActivePlayer.ANY),
                                        SacrificeSelfEffect.ofTriggeringPermanent())),
                        "Put a creature card from your hand onto the battlefield?"
                )),
                "{R}: You may put a creature card from your hand onto the battlefield. "
                        + "That creature gains haste. Sacrifice the creature at the beginning of the next end step."
        ));
    }
}
