package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.ManaValueBound;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.ShuffleLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "MSH", collectorNumber = "237")
public class VisionQuest extends Card {

    public VisionQuest() {
        addSpellEffect(new SearchLibraryEffect(
                new CardAllOfPredicate(List.of(
                        new CardTypePredicate(CardType.ARTIFACT),
                        new CardTypePredicate(CardType.CREATURE))),
                LibrarySearchDestination.KEEP_IN_LIBRARY, new ManaValueBound(false, 0), false).andOrIn(Zone.GRAVEYARD));
        addSpellEffect(new PutCardsOntoBattlefieldEffect(Subjects.foundThisWay())
                .withCounters(CounterType.PLUS_ONE_PLUS_ONE, new XValue()));
        addSpellEffect(new ConditionalEffect(
                Conditions.xAtLeast(4),
                new GrantKeywordEffect(Keyword.HASTE, Subjects.returnedThisResolution())));
        addSpellEffect(ShuffleLibraryEffect.ifSearchedThisWay());
    }
}
