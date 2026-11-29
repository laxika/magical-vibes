package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.CardTypesAmongCardsInGraveyard;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardHandEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;

@CardRegistration(set = "DSK", collectorNumber = "226")
public class PeerPastTheVeil extends Card {

    public PeerPastTheVeil() {
        addSpellEffect(SequenceEffect.of(new DiscardHandEffect(), new DrawCardEffect(new CardTypesAmongCardsInGraveyard())));
    }
}
