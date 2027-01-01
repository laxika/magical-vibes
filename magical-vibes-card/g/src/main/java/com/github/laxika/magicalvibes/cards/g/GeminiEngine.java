package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.SourcePower;
import com.github.laxika.magicalvibes.model.amount.SourceToughness;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeCreatedPermanentsAtEndOfCombatEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "DST", collectorNumber = "121")
public class GeminiEngine extends Card {

    public GeminiEngine() {
        addTrigger(Triggers.attacks(),
                CreateTokenEffect.colorlessCreature("Twin", 0, 0, CardSubtype.CONSTRUCT)
                        .withPowerToughness(new SourcePower(true), new SourceToughness()).withTypes(CardType.ARTIFACT)
                        .attacking(),
                new SacrificeCreatedPermanentsAtEndOfCombatEffect());
    }
}
