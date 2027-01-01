package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.PlayersInGame;
import com.github.laxika.magicalvibes.model.amount.Sum;
import com.github.laxika.magicalvibes.model.effect.AwardChosenColorManaEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseColorOnEnterEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.EntersTappedEffect;

import java.util.List;

@CardRegistration(set = "TMC", collectorNumber = "42")
public class BigApple3AM extends Card {

    public BigApple3AM() {
        addStaticEffect(new EntersTappedEffect());
        addStaticEffect(new ChooseColorOnEnterEffect());
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(new AwardChosenColorManaEffect()),
                "{T}: Add one mana of the chosen color."
        ));
        addActivatedAbility(new ActivatedAbility(
                true,
                "{5}",
                List.of(CreateTokenEffect.creature("Rat", 1, 1, CardColor.BLACK, CardSubtype.RAT)
                        .withAmount(new Sum(new PlayersInGame(), new Fixed(-1)))),
                "{5}, {T}: Create a 1/1 black Rat creature token for each opponent you have."
        ));
    }
}
