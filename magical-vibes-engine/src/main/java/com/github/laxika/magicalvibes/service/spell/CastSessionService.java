package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.IfNotCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CastAssist;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.CastStep;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.SpellFace;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.service.cast.CastOption;
import com.github.laxika.magicalvibes.service.cast.CastStart;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.normalfx.CastOfferRounds;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.EffectResolutionService;
import com.github.laxika.magicalvibes.service.effect.ReflexiveAbilitySupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.LifeSupport;
import com.github.laxika.magicalvibes.service.input.InputCompletionService;
import com.github.laxika.magicalvibes.service.input.LibraryChoiceHandlerService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * A cast an effect makes while it resolves (CR 608.2g), from its start to its end: it is made through the hand's cast
 * pipeline with every {@link CastStep} open, so the engine asks its caster each choice in turn ({@link CastAnnouncer});
 * each answer closes its step and the cast is made again with it. A cast that can't be made, or that its caster's
 * choices lead to a point it can't go past, is reversed (CR 734.1): nothing is paid and the card stays where it was,
 * and the effect's "if you don't" follows, or else a copy ceases to exist. A cast that is made is followed by the
 * effect's "if you do" riders (CR 608.2c). Either way the paused resolution then goes on, through the
 * {@link InputCompletionService} epilogue, or the library search the cast was made during goes on. It also takes the
 * answers of a cast its player begins step by step ({@link #begin}), which has no
 * resolution: one that can't go on is reversed with its card back where it was and its player keeping priority, the
 * error reaching them (CR 734.1, 734.2), and its caster may give either kind up ({@link #cancel}).
 */
@Slf4j
@Component
public class CastSessionService {

    @Autowired @Lazy private SpellCastingService spellCastingService;
    @Autowired @Lazy private CastAnnouncer castAnnouncer;
    @Autowired @Lazy private CastCostQuestions castCostQuestions;
    @Autowired @Lazy private InputCompletionService inputCompletionService;
    @Autowired @Lazy private LibraryChoiceHandlerService libraryChoiceHandlerService;
    @Autowired @Lazy private GameQueryService gameQueryService;
    @Autowired @Lazy private EffectResolutionService effectResolutionService;
    @Autowired @Lazy private LifeSupport lifeSupport;
    @Autowired @Lazy private GameLogService gameLogService;
    @Autowired @Lazy private com.github.laxika.magicalvibes.service.graveyard.GraveyardService graveyardService;
    @Autowired @Lazy private com.github.laxika.magicalvibes.service.effect.normalfx.RippleFreeCastSupport
            rippleFreeCastSupport;
    @Autowired @Lazy private com.github.laxika.magicalvibes.service.effect.normalfx.CopySupport copySupport;
    @Autowired @Lazy private com.github.laxika.magicalvibes.service.exile.ExileService exileService;

    /**
     * Begins the cast {@code start} names for {@code player}, or plays the land it names, with every choice it doesn't
     * name left for them to announce. The hand, command zone, permission and alternative cost it names are already
     * those of the cast in progress ({@code GameService#beginCast}).
     */
    public void begin(GameData gameData, Player player, CastStart start) {
        if (start.face() == null) {
            Map<SpellFace, CastOption> faces = castAnnouncer.landCardFaces(gameData, player.getId(), start);
            boolean namesHowToCast = start.alternativeCostId() != null || start.castPermissionId() != null;
            if (faces.size() > 1 || faces.size() == 1 && namesHowToCast) {
                castAnnouncer.askLandCardFace(gameData, player, start, faces);
                return;
            }
            if (faces.size() == 1) {
                begin(gameData, player, start.as(faces.values().iterator().next().face()));
                return;
            }
        }
        EnumSet<CastStep> open = EnumSet.allOf(CastStep.class);
        // The permission a card is cast from a graveyard through decides its face.
        if (start.face() != null || start.source() instanceof CastStart.Source.Graveyard) {
            open.remove(CastStep.FACE);
        }
        CastRequest.Builder request = CastRequest.builder().openSteps(open);
        switch (start.face()) {
            case null -> { }
            case FRONT -> { }
            case BACK -> request.xValue(1);
            case ADVENTURE, OMEN, SECOND_ADVENTURE -> request.adventure(true);
            case PROTOTYPED -> request.prototyped(true);
            case FACE_DOWN -> request.castFaceDown(true);
        }
        boolean forced = start.forcesAlternativeCost();
        switch (start.source()) {
            case CastStart.Source.Hand hand -> spellCastingService.playCard(gameData, player,
                    request.cardIndex(hand.index()).forceAlternateCost(forced).build());
            case CastStart.Source.Command ignored -> spellCastingService.playCard(gameData, player,
                    request.cardIndex(0).forceAlternateCost(forced).build());
            case CastStart.Source.Graveyard graveyard when graveyard.land() -> spellCastingService.playGraveyardLand(
                    gameData, player, graveyardCardId(gameData, player, graveyard.index()),
                    start.face() == CastOption.Face.BACK ? 1 : 0);
            case CastStart.Source.Graveyard graveyard -> spellCastingService.playFlashbackSpell(gameData, player,
                    request.cardIndex(graveyard.index()).build());
            case CastStart.Source.Exile exile -> spellCastingService.playCardFromExile(gameData, player,
                    request.cardIndex(-1).cardId(exile.cardId()).flashforwardCast(forced).build());
            case CastStart.Source.LibraryTop top -> spellCastingService.playCardFromLibraryTop(gameData, player,
                    request.libraryOwnerId(top.ownerId()).forceAlternateCost(forced).build());
        }
    }

    /**
     * Casts or plays {@code card}, whose player answered {@code face} to {@link CastAnnouncer#askLandCardFace}, from
     * the zone {@code asked} names: a spell for the cost and through the permission its player named with it, a land
     * for neither, as it isn't cast (CR 116.2a).
     */
    private void beginLandCardAs(GameData gameData, GameData.SpellCastReplay asked, Card card, SpellFace face) {
        CastOption.Face named = face == SpellFace.BACK_FACE ? CastOption.Face.BACK : CastOption.Face.FRONT;
        boolean land = CastAnnouncer.landCharacteristics(card, face) != null;
        CastStart start = switch (asked.castSource()) {
            case CastSource.LibraryTop top -> new CastStart(new CastStart.Source.LibraryTop(top.libraryOwnerId()), named,
                    land ? null : asked.alternativeCostId(), land ? null : top.permissionId(), false);
            case CastSource.Graveyard graveyard -> new CastStart(new CastStart.Source.Graveyard(
                    gameData.playerGraveyards.get(graveyard.ownerId()).indexOf(card), true), named, null, null, false);
            default -> new CastStart(new CastStart.Source.Exile(card.getId()), named,
                    land ? null : asked.alternativeCostId(), null, false);
        };
        String previousCost = gameData.announcedAlternativeCostId;
        String previousPermission = gameData.announcedCastPermissionId;
        gameData.announcedAlternativeCostId = start.alternativeCostId();
        gameData.announcedCastPermissionId = start.castPermissionId();
        try {
            begin(gameData, asked.player(), start);
        } finally {
            gameData.announcedAlternativeCostId = previousCost;
            gameData.announcedCastPermissionId = previousPermission;
        }
    }

    private static UUID graveyardCardId(GameData gameData, Player player, int index) {
        List<Card> graveyard = gameData.playerGraveyards.getOrDefault(player.getId(), List.of());
        if (index < 0 || index >= graveyard.size()) {
            throw new IllegalArgumentException("Invalid graveyard card index");
        }
        return graveyard.get(index).getId();
    }

    /**
     * Begins casting the exiled card, or card outside the game, {@code cardId} as {@code resolution} lets it be cast,
     * with every step for its caster to announce.
     */
    public void castDuringResolution(GameData gameData, Player player, UUID cardId,
                                     CastSource.ResolutionCast resolution) {
        castDuringResolution(gameData, player, cardId, resolution, false);
    }

    /**
     * As above; {@code inline} when the effect casting it is still resolving and goes on by itself once this returns:
     * a cast made or not made without asking anything then leaves the resolution to it, and only a cast that stopped
     * to ask resumes the paused resolution once it ends.
     */
    public void castDuringResolution(GameData gameData, Player player, UUID cardId,
                                     CastSource.ResolutionCast resolution, boolean inline) {
        CastSource source;
        try {
            source = spellCastingService.resolutionSource(gameData, player.getId(), cardId, resolution);
        } catch (IllegalStateException ex) {
            castFailed(gameData, player, cardId, resolution, !inline);
            return;
        }
        cast(gameData, player, openRequest(cardId), source, !inline);
    }

    /**
     * Begins casting the card {@code cardId}, outside the game in {@code ownerId}'s sideboard, as {@code resolution}
     * lets it be cast, with every step for its caster to announce. A card of another player's stays theirs on the
     * stack; one not cast stays outside the game. {@code inline} as for
     * {@link #castDuringResolution(GameData, Player, UUID, CastSource.ResolutionCast, boolean)}.
     */
    public void castFromSideboard(GameData gameData, Player player, UUID ownerId, UUID cardId,
                                  CastSource.ResolutionCast resolution, boolean inline) {
        cast(gameData, player, openRequest(cardId), new CastSource.OutsideGame(cardId, resolution, ownerId), !inline);
    }

    /**
     * Begins casting {@code card}, revealed from {@code ownerId}'s library and held outside every zone, as
     * {@code resolution} lets it be cast, with every step for its caster to announce; the revealed cards its follow-up
     * holds ({@link GameData.ResolutionCastFollowUp#heldCards}) go where it says once the cast is made or isn't.
     * {@code inline} as for {@link #castDuringResolution(GameData, Player, UUID, CastSource.ResolutionCast, boolean)}.
     */
    public void castRevealed(GameData gameData, Player player, UUID ownerId, Card card,
                             CastSource.ResolutionCast resolution, boolean inline) {
        cast(gameData, player, openRequest(card.getId()), new CastSource.Revealed(ownerId, card, resolution), !inline);
    }

    /**
     * Begins casting the commander {@code cardId} from {@code player}'s command zone as {@code resolution} lets it be
     * cast, with every step for its caster to announce; the commander tax is still paid (CR 903.8). Not cast, it stays
     * in the command zone. {@code inline} as for
     * {@link #castDuringResolution(GameData, Player, UUID, CastSource.ResolutionCast, boolean)}.
     */
    public void castFromCommandZone(GameData gameData, Player player, UUID cardId,
                                    CastSource.ResolutionCast resolution, boolean inline) {
        cast(gameData, player, openRequest(cardId), new CastSource.Command(cardId, resolution), !inline);
    }

    /**
     * Begins casting the card {@code cardId} in {@code ownerId}'s library as {@code resolution} lets it be cast, with
     * every step for its caster to announce. The card stays in the library until the cast is made; one that isn't made
     * leaves it where it was, and the effect's "if you don't" follows. {@code inline} as for
     * {@link #castDuringResolution(GameData, Player, UUID, CastSource.ResolutionCast, boolean)}.
     */
    public void castFromLibrary(GameData gameData, Player player, UUID ownerId, UUID cardId,
                                CastSource.ResolutionCast resolution, boolean inline) {
        cast(gameData, player, openRequest(cardId), new CastSource.Library(ownerId, cardId, resolution), !inline);
    }

    /**
     * Begins casting the card {@code cardId} in {@code ownerId}'s hand as {@code resolution} lets it be cast, with every
     * step for its caster to announce. The card stays in the hand until the cast is made; {@code inline} as for
     * {@link #castDuringResolution(GameData, Player, UUID, CastSource.ResolutionCast, boolean)}.
     */
    public void castFromHand(GameData gameData, Player player, UUID ownerId, UUID cardId,
                             CastSource.ResolutionCast resolution, boolean inline) {
        cast(gameData, player, openRequest(cardId), new CastSource.Hand(ownerId, cardId, resolution), !inline);
    }

    /**
     * Begins casting the card {@code cardId} in {@code ownerId}'s graveyard as {@code resolution} lets it be cast, with
     * every step for its caster to announce. The card stays in the graveyard until the cast is made; {@code inline} as
     * for {@link #castDuringResolution(GameData, Player, UUID, CastSource.ResolutionCast, boolean)}.
     */
    public void castFromGraveyard(GameData gameData, Player player, UUID ownerId, UUID cardId,
                                  CastSource.ResolutionCast resolution, boolean inline) {
        cast(gameData, player, openRequest(cardId), new CastSource.GraveyardResolution(ownerId, cardId, resolution),
                !inline);
    }

    private static CastRequest openRequest(UUID cardId) {
        return CastRequest.forCard(cardId).openSteps(EnumSet.allOf(CastStep.class)).build();
    }

    /** Makes the cast {@code request} announces so far; {@code resume} resumes the paused resolution once it ends. */
    private void cast(GameData gameData, Player player, CastRequest request, CastSource source, boolean resume) {
        UUID cardId = request.cardId();
        Card castCard = spellCastingService.resolutionCastCard(gameData, player.getId(), source);
        boolean cast;
        try {
            cast = spellCastingService.castDuringResolution(gameData, player, request, source);
        } catch (IllegalStateException ex) {
            castFailed(gameData, player, cardId, source.resolution(), resume);
            return;
        }
        if (cast) {
            castMade(gameData, player.getId(), cardId, castCard, source.resolution().followUp(), resume);
        }
    }

    /**
     * Makes again a cast made while something resolves that stopped before paying anything, to ask a step of its own
     * or another question (its graveyard targets, a death replacement, the kind of counter a cost removes), with the
     * answer {@code replay} now announces. A cast that stops again waits for the next answer.
     */
    public void completeResolutionCast(GameData gameData, GameData.SpellCastReplay replay) {
        CastSource.ResolutionCast resolution = replay.castSource().resolution();
        UUID playerId = replay.player().getId();
        Card castCard = spellCastingService.resolutionCastCard(gameData, playerId, replay.castSource());
        boolean cast;
        try {
            cast = spellCastingService.castResolutionReplay(gameData, replay);
        } catch (IllegalStateException ex) {
            castFailed(gameData, replay.player(), replay.castCardId(), resolution, true);
            return;
        }
        if (cast) {
            castMade(gameData, playerId, replay.castCardId(), castCard, resolution.followUp(), true);
        }
    }

    /**
     * Refuses the answer {@code key} to the step {@code context} asks unless {@code player} is the one it asks and the
     * key names one of the step's answers. Changes nothing, so a refused answer leaves the prompt standing.
     */
    public static void checkChoice(Player player, String key, ChoiceContext.CastStepChoice context) {
        if (!player.getId().equals(context.deciderId())) {
            throw new IllegalStateException("Not your choice");
        }
        if (ChoiceContext.CastStepChoice.isHiddenKey(key) || context.answers().get(key) == null) {
            throw new IllegalArgumentException("Invalid choice: " + key);
        }
    }

    /**
     * Takes the answer {@code key}, already {@linkplain #checkChoice checked}, to the step {@code context} asks, the
     * prompt already cleared: a face, a mode or every mode with the optional cost whose payment chooses them all,
     * whether the kicker or the buyback is paid, or a costs step's choice (whether an optional waterbend is paid, the
     * creature type a cost chooses). The cast made again ends itself.
     */
    public void answerChoice(GameData gameData, String key, ChoiceContext.CastStepChoice context) {
        GameData.SpellCastReplay cast = context.cast();
        Integer answer = context.answers().get(key);
        switch (context.step()) {
            case FACE -> {
                SpellFace face = SpellFace.values()[answer];
                if (CastAnnouncer.asksLandCardFace(context)) {
                    beginLandCardAs(gameData, cast, context.face(), face);
                } else if (resolutionOf(cast) == null) {
                    castAgain(gameData, cast.withRequest(CastAnnouncer.withPlayerFace(gameData,
                            cast.request(), context.face(), face)));
                } else {
                    cast(gameData, cast.player(), CastAnnouncer.withFace(cast.request(), face), cast.castSource(),
                            true);
                }
            }
            case MODES -> {
                if (answer == ChoiceContext.CastStepChoice.ALL_MODES) {
                    // Paying the optional cost whose payment chooses every mode (CR 601.2b, 700.2).
                    castAgain(gameData, cast.withRequest(castAnnouncer.withAllModes(gameData, cast, context.face())));
                    return;
                }
                boolean finished = answer == ChoiceContext.CastStepChoice.FINISH_MODES;
                List<Integer> chosen = new ArrayList<>(context.chosenModes());
                if (!finished) {
                    chosen.add(answer);
                }
                CastRequest request;
                try {
                    request = castAnnouncer.nextMode(gameData, cast, context.face(), chosen, finished);
                } catch (IllegalStateException ex) {
                    stepFailed(gameData, cast, ex);
                    return;
                }
                if (request != null) {
                    castAgain(gameData, (chosen.size() == 1 ? cast.withHalfChosen(chosen.getFirst()) : cast)
                            .withRequest(request));
                }
            }
            case COST_WAY -> castAgain(gameData, cast.withRequest(CastAnnouncer.withCostWay(cast.request(),
                    context.answers().get(ChoiceContext.CastStepChoice.COST_POSITION), answer)));
            case KICKER -> castAgain(gameData, cast.withRequest(cast.request().answering(CastStep.KICKER)
                    .toBuilder().kicked(answer == 1).build()));
            case BUYBACK -> castAgain(gameData, cast.withRequest(cast.request().answering(CastStep.BUYBACK)
                    .toBuilder().buyback(answer == 1).build()));
            case REPEATS -> repeatAnswered(gameData, context, answer);
            // The creature type its targets must have, chosen before them; the step stays open for the targets.
            case TARGETS -> castAgain(gameData, cast.withRequest(cast.request().toBuilder()
                    .chosenCreatureType(CardSubtype.values()[answer]).build()));
            case COSTS -> castAgain(gameData, cast.withRequest(CastAnnouncer.withCostChoice(cast.request(),
                    context.answers().get(ChoiceContext.CastStepChoice.COST_QUESTION),
                    context.answers().get(ChoiceContext.CastStepChoice.COST_POSITION), answer)));
            case REVEAL -> castAgain(gameData, cast.withRequest(CastAnnouncer.withReveal(cast.request(),
                    com.github.laxika.magicalvibes.model.CostKey.additional(
                            context.answers().get(ChoiceContext.CastStepChoice.COST_POSITION)), answer)));
            case ASSIST -> {
                if (context.asksAssistingPlayer()) {
                    castAgain(gameData, cast.withRequest(cast.request().answering(CastStep.ASSIST).toBuilder()
                            .assist(new CastAssist(context.deciderId(), answer)).build()));
                } else if (answer == ChoiceContext.CastStepChoice.NONE) {
                    castAgain(gameData, cast.withRequest(cast.request().answering(CastStep.ASSIST).toBuilder()
                            .assist(CastAssist.NOBODY).build()));
                } else {
                    castAnnouncer.askAssistMana(gameData, cast, context.face(),
                            gameData.orderedPlayerIds.get(answer),
                            context.answers().get(ChoiceContext.CastStepChoice.ASSIST_MAXIMUM));
                }
            }
            case PAYMENT -> {
                if (answer == 1) {
                    // Still short, it is asked again while mana abilities could add more mana.
                    payAndCast(gameData, cast);
                } else {
                    declined(gameData, cast);
                }
            }
            default -> throw new IllegalStateException("Not a step chosen from options: " + context.step());
        }
    }

    /**
     * Casts {@code cast} again once its caster chose to pay: its targets, chosen before the payment was asked, aren't
     * checked again, as a mana ability activated during the payment doesn't undo their choice (CR 601.2g).
     */
    private void payAndCast(GameData gameData, GameData.SpellCastReplay cast) {
        CastRequest request = cast.request();
        if (request.targetId() != null) {
            gameData.castTargetsChosenBeforePayment.add(request.targetId());
        }
        gameData.castTargetsChosenBeforePayment.addAll(request.targetIds());
        if (request.damageAssignments() != null) {
            gameData.castTargetsChosenBeforePayment.addAll(request.damageAssignments().keySet());
        }
        try {
            castAgain(gameData, cast);
        } finally {
            gameData.castTargetsChosenBeforePayment.clear();
        }
    }

    /**
     * Makes {@code cast} again, stopped before it paid anything to ask for the order of the replacements of the counters
     * its costs put (CR 616.1), with {@code counters} as they leave them.
     */
    public void answerCostCounters(GameData gameData, GameData.SpellCastReplay cast,
                                   List<ChoiceContext.PlannedCounters> counters) {
        castAgain(gameData, cast.withRequest(cast.request().toBuilder().costCounters(counters).build()));
    }

    /**
     * Takes the number announced for the cast {@code context} names: its X, the times an option of its repeatable
     * additional cost is paid, or how many Phyrexian mana symbols it pays with life.
     */
    public void answerX(GameData gameData, Player player, int x, ChoiceContext.CastStepChoice context) {
        GameData.SpellCastReplay cast = context.cast();
        if (!player.getId().equals(cast.player().getId())) {
            throw new IllegalStateException("Not your choice");
        }
        gameData.interaction.clearAwaitingInput();
        if (context.step() == CastStep.REPEATS) {
            repeatAnswered(gameData, context, x);
            return;
        }
        if (context.step() == CastStep.PHYREXIAN) {
            castAgain(gameData, cast.withRequest(cast.request().answering(CastStep.PHYREXIAN).toBuilder()
                    .phyrexianLifeCount(x).build()));
            return;
        }
        boolean modalX = context.answers().getOrDefault(ChoiceContext.CastStepChoice.MODAL_X, 0) == 1;
        castAgain(gameData, cast.withRequest(CastAnnouncer.withX(cast.request(), x, modalX)));
    }

    /**
     * Takes {@code count}, the times the option of a repeatable additional cost {@code context} asked is paid: the next
     * option is asked, or the cast is made again with every payment announced.
     */
    private void repeatAnswered(GameData gameData, ChoiceContext.CastStepChoice context, int count) {
        CastRequest request = castAnnouncer.nextRepeat(gameData, context, count);
        if (request != null) {
            castAgain(gameData, context.cast().withRequest(request));
        }
    }

    /**
     * Takes the cards {@code cardIds} chosen for the cost {@code costCards} names and makes its cast again with them:
     * the graveyard cards it exiles for delve (CR 702.66a), which closes the delve step, or the graveyard or hand cards
     * an additional cost takes (CR 601.2b, 601.2h), none chosen naming that cost as paid with none; the costs step then
     * asks the next cost, or closes. A card no longer where it was fails the cast.
     */
    public void answerCostCards(GameData gameData, List<UUID> cardIds,
                                com.github.laxika.magicalvibes.model.GraveyardTargetOperationState.CastCostCards
                                        costCards) {
        gameData.interaction.clearAwaitingInput();
        GameData.SpellCastReplay cast = costCards.cast();
        CastRequest request;
        try {
            request = costCards.step() == CastStep.DELVE
                    ? CastAnnouncer.withDelve(gameData, cast, costCards.key(), cardIds)
                    : CastAnnouncer.withCostCards(gameData, cast, costCards.key(), costCards.zone(), cardIds);
        } catch (IllegalStateException ex) {
            stepFailed(gameData, cast, ex);
            return;
        }
        castAgain(gameData, cast.withRequest(request));
    }

    /**
     * Takes the targets chosen for the cast {@code context} names: {@code single} the one target of a spell that
     * takes one. The targets of a division announced before them, leading the list when they were held as its first
     * group's, are named by the division alone ({@link CastRequest#damageAssignments}), as a hand cast names them.
     */
    public void answerTargets(GameData gameData, List<UUID> targetIds, boolean single,
                              PermanentChoiceContext.CastStepTargets context) {
        GameData.SpellCastReplay cast = context.cast();
        CastRequest.Builder request = cast.request().answering(CastStep.TARGETS).toBuilder();
        List<UUID> divided = cast.request().damageAssignments() == null ? List.of()
                : List.copyOf(cast.request().damageAssignments().keySet());
        if (single) {
            request.targetId(targetIds.getFirst()).targetIds(List.of());
        } else if (!divided.isEmpty() && targetIds.size() >= divided.size()
                && targetIds.subList(0, divided.size()).equals(divided)) {
            request.targetId(null).targetIds(targetIds.subList(divided.size(), targetIds.size()));
        } else {
            request.targetId(null).targetIds(targetIds);
        }
        castAgain(gameData, cast.withRequest(request.build()));
    }

    /**
     * Takes the division announced for the cast {@code context} names (CR 601.2c, 601.2d): the amount each target gets,
     * its targets the keys; empty when it divides nothing among no target.
     */
    public void answerDivision(GameData gameData, Map<UUID, Integer> assignments,
                               PermanentChoiceContext.CastStepTargets context) {
        GameData.SpellCastReplay cast = context.cast();
        castAgain(gameData, cast.withRequest(CastAnnouncer.withDivision(cast.request(), assignments)));
    }

    /**
     * Takes the objects {@code permanentIds} chosen for the additional cost {@code context} names (CR 601.2b,
     * 601.2h) and makes the cast again with them named for it: permanents, and cards of its caster's hand a behold
     * reveals (CR 701.4a); none chosen names the cost as paid with none, an optional cost declined or "any number"
     * chosen as zero. An object a cost only chooses (a creature or a card in exile) is named as the cast's chosen
     * object. The costs step then asks the next cost, or closes.
     */
    public void answerCosts(GameData gameData, List<UUID> permanentIds,
                            com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext.CastStepCosts context) {
        GameData.SpellCastReplay cast = context.cast();
        CastRequest request;
        if (context.chosenObject()) {
            request = cast.request().toBuilder().chosenAdditionalCostObjectId(permanentIds.getFirst()).build();
        } else if (permanentIds.isEmpty() && !cast.request().payment(context.key()).isEmpty()) {
            // No further counter for a cost that names them one at a time, which the step asks last.
            request = cast.request().answering(CastStep.COSTS);
        } else if (permanentIds.isEmpty()) {
            request = cast.request().toBuilder().announce(context.key()).build();
        } else if (context.forage() && gameData.playerGraveyards.getOrDefault(cast.player().getId(), List.of()).stream()
                .anyMatch(card -> card.getId().equals(permanentIds.getFirst()))) {
            // A forage that exiles three graveyard cards instead of sacrificing a Food (CR 701.61a).
            try {
                request = CastAnnouncer.withCostCards(gameData, cast, context.key(),
                        com.github.laxika.magicalvibes.model.Zone.GRAVEYARD, permanentIds);
            } catch (IllegalStateException ex) {
                stepFailed(gameData, cast, ex);
                return;
            }
        } else {
            request = CastAnnouncer.withCostObjects(gameData, cast.player().getId(), cast.request(), context.key(),
                    permanentIds);
        }
        castAgain(gameData, cast.withRequest(request));
    }

    /**
     * Takes the creatures {@code creatureIds} chosen to tap for the convoke of the cast {@code context} names
     * (CR 702.51a) and makes the cast again with them named, the convoke step closed; none chosen taps none.
     */
    public void answerConvoke(GameData gameData, List<UUID> creatureIds,
                              com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext.CastStepConvoke context) {
        GameData.SpellCastReplay cast = context.cast();
        castAgain(gameData, cast.withRequest(cast.request().toBuilder().convokeCreatureIds(creatureIds).build()
                .answering(CastStep.CONVOKE)));
    }

    /**
     * Checks the creatures {@code creatureIds} {@code playerId} chose for the convoke {@code context} asks: at least its
     * minimum, each an untapped creature of theirs that may be tapped, together with their mana and mana abilities
     * paying the cast's total cost (CR 702.51a, 601.2h).
     *
     * @throws IllegalStateException when they can't
     */
    public void validateConvoke(GameData gameData, UUID playerId,
                                com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext.CastStepConvoke context,
                                List<UUID> creatureIds) {
        if (!castCostQuestions.convokePays(gameData, playerId, context, creatureIds)) {
            throw new IllegalStateException("The chosen creatures and your mana can't pay the spell's total cost");
        }
    }

    private void castAgain(GameData gameData, GameData.SpellCastReplay replay) {
        spellCastingService.completeCastAfterCostSacrificeAnswers(gameData, replay);
    }

    /**
     * Gives up the cast whose question {@code player} is being asked ({@link StoppedCastQuestion}): a cast its player
     * began is reversed (CR 734.1): nothing was paid, the stop already put its card back where it was, and the player
     * keeps priority (CR 734.2). A cast an effect lets its caster make while it resolves is declined, its "if you
     * don't" following and the paused resolution going on; one the effect makes its caster make if able
     * ({@link CastSource.ResolutionCast#mustCast}) can't be given up, nor can a question asked through the graveyard
     * target or death replacement machinery, which holds state of its own.
     *
     * @throws IllegalStateException when {@code player} isn't being asked a question of a cast, or it can't be given up
     */
    public void cancel(GameData gameData, Player player) {
        StoppedCastQuestion question = StoppedCastQuestion.of(gameData);
        PendingInteraction asked = gameData.interaction.activeInteraction();
        if (question == null || asked == null || !player.getId().equals(asked.decidingPlayerId())) {
            throw new IllegalStateException("You aren't casting a spell");
        }
        if (!question.cancellable()) {
            throw new IllegalStateException("This cast can't be cancelled now");
        }
        GameData.SpellCastReplay cast = question.cast();
        gameData.interaction.clearAwaitingInput();
        gameData.graveyardTargetOperation.castCostCards = null;
        gameData.resolutionCastAlternativeCostIds.remove(cast.castCardId());
        declined(gameData, cast);
    }

    /**
     * {@code cast}'s caster chose not to make it: a cast an effect lets them make while it resolves isn't made, and the
     * effect's "if you don't" follows; a cast they began ends there, as nothing was paid and its card is back where it
     * was (CR 734.1).
     */
    private void declined(GameData gameData, GameData.SpellCastReplay cast) {
        CastSource.ResolutionCast resolution = resolutionOf(cast);
        if (resolution != null) {
            castFailed(gameData, cast.player(), cast.castCardId(), resolution, true);
            return;
        }
        log.info("Game {} - {} cancelled a cast", gameData.id, cast.player().getUsername());
    }

    /**
     * A step of {@code cast} that left it no legal way on ({@code ex}): a cast an effect makes while it resolves is
     * reversed and the effect's "if you don't" follows; one its player began is reversed with its card already back
     * where it was, the error reaching that player, who keeps priority (CR 734.1, 734.2).
     */
    private void stepFailed(GameData gameData, GameData.SpellCastReplay cast, IllegalStateException ex) {
        CastSource.ResolutionCast resolution = resolutionOf(cast);
        if (resolution == null) {
            throw ex;
        }
        castFailed(gameData, cast.player(), cast.castCardId(), resolution, true);
    }

    /** How the effect casting {@code cast} lets it be cast, or {@code null} for a cast its player began. */
    private static CastSource.ResolutionCast resolutionOf(GameData.SpellCastReplay cast) {
        return cast.castSource() == null ? null : cast.castSource().resolution();
    }

    /**
     * "If you do": the effect's riders on the cast of {@code cardId} that was made, then the resolution goes on
     * ({@code resume}: through the input epilogue).
     */
    private void castMade(GameData gameData, UUID playerId, UUID cardId, Card castCard,
                          GameData.ResolutionCastFollowUp followUp, boolean resume) {
        if (castCard != null) {
            resolveAfterSuccessfulCast(gameData, castCard, playerId,
                    followUp.sourcePermanentId(), followUp.afterSuccessfulCastEffect());
            lifeSupport.loseLifeAsStepOfParkedResolution(gameData, Map.of(playerId, followUp.lifeLossAfterCast()),
                    castCard.getName());
            grantHaste(gameData, castCard, followUp);
            copyCastSpell(gameData, playerId, castCard, followUp);
        }
        putAwayHeldCards(gameData, cardId, followUp);
        goOn(gameData, cardId, true, followUp, resume);
    }

    /**
     * The ability's "if you do" effect {@code afterCastEffect} once its cast was made: part of the ability that let the
     * spell be cast (CR 608.2c), so it happens as that ability resolves, before anyone can respond to the spell. It
     * reads what that ability's entry recorded; a cast answered after that ability parked for the choice resolves
     * inside the parked resolution, so the ability still leaves the stack once it finishes (CR 608.2n).
     */
    private void resolveAfterSuccessfulCast(GameData gameData, Card fallbackSourceCard, UUID controllerId,
                                            UUID sourcePermanentId, CardEffect afterCastEffect) {
        if (afterCastEffect == null || sourcePermanentId == null) {
            return;
        }
        Permanent sourcePermanent = gameQueryService.findPermanentById(gameData, sourcePermanentId);
        Card scheme = sourcePermanent == null ? gameData.findFaceUpSchemeBySourceId(sourcePermanentId) : null;
        Card sourceCard = sourcePermanent != null ? sourcePermanent.getCard()
                : scheme != null ? scheme : fallbackSourceCard;
        StackEntry resolving = ReflexiveAbilitySupport.recordFor(gameData,
                ReflexiveAbilitySupport.resolvingEntryOf(gameData, sourceCard, sourcePermanentId),
                sourceCard, controllerId, List.of(afterCastEffect), sourceCard.getName() + "'s ability",
                sourcePermanentId);
        resolving.setNonTargeting(true);
        effectResolutionService.resolveNestedInCurrentResolution(gameData, resolving);
    }

    /**
     * The paused resolution goes on after the cast of {@code cardId}, made or not ({@code made}): a search the cast was
     * made during is picked up where it was left (Panglacial Wurm's rulings), else the resolution resumes when
     * {@code resume} (an inline cast that asked nothing leaves it to the effect still resolving).
     */
    private void goOn(GameData gameData, UUID cardId, boolean made,
                      GameData.ResolutionCastFollowUp followUp, boolean resume) {
        if (followUp.searchGoesOn() != null) {
            libraryChoiceHandlerService.continueSearchAfterCast(gameData, followUp.searchGoesOn(), cardId,
                    made);
            return;
        }
        if (resume) {
            inputCompletionService.finish(gameData);
        }
    }

    /**
     * Copies the spell just cast from {@code castCard} as many times as {@code followUp} says ("copy each of those
     * spells twice"), the copies held back until no other cast of the kind is offered (CR 707.10).
     */
    private void copyCastSpell(GameData gameData, UUID playerId, Card castCard,
                               GameData.ResolutionCastFollowUp followUp) {
        if (followUp.copies() <= 0) {
            return;
        }
        StackEntry spell = castSpell(gameData, castCard.getId());
        if (spell != null) {
            copySupport.copyGraveyardCastSpell(gameData, spell, spell.getCard(), playerId, followUp.copies());
        }
    }

    /** The spell on the stack cast last from the card {@code castCardId}; {@code null} for none. */
    static StackEntry castSpell(GameData gameData, UUID castCardId) {
        return gameData.stack.stream()
                .filter(entry -> !entry.getEntryType().isAbility() && entry.getCard() != null
                        && (castCardId.equals(entry.getCard().getId()) || entry.getPhysicalCard() != null
                        && castCardId.equals(entry.getPhysicalCard().getId())))
                .reduce((earlier, later) -> later).orElse(null);
    }

    /**
     * Gives the creature spell just cast from {@code castCard} the haste {@code followUp} grants it, for its duration,
     * for the permanent it becomes; a noncreature spell gets none.
     */
    private void grantHaste(GameData gameData, Card castCard, GameData.ResolutionCastFollowUp followUp) {
        GameData.ResolutionCastFollowUp.Haste haste = followUp.haste();
        if (haste == GameData.ResolutionCastFollowUp.Haste.NONE) {
            return;
        }
        StackEntry spell = castSpell(gameData, castCard.getId());
        if (spell == null || !gameQueryService.cardHasType(spell.getCard(), CardType.CREATURE, gameData,
                spell.getControllerId())) {
            return;
        }
        if (haste == GameData.ResolutionCastFollowUp.Haste.UNTIL_CONTROL_IS_LOST) {
            spell.setSuspendHasteOnEntry(true);
        } else {
            spell.grantKeywordsOnEntry(Set.of(Keyword.HASTE), Duration.UNTIL_END_OF_TURN);
        }
    }

    /**
     * Puts the revealed cards {@code followUp} holds, but {@code castCardId}, the one cast ({@code null} when none
     * was), where it says: the bottom of its zone owner's library in an order they choose, held with the cards of a
     * ripple offer still to answer (CR 702.60a), or that player's graveyard.
     */
    private void putAwayHeldCards(GameData gameData, UUID castCardId, GameData.ResolutionCastFollowUp followUp) {
        List<Card> rest = followUp.heldCards().stream()
                .filter(card -> castCardId == null || !card.getId().equals(castCardId)).toList();
        if (rest.isEmpty()) {
            return;
        }
        UUID ownerId = followUp.notCastZoneOwnerId();
        if (followUp.notCastDestination() == IfNotCast.GRAVEYARD) {
            gameData.rulesEvents.together(() -> {
                for (Card card : rest) {
                    graveyardService.addCardToGraveyard(gameData, ownerId, card, Zone.LIBRARY);
                    gameLogService.append(gameData, GameLog.cardThen(card, " is put into the graveyard."));
                }
            });
            return;
        }
        rippleFreeCastSupport.bottomOrHold(gameData, ownerId, rest);
    }

    /**
     * Puts the card {@code cardId} that wasn't cast where {@code followUp} says such a card goes: the top or bottom of
     * its zone owner's library, shuffled into it, into their hand or graveyard, or exiled; nothing when it stays where
     * it is.
     */
    private void moveNotCastCard(GameData gameData, UUID cardId, GameData.ResolutionCastFollowUp followUp) {
        IfNotCast destination = followUp.notCastDestination();
        if (destination == null) {
            return;
        }
        // A card exiled face down is never named in the log (CR 406.3).
        boolean hidden = gameData.isExiledFaceDown(cardId);
        if (destination == IfNotCast.HAND) {
            Card inHand = gameData.playerHands.getOrDefault(followUp.notCastZoneOwnerId(), List.of()).stream()
                    .filter(card -> card.getId().equals(cardId)).findFirst().orElse(null);
            if (inHand != null) {
                // A card cast from its hand that isn't cast stays there.
                gameLogService.append(gameData, GameLog.cardThen(inHand, " isn't cast. It stays in "
                        + gameData.playerIdToName.get(followUp.notCastZoneOwnerId()) + "'s hand."));
                return;
            }
        }
        if (destination == IfNotCast.STAYS_IN_GRAVEYARD) {
            gameData.playerGraveyards.getOrDefault(followUp.notCastZoneOwnerId(), List.of()).stream()
                    .filter(card -> card.getId().equals(cardId)).findFirst()
                    .ifPresent(inGraveyard -> gameLogService.append(gameData, GameLog.cardThen(inGraveyard,
                            " isn't cast. It stays in " + gameData.playerIdToName.get(followUp.notCastZoneOwnerId())
                                    + "'s graveyard.")));
            return;
        }
        if (destination == IfNotCast.STAYS_OUTSIDE_GAME) {
            com.github.laxika.magicalvibes.service.OutsideGameCards.view(gameData, followUp.notCastZoneOwnerId())
                    .stream().filter(card -> card.getId().equals(cardId)).findFirst()
                    .ifPresent(outside -> gameLogService.append(gameData, GameLog.cardThen(outside,
                            " isn't cast. It stays outside the game.")));
            return;
        }
        if (destination == IfNotCast.STAYS_IN_COMMAND_ZONE) {
            gameData.playerCommandZones.getOrDefault(followUp.notCastZoneOwnerId(), List.of()).stream()
                    .filter(card -> card.getId().equals(cardId)).findFirst()
                    .ifPresent(inCommandZone -> gameLogService.append(gameData, GameLog.cardThen(inCommandZone,
                            " isn't cast. It stays in the command zone.")));
            return;
        }
        if (destination == IfNotCast.STAYS_IN_LIBRARY) {
            gameData.playerDecks.getOrDefault(followUp.notCastZoneOwnerId(), List.of()).stream()
                    .filter(card -> card.getId().equals(cardId)).findFirst()
                    .ifPresent(inLibrary -> gameLogService.append(gameData, GameLog.cardThen(inLibrary,
                            " isn't cast. It stays in its owner's library.")));
            return;
        }
        if (destination == IfNotCast.STAYS_EXILED) {
            ExiledCardEntry exiled = gameData.findExiledCard(cardId);
            if (exiled != null) {
                gameLogService.append(gameData, GameLog.cardThenUnlessHidden(hidden, exiled.card(),
                        " isn't cast. It stays in exile."));
            }
            return;
        }
        Card card = takeOutOfLibraryOrExile(gameData, cardId);
        if (card == null) {
            return;
        }
        UUID ownerId = followUp.notCastZoneOwnerId();
        List<Card> library = gameData.playerDecks.computeIfAbsent(ownerId, ignored -> new ArrayList<>());
        String where = switch (destination) {
            case LIBRARY_BOTTOM -> {
                library.add(card);
                yield " It is put on the bottom of its owner's library.";
            }
            case LIBRARY_TOP -> {
                library.addFirst(card);
                yield " It stays on top of its owner's library.";
            }
            case LIBRARY_SHUFFLED_IN -> {
                library.add(java.util.concurrent.ThreadLocalRandom.current().nextInt(library.size() + 1), card);
                yield " It stays in its owner's library.";
            }
            case HAND -> {
                gameData.addCardToHand(ownerId, card);
                yield " It is put into " + gameData.playerIdToName.get(ownerId) + "'s hand.";
            }
            case GRAVEYARD -> {
                // CR 702.35a: a card not cast for its madness cost is put into its owner's graveyard.
                graveyardService.putMadnessCardIntoGraveyard(gameData, ownerId, card);
                yield " It is put into its owner's graveyard.";
            }
            case EXILED -> {
                exileService.exileCard(gameData, ownerId, card);
                yield " It is exiled.";
            }
            case STAYS_IN_LIBRARY, STAYS_EXILED, STAYS_IN_GRAVEYARD, STAYS_OUTSIDE_GAME, STAYS_IN_COMMAND_ZONE ->
                    throw new IllegalStateException("A card that stays isn't moved");
        };
        gameLogService.append(gameData, GameLog.cardThenUnlessHidden(hidden, card, " isn't cast." + where));
    }

    private static Card takeOutOfLibraryOrExile(GameData gameData, UUID cardId) {
        for (List<Card> library : gameData.playerDecks.values()) {
            for (int i = 0; i < library.size(); i++) {
                if (library.get(i).getId().equals(cardId)) {
                    return library.remove(i);
                }
            }
        }
        ExiledCardEntry entry = gameData.findExiledCard(cardId);
        if (entry != null) {
            gameData.removeFromExile(cardId);
            return entry.card();
        }
        return null;
    }

    /**
     * A cast that couldn't be made, reversed with nothing paid (CR 734.1): the effect's "if you don't" follows, or
     * else the card is put back as it was ({@link #undoUncastCard}). The card Word of Command chose ends its play
     * uncast, so Word of Command finishes resolving once the resolution goes on.
     */
    private void castFailed(GameData gameData, Player player, UUID cardId, CastSource.ResolutionCast resolution,
                            boolean resume) {
        log.info("Game {} - {} could not cast a card during a resolution", gameData.id, player.getUsername());
        if (cardId.equals(gameData.wordOfCommandCardId)) {
            gameData.wordOfCommandCastingCard = false;
        }
        // The offer it was accepted from is no longer proposed: its round stays as it was.
        CastOfferRounds.forget(gameData, cardId);
        CardEffect ifNotCast = resolution.followUp().ifNotCastEffect();
        if (ifNotCast != null) {
            insertIfNotCast(gameData, ifNotCast);
            if (resume) {
                inputCompletionService.finish(gameData);
            }
            return;
        }
        // A copy offered again stays until its effect's last round.
        undoUncastCard(gameData, cardId, resolution.copy()
                && resolution.followUp().notCastDestination() != IfNotCast.STAYS_EXILED);
        if (resolution.followUp().heldCards().isEmpty()) {
            moveNotCastCard(gameData, cardId, resolution.followUp());
        } else {
            resolution.followUp().heldCards().stream().filter(card -> card.getId().equals(cardId)).findFirst()
                    .ifPresent(card -> gameLogService.append(gameData, GameLog.cardThen(card, " isn't cast.")));
            putAwayHeldCards(gameData, null, resolution.followUp());
        }
        goOn(gameData, cardId, false, resolution.followUp(), resume);
    }

    /** "If you don't": {@code ifNotCast} is put next in the paused resolution, which then goes on. */
    public void notCast(GameData gameData, CardEffect ifNotCast) {
        insertIfNotCast(gameData, ifNotCast);
        inputCompletionService.finish(gameData);
    }

    private static void insertIfNotCast(GameData gameData, CardEffect ifNotCast) {
        StackEntry pendingEntry = gameData.pendingEffectResolutionEntry;
        if (pendingEntry != null && ifNotCast != null) {
            pendingEntry.insertEffectsToResolve(gameData.pendingEffectResolutionIndex, List.of(ifNotCast));
        }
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

}
