package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Ability;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.EquipActivatedAbility;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasAnySubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "BLB", collectorNumber = "224")
public class MabelHeirToCragflame extends Card {

    public MabelHeirToCragflame() {
        addStaticEffect(new StaticBoostEffect(1, 1, Subjects.otherCreaturesYouControl(),
                new PermanentHasAnySubtypePredicate(Set.of(CardSubtype.MOUSE))));

        List<Ability> cragflameEffects = List.of(
                StaticAbility.of(new StaticBoostEffect(1, 1,
                        Set.of(Keyword.VIGILANCE, Keyword.TRAMPLE, Keyword.HASTE),
                        Subjects.attachedCreature())));
        CreateTokenEffect cragflame = CreateTokenEffect.artifact("Cragflame", CardSubtype.EQUIPMENT).legendary()
                .withAbilities(cragflameEffects).withActivatedAbilities(List.of(new EquipActivatedAbility("{2}")));
        addTrigger(Triggers.enters(ObjectRelation.THIS), cragflame);
    }
}
