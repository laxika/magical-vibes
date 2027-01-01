package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

/** Pest Friend, the prepare spell of Lluwen, Exchange Student // Pest Friend (SOS 199). */
public class PestFriend extends Card {

    public PestFriend() {
        addSpellEffect(
                CreateTokenEffect.creature("Pest", 1, 1, List.of(CardColor.BLACK, CardColor.GREEN), CardSubtype.PEST)
                        .withAbilities(List.of(new TriggeredAbility(Triggers.attacks(), new GainLifeEffect(1)))));
    }
}
