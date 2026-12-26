package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardHandEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.model.effect.SecretlyChooseNumberEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "SLD", collectorNumber = "1300")
@CardRegistration(set = "SLD", collectorNumber = "1959")
@CardRegistration(set = "SLZ", collectorNumber = "70")
@CardRegistration(set = "SLZ", collectorNumber = "191")
@CardRegistration(set = "SLZ", collectorNumber = "312")
public class WheelOfMisfortune extends Card {

    public WheelOfMisfortune() {
        PlayerSubject didNotChooseTheLowest = Subjects.except(Subjects.eachPlayer(),
                Subjects.playersWithLeast(StepKind.CHOOSE_NUMBER));
        addSpellEffect(SecretlyChooseNumberEffect.eachPlayer(0));
        addSpellEffect(DealDamageEffect.to(Subjects.playersWithGreatest(StepKind.CHOOSE_NUMBER),
                AmountThisWay.highestNumberChosen()));
        addSpellEffect(new DiscardHandEffect(didNotChooseTheLowest));
        addSpellEffect(new DrawCardEffect(7, didNotChooseTheLowest));
    }
}
