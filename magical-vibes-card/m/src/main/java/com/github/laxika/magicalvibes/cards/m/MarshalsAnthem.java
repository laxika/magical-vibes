package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.amount.RepeatedAdditionalCostCount;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RepeatableAdditionalManaCost;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "WWK", collectorNumber = "15")
@CardRegistration(set = "C14", collectorNumber = "77")
@CardRegistration(set = "C15", collectorNumber = "74")
@CardRegistration(set = "PIP", collectorNumber = "166")
@CardRegistration(set = "PIP", collectorNumber = "453")
@CardRegistration(set = "PIP", collectorNumber = "694")
@CardRegistration(set = "PIP", collectorNumber = "981")
@CardRegistration(set = "LTC", collectorNumber = "172")
@CardRegistration(set = "OTC", collectorNumber = "82")
@CardRegistration(set = "KHC", collectorNumber = "29")
public class MarshalsAnthem extends Card {

    public MarshalsAnthem() {
        addCastingCost(RepeatableAdditionalManaCost.multikicker(List.of("{1}{W}")));
        addStaticEffect(new StaticBoostEffect(1, 1, Subjects.creaturesYouControl()));
        addTrigger(Triggers.enters(ObjectRelation.THIS), new PutCardsOntoBattlefieldEffect(
                Subjects.targetGraveyardCards(new CardTypePredicate(CardType.CREATURE),
                        GraveyardSearchScope.CONTROLLERS_GRAVEYARD, new RepeatedAdditionalCostCount("{1}{W}"))));
    }
}
