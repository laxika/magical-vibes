package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.LibrarySearchParams;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.ReverseMiracleCast;
import com.github.laxika.magicalvibes.model.effect.MayCastForReverseMiracleCostEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.service.spell.CastSessionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
public class ReverseMiracleSupport {

    private final GameLogService gameLogService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;

    @Autowired
    @Lazy
    private CastSessionService castSessionService;

    /** Offers the bottom card before the search changes the library, if it has reverse miracle. */
    public boolean offerBeforeSearch(GameData gameData, UUID playerId, PendingInteraction.LibrarySearch search,
                                     String logMessage) {
        LibrarySearchParams params = search.params();
        if (params.sourceCards() != null
                || (params.targetPlayerId() != null && !params.targetPlayerId().equals(playerId))) {
            return false;
        }

        List<Card> deck = gameData.playerDecks.get(playerId);
        if (deck == null || deck.isEmpty()) {
            return false;
        }

        Card bottomCard = deck.getLast();
        ReverseMiracleCast reverseMiracle = bottomCard.getCastingOption(ReverseMiracleCast.class).orElse(null);
        if (reverseMiracle == null || reverseMiracle.manaCostString() == null) {
            return false;
        }

        gameData.pendingMayAbilities.addFirst(new PendingMayAbility(
                bottomCard,
                playerId,
                List.of(new MayCastForReverseMiracleCostEffect(search)),
                GameText.builder()
                        .text("Cast ")
                        .ref(FaceDownVisibility.ref(gameData, bottomCard))
                        .text(" for its reverse miracle cost (" + reverseMiracle.manaCostString() + ")?")
                        .build(),
                null,
                reverseMiracle.manaCostString()
        ));
        gameLogService.append(gameData, GameLog.text(logMessage));
        log.info("Game {} - offering reverse miracle cast of {} for {}",
                gameData.id, bottomCard.getName(), reverseMiracle.manaCostString());
        return true;
    }

    /** Casts {@code card} from the bottom of the library if {@code player} accepted, then makes the {@code search}. */
    public void handleChoice(GameData gameData, Player player, boolean accepted, Card card,
                             PendingInteraction.LibrarySearch search) {
        List<Card> deck = gameData.playerDecks.get(player.getId());
        String cost = card.getCastingOption(ReverseMiracleCast.class)
                .map(ReverseMiracleCast::manaCostString)
                .orElse(null);
        if (accepted && cost != null && deck != null && !deck.isEmpty()
                && deck.getLast().getId().equals(card.getId())) {
            // Cast through the cast session for its reverse miracle cost, its own alternative cost (CR 118.9); the
            // search begins once the cast is made, without the card, or isn't.
            castSessionService.castFromLibrary(gameData, player, player.getId(), card.getId(),
                    new CastSource.ResolutionCast(false, false, GameData.ResolutionCastFollowUp.whileSearching(search))
                            .forOwnAlternativeCost(cost), false);
            return;
        }
        interactionHandlerRegistry.begin(gameData, search);
    }
}
