package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "FIC", collectorNumber = "49")
@CardRegistration(set = "FIC", collectorNumber = "118")
public class RejoinTheFight extends Card {

    public RejoinTheFight() {
        addSpellEffect(new MillEffect(3, Subjects.you()));
        addSpellEffect(ChooseCardEffect.oneOf(Subjects.cardsInYourGraveyard(new CardTypePredicate(CardType.CREATURE)),
                        "a creature card in your opponent's graveyard that hasn't been chosen")
                .eachChoosesADifferentOne(Subjects.eachOpponent())
                .startingWith(ChoosePermanentsEffect.FirstChooser.NEXT_OPPONENT));
        addSpellEffect(new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.CHOOSE)));
    }
}
