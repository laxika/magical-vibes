package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "BRO", collectorNumber = "251")
public class SwiftgearDrake extends Card {

    public SwiftgearDrake() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), PutCardsIntoLibraryEffect.onBottom(
                Subjects.upToOneTargetCard(null, GraveyardSearchScope.ALL_GRAVEYARDS)));
    }
}
