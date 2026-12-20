package com.github.laxika.magicalvibes.service.cast;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.GameActionException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Whether a player may begin to cast a spell (CR 601.3), asked the same way by what availability offers and by the cast
 * itself: the zone the spell is cast from must let it be cast from there, and no rule or effect may prohibit it
 * ({@link CastingPermissionService#spellProhibition}). Each check exists once, as a refusal ({@link GameText}, or
 * {@code null} when the cast may begin) for a caller that only asks, and as {@link #check} that throws it.
 *
 * <p>Only casts from a hand and from the command zone are judged here so far. A spell's timing, its targets and its
 * costs are not here: the cast judges them with what it announces, and availability estimates them.
 */
@Service
@RequiredArgsConstructor
public class CastLegality {

    private static final GameText CAST_ONLY_FROM_GRAVEYARD = GameText.plain("Card cannot be cast from hand");
    private static final GameText HAND_CASTS_RESTRICTED = GameText.plain("Card is not playable");

    private final CastingPermissionService castingPermissionService;

    /**
     * Why {@code candidate} can't begin to be cast now, or {@code null} when it may: a card cast only from a graveyard
     * cast from elsewhere, a restriction on casting spells from the hand cast from
     * ({@link CastingPermissionService#isSpellCastingFromHandRestricted}), or a prohibition on the spell
     * ({@link CastingPermissionService#spellProhibition}).
     */
    public GameText refusal(GameData gameData, CastCandidate candidate) {
        if (candidate.face().isCastOnlyFromGraveyard() && candidate.zone() != Zone.GRAVEYARD) {
            return CAST_ONLY_FROM_GRAVEYARD;
        }
        if (candidate.zone() == Zone.HAND
                && castingPermissionService.isSpellCastingFromHandRestricted(gameData, candidate.playerId())) {
            return HAND_CASTS_RESTRICTED;
        }
        return castingPermissionService.spellProhibition(gameData, candidate.playerId(), candidate.face());
    }

    /** Throws {@link #refusal} as a {@link GameActionException} when {@code candidate} can't begin to be cast now. */
    public void check(GameData gameData, CastCandidate candidate) {
        GameText refusal = refusal(gameData, candidate);
        if (refusal != null) {
            throw new GameActionException(refusal);
        }
    }
}
