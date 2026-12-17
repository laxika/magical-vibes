package com.github.laxika.magicalvibes.service.input;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.AdventureCast;
import com.github.laxika.magicalvibes.model.EffectResolution;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.SpellFace;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.ManaPaidFor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.SplitCardCast;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;
import com.github.laxika.magicalvibes.model.effect.LookDestination;
import com.github.laxika.magicalvibes.model.effect.ReturnTargetCardsFromGraveyardToBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.MayCastForMiracleCostEffect;
import com.github.laxika.magicalvibes.model.effect.MayCastFromHandWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.effect.MayCastSpellWithSuspendCostFromHandEffect;
import com.github.laxika.magicalvibes.model.effect.MayCastFromSideboardWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.effect.PayFreeCastCostIncreaseEffect;
import com.github.laxika.magicalvibes.model.effect.PlayTargetCardFromGraveyardWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.service.cast.ManaSpendRules;
import com.github.laxika.magicalvibes.service.effect.normalfx.FreeCastCostIncreaseSupport;
import com.github.laxika.magicalvibes.model.effect.TargetPredicate;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.service.cast.ConvokePaymentSupport;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.ManaSpendContext;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.effect.normalfx.ExileFreeCastQueueSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.ExileFreeCastSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.CastOfferRounds;
import com.github.laxika.magicalvibes.service.effect.normalfx.SplitCardCastSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.ExileCastTargetSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.CopySupport;
import com.github.laxika.magicalvibes.service.spell.SpellCastFinalizer;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.exile.ExileService;
import com.github.laxika.magicalvibes.service.effect.normalfx.LifeSupport;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import com.github.laxika.magicalvibes.service.effect.normalfx.AlternativeCostPaymentSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.FreeCastCostAnnouncementSupport;
import com.github.laxika.magicalvibes.model.AlternativeCostPayment;
import com.github.laxika.magicalvibes.service.spell.SpellCastingService;
import com.github.laxika.magicalvibes.service.target.TargetLegalityService;
import com.github.laxika.magicalvibes.service.target.ValidTargetService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import com.github.laxika.magicalvibes.service.effect.cost.AdditionalSpellCostService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.ActionEvents;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Set;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Predicate;

@Slf4j
@Service
@RequiredArgsConstructor
public class MayCastHandlerService {
    private static final String COST_INCREASE_NOT_PAYABLE = " can't be cast: its cost increase can't be paid.";

    @org.springframework.beans.factory.annotation.Autowired @org.springframework.context.annotation.Lazy
    private com.github.laxika.magicalvibes.service.effect.normalfx.FreeCastCostIncreaseSupport freeCastCostIncreaseSupport;
    @org.springframework.beans.factory.annotation.Autowired @org.springframework.context.annotation.Lazy
    private com.github.laxika.magicalvibes.service.effect.AmountEvaluationService amountEvaluationService;
    @org.springframework.beans.factory.annotation.Autowired @org.springframework.context.annotation.Lazy
    private com.github.laxika.magicalvibes.service.effect.normalfx.ExileFreeCastQueueSupport exileFreeCastQueueSupport;
    @org.springframework.beans.factory.annotation.Autowired
    @org.springframework.context.annotation.Lazy
    private SplitCardCastSupport splitCardCastSupport;
    @org.springframework.beans.factory.annotation.Autowired
    @org.springframework.context.annotation.Lazy
    private com.github.laxika.magicalvibes.service.spell.CastSessionService castSessionService;
    @org.springframework.beans.factory.annotation.Autowired @org.springframework.context.annotation.Lazy
    private com.github.laxika.magicalvibes.service.battlefield.GraveyardTargetingService graveyardTargetingService;
    @org.springframework.beans.factory.annotation.Autowired @org.springframework.context.annotation.Lazy
    private FreeCastCostAnnouncementSupport freeCastCostAnnouncementSupport;
    @org.springframework.beans.factory.annotation.Autowired @org.springframework.context.annotation.Lazy
    private com.github.laxika.magicalvibes.service.effect.normalfx.FreeCastTargetSupport freeCastTargetSupport;
    @org.springframework.beans.factory.annotation.Autowired @org.springframework.context.annotation.Lazy
    private AlternativeCostPaymentSupport alternativeCostPaymentSupport;
    @org.springframework.beans.factory.annotation.Autowired @org.springframework.context.annotation.Lazy
    private com.github.laxika.magicalvibes.service.effect.normalfx.RippleFreeCastSupport rippleFreeCastSupport;

    /**
     * CR 601.2h and CR 616.1: before an accepted "you may cast it" of an untargeted spell pays any cost, asks the death
     * replacement questions of the Lich's Duel Mastery that its {@code lifeCost} life payment would sacrifice instead
     * ({@link AlternativeCostPaymentSupport#asksLifeCostFirst}). A spell that chooses targets asks once they are
     * chosen, as its payment follows them ({@link AlternativeCostPaymentSupport#pay}).
     *
     * @return {@code true} when the cast stopped to ask
     */
    private boolean askCastLifeCostFirst(GameData gameData, Player player, int lifeCost,
                                         GameData.DeathReplacementChoiceReplay replay) {
        return alternativeCostPaymentSupport.asksLifeCostFirst(gameData, player.getId(), lifeCost, replay);
    }
    private final AdditionalSpellCostService additionalSpellCostService;

    private final com.github.laxika.magicalvibes.service.effect.normalfx.DealDividedDamageSupport dealDividedDamageSupport;
    private final InputCompletionService inputCompletionService;
    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final GraveyardService graveyardService;
    private final GameLogService gameLogService;
    private final PlayerInputService playerInputService;
    private final PermanentRemovalService permanentRemovalService;
    private final SpellCastFinalizer spellCastFinalizer;
    @Autowired
    @Lazy
    private ManaSpendRules manaSpendRules;
    private final BattlefieldEntryService battlefieldEntryService;
    private final ExileService exileService;
    private final ExileFreeCastSupport exileFreeCastSupport;
    private final ExileCastTargetSupport exileCastTargetSupport;
    private final com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry interactionHandlerRegistry;
    private final com.github.laxika.magicalvibes.service.cast.PotentialManaService potentialManaService;
    private final SpellCastingService spellCastingService;
    private final com.github.laxika.magicalvibes.service.cast.CastingCostService castingCostService;
    private final com.github.laxika.magicalvibes.service.cast.CastingPermissionService castingPermissionService;
    private final TargetLegalityService targetLegalityService;
    private final CopySupport copySupport;
    private final ValidTargetService validTargetService;
    private final LifeSupport lifeSupport;
    private final com.github.laxika.magicalvibes.service.GameActionAvailabilityService gameActionAvailabilityService;

    /**
     * "The player plays that card if able": declining is not allowed while the chosen card can be
     * played with the mana of lands the controlled player controls.
     */
    public void requireWordOfCommandPlayIfAble(GameData gameData, PendingMayAbility ability) {
        Card card = ability.sourceCard();
        UUID playerId = ability.controllerId();
        List<Card> hand = gameData.playerHands.get(playerId);
        if (hand == null || indexOfCard(hand, card.getId()) < 0 || card.isCastOnlyFromGraveyard()) {
            return;
        }
        if (gameActionAvailabilityService.isCardPlayable(gameData, playerId, card,
                potentialManaService.buildLandOnlyVirtualManaPool(gameData, playerId), 0)) {
            throw new IllegalStateException(card.getName() + " must be played if able");
        }
    }

