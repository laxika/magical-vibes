package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.PerpetuallySetRandomLandInLibraryAsBasicIslandEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.service.GameLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

@Component
@RequiredArgsConstructor
public class PerpetuallySetRandomLandInLibraryAsBasicIslandEffectHandler implements NormalEffectHandlerBean {

    private static final String GAINED_ABILITY = "When this land enters, draw a card.";

    private final GameLogService gameLogService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return PerpetuallySetRandomLandInLibraryAsBasicIslandEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        List<Card> library = gameData.playerDecks.get(entry.getControllerId());
        if (library == null || library.isEmpty()) {
            return;
        }

        List<Card> landCards = library.stream().filter(card -> card.hasType(com.github.laxika.magicalvibes.model.CardType.LAND)).toList();
        if (landCards.isEmpty()) {
            return;
        }

        Card selected = landCards.get(ThreadLocalRandom.current().nextInt(landCards.size()));
        // The change is made to the card, not to its copiable values (CR 707.2): a copy of it copies its printed ones.
        UUID cardId = selected.getId();
        gameData.grantPerpetualSupertypes(cardId, List.of(CardSupertype.BASIC));
        gameData.perpetualCardSubtypes.merge(cardId, Set.of(CardSubtype.ISLAND), (existing, added) -> {
            Set<CardSubtype> merged = new HashSet<>(existing);
            merged.addAll(added);
            return Set.copyOf(merged);
        });
        gameData.grantPerpetualAbility(cardId, new TriggeredAbility(Triggers.enters(ObjectRelation.THIS), new DrawCardEffect()));

        // The card stays in a library (CR 400.2): the line names it as the card's text does.
        gameLogService.append(gameData, GameLog.text("A random land card in "
                + gameData.playerIdToName.get(entry.getControllerId()) + "'s library"
                + " perpetually becomes a basic Island in addition to its other types and gains \""
                        + GAINED_ABILITY + "\"."));
    }
}
