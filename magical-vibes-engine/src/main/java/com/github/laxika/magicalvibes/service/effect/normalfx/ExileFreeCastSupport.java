package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.IfNotCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.AdventureCast;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.SpellFace;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.service.spell.CastAnnouncer;
import com.github.laxika.magicalvibes.service.spell.CastSessionService;
import com.github.laxika.magicalvibes.service.spell.SpellCastingService;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.effect.cost.AdditionalSpellCostService;
import com.github.laxika.magicalvibes.service.input.InputCompletionService;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;
import com.github.laxika.magicalvibes.service.spell.SplitCards;

/**
 * Casts a card that sits in exile as an effect that resolves lets it be cast "without paying its mana cost" or for
 * another cost, through the cast session (CR 608.2g, {@link CastSessionService}): as one of its faces the effect
 * admits, each judged by its own characteristics (CR 709.3a, 712.8c, 716.3a). Timing restrictions are ignored (the
 * cast is part of another effect's resolution); a card that can't be cast stays exiled or goes to its owner's hand.
 */
@Slf4j
@Component
public class ExileFreeCastSupport {

    /**
     * The face {@link #spellFaces} names for a modal double-faced card's front face when its spell chooses its face as a
     * mode: mode 0, each mode {@code m} offered as {@code m + 2}.
     */
    private static final int FACE_MODE_OFFSET = 2;

    private final GameLogService gameLogService;
    private final AdditionalSpellCostService additionalSpellCostService;
    private final InputCompletionService inputCompletionService;
    @org.springframework.beans.factory.annotation.Autowired @Lazy
    private SpellCastingService spellCastingService;
    @org.springframework.beans.factory.annotation.Autowired @Lazy
    private ExileFreeCastQueueSupport exileFreeCastQueueSupport;
    @org.springframework.beans.factory.annotation.Autowired @Lazy
    private PredicateEvaluationService predicateEvaluationService;
    @org.springframework.beans.factory.annotation.Autowired @Lazy
    private CastSessionService castSessionService;

    // @Lazy breaks the cycle through InputCompletionService.
    public ExileFreeCastSupport(GameLogService gameLogService,
                                @Lazy InputCompletionService inputCompletionService,
                                AdditionalSpellCostService additionalSpellCostService) {
        this.gameLogService = gameLogService;
        this.additionalSpellCostService = additionalSpellCostService;
        this.inputCompletionService = inputCompletionService;
    }

    public void castFromExileWithoutPaying(GameData gameData, Player player, UUID exileCardId) {
        castFromExileWithoutPaying(gameData, player, exileCardId, false);
    }

    public void castFromExileWithoutPaying(GameData gameData, Player player, UUID exileCardId,
                                           boolean grantHaste) {
        castFromExileWithoutPaying(gameData, player, exileCardId, grantHaste, false);
    }

    public void castFromExileWithoutPaying(GameData gameData, Player player, UUID exileCardId,
                                           boolean grantHaste, boolean returnToHandIfUnable) {
        castFromExileWithoutPaying(gameData, player, exileCardId, grantHaste, returnToHandIfUnable, false);
    }

    public void castFromExileWithoutPaying(GameData gameData, Player player, UUID exileCardId,
                                           boolean grantHaste, boolean returnToHandIfUnable, boolean suspendHaste) {
        castFromExileWithoutPaying(gameData, player, exileCardId, grantHaste, returnToHandIfUnable,
                suspendHaste, true);
    }

    /** Defers input completion when casting inside an effect resolution already in progress. */
    public void castFromExileWithoutPaying(GameData gameData, Player player, UUID exileCardId,
                                           boolean grantHaste, boolean returnToHandIfUnable, boolean suspendHaste,
                                           boolean completeInput) {
        castFromExile(gameData, player, exileCardId, grantHaste, returnToHandIfUnable, suspendHaste, completeInput, 0);
    }

