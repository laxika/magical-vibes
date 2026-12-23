package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.GrantActivatedAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;

@CardRegistration(set = "MH1", collectorNumber = "6")
public class EnduringSliver extends Card {

    public EnduringSliver() {
        ActivatedAbility outlastAbility = ActivatedAbility.outlast("{2}");

        addActivatedAbility(outlastAbility);
        addStaticEffect(new GrantActivatedAbilityEffect(
                outlastAbility,
                Subjects.otherCreaturesYouControl(),
                new PermanentHasSubtypePredicate(CardSubtype.SLIVER)
        ));
    }
}
