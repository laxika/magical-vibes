package com.github.laxika.magicalvibes.cards.z;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "MOM", collectorNumber = "257")
@CardRegistration(set = "MOM", collectorNumber = "318")
public class ZimoneAndDina extends Card {

    public ZimoneAndDina() {
        target(new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.OPPONENT),
                "Target must be an opponent"
        )).addTrigger(Triggers.youDrawSecondCardEachTurn(), SequenceEffect.of(
                new LoseLifeEffect(2, Subjects.targetPlayer()),
                new GainLifeEffect(2)));

        CardTypePredicate landCard = new CardTypePredicate(CardType.LAND);
        CardEffect process = SequenceEffect.of(
                new DrawCardEffect(),
                new MayEffect(
                        PutCardsOntoBattlefieldEffect.fromYourHandTapped(landCard, "a land card"),
                        "Put a land card from your hand onto the battlefield tapped?"
                ));
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(
                        SacrificePermanentCost.anotherCreature(),
                        process,
                        new ConditionalEffect(
                                Conditions.controlsAtLeast(8, new PermanentIsLandPredicate()),
                                process
                        )
                ),
                "{T}, Sacrifice another creature: Draw a card. You may put a land card from your hand "
                        + "onto the battlefield tapped. If you control eight or more lands, repeat this process once."
        ));
    }
}
