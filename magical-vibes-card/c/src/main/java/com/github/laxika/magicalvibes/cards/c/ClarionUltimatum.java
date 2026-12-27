package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "ALA", collectorNumber = "163")
public class ClarionUltimatum extends Card {

    public ClarionUltimatum() {
        // Choose five permanents you control (each of them when you control fewer, its ruling). For each of those
        // permanents, you may search your library for a card with the same name as that permanent. Put those cards
        // onto the battlefield tapped, then shuffle: one search (its ruling).
        addSpellEffect(ChoosePermanentsEffect.exactly(5, Subjects.controlledBy(Subjects.you()),
                "five permanents you control"));
        addSpellEffect(SearchLibraryEffect.sameNameAsEach(
                Subjects.thisWay(StepKind.CHOOSE), true, null, LibrarySearchDestination.BATTLEFIELD_TAPPED));
    }
}
