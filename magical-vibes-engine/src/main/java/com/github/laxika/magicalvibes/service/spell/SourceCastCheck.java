package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.Player;

import java.util.UUID;

/**
 * A cast as the rules of where it is cast from judge it, before it pays anything ({@link CastSourceRules#check}).
 *
 * @param face the characteristics the card is cast with, its face-down ones when {@code castingFaceDown}
 * @param alternativeCost the alternative cost the cast pays, or {@code null}
 * @param xValue the X or mode it announces, 0 when it announces none
 * @param permissionXValue that X as the cast says it, {@code null} when it announces none
 * @param castLegality whether the spell may be cast now ({@code CastLegality#check}: prohibitions and timing), throwing
 *                          when it may not
 */
record SourceCastCheck(GameData gameData, Player player, Card face, boolean castingFaceDown,
                       HandAlternativeCost alternativeCost, int xValue, Integer permissionXValue,
                       CastRequest request, Runnable castLegality) {

    UUID playerId() {
        return player.getId();
    }

    /** This cast, a split card's half its request casts judged alone (CR 709.3a). */
    SourceCastCheck ofChosenHalf() {
        return new SourceCastCheck(gameData, player,
                SpellCastingService.selectedSplitModeCharacteristics(face, request.xValue()), castingFaceDown,
                alternativeCost, xValue, permissionXValue, request, castLegality);
    }

    /**
     * Refuses an X other than 0 for a spell whose mana cost isn't paid (CR 107.3b), unless {@code price}, the mana cost
     * paid instead, includes X.
     */
    void requireNoX(String price) {
        if (!priceIncludesX(price) && xValue != 0 && gameData.manaCostOf(face) != null
                && gameData.manaCostOf(face).hasX()) {
            throw new IllegalStateException("X must be 0 when the spell's mana cost isn't paid");
        }
    }

    /**
     * Whether {@code price}, a mana cost a cast pays instead of the spell's, includes {X}: the spell's X is then
     * announced and paid with it (Bonfire of the Damned's miracle {X}{R}), else it is 0 (CR 107.3b).
     */
    static boolean priceIncludesX(String price) {
        return price != null && new ManaCost(price).hasX();
    }
}
