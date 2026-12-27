package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.condition.Kicked;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.KickerEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.ShuffleLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardMaxManaValuePredicate;

@CardRegistration(set = "WOE", collectorNumber = "82")
@CardRegistration(set = "WOE", collectorNumber = "336")
public class BeseechTheMirror extends Card {

    public BeseechTheMirror() {
        addStaticEffect(KickerEffect.bargain());
        addSpellEffect(new SearchLibraryEffect(null, LibrarySearchDestination.KEEP_IN_LIBRARY, null, false));
        addSpellEffect(ExileCardsEffect.cards(Subjects.foundThisWay())
                .exiledFaceDown(ExileCardsEffect.FaceDown.YOU_MAY_LOOK));
        addSpellEffect(new ShuffleLibraryEffect(false));
        addSpellEffect(new ConditionalEffect(new Kicked(),
                CastCardEffect.of(Subjects.cardsThisWay(StepKind.EXILE), new CardMaxManaValuePredicate(4))
                        .withoutPayingItsManaCost().ifTheSpellMatchesFilter()));
        addSpellEffect(new PutCardsIntoHandEffect(Subjects.cardsThisWay(StepKind.EXILE)));
    }
}
