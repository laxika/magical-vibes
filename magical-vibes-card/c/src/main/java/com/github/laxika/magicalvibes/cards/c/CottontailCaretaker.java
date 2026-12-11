package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.PerpetuallyGrantOffspringEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardColorPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "YBLB", collectorNumber = "2")
public class CottontailCaretaker extends Card {

    public CottontailCaretaker() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                SequenceEffect.of(
                        ChooseCardEffect.announced(Subjects.cardsInYourHand(new CardAllOfPredicate(List.of(
                                        new CardColorPredicate(CardColor.WHITE),
                                        new CardTypePredicate(CardType.CREATURE)))),
                                "a white creature card in your hand"),
                        new PerpetuallyGrantOffspringEffect(Subjects.cardsThisWay(StepKind.CHOOSE), "{1}")));
    }
}
