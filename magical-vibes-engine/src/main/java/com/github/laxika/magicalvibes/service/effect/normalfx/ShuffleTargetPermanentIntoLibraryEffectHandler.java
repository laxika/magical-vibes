package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.DepartureBatch;
import com.github.laxika.magicalvibes.model.Destination;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.MovedCard;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.EachPlayerShufflesZonesIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.ShuffleTargetPermanentIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.DepartureService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.effect.EffectHandler;
import com.github.laxika.magicalvibes.service.effect.EffectHandlerRegistry;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.library.LibraryShuffleHelper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Shuffles the permanents the effect's subject names into their owners' libraries as one leave event, then shuffles
 * each of those libraries once, and records {@link StepKind#SHUFFLE_INTO_LIBRARY}: the permanents shuffled in, each
 * with the controller it had as it left kept on the entry (so "each player who controlled one of those permanents" is
 * {@code controllerOf(departedThisWay(SHUFFLE_INTO_LIBRARY))}, CR 608.2h), how many each owner shuffled in, and the
 * library each of their cards went to, so "each player who shuffled a nontoken creature into their library this way"
 * is {@code ownersOf(cardsThisWay(SHUFFLE_INTO_LIBRARY))}: a token or a card a replacement sent elsewhere went into
 * none (CR 111.7). A specific object the subject names that has left the battlefield still has its owner's library
 * shuffled (CR 701.24c), as does the library of every player an {@code ownedBy(players, filter)} set names, even if
 * they own none of it (CR 701.24d). When the next effect of the resolution shuffles libraries too, the libraries are
 * left for it, so each is shuffled once; that effect drains {@link StackEntry#getDeferredLibraryShuffleOwnerIds()}.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ShuffleTargetPermanentIntoLibraryEffectHandler implements NormalEffectHandlerBean {

    private final GameLogService gameLogService;
    private final PermanentRemovalService permanentRemovalService;
    private final DepartureService departureService;
    private final EffectHandlerRegistry effectHandlerRegistry;
    private final SubjectResolutionService subjectResolutionService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ShuffleTargetPermanentIntoLibraryEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var shuffle = (ShuffleTargetPermanentIntoLibraryEffect) effect;
        PermanentSubject subject = shuffle.subject();
        entry.recordStep(StepKind.SHUFFLE_INTO_LIBRARY, StepOutcome.NONE);
        List<Permanent> permanents = subjectResolutionService.permanents(gameData, entry, effect, subject);

        Map<UUID, Integer> shuffledIn = new LinkedHashMap<>();
        List<UUID> shuffledIds = new ArrayList<>();
        List<MovedCard> intoLibraries = new ArrayList<>();
        Set<UUID> libraries = new LinkedHashSet<>(setOwners(gameData, entry, effect, subject));
        List<UUID> controllers = new ArrayList<>();
        List<UUID> owners = new ArrayList<>();
        Map<UUID, UUID> ownerIds = new LinkedHashMap<>();
        Map<UUID, GameText> names = new HashMap<>();
        Map<UUID, List<Card>> cards = new HashMap<>();
        for (Permanent permanent : permanents) {
            ownerIds.put(permanent.getId(), gameData.defaultControllerOf(permanent.getId()));
            names.put(permanent.getId(), GameText.of(FaceDownVisibility.ref(gameData, permanent)));
            cards.put(permanent.getId(), List.copyOf(permanent.cardsLeavingBattlefield()));
        }
        departureService.departNow(gameData, DepartureBatch.moving(permanents, Destination.libraryToShuffle()),
                DepartureService.Hooks.afterEach((intent, permanent, snapshot, leftFor) -> {
                    UUID ownerId = ownerIds.get(permanent.getId());
                    entry.rememberRemovedPermanentController(permanent.getId(), snapshot.controllerId());
                    // Its owner shuffles even when it was exiled instead (CR 701.24c).
                    libraries.add(ownerId);
                    controllers.add(snapshot.controllerId());
                    owners.add(ownerId);
                    if (leftFor != Zone.LIBRARY) {
                        return;
                    }
                    intoLibraries.addAll(cardsInLibraries(gameData, permanent.getId(), cards.get(permanent.getId())));
                    shuffledIn.merge(ownerId, 1, Integer::sum);
                    shuffledIds.add(permanent.getId());
                    GameText name = names.get(permanent.getId());
                    gameLogService.append(gameData, GameLog.builder().text(name)
                            .text(" is shuffled into its owner's library.").build());
                    log.info("Game {} - {} shuffled into owner's library", gameData.id, name);
                }));
        UUID thenControllerId = controllers.isEmpty() ? null : controllers.getFirst();
        UUID thenOwnerId = owners.isEmpty() ? null : owners.getFirst();
        Set<UUID> live = new HashSet<>(permanents.stream().map(Permanent::getId).toList());
        for (PermanentSubject named : specificObjects(subject)) {
            for (UUID departedId : departedCandidates(gameData, entry, effect, named)) {
                if (departedId == null || live.contains(departedId)) {
                    continue;
                }
                UUID ownerId = named instanceof PermanentSubject.Source ? ownerOfDepartedSource(entry)
                        : subjectResolutionService.player(gameData, entry, effect,
                                Subjects.ownerOf(Subjects.named(departedId)));
                if (ownerId != null && gameData.playerDecks.containsKey(ownerId)) {
                    libraries.add(ownerId);
                    if (thenOwnerId == null) {
                        thenOwnerId = ownerId;
                    }
                }
            }
        }
        permanentRemovalService.removeOrphanedAuras(gameData);

        if (shuffle.thenEffect() == null && nextEffectShufflesLibraries(entry)) {
            entry.getDeferredLibraryShuffleOwnerIds().addAll(libraries);
        } else {
            Set<UUID> shuffling = new LinkedHashSet<>(entry.getDeferredLibraryShuffleOwnerIds());
            entry.getDeferredLibraryShuffleOwnerIds().clear();
            shuffling.addAll(libraries);
            for (UUID ownerId : shuffling) {
                LibraryShuffleHelper.shuffleLibrary(gameData, ownerId);
            }
        }
        if (!shuffledIn.isEmpty()) {
            entry.recordStep(StepKind.SHUFFLE_INTO_LIBRARY, StepOutcome
                    .ofObjects(shuffledIds, List.copyOf(shuffledIn.keySet()), intoLibraries)
                    .withAmountByPlayer(shuffledIn));
        }

        if (shuffle.thenEffect() != null && thenOwnerId != null) {
            resolveThenEffect(gameData, entry, shuffle, thenControllerId, thenOwnerId);
        }
    }

    /**
     * The players whose libraries a set of the permanents they own goes into ({@code ownedBy(players, filter)}): each
     * of them shuffles, even with none of it to shuffle in (CR 701.24d). Nobody for any other subject, whose libraries
     * are known only from the permanents it names.
     */
    private List<UUID> setOwners(GameData gameData, StackEntry entry, CardEffect effect, PermanentSubject subject) {
        if (!(subject instanceof PermanentSubject.OwnedBy ownedBy)) {
            return List.of();
        }
        return subjectResolutionService.players(gameData, entry, effect, ownedBy.players()).stream()
                .filter(gameData.playerDecks::containsKey)
                .toList();
    }

    /**
     * Each of {@code cards}, the cards of the permanent {@code permanentId} as it left, that is now in a library, with
     * the library's player: a token never arrives (CR 111.7), nor a card a replacement put elsewhere.
     */
    private static List<MovedCard> cardsInLibraries(GameData gameData, UUID permanentId, List<Card> cards) {
        List<MovedCard> moved = new ArrayList<>();
        for (Card card : cards) {
            gameData.playerDecks.forEach((playerId, library) -> {
                if (library.stream().anyMatch(inLibrary -> inLibrary.getId().equals(card.getId()))) {
                    moved.add(new MovedCard(permanentId, card.getId(), Zone.LIBRARY, playerId));
                }
            });
        }
        return moved;
    }

    /**
     * The parts of the subject that name specific objects without targeting them ("this creature", "enchanted
     * creature", "the chosen creature"): one of them that left still has its owner's library shuffled (CR 701.24c). A
     * target that left is illegal and not affected (CR 608.2b); a set names no specific object.
     */
    private static List<PermanentSubject> specificObjects(PermanentSubject subject) {
        if (subject instanceof PermanentSubject.AllOf allOf) {
            return allOf.subjects().stream().filter(part -> !part.declaresTarget() && !part.isSet()).toList();
        }
        return subject.declaresTarget() || subject.isSet() ? List.of() : List.of(subject);
    }

    /**
     * The ids {@code named} names, those that left included; for "enchanted creature" of an Aura that left with it,
     * the host the activation captured as the entry's target.
     */
    private List<UUID> departedCandidates(GameData gameData, StackEntry entry, CardEffect effect,
                                          PermanentSubject named) {
        List<UUID> ids = subjectResolutionService.permanentIds(gameData, entry, effect, named).stream()
                .filter(Objects::nonNull).toList();
        if (ids.isEmpty() && named instanceof PermanentSubject.Attached && entry.getTargetId() != null
                && !gameData.playerIds.contains(entry.getTargetId())) {
            return List.of(entry.getTargetId());
        }
        return ids;
    }

    /** The owner of the entry's source that has left the battlefield, as the entry knows it. */
    private static UUID ownerOfDepartedSource(StackEntry entry) {
        if (entry.getOwnerId() != null) {
            return entry.getOwnerId();
        }
        return entry.getCard() != null && entry.getCard().getOwnerId() != null
                ? entry.getCard().getOwnerId() : entry.getControllerId();
    }

    /** Whether the effect after this one in the resolution shuffles libraries and drains the deferred owners. */
    private static boolean nextEffectShufflesLibraries(StackEntry entry) {
        int next = entry.getResolvingEffectIndex() + 1;
        List<CardEffect> effects = entry.getEffectsToResolve();
        if (entry.getResolvingEffectIndex() < 0 || next >= effects.size()) {
            return false;
        }
        CardEffect following = effects.get(next);
        return following instanceof ShuffleTargetPermanentIntoLibraryEffect
                || following instanceof EachPlayerShufflesZonesIntoLibraryEffect;
    }

    /**
     * Resolves the then-effect for the shuffled permanent's controller or owner. It is a separate instruction, so a
     * specific object that already left still has it resolved for its owner; a controller that isn't known skips it.
     */
    private void resolveThenEffect(GameData gameData, StackEntry entry, ShuffleTargetPermanentIntoLibraryEffect shuffle,
                                   UUID targetControllerId, UUID targetOwnerId) {
        UUID thenControllerId = switch (shuffle.recipient()) {
            case TARGET_CONTROLLER -> targetControllerId;
            case TARGET_OWNER -> targetOwnerId;
            case CONTROLLER -> entry.getControllerId();
        };
        if (thenControllerId == null) {
            return;
        }
        UUID thenTargetId = entry.getTargetId();
        StackEntry thenEntry = StackEntry.derivedFrom(entry, entry.getCard(), thenControllerId,
                entry.getDescription(), List.of(shuffle.thenEffect()), thenTargetId,
                entry.getSourcePermanentId());
        thenEntry.setSourcePermanentSnapshot(entry.getSourcePermanentSnapshot());

        EffectHandler handler = effectHandlerRegistry.getHandler(shuffle.thenEffect());
        if (handler != null) {
            handler.resolve(gameData, thenEntry, shuffle.thenEffect());
        } else {
            log.warn("Game {} - No handler for then-effect: {}", gameData.id,
                    shuffle.thenEffect().getClass().getSimpleName());
        }
    }
}
