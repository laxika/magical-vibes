package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasAnySubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "SPM", collectorNumber = "114")
@CardRegistration(set = "SPM", collectorNumber = "201")
@CardRegistration(set = "OM1", collectorNumber = "118")
public class SpiderHamPeterPorker extends Card {

    public SpiderHamPeterPorker() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), foodToken());
        addStaticEffect(new StaticBoostEffect(1, 1, Subjects.otherCreaturesYouControl(),
                new PermanentHasAnySubtypePredicate(Set.of(
                        CardSubtype.SPIDER,
                        CardSubtype.BOAR,
                        CardSubtype.BAT,
                        CardSubtype.BEAR,
                        CardSubtype.BIRD,
                        CardSubtype.CAT,
                        CardSubtype.DOG,
                        CardSubtype.FROG,
                        CardSubtype.JACKAL,
                        CardSubtype.LIZARD,
                        CardSubtype.MOUSE,
                        CardSubtype.OTTER,
                        CardSubtype.RABBIT,
                        CardSubtype.RACCOON,
                        CardSubtype.RAT,
                        CardSubtype.SQUIRREL,
                        CardSubtype.TURTLE,
                        CardSubtype.WOLF))));
    }

    private static CreateTokenEffect foodToken() {
        return CreateTokenEffect.artifact("Food", CardSubtype.FOOD)
                .withActivatedAbilities(List.of(
                new ActivatedAbility(
                        true,
                        "{2}",
                        List.of(new SacrificeSelfCost(), new GainLifeEffect(3)),
                        "{2}, {T}, Sacrifice this token: You gain 3 life."
                )
        ));
    }
}
