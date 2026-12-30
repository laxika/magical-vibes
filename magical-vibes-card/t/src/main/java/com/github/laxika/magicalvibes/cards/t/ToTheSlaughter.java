package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsPlaneswalkerPredicate;

import java.util.List;

@CardRegistration(set = "SOI", collectorNumber = "139")
public class ToTheSlaughter extends Card {

    public ToTheSlaughter() {
        addSpellEffect(new ConditionalReplacementEffect(
                Conditions.delirium(),
                new SacrificePermanentsEffect(
                        1,
                        new PermanentAnyOfPredicate(List.of(
                                new PermanentIsCreaturePredicate(),
                                new PermanentIsPlaneswalkerPredicate())),
                        Subjects.targetPlayer()),
                // A lone permanent that is both is only one of them: the player also sacrifices another (ruling).
                SequenceEffect.of(
                        ChoosePermanentsEffect.eachChoosesOneOfEach(Subjects.targetPlayerDeclaredElsewhere(),
                                        Subjects.allPermanents(), "a creature and a planeswalker to sacrifice",
                                        ChoosePermanentsEffect.Each.ofCardTypes(
                                                List.of(CardType.CREATURE, CardType.PLANESWALKER)))
                                .asManyAsPossible().toSacrifice(),
                        new SacrificeSelfEffect(Subjects.thisWay(StepKind.CHOOSE), Subjects.targetPlayer()))));
    }
}
