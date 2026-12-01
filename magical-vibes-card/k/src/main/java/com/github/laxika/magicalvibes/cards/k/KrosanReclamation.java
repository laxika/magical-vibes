package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.effect.ShuffleTargetCardsFromGraveyardIntoLibraryEffect;

@CardRegistration(set = "JUD", collectorNumber = "122")
public class KrosanReclamation extends Card {

    public KrosanReclamation() {
        addSpellEffect(ShuffleTargetCardsFromGraveyardIntoLibraryEffect.fromTargetPlayersGraveyard(null, 2));
        addCastingOption(new FlashbackCast("{1}{G}"));
    }
}
