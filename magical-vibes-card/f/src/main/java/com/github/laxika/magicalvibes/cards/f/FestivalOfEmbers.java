package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.model.effect.GraveyardExileReplacementEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.CastSpellsFromGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.PayLifeCost;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "BLB", collectorNumber = "134")
public class FestivalOfEmbers extends Card {

    public FestivalOfEmbers() {
        addStaticEffect(new CastSpellsFromGraveyardEffect(
                new CardAnyOfPredicate(List.of(
                        new CardTypePredicate(CardType.INSTANT),
                        new CardTypePredicate(CardType.SORCERY))),
                List.<CostEffect>of(new PayLifeCost(1)), true));
        addStaticEffect(GraveyardExileReplacementEffect.cards(GraveyardExileReplacementEffect.Graveyards.YOURS));

        addActivatedAbility(new ActivatedAbility(
                false,
                "{1}{R}",
                List.of(new SacrificeSelfEffect()),
                "{1}{R}: Sacrifice this enchantment."
        ));
    }
}
