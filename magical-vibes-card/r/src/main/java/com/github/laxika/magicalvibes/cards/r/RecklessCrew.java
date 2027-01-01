package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.amount.Sum;
import com.github.laxika.magicalvibes.model.effect.AttachSourceEquipmentToTargetCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;


@CardRegistration(set = "KHM", collectorNumber = "146")
@CardRegistration(set = "KHM", collectorNumber = "359")
public class RecklessCrew extends Card {

    public RecklessCrew() {
        PermanentCount vehicles = new PermanentCount(
                new PermanentHasSubtypePredicate(CardSubtype.VEHICLE), CountScope.CONTROLLER);
        PermanentCount equipment = new PermanentCount(
                new PermanentHasSubtypePredicate(CardSubtype.EQUIPMENT), CountScope.CONTROLLER);
        CreateTokenEffect token =
                CreateTokenEffect.creature("Dwarf Berserker", 2, 1, CardColor.RED,
                        CardSubtype.DWARF, CardSubtype.BERSERKER)
                        .withAmount(new Sum(vehicles, equipment));
        addSpellEffect(token);
        addSpellEffect(AttachSourceEquipmentToTargetCreatureEffect.upToOneEachToCreatedPermanents(
                Subjects.controlledBy(Subjects.you(), new PermanentHasSubtypePredicate(CardSubtype.EQUIPMENT)),
                "an Equipment you control"));
    }
}
