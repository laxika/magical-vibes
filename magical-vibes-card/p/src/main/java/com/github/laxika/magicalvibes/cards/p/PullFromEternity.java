package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "TSP", collectorNumber = "35")
public class PullFromEternity extends Card {

    public PullFromEternity() {
        addSpellEffect(new PutCardsIntoGraveyardEffect(Subjects.targetExiledCard(null)));
    }
}
