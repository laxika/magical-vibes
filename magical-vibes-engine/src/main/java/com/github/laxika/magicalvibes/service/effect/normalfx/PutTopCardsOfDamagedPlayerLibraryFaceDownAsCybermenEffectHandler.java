package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.PutTopCardsOfDamagedPlayerLibraryFaceDownAsCybermenEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Resolves Cybership's combat-damage trigger. */
@Component
@RequiredArgsConstructor
public class PutTopCardsOfDamagedPlayerLibraryFaceDownAsCybermenEffectHandler
        implements NormalEffectHandlerBean {

    private final BattlefieldEntryService battlefieldEntryService;
    private final GraveyardReturnSupport graveyardReturnSupport;
    private final GameLogService gameLogService;
    private final GameQueryService gameQueryService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return PutTopCardsOfDamagedPlayerLibraryFaceDownAsCybermenEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var cybermanEffect = (PutTopCardsOfDamagedPlayerLibraryFaceDownAsCybermenEffect) effect;
        UUID damagedPlayerId = entry.getTargetId();
        UUID controllerId = entry.getControllerId();
        if (damagedPlayerId == null || controllerId == null) {
            return;
        }

        List<Card> library = gameData.playerDecks.get(damagedPlayerId);
        if (library == null || library.isEmpty() || cybermanEffect.count() == 0) {
            return;
        }

        // Face down each is the same kind of 2/2 creature card, so a restriction bars all of them or none.
        if (gameQueryService.isManifestBlockedFromZone(gameData, library.getFirst(), Zone.LIBRARY)) {
            gameLogService.append(gameData, GameLog.text(gameData.playerIdToName.get(controllerId)
                    + " can't put cards onto the battlefield from the library."));
            return;
        }

        int count = Math.min(cybermanEffect.count(), library.size());
        Set<CardType> enterTappedTypes = battlefieldEntryService.snapshotEnterTappedTypes(gameData);
        List<Permanent> simultaneouslyEntered = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            Card card = library.removeFirst();
            Permanent cyberman = new Permanent(card, Zone.LIBRARY);
            cyberman.setFaceDown(2, 2,
                    Set.of(CardType.ARTIFACT, CardType.CREATURE),
                    Set.of(CardSubtype.CYBERMAN));
            battlefieldEntryService.putPermanentOntoBattlefield(
                    gameData, controllerId, cyberman, enterTappedTypes, simultaneouslyEntered);
            simultaneouslyEntered.add(cyberman);
            if (!controllerId.equals(damagedPlayerId)) {
                graveyardReturnSupport.trackStolenCreature(
                        gameData, cyberman.getId(), controllerId, damagedPlayerId);
            }
            battlefieldEntryService.processFaceDownCreatureETBTriggers(gameData, controllerId, card);
        }

        gameLogService.append(gameData, GameLog.text(
                gameData.playerIdToName.get(controllerId) + " puts " + count
                        + " card" + (count == 1 ? "" : "s")
                        + " onto the battlefield face down as Cybermen."));
    }
}
