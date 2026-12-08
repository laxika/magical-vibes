package com.github.laxika.magicalvibes.service.combat.block;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.text.GameText;
import org.springframework.stereotype.Component;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;

/**
 * Renders a {@link BlockDenial} as the sentence shown to the player who tried to declare the block.
 * Presentation only: it decides no legality and holds nothing — the rules question is answered
 * entirely by {@link BlockLegalityService}, which hands over the finished verdict and the two
 * creatures to name. The game is read only to make the creatures' references, so the sentence names
 * a face-down creature only to the players who may look at it (CR 708.5, 708.6).
 *
 * <p>Every message here is the wording the block-legality checks have always surfaced. Treat them as
 * pinned: {@code BlockLegalityContextTest} asserts the message a given board produces, so a reworded
 * arm is a test change, not a silent one.
 */
@Component
public class BlockDenialMessageService {

    /** Describes why {@code blocker} may not block {@code attacker}. */
    public GameText describe(GameData gameData, BlockDenial denial, Permanent blocker, Permanent attacker) {
        GameText.ObjectRef blockerRef = FaceDownVisibility.ref(gameData, blocker);
        GameText.ObjectRef attackerRef = FaceDownVisibility.ref(gameData, attacker);
        return switch (denial.reason()) {
            case CANT_BE_BLOCKED -> GameText.of(attackerRef, " can't be blocked");
            case FLYING -> blockerVersusAttacker(blockerRef, " cannot block ", attackerRef, " (flying)");
            case HORSEMANSHIP -> blockerVersusAttacker(blockerRef, " cannot block ", attackerRef, " (horsemanship)");
            case FEAR -> blockerVersusAttacker(blockerRef, " cannot block ", attackerRef, " (fear)");
            case INTIMIDATE -> blockerVersusAttacker(blockerRef, " cannot block ", attackerRef, " (intimidate)");
            case SKULK -> blockerVersusAttacker(blockerRef, " cannot block ", attackerRef, " (skulk)");
            case NIMBLE -> blockerVersusAttacker(blockerRef, " cannot block ", attackerRef, " (nimble)");
            case SHADOW -> blockerVersusAttacker(blockerRef, " cannot block ", attackerRef, " (shadow)");
            case BLOCKER_LIMITED_TO_ATTACKERS -> GameText.of(blockerRef, " can only block " + denial.detail());
            case GLOBAL_RESTRICTION -> GameText.plain(denial.detail());
            case ATTACKER_LIMITED_TO_BLOCKERS -> GameText.of(attackerRef, " can only be blocked by " + denial.detail());
            case CANT_BE_BLOCKED_BY_MATCHING -> blockerVersusAttacker(blockerRef, " cannot block ", attackerRef, "");
            case CANT_BE_BLOCKED_BY_LESS_POWER ->
                    blockerVersusAttacker(blockerRef, " cannot block ", attackerRef, " (power too low)");
            case LANDWALK -> GameText.of(attackerRef, " can't be blocked (" + denial.detail() + "walk)");
            case CANT_BLOCK_THIS_TURN -> GameText.of(blockerRef, " can't block this turn");
            case CANT_BLOCK -> GameText.of(blockerRef, " can't block");
            case CANT_BLOCK_POWER_AT_LEAST_OWN_TOUGHNESS ->
                    blockerVersusAttacker(blockerRef, " can't block ", attackerRef, " (power too high)");
            case CANT_BLOCK_HIGH_POWER ->
                    blockerVersusAttacker(blockerRef, " can't block ", attackerRef, " (power too high)");
            case CANT_BLOCK_THAT_ATTACKER ->
                    blockerVersusAttacker(blockerRef, " can't block ", attackerRef, " this turn");
            case PROTECTION -> blockerVersusAttacker(blockerRef, " cannot block ", attackerRef, " (protection)");
        };
    }

    /**
     * "{@code blocker}{@code verb}{@code attacker}{@code suffix}", such as "Wall of Air cannot block Nightwing
     * (flying)".
     */
    private static GameText blockerVersusAttacker(GameText.ObjectRef blocker, String verb, GameText.ObjectRef attacker,
                                                  String suffix) {
        return GameText.builder().ref(blocker).text(verb).ref(attacker).text(suffix).build();
    }
}
