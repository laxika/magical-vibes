package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DrawDiscardAndConniveEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.GraveyardCardPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "SPM", collectorNumber = "168")
@CardRegistration(set = "OM1", collectorNumber = "163")
public class MechanicalMobster extends Card {

    public MechanicalMobster() {
        // One ability of two targets: up to one card in a graveyard, a creature you control.
        CardEffect exileCard = ExileCardsEffect.cards(Subjects.targetGraveyardCards(null,
                GraveyardSearchScope.ALL_GRAVEYARDS, 1));
        CardEffect connive = new DrawDiscardAndConniveEffect(true);
        addTrigger(Triggers.enters(ObjectRelation.THIS), exileCard, connive);
        target(new GraveyardCardPredicateTargetFilter(null, GraveyardSearchScope.ALL_GRAVEYARDS), 0, 1)
                .bindEffect(exileCard);
        target(TargetFilters.creatureYouControl()).bindEffect(connive);
    }
}
