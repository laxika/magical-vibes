package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.AttachmentsOnSource;
import com.github.laxika.magicalvibes.model.amount.Scaled;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardCouldEnchantPredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueAtMostAmountPredicate;

import java.util.List;

@CardRegistration(set = "EVE", collectorNumber = "88")
public class Evershrike extends Card {

    public Evershrike() {
        // Evershrike gets +2/+2 for each Aura attached to it.
        Scaled twicePerAura = new Scaled(new AttachmentsOnSource(true, false), 2);
        addStaticEffect(BoostEffect.self(twicePerAura, twicePerAura));

        // {X}{W/B}{W/B}: Return this card from your graveyard to the battlefield. You may put an Aura
        // card with mana value X or less from your hand onto the battlefield attached to it. If you
        // don't, exile this creature.
        addActivatedAbility(AbilityZones.GRAVEYARD, new ActivatedAbility(
                false,
                "{X}{W/B}{W/B}",
                List.of(
                        new PutCardsOntoBattlefieldEffect(Subjects.sourceCard()),
                        new ConditionalEffect(HappenedThisWay.returned(), SequenceEffect.of(
                                PutCardsOntoBattlefieldEffect.fromYourHand(
                                        new CardAllOfPredicate(List.of(
                                                new CardCouldEnchantPredicate(Subjects.returnedThisResolution()),
                                                new CardManaValueAtMostAmountPredicate(new XValue()))),
                                        "an Aura card with mana value X or less",
                                        put -> put.attachedTo(Subjects.returnedThisResolution())),
                                new ConditionalEffect(new NotCondition(HappenedThisWay.returned()),
                                        new ExileTargetPermanentEffect(Subjects.returnedThisResolution()))))),
                "{X}{W/B}{W/B}: Return this card from your graveyard to the battlefield. You may put an Aura card with mana value X or less from your hand onto the battlefield attached to it. If you don't, exile this creature."
        ));
    }
}
