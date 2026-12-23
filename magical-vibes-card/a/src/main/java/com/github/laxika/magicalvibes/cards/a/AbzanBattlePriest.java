package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasCountersPredicate;

@CardRegistration(set = "KTK", collectorNumber = "1")
@CardRegistration(set = "IMA", collectorNumber = "2")
@CardRegistration(set = "MOC", collectorNumber = "164")
public class AbzanBattlePriest extends Card {

    public AbzanBattlePriest() {
        addActivatedAbility(ActivatedAbility.outlast("{W}"));

        addStaticEffect(new GrantKeywordEffect(
                Keyword.LIFELINK,
                Subjects.creaturesYouControl(),
                new PermanentHasCountersPredicate(CounterType.PLUS_ONE_PLUS_ONE)
        ));
    }
}
