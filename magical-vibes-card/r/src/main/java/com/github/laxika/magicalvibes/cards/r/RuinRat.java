package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "HOU", collectorNumber = "75")
public class RuinRat extends Card {

    public RuinRat() {
        // Deathtouch is auto-loaded from Scryfall.
        // "When this creature dies, exile target card from an opponent's graveyard."
        addTrigger(Triggers.dies(ObjectRelation.THIS),
                ExileCardsEffect.cards(Subjects.targetCard(null, GraveyardSearchScope.OPPONENT_GRAVEYARD)));
    }
}
