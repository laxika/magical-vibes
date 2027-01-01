package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.EquipActivatedAbility;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TapPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledByDefendingPlayerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "AFR", collectorNumber = "20")
public class IcingdeathFrostTyrant extends Card {

    public IcingdeathFrostTyrant() {
        addTrigger(Triggers.dies(ObjectRelation.THIS), frostTongueToken());
    }

    private static CreateTokenEffect frostTongueToken() {
        return CreateTokenEffect.noncreature(CardType.ARTIFACT, "Icingdeath, Frost Tongue", List.of(CardColor.WHITE),
                CardSubtype.EQUIPMENT)
                .legendary()
                .withAbilities(List.of(
                        StaticAbility.of(new StaticBoostEffect(2, 0, Subjects.attachedCreature())),
                        new TriggeredAbility(Triggers.attacks(), new TapPermanentsEffect(
                                Subjects.target(),
                                new PermanentAllOfPredicate(List.of(
                                        new PermanentIsCreaturePredicate(),
                                        new PermanentControlledByDefendingPlayerPredicate()))))))
                .withActivatedAbilities(List.of(new EquipActivatedAbility("{2}")));
    }
}
