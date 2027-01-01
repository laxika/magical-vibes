package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TransformSelfEffect;
import com.github.laxika.magicalvibes.model.filter.ControlledPermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsDoubleFacedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourcePermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

public class TheGoldenGearColossus extends Card {

    private static final CreateTokenEffect CREATE_GNOMES =
            CreateTokenEffect.colorlessCreature("Gnome", 1, 1, CardSubtype.GNOME).withAmount(2)
                    .withTypes(CardType.ARTIFACT);

    private static final ControlledPermanentPredicateTargetFilter OTHER_DOUBLE_FACED_ARTIFACT =
            new ControlledPermanentPredicateTargetFilter(
                    new PermanentAllOfPredicate(List.of(
                            new PermanentIsArtifactPredicate(),
                            new PermanentIsDoubleFacedPredicate(),
                            new PermanentNotPredicate(new PermanentIsSourcePermanentPredicate()))),
                    "Target must be another double-faced artifact you control");

    public TheGoldenGearColossus() {
        target(OTHER_DOUBLE_FACED_ARTIFACT, 0, 1)
                .addTrigger(Triggers.enters(ObjectRelation.THIS), new TransformSelfEffect(Subjects.target()), CREATE_GNOMES)
                .addTrigger(Triggers.attacks(), new TransformSelfEffect(Subjects.target()), CREATE_GNOMES);
    }
}
