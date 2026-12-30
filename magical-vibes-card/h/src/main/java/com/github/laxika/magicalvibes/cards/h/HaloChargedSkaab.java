package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "MOM", collectorNumber = "60")
public class HaloChargedSkaab extends Card {

    public HaloChargedSkaab() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), SequenceEffect.of(
                new MillEffect(2, Subjects.eachPlayer()),
                ChooseCardEffect.upTo(
                        Subjects.cardsInYourGraveyard(new CardAnyOfPredicate(List.of(
                                new CardTypePredicate(CardType.INSTANT),
                                new CardTypePredicate(CardType.SORCERY),
                                new CardTypePredicate(CardType.BATTLE)))),
                        1,
                        "an instant, sorcery, or battle card from your graveyard to put on top of your library"),
                PutCardsIntoLibraryEffect.onTop(Subjects.cardsThisWay(StepKind.CHOOSE))));
    }
}
