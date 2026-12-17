package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.SplitCardCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.AdventureCast;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.SpellFace;
import com.github.laxika.magicalvibes.model.EffectResolution;
import com.github.laxika.magicalvibes.model.FreeCastKickerOffer;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.effect.KickerEffect;
import com.github.laxika.magicalvibes.model.effect.MayPayKickerForFreeCastEffect;
import com.github.laxika.magicalvibes.model.effect.PayFreeCastCostIncreaseEffect;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.spell.CastAnnouncer;
import com.github.laxika.magicalvibes.service.spell.CastSessionService;
import com.github.laxika.magicalvibes.service.spell.SpellCastingService;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.effect.cost.AdditionalSpellCostService;
import com.github.laxika.magicalvibes.service.input.InputCompletionService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.spell.SpellCastFinalizer;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

/**
 * Casts a real (non-copy) card that already sits in exile "without paying its mana cost", choosing a
 * target first when required. Used when a player is offered to play a card put into exile by an
 * effect such as Guile's counter-replacement. Timing/priority restrictions are ignored (the play is
 * part of another effect's resolution); if the spell can't be legally cast it stays exiled.
 */
@Slf4j
@Component
public class ExileFreeCastSupport {

    @org.springframework.beans.factory.annotation.Autowired
    @org.springframework.context.annotation.Lazy
    private com.github.laxika.magicalvibes.service.effect.normalfx.FreeCastTargetSupport freeCastTargetSupport;

    private final GameLogService gameLogService;
    private final AdditionalSpellCostService additionalSpellCostService;
    private final PlayerInputService playerInputService;
    private final SpellCastFinalizer spellCastFinalizer;
    private final InputCompletionService inputCompletionService;
    private final ExileCastTargetSupport exileCastTargetSupport;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    @org.springframework.beans.factory.annotation.Autowired @Lazy
    private FreeCastCostAnnouncementSupport freeCastCostAnnouncementSupport;
    @org.springframework.beans.factory.annotation.Autowired @Lazy
    private CastingPermissionService castingPermissionService;

    @org.springframework.beans.factory.annotation.Autowired @Lazy
    private SpellCastingService spellCastingService;
    @org.springframework.beans.factory.annotation.Autowired @Lazy
    private ExileFreeCastQueueSupport exileFreeCastQueueSupport;
    @org.springframework.beans.factory.annotation.Autowired @Lazy
    private SplitCardCastSupport splitCardCastSupport;
    @org.springframework.beans.factory.annotation.Autowired @Lazy
    private FreeCastCostIncreaseSupport freeCastCostIncreaseSupport;
    @org.springframework.beans.factory.annotation.Autowired @Lazy
    private PredicateEvaluationService predicateEvaluationService;

    @org.springframework.beans.factory.annotation.Autowired @Lazy
    private CastSessionService castSessionService;

    // @Lazy mirrors ParadigmCastSupport: breaks cycles through InputCompletionService/PlayerInputService.
    public ExileFreeCastSupport(GameLogService gameLogService,
                                @Lazy PlayerInputService playerInputService,
                                @Lazy SpellCastFinalizer spellCastFinalizer,
                                @Lazy InputCompletionService inputCompletionService,
                                ExileCastTargetSupport exileCastTargetSupport,
                                AdditionalSpellCostService additionalSpellCostService,
                                InteractionHandlerRegistry interactionHandlerRegistry) {
        this.gameLogService = gameLogService;
        this.additionalSpellCostService = additionalSpellCostService;
        this.playerInputService = playerInputService;
        this.spellCastFinalizer = spellCastFinalizer;
        this.inputCompletionService = inputCompletionService;
        this.exileCastTargetSupport = exileCastTargetSupport;
        this.interactionHandlerRegistry = interactionHandlerRegistry;
    }

    /**
     * The {@code face} {@link #castSelectedFace} reads as a transforming double-faced card's back face, cast
     * transformed: a defeated Siege's "you may cast it transformed without paying its mana cost" (CR 310.12b).
     */
    private static final int TRANSFORMED_BACK_FACE = -1;

