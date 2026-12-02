package com.github.laxika.magicalvibes.cards.x;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.CantAttackCardOwnerEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOpponentGainsControlOfSourceEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.MustAttackEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import java.util.List;

@CardRegistration(set = "SLD", collectorNumber = "1271")
@CardRegistration(set = "SLC", collectorNumber = "24")
@CardRegistration(set = "SLC", collectorNumber = "51")
@CardRegistration(set = "CMM", collectorNumber = "362")
@CardRegistration(set = "CMM", collectorNumber = "595")
@CardRegistration(set = "MB2", collectorNumber = "253")
@CardRegistration(set = "C18", collectorNumber = "50")
public class XantchaSleeperAgent extends Card {

    public XantchaSleeperAgent() {
        addStaticEffect(new ChooseOpponentGainsControlOfSourceEffect());
        addStaticEffect(new MustAttackEffect());
        addStaticEffect(new CantAttackCardOwnerEffect());
        addActivatedAbility(new ActivatedAbility(
                false,
                "{3}",
                List.of(new LoseLifeEffect(2, Subjects.controllerOf(Subjects.source())), new DrawCardEffect(1)),
                "{3}: Xantcha's controller loses 2 life and you draw a card. Any player may activate this ability."
        ).withActivatableByAnyPlayer());
    }
}
