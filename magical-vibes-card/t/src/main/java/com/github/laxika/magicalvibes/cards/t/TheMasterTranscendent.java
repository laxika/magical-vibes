package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GiveRadCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.GrantColorEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SetBasePowerToughnessEffect;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPutIntoGraveyardPredicate.Way;
import com.github.laxika.magicalvibes.model.filter.CardPutIntoGraveyardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "PIP", collectorNumber = "6")
@CardRegistration(set = "PIP", collectorNumber = "419")
@CardRegistration(set = "PIP", collectorNumber = "534")
@CardRegistration(set = "PIP", collectorNumber = "947")
public class TheMasterTranscendent extends Card {

    public TheMasterTranscendent() {
        target(new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.ANY),
                "Target must be a player"
        )).addTrigger(Triggers.enters(ObjectRelation.THIS),
                new GiveRadCountersEffect(2, Subjects.targetPlayer()));

        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(PutCardsOntoBattlefieldEffect.targetFromAGraveyard(new CardAllOfPredicate(List.of(
                        new CardTypePredicate(CardType.CREATURE),
                        CardPutIntoGraveyardPredicate.thisTurn(Way.MILLED))))
                        .enteringWith(
                                new GrantColorEffect(CardColor.GREEN, Subjects.target(), true),
                                new GrantSubtypeEffect(CardSubtype.MUTANT, Subjects.target(), true),
                                new SetBasePowerToughnessEffect(3, 3, Subjects.target(), Duration.PERMANENT))),
                "Put target creature card in a graveyard that was milled this turn onto the battlefield under your control. "
                        + "It's a green Mutant with base power and toughness 3/3."
        ));
    }
}
