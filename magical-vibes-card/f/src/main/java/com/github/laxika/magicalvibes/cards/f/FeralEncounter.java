package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.AllowPlayCardsFromExileEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DelayedTargetGroup;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedBeginningOfCombatTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "WOE", collectorNumber = "169")
@CardRegistration(set = "WOE", collectorNumber = "356")
public class FeralEncounter extends Card {

    public FeralEncounter() {
        addSpellEffect(LookAtTopCardsEffect.mayExileOneRestOnBottomRandom(
                new Fixed(5), new CardTypePredicate(CardType.CREATURE)));
        addSpellEffect(AllowPlayCardsFromExileEffect.thisTurn(Subjects.cardsThisWay(StepKind.EXILE)).mayOnlyCast());

        addSpellEffect(new RegisterDelayedBeginningOfCombatTriggerEffect(
                List.of(
                        new DelayedTargetGroup(TargetFilters.creatureYouControl(), 1, 1),
                        new DelayedTargetGroup(TargetFilters.creatureAnOpponentControls(), 0, 1)),
                DealDamageEffect.bite()));
    }
}
