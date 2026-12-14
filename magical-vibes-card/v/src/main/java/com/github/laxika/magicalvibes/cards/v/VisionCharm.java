package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ChooseCreatureTypeAtResolutionEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantBasicLandTypeToTargetEffect;
import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.PhaseOutEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasTypeChosenThisResolutionPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "VIS", collectorNumber = "49")
public class VisionCharm extends Card {

    public VisionCharm() {
        addSpellEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Target player mills four cards",
                        new MillEffect(4, Subjects.targetPlayer())),
                new ChooseOneEffect.ChooseOneOption(
                        "Choose a land type and a basic land type. Each land of the first chosen type becomes the second chosen type until end of turn",
                        List.of(ChooseCreatureTypeAtResolutionEffect.landType(),
                                GrantBasicLandTypeToTargetEffect.of(
                                        Subjects.narrowed(Subjects.allLands(),
                                                new PermanentHasTypeChosenThisResolutionPredicate()),
                                        null, true, Duration.UNTIL_END_OF_TURN))),
                new ChooseOneEffect.ChooseOneOption(
                        "Target artifact phases out",
                        new PhaseOutEffect(Subjects.target()),
                        TargetFilters.artifact())
        )));
    }
}
