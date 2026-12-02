package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;

import java.util.List;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RevealCardsFromTopUntilEffect;

@CardRegistration(set = "MIC", collectorNumber = "14")
@CardRegistration(set = "MIC", collectorNumber = "52")
public class EmptyTheLaboratory extends Card {

    public EmptyTheLaboratory() {
        addSpellEffect(new SacrificePermanentsEffect(
                new XValue(), new PermanentHasSubtypePredicate(CardSubtype.ZOMBIE),
                Subjects.you()).withRecordedSacrificeCount());
        CardPredicate zombieCreatureCard = new CardAllOfPredicate(List.of(
                new CardTypePredicate(CardType.CREATURE),
                new CardSubtypePredicate(CardSubtype.ZOMBIE)));
        addSpellEffect(new RevealCardsFromTopUntilEffect(Subjects.you(), zombieCreatureCard, new EventValue()));
        addSpellEffect(new PutCardsOntoBattlefieldEffect(Subjects.revealedThisWay(zombieCreatureCard)));
        addSpellEffect(PutCardsIntoLibraryEffect.onBottomInRandomOrder(
                Subjects.restRevealedThisWay(zombieCreatureCard)));
    }
}
