package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.CardNames;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.MovedCard;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaPaidFor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.ManaSpendContext;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext.RecordChosenPermanents.Offer;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.PayLifeCost;
import com.github.laxika.magicalvibes.model.effect.PayManaCost;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.cast.ManaSpendRules;
import com.github.laxika.magicalvibes.service.cast.PotentialManaService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.effect.cost.ResolutionCostPaymentService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.target.ValidTargetService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.Predicate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;

/**
 * Resolves {@link ChoosePermanentsEffect}: asks for a single permanent or for several, pauses at its end on the choice
 * and records {@link StepKind#CHOOSE} as it is answered. The log names no face-down permanent's card (CR 708.2).
 * The choosing player is the effect's {@link ChoosePermanentsEffect#choosingPlayer()}, the controller unless the text
 * names another ("target opponent chooses a creature they control"); with none left to choose, nothing is chosen.
 * Each of several players choosing ({@link ChoosePermanentsEffect#eachChoice()}) is asked in turn, in the order it
 * names, each knowing the earlier choices (CR 101.4b), and all they chose is recorded together; one choosing one of
 * each of several qualities ({@link ChoosePermanentsEffect.EachChoice#each()}) is asked for each quality in turn
 * before the next player; the controller choosing one of each quality for each player
 * ({@link ChoosePermanentsEffect#oneOfEachForEach}) is asked for each player's qualities in turn the same way. One for
 * each host ({@link ChoosePermanentsEffect#upToOneForEachHost}) is asked for each host in turn, among the candidates
 * that could be attached to it and weren't chosen for an earlier host, each choice recorded with its host; the
 * controller's choice of up to one for each player ({@link ChoosePermanentsEffect#upToOneOfThemForEach}) is asked for
 * each player in turn the same way, each choice recorded with its player.
 *
 * <p>A choice paid for ({@link ChoosePermanentsEffect.PaidFor}) offers each chooser as many as they could pay for, read
 * as they are asked, and after the last answer has each chooser pay for all they chose at once
 * ({@link #payAndRecord}): the CHOOSE step is what was paid for.
 */
