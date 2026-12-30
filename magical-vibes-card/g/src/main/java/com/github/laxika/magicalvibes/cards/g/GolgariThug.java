package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.DredgeEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "RAV", collectorNumber = "87")
@CardRegistration(set = "DDJ", collectorNumber = "48")
@CardRegistration(set = "SLD", collectorNumber = "7")
@CardRegistration(set = "SLD", collectorNumber = "937")
@CardRegistration(set = "UMA", collectorNumber = "98")
@CardRegistration(set = "RVR", collectorNumber = "76")
public class GolgariThug extends Card {

    public GolgariThug() {
        addTrigger(Triggers.dies(ObjectRelation.THIS), PutCardsIntoLibraryEffect.onTop(
                Subjects.targetCard(
                        new CardTypePredicate(CardType.CREATURE),
                        GraveyardSearchScope.CONTROLLERS_GRAVEYARD)));
        addStaticEffect(new DredgeEffect(4));
    }
}
