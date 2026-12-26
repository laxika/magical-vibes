package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.effect.EachPlayerLosesFractionOfLifeRoundedUpEffect;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.SecretlyChooseNumberEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "PLS", collectorNumber = "61")
public class GoblinGame extends Card {

    public GoblinGame() {
        // Each player hides at least one item, then all players reveal them simultaneously.
        addSpellEffect(SecretlyChooseNumberEffect.eachPlayer(1));
        addSpellEffect(LoseLifeEffect.eachTheirOwn(AmountThisWay.numberYouChose(), Subjects.eachPlayer()));
        addSpellEffect(new EachPlayerLosesFractionOfLifeRoundedUpEffect(2,
                Subjects.playersWithLeast(StepKind.CHOOSE_NUMBER)));
    }
}
