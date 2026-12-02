package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaAbilities;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost;

import java.util.List;

@CardRegistration(set = "ISD", collectorNumber = "244")
@CardRegistration(set = "SLD", collectorNumber = "349")
@CardRegistration(set = "VOC", collectorNumber = "175")
@CardRegistration(set = "SCD", collectorNumber = "310")
public class MoorlandHaunt extends Card {

    public MoorlandHaunt() {
        // {T}: Add {C}.
        addActivatedAbility(ManaAbilities.tapFor(ManaColor.COLORLESS));

        // {W}{U}, {T}, Exile a creature card from your graveyard: Create a 1/1 white Spirit creature token with flying.
        addActivatedAbility(new ActivatedAbility(
                true,
                "{W}{U}",
                List.of(
                        ExileCardsFromGraveyardCost.one(CardType.CREATURE),
                        CreateTokenEffect.whiteSpirit(1)
                ),
                "{W}{U}, {T}, Exile a creature card from your graveyard: Create a 1/1 white Spirit creature token with flying."
        ));
    }
}
