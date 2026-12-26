package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CantAttackOrBlockUnlessEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.ControlsPermanent;

@CardRegistration(set = "10E", collectorNumber = "106")
@CardRegistration(set = "TPR", collectorNumber = "65")
@CardRegistration(set = "9ED", collectorNumber = "96")
@CardRegistration(set = "8ED", collectorNumber = "99")
@CardRegistration(set = "7ED", collectorNumber = "97")
@CardRegistration(set = "6ED", collectorNumber = "96")
@CardRegistration(set = "TMP", collectorNumber = "85")
public class SeaMonster extends Card {

    public SeaMonster() {
        addStaticEffect(CantAttackOrBlockUnlessEffect.attack(
                Conditions.defendingPlayer(new ControlsPermanent(new PermanentHasSubtypePredicate(CardSubtype.ISLAND))),
                "an Island"
        ));
    }
}
