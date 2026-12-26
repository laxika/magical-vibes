package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.condition.Kicked;
import com.github.laxika.magicalvibes.model.effect.AnimatePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.KickerEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UntapPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "PLC", collectorNumber = "130")
@CardRegistration(set = "C18", collectorNumber = "152")
public class HuntingWilds extends Card {

    public HuntingWilds() {
        addStaticEffect(new KickerEffect("{3}{G}"));
        addSpellEffect(new SearchLibraryEffect(new Fixed(2), new CardSubtypePredicate(CardSubtype.FOREST),
                LibrarySearchDestination.BATTLEFIELD_TAPPED));
        addSpellEffect(new ConditionalEffect(new Kicked(),
                new UntapPermanentsEffect(Subjects.returnedThisResolution())));
        addSpellEffect(new ConditionalEffect(new Kicked(), new AnimatePermanentsEffect(
                3, 3, List.of(), Set.of(Keyword.HASTE), CardColor.GREEN, Set.of(),
                Subjects.returnedThisResolution(), Duration.PERMANENT)));
    }
}
