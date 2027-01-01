package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.EquipActivatedAbility;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.effect.AttachedBoostEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "BRC", collectorNumber = "27")
@CardRegistration(set = "BRC", collectorNumber = "50")
public class StaffOfTitania extends Card {

    public StaffOfTitania() {
        PermanentCount forests = new PermanentCount(
                new PermanentHasSubtypePredicate(CardSubtype.FOREST), CountScope.CONTROLLER);
        addStaticEffect(new AttachedBoostEffect(
                forests, forests, Subjects.attachedCreature()));

        addTrigger(Triggers.attacks(),
                CreateTokenEffect.creature("Forest Dryad", 1, 1, CardColor.GREEN, CardSubtype.FOREST, CardSubtype.DRYAD)
                        .withTypes(CardType.LAND));

        addActivatedAbility(new EquipActivatedAbility("{3}"));
    }
}
