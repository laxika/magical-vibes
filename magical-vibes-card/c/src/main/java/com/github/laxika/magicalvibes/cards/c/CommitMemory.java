package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.cards.m.Memory;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.PutTargetPermanentIntoLibraryNFromTopEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;

/**
 * Commit // Memory — front half (Commit).
 * Instant — Put target spell or nonland permanent into its owner's library second from the top.
 * Back half (Memory) is cast only from the graveyard via Aftermath (FlashbackCast on the back face).
 */
@CardRegistration(set = "AKH", collectorNumber = "211")
@CardRegistration(set = "AKR", collectorNumber = "54")
@CardRegistration(set = "MB1", collectorNumber = "211")
@CardRegistration(set = "NCC", collectorNumber = "216")
@CardRegistration(set = "LCC", collectorNumber = "147")
public class CommitMemory extends Card {

    public CommitMemory() {
        setBackFaceCard(new Memory());

        // Put target spell or nonland permanent into its owner's library second from the top.
        addSpellEffect(new PutTargetPermanentIntoLibraryNFromTopEffect(1)
                .withTargetFilter(new PermanentNotPredicate(new PermanentIsLandPredicate()))
                .orTargetSpell());
    }

    @Override
    public String getBackFaceClassName() {
        return "Memory";
    }
}
