package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.Conditions;

@CardRegistration(set = "M15", collectorNumber = "59")
@CardRegistration(set = "PC2", collectorNumber = "19")
@CardRegistration(set = "IMA", collectorNumber = "59")
@CardRegistration(set = "PCA", collectorNumber = "19")
@CardRegistration(set = "PIO", collectorNumber = "58")
public class IllusoryAngel extends Card {

    public IllusoryAngel() {
        setCastCondition(Conditions.castAnotherSpellThisTurn());
    }
}