    /**
     * The {@code face} {@link #castSelectedFace} reads as the back-face option (mode 1, offered as {@code mode + 2}) of a
     * modal double-faced card whose spell is its face choice: cast as that back face.
     */
    private static final int MODAL_BACK_FACE_MODE = 3;

    /** The {@code face} {@link #castSelectedFace} reads as a spell's mode 0: each mode {@code m} is {@code m + 2}. */
    private static final int FACE_MODE_OFFSET = 2;

    public void castFromExileWithoutPaying(GameData gameData, Player player, UUID exileCardId) {
        castFromExileWithoutPaying(gameData, player, exileCardId, false);
    }

    /**
     * Casts the back face of the transforming double-faced card {@code exileCardId} from exile, transformed and
     * without paying its mana cost (a defeated Siege, CR 310.12b): with the same additional costs, cost increases
     * (CR 601.2f), targets and exile origin as any other free cast from exile. A card that can't be cast stays exiled.
     * The caller asks {@link ExileFreeCastQueueSupport#castableFromExile} first; the cast ends through the input
     * epilogue.
     */
    public void castTransformedWithoutPaying(GameData gameData, Player player, UUID exileCardId) {
        castSelectedFace(gameData, player, exileCardId, false, false, false, true, TRANSFORMED_BACK_FACE, 0);
    }

