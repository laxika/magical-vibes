package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaAbilities;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.AddManaOfTypeProducedByTappedPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "OTJ", collectorNumber = "228")
public class RoxanneStarfallSavant extends Card {

    private static final CreateTokenEffect METEORITE = CreateTokenEffect.artifact("Meteorite")
            .withAbilities(List.of(new TriggeredAbility(Triggers.enters(ObjectRelation.THIS), DealDamageEffect.toAnyTarget(2))))
            .withActivatedAbilities(List.of(ManaAbilities.tapForAnyColor())).tapped();

    public RoxanneStarfallSavant() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), METEORITE);
        addTrigger(Triggers.attacks(), METEORITE);
        addTrigger(Triggers.youTapArtifactTokenForMana(),
                new AddManaOfTypeProducedByTappedPermanentEffect());
    }
}
