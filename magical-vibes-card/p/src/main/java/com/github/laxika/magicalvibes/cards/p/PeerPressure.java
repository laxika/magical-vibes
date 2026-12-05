package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.PlayerMatches;
import com.github.laxika.magicalvibes.model.effect.ChooseCreatureTypeAtResolutionEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GainControlOfTargetEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasTypeChosenThisResolutionPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerControlsMostCreaturesPredicate;

import java.util.List;

@CardRegistration(set = "ONS", collectorNumber = "101")
public class PeerPressure extends Card {

    public PeerPressure() {
        PermanentPredicate ofChosenType = new PermanentAllOfPredicate(List.of(
                new PermanentIsCreaturePredicate(), new PermanentHasTypeChosenThisResolutionPredicate()));
        addSpellEffect(new ChooseCreatureTypeAtResolutionEffect());
        addSpellEffect(new ConditionalEffect(
                new PlayerMatches(Subjects.you(), PlayerControlsMostCreaturesPredicate.strictly(ofChosenType)),
                GainControlOfTargetEffect.of(Subjects.controlledBy(Subjects.eachPlayer(), ofChosenType),
                        Duration.PERMANENT)));
    }
}
