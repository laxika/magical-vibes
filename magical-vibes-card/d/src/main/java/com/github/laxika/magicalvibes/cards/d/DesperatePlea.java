package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.Comparison;
import com.github.laxika.magicalvibes.model.amount.SacrificedPermanentPower;
import com.github.laxika.magicalvibes.model.condition.TargetGraveyardCardMatches;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.filter.CardStatAmountPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentStatAmountPredicate.Stat;
import com.github.laxika.magicalvibes.model.filter.TargetFilter;

import java.util.List;

@CardRegistration(set = "TLE", collectorNumber = "103")
@CardRegistration(set = "TLE", collectorNumber = "185")
public class DesperatePlea extends Card {

    public DesperatePlea() {
        CardEffect returnCreature = new ConditionalEffect(
                new TargetGraveyardCardMatches(new CardStatAmountPredicate(Stat.POWER, Comparison.AT_MOST,
                        new SacrificedPermanentPower()), "a card with power up to the sacrificed creature's"),
                PutCardsOntoBattlefieldEffect.targetFromYourGraveyard(new CardTypePredicate(CardType.CREATURE)));
        DestroyTargetPermanentEffect destroyCreature = new DestroyTargetPermanentEffect();
        TargetFilter creaturePermanent = new PermanentPredicateTargetFilter(
                new PermanentIsCreaturePredicate(), "Target must be a creature");

        addCastingCost(SacrificePermanentCost.creature().trackingPower());
        addSpellEffect(ChooseOneEffect.oneOrMore(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Return target creature card from your graveyard to the battlefield if its power is less than or equal to the sacrificed creature's power",
                        returnCreature),
                new ChooseOneEffect.ChooseOneOption(
                        "Destroy target creature",
                        destroyCreature, creaturePermanent)
        )));
    }
}
