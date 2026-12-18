package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ExilePlayCostModifier;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.SpellFace;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.input.InputCompletionService;
import com.github.laxika.magicalvibes.service.spell.CastAnnouncer;
import com.github.laxika.magicalvibes.service.spell.CastSessionService;
import java.util.Set;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

/**
 * Supports a may-cast-from-exile offer that pays the reduced mana cost. The cast session makes the cast
 * ({@link #castThroughSession}): the faces the offer admits are offered, its caster announcing face, modes, kicker, X
 * and targets as the cast asks for them, and the reduction is taken off its total cost (CR 601.2f). A split card is
 * cast as a half, chosen as it is cast, and only
 * that half's cost is paid (CR 709.3). An adventurer
 * card may be cast as its Adventure and a modal double-faced card as its nonland back face, the face chosen as it is
 * cast (CR 716.3, 712.8b). An offer for a kind of spell ("an artifact spell") casts only a face that is one, each face
 * judged by its own characteristics (CR 601.3e, 712.8c, 716.3a).
 */
@Slf4j
@Component
public class ExileReducedCastSupport {

    private final GameLogService gameLogService;
    private final InputCompletionService inputCompletionService;
    private final CastingPermissionService castingPermissionService;
    private final PredicateEvaluationService predicateEvaluationService;
    @Autowired
    @Lazy
    private CastSessionService castSessionService;

    public ExileReducedCastSupport(GameLogService gameLogService,
                                   @Lazy InputCompletionService inputCompletionService,
                                   @Lazy CastingPermissionService castingPermissionService,
                                   @Lazy PredicateEvaluationService predicateEvaluationService) {
        this.gameLogService = gameLogService;
        this.inputCompletionService = inputCompletionService;
        this.castingPermissionService = castingPermissionService;
        this.predicateEvaluationService = predicateEvaluationService;
    }

    public void castFromExileWithCostReduction(GameData gameData, Player player, UUID exileCardId,
                                               int genericCostReduction) {
        castFromExileWithCostReduction(gameData, player, exileCardId, genericCostReduction, false);
    }

    /**
     * Casts an exiled card for its mana cost while an ability resolves. Like any spell it ends up in its owner's
     * graveyard as it resolves (CR 608.2n), and a cast that can't be completed leaves the card in exile.
     */
    public void castFromExileWithNormalCostDuringResolution(GameData gameData, Player player,
                                                             UUID exileCardId) {
        castFromExileWithCostReduction(gameData, player, exileCardId, 0, false);
    }

    public void castFromExileWithCostReduction(GameData gameData, Player player, UUID exileCardId,
                                               int genericCostReduction,
                                               boolean putOnBottomOfOwnersLibraryInsteadOfGraveyard) {
        castFromExileWithCostReduction(gameData, player, exileCardId, genericCostReduction,
                putOnBottomOfOwnersLibraryInsteadOfGraveyard, null);
    }

    /**
     * Casts an exiled card for its reduced cost as a spell {@code spellFilter} admits ("an artifact spell"), or as any
     * spell when it is {@code null}: only a face the filter admits is cast or offered (CR 601.3e, 712.8c, 716.3a).
     */
    public void castFromExileWithCostReduction(GameData gameData, Player player, UUID exileCardId,
                                               int genericCostReduction,
                                               boolean putOnBottomOfOwnersLibraryInsteadOfGraveyard,
                                               CardPredicate spellFilter) {
        ExiledCardEntry exiledEntry = gameData.findExiledCard(exileCardId);
        if (exiledEntry == null) {
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        castThroughSession(gameData, player, exiledEntry.card(), genericCostReduction,
                putOnBottomOfOwnersLibraryInsteadOfGraveyard, spellFilter);
    }

    /**
     * Casts the exiled {@code card} for its mana cost less {@code genericCostReduction} through the cast session
     * (CR 608.2g, 601.2f), as any nonland face {@code spellFilter} admits that may be cast from exile now; not cast, it
     * stays exiled without the reduction.
     */
    private void castThroughSession(GameData gameData, Player player, Card card, int genericCostReduction,
                                    boolean putOnBottomOfOwnersLibraryInsteadOfGraveyard,
                                    CardPredicate spellFilter) {
        UUID playerId = player.getId();
        Set<SpellFace> faces = CastAnnouncer.facesWhere(card, face -> !face.hasType(CardType.LAND)
                && admits(gameData, spellFilter, face)
                && castingPermissionService.canCastDuringResolution(gameData, playerId, face,
                        gameData.exileCastZone(face.getId())));
        if (faces.isEmpty()) {
            gameLogService.append(gameData, GameLog.cardThen(card, " cannot be cast right now and stays exiled."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        installCostReduction(gameData, card.getId(), playerId, genericCostReduction);
        castSessionService.castDuringResolution(gameData, player, card.getId(),
                new CastSource.ResolutionCast(false, putOnBottomOfOwnersLibraryInsteadOfGraveyard,
                        GameData.ResolutionCastFollowUp.UNDO_IF_NOT_CAST, faces));
    }

    private boolean admits(GameData gameData, CardPredicate spellFilter, Card face) {
        return spellFilter == null || predicateEvaluationService.matchesCardPredicate(face, spellFilter, null, gameData);
    }

    private void installCostReduction(GameData gameData, UUID cardId, UUID playerId, int amount) {
        gameData.setExilePlayCostModifier(cardId, new ExilePlayCostModifier(playerId, null, -amount));
    }
}
