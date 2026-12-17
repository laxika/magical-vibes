package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.SplitCardCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.EffectResolution;
import com.github.laxika.magicalvibes.model.ExilePlayCostModifier;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.ManaPaidFor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.SpellFace;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.MayCastExiledCardWithCostReductionEffect;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.cast.CastingCostService;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.service.cast.PotentialManaService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.cast.ManaSpendRules;
import com.github.laxika.magicalvibes.service.input.InputCompletionService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.spell.CastAnnouncer;
import com.github.laxika.magicalvibes.service.spell.CastSessionService;
import com.github.laxika.magicalvibes.service.spell.SpellCastingService;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

/**
 * Supports a may-cast-from-exile offer that pays the reduced mana cost. The cast session makes the cast
 * ({@link #castThroughSession}): the faces the offer admits are offered, its caster announcing face, modes, kicker, X
 * and targets as the cast asks for them, and the reduction is taken off its total cost (CR 601.2f). A card with a cost
 * the session doesn't ask stays on the legacy cast below. A split card is cast through
 * {@link SplitCardCastSupport}, so its half is chosen as it is cast and only that half's cost is paid. An adventurer
 * card may be cast as its Adventure and a modal double-faced card as its nonland back face, the face chosen as it is
 * cast (CR 716.3, 712.8b). An offer for a kind of spell ("an artifact spell") casts only a face that is one, each face
 * judged by its own characteristics (CR 601.3e, 712.8c, 716.3a).
 */
@Slf4j
@Component
public class ExileReducedCastSupport {

    @org.springframework.beans.factory.annotation.Autowired
    @org.springframework.context.annotation.Lazy
    private com.github.laxika.magicalvibes.service.effect.normalfx.FreeCastTargetSupport freeCastTargetSupport;

    private final GameLogService gameLogService;
    private final PlayerInputService playerInputService;
    private final InputCompletionService inputCompletionService;
    private final ExileCastTargetSupport exileCastTargetSupport;
    private final SpellCastingService spellCastingService;
    private final SplitCardCastSupport splitCardCastSupport;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final PotentialManaService potentialManaService;
    private final CastingCostService castingCostService;
    private final ExileFreeCastQueueSupport exileFreeCastQueueSupport;
    private final PredicateEvaluationService predicateEvaluationService;
    @Autowired
    @Lazy
    private ManaSpendRules manaSpendRules;
    @Autowired
    @Lazy
    private CastSessionService castSessionService;

    public ExileReducedCastSupport(GameLogService gameLogService,
                                   @Lazy PlayerInputService playerInputService,
                                   @Lazy InputCompletionService inputCompletionService,
                                   ExileCastTargetSupport exileCastTargetSupport,
                                   @Lazy SpellCastingService spellCastingService,
                                   @Lazy SplitCardCastSupport splitCardCastSupport,
                                   @Lazy InteractionHandlerRegistry interactionHandlerRegistry,
                                   @Lazy PotentialManaService potentialManaService,
                                   @Lazy CastingCostService castingCostService,
                                   @Lazy ExileFreeCastQueueSupport exileFreeCastQueueSupport,
                                   @Lazy PredicateEvaluationService predicateEvaluationService) {
        this.gameLogService = gameLogService;
        this.playerInputService = playerInputService;
        this.inputCompletionService = inputCompletionService;
        this.exileCastTargetSupport = exileCastTargetSupport;
        this.spellCastingService = spellCastingService;
        this.splitCardCastSupport = splitCardCastSupport;
        this.interactionHandlerRegistry = interactionHandlerRegistry;
        this.potentialManaService = potentialManaService;
        this.castingCostService = castingCostService;
        this.exileFreeCastQueueSupport = exileFreeCastQueueSupport;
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
        castFromExileWithCostReduction(gameData, player, exileCardId, genericCostReduction,
                putOnBottomOfOwnersLibraryInsteadOfGraveyard, null, null, spellFilter);
    }

    /**
     * Resumes a reduced-cost cast after the controller chose the value of X for the spell, as the face chosen before
     * X was asked ({@code castAsOtherFace}, {@code null} when no face was chosen) and with that cast's library-bottom
     * disposition.
     */
    public void resumeCastWithX(GameData gameData, Player player, UUID exileCardId,
                                int genericCostReduction, int chosenX, Boolean castAsOtherFace,
                                boolean putOnBottomOfOwnersLibraryInsteadOfGraveyard) {
        castFromExileWithCostReduction(gameData, player, exileCardId, genericCostReduction,
                putOnBottomOfOwnersLibraryInsteadOfGraveyard, chosenX, castAsOtherFace, null);
    }

    /** Casts the exiled card as the face its controller chose ({@link ChoiceContext.ExileReducedCastFaceChoice}). */
    public void completeFaceChoice(GameData gameData, Player player, String choice,
                                   ChoiceContext.ExileReducedCastFaceChoice context) {
        Boolean otherFace = context.faces().get(choice);
        if (otherFace == null) {
            throw new IllegalStateException("Invalid spell face choice");
        }
        gameData.interaction.clearAwaitingInput();
        castFromExileWithCostReduction(gameData, player, context.cardId(), context.genericCostReduction(),
                context.putOnBottomOfOwnersLibraryInsteadOfGraveyard(), null, otherFace, null);
    }

