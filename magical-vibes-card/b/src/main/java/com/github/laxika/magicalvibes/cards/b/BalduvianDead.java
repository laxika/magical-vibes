package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.SacrificeCreatedPermanentsAtEndStepEffect;

import java.util.List;

@CardRegistration(set = "ALL", collectorNumber = "43")
@CardRegistration(set = "CST", collectorNumber = "21")
@CardRegistration(set = "CST", collectorNumber = "43")
@CardRegistration(set = "ME2", collectorNumber = "79")
public class BalduvianDead extends Card {

    public BalduvianDead() {
        addActivatedAbility(new ActivatedAbility(
                false,
                "{2}{R}",
                List.of(
                        ExileCardsFromGraveyardCost.one(CardType.CREATURE),
                        CreateTokenEffect.creature("Graveborn", 3, 1, List.of(CardColor.BLACK, CardColor.RED),
                                CardSubtype.GRAVEBORN)
                                .withKeywords(Keyword.HASTE),
                        new SacrificeCreatedPermanentsAtEndStepEffect()
                ),
                "{2}{R}, Exile a creature card from your graveyard: Create a 3/1 black and red Graveborn "
                        + "creature token with haste. Sacrifice it at the beginning of the next end step."
        ));
    }
}
