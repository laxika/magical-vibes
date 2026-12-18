package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.SpellFace;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.input.InputCompletionService;
import com.github.laxika.magicalvibes.service.spell.CastAnnouncer;
import com.github.laxika.magicalvibes.service.spell.CastSessionService;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

/**
 * Starts a cast of a copy that is currently in exile, optionally using a specified mana cost. The cast session makes
 * it ({@link #castCopyThroughSession}), its caster announcing face, modes, kicker, X and targets as the cast asks for
 * them, a split card's copy as a half chosen as it is cast (CR 709.3).
 */
@Slf4j
@Component
public class ExileNormalCostCopySupport {

    private final GameLogService gameLogService;
    private final InputCompletionService inputCompletionService;
    private final CastingPermissionService castingPermissionService;
    @Autowired
    @Lazy
    private CastSessionService castSessionService;

    public ExileNormalCostCopySupport(GameLogService gameLogService,
                                      @Lazy InputCompletionService inputCompletionService,
                                      @Lazy CastingPermissionService castingPermissionService) {
        this.castingPermissionService = castingPermissionService;
        this.gameLogService = gameLogService;
        this.inputCompletionService = inputCompletionService;
    }

    /**
     * Starts the cast of a copy in exile for {@code manaCostOverride} instead of its mana cost ({@code null} for its
     * own) through the cast session ({@link #castCopyThroughSession}), which asks for X (CR 601.2b) and every other
     * announcement as the cast reaches it. A copy no longer in exile isn't cast.
     */
    public void offerCast(GameData gameData, Player player, Card copy, String manaCostOverride) {
        if (gameData.findExiledCard(copy.getId()) == null) {
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        castCopyThroughSession(gameData, player, copy, GameData.ResolutionCastFollowUp.UNDO_IF_NOT_CAST,
                manaCostOverride, " cannot be cast from exile.");
    }

    /**
     * Casts {@code copy}, in exile, through the cast session while an effect resolves (CR 608.2g, 707.12), as each
     * nonland face it may be cast as from the zone it was created in (CR 712.8b, 716.3), for {@code price} instead of its
     * mana cost (CR 118.9; {@code "{0}"} for "without paying its mana cost", {@code null} for its own), with
     * {@code followUp}'s "if you do" riders once it is cast. A copy that can't be cast ceases to exist (CR 707.10a):
     * one with no face to cast now is logged with {@code cantCastReason}.
     */
    public void castCopyThroughSession(GameData gameData, Player player, Card copy,
                                       GameData.ResolutionCastFollowUp followUp, String price,
                                       String cantCastReason) {
        Set<SpellFace> faces = CastAnnouncer.facesWhere(copy, face -> !face.hasType(CardType.LAND)
                && castingPermissionService.canCastDuringResolution(gameData, player.getId(), face,
                        gameData.exileCastZone(face.getId())));
        if (faces.isEmpty()) {
            gameData.removeFromExile(copy.getId());
            gameLogService.append(gameData, GameLog.cardThen(copy, cantCastReason));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        CastSource.ResolutionCast resolution = new CastSource.ResolutionCast(true, false, followUp, faces);
        castSessionService.castDuringResolution(gameData, player, copy.getId(),
                price == null ? resolution : resolution.forManaCost(price));
    }
}
