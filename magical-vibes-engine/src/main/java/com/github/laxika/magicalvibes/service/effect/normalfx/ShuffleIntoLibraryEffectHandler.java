package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ShuffleIntoLibraryEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.library.LibraryShuffleHelper;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class ShuffleIntoLibraryEffectHandler implements NormalEffectHandlerBean {

    private final GameLogService gameLogService;

    @Autowired
    public ShuffleIntoLibraryEffectHandler(GameLogService gameLogService) {
        this.gameLogService = gameLogService;
    }

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ShuffleIntoLibraryEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        // An earlier step of the same instruction may have put cards into this library and left its shuffle to this
        // one; every path below shuffles it (or a disposition already did), once.
        entry.getDeferredLibraryShuffleOwnerIds().remove(entry.getOwnerId());
        if (entry.getEntryType().isAbility() || entry.isSpellMovedDuringResolution()) {
            return;
        }
        // The library is shuffled even when the spell isn't put into it (CR 701.24c).
        gameData.spellLeavesStackWhileResolving(entry);
        if (entry.isCopy() || SpellDeparture.replaceMove(gameData, gameLogService, entry)) {
            LibraryShuffleHelper.shuffleLibrary(gameData, entry.getOwnerId());
            return;
        }

        Card physicalCard = entry.getPhysicalCard();
        List<Card> deck = gameData.playerDecks.get(entry.getOwnerId());
        // A card shuffled in transformed is a runtime copy of the same physical card showing its back face;
        // live cards are frozen, so the face cannot be changed in place.
        boolean transformed = effect instanceof ShuffleIntoLibraryEffect shuffle && shuffle.transformed()
                && physicalCard.getBackFaceCard() != null;
        Card libraryCard = transformed
                ? physicalCard.createRuntimeCopyWithFace(physicalCard.getBackFaceCard())
                : physicalCard;
        deck.add(libraryCard);
        LibraryShuffleHelper.shuffleLibrary(gameData, entry.getOwnerId());

        gameLogService.append(gameData, GameLog.cardThen(entry.getCard(), " is shuffled into its owner's library."));
    }
}
