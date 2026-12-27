package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.CastCardsWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardOfOwnLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.ShuffleLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.SkipNextUntapEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;

@CardRegistration(set = "HOU", collectorNumber = "96")
public class HazoretsUndyingFury extends Card {

    public HazoretsUndyingFury() {
        // "Lands you control don't untap during your next untap step." Matched at that untap step, so
        // lands that enter or come under your control later are also affected (2017-07-14 ruling).
        // Resolved first because it can't change what the exile-and-cast effect below sees.
        addSpellEffect(new SkipNextUntapEffect(
                Subjects.controlledBy(Subjects.you(), new PermanentIsLandPredicate()),
                1,
                true));

        // "Shuffle your library, then exile the top four cards. You may cast any number of spells with
        // mana value 5 or less from among them without paying their mana costs."
        addSpellEffect(new ShuffleLibraryEffect(false));
        addSpellEffect(ExileTopCardOfOwnLibraryEffect.of(Subjects.you(), 4));
        addSpellEffect(CastCardsWithoutPayingManaCostEffect.anyNumber(Subjects.cardsThisWay(StepKind.EXILE))
                .eachWithManaValueAtMost(new Fixed(5)));
    }
}
