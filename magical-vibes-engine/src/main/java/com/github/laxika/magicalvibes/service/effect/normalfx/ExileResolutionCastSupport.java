package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.SpellFace;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.spell.CastAnnouncer;
import com.github.laxika.magicalvibes.service.spell.CastSessionService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.EnumSet;
import java.util.Set;
import java.util.UUID;

/**
 * The answer to a {@link CastCardEffect#ifNotCast} offer: "you may cast [the exiled card]. If you don't, X". An
 * accepted offer casts the card from exile for its mana cost during the resolution (CR 608.2g) as a
 * {@link CastSessionService} cast, its caster announcing its face, modes, kicker, X and targets as the cast asks for
 * them; a declined one, or a cast that can't be finished (the card left exile, can't be cast now, has no legal target
 * or a cost that can't be paid), puts X next in the paused resolution. The resolution then goes on.
 *
 * <p>An adventurer card may be cast as its Adventure, and a modal double-faced card as its nonland back face, each
 * face judged by its own characteristics (CR 716.3a, 712.8b): a land card with an Adventure is cast only as its
 * Adventure, and with both faces castable the caster chooses.
 */
@Component
public class ExileResolutionCastSupport {

    private final GameLogService gameLogService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final CastingPermissionService castingPermissionService;
    private final CastSessionService castSessionService;

    public ExileResolutionCastSupport(GameLogService gameLogService,
                                      PredicateEvaluationService predicateEvaluationService,
                                      @Lazy CastingPermissionService castingPermissionService,
                                      @Lazy CastSessionService castSessionService) {
        this.gameLogService = gameLogService;
        this.predicateEvaluationService = predicateEvaluationService;
        this.castingPermissionService = castingPermissionService;
        this.castSessionService = castSessionService;
    }

    /**
     * Whether the offer reaches {@code card}: the card is a nonland card {@code filter} admits, or its other face, an
     * Adventure or a modal double-faced card's back face, is one {@code filter} admits by that face's characteristics
     * (CR 716.3a, 712.8b), a land card's Adventure included.
     */
    public boolean offers(GameData gameData, UUID sourceCardId, CardPredicate filter, Card card) {
        return admits(gameData, sourceCardId, filter, card)
                || admits(gameData, sourceCardId, filter,
                CastingPermissionService.otherFaceSpellCharacteristics(card));
    }

    /**
     * Answers the offer of {@code ability} (its {@code targetCardId} the exiled card): accepted, the card is cast as
     * one of the faces the offer reaches that can be cast now, its caster announcing each choice as the cast asks for
     * it ({@link CastSessionService}).
     */
    public void handle(GameData gameData, Player player, boolean accepted, PendingMayAbility ability,
                       CastCardEffect castEffect) {
        CardEffect ifNotCast = castEffect.ifNotCastEffect();
        if (!accepted) {
            gameLogService.append(gameData, GameLog.textCardText(
                    player.getUsername() + " declines to cast ", ability.sourceCard(), "."));
            castSessionService.notCast(gameData, ifNotCast);
            return;
        }
        ExiledCardEntry exiledEntry = gameData.findExiledCard(ability.targetCardId());
        if (exiledEntry == null) {
            castSessionService.notCast(gameData, ifNotCast);
            return;
        }

        Card physicalCard = exiledEntry.card();
        StackEntry resolving = gameData.pendingEffectResolutionEntry;
        UUID sourceCardId = resolving == null ? null : resolving.getCard().getId();
        Set<SpellFace> faces = EnumSet.noneOf(SpellFace.class);
        for (SpellFace face : SpellFace.CASTABLE) {
            Card characteristics = CastAnnouncer.characteristics(physicalCard, face);
            if (admits(gameData, sourceCardId, castEffect.filter(), characteristics)
                    && castingPermissionService.canCastDuringResolution(gameData, player.getId(), characteristics,
                        gameData.exileCastZone(characteristics.getId()))) {
                faces.add(face);
            }
        }
        if (faces.isEmpty()) {
            gameLogService.append(gameData, GameLog.cardThen(physicalCard, " cannot be cast right now."));
            castSessionService.notCast(gameData, ifNotCast);
            return;
        }
        castSessionService.castDuringResolution(gameData, player, physicalCard.getId(),
                new CastSource.ResolutionCast(false, false, GameData.ResolutionCastFollowUp.ifNotCast(ifNotCast),
                        faces));
    }

    /** Whether {@code face}, a card or its other face's characteristics, is a nonland spell {@code filter} admits. */
    private boolean admits(GameData gameData, UUID sourceCardId, CardPredicate filter, Card face) {
        return face != null && !face.hasType(CardType.LAND)
                && predicateEvaluationService.matchesCardPredicate(face, filter, sourceCardId, gameData);
    }
}
