package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "AA2", collectorNumber = "22")
@CardRegistration(set = "C21", collectorNumber = "79")
@CardRegistration(set = "DRC", collectorNumber = "143")
public class TriplicateTitan extends Card {

    public TriplicateTitan() {
        // When this creature dies, create a 3/3 colorless Golem artifact creature token with flying,
        // a 3/3 colorless Golem artifact creature token with vigilance, and a 3/3 colorless Golem
        // artifact creature token with trample.
        addTrigger(Triggers.dies(ObjectRelation.THIS),
                CreateTokenEffect.colorlessCreature("Golem", 3, 3, CardSubtype.GOLEM).withTypes(CardType.ARTIFACT)
                        .withKeywords(Keyword.FLYING)
                        .withSimultaneousTokens(List.of(
                        CreateTokenEffect.colorlessCreature("Golem", 3, 3, CardSubtype.GOLEM)
                                .withTypes(CardType.ARTIFACT).withKeywords(Keyword.VIGILANCE),
                        CreateTokenEffect.colorlessCreature("Golem", 3, 3, CardSubtype.GOLEM)
                                .withTypes(CardType.ARTIFACT).withKeywords(Keyword.TRAMPLE))));
    }
}
