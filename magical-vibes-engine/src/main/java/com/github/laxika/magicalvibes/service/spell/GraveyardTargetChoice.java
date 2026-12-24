package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.GameActionException;

import java.util.Optional;

/**
 * Whether a spell asks its caster for graveyard card targets as it is cast (CR 601.2c).
 *
 * @param refusal why the spell can't be given the graveyard targets it needs, or empty when it can or needs none
 * @param asked   whether the caster has graveyard targets to choose
 */
record GraveyardTargetChoice(Optional<GameText> refusal, boolean asked) {

    /** The spell has no graveyard target to choose, or can choose none and needs none. */
    static final GraveyardTargetChoice NONE = new GraveyardTargetChoice(Optional.empty(), false);

    static final GraveyardTargetChoice ASKED = new GraveyardTargetChoice(Optional.empty(), true);

    static GraveyardTargetChoice refused(String reason) {
        return new GraveyardTargetChoice(Optional.of(GameText.plain(reason)), false);
    }

    /** Runs {@code ask} when the caster has targets to choose, and says whether it did. A refused choice throws. */
    boolean begin(Runnable ask) {
        GameActionException.throwIfPresent(refusal);
        if (asked) {
            ask.run();
        }
        return asked;
    }
}
