package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.CardSubject;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.PerpetuallyGrantAbilitiesEffect;
import com.github.laxika.magicalvibes.model.effect.PerpetuallyGrantCardCharacteristicsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "YEOE", collectorNumber = "6")
public class HydroponicsArchitect extends Card {

    public HydroponicsArchitect() {
        CardSubject chosen = Subjects.cardsThisWay(StepKind.CHOOSE);
        addTrigger(Triggers.attacks(),
                ChooseCardEffect.atRandom(Subjects.cardsInYourLibrary(new CardTypePredicate(CardType.LAND)),
                        "a land card"),
                new PerpetuallyGrantCardCharacteristicsEffect(Set.of(), Set.of(CardSubtype.ISLAND), List.of())
                        .withSupertypes(Set.of(CardSupertype.BASIC))
                        .to(chosen),
                new PerpetuallyGrantAbilitiesEffect(chosen, Triggers.enters(ObjectRelation.THIS),
                        new DrawCardEffect()));
    }
}
