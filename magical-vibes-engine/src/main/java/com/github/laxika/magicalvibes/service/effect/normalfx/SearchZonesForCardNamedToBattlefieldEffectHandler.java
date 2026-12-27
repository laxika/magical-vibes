package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.LibrarySearchFollowUp;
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
 * Resolves {@link SearchZonesForCardNamedToBattlefieldEffect}. "And/or library ... If you search your library this way,
 * shuffle" (Arachnus Spinner, Agency Outfitter) offers the library only while it can be searched; a library chosen is
 * searched and shuffled whatever it finds, one not chosen is neither.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class SearchZonesForCardNamedToBattlefieldEffectHandler implements NormalEffectHandlerBean {

    private final GameLogService gameLogService;
    private final GraveyardService graveyardService;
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
        if (search.attachToTarget()) {
            findOneToAttach(gameData, entry, search);
        } else {
            findOneOfEach(gameData, entry, search);
        }
    }

    /** Whether the card is one of that name that can be put onto the battlefield from {@code zone}. */
    private boolean findable(GameData gameData, Card card, String cardName, Zone zone) {
        return card.hasName(cardName) && canEnter(gameData, card, zone);
    }

    private boolean canEnter(GameData gameData, Card card, Zone zone) {
        return !gameQueryService.isCardBlockedFromEnteringFromZone(gameData, card, zone);
    }

    private void findOneToAttach(GameData gameData, StackEntry entry,
                                 SearchZonesForCardNamedToBattlefieldEffect effect) {
        UUID controllerId = entry.getControllerId();
        String playerName = gameData.playerIdToName.get(controllerId);
        String cardName = effect.cardNames().getFirst();

        // For the attach variant the host is a true target: an illegal one on resolution fizzles the
        // whole ability, so no zone is searched at all.
        Permanent host = entry.getTargetId() == null ? null
                : gameQueryService.findPermanentById(gameData, entry.getTargetId());
        if (host == null || !gameQueryService.isCreature(gameData, host)) {
            log.info("Game {} - {}'s search fizzles, no legal creature to attach to", gameData.id, cardName);
            return;
        }

        // "Graveyard and/or library": a library that can't be searched isn't offered (CR 608.2d), so only the graveyard
        // is searched and nothing is shuffled.
        if (effect.selectedZones().isEmpty()
                && !librarySearchSupport.maySearch(gameData, controllerId, controllerId)) {
            effect = effect.in(Zone.GRAVEYARD);
        }

        if (effect.selectedZones().isEmpty()) {
            chooseOneEffectHandler.resolve(gameData, entry, new ChooseOneEffect(List.of(
                    new ChooseOneEffect.ChooseOneOption("Search your graveyard", effect.in(Zone.GRAVEYARD)),
                    new ChooseOneEffect.ChooseOneOption("Search your library", effect.in(Zone.LIBRARY)),
                    new ChooseOneEffect.ChooseOneOption("Search your graveyard and library",
                            effect.in(Zone.GRAVEYARD, Zone.LIBRARY)))));
            return;
        }

        boolean searchGraveyard = effect.selectedZones().contains(Zone.GRAVEYARD);
        boolean searchLibrary = effect.selectedZones().contains(Zone.LIBRARY);
        if (searchGraveyard && searchLibrary) {
            List<Card> matches = new java.util.ArrayList<>(gameData.playerGraveyards.get(controllerId).stream()
                    .filter(card -> findable(gameData, card, cardName, Zone.GRAVEYARD)).toList());
            // A card in the graveyard, a public zone, must be found; only the library's may be left (CR 701.23b).
            boolean canFailToFind = matches.isEmpty();
            librarySearchSupport.performLibrarySearch(gameData, controllerId,
                    card -> findable(gameData, card, cardName, Zone.LIBRARY), "cards named " + cardName,
                    GameText.plain("Find a card named " + cardName + " in your graveyard or library."), true,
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
                if (found.isAura()
                        && !auraAttachmentService.canEnchant(gameData, found, controllerId, host)) {
                    gameLogService.append(gameData, GameLog.textCardText(playerName + " finds ", found,
                            ", but it can't enchant that permanent, so it remains where it is."));
                    return;
                }
                graveyard.remove(found);
                graveyardService.notifyCardsLeftGraveyard(gameData, controllerId, found);
                Permanent attached = new Permanent(found, Zone.GRAVEYARD);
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
                log.info("Game {} - {} finds {} in graveyard", gameData.id, playerName, cardName);
                return;
            }
        }

        // Library last — interactive pick with a shuffle afterwards ("If you search your library
        // this way, shuffle"). Handles Leonin Arbiter, an empty library, and no matches internally.
        if (!searchLibrary) return;
        librarySearchSupport.performLibrarySearch(gameData, controllerId,
                card -> findable(gameData, card, cardName, Zone.LIBRARY), "cards named " + cardName,
                GameText.builder().text("Search your library for a card named " + cardName
                                + " and put it onto the battlefield attached to ")
                        .ref(FaceDownVisibility.ref(gameData, host)).text(".").build(),
                true, LibrarySearchDestination.BATTLEFIELD_ATTACHED_TO_PERMANENT, LibrarySearchFollowUp.NONE,
                host.getId());
    }

    /**
     * "Search your graveyard, hand and/or library for a card named X and/or a card named Y and put them onto the
     * battlefield. If you search your library this way, shuffle" (Agency Outfitter): the player first chooses whether
     * the library is searched (CR 701.23a), then picks up to one card of each name from the zones searched, any of them
     * left unfound (a "you may" search; CR 701.23b). A searched library is recorded and shuffled whatever is found.
     */
    private void findOneOfEach(GameData gameData, StackEntry entry,
                               SearchZonesForCardNamedToBattlefieldEffect effect) {
        UUID controllerId = entry.getControllerId();
        List<String> names = effect.cardNames();
        java.util.function.Predicate<Card> named = card -> names.stream().anyMatch(card::hasName);
        // "And/or": a library that can't be searched isn't offered, nor shuffled (CR 608.2d); one that can is begun when
        // the player chooses it.
        boolean librarySearchAllowed = librarySearchSupport.maySearch(gameData, controllerId, controllerId);
        List<Card> graveyardMatches = gameData.playerGraveyards.getOrDefault(controllerId, List.of()).stream()
                .filter(named)
                .filter(card -> canEnter(gameData, card, Zone.GRAVEYARD))
                .toList();
        List<Card> handMatches = gameData.playerHands.getOrDefault(controllerId, List.of()).stream().filter(named)
                .filter(card -> canEnter(gameData, card, Zone.HAND)).toList();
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
            interactionHandlerRegistry.begin(gameData, new PendingInteraction.AndOrSearchZonesChoice(choice,
                    Set.of(Zone.GRAVEYARD, Zone.HAND)));
            return;
        }
        if (!pool.isEmpty()) {
            interactionHandlerRegistry.begin(gameData, choice);
        }
    }
}
