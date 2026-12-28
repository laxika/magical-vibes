package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.EquipActivatedAbility;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "OTJ", collectorNumber = "54")
public class TheKeyToTheVault extends Card {

    public TheKeyToTheVault() {
        addTrigger(Triggers.equippedCreatureDealsCombatDamageToPlayer(),
                LookAtTopCardsEffect.mayExileOneRestOnBottomRandom(new EventValue(),
                        new CardNotPredicate(new CardTypePredicate(CardType.LAND))),
                CastCardEffect.of(Subjects.cardsThisWay(StepKind.EXILE)).withoutPayingItsManaCost());
        addActivatedAbility(new EquipActivatedAbility("{2}{U}"));
    }
}
