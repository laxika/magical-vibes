package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.QueueReflexiveAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.RevealCardsFromTopUntilEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "MH2", collectorNumber = "118")
public class CalibratedBlast extends Card {

    public CalibratedBlast() {
        var nonland = new CardNotPredicate(new CardTypePredicate(CardType.LAND));
        addSpellEffect(new RevealCardsFromTopUntilEffect(nonland));
        // "When you reveal a nonland card this way": the spell has no target; the reflexive ability chooses one
        // knowing the damage, that card's mana value (2021-06-18 ruling).
        addSpellEffect(new ConditionalEffect(HappenedThisWay.toACard(StepKind.REVEAL, nonland),
                QueueReflexiveAbilityEffect.withEventValue(DealDamageEffect.toAnyTarget(new EventValue()),
                        AmountThisWay.revealedManaValue())));
        addSpellEffect(PutCardsIntoLibraryEffect.onBottomInRandomOrder(Subjects.revealedThisWay()));
        addCastingOption(new FlashbackCast("{3}{R}{R}"));
    }
}
