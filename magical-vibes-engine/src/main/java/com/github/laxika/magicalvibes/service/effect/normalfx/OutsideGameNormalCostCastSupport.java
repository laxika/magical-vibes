package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.OutsideGameCards;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.service.input.InputCompletionService;
import com.github.laxika.magicalvibes.service.spell.CastAnnouncer;
import com.github.laxika.magicalvibes.service.spell.CastSessionService;
import com.github.laxika.magicalvibes.model.effect.PayFreeCastCostIncreaseEffect;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Casts an instant or sorcery spell from its caster's sideboard for its mana cost while an effect resolves ("you may
 * cast an instant or sorcery spell from your sideboard", Your Wish Is My Command). The cast session makes it
 * ({@link #castThroughSession}): each face that is an instant or sorcery spell may be cast, judged by its own
 * characteristics (CR 709.3a, 712.8c, 716.3a), its caster announcing its modes, with the one more mode the
 * permission gives, kicker, X and targets as the cast asks for them.
 */
@Slf4j
@Component
public class OutsideGameNormalCostCastSupport {

    private final GameLogService gameLogService;
    private final InputCompletionService inputCompletionService;
    @Autowired
    @Lazy
    private com.github.laxika.magicalvibes.service.cast.CastingPermissionService castingPermissionService;
    @Autowired
    @Lazy
    private CastSessionService castSessionService;

    public OutsideGameNormalCostCastSupport(GameLogService gameLogService,
                                            @Lazy InputCompletionService inputCompletionService) {
        this.gameLogService = gameLogService;
        this.inputCompletionService = inputCompletionService;
    }

    /**
     * Casts {@code cardId}, in {@code player}'s sideboard, as an instant or sorcery spell for its mana cost through the
     * cast session (CR 608.2g): the permission lets a modal spell choose one more mode; not cast, the card stays in the
     * sideboard and the offers {@code otherOffers} names stay open (CR 601.2), withdrawn once it is cast. A card no
     * longer in the sideboard isn't cast.
     */
    public void castThroughSession(GameData gameData, Player player, UUID cardId,
                                   java.util.function.Predicate<PendingMayAbility> otherOffers) {
        Card card = outsideGameCard(gameData, player.getId(), cardId);
        if (card == null) {
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        if (!castingPermissionService.mayBeginCastDuringResolution(gameData, player.getId(), card)) {
            gameLogService.append(gameData, GameLog.cardThen(card,
                    " can't be cast right now and stays outside the game."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        if (!gameData.mayPlayFromOutsideGame(cardId)) {
            gameData.permitPlayFromOutsideGame(card.getName(), null, player.getId(), List.of(cardId), true, true);
        }
        CastOfferRounds.propose(gameData, cardId, null, null, otherOffers);
        castSessionService.castFromSideboard(gameData, player, player.getId(), cardId,
                new CastSource.ResolutionCast(false, false, GameData.ResolutionCastFollowUp.notCastTo(
                        PayFreeCastCostIncreaseEffect.IfNotCast.STAYS_OUTSIDE_GAME, player.getId(), null),
                        CastAnnouncer.facesWhere(card, OutsideGameNormalCostCastSupport::isInstantOrSorcery)),
                false);
    }

    /** The card with {@code cardId} outside the game that {@code playerId} may cast from, or {@code null}. */
    private static Card outsideGameCard(GameData gameData, UUID playerId, UUID cardId) {
        return OutsideGameCards.view(gameData, playerId).stream()
                .filter(candidate -> candidate.getId().equals(cardId))
                .findFirst()
                .orElse(null);
    }

    /**
     * Whether {@code card} may be cast as an instant or sorcery spell: it is an instant or sorcery card, or a face it
     * may be cast as is one, an Adventure or a modal double-faced card's back face (CR 712.8c, 716.3a).
     */
    public static boolean isInstantOrSorceryCard(Card card) {
        return !CastAnnouncer.facesWhere(card, OutsideGameNormalCostCastSupport::isInstantOrSorcery).isEmpty();
    }

    private static boolean isInstantOrSorcery(Card card) {
        return card.hasType(CardType.INSTANT) || card.hasType(CardType.SORCERY);
    }

}
