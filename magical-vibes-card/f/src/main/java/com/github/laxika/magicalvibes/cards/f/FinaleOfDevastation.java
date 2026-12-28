package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.ManaValueBound;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;


@CardRegistration(set = "WAR", collectorNumber = "160")
@CardRegistration(set = "CMM", collectorNumber = "289")
@CardRegistration(set = "CMM", collectorNumber = "559")
@CardRegistration(set = "CMM", collectorNumber = "700")
@CardRegistration(set = "SLD", collectorNumber = "2438")
public class FinaleOfDevastation extends Card {

    public FinaleOfDevastation() {
        addSpellEffect(new SearchLibraryEffect(new CardTypePredicate(CardType.CREATURE),
                LibrarySearchDestination.BATTLEFIELD, new ManaValueBound(false, 0)).andOrIn(Zone.GRAVEYARD));
        addSpellEffect(new ConditionalEffect(
                Conditions.xAtLeast(10),
                BoostEffect.creaturesYouControl(new XValue(), new XValue())));
        addSpellEffect(new ConditionalEffect(
                Conditions.xAtLeast(10),
                new GrantKeywordEffect(Keyword.HASTE, Subjects.creaturesYouControl())));
    }
}
