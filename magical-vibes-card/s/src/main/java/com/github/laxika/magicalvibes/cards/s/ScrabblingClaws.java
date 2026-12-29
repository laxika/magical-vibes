package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;
import com.github.laxika.magicalvibes.model.effect.Subjects;

import java.util.List;

@CardRegistration(set = "MRD", collectorNumber = "237")
@CardRegistration(set = "RNA", collectorNumber = "238")
@CardRegistration(set = "C18", collectorNumber = "218")
public class ScrabblingClaws extends Card {

    public ScrabblingClaws() {
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(
                        ChooseCardEffect.oneOf(Subjects.cardsInGraveyards(Subjects.targetPlayer(), null),
                                "a card to exile").by(Subjects.targetPlayerDeclaredElsewhere()),
                        ExileCardsEffect.cards(Subjects.cardsThisWay(StepKind.CHOOSE))),
                "{T}: Target player exiles a card from their graveyard."
        ));
        addActivatedAbility(new ActivatedAbility(
                false,
                "{1}",
                List.of(
                        new SacrificeSelfCost(),
                        ExileCardsEffect.cards(Subjects.targetCard(null, GraveyardSearchScope.ALL_GRAVEYARDS)),
                        new DrawCardEffect(1)
                ),
                "{1}, Sacrifice this artifact: Exile target card from a graveyard. Draw a card."
        ));
    }
}
