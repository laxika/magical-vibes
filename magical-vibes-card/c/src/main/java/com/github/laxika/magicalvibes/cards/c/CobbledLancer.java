package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.ExileSelfFromGraveyardCost;

import java.util.List;

@CardRegistration(set = "INR", collectorNumber = "56")
@CardRegistration(set = "VOW", collectorNumber = "52")
@CardRegistration(set = "DBL", collectorNumber = "319")
public class CobbledLancer extends Card {

    public CobbledLancer() {
        // As an additional cost to cast this spell, exile a creature card from your graveyard.
        addCastingCost(ExileCardsFromGraveyardCost.one(CardType.CREATURE));

        // {3}{U}, Exile this card from your graveyard: Draw a card.
        addActivatedAbility(AbilityZones.GRAVEYARD, new ActivatedAbility(
                false,
                "{3}{U}",
                List.of(
                        new ExileSelfFromGraveyardCost(),
                        new DrawCardEffect(1)
                ),
                "{3}{U}, Exile this card from your graveyard: Draw a card."
        ));
    }
}
