package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;

import java.util.List;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "RTR", collectorNumber = "228")
@CardRegistration(set = "SLD", collectorNumber = "790★")
public class CodexShredder extends Card {

    public CodexShredder() {
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(new MillEffect(1, Subjects.targetPlayer())),
                "{T}: Target player mills a card."
        ));
        addActivatedAbility(new ActivatedAbility(
                true,
                "{5}",
                List.of(
                        new SacrificeSelfCost(),
                        PutCardsIntoHandEffect.targetFromYourGraveyard(null)),
                "{5}, {T}, Sacrifice this artifact: Return target card from your graveyard to your hand."
        ));
    }
}
