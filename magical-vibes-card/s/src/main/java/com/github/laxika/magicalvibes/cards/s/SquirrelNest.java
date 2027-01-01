package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.GrantActivatedAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "ODY", collectorNumber = "274")
@CardRegistration(set = "MH1", collectorNumber = "182")
@CardRegistration(set = "DMR", collectorNumber = "177")
@CardRegistration(set = "PIP", collectorNumber = "206")
@CardRegistration(set = "PIP", collectorNumber = "734")
@CardRegistration(set = "BLC", collectorNumber = "239")
public class SquirrelNest extends Card {

    public SquirrelNest() {
        // Enchant land.
        // Enchanted land has "{T}: Create a 1/1 green Squirrel creature token."
        target(TargetFilters.land()).addStaticEffect(new GrantActivatedAbilityEffect(
                new ActivatedAbility(
                        true,
                        null,
                        List.of(CreateTokenEffect.creature("Squirrel", 1, 1, CardColor.GREEN, CardSubtype.SQUIRREL)),
                        "{T}: Create a 1/1 green Squirrel creature token."
                ),
                Subjects.attached()
        ));
    }
}
