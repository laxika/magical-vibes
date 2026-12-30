package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SpreeAdditionalManaCost;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsAuraPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "OTJ", collectorNumber = "22")
public class OneLastJob extends Card {

    public OneLastJob() {
        CardTypePredicate creature = new CardTypePredicate(CardType.CREATURE);
        CardAnyOfPredicate mountOrVehicle = new CardAnyOfPredicate(List.of(
                new CardSubtypePredicate(CardSubtype.MOUNT),
                new CardSubtypePredicate(CardSubtype.VEHICLE)));
        CardAnyOfPredicate auraOrEquipment = new CardAnyOfPredicate(List.of(
                new CardIsAuraPredicate(),
                new CardSubtypePredicate(CardSubtype.EQUIPMENT)));

        addCastingCost(new SpreeAdditionalManaCost(List.of("{2}", "{1}", "{1}")));
        setAllowSharedTargets(true);
        addSpellEffect(ChooseOneEffect.oneOrMore(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Return target creature card from your graveyard to the battlefield",
                        PutCardsOntoBattlefieldEffect.targetFromYourGraveyard(creature)),
                new ChooseOneEffect.ChooseOneOption(
                        "Return target Mount or Vehicle card from your graveyard to the battlefield",
                        PutCardsOntoBattlefieldEffect.targetFromYourGraveyard(mountOrVehicle)),
                new ChooseOneEffect.ChooseOneOption(
                        "Return target Aura or Equipment card from your graveyard to the battlefield attached to a creature you control",
                        PutCardsOntoBattlefieldEffect.targetFromYourGraveyard(auraOrEquipment)
                                .attachedTo(Subjects.creaturesYouControl()))
        )));
    }
}
