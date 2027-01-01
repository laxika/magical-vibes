package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.CopyExceptions;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentCopierService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class LudevicCopySupport {

    private static final CopyExceptions OLAG = CopyExceptions.named("Olag, Ludevic's Hubris")
            .alsoWithBasePowerToughness(4, 4).alsoLegendary().alsoColored(CardColor.BLUE, CardColor.BLACK)
            .alsoWithSubtypes(CardSubtype.ZOMBIE);

    private final GameQueryService gameQueryService;
    private final PermanentCopierService permanentCopierService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;

    public void resolveAfterTransform(GameData gameData, Permanent source) {
        UUID controllerId = gameQueryService.findPermanentController(gameData, source.getId());
        if (controllerId == null) {
            return;
        }

        List<Card> creatureCards = new ArrayList<>();
        synchronized (gameData.exiledCards) {
            for (ExiledCardEntry entry : gameData.exiledCards) {
                if (entry.exiledWith(source.getId(), source.getCard())
                        && !entry.faceDown()
                        && gameQueryService.cardHasType(entry.card(), CardType.CREATURE, gameData)) {
                    creatureCards.add(entry.card());
                }
            }
        }

        if (creatureCards.isEmpty()) {
            return;
        }
        if (creatureCards.size() == 1) {
            applyCopy(source, creatureCards.getFirst(), creatureCards.size());
            return;
        }

        interactionHandlerRegistry.begin(gameData,
                PendingInteraction.CardPick.one(controllerId, creatureCards,
                        GameText.plain("Choose a creature card exiled with Ludevic to copy."),
                        new CardChoiceContext.BecomeCopyWithCounters(source.getId(), creatureCards.size())));
    }

    public void applyCopy(Permanent source, Card target, int creatureCardCount) {
        permanentCopierService.applyCloneCopy(source, target, OLAG);

        source.setCounterCount(com.github.laxika.magicalvibes.model.CounterType.PLUS_ONE_PLUS_ONE,
                source.getCounterCount(com.github.laxika.magicalvibes.model.CounterType.PLUS_ONE_PLUS_ONE)
                        + creatureCardCount);
    }
}
