package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "UDS", collectorNumber = "51")
@CardRegistration(set = "UMA", collectorNumber = "84")
@CardRegistration(set = "C17", collectorNumber = "97")
public class ApprenticeNecromancer extends Card {

    public ApprenticeNecromancer() {
        // {B}, {T}, Sacrifice this creature: Return target creature card from your graveyard to the
        // battlefield. That creature gains haste. At the beginning of the next end step, sacrifice it.
        addActivatedAbility(new ActivatedAbility(
                true,
                "{B}",
                List.of(
                        new SacrificeSelfCost(),
                        PutCardsOntoBattlefieldEffect.targetFromYourGraveyard(new CardTypePredicate(
                                CardType.CREATURE)),
                        new GrantKeywordEffect(Keyword.HASTE, Subjects.returned(), Duration.PERMANENT),
                        RegisterDelayedStepTriggerEffect.aboutPutOntoBattlefield(
                                Triggers.endStep(ActivePlayer.ANY),
                                SacrificeSelfEffect.ofTriggeringPermanent())),
                "{B}, {T}, Sacrifice this creature: Return target creature card from your graveyard to the battlefield. "
                        + "That creature gains haste. At the beginning of the next end step, sacrifice it."
        ));
    }
}
