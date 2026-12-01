package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.EquipActivatedAbility;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.effect.AttachedBoostEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;

import java.util.List;

@CardRegistration(set = "TMT", collectorNumber = "92")
@CardRegistration(set = "TMT", collectorNumber = "270")
public class ImprovisedArsenal extends Card {

    public ImprovisedArsenal() {
        PermanentCount artifactsYouControl =
                new PermanentCount(new PermanentIsArtifactPredicate(), CountScope.CONTROLLER);
        addStaticEffect(new AttachedBoostEffect(
                artifactsYouControl, new Fixed(0), Subjects.attachedCreature()));
        addActivatedAbility(new ActivatedAbility(
                false,
                "{4}{R}",
                List.of(CreateTokenCopyOfTargetPermanentEffect.sourceCopy()),
                "{4}{R}: Create a token that's a copy of this Equipment."));
        addActivatedAbility(new EquipActivatedAbility("{R}"));
    }
}
