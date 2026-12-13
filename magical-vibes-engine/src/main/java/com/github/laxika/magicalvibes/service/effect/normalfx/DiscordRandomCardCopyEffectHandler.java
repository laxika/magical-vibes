package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.cards.CardCatalog;
import com.github.laxika.magicalvibes.cards.CardPrinting;
import com.github.laxika.magicalvibes.cards.CatalogEntry;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.OracleData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DiscordRandomCardCopyEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.exile.ExileService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Resolves Discord, Lord of Disharmony's random card-name copy ability. The name may be either face's of a modal
 * double-faced card (CR 712.16); the copy has the characteristics of the face with that name, so casting it casts that
 * face.
 */
@Component
@RequiredArgsConstructor
public class DiscordRandomCardCopyEffectHandler implements NormalEffectHandlerBean {

    private final CardCatalog cardCatalog;
    private final CopySupport copySupport;
    private final ExileService exileService;
    private final ExileSupport exileSupport;
    private final GameLogService gameLogService;

    private volatile List<CardName> nonlandNamePool;

    /** A card name the ability may choose: the name of {@code printing}'s front face, or of its back face. */
    record CardName(CardPrinting printing, boolean backFace) {
    }

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return DiscordRandomCardCopyEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        List<CardName> pool = nonlandNamePool();
        if (pool.isEmpty()) {
            return;
        }

        Card copy = copyNamed(pool.get(ThreadLocalRandom.current().nextInt(pool.size())));
        UUID controllerId = entry.getControllerId();
        exileService.exileCard(gameData, controllerId, copy);
        exileSupport.grantPlayUntilOwnersNextEndStep(gameData, copy.getId(), controllerId);
        gameData.grantExileAnyManaType(copy.getId(), controllerId, Duration.UNTIL_YOUR_NEXT_END_STEP);
        if (entry.getSourcePermanentId() != null) {
            gameData.discordCopySourcePermanents.put(copy.getId(), entry.getSourcePermanentId());
        }

        gameLogService.append(gameData, GameLog.textCardText(
                "Discord chooses ", copy, ". A copy may be cast until your next end step."));
    }

    /** A copy of a card with the chosen name, with only the characteristics of the face that has it. */
    Card copyNamed(CardName name) {
        Card card = name.printing().createCard();
        return copySupport.createCopyCard(name.backFace()
                ? card.createRuntimeCopyWithFace(card.getBackFaceCard()) : card);
    }

    /**
     * Every nonland card name, each once: a card's name, and the name of a modal double-faced card's nonland back face
     * (CR 201.4, 712.16). A back face is recognised from its oracle data first, which has a mana cost unlike a
     * transforming card's back face, so only those cards are built to see whether they are modal.
     */
    List<CardName> nonlandNamePool() {
        List<CardName> cached = nonlandNamePool;
        if (cached != null) {
            return cached;
        }

        Map<String, CardName> byName = new LinkedHashMap<>();
        for (CatalogEntry catalogEntry : cardCatalog.getEntries()) {
            OracleData oracle = catalogEntry.oracle();
            if (oracle.name() != null && !oracle.hasType(CardType.LAND)) {
                byName.putIfAbsent(oracle.name(), new CardName(catalogEntry.printing(), false));
            }
            OracleData back = catalogEntry.backFace();
            if (back != null && back.name() != null && back.manaCost() != null && !back.hasType(CardType.LAND)
                    && !byName.containsKey(back.name())
                    && catalogEntry.printing().createCard().isModalDoubleFaced()) {
                byName.put(back.name(), new CardName(catalogEntry.printing(), true));
            }
        }
        cached = List.copyOf(new ArrayList<>(byName.values()));
        nonlandNamePool = cached;
        return cached;
    }
}
