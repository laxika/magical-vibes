package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "ARB", collectorNumber = "112")
public class GrixisSojourners extends Card {

    public GrixisSojourners() {
        // When you cycle this card and when this creature dies, you may exile target card from a graveyard.
        // The target is chosen when each trigger goes on the stack; the "may" is asked on resolution.
        addTrigger(Triggers.dies(ObjectRelation.THIS), new MayEffect(exileTargetedGraveyardCard(),
                "Exile the targeted card from a graveyard?"));
        addTrigger(Triggers.youCycleThisCard(), new MayEffect(exileTargetedGraveyardCard(),
                "Exile the targeted card from a graveyard?"));

        // Cycling {2}{B} ({2}{B}, Discard this card: Draw a card.)
        addCycling("{2}{B}");
    }

    private static ExileCardsEffect exileTargetedGraveyardCard() {
        return ExileCardsEffect.cards(Subjects.targetCard(null, GraveyardSearchScope.ALL_GRAVEYARDS));
    }
}
