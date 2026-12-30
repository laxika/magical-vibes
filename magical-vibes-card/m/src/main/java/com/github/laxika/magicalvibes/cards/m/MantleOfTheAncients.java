package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.amount.AttachmentsOnSource;
import com.github.laxika.magicalvibes.model.amount.Scaled;
import com.github.laxika.magicalvibes.model.effect.AttachedBoostEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "AFC", collectorNumber = "8")
@CardRegistration(set = "WOC", collectorNumber = "70")
@CardRegistration(set = "PIP", collectorNumber = "165")
@CardRegistration(set = "PIP", collectorNumber = "452")
@CardRegistration(set = "PIP", collectorNumber = "693")
@CardRegistration(set = "PIP", collectorNumber = "980")
public class MantleOfTheAncients extends Card {

    public MantleOfTheAncients() {
        target(TargetFilters.creatureYouControl());
        CardAnyOfPredicate auraOrEquipment = new CardAnyOfPredicate(List.of(
                new CardSubtypePredicate(CardSubtype.AURA),
                new CardSubtypePredicate(CardSubtype.EQUIPMENT)));
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                new PutCardsOntoBattlefieldEffect(Subjects.anyNumberOfTargetGraveyardCards(auraOrEquipment,
                        GraveyardSearchScope.CONTROLLERS_GRAVEYARD))
                        .attachedOrLeftThere(Subjects.lastAttachedCreature()));

        Scaled onePerAttachment = new Scaled(new AttachmentsOnSource(true, true), 1);
        addStaticEffect(new AttachedBoostEffect(
                onePerAttachment, onePerAttachment, Subjects.attachedCreature(), true));
    }
}
