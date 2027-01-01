package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.effect.AttachSourceEquipmentToTargetCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.ReduceOwnCastCostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;


@CardRegistration(set = "ONC", collectorNumber = "13")
@CardRegistration(set = "ONC", collectorNumber = "51")
public class GoldwardensGambit extends Card {

    public GoldwardensGambit() {
        addStaticEffect(new ReduceOwnCastCostEffect(
                new PermanentCount(new PermanentHasSubtypePredicate(CardSubtype.EQUIPMENT), CountScope.CONTROLLER)));

        CreateTokenEffect rebels = CreateTokenEffect.creature("Rebel", 2, 2, CardColor.RED, CardSubtype.REBEL)
                .withAmount(5).gainingUntilEndOfTurn(Keyword.HASTE);
        addSpellEffect(rebels);
        addSpellEffect(AttachSourceEquipmentToTargetCreatureEffect.upToOneEachToCreatedPermanents(
                Subjects.controlledBy(Subjects.you(), new PermanentHasSubtypePredicate(CardSubtype.EQUIPMENT)),
                "an Equipment you control"));
    }
}
