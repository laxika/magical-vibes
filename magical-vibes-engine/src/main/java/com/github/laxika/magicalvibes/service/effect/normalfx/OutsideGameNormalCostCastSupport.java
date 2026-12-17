package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.EffectResolution;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.ManaPaidFor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.SplitCardCast;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.OutsideGameCards;
import com.github.laxika.magicalvibes.service.cast.CastingCostService;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.service.cast.PotentialManaService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.service.input.InputCompletionService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.spell.CastAnnouncer;
import com.github.laxika.magicalvibes.service.spell.CastSessionService;
import com.github.laxika.magicalvibes.service.spell.SpellCastingService;
import com.github.laxika.magicalvibes.model.effect.PayFreeCastCostIncreaseEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.MayCastCardFromOutsideGameWithNormalCostEffect;
import com.github.laxika.magicalvibes.service.cast.ManaSpendRules;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Casts an instant or sorcery spell from its caster's sideboard for its mana cost while an effect resolves ("you may
 * cast an instant or sorcery spell from your sideboard", Your Wish Is My Command). The cast session makes it
 * ({@link #castThroughSession}): each face that is an instant or sorcery spell may be cast, judged by its own
 * characteristics (CR 709.3a, 712.8c, 716.3a), its caster announcing its modes, with the one more mode the
 * permission gives, kicker, X and targets as the cast asks for them. A card with a cost the session doesn't ask stays
 * on the legacy cast below: a split card through {@link SplitCardCastSupport}, X announced before its targets
 * (CR 601.2b).
 */
@Slf4j
@Component
public class OutsideGameNormalCostCastSupport {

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
    @org.springframework.beans.factory.annotation.Autowired
    @Lazy
    private com.github.laxika.magicalvibes.service.cast.CastingPermissionService castingPermissionService;
    @Autowired
    @Lazy
    private ManaSpendRules manaSpendRules;
    @Autowired
    @Lazy
    private CastSessionService castSessionService;

    public OutsideGameNormalCostCastSupport(GameLogService gameLogService,
                                            @Lazy PlayerInputService playerInputService,
                                            @Lazy InputCompletionService inputCompletionService,
                                            ExileCastTargetSupport exileCastTargetSupport,
                                            @Lazy SpellCastingService spellCastingService,
                                            @Lazy SplitCardCastSupport splitCardCastSupport,
                                            @Lazy InteractionHandlerRegistry interactionHandlerRegistry,
                                            @Lazy PotentialManaService potentialManaService,
                                            @Lazy CastingCostService castingCostService) {
        this.gameLogService = gameLogService;
        this.playerInputService = playerInputService;
        this.inputCompletionService = inputCompletionService;
        this.exileCastTargetSupport = exileCastTargetSupport;
        this.spellCastingService = spellCastingService;
        this.splitCardCastSupport = splitCardCastSupport;
        this.interactionHandlerRegistry = interactionHandlerRegistry;
        this.potentialManaService = potentialManaService;
        this.castingCostService = castingCostService;
    }

    public void castFromOutsideGameWithNormalCost(GameData gameData, Player player, UUID cardId) {
        castFromOutsideGameWithNormalCost(gameData, player, cardId, null);
    }

    /**
     * Casts {@code cardId}, in {@code player}'s sideboard, as an instant or sorcery spell for its mana cost through the
     * cast session (CR 608.2g): the permission lets a modal spell choose one more mode; not cast, the card stays in the
     * sideboard and the offers {@code otherOffers} names stay open (CR 601.2), withdrawn once it is cast. Returns false,
     * casting nothing, for a card the session doesn't cast ({@link SpellCastingService#sessionCasts}), which
     * {@link #castFromOutsideGameWithNormalCost} casts.
     */
    public boolean castThroughSession(GameData gameData, Player player, UUID cardId,
                                      java.util.function.Predicate<PendingMayAbility> otherOffers) {
        Card card = outsideGameCard(gameData, player.getId(), cardId);
        if (card == null || !SpellCastingService.sessionCasts(card)) {
            return false;
        }
        if (!castingPermissionService.mayBeginCastDuringResolution(gameData, player.getId(), card)) {
            gameLogService.append(gameData, GameLog.cardThen(card,
                    " can't be cast right now and stays outside the game."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return true;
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
        return true;
    }

    /** Resumes a cast after the controller announced the value of X for the spell. */
    public void resumeCastWithX(GameData gameData, Player player, UUID cardId, int chosenX) {
        castFromOutsideGameWithNormalCost(gameData, player, cardId, chosenX);
    }

    private void castFromOutsideGameWithNormalCost(GameData gameData, Player player, UUID cardId,
                                                   Integer chosenX) {
        Card physicalCard = outsideGameCard(gameData, player.getId(), cardId);
        if (physicalCard == null) {
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        Card card = instantOrSorceryFace(physicalCard);
        boolean asModalBackFace = card != physicalCard;
        // CR 608.2g, CR 601.3: a "can't cast" that applies stops the cast, and the card stays outside the game. This
        // cast casts no Adventure, so an adventurer card the session doesn't cast isn't cast as an instant or sorcery.
        if (!isInstantOrSorcery(card)
                || !castingPermissionService.mayBeginCastDuringResolution(gameData, player.getId(), card)) {
            gameLogService.append(gameData, GameLog.cardThen(card,
                    " can't be cast right now and stays outside the game."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        if (!asModalBackFace && SplitCardCastSupport.isSplitCard(card)) {
            List<Card> outsideGame = OutsideGameCards.view(gameData, player.getId());
            int index = outsideGame.indexOf(card);
            outsideGame.remove(index);
            if (!splitCardCastSupport.begin(gameData, new SplitCardCast(player.getId(), card, Zone.OUTSIDE_GAME,
                    index, player.getId(), false, Integer.MAX_VALUE, null, null)
                    .payingManaCost(false).from(new SplitCardCast.OutsideGameCast(false)))) {
                gameLogService.append(gameData, GameLog.cardThen(card,
                        " has no half that can be cast and stays outside the game."));
                inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            }
            return;
        }

        ChooseOneEffect modal = card.getSpellEffects().stream()
                .filter(ChooseOneEffect::isCastersModal)
                .map(ChooseOneEffect.class::cast)
                .findFirst()
                .orElse(null);
        if (!gameData.mayPlayFromOutsideGame(cardId)) {
            // The resolving effect lets this card be cast now, a modal one with one more mode.
            gameData.permitPlayFromOutsideGame(physicalCard.getName(), null, player.getId(), List.of(cardId), true,
                    modal != null);
        }
        if (modal != null) {
            int maximumChoices = Math.min(modal.options().size(), modal.choicesMax() + 1);
            if (modal.choicesRequired() > maximumChoices) {
                gameData.spendPlayFromOutsideGame(cardId);
                inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
                return;
            }
            Card runtimeCard = card.createRuntimeCopy();
            List<Integer> offeredModes = java.util.stream.IntStream.range(0, modal.options().size())
                    .boxed()
                    .toList();
            playerInputService.beginExileFreeCastModeChoice(
                    gameData, player.getId(), runtimeCard, modal,
                    exileCastTargetSupport.mapCardTypeToSpellType(card),
                    List.of(), offeredModes, maximumChoices, false, true);
            return;
        }
        if (chosenX == null && gameData.manaCostOf(card) != null && gameData.manaCostOf(card).hasX()) {
            beginXValueChoice(gameData, player, cardId, card);
            return;
        }
        int xValue = chosenX == null ? 0 : chosenX;
        if (EffectResolution.needsTarget(card)) {
            List<UUID> candidates = exileCastTargetSupport.firstSlotCandidates(gameData, card, player.getId());
            boolean legalTargets = card.getMaxTargets() > 1
                    ? exileCastTargetSupport.hasLegalTargetSet(gameData, card, player.getId())
                    : !candidates.isEmpty();
            if (!legalTargets) {
                gameData.spendPlayFromOutsideGame(cardId);
                gameLogService.append(gameData, GameLog.cardThen(card,
                        " has no valid targets and stays outside the game."));
                inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
                return;
            }

            List<com.github.laxika.magicalvibes.model.effect.CardEffect> spellEffects =
                    new ArrayList<>(card.getCastingCostsAndSpellEffects());
            StackEntryType spellType = exileCastTargetSupport.mapCardTypeToSpellType(card);
            freeCastTargetSupport.begin(gameData, player.getId(), new PermanentChoiceContext.ExileCastSpellTarget(
                    card, player.getId(), spellEffects, spellType, false, List.of(), 0,
                    true, 0, false, true, null, null, xValue, asModalBackFace ? physicalCard : null),
                    card, spellEffects, xValue, false, candidates,
                    "Choose a target for " + card.getName() + ".");
            return;
        }

        try {
            spellCastingService.playCardFromExileAsResolutionCast(gameData, player, cardId, xValue, null, List.of(),
                    false, false, false, asModalBackFace, GameData.ResolutionCastFollowUp.UNDO_IF_NOT_CAST);
        } catch (IllegalStateException ex) {
            gameData.spendPlayFromOutsideGame(cardId);
            log.info("Game {} - {} could not pay the normal cost for {} from outside the game",
                    gameData.id, player.getUsername(), card.getName());
        }
        inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
    }

    /** The card with {@code cardId} outside the game that {@code playerId} may cast from, or {@code null}. */
    private static Card outsideGameCard(GameData gameData, UUID playerId, UUID cardId) {
        return OutsideGameCards.view(gameData, playerId).stream()
                .filter(candidate -> candidate.getId().equals(cardId))
                .findFirst()
                .orElse(null);
    }

    /**
     * The face of {@code card} this cast casts: a modal double-faced card's back face when that face alone is an
     * instant or sorcery (CR 712.8c), else the card.
     */
    private static Card instantOrSorceryFace(Card card) {
        Card backFace = CastingPermissionService.modalBackFaceSpellCharacteristics(card);
        return backFace != null && !isInstantOrSorcery(card) && isInstantOrSorcery(backFace) ? backFace : card;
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

    private void beginXValueChoice(GameData gameData, Player player, UUID cardId, Card card) {
        int tax = castingCostService.getCastCostModifier(gameData, player.getId(), card, 0, Zone.OUTSIDE_GAME);
        com.github.laxika.magicalvibes.model.ManaPool potential =
                potentialManaService.buildManaWindowPool(gameData, player.getId());
        int maxX = gameData.manaCostOf(card).calculateMaxX(potential, ManaSpendRules.contextFor(manaSpendRules,
                gameData, player.getId(), potential, new ManaPaidFor.Spell(card)), tax);
        PendingMayAbility ability = new PendingMayAbility(card, player.getId(),
                List.<CardEffect>of(new MayCastCardFromOutsideGameWithNormalCostEffect(UUID.randomUUID())),
                GameText.builder()
                        .text("Cast ")
                        .ref(FaceDownVisibility.ref(gameData, card))
                        .text(" from outside the game?")
                        .build(), cardId, (UUID) null);
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.XValueChoice(
                player.getId(), 0, Math.max(0, maxX), "Choose a value for X to cast " + card.getName() + ".",
                card.getName(), true, gameData.baseManaCostOf(card), ability));
    }

    public void castPreparedModalCard(GameData gameData, Player player,
                                      ChoiceContext.ExileFreeCastModeChoice context,
                                      List<Integer> chosenModeIndices) {
        Card card = context.cardToCast().createRuntimeCopy();
        Card physicalCard = outsideGameCard(gameData, player.getId(), card.getId());
        boolean asModalBackFace = physicalCard != null && instantOrSorceryFace(physicalCard) != physicalCard;
        List<CardEffect> spellEffects = new ArrayList<>(card.getCastingCostsAndSpellEffects());
        ChooseOneEffect modal = context.effect();
        ChooseOneEffect expandedModal = new ChooseOneEffect(
                modal.options(), modal.optional(), modal.choicesRequired(), context.maximumChoices(),
                modal.allModesWhenOptionalCostPaid(), modal.modesMayRepeat(), null,
                modal.modeCosts(), modal.modeBudget(), modal.choicesEqualModalXValue());
        int modalIndex = spellEffects.indexOf(modal);
        if (modalIndex < 0) {
            modalIndex = 0;
        }
        spellEffects.set(modalIndex, expandedModal);
        int modeEncoding = modal.modesMayRepeat()
                ? expandedModal.encodeRepeatedSelection(chosenModeIndices.stream().mapToInt(Integer::intValue).toArray())
                : ChooseOneEffect.encodeModeSelection(modal.choicesRequired(), context.maximumChoices(),
                chosenModeIndices.stream().mapToInt(Integer::intValue).toArray());
        spellCastingService.prepareModalSpellCast(gameData, player.getId(), card, spellEffects, modeEncoding);

        boolean needsTarget = EffectResolution.needsSpellCastTarget(
                spellEffects, card.isAuraThatRequiresAttachment(), card.isEnchantPlayer())
                || EffectResolution.needsSpellTarget(spellEffects);
        if (needsTarget) {
            List<UUID> candidates = exileCastTargetSupport.firstSlotCandidates(
                    gameData, card, spellEffects, player.getId());
            boolean legalTargets = card.getMaxTargets() > 1
                    ? exileCastTargetSupport.hasLegalTargetSet(gameData, card, player.getId())
                    : !candidates.isEmpty();
            if (!legalTargets) {
                gameData.spendPlayFromOutsideGame(card.getId());
                inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
                return;
            }
            freeCastTargetSupport.begin(gameData, player.getId(), new PermanentChoiceContext.ExileCastSpellTarget(
                    card, player.getId(), spellEffects,
                    exileCastTargetSupport.mapCardTypeToSpellType(card), false, List.of(), 0,
                    true, 0, false, true, null, null, modeEncoding, asModalBackFace ? physicalCard : null),
                    card, spellEffects, modeEncoding, false, candidates,
                    "Choose a target for " + card.getName() + ".");
            return;
        }

        try {
            spellCastingService.playCardFromExileAsResolutionCast(gameData, player, card.getId(), modeEncoding,
                    null, List.of(), false, false, false, asModalBackFace,
                    GameData.ResolutionCastFollowUp.UNDO_IF_NOT_CAST);
        } catch (IllegalStateException ex) {
            gameData.spendPlayFromOutsideGame(card.getId());
        }
        inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
    }
}
