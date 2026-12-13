package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterGlobalTriggeredAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UntapPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerAtLeastPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "FRA", collectorNumber = "259")
public class GarrukCurseBreaker extends Card {

    public GarrukCurseBreaker() {
        // Whenever a creature you control with power 4 or greater enters, draw a card.
        addTrigger(Triggers.enters(
                        new PermanentAllOfPredicate(List.of(Triggers.CREATURE, new PermanentPowerAtLeastPredicate(4))),
                        ObjectRelation.YOU_CONTROL),
                new DrawCardEffect(1));

        // +2: Untap up to two target lands.
        addActivatedAbility(new ActivatedAbility(
                false, null,
                List.of(new UntapPermanentsEffect(Subjects.allTargets())),
                "+2: Untap up to two target lands.",
                null, 2, null, null,
                List.of(TargetFilters.land(), TargetFilters.land()),
                0, 2
        ));

        // −3: Create a 4/4 green Beast creature token with trample.
        addActivatedAbility(new ActivatedAbility(
                -3,
                List.of(new CreateTokenEffect("Beast", 4, 4,
                        CardColor.GREEN, List.of(CardSubtype.BEAST),
                        Set.of(Keyword.TRAMPLE), Set.of())),
                "−3: Create a 4/4 green Beast creature token with trample."
        ));

        // −4: Until your next turn, whenever one or more creatures attack one of your opponents,
        //     those creatures get +2/+2 and gain trample until end of turn.
        addActivatedAbility(new ActivatedAbility(
                -4,
                List.of(RegisterGlobalTriggeredAbilityEffect.untilYourNextTurn(new TriggeredAbility(
                        Triggers.playerAttacksOneOfYourOpponents(),
                        BoostEffect.each(Subjects.triggeringAttackers(), 2, 2),
                        new GrantKeywordEffect(Keyword.TRAMPLE, Subjects.triggeringAttackers())))),
                "−4: Until your next turn, whenever one or more creatures attack one of your opponents, "
                        + "those creatures get +2/+2 and gain trample until end of turn."
        ));
    }
}
