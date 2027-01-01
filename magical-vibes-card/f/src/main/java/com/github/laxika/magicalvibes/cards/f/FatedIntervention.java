package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.condition.ControllerTurn;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.ScryEffect;


@CardRegistration(set = "BNG", collectorNumber = "121")
@CardRegistration(set = "CP1", collectorNumber = "2")
public class FatedIntervention extends Card {

    public FatedIntervention() {
        addSpellEffect(CreateTokenEffect.creature("Centaur", 3, 3, CardColor.GREEN, CardSubtype.CENTAUR).withAmount(2)
                .withTypes(CardType.ENCHANTMENT));
        addSpellEffect(new ConditionalEffect(new ControllerTurn(), new ScryEffect(2)));
    }
}
