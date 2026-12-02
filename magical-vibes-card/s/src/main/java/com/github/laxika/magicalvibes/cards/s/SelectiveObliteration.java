package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ChooseColorAtResolutionEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasChosenSpellColorPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsColorlessPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsMonocoloredPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;

import java.util.List;

@CardRegistration(set = "M3C", collectorNumber = "35")
public class SelectiveObliteration extends Card {

    public SelectiveObliteration() {
        addSpellEffect(ChooseColorAtResolutionEffect.each(Subjects.eachPlayer()));
        addSpellEffect(ExileTargetPermanentEffect.all(new PermanentNotPredicate(new PermanentAnyOfPredicate(List.of(
                new PermanentIsColorlessPredicate(),
                new PermanentAllOfPredicate(List.of(new PermanentIsMonocoloredPredicate(),
                        PermanentHasChosenSpellColorPredicate.chosenByItsController())))))));
    }
}
