package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.GreatestToughnessAmongControlled;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;

import java.util.List;

@CardRegistration(set = "KTK", collectorNumber = "183")
public class KinTreeInvocation extends Card {

    public KinTreeInvocation() {
        addSpellEffect(
                CreateTokenEffect.creature("Spirit Warrior", new GreatestToughnessAmongControlled(), List.of(CardColor.BLACK, CardColor.GREEN),
                        CardSubtype.SPIRIT, CardSubtype.WARRIOR));
    }
}
