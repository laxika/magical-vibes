package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.EffectResolution;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.input.InputCompletionService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.service.spell.SpellCastingService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The answer to a {@link CastCardEffect#ifNotCast} offer: "you may cast [the exiled card]. If you don't, X". An
 * accepted offer casts the card from exile for its mana cost during the resolution (CR 608.2g), its targets chosen
 * first, then its costs paid (CR 601.2h); a declined one, or a cast that can't be finished (the card left exile, can't
 * be cast now, has no legal target or a cost that can't be paid), puts X next in the paused resolution. The resolution
 * then goes on.
 *
 * <p>An adventurer card may be cast as its Adventure, and a modal double-faced card as its nonland back face, for that
 * face's mana cost and with its targets, each face judged by its own characteristics (CR 716.3a, 712.8c): a land card
 * with an Adventure is cast only as its Adventure, and with both faces castable the caster chooses (CR 716.3, 712.8b).
 *
 * <p>It also finishes any paid cast made while something resolves that stopped to ask for its graveyard targets first
 * ({@link #completeCastAfterGraveyardTargets}).
 */
@Slf4j
@Component
public class ExileResolutionCastSupport {

    private final ExileCastTargetSupport exileCastTargetSupport;
    private final GameLogService gameLogService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final PlayerInputService playerInputService;
    private final InputCompletionService inputCompletionService;
    private final SpellCastingService spellCastingService;
    private final ExileFreeCastQueueSupport exileFreeCastQueueSupport;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    @org.springframework.beans.factory.annotation.Autowired
    @Lazy
    private FreeCastTargetSupport freeCastTargetSupport;
    @org.springframework.beans.factory.annotation.Autowired
    @Lazy
    private LifeSupport lifeSupport;

    public ExileResolutionCastSupport(ExileCastTargetSupport exileCastTargetSupport,
                                      GameLogService gameLogService,
                                      PredicateEvaluationService predicateEvaluationService,
                                      @Lazy PlayerInputService playerInputService,
                                      @Lazy InputCompletionService inputCompletionService,
                                      @Lazy SpellCastingService spellCastingService,
                                      @Lazy ExileFreeCastQueueSupport exileFreeCastQueueSupport,
                                      @Lazy InteractionHandlerRegistry interactionHandlerRegistry) {
        this.exileCastTargetSupport = exileCastTargetSupport;
        this.gameLogService = gameLogService;
        this.predicateEvaluationService = predicateEvaluationService;
        this.playerInputService = playerInputService;
        this.inputCompletionService = inputCompletionService;
        this.spellCastingService = spellCastingService;
        this.exileFreeCastQueueSupport = exileFreeCastQueueSupport;
        this.interactionHandlerRegistry = interactionHandlerRegistry;
    }

    /**
     * Whether the offer reaches {@code card}: the card is a nonland card {@code filter} admits, or its other face, an
     * Adventure or a modal double-faced card's back face, is one {@code filter} admits by that face's characteristics
     * (CR 716.3a, 712.8c), a land card's Adventure included.
     */
    public boolean offers(GameData gameData, UUID sourceCardId, CardPredicate filter, Card card) {
        return admits(gameData, sourceCardId, filter, card)
                || admits(gameData, sourceCardId, filter,
                CastingPermissionService.otherFaceSpellCharacteristics(card));
    }

    /** Answers the offer of {@code ability} (its {@code targetCardId} the exiled card). */
    public void handle(GameData gameData, Player player, boolean accepted, PendingMayAbility ability,
                       CastCardEffect castEffect) {
        CardEffect ifNotCast = castEffect.ifNotCastEffect();
        if (!accepted) {
            gameLogService.append(gameData, GameLog.textCardText(
                    player.getUsername() + " declines to cast ", ability.sourceCard(), "."));
            notCast(gameData, ifNotCast);
            return;
        }
        ExiledCardEntry exiledEntry = gameData.findExiledCard(ability.targetCardId());
        if (exiledEntry == null) {
            notCast(gameData, ifNotCast);
            return;
        }

        Card physicalCard = exiledEntry.card();
        StackEntry resolving = gameData.pendingEffectResolutionEntry;
        UUID sourceCardId = resolving == null ? null : resolving.getCard().getId();
        Card otherFace = CastingPermissionService.otherFaceSpellCharacteristics(physicalCard);
        boolean cardCastable = admits(gameData, sourceCardId, castEffect.filter(), physicalCard)
                && exileFreeCastQueueSupport.castableFromExile(gameData, player.getId(), physicalCard);
        boolean otherFaceCastable = admits(gameData, sourceCardId, castEffect.filter(), otherFace)
                && exileFreeCastQueueSupport.castableFromExile(gameData, player.getId(), otherFace);
        if (!cardCastable && !otherFaceCastable) {
            gameLogService.append(gameData, GameLog.cardThen(physicalCard, " cannot be cast right now."));
            notCast(gameData, ifNotCast);
            return;
        }
        if (cardCastable && otherFaceCastable) {
            Map<String, Boolean> faces = new LinkedHashMap<>();
            faces.put("Cast " + physicalCard.getName(), false);
            faces.put("Cast " + otherFace.getName(), true);
            interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(player.getId(), null, null,
                    new ChoiceContext.PaidExileCastFaceChoice(physicalCard.getId(), ifNotCast, faces),
                    new ArrayList<>(faces.keySet()), "Choose which spell to cast."));
            return;
        }
        cast(gameData, player, physicalCard, otherFaceCastable, ifNotCast);
    }

    /** Casts the exiled card as the face its caster chose ({@link ChoiceContext.PaidExileCastFaceChoice}). */
    public void completeFaceChoice(GameData gameData, Player player, String choice,
                                   ChoiceContext.PaidExileCastFaceChoice context) {
        Boolean asOtherFace = context.faces().get(choice);
        if (asOtherFace == null) {
            throw new IllegalStateException("Invalid spell face choice");
        }
        gameData.interaction.clearAwaitingInput();
        ExiledCardEntry exiledEntry = gameData.findExiledCard(context.cardId());
        if (exiledEntry == null) {
            notCast(gameData, context.ifNotCastEffect());
            return;
        }
        cast(gameData, player, exiledEntry.card(), asOtherFace, context.ifNotCastEffect());
    }

    /** Takes the next target of the spell being cast and, once every target is chosen, casts it. */
    public void completeTarget(GameData gameData, UUID targetId,
                               PermanentChoiceContext.PaidExileCastSpellTarget context) {
        Card card = context.cardToCast();
        Player player = new Player(context.controllerId(), gameData.playerIdToName.get(context.controllerId()));
        if (card.getMaxTargets() > 1) {
            List<UUID> chosen = new ArrayList<>(context.chosenTargets());
            chosen.add(targetId);
            if (chosen.size() < card.getMaxTargets()) {
                List<UUID> nextCandidates = exileCastTargetSupport.nextSlotCandidates(
                        gameData, card, context.controllerId(), chosen);
                if (nextCandidates.isEmpty()) {
                    notCast(gameData, context.ifNotCastEffect());
                    return;
                }
                gameData.interaction.setPermanentChoiceContext(new PermanentChoiceContext.PaidExileCastSpellTarget(
                        card, context.controllerId(), context.ifNotCastEffect(), chosen, context.physicalCard()));
                playerInputService.beginPermanentChoice(gameData, context.controllerId(), nextCandidates,
                        "Choose a target for " + card.getName() + ".");
                return;
            }
            castWithTargets(gameData, player, card, null, chosen, context.physicalCard(), context.ifNotCastEffect());
            return;
        }
        castWithTargets(gameData, player, card, targetId, List.of(), context.physicalCard(),
                context.ifNotCastEffect());
    }

    /**
     * Casts the spell with every target chosen for a spell that takes more than one ({@link FreeCastTargetSupport}).
     */
    public void completeTargets(GameData gameData, List<UUID> targetIds,
                                PermanentChoiceContext.PaidExileCastSpellTarget context) {
        Player player = new Player(context.controllerId(), gameData.playerIdToName.get(context.controllerId()));
        castWithTargets(gameData, player, context.cardToCast(), null, targetIds, context.physicalCard(),
                context.ifNotCastEffect());
    }

    /**
     * Casts {@code physicalCard}, as its other face ({@link CastingPermissionService#otherFaceSpellCharacteristics})
     * when {@code asOtherFace} is set: the face cast decides its targets and costs (CR 716.3a, 712.8c), the physical
     * card goes on the stack (CR 716.3b).
     */
    private void cast(GameData gameData, Player player, Card physicalCard, boolean asOtherFace, CardEffect ifNotCast) {
        Card card = asOtherFace
                ? CastingPermissionService.otherFaceSpellCharacteristics(physicalCard) : physicalCard;
        if (EffectResolution.needsTarget(card)) {
            List<UUID> firstCandidates = exileCastTargetSupport.firstSlotCandidates(gameData, card, player.getId());
            boolean hasLegalTargets = card.getMaxTargets() > 1
                    ? exileCastTargetSupport.hasLegalTargetSet(gameData, card, player.getId())
                    : !firstCandidates.isEmpty();
            if (!hasLegalTargets) {
                notCast(gameData, ifNotCast);
                return;
            }

            freeCastTargetSupport.begin(gameData, player.getId(), new PermanentChoiceContext.PaidExileCastSpellTarget(
                            card, player.getId(), ifNotCast, List.of(), asOtherFace ? physicalCard : null),
                    card, card.getCastingCostsAndSpellEffects(), 0, false, firstCandidates,
                    "Choose a target for " + card.getName() + ".");
            return;
        }
        castWithTargets(gameData, player, card, null, List.of(), asOtherFace ? physicalCard : null, ifNotCast);
    }

    /**
     * Casts {@code card} with its targets, as the other face of {@code physicalCard} when that is given: its Adventure,
     * or a modal double-faced card's back face.
     */
    private void castWithTargets(GameData gameData, Player player, Card card, UUID targetId, List<UUID> targetIds,
                                 Card physicalCard, CardEffect ifNotCast) {
        boolean asModalBackFace = physicalCard != null && physicalCard.isModalDoubleFaced();
        try {
            spellCastingService.playCardFromExileAsResolutionCast(gameData, player, card.getId(), 0, targetId,
                    targetIds, false, false, physicalCard != null && !asModalBackFace, asModalBackFace,
                    GameData.ResolutionCastFollowUp.ifNotCast(ifNotCast));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
        } catch (IllegalStateException ex) {
            log.info("Game {} - {} could not cast {} from exile during a resolution",
                    gameData.id, player.getUsername(), card.getName());
            notCast(gameData, ifNotCast);
        }
    }

    /**
     * Makes again a cast made while something resolves that stopped before paying anything to ask a question (its
     * graveyard targets, a death replacement, the kind of counter a cost removes), with the answer the replay now
     * announces, and does what its {@link GameData.ResolutionCastFollowUp} names; the paused resolution then goes on.
     * A cast that stops again waits for the next answer. A cast that can't be made now isn't made: an offer's "if you
     * don't" follows, or else the card is put back as it was ({@link #undoUncastCard}). A cast that is made is followed
     * by the ability's "if you do" riders (CR 608.2c).
     */
    public void completeStoppedCast(GameData gameData, GameData.SpellCastReplay replay) {
        GameData.ResolutionCastFollowUp followUp = replay.castSource().resolution().followUp();
        UUID cardId = replay.castCardId();
        UUID playerId = replay.player().getId();
        ExiledCardEntry exiledEntry = gameData.findExiledCard(cardId);
        Card castCard = exiledEntry != null ? exiledEntry.card()
                : com.github.laxika.magicalvibes.service.OutsideGameCards.view(gameData, playerId).stream()
                        .filter(card -> card.getId().equals(cardId)).findFirst().orElse(null);
        boolean cast;
        try {
            cast = spellCastingService.castResolutionReplay(gameData, replay);
        } catch (IllegalStateException ex) {
            log.info("Game {} - {} could not cast a card from exile during a resolution",
                    gameData.id, replay.player().getUsername());
            if (followUp.ifNotCastEffect() != null) {
                notCast(gameData, followUp.ifNotCastEffect());
                return;
            }
            undoUncastCard(gameData, cardId, replay.castSource().resolution().copy());
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        if (!cast) {
            return;
        }
        if (castCard != null) {
            exileCastTargetSupport.resolveAfterSuccessfulCast(gameData, castCard, playerId,
                    followUp.sourcePermanentId(), followUp.afterSuccessfulCastEffect());
            lifeSupport.loseLifeAsStepOfParkedResolution(gameData, Map.of(playerId, followUp.lifeLossAfterCast()),
                    castCard.getName());
        }
        inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
    }

    /**
     * Puts back the card of a cast that couldn't be made: a card cast from outside the game stays there, its
     * permission spent; a copy ceases to exist (CR 707.10a); a card cast from exile stays exiled without the cost
     * change the offer gave it.
     */
    private void undoUncastCard(GameData gameData, UUID cardId, boolean copy) {
        if (gameData.mayPlayFromOutsideGame(cardId)) {
            gameData.spendPlayFromOutsideGame(cardId);
        } else if (copy) {
            ExiledCardEntry copyEntry = gameData.findExiledCard(cardId);
            gameData.removeFromExile(cardId);
            if (copyEntry != null) {
                gameLogService.append(gameData, GameLog.cardThen(copyEntry.card(),
                        " can't be cast and ceases to exist."));
            }
        } else {
            gameData.setExilePlayCostModifier(cardId, null);
        }
    }

    /** Whether {@code face}, a card or its other face's characteristics, is a nonland spell {@code filter} admits. */
    private boolean admits(GameData gameData, UUID sourceCardId, CardPredicate filter, Card face) {
        return face != null && !face.hasType(CardType.LAND)
                && predicateEvaluationService.matchesCardPredicate(face, filter, sourceCardId, gameData);
    }

    /** "If you don't": the effect put next in the paused resolution, which then goes on. */
    private void notCast(GameData gameData, CardEffect ifNotCast) {
        StackEntry pendingEntry = gameData.pendingEffectResolutionEntry;
        if (pendingEntry != null) {
            pendingEntry.insertEffectsToResolve(gameData.pendingEffectResolutionIndex, List.of(ifNotCast));
        }
        inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
    }
}
