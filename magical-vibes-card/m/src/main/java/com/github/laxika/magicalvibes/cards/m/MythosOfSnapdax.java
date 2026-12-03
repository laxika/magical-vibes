package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.condition.AllConditions;
import com.github.laxika.magicalvibes.model.condition.ColorSpentToCast;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;

import java.util.List;

@CardRegistration(set = "IKO", collectorNumber = "24")
public class MythosOfSnapdax extends Card {

    public MythosOfSnapdax() {
        PermanentSubject nonland = Subjects.controlledBy(Subjects.eachPlayer(),
                new PermanentNotPredicate(new PermanentIsLandPredicate()));
        String label = "an artifact, a creature, an enchantment, and a planeswalker";
        ChoosePermanentsEffect.Each[] types = ChoosePermanentsEffect.Each.ofCardTypes(List.of(CardType.ARTIFACT,
                CardType.CREATURE, CardType.ENCHANTMENT, CardType.PLANESWALKER));

        addSpellEffect(new ConditionalReplacementEffect(
                new AllConditions(List.of(
                        new ColorSpentToCast(ManaColor.BLACK),
                        new ColorSpentToCast(ManaColor.RED))),
                ChoosePermanentsEffect.eachChoosesOneOfEach(Subjects.eachPlayer(), nonland, label, types),
                ChoosePermanentsEffect.oneOfEachForEach(Subjects.eachPlayer(), nonland, label, types)));
        addSpellEffect(new SacrificeSelfEffect(Subjects.except(nonland, Subjects.thisWay(StepKind.CHOOSE)),
                Subjects.eachPlayer()));
    }
}