    /**
     * Whether a spell cast from {@code physicalCard} as {@code cast} is that transforming double-faced card's back
     * face, so it is cast transformed: not an Adventure (CR 716.3) and not a modal double-faced card's back face
     * (CR 712.11).
     */
    public static boolean castsTransformedBackFace(Card physicalCard, Card cast) {
        return physicalCard != null && cast != null
                && physicalCard.getBackFaceCard() != null
                && !physicalCard.isModalDoubleFaced()
                && physicalCard.getCastingOption(AdventureCast.class).isEmpty()
                && physicalCard.getBackFaceCard().getName().equals(cast.getName());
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
        if (exiled != null && castThroughSession(gameData, player, exiled, Integer.MAX_VALUE, face -> true,
                haste(grantHaste, suspendHaste), returnToHandIfUnable, completeInput, baseGenericCost)) {
            return;
        }
        java.util.Map<String, Integer> faces = exiled == null
                || !exiled.card().getCastingOption(AdventureCast.class).isPresent()
                && !castsModalBackFaceWithoutMode(exiled.card())
                ? java.util.Map.of() : spellFaces(gameData, exiled.card(), Integer.MAX_VALUE, null);
        if (faces.size() > 1) {
            // An adventurer card may be cast as either face (CR 716.3), and so may a modal double-faced card whose
            // faces are both spells (CR 712.8b): the caster picks the face.
            interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(
                    player.getId(), null, null,
                    new ChoiceContext.ExileFreeCastFaceChoice(exileCardId, faces, grantHaste,
                            returnToHandIfUnable, suspendHaste, completeInput, baseGenericCost),
                    new ArrayList<>(faces.keySet()), "Choose which spell to cast."));
            return;
        }
        castSelectedFace(gameData, player, exileCardId, grantHaste, returnToHandIfUnable,
                suspendHaste, completeInput, faces.size() == 1 ? faces.values().iterator().next() : 0,
                baseGenericCost);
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
        if (SplitCardCastSupport.isSplitCard(card)) {
            return !splitCardCastSupport.modesMatching(gameData, card, playerId, admits).isEmpty();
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
        UUID exileCardId = card.getId();
        if (SplitCardCastSupport.isSplitCard(card)) {
            castSplitCard(gameData, player, card, returnToHandIfUnable, true, maxManaValue, admits, baseGenericCost);
            return;
        }
        ExiledCardEntry exiled = gameData.findExiledCard(exileCardId);
        if (exiled != null && castThroughSession(gameData, player, exiled, maxManaValue, admits,
                haste(grantHaste, false), returnToHandIfUnable, true, baseGenericCost)) {
            return;
        }
        java.util.Map<String, Integer> faces = admittedSpellFaces(gameData, card, maxManaValue, admits);
        if (faces.isEmpty()) {
            if (returnToHandIfUnable) returnExiledCardToHand(gameData, exileCardId);
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
        } else if (faces.size() == 1) {
            castSelectedFace(gameData, player, exileCardId, grantHaste, returnToHandIfUnable, false, true,
                    faces.values().iterator().next(), baseGenericCost);
        } else {
            interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(
                    player.getId(), null, null,
                    new ChoiceContext.ExileFreeCastFaceChoice(exileCardId, faces, grantHaste, returnToHandIfUnable,
                            false, true, baseGenericCost),
                    new ArrayList<>(faces.keySet()), "Choose which spell to cast."));
        }
    }

    /**
     * Casts the exiled card {@code exiled} through the cast session (CR 608.2g), as one of its faces whose mana value
     * is at most {@code maxManaValue} and that {@code admits}, each judged by its own characteristics (CR 712.8c,
     * 716.3a), without paying its mana cost or for {@code baseGenericCost} generic mana instead (CR 118.9). A card that
     * isn't cast goes to its owner's hand when {@code returnToHandIfUnable}, else stays exiled; a creature spell cast
     * gains {@code haste}. {@code completeInput} false casts inline, in a resolution that goes on by itself. Returns
     * false, casting nothing, for a cast the session doesn't make yet: a land card (suspend plays it), a split card
     * (family E of refactors entry 73), a modal double-faced card whose face is a mode of its spell, a card with no
     * admitted spell face, and a face with an additional cost the session can't ask
     * ({@link SpellCastingService#sessionAsksEveryCastCost}).
     */
    private boolean castThroughSession(GameData gameData, Player player, ExiledCardEntry exiled, int maxManaValue,
                                       java.util.function.Predicate<Card> admits,
                                       GameData.ResolutionCastFollowUp.Haste haste, boolean returnToHandIfUnable,
                                       boolean completeInput, int baseGenericCost) {
        Card card = exiled.card();
        // A modal double-faced card whose spell chooses its face as a mode has its faces asked by that mode, which the
        // session doesn't ask yet.
        if (card.hasType(CardType.LAND) || SplitCardCastSupport.isSplitCard(card)
                || card.isModalDoubleFaced() && card.getSpellEffects().stream().anyMatch(ChooseOneEffect::isCastersModal)) {
            return false;
        }
        java.util.Set<SpellFace> faces = java.util.EnumSet.noneOf(SpellFace.class);
        for (SpellFace face : SpellFace.values()) {
            Card characteristics = CastAnnouncer.characteristics(card, face);
            if (characteristics == null || characteristics.hasType(CardType.LAND)
                    || gameData.manaValueOf(characteristics) > maxManaValue || !admits.test(characteristics)) {
                continue;
            }
            if (!SpellCastingService.sessionAsksEveryCastCost(characteristics)) {
                return false;
            }
            // A face whose additional cost nothing can pay leads nowhere, so it isn't offered.
            if (additionalSpellCostService.satisfiableWithoutManaCost(gameData, player.getId(), characteristics)) {
                faces.add(face);
            }
        }
        if (faces.isEmpty()) {
            return false;
        }
        GameData.ResolutionCastFollowUp followUp = GameData.ResolutionCastFollowUp.notCastTo(returnToHandIfUnable
                        ? PayFreeCastCostIncreaseEffect.IfNotCast.HAND : PayFreeCastCostIncreaseEffect.IfNotCast.STAYS_EXILED,
                exiled.ownerId(), null).withHaste(haste);
        castSessionService.castDuringResolution(gameData, player, card.getId(),
                new CastSource.ResolutionCast(false, false, followUp, faces).forGeneric(baseGenericCost),
                !completeInput);
        return true;
    }

    /** The haste a creature spell cast from exile gains: suspend's (CR 702.62a), else until end of turn, or none. */
    private static GameData.ResolutionCastFollowUp.Haste haste(boolean grantHaste, boolean suspendHaste) {
        return suspendHaste ? GameData.ResolutionCastFollowUp.Haste.UNTIL_CONTROL_IS_LOST
                : grantHaste ? GameData.ResolutionCastFollowUp.Haste.UNTIL_END_OF_TURN
                : GameData.ResolutionCastFollowUp.Haste.NONE;
    }

    public void completeFaceChoice(GameData gameData, Player player, String choice,
                                   ChoiceContext.ExileFreeCastFaceChoice context) {
        Integer face = context.faces().get(choice);
        if (face == null) throw new IllegalStateException("Invalid spell face choice");
        gameData.interaction.clearAwaitingInput();
        // An answered prompt is no longer inside the resolution that began it, so the cast ends through the
        // input epilogue, which resumes that parked resolution.
        castSelectedFace(gameData, player, context.exileCardId(), context.grantHaste(),
                context.returnToHandIfUnable(), context.suspendHaste(), true, face, context.baseGenericCost());
    }

    private void castSelectedFace(GameData gameData, Player player, UUID exileCardId,
                                  boolean grantHaste, boolean returnToHandIfUnable, boolean suspendHaste,
                                  boolean completeInput, int face, int baseGenericCost) {
        UUID playerId = player.getId();
        ExiledCardEntry exiledEntry = gameData.findExiledCard(exileCardId);
        if (exiledEntry == null) {
            if (completeInput) inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        Card physicalCard = exiledEntry.card();
        // Read before the card can go back to a hand: a card exiled face down is never named in the log (CR 406.3).
        boolean hidden = exiledEntry.faceDown();
        if (suspendHaste && face == 0 && physicalCard.hasType(CardType.LAND)) {
            // CR 702.62a: when the last time counter is removed the controller may *play* the card, so a
            // suspended land (e.g. an animated manland given suspend) is played as a land if able;
            // otherwise it remains exiled.
            if (!spellCastingService.playLandFromExileDuringResolution(gameData, player, exileCardId)) {
                gameLogService.append(gameData, GameLog.cardThenUnlessHidden(hidden, physicalCard,
                        " cannot be played and stays exiled."));
            }
            if (completeInput) inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        if (face == 0 && SplitCardCastSupport.isSplitCard(physicalCard)) {
            castSplitCard(gameData, player, physicalCard, returnToHandIfUnable, completeInput, Integer.MAX_VALUE,
                    null, baseGenericCost);
            return;
        }
        Card modalBackFace = physicalCard.isModalDoubleFaced() ? physicalCard.getBackFaceCard() : null;
        if (modalBackFace != null && face == MODAL_BACK_FACE_MODE) {
            // A modal double-faced card's face choice picks its back face (mode 1, as the hand cast's), which is cast as
            // that face alone, the card staying the spell's physical card (CR 712.8b, 712.8c).
            face = 1;
        }
        Card card = face == 1 || face == TRANSFORMED_BACK_FACE
                ? physicalCard.createRuntimeCopyWithFace(physicalCard.getBackFaceCard()) : physicalCard;
        ChooseOneEffect splitModes = card.getSpellEffects().stream()
                .filter(ChooseOneEffect::isCastersModal).map(ChooseOneEffect.class::cast)
                .filter(modal -> modal.options().stream().anyMatch(option -> option.manaCost() != null)
                        || (modal.choicesRequired() == 1 && !modal.modesMayRepeat()))
                .findFirst().orElse(null);
        List<CardEffect> chosenEffects = null;
        if (splitModes != null) {
            if (face < 2) {
                java.util.Map<String, Integer> modes = new java.util.LinkedHashMap<>();
                for (int mode = 0; mode < splitModes.options().size(); mode++) {
                    if (splitModes.options().get(mode).handOnly()) continue;
                    // A land face is played, not cast.
                    if (modalBackFace != null && mode + 2 == MODAL_BACK_FACE_MODE
                            && modalBackFace.hasType(CardType.LAND)) continue;
                    modes.put(splitModes.options().get(mode).label(), mode + 2);
                }
                interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(
                        playerId, null, null,
                        new ChoiceContext.ExileFreeCastFaceChoice(exileCardId, modes, grantHaste,
                                returnToHandIfUnable, suspendHaste, completeInput, baseGenericCost),
                        new ArrayList<>(modes.keySet()), "Choose which spell to cast."));
                return;
            }
            card = card.createRuntimeCopy();
            chosenEffects = new ArrayList<>(card.getCastingCostsAndSpellEffects());
            spellCastingService.prepareModalSpellCast(gameData, playerId, card, chosenEffects, face - 2);
        }
        boolean exileInsteadOfGraveyard = gameData.exilesInsteadOfGraveyard(exileCardId);
        if (!castingPermissionService.canCastDuringResolution(gameData, playerId, card)) {
            if (returnToHandIfUnable) returnExiledCardToHand(gameData, exileCardId);
            if (completeInput) inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        if (!castingPermissionService.canCastWithSpellTimingRestriction(gameData, playerId, card)
                || !castingPermissionService.canCastWithCastCondition(gameData, playerId, card)) {
            // "Cast this spell only ..." is a "can't" restriction that still applies to a free cast (CR 601.3,
            // CR 101.2), so a spell that can't legally be cast right now stays where it was.
            if (returnToHandIfUnable) returnExiledCardToHand(gameData, exileCardId);
            gameLogService.append(gameData, GameLog.cardThenUnlessHidden(hidden, card, " cannot be cast right now."));
            if (completeInput) inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        if (card.isCastOnlyFromGraveyard()) {
            if (returnToHandIfUnable) {
                returnExiledCardToHand(gameData, exileCardId);
                gameLogService.append(gameData,
                        GameLog.cardThenUnlessHidden(hidden, card,
                                " cannot be cast from exile and is put into its owner's hand."));
            } else {
                gameLogService.append(gameData,
                        GameLog.cardThenUnlessHidden(hidden, card,
                                " cannot be cast from exile and stays exiled."));
            }
            if (completeInput) inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        if (!additionalSpellCostService.satisfiableWithoutManaCost(gameData, playerId, card)) {
            if (returnToHandIfUnable) {
                returnExiledCardToHand(gameData, exileCardId);
            }
            gameLogService.append(gameData, GameLog.cardThenUnlessHidden(hidden, card,
                    " cannot be cast because its additional cost cannot be paid."));
            if (completeInput) inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        // A spell that can't choose the graveyard cards it must target can't be cast (CR 601.2c).
        if (!spellCastingService.hasRequiredGraveyardTargets(gameData, playerId, card,
                chosenEffects != null ? chosenEffects : card.getCastingCostsAndSpellEffects(), 0, null)) {
            if (returnToHandIfUnable) {
                returnExiledCardToHand(gameData, exileCardId);
                gameLogService.append(gameData, GameLog.cardThenUnlessHidden(hidden, card,
                        " has no valid targets and is put into its owner's hand."));
            } else {
                gameLogService.append(gameData, GameLog.cardThenUnlessHidden(hidden, card,
                        " has no valid targets and stays exiled."));
            }
            if (completeInput) inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        // Its kicker and the way it pays an "[A] or [B]" additional cost are announced before its targets
        // (CR 601.2b); each answer casts it again with the options it was started with.
        if (freeCastCostAnnouncementSupport.asksBeforeTargets(gameData, player.getId(), card, exileCardId,
                Zone.EXILE, new PayFreeCastCostIncreaseEffect.ExileCast(
                        new FreeCastKickerOffer(grantHaste, returnToHandIfUnable, suspendHaste, true, face,
                                baseGenericCost)))) {
            return;
        }
        String playerName = player.getUsername();
        StackEntryType spellType = exileCastTargetSupport.mapCardTypeToSpellType(card);
        List<CardEffect> spellEffects = freeCastCostAnnouncementSupport.announcedEffects(gameData, playerId, card,
                exileCardId, chosenEffects != null ? chosenEffects : card.getCastingCostsAndSpellEffects());

        // A spell with no declared target groups (auto-derived targeting) cannot be cast without a target.
        // A modal spell's targets belong to the chosen mode, whose effects were unwrapped above.
        boolean needsTarget = chosenEffects != null
                ? EffectResolution.needsTarget(spellEffects, List.of(), card.isAuraThatRequiresAttachment(),
                card.isEnchantPlayer())
                : EffectResolution.needsTarget(card) || (!card.getTargetGroups().isEmpty()
                && !EffectResolution.targetsOnlyWithEtbAbilities(card))
                || EffectResolution.needsSpellTarget(spellEffects);
        // Each candidate is judged as a target of the spell (hexproof, protection, its filter; CR 702.11b).
        List<UUID> firstCandidates = !needsTarget ? List.of()
                : exileCastTargetSupport.firstSlotCandidates(gameData, card, spellEffects, playerId);
        if (needsTarget && (card.getMinTargets() > 0 || card.getMaxTargets() == 0
                || !firstCandidates.isEmpty())) {
            boolean multiTarget = card.getMaxTargets() > 1;
            boolean hasLegalTargets = multiTarget
                    ? exileCastTargetSupport.hasLegalTargetSet(gameData, card, playerId)
                    : !firstCandidates.isEmpty();

            if (!hasLegalTargets) {
                gameData.spellsGrantedHasteOnEntry.remove(exileCardId);
                gameData.spellsGrantedSuspendHasteOnEntry.remove(exileCardId);
                if (returnToHandIfUnable) {
                    returnExiledCardToHand(gameData, exileCardId);
                    gameLogService.append(gameData,
                            GameLog.cardThenUnlessHidden(hidden, card,
                                    " has no valid targets and is put into its owner's hand."));
                } else {
                    gameLogService.append(gameData,
                            GameLog.cardThenUnlessHidden(hidden, card,
                                    " has no valid targets and stays exiled."));
                }
                log.info("Game {} - {} exile free-cast has no valid targets", gameData.id, card.getName());
                if (completeInput) inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
                return;
            }

            // Its cost increases are paid after its targets are chosen (CR 601.2c, 601.2g): when the pool can't pay
            // them, the target choice asks. The card stays exiled until its targets are chosen, when the
            // ExileCastSpellTarget flow puts it on the stack, so a cast that can't be completed leaves it there
            // (CR 601.2, 734.1).
            FreeCastCostIncreaseSupport.Payment payment = freeCastCostIncreaseSupport.payOrDefer(gameData, playerId,
                    card, exileCardId, Zone.EXILE, new PayFreeCastCostIncreaseEffect.ExileCast(
                            new FreeCastKickerOffer(grantHaste, returnToHandIfUnable, suspendHaste, true, face,
                                baseGenericCost)));
            if (payment == FreeCastCostIncreaseSupport.Payment.UNPAYABLE) {
                abandonForUnpaidCostIncrease(gameData, card, exileCardId, returnToHandIfUnable, completeInput,
                        baseGenericCost);
                return;
            }
            gameData.freeCastKickerDecidedIds.remove(exileCardId);
            if (grantHaste && card.hasType(CardType.CREATURE)) {
                gameData.spellsGrantedHasteOnEntry.add(exileCardId);
            }
            if (suspendHaste && card.hasType(CardType.CREATURE)) {
                gameData.spellsGrantedSuspendHasteOnEntry.add(exileCardId);
            }
            freeCastTargetSupport.begin(gameData, playerId, new PermanentChoiceContext.ExileCastSpellTarget(
                    card, playerId, spellEffects, spellType, false, List.of(), 0, false, 0,
                    false, false, null, exiledEntry.sourcePermanentId(), 0, physicalCard, returnToHandIfUnable),
                    card, spellEffects, 0, gameData.freeCastKickedIds.contains(card.getId()) || gameData.freeCastKickedIds.contains(exileCardId), firstCandidates,
                    "Choose a target for " + card.getName() + ".");

            gameLogService.append(gameData, GameLog.playerPlays(playerName, card,
                    costPhrase(baseGenericCost) + " — choosing target."));
            return;
        }

        if (EffectResolution.needsSpellTarget(spellEffects)
                && exileCastTargetSupport.flatSingleTargetCandidates(gameData, card, playerId).isEmpty()) {
            gameData.spellsGrantedHasteOnEntry.remove(exileCardId);
            gameData.spellsGrantedSuspendHasteOnEntry.remove(exileCardId);
            if (returnToHandIfUnable) {
                returnExiledCardToHand(gameData, exileCardId);
                gameLogService.append(gameData,
                        GameLog.cardThenUnlessHidden(hidden, card,
                                " has no valid targets and is put into its owner's hand."));
            } else {
                gameLogService.append(gameData,
                        GameLog.cardThenUnlessHidden(hidden, card,
                                " has no valid targets and stays exiled."));
            }
            log.info("Game {} - {} exile free-cast has no spell to target", gameData.id, card.getName());
            if (completeInput) inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        if (!payCostIncreases(gameData, playerId, card, exileCardId, grantHaste, returnToHandIfUnable, suspendHaste,
                completeInput, face, baseGenericCost)) {
            return;
        }
        gameData.removeFromExile(exileCardId);
        StackEntry stackEntry = new StackEntry(
                spellType, card, playerId, card.getName(),
                spellEffects, 0, (UUID) null, null
        );
        stackEntry.setExileInsteadOfGraveyard(exileInsteadOfGraveyard);
        stackEntry.setPhysicalCard(physicalCard);
        stackEntry.setCastWithAdventure(face == 1 && physicalCard.getCastingOption(AdventureCast.class).isPresent());
        stackEntry.setCastTransformed(face == TRANSFORMED_BACK_FACE);
        stackEntry.setOwnerIdOverride(exiledEntry.ownerId());
        stackEntry.setSourceZone(Zone.EXILE);
        stackEntry.setSuspendHasteOnEntry(suspendHaste && card.hasType(CardType.CREATURE));
        stackEntry.setKicked(gameData.freeCastKickedIds.remove(exileCardId));
        gameData.freeCastKickerDecidedIds.remove(exileCardId);
        if (grantHaste && card.hasType(CardType.CREATURE)) {
            gameData.spellsGrantedHasteOnEntry.add(exileCardId);
        }
        if (exileFreeCastQueueSupport.beginSacrificeCostIfNeeded(gameData, stackEntry)) return;
        CastOfferRounds.cast(gameData, stackEntry);
        gameData.stack.add(stackEntry);
        spellCastFinalizer.becomesCast(gameData, SpellCastFinalizer.BecomesCast.of(stackEntry, Zone.EXILE)
                .exiledFrom(exiledEntry)
                .logged(GameLog.playerPlays(playerName, card, costPhrase(baseGenericCost) + ".")));
        if (completeInput) inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
    }

    /**
     * Pays the spell's cost increases (CR 601.2f) once nothing else can stop the cast, from the pool or after a
     * payment question during which mana abilities may be activated (CR 601.2g); the question's answer resumes the
     * cast through {@link #resumeAfterCostIncreaseDecision}. When they can't be paid, the card stays exiled (or goes
     * to its owner's hand) and the flow ends as an uncast card's does.
     */
    private boolean payCostIncreases(GameData gameData, UUID playerId, Card card, UUID exileCardId,
                                     boolean grantHaste, boolean returnToHandIfUnable, boolean suspendHaste,
                                     boolean completeInput, int face, int baseGenericCost) {
        FreeCastCostIncreaseSupport.Payment payment = freeCastCostIncreaseSupport.payOrAsk(gameData, playerId, card,
                exileCardId, Zone.EXILE, new PayFreeCastCostIncreaseEffect.ExileCast(
                        new FreeCastKickerOffer(grantHaste, returnToHandIfUnable, suspendHaste, true, face,
                                baseGenericCost)));
        if (payment == FreeCastCostIncreaseSupport.Payment.PAID) {
            return true;
        }
        if (payment == FreeCastCostIncreaseSupport.Payment.UNPAYABLE) {
            abandonForUnpaidCostIncrease(gameData, card, exileCardId, returnToHandIfUnable, completeInput,
                    baseGenericCost);
        }
        return false;
    }

    /**
     * Answers the cost-increase payment question of a paused cast: paid, the cast is made again from its start with
     * the mana now in the pool; otherwise the card is not cast. Either way it ends through the input epilogue.
     */
    public void resumeAfterCostIncreaseDecision(GameData gameData, Player player, UUID exileCardId,
                                                FreeCastKickerOffer offer, boolean paid) {
        ExiledCardEntry exiled = gameData.findExiledCard(exileCardId);
        if (exiled == null) {
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        if (paid) {
            castSelectedFace(gameData, player, exileCardId, offer.grantHaste(), offer.returnToHandIfUnable(),
                    offer.suspendHaste(), true, offer.face(), offer.baseGenericCost());
            return;
        }
        abandonForUnpaidCostIncrease(gameData, exiled.card(), exileCardId, offer.returnToHandIfUnable(), true,
                offer.baseGenericCost());
    }

    private void abandonForUnpaidCostIncrease(GameData gameData, Card card, UUID exileCardId,
                                              boolean returnToHandIfUnable, boolean completeInput,
                                              int baseGenericCost) {
        gameData.spellsGrantedHasteOnEntry.remove(exileCardId);
        gameData.spellsGrantedSuspendHasteOnEntry.remove(exileCardId);
        gameData.freeCastKickerDecidedIds.remove(exileCardId);
        boolean hidden = gameData.isExiledFaceDown(exileCardId);
        if (returnToHandIfUnable) {
            returnExiledCardToHand(gameData, exileCardId);
        }
        gameLogService.append(gameData,
                GameLog.cardThenUnlessHidden(hidden, card, baseGenericCost > 0
                        ? " can't be cast: its cost isn't paid." : " can't be cast: its cost increase isn't paid."));
        if (completeInput) inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
    }

    /** Resumes a free cast that paused for its kicker offer, with the options it was started with. */
    public void resumeAfterKickerDecision(GameData gameData, Player player, UUID exileCardId,
                                          FreeCastKickerOffer offer) {
        castSelectedFace(gameData, player, exileCardId, offer.grantHaste(), offer.returnToHandIfUnable(),
                offer.suspendHaste(), offer.completeInput(), offer.face(), offer.baseGenericCost());
    }

    /** How the log says the cast paid: "without paying its mana cost", or "by paying {N}" (CR 118.9). */
    private static String costPhrase(int baseGenericCost) {
        return baseGenericCost > 0 ? " by paying {" + baseGenericCost + "}" : " without paying its mana cost";
    }

    /**
     * Casts an exiled split card as one half, chosen with its targets before it is put onto the stack
     * (CR 709.3); only a half whose mana value is at most {@code maxManaValue} and that {@code admits} accepts (any
     * when null) is offered, judged alone (CR 709.3a).
     */
    private void castSplitCard(GameData gameData, Player player, Card card, boolean returnToHandIfUnable,
                               boolean completeInput, int maxManaValue, java.util.function.Predicate<Card> admits,
                               int baseGenericCost) {
        SplitCardCast.ExileCast exileCast = returnToHandIfUnable
                ? SplitCardCast.ExileCast.ofCard().puttingIntoHandIfNotCast()
                : SplitCardCast.ExileCast.ofCard();
        if (!castingPermissionService.canCastDuringResolution(gameData, player.getId())) {
            if (returnToHandIfUnable) returnExiledCardToHand(gameData, card.getId());
            if (completeInput) inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        List<Integer> admittedHalves = admits == null ? null
                : splitCardCastSupport.modesMatching(gameData, card, player.getId(), admits);
        if (!splitCardCastSupport.beginFromExile(gameData, player.getId(), card, false, exileCast, maxManaValue,
                null, null, baseGenericCost, admittedHalves)) {
            if (!returnToHandIfUnable) {
                gameLogService.append(gameData, GameLog.cardThenUnlessHidden(gameData, card,
                        " has no half that can be cast and stays exiled."));
            }
            if (completeInput) inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
        }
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
