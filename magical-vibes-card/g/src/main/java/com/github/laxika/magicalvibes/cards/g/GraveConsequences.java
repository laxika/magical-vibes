package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.CardsInGraveyard;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileGraveyardCardsEffect;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTruePredicate;

@CardRegistration(set = "JUD", collectorNumber = "67")
public class GraveConsequences extends Card {

    public GraveConsequences() {
        addSpellEffect(ChooseCardEffect.upTo(Subjects.cardsInGraveyards(Subjects.eachPlayer(), null),
                Integer.MAX_VALUE, "cards to exile").eachChooses(Subjects.eachPlayer()));
        addSpellEffect(ExileGraveyardCardsEffect.cards(Subjects.cardsThisWay(StepKind.CHOOSE)));
        addSpellEffect(LoseLifeEffect.eachTheirOwn(
                new CardsInGraveyard(new CardTruePredicate(), CountScope.CONTROLLER), Subjects.eachPlayer()));
        addSpellEffect(new DrawCardEffect(1));
    }
}
