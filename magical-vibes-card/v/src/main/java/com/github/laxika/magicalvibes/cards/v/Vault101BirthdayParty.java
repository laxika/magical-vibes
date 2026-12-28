package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.AttachSourceEquipmentToTargetCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsAuraPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "PIP", collectorNumber = "28")
@CardRegistration(set = "PIP", collectorNumber = "556")
public class Vault101BirthdayParty extends Card {

    public Vault101BirthdayParty() {
        addTrigger(Triggers.chapter(1), SequenceEffect.of(
                new CreateTokenEffect(1, "Human Soldier", 1, 1, CardColor.WHITE,
                        List.of(CardSubtype.HUMAN, CardSubtype.SOLDIER), Set.of(), Set.of()),
                CreateTokenEffect.ofFoodToken(1)));

        var auraOrEquipment = new CardAnyOfPredicate(List.of(
                new CardIsAuraPredicate(),
                new CardSubtypePredicate(CardSubtype.EQUIPMENT)));
        var putAuraOrEquipment = SequenceEffect.of(
                PutCardsOntoBattlefieldEffect.fromYourHandOrGraveyard(auraOrEquipment, "an Aura or Equipment card"),
                new ConditionalEffect(
                        HappenedThisWay.toA(StepKind.RETURN, new PermanentHasSubtypePredicate(CardSubtype.EQUIPMENT)),
                        new MayEffect(AttachSourceEquipmentToTargetCreatureEffect.toCreatureYouControl(
                                Subjects.returnedThisResolution()),
                                "Attach that Equipment to a creature you control?")));
        addTrigger(Triggers.chapter(2), putAuraOrEquipment);
        addTrigger(Triggers.chapter(3), putAuraOrEquipment);
    }
}
