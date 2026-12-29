package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.cards.CardCatalog;
import com.github.laxika.magicalvibes.cards.CardPrinting;
import com.github.laxika.magicalvibes.cards.CardSet;
import com.github.laxika.magicalvibes.model.BattlefieldEntryCard;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.MovedCard;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ConjureCardsEffect;
import com.github.laxika.magicalvibes.model.effect.ConjureDestination;
import com.github.laxika.magicalvibes.model.effect.DraftFromSpellbookEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.PlayerDirection;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryBatchSupport;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.exile.ExileService;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.ActionEvents;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.IntStream;

/**
 * Resolves {@link ConjureCardsEffect}: builds the new cards, owned by the player whose zone gets them, puts each into
 * the destination zone, and records {@link StepKind#CONJURE} with each card in the zone it is in afterwards (a
 * replacement may have sent it elsewhere). Each conjuring player's cards are one conjure event, each round of a
 * repeated conjure its own (CR 603.2c). It never prompts, so a later step of the same resolution may read it.
 *
 * <p>Onto the battlefield, every card of the step enters as one entry batch from outside the game, under its owner's
 * control (CR 603.6a), whose choices are asked at the end of the step; the batch adds each permanent to the CONJURE
 * step and to the entry's created permanents as it enters.
 */
@Component
@RequiredArgsConstructor
public class ConjureCardsEffectHandler implements NormalEffectHandlerBean {

    private final CardCatalog cardCatalog;
    private final SubjectResolutionService subjectResolutionService;
    private final AmountEvaluationService amountEvaluationService;
    private final GraveyardService graveyardService;
    private final ExileService exileService;
    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final BattlefieldEntryService battlefieldEntryService;
    private final BattlefieldEntryBatchSupport battlefieldEntryBatchSupport;
    private final Map<TypeAndManaValue, List<CardPrinting>> printingsByTypeAndManaValue = new ConcurrentHashMap<>();

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ConjureCardsEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var conjure = (ConjureCardsEffect) effect;
        int count = Math.max(0, amountEvaluationService.evaluate(
                gameData, conjure.count(), AmountContext.forStackEntry(entry, null)));
        List<UUID> owners = subjectResolutionService.players(gameData, entry, conjure, conjure.owners());
        boolean battlefield = conjure.destination().zone() == Zone.BATTLEFIELD;
        if (battlefield) {
            entry.recordStep(StepKind.CONJURE, StepOutcome.NONE);
        }
        boolean tapped = conjure.destination().tapped();
        var enteringAs = conjure.entering() == null ? null : conjure.entering().withCounterCount(
                conjure.entering().counter() == null ? 0 : Math.max(0, amountEvaluationService.evaluate(
                        gameData, conjure.entering().counters(), AmountContext.forStackEntry(entry, null))));

