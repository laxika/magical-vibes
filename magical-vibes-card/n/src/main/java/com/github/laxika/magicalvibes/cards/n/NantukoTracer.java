package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "JUD", collectorNumber = "125")
public class NantukoTracer extends Card {

    public NantukoTracer() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), new MayEffect(PutCardsIntoLibraryEffect.onBottom(
                Subjects.targetCard(null, GraveyardSearchScope.ALL_GRAVEYARDS)),
                        "Put target card from a graveyard on the bottom of its owner's library?"));
    }
}