@Component
@RequiredArgsConstructor
public class ChoosePermanentsEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final SubjectResolutionService subjectResolutionService;
    private final AmountEvaluationService amountEvaluationService;
    private final PlayerInputService playerInputService;
    private final GameLogService gameLogService;
    private final EquipSupport equipSupport;
    private final ValidTargetService validTargetService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final ResolutionCostPaymentService costPayment;
    private final PotentialManaService potentialManaService;
    @Autowired
    @Lazy
    private ManaSpendRules manaSpendRules;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ChoosePermanentsEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var choose = (ChoosePermanentsEffect) effect;
        boolean untilSourceLeaves = choose.purpose() == ChoosePermanentsEffect.Purpose.EXILE_UNTIL_SOURCE_LEAVES;
        if (untilSourceLeaves && sourceHasLeft(gameData, entry)) {
            recordStep(entry, choose, StepOutcome.NONE);
            return;
        }
        // "For each [object] … unless they pay" asks about every one; it chooses none of them among permanents. A
        // tie-break leaves out the ones that can't be chosen or destroyed only for a player who has several.
        boolean eachAskedAbout = choose.paidFor() != null && choose.paidFor().eachAskedAbout();
        boolean tieBreak = choose.eachChoice() != null && choose.eachChoice().tieBreak();
        List<Permanent> candidates = attachFits(gameData, entry, choose,
                subjectResolutionService.permanents(gameData, entry, effect, choose.candidates()).stream()
                        .filter(permanent -> eachAskedAbout || tieBreak
                                || !gameQueryService.cantBeChosen(gameData, permanent))
                        .filter(permanent -> choose.purpose() != ChoosePermanentsEffect.Purpose.EXILE && !untilSourceLeaves
                                || !gameQueryService.cantBeExiledByResolvingEffect(gameData, permanent))
                        .filter(permanent -> tieBreak || canBeDestroyedIfToBe(gameData, choose, permanent))
                        .toList());
        // The chooser and sacrificer may be the players an earlier CHOOSE step chose ("of an opponent's choice"): this
        // step's own outcome replaces that one only once it is made (record), or here when nothing is chosen.
        UUID chooserId = chooserId(gameData, entry, choose);
        if (chooserId == null) {
            recordStep(entry, choose, StepOutcome.NONE);
            return;
        }
        if (choose.sacrificing() && choose.chosenByEach()) {
            // Each chooses one of their own to sacrifice: one they couldn't sacrifice is no option (CR 608.2d).
            candidates = candidates.stream()
                    .filter(permanent -> canBeSacrificed(gameData, entry, permanent))
                    .toList();
        } else if (choose.sacrificing()) {
            // One to sacrifice: a permanent its sacrificer (the chooser unless named) couldn't sacrifice is no option
            // (CR 608.2d, 701.21a). When they could sacrifice none of theirs, a required choice is still made among
            // them, as the rest of the instruction reads it ("return the other", Barrin's Spite); the sacrifice then
            // does nothing.
            UUID sacrificerId = sacrificerId(gameData, entry, choose, chooserId);
            List<Permanent> theirs = candidates.stream()
                    .filter(permanent -> sacrificerId != null && sacrificerId.equals(
                            gameQueryService.findPermanentController(gameData, permanent.getId())))
                    .toList();
            List<Permanent> sacrificeable = theirs.stream()
                    .filter(permanent -> canBeSacrificed(gameData, entry, permanent))
                    .toList();
            candidates = sacrificeable.isEmpty() && !choose.minimum().equals(new Fixed(0)) ? theirs : sacrificeable;
        }
        AmountContext context = amountContext(gameData, entry);
        // A choice that takes in each chooser's hand may choose its cards too.
        int pool = candidates.size() + (choose.handToo()
                ? gameData.playerHands.values().stream().mapToInt(List::size).sum() : 0);
        boolean countedForEach = choose.eachChoice() != null && choose.eachChoice().countedForEach();
        int maximum = choose.maximum() == null || countedForEach ? pool : Math.min(pool,
                amountEvaluationService.evaluate(gameData, choose.maximum(), context));
        if (choose.paidFor() != null && choose.oneForEach() == null) {
            maximum = Math.min(maximum, timesPayable(gameData, entry, choose, chooserId, maximum));
        }
        if (maximum <= 0) {
            recordStep(entry, choose, StepOutcome.NONE);
            gameLogService.append(gameData, GameLog.cardThen(entry.getCard(), ": there is nothing to choose."));
            return;
        }
        if (choose.random()) {
            record(gameData, entry, choose, List.copyOf(gameData.random.pickSome(candidates, maximum)));
            return;
        }
        if (choose.oneForEachHost()) {
            askForEach(gameData, entry, choose, List.of(), hostOffers(gameData, entry, choose, chooserId, candidates),
                    Map.of());
            return;
        }
        if (choose.oneForEachValue()) {
            askForEach(gameData, entry, choose, List.of(), valueOffers(gameData, entry, choose, chooserId, candidates),
                    Map.of());
            return;
        }
        if (choose.oneForEach() != null) {
            GameText sourceName = GameText.of(FaceDownVisibility.ref(gameData, entry));
            ChoosePermanentsEffect.Among among = choose.eachChoice() != null ? choose.eachChoice().among()
                    : ChoosePermanentsEffect.Among.OWN;
            String verb = choose.minimum().equals(new Fixed(0)) && new Fixed(1).equals(choose.maximum())
                    ? " — you may choose " : " — choose ";
            List<Offer> choices = new ArrayList<>();
            for (UUID playerId : chooserOrder(gameData, entry, choose,
                    subjectResolutionService.players(gameData, entry, effect, choose.oneForEach()))) {
                List<UUID> theirCandidates = candidates.stream()
                        .map(Permanent::getId)
                        .filter(id -> among.offers(playerId, gameQueryService.findPermanentController(gameData, id)))
                        .toList();
                List<UUID> offered = tieBreak && theirCandidates.size() > 1
                        ? gameQueryService.choosablePermanentIds(gameData, theirCandidates).stream()
                        .filter(id -> canBeDestroyedIfToBe(gameData, choose,
                                gameQueryService.findPermanentById(gameData, id)))
                        .toList() : theirCandidates;
                if (!choose.qualities().isEmpty()) {
                    // Each player chooses their own one of each quality, or the controller chooses for that player.
                    UUID qualityChooserId = choose.chosenByEach() ? playerId : entry.getControllerId();
                    String whose = among == ChoosePermanentsEffect.Among.ALL ? ""
                            : choose.chosenByEach() ? " you control"
                            : " " + gameData.playerIdToName.get(playerId) + " controls";
                    List<Offer> theirs = new ArrayList<>();
                    for (ChoosePermanentsEffect.Each quality : choose.qualities()) {
                        List<UUID> having = candidates.stream()
                                .filter(permanent -> offered.contains(permanent.getId())
                                        && predicateEvaluationService.matchesPermanentPredicate(
                                        gameData, permanent, quality.filter()))
                                .map(Permanent::getId)
                                .toList();
                        theirs.add(new Offer(qualityChooserId, having, GameText.builder().append(sourceName)
                                .text(verb + quality.label() + whose + " (" + choose.label() + ").").build()));
                    }
                    if (choose.eachChoice().inFull() && matching(
                            theirs.stream().map(Offer::permanentIds).toList(), Set.of()).size() < theirs.size()) {
                        // A different one for every quality or none at all (CR 118.3).
                        continue;
                    }
                    theirs.stream().filter(offer -> !offer.permanentIds().isEmpty()).forEach(choices::add);
                } else if (choose.handToo()) {
                    // Their permanents and the cards in their hand; the label names both.
                    List<UUID> withHand = new ArrayList<>(offered);
                    gameData.playerHands.getOrDefault(playerId, List.of()).forEach(card -> withHand.add(card.getId()));
                    if (!withHand.isEmpty()) {
                        choices.add(new Offer(playerId, withHand, GameText.builder().append(sourceName)
                                .text(verb + choose.label() + ".").build()));
                    }
                } else if (!offered.isEmpty()) {
                    choices.add(choose.chosenByEach()
                            ? new Offer(playerId, offered, GameText.builder().append(sourceName)
                            .text(verb + choose.label()
                                    + (among == ChoosePermanentsEffect.Among.OWN ? " you control" : "")
                                    + (choose.sacrificing() ? " to sacrifice" : "")
                                    + paidForText(gameData, entry, choose) + ".").build())
                            : among == ChoosePermanentsEffect.Among.OWN
                            ? new Offer(entry.getControllerId(), offered, GameText.builder().append(sourceName)
                            .text(" — choose " + choose.label() + " " + gameData.playerIdToName.get(playerId)
                                    + " controls.").build())
                            // The controller's choice among all of them, made for that player.
                            : new Offer(entry.getControllerId(), offered, GameText.builder().append(sourceName)
                            .text(verb + choose.label() + " for " + gameData.playerIdToName.get(playerId) + ".")
                            .build(), playerId));
                }
            }
            askForEach(gameData, entry, choose, List.of(), choices, askedAbout(choose, choices));
            return;
        }
        if (choose.forEachVote() != null) {
            askForEach(gameData, entry, choose, List.of(), voteOffers(gameData, entry, choose, candidates), Map.of());
            return;
        }
        int minimum = Math.min(maximum,
                Math.max(0, amountEvaluationService.evaluate(gameData, choose.minimum(), context)));
        if (minimum == candidates.size()) {
            record(gameData, entry, choose, candidates);
            return;
        }
        List<UUID> ids = candidates.stream().map(Permanent::getId).toList();
        GameText prompt = GameText.builder().ref(FaceDownVisibility.ref(gameData, entry))
                .text(" — choose " + choose.label() + paidForText(gameData, entry, choose) + ".").build();
        if (minimum == 1 && maximum == 1 && choose.totalPowerAtMost() == null && choose.paidFor() == null) {
            var single = new PermanentChoiceContext.RecordChosenPermanents(choose);
            playerInputService.beginPermanentChoice(gameData, chooserId, ids, single, prompt);
        } else {
            playerInputService.beginMultiPermanentChoice(gameData, chooserId, ids, maximum,
                    new MultiPermanentChoiceContext.ChoosePermanents(choose, minimum), prompt);
        }
    }

    /**
     * {@link ChoosePermanentsEffect.ForEachVote}: one offer per vote for its option in the resolution's last vote, in
     * the order the votes were cast, of the candidates that vote's voter controls or owns; a voter with none gets none.
     */
    private List<Offer> voteOffers(GameData gameData, StackEntry entry, ChoosePermanentsEffect choose,
                                   List<Permanent> candidates) {
        ChoosePermanentsEffect.ForEachVote perVote = choose.forEachVote();
        GameText sourceName = GameText.of(FaceDownVisibility.ref(gameData, entry));
        List<Offer> offers = new ArrayList<>();
        for (StepOutcome.Vote vote : entry.getResolutionResults().outcome(StepKind.VOTE).votes()) {
            UUID voterId = vote.voterId();
            if (vote.candidateId() != null || !perVote.option().equals(vote.choice())
                    || !gameData.playerIds.contains(voterId)) {
                continue;
            }
            List<UUID> theirs = candidates.stream()
                    .map(Permanent::getId)
                    .filter(id -> voterId.equals(perVote.relation() == ChoosePermanentsEffect.VoterRelation.OWNS
                            ? gameData.defaultControllerOf(id) : gameQueryService.findPermanentController(gameData, id)))
                    .toList();
            if (theirs.isEmpty()) {
                continue;
            }
            String whose = perVote.relation() == ChoosePermanentsEffect.VoterRelation.OWNS
                    ? " owned by " + (perVote.byVoter() ? "you" : gameData.playerIdToName.get(voterId))
                    : " " + (perVote.byVoter() ? "you control" : gameData.playerIdToName.get(voterId) + " controls");
            offers.add(new Offer(perVote.byVoter() ? voterId : entry.getControllerId(), theirs,
                    GameText.builder().append(sourceName).text(" — choose " + choose.label() + whose + " ("
                            + perVote.option().toLowerCase() + " vote).").build()));
        }
        return offers;
    }

    /**
     * {@link ChoosePermanentsEffect#upToOneForEachHost}: one offer for each permanent the hosts name, in their order, of
     * the candidates that could be attached to it (CR 701.3a) and aren't attached to it already, made for that host; a
     * host none could be attached to gets none.
     */
    private List<Offer> hostOffers(GameData gameData, StackEntry entry, ChoosePermanentsEffect choose, UUID chooserId,
                                   List<Permanent> candidates) {
        GameText sourceName = GameText.of(FaceDownVisibility.ref(gameData, entry));
        List<Offer> offers = new ArrayList<>();
        for (Permanent host : subjectResolutionService.permanents(gameData, entry, choose, choose.attachableTo())) {
            List<UUID> fitting = candidates.stream()
                    .filter(candidate -> !host.getId().equals(candidate.getAttachedTo())
                            && equipSupport.canAttach(gameData, candidate, host))
                    .map(Permanent::getId)
                    .toList();
            if (!fitting.isEmpty()) {
                offers.add(new Offer(chooserId, fitting, GameText.builder().append(sourceName)
                        .text(" — you may choose " + choose.label() + " for ")
                        .ref(FaceDownVisibility.ref(gameData, host)).text(".").build(), host.getId()));
            }
        }
        return offers;
    }

    /**
     * {@link ChoosePermanentsEffect#oneForEachDifferent}: one offer for each value of the quality among the candidates,
     * from the least, of the candidates with that value.
     */
    private List<Offer> valueOffers(GameData gameData, StackEntry entry, ChoosePermanentsEffect choose, UUID chooserId,
                                    List<Permanent> candidates) {
        Map<Integer, List<UUID>> byValue = new TreeMap<>();
        candidates.forEach(permanent -> byValue.computeIfAbsent(value(gameData, choose.different(), permanent),
                ignored -> new ArrayList<>()).add(permanent.getId()));
        GameText sourceName = GameText.of(FaceDownVisibility.ref(gameData, entry));
        String quality = switch (choose.different()) {
            case POWER -> "power";
            case MANA_VALUE -> "mana value";
            case NAME -> throw new IllegalStateException("Nothing is chosen for each name");
        };
        List<Offer> offers = new ArrayList<>();
        byValue.forEach((value, ids) -> offers.add(new Offer(chooserId, ids, GameText.builder().append(sourceName)
                .text(" — choose " + choose.label() + " with " + quality + " " + value + ".").build())));
        return offers;
    }

    private int value(GameData gameData, ChoosePermanentsEffect.Different quality, Permanent permanent) {
        return switch (quality) {
            case POWER -> gameQueryService.getEffectivePower(gameData, permanent);
            case MANA_VALUE -> gameQueryService.getPermanentManaValue(gameData, permanent);
            case NAME -> throw new IllegalArgumentException("Names are compared, not measured");
        };
    }

    /**
     * Whether the resolving effect can make {@code permanent}'s controller sacrifice it when they choose to: not one that
     * can't be sacrificed or chosen, nor one of a player whom the effect can't cause to sacrifice permanents (CR 608.2d).
     */
    private boolean canBeSacrificed(GameData gameData, StackEntry entry, Permanent permanent) {
        return !gameQueryService.cantBeChosenToSacrifice(gameData, permanent)
                && gameQueryService.canEffectCauseSacrifice(gameData,
                gameQueryService.findPermanentController(gameData, permanent.getId()), entry.getControllerId());
    }

    /** Whether {@code permanent} is no indestructible one of a choice to destroy (CR 702.12b). */
    private boolean canBeDestroyedIfToBe(GameData gameData, ChoosePermanentsEffect choose, Permanent permanent) {
        return choose.purpose() != ChoosePermanentsEffect.Purpose.DESTROY
                || !gameQueryService.hasKeyword(gameData, permanent, Keyword.INDESTRUCTIBLE);
    }

    /**
     * {@code candidates} narrowed by the choice's attach restrictions ({@link ChoosePermanentsEffect#attachableTo()},
     * {@link ChoosePermanentsEffect#hostFor()}), judged by the attach verb's legality ({@link EquipSupport#canAttach}).
     * An attachment already attached to the {@code attachableTo} host is no option, as attaching it there would do
     * nothing (CR 701.3b). A {@code hostFor} candidate the attachments are already attached to stays one: "attach this
     * Aura to a creature you control" after a sacrifice that didn't happen lets the player leave it there ("another
     * permanent" excludes that host through the candidates). With
     * {@link ChoosePermanentsEffect#triggeringSpellCouldTarget()}, only those the triggering spell could target.
     */
    private List<Permanent> attachFits(GameData gameData, StackEntry entry, ChoosePermanentsEffect choose,
                                       List<Permanent> candidates) {
        List<Permanent> fits = candidates;
        if (choose.attachableTo() != null && !choose.oneForEachHost()) {
            Permanent host = subjectResolutionService.permanent(gameData, entry, choose, choose.attachableTo());
            fits = host == null ? List.of() : fits.stream()
                    .filter(candidate -> !host.getId().equals(candidate.getAttachedTo())
                            && equipSupport.canAttach(gameData, candidate, host)).toList();
        }
        if (choose.hostFor() != null) {
            List<Permanent> attachments = subjectResolutionService.permanents(gameData, entry, choose,
                    choose.hostFor());
            fits = attachments.isEmpty() ? List.of() : fits.stream()
                    .filter(candidate -> {
                        Predicate<Permanent> canHost = attachment ->
                                equipSupport.canAttach(gameData, attachment, candidate);
                        return choose.hostForAny() ? attachments.stream().anyMatch(canHost)
                                : attachments.stream().allMatch(canHost);
                    })
                    .toList();
        }
        if (choose.triggeringSpellCouldTarget()) {
            StackEntry spell = CopySupport.triggeringSpell(gameData, entry);
            Set<UUID> couldTarget = spell == null ? Set.of()
                    : validTargetService.permanentIdsSpellCouldTarget(gameData, spell);
            fits = fits.stream().filter(candidate -> couldTarget.contains(candidate.getId())).toList();
        }
        return fits;
    }

    /**
     * The players {@code players} names in the order {@link ChoosePermanentsEffect#eachChoice()} gives them: APNAP
     * order as named (CR 101.4), else turn order from "you" or from the next opponent in turn order.
     */
    private List<UUID> chooserOrder(GameData gameData, StackEntry entry, ChoosePermanentsEffect choose,
                                    List<UUID> players) {
        if (!choose.chosenByEach()) {
            return players;
        }
        return choose.eachChoice().first().order(players, gameData.orderedPlayerIds, entry.getControllerId());
    }

    /**
     * One choice after another, each of as many of the offered permanents as the effect's minimum and maximum allow;
     * returns whether a player is asked. A player with no more candidates than they must choose chooses them all
     * unasked; one who may choose fewer is asked even about one. What is chosen is recorded once the last choice is
     * made, with who chose what ({@link StepOutcome#choices()}).
     */
    private boolean askForEach(GameData gameData, StackEntry entry, ChoosePermanentsEffect choose,
                               List<StepOutcome.Choice> chosenBefore, List<Offer> choices,
                               Map<UUID, Integer> askedAbout) {
        boolean countedForEach = choose.eachChoice() != null && choose.eachChoice().countedForEach();
        List<StepOutcome.Choice> chosen = new ArrayList<>(chosenBefore);
        for (int i = 0; i < choices.size(); i++) {
            Offer offer = choices.get(i);
            UUID countedFor = countedForEach ? offer.chooserId() : entry.getControllerId();
            int minimum = bound(gameData, entry, choose.minimum(), countedFor);
            Integer maximum = choose.maximum() == null ? null
                    : bound(gameData, entry, choose.maximum(), countedFor);
            // A permanent chosen for one quality is no option for the next where each is chosen once (CR 700.8b), nor
            // one an earlier chooser chose where each chooses a different one.
            // One chosen for a host is no option for the next host (Reckless Crew's ruling).
            boolean offeredOnce = choose.oneForEachHost()
                    || choose.eachChoice() != null && choose.eachChoice().offeredOnce();
            List<UUID> offered = offer.permanentIds().stream()
                    .filter(id -> stillThere(gameData, choose, offer.chooserId(), id))
                    .filter(id -> !offeredOnce || chosen.stream().noneMatch(choice -> choice.objectId().equals(id)))
                    .toList();
            if (choose.eachChoice() != null && (choose.eachChoice().inFull()
                    || choose.eachChoice().asManyAsPossible())) {
                offered = leavingTheMostForLater(gameData, offered, chosen,
                        choices.subList(i + 1, choices.size()).stream()
                                .filter(later -> later.chooserId().equals(offer.chooserId()))
                                .toList(), choose.eachChoice().inFull());
            }
            int most = maximum == null ? offered.size() : Math.min(maximum, offered.size());
            if (choose.paidFor() != null) {
                most = timesPayable(gameData, entry, choose, offer.chooserId(), most);
            }
            int least = Math.min(Math.max(0, minimum), most);
            if (most <= 0) {
                continue;
            }
            if (least == offered.size()) {
                offered.forEach(id -> chosen.add(StepOutcome.Choice.of(offer.chooserId(), id, offer.forId())));
                continue;
            }
            List<Offer> later = List.copyOf(choices.subList(i + 1, choices.size()));
            if (least != 1 || most != 1 || choose.totalPowerAtMost() != null || choose.paidFor() != null
                    || choose.handToo()) {
                var next = new MultiPermanentChoiceContext.ChoosePermanents(choose, least, offer.chooserId(),
                        List.copyOf(chosen), later, askedAbout, offer.forId());
                if (choose.handToo()) {
                    // The cards of their hand are offered beside their permanents, shown to them alone (CR 402.3).
                    List<UUID> permanentIds = offered.stream()
                            .filter(id -> gameQueryService.findPermanentById(gameData, id) != null).toList();
                    List<UUID> handCardIds = offered.stream().filter(id -> !permanentIds.contains(id)).toList();
                    playerInputService.beginMultiPermanentChoice(gameData, offer.chooserId(), permanentIds,
                            handCardIds, most, next, offer.prompt());
                } else if (choose.paidFor() != null && choose.paidFor().eachAskedAbout()) {
                    playerInputService.beginRuleMultiPermanentChoice(gameData, offer.chooserId(), offered, most, next,
                            offer.prompt());
                } else {
                    playerInputService.beginMultiPermanentChoice(gameData, offer.chooserId(), offered, most, next,
                            offer.prompt());
                }
                return true;
            }
            var next = new PermanentChoiceContext.RecordChosenPermanents(choose, offer.chooserId(),
                    List.copyOf(chosen), later, offer.forId());
            playerInputService.beginPermanentChoice(gameData, offer.chooserId(), offered, next, offer.prompt());
            return true;
        }
        List<StepOutcome.Choice> made = chosen.stream()
                .filter(choice -> stillThere(gameData, choose, choice.chooserId(), choice.objectId()))
                .toList();
        if (choose.handToo()) {
            recordWithHandCards(gameData, entry, choose, made);
            return false;
        }
        if (choose.paidFor() != null) {
            payAndRecord(gameData, entry, choose, made, askedAbout);
            return false;
        }
        record(gameData, entry, choose, present(gameData, made.stream().map(StepOutcome.Choice::objectId).toList()),
                made);
        return false;
    }

    /**
     * Whether {@code id} is still one {@code chooserId} may choose: a permanent on the battlefield, or, of a choice that
     * takes in their hand ({@link ChoosePermanentsEffect#handToo}), a card still in their hand.
     */
    private boolean stillThere(GameData gameData, ChoosePermanentsEffect choose, UUID chooserId, UUID id) {
        return gameQueryService.findPermanentById(gameData, id) != null
                || choose.handToo() && gameData.playerHands.getOrDefault(chooserId, List.of()).stream()
                .anyMatch(card -> card.getId().equals(id));
    }

    /**
     * Records a choice each player made among their permanents and the cards in their hand
     * ({@link ChoosePermanentsEffect#handToo}) as the CHOOSE step: its objects are the chosen permanents and hand cards
     * with who chose what, the hand cards also recorded as cards in that hand, so {@code cardsThisWay(CHOOSE)} names
     * them. The log names the permanents and counts each player's hand cards without naming them (CR 101.4a, 402.3).
     */
    private void recordWithHandCards(GameData gameData, StackEntry entry, ChoosePermanentsEffect choose,
                                     List<StepOutcome.Choice> made) {
        if (made.isEmpty()) {
            recordStep(entry, choose, StepOutcome.NONE);
            gameLogService.append(gameData, GameLog.text("Nothing is chosen."));
            return;
        }
        List<UUID> objects = new ArrayList<>();
        List<UUID> players = new ArrayList<>();
        List<MovedCard> handCards = new ArrayList<>();
        Map<UUID, Integer> fromHand = new LinkedHashMap<>();
        var log = GameLog.builder().text("Chosen by each player: ");
        boolean first = true;
        for (StepOutcome.Choice choice : made) {
            UUID id = choice.objectId();
            if (objects.contains(id)) {
                continue;
            }
            objects.add(id);
            Permanent permanent = gameQueryService.findPermanentById(gameData, id);
            UUID playerId = permanent != null ? gameQueryService.findPermanentController(gameData, id)
                    : choice.chooserId();
            if (playerId != null && !players.contains(playerId)) {
                players.add(playerId);
            }
            if (permanent == null) {
                handCards.add(gameData.boundToStay(new MovedCard(id, id, Zone.HAND, playerId)));
                fromHand.merge(playerId, 1, Integer::sum);
                continue;
            }
            log.text(first ? "" : ", ");
            first = false;
            if (permanent.isFaceDown()) {
                log.text("a face-down permanent");
            } else {
                log.card(permanent.getCard());
            }
        }
        for (Map.Entry<UUID, Integer> hand : fromHand.entrySet()) {
            int count = hand.getValue();
            log.text((first ? "" : ", ") + count + (count == 1 ? " card" : " cards") + " from "
                    + gameData.playerIdToName.get(hand.getKey()) + "'s hand");
            first = false;
        }
        gameLogService.append(gameData, log.text(".").build());
        recordStep(entry, choose, StepOutcome.ofObjects(objects, players, handCards).withChoices(made));
    }

    /**
     * Of {@code offered}, the permanents whose choice leaves a different one, not chosen before, for as many of
     * {@code later} as any choice does ({@link ChoosePermanentsEffect.EachChoice#asManyAsPossible}, CR 609.3), or for
     * each of them when {@code forAll} ({@link ChoosePermanentsEffect.EachChoice#inFull}): a choice that would leave less
     * possible is no option (CR 608.2d). One matching of the later qualities answers for every permanent outside it, so
     * only the few in it are looked at again, however many are offered.
     */
    private List<UUID> leavingTheMostForLater(GameData gameData, List<UUID> offered, List<StepOutcome.Choice> chosen,
                                              List<Offer> later, boolean forAll) {
        List<List<UUID>> rest = later.stream()
                .map(offer -> offer.permanentIds().stream()
                        .filter(id -> gameQueryService.findPermanentById(gameData, id) != null)
                        .toList())
                .toList();
        Set<UUID> taken = new HashSet<>();
        chosen.forEach(choice -> taken.add(choice.objectId()));
        Set<UUID> matched = matching(rest, taken).keySet();
        if (forAll && matched.size() < rest.size()) {
            return List.of();
        }
        List<UUID> leavingTheMost = offered.stream()
                .filter(id -> {
                    if (!matched.contains(id)) {
                        return true;
                    }
                    Set<UUID> with = new HashSet<>(taken);
                    with.add(id);
                    return matching(rest, with).size() == matched.size();
                })
                .toList();
        // Every one of them is needed for a later quality: whichever is chosen leaves one fewer.
        return leavingTheMost.isEmpty() && !forAll ? offered : leavingTheMost;
    }

    /**
     * A greatest assignment of a different permanent of its own, none of {@code taken}, to as many of {@code options} as
     * possible: each permanent assigned, and to which option. Each option in turn takes a permanent, moving an earlier
     * one to another of its own where that frees one, so the work grows with the permanents, not their combinations.
     */
    private static Map<UUID, Integer> matching(List<List<UUID>> options, Set<UUID> taken) {
        Map<UUID, Integer> assigned = new HashMap<>();
        for (int option = 0; option < options.size(); option++) {
            assign(options, option, assigned, new HashSet<>(taken));
        }
        return assigned;
    }

    private static boolean assign(List<List<UUID>> options, int option, Map<UUID, Integer> assigned, Set<UUID> tried) {
        for (UUID id : options.get(option)) {
            if (!tried.add(id)) {
                continue;
            }
            Integer holder = assigned.get(id);
            if (holder == null || assign(options, holder, assigned, tried)) {
                assigned.put(id, option);
                return true;
            }
        }
        return false;
    }

    /** What an amount of the choice is read in: its source as it is now, or as it last was. */
    private AmountContext amountContext(GameData gameData, StackEntry entry) {
        return AmountContext.forStackEntry(entry, subjectResolutionService.sourceAsItIsOrLastWas(gameData, entry));
    }

    /** {@code amount} as the effect resolves, "you" in it being {@code playerId}: a fixed number as it is. */
    private int bound(GameData gameData, StackEntry entry, DynamicAmount amount, UUID playerId) {
        return amount instanceof Fixed fixed ? fixed.value() : amountEvaluationService.evaluate(gameData, amount,
                amountContext(gameData, entry).withControllerId(playerId));
    }

    /** The answer to a choice of one; returns whether the choice for the next player follows. */
    public boolean completeSingleChoice(GameData gameData, UUID chosenId,
                                        PermanentChoiceContext.RecordChosenPermanents context) {
        if (!context.effect().chosenInTurn()) {
            completeChoice(gameData, List.of(chosenId), context.effect());
            return false;
        }
        List<StepOutcome.Choice> chosen = new ArrayList<>(context.chosenBefore());
        chosen.add(StepOutcome.Choice.of(context.chooserId(), chosenId, context.chosenFor()));
        return askForEach(gameData, gameData.pendingEffectResolutionEntry, context.effect(), chosen,
                context.laterChoices(), Map.of());
    }

    /**
     * The answer to a choice of several, or of one by a player who may choose none; returns whether the choice for
     * the next player follows.
     */
    public boolean completeMultiChoice(GameData gameData, List<UUID> chosenIds,
                                       MultiPermanentChoiceContext.ChoosePermanents context) {
        if (!context.effect().chosenInTurn()) {
            completeChoice(gameData, chosenIds, context.effect());
            return false;
        }
        List<StepOutcome.Choice> chosen = new ArrayList<>(context.chosenBefore());
        chosenIds.forEach(id -> chosen.add(StepOutcome.Choice.of(context.chooserId(), id, context.chosenFor())));
        return askForEach(gameData, gameData.pendingEffectResolutionEntry, context.effect(), chosen,
                context.laterChoices(), context.askedAbout());
    }

    /**
     * Rejects an answer before anything is changed: too few, two that share a quality that must differ, more total
     * power than the choice allows (a negative power subtracting from it), or more mana than {@code chooserId}'s
     * mana pool pays for a choice paid for with mana (they activate their mana abilities before answering, CR 605.3a).
     */
    public void validateChoice(GameData gameData, UUID chooserId, List<UUID> chosenIds,
                               MultiPermanentChoiceContext.ChoosePermanents context) {
        if (chosenIds.size() < context.minimum()) {
            throw new IllegalStateException("At least " + context.minimum() + " permanents must be selected");
        }
        ChoosePermanentsEffect.PaidFor paidFor = context.effect().paidFor();
        if (paidFor != null && paidFor.mana() && !chosenIds.isEmpty()
                && !canPayResolutionCost(gameData, chooserId, manaCost(paidFor, chosenIds.size()))) {
            throw new IllegalStateException("Not enough mana to pay for the selected permanents");
        }
        Integer powerLimit = context.effect().totalPowerAtMost();
        if (powerLimit != null) {
            int totalPower = chosenIds.stream()
                    .map(id -> gameQueryService.findPermanentById(gameData, id))
                    .filter(java.util.Objects::nonNull)
                    .mapToInt(permanent -> gameQueryService.getEffectivePower(gameData, permanent))
                    .sum();
            if (totalPower > powerLimit) {
                throw new IllegalStateException("The selected permanents have total power above " + powerLimit);
            }
        }
        ChoosePermanentsEffect.Different different = context.effect().different();
        if (different == null) {
            return;
        }
        if (different == ChoosePermanentsEffect.Different.NAME) {
            List<Permanent> chosen = present(gameData, chosenIds);
            // One alone has no other to differ from; of several, each needs a name (CR 201.2b).
            if (chosen.size() > 1 && !CardNames.allDifferent(chosen.stream()
                    .map(permanent -> gameQueryService.namesOf(gameData, permanent)).toList())) {
                throw new IllegalStateException("The selected permanents must have different " + different.plural());
            }
            return;
        }
        Set<Integer> values = new HashSet<>();
        for (UUID id : chosenIds) {
            Permanent permanent = gameQueryService.findPermanentById(gameData, id);
            if (permanent == null) {
                continue;
            }
            if (!values.add(value(gameData, different, permanent))) {
                throw new IllegalStateException("The selected permanents must have different " + different.plural());
            }
        }
    }

    /** The answer to the choice. */
    public void completeChoice(GameData gameData, List<UUID> chosenIds, ChoosePermanentsEffect choose) {
        StackEntry entry = gameData.pendingEffectResolutionEntry;
        if (choose.paidFor() != null) {
            UUID chooserId = chooserId(gameData, entry, choose);
            payAndRecord(gameData, entry, choose, present(gameData, chosenIds).stream()
                    .map(permanent -> new StepOutcome.Choice(chooserId, permanent.getId()))
                    .toList(), Map.of());
            return;
        }
        record(gameData, entry, choose, present(gameData, chosenIds));
    }

    /**
     * For a choice each player makes of which of their objects to pay for, how many each chooser is asked about, as
     * the effect resolves (Fade Away's ruling: each player counts them at the beginning); empty for any other choice.
     */
    private static Map<UUID, Integer> askedAbout(ChoosePermanentsEffect choose, List<Offer> offers) {
        if (choose.paidFor() == null) {
            return Map.of();
        }
        Map<UUID, Integer> asked = new LinkedHashMap<>();
        offers.forEach(offer -> asked.merge(offer.chooserId(), offer.permanentIds().size(), Integer::sum));
        return asked;
    }

    /**
     * How many of {@code most} permanents {@code payerId} could pay the choice's {@link ChoosePermanentsEffect.PaidFor}
     * ransom for (CR 118.3): a mana cost as many times as their pool and the mana they could still make pay it, a
     * sacrifice for mana included (they may activate mana abilities while asked, CR 605.3a), life no more than their life total and none while they
     * can't lose life (CR 119.4, 119.8), any number at 0 life.
     */
    private int timesPayable(GameData gameData, StackEntry entry, ChoosePermanentsEffect choose, UUID payerId,
                             int most) {
        ChoosePermanentsEffect.PaidFor paidFor = choose.paidFor();
        if (payerId == null) {
            return 0;
        }
        if (paidFor.ransom() instanceof PayLifeCost) {
            int life = lifeEach(gameData, entry, paidFor);
            if (life <= 0) {
                return most;
            }
            return costPayment.canPayLife(gameData, payerId, life)
                    ? Math.min(most, gameData.getLife(payerId) / life) : 0;
        }
        if (gameData.playerManaPools.get(payerId) == null) {
            return 0;
        }
        ManaPool potential = potentialManaService.buildManaWindowPool(gameData, payerId);
        ManaSpendContext context = resolutionCost(gameData, payerId, potential);
        ManaCost each = manaCost(paidFor, 1);
        int times = 0;
        while (times < most && each.canPayResolutionCost(potential, context)) {
            each.payResolutionCost(potential, context, 0);
            times++;
        }
        return times;
    }

    /** The life a {@link PayLifeCost} ransom asks for each permanent, read as the effect resolves ("X life"). */
    private int lifeEach(GameData gameData, StackEntry entry, ChoosePermanentsEffect.PaidFor paidFor) {
        return Math.max(0, amountEvaluationService.evaluate(gameData, ((PayLifeCost) paidFor.ransom()).amount(),
                amountContext(gameData, entry)));
    }

    /** A mana ransom paid {@code times} times, as one cost. */
    private static ManaCost manaCost(ChoosePermanentsEffect.PaidFor paidFor, int times) {
        return new ManaCost(((PayManaCost) paidFor.ransom()).manaCost().repeat(times));
    }

    /** Whether {@code playerId}'s pool can pay {@code cost} while the effect resolves. */
    private boolean canPayResolutionCost(GameData gameData, UUID playerId, ManaCost cost) {
        ManaPool pool = playerId == null ? null : gameData.playerManaPools.get(playerId);
        return pool == null ? cost.canPayResolutionCost(new ManaPool())
                : cost.canPayResolutionCost(pool, resolutionCost(gameData, playerId, pool));
    }

    /** {@code playerId}'s payment from {@code pool} while the effect resolves. */
    private ManaSpendContext resolutionCost(GameData gameData, UUID playerId, ManaPool pool) {
        return ManaSpendRules.contextFor(manaSpendRules, gameData, playerId, pool, new ManaPaidFor.ResolutionCost());
    }

    /** What the prompt adds for a choice paid for (" and pay {2} for each"), or nothing. */
    private String paidForText(GameData gameData, StackEntry entry, ChoosePermanentsEffect choose) {
        ChoosePermanentsEffect.PaidFor paidFor = choose.paidFor();
        if (paidFor == null) {
            return "";
        }
        return " and pay " + (paidFor.mana() ? ((PayManaCost) paidFor.ransom()).manaCost()
                : lifeEach(gameData, entry, paidFor) + " life") + " for each";
    }

    /**
     * After the last answer of a choice paid for: each chooser, in the order they chose (CR 101.4), pays the ransom for
     * every permanent they chose that is still on the battlefield, as one payment (one mana payment, a tax to the
     * effect's controller when another player pays it; one life payment, CR 119.4). A chooser who can't pay it then
     * pays nothing, and what they chose isn't paid for (CR 118.3). The CHOOSE step is what was paid for, with who chose
     * it, and how many of the objects each chooser was asked about ({@code askedAbout}) they didn't pay for.
     */
    private void payAndRecord(GameData gameData, StackEntry entry, ChoosePermanentsEffect choose,
                              List<StepOutcome.Choice> made, Map<UUID, Integer> askedAbout) {
        ChoosePermanentsEffect.PaidFor paidFor = choose.paidFor();
        Map<UUID, List<StepOutcome.Choice>> byChooser = new LinkedHashMap<>();
        made.forEach(choice -> byChooser.computeIfAbsent(choice.chooserId(), id -> new ArrayList<>()).add(choice));
        List<StepOutcome.Choice> paid = new ArrayList<>();
        Map<UUID, Integer> notPaidFor = new LinkedHashMap<>(askedAbout);
        GameText sourceName = GameText.of(FaceDownVisibility.ref(gameData, entry));
        byChooser.forEach((payerId, theirs) -> {
            int times = theirs.size();
            String payerName = gameData.playerIdToName.get(payerId);
            var ransom = paidFor.mana() ? new PayManaCost(((PayManaCost) paidFor.ransom()).manaCost().repeat(times))
                    : new PayLifeCost(lifeEach(gameData, entry, paidFor) * times);
            ResolutionCostPaymentService.Outcome outcome = gameData.playerIds.contains(payerId)
                    ? costPayment.pay(gameData, new Player(payerId, payerName), ransom,
                    new ResolutionCostPaymentService.Payment(entry.getCard(), entry.getControllerId(), null, entry))
                    : ResolutionCostPaymentService.Outcome.NOT_PAID;
            if (outcome == ResolutionCostPaymentService.Outcome.NOT_PAID) {
                gameLogService.append(gameData, GameLog.builder().text(payerName + " can't pay for what they chose (")
                        .text(sourceName).text(").").build());
                return;
            }
            paid.addAll(theirs);
            notPaidFor.computeIfPresent(payerId, (id, asked) -> Math.max(0, asked - times));
            gameLogService.append(gameData, GameLog.builder()
                    .text(payerName + " pays "
                    + (paidFor.mana() ? ((PayManaCost) ransom).manaCost()
                    : ((PayLifeCost) ransom).fixedAmount() + " life") + " (").text(sourceName).text(").").build());
        });
        record(gameData, entry, choose, present(gameData, paid.stream().map(StepOutcome.Choice::objectId).toList()),
                choose.oneForEach() == null ? List.of() : paid);
        if (!notPaidFor.isEmpty()) {
            entry.recordStep(StepKind.CHOOSE, entry.getResolutionResults().outcome(StepKind.CHOOSE)
                    .withAmountByPlayer(notPaidFor));
        }
    }

    /** The permanents of {@code ids} still on the battlefield, each once (one chosen for two votes is chosen once). */
    private List<Permanent> present(GameData gameData, List<UUID> ids) {
        List<Permanent> present = new ArrayList<>();
        for (UUID id : new java.util.LinkedHashSet<>(ids)) {
            Permanent permanent = gameQueryService.findPermanentById(gameData, id);
            if (permanent != null) {
                present.add(permanent);
            }
        }
        return present;
    }

    /**
     * Whether the sacrificer of a {@link ChoosePermanentsEffect#sacrificing()} choice controls a candidate they could
     * sacrifice. "You may sacrifice one of them" with none of them sacrificeable offers no sacrifice option
     * (CR 608.2d), so the "may" isn't asked.
     */
    public boolean couldSacrificeAny(GameData gameData, StackEntry entry, ChoosePermanentsEffect choose) {
        UUID chooserId = chooserId(gameData, entry, choose);
        UUID sacrificerId = chooserId == null ? null : sacrificerId(gameData, entry, choose, chooserId);
        return sacrificerId != null && attachFits(gameData, entry, choose,
                subjectResolutionService.permanents(gameData, entry, choose, choose.candidates())).stream()
                .anyMatch(permanent -> sacrificerId.equals(
                        gameQueryService.findPermanentController(gameData, permanent.getId()))
                        && canBeSacrificed(gameData, entry, permanent));
    }

    /**
     * Whether a choice of what is attached ({@link ChoosePermanentsEffect#hostFor()},
     * {@link ChoosePermanentsEffect#attachableTo()}) has no candidate the attachment could be made with, so "you may
     * attach ..." has nothing to offer (CR 608.2d).
     */
    public boolean nothingFitsAttachment(GameData gameData, StackEntry entry, ChoosePermanentsEffect choose) {
        return attachFits(gameData, entry, choose,
                subjectResolutionService.permanents(gameData, entry, choose, choose.candidates())).stream()
                .allMatch(permanent -> gameQueryService.cantBeChosen(gameData, permanent));
    }

    /** Whether the source has left the battlefield; one that phased out hasn't (CR 702.26d). */
    private boolean sourceHasLeft(GameData gameData, StackEntry entry) {
        UUID sourceId = entry.getSourcePermanentId();
        return sourceId == null || gameQueryService.findPermanentById(gameData, sourceId) == null
                && gameData.findPhasedOutPermanent(sourceId) == null;
    }

    /**
     * Whether no candidate could be chosen, so "you may [do something to] a creature you control" has nothing to offer
     * (CR 608.2d). A choice that may be of none can always be made.
     */
    public boolean nothingToChoose(GameData gameData, StackEntry entry, ChoosePermanentsEffect choose) {
        return !choose.minimum().equals(new Fixed(0)) && subjectResolutionService.permanents(gameData, entry, choose, choose.candidates()).stream()
                .allMatch(permanent -> gameQueryService.cantBeChosen(gameData, permanent));
    }

    /** Who sacrifices the one chosen: the {@link ChoosePermanentsEffect#sacrificer()}, else the chooser. */
    private UUID sacrificerId(GameData gameData, StackEntry entry, ChoosePermanentsEffect choose, UUID chooserId) {
        if (choose.sacrificer() == null) {
            return chooserId;
        }
        List<UUID> players = subjectResolutionService.players(gameData, entry, choose, choose.sacrificer());
        return players.isEmpty() ? null : players.getFirst();
    }

    /** The player who chooses: the controller, or the one the effect names as it resolves; {@code null} for none. */
    private UUID chooserId(GameData gameData, StackEntry entry, ChoosePermanentsEffect choose) {
        if (choose.chooser() == null) {
            return entry.getControllerId();
        }
        List<UUID> players = subjectResolutionService.players(gameData, entry, choose, choose.chooser());
        return players.isEmpty() ? null : players.getFirst();
    }

    private void record(GameData gameData, StackEntry entry, ChoosePermanentsEffect choose, List<Permanent> chosen) {
        record(gameData, entry, choose, chosen, List.of());
    }

    /**
     * Records {@code chosen} as the CHOOSE step; {@code choices}, who chose what when several choices were made one
     * after another (a permanent two players chose in it twice), empty for one choice.
     */
    private void record(GameData gameData, StackEntry entry, ChoosePermanentsEffect choose, List<Permanent> chosen,
                        List<StepOutcome.Choice> choices) {
        List<UUID> choosers = choices.stream().map(StepOutcome.Choice::chooserId).distinct().toList();
        UUID chooserId = choosers.size() == 1 ? choosers.getFirst() : chooserId(gameData, entry, choose);
        String chooser = gameData.playerIdToName.get(chooserId != null ? chooserId : entry.getControllerId());
        if (chosen.isEmpty()) {
            recordStep(entry, choose, StepOutcome.NONE);
            gameLogService.append(gameData, GameLog.text(choose.chosenByEach() ? "Nothing is chosen."
                    : chooser + " chooses nothing."));
            return;
        }
        String chooses = choose.random() ? "Chosen at random: "
                : choose.forEachVote() != null && choose.forEachVote().byVoter() ? "Chosen by the voters: "
                : choose.chosenByEach() && choosers.size() > 1 ? "Chosen by each player: "
                : chooser + " chooses ";
        List<UUID> controllers = new ArrayList<>();
        var log = GameLog.builder().text(chooses);
        for (int i = 0; i < chosen.size(); i++) {
            Permanent permanent = chosen.get(i);
            UUID controllerId = gameQueryService.findPermanentController(gameData, permanent.getId());
            if (controllerId != null) {
                controllers.add(controllerId);
            }
            if (i > 0) {
                log.text(", ");
            }
            if (permanent.isFaceDown()) {
                log.text("a face-down permanent");
            } else {
                log.card(permanent.getCard());
            }
        }
        gameLogService.append(gameData, choose.secret() ? secretChoiceLog(gameData, chooser, choices)
                : log.text(".").build());
        recordStep(entry, choose, choices.isEmpty()
                ? StepOutcome.ofObjects(chosen.stream().map(Permanent::getId).toList(), controllers)
                : StepOutcome.ofChoices(choices, controllers));
        if (choose.keptAs() != null) {
            Permanent source = gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
            if (source != null) {
                source.setLinkedChoice(choose.keptAs(), chosen.getFirst().getId(), entry.getGainLink());
            }
        }
    }

    /**
     * The log of a secret choice ({@link ChoosePermanentsEffect#secretly}): that {@code chooser} chose, or, of
     * {@code choices} several players made, who chose what, revealed now that all have chosen.
     */
    private GameLogEntry secretChoiceLog(GameData gameData, String chooser, List<StepOutcome.Choice> choices) {
        if (choices.isEmpty()) {
            return GameLog.text(chooser + " secretly chooses.");
        }
        var log = GameLog.builder();
        for (int i = 0; i < choices.size(); i++) {
            StepOutcome.Choice choice = choices.get(i);
            log.text((i == 0 ? "" : " and ") + gameData.playerIdToName.get(choice.chooserId()) + " chose ")
                    .ref(FaceDownVisibility.ref(gameData,
                            gameQueryService.findPermanentById(gameData, choice.objectId())));
        }
        return log.text(".").build();
    }

    /**
     * Records {@code outcome} as the CHOOSE step and, for a choice {@link ChoosePermanentsEffect#keptApart() kept apart},
     * as its {@link StepKind#CHOOSE_APART} step, which a later CHOOSE step doesn't replace.
     */
    private static void recordStep(StackEntry entry, ChoosePermanentsEffect choose, StepOutcome outcome) {
        entry.recordStep(StepKind.CHOOSE, outcome);
        if (choose.recordedApart()) {
            entry.recordStep(StepKind.CHOOSE_APART, outcome);
        }
    }
}
