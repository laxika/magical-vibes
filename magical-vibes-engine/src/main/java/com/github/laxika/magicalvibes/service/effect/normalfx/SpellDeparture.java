package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.service.GameLogService;

import java.util.List;

/**
 * Where the card of a spell goes when an effect takes the spell off the stack without countering it. A spell cast with
 * flashback is exiled instead of being put anywhere else (CR 702.34a), and one cast with flashforward goes to the
 * bottom of its owner's library, wherever the effect would have put it. The callers of all but
 * {@link #exileWhileResolving} have removed the spell from the stack already; a copy has no card to move (CR 704.5e), so nothing here applies to one.
 */
public final class SpellDeparture {

    /** The library position of the bottom, for {@link #intoLibrary}. */
    static final int BOTTOM = Integer.MAX_VALUE;

    private SpellDeparture() {
    }

    /**
     * Moves the card of a spell an effect or a cost would exile to where its cast sends it instead.
     *
     * @return whether the exile was replaced, so the card must not be exiled
     */
    public static boolean replaceExile(GameData gameData, GameLogService gameLogService, StackEntry spell) {
        if (spell.isCopy() || !spell.isCastWithFlashforward()) {
            return false;
        }
        Card card = spell.getPhysicalCard();
        gameData.playerDecks.get(spell.getOwnerId()).add(card);
        gameLogService.append(gameData, GameLog.cardThen(card, " is put on the bottom of its owner's library."));
        return true;
    }

    /** Exiles the resolving {@code spell} as one of its own instructions says, while it goes on resolving (CR 608.2m). */
    public static void exileWhileResolving(GameData gameData, GameLogService gameLogService, StackEntry spell) {
        gameData.spellLeavesStackWhileResolving(spell);
        if (!spell.isCopy() && !replaceExile(gameData, gameLogService, spell)) {
            gameData.addToExile(spell.getOwnerId(), spell.getPhysicalCard());
        }
        gameLogService.append(gameData, GameLog.isExiled(spell.getCard()));
    }

    /**
     * Moves the card of a spell an effect would put into a hand, a library or the command zone to where its cast sends
     * it instead.
     *
     * @return whether the move was replaced, so the card must not be moved
     */
    static boolean replaceMove(GameData gameData, GameLogService gameLogService, StackEntry spell) {
        if (replaceExile(gameData, gameLogService, spell)) {
            return true;
        }
        if (spell.isCopy() || !spell.isCastWithFlashback()) {
            return false;
        }
        Card card = spell.getPhysicalCard();
        gameData.addToExile(spell.getOwnerId(), card);
        gameLogService.append(gameData, GameLog.isExiled(card));
        return true;
    }

    /** Whether {@link #intoLibrary} puts a card into its owner's library: no copy, and not sent elsewhere by its cast. */
    static boolean reachesLibrary(StackEntry spell) {
        return !spell.isCopy() && !spell.isCastWithFlashback() && !spell.isCastWithFlashforward();
    }

    /**
     * Puts the spell's whole card {@code position} cards from the top of its owner's library, or on the
     * {@link #BOTTOM}, unless its cast sends it elsewhere.
     *
     * @return whether the spell went where the effect puts it; true for a copy, which ceases to exist there
     */
    static boolean intoLibrary(GameData gameData, GameLogService gameLogService, StackEntry spell, int position) {
        if (spell.isCopy()) {
            return true;
        }
        if (replaceMove(gameData, gameLogService, spell)) {
            return false;
        }
        List<Card> library = gameData.playerDecks.get(spell.getOwnerId());
        library.add(Math.min(position, library.size()), spell.getPhysicalCard());
        return true;
    }
}
