package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsAuraPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "PIP", collectorNumber = "85")
@CardRegistration(set = "PIP", collectorNumber = "613")
public class SuperMutantScavenger extends Card {

    public SuperMutantScavenger() {
        CardAnyOfPredicate auraOrEquipment = new CardAnyOfPredicate(List.of(
                new CardIsAuraPredicate(),
                new CardSubtypePredicate(CardSubtype.EQUIPMENT)));

        PutCardsIntoHandEffect returnAuraOrEquipment = new PutCardsIntoHandEffect(Subjects.upToOneTargetCard(
                auraOrEquipment,
                GraveyardSearchScope.CONTROLLERS_GRAVEYARD));
        addTrigger(Triggers.enters(ObjectRelation.THIS), returnAuraOrEquipment);
        addTrigger(Triggers.dies(ObjectRelation.THIS), returnAuraOrEquipment);
    }
}
