package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.GameLogService;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Cards end at one end of a library, all at the same one: cards an effect has just put there stay or move to the
 * bottom, and cards chosen from a hand go to the top, the first chosen nearest the top, or to the bottom.
 */
@Component
@RequiredArgsConstructor
public class LibraryEndContinuation implements ListChoiceContinuation<ChoiceContext> {

    private final GameLogService gameLogService;

    @Override
    public Set<Class<? extends ChoiceContext>> contextTypes() {
        return Set.of(ChoiceContext.LibraryEndChoice.class, ChoiceContext.HandCardsLibraryEndChoice.class);
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, ChoiceContext context, ListAnswer answer) {
        boolean toBottom = ChoiceContext.LibraryEndChoice.BOTTOM.equals(answer.key());
        String end = answer.key().toLowerCase();
        switch (context) {
            case ChoiceContext.LibraryEndChoice choice -> {
                if (toBottom) {
                    List<Card> library = gameData.playerDecks.get(choice.ownerId());
                    library.addAll(take(library, choice.cardIds()));
                }
                gameLogService.append(gameData, GameLog.text(choice.cardName() + " is put on the " + end
                        + " of its owner's library."));
            }
            case ChoiceContext.HandCardsLibraryEndChoice choice -> {
                List<Card> cards = take(gameData.playerHands.get(player.getId()), choice.cardIds());
                List<Card> library = gameData.playerDecks.get(player.getId());
                library.addAll(toBottom ? library.size() : 0, cards);
                gameLogService.append(gameData, GameLog.text(player.getUsername() + " puts " + cards.size()
                        + " card(s) on the " + end + " of their library."));
            }
            default -> throw new IllegalStateException("Not a library end choice: " + context);
        }
        return Epilogue.FINISH;
    }

    /** Removes the cards named by {@code cardIds} from {@code zone} and returns them in that order. */
    private static List<Card> take(List<Card> zone, List<UUID> cardIds) {
        List<Card> taken = new ArrayList<>();
        for (UUID cardId : cardIds) {
            zone.stream().filter(card -> card.getId().equals(cardId)).findFirst().ifPresent(taken::add);
        }
        zone.removeAll(taken);
        return taken;
    }
}
