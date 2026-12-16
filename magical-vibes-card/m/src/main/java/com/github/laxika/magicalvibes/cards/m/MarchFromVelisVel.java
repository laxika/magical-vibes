package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.BecomeCopyOfSubjectEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseSubtypeAtResolutionEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasTypeChosenThisResolutionPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "M3C", collectorNumber = "48")
@CardRegistration(set = "M3C", collectorNumber = "100")
public class MarchFromVelisVel extends Card {

    public MarchFromVelisVel() {
        PermanentSubject landsOfChosenType = Subjects.narrowed(Subjects.landsYouControl(),
                new PermanentHasTypeChosenThisResolutionPredicate());
        // Haste is granted first: once copies, the lands are no longer of the chosen type. The layer-6 grant applies
        // after the layer-1 copy either way (CR 613.1a, 613.1f).
        target(TargetFilters.creatureYouControl())
                .addSpellEffect(ChooseSubtypeAtResolutionEffect.nonbasicLandType())
                .addSpellEffect(new GrantKeywordEffect(Keyword.HASTE, landsOfChosenType, Duration.UNTIL_END_OF_TURN))
                .addSpellEffect(BecomeCopyOfSubjectEffect.of(Subjects.target()).by(landsOfChosenType)
                        .untilEndOfTurn());
        addCastingOption(new FlashbackCast("{4}{U}"));
    }
}
