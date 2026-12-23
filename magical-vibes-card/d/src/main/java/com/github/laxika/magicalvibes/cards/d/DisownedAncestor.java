package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;

@CardRegistration(set = "KTK", collectorNumber = "70")
public class DisownedAncestor extends Card {

    public DisownedAncestor() {
        addActivatedAbility(ActivatedAbility.outlast("{1}{B}"));
    }
}