    /** Resolves Word of Command's accepted card choice using the targeted player's normal cast/play rules. */
    public void handleWordOfCommandPlay(GameData gameData, Player player, boolean accepted,
                                         PendingMayAbility ability) {
        Card card = ability.sourceCard();
        UUID playerId = ability.controllerId();
        List<Card> hand = gameData.playerHands.get(playerId);
        int cardIndex = hand == null ? -1 : indexOfCard(hand, card.getId());

        if (!accepted || cardIndex < 0 || card.isCastOnlyFromGraveyard()) {
            if (cardIndex < 0) {
                gameLogService.append(gameData, GameLog.cardThen(card, " is no longer in hand."));
            } else if (card.isCastOnlyFromGraveyard()) {
                gameLogService.append(gameData, GameLog.cardThen(card, " can't be played from hand."));
            } else {
                gameLogService.append(gameData, GameLog.textCardText(
                        player.getUsername() + " declines to play ", card, "."));
            }
            gameData.wordOfCommandCastingCard = false;
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        makeWordOfCommandPlayerActive(gameData, playerId);
        try {
            if (card.hasType(CardType.LAND)) {
                spellCastingService.playCard(gameData, new Player(playerId, gameData.playerIdToName.get(playerId)),
                        CastRequest.forCard(cardIndex).damageAssignments(Map.of()).build());
                gameData.wordOfCommandCastingCard = false;
                if (!gameData.interaction.isAwaitingInput()) {
                    inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
                }
                return;
            }
            if (resolutionCastProhibited(gameData, playerId, card)) {
                gameLogService.append(gameData, GameLog.cardThen(card, " can't be cast right now and stays in hand."));
                gameData.wordOfCommandCastingCard = false;
                inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
                return;
            }
            if (SplitCardCastSupport.isSplitCard(card)) {
                if (!splitCardCastSupport.begin(gameData, new SplitCardCast(playerId, card, Zone.HAND, cardIndex,
                        playerId, false, Integer.MAX_VALUE, null, null)
                        .payingManaCost(false).from(new SplitCardCast.WordOfCommandCast()))) {
                    gameLogService.append(gameData, GameLog.cardThen(card,
                            " has no half that can be cast and stays in hand."));
                    inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
                }
                return;
            }

            List<CardEffect> spellEffects = permanentSpell(card)
                    ? List.of() : new ArrayList<>(card.getCastingCostsAndSpellEffects());
            if (EffectResolution.needsTarget(card) || EffectResolution.needsSpellTarget(card)) {
                List<UUID> validTargets = buildValidSpellTargets(
                        gameData, card, spellEffects, playerId, 0, false);
                if (validTargets.isEmpty()) {
                    gameLogService.append(gameData, GameLog.cardThen(card, " has no legal targets and stays in hand."));
                    gameData.wordOfCommandCastingCard = false;
                    inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
                    return;
                }
                gameData.interaction.setPermanentChoiceContext(
                        new PermanentChoiceContext.HandCastSpellTarget(
                                card, playerId, spellEffects, mapCardTypeToSpellType(card)));
                playerInputService.beginPermanentChoice(gameData, playerId, validTargets,
                        "Choose a target for " + card.getName() + ".");
                gameLogService.append(gameData, GameLog.textCardText(
                        player.getUsername() + " plays ", card, " from hand — choosing targets."));
                return;
            }

            spellCastingService.playCard(gameData, new Player(playerId, gameData.playerIdToName.get(playerId)),
                    CastRequest.forCard(cardIndex).damageAssignments(Map.of()).build());
        } catch (IllegalArgumentException | IllegalStateException failure) {
            log.info("Game {} - Word of Command could not play {}: {}", gameData.id,
                    card.getName(), failure.getMessage());
            gameData.wordOfCommandCastingCard = false;
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
        }
    }

    private static int indexOfCard(List<Card> hand, UUID cardId) {
        for (int i = 0; i < hand.size(); i++) {
            if (hand.get(i).getId().equals(cardId)) return i;
        }
        return -1;
    }

    /**
     * Whether {@code playerId} can't cast {@code card} during this resolution: something prohibits it (CR 608.2g: the
     * cast follows the casting steps, which a "can't" stops, CR 601.3), or it can't choose the graveyard cards it must
     * target (CR 601.2c).
     */
    private boolean resolutionCastProhibited(GameData gameData, UUID playerId, Card card) {
        return !castingPermissionService.mayBeginCastDuringResolution(gameData, playerId, card)
                || !spellCastingService.hasRequiredGraveyardTargets(gameData, playerId, card,
                card.getCastingCostsAndSpellEffects(), 0, null);
    }

    private static boolean permanentSpell(Card card) {
        return card.hasType(CardType.CREATURE) || card.hasType(CardType.ARTIFACT)
                || card.hasType(CardType.ENCHANTMENT) || card.hasType(CardType.PLANESWALKER)
                || card.hasType(CardType.BATTLE);
    }

    /**
     * Whether the spell's graveyard return is "up to" (minimum zero targets), so it can be cast with
     * zero targets even when no card in a graveyard can be chosen.
     */
    private static boolean choosesUpToZeroGraveyardTargets(Card card) {
        return card.getSpellEffects().stream()
                .anyMatch(effect -> effect instanceof ReturnTargetCardsFromGraveyardToBattlefieldEffect returnEffect
                        && returnEffect.minTargets() == 0 && !returnEffect.xScaled());
    }

    private void makeWordOfCommandPlayerActive(GameData gameData, UUID playerId) {
        gameData.priorityPassedBy.clear();
        if (!playerId.equals(gameData.activePlayerId)) {
            gameData.priorityPassedBy.add(gameData.activePlayerId);
        }
    }

    /**
     * Takes the next answer to the mode choice of the library's top card being played without paying its mana cost
     * ({@code LibraryFreeCastModeChoice}): a mode adds it and, while more may be chosen, the next is asked
     * (CR 601.2b, 700.2); finishing, the last mode, or no further legal mode casts it with the modes chosen. It then
     * announces the mana its modes cost when its pool can't pay it, its kicker and the way it pays an "[A] or [B]"
     * cost, each answer completing the mode choice again ({@link PayFreeCastCostIncreaseEffect.AfterModes}); what they
     * cost is paid after its targets. Its cost increases are paid now, judged for those modes (CR 601.2b, 601.2f,
     * 601.2g): a selection that needs a target defers a payment the pool can't make to its target choice, the card
     * staying on top until then; any other asks before the spell is put onto the stack, whose payment completes the
     * mode choice again. Modes whose targets are gone, or a cost increase that can't be paid, leave the card unplayed
     * (CR 601.2c, 601.2h).
     */
    public void completeLibraryFreeCastModeChoice(GameData gameData, Player player, String choice,
                                                  ChoiceContext.LibraryFreeCastModeChoice context) {
        List<Integer> chosenModes = nextModes(choice, context.modes(), context.chosenModes(), context.mayStop());
        PayFreeCastCostIncreaseEffect.LibraryTopCast top = context.cast();
        UUID libraryOwnerId = player.getId();
        List<Card> deck = gameData.playerDecks.get(libraryOwnerId);
        if (deck.isEmpty() || !deck.getFirst().getId().equals(context.cardId())) {
            gameData.interaction.clearAwaitingInput();
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        Card physicalCard = deck.getFirst();
        ExileFreeCastQueueSupport.ModeCount count = freeCastModeCount(gameData, player.getId(), physicalCard,
                casterModal(physicalCard));
        if (chosenModes.size() > context.chosenModes().size() && chosenModes.size() < context.maximumChoices()) {
            List<Integer> offered = legalNextModes(gameData, player.getId(), physicalCard, count, chosenModes);
            if (!offered.isEmpty()) {
                gameData.interaction.clearAwaitingInput();
                interactionHandlerRegistry.begin(gameData, modeQuestion(player.getId(), physicalCard, count,
                        chosenModes, offered, new ChoiceContext.LibraryFreeCastModeChoice(context.cardId(),
                                modeLabels(count, offered), top, chosenModes, count.maximumChoices(),
                                mayStopAt(count, chosenModes.size()))));
                return;
            }
        }
        gameData.interaction.clearAwaitingInput();
        // The mana its modes cost, its kicker and the way it pays an "[A] or [B]" additional cost are announced after
        // its modes and before its targets (CR 601.2b); each answer completes the mode choice again.
        if (exileFreeCastQueueSupport.offersModeMana(gameData, context, physicalCard, player.getId(), chosenModes,
                choice)
                || freeCastCostAnnouncementSupport.asksBeforeTargets(gameData, player.getId(), physicalCard,
                context.cardId(), Zone.LIBRARY, new PayFreeCastCostIncreaseEffect.AfterModes(top, context, choice))) {
            return;
        }
        ExileFreeCastQueueSupport.PreparedModalCast prepared;
        try {
            prepared = exileFreeCastQueueSupport.prepareModalCast(gameData, physicalCard, player.getId(),
                    count.modeChoice(), chosenModes, false, count.maximumChoices());
        } catch (IllegalStateException | IllegalArgumentException illegalModes) {
            FreeCastCostAnnouncementSupport.forgetAnnouncement(gameData, context.cardId());
            leaveLibraryTopUnplayed(gameData, player, physicalCard, top, " can't be cast with the chosen modes.");
            return;
        }
        Card card = prepared.card();
        List<CardEffect> chosenEffects = new ArrayList<>(freeCastCostAnnouncementSupport.announcedEffects(gameData,
                player.getId(), physicalCard, context.cardId(), pricedCostsPaid(gameData, physicalCard, chosenModes)));
        chosenEffects.addAll(prepared.effects());
        int mode = modeEncoding(casterModal(physicalCard), chosenModes);
        List<CardEffect> spellEffects = permanentSpell(card) ? List.of() : chosenEffects;
        String playerName = player.getUsername();
        StackEntryType spellType = mapCardTypeToSpellType(card);

        // The mode's effects replace the modal in chosenEffects, not on the card (prepareModalSpellCast).
        if (EffectResolution.needsSpellCastTarget(chosenEffects, card.isAuraThatRequiresAttachment(),
                card.isEnchantPlayer())) {
            boolean kicked = gameData.freeCastKickedIds.contains(card.getId());
            List<UUID> validTargets = freeCastTargetSupport.castableTargets(gameData, card, spellEffects,
                    player.getId(), 0, kicked,
                    buildValidSpellTargets(gameData, card, spellEffects, player.getId(), mode, false));
            if (validTargets.isEmpty()) {
                FreeCastCostAnnouncementSupport.forgetAnnouncement(gameData, card.getId());
                leaveLibraryTopUnplayed(gameData, player, card, top, " has no valid targets.");
                return;
            }
            FreeCastCostIncreaseSupport.Payment payment = freeCastCostIncreaseSupport.payOrDefer(gameData,
                    player.getId(), card, card.getId(), Zone.LIBRARY, top);
            if (payment == FreeCastCostIncreaseSupport.Payment.UNPAYABLE) {
                leaveLibraryTopUnplayed(gameData, player, card, top, COST_INCREASE_NOT_PAYABLE);
                return;
            }
            if (payment == FreeCastCostIncreaseSupport.Payment.PAID) {
                deck.removeFirst();
            }
            freeCastTargetSupport.begin(gameData, player.getId(),
                    new PermanentChoiceContext.LibraryCastSpellTarget(card, player.getId(), spellEffects, spellType),
                    card, spellEffects, 0, kicked, validTargets, "Choose a target for " + card.getName() + ".");
            gameLogService.append(gameData, GameLog.textCardText(playerName + " casts ", card,
                    " without paying its mana cost — choosing target."));
            log.info("Game {} - {} casts {} from library, choosing target", gameData.id, playerName, card.getName());
            return;
        }

        FreeCastCostIncreaseSupport.Payment payment = freeCastCostIncreaseSupport.payOrAsk(gameData, player.getId(),
                card, card.getId(), Zone.LIBRARY, new PayFreeCastCostIncreaseEffect.AfterModes(top, context, choice));
        if (payment == FreeCastCostIncreaseSupport.Payment.ASKED) {
            return;
        }
        if (payment == FreeCastCostIncreaseSupport.Payment.UNPAYABLE) {
            leaveLibraryTopUnplayed(gameData, player, card, top, COST_INCREASE_NOT_PAYABLE);
            return;
        }
        deck.removeFirst();
        StackEntry freeCast = new StackEntry(spellType, card, player.getId(), card.getName(),
                spellEffects, 0, (UUID) null, null);
        freeCast.setSourceZone(Zone.LIBRARY);
        freeCast.setOwnerIdOverride(libraryOwnerId);
        // Its additional costs are paid now (CR 601.2h), one after another.
        if (exileFreeCastQueueSupport.beginSacrificeCostIfNeeded(gameData, freeCast)) {
            return;
        }
        gameData.stack.add(freeCast);
        spellCastFinalizer.becomesCast(gameData, SpellCastFinalizer.BecomesCast.of(freeCast, Zone.LIBRARY)
                .logged(GameLog.textCardText(playerName + " casts ", card, " without paying its mana cost.")));
        inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
    }

    /**
     * Answers the payment of the mana the modes chosen for the library's top card cost, offered after its modes
     * ({@link ExileFreeCastQueueSupport#offersModeMana}): paid, the mode choice is completed again; otherwise the card
     * isn't played.
     */
    public void completeLibraryTopModeManaOffer(GameData gameData, Player player, PendingMayAbility ability,
                                                ChoiceContext.LibraryFreeCastModeChoice choice, String chosenLabel,
                                                boolean accepted) {
        if (exileFreeCastQueueSupport.payModeMana(gameData, player, ability, accepted)) {
            completeLibraryFreeCastModeChoice(gameData, player, chosenLabel, choice);
            return;
        }
        FreeCastCostAnnouncementSupport.forgetAnnouncement(gameData, choice.cardId());
        leaveLibraryTopUnplayed(gameData, player, ability.sourceCard(), choice.cast(),
                " isn't cast: the mana for its modes wasn't paid.");
    }

    /**
     * The library's top card that can't be cast isn't played: it goes where the effect puts a card that isn't played.
     *
     * @param reason why, as the log puts it after the card's name
     */
    private void leaveLibraryTopUnplayed(GameData gameData, Player player, Card card,
                                         PayFreeCastCostIncreaseEffect.LibraryTopCast top, String reason) {
        gameLogService.append(gameData, GameLog.cardThen(card, reason));
        handlePlayFromLibraryOrExileChoice(gameData, player, false, top.ability(), top.notPlayedDestination(),
                top.publiclyRevealed());
    }

    /**
     * {@code card}'s additional costs a free cast of the modes {@code chosenModes} pays after its targets: the mana
     * its chosen spree or tiered modes ask for unless their payment was already offered and made
     * ({@link ExileFreeCastQueueSupport#pricedModeCosts}), never escalate (these flows choose no extra mode for it), and
     * an optional cost that chooses every mode only when its payment was announced.
     */
    private static List<CardEffect> pricedCostsPaid(GameData gameData, Card card, List<Integer> chosenModes) {
        List<CardEffect> costs = ExileFreeCastQueueSupport.pricedModeCosts(card.getCastingCosts().stream()
                        .filter(cost -> !(cost instanceof com.github.laxika.magicalvibes.model.effect.EscalateCost))
                        .toList(),
                gameData.freeCastModeManaPaidIds.contains(card.getId()) ? List.of() : chosenModes);
        if (!FreeCastCostAnnouncementSupport.optionalAllModesCostPaid(gameData, card, card.getId())) {
            costs.remove(FreeCastCostAnnouncementSupport.optionalAllModesCost(card));
        }
        return costs;
    }

    /**
     * {@code card}'s additional costs that don't depend on the modes chosen: every one but escalate, spree and tiered
     * costs, which are priced by mode.
     */
    private static List<CardEffect> modeIndependentCosts(Card card) {
        return card.getCastingCosts().stream()
                .filter(cost -> !(cost instanceof com.github.laxika.magicalvibes.model.effect.EscalateCost)
                        && !(cost instanceof com.github.laxika.magicalvibes.model.effect.SpreeAdditionalManaCost)
                        && !(cost instanceof com.github.laxika.magicalvibes.model.effect.TieredManaCost))
                .map(CardEffect.class::cast).toList();
    }

    /** {@code card}'s modal whose modes its caster chooses, or null. */
    private static ChooseOneEffect casterModal(Card card) {
        return card.getSpellEffects().stream()
                .filter(ChooseOneEffect::isCastersModal).map(ChooseOneEffect.class::cast)
                .findFirst().orElse(null);
    }

    /**
     * {@code card}'s additional costs a free cast pays after its targets whatever its modes ({@link #modeIndependentCosts}),
     * with an optional cost that chooses every mode only when its payment was announced.
     */
    private static List<CardEffect> modeIndependentCostsPaid(GameData gameData, Card card) {
        List<CardEffect> costs = new ArrayList<>(modeIndependentCosts(card));
        if (!FreeCastCostAnnouncementSupport.optionalAllModesCostPaid(gameData, card, card.getId())) {
            costs.remove(FreeCastCostAnnouncementSupport.optionalAllModesCost(card));
        }
        return costs;
    }

    /**
     * The answer to {@code CastCardEffect.play}'s offer of a land in a library: an accepted land, still in that library
     * and still playable (CR 305.2a, 305.3), is played as the player's land play. The resolution then goes on.
     */
    public void handlePlayLandFromLibraryChoice(GameData gameData, Player player, boolean accepted,
                                                PendingMayAbility ability) {
        Card land = ability.sourceCard();
        List<Card> deck = gameData.playerDecks.values().stream()
                .filter(library -> library.stream().anyMatch(card -> card.getId().equals(land.getId())))
                .findFirst().orElse(null);
        if (!accepted) {
            gameLogService.append(gameData, GameLog.textCardText(player.getUsername() + " declines to play ", land,
                    "."));
        } else if (deck == null) {
            gameLogService.append(gameData, GameLog.cardThen(land, " is no longer in the library."));
        } else if (!castingPermissionService.canPlayLandDuringResolution(gameData, player.getId(), land)
                || gameQueryService.isCardBlockedFromEnteringFromZone(gameData, land, Zone.LIBRARY)) {
            gameLogService.append(gameData, GameLog.cardThen(land, " can't be played now."));
        } else {
            playLandFromLibrary(gameData, player, land, deck);
        }
        inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
    }

    /** Plays {@code land} from {@code deck} as {@code player}'s land play, counted toward this turn's (CR 305.2a). */
    private void playLandFromLibrary(GameData gameData, Player player, Card land, List<Card> deck) {
        deck.removeIf(card -> card.getId().equals(land.getId()));
        Permanent permanent = new Permanent(land);
        battlefieldEntryService.putPermanentOntoBattlefield(gameData, player.getId(), permanent);
        boolean landEntered = !gameData.interaction.isAwaitingInput()
                || gameData.playerBattlefields.getOrDefault(player.getId(), List.of()).contains(permanent);

        gameLogService.append(gameData,
                GameLog.playerPlays(player.getUsername(), land, " without paying its mana cost."));
        log.info("Game {} - {} plays {} (land) from library", gameData.id, player.getUsername(), land.getName());

        battlefieldEntryService.processLandETBEffects(gameData, player.getId(), land);
        if (landEntered) {
            ActionEvents.landPlayed(gameData, player.getId(), land, Zone.LIBRARY);
        }
    }

    public boolean cannotPlayFromLibrary(GameData gameData, UUID playerId, Card card) {
        return card.isCastOnlyFromGraveyard()
                || !card.hasType(CardType.LAND)
                && (!gameQueryService.canCastSpellFromZone(gameData, card, Zone.LIBRARY, playerId)
                || resolutionCastProhibited(gameData, playerId, card)
                || !additionalSpellCostService.satisfiableWithoutManaCost(gameData, playerId, card));
    }

    public void handleLookAtTopCardMayPlayLandOrCastFreeChoice(GameData gameData, Player player,
                                                                boolean accepted,
                                                                PendingMayAbility ability) {
        handlePlayFromLibraryOrExileChoice(gameData, player, accepted, ability,
                LookDestination.HAND, false);
    }

    private void handlePlayFromLibraryOrExileChoice(GameData gameData, Player player, boolean accepted,
                                                     PendingMayAbility ability,
                                                     LookDestination notPlayedDestination,
                                                     boolean publiclyRevealed) {
        Card cardToPlay = ability.sourceCard();
        String playerName = player.getUsername();
        UUID libraryOwnerId = player.getId();
        List<Card> deck = gameData.playerDecks.get(libraryOwnerId);

        if (!accepted) {
            declinePlayFromLibrary(gameData, player, ability, notPlayedDestination, publiclyRevealed, true);
            return;
        }

        // Verify the card is still on top of the library
        if (deck.isEmpty() || !deck.getFirst().getId().equals(cardToPlay.getId())) {
            gameLogService.append(gameData, GameLog.cardThen(cardToPlay, " is no longer on top of the library."));
            log.info("Game {} - {} no longer on top of library for play-from-library", gameData.id, cardToPlay.getName());
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        if (cannotPlayFromLibrary(gameData, player.getId(), cardToPlay)) {
            gameLogService.append(gameData, GameLog.cardThen(cardToPlay,
                    " cannot be cast from the library."));
            handlePlayFromLibraryOrExileChoice(gameData, player, false, ability,
                    notPlayedDestination, publiclyRevealed);
            return;
        }

        if (cardToPlay.hasType(CardType.LAND)) {
            playLandFromLibrary(gameData, player, cardToPlay, deck);
        } else if (castLibraryTopThroughSession(gameData, player, cardToPlay, notPlayedDestination)) {
            return;
        } else if (SplitCardCastSupport.isSplitCard(cardToPlay)) {
            deck.removeFirst();
            if (splitCardCastSupport.begin(gameData, new SplitCardCast(player.getId(), cardToPlay,
                    Zone.LIBRARY, 0, libraryOwnerId, false, Integer.MAX_VALUE, null, null))) {
                return;
            }
            gameLogService.append(gameData, GameLog.cardThen(cardToPlay, " has no half that can be cast."));
            handlePlayFromLibraryOrExileChoice(gameData, player, false, ability,
                    notPlayedDestination, publiclyRevealed);
            return;
        } else {
            // CR 601.2b: a modal spell's mode is chosen as it is cast, before its cost increases are paid
            // (completeLibraryFreeCastModeChoice); the card stays on top until then.
            ChooseOneEffect modal = casterModal(cardToPlay);
            if (modal != null) {
                PayFreeCastCostIncreaseEffect.LibraryTopCast top = new PayFreeCastCostIncreaseEffect.LibraryTopCast(
                        ability, notPlayedDestination, publiclyRevealed);
                // A kicker its number of modes depends on and an optional cost that chooses every mode are announced
                // before its modes (CR 601.2b); each answer plays it again.
                if (freeCastCostAnnouncementSupport.asksKickerBeforeModes(gameData, player.getId(), cardToPlay,
                        cardToPlay.getId(), Zone.LIBRARY, top)
                        || freeCastCostAnnouncementSupport.asksOptionalCostBeforeModes(gameData, player.getId(),
                        cardToPlay, cardToPlay.getId(), Zone.LIBRARY, top)) {
                    return;
                }
                ExileFreeCastQueueSupport.ModeCount count = freeCastModeCount(gameData, player.getId(), cardToPlay,
                        modal);
                List<Integer> offered = legalNextModes(gameData, player.getId(), cardToPlay, count, List.of());
                if (offered.isEmpty()) {
                    FreeCastCostAnnouncementSupport.forgetAnnouncement(gameData, cardToPlay.getId());
                    leaveLibraryTopUnplayed(gameData, player, cardToPlay, top,
                            " has no mode that can be chosen, so it can't be cast.");
                    return;
                }
                if (!freeCastCostIncreaseSupport.payableWithManaAbilities(gameData, player.getId(), cardToPlay,
                        Zone.LIBRARY)) {
                    leaveLibraryTopUnplayed(gameData, player, cardToPlay, top, COST_INCREASE_NOT_PAYABLE);
                    return;
                }
                if (!exileFreeCastQueueSupport.preparedEffectsPayable(gameData, player.getId(), cardToPlay,
                        modeIndependentCosts(cardToPlay))) {
                    leaveLibraryTopUnplayed(gameData, player, cardToPlay, top,
                            " can't be cast: its additional cost can't be paid.");
                    return;
                }
                interactionHandlerRegistry.begin(gameData, modeQuestion(player.getId(), cardToPlay, count, List.of(),
                        offered, new ChoiceContext.LibraryFreeCastModeChoice(cardToPlay.getId(),
                                modeLabels(count, offered), top, List.of(), count.maximumChoices(),
                                mayStopAt(count, 0))));
                return;
            }
            // Its kicker and the way it pays an "[A] or [B]" additional cost are announced before its targets
            // (CR 601.2b), while it stays on top; each answer plays it again.
            if (!targetedWithoutLegalTarget(gameData, player, cardToPlay)
                    && freeCastCostAnnouncementSupport.asksBeforeTargets(gameData, player.getId(), cardToPlay,
                    cardToPlay.getId(), Zone.LIBRARY, new PayFreeCastCostIncreaseEffect.LibraryTopCast(ability,
                            notPlayedDestination, publiclyRevealed))) {
                return;
            }
            if (!payLibraryTopCostIncreases(gameData, player, cardToPlay, ability, notPlayedDestination,
                    publiclyRevealed)) {
                return;
            }

            // Cast the spell without paying its mana cost; one whose payment waits for its target stays on top
            // until it is paid.
            if (!gameData.freeCastCostIncreasesAfterTargets.containsKey(cardToPlay.getId())) {
                deck.removeFirst();
            }

            StackEntryType spellType = switch (cardToPlay.getType()) {
                case CREATURE -> StackEntryType.CREATURE_SPELL;
                case ENCHANTMENT -> StackEntryType.ENCHANTMENT_SPELL;
                case ARTIFACT -> StackEntryType.ARTIFACT_SPELL;
                case PLANESWALKER -> StackEntryType.PLANESWALKER_SPELL;
                case BATTLE -> StackEntryType.BATTLE_SPELL;
                case SORCERY -> StackEntryType.SORCERY_SPELL;
                case INSTANT -> StackEntryType.INSTANT_SPELL;
                default -> throw new IllegalStateException("Unsupported card type: " + cardToPlay.getType());
            };

            // For permanent spells (creature/artifact/enchantment/planeswalker), effects are empty;
            // ETB effects are processed when the permanent enters the battlefield.
            // For instant/sorcery, use the SPELL slot effects.
            boolean isPermanentSpell = cardToPlay.hasType(CardType.CREATURE)
                    || cardToPlay.hasType(CardType.ARTIFACT)
                    || cardToPlay.hasType(CardType.ENCHANTMENT)
                    || cardToPlay.hasType(CardType.PLANESWALKER);
            List<CardEffect> spellEffects = freeCastCostAnnouncementSupport.announcedEffects(gameData,
                    player.getId(), cardToPlay, cardToPlay.getId(), isPermanentSpell
                            ? new ArrayList<CardEffect>(cardToPlay.getCastingCosts())
                            : cardToPlay.getCastingCostsAndSpellEffects());

            if (EffectResolution.needsTarget(cardToPlay) || EffectResolution.needsSpellTarget(cardToPlay)) {
                // Targeted spell — it chooses every target it takes before it is put on the stack (CR 601.2c)
                boolean kicked = gameData.freeCastKickedIds.contains(cardToPlay.getId());
                List<UUID> validTargets = freeCastTargetSupport.castableTargets(gameData, cardToPlay, spellEffects,
                        player.getId(), 0, kicked,
                        buildValidSpellTargets(gameData, cardToPlay, spellEffects, player.getId()));

                if (validTargets.isEmpty()) {
                    FreeCastCostAnnouncementSupport.forgetAnnouncement(gameData, cardToPlay.getId());
                    switch (notPlayedDestination) {
                        case HAND -> {
                            gameData.addCardToHand(libraryOwnerId, cardToPlay);
                            logCardPutIntoHand(gameData, cardToPlay, playerName, publiclyRevealed);
                        }
                        case EXILE -> {
                            // No valid targets — exile the card instead
                            exileService.exileCard(gameData, libraryOwnerId, cardToPlay);
                            gameLogService.append(gameData, GameLog.cardThen(cardToPlay, " has no valid targets and is exiled."));
                            log.info("Game {} - {} play-from-library has no valid targets, exiled", gameData.id, cardToPlay.getName());
                        }
                        case BOTTOM_OF_LIBRARY -> {
                            // No valid targets — the card goes to the bottom of the library
                            deck.add(cardToPlay);
                            gameLogService.append(gameData, GameLog.cardThen(cardToPlay, " has no valid targets and is put on the bottom of the library."));
                            log.info("Game {} - {} play-from-library has no valid targets, bottomed", gameData.id, cardToPlay.getName());
                        }
                        default -> {
                            // No valid targets — return the card to the top of the library
                            deck.addFirst(cardToPlay);
                            gameLogService.append(gameData, GameLog.cardThen(cardToPlay, " has no valid targets and stays on top of the library."));
                            log.info("Game {} - {} play-from-library has no valid targets, stays on top", gameData.id, cardToPlay.getName());
                        }
                    }
                } else {
                    freeCastTargetSupport.begin(gameData, player.getId(),
                            new PermanentChoiceContext.LibraryCastSpellTarget(cardToPlay, player.getId(), spellEffects,
                                    spellType),
                            cardToPlay, spellEffects, 0, kicked, validTargets,
                            "Choose a target for " + cardToPlay.getName() + ".");

                    
                    gameLogService.append(gameData, GameLog.textCardText(playerName + " casts " , cardToPlay, " without paying its mana cost — choosing target."));
                    log.info("Game {} - {} casts {} from library, choosing target", gameData.id, playerName, cardToPlay.getName());
                    return; // Wait for target choice
                }
            } else {
                // Non-targeted spell — put directly on stack
                StackEntry freeCast = new StackEntry(
                        spellType, cardToPlay, player.getId(), cardToPlay.getName(),
                        spellEffects, 0, (UUID) null, null
                );
                freeCast.setSourceZone(Zone.LIBRARY);
                freeCast.setOwnerIdOverride(libraryOwnerId);
                if (exileFreeCastQueueSupport.beginSacrificeCostIfNeeded(gameData, freeCast)) {
                    return;
                }
                gameData.stack.add(freeCast);
                spellCastFinalizer.becomesCast(gameData, SpellCastFinalizer.BecomesCast.of(freeCast, Zone.LIBRARY)
                        .logged(GameLog.textCardText(playerName + " casts ", cardToPlay,
                                " without paying its mana cost.")));
            }
        }

        inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
    }

    /**
     * Pays the cost increases (CR 601.2f) of the library's top card being played without paying its mana cost, from
     * the pool or after a question during which mana abilities may be activated (CR 601.2g). A targeted spell with no
     * legal target pays nothing: the flow then puts it where a card that isn't played goes. A targeted spell's are
     * paid after its target is chosen (CR 601.2c): when the pool can't pay them the target choice asks, and the card
     * stays on top of the library until then. Returns {@code false} when the flow stops here: paused on the
     * question, or ended as a card that isn't played.
     */
    private boolean payLibraryTopCostIncreases(GameData gameData, Player player, Card card, PendingMayAbility ability,
                                               LookDestination notPlayedDestination, boolean publiclyRevealed) {
        boolean targeted = EffectResolution.needsTarget(card) || EffectResolution.needsSpellTarget(card);
        if (targeted && buildValidSpellTargets(gameData, card, permanentSpell(card) ? List.of()
                : new ArrayList<>(card.getCastingCostsAndSpellEffects()), player.getId()).isEmpty()) {
            return true;
        }
        PayFreeCastCostIncreaseEffect.LibraryTopCast topCast =
                new PayFreeCastCostIncreaseEffect.LibraryTopCast(ability, notPlayedDestination, publiclyRevealed);
        FreeCastCostIncreaseSupport.Payment payment = targeted
                ? freeCastCostIncreaseSupport.payOrDefer(gameData, player.getId(), card, card.getId(), Zone.LIBRARY,
                topCast)
                : freeCastCostIncreaseSupport.payOrAsk(gameData, player.getId(), card, card.getId(), Zone.LIBRARY,
                topCast);
        if (payment == FreeCastCostIncreaseSupport.Payment.PAID
                || payment == FreeCastCostIncreaseSupport.Payment.DEFERRED) {
            return true;
        }
        if (payment == FreeCastCostIncreaseSupport.Payment.UNPAYABLE) {
            FreeCastCostAnnouncementSupport.forgetAnnouncement(gameData, card.getId());
            gameLogService.append(gameData, GameLog.cardThen(card, COST_INCREASE_NOT_PAYABLE));
            handlePlayFromLibraryOrExileChoice(gameData, player, false, ability, notPlayedDestination,
                    publiclyRevealed);
        }
        return false;
    }

    /**
     * Goes on with the library-top play {@link #handlePlayFromLibraryOrExileChoice} paused to announce its kicker or
     * the way it pays an "[A] or [B]" additional cost (CR 601.2b).
     */
    public void resumeLibraryTopCastAfterAnnouncement(GameData gameData, Player player,
                                                      PayFreeCastCostIncreaseEffect.LibraryTopCast cast) {
        handlePlayFromLibraryOrExileChoice(gameData, player, true, cast.ability(), cast.notPlayedDestination(),
                cast.publiclyRevealed());
    }

    /**
     * Answers the cost-increase payment question {@link #payLibraryTopCostIncreases} paused on: paid, the card is
     * played again, paying from the pool; otherwise it isn't played and goes where the effect puts such a card. A
     * card staying on top is logged as declined unless {@code uncastReported}: its not being cast is logged already.
     */
    public void resumeLibraryTopCastAfterCostIncreaseDecision(GameData gameData, Player player,
                                                              PayFreeCastCostIncreaseEffect.LibraryTopCast cast,
                                                              boolean paid, boolean uncastReported) {
        if (!paid) {
            declinePlayFromLibrary(gameData, player, cast.ability(), cast.notPlayedDestination(),
                    cast.publiclyRevealed(), !uncastReported);
            return;
        }
        handlePlayFromLibraryOrExileChoice(gameData, player, true, cast.ability(), cast.notPlayedDestination(),
                cast.publiclyRevealed());
    }

    /**
     * Casts {@code card}, on top of {@code player}'s library, that a "you may cast it without paying its mana cost"
     * offer was accepted for, through the cast session (CR 608.2g, 118.9): as the card; not cast, it goes where
     * {@code notPlayedDestination} puts it (Ziatora's Envoy: into its owner's hand). Returns false, casting nothing,
     * for a destination the session doesn't move a card to, a card with a cost the session doesn't ask
     * ({@link SpellCastingService#sessionAsksEveryCastCostOfEveryFace}) or a modal double-faced card whose face is a
     * mode of its spell, which the legacy cast makes; the offer has refused a card whose additional costs can't be
     * paid ({@link #cannotPlayFromLibrary}).
     */
    private boolean castLibraryTopThroughSession(GameData gameData, Player player, Card card,
                                                 LookDestination notPlayedDestination) {
        PayFreeCastCostIncreaseEffect.IfNotCast ifNotCast = switch (notPlayedDestination) {
            case HAND -> PayFreeCastCostIncreaseEffect.IfNotCast.HAND;
            case BOTTOM_OF_LIBRARY -> PayFreeCastCostIncreaseEffect.IfNotCast.LIBRARY_BOTTOM;
            case TOP_OF_LIBRARY -> PayFreeCastCostIncreaseEffect.IfNotCast.LIBRARY_TOP;
            default -> null;
        };
        if (ifNotCast == null || !SpellCastingService.sessionAsksEveryCastCostOfEveryFace(card)
                || card.isModalDoubleFaced()
                && card.getSpellEffects().stream().anyMatch(ChooseOneEffect::isCastersModal)) {
            return false;
        }
        castSessionService.castFromLibrary(gameData, player, player.getId(), card.getId(),
                new CastSource.ResolutionCast(false, false,
                        GameData.ResolutionCastFollowUp.notCastTo(ifNotCast, player.getId(), null),
                        asTheCard(card)).forGeneric(0));
        return true;
    }

    /**
     * Casts a revealed card that is currently held outside every zone (Talent of the Telepath)
     * without paying its mana cost. A targeted spell pauses for target selection; a spell with no
     * legal target can't be cast (CR 601.2c) and joins the rest of the revealed cards in
     * {@code ownerId}'s graveyard, since the held cards have already left the library.
     */
    public void castRevealedCardWithoutPaying(GameData gameData, Player player, Card card, UUID ownerId) {
        castRevealedCardWithoutPaying(gameData, player, card, ownerId, null, false);
    }

    /**
     * Whether {@code card} can legally be cast without paying its mana cost right now: nothing prohibits the cast
     * (CR 601.3), its required creature sacrifice (an additional cost, not waived by a free cast) and its cost
     * increases (CR 601.2f, with the mana abilities its caster may activate) must be payable, and a targeted
     * non-split spell needs at least one legal target (CR 601.2c). Split cards are left to their own
     * half-selection flow and are reported as castable when the player may cast spells.
     */
    public boolean hasLegalFreeCastTarget(GameData gameData, Player player, Card card) {
        if (resolutionCastProhibited(gameData, player.getId(), card)) {
            return false;
        }
        if (SplitCardCastSupport.isSplitCard(card)) {
            return true;
        }
        if (!freeCastCostIncreaseSupport.payableWithManaAbilities(gameData, player.getId(), card, Zone.LIBRARY)) {
            return false;
        }
        boolean permanentSpell = card.hasType(CardType.CREATURE)
                || card.hasType(CardType.ARTIFACT)
                || card.hasType(CardType.ENCHANTMENT)
                || card.hasType(CardType.PLANESWALKER);
        List<CardEffect> spellEffects = permanentSpell
                ? List.of()
                : new ArrayList<>(card.getCastingCostsAndSpellEffects());
        if (!canPayFreeCastCreatureSacrifice(gameData, player, spellEffects)) {
            return false;
        }
        if (!EffectResolution.needsTarget(card) && !EffectResolution.needsSpellTarget(card)) {
            return true;
        }
        return !buildValidSpellTargets(gameData, card, spellEffects, player.getId()).isEmpty();
    }

    private boolean canPayFreeCastCreatureSacrifice(GameData gameData, Player player, List<CardEffect> spellEffects) {
        if (spellEffects.stream().noneMatch(effect -> effect instanceof SacrificePermanentCost sacrifice
                && sacrifice.sacrificesChosenCreature())) {
            return true;
        }
        return gameData.playerBattlefields.getOrDefault(player.getId(), List.of()).stream()
                .anyMatch(permanent -> gameQueryService.isCreature(gameData, permanent)
                        && !gameQueryService.cantBeSacrificed(gameData, permanent));
    }

    public void castRevealedCardWithoutPaying(GameData gameData, Player player, Card card, UUID ownerId,
                                              List<Card> cardsToBottom, boolean deferCompletion) {
        if (deferCompletion && castRevealedThroughSession(gameData, player, card, ownerId, cardsToBottom)) {
            return;
        }
        String playerName = player.getUsername();
        if (SplitCardCastSupport.isSplitCard(card)) {
            SplitCardCast splitCast = new SplitCardCast(player.getId(), card, Zone.LIBRARY, 0, ownerId, false,
                    Integer.MAX_VALUE, null, null).from(new SplitCardCast.RevealedCast(cardsToBottom));
            if (!splitCardCastSupport.begin(gameData, splitCast)) {
                gameLogService.append(gameData, GameLog.cardThen(card, " has no half that can be cast."));
                if (!deferCompletion && !gameData.interaction.isAwaitingInput()) {
                    inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
                }
            }
            return;
        }
        StackEntryType spellType = switch (card.getType()) {
            case CREATURE -> StackEntryType.CREATURE_SPELL;
            case ARTIFACT -> StackEntryType.ARTIFACT_SPELL;
            case ENCHANTMENT -> StackEntryType.ENCHANTMENT_SPELL;
            case PLANESWALKER -> StackEntryType.PLANESWALKER_SPELL;
            case BATTLE -> StackEntryType.BATTLE_SPELL;
            case SORCERY -> StackEntryType.SORCERY_SPELL;
            case INSTANT -> StackEntryType.INSTANT_SPELL;
            default -> throw new IllegalStateException("Unsupported card type: " + card.getType());
        };
        boolean permanentSpell = card.hasType(CardType.CREATURE)
                || card.hasType(CardType.ARTIFACT)
                || card.hasType(CardType.ENCHANTMENT)
                || card.hasType(CardType.PLANESWALKER);
        List<CardEffect> spellEffects = permanentSpell
                ? List.of()
                : new ArrayList<>(card.getCastingCostsAndSpellEffects());

        boolean targeted = EffectResolution.needsTarget(card) || EffectResolution.needsSpellTarget(card);
        // A spell that can't choose the graveyard cards it must target can't be cast (CR 601.2c).
        boolean graveyardTargetsAvailable = spellCastingService.hasRequiredGraveyardTargets(gameData, player.getId(),
                card, spellEffects, 0, null);
        boolean castable = graveyardTargetsAvailable
                && (!targeted || !buildValidSpellTargets(gameData, card, spellEffects, player.getId()).isEmpty());
        // Its kicker and the way it pays an "[A] or [B]" additional cost are announced before its targets
        // (CR 601.2b); each answer casts it again.
        if (castable) {
            if (freeCastCostAnnouncementSupport.asksBeforeTargets(gameData, player.getId(), card, card.getId(),
                    Zone.LIBRARY, new PayFreeCastCostIncreaseEffect.RevealedCast(ownerId, cardsToBottom,
                            deferCompletion))) {
                return;
            }
            spellEffects = freeCastCostAnnouncementSupport.announcedEffects(gameData, player.getId(), card,
                    card.getId(), spellEffects);
        }
        if (castable) {
            // Its total cost is its cost increases (CR 601.2f), paid once nothing else can stop the cast, from the
            // pool or after a question during which mana abilities may be activated (CR 601.2g); a targeted spell's
            // are paid after its targets are chosen (CR 601.2c), which the target choice asks for.
            PayFreeCastCostIncreaseEffect.RevealedCast revealedCast =
                    new PayFreeCastCostIncreaseEffect.RevealedCast(ownerId, cardsToBottom, deferCompletion);
            FreeCastCostIncreaseSupport.Payment payment = targeted
                    ? freeCastCostIncreaseSupport.payOrDefer(gameData, player.getId(), card, card.getId(),
                    Zone.LIBRARY, revealedCast)
                    : freeCastCostIncreaseSupport.payOrAsk(gameData, player.getId(), card, card.getId(),
                    Zone.LIBRARY, revealedCast);
            if (payment == FreeCastCostIncreaseSupport.Payment.ASKED) {
                return;
            }
            if (payment == FreeCastCostIncreaseSupport.Payment.UNPAYABLE) {
                abandonRevealedCast(gameData, card, ownerId, cardsToBottom, deferCompletion);
                return;
            }
        }

        if (targeted || !graveyardTargetsAvailable) {
            boolean kicked = gameData.freeCastKickedIds.contains(card.getId());
            List<UUID> validTargets = !castable ? List.of() : freeCastTargetSupport.castableTargets(gameData, card,
                    spellEffects, player.getId(), 0, kicked,
                    buildValidSpellTargets(gameData, card, spellEffects, player.getId()));
            if (validTargets.isEmpty()) {
                FreeCastCostAnnouncementSupport.forgetAnnouncement(gameData, card.getId());
                if (cardsToBottom == null) {
                    graveyardService.addCardToGraveyard(gameData, ownerId, card, Zone.LIBRARY);
                    gameLogService.append(gameData, GameLog.cardThen(card,
                            " has no legal targets, so it can't be cast. It is put into the graveyard."));
                } else {
                    List<Card> uncastCards = new ArrayList<>(cardsToBottom);
                    uncastCards.add(card);
                    beginBottomReorder(gameData, ownerId, uncastCards);
                }
                log.info("Game {} - {} revealed free cast has no legal targets", gameData.id, card.getName());
            } else {
                freeCastTargetSupport.begin(gameData, player.getId(),
                        new PermanentChoiceContext.LibraryCastSpellTarget(
                                card, player.getId(), spellEffects, spellType, cardsToBottom, null,
                                ownerId.equals(player.getId()) ? null : ownerId),
                        card, spellEffects, 0, kicked, validTargets, "Choose a target for " + card.getName() + ".");
                gameLogService.append(gameData, GameLog.textCardText(playerName + " casts ", card,
                        " without paying its mana cost — choosing target."));
                return;
            }
        } else {
            StackEntry revealedEntry = new StackEntry(
                    spellType, card, player.getId(), card.getName(), spellEffects, 0, (UUID) null, null);
            if (!ownerId.equals(player.getId())) {
                revealedEntry.setOwnerIdOverride(ownerId);
            }
            if (exileFreeCastQueueSupport.beginSacrificeCostIfNeeded(gameData, revealedEntry, ownerId,
                    cardsToBottom)) {
                return;
            }
            gameData.stack.add(revealedEntry);
            // The revealed cards are held outside every zone, but they were revealed from the library and are cast
            // from there.
            spellCastFinalizer.becomesCast(gameData, SpellCastFinalizer.BecomesCast.of(revealedEntry, Zone.LIBRARY)
                    .logged(GameLog.textCardText(playerName + " casts ", card, " without paying its mana cost.")));
            if (cardsToBottom != null) {
                beginBottomReorder(gameData, ownerId, cardsToBottom);
            }
        }

        if (!deferCompletion && !gameData.interaction.isAwaitingInput()) {
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
        }
    }

    /**
     * Casts {@code card}, revealed from {@code ownerId}'s library and held outside every zone, without paying its mana
     * cost through the cast session's revealed-card source (CR 608.2g, 118.9), made inline as its caller goes on by
     * itself. The revealed cards not cast go to the bottom of that library in an order its owner chooses
     * ({@code cardsToBottom}, the rest of a ripple reveal, or a ripple offer still to answer, CR 702.60a), else into the
     * graveyard (scrycast). Returns false, casting nothing, for a card with a cost the session doesn't ask
     * ({@link SpellCastingService#sessionAsksEveryCastCostOfEveryFace}) or a modal double-faced card whose face is a
     * mode of its spell, which the legacy cast makes.
     */
    private boolean castRevealedThroughSession(GameData gameData, Player player, Card card, UUID ownerId,
                                               List<Card> cardsToBottom) {
        if (!SpellCastingService.sessionAsksEveryCastCostOfEveryFace(card)
                || card.isModalDoubleFaced()
                && card.getSpellEffects().stream().anyMatch(ChooseOneEffect::isCastersModal)) {
            return false;
        }
        boolean toBottom = cardsToBottom != null || rippleFreeCastSupport.hasPendingOffers(gameData);
        List<Card> held = new ArrayList<>(cardsToBottom == null ? List.of() : cardsToBottom);
        held.add(card);
        castSessionService.castRevealed(gameData, player, ownerId, card,
                new CastSource.ResolutionCast(false, false,
                        GameData.ResolutionCastFollowUp.notCastTo(toBottom
                                        ? PayFreeCastCostIncreaseEffect.IfNotCast.LIBRARY_BOTTOM
                                        : PayFreeCastCostIncreaseEffect.IfNotCast.GRAVEYARD, ownerId, null)
                                .withHeldCards(held),
                        asTheCard(card)).forGeneric(0), true);
        return true;
    }

    /**
     * Answers the cost-increase payment question of a revealed cast {@link #castRevealedCardWithoutPaying} paused on:
     * paid, the card is cast again, paying from the pool; otherwise it isn't cast and goes where the revealed cards
     * not cast go.
     */
    public void resumeRevealedCastAfterCostIncreaseDecision(GameData gameData, Player player, Card card,
                                                            PayFreeCastCostIncreaseEffect.RevealedCast cast,
                                                            boolean paid) {
        if (paid) {
            castRevealedCardWithoutPaying(gameData, player, card, cast.ownerId(), cast.cardsToBottom(), false);
            return;
        }
        abandonRevealedCast(gameData, card, cast.ownerId(), cast.cardsToBottom(), false);
    }

    /**
     * Goes on with the revealed cast {@link #castRevealedCardWithoutPaying} paused to announce its kicker or the way
     * it pays an "[A] or [B]" additional cost (CR 601.2b); the paused caller has ended its input.
     */
    public void resumeRevealedCastAfterAnnouncement(GameData gameData, Player player, Card card,
                                                    PayFreeCastCostIncreaseEffect.RevealedCast cast) {
        castRevealedCardWithoutPaying(gameData, player, card, cast.ownerId(), cast.cardsToBottom(), false);
    }

    private void abandonRevealedCast(GameData gameData, Card card, UUID ownerId, List<Card> cardsToBottom,
                                     boolean deferCompletion) {
        FreeCastCostAnnouncementSupport.forgetAnnouncement(gameData, card.getId());
        if (cardsToBottom == null) {
            graveyardService.addCardToGraveyard(gameData, ownerId, card, Zone.LIBRARY);
            gameLogService.append(gameData, GameLog.cardThen(card,
                    " can't be cast: its cost increase isn't paid. It is put into the graveyard."));
        } else {
            gameLogService.append(gameData, GameLog.cardThen(card, " can't be cast: its cost increase isn't paid."));
            List<Card> uncastCards = new ArrayList<>(cardsToBottom);
            uncastCards.add(card);
            beginBottomReorder(gameData, ownerId, uncastCards);
        }
        if (!deferCompletion && !gameData.interaction.isAwaitingInput()) {
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
        }
    }

    private void beginBottomReorder(GameData gameData, UUID ownerId, List<Card> cards) {
        if (cards.isEmpty()) return;
        if (cards.size() == 1) {
            gameData.playerDecks.get(ownerId).add(cards.getFirst());
            return;
        }
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.LibraryReorder(
                ownerId,
                new ArrayList<>(cards),
                true,
                ownerId,
                "Put these cards on the bottom of your library in any order (first chosen will be closest to the top)."));
    }

    /**
     * Builds a list of valid target UUIDs for a targeted spell, including permanents, players, and
     * spells on the stack as appropriate based on the spell's effects and target filter.
     */
    List<UUID> buildValidSpellTargets(GameData gameData, Card card, List<CardEffect> spellEffects) {
        return buildValidSpellTargets(gameData, card, spellEffects, card.getOwnerId());
    }

    List<UUID> buildValidSpellTargets(GameData gameData, Card card, List<CardEffect> spellEffects,
                                      UUID controllerId) {
        return buildValidSpellTargets(gameData, card, spellEffects, controllerId, 0, false);
    }

    /**
     * As {@link #buildValidSpellTargets(GameData, Card, List, UUID)}; for a single-choice modal card {@code xValue}
     * is the chosen mode's index, so the targets are judged by that mode's target filter, not the first mode's.
     */
    List<UUID> buildValidSpellTargets(GameData gameData, Card card, List<CardEffect> spellEffects,
                                      UUID controllerId, int xValue, boolean castForMadnessCost) {
        List<UUID> validTargets = new ArrayList<>();
        List<UUID> legalPermanentTargets = validTargetService.computeValidTargetsForSpell(
                gameData, card, controllerId, List.of(), xValue, null).validPermanentIds();
        boolean canTargetPermanent = spellEffects.stream().anyMatch(e -> e.targetSpec().admits(TargetPredicate.Kind.PERMANENT))
                || card.getTargetFilter() instanceof PermanentPredicateTargetFilter;
        if (canTargetPermanent) {
            // An effect-declared restriction ("any target", ...) is already applied to legalPermanentTargets.
            var declaredPermanentRestriction = EffectResolution.declaredPermanentRestriction(spellEffects);
            for (UUID pid : gameData.orderedPlayerIds) {
                List<Permanent> battlefield = gameData.playerBattlefields.get(pid);
                if (battlefield == null) continue;
                for (Permanent p : battlefield) {
                    if (!legalPermanentTargets.contains(p.getId())) continue;
                    if (card.getTargetFilter() instanceof PermanentPredicateTargetFilter filter) {
                        FilterContext filterContext = FilterContext.of(gameData)
                                .withSourceCardId(card.getId())
                                .withSourceControllerId(controllerId)
                                .withXValue(xValue)
                                .withMadness(castForMadnessCost);
                        if (predicateEvaluationService.matchesPermanentPredicate(p, filter.predicate(), filterContext)) {
                            validTargets.add(p.getId());
                        }
                    } else if (gameQueryService.isCreature(gameData, p)
                            || declaredPermanentRestriction.isPresent()
                            || gameQueryService.isPlaneswalker(gameData, p)
                            && spellEffects.stream().anyMatch(e -> e instanceof com.github.laxika.magicalvibes.model.effect.DealDividedDamageEffect divided
                            && (divided.canTargetPlayers() || divided.canTargetPlaneswalkers()))) {
                        validTargets.add(p.getId());
                    }
                }
            }
        }
        boolean canTargetPlayer = spellEffects.stream().anyMatch(e -> e.targetSpec().admits(TargetPredicate.Kind.PLAYER))
                || card.isEnchantPlayer()
                || card.getTargetFilter() instanceof com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
        if (canTargetPlayer) {
            validTargets.addAll(validTargetService.computeValidTargetsForSpell(
                    gameData, card, controllerId, List.of(), xValue, null).validPlayerIds());
        }
        boolean canTargetSpell = spellEffects.stream().anyMatch(e -> e.targetSpec().admits(TargetPredicate.Kind.SPELL));
        if (canTargetSpell) {
            for (StackEntry stackEntry : gameData.stack) {
                UUID targetId = stackEntry.getTargetableId();
                if (targetLegalityService.checkSpellTargetOnStack(
                        gameData, targetId, card.getTargetFilter(), controllerId, null).isEmpty()) {
                    validTargets.add(targetId);
                }
            }
        }
        boolean canTargetGraveyard = spellEffects.stream()
                .anyMatch(e -> e.targetSpec().admits(TargetPredicate.Kind.GRAVEYARD_CARD));
        if (canTargetGraveyard) {
            validTargets.addAll(validTargetService.computeValidTargetsForSpell(
                    gameData, card, controllerId, List.of(), xValue, null).validGraveyardCardIds());
        }
        return validTargets;
    }

    private static StackEntryType mapCardTypeToSpellType(Card card) {
        return switch (card.getType()) {
            case CREATURE -> StackEntryType.CREATURE_SPELL;
            case ENCHANTMENT -> StackEntryType.ENCHANTMENT_SPELL;
            case ARTIFACT -> StackEntryType.ARTIFACT_SPELL;
            case PLANESWALKER -> StackEntryType.PLANESWALKER_SPELL;
            case BATTLE -> StackEntryType.BATTLE_SPELL;
            case SORCERY -> StackEntryType.SORCERY_SPELL;
            case INSTANT -> StackEntryType.INSTANT_SPELL;
            default -> throw new IllegalStateException("Unsupported card type: " + card.getType());
        };
    }

    private void bottomTopCardOfLibrary(GameData gameData, List<Card> deck, Card card, String playerName) {
        if (deck != null && !deck.isEmpty() && deck.getFirst().getId().equals(card.getId())) {
            deck.removeFirst();
            deck.add(card);
        }
        gameLogService.append(gameData, GameLog.textCardText(playerName + " puts ", card, " on the bottom of their library."));
        log.info("Game {} - {} puts {} on the bottom of their library", gameData.id, playerName, card.getName());
    }

    private void putTopCardIntoHand(GameData gameData, UUID playerId, List<Card> deck,
                                    Card card, String playerName, boolean publiclyRevealed) {
        if (deck != null && !deck.isEmpty() && deck.getFirst().getId().equals(card.getId())) {
            deck.removeFirst();
            gameData.addCardToHand(playerId, card);
        }
        logCardPutIntoHand(gameData, card, playerName, publiclyRevealed);
        log.info("Game {} - {} puts {} into hand", gameData.id, playerName, card.getName());
    }

    private void logCardPutIntoHand(GameData gameData, Card card, String playerName,
                                    boolean publiclyRevealed) {
        if (publiclyRevealed) {
            gameLogService.append(gameData, GameLog.cardThen(card,
                    " is put into " + playerName + "'s hand."));
        } else {
            gameLogService.append(gameData,
                    GameLog.text(playerName + " puts the top card of their library into their hand."));
        }
    }

    /**
     * The top card an offer let {@code player} play isn't played: it goes where {@code notPlayedDestination} puts it,
     * or stays on top, which {@code logDecline} logs as declined.
     */
    private void declinePlayFromLibrary(GameData gameData, Player player, PendingMayAbility ability,
                                        LookDestination notPlayedDestination, boolean publiclyRevealed,
                                        boolean logDecline) {
        Card cardToPlay = ability.sourceCard();
        String playerName = player.getUsername();
        UUID libraryOwnerId = player.getId();
        List<Card> deck = gameData.playerDecks.get(libraryOwnerId);
        FreeCastCostAnnouncementSupport.forgetAnnouncement(gameData, cardToPlay.getId());
        switch (notPlayedDestination) {
            case HAND -> putTopCardIntoHand(gameData, libraryOwnerId, deck, cardToPlay, playerName,
                    publiclyRevealed);
            case EXILE -> exileTopCardFromLibrary(gameData, libraryOwnerId, deck, cardToPlay, playerName);
            case BOTTOM_OF_LIBRARY -> bottomTopCardOfLibrary(gameData, deck, cardToPlay, playerName);
            default -> {
                // Declined — the card stays on top of the library
                if (logDecline) {
                    gameLogService.append(gameData,
                            GameLog.textCardText(playerName + " declines to play ", cardToPlay, "."));
                }
                log.info("Game {} - {} declines to play {}, stays on top", gameData.id, playerName,
                        cardToPlay.getName());
            }
        }
        inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
    }

    private void exileTopCardFromLibrary(GameData gameData, UUID playerId, List<Card> deck, Card card, String playerName) {
        if (!deck.isEmpty() && deck.getFirst().getId().equals(card.getId())) {
            deck.removeFirst();
        }
        exileService.exileCard(gameData, playerId, card);
        
        gameLogService.append(gameData, GameLog.textCardText(playerName + " exiles " , card, "."));
        log.info("Game {} - {} exiles {} from library", gameData.id, playerName, card.getName());
    }

    public void handleCastCardFromGraveyardChoice(
            GameData gameData, Player player, boolean accepted, PendingMayAbility ability,
            CastCardEffect castEffect) {
        // The round's other offers stay, and its next round waits, until the spell is cast (CR 601.2, 608.2g).
        if (accepted) {
            CastOfferRounds.propose(gameData, ability.sourceCard().getId(), castEffect);
        }
        handleCastCardFromGraveyardChoice(gameData, player, accepted, ability, castEffect, null);
    }

    /** Continues a graveyard cast after its mana-cost X has been announced. */
    public void handleCastCardFromGraveyardChoice(
            GameData gameData, Player player, boolean accepted, PendingMayAbility ability,
            CastCardEffect castEffect, Integer chosenX) {
        handleCastCardFromGraveyardChoice(gameData, player, accepted, ability, castEffect, chosenX, null);
    }

    /**
     * Takes the next answer to the mode choice begun by {@link #handleCastCardFromGraveyardChoice}: a mode adds it and,
     * while more may be chosen, the next is asked (CR 601.2b, 700.2); finishing, the last mode, or no further legal
     * mode continues the cast with the modes chosen.
     */
    public void completeGraveyardCastModeChoice(GameData gameData, Player player, String choice,
                                                ChoiceContext.GraveyardCastModeChoice context) {
        List<Integer> chosenModes = nextModes(choice, context.modes(), context.chosenModes(), context.mayStop());
        Card card = context.ability().sourceCard();
        if (chosenModes.size() > context.chosenModes().size() && chosenModes.size() < context.maximumChoices()) {
            ExileFreeCastQueueSupport.ModeCount count = freeCastModeCount(gameData, player.getId(), card,
                    casterModal(card));
            List<Integer> offered = legalNextModes(gameData, player.getId(), card, count, chosenModes);
            if (!offered.isEmpty()) {
                gameData.interaction.clearAwaitingInput();
                interactionHandlerRegistry.begin(gameData, modeQuestion(player.getId(), card, count, chosenModes,
                        offered, new ChoiceContext.GraveyardCastModeChoice(context.ability(), context.castEffect(),
                                context.chosenX(), modeLabels(count, offered), chosenModes,
                                count.maximumChoices(), mayStopAt(count, chosenModes.size()))));
                return;
            }
        }
        gameData.interaction.clearAwaitingInput();
        handleCastCardFromGraveyardChoice(gameData, player, true, context.ability(), context.castEffect(),
                context.chosenX(), chosenModes);
    }

    /**
     * The modes chosen once {@code choice} answers a mode question: {@code chosenModes} with the mode it names, or as
     * they are when it finishes choosing, which only a question that let the caster stop offers.
     */
    private static List<Integer> nextModes(String choice, Map<String, Integer> modes, List<Integer> chosenModes,
                                           boolean mayStop) {
        if (ChooseOneEffect.FINISH_MODE_SELECTION.equals(choice)) {
            if (!mayStop) {
                throw new IllegalStateException("Not enough modes chosen");
            }
            return List.copyOf(chosenModes);
        }
        Integer mode = modes.get(choice);
        if (mode == null) throw new IllegalStateException("Invalid mode choice");
        List<Integer> chosen = new ArrayList<>(chosenModes);
        chosen.add(mode);
        return chosen;
    }

    /**
     * How many modes a free cast of {@code card}'s modal chooses ({@link ExileFreeCastQueueSupport#modeCount}): its
     * kicker and an optional cost that chooses every mode were announced before its modes. These flows pay no
     * escalate cost, so an escalate spell chooses the number its modal specifies; so does one whose other
     * additional costs the free-cast queue couldn't pay, which its flow judges itself.
     */
    private ExileFreeCastQueueSupport.ModeCount freeCastModeCount(GameData gameData, UUID playerId, Card card,
                                                                  ChooseOneEffect modal) {
        ExileFreeCastQueueSupport.ModeCount count = exileFreeCastQueueSupport.modeCount(gameData, playerId, card,
                card.getId(), modal);
        if (count == null || additionalSpellCostService.peek(gameData, playerId, card).hasEscalate()) {
            return new ExileFreeCastQueueSupport.ModeCount(modal, modal.choicesRequired(), false);
        }
        return count;
    }

    /**
     * The modes {@code card}, cast from a library or a graveyard, may choose next after {@code chosenModes}
     * ({@link ExileFreeCastQueueSupport#legalNextModeIndices}): not one restricted to its owner's hand, and a selection
     * whose targets can all be chosen (CR 700.2a, 601.2c).
     */
    private List<Integer> legalNextModes(GameData gameData, UUID playerId, Card card,
                                         ExileFreeCastQueueSupport.ModeCount count, List<Integer> chosenModes) {
        ChooseOneEffect modeChoice = count.modeChoice();
        return exileFreeCastQueueSupport.legalNextModeIndices(gameData, card, playerId, modeChoice, chosenModes,
                count.maximumChoices(),
                mode -> !modeChoice.options().get(mode).handOnly() && !SplitCardCastSupport.isFusedMode(card, mode),
                selection -> {
                    ExileFreeCastQueueSupport.PreparedModalCast prepared;
                    try {
                        prepared = exileFreeCastQueueSupport.prepareModalCast(gameData, card, playerId, modeChoice,
                                selection, false, count.maximumChoices());
                    } catch (IllegalStateException | IllegalArgumentException illegalModes) {
                        return false;
                    }
                    Card trial = prepared.card();
                    List<CardEffect> effects = permanentSpell(trial) ? List.of() : prepared.effects();
                    if (!EffectResolution.needsSpellCastTarget(prepared.effects(),
                            trial.isAuraThatRequiresAttachment(), trial.isEnchantPlayer())) {
                        return true;
                    }
                    return !freeCastTargetSupport.castableTargets(gameData, trial, effects, playerId, 0,
                            gameData.freeCastKickedIds.contains(card.getId()),
                            buildValidSpellTargets(gameData, trial, effects, playerId,
                                    modeEncoding(casterModal(card), selection), false)).isEmpty();
                });
    }

    /** Whether a free cast choosing {@code count}'s modes may stop after {@code chosen} modes. */
    private static boolean mayStopAt(ExileFreeCastQueueSupport.ModeCount count, int chosen) {
        return chosen >= count.modeChoice().choicesRequired()
                && (!count.requiredOrAllModes() || chosen == count.modeChoice().choicesRequired()
                || chosen >= count.maximumChoices());
    }

    /** The modes {@code offered}, by label. */
    private static Map<String, Integer> modeLabels(ExileFreeCastQueueSupport.ModeCount count, List<Integer> offered) {
        Map<String, Integer> labels = new LinkedHashMap<>();
        offered.forEach(mode -> labels.put(count.modeChoice().options().get(mode).label(), mode));
        return labels;
    }

    /**
     * The question asking for {@code card}'s next mode with {@code context}: the modes it offers and, once the caster
     * may stop choosing more than one, finishing.
     */
    private static PendingInteraction.ColorChoice modeQuestion(UUID playerId, Card card,
                                                               ExileFreeCastQueueSupport.ModeCount count,
                                                               List<Integer> chosenModes, List<Integer> offered,
                                                               ChoiceContext context) {
        List<String> options = new ArrayList<>(modeLabels(count, offered).keySet());
        if (count.maximumChoices() > 1 && mayStopAt(count, chosenModes.size())) {
            options.add(ChooseOneEffect.FINISH_MODE_SELECTION);
        }
        return new PendingInteraction.ColorChoice(playerId, null, null, context, options,
                "Choose a mode for " + card.getName() + ".");
    }

    /**
     * {@code modes} as the mode encoding the card's own modal reads (its X for a modal spell), which target filters
     * judging the cast read; the first mode when the modal can't encode them.
     */
    private static int modeEncoding(ChooseOneEffect modal, List<Integer> modes) {
        int[] indices = modes.stream().mapToInt(Integer::intValue).toArray();
        try {
            return modal.modesMayRepeat() ? modal.encodeRepeatedSelection(indices)
                    : ChooseOneEffect.encodeModeSelection(modal.choicesRequired(), modal.choicesMax(), indices);
        } catch (IllegalArgumentException | IllegalStateException unencodable) {
            return modes.isEmpty() ? 0 : modes.getFirst();
        }
    }

    /**
     * Continues a graveyard cast once its X and, for a modal spell, its mode have been announced
     * (CR 601.2b). A tiered spell's chosen mode adds that mode's cost as an additional cost (CR 702.183a),
     * which is paid even when the spell is cast without paying its mana cost.
     */
    private void handleCastCardFromGraveyardChoice(
            GameData gameData, Player player, boolean accepted, PendingMayAbility ability,
            CastCardEffect castEffect, Integer chosenX, List<Integer> chosenModes) {
        Card cardToCast = ability.sourceCard();
        String playerName = player.getUsername();
        // "By paying {N} rather than paying its mana cost" is cast as a free cast is, for {N} (CR 118.9, 118.9d).
        int baseGenericCost = castEffect.alternativeGenericCost() == null ? 0 : castEffect.alternativeGenericCost();
        boolean manaCostNotPaid = castEffect.withoutPayingManaCost() || castEffect.alternativeGenericCost() != null;

        if (!accepted) {
            FreeCastCostAnnouncementSupport.forgetAnnouncement(gameData, cardToCast.getId());
            gameLogService.append(gameData, GameLog.textCardText(
                    playerName + " declines to cast ", cardToCast, " from the graveyard."));
            finishGraveyardCast(gameData);
            return;
        }

        Card adventureFace = castEffect.allowAdventure() ? castableAdventureFace(cardToCast) : null;
        Card zoneCheckCard = adventureFace != null ? adventureFace : cardToCast;
        if (!gameQueryService.canCastSpellFromZone(gameData, zoneCheckCard, Zone.GRAVEYARD, player.getId())) {
            gameLogService.append(gameData, GameLog.cardThen(cardToCast, " can't be cast from the graveyard."));
            finishGraveyardCast(gameData);
            return;
        }

        Card graveyardCard = gameQueryService.findCardInGraveyardById(gameData, cardToCast.getId());
        UUID graveyardOwnerId = graveyardCard == null
                ? null : gameQueryService.findGraveyardOwnerById(gameData, cardToCast.getId());
        boolean validScope = graveyardOwnerId != null
                && castEffect.scope().graveyardOwners(gameData.orderedPlayerIds, player.getId())
                .contains(graveyardOwnerId);
        // Offered as its modal double-faced back face, the card is cast as a copy of it with that face up, judged by
        // that face alone (CR 712.8c); the card itself moves to the stack.
        Card modalDoubleFacedCard = graveyardCard != null && graveyardCard != cardToCast
                && graveyardCard.isModalDoubleFaced() ? graveyardCard : null;
        UUID abilitySourceCardId = abilitySourceCardId(gameData, ability, cardToCast);
        // "A spell with mana value N or less" judges the spell as it is cast: the face cast, a split card's half
        // (CR 709.3a), which the split cast below checks.
        Integer manaValueLimit = castEffect.maxSpellManaValue();
        boolean matchesFilter = graveyardCard != null
                && (manaValueLimit == null || SplitCardCastSupport.isSplitCard(cardToCast)
                || gameData.manaValueOf(cardToCast) <= manaValueLimit)
                && predicateEvaluationService.matchesCardPredicate(
                modalDoubleFacedCard != null ? cardToCast : graveyardCard, castEffect.filter(), abilitySourceCardId,
                gameData, graveyardOwnerId, ability.sourcePermanentId(), ability.sourcePowerAtTrigger(),
                ability.xValue(), ability.sourcePermanentSnapshot());
        boolean matchesAdventureFilter = graveyardCard != null && adventureFace != null
                && (manaValueLimit == null || gameData.manaValueOf(adventureFace) <= manaValueLimit)
                && predicateEvaluationService.matchesCardPredicate(
                adventureFace, castEffect.filter(), abilitySourceCardId, gameData, graveyardOwnerId,
                ability.sourcePermanentId(), ability.sourcePowerAtTrigger(), ability.xValue());
        boolean castAsAdventure = !matchesFilter && matchesAdventureFilter;
        if (!validScope || (!matchesFilter && !castAsAdventure)) {
            gameLogService.append(gameData, GameLog.cardThen(cardToCast,
                    " is no longer a legal card to cast from the graveyard."));
            finishGraveyardCast(gameData);
            return;
        }

        Card spellCard = castAsAdventure ? adventureFace : cardToCast;
        if (!additionalSpellCostService.satisfiableForGraveyardCast(gameData, player.getId(), spellCard)) {
            gameLogService.append(gameData, GameLog.cardThen(cardToCast,
                    " can't be cast because its additional costs can't be paid."));
            finishGraveyardCast(gameData);
            return;
        }
        if (resolutionCastProhibited(gameData, player.getId(), spellCard)) {
            gameLogService.append(gameData, GameLog.cardThen(cardToCast,
                    " can't be cast right now and remains in the graveyard."));
            finishGraveyardCast(gameData);
            return;
        }
        if (chosenX == null && chosenModes == null && castGraveyardCardThroughSession(gameData, player, ability,
                castEffect, cardToCast, graveyardCard, graveyardOwnerId, modalDoubleFacedCard != null,
                matchesFilter, matchesAdventureFilter, manaCostNotPaid, baseGenericCost)) {
            return;
        }
        if (!castAsAdventure && SplitCardCastSupport.isSplitCard(cardToCast)) {
            boolean exileSplitCard = predicateEvaluationService.matchesCardPredicate(
                    cardToCast, castEffect.exileInsteadOfGraveyardFilter(), cardToCast.getId(), gameData,
                    graveyardOwnerId, ability.sourcePermanentId(), ability.sourcePowerAtTrigger(), ability.xValue());
            SplitCardCast splitCast = new SplitCardCast(player.getId(), cardToCast, Zone.GRAVEYARD,
                    setAsideFromGraveyard(gameData, graveyardOwnerId, graveyardCard), graveyardOwnerId,
                    exileSplitCard, manaValueLimit == null ? Integer.MAX_VALUE : manaValueLimit,
                    castEffect.afterSuccessfulCastEffect(),
                    ability.sourcePermanentId()).withCopies(castEffect.copies());
            if (splitCardCastSupport.begin(gameData, manaCostNotPaid
                    ? splitCast.payingRatherThanManaCost(baseGenericCost)
                    : splitCast.payingManaCost(castEffect.anyManaType()))) {
                return;
            }
            gameLogService.append(gameData, GameLog.cardThen(cardToCast,
                    " has no half that can be cast and remains in the graveyard."));
            finishGraveyardCast(gameData);
            return;
        }
        // A cast that pays its mana cost names the cost it pays before its X (CR 601.2b, 118.9a): that mana cost, or an
        // alternative cost a permanent offers it through its mana payment, with which X is 0 (CR 107.3b).
        if (!manaCostNotPaid && freeCastCostAnnouncementSupport.asksAlternativeCost(gameData, player.getId(),
                spellCard, cardToCast.getId(), Zone.GRAVEYARD,
                new PayFreeCastCostIncreaseEffect.GraveyardCardCast(ability, castEffect, chosenX, chosenModes))) {
            return;
        }
        if (chosenX == null && !manaCostNotPaid
                && !FreeCastCostAnnouncementSupport.announcesAlternativeCost(gameData, cardToCast.getId())
                && gameData.manaCostOf(spellCard) != null && gameData.manaCostOf(spellCard).hasX()) {
            int tax = castingCostService.getCastCostModifier(
                    gameData, player.getId(), spellCard, 0, Zone.GRAVEYARD);
            ManaPool virtualPool = potentialManaService.buildManaWindowPool(gameData, player.getId());
            var parsedCost = gameData.manaCostOf(spellCard);
            int maxX = castEffect.anyManaType()
                    ? (virtualPool.getTotal() - tax - parsedCost.getGenericCost()
                    - parsedCost.getColoredCosts().values().stream().mapToInt(Integer::intValue).sum())
                    / parsedCost.getXSymbolCount()
                    : parsedCost.calculateMaxX(virtualPool,
                    spellContext(gameData, player.getId(), virtualPool, spellCard, Zone.GRAVEYARD), tax);
            interactionHandlerRegistry.begin(gameData, new PendingInteraction.XValueChoice(
                    player.getId(), 0, Math.max(0, maxX), "Choose a value for X to cast "
                    + spellCard.getName() + ".", spellCard.getName(), true,
                    gameData.baseManaCostOf(spellCard), ability));
            return;
        }
        int xValue = chosenX == null ? 0 : chosenX;
        ChooseOneEffect modal = castAsAdventure ? null : casterModal(spellCard);
        ExileFreeCastQueueSupport.ModeCount modeCount = null;
        if (modal != null) {
            // A kicker its number of modes depends on and an optional cost that chooses every mode are announced
            // before its modes (CR 601.2b); each answer casts it again.
            PayFreeCastCostIncreaseEffect.GraveyardCardCast beforeModes =
                    new PayFreeCastCostIncreaseEffect.GraveyardCardCast(ability, castEffect, chosenX, null);
            if (chosenModes == null && (freeCastCostAnnouncementSupport.asksKickerBeforeModes(gameData,
                    player.getId(), spellCard, cardToCast.getId(), Zone.GRAVEYARD, beforeModes)
                    || freeCastCostAnnouncementSupport.asksOptionalCostBeforeModes(gameData, player.getId(),
                    spellCard, cardToCast.getId(), Zone.GRAVEYARD, beforeModes))) {
                return;
            }
            modeCount = freeCastModeCount(gameData, player.getId(), spellCard, modal);
        }
        if (modal != null && chosenModes == null) {
            List<Integer> offered = legalNextModes(gameData, player.getId(), spellCard, modeCount, List.of());
            if (offered.isEmpty()) {
                FreeCastCostAnnouncementSupport.forgetAnnouncement(gameData, cardToCast.getId());
                gameLogService.append(gameData, GameLog.cardThen(cardToCast,
                        " has no mode that can be chosen and remains in the graveyard."));
                finishGraveyardCast(gameData);
                return;
            }
            interactionHandlerRegistry.begin(gameData, modeQuestion(player.getId(), spellCard, modeCount, List.of(),
                    offered, new ChoiceContext.GraveyardCastModeChoice(ability, castEffect, chosenX,
                            modeLabels(modeCount, offered), List.of(), modeCount.maximumChoices(),
                            mayStopAt(modeCount, 0))));
            return;
        }
        StackEntryType spellType = mapCardTypeToSpellType(spellCard);
        boolean isPermanentSpell = spellCard.hasType(CardType.CREATURE)
                || spellCard.hasType(CardType.ARTIFACT)
                || spellCard.hasType(CardType.ENCHANTMENT)
                || spellCard.hasType(CardType.PLANESWALKER)
                || spellCard.hasType(CardType.BATTLE);
        List<CardEffect> spellEffects = isPermanentSpell
                ? List.of()
                : new ArrayList<>(spellCard.getCastingCostsAndSpellEffects());
        String tieredManaCost = "";
        if (modal != null) {
            ExileFreeCastQueueSupport.PreparedModalCast prepared;
            try {
                prepared = exileFreeCastQueueSupport.prepareModalCast(gameData, cardToCast, player.getId(),
                        modeCount.modeChoice(), chosenModes, false, modeCount.maximumChoices());
            } catch (IllegalStateException | IllegalArgumentException ex) {
                FreeCastCostAnnouncementSupport.forgetAnnouncement(gameData, cardToCast.getId());
                gameLogService.append(gameData, GameLog.cardThen(cardToCast,
                        " can't be cast with the chosen mode and remains in the graveyard."));
                finishGraveyardCast(gameData);
                return;
            }
            // Its additional costs are paid after its targets; the mana its modes cost (a tier, spree modes) is an
            // additional cost paid with its mana, even when its mana cost isn't paid (CR 702.172a, 702.183a).
            spellEffects = modeIndependentCostsPaid(gameData, cardToCast);
            if (!isPermanentSpell) {
                spellEffects.addAll(prepared.effects());
            }
            tieredManaCost = ExileFreeCastQueueSupport.modeCostMana(cardToCast.getCastingCosts(), chosenModes);
            cardToCast = prepared.card();
            spellCard = prepared.card();
        }
        boolean exileInsteadOfGraveyard = predicateEvaluationService.matchesCardPredicate(
                spellCard, castEffect.exileInsteadOfGraveyardFilter(), spellCard.getId(), gameData,
                graveyardOwnerId, ability.sourcePermanentId(), ability.sourcePowerAtTrigger(), ability.xValue());

        boolean needsTarget = modal != null
                ? EffectResolution.needsTarget(spellEffects, List.of(), false, false)
                : EffectResolution.needsTarget(spellCard);
        boolean targetedCast = needsTarget || EffectResolution.needsSpellTarget(spellEffects);
        List<UUID> validTargets = targetedCast ? buildValidSpellTargets(gameData, spellCard, spellEffects,
                player.getId(), modal != null ? modeEncoding(modal, chosenModes) : xValue, false) : List.of();
        if (targetedCast && validTargets.isEmpty()) {
            FreeCastCostAnnouncementSupport.forgetAnnouncement(gameData, cardToCast.getId());
            gameLogService.append(gameData, GameLog.cardThen(cardToCast, " has no valid targets."));
            finishGraveyardCast(gameData);
            return;
        }
        // The cast announces its kicker and the way it pays an "[A] or [B]" additional cost before its targets
        // (CR 601.2b), each answer casting it again; a modal one announces them after its mode, which the answer keeps.
        // A cast that pays its mana cost pays a kicker's mana with it, as one total cost (CR 601.2f).
        if (freeCastCostAnnouncementSupport.asksBeforeTargets(gameData, player.getId(), spellCard,
                cardToCast.getId(), Zone.GRAVEYARD, new PayFreeCastCostIncreaseEffect.GraveyardCardCast(ability,
                        castEffect, chosenX, chosenModes))) {
            return;
        }
        spellEffects = freeCastCostAnnouncementSupport.announcedEffects(gameData, player.getId(), spellCard,
                cardToCast.getId(), spellEffects);
        boolean kicked = gameData.freeCastKickedIds.contains(cardToCast.getId());
        if (targetedCast) {
            // It chooses every target it takes (CR 601.2c), the kicker's too.
            validTargets = freeCastTargetSupport.castableTargets(gameData, spellCard, spellEffects, player.getId(),
                    xValue, kicked, validTargets);
            if (validTargets.isEmpty()) {
                FreeCastCostAnnouncementSupport.forgetAnnouncement(gameData, cardToCast.getId());
                gameLogService.append(gameData, GameLog.cardThen(cardToCast, " has no valid targets."));
                finishGraveyardCast(gameData);
                return;
            }
        }
        com.github.laxika.magicalvibes.model.effect.KickerEffect kicker =
                FreeCastCostAnnouncementSupport.kicker(gameData, spellCard);
        if (!manaCostNotPaid && kicker != null && kicker.hasManaCost()
                && gameData.freeCastKickedIds.contains(cardToCast.getId())) {
            tieredManaCost = tieredManaCost
                    + FreeCastCostAnnouncementSupport.announcedKickerMana(gameData, kicker, cardToCast.getId());
        }
        if (targetedCast) {
            // Without paying its mana cost, the total cost is still its cost increases (CR 601.2f).
            if (manaCostNotPaid && tieredManaCost.isEmpty()
                    && !payGraveyardCostIncrease(gameData, player, spellCard, cardToCast.getId(),
                    new PayFreeCastCostIncreaseEffect.GraveyardCardCast(ability, castEffect, chosenX, chosenModes))) {
                return;
            }
            if (!paysAfterTargets(gameData, cardToCast.getId())) {
                permanentRemovalService.removeCardFromGraveyardById(gameData, cardToCast.getId());
            }
            freeCastTargetSupport.begin(gameData, player.getId(),
                    new PermanentChoiceContext.GraveyardCastSpellTarget(
                            cardToCast, player.getId(), spellEffects, spellType,
                            exileInsteadOfGraveyard, manaCostNotPaid, graveyardOwnerId,
                            false, castEffect.anyManaType(), castEffect.copies(),
                            castAsAdventure, castEffect.afterSuccessfulCastEffect(),
                            ability.sourcePermanentId(), xValue, tieredManaCost, baseGenericCost,
                            modalDoubleFacedCard),
                    spellCard, spellEffects, xValue, kicked, validTargets,
                    "Choose a target for " + cardToCast.getName() + ".");
            gameLogService.append(gameData, GameLog.cardThen(cardToCast,
                    " is being cast from the graveyard, choosing a target."));
            return;
        }

        StackEntry stackEntry = new StackEntry(
                spellType, cardToCast, player.getId(), spellCard.getName(), spellEffects,
                xValue, (UUID) null, null);
        stackEntry.setCastWithAdventure(castAsAdventure);
        if (modalDoubleFacedCard != null) {
            stackEntry.setPhysicalCard(modalDoubleFacedCard);
        }
        stackEntry.setExileInsteadOfGraveyard(exileInsteadOfGraveyard);
        stackEntry.setOwnerIdOverride(graveyardOwnerId);
        stackEntry.setSourceZone(Zone.GRAVEYARD);
        PermanentChoiceContext.GraveyardCastSpellTarget graveyardCast =
                new PermanentChoiceContext.GraveyardCastSpellTarget(
                        cardToCast, player.getId(), spellEffects, spellType,
                        exileInsteadOfGraveyard, manaCostNotPaid, graveyardOwnerId,
                        false, castEffect.anyManaType(), castEffect.copies(),
                        castAsAdventure, castEffect.afterSuccessfulCastEffect(),
                        ability.sourcePermanentId(), xValue, tieredManaCost, baseGenericCost,
                        modalDoubleFacedCard);
        if (!manaCostNotPaid || !tieredManaCost.isEmpty()) {
            // Its mana, a chosen tier's with the alternative cost as one total (CR 601.2f, 702.183a), is paid with its
            // other costs once mana abilities may be activated (CR 601.2g, 601.2h), as a targeted cast's is.
            permanentRemovalService.removeCardFromGraveyardById(gameData, cardToCast.getId());
            exileFreeCastQueueSupport.castGraveyardSpellPayingMana(gameData, stackEntry, graveyardCast);
            return;
        }
        ExileFreeCastQueueSupport.PaymentSnapshot beforeIncrease =
                ExileFreeCastQueueSupport.beforePayment(gameData, player.getId());
        if (!payGraveyardCostIncrease(gameData, player, spellCard,
                new PayFreeCastCostIncreaseEffect.GraveyardCardCast(ability, castEffect, chosenX, chosenModes))) {
            // Without paying its mana cost, the total cost is still its cost increases (CR 601.2f).
            return;
        }
        if (castAsAdventure) {
            int manaSpent = gameData.getSpellCastManaSpent(spellCard.getId());
            gameData.clearSpellCastManaSpent(spellCard.getId());
            gameData.addSpellCastManaSpent(cardToCast.getId(), manaSpent);
        }
        permanentRemovalService.removeCardFromGraveyardById(gameData, cardToCast.getId());
        // A cast that pauses for an additional cost finishes as this graveyard cast once it is put on the stack.
        gameData.pausedGraveyardCasts.put(cardToCast.getId(),
                new GameData.PausedGraveyardCast(graveyardCast, null, false));
        ExileFreeCastQueueSupport.recordCostIncreasePaid(gameData, cardToCast.getId(), player.getId(),
                beforeIncrease);
        if (exileFreeCastQueueSupport.beginSacrificeCostIfNeeded(gameData, stackEntry)) {
            return;
        }
        gameData.pausedGraveyardCasts.remove(cardToCast.getId());
        CastOfferRounds.cast(gameData, ability.sourceCard().getId());
        gameData.stack.add(stackEntry);
        copySupport.copyGraveyardCastSpell(gameData, stackEntry, cardToCast, player.getId(), castEffect.copies());
        exileCastTargetSupport.resolveAfterSuccessfulCast(gameData, cardToCast, player.getId(),
                ability.sourcePermanentId(), castEffect.afterSuccessfulCastEffect());
        Card castCharacteristics = castAsAdventure
                ? cardToCast.createRuntimeCopyWithFace(spellCard)
                : cardToCast;
        if (castAsAdventure) {
            castCharacteristics.freeze();
        }
        String castLabel = baseGenericCost > 0
                ? " from the graveyard by paying {" + baseGenericCost + "}."
                : " from the graveyard without paying its mana cost.";
        spellCastFinalizer.becomesCast(gameData, SpellCastFinalizer.BecomesCast.of(stackEntry, Zone.GRAVEYARD)
                .logged(GameLog.builder().text(playerName + " casts ").card(castCharacteristics)
                        .text(castLabel).build()));
        finishGraveyardCast(gameData);
    }

    /**
     * Casts {@code graveyardCard}, in {@code graveyardOwnerId}'s graveyard, that a graveyard cast offer was accepted
     * for through the cast session (CR 608.2g): as the faces the offer's filter admits ({@code asCard}, its Adventure
     * {@code asAdventure}, or the modal double-faced back face it was offered as, CR 716.3a, 712.8c) whose additional
     * costs can be paid; for its mana cost, or without paying it or by paying {@code baseGenericCost} rather than it
     * when {@code manaCostNotPaid} (CR 118.9); exiled instead of put into a graveyard when the offer says so. Not cast,
     * it stays in the graveyard; cast, the offer's "if you do" follows. Returns false, casting nothing, for a split card
     * (CR 709.3), an offer that casts copies or lets mana be spent as though any type, a card with a cost the session
     * doesn't ask ({@link SpellCastingService#sessionAsksEveryCastCostOfEveryFace}), a modal double-faced card whose
     * face is a mode of its spell, and a card with no face to cast, which the legacy cast makes or logs.
     */
    private boolean castGraveyardCardThroughSession(GameData gameData, Player player, PendingMayAbility ability,
                                                    CastCardEffect castEffect, Card cardToCast, Card graveyardCard,
                                                    UUID graveyardOwnerId, boolean asModalBackFace, boolean asCard,
                                                    boolean asAdventure, boolean manaCostNotPaid,
                                                    int baseGenericCost) {
        if (castEffect.copies() > 0
                || castEffect.anyManaType() && !manaCostNotPaid
                || !SpellCastingService.sessionAsksEveryCastCostOfEveryFace(graveyardCard)
                || graveyardCard.isModalDoubleFaced()
                && graveyardCard.getSpellEffects().stream().anyMatch(ChooseOneEffect::isCastersModal)) {
            return false;
        }
        java.util.Set<SpellFace> faces = java.util.EnumSet.noneOf(SpellFace.class);
        if (asModalBackFace) {
            faces.add(SpellFace.BACK_FACE);
        } else if (asCard && SplitCardCastSupport.isSplitCard(graveyardCard)) {
            // "A spell with mana value N or less" judges the half cast (CR 709.3a); none is fused from a graveyard.
            Integer manaValueLimit = castEffect.maxSpellManaValue();
            for (SpellFace half : List.of(SpellFace.FIRST_HALF, SpellFace.SECOND_HALF)) {
                if (manaValueLimit == null || gameData.manaValueOf(
                        com.github.laxika.magicalvibes.service.spell.CastAnnouncer.characteristics(graveyardCard, half))
                        <= manaValueLimit) {
                    faces.add(half);
                }
            }
        } else {
            if (asCard) {
                faces.add(SpellFace.CARD);
            }
            if (asAdventure) {
                faces.add(SpellFace.ADVENTURE);
            }
        }
        faces.removeIf(face -> {
            Card characteristics = com.github.laxika.magicalvibes.service.spell.CastAnnouncer.characteristics(
                    graveyardCard, face);
            return characteristics == null
                    || !additionalSpellCostService.satisfiableForGraveyardCast(gameData, player.getId(), characteristics);
        });
        if (faces.isEmpty()) {
            return false;
        }
        boolean exiledInstead = predicateEvaluationService.matchesCardPredicate(
                cardToCast, castEffect.exileInsteadOfGraveyardFilter(), cardToCast.getId(), gameData,
                graveyardOwnerId, ability.sourcePermanentId(), ability.sourcePowerAtTrigger(), ability.xValue());
        CastSource.ResolutionCast resolution = new CastSource.ResolutionCast(false, false,
                GameData.ResolutionCastFollowUp.notCastTo(PayFreeCastCostIncreaseEffect.IfNotCast.STAYS_IN_GRAVEYARD,
                        graveyardOwnerId, null).withAfterSuccessfulCast(castEffect.afterSuccessfulCastEffect(),
                        ability.sourcePermanentId()), faces).exilingInsteadOfGraveyard(exiledInstead);
        castSessionService.castFromGraveyard(gameData, player, graveyardOwnerId, graveyardCard.getId(),
                manaCostNotPaid ? resolution.forGeneric(baseGenericCost) : resolution, false);
        return true;
    }

    /**
     * Casts {@code graveyardCard}, in {@code graveyardOwnerId}'s graveyard, that a "play target card from a graveyard
     * without paying its mana cost" offer was accepted for, through the cast session (CR 608.2g, 118.9): as the card,
     * exiled instead of put into a graveyard when {@code exileInsteadOfGraveyard}; not cast, it stays in the graveyard.
     * Returns false, casting nothing, for a card with a cost the session doesn't ask
     * ({@link SpellCastingService#sessionAsksEveryCastCostOfEveryFace}), a modal double-faced card whose face is a mode
     * of its spell, or one whose additional costs can't be paid, which the legacy cast makes or logs.
     */
    private boolean castGraveyardPlayThroughSession(GameData gameData, Player player, Card graveyardCard,
                                                    UUID graveyardOwnerId, boolean exileInsteadOfGraveyard) {
        if (!SpellCastingService.sessionAsksEveryCastCostOfEveryFace(graveyardCard)
                || graveyardCard.isModalDoubleFaced()
                && graveyardCard.getSpellEffects().stream().anyMatch(ChooseOneEffect::isCastersModal)
                || !additionalSpellCostService.satisfiableForGraveyardCast(gameData, player.getId(), graveyardCard)) {
            return false;
        }
        CastSource.ResolutionCast resolution = new CastSource.ResolutionCast(false, false,
                GameData.ResolutionCastFollowUp.notCastTo(PayFreeCastCostIncreaseEffect.IfNotCast.STAYS_IN_GRAVEYARD,
                        graveyardOwnerId, null), asTheCard(graveyardCard))
                .exilingInsteadOfGraveyard(exileInsteadOfGraveyard);
        castSessionService.castFromGraveyard(gameData, player, graveyardOwnerId, graveyardCard.getId(),
                resolution.forGeneric(0), false);
        return true;
    }

    /**
     * Ends a graveyard cast offer that didn't stop for a choice: the copies held back for the casts of one resolution
     * ("copy each of those spells twice") are put on the stack once no other such cast is offered, then the next
     * offer or the resolution goes on.
     */
    private void finishGraveyardCast(GameData gameData) {
        copySupport.flushDeferredGraveyardCastCopies(gameData);
        inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
    }

    /**
     * Sets a split card aside from its graveyard while its half and targets are chosen, and returns
     * its position there. {@link SplitCardCastSupport} completes the move to the stack once the spell
     * is cast, or puts the card back where it was.
     */
    private static int setAsideFromGraveyard(GameData gameData, UUID graveyardOwnerId, Card graveyardCard) {
        List<Card> graveyard = gameData.playerGraveyards.get(graveyardOwnerId);
        int graveyardIndex = graveyard.indexOf(graveyardCard);
        graveyard.remove(graveyardIndex);
        return graveyardIndex;
    }

    /**
     * Returns the card that the cast-permission ability came from (e.g. Jarsyl for its own
     * graveyard cast), so source-relative filters read that card rather than the card being cast.
     * Falls back to the cast card when the source permanent has already left the battlefield.
     */
    private UUID abilitySourceCardId(GameData gameData, PendingMayAbility ability, Card cardToCast) {
        Permanent source = ability.sourcePermanentId() == null
                ? null : gameQueryService.findPermanentById(gameData, ability.sourcePermanentId());
        return source == null ? cardToCast.getId() : source.getCard().getId();
    }

    private Card castableAdventureFace(Card card) {
        if (card == null || card.hasType(CardType.LAND)
                || card.getCastingOption(AdventureCast.class).isEmpty()) {
            return null;
        }
        Card adventureFace = card.getBackFaceCard();
        return adventureFace != null
                && (adventureFace.hasType(CardType.INSTANT) || adventureFace.hasType(CardType.SORCERY))
                ? adventureFace : null;
    }

    /**
     * Handles the "you may play target [type] card from your graveyard without paying its mana cost"
     * choice (e.g. Horde of Notions). If accepted: a land is put onto the battlefield, any other card
     * is cast without paying its mana cost. Restricted to the controller's own graveyard.
     */
    public void handlePlayFromGraveyardChoice(GameData gameData, Player player, boolean accepted,
                                              PendingMayAbility ability,
                                              PlayTargetCardFromGraveyardWithoutPayingManaCostEffect effect) {
        handlePlayFromGraveyardChoice(gameData, player, accepted, ability, effect, null);
    }

    /**
     * As {@link #handlePlayFromGraveyardChoice(GameData, Player, boolean, PendingMayAbility,
     * PlayTargetCardFromGraveyardWithoutPayingManaCostEffect)}, for an offer of a single spell from among several
     * zones that withdraws the pending offers {@code withdrawnOffers} matches once its spell is cast (Kaya's emblem);
     * {@code null} for none.
     */
    public void handlePlayFromGraveyardChoice(GameData gameData, Player player, boolean accepted,
                                              PendingMayAbility ability,
                                              PlayTargetCardFromGraveyardWithoutPayingManaCostEffect effect,
                                              Predicate<PendingMayAbility> withdrawnOffers) {
        handlePlayFromGraveyardChoice(gameData, player, accepted, ability, effect.filter(),
                player.getId(), effect.exileInsteadOfGraveyard(), true, withdrawnOffers);
    }

    /**
     * Pays the cost increases of a spell cast from a graveyard without paying its mana cost (CR 601.2f: the increases
     * are its whole total cost), from the pool or after a question during which mana abilities may be activated
     * (CR 601.2g). Returns whether the cast goes on; {@code false} when it paused on the question (its answer comes
     * back through {@link #resumeGraveyardCastAfterCostIncreaseDecision}) or when the increase can't be paid, which
     * leaves the card in the graveyard, its offer no longer proposed, and ends the input.
     */
    private boolean payGraveyardCostIncrease(GameData gameData, Player player, Card card,
                                             PayFreeCastCostIncreaseEffect.PausedCast paused) {
        return payGraveyardCostIncrease(gameData, player, card, null, paused);
    }

    /**
     * As {@link #payGraveyardCostIncrease(GameData, Player, Card, PayFreeCastCostIncreaseEffect.PausedCast)}, for a
     * targeted spell when {@code targetedCardId} (the id of the card its target choice casts) isn't null: its cost
     * increases are paid after its targets are chosen (CR 601.2c), so a payment the pool can't make is left for the
     * target choice to ask, and the card stays in the graveyard until then ({@link #paysAfterTargets}).
     */
    private boolean payGraveyardCostIncrease(GameData gameData, Player player, Card card, UUID targetedCardId,
                                             PayFreeCastCostIncreaseEffect.PausedCast paused) {
        FreeCastCostIncreaseSupport.Payment payment = targetedCardId != null
                ? freeCastCostIncreaseSupport.payOrDefer(gameData, player.getId(), card, targetedCardId,
                Zone.GRAVEYARD, paused)
                : freeCastCostIncreaseSupport.payOrAsk(gameData, player.getId(), card, card.getId(), Zone.GRAVEYARD,
                paused);
        if (payment == FreeCastCostIncreaseSupport.Payment.PAID
                || payment == FreeCastCostIncreaseSupport.Payment.DEFERRED) {
            return true;
        }
        if (payment == FreeCastCostIncreaseSupport.Payment.UNPAYABLE) {
            CastOfferRounds.forget(gameData, card.getId());
            gameLogService.append(gameData, GameLog.cardThen(card, COST_INCREASE_NOT_PAYABLE));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
        }
        return false;
    }

    /** Whether the cast of the card with id {@code cardId} waits for its target to pay its cost increases. */
    private static boolean paysAfterTargets(GameData gameData, UUID cardId) {
        return gameData.freeCastCostIncreasesAfterTargets.containsKey(cardId);
    }

    /** Whether {@code card} played from a graveyard needs a target and has none (CR 601.2c). */
    private boolean targetedWithoutLegalTarget(GameData gameData, Player player, Card card) {
        if (!EffectResolution.needsTarget(card) && !EffectResolution.needsSpellTarget(card)) {
            return false;
        }
        List<CardEffect> spellEffects = permanentSpell(card)
                ? new ArrayList<>(card.getCastingCosts())
                : new ArrayList<>(card.getCastingCostsAndSpellEffects());
        return buildValidSpellTargets(gameData, card, spellEffects, player.getId()).isEmpty();
    }

    /**
     * Answers the cost-increase payment question a graveyard cast paused on ({@link #payGraveyardCostIncrease}): the
     * cast is made again, paying from the pool when it was paid, else declined, which is logged unless
     * {@code uncastReported}: its not being cast is logged already.
     */
    public void resumeGraveyardCastAfterCostIncreaseDecision(GameData gameData, Player player,
                                                             PayFreeCastCostIncreaseEffect.PausedCast paused,
                                                             boolean paid, boolean uncastReported) {
        if (!paid && uncastReported) {
            switch (paused) {
                case PayFreeCastCostIncreaseEffect.GraveyardCardCast cast -> {
                    FreeCastCostAnnouncementSupport.forgetAnnouncement(gameData, cast.ability().sourceCard().getId());
                    finishGraveyardCast(gameData);
                }
                case PayFreeCastCostIncreaseEffect.GraveyardPlay play -> {
                    FreeCastCostAnnouncementSupport.forgetAnnouncement(gameData, play.ability().sourceCard().getId());
                    inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
                }
                default -> throw new IllegalStateException("Not a graveyard cast: " + paused);
            }
            return;
        }
        switch (paused) {
            case PayFreeCastCostIncreaseEffect.GraveyardCardCast cast -> handleCastCardFromGraveyardChoice(gameData,
                    player, paid, cast.ability(), cast.castEffect(), cast.chosenX(), cast.chosenModes());
            case PayFreeCastCostIncreaseEffect.GraveyardPlay play -> handlePlayFromGraveyardChoice(gameData, player,
                    paid, play.ability(), play.filter(), play.graveyardOwnerId(), play.exileInsteadOfGraveyard(),
                    play.allowLand(), CastOfferRounds.withdrawnOffers(gameData, play.ability().sourceCard().getId()));
            default -> throw new IllegalStateException("Not a graveyard cast: " + paused);
        }
    }

    /**
     * Goes on with a graveyard cast paused to announce its kicker or the way it pays an "[A] or [B]" additional cost
     * (CR 601.2b).
     */
    public void resumeGraveyardCastAfterAnnouncement(GameData gameData, Player player,
                                                     PayFreeCastCostIncreaseEffect.PausedCast paused) {
        resumeGraveyardCastAfterCostIncreaseDecision(gameData, player, paused, true, false);
    }

    public void handleCastFromSpecificGraveyardChoice(GameData gameData, Player player, boolean accepted,
                                                      PendingMayAbility ability, UUID graveyardOwnerId) {
        handlePlayFromGraveyardChoice(gameData, player, accepted, ability, null,
                graveyardOwnerId, true, false, null);
    }

    /**
     * Plays the graveyard card of an accepted offer. Once nothing short of its cast stops it, the cast is proposed,
     * withdrawing the pending offers {@code withdrawnOffers} matches ({@code null} for none) only once its spell is
     * cast (CR 601.2).
     */
    private void handlePlayFromGraveyardChoice(GameData gameData, Player player, boolean accepted,
                                               PendingMayAbility ability, CardPredicate filter,
                                               UUID expectedGraveyardOwnerId,
                                               boolean exileInsteadOfGraveyard,
                                               boolean allowLand,
                                               Predicate<PendingMayAbility> withdrawnOffers) {
        Card cardToPlay = ability.sourceCard();
        String playerName = player.getUsername();

        if (!accepted) {
            FreeCastCostAnnouncementSupport.forgetAnnouncement(gameData, cardToPlay.getId());
            gameLogService.append(gameData, GameLog.textCardText(playerName + " declines to play " , cardToPlay, "."));
            log.info("Game {} - {} declines to play {} from graveyard", gameData.id, playerName, cardToPlay.getName());
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        CastOfferRounds.forget(gameData, cardToPlay.getId());

        // Non-land cards can't be cast from graveyards if a permanent forbids it (e.g. Ashes of the Abhorrent).
        if (!cardToPlay.hasType(CardType.LAND)
                && !gameQueryService.canCastSpellFromZone(gameData, cardToPlay, Zone.GRAVEYARD, player.getId())) {
            
            gameLogService.append(gameData, GameLog.cardThen(cardToPlay, " can't be cast from the graveyard."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        if (resolutionCastProhibited(gameData, player.getId(), cardToPlay)) {
            gameLogService.append(gameData, GameLog.cardThen(cardToPlay,
                    " can't be cast right now and remains in the graveyard."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        // A mandatory additional cast cost is part of the total cost even when the mana cost is not paid (CR 601.2f),
        // and it must be paid (CR 601.2h): it is asked for after the targets, and a card whose cost can't be paid
        // that way stays where it is rather than being cast with the cost skipped.
        if (!cardToPlay.hasType(CardType.LAND)
                && !exileFreeCastQueueSupport.preparedCastCostsPayable(gameData, player.getId(), cardToPlay)) {
            gameLogService.append(gameData, GameLog.cardThen(cardToPlay,
                    " can't be cast without paying its additional cost."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        // Verify the card is still in the controller's own graveyard and matches the filter.
        Card graveyardCard = gameQueryService.findCardInGraveyardById(gameData, cardToPlay.getId());
        UUID graveyardOwnerId = graveyardCard == null
                ? null : gameQueryService.findGraveyardOwnerById(gameData, cardToPlay.getId());
        if (graveyardCard == null || graveyardOwnerId == null
                || !graveyardOwnerId.equals(expectedGraveyardOwnerId)
                || filter != null && !predicateEvaluationService.matchesCardPredicate(graveyardCard, filter, null, gameData)) {
            gameLogService.append(gameData, GameLog.cardThen(cardToPlay, " is no longer a legal target in your graveyard."));
            log.info("Game {} - {} no longer a legal graveyard target for play-from-graveyard", gameData.id, cardToPlay.getName());
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        // Playing a land needs the player's own turn and a land play left (CR 305.2b, 305.3).
        if (allowLand && cardToPlay.hasType(CardType.LAND)
                && !spellCastingService.canPlayLandForMadness(gameData, player.getId(), cardToPlay)) {
            gameLogService.append(gameData, GameLog.cardThen(cardToPlay,
                    " can't be played right now and remains in the graveyard."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        CastOfferRounds.propose(gameData, cardToPlay.getId(), null, null, withdrawnOffers);
        if (!cardToPlay.hasType(CardType.LAND) && castGraveyardPlayThroughSession(gameData, player, graveyardCard,
                graveyardOwnerId, exileInsteadOfGraveyard)) {
            return;
        }
        if (SplitCardCastSupport.isSplitCard(cardToPlay)) {
            if (splitCardCastSupport.begin(gameData, new SplitCardCast(player.getId(), cardToPlay,
                    Zone.GRAVEYARD, setAsideFromGraveyard(gameData, graveyardOwnerId, graveyardCard),
                    graveyardOwnerId, exileInsteadOfGraveyard, Integer.MAX_VALUE, null, null))) {
                return;
            }
            CastOfferRounds.forget(gameData, cardToPlay.getId());
            gameLogService.append(gameData, GameLog.cardThen(cardToPlay,
                    " has no half that can be cast and remains in the graveyard."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        // Its cost increases are paid while the card is still in the graveyard, so a question about them leaves it there
        // (CR 601.2f, 601.2g); a targeted spell with no legal target pays nothing, and one with a legal target pays
        // after its target is chosen (CR 601.2c).
        boolean targeted = EffectResolution.needsTarget(cardToPlay) || EffectResolution.needsSpellTarget(cardToPlay);
        // Its kicker and the way it pays an "[A] or [B]" additional cost are announced before its targets
        // (CR 601.2b); each answer plays it again.
        if (!cardToPlay.hasType(CardType.LAND) && !targetedWithoutLegalTarget(gameData, player, cardToPlay)
                && freeCastCostAnnouncementSupport.asksBeforeTargets(gameData, player.getId(), cardToPlay,
                cardToPlay.getId(), Zone.GRAVEYARD, new PayFreeCastCostIncreaseEffect.GraveyardPlay(ability, filter,
                        expectedGraveyardOwnerId, exileInsteadOfGraveyard, allowLand))) {
            return;
        }
        if (!cardToPlay.hasType(CardType.LAND) && !targetedWithoutLegalTarget(gameData, player, cardToPlay)
                && !payGraveyardCostIncrease(gameData, player, cardToPlay, targeted ? cardToPlay.getId() : null,
                new PayFreeCastCostIncreaseEffect.GraveyardPlay(ability, filter, expectedGraveyardOwnerId,
                        exileInsteadOfGraveyard, allowLand))) {
            return;
        }

        if (!paysAfterTargets(gameData, cardToPlay.getId())) {
            permanentRemovalService.removeCardFromGraveyardById(gameData, cardToPlay.getId());
        }

        if (cardToPlay.hasType(CardType.LAND)) {
            if (!allowLand) {
                gameLogService.append(gameData, GameLog.cardThen(cardToPlay, " can't be cast from the graveyard."));
                graveyardService.addCardToGraveyard(gameData, graveyardOwnerId, cardToPlay);
                inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
                return;
            }

            Permanent permanent = new Permanent(cardToPlay);
            battlefieldEntryService.putPermanentOntoBattlefield(gameData, player.getId(), permanent);
            boolean landEntered = !gameData.interaction.isAwaitingInput()
                || gameData.playerBattlefields.getOrDefault(player.getId(), List.of())
                    .contains(permanent);

            gameLogService.append(gameData, GameLog.playerPlays(playerName, cardToPlay,
                    " from their graveyard without paying its mana cost."));
            log.info("Game {} - {} plays {} (land) from graveyard", gameData.id, playerName, cardToPlay.getName());

            battlefieldEntryService.processLandETBEffects(gameData, player.getId(), cardToPlay);
            if (landEntered) {
                ActionEvents.landPlayed(gameData, player.getId(), cardToPlay, Zone.GRAVEYARD);
            }
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        StackEntryType spellType = switch (cardToPlay.getType()) {
            case CREATURE -> StackEntryType.CREATURE_SPELL;
            case ARTIFACT -> StackEntryType.ARTIFACT_SPELL;
            case ENCHANTMENT -> StackEntryType.ENCHANTMENT_SPELL;
            case PLANESWALKER -> StackEntryType.PLANESWALKER_SPELL;
            case BATTLE -> StackEntryType.BATTLE_SPELL;
            case SORCERY -> StackEntryType.SORCERY_SPELL;
            case INSTANT -> StackEntryType.INSTANT_SPELL;
            default -> throw new IllegalStateException("Unsupported card type: " + cardToPlay.getType());
        };

        // Permanent spells have empty SPELL effects — ETB is processed on battlefield entry.
        boolean isPermanentSpell = cardToPlay.hasType(CardType.CREATURE)
                || cardToPlay.hasType(CardType.ARTIFACT)
                || cardToPlay.hasType(CardType.ENCHANTMENT)
                || cardToPlay.hasType(CardType.PLANESWALKER)
                || cardToPlay.hasType(CardType.BATTLE);
        List<CardEffect> spellEffects = freeCastCostAnnouncementSupport.announcedEffects(gameData, player.getId(),
                cardToPlay, cardToPlay.getId(), isPermanentSpell
                        ? new ArrayList<CardEffect>(cardToPlay.getCastingCosts())
                        : cardToPlay.getCastingCostsAndSpellEffects());

        if (EffectResolution.needsTarget(cardToPlay) || EffectResolution.needsSpellTarget(cardToPlay)) {
            // It chooses every target it takes (CR 601.2c).
            boolean kicked = gameData.freeCastKickedIds.contains(cardToPlay.getId());
            List<UUID> validTargets = freeCastTargetSupport.castableTargets(gameData, cardToPlay, spellEffects,
                    player.getId(), 0, kicked,
                    buildValidSpellTargets(gameData, cardToPlay, spellEffects, player.getId()));

            if (validTargets.isEmpty()) {
                FreeCastCostAnnouncementSupport.forgetAnnouncement(gameData, cardToPlay.getId());
                CastOfferRounds.forget(gameData, cardToPlay.getId());
                // No valid targets — card stays in, or goes back to, its owner's graveyard.
                if (gameData.freeCastCostIncreasesAfterTargets.remove(cardToPlay.getId()) == null) {
                    graveyardService.addCardToGraveyard(gameData, graveyardOwnerId, cardToPlay);
                }
                gameLogService.append(gameData, GameLog.cardThen(cardToPlay, " has no valid targets."));
                log.info("Game {} - {} play-from-graveyard has no valid targets", gameData.id, cardToPlay.getName());
                inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
                return;
            }

            freeCastTargetSupport.begin(gameData, player.getId(),
                    new PermanentChoiceContext.GraveyardCastSpellTarget(cardToPlay, player.getId(), spellEffects,
                            spellType, exileInsteadOfGraveyard, true, graveyardOwnerId),
                    cardToPlay, spellEffects, 0, kicked, validTargets,
                    "Choose a target for " + cardToPlay.getName() + ".");

            gameLogService.append(gameData, GameLog.playerPlays(playerName, cardToPlay,
                    " from their graveyard without paying its mana cost — choosing target."));
            log.info("Game {} - {} casts {} from graveyard, choosing target", gameData.id, playerName, cardToPlay.getName());
            return; // Wait for target choice
        }

        StackEntry stackEntry = new StackEntry(
                spellType, cardToPlay, player.getId(), cardToPlay.getName(),
                spellEffects, 0, (UUID) null, null
        );
        stackEntry.setExileInsteadOfGraveyard(exileInsteadOfGraveyard);
        stackEntry.setOwnerIdOverride(graveyardOwnerId);
        stackEntry.setSourceZone(Zone.GRAVEYARD);
        if (exileFreeCastQueueSupport.beginSacrificeCostIfNeeded(gameData, stackEntry)) {
            return;
        }
        CastOfferRounds.cast(gameData, cardToPlay.getId());
        gameData.stack.add(stackEntry);
        spellCastFinalizer.becomesCast(gameData, SpellCastFinalizer.BecomesCast.of(stackEntry, Zone.GRAVEYARD)
                .logged(GameLog.playerPlays(playerName, cardToPlay,
                        " from their graveyard without paying its mana cost.")));
        inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
    }

    /**
     * Handles the "you may play the exiled card without paying its mana cost" choice for the
     * Hideaway lands (e.g. Howltooth Hollow). The imprinted card leaves exile as it's played, so
     * the imprint pointer is cleared. A land is put onto the battlefield and counts as the land
     * play for the turn (per the hideaway ruling); any other card is cast from exile.
     */
    public void handlePlayImprintedCardChoice(GameData gameData, Player player, boolean accepted,
                                              PendingMayAbility ability) {
        Card cardToPlay = ability.sourceCard();
        String playerName = player.getUsername();

        if (!accepted) {
            gameLogService.append(gameData, GameLog.textCardText(playerName + " declines to play ", cardToPlay, "."));
            log.info("Game {} - {} declines to play imprinted {}", gameData.id, playerName, cardToPlay.getName());
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        // Verify the card is still in exile (nothing else has moved it out).
        if (gameData.findExiledCard(cardToPlay.getId()) == null) {
            gameLogService.append(gameData, GameLog.cardThen(cardToPlay, " is no longer in exile."));
            log.info("Game {} - imprinted {} no longer in exile", gameData.id, cardToPlay.getName());
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        if (cardToPlay.isCastOnlyFromGraveyard()) {
            gameLogService.append(gameData, GameLog.cardThen(cardToPlay,
                    " cannot be cast from exile."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        if (cardToPlay.hasType(CardType.LAND)
                && !spellCastingService.canPlayLandForMadness(gameData, player.getId(), cardToPlay)) {
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        gameLogService.append(gameData, GameLog.textCardText(playerName + " turns the exiled card face up: ", cardToPlay, "."));

        if (cardToPlay.hasType(CardType.LAND)) {
            clearImprintPointer(gameData, ability);
            gameData.removeFromExile(cardToPlay.getId());
            Permanent permanent = new Permanent(cardToPlay);
            permanent.setEnteredFromExile(true);
            battlefieldEntryService.putPermanentOntoBattlefield(gameData, player.getId(), permanent);
            boolean landEntered = !gameData.interaction.isAwaitingInput()
                || gameData.playerBattlefields.getOrDefault(player.getId(), List.of())
                    .contains(permanent);
            gameLogService.append(gameData,
                    GameLog.playerPlays(playerName, cardToPlay, " without paying its mana cost."));
            battlefieldEntryService.processLandETBEffects(gameData, player.getId(), cardToPlay);
            if (landEntered) {
                ActionEvents.landPlayed(gameData, player.getId(), cardToPlay, true);
            }
            log.info("Game {} - {} plays imprinted land {} from exile", gameData.id, playerName, cardToPlay.getName());
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        // Non-land: cast from exile without paying (handles targeting, the stack, and cast triggers).
        exileFreeCastSupport.castFromExileWithoutPaying(gameData, player, cardToPlay.getId());
        // The card stays linked to the source while it is still exiled (e.g. it could not be cast).
        if (gameData.findExiledCard(cardToPlay.getId()) == null) {
            clearImprintPointer(gameData, ability);
        }
    }

    private void clearImprintPointer(GameData gameData, PendingMayAbility ability) {
        if (ability.sourcePermanentId() != null) {
            Permanent source = gameQueryService.findPermanentById(gameData, ability.sourcePermanentId());
            if (source != null) {
                gameData.setImprintedCard(source.getCard(), null);
            }
        }
    }

    /**
     * Handles the miracle "you may cast this for its miracle cost" choice (CR 702.94a).
     * Pays {@link PendingMayAbility#manaCost()} then casts from hand, ignoring type timing.
     */
    public void handleMayCastForMiracleCost(GameData gameData, Player player, boolean accepted,
                                            PendingMayAbility ability) {
        Card cardToCast = ability.sourceCard();
        String playerName = player.getUsername();

        if (!accepted) {
            gameLogService.append(gameData,
                    GameLog.textCardText(playerName + " declines to cast ", cardToCast, " for its miracle cost."));
            log.info("Game {} - {} declines miracle cast of {}", gameData.id, playerName, cardToCast.getName());
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        List<Card> hand = gameData.playerHands.get(player.getId());
        int cardIndex = -1;
        if (hand != null) {
            for (int i = 0; i < hand.size(); i++) {
                if (hand.get(i).getId().equals(cardToCast.getId())) {
                    cardIndex = i;
                    break;
                }
            }
        }

        if (cardIndex == -1) {
            gameLogService.append(gameData, GameLog.cardThen(cardToCast, " is no longer in hand."));
            log.info("Game {} - {} no longer in hand for miracle cast", gameData.id, cardToCast.getName());
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        if (cardToCast.isCastOnlyFromGraveyard()) {
            gameLogService.append(gameData, GameLog.cardThen(cardToCast,
                    " cannot be cast from hand."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        if (resolutionCastProhibited(gameData, player.getId(), cardToCast)) {
            gameLogService.append(gameData, GameLog.cardThen(cardToCast,
                    " can't be cast right now and remains in hand."));
            log.info("Game {} - miracle cast of {} is prohibited", gameData.id, cardToCast.getName());
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        String costStr = ability.manaCost();
        if (costStr == null) {
            log.warn("Game {} - miracle cast of {} has no cost on pending ability", gameData.id, cardToCast.getName());
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        int xReduction = ability.effects().stream().filter(MayCastForMiracleCostEffect.class::isInstance)
                .map(MayCastForMiracleCostEffect.class::cast).mapToInt(MayCastForMiracleCostEffect::xReduction)
                .findFirst().orElse(0);
        if (castMiracleThroughSession(gameData, player, cardToCast, costStr, xReduction)) {
            return;
        }
        if (SplitCardCastSupport.isSplitCard(cardToCast)) {
            hand.remove(cardIndex);
            if (!splitCardCastSupport.begin(gameData, new SplitCardCast(player.getId(), cardToCast, Zone.HAND,
                    cardIndex, player.getId(), false, Integer.MAX_VALUE, null, null)
                    .payingAlternativeCost(costStr))) {
                gameLogService.append(gameData, GameLog.cardThen(cardToCast,
                        " has no half that can be cast for its miracle cost."));
                inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            }
            return;
        }
        ManaCost cost = new ManaCost(costStr);
        ManaPool pool = gameData.playerManaPools.get(player.getId());

        if (!cost.hasX() && hasNoLegalHandCastTarget(gameData, player.getId(), cardToCast, 0, false)) {
            gameLogService.append(gameData, GameLog.cardThen(cardToCast, " has no valid targets and remains in hand."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        // An {X} in the alternative cost still has to be announced (CR 601.2b), so the actual
        // payment waits for the X prompt. Entreat the Angels' miracle cost {X}{W}{W}.
        if (cost.hasX()) {
            beginAlternateCastXChoice(gameData, player, cardToCast, costStr, "miracle", xReduction);
            return;
        }

        int additionalCost = castingCostService.getCastCostModifier(
                gameData, player.getId(), cardToCast, 0, Zone.HAND);
        if (!cost.canPay(pool, spellContext(gameData, player.getId(), pool, cardToCast, Zone.HAND), 0,
                additionalCost)) {
            gameLogService.append(gameData, GameLog.textCardText(
                    playerName + " cannot pay " + costStr + " to cast ", cardToCast, " for its miracle cost."));
            log.info("Game {} - {} can't pay miracle cost {} for {}", gameData.id, playerName, costStr, cardToCast.getName());
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        alternativeCostPaymentSupport.payAfterTargets(gameData, cardToCast.getId(), AlternativeCostPayment.mana(
                AlternativeCostPayment.Kind.POOL_WITH_GENERIC, costStr, 0, additionalCost, Zone.HAND));

        hand.remove(cardIndex);
        castCardFromHandPayingAlternateCost(gameData, player, cardToCast, costStr, "miracle", 0);
    }

    /**
     * Casts {@code card}, in {@code player}'s hand, for its miracle cost {@code costStr} through the cast session: its
     * own alternative cost, paid rather than its mana cost (CR 702.94a, 118.9), as the miracle trigger resolves
     * (CR 608.2g); not cast, it stays in the hand. A miracle cost with {X} has its X announced with it (CR 107.3b,
     * 601.2b). Returns false, casting nothing, for an X reduction, a card with a cost the session doesn't ask
     * ({@link SpellCastingService#sessionAsksEveryCastCostOfEveryFace}), a modal double-faced card whose face is a
     * mode of its spell, or one whose additional costs can't be paid, which the legacy cast makes or logs.
     */
    private boolean castMiracleThroughSession(GameData gameData, Player player, Card card, String costStr,
                                              int xReduction) {
        if (xReduction != 0
                || !SpellCastingService.sessionAsksEveryCastCostOfEveryFace(card)
                || card.isModalDoubleFaced()
                && card.getSpellEffects().stream().anyMatch(ChooseOneEffect::isCastersModal)
                || !additionalSpellCostService.satisfiable(gameData, player.getId(), card)) {
            return false;
        }
        castSessionService.castFromHand(gameData, player, player.getId(), card.getId(),
                new CastSource.ResolutionCast(false, false,
                        GameData.ResolutionCastFollowUp.notCastTo(PayFreeCastCostIncreaseEffect.IfNotCast.HAND,
                                player.getId(), null), asTheCard(card))
                        .forOwnAlternativeCost(costStr), false);
        return true;
    }

    /**
     * Opens the "choose a value for X" prompt for a cast for an alternative cost containing {X}.
     * The cap is computed, with the spell's cost increases and reductions (CR 601.2f), from potential
     * mana so an untapped board still opens the prompt (CR 601.2g — mana abilities may be activated
     * before the total cost is paid); the real pool is re-checked in {@link #completeAlternateCastXChoice}.
     * A cast that can't be paid even with X=0 isn't made, and a card not cast for its madness cost goes to
     * its owner's graveyard (CR 702.35a).
     */
    private void beginAlternateCastXChoice(GameData gameData, Player player, Card cardToCast,
                                           String costStr, String costLabel) {
        beginAlternateCastXChoice(gameData, player, cardToCast, costStr, costLabel, 0);
    }

    private void beginAlternateCastXChoice(GameData gameData, Player player, Card cardToCast,
                                           String costStr, String costLabel, int xReduction) {
        ManaCost cost = new ManaCost(costStr);
        Zone castZone = "madness".equals(costLabel) ? Zone.EXILE : Zone.HAND;
        int tax = castingCostService.getCastCostModifier(gameData, player.getId(), cardToCast, 0, castZone);
        ManaPool potential = potentialManaService.buildManaWindowPool(gameData, player.getId());
        ManaSpendContext potentialContext = spellContext(gameData, player.getId(), potential, cardToCast, castZone);
        int maxX = Math.min(cost.calculateMaxX(potential, potentialContext, tax - xReduction),
                xScaledGraveyardTargetCap(gameData, player.getId(), cardToCast));
        ManaPool pool = gameData.playerManaPools.get(player.getId());

        if (maxX <= 0 && !cost.canPay(pool, spellContext(gameData, player.getId(), pool, cardToCast, castZone), 0, tax)
                && !cost.canPay(potential, potentialContext, 0, tax)) {
            gameLogService.append(gameData, GameLog.textCardText(
                    player.getUsername() + " cannot pay " + costStr + " to cast ", cardToCast,
                    " for its " + costLabel + " cost."));
            log.info("Game {} - {} can't pay {} cost {} for {}",
                    gameData.id, player.getUsername(), costLabel, costStr, cardToCast.getName());
            putUncastMadnessCardIntoGraveyard(gameData, player.getId(), cardToCast, costLabel);
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        String prompt = "Choose a value for X to cast " + cardToCast.getName()
                + " for its " + costLabel + " cost (" + costStr + ").";
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.AlternateCastXValueChoice(
                player.getId(), cardToCast.getId(), costStr, maxX, prompt, cardToCast.getName(), costLabel, xReduction));
    }

    /**
     * Puts a card offered for its madness cost into its owner's graveyard from exile when it isn't cast
     * (CR 702.35a); a card offered for any other alternative cost stays where it is.
     */
    private void putUncastMadnessCardIntoGraveyard(GameData gameData, UUID playerId, Card card, String costLabel) {
        if ("madness".equals(costLabel) && gameData.findExiledCard(card.getId()) != null) {
            gameData.removeFromExile(card.getId());
            graveyardService.addCardToGraveyard(gameData, playerId, card);
        }
    }

    /**
     * The most X can be when the spell needs exactly X target cards in the caster's graveyard
     * ("Return X target creature cards from your graveyard to the battlefield"), so the announced X
     * never exceeds the number of legal targets. Unbounded for every other spell.
     */
    private int xScaledGraveyardTargetCap(GameData gameData, UUID playerId, Card card) {
        for (CardEffect effect : card.getCastingCostsAndSpellEffects()) {
            if (effect instanceof com.github.laxika.magicalvibes.model.effect.ReturnTargetCardsFromGraveyardToBattlefieldEffect returnEffect
                    && returnEffect.xScaled()) {
                return (int) gameData.playerGraveyards.getOrDefault(playerId, List.of()).stream()
                        .filter(c -> predicateEvaluationService.matchesCardPredicate(
                                c, returnEffect.filter(), card.getId(), gameData, playerId))
                        .count();
            }
        }
        return Integer.MAX_VALUE;
    }

    /**
     * Applies the announced X for an alternative-cost cast: charges the cost with that X and
     * puts the spell on the stack carrying X as the entry's numeric context. Re-prompts when the
     * pool still can't cover the chosen X (the cap was based on untapped sources).
     */
    public void completeAlternateCastXChoice(GameData gameData, Player player,
                                             PendingInteraction.AlternateCastXValueChoice interaction,
                                             int chosenX) {
        String playerName = player.getUsername();
        boolean castFromExile = "madness".equals(interaction.costLabel());
        List<Card> hand = castFromExile ? null : gameData.playerHands.get(player.getId());
        int cardIndex = -1;
        if (castFromExile) {
            if (gameData.findExiledCard(interaction.cardId()) == null) {
                gameLogService.append(gameData, GameLog.text(interaction.cardName() + " is no longer in exile."));
                log.info("Game {} - {} no longer in exile for madness cast", gameData.id, interaction.cardName());
                inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
                return;
            }
        } else if (hand != null) {
            for (int i = 0; i < hand.size(); i++) {
                if (hand.get(i).getId().equals(interaction.cardId())) {
                    cardIndex = i;
                    break;
                }
            }
        }

        if (!castFromExile && cardIndex == -1) {
            gameLogService.append(gameData, GameLog.text(interaction.cardName() + " is no longer in hand."));
            log.info("Game {} - {} no longer in hand for {} cast", gameData.id, interaction.cardName(), interaction.costLabel());
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        Card cardToCast = castFromExile
                ? gameData.findExiledCard(interaction.cardId()).card()
                : hand.get(cardIndex);
        if (cardToCast.isCastOnlyFromGraveyard()) {
            gameLogService.append(gameData, GameLog.cardThen(cardToCast,
                    castFromExile ? " cannot be cast from exile." : " cannot be cast from hand."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        if (hasNoLegalHandCastTarget(gameData, player.getId(), cardToCast, chosenX, castFromExile)) {
            // Nothing is paid for a cast that can't be completed (CR 601.2c, 601.2h); a card that isn't cast for its
            // madness cost goes to its owner's graveyard (CR 702.35a).
            if (castFromExile) {
                gameData.removeFromExile(cardToCast.getId());
                graveyardService.addCardToGraveyard(gameData, player.getId(), cardToCast);
            }
            gameLogService.append(gameData, GameLog.cardThen(cardToCast, castFromExile
                    ? " has no valid targets and is put into its owner's graveyard."
                    : " has no valid targets and remains in hand."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        ManaCost cost = new ManaCost(interaction.manaCost());
        ManaPool pool = gameData.playerManaPools.get(player.getId());

        Zone castZone = castFromExile ? Zone.EXILE : Zone.HAND;
        int additionalCost = castingCostService.getCastCostModifier(gameData, player.getId(), cardToCast,
                chosenX, castZone)
                - Math.min(interaction.xReduction(), chosenX * cost.getXSymbolCount());
        if (!cost.canPay(pool, spellContext(gameData, player.getId(), pool, cardToCast, castZone), chosenX,
                additionalCost)) {
            // Only worth re-prompting while untapped sources could still cover the choice —
            // otherwise the cast is simply abandoned instead of looping on the prompt.
            ManaPool potential = potentialManaService.buildManaWindowPool(gameData, player.getId());
            if (!cost.canPay(potential, spellContext(gameData, player.getId(), potential, cardToCast, castZone),
                    chosenX, additionalCost)) {
                gameLogService.append(gameData, GameLog.textCardText(
                        playerName + " cannot pay " + interaction.manaCost() + " to cast ",
                        cardToCast, " for its " + interaction.costLabel() + " cost."));
                log.info("Game {} - {} can't pay {} cost {} for {}", gameData.id, playerName,
                        interaction.costLabel(), interaction.manaCost(), cardToCast.getName());
                putUncastMadnessCardIntoGraveyard(gameData, player.getId(), cardToCast, interaction.costLabel());
                inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
                return;
            }
            gameLogService.append(gameData, GameLog.textCardText(
                    playerName + " can't pay " + interaction.manaCost() + " with X=" + chosenX + " for ",
                    cardToCast, " yet (tap mana sources, then choose X again)."));
            log.info("Game {} - {} cannot yet pay {} with X={} for {} — re-prompting",
                    gameData.id, playerName, interaction.manaCost(), chosenX, cardToCast.getName());
            beginAlternateCastXChoice(gameData, player, cardToCast, interaction.manaCost(), interaction.costLabel(), interaction.xReduction());
            return;
        }
        alternativeCostPaymentSupport.payAfterTargets(gameData, cardToCast.getId(), AlternativeCostPayment.mana(
                AlternativeCostPayment.Kind.POOL_WITH_GENERIC, interaction.manaCost(), chosenX, additionalCost,
                castFromExile ? Zone.EXILE : Zone.HAND));

        if (castFromExile) {
            gameData.removeFromExile(cardToCast.getId());
        } else {
            hand.remove(cardIndex);
        }
        castCardFromHandPayingAlternateCost(gameData, player, cardToCast, interaction.manaCost(),
                interaction.costLabel(), chosenX);
    }

    private boolean hasOnlyOptionalDeclaredTargets(Card card, int xValue) {
        return !card.isAura() && !card.getTargetGroups().isEmpty()
                && !card.hasDynamicTargetCount() && card.getEffectiveMinTargets(xValue) == 0;
    }

    /**
     * Handles the madness "you may cast this for its madness cost" choice (CR 702.35a).
     * Pays {@link PendingMayAbility#manaCost()} with the spell's cost increases and reductions applied
     * (CR 702.35b, 118.9d) from the mana pool, which mana abilities activated while the choice is asked
     * may fill (CR 601.2g), then casts from exile, ignoring type timing. Declining, or a total cost that
     * can't be paid, puts the card into its owner's graveyard.
     */
    public void handleMayCastForMadnessCost(GameData gameData, Player player, boolean accepted,
                                            PendingMayAbility ability) {
        Card cardToCast = ability.sourceCard();
        String playerName = player.getUsername();

        if (!accepted) {
            if (gameData.findExiledCard(cardToCast.getId()) != null) {
                gameData.removeFromExile(cardToCast.getId());
                graveyardService.addCardToGraveyard(gameData, player.getId(), cardToCast);
            }
            gameLogService.append(gameData,
                    GameLog.textCardText(playerName + " declines to cast ", cardToCast, " for its madness cost."));
            log.info("Game {} - {} declines madness cast of {}", gameData.id, playerName, cardToCast.getName());
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        if (gameData.findExiledCard(cardToCast.getId()) == null) {
            gameLogService.append(gameData, GameLog.cardThen(cardToCast, " is no longer in exile."));
            log.info("Game {} - {} no longer in exile for madness cast", gameData.id, cardToCast.getName());
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        if (cardToCast.isCastOnlyFromGraveyard()) {
            gameLogService.append(gameData, GameLog.cardThen(cardToCast,
                    " cannot be cast from exile."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        // CR 702.35a: "If that player doesn't [cast it], they put this card into their graveyard."
        if (resolutionCastProhibited(gameData, player.getId(), cardToCast)) {
            gameData.removeFromExile(cardToCast.getId());
            graveyardService.addCardToGraveyard(gameData, player.getId(), cardToCast);
            gameLogService.append(gameData, GameLog.cardThen(cardToCast,
                    " can't be cast right now and is put into its owner's graveyard."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        String costStr = ability.manaCost();
        if (costStr == null) {
            log.warn("Game {} - madness cast of {} has no cost on pending ability", gameData.id, cardToCast.getName());
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        if (cardToCast.hasType(CardType.LAND)
                && !spellCastingService.canPlayLandForMadness(gameData, player.getId(), cardToCast)) {
            gameData.removeFromExile(cardToCast.getId());
            graveyardService.addCardToGraveyard(gameData, player.getId(), cardToCast);
            gameLogService.append(gameData, GameLog.cardThen(cardToCast,
                    " cannot be played for its madness cost."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        if (!cardToCast.hasType(CardType.LAND)
                && castMadnessThroughSession(gameData, player, cardToCast, costStr, ability.additionalLifeCost())) {
            return;
        }
        ManaCost cost = new ManaCost(costStr);
        ManaPool pool = gameData.playerManaPools.get(player.getId());
        if (cost.hasX()) {
            beginAlternateCastXChoice(gameData, player, cardToCast, costStr, "madness");
            return;
        }
        int costModifier = cardToCast.hasType(CardType.LAND) ? 0
                : castingCostService.getCastCostModifier(gameData, player.getId(), cardToCast, 0, Zone.EXILE);
        int madnessLifeCost = ability.additionalLifeCost();
        boolean madnessLifePayable = madnessLifeCost <= 0
                || (gameQueryService.canPayLifeForCosts(gameData)
                && gameQueryService.canPlayerLoseLife(gameData, player.getId())
                && gameData.getLife(player.getId()) >= madnessLifeCost);
        boolean poolPaysMadness = cost.canPay(pool,
                spellContext(gameData, player.getId(), pool, cardToCast, Zone.EXILE), 0, costModifier);
        List<UUID> convokeCandidates = poolPaysMadness || !madnessLifePayable
                ? List.of() : madnessConvokeCandidates(gameData, player.getId(), cardToCast, cost, costModifier);
        if (!madnessLifePayable || !poolPaysMadness && convokeCandidates.isEmpty()) {
            gameLogService.append(gameData, GameLog.textCardText(
                    playerName + " cannot pay " + costStr + " to cast ", cardToCast, " for its madness cost."));
            log.info("Game {} - {} can't pay madness cost {} for {}", gameData.id, playerName, costStr, cardToCast.getName());
            gameData.removeFromExile(cardToCast.getId());
            graveyardService.addCardToGraveyard(gameData, player.getId(), cardToCast);
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        if (hasNoLegalHandCastTarget(gameData, player.getId(), cardToCast, 0, true)) {
            gameData.removeFromExile(cardToCast.getId());
            graveyardService.addCardToGraveyard(gameData, player.getId(), cardToCast);
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        if (!poolPaysMadness) {
            playerInputService.beginMultiPermanentChoice(gameData, player.getId(), convokeCandidates,
                    convokeCandidates.size(),
                    new MultiPermanentChoiceContext.MadnessConvoke(cardToCast, costStr, madnessLifeCost),
                    "Choose creatures to tap for convoke to cast " + cardToCast.getName()
                            + " for its madness cost " + costStr + " (choose none to decline).");
            return;
        }
        if (!choosesTargetsAsCast(gameData, cardToCast, player.getId(), 0, true)
                && askCastLifeCostFirst(gameData, player, madnessLifeCost,
                new GameData.MayPaymentReplay(player, ability))) {
            return;
        }
        AlternativeCostPayment madnessPayment = AlternativeCostPayment.mana(AlternativeCostPayment.Kind.POOL_WITH_GENERIC,
                costStr, 0, costModifier, Zone.EXILE).withLife(madnessLifeCost, cardToCast.getName() + "'s madness cost");

        if (cardToCast.hasType(CardType.LAND)) {
            // Playing a land is a special action (CR 116.2a).
            cost.pay(pool, ManaSpendRules.contextFor(manaSpendRules, gameData, player.getId(), pool,
                    new ManaPaidFor.SpecialAction()), 0);
            if (madnessLifeCost > 0) {
                lifeSupport.applyLifePayment(gameData, player.getId(), madnessLifeCost, madnessPayment.lifeSource());
            }
            spellCastingService.playLandFromMadness(gameData, player, cardToCast.getId());
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        alternativeCostPaymentSupport.payAfterTargets(gameData, cardToCast.getId(), madnessPayment);
        gameData.removeFromExile(cardToCast.getId());
        castCardFromHandPayingAlternateCost(gameData, player, cardToCast, costStr, "madness", 0);
    }

    /**
     * Casts {@code card}, exiled by its madness, for its madness cost through the cast session: {@code costStr} and the
     * {@code life} it pays besides (Shadowgrange Archfiend's "{2}{B}, Pay 8 life", which its caster must be able to
     * pay, CR 119.4), its own alternative cost, paid rather than its mana cost (CR 702.35a, 702.35b, 118.9), the spell
     * cast for its madness cost; not cast, it is put into its owner's graveyard. Returns false, casting nothing, for a card with convoke, a
     * card with a cost the session doesn't ask
     * ({@link SpellCastingService#sessionAsksEveryCastCostOfEveryFace}), a modal double-faced card whose face is a
     * mode of its spell, or one whose additional costs can't be paid, which the legacy cast makes or logs. A spell that
     * divides an amount among its targets stays with the legacy cast too: the amount may read whether its madness
     * cost was paid (Avacyn's Judgment), which the cast's check of the announced division doesn't.
     */
    private boolean castMadnessThroughSession(GameData gameData, Player player, Card card, String costStr,
                                              int life) {
        if (card.getKeywords().contains(Keyword.CONVOKE)
                || EffectResolution.needsDamageDistribution(card.getCastingCostsAndSpellEffects())
                || !SpellCastingService.sessionAsksEveryCastCostOfEveryFace(card)
                || card.isModalDoubleFaced()
                && card.getSpellEffects().stream().anyMatch(ChooseOneEffect::isCastersModal)
                || !additionalSpellCostService.satisfiable(gameData, player.getId(), card)) {
            return false;
        }
        castSessionService.castDuringResolution(gameData, player, card.getId(),
                new CastSource.ResolutionCast(false, false,
                        GameData.ResolutionCastFollowUp.notCastTo(PayFreeCastCostIncreaseEffect.IfNotCast.GRAVEYARD,
                                player.getId(), null), asTheCard(card))
                        .forMadnessCost(costStr, Math.max(0, life)), false);
        return true;
    }

    /**
     * Untapped creatures that could convoke a madness cast the mana pool can't pay alone (CR 702.51a), or
     * an empty list when the card has no convoke or even every creature together can't pay. {@code costModifier}
     * is the generic mana its cost increases add, less its reductions.
     */
    private List<UUID> madnessConvokeCandidates(GameData gameData, UUID playerId, Card card, ManaCost cost,
                                                int costModifier) {
        if (!card.getKeywords().contains(Keyword.CONVOKE)) {
            return List.of();
        }
        List<Permanent> creatures = gameData.playerBattlefields.getOrDefault(playerId, List.of()).stream()
                .filter(permanent -> gameQueryService.isCreature(gameData, permanent)
                        && !permanent.isTapped() && !permanent.isTapRestrictedUnlessAttacking()
                        && !gameQueryService.cantBeChosen(gameData, permanent))
                .toList();
        if (madnessConvokeContributions(gameData, playerId, card, cost, costModifier, creatures) == null) {
            return List.of();
        }
        return creatures.stream().map(Permanent::getId).toList();
    }

    /**
     * The convoke contributions of the creatures chosen for a madness cast, or {@code null} when a chosen
     * creature can no longer be tapped for convoke or they can't pay the madness cost, with its cost increases and
     * reductions, with the mana pool.
     */
    public List<ManaColor> madnessConvokeContributions(GameData gameData, UUID playerId,
                                                       MultiPermanentChoiceContext.MadnessConvoke context,
                                                       List<UUID> creatureIds) {
        List<Permanent> creatures = new ArrayList<>();
        for (UUID creatureId : creatureIds) {
            Permanent creature = gameQueryService.findPermanentById(gameData, creatureId);
            if (creature == null || !playerId.equals(gameQueryService.findPermanentController(gameData, creatureId))
                    || !gameQueryService.isCreature(gameData, creature)
                    || creature.isTapped() || creature.isTapRestrictedUnlessAttacking()
                    || gameQueryService.cantBeChosen(gameData, creature)) {
                return null;
            }
            creatures.add(creature);
        }
        return madnessConvokeContributions(gameData, playerId, context.card(), new ManaCost(context.manaCost()),
                madnessCostModifier(gameData, playerId, context.card()), creatures);
    }

    /** The generic mana the cost increases of a madness cast of {@code card} add, less its reductions (CR 118.9d). */
    private int madnessCostModifier(GameData gameData, UUID playerId, Card card) {
        return castingCostService.getCastCostModifier(gameData, playerId, card, 0, Zone.EXILE);
    }

    private List<ManaColor> madnessConvokeContributions(GameData gameData, UUID playerId, Card card, ManaCost cost,
                                                        int costModifier, List<Permanent> creatures) {
        List<Set<ManaColor>> creatureColors = creatures.stream()
                .map(creature -> gameQueryService.getEffectiveColors(gameData, creature).stream()
                        .map(color -> ManaColor.fromCode(color.getCode()))
                        .filter(java.util.Objects::nonNull)
                        .collect(java.util.stream.Collectors.toSet()))
                .toList();
        ManaPool pool = gameData.playerManaPools.get(playerId);
        return ConvokePaymentSupport.choose(cost, pool, spellContext(gameData, playerId, pool, card, Zone.EXILE),
                costModifier,
                creatureColors);
    }

    /**
     * Finishes a madness cast whose caster chose creatures to tap for convoke: taps them, pays the rest of
     * the madness cost from the mana pool and casts the card. Choosing no creatures declines the cast.
     */
    public void completeMadnessConvokeChoice(GameData gameData, Player player,
                                             MultiPermanentChoiceContext.MadnessConvoke context,
                                             List<UUID> creatureIds) {
        Card cardToCast = context.card();
        String playerName = player.getUsername();
        if (creatureIds.isEmpty() || gameData.findExiledCard(cardToCast.getId()) == null) {
            if (gameData.findExiledCard(cardToCast.getId()) != null) {
                gameData.removeFromExile(cardToCast.getId());
                graveyardService.addCardToGraveyard(gameData, player.getId(), cardToCast);
            }
            gameLogService.append(gameData,
                    GameLog.textCardText(playerName + " declines to cast ", cardToCast, " for its madness cost."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        List<ManaColor> contributions = madnessConvokeContributions(gameData, player.getId(), context, creatureIds);
        if (contributions == null) {
            throw new IllegalStateException("The chosen creatures can't pay the madness cost with convoke");
        }
        if (!choosesTargetsAsCast(gameData, cardToCast, player.getId(), 0, true)
                && askCastLifeCostFirst(gameData, player, context.lifeCost(),
                new GameData.MadnessConvokeReplay(player, context, List.copyOf(creatureIds)))) {
            return;
        }
        alternativeCostPaymentSupport.payAfterTargets(gameData, cardToCast.getId(), new AlternativeCostPayment(
                AlternativeCostPayment.Kind.CONVOKE, context.manaCost(), 0,
                madnessCostModifier(gameData, player.getId(), cardToCast), Zone.EXILE, creatureIds, contributions,
                context.lifeCost(), cardToCast.getName() + "'s madness cost"));

        gameData.removeFromExile(cardToCast.getId());
        castCardFromHandPayingAlternateCost(gameData, player, cardToCast, context.manaCost(), "madness", 0);
    }

    /** Handles casting one Eldrazi spell from the controller's outside-the-game card pool. */
    public void handleCastFromOutsideGameChoice(GameData gameData, Player player, boolean accepted,
                                                PendingMayAbility ability) {
        handleCastFromOutsideGameChoice(gameData, player, accepted, ability, player.getId(), null);
    }

    /** Handles casting one card from a targeted player's sideboard for free. */
    public void handleCastFromSideboardWithoutPayingManaCost(GameData gameData, Player player,
                                                              boolean accepted,
                                                              PendingMayAbility ability,
                                                              UUID sideboardOwnerId) {
        handleCastFromOutsideGameChoice(gameData, player, accepted, ability, sideboardOwnerId,
                MayCastFromSideboardWithoutPayingManaCostEffect.class);
    }

    private void handleCastFromOutsideGameChoice(GameData gameData, Player player, boolean accepted,
                                                 PendingMayAbility ability, UUID sideboardOwnerId,
                                                 Class<? extends CardEffect> pendingEffectType) {
        Card cardToCast = ability.sourceCard();
        String playerName = player.getUsername();
        if (!accepted) {
            gameLogService.append(gameData, GameLog.textCardText(
                    playerName + " declines to cast ", cardToCast, "."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        List<Card> sideboard = com.github.laxika.magicalvibes.service.OutsideGameCards.view(gameData, sideboardOwnerId);
        if (resolutionCastProhibited(gameData, player.getId(), cardToCast)) {
            gameLogService.append(gameData, GameLog.cardThen(cardToCast,
                    " can't be cast right now and stays outside the game."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        if (!gameQueryService.canCastSpellFromZone(gameData, cardToCast, Zone.OUTSIDE_GAME, player.getId())) {
            gameLogService.append(gameData, GameLog.cardThen(cardToCast, " cannot be cast from outside the game."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        int cardIndex = -1;
        if (sideboard != null) {
            for (int i = 0; i < sideboard.size(); i++) {
                if (sideboard.get(i).getId().equals(cardToCast.getId())) {
                    cardIndex = i;
                    break;
                }
            }
        }
        if (cardIndex == -1) {
            gameLogService.append(gameData, GameLog.cardThen(cardToCast,
                    " is no longer outside the game."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        // A free cast still pays the spell's additional costs and cost increases (CR 601.2f).
        if (!additionalSpellCostService.satisfiableWithoutManaCost(gameData, player.getId(), cardToCast)
                || !paySideboardRevealOrManaCosts(gameData, player.getId(), cardToCast, false)) {
            gameLogService.append(gameData, GameLog.cardThen(cardToCast,
                    " cannot be cast because its additional cost cannot be paid."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        if (castOutsideGameCardThroughSession(gameData, player, cardToCast, sideboardOwnerId, pendingEffectType)) {
            return;
        }
        if (SplitCardCastSupport.isSplitCard(cardToCast)) {
            sideboard.remove(cardIndex);
            if (splitCardCastSupport.begin(gameData, new SplitCardCast(player.getId(), cardToCast,
                    Zone.OUTSIDE_GAME, cardIndex, sideboardOwnerId, false, Integer.MAX_VALUE, null, null)
                    .from(new SplitCardCast.OutsideGameCast(true)))) {
                if (pendingEffectType != null) {
                    gameData.pendingMayAbilities.removeIf(pma ->
                            pma.effects().stream().anyMatch(pendingEffectType::isInstance));
                }
                return;
            }
            gameLogService.append(gameData, GameLog.cardThen(cardToCast,
                    " has no half that can be cast and stays outside the game."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        StackEntryType spellType = switch (cardToCast.getType()) {
            case CREATURE -> StackEntryType.CREATURE_SPELL;
            case ARTIFACT -> StackEntryType.ARTIFACT_SPELL;
            case ENCHANTMENT -> StackEntryType.ENCHANTMENT_SPELL;
            case PLANESWALKER -> StackEntryType.PLANESWALKER_SPELL;
            case BATTLE -> StackEntryType.BATTLE_SPELL;
            case SORCERY -> StackEntryType.SORCERY_SPELL;
            case INSTANT -> StackEntryType.INSTANT_SPELL;
            default -> throw new IllegalStateException("Unsupported card type: " + cardToCast.getType());
        };
        boolean isPermanentSpell = cardToCast.hasType(CardType.CREATURE)
                || cardToCast.hasType(CardType.ARTIFACT)
                || cardToCast.hasType(CardType.ENCHANTMENT)
                || cardToCast.hasType(CardType.PLANESWALKER);
        List<CardEffect> spellEffects = isPermanentSpell
                ? List.of()
                : new ArrayList<>(cardToCast.getCastingCostsAndSpellEffects());

        if (EffectResolution.needsTarget(cardToCast) || EffectResolution.needsSpellTarget(cardToCast)) {
            List<UUID> validTargets = freeCastTargetSupport.castableTargets(gameData, cardToCast, spellEffects,
                    player.getId(), 0, false, buildValidSpellTargets(gameData, cardToCast, spellEffects));
            if (validTargets.isEmpty()) {
                gameLogService.append(gameData, GameLog.cardThen(cardToCast,
                        " has no valid targets and stays outside the game."));
                inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
                return;
            }

            paySideboardRevealOrManaCosts(gameData, player.getId(), cardToCast, true);
            if (pendingEffectType != null) {
                gameData.pendingMayAbilities.removeIf(pma ->
                        pma.effects().stream().anyMatch(pendingEffectType::isInstance));
            }
            sideboard.remove(cardIndex);
            gameData.spendPlayFromOutsideGame(cardToCast.getId());
            freeCastTargetSupport.begin(gameData, player.getId(),
                    new PermanentChoiceContext.LibraryCastSpellTarget(
                            cardToCast, player.getId(), spellEffects, spellType, null, null,
                            sideboardOwnerId),
                    cardToCast, spellEffects, 0, false, validTargets,
                    "Choose a target for " + cardToCast.getName() + ".");
            gameLogService.append(gameData, GameLog.textCardText(
                    playerName + " casts ", cardToCast, " without paying its mana cost — choosing target."));
            return;
        }

        paySideboardRevealOrManaCosts(gameData, player.getId(), cardToCast, true);
        if (pendingEffectType != null) {
            gameData.pendingMayAbilities.removeIf(pma ->
                    pma.effects().stream().anyMatch(pendingEffectType::isInstance));
        }
        sideboard.remove(cardIndex);
        gameData.spendPlayFromOutsideGame(cardToCast.getId());
        StackEntry stackEntry = new StackEntry(
                spellType, cardToCast, player.getId(), cardToCast.getName(),
                spellEffects, 0, (UUID) null, null);
        stackEntry.setOwnerIdOverride(sideboardOwnerId);
        stackEntry.setSourceZone(Zone.OUTSIDE_GAME);
        gameData.stack.add(stackEntry);
        spellCastFinalizer.becomesCast(gameData, SpellCastFinalizer.BecomesCast.of(stackEntry, Zone.OUTSIDE_GAME)
                .logged(GameLog.textCardText(playerName + " casts ", cardToCast, " without paying its mana cost.")));
        inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
    }

    /**
     * Casts {@code card}, outside the game in {@code sideboardOwnerId}'s sideboard, without paying its mana cost
     * through the cast session's outside-game source (CR 608.2g, 118.9); not cast, it stays outside the game, and a
     * card of another player's stays theirs on the stack. An offer of one card among several
     * ({@code pendingEffectType} not null) withdraws the others once its spell is cast. Returns false, casting nothing,
     * for a split card, a card with a cost the session doesn't ask
     * ({@link SpellCastingService#sessionAsksEveryCastCostOfEveryFace}) or a modal double-faced card whose face is a
     * mode of its spell, which the legacy cast makes.
     */
    private boolean castOutsideGameCardThroughSession(GameData gameData, Player player, Card card,
                                                      UUID sideboardOwnerId,
                                                      Class<? extends CardEffect> pendingEffectType) {
        if (!SpellCastingService.sessionAsksEveryCastCostOfEveryFace(card)
                || card.isModalDoubleFaced()
                && card.getSpellEffects().stream().anyMatch(ChooseOneEffect::isCastersModal)) {
            return false;
        }
        CastOfferRounds.propose(gameData, card.getId(), null, null, pendingEffectType == null ? null
                : pending -> pending.effects().stream().anyMatch(pendingEffectType::isInstance));
        castSessionService.castFromSideboard(gameData, player, sideboardOwnerId, card.getId(),
                new CastSource.ResolutionCast(false, false,
                        GameData.ResolutionCastFollowUp.notCastTo(
                                PayFreeCastCostIncreaseEffect.IfNotCast.STAYS_OUTSIDE_GAME, sideboardOwnerId, null),
                        asTheCard(card)).forGeneric(0), false);
        return true;
    }

    /**
     * Checks or pays the cost increases of a free cast from outside the game (CR 601.2f). A reveal-or-pay cost costs
     * nothing more while its caster holds a card to reveal, which is revealed as the spell becomes cast
     * ({@link SpellCastFinalizer}).
     */
    public boolean paySideboardRevealOrManaCosts(GameData gameData, UUID playerId, Card card, boolean pay) {
        int genericCost = Math.max(0, castingCostService.getCastCostModifier(
                gameData, playerId, card, 0, Zone.OUTSIDE_GAME));
        ManaCost cost = new ManaCost("{" + genericCost + "}");
        ManaPool pool = gameData.playerManaPools.get(playerId);
        ManaSpendContext context = ManaSpendRules.contextFor(manaSpendRules, gameData, playerId, pool,
                FreeCastCostIncreaseSupport.freeCast(gameData, playerId, card, false, 0, Zone.OUTSIDE_GAME));
        if (genericCost > 0 && !cost.canPay(pool, context, 0)) return false;
        if (pay && genericCost > 0) {
            cost.pay(pool, context, 0);
        }
        return true;
    }

    /**
     * Handles the "may cast from hand without paying mana cost" choice (e.g. Counterlash).
     * Each eligible card gets its own PendingMayAbility; accepting one removes the rest.
     */
    public void handleMayCastFromHandWithoutPaying(GameData gameData, Player player, boolean accepted,
                                                    PendingMayAbility ability) {
        handleMayCastFromHandWithoutPaying(gameData, player, accepted, ability, true);
    }

    public void handleMayCastFromHandWithoutPaying(GameData gameData, Player player, boolean accepted,
                                                    PendingMayAbility ability, boolean clearOtherOffers) {
        boolean revealCardOnDecline = ability.effects().stream()
                .filter(MayCastFromHandWithoutPayingManaCostEffect.class::isInstance)
                .map(MayCastFromHandWithoutPayingManaCostEffect.class::cast)
                .findFirst()
                .map(MayCastFromHandWithoutPayingManaCostEffect::revealCardOnDecline)
                .orElse(true);
        handleMayCastFromHandWithoutPaying(gameData, player, accepted, ability,
                clearOtherOffers ? MayCastFromHandWithoutPayingManaCostEffect.class : null,
                revealCardOnDecline);
    }

    public void handleMayCastFromHandWithoutPaying(GameData gameData, Player player, boolean accepted,
                                                    PendingMayAbility ability,
                                                    Class<? extends CardEffect> pendingEffectType,
                                                    boolean revealCardOnDecline) {
        handleMayCastFromHandWithoutPaying(gameData, player, accepted, ability, pendingEffectType,
                revealCardOnDecline, Integer.MAX_VALUE);
    }

    /**
     * Casts a card from hand without paying its mana cost. A split card may only cast a half whose
     * mana value is at most {@code maxSpellManaValue}.
     */
    public void handleMayCastFromHandWithoutPaying(GameData gameData, Player player, boolean accepted,
                                                    PendingMayAbility ability,
                                                    Class<? extends CardEffect> pendingEffectType,
                                                    boolean revealCardOnDecline, int maxSpellManaValue) {
        boolean exileInsteadOfGraveyard = ability.effects().stream()
                .filter(MayCastFromHandWithoutPayingManaCostEffect.class::isInstance)
                .map(MayCastFromHandWithoutPayingManaCostEffect.class::cast)
                .map(MayCastFromHandWithoutPayingManaCostEffect::exileInsteadOfGraveyard)
                .findFirst()
                .orElse(false);
        CardEffect afterSuccessfulCastEffect = ability.effects().stream()
                .filter(MayCastFromHandWithoutPayingManaCostEffect.class::isInstance)
                .map(MayCastFromHandWithoutPayingManaCostEffect.class::cast)
                .map(MayCastFromHandWithoutPayingManaCostEffect::afterSuccessfulCastEffect)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
        List<Integer> castableSplitModes = ability.effects().stream()
                .filter(MayCastFromHandWithoutPayingManaCostEffect.class::isInstance)
                .map(MayCastFromHandWithoutPayingManaCostEffect.class::cast)
                .map(MayCastFromHandWithoutPayingManaCostEffect::castableSplitModes)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
        boolean castAsAdventure = ability.effects().stream()
                .filter(MayCastFromHandWithoutPayingManaCostEffect.class::isInstance)
                .map(MayCastFromHandWithoutPayingManaCostEffect.class::cast)
                .anyMatch(MayCastFromHandWithoutPayingManaCostEffect::castAsAdventure);
        handleMayCastFromHandWithoutPaying(gameData, player, accepted, ability, pendingEffectType,
                revealCardOnDecline, exileInsteadOfGraveyard,
                afterSuccessfulCastEffect, maxSpellManaValue, castableSplitModes, castAsAdventure);
    }

    /** Handles The Face of Boe's offer to cast a suspended spell while paying its suspend cost. */
    public void handleMayCastSpellWithSuspendCost(GameData gameData, Player player, boolean accepted,
                                                   PendingMayAbility ability) {
        Card cardToCast = ability.sourceCard();
        List<Card> hand = gameData.playerHands.get(player.getId());
        int cardIndex = hand == null ? -1 : indexOfCard(hand, cardToCast.getId());
        ActivatedAbility suspendAbility = cardToCast.getActivatedAbilities(Zone.HAND).stream()
                .filter(ActivatedAbility::isSuspendsSourceFromHand)
                .filter(suspend -> suspend.getManaCost() != null)
                .findFirst()
                .orElse(null);

        if (!accepted) {
            gameLogService.append(gameData,
                    GameLog.textCardText(player.getUsername() + " declines to cast ", cardToCast, "."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        if (cardIndex < 0 || suspendAbility == null || cardToCast.isCastOnlyFromGraveyard()) {
            gameLogService.append(gameData, GameLog.cardThen(cardToCast,
                    " is no longer available to cast with its suspend cost."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        if (resolutionCastProhibited(gameData, player.getId(), cardToCast)) {
            gameLogService.append(gameData, GameLog.cardThen(cardToCast,
                    " can't be cast right now and remains in hand."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        if (hasNoLegalHandCastTarget(gameData, player.getId(), cardToCast, 0, false)) {
            gameLogService.append(gameData, GameLog.cardThen(cardToCast,
                    " has no legal targets and remains in hand."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        if (castForSuspendCostThroughSession(gameData, player, cardToCast, suspendAbility.getManaCost())) {
            return;
        }
        if (new ManaCost(suspendAbility.getManaCost()).hasX()) {
            gameData.pendingMayAbilities.removeIf(pending -> pending.effects().stream()
                    .anyMatch(effect -> effect.getClass() == MayCastSpellWithSuspendCostFromHandEffect.class));
            beginAlternateCastXChoice(gameData, player, cardToCast, suspendAbility.getManaCost(), "suspend");
            return;
        }

        if (!canPayAsSpellCost(gameData, player.getId(), cardToCast, suspendAbility.getManaCost(), Zone.HAND)) {
            gameLogService.append(gameData, GameLog.cardThen(cardToCast,
                    " cannot be cast with its suspend cost."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        alternativeCostPaymentSupport.payAfterTargets(gameData, cardToCast.getId(), AlternativeCostPayment.mana(
                AlternativeCostPayment.Kind.SPELL_COST, suspendAbility.getManaCost(), 0, 0, Zone.HAND));

        gameData.pendingMayAbilities.removeIf(pending -> pending.effects().stream()
                .anyMatch(effect -> effect.getClass() == MayCastSpellWithSuspendCostFromHandEffect.class));
        hand.remove(cardIndex);
        castCardFromHandPayingAlternateCost(gameData, player, cardToCast,
                suspendAbility.getManaCost(), "suspend", 0, false, Zone.HAND);
    }

    /**
     * Casts {@code card}, in {@code player}'s hand, for its suspend cost {@code suspendCost} through the cast session
     * (The Face of Boe, CR 118.9); not cast, it stays in the hand. The other cards offered are withdrawn once its spell
     * is cast. Returns false, casting nothing, for a suspend cost with {X} (the session casts for a price with X 0,
     * CR 107.3b), a card with a cost the session doesn't ask
     * ({@link SpellCastingService#sessionAsksEveryCastCostOfEveryFace}), a modal double-faced card whose face is a mode
     * of its spell, or one whose additional costs can't be paid, which the legacy cast makes or logs.
     */
    private boolean castForSuspendCostThroughSession(GameData gameData, Player player, Card card,
                                                     String suspendCost) {
        if (new ManaCost(suspendCost).hasX()
                || !SpellCastingService.sessionAsksEveryCastCostOfEveryFace(card)
                || card.isModalDoubleFaced()
                && card.getSpellEffects().stream().anyMatch(ChooseOneEffect::isCastersModal)
                || !additionalSpellCostService.satisfiable(gameData, player.getId(), card)) {
            return false;
        }
        CastOfferRounds.propose(gameData, card.getId(), null, null, pending -> pending.effects().stream()
                .anyMatch(effect -> effect.getClass() == MayCastSpellWithSuspendCostFromHandEffect.class));
        castSessionService.castFromHand(gameData, player, player.getId(), card.getId(),
                new CastSource.ResolutionCast(false, false,
                        GameData.ResolutionCastFollowUp.notCastTo(PayFreeCastCostIncreaseEffect.IfNotCast.HAND,
                                player.getId(), null), asTheCard(card))
                        .forManaCost(suspendCost), false);
        return true;
    }

    /**
     * The faces a cast of {@code card} as itself may be: a split card's halves, each judged alone (CR 709.3a), or both
     * halves fused, which only a cast from its caster's own hand may be (CR 702.102a); any other card as itself.
     */
    private static java.util.Set<SpellFace> asTheCard(Card card) {
        return SplitCardCastSupport.isSplitCard(card)
                ? java.util.EnumSet.of(SpellFace.CARD, SpellFace.FIRST_HALF, SpellFace.SECOND_HALF)
                : java.util.EnumSet.of(SpellFace.CARD);
    }

    /**
     * Casts {@code card}, {@code player}'s commander in their command zone, without paying its mana cost through the
     * cast session's command-zone source (CR 608.2g, 118.9); the commander tax is still paid (CR 903.8), and not cast,
     * it stays in the command zone. Once its spell is cast, the other offers {@code pendingEffectType} makes (one for
     * each commander) are withdrawn. Returns false, casting nothing, for a card with a cost the session doesn't ask
     * ({@link SpellCastingService#sessionAsksEveryCastCostOfEveryFace}) or a modal double-faced card whose face is a
     * mode of its spell, which the legacy cast makes.
     */
    public boolean castCommanderThroughSession(GameData gameData, Player player, Card card,
                                               Class<? extends CardEffect> pendingEffectType) {
        if (!SpellCastingService.sessionAsksEveryCastCostOfEveryFace(card)
                || card.isModalDoubleFaced()
                && card.getSpellEffects().stream().anyMatch(ChooseOneEffect::isCastersModal)) {
            return false;
        }
        CastOfferRounds.propose(gameData, card.getId(), null, null,
                pending -> pending.effects().stream().anyMatch(pendingEffectType::isInstance));
        castSessionService.castFromCommandZone(gameData, player, card.getId(),
                new CastSource.ResolutionCast(false, false,
                        GameData.ResolutionCastFollowUp.notCastTo(
                                PayFreeCastCostIncreaseEffect.IfNotCast.STAYS_IN_COMMAND_ZONE, player.getId(), null),
                        asTheCard(card)).forGeneric(0), false);
        return true;
    }

    /** Casts an accepted commander-zone offer without paying its mana cost. */
    public void castCardFromCommandZoneWithoutPaying(GameData gameData, Player player, Card card) {
        castCardFromHandPayingAlternateCost(gameData, player, card, null, null, 0, false, Zone.COMMAND);
    }

    /**
     * Casts {@code card}, in {@code player}'s hand ({@code fromHand}) or graveyard, through the cast session by paying
     * life equal to its mana value rather than its mana cost (CR 118.9, 107.3b: its X is 0), as the effect that allows
     * it resolves (CR 608.2g); not cast, it stays where it is. Returns false, casting nothing, for a card with a cost
     * the session doesn't ask ({@link SpellCastingService#sessionAsksEveryCastCostOfEveryFace}), a modal double-faced
     * card whose face is a mode of its spell, or one whose additional costs can't be paid, which the legacy cast makes
     * or logs.
     */
    private boolean castForLifeThroughSession(GameData gameData, Player player, Card card, boolean fromHand) {
        if (!SpellCastingService.sessionAsksEveryCastCostOfEveryFace(card)
                || card.isModalDoubleFaced()
                && card.getSpellEffects().stream().anyMatch(ChooseOneEffect::isCastersModal)
                || !additionalSpellCostService.satisfiable(gameData, player.getId(), card)) {
            return false;
        }
        CastSource.ResolutionCast resolution = new CastSource.ResolutionCast(false, false,
                GameData.ResolutionCastFollowUp.notCastTo(fromHand ? PayFreeCastCostIncreaseEffect.IfNotCast.HAND
                        : PayFreeCastCostIncreaseEffect.IfNotCast.STAYS_IN_GRAVEYARD, player.getId(), null),
                asTheCard(card)).forLifeEqualToManaValue();
        if (fromHand) {
            castSessionService.castFromHand(gameData, player, player.getId(), card.getId(), resolution, false);
        } else {
            castSessionService.castFromGraveyard(gameData, player, player.getId(), card.getId(), resolution, false);
        }
        return true;
    }

    public void handleMayCastArtifactFromHandOrGraveyardByPayingLifeEqualToManaValue(
            GameData gameData, Player player, boolean accepted, PendingMayAbility ability) {
        Card cardToCast = ability.sourceCard();
        if (!accepted) {
            gameLogService.append(gameData, GameLog.textCardText(
                    player.getUsername() + " declines to cast ", cardToCast, "."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        if (resolutionCastProhibited(gameData, player.getId(), cardToCast)) {
            gameLogService.append(gameData, GameLog.cardThen(cardToCast, " can't be cast right now."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        List<Card> hand = gameData.playerHands.get(player.getId());
        int handIndex = hand == null ? -1 : indexOfCard(hand, cardToCast.getId());
        if (handIndex >= 0) {
            if (!isEligibleArtifact(gameData, player.getId(), cardToCast) || !canPayManaValueLife(gameData, player, cardToCast)) {
                gameLogService.append(gameData, GameLog.cardThen(cardToCast,
                        " can't be cast by paying life equal to its mana value."));
                inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
                return;
            }
            if (castForLifeThroughSession(gameData, player, cardToCast, true)) {
                return;
            }

            if (hasNoLegalHandCastTarget(gameData, player.getId(), cardToCast, 0, false)) {
                gameLogService.append(gameData, GameLog.cardThen(cardToCast,
                        " has no valid targets and remains in hand."));
                inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
                return;
            }
            if (!choosesTargetsAsCast(gameData, cardToCast, player.getId(), 0, false)
                    && askCastLifeCostFirst(gameData, player, gameData.manaValueOf(cardToCast),
                    new GameData.MayPaymentReplay(player, ability))) {
                return;
            }
            if (!artifactLifeCastManaTaxesPayable(gameData, player, cardToCast, Zone.HAND)) return;
            hand.remove(handIndex);
            alternativeCostPaymentSupport.payAfterTargets(gameData, cardToCast.getId(), artifactLifeCastPayment(
                    gameData, cardToCast, Zone.HAND));
            castCardFromHandPayingAlternateCost(gameData, player, cardToCast,
                    gameData.manaValueOf(cardToCast) + " life", "mana value");
            return;
        }

        Card graveyardCard = gameQueryService.findCardInGraveyardById(gameData, cardToCast.getId());
        UUID graveyardOwnerId = graveyardCard == null
                ? null : gameQueryService.findGraveyardOwnerById(gameData, cardToCast.getId());
        if (graveyardCard == null || !player.getId().equals(graveyardOwnerId)
                || !isEligibleArtifact(gameData, player.getId(), graveyardCard)
                || !canPayManaValueLife(gameData, player, graveyardCard)
                || !gameQueryService.canCastSpellFromZone(gameData, graveyardCard, Zone.GRAVEYARD, player.getId())) {
            gameLogService.append(gameData, GameLog.cardThen(cardToCast,
                    " can't be cast by paying life equal to its mana value."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        if (castForLifeThroughSession(gameData, player, graveyardCard, false)) {
            return;
        }
        // An artifact Aura spell targets what it enchants (CR 303.4a), chosen as the hand cast chooses it (CR 601.2c).
        List<CardEffect> graveyardSpellEffects = handCastSpellEffects(graveyardCard);
        List<UUID> validTargets = handCastTargets(gameData, graveyardCard, graveyardSpellEffects, player.getId(), 0,
                false);
        if (validTargets != null && validTargets.isEmpty()) {
            gameLogService.append(gameData, GameLog.cardThen(graveyardCard,
                    " has no valid targets and remains in the graveyard."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        if (validTargets == null && askCastLifeCostFirst(gameData, player, gameData.manaValueOf(graveyardCard),
                new GameData.MayPaymentReplay(player, ability))) {
            return;
        }
        if (!artifactLifeCastManaTaxesPayable(gameData, player, graveyardCard, Zone.GRAVEYARD)) return;
        AlternativeCostPayment lifeCastPayment = artifactLifeCastPayment(gameData, graveyardCard, Zone.GRAVEYARD);
        permanentRemovalService.removeCardFromGraveyardById(gameData, graveyardCard.getId());

        if (validTargets != null) {
            // Its mana cost is replaced by life, paid with its cost increases once its target is chosen (CR 601.2c,
            // 601.2h); completing the cast pays nothing more.
            alternativeCostPaymentSupport.payAfterTargets(gameData, graveyardCard.getId(), lifeCastPayment);
            freeCastTargetSupport.begin(gameData, player.getId(),
                    new PermanentChoiceContext.GraveyardCastSpellTarget(graveyardCard, player.getId(),
                            graveyardSpellEffects, mapCardTypeToSpellType(graveyardCard), false, true,
                            graveyardOwnerId),
                    graveyardCard, graveyardSpellEffects, 0, false, validTargets,
                    "Choose a target for " + graveyardCard.getName() + ".");
            gameLogService.append(gameData, GameLog.textCardText(player.getUsername() + " casts ", graveyardCard,
                    " from the graveyard by paying " + gameData.manaValueOf(graveyardCard)
                            + " life — choosing target."));
            return;
        }

        alternativeCostPaymentSupport.payAfterTargets(gameData, graveyardCard.getId(), lifeCastPayment);
        if (alternativeCostPaymentSupport.pay(gameData, player.getId(), graveyardCard, null).status()
                == AlternativeCostPaymentSupport.Status.UNPAYABLE) {
            graveyardService.addCardToGraveyard(gameData, graveyardOwnerId, graveyardCard);
            gameLogService.append(gameData, GameLog.cardThen(graveyardCard,
                    " cannot be cast because its additional mana cost cannot be paid."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        StackEntry stackEntry = new StackEntry(
                mapCardTypeToSpellType(graveyardCard),
                graveyardCard,
                player.getId(),
                graveyardCard.getName(),
                List.of(),
                0,
                (UUID) null,
                null);
        stackEntry.setSourceZone(Zone.GRAVEYARD);
        stackEntry.setOwnerIdOverride(graveyardOwnerId);
        gameData.stack.add(stackEntry);
        spellCastFinalizer.becomesCast(gameData, SpellCastFinalizer.BecomesCast.of(stackEntry, Zone.GRAVEYARD)
                .logged(GameLog.textCardText(player.getUsername() + " casts ", graveyardCard,
                        " from the graveyard by paying " + gameData.manaValueOf(graveyardCard) + " life.")));
        inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
    }

    private boolean isEligibleArtifact(GameData gameData, UUID playerId, Card card) {
        return gameQueryService.cardHasType(card, CardType.ARTIFACT, gameData, playerId)
                && !gameQueryService.cardHasType(card, CardType.LAND, gameData, playerId);
    }

    private boolean canPayManaValueLife(GameData gameData, Player player, Card card) {
        return gameData.getLife(player.getId()) >= gameData.manaValueOf(card)
                && gameQueryService.canPlayerLoseLife(gameData, player.getId())
                && gameQueryService.canPayLifeForCosts(gameData);
    }

    /**
     * Whether the cost increases of an artifact cast for life equal to its mana value can be paid (its mana cost is
     * replaced by the life, CR 118.9d); logs and moves on when they can't.
     */
    private boolean artifactLifeCastManaTaxesPayable(GameData gameData, Player player, Card card, Zone sourceZone) {
        if (canPayAsSpellCost(gameData, player.getId(), card, "{0}", sourceZone)) {
            return true;
        }
        gameLogService.append(gameData, GameLog.cardThen(card, " cannot be cast because its additional mana cost cannot be paid."));
        inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
        return false;
    }

    /** What an artifact cast for life equal to its mana value pays: that life and its cost increases. */
    private static AlternativeCostPayment artifactLifeCastPayment(GameData gameData, Card card, Zone sourceZone) {
        return AlternativeCostPayment.mana(AlternativeCostPayment.Kind.SPELL_COST, "{0}", 0, 0, sourceZone)
                .withLife(gameData.manaValueOf(card), card.getName() + "'s alternate cost");
    }

    /**
     * Whether the caster's pool pays {@code manaCost} as {@code card}'s mana cost cast from {@code zone}, with the
     * cost changes that cast gets (CR 601.2f).
     */
    private boolean canPayAsSpellCost(GameData gameData, UUID playerId, Card card, String manaCost, Zone zone) {
        ManaPool pool = gameData.playerManaPools.get(playerId);
        int modifier = castingCostService.getCastCostModifier(gameData, playerId, card, 0, zone);
        return pool != null && new ManaCost(manaCost).canPay(pool, spellContext(gameData, playerId, pool, card, zone),
                0, modifier);
    }

    /**
     * Casting {@code card} for the alternative cost {@code costLabel} names, as an X announcement for it pays: from
     * exile for its madness cost (CR 702.35a), otherwise from hand (a miracle, CR 702.94a).
     */
    public static ManaPaidFor.Spell alternateCastPaidFor(GameData gameData, UUID playerId, Card card,
                                                         String costLabel) {
        return new ManaPaidFor.Spell(card).withCast(ManaSpendRules.castFacts(gameData, playerId,
                "madness".equals(costLabel) ? Zone.EXILE : Zone.HAND));
    }

    /**
     * {@code playerId}'s payment from {@code pool} for casting {@code card} from {@code zone}: exile for a madness
     * cast (CR 702.35a), the hand for a miracle (CR 702.94a).
     */
    private ManaSpendContext spellContext(GameData gameData, UUID playerId, ManaPool pool, Card card, Zone zone) {
        return ManaSpendRules.contextFor(manaSpendRules, gameData, playerId, pool,
                new ManaPaidFor.Spell(card).withCast(ManaSpendRules.castFacts(gameData, playerId, zone)));
    }

    /**
     * Whether a hand cast of {@code card} for an alternative cost chooses targets as it is cast (CR 601.2c), so its
     * payment, which follows them (CR 601.2h), is made by its target choice's completion.
     */
    private boolean choosesTargetsAsCast(GameData gameData, Card card, UUID playerId, int xValue,
                                         boolean castForMadnessCost) {
        List<CardEffect> spellEffects = handCastSpellEffects(card);
        return xValue > 0 && xScaledGraveyardReturn(spellEffects) != null
                || handCastTargets(gameData, card, spellEffects, playerId, xValue, castForMadnessCost) != null;
    }

    private void handleMayCastFromHandWithoutPaying(GameData gameData, Player player, boolean accepted,
                                                     PendingMayAbility ability,
                                                     Class<? extends CardEffect> pendingEffectType,
                                                     boolean revealCardOnDecline,
                                                     boolean exileInsteadOfGraveyard,
                                                     CardEffect afterSuccessfulCastEffect,
                                                     int maxSpellManaValue,
                                                     List<Integer> castableSplitModes,
                                                     boolean castAsAdventure) {
        Card physicalCard = ability.sourceCard();
        // CR 716.3b: cast as an Adventure, the spell has only its Adventure's characteristics.
        Card cardToCast = castAsAdventure && physicalCard.getBackFaceCard() != null
                ? physicalCard.createRuntimeCopyWithFace(physicalCard.getBackFaceCard())
                : physicalCard;
        String playerName = player.getUsername();

        if (!accepted) {
            queueDeclineEffect(gameData, ability);
            if (revealCardOnDecline) {
                gameLogService.append(gameData,
                        GameLog.textCardText(playerName + " declines to cast ", cardToCast, "."));
                log.info("Game {} - {} declines to cast {} from hand", gameData.id,
                        playerName, cardToCast.getName());
            } else {
                gameLogService.append(gameData,
                        GameLog.text(playerName + " declines to cast the chosen card."));
                log.info("Game {} - {} declines to cast the chosen card from hand", gameData.id,
                        playerName);
            }
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        // Verify the card is still in hand. Mindclaw Shaman casts from the targeted player's hand,
        // so the card is not necessarily in the choosing player's own hand.
        List<Card> hand = null;
        int cardIndex = -1;
        for (List<Card> candidate : gameData.playerHands.values()) {
            for (int i = 0; i < candidate.size(); i++) {
                if (candidate.get(i).getId().equals(cardToCast.getId())) {
                    hand = candidate;
                    cardIndex = i;
                    break;
                }
            }
            if (cardIndex != -1) break;
        }

        if (cardIndex == -1) {
            queueDeclineEffect(gameData, ability);
            gameLogService.append(gameData, GameLog.cardThen(cardToCast, " is no longer in hand."));
            log.info("Game {} - {} no longer in hand for cast-from-hand", gameData.id, cardToCast.getName());
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        if (cardToCast.getOwnerId() == null) {
            for (Map.Entry<UUID, List<Card>> handEntry : gameData.playerHands.entrySet()) {
                if (handEntry.getValue() == hand) {
                    cardToCast.setOwnerId(handEntry.getKey());
                    break;
                }
            }
        }
        // Offered as its modal double-faced back face, the card is cast as a copy of it with that face up; the card
        // itself moves to the stack and leaves it with its front face up (CR 712.8c, 712.6a).
        Card handCard = hand.get(cardIndex);
        Card modalDoubleFacedCard = !castAsAdventure && handCard != cardToCast && handCard.isModalDoubleFaced()
                ? handCard : null;

        if (cardToCast.hasType(CardType.LAND)) {
            queueDeclineEffect(gameData, ability);
            gameLogService.append(gameData, GameLog.text(playerName + " cannot cast a land card."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        if (cardToCast.isCastOnlyFromGraveyard()) {
            queueDeclineEffect(gameData, ability);
            gameLogService.append(gameData, GameLog.cardThen(cardToCast,
                    " cannot be cast from hand."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        if (!additionalSpellCostService.satisfiableWithoutManaCost(gameData, player.getId(), cardToCast)) {
            queueDeclineEffect(gameData, ability);
            gameLogService.append(gameData, GameLog.text(playerName
                    + " cannot cast the chosen card because its additional cost cannot be paid."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        boolean splitCard = SplitCardCastSupport.isSplitCard(cardToCast);
        if (!splitCard && (!choosesUpToZeroGraveyardTargets(cardToCast)
                && (EffectResolution.needsTarget(cardToCast) || EffectResolution.needsSpellTarget(cardToCast))
                && buildValidSpellTargets(gameData, cardToCast, cardToCast.getCastingCostsAndSpellEffects(),
                player.getId(), 0, false).isEmpty()
                || hasNoLegalHandCastTarget(gameData, player.getId(), cardToCast, 0, false))) {
            queueDeclineEffect(gameData, ability);
            gameLogService.append(gameData, GameLog.cardThen(cardToCast,
                    " has no legal targets and remains in hand."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        if (resolutionCastProhibited(gameData, player.getId(), cardToCast)) {
            queueDeclineEffect(gameData, ability);
            gameLogService.append(gameData, GameLog.cardThen(cardToCast,
                    " can't be cast right now and remains in hand."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        if (!castingPermissionService.canCastWithCastCondition(gameData, player.getId(), cardToCast)) {
            queueDeclineEffect(gameData, ability);
            gameLogService.append(gameData, GameLog.cardThen(cardToCast,
                    " can't be cast right now and remains in hand."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        int baseGenericCost = handOfferBaseGenericCost(ability);
        if (castHandOfferThroughSession(gameData, player, ability, hand, handCard, exileInsteadOfGraveyard,
                afterSuccessfulCastEffect, castAsAdventure, modalDoubleFacedCard != null, pendingEffectType,
                baseGenericCost, maxSpellManaValue, castableSplitModes)) {
            return;
        }
        // A spell that chooses targets pays once they are chosen (CR 601.2c, 601.2h): its {N} or its cost increases,
        // from the pool or after a question during which the caster may activate mana abilities (CR 601.2g), are left
        // for its target choice.
        boolean paysAfterTargets = !splitCard && choosesTargetsAsCast(gameData, cardToCast, player.getId(), 0, false);
        if (paysAfterTargets) {
            if (freeCastCostIncreaseSupport.payOrDefer(gameData, player.getId(), cardToCast, cardToCast.getId(),
                    Zone.HAND, new PayFreeCastCostIncreaseEffect.HandOfferCast(ability, baseGenericCost))
                    == FreeCastCostIncreaseSupport.Payment.UNPAYABLE) {
                gameLogService.append(gameData, GameLog.cardThen(cardToCast,
                        " can't be cast: its cost can't be paid."));
                endDeclinedHandOffer(gameData, ability);
                return;
            }
        } else if (baseGenericCost > 0 && !splitCard) {
            // "By paying {N} rather than paying its mana cost" (CR 118.9): {N} with the spell's cost increases, less
            // its reductions (CR 118.9d, 601.2f), paid from the pool or after a question during which the caster may
            // activate mana abilities (CR 601.2g); the question's answer answers this offer again. A split card pays
            // for the half it casts as that half is cast (CR 709.3a).
            FreeCastCostIncreaseSupport.Payment payment = freeCastCostIncreaseSupport.payOrAsk(gameData,
                    player.getId(), cardToCast, cardToCast.getId(), Zone.HAND,
                    new PayFreeCastCostIncreaseEffect.HandOfferCast(ability, baseGenericCost));
            if (payment == FreeCastCostIncreaseSupport.Payment.ASKED) {
                return;
            }
            if (payment == FreeCastCostIncreaseSupport.Payment.UNPAYABLE) {
                queueDeclineEffect(gameData, ability);
                gameLogService.append(gameData, GameLog.cardThen(cardToCast,
                        " can't be cast: its cost can't be paid."));
                inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
                return;
            }
        } else if (baseGenericCost == 0 && !splitCard) {
            // Casting without paying the mana cost is an alternative cost, so cost increases still apply. A split
            // card pays them for the half it casts as that half is cast.
            Card taxPayment = cardToCast.createRuntimeCopy();
            taxPayment.setManaCost("{0}");
            try {
                spellCastingService.paySpellManaCost(gameData, player.getId(), taxPayment, 0, List.of());
            } catch (IllegalArgumentException | IllegalStateException exception) {
                queueDeclineEffect(gameData, ability);
                gameLogService.append(gameData, GameLog.cardThen(cardToCast,
                        " cannot be cast because its additional mana cost cannot be paid."));
                inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
                return;
            }
        }

        proposeHandOfferRound(gameData, ability, physicalCard, pendingEffectType);

        if (splitCard) {
            List<Card> sourceHand = hand;
            UUID handOwnerId = gameData.playerHands.entrySet().stream()
                    .filter(entry -> entry.getValue() == sourceHand)
                    .map(Map.Entry::getKey)
                    .findFirst()
                    .orElse(player.getId());
            hand.remove(cardIndex);
            if (splitCardCastSupport.begin(gameData, new SplitCardCast(
                    player.getId(), cardToCast, Zone.HAND, cardIndex, handOwnerId, exileInsteadOfGraveyard,
                    maxSpellManaValue, afterSuccessfulCastEffect, ability.sourcePermanentId())
                    .limitedToModes(castableSplitModes).payingRatherThanManaCost(baseGenericCost))) {
                return;
            }
            CastOfferRounds.forget(gameData, physicalCard.getId());
            queueDeclineEffect(gameData, ability);
            gameLogService.append(gameData, GameLog.cardThen(cardToCast,
                    " has no half that can be cast and remains in hand."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        // Remove from hand and cast
        hand.remove(cardIndex);
        castCardFromHandPayingAlternateCost(gameData, player, cardToCast,
                baseGenericCost > 0 ? "{" + baseGenericCost + "}" : null, null, 0,
                exileInsteadOfGraveyard, Zone.HAND,
                hasSiblingChoiceGroupOffers(gameData, ability) ? null : declineEffect(ability),
                ability.sourcePermanentId(), afterSuccessfulCastEffect,
                castAsAdventure ? physicalCard : null, modalDoubleFacedCard);
    }

    /**
     * The offers of {@code ability}'s choice group (its round's graveyard and exiled cards included) stay, and an
     * "up to N" / "any number" round's next round waits, until the spell is cast (CR 601.2, 608.2g). An offer made alone
     * withdraws every other may-cast-from-hand offer ({@code pendingEffectType}: only one spell is cast), also once it
     * is cast.
     */
    private static void proposeHandOfferRound(GameData gameData, PendingMayAbility ability, Card physicalCard,
                                              Class<? extends CardEffect> pendingEffectType) {
        UUID choiceGroupId = handOfferChoiceGroupId(ability);
        CastOfferRounds.propose(gameData, physicalCard.getId(), choiceGroupId, ability.effects().stream()
                        .filter(MayCastFromHandWithoutPayingManaCostEffect.class::isInstance)
                        .map(MayCastFromHandWithoutPayingManaCostEffect.class::cast)
                        .map(MayCastFromHandWithoutPayingManaCostEffect::nextOffers)
                        .filter(Objects::nonNull)
                        .findFirst()
                        .orElse(null),
                choiceGroupId == null && pendingEffectType != null
                        ? pma -> pma.effects().stream().anyMatch(pendingEffectType::isInstance) : null);
    }

    /**
     * Casts the card {@code handCard} of {@code hand} that a may-cast-from-hand offer was accepted for through the cast
     * session (CR 608.2g), as the face the offer names (its Adventure, its modal double-faced back face, else the card,
     * CR 716.3a, 712.8c), without paying its mana cost or by paying {@code baseGenericCost} rather than it (CR 118.9).
     * Not cast, it stays in the hand (named in the log: it was announced, CR 601.2a) or the offer's "if you don't"
     * follows unless another offer of its choice group is still pending; cast, its "if you do" follows. A split card is
     * cast as one of {@code castableSplitModes} (any when null), a half within {@code maxSpellManaValue} judged alone
     * (CR 709.3a) or both halves fused (CR 702.102a). Returns false, casting nothing, for a spell exiled instead of put
     * into a graveyard, a card with a cost
     * the session doesn't ask ({@link SpellCastingService#sessionAsksEveryCastCostOfEveryFace}) or a modal
     * double-faced card whose face is a mode of its spell, which the legacy cast makes.
     */
    private boolean castHandOfferThroughSession(GameData gameData, Player player, PendingMayAbility ability,
                                                List<Card> hand, Card handCard,
                                                boolean exileInsteadOfGraveyard, CardEffect afterSuccessfulCastEffect,
                                                boolean castAsAdventure, boolean castAsModalBackFace,
                                                Class<? extends CardEffect> pendingEffectType, int baseGenericCost,
                                                int maxSpellManaValue, List<Integer> castableSplitModes) {
        if (exileInsteadOfGraveyard || !SpellCastingService.sessionAsksEveryCastCostOfEveryFace(handCard)
                || handCard.isModalDoubleFaced()
                && handCard.getSpellEffects().stream().anyMatch(ChooseOneEffect::isCastersModal)) {
            return false;
        }
        UUID handOwnerId = gameData.playerHands.entrySet().stream()
                .filter(entry -> entry.getValue() == hand)
                .map(Map.Entry::getKey)
                .findFirst()
                .orElse(player.getId());
        SpellFace face = castAsAdventure ? SpellFace.ADVENTURE
                : castAsModalBackFace ? SpellFace.BACK_FACE : SpellFace.CARD;
        java.util.Set<SpellFace> faces = java.util.EnumSet.of(face);
        if (face == SpellFace.CARD && SplitCardCastSupport.isSplitCard(handCard)) {
            faces.clear();
            for (int mode = 0; mode <= handCard.getSplitHalves().size(); mode++) {
                SpellFace splitFace = com.github.laxika.magicalvibes.service.spell.CastAnnouncer.splitFace(handCard,
                        mode);
                if ((castableSplitModes == null || castableSplitModes.contains(mode)) && gameData.manaValueOf(
                        com.github.laxika.magicalvibes.service.spell.CastAnnouncer.characteristics(handCard,
                                splitFace)) <= maxSpellManaValue) {
                    faces.add(splitFace);
                }
            }
            if (faces.isEmpty()) {
                return false;
            }
        }
        proposeHandOfferRound(gameData, ability, handCard, pendingEffectType);
        CardEffect ifNotCast = hasSiblingChoiceGroupOffers(gameData, ability) ? null : declineEffect(ability);
        GameData.ResolutionCastFollowUp followUp = ifNotCast != null
                ? GameData.ResolutionCastFollowUp.ifNotCast(ifNotCast)
                : GameData.ResolutionCastFollowUp.notCastTo(PayFreeCastCostIncreaseEffect.IfNotCast.HAND,
                        handOwnerId, null);
        castSessionService.castFromHand(gameData, player, handOwnerId, handCard.getId(),
                new CastSource.ResolutionCast(false, false,
                        followUp.withAfterSuccessfulCast(afterSuccessfulCastEffect, ability.sourcePermanentId()),
                        faces).forGeneric(baseGenericCost), false);
        return true;
    }

    /**
     * The generic mana a may-cast-from-hand offer casts its card for rather than its mana cost ("by paying {2}",
     * CR 118.9); 0 for a cast without paying its mana cost.
     */
    private static int handOfferBaseGenericCost(PendingMayAbility ability) {
        return ability.effects().stream()
                .filter(MayCastFromHandWithoutPayingManaCostEffect.class::isInstance)
                .map(MayCastFromHandWithoutPayingManaCostEffect.class::cast)
                .mapToInt(MayCastFromHandWithoutPayingManaCostEffect::baseGenericCost)
                .max().orElse(0);
    }

    /**
     * Answers the payment question of a hand offer cast for generic mana rather than its mana cost
     * ({@link PayFreeCastCostIncreaseEffect.HandOfferCast}): the offer is answered again, accepted when the payment was
     * made (its mana now in the pool) and declined otherwise; the card is still in the hand either way. The decline
     * is logged unless {@code uncastReported}: the card's not being cast is logged already.
     */
    public void resumeHandOfferAfterCostDecision(GameData gameData, Player player,
                                                 PayFreeCastCostIncreaseEffect.HandOfferCast paused, boolean paid,
                                                 boolean uncastReported) {
        if (!paid && uncastReported) {
            endDeclinedHandOffer(gameData, paused.ability());
            return;
        }
        handleMayCastFromHandWithoutPaying(gameData, player, paid, paused.ability());
    }

    /**
     * The {N} of a hand offer's cast, asked once its targets were chosen
     * ({@link PayFreeCastCostIncreaseEffect.AfterTargets}), wasn't paid: the cast can't be completed, so the card is
     * back in the hand it was cast from (CR 734.1) and the offer is answered as declined, logged unless
     * {@code uncastReported}.
     */
    public void declineHandOfferAfterTargets(GameData gameData, Player player,
                                             PayFreeCastCostIncreaseEffect.HandOfferCast paused,
                                             PermanentChoiceContext.HandCastSpellTarget targetChoice,
                                             boolean uncastReported) {
        Card physical = targetChoice.physicalCard();
        returnFailedHandCastCard(gameData, physical.getOwnerId() != null ? physical.getOwnerId()
                : targetChoice.controllerId(), physical);
        resumeHandOfferAfterCostDecision(gameData, player, paused, false, uncastReported);
    }

    /** Ends a may-cast-from-hand offer whose card isn't cast: its "if you don't" effect follows, if it has one. */
    private void endDeclinedHandOffer(GameData gameData, PendingMayAbility ability) {
        queueDeclineEffect(gameData, ability);
        inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
    }

    private void queueDeclineEffect(GameData gameData, PendingMayAbility ability) {
        if (hasSiblingChoiceGroupOffers(gameData, ability)) {
            return;
        }
        CardEffect declineEffect = declineEffect(ability);
        if (declineEffect != null) {
            queueEffectAfterMayChoice(gameData, declineEffect);
        }
    }

    /**
     * True when another offer from the same cast-from-hand choice group is still pending. The
     * decline effect ("if you don't, ...") applies only once every offer in the group is declined.
     */
    private boolean hasSiblingChoiceGroupOffers(GameData gameData, PendingMayAbility ability) {
        UUID choiceGroupId = handOfferChoiceGroupId(ability);
        return choiceGroupId != null && gameData.pendingMayAbilities.stream()
                .anyMatch(pending -> pending.offersCastInChoiceGroup(choiceGroupId));
    }

    /** The choice group of a may-cast-from-hand offer, or {@code null} for an offer made alone. */
    private static UUID handOfferChoiceGroupId(PendingMayAbility ability) {
        return ability.effects().stream()
                .filter(MayCastFromHandWithoutPayingManaCostEffect.class::isInstance)
                .map(MayCastFromHandWithoutPayingManaCostEffect.class::cast)
                .map(MayCastFromHandWithoutPayingManaCostEffect::choiceGroupId)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
    }

    private CardEffect declineEffect(PendingMayAbility ability) {
        return ability.effects().stream()
                .filter(MayCastFromHandWithoutPayingManaCostEffect.class::isInstance)
                .map(MayCastFromHandWithoutPayingManaCostEffect.class::cast)
                .map(MayCastFromHandWithoutPayingManaCostEffect::declineEffect)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
    }

    private void queueEffectAfterMayChoice(GameData gameData, CardEffect effect) {
        if (effect != null) {
            StackEntry pendingEntry = gameData.pendingEffectResolutionEntry;
            if (pendingEntry != null) {
                pendingEntry.insertEffectsToResolve(gameData.pendingEffectResolutionIndex, List.of(effect));
            }
        }
    }

    /**
     * Undoes a cast from a hand that turned out illegal (no legal target, a target gone as it is chosen): the game
     * returns to before the cast was proposed, so {@code physicalCard} is back in {@code ownerId}'s hand as the same
     * object (CR 601.2, 734.1), and the offer it was accepted from is no longer proposed.
     */
    static void returnFailedHandCastCard(GameData gameData, UUID ownerId, Card physicalCard) {
        gameData.playerHands.computeIfAbsent(ownerId, ignored -> new ArrayList<>()).add(physicalCard);
        CastOfferRounds.forget(gameData, physicalCard.getId());
    }

    /**
     * A spell cast from another player's hand (Extract Brain, Mindclaw Shaman) records its owner, so a permanent it
     * becomes stays with the player it entered under (CR 110.2) and its card goes to its owner's zones (CR 400.3).
     */
    static void keepOwnerOfForeignHandCard(GameData gameData, StackEntry entry) {
        UUID ownerId = gameData.ownerOf(entry.getPhysicalCard());
        if (ownerId != null && !ownerId.equals(entry.getControllerId()) && gameData.playerIds.contains(ownerId)) {
            entry.setOwnerIdOverride(ownerId);
        }
    }

    private void castCardFromHandWithoutPaying(GameData gameData, Player player, Card card,
                                               boolean exileInsteadOfGraveyard) {
        castCardFromHandWithoutPaying(gameData, player, card, exileInsteadOfGraveyard, null);
    }

    private void castCardFromHandWithoutPaying(GameData gameData, Player player, Card card,
                                               boolean exileInsteadOfGraveyard,
                                               CardEffect noCastEffect) {
        castCardFromHandPayingAlternateCost(gameData, player, card, null, null, 0,
                exileInsteadOfGraveyard, Zone.HAND, noCastEffect);
    }

    private void castCardFromHandWithoutPaying(GameData gameData, Player player, Card card,
                                                boolean exileInsteadOfGraveyard,
                                                UUID sourcePermanentId,
                                                CardEffect afterSuccessfulCastEffect) {
        castCardFromHandPayingAlternateCost(gameData, player, card, null, null, 0,
                exileInsteadOfGraveyard, Zone.HAND, sourcePermanentId, afterSuccessfulCastEffect);
    }

    private void castCardFromHandWithoutPaying(GameData gameData, Player player, Card card,
                                                boolean exileInsteadOfGraveyard,
                                                CardEffect noCastEffect, UUID sourcePermanentId,
                                                CardEffect afterSuccessfulCastEffect) {
        castCardFromHandPayingAlternateCost(gameData, player, card, null, null, 0,
                exileInsteadOfGraveyard, Zone.HAND, noCastEffect,
                sourcePermanentId, afterSuccessfulCastEffect);
    }

    /** Whether a hand cast of {@code card} is a permanent spell, whose effects wait for it to enter the battlefield. */
    private static boolean isHandCastPermanentSpell(Card card) {
        return card.hasType(CardType.CREATURE)
                || card.hasType(CardType.ARTIFACT)
                || card.hasType(CardType.ENCHANTMENT)
                || card.hasType(CardType.PLANESWALKER);
    }

    /** The effects a hand cast of {@code card} puts on the stack: none for a permanent spell. */
    private static List<CardEffect> handCastSpellEffects(Card card) {
        return isHandCastPermanentSpell(card) ? List.of() : new ArrayList<>(card.getCastingCostsAndSpellEffects());
    }

    private static com.github.laxika.magicalvibes.model.effect.ReturnTargetCardsFromGraveyardToBattlefieldEffect
            xScaledGraveyardReturn(List<CardEffect> spellEffects) {
        return spellEffects.stream()
                .filter(com.github.laxika.magicalvibes.model.effect.ReturnTargetCardsFromGraveyardToBattlefieldEffect.class::isInstance)
                .map(com.github.laxika.magicalvibes.model.effect.ReturnTargetCardsFromGraveyardToBattlefieldEffect.class::cast)
                .filter(com.github.laxika.magicalvibes.model.effect.ReturnTargetCardsFromGraveyardToBattlefieldEffect::xScaled)
                .findFirst().orElse(null);
    }

    /**
     * The candidates for the first target a hand cast of {@code card} with {@code xValue} chooses (CR 601.2c), empty
     * when it has no legal target, or {@code null} when it chooses none: a permanent spell other than an Aura, a spell
     * without targets, one whose only targets are optional and absent, one that returns X graveyard cards, and a
     * madness divided-damage spell with no damage to divide.
     */
    private List<UUID> handCastTargets(GameData gameData, Card card, List<CardEffect> spellEffects, UUID playerId,
                                       int xValue, boolean castForMadnessCost) {
        boolean zeroOptionalTargets = xScaledGraveyardReturn(spellEffects) != null
                || (hasOnlyOptionalDeclaredTargets(card, xValue) || choosesUpToZeroGraveyardTargets(card))
                && buildValidSpellTargets(gameData, card, spellEffects, playerId, xValue,
                castForMadnessCost).isEmpty();
        boolean zeroDividedDamage = castForMadnessCost
                && EffectResolution.needsDamageDistribution(spellEffects)
                && dealDividedDamageSupport.damageAssignedToSingleTarget(gameData, spellEffects, playerId, xValue, true) == 0;
        if (zeroDividedDamage || zeroOptionalTargets || isHandCastPermanentSpell(card) && !card.isAura()
                || !EffectResolution.needsTarget(card) && !EffectResolution.needsSpellTarget(card)) {
            return null;
        }
        return freeCastTargetSupport.castableTargets(gameData, card, spellEffects, playerId, xValue, false,
                buildValidSpellTargets(gameData, card, spellEffects, playerId, xValue, castForMadnessCost));
    }

    /**
     * Whether a hand cast of {@code card} with {@code xValue} has no legal target, so it can't be completed
     * (CR 601.2c). Its targets are chosen before its cost is paid (CR 601.2h), so an alternative-cost cast asks this
     * before it pays anything, leaving no payment, and no trigger of one, to reverse (CR 734.1).
     */
    private boolean hasNoLegalHandCastTarget(GameData gameData, UUID playerId, Card card, int xValue,
                                             boolean castForMadnessCost) {
        List<UUID> targets = handCastTargets(gameData, card, handCastSpellEffects(card), playerId, xValue,
                castForMadnessCost);
        return targets != null && targets.isEmpty();
    }

    private void castCardFromHandPayingAlternateCost(GameData gameData, Player player, Card card,
                                                     String paidCostDescription, String costLabel) {
        castCardFromHandPayingAlternateCost(gameData, player, card, paidCostDescription, costLabel, 0);
    }

    /**
     * Puts a card onto the stack as a cast spell, ignoring type-based timing.
     * {@code paidCostDescription} null means free ("without paying its mana cost"); otherwise
     * logs that the alternate cost was paid. {@code costLabel} is "miracle" / "madness" (or null for free).
     * {@code xValue} is the X announced for an alternative cost containing {X} (0 otherwise).
     */
    private void castCardFromHandPayingAlternateCost(GameData gameData, Player player, Card card,
                                                     String paidCostDescription, String costLabel,
                                                     int xValue) {
        castCardFromHandPayingAlternateCost(gameData, player, card, paidCostDescription, costLabel, xValue, false);
    }

    private void castCardFromHandPayingAlternateCost(GameData gameData, Player player, Card card,
                                                     String paidCostDescription, String costLabel,
                                                     int xValue, boolean exileInsteadOfGraveyard) {
        castCardFromHandPayingAlternateCost(gameData, player, card, paidCostDescription, costLabel,
                xValue, exileInsteadOfGraveyard, Zone.HAND);
    }

    private void castCardFromHandPayingAlternateCost(GameData gameData, Player player, Card card,
                                                     String paidCostDescription, String costLabel,
                                                     int xValue, boolean exileInsteadOfGraveyard,
                                                     Zone sourceZone) {
        castCardFromHandPayingAlternateCost(gameData, player, card, paidCostDescription, costLabel,
                xValue, exileInsteadOfGraveyard, sourceZone, null, null);
    }

    private void castCardFromHandPayingAlternateCost(GameData gameData, Player player, Card card,
                                                     String paidCostDescription, String costLabel,
                                                     int xValue, boolean exileInsteadOfGraveyard,
                                                     Zone sourceZone, UUID afterCastSourcePermanentId,
                                                     CardEffect afterSuccessfulCastEffect) {
        castCardFromHandPayingAlternateCost(gameData, player, card, paidCostDescription, costLabel,
                xValue, exileInsteadOfGraveyard, sourceZone, null,
                afterCastSourcePermanentId, afterSuccessfulCastEffect);
    }

    private void castCardFromHandPayingAlternateCost(GameData gameData, Player player, Card card,
                                                     String paidCostDescription, String costLabel,
                                                     int xValue, boolean exileInsteadOfGraveyard,
                                                     Zone sourceZone, CardEffect noCastEffect) {
        castCardFromHandPayingAlternateCost(gameData, player, card, paidCostDescription, costLabel,
                xValue, exileInsteadOfGraveyard, sourceZone, noCastEffect, null, null);
    }

    private void castCardFromHandPayingAlternateCost(GameData gameData, Player player, Card card,
                                                     String paidCostDescription, String costLabel,
                                                     int xValue, boolean exileInsteadOfGraveyard,
                                                     Zone sourceZone, CardEffect noCastEffect,
                                                     UUID afterCastSourcePermanentId,
                                                     CardEffect afterSuccessfulCastEffect) {
        castCardFromHandPayingAlternateCost(gameData, player, card, paidCostDescription, costLabel,
                xValue, exileInsteadOfGraveyard, sourceZone, noCastEffect,
                afterCastSourcePermanentId, afterSuccessfulCastEffect, null, null);
    }

    /**
     * As above; a non-null {@code adventurePhysicalCard} means {@code card} is that adventurer card's
     * Adventure face, so the spell is exiled with permission to play the card as it resolves. A non-null
     * {@code modalDoubleFacedCard} means {@code card} is a copy of that card with its back face up, and the card itself
     * is the one that moves to the stack and on (CR 712.8c, 712.6a).
     */
    private void castCardFromHandPayingAlternateCost(GameData gameData, Player player, Card card,
                                                     String paidCostDescription, String costLabel,
                                                     int xValue, boolean exileInsteadOfGraveyard,
                                                     Zone sourceZone, CardEffect noCastEffect,
                                                     UUID afterCastSourcePermanentId,
                                                     CardEffect afterSuccessfulCastEffect,
                                                     Card adventurePhysicalCard, Card modalDoubleFacedCard) {
        UUID playerId = player.getId();
        String playerName = player.getUsername();
        String costPhrase;
        if (paidCostDescription == null) {
            costPhrase = " without paying its mana cost";
        } else {
            String label = costLabel != null ? costLabel : "alternate";
            costPhrase = " for its " + label + " cost (" + paidCostDescription + ")";
        }

        StackEntryType spellType = switch (card.getType()) {
            case CREATURE -> StackEntryType.CREATURE_SPELL;
            case ARTIFACT -> StackEntryType.ARTIFACT_SPELL;
            case ENCHANTMENT -> StackEntryType.ENCHANTMENT_SPELL;
            case PLANESWALKER -> StackEntryType.PLANESWALKER_SPELL;
            case BATTLE -> StackEntryType.BATTLE_SPELL;
            case SORCERY -> StackEntryType.SORCERY_SPELL;
            case INSTANT -> StackEntryType.INSTANT_SPELL;
            default -> throw new IllegalStateException("Unsupported card type: " + card.getType());
        };

        List<CardEffect> spellEffects = handCastSpellEffects(card);

        com.github.laxika.magicalvibes.model.effect.ReturnTargetCardsFromGraveyardToBattlefieldEffect xScaledGraveyardReturn =
                xScaledGraveyardReturn(spellEffects);
        if (xScaledGraveyardReturn != null && xValue > 0) {
            // "Return X target creature cards from your graveyard": exactly X graveyard targets are
            // chosen now; the spell goes on the stack once they are chosen.
            gameLogService.append(gameData,
                    GameLog.textCardText(playerName + " casts ", card, costPhrase + " — choosing targets."));
            log.info("Game {} - {} casts {} from hand, choosing {} graveyard targets",
                    gameData.id, playerName, card.getName(), xValue);
            graveyardTargetingService.handleExactNGraveyardSpellTargeting(
                    gameData, playerId, card, spellType, xValue, xScaledGraveyardReturn.filter(),
                    "to the battlefield", spellEffects, GraveyardSearchScope.CONTROLLERS_GRAVEYARD);
            return;
        }
        boolean castForMadnessCost = "madness".equals(costLabel);
        List<UUID> validTargets = handCastTargets(gameData, card, spellEffects, playerId, xValue, castForMadnessCost);
        if (validTargets != null) {
            if (validTargets.isEmpty()) {
                // The cast can't be completed (CR 601.2c), so nothing is paid and the card is back where it was cast
                // from (CR 734.1).
                abandonUncompletedCast(gameData, playerId, card, costLabel, sourceZone, adventurePhysicalCard,
                        modalDoubleFacedCard, noCastEffect, " has no valid targets.");
                return;
            }

            PermanentChoiceContext.HandCastSpellTarget spellCast =
                    new PermanentChoiceContext.HandCastSpellTarget(card, playerId, spellEffects, spellType, xValue,
                            castForMadnessCost, exileInsteadOfGraveyard, sourceZone,
                            afterSuccessfulCastEffect, afterCastSourcePermanentId, adventurePhysicalCard,
                            modalDoubleFacedCard);
            com.github.laxika.magicalvibes.model.effect.DistributeCountersAmongTargetsEffect distribution =
                    spellEffects.stream()
                            .filter(com.github.laxika.magicalvibes.model.effect.DistributeCountersAmongTargetsEffect.class::isInstance)
                            .map(com.github.laxika.magicalvibes.model.effect.DistributeCountersAmongTargetsEffect.class::cast)
                            .filter(effect -> effect.mode() == com.github.laxika.magicalvibes.model.effect.DivisionMode.CHOSEN)
                            .findFirst().orElse(null);
            if (distribution != null && validTargets.size() > 1) {
                int total = amountEvaluationService.evaluate(gameData, distribution.total(),
                        com.github.laxika.magicalvibes.service.effect.AmountContext.forCasting(playerId, xValue, card));
                playerInputService.beginMultiPermanentChoice(gameData, playerId, validTargets,
                        Math.min(total, validTargets.size()),
                        new com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext.CounterDistribution(
                                card, playerId, spellEffects, null, distribution.counterType(), total, spellCast),
                        "Choose creatures for " + card.getName() + ".");
                return;
            }
            boolean choosesDividedDamage = spellEffects.stream()
                    .anyMatch(e -> e instanceof com.github.laxika.magicalvibes.model.effect.DealDividedDamageEffect divided
                            && divided.mode() == com.github.laxika.magicalvibes.model.effect.DivisionMode.CHOSEN
                            && !divided.etbAssignments());
            int dividedTotal = choosesDividedDamage
                    ? dealDividedDamageSupport.damageAssignedToSingleTarget(
                            gameData, spellEffects, playerId, xValue, castForMadnessCost)
                    : 0;
            if (dividedTotal > 0) {
                List<UUID> validPlayers = validTargets.stream().filter(gameData.playerIds::contains).toList();
                List<UUID> validPermanents = validTargets.stream()
                        .filter(id -> !gameData.playerIds.contains(id))
                        .toList();
                int maxTargets = Math.min(dividedTotal, validTargets.size());
                playerInputService.beginMultiPermanentOrPlayerChoice(gameData, playerId, validPermanents,
                        validPlayers, maxTargets,
                        new MultiPermanentChoiceContext.CounterDistribution(
                                card, playerId, spellEffects, null, null, dividedTotal, spellCast),
                        "Choose up to " + maxTargets + " targets to divide " + dividedTotal + " damage among for "
                                + card.getName() + ".");
                return;
            }
            freeCastTargetSupport.begin(gameData, playerId, spellCast, card, spellEffects, xValue, false,
                    validTargets, "Choose a target for " + card.getName() + ".");

            gameLogService.append(gameData,
                    GameLog.textCardText(playerName + " casts ", card, costPhrase + " — choosing target."));
            log.info("Game {} - {} casts {} from hand, choosing target", gameData.id, playerName, card.getName());
            return; // Wait for target choice
        }

        // Non-targeted spell — its cost is paid as it goes on the stack (CR 601.2h)
        AlternativeCostPaymentSupport.Paid paid = alternativeCostPaymentSupport.pay(gameData, playerId, card, null);
        if (paid.status() == AlternativeCostPaymentSupport.Status.UNPAYABLE) {
            abandonUncompletedCast(gameData, playerId, card, costLabel, sourceZone, adventurePhysicalCard,
                    modalDoubleFacedCard, noCastEffect, " can't be cast because its cost can't be paid.");
            return;
        }
        StackEntry entry = new StackEntry(
                spellType, card, playerId, card.getName(),
                spellEffects, xValue, (UUID) null, null
        );
        paid.markConvoked(entry);
        entry.setMadness("madness".equals(costLabel));
        entry.setExileInsteadOfGraveyard(exileInsteadOfGraveyard);
        entry.setSourceZone(sourceZone);
        if (adventurePhysicalCard != null) {
            entry.setPhysicalCard(adventurePhysicalCard);
            entry.setCastWithAdventure(true);
        } else if (modalDoubleFacedCard != null) {
            entry.setPhysicalCard(modalDoubleFacedCard);
        }
        keepOwnerOfForeignHandCard(gameData, entry);
        if (exileFreeCastQueueSupport.beginSacrificeCostIfNeeded(gameData, entry)) return;
        CastOfferRounds.cast(gameData, entry);
        gameData.stack.add(entry);
        Zone castZone = sourceZone == Zone.COMMAND ? Zone.COMMAND
                : "madness".equals(costLabel) ? Zone.EXILE : Zone.HAND;
        spellCastFinalizer.becomesCast(gameData, SpellCastFinalizer.BecomesCast.of(entry, castZone)
                .logged(GameLog.textCardText(playerName + " casts ", card, costPhrase + ".")));
        exileCastTargetSupport.resolveAfterSuccessfulCast(gameData, card, playerId,
                afterCastSourcePermanentId, afterSuccessfulCastEffect);
        inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
    }

    /**
     * Abandons a hand, exile (madness) or command-zone cast that can't be completed (CR 601.2c, 601.2h): nothing it
     * recorded is paid and the card is back where it was cast from (CR 734.1). A card cast for its madness cost then
     * goes to its owner's graveyard, as it wasn't cast (CR 702.35a).
     */
    private void abandonUncompletedCast(GameData gameData, UUID playerId, Card card, String costLabel,
                                        Zone sourceZone, Card adventurePhysicalCard, Card modalDoubleFacedCard,
                                        CardEffect noCastEffect, String reason) {
        alternativeCostPaymentSupport.forget(gameData, card.getId());
        String destination;
        if (sourceZone == Zone.COMMAND) {
            gameData.playerCommandZones.computeIfAbsent(playerId, ignored -> new ArrayList<>()).add(card);
            destination = " It remains in the command zone.";
        } else {
            Card physical = adventurePhysicalCard != null ? adventurePhysicalCard
                    : modalDoubleFacedCard != null ? modalDoubleFacedCard : card;
            UUID ownerId = physical.getOwnerId() != null ? physical.getOwnerId() : playerId;
            if (!"madness".equals(costLabel)) {
                returnFailedHandCastCard(gameData, ownerId, physical);
                destination = " It remains in its owner's hand.";
            } else {
                graveyardService.addCardToGraveyard(gameData, ownerId, physical, sourceZone);
                destination = " It is put into its owner's graveyard.";
            }
        }
        gameLogService.append(gameData, GameLog.cardThen(card, reason + destination));
        log.info("Game {} - {} cast-from-{} can't be completed", gameData.id, card.getName(),
                sourceZone == Zone.COMMAND ? "command-zone" : "hand");
        queueEffectAfterMayChoice(gameData, noCastEffect);
        inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
    }
}
