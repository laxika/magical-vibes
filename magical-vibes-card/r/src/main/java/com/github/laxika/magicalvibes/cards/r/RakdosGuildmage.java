package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "DIS", collectorNumber = "145")
@CardRegistration(set = "GK2", collectorNumber = "69")
@CardRegistration(set = "RVR", collectorNumber = "214")
@CardRegistration(set = "ARC", collectorNumber = "92")
public class RakdosGuildmage extends Card {

    public RakdosGuildmage() {
        // {3}{B}, Discard a card: Target creature gets -2/-2 until end of turn.
        addActivatedAbility(new ActivatedAbility(
                false,
                "{3}{B}",
                List.of(
                        new DiscardCardTypeCost(null, null),
                        BoostEffect.target(-2, -2)
                ),
                "{3}{B}, Discard a card: Target creature gets -2/-2 until end of turn.",
                TargetFilters.creature()
        ));

        // {3}{R}: Create a 2/1 red Goblin creature token with haste. Exile it at the beginning of
        // the next end step.
        addActivatedAbility(new ActivatedAbility(
                false,
                "{3}{R}",
                List.of(CreateTokenEffect.creature("Goblin", 2, 1, CardColor.RED, CardSubtype.GOBLIN)
                        .withKeywords(Keyword.HASTE).exiledAtNextEndStep()),
                "{3}{R}: Create a 2/1 red Goblin creature token with haste. Exile it at the beginning of the next end step."
        ));
    }
}
