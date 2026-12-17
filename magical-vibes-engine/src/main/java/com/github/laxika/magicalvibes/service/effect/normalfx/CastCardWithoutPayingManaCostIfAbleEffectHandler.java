package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.EffectResolution;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.SpellFace;
import com.github.laxika.magicalvibes.model.SplitCardCast;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CastCardWithoutPayingManaCostIfAbleEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.PayFreeCastCostIncreaseEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.input.LibraryChoiceHandlerService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.input.InputCompletionService;
import com.github.laxika.magicalvibes.service.effect.cost.AdditionalSpellCostService;
import com.github.laxika.magicalvibes.service.spell.CastAnnouncer;
import com.github.laxika.magicalvibes.service.spell.CastSessionService;
import com.github.laxika.magicalvibes.service.spell.SpellCastFinalizer;
import com.github.laxika.magicalvibes.service.spell.SpellCastingService;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

/**
 * Resolves {@link CastCardWithoutPayingManaCostIfAbleEffect}: the card its subject names is cast by the player whose
 * zone it is in, during this resolution and without a "may" (CR 608.2g). An exiled card goes through the shared
 * exile free cast ({@link ExileFreeCastSupport}: Adventure and modal faces, split halves, targets, additional costs);
 * a card in a hand is judged by {@code LibraryChoiceHandlerService.canCastRevealedFromHandWithoutPaying} (permission,
 * its own timing restriction, additional costs, targets, CR 601.3), its cost increases are paid through
 * {@link FreeCastCostIncreaseSupport} (CR 601.2f, with mana abilities, CR 601.2g), a targeted spell is completed by the hand-cast
 * target choice and a required sacrifice by {@link ExileFreeCastQueueSupport#beginSacrificeCostIfNeeded}. A card that
 * can't be cast stays where it is. The step ends with any prompt it began, so it is a resolution's last step.
 */
@Component
@RequiredArgsConstructor
public class CastCardWithoutPayingManaCostIfAbleEffectHandler implements NormalEffectHandlerBean {

