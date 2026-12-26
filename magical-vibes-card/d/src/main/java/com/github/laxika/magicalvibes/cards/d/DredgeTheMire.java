package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "C20", collectorNumber = "43")
@CardRegistration(set = "SCD", collectorNumber = "76")
public class DredgeTheMire extends Card {

    public DredgeTheMire() {
        addSpellEffect(ChooseCardEffect.exactly(Subjects.cardsInGraveyards(Subjects.eachOpponent(),
                new CardTypePredicate(CardType.CREATURE)), 1, "a creature card in your graveyard")
                .eachChooses(Subjects.eachOpponent()));
        addSpellEffect(new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.CHOOSE))
                .underControlOf(Subjects.you()));
    }
}
