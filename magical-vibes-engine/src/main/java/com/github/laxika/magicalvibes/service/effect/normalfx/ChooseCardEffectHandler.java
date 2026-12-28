package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.service.effect.AsksDeathReplacementsFirst;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.amount.Scaled;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.service.aura.AuraAttachmentService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.model.CardNames;
import com.github.laxika.magicalvibes.model.Zone;
import java.util.Collections;
import java.util.Comparator;
import java.util.concurrent.ThreadLocalRandom;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.CardPicks;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.model.LibrarySearchParams;
import com.github.laxika.magicalvibes.model.MovedCard;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CardSubject;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.ShuffleLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.event.GameEventFact;
import com.github.laxika.magicalvibes.service.CardRevealService;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.ConditionContext;
import com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService.LocatedCard;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.input.choice.Epilogue;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * Asks which of the named cards are chosen and resolves again with each answer, before anything changed: the answer
 * is recorded by {@code GraveyardChoiceHandlerService.handleMultipleCardsChosen}, by {@link #completeCards} for a card
 * picked in the chooser's own hand, or by {@code LibraryChoiceHandlerService} for one picked in the search window or
 * those picked in the whole list. Records {@link StepKind#CHOOSE} after the last answer, once the life the chosen cards
 * are paid for with ({@link ChooseCardEffect#lifeForEach}) is paid.
 *
 * <p>Marked {@link AsksDeathReplacementsFirst} for that payment, its first change: paying life is losing it (CR 119.4),
 * so a Lich's Duel Mastery it would sacrifice asks its death replacement before any life is paid (CR 616.1).
 */
@Component
@RequiredArgsConstructor
public class ChooseCardEffectHandler implements ChosenCardsEffectHandlerBean, AsksDeathReplacementsFirst {

    private final SubjectResolutionService subjectResolutionService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final ConditionEvaluationService conditionEvaluationService;
    private final AmountEvaluationService amountEvaluationService;
    private final PlayerInputService playerInputService;
    private final GameLogService gameLogService;
    private final CardRevealService cardRevealService;
    private final GameQueryService gameQueryService;
    private final AuraAttachmentService auraAttachmentService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final LifeSupport lifeSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ChooseCardEffect.class;
    }

    @Override
    public boolean asksDeathReplacementsFirst(CardEffect effect) {
        return ((ChooseCardEffect) effect).lifeForEach() > 0;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var choose = (ChooseCardEffect) effect;
        List<LocatedCard> candidates = subjectResolutionService.locatedCards(gameData, entry, effect, choose.cards());
        boolean hidden = choose.cards().inHiddenZone();
        if (choose.chooser() == null) {
            chooseAtRandom(gameData, entry, choose, candidates, hidden);
            return;
        }
        boolean amongAll = choose.choosers() != null && choose.choosers().amongAll();
        UUID chooserId = choose.choosers() != null ? null
                : subjectResolutionService.player(gameData, entry, effect, choose.chooser());
        if (choose.choosers() == null && chooserId == null) {
            candidates = List.of();
        } else if (hidden && chooserId != null && !choose.showsCardsSeen()) {
            // A player chooses among, and is shown, only their own hand (CR 402.3); the search window and the whole list
            // show the cards of any library their player looks at.
            candidates = candidates.stream().filter(located -> chooserId.equals(located.ownerId())).toList();
        }
        candidates = withoutBarredFromEntering(gameData, entry, choose, chooserId, candidates);
        CardPicks answered = entry.takeCardPicks(entry.getResolvingEffectIndex());
        List<Choice> choices = choices(gameData, entry, choose, candidates, chooserId);
        List<UUID> picked = new ArrayList<>();
        int choice = 0;
        if (answered != null) {
            picked.addAll(answered.picked());
            if (tooFewCardTypes(gameData, choose, candidates, answered.answer())
                    || twoAlike(gameData, choose, candidates, answered.answer())) {
                // An answer short of the card types among them the choice needs, or with two cards alike in what they
                // have to differ in, is no choice: it is asked again.
                choice = answered.choice();
            } else {
                picked.addAll(answered.answer());
                if (amongAll) {
                    logChoice(gameData, choices.get(answered.choice()).chooserId(), candidates, answered.answer());
                }
                // Cards picked in a hand or the search window are asked for one after another until the chooser stops.
                choice = choose.asking().oneByOne() && choose.each().isEmpty() && !answered.answer().isEmpty()
                        ? answered.choice() : answered.choice() + 1;
            }
        }
        for (; choice < choices.size(); choice++) {
            ChooseCardEffect.Each each = choices.get(choice).each();
            UUID owner = choices.get(choice).owner();
            UUID asked = choices.get(choice).chooserId();
            List<LocatedCard> offered = candidates.stream()
                    // One card may stand for each of its qualities (choosing it again where none has to be chosen is
                    // choosing none), unless the cards leave those chosen among; where each player chooses a different
                    // one, a card an earlier chooser chose is no option.
                    .filter(located -> !choose.offeredOnce() && !amongAll && !(choose.asking().oneByOne() && each == null)
                            || !picked.contains(located.card().getId()))
                    .filter(located -> each == null || matches(gameData, entry, located, each))
                    .filter(located -> owner == null || owner.equals(located.ownerId()))
                    .toList();
            int wanted = each != null ? 1 : amountEvaluationService.evaluate(gameData, choose.count(),
                    AmountContext.forStackEntry(entry, entry.getSourcePermanentSnapshot()));
            int pickedBefore = 0;
            int limit = 0;
            if (choose.asking().oneByOne() && each == null) {
                pickedBefore = (int) candidates.stream().filter(located -> picked.contains(located.card().getId())
                        && (owner == null || owner.equals(located.ownerId()))).count();
                // How many may be picked matters to the chooser only where they could pick more.
                limit = wanted > 1 && wanted < pickedBefore + offered.size() ? wanted : 0;
                wanted = Math.min(1, wanted - pickedBefore);
            }
            Integer maxTotal = choose.totalAtMost() == null ? null : Math.max(0, amountEvaluationService.evaluate(
                    gameData, choose.totalAtMost().max(),
                    AmountContext.forStackEntry(entry, entry.getSourcePermanentSnapshot())));
            boolean ofManaValues = maxTotal != null
                    && choose.totalAtMost().measure() == ChooseCardEffect.TotalAtMost.Measure.MANA_VALUE;
            if (ofManaValues) {
                // A mana value is never negative, so a card over the cap on its own can't be among them.
                offered = offered.stream().filter(located -> gameData.manaValueOf(located.card()) <= maxTotal).toList();
            }
            int available = choose.different() == null ? offered.size() : mostDifferent(gameData, choose, offered);
            if (choose.different() != null && !choose.upTo() && available < wanted) {
                // "Exactly two cards with different names" with fewer names among them: that many can't be chosen.
                continue;
            }
            int most = Math.min(wanted, available);
            if (choose.lifeForEach() > 0) {
                most = lifeSupport.paymentsAffordable(gameData, asked, choose.lifeForEach(), most);
            }
            if (most <= 0 || tooFewCardTypes(gameData, choose, offered, offered.stream()
                    .map(located -> located.card().getId()).toList())) {
                // Not even all the cards offered have the card types among them the choice needs: none is chosen.
                continue;
            }
            if (!choose.upTo() && !choose.alwaysAsked() && offered.size() == most) {
                offered.forEach(located -> picked.add(located.card().getId()));
                if (amongAll) {
                    logChoice(gameData, asked, candidates, offered.stream().map(located -> located.card().getId())
                            .toList());
                }
                continue;
            }
            // The step records as it resolves again with the answer: until then the candidates are read as they are
            // now, and may be what the CHOOSE step before this one chose.
            entry.setProgress(CardPicks.asking(entry.getResolvingEffectIndex(), choice, picked));
            String what = each != null ? each.label() : owner == null || owner.equals(asked) ? choose.label()
                    : choose.label() + " (" + gameData.playerIdToName.get(owner) + "'s)";
            boolean mayChooseNone = choose.upTo() && !(choose.atLeastOne() && picked.isEmpty()
                    && noneToChooseLater(gameData, entry, candidates, choices.subList(choice + 1, choices.size())));
            String prompt = !mayChooseNone ? "Choose " + what + "."
                    : most == 1 ? "You may choose " + what + "." : "Choose up to " + most + ": " + what + ".";
            if (choose.asking().where() == ChooseCardEffect.Asking.Where.WHOLE_LIST) {
                interactionHandlerRegistry.begin(gameData, new PendingInteraction.LibraryRevealChoice(asked,
                        shownWith(gameData, entry, choose, List.of()),
                        offered.stream().map(located -> located.card().getId()).toList(), mayChooseNone ? 0 : most, most,
                        choose.asking().prompt(most == 1 ? 0 : 1).replace("{max}", String.valueOf(most)), maxTotal,
                        choose.different() == ChooseCardEffect.Different.POWER, lifeForEachChosen(entry, choose)));
                return;
            }
            if (choose.asking().where() == ChooseCardEffect.Asking.Where.SEARCH_WINDOW) {
                String asks = choose.asking().prompt(each != null ? choose.each().indexOf(each) : pickedBefore)
                        .replace("{owner}", gameData.playerIdToName.getOrDefault(offered.getFirst().ownerId(), ""))
                        .replace("{x}", String.valueOf(entry.getXValue()));
                interactionHandlerRegistry.begin(gameData, new PendingInteraction.LibrarySearch(
                        LibrarySearchParams.choosing(asked, offered.getFirst().ownerId(),
                                offered.stream().map(LocatedCard::card).toList(),
                                shownWith(gameData, entry, choose, picked), mayChooseNone, asks),
                        asks, mayChooseNone));
                return;
            }
            if (choose.asking().where() == ChooseCardEffect.Asking.Where.HAND && beginHandCardPick(gameData, choose,
                    asked, offered, withPickCount(prompt, limit, pickedBefore), mayChooseNone)) {
                return;
            }
            List<Card> offeredCards = offered.stream().map(LocatedCard::card).toList();
            if (maxTotal != null) {
                // "With total power X or less": X is worked out as the step resolves, and the answer is held to it.
                String capped = prompt.substring(0, prompt.length() - 1) + " with total "
                        + (ofManaValues ? "mana value " : "power ") + maxTotal + " or less.";
                int least = choose.upTo() ? 0 : most;
                if (ofManaValues) {
                    playerInputService.beginMultiGraveyardChoiceWithMaximumManaValue(gameData, asked, offeredCards,
                            most, least, maxTotal, capped);
                } else {
                    playerInputService.beginMultiGraveyardChoiceWithMaximumPower(gameData, asked, offeredCards, most,
                            least, maxTotal, capped);
                }
                return;
            }
            playerInputService.beginMultiGraveyardChoice(gameData, asked, offeredCards, most,
                    mayChooseNone ? 0 : most, prompt);
            return;
        }
        if (choose.lifeForEach() > 0 && !picked.isEmpty()) {
            payForEach(gameData, entry, choose, chooserId, answered, picked.size());
        }
        List<LocatedCard> chosen = candidates.stream()
                .filter(located -> picked.contains(located.card().getId())).toList();
        record(gameData, entry, choose, choose.asking().where() == ChooseCardEffect.Asking.Where.SEARCH_WINDOW
                ? chosen.stream().sorted(Comparator.comparingInt(located -> picked.indexOf(located.card().getId())))
                        .toList() : chosen, chooserId, hidden);
        if (choose.showsCardsSeen()) {
            if (answered == null) {
                showWhatNoPromptShows(gameData, entry, choose, chooserId);
            } else if (picked.isEmpty()) {
                gameLogService.append(gameData, GameLog.text(gameData.playerIdToName.get(chooserId)
                        + " chooses none of those cards."));
            }
        }
    }

    /**
     * {@code payerId} pays for each of the {@code times} cards {@code answered} chose, one payment after another. Until the
     * first is made the answer waits on the entry, so the step can be resolved again with it once a death replacement
     * question the payments cause is answered.
     */
    private void payForEach(GameData gameData, StackEntry entry, ChooseCardEffect choose, UUID payerId,
                            CardPicks answered, int times) {
        entry.setProgress(answered);
        lifeSupport.askBeforeRepeatedLifeLossesThatFollowAChange(gameData, payerId, choose.lifeForEach(), times);
        entry.takeCardPicks(entry.getResolvingEffectIndex());
        GameText source = GameText.of(FaceDownVisibility.ref(gameData, entry));
        for (int i = 0; i < times; i++) {
            lifeSupport.applyLifePayment(gameData, payerId, choose.lifeForEach(), source);
        }
    }

    /**
     * The life each chosen card costs its chooser: what they pay for it, or what the controller loses for it by a later
     * step before the next choice ("you lose 3 life for each card you put into your hand this way"); 0 for none.
     */
    private static int lifeForEachChosen(StackEntry entry, ChooseCardEffect choose) {
        if (choose.lifeForEach() > 0) {
            return choose.lifeForEach();
        }
        List<CardEffect> effects = entry.getEffectsToResolve();
        for (CardEffect later : effects.subList(entry.getResolvingEffectIndex() + 1, effects.size())) {
            if (later instanceof ChooseCardEffect) {
                return 0;
            }
            if (later instanceof LoseLifeEffect lose && lose.player() instanceof PlayerSubject.You
                    && lose.amount() instanceof Scaled each
                    && each.amount().equals(new AmountThisWay(StepKind.CHOOSE))) {
                return each.factor();
            }
        }
        return 0;
    }

    /** Whether no card has a quality of one of the choices {@code later}. */
    private boolean noneToChooseLater(GameData gameData, StackEntry entry, List<LocatedCard> candidates,
                                      List<Choice> later) {
        return later.stream().noneMatch(choice -> candidates.stream()
                .anyMatch(located -> matches(gameData, entry, located, choice.each())));
    }

    /**
     * The cards the search window or the whole list shows: all those of the step {@code choose} chooses among,
     * whatever may be chosen (CR 701.20e), but the ones already {@code picked}.
     */
    private List<Card> shownWith(GameData gameData, StackEntry entry, ChooseCardEffect choose, List<UUID> picked) {
        CardSubject among = choose.cards() instanceof CardSubject.CardsThisWay thisWay
                ? Subjects.cardsThisWay(thisWay.kind()) : choose.cards();
        return subjectResolutionService.locatedCards(gameData, entry, choose, among).stream().map(LocatedCard::card)
                .filter(card -> !picked.contains(card.getId())).toList();
    }

    /**
     * Shows {@code chooserId} the cards they looked at when no window or list showing them opened, as none of them
     * could be chosen or those that could had to be, and a later step puts them back into the library without asking
     * for their order, shuffles it, exiles the one face down or puts it onto the battlefield face down (CR 701.20e). A prompt
     * for the order, a public zone or the player's hand shows them anyway.
     */
    private void showWhatNoPromptShows(GameData gameData, StackEntry entry, ChooseCardEffect choose, UUID chooserId) {
        List<LocatedCard> looked = subjectResolutionService.locatedCards(gameData, entry, choose,
                Subjects.cardsThisWay(StepKind.LOOK));
        if (chooserId == null || looked.isEmpty()) {
            return;
        }
        List<CardEffect> effects = entry.getEffectsToResolve();
        for (CardEffect later : effects.subList(entry.getResolvingEffectIndex() + 1, effects.size())) {
            if (later instanceof ChooseCardEffect) {
                return;
            }
            if (later instanceof ShuffleLibraryEffect
                    || later instanceof ExileCardsEffect exile && exile.faceDown() != null
                    || later instanceof PutCardsOntoBattlefieldEffect put && put.faceDownAs() != null) {
                cardRevealService.revealToPlayer(gameData, looked.getFirst().ownerId(),
                        GameEventFact.RevealZone.LIBRARY, looked.stream().map(LocatedCard::card).toList(), chooserId);
                return;
            }
            if (later instanceof PutCardsIntoLibraryEffect put && (put.randomOrder() || looked.size() == 1)
                    && subjectResolutionService.locatedCards(gameData, entry, put, put.cards()).stream()
                    .anyMatch(looked::contains)) {
                cardRevealService.revealToPlayer(gameData, looked.getFirst().ownerId(),
                        GameEventFact.RevealZone.LIBRARY, looked.stream().map(LocatedCard::card).toList(), chooserId);
                return;
            }
        }
    }

    /**
     * {@code candidates} without the cards that can't enter from where they are (Worms of the Earth; face down, as the
     * face-down object), an instant or sorcery card (CR 400.4a) and an Aura with nothing to enchant (CR 303.4g) among
     * them, when a later step of {@code entry} would put what is chosen onto the battlefield: choosing one would be
     * choosing something impossible (CR 608.2d). A card one player chooses and another puts there ("an opponent chooses
     * a creature card from among them. Put that card onto the battlefield") is chosen by an instruction of its own,
     * which is possible for any card.
     */
    private List<LocatedCard> withoutBarredFromEntering(GameData gameData, StackEntry entry, ChooseCardEffect choose,
                                                        UUID chooserId, List<LocatedCard> candidates) {
        PutCardsOntoBattlefieldEffect put = putOfChosen(entry);
        if (put == null) {
            return candidates;
        }
        boolean faceDown = put.faceDownAs() != null;
        return candidates.stream().filter(located -> {
            UUID askedId = choose.eachOwner() ? located.ownerId() : chooserId;
            UUID controllerId = put.controller() == null || put.controller() instanceof PlayerSubject.OwnersOfCards
                    ? located.ownerId()
                    : put.controller() instanceof PlayerSubject.ItsChooser ? askedId
                    : subjectResolutionService.player(gameData, entry, put, put.controller());
            if (askedId == null || !askedId.equals(controllerId) && !askedId.equals(entry.getControllerId())) {
                return true;
            }
            return !(faceDown
                    ? gameQueryService.isManifestBlockedFromZone(gameData, located.card(), located.zone())
                    : gameQueryService.isCardBlockedFromEnteringFromZone(gameData, located.card(), located.zone())
                    || staysWhereItIs(gameData, put, controllerId, located.card()));
        }).toList();
    }

    /**
     * The later step of {@code entry} that puts the cards this choice chooses onto the battlefield, or {@code null}: a
     * step after another choice (the next mode of the same spell) reads what that one chose.
     */
    private static PutCardsOntoBattlefieldEffect putOfChosen(StackEntry entry) {
        List<CardEffect> effects = entry.getEffectsToResolve();
        for (int next = entry.getResolvingEffectIndex() + 1; next < effects.size(); next++) {
            CardEffect later = effects.get(next);
            if (later instanceof PutCardsOntoBattlefieldEffect put
                    && put.cards().equals(Subjects.cardsThisWay(StepKind.CHOOSE))) {
                return put;
            }
            if (later instanceof ChooseCardEffect) {
                return null;
            }
        }
        return null;
    }

    /**
     * Whether {@code card} remains where it is when {@code put} would put it onto the battlefield face up under
     * {@code controllerId}'s control.
     */
    private boolean staysWhereItIs(GameData gameData, PutCardsOntoBattlefieldEffect put, UUID controllerId, Card card) {
        if (gameQueryService.cantEnterFaceUp(card)) {
            return true;
        }
        return (put.entering() == null || put.entering().host() == null) && controllerId != null
                && auraAttachmentService.hasNothingToEnchant(gameData, card, controllerId);
    }

    /** {@code prompt} with the most cards that may be picked (0 for no limit worth saying) and how many were already. */
    private static String withPickCount(String prompt, int limit, int pickedBefore) {
        List<String> counts = new ArrayList<>();
        if (limit > 0) {
            counts.add("up to " + limit);
        }
        if (pickedBefore > 0) {
            counts.add(pickedBefore + " chosen so far");
        }
        return counts.isEmpty() ? prompt
                : prompt.substring(0, prompt.length() - 1) + " (" + String.join(", ", counts) + ").";
    }

    /**
     * Asks {@code asked} for one of {@code offered} by picking it in their own hand, when every one of them is there;
     * {@code false}, asking nothing, for any other cards.
     */
    private boolean beginHandCardPick(GameData gameData, ChooseCardEffect choose, UUID asked,
                                      List<LocatedCard> offered, String prompt, boolean mayChooseNone) {
        if (!offered.stream().allMatch(located -> located.zone() == Zone.HAND && asked.equals(located.ownerId()))) {
            return false;
        }
        Set<UUID> offeredIds = offered.stream().map(located -> located.card().getId()).collect(Collectors.toSet());
        List<Card> hand = gameData.playerHands.get(asked);
        List<Integer> indices = IntStream.range(0, hand.size())
                .filter(index -> offeredIds.contains(hand.get(index).getId())).boxed().toList();
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.HandCardPick(asked, asked, indices,
                mayChooseNone, GameText.plain(prompt), new CardChoiceContext.ForEffect(choose)));
        return true;
    }

    @Override
    public Epilogue completeCards(GameData gameData, StackEntry entry, Player player, CardEffect effect,
                                  List<Card> cards) {
        gameData.answerCardPicks(cards.stream().map(Card::getId).toList());
        return Epilogue.FINISH;
    }

    /**
     * Whether a nonempty answer {@code chosenIds} has fewer card types among its cards than
     * {@link ChooseCardEffect#minCardTypes} ("with four or more card types among them").
     */
    private boolean tooFewCardTypes(GameData gameData, ChooseCardEffect choose, List<LocatedCard> candidates,
                                    List<UUID> chosenIds) {
        if (choose.minCardTypes() == 0 || chosenIds.isEmpty()) {
            return false;
        }
        List<Card> chosen = candidates.stream().map(LocatedCard::card)
                .filter(card -> chosenIds.contains(card.getId())).toList();
        return gameQueryService.cardTypesAmong(chosen, gameData, null).size() < choose.minCardTypes();
    }

    /**
     * Whether two of the cards an answer {@code chosenIds} chose are alike in what they all have to differ in
     * ({@link ChooseCardEffect#different}).
     */
    private boolean twoAlike(GameData gameData, ChooseCardEffect choose, List<LocatedCard> candidates,
                                    List<UUID> chosenIds) {
        if (choose.different() == null) {
            return false;
        }
        List<LocatedCard> chosen = candidates.stream()
                .filter(located -> chosenIds.contains(located.card().getId())).toList();
        return mostDifferent(gameData, choose, chosen) < chosen.size();
    }

    /** How many of {@code cards} can be chosen together, all different as {@code choose} has them. */
    private int mostDifferent(GameData gameData, ChooseCardEffect choose, List<LocatedCard> cards) {
        return switch (choose.different()) {
            case NAME -> CardNames.mostDifferent(cards.stream().map(located -> CardNames.of(located.card())).toList());
            case MANA_VALUE -> (int) cards.stream().map(located -> gameData.manaValueOf(located.card())).distinct()
                    .count();
            case POWER -> (int) cards.stream()
                    .map(located -> gameQueryService.getEffectiveCardPower(gameData, located.card()))
                    .map(power -> power == null ? 0 : power).distinct().count();
            case CARD_TYPE -> {
                // Each card that fits beside those kept before it is kept: no other order fits more of them.
                List<Card> kept = new ArrayList<>();
                for (LocatedCard located : cards) {
                    kept.add(located.card());
                    if (!gameQueryService.canAssignDistinctCardTypes(gameData, kept, List.of(CardType.values()))) {
                        kept.removeLast();
                    }
                }
                yield kept.size();
            }
        };
    }

    /**
     * One choice of the effect: among {@code owner}'s cards ({@code null} for anyone's), for {@code each} ({@code null}
     * for none), asked of {@code chooserId}.
     */
    private record Choice(UUID owner, ChooseCardEffect.Each each, UUID chooserId) {
    }

    /**
     * The choices made, in order: for each quality ({@link ChooseCardEffect#each()}), or one; for each owner in turn
     * order ({@link ChooseCardEffect#fromEach()}); or by each player among their own cards, or among all of them, in
     * APNAP order (CR 101.4) or from the first chooser {@link ChooseCardEffect#choosers()} names, for each quality.
     */
    private List<Choice> choices(GameData gameData, StackEntry entry, ChooseCardEffect choose,
                                 List<LocatedCard> candidates, UUID chooserId) {
        // A quality the game names as the step resolves is one only while its condition holds.
        List<ChooseCardEffect.Each> qualities = choose.each().isEmpty()
                ? java.util.Collections.singletonList(null)
                : choose.each().stream().filter(quality -> quality.when() == null || conditionEvaluationService.isMet(
                        gameData, quality.when(), ConditionContext.forStackEntry(entry))).toList();
        List<Choice> choices = new ArrayList<>();
        if (choose.fromEach()) {
            ownersInTurnOrder(gameData, candidates).forEach(owner -> choices.add(new Choice(owner, null, chooserId)));
        } else if (choose.choosers() != null) {
            // The players in APNAP order (CR 101.4) or from the first chooser, each choosing among their own cards
            // or among all of them.
            boolean amongAll = choose.choosers().amongAll();
            for (UUID playerId : choose.choosers().first().order(
                    subjectResolutionService.players(gameData, entry, choose, choose.chooser()),
                    gameData.orderedPlayerIds, entry.getControllerId())) {
                qualities.forEach(quality -> choices.add(new Choice(amongAll ? null : playerId, quality, playerId)));
            }
        } else {
            qualities.forEach(quality -> choices.add(new Choice(null, quality, chooserId)));
        }
        return choices;
    }

    /** The owners of {@code candidates}, in turn order: "from each graveyard" is one choice per owner. */
    private static List<UUID> ownersInTurnOrder(GameData gameData, List<LocatedCard> candidates) {
        return gameData.orderedPlayerIds.stream()
                .filter(playerId -> candidates.stream().anyMatch(located -> playerId.equals(located.ownerId())))
                .toList();
    }

    private void chooseAtRandom(GameData gameData, StackEntry entry, ChooseCardEffect choose,
                                List<LocatedCard> candidates, boolean hidden) {
        int wanted = amountEvaluationService.evaluate(gameData, choose.count(),
                AmountContext.forStackEntry(entry, entry.getSourcePermanentSnapshot()));
        List<LocatedCard> drawn = new ArrayList<>(candidates);
        Collections.shuffle(drawn, ThreadLocalRandom.current());
        record(gameData, entry, choose,
                List.copyOf(drawn.subList(0, Math.clamp(wanted, 0, drawn.size()))), null, hidden);
    }

    /**
     * A choice among cards in a hand or library that nothing revealed (CR 400.2), or among cards outside the game: one
     * line for each hand, library or owner chosen from, which names no card and counts none but as the instruction
     * does ("a card", "cards"); the step that moves the cards says what everybody sees.
     */
    private void logHiddenChoice(GameData gameData, ChooseCardEffect choose, List<LocatedCard> chosen) {
        boolean one = choose.each().isEmpty()
                && choose.count() instanceof Fixed fixed && fixed.value() == 1;
        Set<String> lines = new LinkedHashSet<>();
        for (LocatedCard card : chosen) {
            String how = choose.chooser() == null ? " chosen at random." : " chosen.";
            if (card.zone() == Zone.OUTSIDE_GAME) {
                String owner = gameData.playerIdToName.get(card.ownerId());
                lines.add(one ? "A card " + owner + " owns outside the game is" + how
                        : "Cards " + owner + " owns outside the game are" + how);
                continue;
            }
            String where = gameData.playerIdToName.get(card.ownerId()) + "'s "
                    + (card.zone() == Zone.HAND ? "hand" : "library");
            lines.add(one ? "A card in " + where + " is" + how : "Cards in " + where + " are" + how);
        }
        lines.forEach(line -> gameLogService.append(gameData, GameLog.text(line)));
    }

    private boolean matches(GameData gameData, StackEntry entry, LocatedCard located, ChooseCardEffect.Each each) {
        Card judged = gameData.isExiledFaceDown(located.card().getId())
                ? Card.namedRuntimePlaceholder("") : located.card();
        return predicateEvaluationService.matchesCardPredicate(
                judged, each.filter(), entry.getCard().getId(), gameData, located.ownerId());
    }

    private void record(GameData gameData, StackEntry entry, ChooseCardEffect choose, List<LocatedCard> chosen,
                        UUID chooserId, boolean hidden) {
        List<UUID> cardIds = new ArrayList<>();
        List<UUID> ownerIds = new ArrayList<>();
        List<MovedCard> moved = new ArrayList<>();
        for (LocatedCard card : chosen) {
            UUID cardId = card.card().getId();
            cardIds.add(cardId);
            if (card.ownerId() != null && !ownerIds.contains(card.ownerId())) {
                ownerIds.add(card.ownerId());
            }
            moved.add(gameData.boundToStay(new MovedCard(cardId, cardId, card.zone(), card.ownerId())));
        }
        StepOutcome chose = cardIds.isEmpty() ? StepOutcome.NONE
                : StepOutcome.ofObjects(cardIds, ownerIds, moved)
                        .withChoices(choicesByOthers(entry, choose, chosen, chooserId));
        if (choose.joined()) {
            entry.addToStep(StepKind.CHOOSE, chose);
        } else {
            entry.recordStep(StepKind.CHOOSE, chose);
        }
        if (choose.revealed() && !chosen.isEmpty()) {
            entry.recordStep(StepKind.REVEAL, StepOutcome.ofObjects(cardIds, ownerIds, moved));
            reveal(gameData, chooserId, chosen);
            return;
        }
        if (choose.secret()) {
            // "Secretly choose": which card was chosen stays out of the log even where every player sees the cards.
            if (!chosen.isEmpty()) {
                boolean one = choose.each().isEmpty() && choose.count() instanceof Fixed fixed && fixed.value() == 1;
                gameLogService.append(gameData, GameLog.text(gameData.playerIdToName.get(chooserId)
                        + " secretly chooses " + (one ? "a card." : "cards.")));
            }
            return;
        }
        // A card an earlier step put into a hand ("one of the conjured cards", "one of those drafted cards") is as hidden
        // as the hand it is in (CR 400.2): its choice names no card. A card of a hand that step revealed is named, and so
        // is a graveyard card chosen among cards of a hand and a graveyard.
        boolean revealed = choose.cards() instanceof CardSubject.CardsThisWay thisWay
                && thisWay.kind() == StepKind.REVEAL;
        List<LocatedCard> unseen = chosen.stream().filter(card -> switch (card.zone()) {
            case HAND -> !revealed;
            case LIBRARY, OUTSIDE_GAME -> hidden;
            default -> false;
        }).toList();
        if (!choose.showsCardsSeen()) {
            // What is done with a card picked among those looked at says as much of it as the players learn.
            logHiddenChoice(gameData, choose, unseen);
        }
        if (choose.asking().where() == ChooseCardEffect.Asking.Where.WHOLE_LIST) {
            // So does what is done with the cards picked in a list, which are asked for only where there is a choice.
            return;
        }
        for (LocatedCard card : chosen) {
            if (unseen.contains(card)) {
                continue;
            }
            if (choose.chooser() == null) {
                gameLogService.append(gameData, gameData.isExiledFaceDown(card.card().getId())
                        ? GameLog.text("A face-down card in exile is chosen at random.")
                        : GameLog.cardThen(card.card(), " is chosen at random."));
            } else if (choose.choosers() == null || !choose.choosers().amongAll()) {
                // Each player choosing among their own cards chose those they own; one choosing among all of them
                // was named as they chose.
                String playerName = gameData.playerIdToName.get(
                        choose.eachOwner() ? card.ownerId() : chooserId);
                gameLogService.append(gameData, gameData.isExiledFaceDown(card.card().getId())
                        ? GameLog.text(playerName + " chooses a face-down card in exile.")
                        : GameLog.textCardText(playerName + " chooses ", card.card(), "."));
            }
        }
    }

    /**
     * "Reveal a creature card from among them": the chosen cards, of a hand, library or outside the game only their
     * chooser saw, are shown to every player (CR 701.20a), one line naming them.
     */
    private void reveal(GameData gameData, UUID chooserId, List<LocatedCard> chosen) {
        GameLog.Builder line = GameLog.builder().text(gameData.playerIdToName.get(chooserId) + " reveals ");
        for (int i = 0; i < chosen.size(); i++) {
            if (i > 0) {
                line.text(", ");
            }
            line.card(chosen.get(i).card());
        }
        gameLogService.append(gameData, line.text(".").build());
        for (LocatedCard card : chosen) {
            GameEventFact.RevealZone zone = switch (card.zone()) {
                case HAND -> GameEventFact.RevealZone.HAND;
                case OUTSIDE_GAME -> GameEventFact.RevealZone.OUTSIDE_GAME;
                default -> GameEventFact.RevealZone.LIBRARY;
            };
            cardRevealService.revealToAllPlayers(gameData, card.ownerId(), zone, List.of(card.card()));
        }
    }

    /**
     * Who chose each of {@code chosen}, kept on the step only when one was chosen by another player than the effect's
     * controller (a single named chooser, or each player among their own cards), so "that opponent may cast the exiled
     * card" ({@code Subjects.itsChooser()}) names its chooser; none for a random choice, a choice the controller made,
     * or each player choosing among all the cards.
     */
    private static List<StepOutcome.Choice> choicesByOthers(StackEntry entry, ChooseCardEffect choose,
                                                            List<LocatedCard> chosen, UUID chooserId) {
        if (choose.chooser() == null || choose.choosers() != null && choose.choosers().amongAll()) {
            return List.of();
        }
        List<StepOutcome.Choice> choices = new ArrayList<>();
        for (LocatedCard card : chosen) {
            UUID who = choose.eachOwner() ? card.ownerId() : chooserId;
            if (who == null) {
                return List.of();
            }
            choices.add(new StepOutcome.Choice(who, card.card().getId()));
        }
        return choices.stream().allMatch(choice -> choice.chooserId().equals(entry.getControllerId()))
                ? List.of() : choices;
    }

    /**
     * "[Player] chooses [card]." as a player choosing among all the cards answers, so the later choosers know it
     * (CR 101.4b).
     */
    private void logChoice(GameData gameData, UUID chooserId, List<LocatedCard> candidates, List<UUID> cardIds) {
        String playerName = gameData.playerIdToName.get(chooserId);
        candidates.stream()
                .filter(located -> cardIds.contains(located.card().getId()))
                .forEach(located -> gameLogService.append(gameData,
                        GameLog.textCardText(playerName + " chooses ", located.card(), ".")));
    }
}
