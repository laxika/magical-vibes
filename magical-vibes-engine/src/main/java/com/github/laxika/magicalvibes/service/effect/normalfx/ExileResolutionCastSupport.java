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
 * <p>An adventurer card may be cast as its Adventure, for the Adventure's mana cost and with its targets, each face
 * judged by its own characteristics (CR 716.3a): a land card with an Adventure is cast only as its Adventure, and with
 * both faces castable the caster chooses (CR 716.3).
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
     * Whether the offer reaches {@code card}: the card is a nonland card {@code filter} admits, or it has an Adventure
     * {@code filter} admits by the Adventure's characteristics (CR 716.3a), a land card's Adventure included.
     */
    public boolean offers(GameData gameData, UUID sourceCardId, CardPredicate filter, Card card) {
        return admits(gameData, sourceCardId, filter, card)
                || admits(gameData, sourceCardId, filter, CastingPermissionService.adventureSpellCharacteristics(card));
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
        Card adventure = CastingPermissionService.adventureSpellCharacteristics(physicalCard);
        boolean cardCastable = admits(gameData, sourceCardId, castEffect.filter(), physicalCard)
                && exileFreeCastQueueSupport.castableFromExile(gameData, player.getId(), physicalCard);
        boolean adventureCastable = admits(gameData, sourceCardId, castEffect.filter(), adventure)
                && exileFreeCastQueueSupport.castableFromExile(gameData, player.getId(), adventure);
        if (!cardCastable && !adventureCastable) {
            gameLogService.append(gameData, GameLog.cardThen(physicalCard, " cannot be cast right now."));
            notCast(gameData, ifNotCast);
            return;
        }
        if (cardCastable && adventureCastable) {
            Map<String, Boolean> faces = new LinkedHashMap<>();
            faces.put("Cast " + physicalCard.getName(), false);
            faces.put("Cast " + adventure.getName(), true);
            interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(player.getId(), null, null,
                    new ChoiceContext.PaidExileCastFaceChoice(physicalCard.getId(), ifNotCast, faces),
                    new ArrayList<>(faces.keySet()), "Choose which spell to cast."));
            return;
        }
        cast(gameData, player, physicalCard, adventureCastable, ifNotCast);
    }

    /** Casts the exiled card as the face its caster chose ({@link ChoiceContext.PaidExileCastFaceChoice}). */
    public void completeFaceChoice(GameData gameData, Player player, String choice,
                                   ChoiceContext.PaidExileCastFaceChoice context) {
        Boolean asAdventure = context.faces().get(choice);
        if (asAdventure == null) {
            throw new IllegalStateException("Invalid spell face choice");
        }
        gameData.interaction.clearAwaitingInput();
        ExiledCardEntry exiledEntry = gameData.findExiledCard(context.cardId());
        if (exiledEntry == null) {
            notCast(gameData, context.ifNotCastEffect());
            return;
        }
        cast(gameData, player, exiledEntry.card(), asAdventure, context.ifNotCastEffect());
    }

    /** Takes the next target of the spell being cast and, once every target is chosen, casts it. */
    public void completeTarget(GameData gameData, UUID targetId,
                               PermanentChoiceContext.PaidExileCastSpellTarget context) {
        Card card = context.cardToCast();
        Player player = new Player(context.controllerId(), gameData.playerIdToName.get(context.controllerId()));
        boolean asAdventure = context.adventurerCard() != null;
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
                        card, context.controllerId(), context.ifNotCastEffect(), chosen, context.adventurerCard()));
                playerInputService.beginPermanentChoice(gameData, context.controllerId(), nextCandidates,
                        "Choose a target for " + card.getName() + ".");
                return;
            }
            castWithTargets(gameData, player, card, null, chosen, asAdventure, context.ifNotCastEffect());
            return;
        }
        castWithTargets(gameData, player, card, targetId, List.of(), asAdventure, context.ifNotCastEffect());
    }

    /**
     * Casts the spell with every target chosen for a spell that takes more than one ({@link FreeCastTargetSupport}).
     */
    public void completeTargets(GameData gameData, List<UUID> targetIds,
                                PermanentChoiceContext.PaidExileCastSpellTarget context) {
        Player player = new Player(context.controllerId(), gameData.playerIdToName.get(context.controllerId()));
        castWithTargets(gameData, player, context.cardToCast(), null, targetIds, context.adventurerCard() != null,
                context.ifNotCastEffect());
    }

    /**
     * Casts {@code physicalCard}, as its Adventure when {@code asAdventure} is set: the face cast decides its targets
     * and costs (CR 716.3a), the physical card goes on the stack (CR 716.3b).
     */
    private void cast(GameData gameData, Player player, Card physicalCard, boolean asAdventure, CardEffect ifNotCast) {
        Card card = asAdventure ? CastingPermissionService.adventureSpellCharacteristics(physicalCard) : physicalCard;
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
                            card, player.getId(), ifNotCast, List.of(), asAdventure ? physicalCard : null),
                    card, card.getCastingCostsAndSpellEffects(), 0, false, firstCandidates,
                    "Choose a target for " + card.getName() + ".");
            return;
        }
        castWithTargets(gameData, player, card, null, List.of(), asAdventure, ifNotCast);
    }

    private void castWithTargets(GameData gameData, Player player, Card card, UUID targetId, List<UUID> targetIds,
                                 boolean asAdventure, CardEffect ifNotCast) {
        try {
            spellCastingService.playCardFromExileAsResolutionCast(gameData, player, card.getId(), 0, targetId,
                    targetIds, false, asAdventure);
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
        } catch (IllegalStateException ex) {
            log.info("Game {} - {} could not cast {} from exile during a resolution",
                    gameData.id, player.getUsername(), card.getName());
            notCast(gameData, ifNotCast);
        }
    }

    /** Whether {@code face}, a card or an Adventure's characteristics, is a nonland spell {@code filter} admits. */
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
