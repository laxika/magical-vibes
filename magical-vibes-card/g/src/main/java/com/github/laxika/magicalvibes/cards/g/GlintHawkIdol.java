package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.AnimatePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "SOM", collectorNumber = "156")
@CardRegistration(set = "MM2", collectorNumber = "216")
public class GlintHawkIdol extends Card {

    public GlintHawkIdol() {
        addTrigger(Triggers.enters(Triggers.ARTIFACT, ObjectRelation.ANOTHER_YOU_CONTROL), new MayEffect(
                new AnimatePermanentsEffect(2, 2, List.of(CardSubtype.BIRD), Set.of(Keyword.FLYING))
                        .asArtifactCreature(),
                "Have Glint Hawk Idol become a 2/2 Bird artifact creature with flying?"
        ));

        addActivatedAbility(new ActivatedAbility(
                false,
                "{W}",
                List.of(new AnimatePermanentsEffect(2, 2, List.of(CardSubtype.BIRD), Set.of(Keyword.FLYING))
                        .asArtifactCreature()),
                "{W}: Glint Hawk Idol becomes a 2/2 Bird artifact creature with flying until end of turn."
        ));
    }
}
