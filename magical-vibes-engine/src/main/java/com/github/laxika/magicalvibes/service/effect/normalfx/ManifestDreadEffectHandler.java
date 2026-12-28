package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.effect.LookDestination;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ManifestDreadEffect;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.service.trigger.pipeline.ActionEvents;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * Resolves manifest dread for each player the effect's player subject names (one after another, the rest queued as
 * steps after this one), a targeted spell's controller, or the source-linked exiled cards' owners. A {@code StepKind.MANIFEST} step that pauses at its end: it records nothing as it begins, and the answer
 * to its choice records the manifested permanent ("then put a +1/+1 counter on that creature" reads
 * {@code Subjects.thisWay(MANIFEST)}).
 */
@Component
@RequiredArgsConstructor
public class ManifestDreadEffectHandler implements NormalEffectHandlerBean {

    private final LibraryRevealSupport libraryRevealSupport;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final SubjectResolutionService subjectResolutionService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ManifestDreadEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        ManifestDreadEffect manifestDreadEffect = (ManifestDreadEffect) effect;
        // A MANIFEST step that pauses at its end: the choice's answer records the manifested permanent.
        entry.recordStep(StepKind.MANIFEST, StepOutcome.NONE);
        UUID libraryOwnerId;
        if (manifestDreadEffect.useTargetSpellControllerLibrary()) {
            StackEntry targetSpell = gameData.stack.stream()
                    .filter(stackEntry -> stackEntry.isIdentifiedBy(entry.getTargetId()))
                    .findFirst()
                    .orElse(null);
            libraryOwnerId = targetSpell != null
                    ? targetSpell.getControllerId() : entry.getCounteredSpellControllerId();
            if (libraryOwnerId == null) {
                return;
            }
        } else if (manifestDreadEffect.player() != null) {
            List<UUID> players = subjectResolutionService.players(gameData, entry, effect, manifestDreadEffect.player());
            if (players.isEmpty()) {
                return;
            }
            libraryOwnerId = players.getFirst();
            queueOtherPlayers(entry, players.subList(1, players.size()));
        } else if (manifestDreadEffect.libraryOwnerId() != null) {
            libraryOwnerId = manifestDreadEffect.libraryOwnerId();
        } else {
            UUID sourcePermanentId = entry.getSourcePermanentId();
            if (sourcePermanentId == null) {
                return;
            }

            ExiledCardEntry exiledCard = findExiledCard(gameData, sourcePermanentId, entry.getCard());
            if (exiledCard == null) {
                return;
            }
            libraryOwnerId = exiledCard.ownerId();
            // Each player who owns a card exiled with the source manifests dread in turn (2024-09-20 ruling
            // when the enters ability resolved more than once); the rest are queued after this effect.
            queueOtherPlayers(entry, findOtherOwners(gameData, sourcePermanentId, entry.getCard(), libraryOwnerId));
        }

        LibraryRevealSupport.TopCardsResult result = libraryRevealSupport.takeTopCardsFromLibrary(
                gameData, entry, libraryOwnerId, 2, true);
        if (result == null) {
            // CR 701.62b: "whenever you manifest dread" abilities trigger even when the library
            // had no cards to look at, so the process completes with nothing put into the graveyard.
            ActionEvents.manifestedDread(gameData, libraryOwnerId, null);
            return;
        }

        interactionHandlerRegistry.begin(gameData, new PendingInteraction.LibraryRevealChoice(
                result.controllerId(), result.topCards(), result.topCards().stream().map(Card::getId).toList(), 1, 1,
                "Choose one of these cards to manifest. Put the other into your graveyard.",
                PendingInteraction.LibraryRevealChoice.OntoBattlefield.manifesting(LookDestination.GRAVEYARD)));
    }

    /** Each of {@code players} manifests dread after this step, in order, as steps of their own. */
    private static void queueOtherPlayers(StackEntry entry, List<UUID> players) {
        if (!players.isEmpty()) {
            entry.insertEffectsToResolve(entry.getResolvingEffectIndex() + 1, players.stream()
                    .<CardEffect>map(playerId -> new ManifestDreadEffect(null, false, playerId))
                    .toList());
        }
    }

    private List<UUID> findOtherOwners(GameData gameData, UUID sourcePermanentId, Card readingCard,
                                       UUID firstOwnerId) {
        synchronized (gameData.exiledCards) {
            return gameData.exiledCards.stream()
                    .filter(exiled -> exiled.exiledWith(sourcePermanentId, readingCard))
                    .map(ExiledCardEntry::ownerId)
                    .filter(ownerId -> !ownerId.equals(firstOwnerId))
                    .distinct()
                    .toList();
        }
    }

    private ExiledCardEntry findExiledCard(GameData gameData, UUID sourcePermanentId, Card readingCard) {
        synchronized (gameData.exiledCards) {
            return gameData.exiledCards.stream()
                    .filter(exiled -> exiled.exiledWith(sourcePermanentId, readingCard))
                    .findFirst()
                    .orElse(null);
        }
    }
}
