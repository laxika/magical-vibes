package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.condition.AttackedTargetIsOpponent;
import com.github.laxika.magicalvibes.model.effect.AttackTargetRestriction;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import java.util.List;

@CardRegistration(set = "SLD", collectorNumber = "1563")
@CardRegistration(set = "CMA", collectorNumber = "180")
@CardRegistration(set = "2X2", collectorNumber = "235")
@CardRegistration(set = "2XM", collectorNumber = "204")
@CardRegistration(set = "CMD", collectorNumber = "206")
public class KaaliaOfTheVast extends Card {

    public KaaliaOfTheVast() {
        addTrigger(Triggers.attacks(),
                TriggerOptions.DEFAULT.withEventCondition(new AttackedTargetIsOpponent()),
                ChooseCardEffect.upTo(Subjects.cardsInYourHand(new CardAllOfPredicate(List.of(
                                new CardTypePredicate(CardType.CREATURE),
                                new CardAnyOfPredicate(List.of(
                                        new CardSubtypePredicate(CardSubtype.ANGEL),
                                        new CardSubtypePredicate(CardSubtype.DEMON),
                                        new CardSubtypePredicate(CardSubtype.DRAGON)))))), 1,
                        "an Angel, Demon, or Dragon creature card from your hand to put onto the battlefield"),
                new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.CHOOSE))
                        .enteringTapped()
                        .attacking(AttackTargetRestriction.player(Subjects.defendingPlayer())));
    }
}