        List<UUID> cardIds = new ArrayList<>();
        List<MovedCard> moved = new ArrayList<>();
        List<UUID> round = owners;
        while (!round.isEmpty()) {
            Map<UUID, Integer> conjuredBy = new LinkedHashMap<>();
            List<UUID> again = new ArrayList<>();
            List<BattlefieldEntryCard> entering = new ArrayList<>();
            List<Runnable> logs = new ArrayList<>();
            for (UUID ownerId : round) {
                UUID conjurerId = conjure.ownersConjure() ? ownerId : entry.getControllerId();
                int handBefore = handSize(gameData, ownerId);
                List<Group> groups = groups(gameData, entry, conjure, count, conjurerId);
                List<Card> made = new ArrayList<>();
                for (Group group : groups) {
                    for (Card card : group.cards()) {
                        card.setOwnerId(ownerId);
                        card.setConjured(!conjure.draft());
                        conjure.abilities().forEach(card::addAbility);
                        card.freeze();
                        made.add(card);
                    }
                }
                if (battlefield) {
                    for (Card card : made) {
                        UUID controllerId = battlefieldEntryService.resolveEnteringController(
                                gameData, ownerId, new Permanent(card, Zone.OUTSIDE_GAME));
                        var member = new BattlefieldEntryCard(controllerId, ownerId, card, Zone.OUTSIDE_GAME, null)
                                .withTapped(tapped).recordingConjure();
                        entering.add(enteringAs == null ? member : member.withEntering(enteringAs));
                    }
                    groups.forEach(group -> logs.add(
                            () -> log(gameData, conjurerId, ownerId, group, conjure)));
                } else {
                    put(gameData, entry, ownerId, made, conjure.destination());
                    for (Card card : made) {
                        Zone zone = zoneOf(gameData, card);
                        if (zone != null) {
                            cardIds.add(card.getId());
                            moved.add(new MovedCard(card.getId(), card.getId(), zone, ownerId));
                        }
                    }
                    groups.forEach(group -> log(gameData, conjurerId, ownerId, group, conjure));
                }
                if (!conjure.draft()) {
                    conjuredBy.merge(conjurerId, made.size(), Integer::sum);
                }
                if (conjure.repeatWhileHandSmallerThan() != null && handSize(gameData, ownerId) > handBefore
                        && handSize(gameData, ownerId) < amountEvaluationService.evaluate(gameData,
                        conjure.repeatWhileHandSmallerThan(), AmountContext.forStackEntry(entry, null))) {
                    // "Then if you have fewer cards in hand than N, repeat this process."
                    again.add(ownerId);
                }
            }
            logs.forEach(Runnable::run);
            if (!entering.isEmpty()) {
                battlefieldEntryBatchSupport.begin(gameData, entering);
            }
            conjuredBy.forEach((playerId, made) -> ActionEvents.conjured(gameData, playerId, made));
            round = again;
        }
        if (battlefield) {
            return;
        }
        List<UUID> players = moved.stream().map(MovedCard::ownerId).distinct().toList();
        entry.recordStep(StepKind.CONJURE, cardIds.isEmpty() ? StepOutcome.NONE
                : StepOutcome.ofObjects(cardIds, players, moved));
    }

    private static int handSize(GameData gameData, UUID playerId) {
        return gameData.playerHands.getOrDefault(playerId, List.of()).size();
    }

    /**
     * The new cards, by original: each random pick on its own, the duplicates of one original together.
     *
     * @param original the card duplicated, or {@code null} for a random pick
     * @param named    whether the log may name the cards: the original was public, or the printing is the only one
     * @param ofSpell  whether the original is a spell on the stack
     */
    private record Group(Card original, List<Card> cards, boolean named, boolean ofSpell) {
    }

    /** The implemented printings of a type and mana value are looked up once for each pair. */
    private record TypeAndManaValue(CardType type, int manaValue) {
    }

    private List<Group> groups(GameData gameData, StackEntry entry, ConjureCardsEffect conjure, int count,
                               UUID conjurerId) {
        List<Group> groups = new ArrayList<>();
        switch (conjure.cards()) {
            case ConjureCardsEffect.AtRandomFrom random -> {
                List<DraftFromSpellbookEffect.SpellbookCard> implemented = random.printings().stream()
                        .filter(this::isImplemented)
                        .toList();
                if (implemented.isEmpty()) {
                    return groups;
                }
                // A card the text names (one printing) may be named; the cards of one printing are one line. A
                // drafted card was chosen in secret, so the text doesn't name it.
                boolean named = implemented.size() == 1 && !conjure.draft();
                List<Card> picks = new ArrayList<>(count);
                for (int i = 0; i < count; i++) {
                    var printing = gameData.random.pick(implemented);
                    Card card = cardCatalog.findByCollectorNumber(
                            CardSet.findByCode(printing.setCode()), printing.collectorNumber()).createCard();
                    card.setConjured(true);
                    if (named) {
                        picks.add(card);
                    } else {
                        groups.add(new Group(null, List.of(card), false, false));
                    }
                }
                if (!picks.isEmpty()) {
                    groups.add(new Group(null, picks, true, false));
                }
            }
            case ConjureCardsEffect.AtRandomWithManaValue random -> groups.addAll(randomPicks(gameData, random.type(),
                    amountEvaluationService.evaluate(gameData, random.manaValue(),
                            AmountContext.forStackEntry(entry, null)), count));
            case ConjureCardsEffect.AtRandomWithEachManaValueUpTo random -> {
                int highest = amountEvaluationService.evaluate(gameData, random.highest(),
                        AmountContext.forStackEntry(entry, null));
                for (int manaValue = 1; manaValue <= highest; manaValue++) {
                    groups.addAll(randomPicks(gameData, random.type(), manaValue, count));
                }
            }
            case ConjureCardsEffect.AtRandomFromLibrary random -> {
                // "Each of seven random cards": different cards, as many as the library has (CR 609.3).
                List<Card> library = gameData.playerDecks.getOrDefault(
                        libraryOwner(gameData, conjurerId, random.seat()), List.of());
                List<Card> made = gameData.random.pickSome(library, count).stream()
                        .map(Card::createConjuredCopy)
                        .toList();
                if (!made.isEmpty()) {
                    groups.add(new Group(null, new ArrayList<>(made), false, false));
                }
            }
            case ConjureCardsEffect.EachOf each -> {
                // The text names each printing, so each one's cards may be named, together on one line.
                for (ConjureCardsEffect.EachOf.Printing part : each.printings()) {
                    if (!isImplemented(part.printing())) {
                        continue;
                    }
                    int cards = Math.max(0, amountEvaluationService.evaluate(gameData, part.count(),
                            AmountContext.forStackEntry(entry, null))) * count;
                    List<Card> made = new ArrayList<>(cards);
                    for (int i = 0; i < cards; i++) {
                        Card card = cardCatalog.findByCollectorNumber(CardSet.findByCode(part.printing().setCode()),
                                part.printing().collectorNumber()).createCard();
                        card.setConjured(true);
                        made.add(card);
                    }
                    if (!made.isEmpty()) {
                        groups.add(new Group(null, made, true, false));
                    }
                }
            }
            case ConjureCardsEffect.DuplicatesOf of -> {
                boolean ofSpell = of.of() instanceof PermanentSubject.TargetSpell
                        || of.of() instanceof PermanentSubject.TriggeringSpell;
                for (Card original : subjectResolutionService.cardsToDuplicate(gameData, entry, conjure, of.of())) {
                    groups.add(new Group(original, duplicates(original, count), true, ofSpell));
                }
            }
            case ConjureCardsEffect.DuplicatesOfCards of -> {
                for (var located : subjectResolutionService.cardsToDuplicate(gameData, entry, conjure, of.of())) {
                    Card original = located.card();
                    ExiledCardEntry exiled = located.zone() == Zone.EXILE ? gameData.findExiledCard(original.getId())
                            : null;
                    // A card chosen from outside the game, which is no zone (CR 400.11), is shown to no one.
                    boolean named = !of.secret() && located.zone() != Zone.HAND && located.zone() != Zone.LIBRARY
                            && located.zone() != Zone.OUTSIDE_GAME && (exiled == null || !exiled.faceDown());
                    groups.add(new Group(original, duplicates(original, count), named, false));
                }
            }
        }
        return groups;
    }

    /** {@code count} random picks among the implemented cards of a type and mana value, none when there is no such card. */
    private List<Group> randomPicks(GameData gameData, CardType type, int manaValue, int count) {
        List<CardPrinting> printings = printingsByTypeAndManaValue.computeIfAbsent(
                new TypeAndManaValue(type, manaValue), key -> cardCatalog.findPrintings(oracle ->
                        oracle.hasType(key.type()) && oracle.manaValue() == key.manaValue()));
        List<Group> picks = new ArrayList<>();
        for (int i = 0; i < count && !printings.isEmpty(); i++) {
            Card card = gameData.random.pick(printings).createCard();
            card.setConjured(true);
            picks.add(new Group(null, List.of(card), false, false));
        }
        return picks;
    }

    /** The player seated to {@code conjurerId}'s {@code seat} in turn order, or the conjurer for {@code null}. */
    private static UUID libraryOwner(GameData gameData, UUID conjurerId, PlayerDirection seat) {
        int index = gameData.orderedPlayerIds.indexOf(conjurerId);
        if (seat == null || index < 0) {
            return conjurerId;
        }
        return gameData.orderedPlayerIds.get(Math.floorMod(index + seat.turnOrderOffset(),
                gameData.orderedPlayerIds.size()));
    }

    private static List<Card> duplicates(Card original, int count) {
        List<Card> duplicates = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            duplicates.add(original.createConjuredCopy());
        }
        return duplicates;
    }

    private boolean isImplemented(DraftFromSpellbookEffect.SpellbookCard printing) {
        CardSet set = CardSet.findByCode(printing.setCode());
        return set != null && cardCatalog.getPrintings(set).stream()
                .anyMatch(candidate -> candidate.collectorNumber().equals(printing.collectorNumber()));
    }

    /**
     * Puts {@code cards} into {@code ownerId}'s zone. Into a library the cards of one step go together: each to a
     * position of its own among the top cards when that is at random (each ends among them), the cards already there
     * keeping their order.
     */
    private void put(GameData gameData, StackEntry entry, UUID ownerId, List<Card> cards,
                     ConjureDestination destination) {
        if (cards.isEmpty()) {
            return;
        }
        switch (destination.zone()) {
            case HAND -> cards.forEach(card -> gameData.addCardToHand(ownerId, card));
            case GRAVEYARD -> cards.forEach(card -> graveyardService.addCardToGraveyard(gameData, ownerId, card));
            case EXILE -> cards.forEach(card -> {
                if (destination.faceDown()) {
                    exileService.exileCardFaceDown(gameData, ownerId, card,
                            destination.exiledWithSource() ? entry.getSourcePermanentId() : null);
                } else if (destination.exiledWithSource() && entry.getSourcePermanentId() != null) {
                    exileService.exileCard(gameData, ownerId, card, entry.getSourcePermanentId());
                } else {
                    exileService.exileCard(gameData, ownerId, card);
                }
            });
            case LIBRARY -> {
                List<Card> library = gameData.playerDecks.get(ownerId);
                if (library == null) {
                    return;
                }
                if (!destination.libraryAtRandom()) {
                    for (Card card : cards) {
                        library.add(Math.min(destination.libraryTopCards() - 1, library.size()), card);
                    }
                    return;
                }
                int slots = (int) Math.min(destination.libraryTopCards(), (long) library.size() + cards.size());
                List<Integer> positions = IntStream.range(0, slots).boxed().toList();
                List<Integer> chosen = gameData.random.pickSome(positions, cards.size());
                Collections.sort(chosen);
                for (int i = 0; i < cards.size(); i++) {
                    library.add(chosen.get(i), cards.get(i));
                }
            }
            default -> throw new IllegalStateException("Not a conjure destination: " + destination.zone());
        }
    }

    /** The zone {@code card} is in, or {@code null} when it is in none a card subject names. */
    private Zone zoneOf(GameData gameData, Card card) {
        if (gameQueryService.findCardInGraveyardById(gameData, card.getId()) != null) {
            return Zone.GRAVEYARD;
        }
        if (gameData.findExiledCard(card.getId()) != null) {
            return Zone.EXILE;
        }
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (gameData.playerDecks.getOrDefault(playerId, List.of()).contains(card)) {
                return Zone.LIBRARY;
            }
            if (gameData.playerHands.getOrDefault(playerId, List.of()).contains(card)) {
                return Zone.HAND;
            }
        }
        return null;
    }

    /**
     * One line per original, per random pick, or per named printing; a drafted card is put there, not conjured. A card is named where it goes to a public zone,
     * where it was public already, or where the text names it (CR 400.2); a library's position is not logged.
     */
    private void log(GameData gameData, UUID conjurerId, UUID ownerId, Group group, ConjureCardsEffect conjure) {
        if (group.cards().isEmpty()) {
            return;
        }
        ConjureDestination destination = conjure.destination();
        String verb = conjure.draft() ? " puts " : " conjures ";
        String playerName = gameData.playerIdToName.get(conjurerId);
        String whose = ownerId.equals(conjurerId) ? "their" : gameData.playerIdToName.get(ownerId) + "'s";
        String where = switch (destination.zone()) {
            case HAND -> " into " + whose + " hand.";
            case GRAVEYARD -> " into " + whose + " graveyard.";
            case LIBRARY -> " into " + whose + " library.";
            case BATTLEFIELD -> " onto the battlefield.";
            default -> destination.faceDown() ? " into exile face down." : " into exile.";
        };
        boolean publicZone = destination.zone() != Zone.LIBRARY && destination.zone() != Zone.HAND
                && !destination.faceDown();
        int size = group.cards().size();
        Card shown = group.original() != null ? group.original() : group.cards().getFirst();
        if (!publicZone && !group.named()) {
            gameLogService.append(gameData, destination.zone() == Zone.HAND && ownerId.equals(conjurerId)
                    && !conjure.draft()
                    ? GameLog.conjuresIntoHand(playerName, size)
                    : GameLog.text(playerName + verb + (size == 1 ? "a card" : size + " cards") + where));
            return;
        }
        String lead = playerName + verb + (group.original() != null
                ? size == 1 ? "a duplicate of " : size + " duplicates of "
                : size == 1 ? "" : size + " cards named ");
        GameLog.Builder line = GameLog.builder().text(lead);
        if (shown.getName() == null || shown.getName().isEmpty()) {
            // A nameless original is a face-down permanent's or spell's copiable values (CR 708.2a).
            line.text(group.original() == null
                    ? shown.isToken() ? Permanent.NAMELESS_TOKEN : Permanent.NAMELESS_PERMANENT
                    : group.ofSpell() ? StackEntry.FACE_DOWN_SPELL : Permanent.FACE_DOWN_PERMANENT);
        } else {
            line.card(shown);
        }
        gameLogService.append(gameData, line.text(where).build());
    }
}
