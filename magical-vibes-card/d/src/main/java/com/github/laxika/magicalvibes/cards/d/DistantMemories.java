package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.EachPlayerMayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "MBS", collectorNumber = "24")
public class DistantMemories extends Card {

    public DistantMemories() {
        addSpellEffect(new SearchLibraryEffect(null, LibrarySearchDestination.EXILE));
        addSpellEffect(new ConditionalEffect(new HappenedThisWay(StepKind.EXILE), EachPlayerMayEffect.of(
                Subjects.eachOpponent(),
                "Let its caster put the exiled card into their hand? If no player does, they draw three cards.",
                players -> new PutCardsIntoHandEffect(Subjects.cardsThisWay(StepKind.EXILE)))));
        addSpellEffect(new ConditionalEffect(new NotCondition(new HappenedThisWay(StepKind.RETURN)), new DrawCardEffect(3)));
    }
}