    /**
     * As above, cast for {@code baseGenericCost} generic mana rather than its mana cost ("by paying {2}", CR 118.9)
     * through every step of the free cast (its face, mode or half, kicker, targets), its cost increases and reductions
     * applied to that mana (CR 118.9d, 601.2f); 0 for a cast without paying its mana cost.
     */
    private void castFromExile(GameData gameData, Player player, UUID exileCardId, boolean grantHaste,
                               boolean returnToHandIfUnable, boolean suspendHaste, boolean completeInput,
                               int baseGenericCost) {
        ExiledCardEntry exiled = gameData.findExiledCard(exileCardId);
        if (exiled == null) {
            if (completeInput) inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        castThroughSession(gameData, player, exiled, Integer.MAX_VALUE, face -> true,
                haste(grantHaste, suspendHaste), returnToHandIfUnable, completeInput, baseGenericCost);
    }

    /**
     * Whether {@code card} is a modal double-faced card whose back face is a spell and whose spell has no mode
     * choosing its face, so a cast picks that face before anything else (CR 712.8b).
     */
    public static boolean castsModalBackFaceWithoutMode(Card card) {
        return card.isModalDoubleFaced() && card.getBackFaceCard() != null
                && !card.getBackFaceCard().hasType(CardType.LAND)
                && card.getSpellEffects().stream().noneMatch(ChooseOneEffect::isCastersModal);
    }

    /**
     * The spell faces of {@code card} a cast may choose whose mana value is at most {@code maxManaValue} and that have
     * one of {@code castableTypes} (any type when null or empty), each judged alone (CR 712.8c, 716.3a), keyed by
     * their labels: the card unless it is a land, an adventurer card's Adventure and a modal double-faced card's
     * nonland back face. A modal double-faced card whose spell chooses its face as a mode names that mode for its
     * front face, so the cast doesn't offer the other face again.
     */
    public static java.util.Map<String, Integer> spellFaces(GameData gameData, Card card, int maxManaValue,
                                                            java.util.Set<CardType> castableTypes) {
        return admittedSpellFaces(gameData, card, maxManaValue, face -> hasCastableType(face, castableTypes));
    }

    /** As {@link #spellFaces}, offering only the faces {@code admits} accepts, each judged alone. */
    private static java.util.Map<String, Integer> admittedSpellFaces(GameData gameData, Card card, int maxManaValue,
                                                                     java.util.function.Predicate<Card> admits) {
        java.util.Map<String, Integer> faces = new java.util.LinkedHashMap<>();
        Card back = card.getBackFaceCard();
        boolean modalBackFace = card.isModalDoubleFaced() && back != null && !back.hasType(CardType.LAND);
        if (!card.hasType(CardType.LAND) && gameData.manaValueOf(card) <= maxManaValue && admits.test(card)) {
            faces.put("Cast " + card.getName(),
                    modalBackFace && !castsModalBackFaceWithoutMode(card) ? FACE_MODE_OFFSET : 0);
        }
        if ((modalBackFace || back != null && card.getCastingOption(AdventureCast.class).isPresent())
                && gameData.manaValueOf(back) <= maxManaValue && admits.test(back)) {
            faces.put("Cast " + back.getName(), 1);
        }
        return faces;
    }

    /**
     * Whether some spell {@code card} may be cast as is one {@code admits} accepts, each judged by its own
     * characteristics: a split card's halves (CR 709.3a), else the card unless it is a land, an adventurer card's
     * Adventure or a modal double-faced card's nonland back face (CR 712.8c, 716.3a).
     */
    public boolean admitsSomeSpell(GameData gameData, UUID playerId, Card card,
                                   java.util.function.Predicate<Card> admits) {
        if (SplitCards.isSplitCard(card)) {
            return !exileFreeCastQueueSupport.splitModesMatching(gameData, card, playerId, admits).isEmpty();
        }
        return !admittedSpellFaces(gameData, card, Integer.MAX_VALUE, admits).isEmpty();
    }

    /** Whether {@code face} has one of {@code castableTypes}; any face does when they are null or empty. */
    public static boolean hasCastableType(Card face, java.util.Set<CardType> castableTypes) {
        return castableTypes == null || castableTypes.isEmpty() || castableTypes.stream().anyMatch(face::hasType);
    }

    /**
     * Offers every spell face, an Adventure or a modal double-faced back face included, whose own mana value satisfies
     * the effect's restriction (CR 712.8c, 716.3a; cascade's "if the resulting spell's mana value is less", CR 702.85a).
     */
    public void castWithManaValueLimit(GameData gameData, Player player, UUID exileCardId, Integer maxManaValue) {
        castWithManaValueLimit(gameData, player, exileCardId, maxManaValue, true);
    }

    /** As above; {@code returnToHandIfUnable} false leaves a card that can't be cast in exile. */
    public void castWithManaValueLimit(GameData gameData, Player player, UUID exileCardId, Integer maxManaValue,
                                       boolean returnToHandIfUnable) {
        castWithManaValueLimit(gameData, player, exileCardId, maxManaValue, returnToHandIfUnable, 0);
    }

    /** As above, cast for {@code baseGenericCost} generic mana rather than its mana cost (CR 118.9); 0 for free. */
    public void castWithManaValueLimit(GameData gameData, Player player, UUID exileCardId, Integer maxManaValue,
                                       boolean returnToHandIfUnable, int baseGenericCost) {
        castWithManaValueLimit(gameData, player, exileCardId, maxManaValue, null, returnToHandIfUnable,
                baseGenericCost);
    }

    /**
     * As above, offering only the faces and split halves that have one of {@code castableTypes} (any face when null or
     * empty): "if it's an instant spell" judges the spell the face or half becomes (CR 709.3a, 712.8c, 716.3a).
     */
    public void castWithManaValueLimit(GameData gameData, Player player, UUID exileCardId, Integer maxManaValue,
                                       java.util.Set<CardType> castableTypes, boolean returnToHandIfUnable,
                                       int baseGenericCost) {
        ExiledCardEntry exiled = gameData.findExiledCard(exileCardId);
        if (exiled == null || maxManaValue == null) {
            castFromExile(gameData, player, exileCardId, false, returnToHandIfUnable, false, true, baseGenericCost);
            return;
        }
        castAdmittedFace(gameData, player, exiled.card(), maxManaValue, face -> hasCastableType(face, castableTypes),
                false, returnToHandIfUnable, baseGenericCost);
    }

    /**
     * Casts an exiled card without paying its mana cost (or for {@code baseGenericCost}, CR 118.9) as a spell
     * {@code spellFilter} admits ("an artifact, instant, or sorcery spell"), offering only the faces it admits whose
     * mana value is at most {@code maxManaValue} (any when null), each face and split half judged by its own
     * characteristics (CR 601.3e, 709.3a, 712.8c, 716.3a). A card with no such face stays exiled.
     */
    public void castAsAdmittedSpell(GameData gameData, Player player, UUID exileCardId, Integer maxManaValue,
                                    CardPredicate spellFilter, boolean grantHaste, int baseGenericCost) {
        ExiledCardEntry exiled = gameData.findExiledCard(exileCardId);
        if (exiled == null) {
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        castAdmittedFace(gameData, player, exiled.card(), maxManaValue == null ? Integer.MAX_VALUE : maxManaValue,
                face -> predicateEvaluationService.matchesCardPredicate(face, spellFilter, null, gameData),
                grantHaste, false, baseGenericCost);
    }

    private void castAdmittedFace(GameData gameData, Player player, Card card, int maxManaValue,
                                  java.util.function.Predicate<Card> admits, boolean grantHaste,
                                  boolean returnToHandIfUnable, int baseGenericCost) {
        ExiledCardEntry exiled = gameData.findExiledCard(card.getId());
        if (exiled == null) {
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        castThroughSession(gameData, player, exiled, maxManaValue, admits, haste(grantHaste, false),
                returnToHandIfUnable, true, baseGenericCost);
    }

    /**
     * Casts the exiled card {@code exiled} through the cast session (CR 608.2g), as one of its faces whose mana value
     * is at most {@code maxManaValue} and that {@code admits}, each judged by its own characteristics (CR 712.8c,
     * 716.3a), a split card's halves each judged alone (CR 709.3a), without paying its mana cost or for
     * {@code baseGenericCost} generic mana instead (CR 118.9). A card that
     * isn't cast goes to its owner's hand when {@code returnToHandIfUnable}, else stays exiled; a creature spell cast
     * gains {@code haste}. {@code completeInput} false casts inline, in a resolution that goes on by itself. A card
     * with no admitted spell face to cast isn't cast ({@link #leaveUncast}: a suspended land is played).
     */
    private void castThroughSession(GameData gameData, Player player, ExiledCardEntry exiled, int maxManaValue,
                                       java.util.function.Predicate<Card> admits,
                                       GameData.ResolutionCastFollowUp.Haste haste, boolean returnToHandIfUnable,
                                       boolean completeInput, int baseGenericCost) {
        Card card = exiled.card();
        java.util.Set<SpellFace> faces = java.util.EnumSet.noneOf(SpellFace.class);
        boolean admittedSpell = false;
        for (SpellFace face : SpellFace.CASTABLE) {
            Card characteristics = CastAnnouncer.characteristics(card, face);
            if (characteristics == null || characteristics.hasType(CardType.LAND)
                    || gameData.manaValueOf(characteristics) > maxManaValue || !admits.test(characteristics)) {
                continue;
            }
            admittedSpell = true;
            // A face whose additional cost nothing can pay leads nowhere, so it isn't offered.
            if (additionalSpellCostService.satisfiableWithoutManaCost(gameData, player.getId(), characteristics)) {
                faces.add(face);
            }
        }
        if (faces.isEmpty()) {
            leaveUncast(gameData, player, exiled, admittedSpell,
                    haste == GameData.ResolutionCastFollowUp.Haste.UNTIL_CONTROL_IS_LOST, returnToHandIfUnable);
            if (completeInput) {
                inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            }
            return;
        }
        GameData.ResolutionCastFollowUp followUp = GameData.ResolutionCastFollowUp.notCastTo(returnToHandIfUnable
                        ? IfNotCast.HAND : IfNotCast.STAYS_EXILED,
                exiled.ownerId(), null).withHaste(haste);
        castSessionService.castDuringResolution(gameData, player, card.getId(),
                new CastSource.ResolutionCast(false, false, followUp, faces).forGeneric(baseGenericCost),
                !completeInput);
    }

    /**
     * Leaves the exiled card {@code exiled}, which has no face to cast now, uncast: a suspended land is played instead
     * if able, as suspend lets its owner play the card (CR 702.62a), else it stays exiled; any other card goes to its
     * owner's hand when {@code returnToHandIfUnable}, else stays exiled, the log telling why when a face the effect
     * admits has additional costs that can't be paid (CR 601.2h) or a split card has no half to cast (CR 709.3a).
     */
    private void leaveUncast(GameData gameData, Player player, ExiledCardEntry exiled, boolean admittedSpell,
                             boolean suspended, boolean returnToHandIfUnable) {
        Card card = exiled.card();
        boolean hidden = exiled.faceDown();
        if (suspended && card.hasType(CardType.LAND)) {
            if (!spellCastingService.playLandFromExileDuringResolution(gameData, player, card.getId(), false)) {
                gameLogService.append(gameData, GameLog.cardThenUnlessHidden(hidden, card,
                        " cannot be played and stays exiled."));
            }
            return;
        }
        if (returnToHandIfUnable) {
            returnExiledCardToHand(gameData, card.getId());
        }
        if (admittedSpell) {
            gameLogService.append(gameData, GameLog.cardThenUnlessHidden(hidden, card,
                    " cannot be cast because its additional cost cannot be paid."));
        } else if (SplitCards.isSplitCard(card) && !returnToHandIfUnable) {
            gameLogService.append(gameData, GameLog.cardThenUnlessHidden(hidden, card,
                    " has no half that can be cast and stays exiled."));
        } else if (card.hasType(CardType.LAND) && !returnToHandIfUnable) {
            gameLogService.append(gameData, GameLog.cardThenUnlessHidden(hidden, card,
                    " cannot be cast from exile and stays exiled."));
        }
    }

    /** The haste a creature spell cast from exile gains: suspend's (CR 702.62a), else until end of turn, or none. */
    private static GameData.ResolutionCastFollowUp.Haste haste(boolean grantHaste, boolean suspendHaste) {
        return suspendHaste ? GameData.ResolutionCastFollowUp.Haste.UNTIL_CONTROL_IS_LOST
                : grantHaste ? GameData.ResolutionCastFollowUp.Haste.UNTIL_END_OF_TURN
                : GameData.ResolutionCastFollowUp.Haste.NONE;
    }

    /** Puts the exiled card {@code exileCardId} into its owner's hand; returns whether it was still exiled. */
    public static boolean returnExiledCardToHand(GameData gameData, UUID exileCardId) {
        ExiledCardEntry exiledEntry = gameData.findExiledCard(exileCardId);
        if (exiledEntry == null) {
            return false;
        }
        gameData.removeFromExile(exileCardId);
        gameData.addCardToHand(exiledEntry.ownerId(), exiledEntry.card());
        return true;
    }
}
