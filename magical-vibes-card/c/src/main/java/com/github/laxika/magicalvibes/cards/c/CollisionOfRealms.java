package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RevealCardsFromTopUntilEffect;
import com.github.laxika.magicalvibes.model.effect.ShuffleTargetPermanentIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

@CardRegistration(set = "NEC", collectorNumber = "19")
@CardRegistration(set = "NEC", collectorNumber = "58")
public class CollisionOfRealms extends Card {

    public CollisionOfRealms() {
        CardTypePredicate creatureCard = new CardTypePredicate(CardType.CREATURE);
        addSpellEffect(ShuffleTargetPermanentIntoLibraryEffect.of(
                Subjects.ownedBy(Subjects.eachPlayer(), new PermanentIsCreaturePredicate())));
        // "Each player who shuffled a nontoken creature into their library this way": a token's card reaches none.
        addSpellEffect(new RevealCardsFromTopUntilEffect(
                Subjects.ownersOf(Subjects.cardsThisWay(StepKind.SHUFFLE_INTO_LIBRARY)), creatureCard));
        addSpellEffect(new PutCardsOntoBattlefieldEffect(Subjects.revealedThisWay(creatureCard)));
        addSpellEffect(PutCardsIntoLibraryEffect.onBottomInRandomOrder(
                Subjects.restRevealedThisWay(creatureCard)));
    }
}
