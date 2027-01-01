package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Retrace;
import com.github.laxika.magicalvibes.model.amount.CardsInGraveyard;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "EVE", collectorNumber = "131")
@CardRegistration(set = "MMA", collectorNumber = "195")
@CardRegistration(set = "C18", collectorNumber = "194")
@CardRegistration(set = "C16", collectorNumber = "238")
public class WormHarvest extends Card {

    public WormHarvest() {
        // Create a 1/1 black and green Worm creature token for each land card in your graveyard.
        addSpellEffect(
                CreateTokenEffect.creature("Worm", 1, 1, List.of(CardColor.BLACK, CardColor.GREEN), CardSubtype.WORM)
                        .withAmount(new CardsInGraveyard(new CardTypePredicate(CardType.LAND), CountScope.CONTROLLER)));

        // Retrace (You may cast this card from your graveyard by discarding a land card in
        // addition to paying its other costs.)
        addCastingOption(new Retrace());
    }
}