    /**
     * @param asOtherFace whether the card is cast as its other face, an adventurer card's Adventure or a modal
     *                    double-faced card's back face, or {@code null} when not chosen yet: each face is judged by its
     *                    own characteristics (CR 716.3a, 712.8c); with both castable the controller chooses (CR 716.3,
     *                    712.8b), with one that one is cast
     * @param spellFilter what the spell cast must be, or {@code null} for any spell: a face or split half it rejects
     *                    isn't cast. Once a face is chosen it was already admitted, so a resumed cast passes
     *                    {@code null}
     */
    private void castFromExileWithCostReduction(GameData gameData, Player player, UUID exileCardId,
                                                int genericCostReduction,
                                                boolean putOnBottomOfOwnersLibraryInsteadOfGraveyard,
                                                Integer chosenX, Boolean asOtherFace, CardPredicate spellFilter) {
        ExiledCardEntry exiledEntry = gameData.findExiledCard(exileCardId);
        if (exiledEntry == null) {
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        if (chosenX == null && asOtherFace == null && castThroughSession(gameData, player, exiledEntry.card(),
                genericCostReduction, putOnBottomOfOwnersLibraryInsteadOfGraveyard, spellFilter)) {
            return;
        }

        Card physicalCard = exiledEntry.card();
        UUID playerId = player.getId();
        Card otherFace = CastingPermissionService.otherFaceSpellCharacteristics(physicalCard);
        // A split card's halves are each judged alone (CR 709.3a): only those the filter admits are offered.
        List<Integer> admittedHalves = spellFilter != null && SplitCardCastSupport.isSplitCard(physicalCard)
                ? splitCardCastSupport.modesMatching(gameData, physicalCard, playerId,
                face -> admits(gameData, spellFilter, face))
                : null;
        boolean cardCastable = !physicalCard.hasType(CardType.LAND)
                && (admittedHalves != null ? !admittedHalves.isEmpty() : admits(gameData, spellFilter, physicalCard))
                && exileFreeCastQueueSupport.castableFromExile(gameData, playerId, physicalCard);
        boolean otherFaceCastable = otherFace != null
                && admits(gameData, spellFilter, otherFace)
                && exileFreeCastQueueSupport.castableFromExile(gameData, playerId, otherFace);
        if (asOtherFace == null) {
            if (cardCastable && otherFaceCastable) {
                Map<String, Boolean> faces = new LinkedHashMap<>();
                faces.put("Cast " + physicalCard.getName(), false);
                faces.put("Cast " + otherFace.getName(), true);
                interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(playerId, null, null,
                        new ChoiceContext.ExileReducedCastFaceChoice(exileCardId, genericCostReduction,
                                putOnBottomOfOwnersLibraryInsteadOfGraveyard, faces),
                        new ArrayList<>(faces.keySet()), "Choose which spell to cast."));
                return;
            }
            asOtherFace = !cardCastable && otherFaceCastable;
        }
        if (asOtherFace ? !otherFaceCastable : !cardCastable) {
            gameLogService.append(gameData, GameLog.cardThen(physicalCard,
                    " cannot be cast right now and stays exiled."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        // The face cast: its own characteristics decide its targets, X and costs (CR 716.3a, 712.8c).
        Card card = asOtherFace ? otherFace : physicalCard;
        installCostReduction(gameData, exileCardId, playerId, genericCostReduction);
        if (!asOtherFace && SplitCardCastSupport.isSplitCard(card)) {
            SplitCardCast.ExileCast exileCast = SplitCardCast.ExileCast.ofCard()
                    .puttingOnLibraryBottom(putOnBottomOfOwnersLibraryInsteadOfGraveyard);
            if (!splitCardCastSupport.beginFromExile(gameData, playerId, card, true, exileCast,
                    Integer.MAX_VALUE, null, null, 0, admittedHalves)) {
                gameLogService.append(gameData, GameLog.cardThen(card,
                        " has no half that can be cast and stays exiled."));
                inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            }
            return;
        }
        if (EffectResolution.needsTarget(card)) {
            List<UUID> candidates = exileCastTargetSupport.firstSlotCandidates(gameData, card, playerId);
            boolean legalTargets = card.getMaxTargets() > 1
                    ? exileCastTargetSupport.hasLegalTargetSet(gameData, card, playerId)
                    : !candidates.isEmpty();
            if (!legalTargets) {
                gameData.setExilePlayCostModifier(exileCardId, null);
                gameLogService.append(gameData, GameLog.cardThen(card,
                        " has no valid targets and stays exiled."));
                inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
                return;
            }

            List<CardEffect> spellEffects = new ArrayList<>(card.getCastingCostsAndSpellEffects());
            StackEntryType spellType = exileCastTargetSupport.mapCardTypeToSpellType(card);
            // An Adventure or a back face carries its card, which goes on the stack (CR 716.3b, 712.8c).
            freeCastTargetSupport.begin(gameData, playerId, new PermanentChoiceContext.ExileCastSpellTarget(
                    card, playerId, spellEffects, spellType, false, List.of(), genericCostReduction,
                    false, 0, putOnBottomOfOwnersLibraryInsteadOfGraveyard, true, null, null, 0,
                    asOtherFace ? physicalCard : null),
                    card, spellEffects, 0, false, candidates,
                    "Choose a target for " + card.getName() + ".");
            return;
        }

        if (chosenX == null && genericCostReduction > 0
                && gameData.manaCostOf(card) != null && gameData.manaCostOf(card).hasX()) {
            beginXValueChoice(gameData, player, exileCardId, card, genericCostReduction, asOtherFace,
                    putOnBottomOfOwnersLibraryInsteadOfGraveyard);
            return;
        }
        try {
            spellCastingService.playCardFromExileAsResolutionCast(gameData, player, exileCardId,
                    chosenX == null ? 0 : chosenX, null, List.of(), false,
                    putOnBottomOfOwnersLibraryInsteadOfGraveyard, asOtherFace && !physicalCard.isModalDoubleFaced(),
                    asOtherFace && physicalCard.isModalDoubleFaced(), GameData.ResolutionCastFollowUp.UNDO_IF_NOT_CAST);
        } catch (IllegalStateException ex) {
            gameData.setExilePlayCostModifier(exileCardId, null);
            log.info("Game {} - {} could not pay the {} for {}: {}", gameData.id,
                    player.getUsername(), genericCostReduction > 0 ? "reduced cost" : "normal cost",
                    card.getName(), ex.getMessage());
        }
        inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
    }

    /**
     * Casts the exiled {@code card} for its mana cost less {@code genericCostReduction} through the cast session
     * (CR 608.2g, 601.2f), as any nonland face {@code spellFilter} admits that may be cast from exile now; not cast, it
     * stays exiled without the reduction. Returns false, casting nothing, for a card the session doesn't cast
     * ({@link SpellCastingService#sessionCasts}).
     */
    private boolean castThroughSession(GameData gameData, Player player, Card card, int genericCostReduction,
                                       boolean putOnBottomOfOwnersLibraryInsteadOfGraveyard,
                                       CardPredicate spellFilter) {
        if (!SpellCastingService.sessionCasts(card)) {
            return false;
        }
        UUID playerId = player.getId();
        Set<SpellFace> faces = CastAnnouncer.facesWhere(card, face -> !face.hasType(CardType.LAND)
                && admits(gameData, spellFilter, face)
                && exileFreeCastQueueSupport.castableFromExile(gameData, playerId, face));
        if (faces.isEmpty()) {
            gameLogService.append(gameData, GameLog.cardThen(card, " cannot be cast right now and stays exiled."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return true;
        }
        installCostReduction(gameData, card.getId(), playerId, genericCostReduction);
        castSessionService.castDuringResolution(gameData, player, card.getId(),
                new CastSource.ResolutionCast(false, putOnBottomOfOwnersLibraryInsteadOfGraveyard,
                        GameData.ResolutionCastFollowUp.UNDO_IF_NOT_CAST, faces));
        return true;
    }

    private boolean admits(GameData gameData, CardPredicate spellFilter, Card face) {
        return spellFilter == null || predicateEvaluationService.matchesCardPredicate(face, spellFilter, null, gameData);
    }

    private void beginXValueChoice(GameData gameData, Player player, UUID exileCardId, Card card,
                                   int genericCostReduction, boolean asOtherFace,
                                   boolean putOnBottomOfOwnersLibraryInsteadOfGraveyard) {
        int tax = castingCostService.getCastCostModifier(gameData, player.getId(), card, 0, Zone.EXILE);
        com.github.laxika.magicalvibes.model.ManaPool potential =
                potentialManaService.buildManaWindowPool(gameData, player.getId());
        int maxX = gameData.manaCostOf(card).calculateMaxX(potential, ManaSpendRules.contextFor(manaSpendRules,
                gameData, player.getId(), potential, new ManaPaidFor.Spell(card)), tax);
        PendingMayAbility ability = new PendingMayAbility(card, player.getId(),
                List.<CardEffect>of(new MayCastExiledCardWithCostReductionEffect(genericCostReduction,
                        asOtherFace, putOnBottomOfOwnersLibraryInsteadOfGraveyard)),
                GameText.builder()
                        .text("Cast ")
                        .ref(FaceDownVisibility.ref(gameData, card))
                        .text(" for {" + genericCostReduction + "} less?")
                        .build(), exileCardId, (UUID) null);
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.XValueChoice(
                player.getId(), 0, Math.max(0, maxX), "Choose a value for X to cast " + card.getName() + ".",
                card.getName(), true, gameData.baseManaCostOf(card), ability));
    }

    private void installCostReduction(GameData gameData, UUID cardId, UUID playerId, int amount) {
        gameData.setExilePlayCostModifier(cardId, new ExilePlayCostModifier(playerId, null, -amount));
    }
}
