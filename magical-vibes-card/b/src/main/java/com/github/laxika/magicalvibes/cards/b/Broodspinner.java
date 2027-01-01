package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.CardTypesAmongCardsInGraveyard;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;
import com.github.laxika.magicalvibes.model.effect.SurveilEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "DSK", collectorNumber = "211")
public class Broodspinner extends Card {

    public Broodspinner() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), new SurveilEffect(2));
        addActivatedAbility(new ActivatedAbility(
                true,
                "{4}{B}{G}",
                List.of(
                        new SacrificeSelfCost(),
                        CreateTokenEffect.creature("Insect", 1, 1, List.of(CardColor.BLACK, CardColor.GREEN),
                                CardSubtype.INSECT)
                                .withAmount(new CardTypesAmongCardsInGraveyard()).withKeywords(Keyword.FLYING)
                ),
                "{4}{B}{G}, {T}, Sacrifice this creature: Create a number of 1/1 black and green Insect creature tokens with flying equal to the number of card types among cards in your graveyard."
        ));
    }
}
