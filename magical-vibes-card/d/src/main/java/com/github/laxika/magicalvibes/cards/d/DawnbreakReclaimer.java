package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePlayerEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.RepeatEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "SLD", collectorNumber = "1346")
@CardRegistration(set = "C15", collectorNumber = "2")
@CardRegistration(set = "CM2", collectorNumber = "24")
public class DawnbreakReclaimer extends Card {

    public DawnbreakReclaimer() {
        CardPredicate creature = new CardTypePredicate(CardType.CREATURE);
        addTrigger(Triggers.endStep(ActivePlayer.YOU),
                SequenceEffect.of(
                        RepeatEffect.addingUp(new Fixed(1), StepKind.CHOOSE, SequenceEffect.of(
                                ChooseCardEffect.oneOf(Subjects.cardsInGraveyards(Subjects.eachOpponent(), creature),
                                        "a creature card in an opponent's graveyard"),
                                // With no creature card in any of their graveyards you still choose who chooses yours.
                                new ConditionalEffect(new NotCondition(new HappenedThisWay(StepKind.CHOOSE)),
                                        ChoosePlayerEffect.opponent()),
                                ChooseCardEffect.oneOf(Subjects.cardsInYourGraveyard(creature),
                                                "a creature card in that graveyard")
                                        .by(Subjects.playersThisWay(StepKind.CHOOSE)))),
                        new ConditionalEffect(HappenedThisWay.toACard(StepKind.CHOOSE, creature), new MayEffect(
                                new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.CHOOSE)),
                                "Return those cards to the battlefield under their owners' control?"))));
    }
}
