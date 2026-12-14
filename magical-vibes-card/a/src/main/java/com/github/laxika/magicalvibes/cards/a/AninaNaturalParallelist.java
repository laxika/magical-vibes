package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.amount.TriggeringSpellXValue;
import com.github.laxika.magicalvibes.model.effect.AwardRestrictedManaEffect;
import com.github.laxika.magicalvibes.model.effect.ConjureCardsEffect;
import com.github.laxika.magicalvibes.model.effect.ConjureDestination;
import com.github.laxika.magicalvibes.model.effect.ManaRestriction;
import com.github.laxika.magicalvibes.model.filter.CardHasXInManaCostPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "YSOS", collectorNumber = "14")
public class AninaNaturalParallelist extends Card {

    public AninaNaturalParallelist() {
        addTrigger(Triggers.youCastSpell().withFilter(new CardHasXInManaCostPredicate()),
                ConjureCardsEffect.atRandomWithManaValue(
                        CardType.CREATURE, new TriggeringSpellXValue(), ConjureDestination.ontoBattlefield()));

        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(
                        new AwardRestrictedManaEffect(ManaColor.GREEN, 1, new ManaRestriction.XSpellCosts()),
                        new AwardRestrictedManaEffect(ManaColor.BLUE, 1, new ManaRestriction.XSpellCosts())),
                "{T}: Add {G}{U}. Spend this mana only to cast spells with {X} in their mana costs."
        ));
    }
}
