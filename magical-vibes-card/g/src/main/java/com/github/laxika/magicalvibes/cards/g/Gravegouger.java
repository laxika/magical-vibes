package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnAllCardsExiledWithSourceToOwnerGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "TOR", collectorNumber = "62")
public class Gravegouger extends Card {

    public Gravegouger() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                ExileCardsEffect.cardsWithSource(
                        Subjects.targetGraveyardCards(null,
                                GraveyardSearchScope.ALL_GRAVEYARDS, 2).fromASingleGraveyard()));
        addTrigger(Triggers.leavesBattlefield(ObjectRelation.THIS),
                new ReturnAllCardsExiledWithSourceToOwnerGraveyardEffect());
    }
}
