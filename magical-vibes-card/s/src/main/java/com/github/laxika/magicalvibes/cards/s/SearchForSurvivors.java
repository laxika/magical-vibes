package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.ReorderControllerGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "PCY", collectorNumber = "102")
public class SearchForSurvivors extends Card {

    public SearchForSurvivors() {
        addSpellEffect(new ReorderControllerGraveyardEffect(true));
        addSpellEffect(ChooseCardEffect.atRandom(Subjects.cardsInYourGraveyard(null), "a card in your graveyard"));
        addSpellEffect(new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.CHOOSE, new CardTypePredicate(CardType.CREATURE))));
        addSpellEffect(ExileCardsEffect.cards(Subjects.cardsThisWay(StepKind.CHOOSE,
                                new CardNotPredicate(new CardTypePredicate(CardType.CREATURE)))));
    }
}
