package com.github.laxika.magicalvibes.service.library;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Has each owner of two or more cards one event has put on the same end of their library arrange them there
 * (CR 401.4), in APNAP order. The cards stay in the library meanwhile, and the resolution goes on only after the last
 * answer, whatever is on the stack.
 */
@Component
@RequiredArgsConstructor
public class LibraryArrivalOrderService {

    private final InteractionHandlerRegistry interactionHandlerRegistry;

    /**
     * Asks for the order of those of {@code cards} that reached a library, at its bottom or its top. One that went
     * elsewhere (a token, a card exiled instead) isn't among them.
     */
    public void arrange(GameData gameData, List<Card> cards, boolean toBottom) {
        for (UUID ownerId : SubjectResolutionService.apnapOrder(gameData)) {
            List<Card> library = gameData.playerDecks.getOrDefault(ownerId, List.of());
            List<Card> arrived = cards.stream()
                    .filter(card -> library.stream().anyMatch(inLibrary -> inLibrary.getId().equals(card.getId())))
                    .toList();
            if (arrived.size() < 2) {
                continue;
            }
            PendingInteraction.LibraryReorder order = new PendingInteraction.LibraryReorder(ownerId, arrived, toBottom,
                    ownerId, "Put these cards on " + (toBottom ? "the bottom" : "top") + " of your library in any order "
                    + "(first chosen will be closest to the top).", 0, null, false, false, Zone.LIBRARY);
            if (gameData.interaction.isAwaitingInput()) {
                gameData.pendingInteractions.addLast(order);
            } else {
                interactionHandlerRegistry.begin(gameData, order);
            }
        }
    }
}
