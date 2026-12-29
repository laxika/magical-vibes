package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.GraveyardExileScope;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "WOE", collectorNumber = "251")
@CardRegistration(set = "THB", collectorNumber = "237")
@CardRegistration(set = "SLD", collectorNumber = "871")
@CardRegistration(set = "BRR", collectorNumber = "54")
@CardRegistration(set = "SLZ", collectorNumber = "115")
@CardRegistration(set = "SLZ", collectorNumber = "236")
@CardRegistration(set = "SLZ", collectorNumber = "357")
@CardRegistration(set = "EOC", collectorNumber = "143")
@CardRegistration(set = "DRC", collectorNumber = "139")
@CardRegistration(set = "ONC", collectorNumber = "142")
@CardRegistration(set = "FDC", collectorNumber = "287")
public class SoulGuideLantern extends Card {

    public SoulGuideLantern() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                ExileCardsEffect.cards(Subjects.targetCard(null, GraveyardSearchScope.ALL_GRAVEYARDS)));

        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(
                        new SacrificeSelfCost(),
                        new ExileCardsEffect(GraveyardExileScope.ALL_OPPONENTS)
                ),
                "{T}, Sacrifice this artifact: Exile each opponent's graveyard."
        ));
        addActivatedAbility(new ActivatedAbility(
                true,
                "{1}",
                List.of(new SacrificeSelfCost(), new DrawCardEffect()),
                "{1}, {T}, Sacrifice this artifact: Draw a card."
        ));
    }
}