    private final SubjectResolutionService subjectResolutionService;
    private final ExileFreeCastSupport exileFreeCastSupport;
    private final ExileFreeCastQueueSupport exileFreeCastQueueSupport;
    private final ExileCastTargetSupport exileCastTargetSupport;
    private final GameLogService gameLogService;
    private final PlayerInputService playerInputService;
    private final SpellCastFinalizer spellCastFinalizer;
    @Autowired
    @Lazy
    private FreeCastCostIncreaseSupport freeCastCostIncreaseSupport;
    @Autowired
    @Lazy
    private InputCompletionService inputCompletionService;
    @Autowired
    @Lazy
    private SplitCardCastSupport splitCardCastSupport;
    @Autowired
    @Lazy
    private LibraryChoiceHandlerService libraryChoiceHandlerService;
    @Autowired
    @Lazy
    private FreeCastCostAnnouncementSupport freeCastCostAnnouncementSupport;
    @Autowired
    @Lazy
    private FreeCastTargetSupport freeCastTargetSupport;
    @Autowired
    @Lazy
    private CastSessionService castSessionService;
    @Autowired
    @Lazy
    private AdditionalSpellCostService additionalSpellCostService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return CastCardWithoutPayingManaCostIfAbleEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var cast = (CastCardWithoutPayingManaCostIfAbleEffect) effect;
        List<SubjectResolutionService.LocatedCard> named =
                subjectResolutionService.locatedCards(gameData, entry, cast, cast.card());
        if (named.isEmpty()) {
            return;
        }
        SubjectResolutionService.LocatedCard located = named.getFirst();
        Card card = located.card();
        if (card.hasType(CardType.LAND)) {
            // A land is never a spell (CR 305.1), and one with another card type is played only as a land (CR 305.9).
            return;
        }
        Player caster = new Player(located.ownerId(), gameData.playerIdToName.get(located.ownerId()));
        if (located.zone() == Zone.EXILE) {
            ExiledCardEntry exiled = gameData.findExiledCard(card.getId());
            if (exiled == null || exiled.faceDown()) {
                return;
            }
            exileFreeCastSupport.castFromExileWithoutPaying(gameData, caster, card.getId(), false, false, false,
                    false);
        } else if (located.zone() == Zone.HAND) {
            castFromHand(gameData, caster, card);
        }
    }

    /**
     * Answers the cost-increase payment question of a paused hand cast: paid, the cast is made again with the mana now
     * in the pool; otherwise the card stays in the hand. Either way it ends through the input epilogue.
     */
    public void resumeAfterCostIncreaseDecision(GameData gameData, Player caster, Card card, boolean paid) {
        if (paid) {
            castFromHand(gameData, caster, card);
        } else {
            logUnpaidCostIncrease(gameData, card, caster.getUsername());
        }
        if (!gameData.interaction.isAwaitingInput()) {
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
        }
    }

    /**
     * Goes on with a hand cast paused to announce its kicker or the way it pays an "[A] or [B]" additional cost
     * (CR 601.2b), then ends through the input epilogue.
     */
    public void resumeAfterAnnouncement(GameData gameData, Player caster, Card card) {
        castFromHand(gameData, caster, card);
        if (!gameData.interaction.isAwaitingInput()) {
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
        }
    }

    private void logUnpaidCostIncrease(GameData gameData, Card card, String playerName) {
        FreeCastCostAnnouncementSupport.forgetAnnouncement(gameData, card.getId());
        gameLogService.append(gameData, GameLog.builder().card(card)
                .text(" can't be cast: its cost increase isn't paid. It stays in " + playerName + "'s hand.")
                .build());
    }

    /**
     * Casts {@code card} from its caster's hand through the cast session (CR 608.2g), as any of its spell faces whose
     * additional costs can be paid (CR 712.8c, 716.3a), a split card's halves each judged alone (CR 709.3a), or both
     * halves fused (CR 702.102a), without paying its mana cost; a card that isn't cast stays in
     * the hand. Returns false, casting nothing, for a card with a cost the session doesn't ask
     * ({@link SpellCastingService#sessionAsksEveryCastCostOfEveryFace}), a modal double-faced card whose face is a mode
     * of its spell, and a card with no face whose additional costs can be paid, which the legacy cast below makes or
     * logs.
     */
    private boolean castThroughSession(GameData gameData, Player caster, Card card) {
        if (!SpellCastingService.sessionAsksEveryCastCostOfEveryFace(card)
                || card.isModalDoubleFaced()
                && card.getSpellEffects().stream().anyMatch(ChooseOneEffect::isCastersModal)) {
            return false;
        }
        java.util.Set<SpellFace> faces = java.util.EnumSet.noneOf(SpellFace.class);
        for (SpellFace face : SpellFace.values()) {
            Card characteristics = CastAnnouncer.characteristics(card, face);
            if (characteristics != null && !characteristics.hasType(CardType.LAND)
                    && additionalSpellCostService.satisfiableWithoutManaCost(gameData, caster.getId(),
                    characteristics)) {
                faces.add(face);
            }
        }
        if (faces.isEmpty()) {
            return false;
        }
        castSessionService.castFromHand(gameData, caster, caster.getId(), card.getId(),
                new CastSource.ResolutionCast(false, false, GameData.ResolutionCastFollowUp.notCastTo(
                        PayFreeCastCostIncreaseEffect.IfNotCast.HAND, caster.getId(), null), faces).forGeneric(0),
                true);
        return true;
    }

    private void castFromHand(GameData gameData, Player caster, Card card) {
        UUID casterId = caster.getId();
        List<Card> hand = gameData.playerHands.get(casterId);
        int cardIndex = hand == null ? -1 : hand.indexOf(card);
        if (cardIndex < 0) {
            return;
        }
        String playerName = caster.getUsername();
        if (castThroughSession(gameData, caster, card)) {
            return;
        }
        if (SplitCardCastSupport.isSplitCard(card)) {
            hand.remove(cardIndex);
            if (!splitCardCastSupport.begin(gameData, new SplitCardCast(casterId, card, Zone.HAND, cardIndex,
                    casterId, false, Integer.MAX_VALUE, null, null))) {
                gameLogService.append(gameData, GameLog.builder().card(card)
                        .text(" has no half that can be cast and stays in " + playerName + "'s hand.").build());
            }
            return;
        }
        if (!libraryChoiceHandlerService.canCastRevealedFromHandWithoutPaying(gameData, casterId, card)) {
            gameLogService.append(gameData, GameLog.builder().card(card)
                    .text(" can't be cast and stays in " + playerName + "'s hand.").build());
            return;
        }
        StackEntryType spellType = exileCastTargetSupport.mapCardTypeToSpellType(card);
        boolean targeted = EffectResolution.needsTarget(card) || EffectResolution.needsSpellTarget(card);
        List<UUID> validTargets = targeted
                ? libraryChoiceHandlerService.legalTargetsForCastWithoutPaying(gameData, casterId, card)
                : List.of();
        if (targeted && validTargets.isEmpty()) {
            FreeCastCostAnnouncementSupport.forgetAnnouncement(gameData, card.getId());
            gameLogService.append(gameData, GameLog.builder().card(card)
                    .text(" has no valid targets and stays in " + playerName + "'s hand.").build());
            return;
        }
        // Its kicker and the way it pays an "[A] or [B]" additional cost are announced before its targets
        // (CR 601.2b); each answer casts it again.
        if (freeCastCostAnnouncementSupport.asksBeforeTargets(gameData, casterId, card, card.getId(), Zone.HAND,
                new PayFreeCastCostIncreaseEffect.HandCast())) {
            return;
        }
        List<CardEffect> spellEffects = freeCastCostAnnouncementSupport.announcedEffects(gameData, casterId, card,
                card.getId(), card.getCastingCostsAndSpellEffects());
        boolean kicked = gameData.freeCastKickedIds.contains(card.getId());
        if (targeted) {
            // It chooses every target it takes (CR 601.2c), the kicker's too.
            validTargets = freeCastTargetSupport.castableTargets(gameData, card, spellEffects, casterId, 0, kicked,
                    validTargets);
            if (validTargets.isEmpty()) {
                FreeCastCostAnnouncementSupport.forgetAnnouncement(gameData, card.getId());
                gameLogService.append(gameData, GameLog.builder().card(card)
                        .text(" has no valid targets and stays in " + playerName + "'s hand.").build());
                return;
            }
        }
        // A targeted spell's cost increases are paid after its targets are chosen (CR 601.2c, 601.2g): when the pool
        // can't pay them, the target choice asks, and the card stays in the hand until then.
        FreeCastCostIncreaseSupport.Payment payment = targeted
                ? freeCastCostIncreaseSupport.payOrDefer(gameData, casterId, card, card.getId(), Zone.HAND,
                new PayFreeCastCostIncreaseEffect.HandCast())
                : freeCastCostIncreaseSupport.payOrAsk(gameData, casterId, card, card.getId(), Zone.HAND,
                new PayFreeCastCostIncreaseEffect.HandCast());
        if (payment == FreeCastCostIncreaseSupport.Payment.ASKED) {
            return;
        }
        if (payment == FreeCastCostIncreaseSupport.Payment.UNPAYABLE) {
            logUnpaidCostIncrease(gameData, card, playerName);
            return;
        }
        if (payment == FreeCastCostIncreaseSupport.Payment.PAID) {
            hand.remove(cardIndex);
        }
        if (targeted) {
            freeCastTargetSupport.begin(gameData, casterId,
                    new PermanentChoiceContext.HandCastSpellTarget(card, casterId, spellEffects, spellType),
                    card, spellEffects, 0, kicked, validTargets, "Choose a target for " + card.getName() + ".");
            gameLogService.append(gameData, GameLog.builder().text(playerName + " casts ").card(card)
                    .text(" without paying its mana cost — choosing target.").build());
            return;
        }
        StackEntry spell = new StackEntry(spellType, card, casterId, card.getName(), spellEffects, 0,
                (UUID) null, null);
        spell.setSourceZone(Zone.HAND);
        if (exileFreeCastQueueSupport.beginSacrificeCostIfNeeded(gameData, spell)) {
            return;
        }
        gameData.stack.add(spell);
        spellCastFinalizer.becomesCast(gameData, SpellCastFinalizer.BecomesCast.of(spell, Zone.HAND)
                .logged(GameLog.builder().text(playerName + " casts ").card(card)
                        .text(" without paying its mana cost.").build()));
    }
}
