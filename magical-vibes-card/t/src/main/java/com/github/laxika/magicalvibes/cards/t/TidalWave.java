package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeCreatedPermanentsAtEndStepEffect;


@CardRegistration(set = "MIR", collectorNumber = "100")
@CardRegistration(set = "DDT", collectorNumber = "21")
@CardRegistration(set = "EMA", collectorNumber = "75")
public class TidalWave extends Card {

    public TidalWave() {
        // Create a 5/5 blue Wall creature token with defender.
        addSpellEffect(CreateTokenEffect.creature("Wall", 5, 5, CardColor.BLUE, CardSubtype.WALL)
                .withKeywords(Keyword.DEFENDER));

        // Sacrifice it at the beginning of the next end step.
        addSpellEffect(new SacrificeCreatedPermanentsAtEndStepEffect());
    }
}
