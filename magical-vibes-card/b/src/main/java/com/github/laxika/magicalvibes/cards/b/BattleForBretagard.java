package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTokenPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "KHM", collectorNumber = "203")
public class BattleForBretagard extends Card {

    public BattleForBretagard() {
        addTrigger(Triggers.chapter(1),
                CreateTokenEffect.creature("Human Warrior", 1, 1, CardColor.WHITE,
                        CardSubtype.HUMAN, CardSubtype.WARRIOR));
        addTrigger(Triggers.chapter(2),
                CreateTokenEffect.creature("Elf Warrior", 1, 1, CardColor.GREEN, CardSubtype.ELF, CardSubtype.WARRIOR));
        addTrigger(Triggers.chapter(3),
                ChoosePermanentsEffect.anyNumber(Subjects.controlledBy(Subjects.you(),
                                new PermanentAllOfPredicate(List.of(
                                        new PermanentIsTokenPredicate(),
                                        new PermanentAnyOfPredicate(List.of(
                                                new PermanentIsArtifactPredicate(), new PermanentIsCreaturePredicate()))))),
                        "any number of artifact tokens and/or creature tokens you control")
                        .withDifferent(ChoosePermanentsEffect.Different.NAME),
                CreateTokenCopyOfTargetPermanentEffect.of(Subjects.thisWay(StepKind.CHOOSE)));
    }
}
