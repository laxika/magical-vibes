package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.LibrarySearchFollowUp;
import com.github.laxika.magicalvibes.model.LibrarySearchParams;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.SearchZonesForCardNamedToBattlefieldEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.aura.AuraAttachmentService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Resolves {@link SearchZonesForCardNamedToBattlefieldEffect}. "Graveyard, hand, and library ..., then shuffle"
 * (Kassandra, Eagle Bearer) always searches, and so begins, the library: a prevented one still shuffles and the other
 * zones are still searched. "And/or library ... If you search your library this way, shuffle" (Arachnus Spinner,
 * Agency Outfitter) offers the library only while it can be searched; a library chosen is searched and shuffled
 * whatever it finds, one not chosen is neither.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class SearchZonesForCardNamedToBattlefieldEffectHandler implements NormalEffectHandlerBean {

    private final GameLogService gameLogService;
    private final GraveyardService graveyardService;
    private final GraveyardReturnSupport graveyardReturnSupport;
    private final AuraAttachmentService auraAttachmentService;
    private final BattlefieldEntryService battlefieldEntryService;
    private final LibrarySearchSupport librarySearchSupport;
    private final GameQueryService gameQueryService;
    private final EquipSupport equipSupport;
    private final ChooseOneEffectHandler chooseOneEffectHandler;
    private final com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry interactionHandlerRegistry;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return SearchZonesForCardNamedToBattlefieldEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var search = (SearchZonesForCardNamedToBattlefieldEffect) effect;
        if (!search.additionalCardNames().isEmpty()) {
            resolveMultipleNames(gameData, entry, search);
        } else {
            doResolve(gameData, entry, search);
        }
    }

    /** Whether the card is one of that name that can be put onto the battlefield from {@code zone}. */
    private boolean findable(GameData gameData, Card card, String cardName, Zone zone) {
        return cardName.equals(card.getName()) && canEnter(gameData, card, zone);
    }

    private boolean canEnter(GameData gameData, Card card, Zone zone) {
        return !gameQueryService.isCardBlockedFromEnteringFromZone(gameData, card, zone);
    }

    private void doResolve(GameData gameData, StackEntry entry,
                           SearchZonesForCardNamedToBattlefieldEffect effect) {
        UUID controllerId = entry.getControllerId();
        String playerName = gameData.playerIdToName.get(controllerId);
        String cardName = effect.cardName();

        // For the attach variant the host is a true target: an illegal one on resolution fizzles the
        // whole ability, so no zone is searched at all.
        Permanent host = null;
        if (effect.attachToTarget()) {
            host = entry.getTargetId() == null ? null : gameQueryService.findPermanentById(gameData, entry.getTargetId());
            if (host == null || !gameQueryService.isCreature(gameData, host)) {
                log.info("Game {} - {}'s search fizzles, no legal creature to attach to", gameData.id, cardName);
                return;
            }
        }

        // "Graveyard and/or library": a library that can't be searched isn't offered (CR 608.2d), so only the graveyard
        // is searched and nothing is shuffled.
        if (effect.attachToTarget() && effect.selectedZones().isEmpty()
                && !librarySearchSupport.maySearch(gameData, controllerId, controllerId)) {
            effect = new SearchZonesForCardNamedToBattlefieldEffect(cardName, false, true, List.of(),
                    Set.of(Zone.GRAVEYARD));
        }

        // Graveyard first (a public zone). A match is taken automatically — no interactive pick.
        if (effect.attachToTarget() && effect.selectedZones().isEmpty()) {
            var options = List.of(
                    new ChooseOneEffect.ChooseOneOption("Search your graveyard",
                            new SearchZonesForCardNamedToBattlefieldEffect(cardName, false, true,
                                    List.of(), Set.of(Zone.GRAVEYARD))),
                    new ChooseOneEffect.ChooseOneOption("Search your library",
                            new SearchZonesForCardNamedToBattlefieldEffect(cardName, false, true,
                                    List.of(), Set.of(Zone.LIBRARY))),
                    new ChooseOneEffect.ChooseOneOption("Search your graveyard and library",
                            new SearchZonesForCardNamedToBattlefieldEffect(cardName, false, true,
                                    List.of(), Set.of(Zone.GRAVEYARD, Zone.LIBRARY))));
            chooseOneEffectHandler.resolve(gameData, entry, new ChooseOneEffect(options));
            return;
        }

        if (!effect.attachToTarget() && effect.includeHand() && effect.alwaysShuffle()
                && effect.selectedZones().isEmpty()) {
            searchEveryZone(gameData, controllerId, effect);
            return;
        }

        // Hand-including wording ("graveyard, hand, and/or library") lets the controller pick the zone when
        // matches sit in several of them. Each option searches one zone, which covers every outcome.
        if (!effect.attachToTarget() && effect.includeHand() && effect.selectedZones().isEmpty()) {
            List<ChooseOneEffect.ChooseOneOption> options = new java.util.ArrayList<>();
            if (gameData.playerGraveyards.get(controllerId).stream()
                    .anyMatch(card -> findable(gameData, card, cardName, Zone.GRAVEYARD))) {
                options.add(new ChooseOneEffect.ChooseOneOption("Search your graveyard",
                        new SearchZonesForCardNamedToBattlefieldEffect(cardName, true, false,
                                List.of(), Set.of(Zone.GRAVEYARD))));
            }
            if (gameData.playerHands.get(controllerId).stream()
                    .anyMatch(card -> findable(gameData, card, cardName, Zone.HAND))) {
                options.add(new ChooseOneEffect.ChooseOneOption("Search your hand",
                        new SearchZonesForCardNamedToBattlefieldEffect(cardName, true, false,
                                List.of(), Set.of(Zone.HAND))));
            }
            if (gameData.playerDecks.get(controllerId).stream()
                    .anyMatch(card -> findable(gameData, card, cardName, Zone.LIBRARY))) {
                options.add(new ChooseOneEffect.ChooseOneOption("Search your library",
                        new SearchZonesForCardNamedToBattlefieldEffect(cardName, true, false,
                                List.of(), Set.of(Zone.LIBRARY))));
            }
            if (options.size() > 1) {
                chooseOneEffectHandler.resolve(gameData, entry, new ChooseOneEffect(options));
                return;
            }
        }

        boolean searchGraveyard = effect.selectedZones().isEmpty() || effect.selectedZones().contains(Zone.GRAVEYARD);
        boolean searchLibrary = effect.selectedZones().isEmpty() || effect.selectedZones().contains(Zone.LIBRARY);
        boolean searchHand = effect.includeHand()
                && (effect.selectedZones().isEmpty() || effect.selectedZones().contains(Zone.HAND));
        if (effect.attachToTarget() && searchGraveyard && searchLibrary) {
            List<Card> matches = new java.util.ArrayList<>(gameData.playerGraveyards.get(controllerId).stream()
                    .filter(card -> findable(gameData, card, cardName, Zone.GRAVEYARD)).toList());
            // A card in the graveyard, a public zone, must be found; only the library's may be left (CR 701.23b).
            boolean canFailToFind = matches.isEmpty();
            librarySearchSupport.performLibrarySearch(gameData, controllerId,
                    card -> findable(gameData, card, cardName, Zone.LIBRARY), "cards named " + cardName,
                    "Find a card named " + cardName + " in your graveyard or library.", false, true,
                    LibrarySearchDestination.BATTLEFIELD_ATTACHED_TO_PERMANENT,
                    LibrarySearchFollowUp.NONE, host.getId());
            var pending = gameData.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
            if (pending != null) {
                matches.addAll(pending.params().cards());
                gameData.interaction.beginInteraction(new PendingInteraction.LibrarySearch(
                        pending.params().withCards(matches).withCanFailToFind(canFailToFind),
                        pending.messagePrompt(), canFailToFind));
                return;
            }
            searchLibrary = false;
        }

        List<Card> graveyard = searchGraveyard ? gameData.playerGraveyards.get(controllerId) : null;
        if (graveyard != null) {
            Optional<Card> graveyardMatch = graveyard.stream()
                    .filter(card -> findable(gameData, card, cardName, Zone.GRAVEYARD))
                    .findFirst();
            if (graveyardMatch.isPresent()) {
                Card found = graveyardMatch.get();
                if (host != null && found.isAura()
                        && !auraAttachmentService.canEnchant(gameData, found, controllerId, host)) {
                    gameLogService.append(gameData, GameLog.textCardText(playerName + " finds ", found,
                            ", but it can't enchant that permanent, so it remains where it is."));
                    return;
                }
                graveyard.remove(found);
                graveyardService.notifyCardsLeftGraveyard(gameData, controllerId, found);
                if (host == null) {
                    graveyardReturnSupport.putCardOntoBattlefield(gameData, controllerId, found);
                } else {
                    Permanent attached = new Permanent(found, com.github.laxika.magicalvibes.model.Zone.GRAVEYARD);
                    attached.setAttachedTo(host.getId());
                    battlefieldEntryService.putPermanentOntoBattlefield(gameData, controllerId, attached);
                    equipSupport.notifyEquipmentAttached(gameData, attached, null);
                    battlefieldEntryService.processEntry(gameData, attached);
                    gameLogService.append(gameData, GameLog.builder()
                            .card(found)
                            .text(" enters the battlefield attached to ")
                            .card(host.getCard())
                            .text(".")
                            .build());
                }
                log.info("Game {} - {} finds {} in graveyard", gameData.id, playerName, cardName);
                return;
            }
        }

        // Hand (a hidden zone the controller already sees). A match is also taken automatically.
        List<Card> hand = searchHand ? gameData.playerHands.get(controllerId) : null;
        if (hand != null) {
            Optional<Card> handMatch = hand.stream()
                    .filter(card -> findable(gameData, card, cardName, Zone.HAND))
                    .findFirst();
            if (handMatch.isPresent()) {
                Card found = handMatch.get();
                hand.remove(found);
                Set<CardType> enterTappedTypes = battlefieldEntryService.snapshotEnterTappedTypes(gameData);
                Permanent permanent = new Permanent(found, Zone.HAND);
                battlefieldEntryService.putPermanentOntoBattlefield(gameData, controllerId, permanent, enterTappedTypes);
                gameLogService.append(gameData, GameLog.textCardText(
                        playerName + " reveals ", found, " from their hand and puts it onto the battlefield."));
                graveyardReturnSupport.handleCreatureEtbAndLegendRule(gameData, controllerId, permanent, found);
                log.info("Game {} - {} finds {} in hand", gameData.id, playerName, cardName);
                return;
            }
        }

        // Library last — interactive pick with a shuffle afterwards ("If you search your library
        // this way, shuffle"). Handles Leonin Arbiter, an empty library, and no matches internally.
        if (!searchLibrary) return;
        GameText.Builder prompt = GameText.builder()
                .text("Search your library for a card named " + cardName + " and put it onto the battlefield");
        if (host == null) {
            prompt.text(".");
        } else {
            prompt.text(" attached to ").ref(FaceDownVisibility.ref(gameData, host)).text(".");
        }
        librarySearchSupport.performLibrarySearch(
                gameData,
                controllerId,
                card -> findable(gameData, card, cardName, Zone.LIBRARY),
                "cards named " + cardName,
                prompt.build(),
                false,
                true,
                host == null ? LibrarySearchDestination.BATTLEFIELD
                        : LibrarySearchDestination.BATTLEFIELD_ATTACHED_TO_PERMANENT,
                LibrarySearchFollowUp.NONE,
                host == null ? null : host.getId(),
                null,
                true);
    }
    /**
     * "Search your graveyard, hand, and library for a card named X, put it onto the battlefield, then shuffle"
     * (Kassandra, Eagle Bearer). The library is searched whatever is found, so its search begins first and is recorded
     * once; a prevented one shuffles there and the graveyard and hand are still searched (the Leonin Arbiter rulings).
     * A lone graveyard match is taken; otherwise every match is offered in one pick. The hand and the library are
     * hidden zones, so the controller may find nothing in them, but a card in the graveyard (a public zone) must be
     * found, so declining is only possible without a graveyard match (CR 701.23b). A searched library is shuffled once,
     * whatever is found.
     */
    private void searchEveryZone(GameData gameData, UUID controllerId,
                                 SearchZonesForCardNamedToBattlefieldEffect effect) {
        String cardName = effect.cardName();
        String playerName = gameData.playerIdToName.get(controllerId);
        LibrarySearchSupport.BegunSearch begun = librarySearchSupport.beginSearch(gameData, controllerId, true);
        List<Card> graveyardMatches = gameData.playerGraveyards.getOrDefault(controllerId, List.of()).stream()
                .filter(card -> findable(gameData, card, cardName, Zone.GRAVEYARD)).toList();
        List<Card> handMatches = gameData.playerHands.getOrDefault(controllerId, List.of()).stream()
                .filter(card -> findable(gameData, card, cardName, Zone.HAND)).toList();
        List<Card> libraryMatches = begun == null ? List.of() : begun.searchableCards(gameData).stream()
                .filter(card -> findable(gameData, card, cardName, Zone.LIBRARY)).toList();

        if (handMatches.isEmpty() && libraryMatches.isEmpty()) {
            if (!graveyardMatches.isEmpty()) {
                Card found = graveyardMatches.getFirst();
                gameData.playerGraveyards.get(controllerId).remove(found);
                graveyardService.notifyCardsLeftGraveyard(gameData, controllerId, found);
                graveyardReturnSupport.putCardOntoBattlefield(gameData, controllerId, found);
                log.info("Game {} - {} finds {} in graveyard", gameData.id, playerName, cardName);
            }
            if (begun != null) {
                librarySearchSupport.endSearch(gameData, begun, true, graveyardMatches.isEmpty()
                        ? playerName + " finds no card named " + cardName + ". Library is shuffled."
                        : playerName + "'s library is shuffled.");
            }
            return;
        }

        List<Card> options = new java.util.ArrayList<>(graveyardMatches);
        options.addAll(handMatches);
        options.addAll(libraryMatches);
        String prompt = "Find a card named " + cardName + " in your graveyard, hand, or library.";
        LibrarySearchParams params = LibrarySearchParams.builder(controllerId, options)
                .reveals(true)
                .canFailToFind(graveyardMatches.isEmpty())
                .prompt(prompt)
                .destination(LibrarySearchDestination.BATTLEFIELD)
                .shuffleAfterSelection(begun != null)
                .build();
        if (begun != null) {
            librarySearchSupport.sendLibrarySearchToPlayer(gameData, begun, params, prompt,
                    graveyardMatches.isEmpty());
        } else {
            // The library wasn't searched (and has been shuffled): the pick is among the graveyard's and hand's cards.
            interactionHandlerRegistry.begin(gameData,
                    new PendingInteraction.LibrarySearch(params, prompt, graveyardMatches.isEmpty()));
        }
    }

    /**
     * "Search your graveyard, hand and/or library for a card named X and/or a card named Y and put them onto the
     * battlefield. If you search your library this way, shuffle" (Agency Outfitter): the player first chooses whether
     * the library is searched (CR 701.23a), then picks up to one card of each name from the zones searched, any of them
     * left unfound (a "you may" search; CR 701.23b). A searched library is recorded and shuffled whatever is found.
     */
    private void resolveMultipleNames(GameData gameData, StackEntry entry,
                                      SearchZonesForCardNamedToBattlefieldEffect effect) {
        UUID controllerId = entry.getControllerId();
        List<String> names = new java.util.ArrayList<>();
        names.add(effect.cardName());
        names.addAll(effect.additionalCardNames());
        java.util.function.Predicate<Card> named = card -> names.contains(card.getName());
        // "And/or": a library that can't be searched isn't offered, nor shuffled (CR 608.2d); one that can is begun when
        // the player chooses it.
        boolean librarySearchAllowed = librarySearchSupport.maySearch(gameData, controllerId, controllerId);
        List<Card> graveyardMatches = gameData.playerGraveyards.getOrDefault(controllerId, List.of()).stream()
                .filter(named)
                .filter(card -> canEnter(gameData, card, Zone.GRAVEYARD))
                .toList();
        List<Card> handMatches = effect.includeHand()
                ? gameData.playerHands.getOrDefault(controllerId, List.of()).stream().filter(named)
                .filter(card -> canEnter(gameData, card, Zone.HAND)).toList()
                : List.of();
        List<Card> libraryMatches = List.of();
        List<Card> deck = gameData.playerDecks.get(controllerId);
        if (librarySearchAllowed && deck != null) {
            int topLimit = librarySearchSupport.opponentSearchTopCardsLimit(gameData, controllerId);
            libraryMatches = deck.stream().limit(Math.min(topLimit, deck.size())).filter(named)
                    .filter(card -> canEnter(gameData, card, Zone.LIBRARY)).toList();
        }
        List<Card> pool = new java.util.ArrayList<>(libraryMatches);
        pool.addAll(graveyardMatches);
        pool.addAll(handMatches);
        String label = String.join(" or ", names);
        PendingInteraction.SearchLibraryAndOrGraveyardChoice choice =
                new PendingInteraction.SearchLibraryAndOrGraveyardChoice(
                        controllerId, pool, new java.util.HashSet<>(libraryMatches.stream().map(Card::getId).toList()),
                        new java.util.HashSet<>(handMatches.stream().map(Card::getId).toList()), Set.of(),
                        librarySearchAllowed, label, LibrarySearchDestination.BATTLEFIELD, null, null, 0,
                        names.size(), false, true,
                        librarySearchAllowed ? librarySearchSupport.oppositionAgentControllerId(gameData, controllerId)
                                : null,
                        Set.of(), true, true);
        if (librarySearchAllowed) {
            Set<Zone> otherZones = effect.includeHand() ? Set.of(Zone.GRAVEYARD, Zone.HAND) : Set.of(Zone.GRAVEYARD);
            interactionHandlerRegistry.begin(gameData, new PendingInteraction.AndOrSearchZonesChoice(choice,
                    otherZones));
            return;
        }
        if (!pool.isEmpty()) {
            interactionHandlerRegistry.begin(gameData, choice);
        }
    }
}
