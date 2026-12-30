package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.filter.GraveyardCardPredicateTargetFilter;
import com.github.laxika.magicalvibes.service.target.GraveyardTargetGroups;
import com.github.laxika.magicalvibes.model.GraveyardTargets;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaDue;
import com.github.laxika.magicalvibes.model.text.ChoiceOption;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CastAssist;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.model.ExileCardsFromHandCastingCost;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.CastStep;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.EffectResolution;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.MultiGraveyardChoiceContext;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaPaidFor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.ManaSpendContext;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PrototypeCast;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.SpellFace;
import com.github.laxika.magicalvibes.model.TargetGroup;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.AnyOfCost;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseXValueCost;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.BeholdAndExileCost;
import com.github.laxika.magicalvibes.model.effect.BeholdCost;
import com.github.laxika.magicalvibes.model.effect.BuybackEffect;
import com.github.laxika.magicalvibes.model.effect.CasualtyCost;
import com.github.laxika.magicalvibes.model.effect.ChooseCreatureOrRevealCreatureCardCost;
import com.github.laxika.magicalvibes.model.effect.ChooseCreatureOrWarpedCardCost;
import com.github.laxika.magicalvibes.model.effect.ChooseCreatureTypeCost;
import com.github.laxika.magicalvibes.model.effect.PutOpponentOwnedExiledCardIntoGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.TeamworkCost;
import com.github.laxika.magicalvibes.model.effect.WaterbendCost;
import com.github.laxika.magicalvibes.model.effect.RemoveCountersForCostReductionEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeCreaturesForCostReductionEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.DiscardRandomCardCost;
import com.github.laxika.magicalvibes.model.effect.CollectEvidenceCost;
import com.github.laxika.magicalvibes.model.effect.DiscardXCardsCost;
import com.github.laxika.magicalvibes.model.effect.ExileCardFromHandCost;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.ForageCost;
import com.github.laxika.magicalvibes.model.effect.LandDropCost;
import com.github.laxika.magicalvibes.model.effect.EscalateCost;
import com.github.laxika.magicalvibes.model.effect.ExilePermanentCost;
import com.github.laxika.magicalvibes.model.effect.PayLifeCost;
import com.github.laxika.magicalvibes.model.effect.PayManaCost;
import com.github.laxika.magicalvibes.model.effect.PutCounterOnControlledCreatureCost;
import com.github.laxika.magicalvibes.model.effect.ReturnPermanentToHandCost;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.TapAnyNumberOfPermanentsCost;
import com.github.laxika.magicalvibes.model.effect.TapCreaturesForManaCost;
import com.github.laxika.magicalvibes.model.effect.TapMultiplePermanentsCost;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.DealDividedDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DistributeCountersAmongTargetsEffect;
import com.github.laxika.magicalvibes.model.effect.KickerEffect;
import com.github.laxika.magicalvibes.model.effect.PreventDividedDamageEffect;
import com.github.laxika.magicalvibes.model.effect.RepeatableAdditionalManaCost;
import com.github.laxika.magicalvibes.model.effect.RevealCardFromHandCost;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.cast.CastCandidate;
import com.github.laxika.magicalvibes.service.cast.CastLegality;
import com.github.laxika.magicalvibes.service.cast.CastOption;
import com.github.laxika.magicalvibes.service.cast.CastStart;
import com.github.laxika.magicalvibes.service.cast.CastingCostService;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.service.cast.LandPlayLegality;
import com.github.laxika.magicalvibes.service.cast.PotentialManaService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.ConditionContext;
import com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.cost.AdditionalSpellCostService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.service.target.ValidTargetService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.IntUnaryOperator;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * Asks the caster of a cast whose {@link CastRequest} leaves steps open ({@link CastRequest#openSteps}) for each of
 * them, in the order a cast announces them (CR 601.2b, 601.2c): its face before the card moves (CR 712.8b), then its
 * modes, whether it pays its kicker and its buyback, how many times it pays its repeatable additional costs, its X,
 * how many Phyrexian mana symbols it pays with life, its targets, the card it reveals for an additional cost, and the
 * cards it exiles for delve once its total cost is known
 * (CR 702.66b). A step that doesn't apply to the face cast closes without
 * a question, and so does one with a single legal answer, other than a target. Each question offers only the legal
 * answers; the answer closes the step and the cast is made again with it ({@link CastSessionService}).
 */
@Component
public class CastAnnouncer {

    /** The payment step's answer that pays the total cost with the mana its caster now has. */
    public static final String PAY = "Pay";
    /** The payment step's answer that doesn't cast the spell. */
    public static final String DONT_PAY = "Don't cast it";

    /** As {@link #DONT_PAY}, for the mana cost of a land, which is played rather than cast (CR 116.2a). */
    public static final String DONT_PAY_FOR_LAND = "Don't play it";
    /**
     * The modes step's answer that pays the optional additional cost whose payment makes the spell choose every mode,
     * and chooses them all ({@link #allModesCost}).
     */
    public static final String PAY_FOR_ALL_MODES = "Pay the additional cost and choose every mode";
    /** The modes step's answer that pays the spell's entwine cost and chooses every mode (CR 702.42a). */
    public static final String ENTWINE = "Pay entwine and choose every mode";
    /** The costs step's answer that pays an optional waterbend cost. */
    public static final String WATERBEND = "Waterbend";
    /** The costs step's answer that doesn't pay an optional waterbend cost. */
    public static final String DONT_WATERBEND = "Don't waterbend";
    /** The costs step's answer that declines an optional cost that chooses a creature type. */
    public static final String DONT_CHOOSE_TYPE = "Don't choose a creature type";

    @Autowired @Lazy private SpellCastingService spellCastingService;
    @Autowired @Lazy private FreeCastChecks freeCastChecks;
    @Autowired @Lazy private CastPayability castPayability;
    @Autowired @Lazy private CastTargetSupport castTargetSupport;
    @Autowired @Lazy private AdditionalSpellCostService additionalSpellCostService;
    @Autowired @Lazy private CastingCostService castingCostService;
    @Autowired @Lazy private CastCosts castCosts;
    @Autowired @Lazy private CastCostQuestions castCostQuestions;
    @Autowired @Lazy private PotentialManaService potentialManaService;
    @Autowired @Lazy private com.github.laxika.magicalvibes.service.GameActionAvailabilityService
            gameActionAvailabilityService;
    @Autowired @Lazy private InteractionHandlerRegistry interactionHandlerRegistry;
    @Autowired @Lazy private AmountEvaluationService amountEvaluationService;
    @Autowired @Lazy private ConditionEvaluationService conditionEvaluationService;
    @Autowired @Lazy private ValidTargetService validTargetService;
    @Autowired @Lazy private GraveyardTargetGroups graveyardTargetGroups;
    @Autowired @Lazy private PlayerInputService playerInputService;
    @Autowired @Lazy private com.github.laxika.magicalvibes.service.battlefield.GameQueryService gameQueryService;
    @Autowired @Lazy private CastingPermissionService castingPermissionService;
    @Autowired @Lazy private CastLegality castLegality;
    @Autowired @Lazy private LandPlayLegality landPlayLegality;
    @Autowired @Lazy private com.github.laxika.magicalvibes.service.battlefield.MutationSupport mutationSupport;

    /**
     * Announces the face {@code card} is cast as, before it moves (CR 712.8b): of the faces the effect lets it be cast
     * as ({@link CastSource.ResolutionCast#faces}), those that are nonland spells that may be cast from where it is,
     * each judged by its own characteristics (CR 601.3, 712.8c, 716.3a). With one, the request casts it; with two,
     * its caster is asked and nothing is returned. A split card's half is a mode of its spell, so it is asked with
     * the modes ({@link #announceModes}), each half judged there by its own characteristics (CR 709.3a).
     *
     * @return the request with its face announced, or {@code null} when its caster is asked
     * @throws IllegalStateException when no face can be cast
     */
    public CastRequest announceFace(GameData gameData, Player player, Card card, CastRequest request,
                                    CastSource source) {
        if (!request.isOpen(CastStep.FACE)) {
            return request;
        }
        if (SplitCards.isSplitCard(card)) {
            return withFace(request, SpellFace.CARD);
        }
        CastSource.ResolutionCast resolution = source.resolution();
        Map<String, Integer> faces = new LinkedHashMap<>();
        for (SpellFace face : SpellFace.values()) {
            Card characteristics = characteristics(card, face);
            if (characteristics != null && !characteristics.hasType(CardType.LAND)
                    && (resolution == null ? SpellFace.CASTABLE.contains(face) : resolution.allows(face))
                    && faceMayBeCast(gameData, player.getId(), characteristics, source.zone())) {
                faces.put(faceLabel(characteristics, face), face.ordinal());
            }
        }
        if (faces.isEmpty()) {
            throw new IllegalStateException("No face of the card can be cast");
        }
        if (faces.size() == 1) {
            return withFace(request, SpellFace.values()[faces.values().iterator().next()]);
        }
        GameData.SpellCastReplay cast = new GameData.SpellCastReplay(player, request, card.getId(), null, null,
                source, null, false, null);
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(player.getId(), null, null,
                new ChoiceContext.CastStepChoice(cast, CastStep.FACE, card, faces, List.of()),
                new ArrayList<>(faces.keySet()), "Choose which spell to cast."));
        return null;
    }

    /**
     * Announces the face {@code card} is cast as by a cast its player begins (CR 601.2a, 712.8b, 716.3): of the faces
     * it may be cast as, those that are nonland spells nothing prohibits casting from {@code zone} and that
     * {@code timing} lets be cast now, each judged by its own characteristics (CR 601.3, 712.8c, 716.3a). With one, the
     * request casts it; with several, the cast stops and its caster is asked ({@link CastStepStop}). A split card's
     * half is a mode of its spell, asked with the modes (CR 709.3).
     *
     * <p>A card in a hand may also be played as each of its faces that is a land its player may play now (CR 305.1,
     * 712.9), unless the cast names an alternative cost, which only a spell pays (CR 118.9a). Beside such a face a
     * spell its caster couldn't cast with all the mana they could make isn't offered, so a card that can only be played
     * is played unasked, but for one whose player said they would pay its mana cost.
     *
     * <p>{@code namedCard} are the characteristics the card has when it is cast as though it were the card a static
     * effect names, {@code null} when none offers it or the request says which it casts. They are a further answer, as
     * is the card itself when the request names that face: naming a face doesn't choose between the two.
     *
     * @throws IllegalStateException when no face can be cast or played now
     */
    CastRequest announcePlayerFace(GameData gameData, UUID playerId, Card card, CastRequest request, Zone zone,
                                   Predicate<Card> timing, Card namedCard) {
        boolean faceOpen = request.isOpen(CastStep.FACE);
        if (!faceOpen && namedCard == null) {
            return zone == Zone.HAND && gameData.castSourceOf(playerId) == null
                    ? playingNamedLand(gameData, request, card) : request;
        }
        if (namedCard == null && SplitCards.isSplitCard(card)) {
            return withFace(request, SpellFace.CARD);
        }
        if (namedCard == null && card.getMorphCost() != null
                && HandAlternativeCost.PRINTED_ID.equals(gameData.announcedAlternativeCostId)) {
            // Naming the morph cost casts the card face down: its face-up characteristics aren't judged (CR 702.37c).
            return withFace(request, SpellFace.CARD);
        }
        boolean namesManaCost = HandAlternativeCost.MANA_COST_ID.equals(gameData.announcedAlternativeCostId);
        Set<SpellFace> landFaces = faceOpen && zone == Zone.HAND && gameData.castSourceOf(playerId) == null
                && (gameData.announcedAlternativeCostId == null || namesManaCost) && !request.forceAlternateCost()
                ? playableLandFaces(gameData, playerId, card) : Set.of();
        Map<String, Integer> faces = new LinkedHashMap<>();
        Set<SpellFace> offered = faceOpen ? EnumSet.copyOf(SpellFace.CASTABLE) : EnumSet.of(SpellFace.CARD);
        offered.add(SpellFace.NAMED_CARD);
        for (SpellFace face : offered) {
            if (landFaces.contains(face)) {
                faces.put("Play " + landCharacteristics(card, face).getName(), face.ordinal());
                continue;
            }
            Card characteristics = face == SpellFace.NAMED_CARD ? namedCard : characteristics(card, face);
            if (characteristics != null && !characteristics.hasType(CardType.LAND)
                    && playerFaceMayBeCast(gameData, playerId, characteristics, zone)
                    && timing.test(characteristics)
                    && (landFaces.isEmpty() || castableFromHand(gameData, playerId, characteristics))) {
                faces.put(faceLabel(characteristics, face), face.ordinal());
            }
        }
        if (faces.isEmpty()) {
            throw new IllegalStateException(landCharacteristics(card, SpellFace.CARD) != null
                    ? "The land can't be played now" : "No face of the card can be cast now");
        }
        if (faces.size() == 1 && !(namesManaCost && !landFaces.isEmpty())) {
            return withPlayerFace(gameData, request, card, SpellFace.values()[faces.values().iterator().next()]);
        }
        String prompt = landFacePrompt(faces.size(), landFaces.size());
        throw new CastStepStop(request, cast -> interactionHandlerRegistry.begin(gameData,
                new PendingInteraction.ColorChoice(playerId, null, null,
                        new ChoiceContext.CastStepChoice(cast, CastStep.FACE, card, faces, List.of()),
                        new ArrayList<>(faces.keySet()), prompt)));
    }

    /**
     * The faces {@code playerId} may cast or play now of the card {@code start} names in exile, outside the game, on top
     * of a library, or in a graveyard to be played from there, when one of them is a land face of a modal double-faced
     * card they may play (CR 712.9); a spell counts when they could pay for it with all the mana they could make. Empty
     * for any other card: it is cast, or played as the one land it is, with no face to ask here. So is a cast that names
     * an alternative cost other than its mana cost, which only a spell pays (CR 118.9a).
     */
    Map<SpellFace, CastOption> landCardFaces(GameData gameData, UUID playerId, CastStart start) {
        if (start.forcesAlternativeCost() || start.alternativeCostId() != null
                && !start.alternativeCostId().equals(HandAlternativeCost.MANA_COST_ID)) {
            return Map.of();
        }
        Card card = switch (start.source()) {
            case CastStart.Source.Exile exile -> {
                ExiledCardEntry entry = gameData.findExiledCard(exile.cardId());
                yield entry != null ? entry.card() : SpellCastingService.outsideGameCard(gameData, playerId, exile.cardId());
            }
            case CastStart.Source.LibraryTop top -> topCard(gameData, playerId, top.ownerId());
            case CastStart.Source.Graveyard graveyard when graveyard.land() -> {
                List<Card> cards = gameData.playerGraveyards.getOrDefault(playerId, List.of());
                yield graveyard.index() >= 0 && graveyard.index() < cards.size() ? cards.get(graveyard.index()) : null;
            }
            case CastStart.Source.Graveyard ignored -> null;
            case CastStart.Source.Hand ignored -> null;
            case CastStart.Source.Command ignored -> null;
        };
        if (card == null || !card.isModalDoubleFaced() || landCharacteristics(card, SpellFace.CARD) == null
                && landCharacteristics(card, SpellFace.BACK_FACE) == null) {
            return Map.of();
        }
        Map<SpellFace, CastOption> faces = new EnumMap<>(SpellFace.class);
        for (ManaPool pool : List.of(gameData.playerManaPools.get(playerId),
                potentialManaService.buildManaWindowPool(gameData, playerId))) {
            List<CastOption> options = switch (start.source()) {
                case CastStart.Source.Exile ignored -> castLegality.exileCasts(gameData, playerId, pool);
                case CastStart.Source.LibraryTop ignored -> castLegality.libraryTopCasts(gameData, playerId, pool);
                default -> castLegality.legalCasts(gameData, playerId, Zone.GRAVEYARD, playerId, pool, 0).stream()
                        .filter(CastOption::landPlay).toList();
            };
            for (CastOption option : options) {
                if (option.cardId().equals(card.getId()) && (option.face() == CastOption.Face.FRONT
                        || option.face() == CastOption.Face.BACK)) {
                    faces.putIfAbsent(option.face() == CastOption.Face.BACK ? SpellFace.BACK_FACE : SpellFace.CARD,
                            option);
                }
            }
        }
        return faces.values().stream().anyMatch(CastOption::landPlay) ? faces : Map.of();
    }

    private Card topCard(GameData gameData, UUID playerId, UUID namedOwnerId) {
        UUID ownerId = castingPermissionService.resolveLibraryTopOwner(gameData, playerId, namedOwnerId);
        List<Card> library = ownerId == null ? List.of() : gameData.playerDecks.getOrDefault(ownerId, List.of());
        return library.isEmpty() ? null : library.getFirst();
    }

    /**
     * Asks {@code player} which of {@code faces} ({@link #landCardFaces}) they cast or play the card {@code start} names
     * as, before anything of it begins; {@link CastSessionService} begins that face with the answer.
     */
    void askLandCardFace(GameData gameData, Player player, CastStart start, Map<SpellFace, CastOption> faces) {
        CastOption first = faces.values().iterator().next();
        CastSource source = switch (first.zone()) {
            case LIBRARY -> new CastSource.LibraryTop(first.zoneOwnerId(), start.castPermissionId());
            case GRAVEYARD -> new CastSource.Graveyard(first.zoneOwnerId(), first.cardId(), null);
            case OUTSIDE_GAME -> new CastSource.OutsideGame(first.cardId(), null);
            default -> new CastSource.Exile(first.cardId(), first.zone());
        };
        GameData.SpellCastReplay asked = new GameData.SpellCastReplay(player, CastRequest.forCard(first.cardId())
                .openSteps(EnumSet.allOf(CastStep.class)).build(), first.cardId(), null, null, source,
                start.alternativeCostId(), false, null);
        Card card = new StoppedCastQuestion(asked, CastStep.FACE.name(), true).physicalCard(gameData);
        Map<String, Integer> answers = new LinkedHashMap<>();
        faces.forEach((face, option) -> answers.put(option.landPlay()
                ? "Play " + landCharacteristics(card, face).getName()
                : faceLabel(characteristics(card, face), face), face.ordinal()));
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(player.getId(), null, null,
                new ChoiceContext.CastStepChoice(asked, CastStep.FACE, card, answers, List.of()),
                new ArrayList<>(answers.keySet()), landFacePrompt(answers.size(),
                (int) faces.values().stream().filter(CastOption::landPlay).count())));
    }

    /** Whether {@code question} is {@link #askLandCardFace}'s: a face asked of a card that isn't in a hand, one a land. */
    static boolean asksLandCardFace(ChoiceContext.CastStepChoice question) {
        CastSource source = question.cast().castSource();
        return question.step() == CastStep.FACE && source != null && source.resolution() == null
                && question.answers().values().stream()
                .anyMatch(face -> landCharacteristics(question.face(), SpellFace.values()[face]) != null);
    }

    private static String landFacePrompt(int faces, int landFaces) {
        return landFaces == 0 ? "Choose which spell to cast."
                : landFaces == faces ? "Choose which land to play."
                : "Choose whether to cast the spell or play the land.";
    }

    /** The faces of {@code card}, in the hand its player plays from, that are lands they may play now. */
    private Set<SpellFace> playableLandFaces(GameData gameData, UUID playerId, Card card) {
        Set<SpellFace> faces = EnumSet.noneOf(SpellFace.class);
        for (SpellFace face : List.of(SpellFace.CARD, SpellFace.BACK_FACE)) {
            Card land = landCharacteristics(card, face);
            if (land != null && landPlayLegality.checkBesidesManaCost(gameData, inHand(gameData, playerId, land))
                    .isEmpty()) {
                faces.add(face);
            }
        }
        return faces;
    }

    /**
     * The characteristics {@code card} is played with as {@code face}, its own or a modal double-faced card's back
     * face (CR 712.9), or {@code null} when that face isn't a land.
     */
    static Card landCharacteristics(Card card, SpellFace face) {
        return switch (face) {
            case CARD -> card.hasType(CardType.LAND) ? card : null;
            case BACK_FACE -> CastingPermissionService.modalBackLandCharacteristics(card);
            default -> null;
        };
    }

    /** Whether {@code playerId} could cast {@code face} from the hand they cast from with the mana they could make. */
    private boolean castableFromHand(GameData gameData, UUID playerId, Card face) {
        CastCandidate candidate = inHand(gameData, playerId, face);
        return castLegality.faceCastable(gameData, candidate, gameData.playerManaPools.get(playerId))
                || castLegality.faceCastable(gameData, candidate,
                potentialManaService.buildManaWindowPool(gameData, playerId));
    }

    private static CastCandidate inHand(GameData gameData, UUID playerId, Card face) {
        return new CastCandidate(playerId, face, Zone.HAND, SpellCastingService.handOwnerOf(gameData, playerId));
    }

    /**
     * Whether {@code face}, the characteristics a spell is cast with, may be cast from {@code zone} by a cast its player
     * begins: no rule or effect prohibits it (CR 601.3: {@link CastingPermissionService#isSpellCastingAllowed}, a zone
     * restriction, its own "cast this spell only ..." restriction) and its additional costs that take objects or life
     * could be paid. Its timing is judged apart.
     */
    private boolean playerFaceMayBeCast(GameData gameData, UUID playerId, Card face, Zone zone) {
        return (zone == Zone.GRAVEYARD || !face.isCastOnlyFromGraveyard())
                && gameQueryService.canCastSpellFromZone(gameData, face, zone, playerId)
                && castingPermissionService.isSpellCastingAllowed(gameData, playerId, face)
                && castingPermissionService.canCastWithSpellTimingRestriction(gameData, playerId, face)
                && additionalCostsPayable(gameData, playerId, face);
    }

    /**
     * Whether {@code face}, the characteristics a spell is cast with, may be cast from {@code zone} while an effect
     * resolves: nothing prohibits it ({@link CastingPermissionService#canCastDuringResolution(GameData, UUID, Card,
     * Zone)}, CR 601.3) and its additional costs that take objects or life could be paid.
     */
    private boolean faceMayBeCast(GameData gameData, UUID playerId, Card face, Zone zone) {
        return castingPermissionService.canCastDuringResolution(gameData, playerId, face, zone)
                && additionalCostsPayable(gameData, playerId, face);
    }

    /**
     * Whether {@code playerId} could pay each of {@code face}'s additional costs that takes objects or life, as a face
     * whose cost can't be paid can't be cast (CR 118.3, 601.2h): an "[A] or [B]" cost when a side could be paid, a
     * side of mana judged with the rest of the cast's mana as it is paid. Other costs are judged as the cast pays them.
     */
    private boolean additionalCostsPayable(GameData gameData, UUID playerId, Card face) {
        for (CostEffect cost : face.getCastingCosts()) {
            boolean payable = cost instanceof AnyOfCost anyOf
                    ? anyOf.alternatives().stream().anyMatch(side -> side instanceof PayManaCost
                    || costPayable(gameData, playerId, face, side))
                    : costPayable(gameData, playerId, face, cost);
            if (!payable) {
                return false;
            }
        }
        return true;
    }

    private boolean costPayable(GameData gameData, UUID playerId, Card face, CostEffect cost) {
        boolean judged = cost instanceof SacrificePermanentCost sacrifice ? !sacrifice.xForm()
                : asksPermanents(face, cost) || cost instanceof PayLifeCost || cost instanceof LandDropCost
                || cost instanceof DiscardRandomCardCost || cost instanceof DiscardCardTypeCost
                || cost instanceof BeholdAndExileCost || cost instanceof RevealCardFromHandCost
                || cost instanceof ExileCardsFromGraveyardCost exile && exile.exactCount()
                || cost instanceof CollectEvidenceCost || cost instanceof ForageCost
                || cost instanceof ChooseCreatureOrRevealCreatureCardCost
                || cost instanceof ChooseCreatureOrWarpedCardCost
                || cost instanceof PutOpponentOwnedExiledCardIntoGraveyardCost;
        return !judged || additionalSpellCostService.alternativeSatisfiable(gameData, playerId, face, cost, true);
    }

    /** The face step's answer that casts {@code characteristics}, those of {@code face}. */
    private static String faceLabel(Card characteristics, SpellFace face) {
        return "Cast " + characteristics.getName() + (face == SpellFace.PROTOTYPED ? " prototyped" : "");
    }

    /**
     * {@link #withFace} for a cast its player begins, which also says whether the card is cast as though it were the
     * card a static effect names. A {@code face} of {@code card} that is a land is played, which chooses nothing else
     * (CR 116.2a), so every other step closes too, but for the payment of a land that has a mana cost.
     */
    static CastRequest withPlayerFace(GameData gameData, CastRequest request, Card card, SpellFace face) {
        return playingLand(gameData, withFace(request, face).toBuilder().asNamedCard(face == SpellFace.NAMED_CARD)
                .build(), landCharacteristics(card, face));
    }

    /** {@code request}, which names its face, choosing nothing else when that face of {@code card} is played as a land. */
    private static CastRequest playingNamedLand(GameData gameData, CastRequest request, Card card) {
        if (request.adventure() || request.castFaceDown() || request.forceAlternateCost()
                || gameData.announcedAlternativeCostId != null) {
            return request;
        }
        return playingLand(gameData, request, landCharacteristics(card,
                card.isModalDoubleFaced() && request.xValue() == 1 ? SpellFace.BACK_FACE : SpellFace.CARD));
    }

    private static CastRequest playingLand(GameData gameData, CastRequest request, Card land) {
        return land == null ? request : request.toBuilder()
                .openSteps(gameData.manaCostOf(land) == null || !request.isOpen(CastStep.PAYMENT)
                        ? Set.of() : Set.of(CastStep.PAYMENT)).build();
    }

    /** {@code request} casting {@code face} of its card, the face step closed. */
    static CastRequest withFace(CastRequest request, SpellFace face) {
        CastRequest.Builder builder = request.answering(CastStep.FACE).toBuilder();
        switch (face) {
            case ADVENTURE -> builder.adventure(true);
            case BACK_FACE -> builder.xValue(1);
            case PROTOTYPED -> builder.prototyped(true);
            case FACE_DOWN -> builder.castFaceDown(true);
            case NAMED_CARD -> builder.asNamedCard(true);
            case CARD, TRANSFORMED -> { }
            case FIRST_HALF, SECOND_HALF -> throw new IllegalArgumentException("A split card's half is a mode");
        }
        return builder.build();
    }

    /**
     * The characteristics {@code card} is cast with as {@code face}, or {@code null} when it has no such face: a split
     * card's half has that half's characteristics alone (CR 709.3b), and the card cast as itself both halves'
     * (CR 702.102b); a transforming double-faced card cast transformed its back face's (CR 712.8a).
     */
    public static Card characteristics(Card card, SpellFace face) {
        return switch (face) {
            case CARD -> card;
            case ADVENTURE -> CastingPermissionService.adventureSpellCharacteristics(card);
            case BACK_FACE -> CastingPermissionService.modalBackFaceSpellCharacteristics(card);
            case FIRST_HALF -> splitHalf(card, 0);
            case SECOND_HALF -> splitHalf(card, 1);
            case PROTOTYPED -> PrototypeCast.prototypedCharacteristics(card);
            case FACE_DOWN -> card.getMorphCost() == null ? null
                    : CastingPermissionService.faceDownSpellCharacteristics(card);
            case TRANSFORMED -> transformedCharacteristics(card);
            // A static effect gives them, not the card.
            case NAMED_CARD -> null;
        };
    }

    /**
     * The characteristics {@code card} is cast with transformed, its back face up (CR 712.8a): the card's identity with
     * its back face's characteristics alone; {@code null} for a card that isn't a transforming double-faced card (a
     * modal double-faced card, an adventurer card, a single-faced card).
     */
    public static Card transformedCharacteristics(Card card) {
        Card backFace = card.getBackFaceCard();
        return backFace != null && !card.isModalDoubleFaced() && !card.hasInsetSpell()
                ? card.createRuntimeCopyWithFace(backFace) : null;
    }

    /**
     * Adds {@link SpellFace#PROTOTYPED} to {@code faces}, those {@code card} may be cast as, when {@code admits} the
     * characteristics it has cast prototyped: an effect that lets the card be cast lets it be cast that way too
     * (CR 719.3a).
     */
    public static void addPrototyped(Set<SpellFace> faces, Card card, Predicate<Card> admits) {
        Card prototyped = PrototypeCast.prototypedCharacteristics(card);
        if (prototyped != null && admits.test(prototyped)) {
            faces.add(SpellFace.PROTOTYPED);
        }
    }

    /**
     * The faces {@code card} may be cast as whose own characteristics {@code admits} (CR 709.3a, 712.8c, 716.3a): what
     * an effect that lets "a [kind of] spell" be cast offers.
     */
    public static Set<SpellFace> facesWhere(Card card, Predicate<Card> admits) {
        Set<SpellFace> faces = EnumSet.noneOf(SpellFace.class);
        for (SpellFace face : SpellFace.CASTABLE) {
            Card characteristics = characteristics(card, face);
            if (characteristics != null && admits.test(characteristics)) {
                faces.add(face);
            }
        }
        return faces;
    }

    private static Card splitHalf(Card card, int index) {
        if (!SplitCards.isSplitCard(card)) {
            return null;
        }
        Card half = card.createRuntimeCopy();
        half.applySplitHalf(card.getSplitHalves().get(index));
        return half;
    }

    /** The face the mode {@code modeIndex} of the split card {@code card} casts: a half, or both (fuse). */
    public static SpellFace splitFace(Card card, int modeIndex) {
        return modeIndex == 0 ? SpellFace.FIRST_HALF
                : modeIndex < card.getSplitHalves().size() ? SpellFace.SECOND_HALF : SpellFace.CARD;
    }

    /**
     * Announces the modes of the modal spell {@code face} (CR 601.2b, 700.2), the cast still in its first step: with
     * a single legal selection the request names it, else the cast stops to ask the first mode. A face that isn't
     * modal, or a modal double-faced card's back face (its X selects the face), closes the step. A kicker that changes
     * how many modes may be chosen ("if this spell was kicked, choose any number instead") is asked first, both being
     * part of the one announcement of CR 601.2b.
     *
     * @return the request with its modes announced
     * @throws CastStepStop when its caster is asked
     * @throws IllegalStateException when no mode can be chosen
     */
    CastRequest announceModes(GameData gameData, UUID playerId, Card physicalCard, Card face, CastRequest request) {
        if (!request.isOpen(CastStep.MODES)) {
            return request;
        }
        ChooseOneEffect modal = face == null ? null : modalOf(face);
        if (modal == null || face != physicalCard && physicalCard.isModalDoubleFaced()) {
            return request.answering(CastStep.MODES);
        }
        if (selectsFace(physicalCard)) {
            // Its face, announced already (CR 712.8b), is the mode: the front face casts the first.
            return withModes(request, modal, List.of(0));
        }
        ChooseOneEffect castModal = modalAsCast(gameData, face, modal, gameData.castSourceOf(playerId));
        if (request.isOpen(CastStep.KICKER) && CastPayability.kickerChangesModeCount(face)) {
            KickerEffect kicker = gameData.kickerOf(face);
            if (kicker != null && offersKicker(gameData, playerId, gameData.castingSourceZone(playerId), physicalCard,
                    face, kicker, paysManaCost(gameData, playerId, physicalCard))) {
                askKicker(gameData, playerId, face, kicker, request);
            }
            request = request.answering(CastStep.KICKER);
        }
        ModeQuestion question = modeQuestion(gameData, playerId, physicalCard.getId(), face, modal, castModal,
                List.of(), request.kicked(), gameData.castSourceOf(playerId), gameData.announcedAlternativeCostId);
        if (question.offered().isEmpty()) {
            throw new IllegalStateException("No mode of the spell can be chosen");
        }
        Map<String, Integer> allModes = allModesAnswer(gameData, playerId, physicalCard.getId(), face, castModal,
                question, request.kicked());
        // A price that depends on the half cast is set by the answer (CastSource.withHalfChosen).
        CastSource castSource = gameData.castSourceOf(playerId);
        boolean priceDependsOnHalf = castSource != null && castSource.resolution() != null
                && !castSource.resolution().halfPrices().isEmpty();
        if (allModes.isEmpty() && question.offered().size() == 1 && !question.mayStop() && !priceDependsOnHalf
                && question.maximumChoices() == 1) {
            return withModes(request, castModal, List.copyOf(question.offered().values()));
        }
        throw new CastStepStop(request, cast -> askModes(gameData, cast, face, question, List.of(), allModes));
    }

    /**
     * The answer of the modes step that pays {@code face}'s optional additional cost whose payment makes it choose
     * every mode ({@link #allModesCost}), announced with the modes (CR 601.2b, 700.2): offered, beside the modes the
     * spell may choose without paying it ({@code question}), when every mode of {@code castModal} could be chosen and
     * its caster could pay the cost: a creature they control could get its counters, or their untapped creatures
     * have the total power teamwork asks. A spell with entwine is offered its entwine answer instead
     * ({@link #entwineAnswer}). Empty otherwise.
     */
    private Map<String, Integer> allModesAnswer(GameData gameData, UUID playerId, UUID cardId, Card face,
                                                ChooseOneEffect castModal, ModeQuestion question, boolean kicked) {
        EscalateCost escalate = escalateOf(face);
        if (escalate != null && escalate.kind() == EscalateCost.Kind.ENTWINE) {
            return entwineAnswer(gameData, playerId, cardId, face, castModal, escalate, kicked);
        }
        CostEffect cost = allModesCost(face);
        if (cost == null || question.offered().size() < castModal.options().size()) {
            return Map.of();
        }
        List<UUID> candidates = additionalSpellCostService.costPermanentCandidates(gameData, playerId, cost);
        boolean payable = cost instanceof TeamworkCost teamwork
                ? castCostQuestions.greatestTotalPower(gameData, candidates) >= teamwork.requiredPower()
                : !candidates.isEmpty();
        return payable ? Map.of(PAY_FOR_ALL_MODES, ChoiceContext.CastStepChoice.ALL_MODES) : Map.of();
    }

    /**
     * The answer of the modes step that pays {@code face}'s entwine cost and chooses every mode of {@code castModal}
     * instead of the number specified (CR 702.42a), announced with the modes (CR 601.2b): offered when the spell has
     * more modes than it must choose, every mode chosen together has a legal set of targets (CR 601.2c), and its
     * caster could pay entwine beside the rest of the cast ({@link #escalatePayable}, CR 601.2h). Empty otherwise.
     */
    private Map<String, Integer> entwineAnswer(GameData gameData, UUID playerId, UUID cardId, Card face,
                                               ChooseOneEffect castModal, EscalateCost entwine, boolean kicked) {
        int every = castModal.options().size();
        if (every <= castModal.choicesRequired()
                || !escalatePayable(gameData, playerId, cardId, face, gameData.castSourceOf(playerId), castModal,
                entwine, every)) {
            return Map.of();
        }
        List<Integer> allButLast = new ArrayList<>();
        for (int i = 0; i < every - 1; i++) {
            allButLast.add(i);
        }
        boolean legal = freeCastChecks.legalNextModeIndices(gameData, face.createRuntimeCopy(), playerId,
                castModal, allButLast, every, kicked, gameData.castingSourceZone(playerId)).contains(every - 1);
        return legal ? Map.of(ENTWINE, ChoiceContext.CastStepChoice.ALL_MODES) : Map.of();
    }

    /** {@code face}'s escalate or entwine cost, or {@code null}. */
    static EscalateCost escalateOf(Card face) {
        return face.getCastingCosts().stream()
                .filter(EscalateCost.class::isInstance)
                .map(EscalateCost.class::cast)
                .findFirst().orElse(null);
    }

    /**
     * Whether the caster {@code playerId} could pay {@code escalate}, the escalate or entwine cost of {@code face}
     * whose card is {@code cardId}, cast from {@code source}, for {@code modes} modes of {@code modal}, beside the
     * rest of the cast (CR 601.2h, 702.42a, 702.120a): its mana with the mana cost or the price the cast pays instead, with the
     * cost changes that apply, from the mana window (a cast without paying its mana cost still pays it, an additional
     * cost, CR 118.9d); a card of their hand, the card cast aside, to discard for each payment; or the untapped
     * permanents to tap, or the permanents to sacrifice, each payment takes.
     */
    private boolean escalatePayable(GameData gameData, UUID playerId, UUID cardId, Card face, CastSource source,
                                    ChooseOneEffect modal, EscalateCost escalate, int modes) {
        int payments = escalate.payments(modes, modal.choicesRequired());
        if (payments == 0) {
            return true;
        }
        if (escalate.manaCost() != null) {
            String price = source != null && source.resolution() != null
                    && source.resolution().replacementManaCost() != null
                    ? source.resolution().replacementManaCost()
                    : paysManaCost(gameData, cardId, source) ? gameData.baseManaCostOf(face) : "";
            String cost = (price == null ? "" : price.replace("{X}", "")) + escalate.manaCost().repeat(payments);
            // The escalate or entwine mana counts toward a minimum total cost (CR 601.2f).
            int modifier = castingCostService.getTotalCostChange(gameData, playerId, face, 0,
                    source == null ? Zone.HAND : source.zone(), cost, 0);
            ManaPool potential = potentialManaService.buildManaWindowPool(gameData, playerId);
            return new ManaCost(cost).canPay(potential, castCostQuestions.spendContext(gameData, playerId, potential,
                    face, source == null ? null : source.resolution()), 0, modifier);
        }
        if (escalate.discards()) {
            return additionalSpellCostService.costCardCandidates(gameData, playerId, cardId,
                    escalate.perModeCost()).size() >= payments;
        }
        return additionalSpellCostService.costPermanentCandidates(gameData, playerId, escalate.perModeCost()).size()
                >= escalate.permanentsPerPayment() * payments;
    }

    /**
     * {@code face}'s optional additional cost whose payment makes its spell choose every mode ("you may blight 2 ...
     * If this spell's additional cost was paid, choose both instead", Pyrrhic Strike; a teamwork cost that does the
     * same), or {@code null}: its caster announces it with the modes, before the costs step names its objects.
     */
    static CostEffect allModesCost(Card face) {
        ChooseOneEffect modal = modalOf(face);
        if (modal == null || !modal.allModesWhenOptionalCostPaid()) {
            return null;
        }
        return face.getCastingCosts().stream()
                .filter(cost -> cost instanceof PutCounterOnControlledCreatureCost counters && counters.optional()
                        || cost instanceof TeamworkCost)
                .findFirst().orElse(null);
    }

    /**
     * Whether the cast {@code request} of {@code face} chose every mode of its modal spell, as it does when it pays the
     * cost {@link #allModesCost} names.
     */
    private static boolean choosesEveryMode(Card face, CastRequest request) {
        ChooseOneEffect modal = modalOf(face);
        return modal != null && modal.decodeModeIndices(request.xValue()).size() == modal.options().size();
    }

    /**
     * {@code cast}'s request with every mode of {@code face}'s modal spell chosen, the modes step closed: the answer
     * that pays its optional cost whose payment chooses every mode ({@link #allModesCost}).
     */
    CastRequest withAllModes(GameData gameData, GameData.SpellCastReplay cast, Card face) {
        ChooseOneEffect castModal = modalAsCast(gameData, face, modalOf(face), cast.castSource());
        List<Integer> every = new ArrayList<>();
        for (int i = 0; i < castModal.options().size(); i++) {
            every.add(i);
        }
        return withModes(cast.request(), castModal, every);
    }

    /**
     * Asks the next mode of the cast {@code cast} of {@code face} after {@code chosen}, or, when its caster stopped
     * ({@code finished}) or none is left to choose, closes the step with the modes chosen.
     *
     * @return the request with its modes announced, or {@code null} when its caster is asked
     * @throws IllegalStateException when the modes chosen are too few and no other can be chosen
     */
    CastRequest nextMode(GameData gameData, GameData.SpellCastReplay cast, Card face, List<Integer> chosen,
                         boolean finished) {
        ChooseOneEffect modal = modalOf(face);
        ChooseOneEffect castModal = modalAsCast(gameData, face, modal, cast.castSource());
        ModeQuestion question = modeQuestion(gameData, cast.player().getId(), cast.castCardId(), face, modal,
                castModal, chosen, cast.request().kicked(), cast.castSource(), cast.alternativeCostId());
        if (finished || chosen.size() >= question.maximumChoices() || question.offered().isEmpty()) {
            if (!question.mayStop()) {
                throw new IllegalStateException("Too few modes of the spell can be chosen");
            }
            return withModes(cast.request(), castModal, chosen);
        }
        askModes(gameData, cast, face, question, chosen, Map.of());
        return null;
    }

    /**
     * {@code request} with the modes {@code chosen} of {@code modal}, the modes step closed, encoded by the modes the
     * spell prints, as a hand cast encodes them: a spell that may choose more modes only when kicked names its one
     * mode as a selection of its modes, not by its index.
     */
    static CastRequest withModes(CastRequest request, ChooseOneEffect modal, List<Integer> chosen) {
        int encoding = modal.encodingOf(chosen)
                .orElseThrow(() -> new IllegalStateException("The spell can't be cast with those modes"));
        return request.answering(CastStep.MODES).toBuilder().xValue(encoding).build();
    }

    private void askModes(GameData gameData, GameData.SpellCastReplay cast, Card face, ModeQuestion question,
                          List<Integer> chosen, Map<String, Integer> allModes) {
        Map<String, Integer> answers = new LinkedHashMap<>(question.offered());
        answers.putAll(allModes);
        if (question.mayStop()) {
            answers.put(ChooseOneEffect.FINISH_MODE_SELECTION, ChoiceContext.CastStepChoice.FINISH_MODES);
        }
        String prompt = question.maximumChoices() > 1
                ? face.getName() + " - Choose modes, or Done." : face.getName() + " - Choose one.";
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(cast.player().getId(), null,
                null, new ChoiceContext.CastStepChoice(cast, CastStep.MODES, face, answers, chosen),
                new ArrayList<>(answers.keySet()), prompt));
    }

    /**
     * The modes the cast from {@code source} may choose next after {@code chosen}, by label, and whether it may stop
     * choosing: how many modes it chooses comes from {@code FreeCastChecks.modeCount}, and up to as many
     * more as {@code castModal}, the modal as the cast reads it ({@link #modalAsCast}), adds; which modes are legal
     * from {@code FreeCastChecks.legalNextModeIndices} (each needs a legal target, CR 601.2c, and mana a mode
     * costs beside what the cast pays otherwise, naming the alternative cost {@code alternativeCostId} or none). A split
     * card's half is offered as {@link #splitHalfMayBeCast} judges it.
     */
    private ModeQuestion modeQuestion(GameData gameData, UUID playerId, UUID cardId, Card face,
                                      ChooseOneEffect modal, ChooseOneEffect castModal, List<Integer> chosen,
                                      boolean kicked, CastSource source, String alternativeCostId) {
        Zone zone = source == null ? gameData.castingSourceZone(playerId) : source.zone();
        FreeCastChecks.ModeCount printed = freeCastChecks.modeCount(gameData, playerId, face,
                cardId, modal, kicked, zone);
        if (printed == null) {
            throw new IllegalStateException("The spell's modes can't be chosen");
        }
        FreeCastChecks.ModeCount count = castModal == modal ? printed
                : new FreeCastChecks.ModeCount(printed.modeChoice(), Math.min(modal.options().size(),
                printed.maximumChoices() + castModal.choicesMax() - modal.choicesMax()), printed.requiredOrAllModes());
        EscalateCost escalate = escalateOf(face);
        if (escalate != null && escalate.kind() == EscalateCost.Kind.ENTWINE) {
            // Every mode is chosen only by the entwine answer (entwineAnswer, CR 702.42a).
            count = new FreeCastChecks.ModeCount(count.modeChoice(),
                    count.modeChoice().choicesRequired(), false);
        } else if (escalate != null) {
            // A mode beyond the first only while its caster could pay one more escalate payment (CR 702.120a).
            int most = Math.max(count.modeChoice().choicesRequired(), 1);
            while (most < castModal.choicesMax()
                    && escalatePayable(gameData, playerId, cardId, face, source, castModal, escalate, most + 1)) {
                most++;
            }
            count = new FreeCastChecks.ModeCount(count.modeChoice(), most, false);
        }
        Card copy = face.createRuntimeCopy();
        ChooseOneEffect modeChoice = count.modeChoice();
        int maximumChoices = count.maximumChoices();
        List<Integer> legal = freeCastChecks.legalNextModeIndices(gameData, copy, playerId, modeChoice,
                chosen, maximumChoices, kicked, SplitCards.isSplitCard(face)
                        ? modeIndex -> splitHalfMayBeCast(gameData, playerId, face, modeIndex, source)
                        : freeCastChecks.unfusedModes(gameData, copy, playerId, zone), zone,
                manaPaid(gameData, playerId, face, cardId, zone, source, true, alternativeCostId));
        Map<String, Integer> offered = new LinkedHashMap<>();
        for (int modeIndex : legal) {
            offered.put(modal.options().get(modeIndex).label(), modeIndex);
        }
        int size = chosen.size();
        boolean mayStop = size >= count.modeChoice().choicesRequired() && (!count.requiredOrAllModes()
                || size == count.modeChoice().choicesRequired() || size >= count.maximumChoices());
        return new ModeQuestion(offered, count.maximumChoices(), mayStop);
    }

    /**
     * Whether the mode {@code modeIndex} of the split card {@code card} may be cast from {@code source}: the half it
     * casts, judged alone (CR 709.3a), is one the effect lets the card be cast as and may be cast from there; both
     * halves together only from its caster's own hand, by a card with fuse (CR 702.102a). A cast its player begins is
     * judged as one ({@link #playerFaceMayBeCast}): an effect that holds them to sorcery timing (Teferi, Mage of
     * Zhalfir) stops every cast during a resolution, but not one begun when they could cast a sorcery. A cast an effect
     * makes while it resolves is offered only a half its caster could pay for ({@link #resolutionHalfPayable}), so the
     * choice of half doesn't lead to a cast that can't be made.
     */
    private boolean splitHalfMayBeCast(GameData gameData, UUID playerId, Card card, int modeIndex,
                                       CastSource source) {
        SpellFace face = splitFace(card, modeIndex);
        CastSource.ResolutionCast resolution = source == null ? null : source.resolution();
        if (resolution != null && !resolution.allows(face)) {
            return false;
        }
        if (face == SpellFace.CARD && !(card.hasKeyword(Keyword.FUSE) && source instanceof CastSource.Hand hand
                && playerId.equals(hand.ownerId()))) {
            return false;
        }
        Card characteristics = characteristics(card, face);
        Zone zone = source == null ? Zone.HAND : source.zone();
        if (characteristics == null) {
            return false;
        }
        if (resolution == null) {
            return playerFaceMayBeCast(gameData, playerId, characteristics, zone);
        }
        return faceMayBeCast(gameData, playerId, characteristics, zone)
                && resolutionHalfPayable(gameData, playerId, characteristics, zone,
                modeIndex < 2 ? resolution.withHalfChosen(modeIndex) : resolution);
    }

    /**
     * Whether {@code playerId} could pay for {@code half}, cast from {@code zone} by {@code resolution}, with the mana
     * in their pool and the mana their permanents can make, X counting as 0 (CR 709.3b, 601.2h): the price the effect
     * sets, or else the half's mana cost or an alternative cost a permanent offers instead (CR 118.9), with its cost
     * increases and reductions (CR 601.2f), or the life equal to its mana value the effect or an exile permission lets
     * it pay instead (CR 119.4).
     */
    private boolean resolutionHalfPayable(GameData gameData, UUID playerId, Card half, Zone zone,
                                          CastSource.ResolutionCast resolution) {
        String price = resolution.replacementManaCost();
        // Only the half is evaluated (CR 709.3a): life equal to its own mana value.
        CastSource source = gameData.castSourceOf(playerId);
        if (price == null && (resolution.paysLifeEqualToManaValue() || source instanceof CastSource.Exile exile
                && spellCastingService.exileLifePermission(gameData, playerId, exile.cardId(), half))
                && castingCostService.canPayLifeEqualToManaValue(gameData, playerId, half)) {
            return true;
        }
        String cost = price != null ? price : gameData.baseManaCostOf(half);
        int modifier = castingCostService.getCastCostModifier(gameData, playerId, half, 0, zone);
        if ((cost == null || cost.isBlank()) && modifier <= 0) {
            return true;
        }
        ManaPool potential = potentialManaService.buildManaWindowPool(gameData, playerId);
        return new ManaCost(cost == null || cost.isBlank() ? "{0}" : cost).canPay(potential,
                castCostQuestions.spendContext(gameData, playerId, potential, half, resolution), 0, modifier)
                || price == null && offersAlternativeCost(gameData, playerId, half,
                zone);
    }

    private record ModeQuestion(Map<String, Integer> offered, int maximumChoices, boolean mayStop) {
    }

    /**
     * {@code modal} as the cast from {@code source} chooses its modes: with one more mode when a permission to cast it
     * from outside the game gives one (Your Wish Is My Command), as the cast itself reads it
     * ({@link SpellCastingService#withAdditionalMode}), so the modes chosen are encoded as it decodes them.
     */
    static ChooseOneEffect modalAsCast(GameData gameData, Card face, ChooseOneEffect modal,
                                       CastSource source) {
        return source instanceof CastSource.OutsideGame outside && !modesChooseCharacteristics(face)
                && gameData.mayChooseAdditionalModeFromOutsideGame(outside.cardId())
                ? SpellCastingService.withAdditionalMode(modal) : modal;
    }

    /**
     * The mode selection the targets of a division in {@code modal}'s modes are judged by (CR 601.2d): of the modes
     * {@code encoding} selects, the one that divides, alone, as though it were the only mode chosen, so the other
     * modes' target groups don't judge them; {@code encoding} itself when it selects one mode, or a selection that
     * can't name one mode alone (a budget, or modes that may repeat).
     */
    private static int dividingModeSelection(ChooseOneEffect modal, int encoding) {
        if (modal.isBudgeted() || modal.modesMayRepeat() || !modal.variableModeCount() && modal.choicesRequired() == 1) {
            return encoding;
        }
        List<Integer> chosen = modal.selectedModes(encoding).orElse(List.of());
        List<Integer> dividing = chosen.stream()
                .filter(mode -> modal.options().get(mode).effectsForSelection().stream()
                        .anyMatch(CastAnnouncer::divides))
                .toList();
        return chosen.size() > 1 && dividing.size() == 1
                ? ChooseOneEffect.encodeModeSelection(1, modal.options().size(), new int[] {dividing.getFirst()})
                : encoding;
    }

    /**
     * Whether {@code card} is a modal double-faced card whose spell chooses the face it is cast as by a mode: the first
     * mode casts its front face, the second its back face (CR 712.8b). The cast session announces that face in its
     * face step, each judged alone (CR 712.8c), and never asks the mode.
     */
    public static boolean selectsFace(Card card) {
        return card.isModalDoubleFaced() && card.getBackFaceCard() != null
                && card.getSpellEffects().stream().anyMatch(ChooseOneEffect::isCastersModal);
    }

    /**
     * Whether the modes of {@code card}'s spell stand for what the card is cast as, not for modes of a modal spell
     * (CR 700.2): a split card's halves (CR 709.3) or both fused (CR 702.102a), a Room's doors among them (CR 709.5d),
     * or a modal double-faced card's faces (CR 712.8b).
     */
    public static boolean modesChooseCharacteristics(Card card) {
        return SplitCards.isSplitCard(card) || card.getRoomDoorManaCosts().size() == 2 || selectsFace(card);
    }

    /** The modal of {@code face} its caster chooses modes from as it is cast, or {@code null}. */
    static ChooseOneEffect modalOf(Card face) {
        return face.getCastingCostsAndSpellEffects().stream()
                .filter(ChooseOneEffect::isCastersModal)
                .map(ChooseOneEffect.class::cast)
                .findFirst()
                .orElse(null);
    }

    /**
     * The least X a resolution cast's price may be announced with: the price's own "X can't be 0" (a suspend X cost
     * paid for The Face of Boe); 0 for a player's own cast.
     */
    private static int priceMinimumX(GameData gameData) {
        CastSource.ResolutionCast resolution = gameData.castSource == null ? null : gameData.castSource.resolution();
        return resolution == null ? 0 : resolution.priceMinimumX();
    }

    /**
     * Announces whether the spell pays its kicker and its buyback, its X, how many of its Phyrexian mana symbols it
     * pays with life and its targets (CR 601.2b, 601.2c), once the cost it pays is known. Does nothing when none is
     * open; otherwise the cast stops, to ask the first that has a choice to make, or, when none has, to be made again
     * with each closed.
     *
     * @param faceDown     whether the card is cast face down, without its kicker
     * @param paysManaCost whether the cast pays {@code face}'s mana cost: its X and how its Phyrexian mana symbols
     *                     are paid are announced then (CR 107.3b, 601.2b); a kicker or a buyback is announced either
     *                     way, an additional cost (CR 702.27a, 702.33a)
     * @param price        the mana of the alternative cost the cast pays instead of the mana cost, "" for one without
     *                     mana, or the price that includes {X} a resolution cast pays (a miracle, madness or suspend
     *                     cost): its X is announced instead (CR 107.3b, 601.2b); {@code null} for neither
     * @param permissionCosts the costs beyond its mana the cast owes for the permission it is made through
     *                     ({@link CastCosts#permissionCosts}), whose objects the costs step asks too
     * @param alternative  the alternative cost the cast pays rather than its mana cost, whose objects the costs step
     *                     asks too; {@code null} for none
     * @param ownAlternativeCost whether that is a cost of the card's own, which can change what the spell does and so what
     *                     it targets
     * @param mutates      whether the spell is cast for its mutate cost, so it has a target (CR 702.140a)
     * @throws CastStepStop whenever a step was open
     * @throws IllegalStateException when the spell has no legal target
     */
    void announceCosts(GameData gameData, UUID playerId, Zone zone, Card physicalCard, Card face,
                       CastRequest request, boolean faceDown, boolean paysManaCost, String price,
                       List<CastCosts.PayableCost> permissionCosts, HandAlternativeCost alternative,
                       boolean ownAlternativeCost, boolean mutates) {
        if (!request.isOpen(CastStep.COST_WAY) && !request.isOpen(CastStep.KICKER)
                && !request.isOpen(CastStep.BUYBACK) && !request.isOpen(CastStep.REPEATS)
                && !request.isOpen(CastStep.X) && !request.isOpen(CastStep.PHYREXIAN)
                && !request.isOpen(CastStep.TARGETS) && !request.isOpen(CastStep.COSTS)
                && !request.isOpen(CastStep.REVEAL) && !request.isOpen(CastStep.DELVE)
                && !request.isOpen(CastStep.CONVOKE) && !request.isOpen(CastStep.ASSIST)) {
            return;
        }
        if (request.isOpen(CastStep.COST_WAY)) {
            request = announceCostWays(gameData, playerId, zone, physicalCard, face, request);
        }
        if (request.isOpen(CastStep.KICKER)) {
            KickerEffect kicker = gameData.kickerOf(face);
            if (!faceDown && kicker != null
                    && offersKicker(gameData, playerId, zone, physicalCard, face, kicker, paysManaCost)) {
                askKicker(gameData, playerId, face, kicker, request);
            }
            request = request.answering(CastStep.KICKER);
        }
        if (request.isOpen(CastStep.BUYBACK)) {
            BuybackEffect buyback = CastCosts.buybackOf(face);
            if (!faceDown && buyback != null && !request.buyback()
                    && offersBuyback(gameData, playerId, zone, physicalCard, face, buyback, request.kicked())) {
                askBuyback(gameData, playerId, face, buyback, request);
            }
            request = request.answering(CastStep.BUYBACK);
        }
        if (request.isOpen(CastStep.REPEATS)) {
            RepeatQuestion repeat = repeatQuestion(gameData, playerId, zone, physicalCard.getId(), face, request,
                    gameData.castSourceOf(playerId), List.of());
            if (repeat.answered() == null) {
                CastRequest asked = request;
                throw new CastStepStop(asked, cast -> askRepeat(gameData, cast, face, repeat));
            }
            request = repeat.answered();
        }
        if (request.isOpen(CastStep.X) && alternative != null) {
            request = announceXOfExiledCard(gameData, playerId, new CastCostQuestions.Cast(zone, physicalCard, face,
                    request, paysManaCost, price, alternative));
        }
        if (request.isOpen(CastStep.X)) {
            XQuestion question = xQuestion(gameData, playerId, new CastCostQuestions.Cast(zone, physicalCard, face,
                    request, paysManaCost, price, alternative), permissionCosts,
                    potentialManaService.buildManaWindowPool(gameData, playerId));
            if (question == null) {
                request = request.answering(CastStep.X);
            } else if (question.most() > question.least()) {
                CastRequest asked = request;
                Map<String, Integer> answers = Map.of(ChoiceContext.CastStepChoice.MODAL_X, question.modalX() ? 1 : 0);
                throw new CastStepStop(asked, cast -> interactionHandlerRegistry.begin(gameData,
                        new PendingInteraction.XValueChoice(playerId, question.least(), question.most(),
                                GameText.builder().text("Choose a value for X to cast ")
                                        .ref(FaceDownVisibility.ref(gameData, face)).text(".").build(),
                                GameText.of(FaceDownVisibility.ref(gameData, face)),
                                question.mana() != null, question.mana(), null, null, question.life(), null,
                                new ChoiceContext.CastStepChoice(cast, CastStep.X, face, answers, List.of()))));
            } else {
                request = withX(request, question.least(), question.modalX());
            }
        }
        if (request.isOpen(CastStep.PHYREXIAN)) {
            request = announcePhyrexian(gameData, playerId, new CastCostQuestions.Cast(zone, physicalCard, face,
                    request, paysManaCost, price, alternative));
        }
        if (request.isOpen(CastStep.TARGETS) && SpellCastingService.isOpponentChosenTargetSpell(face)) {
            if (!spellCastingService.anOpponentCanChooseTheTarget(gameData, playerId, face, request)) {
                throw new IllegalStateException("The spell has no legal target");
            }
            request = request.answering(CastStep.TARGETS);
        }
        if (request.isOpen(CastStep.TARGETS)) {
            if (mutates) {
                askMutateTarget(gameData, playerId, face, request);
            }
            Card prepared = face.createRuntimeCopy();
            if (paymentsBuyTargets(face)) {
                prepared.setTargetGroupCount(0, 1 + request.repeatedAdditionalCosts().size());
            }
            request = announceBeholdForTargets(gameData, playerId, new CastCostQuestions.Cast(zone, physicalCard, face,
                    request, paysManaCost, price, alternative), prepared);
            ModesAsCast asAnnounced = modesAsCast(gameData, playerId, face, prepared, request);
            List<CardEffect> effects = asAnnounced.effects();
            int xValue = asAnnounced.xValue();
            ChooseOneEffect printedModal = asAnnounced.modal();
            boolean modal = printedModal != null;
            if (choosesCreatureType(effects)) {
                if (request.chosenCreatureType() == null) {
                    askTargetsCreatureType(gameData, playerId, face, prepared, effects, request, xValue);
                }
                if (!EffectResolution.graveyardTargets(effects).isEmpty()) {
                    // "Up to N target creature cards of the creature type of your choice" are asked together below.
                    throw new CastStepStop(request.answering(CastStep.TARGETS), null);
                }
                restrictToCreatureType(prepared, effects, request.chosenCreatureType());
            }
            // A kicked spell may divide instead (Fight with Fire), so the division is read from the effects as cast:
            // a modal spell's from the modes it chooses (Fire // Ice's Fire), however many.
            List<CardEffect> asCast = EffectResolution.resolveEffects(effects, request.kicked(), null);
            CardEffect division = sessionDivision(prepared, asCast);
            if (division == null && EffectResolution.needsDamageDistribution(asCast)) {
                // One amount map can't carry two divisions, nor a division the steps can't name targets for: the cast
                // fails as one that can't be made, and the effect's "if you don't" follows.
                throw new IllegalStateException("The cast session can't announce the division of "
                        + face.getName() + " (CR 601.2d)");
            }
            if (division != null) {
                if (request.damageAssignments() == null) {
                    // A modal spell's targets are judged by the modes chosen, which its request's X encodes, its
                    // division's by its dividing mode alone; its own X, beside them, is what it divides (Shatterskull
                    // Smashing).
                    announceDivision(gameData, playerId, face, prepared, effects, asCast, division, request,
                            modal && request.modalXValue() != null ? request.modalXValue() : xValue,
                            modal ? dividingModeSelection(printedModal, request.xValue()) : xValue);
                }
                if (divisionBesideOtherTargets(prepared, division)) {
                    // The targets its other target groups take are chosen with the division's, judged with them
                    // (CR 601.2c): Fiery Justice's opponent, Magma Opus's two permanents to tap.
                    askTargetsBesideDivision(gameData, playerId, face, prepared, effects, division, request,
                            xValue);
                }
            } else if (needsTarget(prepared, effects)
                    || modal && EffectResolution.chosenModesDeclareTarget(prepared)) {
                int targetX = targetX(gameData, playerId, prepared, asAnnounced, request);
                List<UUID> candidates = castTargetSupport.firstSlotCandidates(gameData, prepared, effects,
                        playerId, targetX);
                if (castTargetSupport.choosesNoTargets(gameData, prepared, effects, playerId, targetX,
                        request.kicked(), candidates)) {
                    // "Up to N targets" with nothing to target, or X targets with X 0, is cast with none, unasked
                    // (CR 601.2c).
                    throw new CastStepStop(request.answering(CastStep.TARGETS), null);
                }
                if ((targetsOnlyInGraveyards(prepared)
                        || !candidates.isEmpty() && candidates.stream().allMatch(id -> inAGraveyard(gameData, id)))
                        && !EffectResolution.graveyardTargets(effects).isEmpty()) {
                    // Graveyard cards whose number is chosen as it is cast ("X target creature cards") are asked
                    // together below.
                    throw new CastStepStop(request.answering(CastStep.TARGETS), null);
                }
                // Every target group needs its own least number of legal targets, exactly X for one that takes X, X
                // announced by now; one object may be a target of several groups (CR 601.2c).
                if (!castTargetSupport.hasLegalTargets(gameData, prepared, effects, playerId, targetX,
                        request.kicked(), () -> candidates)) {
                    throw new IllegalStateException("The spell has no legal target");
                }
                throw new CastStepStop(request, cast -> castTargetSupport.begin(gameData, playerId,
                        new PermanentChoiceContext.CastStepTargets(cast), prepared, effects, targetX,
                        cast.request().kicked(), candidates, "Choose a target for " + face.getName() + "."));
            }
            request = request.answering(CastStep.TARGETS);
        }
        if (SpellCastingService.awaitsTargetsOfOpponents(face, request)) {
            throw new CastStepStop(request, cast -> spellCastingService.askTargetsOfOpponents(gameData, face, cast));
        }
        if (!faceDown && request.graveyardTargets() == null && takesCardsInGraveyards(face)) {
            request = announceGraveyardTargets(gameData, playerId, face, request, ownAlternativeCost);
        }
        if (request.isOpen(CastStep.COSTS)) {
            request = announceCostObjects(gameData, playerId, zone, physicalCard, face, request, faceDown, paysManaCost,
                    price, permissionCosts, alternative);
        }
        if (request.isOpen(CastStep.REVEAL)) {
            request = announceReveal(gameData, playerId, face, request);
        }
        if (request.isOpen(CastStep.DELVE)) {
            request = announceDelve(gameData, playerId, zone, physicalCard, face, request, paysManaCost, price,
                    alternative);
        }
        if (request.isOpen(CastStep.CONVOKE)) {
            request = announceConvoke(gameData, playerId, zone, physicalCard, face, request, faceDown, paysManaCost,
                    price, alternative);
        }
        if (request.isOpen(CastStep.ASSIST)) {
            Consumer<GameData.SpellCastReplay> question = faceDown ? null
                    : assistQuestion(gameData, playerId, zone, physicalCard, face, request, paysManaCost);
            if (question != null) {
                throw new CastStepStop(request, question);
            }
            request = request.answering(CastStep.ASSIST);
        }
        throw new CastStepStop(request, null);
    }

    /**
     * What a spell does with the modes its cast chose, and the X it does it with. {@code modal} is the choice between
     * its modes, {@code null} for a spell without them.
     */
    private record ModesAsCast(List<CardEffect> effects, int xValue, ChooseOneEffect modal) {
    }

    /** The effects of {@code prepared}, a copy of {@code face} that takes the targets of the modes {@code request} chose. */
    private ModesAsCast modesAsCast(GameData gameData, UUID playerId, Card face, Card prepared, CastRequest request) {
        List<CardEffect> effects = new ArrayList<>(prepared.getCastingCostsAndSpellEffects());
        ChooseOneEffect printedModal = modalOf(face);
        if (printedModal == null) {
            return new ModesAsCast(effects, request.xValue(), null);
        }
        ChooseOneEffect castModal = modalAsCast(gameData, face, printedModal, gameData.castSourceOf(playerId));
        if (castModal != printedModal && effects.contains(printedModal)) {
            effects.set(effects.indexOf(printedModal), castModal);
        }
        additionalSpellCostService.extractAndRemove(gameData, playerId, prepared, effects, false);
        // Where it is cast from, a split card cast from its caster's hand fused, comes from the cast source.
        int xValue = spellCastingService.prepareModalSpellCast(gameData, playerId, prepared, effects,
                request.xValue(), null, request.kicked());
        return new ModesAsCast(effects, xValue, printedModal);
    }

    /** The X a modal spell announced for its cost, beside its modes, which its request's X encodes; any other's X. */
    private static int announcedX(ModesAsCast spell, CastRequest request) {
        return spell.modal() != null && request.modalXValue() != null ? request.modalXValue() : spell.xValue();
    }

    /** The X of {@code spell} as its targets are chosen, an X its text defines included (CR 107.3c, 601.2c): Aether Burst. */
    private int targetX(GameData gameData, UUID playerId, Card prepared, ModesAsCast spell, CastRequest request) {
        return spell.modal() != null ? announcedX(spell, request)
                : spellCastingService.resolveCastTimeXValue(gameData, prepared, playerId, spell.xValue());
    }

    /** Whether {@code face}, an instant or sorcery, or one of its modes has target groups of cards in graveyards. */
    private static boolean takesCardsInGraveyards(Card face) {
        if (!face.hasType(CardType.INSTANT) && !face.hasType(CardType.SORCERY) && !face.hasType(CardType.EMBLEM)) {
            return false;
        }
        ChooseOneEffect modal = modalOf(face);
        return !EffectResolution.graveyardTargets(face.getCastingCostsAndSpellEffects()).isEmpty()
                || modal != null && modal.options().stream()
                .anyMatch(option -> !EffectResolution.graveyardTargets(option.effects()).isEmpty());
    }

    /**
     * Announces the cards in graveyards the spell takes for its target groups there, once its other targets are, the
     * player whose graveyard they are in among them (CR 601.2c).
     *
     * @throws CastStepStop          when its caster is asked
     * @throws IllegalStateException when it can't choose as many as it needs
     */
    private CastRequest announceGraveyardTargets(GameData gameData, UUID playerId, Card face, CastRequest request,
                                                 boolean ownAlternativeCost) {
        Card prepared = face.createRuntimeCopy();
        ModesAsCast spell = modesAsCast(gameData, playerId, face, prepared, request);
        UUID targetPlayerId = Stream.concat(request.targetIds().stream(), Stream.ofNullable(request.targetId()))
                .filter(gameData.playerIds::contains).findFirst().orElse(null);
        GraveyardTargets targets = GraveyardTargets.of(prepared, playerId,
                EffectResolution.resolveAlternateCostEffects(spell.effects(), ownAlternativeCost),
                targetX(gameData, playerId, prepared, spell, request), targetPlayerId, request.kicked(),
                request.giftPromised(), request.chosenCreatureType());
        return targets.groups().isEmpty() ? request : request.toBuilder().graveyardTargets(
                spellCastingService.chosenGraveyardTargets(gameData, targets, request, request.targetIds())).build();
    }

    /**
     * Announces whether {@code cast} pays its behold cost before its targets, when it has targets only a paid behold
     * requires (CR 601.2b, 601.2c; Hulk's Thunderclap), and has {@code prepared} take those targets exactly when it is
     * paid. A behold that would leave a target without a legal choice isn't offered. A behold no target depends on is
     * asked with the other costs ({@link #announceCostObjects}).
     *
     * @return the request with the behold named, or as it was when no target depends on one
     * @throws CastStepStop when its caster is asked
     */
    private CastRequest announceBeholdForTargets(GameData gameData, UUID playerId, CastCostQuestions.Cast cast,
                                                 Card prepared) {
        List<TargetGroup> beheld = prepared.getSpellTargetGroups().stream()
                .filter(group -> prepared.isTargetGroupOnlyForBeholdCost(group.getIndex())).toList();
        CastRequest request = cast.request();
        List<CostEffect> costs = cast.face().getCastingCosts();
        int position = 0;
        while (position < costs.size() && !(costs.get(position) instanceof BeholdCost)) {
            position++;
        }
        if (beheld.isEmpty() || position == costs.size()) {
            return request;
        }
        CostKey key = CostKey.additional(position);
        beheld.forEach(group -> prepared.setTargetGroupCount(group.getIndex(), Math.max(1, group.getMinTargets())));
        if (request.isOpen(CastStep.COSTS) && !request.names(key)) {
            List<CardEffect> effects = prepared.getCastingCostsAndSpellEffects();
            request = castTargetSupport.hasLegalTargets(gameData, prepared, effects, playerId, request.xValue(),
                    request.kicked(), () -> castTargetSupport.firstSlotCandidates(gameData, prepared, effects, playerId))
                    ? announceChoosingCost(gameData, playerId, cast, key, costs.get(position))
                    : request.toBuilder().announce(key).build();
        }
        if (!request.names(key) || request.payment(key).isEmpty()) {
            beheld.forEach(group -> prepared.setTargetGroupCount(group.getIndex(), 0));
        }
        return request;
    }

    /** Whether one of {@code effects} chooses a creature type as its spell is cast, which its targets must have. */
    private static boolean choosesCreatureType(List<CardEffect> effects) {
        return effects.stream().anyMatch(CardEffect::choosesTargetsCreatureType);
    }

    /**
     * Asks the creature type the targets of {@code face} must have, before those targets (CR 601.2b, 601.2c): each
     * type that leaves it enough targets, those that leave it any first.
     *
     * @throws CastStepStop          always, unless no type leaves it enough targets
     * @throws IllegalStateException when no type leaves it enough targets
     */
    private void askTargetsCreatureType(GameData gameData, UUID playerId, Card face, Card prepared,
                                        List<CardEffect> effects, CastRequest request, int xValue) {
        boolean fromGraveyard = !EffectResolution.graveyardTargets(effects).isEmpty();
        List<CardSubtype> targetable = new ArrayList<>();
        List<CardSubtype> untargetable = new ArrayList<>();
        for (CardSubtype type : CardSubtype.rulesCreatureTypes()) {
            boolean anyTarget;
            boolean enoughTargets = true;
            if (fromGraveyard) {
                anyTarget = graveyardTargetGroups.asks(gameData, GraveyardTargets.of(face, playerId, effects, xValue,
                        null, request.kicked(), request.giftPromised(), type));
            } else {
                Card ofType = prepared.createRuntimeCopy();
                restrictToCreatureType(ofType, effects, type);
                List<UUID> candidates = castTargetSupport.firstSlotCandidates(gameData, ofType, effects, playerId,
                        xValue);
                anyTarget = !candidates.isEmpty();
                enoughTargets = castTargetSupport.choosesNoTargets(gameData, ofType, effects, playerId, xValue,
                        request.kicked(), candidates)
                        || castTargetSupport.hasLegalTargets(gameData, ofType, effects, playerId, xValue,
                        request.kicked(), () -> candidates);
            }
            if (enoughTargets) {
                (anyTarget ? targetable : untargetable).add(type);
            }
        }
        Map<String, Integer> answers = new LinkedHashMap<>();
        targetable.forEach(type -> answers.put(type.name(), type.ordinal()));
        untargetable.forEach(type -> answers.put(type.name(), type.ordinal()));
        if (answers.isEmpty()) {
            throw new IllegalStateException("The spell has no legal target");
        }
        throw new CastStepStop(request, cast -> interactionHandlerRegistry.begin(gameData,
                new PendingInteraction.ColorChoice(playerId, null, null,
                        new ChoiceContext.CastStepChoice(cast, CastStep.TARGETS, face, answers, List.of()),
                        new ArrayList<>(answers.keySet()), "Choose a creature type for " + face.getName() + ".")));
    }

    /** Limits the targets of {@code prepared} that a chosen creature type restricts to creatures of {@code type}. */
    private static void restrictToCreatureType(Card prepared, List<CardEffect> effects, CardSubtype type) {
        for (CardEffect effect : effects) {
            if (effect.choosesTargetsCreatureType() && prepared.getEffectTargetIndex(effect) >= 0) {
                prepared.restrictTargetGroup(prepared.getEffectTargetIndex(effect),
                        new PermanentHasSubtypePredicate(type), "Targets must have the chosen creature type");
            }
        }
    }

    /**
     * The next question of the repeats step for the cast of {@code face} from {@code zone} by {@code source}
     * ({@link CastStep#REPEATS}, CR 601.2b): how many times its caster pays the payment option of its repeatable
     * additional cost after the {@code counts} already announced, one count for each option in order. An option its
     * caster's mana couldn't pay even once, with the mana the cast pays besides (CR 601.2h), is announced 0 times
     * unasked; when no option is left to ask, the request is returned with the payments announced
     * ({@link #withRepeats}).
     */
    private RepeatQuestion repeatQuestion(GameData gameData, UUID playerId, Zone zone, UUID physicalCardId,
                                          Card face, CastRequest request, CastSource source, List<Integer> counts) {
        RepeatableAdditionalManaCost repeatable = additionalSpellCostService.peek(gameData, playerId, face)
                .repeatableManaCost();
        if (repeatable == null) {
            return new RepeatQuestion(request.answering(CastStep.REPEATS), List.of(), -1, 0);
        }
        List<Integer> announced = new ArrayList<>(counts);
        List<RepeatableAdditionalManaCost.PaymentOption> options = repeatable.paymentOptions();
        while (announced.size() < options.size()) {
            int option = announced.size();
            int most = mostRepeats(gameData, playerId, zone, physicalCardId, face, request, source, repeatable,
                    announced);
            if (most > 0) {
                return new RepeatQuestion(null, List.copyOf(announced), option, most);
            }
            announced.add(0);
        }
        return new RepeatQuestion(withRepeats(request, face, repeatable, announced), announced, -1, 0);
    }

    /**
     * Asks the next count {@code question} holds of the repeats step of {@code cast}: whether to pay an option that may
     * be paid once, or how many times to pay one that may be paid more.
     */
    private void askRepeat(GameData gameData, GameData.SpellCastReplay cast, Card face, RepeatQuestion question) {
        UUID playerId = cast.player().getId();
        RepeatableAdditionalManaCost.PaymentOption option = additionalSpellCostService
                .peek(gameData, playerId, face).repeatableManaCost().paymentOptions().get(question.option());
        ChoiceContext.CastStepChoice context = new ChoiceContext.CastStepChoice(cast, CastStep.REPEATS, face,
                Map.of(), question.counts());
        if (option.maxPayments() == 1) {
            Map<String, Integer> answers = new LinkedHashMap<>();
            answers.put("Pay " + option.manaCost(), 1);
            answers.put("Don't pay " + option.manaCost(), 0);
            interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(playerId, null, null,
                    new ChoiceContext.CastStepChoice(cast, CastStep.REPEATS, face, answers, question.counts()),
                    new ArrayList<>(answers.keySet()),
                    "Pay the additional cost " + option.manaCost() + " for " + face.getName() + "?"));
            return;
        }
        interactionHandlerRegistry.begin(gameData, PendingInteraction.XValueChoice.forCastStep(playerId, 0,
                question.most(),
                GameText.builder().text("Choose how many times to pay " + option.manaCost() + " for ")
                        .ref(FaceDownVisibility.ref(gameData, face)).text(".").build(),
                GameText.of(FaceDownVisibility.ref(gameData, face)), option.manaCost(), context));
    }

    /**
     * Takes {@code count}, the times its caster pays the option of {@code cast}'s repeatable additional cost the step
     * {@code context} asked, and asks the next option, or closes the step.
     *
     * @return the request with every option's payments announced, or {@code null} when its caster is asked
     */
    CastRequest nextRepeat(GameData gameData, ChoiceContext.CastStepChoice context, int count) {
        GameData.SpellCastReplay cast = context.cast();
        List<Integer> counts = new ArrayList<>(context.chosenModes());
        counts.add(count);
        CastSource source = cast.castSource();
        RepeatQuestion question = repeatQuestion(gameData, cast.player().getId(),
                source == null ? Zone.HAND : source.zone(), cast.castCardId(), context.face(), cast.request(),
                source, counts);
        if (question.answered() != null) {
            return question.answered();
        }
        askRepeat(gameData, cast, context.face(), question);
        return null;
    }

    /**
     * The most times the option after {@code counts} of {@code repeatable} may be paid: as often as the option lets,
     * and as its caster's mana and mana abilities could pay for it, beside the mana the cast pays otherwise and the
     * options already announced (CR 601.2h); for a spell whose number of targets the payments set, or that each
     * payment buys one more target ({@link #paymentsBuyTargets}), no more than it has legal targets for (CR 601.2c).
     */
    private int mostRepeats(GameData gameData, UUID playerId, Zone zone, UUID physicalCardId, Card face,
                            CastRequest request, CastSource source, RepeatableAdditionalManaCost repeatable,
                            List<Integer> counts) {
        List<RepeatableAdditionalManaCost.PaymentOption> options = repeatable.paymentOptions();
        RepeatableAdditionalManaCost.PaymentOption option = options.get(counts.size());
        StringBuilder paid = new StringBuilder(paidMana(gameData, face, request, source, physicalCardId));
        int earlier = 0;
        for (int i = 0; i < counts.size(); i++) {
            paid.append(options.get(i).manaCost().repeat(counts.get(i)));
            earlier += counts.get(i);
        }
        int most = Math.min(option.maxPayments(), MOST_REPEATS);
        if (paymentsSetTargets(face) || paymentsBuyTargets(face)) {
            most = Math.min(most, legalTargetCount(gameData, playerId, face, MOST_REPEATS, request.kicked()) - 1
                    - earlier);
        }
        most = Math.min(most, cardsForRepeats(gameData, playerId, physicalCardId, options, counts));
        ManaPool potential = potentialManaService.buildManaWindowPool(gameData, playerId);
        var context = castCostQuestions.spendContext(gameData, playerId, potential, face,
                source == null ? null : source.resolution());
        int payable = 0;
        while (payable < most) {
            String cost = paid + option.manaCost().repeat(payable + 1);
            // The payments' mana counts toward a minimum total cost (CR 601.2f).
            int modifier = castingCostService.getTotalCostChange(gameData, playerId, face, 0, zone, request.kicked(),
                    false, cost, 0);
            if (!new ManaCost(cost.isEmpty() ? "{0}" : cost).canPay(potential, context, 0, modifier)) {
                break;
            }
            payable++;
        }
        return payable;
    }

    /**
     * How many payments of the option after {@code counts} of {@code options} the cards it takes could pay: its
     * caster's graveyard cards, or hand cards, the card cast and those the options already announced take aside, over
     * the cards each payment exiles or discards (squad, CR 702.157a); unbounded when no payment takes cards.
     */
    private static int cardsForRepeats(GameData gameData, UUID playerId, UUID physicalCardId,
                                       List<RepeatableAdditionalManaCost.PaymentOption> options,
                                       List<Integer> counts) {
        int exiled = 0;
        int discarded = 0;
        for (int i = 0; i < counts.size(); i++) {
            exiled += counts.get(i) * options.get(i).graveyardCards();
            discarded += counts.get(i) * options.get(i).handCards();
        }
        RepeatableAdditionalManaCost.PaymentOption option = options.get(counts.size());
        return Math.min(cardsPerPayment(gameData.playerGraveyards, playerId, physicalCardId, exiled,
                        option.graveyardCards()),
                cardsPerPayment(gameData.playerHands, playerId, physicalCardId, discarded, option.handCards()));
    }

    private static int cardsPerPayment(Map<UUID, List<Card>> zone, UUID playerId, UUID physicalCardId, int taken,
                                       int perPayment) {
        if (perPayment <= 0) {
            return MOST_REPEATS;
        }
        long cards = zone.getOrDefault(playerId, List.of()).stream()
                .filter(card -> !card.getId().equals(physicalCardId)).count();
        return (int) (Math.max(0, cards - taken) / perPayment);
    }

    /** How many objects and players {@code face}, cast with {@code xValue}, could choose as its targets. */
    private int legalTargetCount(GameData gameData, UUID playerId, Card face, int xValue, boolean kicked) {
        var valid = validTargetService.computeValidTargetsForSpell(gameData, face, playerId, List.of(), xValue,
                kicked);
        return gameQueryService.choosablePermanentIds(gameData, valid.validPermanentIds()).size()
                + valid.validPlayerIds().size() + valid.validGraveyardCardIds().size();
    }

    /** The most times one option of a repeatable additional cost is asked to be paid. */
    private static final int MOST_REPEATS = 20;

    /**
     * The mana the cast of {@code face} from {@code source} pays besides its repeatable additional cost, its X 0: its
     * mana cost, or the price the effect sets, and its kicker when it is kicked.
     */
    static String paidMana(GameData gameData, Card face, CastRequest request, CastSource source,
                                   UUID physicalCardId) {
        return paidMana(gameData, face, request.kicked(), source, physicalCardId);
    }

    /** {@link #paidMana(GameData, Card, CastRequest, CastSource, UUID)} with its kicker when {@code kicked}. */
    private static String paidMana(GameData gameData, Card face, boolean kicked, CastSource source,
                                   UUID physicalCardId) {
        String paid = paidPrice(gameData, face, source, physicalCardId);
        KickerEffect kicker = kicked ? gameData.kickerOf(face) : null;
        return (paid == null ? "" : paid.replace("{X}", ""))
                + (kicker != null && kicker.hasManaCost() ? kicker.cost() : "");
    }

    /**
     * The mana the cast of {@code face} from {@code source} pays as its mana cost, {X} and all: the price the effect
     * sets, its mana cost, or none for another alternative cost; {@code null} for a face without a mana cost.
     */
    private static String paidPrice(GameData gameData, Card face, CastSource source, UUID physicalCardId) {
        String price = source == null || source.resolution() == null ? null
                : source.resolution().replacementManaCost();
        String alternativeCostId = gameData.resolutionCastAlternativeCostIds.get(physicalCardId);
        return price != null ? price
                : alternativeCostId == null || HandAlternativeCost.MANA_COST_ID.equals(alternativeCostId)
                ? gameData.baseManaCostOf(face) : "";
    }

    /**
     * Whether {@code face} has a target group whose count is exactly X: for a spell with a repeatable additional
     * cost, X is its payments plus one (Primitive Justice).
     */
    private static boolean paymentsSetTargets(Card face) {
        return face.getTargetGroups().stream().anyMatch(group -> group.isExactlyXScaled());
    }

    /**
     * Whether each payment of {@code face}'s multikicker buys it one more target ("choose target creature, then another
     * target creature for each time this spell was kicked": Comet Storm, Strength of the Tajuru), so it has as many
     * targets as its payments plus one (CR 601.2c, 702.33c).
     */
    private static boolean paymentsBuyTargets(Card face) {
        return face.getAdditionalCostPerExtraTarget() > 0 && !face.getTargetGroups().isEmpty();
    }

    /**
     * {@code request} paying each option of {@code repeatable} as many times as {@code counts} says, the repeats step
     * closed; a spell whose number of targets the payments set announces X as that number
     * ({@link #paymentsSetTargets}).
     */
    public static CastRequest withRepeats(CastRequest request, Card face, RepeatableAdditionalManaCost repeatable,
                                   List<Integer> counts) {
        List<String> payments = new ArrayList<>();
        for (int i = 0; i < counts.size(); i++) {
            for (int paid = 0; paid < counts.get(i); paid++) {
                payments.add(repeatable.paymentOptions().get(i).manaCost());
            }
        }
        CastRequest.Builder builder = request.answering(CastStep.REPEATS).toBuilder()
                .repeatedAdditionalCosts(payments);
        if (paymentsSetTargets(face)) {
            builder.xValue(1 + payments.size());
        }
        return builder.build();
    }

    /**
     * A repeats step's next question: {@code answered} the request with every count announced when none is left to
     * ask, else the {@code counts} announced so far, the {@code option} asked next and the {@code most} times it may
     * be paid.
     */
    private record RepeatQuestion(CastRequest answered, List<Integer> counts, int option, int most) {
    }

    /**
     * Announces the card {@code face} reveals from its caster's hand for its additional cost (CR 601.2b): of the cards
     * the cost asks for, one of each name, as revealing either of two same-named cards is the same. A cost that must
     * be paid with one such card names it unasked, and one no card can pay leaves the cast to fail; an optional one
     * ("you may reveal") is asked with not revealing among its answers, and with no card to reveal is left unpaid.
     *
     * @return the request with the card named, the step closed
     * @throws CastStepStop when its caster is asked
     */
    private CastRequest announceReveal(GameData gameData, UUID playerId, Card face, CastRequest request) {
        RevealCardFromHandCost reveal = additionalSpellCostService.peek(gameData, playerId, face).revealCardCost();
        CostKey key = reveal == null ? null : castCosts.additionalCosts(gameData, playerId, face).stream()
                .filter(part -> part.cost() instanceof RevealCardFromHandCost).map(CastCosts.PayableCost::key)
                .findFirst().orElse(null);
        if (key == null || request.names(key)) {
            return request.answering(CastStep.REVEAL);
        }
        List<Card> hand = gameData.playerHands.getOrDefault(playerId, List.of());
        CostCandidates question = castCostQuestions.reveal(gameData, playerId, face, key, reveal);
        Map<String, Integer> answers = new LinkedHashMap<>();
        for (Card card : question.cards()) {
            answers.putIfAbsent("Reveal " + card.getName(), hand.indexOf(card));
        }
        if (answers.isEmpty()) {
            return request.answering(CastStep.REVEAL);
        }
        if (!reveal.optional() && answers.size() == 1) {
            return withReveal(request, key, answers.values().iterator().next());
        }
        if (reveal.optional()) {
            answers.put("Don't reveal a card", ChoiceContext.CastStepChoice.NONE);
        }
        List<String> options = new ArrayList<>(answers.keySet());
        answers.put(ChoiceContext.CastStepChoice.COST_POSITION, key.part());
        throw new CastStepStop(request, cast -> interactionHandlerRegistry.begin(gameData,
                new PendingInteraction.ColorChoice(playerId, null, null,
                        new ChoiceContext.CastStepChoice(cast, CastStep.REVEAL, face, answers, List.of()), options,
                        question.prompt())));
    }

    /**
     * {@code request} revealing the hand card at {@code handIndex} for the additional cost keyed {@code key}, or none
     * for {@link ChoiceContext.CastStepChoice#NONE}, the reveal step closed. The index is the card's in the hand as
     * the cast pays it, the card cast already out of it (CR 601.2a).
     */
    static CastRequest withReveal(CastRequest request, CostKey key, int handIndex) {
        CastRequest answered = request.answering(CastStep.REVEAL);
        return handIndex == ChoiceContext.CastStepChoice.NONE ? answered
                : answered.toBuilder().pay(CostPayment.handCard(key, handIndex)).build();
    }

    /**
     * Announces the cards {@code face} exiles from its caster's graveyard for delve (CR 702.66a), once its total cost
     * is known (CR 702.66b): up to one for each generic mana of that cost, at least as many as its caster's mana
     * couldn't pay otherwise (CR 601.2h). With no card to exile or no generic mana to pay, it exiles none unasked.
     *
     * @return the request with the step closed
     * @throws CastStepStop when its caster is asked
     */
    private CastRequest announceDelve(GameData gameData, UUID playerId, Zone zone, Card physicalCard, Card face,
                                      CastRequest request, boolean paysManaCost, String price,
                                      HandAlternativeCost alternative) {
        CostKey key = castCosts.additionalCosts(gameData, playerId, face).stream()
                .filter(part -> part.cost() instanceof com.github.laxika.magicalvibes.model.effect.DelveCost)
                .map(CastCosts.PayableCost::key).findFirst().orElse(null);
        if (key == null || request.names(key)) {
            return request.answering(CastStep.DELVE);
        }
        CostCandidates question = castCostQuestions.delve(gameData, playerId,
                new CastCostQuestions.Cast(zone, physicalCard, face, request, paysManaCost, price, alternative), key);
        if (question == null) {
            return request.answering(CastStep.DELVE);
        }
        throw new CastStepStop(request, cast -> playerInputService.beginMultiGraveyardChoice(gameData, playerId,
                question.cards(), question.maximum(), question.minimum(), question.prompt(),
                new MultiGraveyardChoiceContext.CastCostCards(cast, key, CastStep.DELVE, Zone.GRAVEYARD, 0,
                        question.reduction())));
    }

    /**
     * Announces the permanents {@code face}, a spell with convoke or improvise, taps for its total cost (CR 702.51a,
     * 702.126a), once that cost is known (CR 702.51b, 702.126b): its caster's untapped creatures for convoke and
     * artifacts for improvise, up to one for each mana, or generic mana, of the mana cost or the price it pays with its
     * cost changes and X (CR 601.2f), at least as many as their mana and mana abilities leave unpaid (CR 601.2h). A
     * spell without either, one cast face down (CR 708.4), one with no mana to pay or a caster with nothing to tap taps
     * none unasked, as does one even all of them couldn't help pay: its payment decides.
     *
     * @return the request with the step closed
     * @throws CastStepStop when its caster is asked
     */
    private CastRequest announceConvoke(GameData gameData, UUID playerId, Zone zone, Card physicalCard, Card face,
                                        CastRequest request, boolean faceDown, boolean paysManaCost, String price,
                                        HandAlternativeCost alternative) {
        CastRequest answered = request.answering(CastStep.CONVOKE);
        if (!request.convokeCreatureIds().isEmpty()) {
            return answered;
        }
        CastCostQuestions.ConvokeCandidates convoke = castCostQuestions.convoke(gameData, playerId,
                new CastCostQuestions.Cast(zone, physicalCard, face, request, paysManaCost, price, alternative),
                faceDown);
        if (convoke == null) {
            return answered;
        }
        List<UUID> candidates = convoke.candidates();
        if (convoke.minimum() == candidates.size()) {
            return answered.toBuilder().convokeCreatureIds(candidates).build();
        }
        throw new CastStepStop(request, cast -> playerInputService.beginMultiPermanentChoice(gameData, playerId,
                candidates, convoke.maximum(), new MultiPermanentChoiceContext.CastStepConvoke(cast, convoke.keywords(),
                        convoke.minimum(), convoke.totalCost(), convoke.additionalGeneric(), convoke.spendContext(),
                        convoke.fewest()), convoke.prompt()));
    }

    /** The X the cast {@code request} announces for {@code face}: a modal spell's, or a back face's, its modal X. */
    static int announcedX(Card physicalCard, Card face, CastRequest request) {
        boolean modalX = modalOf(face) != null || physicalCard.isModalDoubleFaced() && face != physicalCard;
        return modalX ? (request.modalXValue() == null ? 0 : request.modalXValue()) : request.xValue();
    }

    /**
     * The most X may be for {@code face}'s waterbend X costs (CR 701.67a), unbounded when it has none: one for each
     * untapped artifact or creature its caster could tap, which pay only the waterbend's generic mana (CR 701.67b),
     * and one for each generic mana their mana and mana abilities could pay beside the rest of the cast's cost.
     */
    private int waterbendXCap(GameData gameData, UUID playerId, CastCostQuestions.Cast cast) {
        int most = Integer.MAX_VALUE;
        for (CostEffect cost : cast.face().getCastingCosts()) {
            if (cost instanceof WaterbendCost waterbend && waterbend.scalesWithX()) {
                int taps = additionalSpellCostService.costPermanentCandidates(gameData, playerId, waterbend).size();
                int mana = potentialManaService.buildManaWindowPool(gameData, playerId).getMostMana();
                int generic = 0;
                while (generic < mana && castCostQuestions.totalPayable(gameData, playerId, cast,
                        "{" + (generic + 1) + "}", 0)) {
                    generic++;
                }
                most = Math.min(most, taps + generic);
            }
        }
        return most;
    }

    /**
     * {@code request} exiling {@code cardIds}, cards of its caster's graveyard, for delve under {@code key}, the delve
     * step closed: each is named by its place in that graveyard as the cast pays it, the card cast already out of it
     * (CR 601.2a).
     */
    static CastRequest withDelve(GameData gameData, GameData.SpellCastReplay cast, CostKey key, List<UUID> cardIds) {
        List<Integer> indices = zoneIndices(gameData, cast, Zone.GRAVEYARD, cardIds);
        CastRequest answered = cast.request().answering(CastStep.DELVE);
        return indices.isEmpty() ? answered
                : answered.toBuilder().pay(CostPayment.graveyardCards(key, indices)).build();
    }

    /**
     * {@code request} of {@code cast} naming {@code cardIds}, cards of its caster's graveyard or hand ({@code zone}),
     * for the additional cost keyed {@code key} (CR 601.2b), or that cost paid with none when there are none: each is
     * named by its place in that zone as the cast pays it, the card cast already out of it (CR 601.2a).
     *
     * @throws IllegalStateException when a card is no longer there
     */
    static CastRequest withCostCards(GameData gameData, GameData.SpellCastReplay cast, CostKey key, Zone zone,
                                     List<UUID> cardIds) {
        List<Integer> indices = zoneIndices(gameData, cast, zone, cardIds);
        CastRequest.Builder request = cast.request().toBuilder();
        if (indices.isEmpty()) {
            return request.announce(key).build();
        }
        return request.pay(zone == Zone.HAND ? CostPayment.handCards(key, indices)
                : CostPayment.graveyardCards(key, indices)).build();
    }

    /**
     * The places of {@code cardIds} in {@code cast}'s caster's graveyard or hand ({@code zone}) without the card cast,
     * except in the hand a player casts it from themself, whose cost cards the cast counts with it still there
     * ({@code SpellCastingService}'s hand cost index).
     *
     * @throws IllegalStateException when a card is no longer there
     */
    private static List<Integer> zoneIndices(GameData gameData, GameData.SpellCastReplay cast, Zone zone,
                                             List<UUID> cardIds) {
        UUID playerId = cast.player().getId();
        boolean countsCastCard = zone == Zone.HAND && cast.castSource() == null;
        List<Card> cards = (zone == Zone.HAND ? gameData.playerHands : gameData.playerGraveyards)
                .getOrDefault(playerId, List.of()).stream()
                .filter(card -> countsCastCard || !card.getId().equals(cast.castCardId())).toList();
        List<Integer> indices = new ArrayList<>();
        for (UUID cardId : cardIds) {
            int index = -1;
            for (int i = 0; i < cards.size(); i++) {
                if (cards.get(i).getId().equals(cardId)) {
                    index = i;
                }
            }
            if (index < 0) {
                throw new IllegalStateException("The card is no longer in the " + (zone == Zone.HAND ? "hand"
                        : "graveyard"));
            }
            indices.add(index);
        }
        return indices;
    }

    /**
     * Announces the targets {@code prepared} divides {@code division}'s amount among, then how much each gets
     * (CR 601.2c, 601.2d): its caster chooses one target for each part at most, every target getting at least one, so
     * the amount caps their number. An amount of 0 divides nothing among no target; so does a division that may have
     * no target (CR 115.6) when there is none to choose. A division among a target group of exactly X targets (Meteor
     * Swarm) takes X of them, none for X 0, and can't be cast with more targets than its amount; a division bound to
     * the first of several target groups (Magma Opus) is offered only targets that leave the other groups a legal set
     * (CR 601.2c). The amount is read as the spell is cast: a condition on its X chooses it (Shatterskull Smashing's
     * "if X is 6 or more"), and a cast for its madness cost counts that (Avacyn's Judgment).
     *
     * @param effects       the spell's effects as prepared, which its target legality reads
     * @param asCast        its effects as cast, a kicker's branch chosen, which its division is read from
     * @param targetsXValue the X its targets are judged with: a modal spell's mode selection, else {@code xValue}
     * @throws CastStepStop always: to ask the targets, or with the division announced
     * @throws IllegalStateException when the spell has no legal set of targets
     */
    private void announceDivision(GameData gameData, UUID playerId, Card face, Card prepared, List<CardEffect> effects,
                                  List<CardEffect> asCast, CardEffect division, CastRequest request, int xValue,
                                  int targetsXValue) {
        CardEffect divides = divisionAsCast(gameData, playerId, division, xValue, request.kicked());
        int total = divisionTotal(gameData, playerId, divides, xValue);
        boolean exactlyX = dividesAmongExactlyX(prepared, division);
        if (total <= 0 || exactlyX && xValue == 0) {
            throw new CastStepStop(withDivision(request, Map.of()), null);
        }
        // A division of its own beside a target group (Fiery Justice) is judged without that group and its effect.
        boolean ownTargets = prepared.getEffectTargetIndex(division) < 0 && !prepared.getTargetGroups().isEmpty();
        Card divider = prepared;
        if (ownTargets) {
            divider = prepared.createRuntimeCopy();
            divider.clearRuntimeSpellTargets();
            divider.removeEffectsIf(effect -> effect != division
                    && EffectResolution.needsTarget(List.of(effect), List.of(), false, false));
        }
        var valid = validTargetService.computeValidTargetsForSpell(gameData, divider, playerId, List.of(),
                targetsXValue, request.kicked());
        List<UUID> permanents = gameQueryService.choosablePermanentIds(gameData, valid.validPermanentIds());
        List<UUID> players = valid.validPlayerIds();
        if (!ownTargets && divisionBesideOtherTargets(prepared, division)) {
            Set<UUID> leavingALegalSet = Set.copyOf(castTargetSupport.castableTargets(gameData, prepared, effects,
                    playerId, xValue, request.kicked(), List.of()));
            permanents = permanents.stream().filter(leavingALegalSet::contains).toList();
            players = players.stream().filter(leavingALegalSet::contains).toList();
        }
        boolean mayChooseNone = !exactlyX && divisionAllowsNoTargets(divides);
        int candidates = permanents.size() + players.size();
        if (candidates == 0) {
            if (mayChooseNone) {
                throw new CastStepStop(withDivision(request, Map.of()), null);
            }
            throw new IllegalStateException("The spell has no legal target");
        }
        int maxTargets = exactlyX ? xValue
                : Math.min(Math.min(total, divisionMaxTargets(prepared, divides, total)), candidates);
        int minTargets = exactlyX ? xValue : mayChooseNone ? 0 : 1;
        if (minTargets > Math.min(total, candidates)) {
            throw new IllegalStateException("The spell has no legal set of targets");
        }
        CounterType counterType = divides instanceof DistributeCountersAmongTargetsEffect counters
                ? counters.counterType() : null;
        boolean partial = divides instanceof DistributeCountersAmongTargetsEffect counters
                && counters.allowsPartialDistribution();
        String amount = counterType != null
                ? total + " " + counterType.name().toLowerCase().replace('_', ' ') + " counters"
                : divides instanceof PreventDividedDamageEffect ? "the prevention of " + total + " damage"
                : total + " damage";
        String prompt = (minTargets == maxTargets ? "Choose " + maxTargets : "Choose up to " + maxTargets)
                + " targets to divide " + amount + " among for " + face.getName() + ".";
        List<UUID> permanentCandidates = permanents;
        List<UUID> playerCandidates = players;
        throw new CastStepStop(request, cast -> playerInputService.beginMultiPermanentOrPlayerChoice(gameData,
                playerId, permanentCandidates, playerCandidates, maxTargets,
                new MultiPermanentChoiceContext.CastStepDivision(new PermanentChoiceContext.CastStepTargets(cast),
                        prepared, asCast, counterType, total, minTargets, partial),
                prompt));
    }

    /**
     * Asks the targets of the spell's target groups other than the one its division's targets, already announced,
     * make (CR 601.2c): a division of its own beside one other target (Fiery Justice's "target opponent") has that
     * target asked as a spell with one target is; a division bound to its first target group (Magma Opus) has the
     * groups after it asked with its targets held as chosen, each judged with them.
     *
     * @throws CastStepStop always, to ask them
     * @throws IllegalStateException when the other groups have no legal set of targets
     */
    private void askTargetsBesideDivision(GameData gameData, UUID playerId, Card face, Card prepared,
                                          List<CardEffect> effects, CardEffect division, CastRequest request,
                                          int xValue) {
        String prompt = "Choose a target for " + face.getName() + ".";
        if (prepared.getEffectTargetIndex(division) < 0) {
            List<UUID> candidates = castTargetSupport.firstSlotCandidates(gameData, prepared, effects, playerId,
                    xValue);
            if (candidates.isEmpty()) {
                throw new IllegalStateException("The spell has no legal target");
            }
            throw new CastStepStop(request, cast -> castTargetSupport.begin(gameData, playerId,
                    new PermanentChoiceContext.CastStepTargets(cast), prepared, effects, xValue,
                    cast.request().kicked(), candidates, prompt));
        }
        List<UUID> divided = List.copyOf(request.damageAssignments().keySet());
        throw new CastStepStop(request, cast -> castTargetSupport.beginAfterFirstGroup(gameData, playerId,
                new PermanentChoiceContext.CastStepTargets(cast), prepared, effects, xValue, cast.request().kicked(),
                divided));
    }

    /**
     * The effect dividing an amount among {@code face}'s targets the cast session announces (CR 601.2d), or
     * {@code null}: of {@code effects}, its effects as cast (a kicker's branch chosen), the one that divides damage,
     * prevention or counters, alone or inside a condition (Sundering Stroke's "if seven or more red mana was spent",
     * which the division is announced for all the same) or a condition choosing between two divisions (Shatterskull
     * Smashing); a modal spell's, from the effects of the modes it chooses, its dividing mode's target group declared
     * first (Fire // Ice's Fire, or a dividing mode chosen with others). Its spell's other effects may target
     * what it divides among (the same target group: Biogenic Upgrade's doubling; or its own targets when it and they
     * name no target group: Mythos of Vadrok), and other target groups when it divides among the first of them (Magma
     * Opus) or, naming none, beside one group of a single target (Fiery Justice). A target group whose number X sets
     * is only the division's own, of exactly X targets (Meteor Swarm). Any other division, two divisions among them,
     * has none, and the target step refuses it.
     */
    public static CardEffect sessionDivision(Card face, List<CardEffect> effects) {
        List<CardEffect> dividing = effects.stream().filter(CastAnnouncer::divides).toList();
        if (dividing.size() != 1) {
            return null;
        }
        CardEffect division = dividing.getFirst();
        int index = face.getEffectTargetIndex(division);
        for (var group : face.getTargetGroups()) {
            if (group.isXScaled() && !(group.getIndex() == index && group.isExactlyXScaled())) {
                return null;
            }
        }
        List<CardEffect> others = effects.stream().filter(effect -> effect != division).toList();
        if (EffectResolution.needsSpellTarget(others)) {
            return null;
        }
        for (CardEffect other : others) {
            int otherIndex = face.getEffectTargetIndex(other);
            boolean unboundTargeting = otherIndex < 0 && EffectResolution.needsTarget(List.of(other), List.of(),
                    false, false);
            if (unboundTargeting && (index >= 0 || !face.getTargetGroups().isEmpty())) {
                return null;
            }
        }
        boolean otherGroups = face.getTargetGroups().stream().anyMatch(group -> group.getIndex() != index);
        if (otherGroups && index > 0) {
            return null;
        }
        if (otherGroups && index < 0 && (face.getTargetGroups().size() != 1
                || face.getTargetGroups().getFirst().getMaxTargets() != 1)) {
            return null;
        }
        return division;
    }

    /** Whether {@code effect} divides an amount among its spell's targets as the session announces it (CR 601.2d). */
    static boolean divides(CardEffect effect) {
        return switch (effect) {
            case DealDividedDamageEffect damage -> EffectResolution.distributesAmountsAmongTargets(damage);
            case DistributeCountersAmongTargetsEffect counters ->
                    EffectResolution.distributesAmountsAmongTargets(counters);
            case PreventDividedDamageEffect ignored -> true;
            case ConditionalEffect conditional -> divides(conditional.wrapped());
            case ConditionalReplacementEffect replacement -> replacement.baseEffect() != null
                    && replacement.upgradedEffect() != null && divides(replacement.baseEffect())
                    && divides(replacement.upgradedEffect());
            default -> false;
        };
    }

    /**
     * The division {@code division} makes as the spell is cast with {@code xValue}: the division a condition wraps,
     * announced whether or not the condition will hold (CR 601.2d), or the one of two a condition chooses between, as
     * the cast's check of the announced division chooses it.
     */
    private CardEffect divisionAsCast(GameData gameData, UUID playerId, CardEffect division, int xValue,
                                      boolean kicked) {
        return switch (division) {
            case ConditionalEffect conditional -> divisionAsCast(gameData, playerId, conditional.wrapped(), xValue,
                    kicked);
            case ConditionalReplacementEffect replacement -> divisionAsCast(gameData, playerId,
                    conditionEvaluationService.isMet(gameData, replacement.condition(),
                            ConditionContext.forCasting(playerId, kicked, false).withXValue(xValue))
                            ? replacement.upgradedEffect() : replacement.baseEffect(), xValue, kicked);
            default -> division;
        };
    }

    /**
     * The most X {@code face} may be announced with when it divides an amount among exactly X targets (Meteor Swarm):
     * each target gets at least one of its amount (CR 601.2d) and is a legal target (CR 601.2c); unbounded otherwise.
     */
    private int exactlyXDivisionCap(GameData gameData, UUID playerId, Card face, boolean kicked) {
        CardEffect division = sessionDivision(face, EffectResolution.resolveEffects(
                face.getCastingCostsAndSpellEffects(), kicked, null));
        if (division == null || !dividesAmongExactlyX(face, division)) {
            return Integer.MAX_VALUE;
        }
        int total = divisionTotal(gameData, playerId, divisionAsCast(gameData, playerId, division, 0, kicked), 0);
        return Math.min(total, legalTargetCount(gameData, playerId, face, total, kicked));
    }

    /** Whether {@code division} divides among a target group of {@code face} whose number is exactly X. */
    private static boolean dividesAmongExactlyX(Card face, CardEffect division) {
        int index = face.getEffectTargetIndex(division);
        return face.getTargetGroups().stream()
                .anyMatch(group -> group.getIndex() == index && group.isExactlyXScaled());
    }

    /**
     * Whether {@code face} has target groups other than the one {@code division} divides among, whose targets are
     * asked once the division is announced ({@link #askTargetsBesideDivision}).
     */
    private static boolean divisionBesideOtherTargets(Card face, CardEffect division) {
        int index = face.getEffectTargetIndex(division);
        return face.getTargetGroups().stream().anyMatch(group -> group.getIndex() != index);
    }

    /**
     * The amount {@code division} divides, as the spell is cast with {@code xValue} (for its madness cost when the
     * resolution cast names it, CR 702.35a); the same the cast's check of the announced division reads.
     */
    private int divisionTotal(GameData gameData, UUID playerId, CardEffect division, int xValue) {
        boolean madness = SpellCastingService.castForMadnessCost(gameData, playerId);
        return switch (division) {
            case DealDividedDamageEffect damage -> amountEvaluationService.evaluate(gameData, damage.totalDamage(),
                    AmountContext.forCasting(playerId, xValue, madness));
            case DistributeCountersAmongTargetsEffect counters -> amountEvaluationService.evaluate(gameData,
                    counters.total(), AmountContext.forCasting(playerId, xValue, madness));
            case PreventDividedDamageEffect prevention -> amountEvaluationService.evaluate(gameData,
                    prevention.amount(), AmountContext.forCasting(playerId));
            default -> throw new IllegalArgumentException("Not a division: " + division);
        };
    }

    /**
     * The most targets {@code division} names: its own limit, else the target group it divides among ("one or two
     * targets", a dividing mode's, beside the other modes' groups), else its spell's, else {@code total}, one each.
     */
    private static int divisionMaxTargets(Card face, CardEffect division, int total) {
        if (division instanceof DealDividedDamageEffect damage && damage.maxTargets() > 0) {
            return damage.maxTargets();
        }
        if (division instanceof PreventDividedDamageEffect) {
            return total;
        }
        int index = face.getEffectTargetIndex(division);
        for (var group : face.getTargetGroups()) {
            if (group.getIndex() == index && group.getMaxTargets() > 0) {
                return group.getMaxTargets();
            }
        }
        return face.getMaxTargets() > 0 ? face.getMaxTargets() : total;
    }

    /** Whether {@code division} may be cast with no target (CR 115.6), dividing nothing. */
    private static boolean divisionAllowsNoTargets(CardEffect division) {
        return division instanceof PreventDividedDamageEffect
                || division instanceof DealDividedDamageEffect damage && damage.allowsZeroTargetsWithPositiveTotal()
                || division instanceof DistributeCountersAmongTargetsEffect counters && counters.allowsNoTargets();
    }

    /**
     * {@code request} with the division {@code assignments} announced, its targets the keys; the targets step then
     * closes, or asks the spell's other target groups ({@link #askTargetsBesideDivision}).
     */
    static CastRequest withDivision(CastRequest request, Map<UUID, Integer> assignments) {
        return request.toBuilder().targetId(null).targetIds(List.of()).damageAssignments(assignments).build();
    }

    /**
     * Announces the side of each of {@code face}'s "[A] or [B]" additional costs (CR 601.2b) the request doesn't name
     * yet: the only side its caster could pay is named for them; with several, the cast stops to ask which. A side of
     * life is one they could pay with their life total (CR 119.4), a side of mana one their mana and mana abilities
     * could pay beside the mana the cast pays otherwise (CR 601.2h), any other one that its objects could pay
     * (CR 118.3). A cost no side of which could be paid leaves the payment to refuse the cast.
     *
     * @return the request with every side named, the step closed
     * @throws CastStepStop when its caster is asked
     */
    private CastRequest announceCostWays(GameData gameData, UUID playerId, Zone zone, Card physicalCard, Card face,
                                         CastRequest request) {
        List<CardEffect> costs = additionalSpellCostService.peek(gameData, playerId, face).extractedCosts();
        for (int position = 0; position < costs.size(); position++) {
            if (!(costs.get(position) instanceof AnyOfCost anyOf) || announcesSide(request, position)) {
                continue;
            }
            Map<String, Integer> answers = new LinkedHashMap<>();
            for (CostEffect alternative : castPayability.payableAlternatives(gameData, playerId, face, anyOf)) {
                int side = anyOf.alternatives().indexOf(alternative);
                if (side >= 0 && !answers.containsValue(side) && !(alternative instanceof PayManaCost)) {
                    answers.put(AdditionalSpellCostService.alternativeLabel(alternative), side);
                }
            }
            for (int side = 0; side < anyOf.alternatives().size(); side++) {
                if (anyOf.alternatives().get(side) instanceof PayManaCost mana
                        && castCostQuestions.manaSidePayable(gameData, playerId, zone, physicalCard, face, request,
                        mana)) {
                    answers.put(AdditionalSpellCostService.alternativeLabel(mana), side);
                }
            }
            if (answers.size() == 1) {
                request = withCostWay(request, position, answers.values().iterator().next());
            } else if (answers.size() > 1) {
                Map<String, Integer> ordered = new LinkedHashMap<>();
                answers.entrySet().stream().sorted(Map.Entry.comparingByValue())
                        .forEach(entry -> ordered.put(entry.getKey(), entry.getValue()));
                List<String> options = new ArrayList<>(ordered.keySet());
                ordered.put(ChoiceContext.CastStepChoice.COST_POSITION, position);
                throw new CastStepStop(request, cast -> interactionHandlerRegistry.begin(gameData,
                        new PendingInteraction.ColorChoice(playerId, null, null,
                                new ChoiceContext.CastStepChoice(cast, CastStep.COST_WAY, face, ordered, List.of()),
                                options, "Choose how to pay the additional cost of " + face.getName() + ".")));
            }
        }
        return request.answering(CastStep.COST_WAY);
    }

    /**
     * Announces the objects each of {@code face}'s additional costs takes that the cast {@code request} doesn't name
     * yet (CR 601.2b, 601.2h), one cost at a time in the order of its costs ({@link CastStep#COSTS}): the permanents
     * of the costs {@link #asksPermanents} names, the graveyard or hand cards of those {@link #asksCards} names
     * ({@link #askCostCards}), a forage's Food or graveyard cards ({@link #announceForage}), each also as the side of an
     * "[A] or [B]" cost the cast announced, the objects of the costs {@code permissionCosts} the permission it is made
     * through has it pay and of the {@code alternative} cost it pays ({@link #announceCastingCost}), the cards each
     * payment of a repeatable cost exiles or discards, the sacrifices a permanent imposes on it, and last what it gives
     * up to reduce its cost ({@link #announceReduction}). A cost whose only legal answer takes every object that could
     * pay it names them unasked, and one nothing could pay that may take none is left unpaid; a single sacrifice, and a
     * single discard that isn't a side, is asked as the cast pays it
     * ({@code SpellCastingService.unnamedSourceCastCost}). Each answer is made again through
     * {@link CastSessionService#answerCosts} or {@link CastSessionService#answerCostCards}.
     *
     * @return the request with every such cost named, the step closed
     * @throws CastStepStop when its caster is asked
     * @throws IllegalStateException when a cost can't be paid
     */
    private CastRequest announceCostObjects(GameData gameData, UUID playerId, Zone zone, Card physicalCard,
                                            Card face, CastRequest request, boolean faceDown, boolean paysManaCost,
                                            String price, List<CastCosts.PayableCost> permissionCosts,
                                            HandAlternativeCost alternative) {
        request = announceCostChoices(gameData, playerId, face, request);
        List<CastCosts.PayableCost> parts = new ArrayList<>(castCosts.additionalCosts(gameData, playerId, face));
        List<CastCosts.PayableCost> reductions = parts.stream()
                .filter(part -> part.cost() instanceof SacrificeCreaturesForCostReductionEffect
                        || part.cost() instanceof RemoveCountersForCostReductionEffect).toList();
        parts.removeAll(reductions);
        parts.addAll(permissionCosts);
        if (alternative != null) {
            parts.addAll(CastCosts.alternativeCostParts(alternative));
        }
        parts.addAll(castCosts.optionalCosts(gameData, face, request.kicked(), request.buyback(),
                request.repeatedAdditionalCosts()));
        for (CastCosts.PayableCost part : parts) {
            CostKey key = part.key();
            if (key.group() == CostKey.Group.PERMISSION || key.group() == CostKey.Group.ALTERNATIVE) {
                request = announceCastingCost(gameData, playerId, new CastCostQuestions.Cast(zone, physicalCard,
                        face, request, paysManaCost, price, alternative), part);
                continue;
            }
            if (key.choosesAlternative() ? !request.names(key) || !request.payment(key).isEmpty()
                    : request.names(key)) {
                continue;
            }
            CastCostQuestions.Cast costing = new CastCostQuestions.Cast(zone, physicalCard, face, request,
                    paysManaCost, price, alternative);
            if (key.group() == CostKey.Group.REPEATED) {
                request = askCostCards(gameData, playerId, face, request,
                        castCostQuestions.repeatedCards(gameData, playerId, costing, part));
                continue;
            }
            if (key.group() == CostKey.Group.KICKER && part.cost() instanceof KickerEffect kicker) {
                request = announceKickerObjects(gameData, playerId, costing, part, kicker);
                continue;
            }
            if (key.group() == CostKey.Group.BUYBACK && part.cost() instanceof BuybackEffect buyback) {
                request = askPartObjects(gameData, playerId, face, request,
                        castCostQuestions.buybackObjects(gameData, playerId, costing, part, buyback),
                        "The buyback of " + face.getName() + " can't be paid");
                continue;
            }
            if (!(part.cost() instanceof CostEffect cost)) {
                continue;
            }
            if (cost instanceof EscalateCost escalate) {
                CostCandidates question = castCostQuestions.escalateObjects(gameData, playerId, costing, key, escalate);
                if (question != null) {
                    request = askPartObjects(gameData, playerId, face, request, question,
                            "The " + escalate.verb() + " cost of " + face.getName() + " can't be paid");
                }
                continue;
            }
            if (cost instanceof ForageCost forage) {
                if (key.choosesAlternative()) {
                    request = announceForage(gameData, playerId, face, request,
                            castCostQuestions.forage(gameData, playerId, costing, key, forage));
                }
                continue;
            }
            if (asksChosenObjects(face, cost)) {
                request = announceChoosingCost(gameData, playerId, costing, key, cost);
                continue;
            }
            if (asksCards(cost, key.choosesAlternative())) {
                CostCandidates question = castCostQuestions.cardCost(gameData, playerId, costing, key, part.action(),
                        cost);
                if (question != null) {
                    request = askCostCards(gameData, playerId, face, request, question);
                }
                continue;
            }
            if (!asksPermanents(face, cost)) {
                continue;
            }
            CostCandidates question = castCostQuestions.permanentCost(gameData, playerId, costing, key, part.action(),
                    cost);
            List<UUID> candidates = question.permanents();
            if (candidates.size() < question.minimum()) {
                throw new IllegalStateException("The additional cost of " + face.getName() + " can't be paid");
            }
            int most = Math.min(question.maximum(), candidates.size());
            if (most == 0) {
                continue;
            }
            if (question.minimum() == candidates.size()) {
                request = request.toBuilder().pay(CostPayment.permanents(key, candidates)).build();
                continue;
            }
            CastRequest asked = request;
            throw new CastStepStop(asked, cast -> playerInputService.beginMultiPermanentChoice(gameData, playerId,
                    candidates, most, new MultiPermanentChoiceContext.CastStepCosts(cast, key, question.minimum()),
                    question.prompt()));
        }
        if (!faceDown && !request.names(CastCosts.IMPOSED_SACRIFICE)) {
            CostCandidates imposed = castCostQuestions.imposedSacrifice(gameData, playerId, face,
                    CastCosts.IMPOSED_SACRIFICE);
            if (imposed != null) {
                request = askPartObjects(gameData, playerId, face, request, imposed,
                        "The sacrifices imposed on " + face.getName() + " can't be paid");
            }
        }
        // What reduces the cost comes last: how much of it the mana needs depends on every other cost.
        for (CastCosts.PayableCost part : reductions) {
            request = announceReduction(gameData, playerId, new CastCostQuestions.Cast(zone, physicalCard, face,
                    request, paysManaCost, price, alternative), part);
        }
        return request.answering(CastStep.COSTS);
    }

    /**
     * Names or asks the creatures {@code part} sacrifices, or those it removes a counter from, to reduce the cost of
     * {@code cast} (CR 601.2f): the sacrifices at once, the counters one at a time, as one creature may lose several,
     * until its caster names none, which ends the step ({@link CastSessionService#answerCosts}), or no counter is left.
     *
     * @return the request with them named
     * @throws CastStepStop when its caster is asked
     */
    private CastRequest announceReduction(GameData gameData, UUID playerId, CastCostQuestions.Cast cast,
                                          CastCosts.PayableCost part) {
        CastRequest request = cast.request();
        CostKey key = part.key();
        boolean counters = part.cost() instanceof RemoveCountersForCostReductionEffect;
        if (request.names(key) && (!counters || request.payment(key).isEmpty())) {
            return request;
        }
        CostCandidates question = castCostQuestions.candidates(gameData, playerId, cast, part);
        List<UUID> candidates = question.permanents();
        if (candidates.isEmpty()) {
            return request;
        }
        if (question.minimum() == candidates.size()) {
            CastRequest named = request.toBuilder().pay(CostPayment.permanents(key, candidates)).build();
            return counters ? announceReduction(gameData, playerId, cast.with(named), part) : named;
        }
        throw new CastStepStop(request, stopped -> playerInputService.beginMultiPermanentChoice(gameData, playerId,
                candidates, Math.min(question.maximum(), candidates.size()),
                new MultiPermanentChoiceContext.CastStepCosts(stopped, key, question.minimum()), question.prompt()));
    }

    /**
     * Announces the X of a spell whose alternative cost exiles a hand card with mana value X (CR 107.3a, 601.2b): its
     * caster chooses the card, which sets X to its mana value, so X is never one no card of theirs has. Leaves X open
     * for a cost that exiles no such card.
     *
     * @throws CastStepStop when its caster is asked
     * @throws IllegalStateException when no card could be exiled
     */
    private CastRequest announceXOfExiledCard(GameData gameData, UUID playerId, CastCostQuestions.Cast cast) {
        for (CastCosts.PayableCost part : CastCosts.alternativeCostParts(cast.alternative())) {
            if (part.cost() instanceof ExileCardsFromHandCastingCost exile && exile.manaValueEqualsX()) {
                CastRequest request = announceCastingCost(gameData, playerId, cast, part);
                Card exiled = CastCostQuestions.countedHandCards(gameData, playerId, cast.physicalCard().getId())
                        .get(request.payment(part.key()).handCardIndices().getFirst());
                return request.toBuilder().xValue(gameData.manaValueOf(exiled)).build().answering(CastStep.X);
            }
        }
        return cast.request();
    }

    /**
     * Names or asks the objects {@code part}, a cost of the permission the cast is made through or of the alternative
     * cost it pays, takes ({@link CastCostQuestions#castingCostObjects}): counters are named one at a time, as one
     * permanent may lose several, and unasked when only one permanent has any left to lose or every counter offered is
     * needed.
     *
     * @return the request with the objects named
     * @throws CastStepStop when its caster is asked
     * @throws IllegalStateException when the cost can't be paid
     */
    private CastRequest announceCastingCost(GameData gameData, UUID playerId, CastCostQuestions.Cast cast,
                                               CastCosts.PayableCost part) {
        CastRequest request = cast.request();
        CostKey key = part.key();
        int counters = CastCostQuestions.countersRemoved(cast, part);
        List<UUID> chosen = request.payment(key).permanentIds();
        if (counters > 0 ? chosen.size() >= counters : request.names(key)) {
            return request;
        }
        if (counters > 0) {
            Map<UUID, Integer> removable = castCostQuestions.removableCounters(gameData, playerId, cast, part);
            int left = counters - chosen.size();
            int available = removable.values().stream().mapToInt(Integer::intValue).sum();
            if (available == left || available > left && removable.size() == 1) {
                List<UUID> named = new ArrayList<>();
                removable.forEach((id, count) -> named.addAll(Collections.nCopies(Math.min(count, left), id)));
                return request.toBuilder().pay(CostPayment.permanents(key, named)).build();
            }
            if (available < left) {
                throw new IllegalStateException("The additional cost of " + cast.face().getName() + " can't be paid");
            }
        }
        CostCandidates question = castCostQuestions.castingCostObjects(gameData, playerId, cast, part);
        if (question == null) {
            return request;
        }
        if (part.cost() instanceof CastCosts.Forage) {
            return announceForage(gameData, playerId, cast.face(), request, question);
        }
        return question.cardZone() != null ? askCostCards(gameData, playerId, cast.face(), request, question)
                : askCostObjects(gameData, playerId, request, question);
    }

    /**
     * Names or asks the objects {@code part}, a cost of the kicker the cast pays, takes (CR 702.33a, 601.2h): the
     * permanents it sacrifices, the untapped permanent it taps or the permanent it returns to its owner's hand, among
     * those its caster controls that could pay it; the card of their hand it discards; or a forage's Food or graveyard
     * cards (CR 701.61a). The objects are named unasked when only they could pay it.
     *
     * @return the request with the objects named
     * @throws CastStepStop when its caster is asked
     * @throws IllegalStateException when the kicker can't be paid
     */
    private CastRequest announceKickerObjects(GameData gameData, UUID playerId, CastCostQuestions.Cast cast,
                                              CastCosts.PayableCost part, KickerEffect kicker) {
        Card face = cast.face();
        if (CastCostQuestions.kickerCost(part, kicker) instanceof ForageCost forage) {
            return announceForage(gameData, playerId, face, cast.request(),
                    castCostQuestions.forage(gameData, playerId, cast, part.key(), forage));
        }
        return askPartObjects(gameData, playerId, face, cast.request(),
                castCostQuestions.kickerObjects(gameData, playerId, cast, part, kicker),
                "The kicker of " + face.getName() + " can't be paid");
    }

    /**
     * Names or asks the objects {@code question}, a kicker's, a buyback's or an escalate's cost that takes an exact
     * number of them ({@link CastCostQuestions}), says it takes: the cards of its caster's hand it discards
     * ({@link #askCostCards}), or the permanents it sacrifices, taps or returns, named unasked when only they could pay
     * it.
     *
     * @return the request with the objects named
     * @throws CastStepStop when its caster is asked
     * @throws IllegalStateException with {@code unpayable} when the permanents can't pay it
     */
    private CastRequest askPartObjects(GameData gameData, UUID playerId, Card face, CastRequest request,
                                       CostCandidates question, String unpayable) {
        if (question.cardZone() != null) {
            return askCostCards(gameData, playerId, face, request, question);
        }
        List<UUID> candidates = question.permanents();
        int count = question.minimum();
        CostKey key = question.key();
        if (candidates.size() < count) {
            throw new IllegalStateException(unpayable);
        }
        if (candidates.size() == count) {
            return request.toBuilder().pay(CostPayment.permanents(key, candidates)).build();
        }
        throw new CastStepStop(request, cast -> playerInputService.beginMultiPermanentChoice(gameData, playerId,
                candidates, count, new MultiPermanentChoiceContext.CastStepCosts(cast, key, count),
                question.prompt()));
    }

    /**
     * Whether the costs step ({@link #announceCostObjects}) asks {@code cost}, an additional cost of {@code face}, by
     * what it chooses ({@link #announceChoosingCost}, {@link #announceCostChoices}): casualty's creature (CR 702.153a),
     * teamwork's creatures, a waterbend's artifacts and creatures to tap (CR 701.67a), what a behold reveals or chooses
     * (CR 701.4a), a creature chosen or a creature card revealed, a creature type chosen, a creature or warped card
     * chosen, an opponent's card put from exile into their graveyard, and the optional cost whose payment makes the
     * spell choose every mode ({@link #allModesCost}).
     */
    public static boolean asksChosenObjects(Card face, CostEffect cost) {
        return cost instanceof CasualtyCost || cost instanceof TeamworkCost || cost instanceof WaterbendCost
                || cost instanceof BeholdCost || cost instanceof ChooseCreatureOrRevealCreatureCardCost
                || cost instanceof ChooseCreatureTypeCost || cost instanceof ChooseCreatureOrWarpedCardCost
                || cost instanceof PutOpponentOwnedExiledCardIntoGraveyardCost
                || cost.equals(allModesCost(face));
    }

    /**
     * Announces what {@code face}'s additional costs that take no object choose, as the costs step's first questions
     * (CR 601.2b, {@link CastCostQuestions#costChoices}): the creature type "choose a creature type" names, every
     * creature type offered, those most common among the creatures on the battlefield first; and the creature its
     * caster controls or warped creature card they own in exile a cost chooses, or the card an opponent owns in exile
     * it puts into that player's graveyard, each named unasked when it is the only one. Each is kept on the request,
     * not as a payment.
     *
     * @throws CastStepStop when its caster is asked
     * @throws IllegalStateException when no object could be chosen
     */
    private CastRequest announceCostChoices(GameData gameData, UUID playerId, Card face, CastRequest request) {
        List<CostEffect> costs = face.getCastingCosts();
        for (int position = 0; position < costs.size(); position++) {
            CostEffect cost = costs.get(position);
            CostKey key = CostKey.additional(position);
            if (cost instanceof ChooseCreatureTypeCost && request.beholdChosenSubtype() == null) {
                askCreatureType(gameData, playerId, face, request, key,
                        castCostQuestions.creatureTypesByCount(gameData), false,
                        "Choose a creature type to cast " + face.getName() + ".");
            }
            if (!(cost instanceof ChooseCreatureOrWarpedCardCost
                    || cost instanceof PutOpponentOwnedExiledCardIntoGraveyardCost)
                    || request.chosenAdditionalCostObjectId() != null) {
                continue;
            }
            CostCandidates question = castCostQuestions.chosenObject(gameData, playerId, face, key, cost);
            List<UUID> permanents = question.permanents();
            List<UUID> exiled = question.exiledCards();
            if (permanents.isEmpty() && exiled.isEmpty()) {
                throw new IllegalStateException("The additional cost of " + face.getName() + " can't be paid");
            }
            if (permanents.size() + exiled.size() == 1) {
                request = request.toBuilder().chosenAdditionalCostObjectId(permanents.isEmpty() ? exiled.getFirst()
                        : permanents.getFirst()).build();
                continue;
            }
            throw new CastStepStop(request, cast -> playerInputService.beginMultiPermanentChoice(gameData, playerId,
                    permanents, exiled, 1, new MultiPermanentChoiceContext.CastStepCosts(cast, key, 1, false, 0,
                            true), question.prompt()));
        }
        return request;
    }

    /**
     * Names or asks what {@code cost}, keyed {@code key}, takes or chooses for {@code cast}
     * ({@link #asksChosenObjects}), from the objects {@link CastCostQuestions#choosingCost} offers:
     * <ul>
     *   <li>casualty: a creature with the power it names, or X announced, or greater to sacrifice, or none
     *       (CR 702.153a);</li>
     *   <li>teamwork: untapped creatures with at least the total power it names to tap, or none, when theirs could
     *       reach it;</li>
     *   <li>waterbend: whether an optional one is paid, when its caster could pay it, and then up to as many untapped
     *       artifacts and creatures to tap as its generic mana, at least as many as the mana leaves unpaid
     *       (CR 701.67a, 701.67b, 601.2h);</li>
     *   <li>behold: the permanents and hand cards of its quality (CR 701.4a), as many as it beholds, or none for an
     *       optional one or one its caster pays mana for instead, which needs that mana; for a behold of a creature
     *       type chosen, the type first, among those with enough creatures; a behold paid only by a flashback cast is
     *       asked only of a cast from a graveyard;</li>
     *   <li>a creature its caster controls or a creature card revealed from their hand;</li>
     *   <li>the optional cost whose payment makes the spell choose every mode ({@link #allModesCost}): paid when the
     *       spell chose every mode, else declined unasked.</li>
     * </ul>
     *
     * @return the request with the cost named, or as it was when nothing is named yet
     * @throws CastStepStop when its caster is asked
     * @throws IllegalStateException when the cost can't be paid
     */
    private CastRequest announceChoosingCost(GameData gameData, UUID playerId, CastCostQuestions.Cast cast,
                                             CostKey key, CostEffect cost) {
        Card face = cast.face();
        CastRequest request = cast.request();
        boolean allModesCost = cost.equals(allModesCost(face));
        if (allModesCost && !choosesEveryMode(face, request)) {
            return request.toBuilder().announce(key).build();
        }
        switch (cost) {
            case TeamworkCost teamwork -> {
                CostCandidates question = castCostQuestions.choosingCost(gameData, playerId, cast, key, teamwork);
                if (castCostQuestions.greatestTotalPower(gameData, question.permanents()) < teamwork.requiredPower()) {
                    if (allModesCost) {
                        throw new IllegalStateException("The additional cost of " + face.getName()
                                + " can't be paid");
                    }
                    return request.toBuilder().announce(key).build();
                }
                return askCostObjects(gameData, playerId, request, question);
            }
            case WaterbendCost waterbend -> {
                return announceWaterbend(gameData, playerId, cast, key, waterbend);
            }
            case BeholdCost behold when behold.chosenCreatureType() && request.beholdChosenSubtype() == null -> {
                List<CardSubtype> types = castCostQuestions.beholdCreatureTypes(gameData, playerId,
                        cast.physicalCard().getId(), behold.count());
                if (types.isEmpty()) {
                    if (!behold.optional()) {
                        throw new IllegalStateException("The additional cost of " + face.getName()
                                + " can't be paid");
                    }
                    return request.toBuilder().announce(key).build();
                }
                askCreatureType(gameData, playerId, face, request, key, types, behold.optional(),
                        (behold.optional() ? "You may choose" : "Choose") + " a creature type and behold "
                                + behold.count() + " creatures of that type to cast " + face.getName() + ".");
                return request;
            }
            default -> {
                CostCandidates question = castCostQuestions.choosingCost(gameData, playerId, cast, key, cost);
                return question == null ? request : askCostObjects(gameData, playerId, request, question);
            }
        }
    }

    /**
     * Names or asks the permanents a waterbend cost, keyed {@code key}, taps for {@code cast} (CR 701.67a): an
     * optional one its caster could pay is first asked whether it is paid ({@link CastRequest#waterbendPaid}), one
     * they couldn't is declined; one paid taps up to as many untapped artifacts and creatures as its generic mana, each
     * paying for {1} of it alone (CR 701.67b), at least as many as their mana and mana abilities leave unpaid beside
     * the rest of the cast's cost (CR 601.2h).
     *
     * @throws CastStepStop when its caster is asked
     * @throws IllegalStateException when a waterbend that must be paid can't be
     */
    private CastRequest announceWaterbend(GameData gameData, UUID playerId, CastCostQuestions.Cast cast, CostKey key,
                                          WaterbendCost waterbend) {
        Card face = cast.face();
        CastRequest request = cast.request();
        CostCandidates question = castCostQuestions.choosingCost(gameData, playerId, cast, key, waterbend);
        int amount = waterbend.effectiveAmount(announcedX(cast.physicalCard(), face, request));
        int most = question.maximum();
        int least = question.minimum();
        if (waterbend.optional() && !Boolean.TRUE.equals(request.waterbendPaid())) {
            if (Boolean.FALSE.equals(request.waterbendPaid()) || least > most) {
                return request.toBuilder().waterbendPaid(false).announce(key).build();
            }
            Map<String, Integer> answers = new LinkedHashMap<>();
            answers.put(WATERBEND + " {" + amount + "}", 1);
            answers.put(DONT_WATERBEND, 0);
            List<String> options = new ArrayList<>(answers.keySet());
            answers.put(ChoiceContext.CastStepChoice.COST_POSITION, key.part());
            answers.put(ChoiceContext.CastStepChoice.COST_QUESTION, ChoiceContext.CastStepChoice.WATERBEND);
            throw new CastStepStop(request, stopped -> interactionHandlerRegistry.begin(gameData,
                    new PendingInteraction.ColorChoice(playerId, null, null,
                            new ChoiceContext.CastStepChoice(stopped, CastStep.COSTS, face, answers, List.of()),
                            options, "Waterbend {" + amount + "} to cast " + face.getName() + "?")));
        }
        if (least > most) {
            throw new IllegalStateException("The waterbend cost of " + face.getName() + " can't be paid");
        }
        CastRequest named = askCostObjects(gameData, playerId, request, question);
        return named.toBuilder().announce(key).build();
    }

    /**
     * Names or asks the objects {@code question} says a cost takes or chooses among its permanents and cards (cards of
     * its caster's hand, or in exile for a chosen object): at least its minimum and at most its maximum, with a total
     * power of at least its minimum total power when any are chosen. A cost no set of them could pay fails the cast;
     * one that takes none at most is left as it is; one whose only legal answer takes every object offered names them
     * unasked; otherwise the cast stops to ask, the answer taken by {@link CastSessionService#answerCosts}.
     *
     * @return the request with the objects named, or as it was
     * @throws CastStepStop when its caster is asked
     * @throws IllegalStateException when the cost can't be paid
     */
    private CastRequest askCostObjects(GameData gameData, UUID playerId, CastRequest request,
                                       CostCandidates question) {
        List<UUID> permanents = question.permanents();
        List<UUID> cards = question.cardIds();
        int minimum = question.minimum();
        int available = permanents.size() + cards.size();
        if (available < minimum) {
            throw new IllegalStateException("The additional cost can't be paid");
        }
        int most = Math.min(question.maximum(), available);
        if (most == 0) {
            return request;
        }
        CostKey key = question.key();
        if (minimum == available) {
            List<UUID> all = new ArrayList<>(permanents);
            all.addAll(cards);
            return withCostObjects(gameData, playerId, request, key, all);
        }
        throw new CastStepStop(request, cast -> playerInputService.beginMultiPermanentChoice(gameData, playerId,
                permanents, cards, most, new MultiPermanentChoiceContext.CastStepCosts(cast, key, minimum, false,
                        question.minimumTotalPower(), false), question.prompt()));
    }

    /**
     * {@code request} naming {@code objectIds} for the cost keyed {@code key}: the permanents among them, and the cards
     * of its caster's hand by their places there without the card cast (CR 601.2a); the cost paid with none when there
     * are none.
     *
     * @throws IllegalStateException when a hand card is no longer there
     */
    static CastRequest withCostObjects(GameData gameData, UUID playerId, CastRequest request, CostKey key,
                                       List<UUID> objectIds) {
        if (objectIds.isEmpty()) {
            return request.toBuilder().announce(key).build();
        }
        List<Card> hand = gameData.playerHands.getOrDefault(playerId, List.of());
        UUID castCardId = request.cardId();
        List<Card> handWithoutCast = hand.stream().filter(card -> !card.getId().equals(castCardId)).toList();
        List<UUID> permanentIds = new ArrayList<>();
        List<Integer> handIndices = new ArrayList<>();
        for (UUID id : objectIds) {
            int index = -1;
            for (int i = 0; i < handWithoutCast.size(); i++) {
                if (handWithoutCast.get(i).getId().equals(id)) {
                    index = i;
                }
            }
            if (index >= 0) {
                handIndices.add(index);
            } else {
                permanentIds.add(id);
            }
        }
        return request.toBuilder().pay(CostPayment.of(key, permanentIds, handIndices, List.of())).build();
    }

    /**
     * Asks the creature type a cost keyed {@code key} chooses among {@code types}, or none for an {@code optional}
     * one, answered through {@link CastSessionService#answerChoice} ({@link ChoiceContext.CastStepChoice#CREATURE_TYPE}).
     *
     * @throws CastStepStop always
     */
    private void askCreatureType(GameData gameData, UUID playerId, Card face, CastRequest request, CostKey key,
                                 List<CardSubtype> types, boolean optional, String prompt) {
        Map<String, Integer> answers = new LinkedHashMap<>();
        for (CardSubtype type : types) {
            answers.put(type.name(), type.ordinal());
        }
        if (optional) {
            answers.put(DONT_CHOOSE_TYPE, ChoiceContext.CastStepChoice.NONE);
        }
        List<String> options = new ArrayList<>(answers.keySet());
        answers.put(ChoiceContext.CastStepChoice.COST_POSITION, key.part());
        answers.put(ChoiceContext.CastStepChoice.COST_QUESTION, ChoiceContext.CastStepChoice.CREATURE_TYPE);
        throw new CastStepStop(request, cast -> interactionHandlerRegistry.begin(gameData,
                new PendingInteraction.ColorChoice(playerId, null, null,
                        new ChoiceContext.CastStepChoice(cast, CastStep.COSTS, face, answers, List.of()), options,
                        prompt)));
    }

    /**
     * {@code cast}'s request with the answer {@code answer} to a costs step question of the kind {@code question} for
     * the cost at {@code position}: whether an optional waterbend is paid, 1 paying it
     * ({@link ChoiceContext.CastStepChoice#WATERBEND}); or the creature type a cost chooses by its ordinal,
     * {@link ChoiceContext.CastStepChoice#NONE} declining an optional one
     * ({@link ChoiceContext.CastStepChoice#CREATURE_TYPE}).
     */
    static CastRequest withCostChoice(CastRequest request, int question, int position, int answer) {
        CostKey key = CostKey.additional(position);
        if (question == ChoiceContext.CastStepChoice.WATERBEND) {
            return answer == 1 ? request.toBuilder().waterbendPaid(true).build()
                    : request.toBuilder().waterbendPaid(false).announce(key).build();
        }
        return answer == ChoiceContext.CastStepChoice.NONE ? request.toBuilder().announce(key).build()
                : request.toBuilder().beholdChosenSubtype(CardSubtype.values()[answer]).build();
    }

    /**
     * Whether the costs step ({@link #announceCostObjects}) asks the cards {@code cost}, an additional cost or, when
     * {@code side}, a side of an "[A] or [B]" one, takes: exiling a number of cards from its caster's graveyard (N, X,
     * or any number up to a bound), collecting evidence by mana value (CR 701.59a), discarding X cards, or several,
     * or, as a side, one, exiling any number of cards from their hand, and, as a side, foraging (CR 701.61a) or revealing a card.
     */
    public static boolean asksCards(CostEffect cost, boolean side) {
        return switch (cost) {
            case ExileCardsFromGraveyardCost exile -> exile.exactFromYourGraveyard() || exile.xForm()
                    || exile.anyNumberForm();
            case CollectEvidenceCost evidence -> evidence.manaSymbolColor() == null;
            case DiscardCardTypeCost discard -> (side || discard.count() > 1) && !discard.sameName()
                    && !discard.manaValueEqualsX();
            case DiscardXCardsCost ignored -> true;
            case ExileCardFromHandCost exile -> exile.anyNumberForm();
            case ForageCost ignored -> side;
            case RevealCardFromHandCost ignored -> side;
            default -> false;
        };
    }

    /**
     * Names or asks the cards {@code question} says a cost takes, of its caster's graveyard or hand: a cost no set of
     * the cards offered could pay fails the cast, but for one that may take none, which is left unpaid (evidence its
     * caster can't collect can't be chosen, CR 701.59b); a cost that takes every card offered names them unasked;
     * otherwise the cast stops to ask, with a choice of the cards whose answer
     * {@link CastSessionService#answerCostCards} takes.
     *
     * @return the request with the cards named, or as it was
     * @throws CastStepStop when its caster is asked
     * @throws IllegalStateException when the cost can't be paid
     */
    private CastRequest askCostCards(GameData gameData, UUID playerId, Card face, CastRequest request,
                                     CostCandidates question) {
        List<Card> candidates = question.cards();
        CostKey key = question.key();
        Zone zone = question.cardZone();
        boolean evidence = question.minimumTotalManaValue() != null;
        boolean payable = evidence
                ? candidates.stream().mapToInt(gameData::manaValueOf).sum() >= question.minimumTotalManaValue()
                : candidates.size() >= question.minimum()
                && (question.minimumCardTypes() == 0 || gameQueryService.cardTypesAmong(candidates, gameData, playerId)
                .size() >= question.minimumCardTypes());
        if (!payable) {
            if (question.minimum() == 0) {
                return request;
            }
            throw new IllegalStateException("The additional cost of " + face.getName() + " can't be paid");
        }
        int most = Math.min(question.maximum(), candidates.size());
        if (most == 0) {
            return request;
        }
        if (!evidence && question.minimum() == candidates.size()) {
            List<Integer> all = new ArrayList<>();
            for (int i = 0; i < candidates.size(); i++) {
                all.add(zoneIndexOf(gameData, playerId, zone, candidates.get(i)));
            }
            return request.toBuilder().pay(zone == Zone.HAND ? CostPayment.handCards(key, all)
                    : CostPayment.graveyardCards(key, all)).build();
        }
        throw new CastStepStop(request, cast -> interactionHandlerRegistry.begin(gameData,
                new PendingInteraction.MultiGraveyardChoice(playerId, candidates, most, GameText.plain(question.prompt()),
                        question.minimum(), question.minimumTotalManaValue(), null, null,
                        new MultiGraveyardChoiceContext.CastCostCards(cast, key, CastStep.COSTS, zone,
                                question.minimumCardTypes(), question.reduction()))));
    }

    /** The place of {@code card} in {@code playerId}'s graveyard or hand ({@code zone}), the card cast out of it. */
    private static int zoneIndexOf(GameData gameData, UUID playerId, Zone zone, Card card) {
        return (zone == Zone.HAND ? gameData.playerHands : gameData.playerGraveyards)
                .getOrDefault(playerId, List.of()).indexOf(card);
    }

    /**
     * Names or asks how the cast pays a forage, from the Foods and graveyard cards {@code question} offers
     * (CR 701.61a): a way that alone could be taken is asked alone, a Food or the three cards named unasked when they
     * are the only ones; with both, one choice offers the Foods and the graveyard cards, answered by
     * {@link CastSessionService#answerCosts}.
     *
     * @throws CastStepStop when its caster is asked
     * @throws IllegalStateException when neither way could be taken
     */
    private CastRequest announceForage(GameData gameData, UUID playerId, Card face, CastRequest request,
                                       CostCandidates question) {
        List<UUID> foods = question.permanents();
        CostKey key = question.key();
        if (foods.isEmpty()) {
            return askCostCards(gameData, playerId, face, request, question);
        }
        if (question.cards().isEmpty()) {
            if (foods.size() == 1) {
                return request.toBuilder().pay(CostPayment.permanents(key, foods)).build();
            }
            throw new CastStepStop(request, cast -> playerInputService.beginMultiPermanentChoice(gameData, playerId,
                    foods, 1, new MultiPermanentChoiceContext.CastStepCosts(cast, key, 1), question.prompt()));
        }
        List<UUID> cardIds = question.cardIds();
        throw new CastStepStop(request, cast -> playerInputService.beginMultiPermanentChoice(gameData, playerId,
                foods, cardIds, question.maximum(), new MultiPermanentChoiceContext.CastStepCosts(cast, key, 1, true),
                question.prompt()));
    }

    /**
     * Whether the costs step ({@link #announceCostObjects}) asks the permanents {@code cost}, an additional cost of
     * {@code face} or a side of one, takes: a sacrifice of several, of any number or of half of them, or an optional
     * one; a tap of N, of any number, or of creatures that each pay for {1}; a return of one or of any number of
     * permanents its caster controls; putting counters on a creature they control, but for an optional one whose
     * payment makes the spell choose every mode, which its caster announces before the modes; and exiling a
     * permanent they control.
     */
    public static boolean asksPermanents(Card face, CostEffect cost) {
        return switch (cost) {
            case SacrificePermanentCost sacrifice -> (sacrifice.multiple() || sacrifice.optional())
                    && !sacrifice.xForm() && !sacrifice.allForm();
            case TapMultiplePermanentsCost tap -> tap.count() instanceof Fixed;
            case TapAnyNumberOfPermanentsCost ignored -> true;
            case TapCreaturesForManaCost ignored -> true;
            case ReturnPermanentToHandCost returned -> !returned.anyController() && returned.count() == 1;
            case PutCounterOnControlledCreatureCost counters -> (counters.amount() instanceof Fixed
                    || counters.amount() instanceof XValue && face.getXValueCap() != null)
                    && !counters.equals(CastPayability.optionalAllModesCost(face));
            case ExilePermanentCost ignored -> true;
            default -> false;
        };
    }

    /**
     * The X a cast announces (CR 601.2b): from {@code least} to {@code most}, paid as part of {@code mana} ({@code null}
     * for an X that isn't mana) or in life when {@code life}, and announced beside the X that selects the spell's modes
     * or face when {@code modalX}. A {@code most} below {@code least} leaves only {@code least}.
     */
    private record XQuestion(int least, int most, boolean modalX, String mana, boolean life) {
    }

    /**
     * The X {@code cast} announces, its mana paid from {@code pool} or whatever its price when that is {@code null};
     * {@code null} when it announces none; only the value its text defines for one that isn't chosen. As announced so
     * far: a player named as its target before X is announced bounds it too.
     */
    private XQuestion xQuestion(GameData gameData, UUID playerId, CastCostQuestions.Cast cast,
                                List<CastCosts.PayableCost> permissionCosts, ManaPool pool) {
        Zone zone = cast.zone();
        Card physicalCard = cast.physicalCard();
        Card face = cast.face();
        CastRequest request = cast.request();
        // A split card's cost is that of the half chosen (CR 709.3a, 709.3b).
        Card costed = physicalCard.isWholeSplitCard() && face == physicalCard
                ? SpellCastingService.selectedModeTimingCharacteristics(face, request.xValue()) : face;
        ManaCost manaCost = gameData.manaCostOf(costed);
        // A modal spell's X, and a modal double-faced card's back face's, is announced beside the X that
        // selects its modes or its face.
        boolean modalX = modalOf(face) != null || physicalCard.isModalDoubleFaced() && face != physicalCard;
        boolean paysOwnX = cast.paysManaCost() && manaCost != null && manaCost.hasX();
        String xCost = paysOwnX ? gameData.baseManaCostOf(costed)
                : SpellCastingService.priceIncludesX(cast.price()) ? cast.price() : null;
        // An X only in an additional cost ("pay X life") is announced whatever pays the mana cost (CR 107.3a);
        // one also in a mana cost that isn't paid is 0 (CR 107.3b).
        XBounds costX = additionalCostX(gameData, playerId, physicalCard, face);
        boolean asksCostX = xCost == null && costX != null && (manaCost == null || !manaCost.hasX());
        // The X of a cost its permission has it pay is its X whatever its mana cost has (CR 107.3a).
        XBounds permissionX = castCostQuestions.permissionX(gameData, playerId, cast, permissionCosts);
        // A kicker with {X} has its X announced when it is paid, whatever pays the mana cost (CR 107.3a).
        KickerEffect xKicker = xCost == null && request.kicked() ? kickerWithX(gameData, face) : null;
        if (xCost == null && !asksCostX && xKicker == null && permissionX == null) {
            return null;
        }
        OptionalInt definedX = xCost == null ? OptionalInt.empty()
                : spellCastingService.definedX(gameData, face, playerId);
        if (definedX.isPresent()) {
            // An X its text defines isn't its caster's to choose (CR 107.3c).
            return new XQuestion(definedX.getAsInt(), definedX.getAsInt(), modalX, xCost, false);
        }
        int minimum = Math.max(0, Math.max(face.getMinimumXValue(),
                xCost == null || paysOwnX ? 0 : priceMinimumX(gameData)));
        int maximum = Math.min(xTargetCap(gameData, playerId, face, request), xValueCap(gameData, playerId, face));
        if (xCost != null && pool != null) {
            maximum = Math.min(maximum, maxX(gameData, playerId, zone, physicalCard, costed, xCost, request.kicked(),
                    request.repeatedAdditionalCosts(),
                    castCostQuestions.harmonizeReduction(gameData, playerId, cast, permissionCosts)
                            + castCostQuestions.handExileReduction(gameData, playerId, cast), pool));
        }
        if (xKicker != null && pool != null) {
            maximum = Math.min(maximum, kickerMaxX(gameData, playerId, zone, physicalCard, face, xKicker,
                    request.repeatedAdditionalCosts(), pool));
        }
        if (permissionX != null) {
            minimum = Math.max(minimum, permissionX.minimum());
            maximum = Math.min(maximum, permissionX.maximum());
        }
        if (costX != null) {
            minimum = Math.max(minimum, costX.minimum());
            maximum = Math.min(maximum, costX.maximum());
        }
        maximum = Math.min(maximum, waterbendXCap(gameData, playerId, cast));
        maximum = Math.min(maximum, exactlyXDivisionCap(gameData, playerId, face, request.kicked()));
        return new XQuestion(minimum, maximum, modalX,
                xCost != null ? xCost : xKicker != null ? xKicker.cost() : null, costX != null && costX.life());
    }

    /**
     * The greatest X {@code cast}, a cast of a card in a hand or the command zone, could announce with its total cost
     * for the targets it names paid from {@code pool} ({@link CastCostQuestions#payableFrom}), or whatever that costs
     * when {@code pool} is {@code null}: at most what its X step would offer. Empty for a cast that announces no X, -1
     * when it may announce none.
     */
    public OptionalInt greatestX(GameData gameData, UUID playerId, CastCostQuestions.Cast cast, ManaPool pool) {
        XQuestion question = xQuestion(gameData, playerId, cast, List.of(), pool);
        if (question == null) {
            return OptionalInt.empty();
        }
        if (pool == null) {
            return OptionalInt.of(question.most() < question.least() ? -1 : question.most());
        }
        int x = Math.max(question.least(), question.most());
        while (x >= question.least() && !castCostQuestions.payableFrom(gameData, playerId,
                cast.with(withX(cast.request(), x, question.modalX())), pool)) {
            // Only mana or life makes a smaller X cheaper.
            x = question.mana() == null && !question.life() ? -1 : x - 1;
        }
        return OptionalInt.of(x < question.least() ? -1 : x);
    }

    /** The X {@code face}'s text defines for its mana cost ({@link SpellCastingService#definedX}). */
    public OptionalInt definedX(GameData gameData, UUID playerId, Card face) {
        return spellCastingService.definedX(gameData, face, playerId);
    }

    /**
     * The least and the most X may be for the X in {@code face}'s additional costs (CR 107.3a), or {@code null} when
     * none has one: the life its caster could pay for "pay X life" (none when they can't pay life, CR 119.4, 119.8),
     * a "choose a number" cost's range, the cards of its caster's graveyard or hand, the card cast aside, that "exile X
     * cards from your graveyard" or "discard X cards" could take (CR 118.3), and no bound for "blight X", whose bound
     * the card sets ({@link #xValueCap}); {@code life} when X is paid in life.
     */
    private XBounds additionalCostX(GameData gameData, UUID playerId, Card physicalCard, Card face) {
        XBounds bounds = null;
        for (CostEffect cost : face.getCastingCosts()) {
            XBounds own = switch (cost) {
                case ExileCardsFromGraveyardCost exile when exile.xForm() -> new XBounds(
                        exile.requireAtLeastOne() ? 1 : 0, additionalSpellCostService.costCardCandidates(gameData,
                        playerId, physicalCard.getId(), exile).size(), false);
                case DiscardXCardsCost discard -> new XBounds(0, additionalSpellCostService.costCardCandidates(
                        gameData, playerId, physicalCard.getId(), discard).size(), false);
                case PayLifeCost life when life.amount() instanceof XValue -> new XBounds(0,
                        gameQueryService.canPayLifeForCosts(gameData, playerId)
                                ? Math.max(0, gameData.getLife(playerId)) : 0, true);
                case PutCounterOnControlledCreatureCost counters when counters.amount() instanceof XValue ->
                        new XBounds(0, Integer.MAX_VALUE, false);
                case ChooseXValueCost choose -> new XBounds(choose.minValue(), choose.maxValue(), false);
                case SacrificePermanentCost sacrifice when EffectResolution.sacrificeSetsTargets(face, sacrifice) ->
                        new XBounds(0, additionalSpellCostService.costPermanentCandidates(gameData, playerId,
                                sacrifice).size(), false);
                default -> null;
            };
            if (own != null) {
                bounds = bounds == null ? own : bounds.within(own);
            }
        }
        return bounds;
    }

    /** The bounds costs set on an X ({@link #additionalCostX}, {@link CastCostQuestions#permissionX}). */
    record XBounds(int minimum, int maximum, boolean life) {

        /** The bounds of an X both these and {@code other} bound. */
        XBounds within(XBounds other) {
            return new XBounds(Math.max(minimum, other.minimum), Math.min(maximum, other.maximum),
                    life || other.life);
        }
    }

    /**
     * The most X may be by {@code face}'s own bound on it ("X can't be greater than the greatest toughness among
     * creatures you control"), unbounded when it has none.
     */
    private int xValueCap(GameData gameData, UUID playerId, Card face) {
        return face.getXValueCap() == null ? Integer.MAX_VALUE : Math.max(0, amountEvaluationService.evaluate(
                gameData, face.getXValueCap(), AmountContext.forCasting(playerId, 0, face)));
    }

    static boolean announcesSide(CastRequest request, int position) {
        return request.costPayments().stream().anyMatch(payment -> payment.key().group() == CostKey.Group.ADDITIONAL
                && payment.key().part() == position && payment.key().choosesAlternative());
    }

    /**
     * {@code request} announcing side {@code side} of the "[A] or [B]" additional cost at {@code position} (CR 601.2b)
     * by a payment keyed to it that names no object: a side that takes objects has them asked as the cast pays it.
     */
    static CastRequest withCostWay(CastRequest request, int position, int side) {
        return request.toBuilder().announce(CostKey.alternative(CostKey.Group.ADDITIONAL, position, side)).build();
    }

    /**
     * The question which other player helps pay the assist kicker {@code request} pays for {@code face}
     * (CR 702.132a), or {@code null} when it was asked already, the cast pays no assist cost, its total cost has no
     * generic mana or there is no other player.
     */
    Consumer<GameData.SpellCastReplay> assistQuestion(GameData gameData, UUID playerId, Zone zone, Card physicalCard,
                                                      Card face, CastRequest request, boolean paysManaCost) {
        KickerEffect kicker = request.kicked() ? gameData.kickerOf(face) : null;
        if (request.assist() != null || kicker == null || !kicker.assist()) {
            return null;
        }
        int maximum = assistableMana(gameData, playerId, zone, physicalCard, face, kicker, paysManaCost);
        Map<String, Integer> answers = new LinkedHashMap<>();
        answers.put("Nobody", ChoiceContext.CastStepChoice.NONE);
        for (UUID otherId : assistingPlayers(gameData, playerId)) {
            answers.put(gameData.playerIdToName.get(otherId), gameData.orderedPlayerIds.indexOf(otherId));
        }
        if (maximum == 0 || answers.size() == 1) {
            return null;
        }
        List<String> options = new ArrayList<>(answers.keySet());
        answers.put(ChoiceContext.CastStepChoice.ASSIST_MAXIMUM, maximum);
        return cast -> interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(playerId, null,
                null, new ChoiceContext.CastStepChoice(cast, CastStep.ASSIST, face, answers, List.of()), options,
                "Choose another player to help pay the kicker cost of " + face.getName() + "."));
    }

    /**
     * Asks {@code assistingId}, chosen to help pay for {@code cast} of {@code face}, how much of {@code maximum} generic
     * mana they pay; mana abilities may be activated while the question is open (CR 605.3a, 702.132a).
     */
    void askAssistMana(GameData gameData, GameData.SpellCastReplay cast, Card face, UUID assistingId, int maximum) {
        Map<String, Integer> answers = new LinkedHashMap<>();
        answers.put("Pay nothing", 0);
        for (int mana = 1; mana <= maximum; mana++) {
            answers.put("Pay {" + mana + "}", mana);
        }
        GameData.SpellCastReplay asked = cast.withRequest(cast.request().toBuilder()
                .assist(CastAssist.asked(assistingId)).build());
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(assistingId, null, null,
                new ChoiceContext.CastStepChoice(asked, CastStep.ASSIST, face, answers, List.of()),
                new ArrayList<>(answers.keySet()), "Activate mana abilities if you want to, then choose how much of the "
                + "kicker cost of " + face.getName() + " you pay for " + cast.player().getUsername() + "."));
    }

    private static List<UUID> assistingPlayers(GameData gameData, UUID playerId) {
        return gameData.orderedPlayerIds.stream().filter(id -> !id.equals(playerId)).toList();
    }

    /**
     * The generic mana another player may pay of {@code face}'s assist {@code kicker}: that cost's own, at most what the
     * reductions leave in the spell's total cost (CR 601.2f, 702.132a).
     */
    private int assistableMana(GameData gameData, UUID playerId, Zone zone, Card physicalCard, Card face,
                               KickerEffect kicker, boolean paysManaCost) {
        String paid = manaPaid(gameData, playerId, face, physicalCard.getId(), zone, gameData.castSourceOf(playerId),
                paysManaCost, gameData.announcedAlternativeCostId) + kicker.cost();
        Card costed = costed(physicalCard, face);
        int total = castingCostService.applyColoredManaCostReductions(gameData, playerId, costed, new ManaCost(paid))
                .getGenericCost()
                + castingCostService.getTotalCostChange(gameData, playerId, costed, 0, zone, true, false, paid, 0);
        return Math.clamp(total, 0, new ManaCost(kicker.cost()).getGenericCost());
    }

    /** Stops the cast to ask whether {@code face}'s {@code kicker} is paid. */
    private void askKicker(GameData gameData, UUID playerId, Card face, KickerEffect kicker, CastRequest request) {
        Map<String, Integer> answers = new LinkedHashMap<>();
        answers.put("Pay the kicker cost (" + CastPayability.kickerWords(kicker, kicker.cost())
                + ")", 1);
        answers.put("Don't pay the kicker cost", 0);
        throw new CastStepStop(request, cast -> interactionHandlerRegistry.begin(gameData,
                new PendingInteraction.ColorChoice(playerId, null, null,
                        new ChoiceContext.CastStepChoice(cast, CastStep.KICKER, face, answers, List.of()),
                        new ArrayList<>(answers.keySet()), "Pay the kicker cost of " + face.getName() + "?")));
    }

    /** Stops the cast to ask whether {@code face}'s {@code buyback} cost is paid (CR 601.2b, 702.27a). */
    private void askBuyback(GameData gameData, UUID playerId, Card face, BuybackEffect buyback, CastRequest request) {
        Map<String, Integer> answers = new LinkedHashMap<>();
        answers.put("Pay the buyback cost (" + CastPayability.buybackWords(buyback) + ")", 1);
        answers.put("Don't pay the buyback cost", 0);
        throw new CastStepStop(request, cast -> interactionHandlerRegistry.begin(gameData,
                new PendingInteraction.ColorChoice(playerId, null, null,
                        new ChoiceContext.CastStepChoice(cast, CastStep.BUYBACK, face, answers, List.of()),
                        new ArrayList<>(answers.keySet()), "Pay the buyback cost of " + face.getName() + "?")));
    }

    /**
     * Whether the cast is offered {@code buyback} (CR 601.2b, 702.27a): its costs other than mana could be paid with
     * what its caster has (the permanents it sacrifices, the cards it discards, the life it pays, CR 118.3); and its
     * mana, with its buyback cost changes, could be paid beside the mana the cast pays otherwise ({@link #paidMana},
     * its kicker's when {@code kicked}), spent as though of any type when the cast an effect makes lets it be
     * (CR 609.4b).
     */
    private boolean offersBuyback(GameData gameData, UUID playerId, Zone zone, Card physicalCard, Card face,
                                  BuybackEffect buyback, boolean kicked) {
        if (!CastPayability.nonManaBuybackCosts(buyback).stream().allMatch(cost ->
                additionalSpellCostService.alternativeSatisfiable(gameData, playerId, face, cost, true))) {
            return false;
        }
        if (!buyback.hasManaCost()) {
            return true;
        }
        CastSource source = gameData.castSourceOf(playerId);
        Card costed = costed(physicalCard, face);
        // The total cost is the mana the cast pays with the buyback's, then every cost change once (CR 601.2f).
        String paid = paidMana(gameData, face, kicked, source, physicalCard.getId())
                + castingCostService.buybackManaCost(gameData, playerId, face, buyback);
        ManaCost cost = castingCostService.applyColoredManaCostReductions(gameData, playerId, costed,
                new ManaCost(paid));
        int change = castingCostService.getTotalCostChange(gameData, playerId, costed, 0, zone, kicked, false, paid, 0);
        ManaPool potential = potentialManaService.buildManaWindowPool(gameData, playerId);
        return cost.canPay(potential, castCostQuestions.spendContext(gameData, playerId, potential,
                face, kicked, source == null ? null : source.resolution()), 0, change);
    }

    /**
     * Announces how many of the Phyrexian mana symbols of its total cost {@code cast} pays with 2 life each rather than
     * with mana ({@link CastStep#PHYREXIAN}, CR 601.2b, 107.4f): its black symbols count among them while its caster may
     * pay life for black mana. Asked only when the cast pays its spell's mana cost and the request doesn't announce it,
     * from 0 to as many as its caster's life could pay for (CR 119.4); with only 0 possible, 0 is announced unasked.
     *
     * @return the request with the step closed
     * @throws CastStepStop when its caster is asked
     */
    private CastRequest announcePhyrexian(GameData gameData, UUID playerId, CastCostQuestions.Cast cast) {
        Card face = cast.face();
        CastRequest request = cast.request();
        CastRequest answered = request.answering(CastStep.PHYREXIAN);
        int symbols = cast.paysManaCost() && request.phyrexianLifeCount() == null
                ? phyrexianSymbols(gameData, playerId, cast) : 0;
        if (symbols == 0) {
            return answered;
        }
        boolean lifePayable = gameQueryService.canPlayerLoseLife(gameData, playerId)
                && gameQueryService.canPayLifeForCosts(gameData, playerId);
        int most = lifePayable ? Math.min(symbols, Math.max(0, gameData.getLife(playerId)) / 2) : 0;
        if (most == 0) {
            return answered.toBuilder().phyrexianLifeCount(0).build();
        }
        throw new CastStepStop(request, stopped -> interactionHandlerRegistry.begin(gameData,
                new PendingInteraction.XValueChoice(playerId, 0, most,
                        GameText.builder()
                                .text("Choose how many Phyrexian mana symbols to pay with 2 life each to cast ")
                                .ref(FaceDownVisibility.ref(gameData, face)).text(".").build(),
                        GameText.of(FaceDownVisibility.ref(gameData, face)), false, null, null, null, false, null,
                        new ChoiceContext.CastStepChoice(stopped, CastStep.PHYREXIAN, face, Map.of(), List.of()))));
    }

    /**
     * The Phyrexian mana symbols of the total cost of {@code cast} as announced so far, those of its additional costs
     * and cost increases included (CR 601.2f), its black mana symbols among them while {@code playerId} may pay 2 life
     * for each black mana (K'rrik). At least those of its mana cost: one paid with life is set aside before a reduction
     * could take it off, as the payment does.
     */
    private int phyrexianSymbols(GameData gameData, UUID playerId, CastCostQuestions.Cast cast) {
        ManaCost printed = gameData.manaCostOf(cast.face());
        if (printed == null) {
            return 0;
        }
        if (gameQueryService.canPayBlackManaWithLife(gameData, playerId)) {
            printed = printed.withBlackManaAsPhyrexian();
        }
        CastCostQuestions.LeastPayment total = castCostQuestions.leastPayment(gameData, playerId, cast);
        return Math.max(printed.getPhyrexianManaCount(), total == null ? 0 : total.mana().getPhyrexianManaCount());
    }

    /**
     * Whether the cast in progress by {@code playerId} of {@code physicalCard} pays its mana cost, known before its
     * modes: not when the effect that casts it sets a price ({@link CastSource.ResolutionCast#price}) or names
     * an alternative cost for it.
     */
    private static boolean paysManaCost(GameData gameData, UUID playerId, Card physicalCard) {
        return paysManaCost(gameData, physicalCard.getId(), gameData.castSourceOf(playerId));
    }

    /** {@link #paysManaCost(GameData, UUID, Card)} for the card {@code physicalCardId} cast from {@code source}. */
    private static boolean paysManaCost(GameData gameData, UUID physicalCardId, CastSource source) {
        if (source != null && source.resolution() != null && source.resolution().replacementManaCost() != null) {
            return false;
        }
        String alternativeCostId = gameData.resolutionCastAlternativeCostIds.get(physicalCardId);
        return alternativeCostId == null || HandAlternativeCost.MANA_COST_ID.equals(alternativeCostId);
    }

    /**
     * Whether {@code playerId}'s mana abilities could add mana to what they have now (CR 605.3a): only then is a cast
     * their mana can't pay stopped to let them activate those abilities before paying (CR 601.2g). Every mana such an
     * ability adds counts, whatever it costs: one paid with mana ("{2}: Add one mana of any color") may leave them with
     * no more mana than before, but with the color the cast needs.
     */
    boolean manaAbilitiesCouldAddMana(GameData gameData, UUID playerId) {
        ManaPool pool = gameData.playerManaPools.get(playerId);
        return potentialManaService.buildManaWindowPool(gameData, playerId).getTotalAllMana()
                > (pool == null ? 0 : pool.getTotalAllMana());
    }

    /**
     * Asks the caster of {@code cast}, whose mana can't pay its total cost, to activate mana abilities and pay, or not
     * cast it (CR 601.2g, 601.2h); the question is a mana payment, so mana abilities may be activated while it is
     * open (CR 605.3a). A cast its caster must make if able ({@link CastSource.ResolutionCast#mustCast}) isn't offered
     * to be left uncast at first while the mana they could make would pay for {@code card}: its offered options (kicker,
     * X) were bounded by that mana, so paying seems possible. It is once they chose to pay and still had too little
     * ({@code askedBefore}): that mana is an upper bound, and nobody must activate mana abilities, even to pay a
     * mandatory cost (CR 118.3c). {@code manaDue} is the mana that total cost takes.
     */
    void askPayment(GameData gameData, GameData.SpellCastReplay cast, Card card, ManaDue manaDue, boolean askedBefore) {
        UUID playerId = cast.player().getId();
        boolean mustPay = !askedBefore && cast.castSource() != null && cast.castSource().resolution() != null
                && cast.castSource().resolution().mustCast()
                && gameActionAvailabilityService.isCardPlayable(gameData, playerId, card,
                potentialManaService.buildManaWindowPool(gameData, playerId), 0);
        Map<String, Integer> answers = new LinkedHashMap<>();
        answers.put(PAY, 1);
        boolean land = manaDue != null && manaDue.paidFor() instanceof ManaPaidFor.SpecialAction;
        if (!mustPay) {
            answers.put(land ? DONT_PAY_FOR_LAND : DONT_PAY, 0);
        }
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(playerId, null,
                null, new ChoiceContext.CastStepChoice(cast, CastStep.PAYMENT, card, answers, List.of(),
                        manaDue),
                new ArrayList<>(answers.keySet()), mustPay
                ? "Activate mana abilities to pay for " + card.getName() + ", then pay: it must be cast if able."
                : "Activate mana abilities to pay for " + card.getName() + ", then pay, or don't "
                + (land ? "play" : "cast") + " it."));
    }

    /** The answer among a payment step's {@code keys} that doesn't pay, {@code null} when it offers none. */
    public static String declinedPayment(List<String> keys) {
        return keys.contains(DONT_PAY) ? DONT_PAY : keys.contains(DONT_PAY_FOR_LAND) ? DONT_PAY_FOR_LAND : null;
    }

    /**
     * Whether the cast is offered {@code kicker} (CR 601.2b, 702.33a): its costs other than mana could be paid with what
     * its caster has (a permanent to sacrifice, tap or return, a card to discard, life, a forage); its mana could be
     * paid beside the mana the cast pays otherwise ({@link #manaPaid}), with the spell's mana cost when
     * {@code paysManaCost} and with every cost change of the kicked spell (CR 601.2f), spent as though of any type when
     * the cast an effect makes lets it be (CR 609.4b); a kicker with {X} for at
     * least the card's least X (CR 107.3a), unless the price the cast pays has an {X} of its own; and,
     * when kicking the spell asks for targets, with those targets (CR 601.2c).
     */
    private boolean offersKicker(GameData gameData, UUID playerId, Zone zone, Card physicalCard, Card face,
                                 KickerEffect kicker, boolean paysManaCost) {
        if (!castTargetSupport.kickedTargetsExist(gameData, face, playerId)
                || !CastPayability.nonManaKickerCosts(kicker).stream().allMatch(cost ->
                additionalSpellCostService.alternativeSatisfiable(gameData, playerId, face, cost, true))) {
            return false;
        }
        CastSource source = gameData.castSourceOf(playerId);
        if (kickerWithX(gameData, face) == kicker) {
            String price = paidPrice(gameData, face, source, physicalCard.getId());
            return (price == null || price.isEmpty() || !new ManaCost(price).hasX())
                    && kickerMaxX(gameData, playerId, zone, physicalCard, face, kicker, List.of(),
                    potentialManaService.buildManaWindowPool(gameData, playerId))
                    >= Math.max(0, face.getMinimumXValue());
        }
        if (!kicker.hasManaCost()) {
            return true;
        }
        KickerEffect paidKicker = kicker;
        if (kicker.assist()) {
            // Another player may pay its generic mana, as much as their mana could be (CR 702.132a).
            int assisted = assistingPlayers(gameData, playerId).stream()
                    .mapToInt(id -> potentialManaService.buildManaWindowPool(gameData, id).getMostMana())
                    .max().orElse(0);
            paidKicker = kicker.assistedWith(Math.min(assisted, assistableMana(gameData, playerId, zone, physicalCard,
                    face, kicker, paysManaCost)));
        }
        // The total cost is the mana the cast pays with the kicker's, then every cost change (CR 601.2f).
        String paid = manaPaid(gameData, playerId, face, physicalCard.getId(), zone, source, paysManaCost,
                gameData.announcedAlternativeCostId) + paidKicker.cost();
        Card costed = costed(physicalCard, face);
        ManaCost cost = castingCostService.applyColoredManaCostReductions(gameData, playerId, costed,
                new ManaCost(paid));
        int change = castingCostService.getTotalCostChange(gameData, playerId, costed, 0, zone, true, false, paid, 0);
        ManaPool potential = potentialManaService.buildManaWindowPool(gameData, playerId);
        return cost.canPay(potential, castCostQuestions.spendContext(gameData, playerId, potential,
                face, true, source == null ? null : source.resolution()), 0, change);
    }

    /**
     * The mana, X as 0, the cast of {@code face}, whose card is {@code cardId}, from {@code zone} pays before any
     * additional cost: the price the effect making it sets; the mana of the alternative cost it named
     * ({@code alternativeCostId}, or the one a cast during a resolution chose), "" for one without mana or for a free
     * cast (CR 118.9); else, when {@code paysManaCost}, its mana cost, unless an effect has it cast for nothing.
     */
    private String manaPaid(GameData gameData, UUID playerId, Card face, UUID cardId, Zone zone, CastSource source,
                            boolean paysManaCost, String alternativeCostId) {
        String price = source == null || source.resolution() == null ? null
                : source.resolution().replacementManaCost();
        if (price != null) {
            return price.replace("{X}", "");
        }
        String named = gameData.resolutionCastAlternativeCostIds.getOrDefault(cardId, alternativeCostId);
        if (named != null && !HandAlternativeCost.MANA_COST_ID.equals(named)) {
            String mana = castingCostService.alternativeManaCost(gameData, playerId, face, zone, named);
            return mana == null ? "" : mana.replace("{X}", "");
        }
        String manaCost = gameData.baseManaCostOf(face);
        return !paysManaCost || manaCost == null
                || named == null && castForNothing(gameData, playerId, face, cardId, zone) ? ""
                : manaCost.replace("{X}", "");
    }

    /**
     * Whether a cast of {@code face}, whose card is {@code cardId}, from {@code zone} that names no cost doesn't pay its
     * mana cost: a permanent applies a {0} by itself, or what lets it be cast from exile or the top of a library makes
     * the cast free.
     */
    private boolean castForNothing(GameData gameData, UUID playerId, Card face, UUID cardId, Zone zone) {
        return castingCostService.hasAlternativeZeroCostFromBattlefield(gameData, playerId, face, zone)
                || zone == Zone.EXILE && castingPermissionService.exileCastIsFree(gameData, playerId, cardId, face)
                || zone == Zone.LIBRARY
                && castingPermissionService.hasLibraryTopCardFreePlayPermission(gameData, playerId, face);
    }

    /**
     * The greatest X its caster's mana could pay for {@code xCost}, {@code face}'s mana cost or the price paid instead,
     * with its kicker when it is kicked and the payments of its repeatable additional costs announced,
     * {@code repeatedPayments}, from {@code potential}: X in the colors the card lets it be paid in ("Spend only black
     * mana on X").
     */
    private int maxX(GameData gameData, UUID playerId, Zone zone, Card physicalCard, Card face, String xCost,
                     boolean kicked, List<String> repeatedPayments, int laterReduction, ManaPool potential) {
        KickerEffect kicker = kicked ? gameData.kickerOf(face) : null;
        String cost = xCost + (kicker != null && kicker.hasManaCost() ? kicker.cost() : "")
                + String.join("", repeatedPayments);
        CastSource source = gameData.castSourceOf(playerId);
        ManaSpendContext context = castCostQuestions.spendContext(gameData, playerId, potential, face, kicked,
                source == null ? null : source.resolution());
        Card costed = costed(physicalCard, face);
        return Math.max(0, greatestPayableX(new ManaCost(cost), potential, context, face.getXColorRestrictions(),
                x -> castingCostService.getTotalCostChange(gameData, playerId, costed, x, zone, kicked, false, cost, 0)
                        - laterReduction, Integer.MAX_VALUE));
    }

    /** An X beyond any threshold a cost change has, whose multiples still fit an int. */
    private static final int LARGE_X = 1_000_000;

    /**
     * The greatest X, at most {@code most}, for which {@code potential} pays {@code cost} with {@code changeFor} that X
     * more generic mana, -1 for none; X spent only in {@code xColors} unless {@code null}. The change is asked for each
     * X, as the total cost is determined with X announced (CR 601.2b, 601.2f): a minimum total cost (Trinisphere) adds
     * less the greater X is.
     */
    private static int greatestPayableX(ManaCost cost, ManaPool potential, ManaSpendContext context,
                                        Set<ManaColor> xColors, IntUnaryOperator changeFor, int most) {
        int reduction = cost.getUnusedReduction()
                - Math.min(0, Math.min(changeFor.applyAsInt(0), changeFor.applyAsInt(LARGE_X)));
        int x = Math.min(most, (potential.getTotalAllMana() + reduction) / Math.max(1, cost.getXSymbolCount()));
        while (x >= 0 && !(xColors == null ? cost.canPay(potential, context, x, changeFor.applyAsInt(x))
                : cost.canPay(potential, context, x, xColors, changeFor.applyAsInt(x)))) {
            x--;
        }
        return x;
    }

    /**
     * {@code face} as its cost is judged: a cost change kept for the card (an exile cast's reduction) applies to
     * whichever face it is cast as, so an Adventure face is judged with the card's identity, as its cast pays.
     */
    private static Card costed(Card physicalCard, Card face) {
        return face.getId().equals(physicalCard.getId()) ? face : physicalCard.createRuntimeCopyWithFace(face);
    }

    /** {@code face}'s kicker when its mana has an {X} ("Kicker {X}"), else {@code null}. */
    private static KickerEffect kickerWithX(GameData gameData, Card face) {
        KickerEffect kicker = gameData.kickerOf(face);
        return kicker != null && kicker.hasManaCost() && new ManaCost(kicker.cost()).hasX() ? kicker : null;
    }

    /**
     * The greatest X of {@code kicker}, a kicker with {X} (CR 107.3a), its caster's mana and mana abilities could pay
     * with the mana the cast of {@code face} pays besides ({@link #paidMana}) and the payments of its repeatable
     * additional costs announced, {@code repeatedPayments} (CR 601.2f, 601.2h): X spent only in the colors the kicker
     * names, each color at most once when it says so (Emblazoned Golem); -1 when not even X 0 could be paid.
     */
    private int kickerMaxX(GameData gameData, UUID playerId, Zone zone, Card physicalCard, Card face,
                           KickerEffect kicker, List<String> repeatedPayments, ManaPool potential) {
        CastSource source = gameData.castSourceOf(playerId);
        String paid = paidMana(gameData, face, false, source, physicalCard.getId()) + kicker.cost()
                + String.join("", repeatedPayments);
        Card costed = costed(physicalCard, face);
        ManaSpendContext context = castCostQuestions.spendContext(gameData, playerId, potential, face, true,
                source == null ? null : source.resolution());
        int most = !kicker.hasXColorRestriction() ? Integer.MAX_VALUE
                : kicker.xUsesEachColorAtMostOnce()
                ? (int) kicker.xColorRestrictions().stream().filter(color -> potential.get(color) > 0).count()
                : MOST_REPEATS;
        return greatestPayableX(new ManaCost(paid), potential, context,
                kicker.hasXColorRestriction() ? kicker.xColorRestrictions() : null,
                x -> castingCostService.getTotalCostChange(gameData, playerId, costed, x, zone, true, false, paid, 0),
                most);
    }

    /**
     * The most X can be when {@code face} has exactly X targets ("Return X target creature cards from your graveyard to
     * the battlefield", "Exile X target creatures you control"): the number of legal targets, so the X announced leaves
     * a legal set of targets (CR 601.2c); of a player {@code request} already names, the cards in their graveyard.
     * Unbounded for any other spell.
     */
    private int xTargetCap(GameData gameData, UUID playerId, Card face, CastRequest request) {
        if (face.getTargetGroups().size() == 1 && face.getTargetGroups().getFirst().isExactlyXScaled()) {
            return legalTargetCount(gameData, playerId, face, 1, request.kicked());
        }
        return graveyardTargetGroups.greatestX(gameData, GraveyardTargets.of(face, playerId,
                face.getCastingCostsAndSpellEffects(), 0, request.targetId())).orElse(Integer.MAX_VALUE);
    }

    /** Whether every target group {@code prepared} binds takes cards in graveyards, and it binds one. */
    private static boolean targetsOnlyInGraveyards(Card prepared) {
        return !prepared.getTargetGroups().isEmpty() && prepared.getTargetGroups().stream()
                .allMatch(group -> group.getFilter() instanceof GraveyardCardPredicateTargetFilter);
    }

    /** Whether {@code cardId} is a card in a graveyard. */
    private static boolean inAGraveyard(GameData gameData, UUID cardId) {
        return gameData.playerGraveyards.values().stream()
                .anyMatch(graveyard -> graveyard.stream().anyMatch(card -> card.getId().equals(cardId)));
    }

    /** {@code request} with X {@code x}, the modal X when {@code modalX}, the X step closed. */
    static CastRequest withX(CastRequest request, int x, boolean modalX) {
        CastRequest.Builder builder = request.answering(CastStep.X).toBuilder();
        return (modalX ? builder.modalXValue(x) : builder.xValue(x)).build();
    }

    /** Stops the cast to ask for the creature {@code face} mutates onto (CR 601.2c, 702.140a). */
    private void askMutateTarget(GameData gameData, UUID playerId, Card face, CastRequest request) {
        List<UUID> candidates = new ArrayList<>();
        gameData.forEachPermanent((ignored, permanent) -> {
            if (mutationSupport.checkCastTarget(gameData, face, playerId, permanent.getId()).isEmpty()) {
                candidates.add(permanent.getId());
            }
        });
        if (candidates.isEmpty()) {
            throw new IllegalStateException("The spell has no legal target");
        }
        throw new CastStepStop(request, cast -> {
            playerInputService.beginPermanentChoice(gameData, playerId, candidates,
                    new PermanentChoiceContext.CastStepTargets(cast),
                    "Choose a creature for " + face.getName() + " to mutate onto.");
        });
    }

    private static boolean needsTarget(Card card, List<CardEffect> effects) {
        return EffectResolution.needsTarget(effects, List.of(), card.isAuraThatRequiresAttachment(),
                card.isEnchantPlayer())
                || EffectResolution.needsSpellTarget(effects)
                || EffectResolution.targetsOnlyThroughTargetGroup(card, effects, card.getTargetFilter());
    }

    /**
     * Whether {@code playerId}'s cast of {@code card} from {@code zone} that pays its mana cost has another cost to
     * name instead ({@link #alternativeCostQuestion}): a {0} a permanent, an emblem or an effect would apply by itself
     * (As Foretold), or an alternative cost they could pay through its mana payment.
     */
    public boolean offersAlternativeCost(GameData gameData, UUID playerId, Card card, Zone zone) {
        return castingCostService.hasAlternativeZeroCostFromBattlefield(gameData, playerId, card, zone)
                || !castingCostService.payableManaPaymentAlternativeCosts(gameData, playerId, card, zone,
                potentialManaService.buildManaWindowPool(gameData, playerId)).isEmpty();
    }

    /**
     * The question naming the cost {@code playerId}'s cast of {@code card} from {@code zone} pays, answered through
     * {@code context}: the {0} a permanent, an emblem or an effect would apply by itself
     * ({@link HandAlternativeCost#FREE_CAST_ID}; when several permanents offer one once each turn, each under
     * {@link HandAlternativeCost#freeCastId}), its mana cost ({@link HandAlternativeCost#MANA_COST_ID}, which declines
     * that free cast, greyed out when the mana the caster has and could make doesn't pay it) or each alternative cost
     * they could pay through its mana payment ({@link CastingCostService#payableManaPaymentAlternativeCosts});
     * null when there is neither a free cast nor such an alternative cost.
     */
    public PendingInteraction.ColorChoice alternativeCostQuestion(GameData gameData, UUID playerId, Card card,
                                                                  Zone zone, ChoiceContext context) {
        ManaPool manaWindow = potentialManaService.buildManaWindowPool(gameData, playerId);
        List<HandAlternativeCost> alternatives = castingCostService.payableManaPaymentAlternativeCosts(gameData,
                playerId, card, zone, manaWindow);
        boolean free = castingCostService.hasAlternativeZeroCostFromBattlefield(gameData, playerId, card, zone);
        if (alternatives.isEmpty() && !free) {
            return null;
        }
        String manaCost = gameData.baseManaCostOf(card);
        List<ChoiceOption> options = new ArrayList<>();
        List<Permanent> freeCastSources = castingCostService.freeCastSourceChoices(gameData, playerId, card, zone);
        for (Permanent source : freeCastSources) {
            options.add(new ChoiceOption(HandAlternativeCost.freeCastId(source.getId()),
                    freeCastLabel(gameData, source)));
        }
        if (free && freeCastSources.isEmpty()) {
            options.add(new ChoiceOption(HandAlternativeCost.FREE_CAST_ID, freeCastLabel(gameData,
                    castingCostService.freeCastSourcePermanent(gameData, playerId, card, zone))));
        }
        options.add(new ChoiceOption(HandAlternativeCost.MANA_COST_ID,
                GameText.plain("Mana cost " + (manaCost == null || manaCost.isEmpty() ? "{0}" : manaCost))));
        for (HandAlternativeCost alternative : alternatives) {
            options.add(new ChoiceOption(alternative.id(), alternativeCostLabel(gameData, alternative)));
        }
        List<String> disabled = manaCostPayable(gameData, playerId, card, zone, manaCost)
                ? List.of() : List.of(HandAlternativeCost.MANA_COST_ID);
        return new PendingInteraction.ColorChoice(playerId, null, null, context, options,
                GameText.builder().text("Choose the cost to pay for ").ref(FaceDownVisibility.ref(gameData, card))
                        .text(".").build(), disabled);
    }

    private static boolean paysLife(AlternateHandCast cast) {
        return cast.costs().stream().anyMatch(PayLifeCost.class::isInstance);
    }

    /**
     * What a player reads for {@code alternative}: the permanent that offers it and what it pays (its mana, or the life
     * or energy it pays), or the life a "next spell" permission lets them pay.
     */
    public GameText alternativeCostLabel(GameData gameData, HandAlternativeCost alternative) {
        String payment = alternative.energyPayment() > 0 ? "pay " + alternative.energyPayment() + " energy"
                : paysLife(alternative.cast()) ? "pay " + alternative.cast().life() + " life"
                : Objects.requireNonNullElse(alternative.cast().manaCostString(), "");
        Permanent source = alternative.sourcePermanentId() == null ? null
                : gameQueryService.findPermanentById(gameData, alternative.sourcePermanentId());
        if (source == null) {
            return GameText.plain(Character.toUpperCase(payment.charAt(0)) + payment.substring(1));
        }
        return GameText.builder().ref(FaceDownVisibility.ref(gameData, source)).text(": " + payment).build();
    }

    /** What a player reads for a free cast: the permanent {@code source} that offers it, if one does, and {0}. */
    private GameText freeCastLabel(GameData gameData, Permanent source) {
        if (source == null) {
            return GameText.plain("Without paying its mana cost {0}");
        }
        return GameText.builder().ref(FaceDownVisibility.ref(gameData, source)).text(": {0}").build();
    }

    /**
     * Whether the mana {@code playerId} has and could make pays {@code manaCost}, {@code card}'s mana cost, with its
     * cost changes for a cast from {@code zone} (CR 601.2f).
     */
    private boolean manaCostPayable(GameData gameData, UUID playerId, Card card, Zone zone, String manaCost) {
        ManaCost cost = new ManaCost(manaCost == null || manaCost.isEmpty() ? "{0}" : manaCost);
        int modifier = castingCostService.getCastCostModifier(gameData, playerId, card, 0, zone);
        cost = modifier >= 0 ? cost.increasedBy(new ManaCost("{" + modifier + "}"))
                : cost.reducedBy(new ManaCost("{" + -modifier + "}"));
        return castPayability.manaPayableWithManaAbilities(gameData, playerId,
                new ManaPaidFor.Spell(card).withCast(ManaPaidFor.CastFacts.from(zone)), cost);
    }
}
