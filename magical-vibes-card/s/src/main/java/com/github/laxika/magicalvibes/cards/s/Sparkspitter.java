package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "FUT", collectorNumber = "109")
@CardRegistration(set = "UMA", collectorNumber = "149")
public class Sparkspitter extends Card {

    public Sparkspitter() {
        addActivatedAbility(new ActivatedAbility(
                true,
                "{R}",
                List.of(
                        new DiscardCardTypeCost(null, null),
                        CreateTokenEffect.creature("Spark Elemental", 3, 1, CardColor.RED, CardSubtype.ELEMENTAL)
                                .withKeywords(Keyword.TRAMPLE, Keyword.HASTE)
                                .withAbilities(List.of(new TriggeredAbility(Triggers.endStep(ActivePlayer.ANY),
                                        new SacrificeSelfEffect())))
                ),
                "{R}, {T}, Discard a card: Create a 3/1 red Elemental creature token named Spark Elemental. "
                        + "It has trample, haste, and \"At the beginning of the end step, sacrifice this token.\""
        ));
    }
}
