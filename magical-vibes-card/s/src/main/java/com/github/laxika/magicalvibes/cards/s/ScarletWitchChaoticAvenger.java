package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.CastCardsWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardOfOwnLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import java.util.List;

@CardRegistration(set = "MSC", collectorNumber = "93")
@CardRegistration(set = "MSC", collectorNumber = "414")
public class ScarletWitchChaoticAvenger extends Card {

    public ScarletWitchChaoticAvenger() {
        addTrigger(Triggers.dealsCombatDamageToPlayer(),
                new ExileTopCardOfOwnLibraryEffect(false, Subjects.you(), new Fixed(2), true)
                        .exiledFaceDown().lookedAtByExiler(),
                CastCardsWithoutPayingManaCostEffect.upTo(1, Subjects.exiledWithSource())
                        .ofSpellsMatching(new CardAnyOfPredicate(List.of(
                                new CardSubtypePredicate(CardSubtype.HERO),
                                new CardNotPredicate(new CardTypePredicate(CardType.CREATURE))))));
    }
}
