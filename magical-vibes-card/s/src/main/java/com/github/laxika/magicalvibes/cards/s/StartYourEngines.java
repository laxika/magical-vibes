package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.GrantCardTypeEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;

@CardRegistration(set = "KLD", collectorNumber = "135")
public class StartYourEngines extends Card {

    public StartYourEngines() {
        addSpellEffect(GrantStaticEffectToPermanentsEffect.untilEndOfTurn(GrantCardTypeEffect.adds(CardType.CREATURE),
                Subjects.controlledBy(Subjects.you(), new PermanentHasSubtypePredicate(CardSubtype.VEHICLE))));
        addSpellEffect(BoostEffect.creaturesYouControl(2, 0));
    }
}
