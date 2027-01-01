package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.BecomeCopyOfSubjectEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTokenPredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "2XM", collectorNumber = "193")
@CardRegistration(set = "MUL", collectorNumber = "36")
@CardRegistration(set = "MUL", collectorNumber = "101")
@CardRegistration(set = "MUL", collectorNumber = "166")
@CardRegistration(set = "SOC", collectorNumber = "299")
@CardRegistration(set = "M3C", collectorNumber = "257")
@CardRegistration(set = "BRC", collectorNumber = "122")
@CardRegistration(set = "C18", collectorNumber = "39")
public class BrudicladTelchorEngineer extends Card {

    public BrudicladTelchorEngineer() {
        addStaticEffect(new GrantKeywordEffect(
                Keyword.HASTE, Subjects.creaturesYouControl(), new PermanentIsTokenPredicate()));
        addTrigger(Triggers.beginningOfCombat(ActivePlayer.YOU), SequenceEffect.of(
                CreateTokenEffect.creature("Phyrexian Myr", 2, 1, CardColor.BLUE,
                        CardSubtype.PHYREXIAN, CardSubtype.MYR)
                        .withTypes(CardType.ARTIFACT),
                new MayEffect(SequenceEffect.of(
                        ChoosePermanentsEffect.exactly(1, Subjects.controlledBy(Subjects.you(),
                                new PermanentIsTokenPredicate()), "a token you control"),
                        BecomeCopyOfSubjectEffect.of(Subjects.thisWay(StepKind.CHOOSE))
                                .by(Subjects.except(Subjects.controlledBy(Subjects.you(),
                                        new PermanentIsTokenPredicate()), Subjects.thisWay(StepKind.CHOOSE)))),
                        "Choose a token you control for your other tokens to copy?")));
    }
}
