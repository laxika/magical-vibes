package com.github.laxika.magicalvibes.cards.j;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.QueueReflexiveAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueAtMostEventValuePredicate;

import java.util.List;

@CardRegistration(set = "NCC", collectorNumber = "17")
@CardRegistration(set = "NCC", collectorNumber = "118")
public class Jailbreak extends Card {

    public Jailbreak() {
        addSpellEffect(new PutCardsOntoBattlefieldEffect(Subjects.targetCard(
                new CardIsPermanentPredicate(),
                GraveyardSearchScope.OPPONENT_GRAVEYARD)));
        // "When that permanent enters": an enters trigger the spell makes (its source, CR 603.7d), its target chosen
        // only after the permanent entered (the card's ruling).
        addSpellEffect(QueueReflexiveAbilityEffect.whenEnters(new PutCardsOntoBattlefieldEffect(
                Subjects.upToOneTargetCard(
                        new CardAllOfPredicate(List.of(
                                new CardIsPermanentPredicate(),
                                new CardManaValueAtMostEventValuePredicate())),
                        GraveyardSearchScope.CONTROLLERS_GRAVEYARD))
                .underControlOf(Subjects.you()),
                Subjects.returnedThisResolution(), AmountThisWay.returnedManaValue()));
    }
}
