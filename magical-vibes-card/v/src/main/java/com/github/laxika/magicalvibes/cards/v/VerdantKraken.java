package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


/**
 * Verdant Kraken — at the beginning of each player's upkeep, you create a 3/3 green Forest Tentacle
 * land creature token. Its {T}: Add {G} comes from the Forest land type (CR 305.6).
 */
@CardRegistration(set = "FRA", collectorNumber = "118")
public class VerdantKraken extends Card {

    public VerdantKraken() {
        addTrigger(Triggers.upkeep(ActivePlayer.ANY),
                CreateTokenEffect.creature("Forest Tentacle", 3, 3, CardColor.GREEN,
                        CardSubtype.FOREST, CardSubtype.TENTACLE)
                        .withTypes(CardType.LAND));
    }
}
