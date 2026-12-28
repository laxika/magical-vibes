package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.condition.Kicked;
import com.github.laxika.magicalvibes.model.effect.ConditionalReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.KickerEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.ShuffleLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;

@CardRegistration(set = "WHO", collectorNumber = "101")
@CardRegistration(set = "WHO", collectorNumber = "394")
@CardRegistration(set = "WHO", collectorNumber = "706")
@CardRegistration(set = "WHO", collectorNumber = "985")
public class TheFiveDoctors extends Card {

    public TheFiveDoctors() {
        addStaticEffect(new KickerEffect("{5}"));
        addSpellEffect(new SearchLibraryEffect(new Fixed(5), new CardSubtypePredicate(CardSubtype.DOCTOR),
                LibrarySearchDestination.REVEAL_ONLY).withoutShuffle().andOrIn(Zone.GRAVEYARD));
        addSpellEffect(new ConditionalReplacementEffect(
                new Kicked(),
                new PutCardsIntoHandEffect(Subjects.foundThisWay()),
                new PutCardsOntoBattlefieldEffect(Subjects.foundThisWay())));
        addSpellEffect(ShuffleLibraryEffect.ifSearchedThisWay());
    }
}
