package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.condition.ControlsPermanent;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.GrantEffectToTargetEffect;
import com.github.laxika.magicalvibes.model.effect.ProtectionFromColorsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;

import java.util.Set;

@CardRegistration(set = "PLS", collectorNumber = "4")
public class DominariasJudgment extends Card {

    public DominariasJudgment() {
        addConditionalProtection(CardSubtype.PLAINS, CardColor.WHITE);
        addConditionalProtection(CardSubtype.ISLAND, CardColor.BLUE);
        addConditionalProtection(CardSubtype.SWAMP, CardColor.BLACK);
        addConditionalProtection(CardSubtype.MOUNTAIN, CardColor.RED);
        addConditionalProtection(CardSubtype.FOREST, CardColor.GREEN);
    }

    private void addConditionalProtection(CardSubtype landSubtype, CardColor color) {
        addSpellEffect(new ConditionalEffect(
                new ControlsPermanent(new PermanentHasSubtypePredicate(landSubtype)),
                GrantEffectToTargetEffect.untilEndOfTurn(StaticAbility.of(
                        new ProtectionFromColorsEffect(Set.of(color))), Subjects.creaturesYouControl())));
    }
}
