package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.GrantActivatedAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "DIS", collectorNumber = "116")
@CardRegistration(set = "C13", collectorNumber = "196")
@CardRegistration(set = "CMA", collectorNumber = "182")
public class LeafdrakeRoost extends Card {

    public LeafdrakeRoost() {
        target(TargetFilters.land()).addStaticEffect(new GrantActivatedAbilityEffect(
                new ActivatedAbility(
                        true,
                        "{G}{U}",
                        List.of(CreateTokenEffect.creature("Drake", 2, 2, List.of(CardColor.GREEN, CardColor.BLUE),
                                CardSubtype.DRAKE)
                                .withKeywords(Keyword.FLYING)),
                        "{G}{U}, {T}: Create a 2/2 green and blue Drake creature token with flying."
                ),
                Subjects.attached()
        ));
    }
}
