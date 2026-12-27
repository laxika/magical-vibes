package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.model.effect.CastCardsWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.condition.AmountComparison;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardOfOwnLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.RepeatEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.ShuffleLibraryEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;

@CardRegistration(set = "SOC", collectorNumber = "243")
@CardRegistration(set = "MOC", collectorNumber = "29")
@CardRegistration(set = "MOC", collectorNumber = "116")
public class DanceWithCalamity extends Card {

    public DanceWithCalamity() {
        addSpellEffect(new ShuffleLibraryEffect(Subjects.you()));
        addSpellEffect(RepeatEffect.untilNoOne(StepKind.EXILE, new ConditionalEffect(
                Conditions.cardsInLibraryAtLeast(1),
                new MayEffect(ExileTopCardOfOwnLibraryEffect.of(Subjects.you()),
                        "Exile the top card of your library?"))));
        addSpellEffect(new ConditionalEffect(
                AmountComparison.atMost(AmountThisWay.exiledManaValue(), 13),
                CastCardsWithoutPayingManaCostEffect.anyNumber(Subjects.cardsThisWay(StepKind.EXILE))));
    }
}
