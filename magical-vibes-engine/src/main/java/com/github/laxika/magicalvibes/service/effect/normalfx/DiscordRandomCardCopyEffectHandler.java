package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.cards.CardCatalog;
import com.github.laxika.magicalvibes.cards.CardPrinting;
import com.github.laxika.magicalvibes.cards.CatalogEntry;
import com.github.laxika.magicalvibes.model.AdventureCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.OracleData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DiscordRandomCardCopyEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.ExilePlayPermissionEffect;
import com.github.laxika.magicalvibes.model.filter.CardNamedPredicate;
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
 * double-faced card (CR 712.16), one half's of a split card (CR 709.4a) or an adventurer card's Adventure's (CR 716.5).
 * The copy of a modal double-faced card has the characteristics of the face with that name, so casting it casts that
 * face; the copy of a split or adventurer card is the whole card, which may be cast only as the spell with that name.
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

    /**
     * A card name the ability may choose: the name of {@code printing}'s front face, or of its back face. {@code castName}
     * is the name when it is only part of the card, a split card's half or an Adventure: the spell with that name is the
     * only one the copy may be cast as. {@code null} when the name is the whole card's (or face's).
     */
    record CardName(CardPrinting printing, boolean backFace, String castName) {

        CardName(CardPrinting printing, boolean backFace) {
            this(printing, backFace, null);
        }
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

        exileCopyNamed(gameData, entry, pool.get(ThreadLocalRandom.current().nextInt(pool.size())));
    }

    /**
     * Exiles a copy of a card with {@code name}, which its controller may cast until their next end step for mana of
     * any type: only as the spell with that name when it names part of the card (CR 709.4a, 716.5).
     */
    void exileCopyNamed(GameData gameData, StackEntry entry, CardName name) {
        Card copy = copyNamed(name);
        UUID controllerId = entry.getControllerId();
        exileService.exileCard(gameData, controllerId, copy);
        if (name.castName() == null) {
            exileSupport.grantPlayUntilOwnersNextEndStep(gameData, copy.getId(), controllerId);
            gameData.updateExilePlayPermission(copy.getId(),
                    granted -> CastingPermissionService.castOnly(copy, granted));
        } else {
            gameData.grantExilePlayPermission(copy.getId(), new ExilePlayPermissionEffect(controllerId)
                    .withSpellFilter(new CardNamedPredicate(name.castName())), null, controllerId,
                    Duration.UNTIL_YOUR_NEXT_END_STEP);
        }
        gameData.grantExileAnyManaType(copy.getId(), controllerId, Duration.UNTIL_YOUR_NEXT_END_STEP);
        if (entry.getSourcePermanentId() != null) {
            gameData.discordCopySourcePermanents.put(copy.getId(), entry.getSourcePermanentId());
        }

        gameLogService.append(gameData, name.castName() == null
                ? GameLog.textCardText("Discord chooses ", copy, ". A copy may be cast until your next end step.")
                : GameLog.textCardText("Discord chooses " + name.castName() + " (", copy,
                        "). A copy may be cast as it until your next end step."));
    }

    /**
     * A copy of a card with the chosen name, with only the characteristics of the face that has it; a copy named for
     * an Adventure keeps that Adventure, which it is cast as (CR 716.3).
     */
    Card copyNamed(CardName name) {
        Card card = name.printing().createCard();
        if (name.backFace()) {
            return copySupport.createCopyCard(card.createRuntimeCopyWithFace(card.getBackFaceCard()));
        }
        return name.castName() != null && card.getCastingOption(AdventureCast.class).isPresent()
                ? copySupport.createCopyCardWithAdventure(card) : copySupport.createCopyCard(card);
    }

    /**
     * Every nonland card name, each once (CR 201.4): a card's name, each half's of a split card (CR 709.4a), and the
     * name of a modal double-faced card's nonland back face (CR 712.16) or of an adventurer card's Adventure
     * (CR 716.5). A back face is recognised from its oracle data first, which has a mana cost unlike a transforming
     * card's back face, so only those cards are built to see whether they are modal or adventurers.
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
                List<String> names = oracle.names();
                for (String name : names) {
                    byName.putIfAbsent(name, new CardName(catalogEntry.printing(), false,
                            names.size() > 1 ? name : null));
                }
            }
            OracleData back = catalogEntry.backFace();
            if (back != null && back.name() != null && back.manaCost() != null && !back.hasType(CardType.LAND)
                    && !byName.containsKey(back.name())) {
                Card card = catalogEntry.printing().createCard();
                if (card.isModalDoubleFaced()) {
                    byName.put(back.name(), new CardName(catalogEntry.printing(), true));
                } else if (card.getCastingOption(AdventureCast.class).isPresent()) {
                    byName.put(back.name(), new CardName(catalogEntry.printing(), false, back.name()));
                }
            }
        }
        cached = List.copyOf(new ArrayList<>(byName.values()));
        nonlandNamePool = cached;
        return cached;
    }
}
