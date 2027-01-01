package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "WHO", collectorNumber = "599")
public class SpectroxMines extends Card {

    public SpectroxMines() {
        SequenceEffect arrivalAndUpkeep = SequenceEffect.of(
                new LoseLifeEffect(3),
                CreateTokenEffect.ofTreasureToken(1));
        addTrigger(Triggers.planeswalkToThis(), arrivalAndUpkeep);
        addTrigger(Triggers.upkeep(ActivePlayer.YOU), arrivalAndUpkeep);

        addTrigger(Triggers.chaosEnsues(), SequenceEffect.of(
                CreateTokenEffect.ofFoodToken(1),
                CreateTokenEffect.creature("Human Rogue", 2, 2, CardColor.BLACK,
                        CardSubtype.HUMAN, CardSubtype.ROGUE)));
    }
}
