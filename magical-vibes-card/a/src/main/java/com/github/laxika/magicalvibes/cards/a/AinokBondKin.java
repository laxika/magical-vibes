package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasCountersPredicate;

@CardRegistration(set = "KTK", collectorNumber = "3")
@CardRegistration(set = "IMA", collectorNumber = "4")
@CardRegistration(set = "2X2", collectorNumber = "5")
@CardRegistration(set = "CMM", collectorNumber = "7")
@CardRegistration(set = "MIC", collectorNumber = "78")
public class AinokBondKin extends Card {

    public AinokBondKin() {
        addActivatedAbility(ActivatedAbility.outlast("{1}{W}"));

        addStaticEffect(new GrantKeywordEffect(
                Keyword.FIRST_STRIKE,
                Subjects.creaturesYouControl(),
                new PermanentHasCountersPredicate(CounterType.PLUS_ONE_PLUS_ONE)
        ));
    }
}
