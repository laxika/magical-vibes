package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.ExileIfItWouldLeaveEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "THS", collectorNumber = "110")
@CardRegistration(set = "CP2", collectorNumber = "5")
@CardRegistration(set = "SLD", collectorNumber = "2218")
@CardRegistration(set = "PIO", collectorNumber = "119")
@CardRegistration(set = "DSC", collectorNumber = "159")
public class WhipOfErebos extends Card {

    public WhipOfErebos() {
        addStaticEffect(new GrantKeywordEffect(Keyword.LIFELINK, Subjects.creaturesYouControl()));

        addActivatedAbility(new ActivatedAbility(
                true,
                "{2}{B}{B}",
                List.of(
                        PutCardsOntoBattlefieldEffect.targetFromYourGraveyard(new CardTypePredicate(
                                CardType.CREATURE)),
                        new GrantKeywordEffect(Keyword.HASTE, Subjects.returned(), Duration.PERMANENT),
                        RegisterDelayedStepTriggerEffect.aboutPutOntoBattlefield(
                                Triggers.endStep(ActivePlayer.ANY),
                                new ExileTargetPermanentEffect(Subjects.triggering())),
                        new ExileIfItWouldLeaveEffect(Subjects.returned())),
                "{2}{B}{B}, {T}: Return target creature card from your graveyard to the battlefield. It gains haste. Exile it at the beginning of the next end step. If it would leave the battlefield, exile it instead of putting it anywhere else. Activate only as a sorcery.",
                ActivationTimingRestriction.SORCERY_SPEED));
    }
}
