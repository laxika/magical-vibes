package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;

@CardRegistration(set = "KTK", collectorNumber = "21")
public class SaltRoadPatrol extends Card {

    public SaltRoadPatrol() {
        addActivatedAbility(ActivatedAbility.outlast("{1}{W}"));
    }
}
