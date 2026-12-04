package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.GraveyardExileScope;

@CardRegistration(set = "TOR", collectorNumber = "10")
public class Morningtide extends Card {

    public Morningtide() {
        addSpellEffect(new ExileCardsEffect(GraveyardExileScope.ALL_PLAYERS));
    }
}
