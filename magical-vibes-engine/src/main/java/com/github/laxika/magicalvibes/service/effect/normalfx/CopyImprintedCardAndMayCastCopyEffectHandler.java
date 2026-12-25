package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.CardNames;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.SelectionCount;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CopyImprintedCardAndMayCastCopyEffect;
import com.github.laxika.magicalvibes.model.effect.ReduceOwnCastCostEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.exile.ExileService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Resolution of "copy the exiled card. You may cast the copy": each copy is created straight away and parked in exile
 * for the may-choice, recording the zone it is created in (CR 707.12); the card itself never moves. Without a card
 * subject it copies the source's imprinted and exiled-with cards (Elite Arcanist's "{X}, {T}: Copy the exiled card");
 * with one, the cards the subject names in exile, a graveyard or a hand (the cards an earlier exile step of the
 * resolution exiled, a card chosen from a revealed hand, a card revealed as it was drawn, the card an Aura enchants),
 * each one that has left that zone as it last existed there ({@link SubjectResolutionService#cardsToDuplicate},
 * CR 608.2h). The accept/decline half lives in {@code CopyImprintedCardAndMayCastCopyHandler}.
 */
@Component
@RequiredArgsConstructor
public class CopyImprintedCardAndMayCastCopyEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final CopySupport copySupport;
    private final ExileService exileService;
    private final SubjectResolutionService subjectResolutionService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final ExileFreeCastQueueSupport exileFreeCastQueueSupport;

    /** The zones a card subject's cards are copied from. */
    private static final Set<Zone> COPIED_ZONES = Set.of(Zone.EXILE, Zone.GRAVEYARD, Zone.HAND);

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return CopyImprintedCardAndMayCastCopyEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        UUID controllerId = entry.getControllerId();
        CopyImprintedCardAndMayCastCopyEffect copyEffect =
                (CopyImprintedCardAndMayCastCopyEffect) effect;
        if (copyEffect.cards() != null) {
            offerCopiesOfSubjectCards(gameData, entry, copyEffect);
            return;
        }

        // The source may have left the battlefield since activation; entry.getCard() keeps the
        // imprint pointer alive in that case (same fallback as the token-copy handler).
        Permanent sourcePermanent = gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
        List<Card> imprintedCards = new ArrayList<>();
        if (entry.getLinkedExiledCardId() != null) {
            // The card the source's linked ability exiled as this ability triggered, recorded on the entry (a delayed
            // ability a spell registered: Surge to Victory's "the exiled card", CR 603.7c).
            var linked = gameData.findExiledCard(entry.getLinkedExiledCardId());
            if (linked != null) {
                imprintedCards.add(linked.card());
            }
        } else if (copyEffect.copyOtherExiledCard()) {
            // "Copy the other": every card exiled with the source besides the first one with the name of the cast card,
            // read as the ability resolves (a doubled imprint trigger links more than two). None has the name: nothing.
            StackEntry spell = CopySupport.triggeringSpell(gameData, entry);
            List<Card> exiled = gameData.getCardsExiledWith(entry.getSourcePermanentId(), entry.getCard());
            Card matching = spell == null || spell.getCard() == null ? null : exiled.stream()
                    .filter(card -> CardNames.share(card, spell.getCard()))
                    .findFirst().orElse(null);
            if (matching != null) {
                exiled.stream().filter(card -> card != matching).forEach(imprintedCards::add);
            }
        } else {
            // A doubled imprint trigger exiles several cards; the ability copies each of them.
            Card imprinted = sourcePermanent != null
                    ? gameData.getImprintedCard(sourcePermanent.getCard())
                    : gameData.getImprintedCard(entry.getCard());
            if (imprinted != null) {
                imprintedCards.add(imprinted);
            }
            for (Card exiled : gameData.getCardsExiledWith(entry.getSourcePermanentId(), entry.getCard())) {
                if (imprintedCards.stream().noneMatch(card -> card.getId().equals(exiled.getId()))) {
                    imprintedCards.add(exiled);
                }
            }
        }
        imprintedCards.removeIf(card -> gameData.findExiledCard(card.getId()) == null);

        if (imprintedCards.isEmpty()) {
            gameLogService.append(gameData, GameLog.cardThen(entry.getCard(), " has no exiled card to copy."));
            return;
        }

        for (Card imprintedCard : imprintedCards.reversed()) {
            Card copy = copySupport.createCardCopyToCast(imprintedCard);
            exileFreeCastQueueSupport.offerFaces(gameData, copy, CopyImprintedCardAndMayCastCopyEffectHandler::isSpell);
            exileService.exileCard(gameData, controllerId, copy);

            gameData.pendingMayAbilities.addFirst(new PendingMayAbility(
                    copy,
                    controllerId,
                    List.of(copyEffect),
                    GameText.builder()
                            .text("Cast the copy of ")
                            .ref(FaceDownVisibility.ref(gameData, copy))
                            .text(" without paying its mana cost?")
                            .build(),
                    copy.getId()
            ));
        }
    }

    /**
     * Copies each card the subject names in exile, a graveyard or a hand and parks the copy with a may-choice to cast
     * it, the first card's offer first; the offer keeps the source permanent for a "if you do" rider on the source.
     * With {@code castsAtMost}, the copies of spell cards are offered in one ordered choice instead (CR 608.2g), and
     * with {@code castIfAble} they are all cast in the order the caster chooses; a copy of a land card can't be cast and
     * is not made. The caster ({@code caster}, else the controller) makes the copies and casts them.
     */
    private void offerCopiesOfSubjectCards(GameData gameData, StackEntry entry,
                                           CopyImprintedCardAndMayCastCopyEffect copyEffect) {
        UUID casterId = copyEffect.caster() == null ? entry.getControllerId()
                : subjectResolutionService.player(gameData, entry, copyEffect, copyEffect.caster());
        if (casterId == null) {
            return;
        }
        List<SubjectResolutionService.LocatedCard> namedCards = subjectResolutionService
                .cardsToDuplicate(gameData, entry, copyEffect, copyEffect.cards())
                .stream()
                .filter(located -> COPIED_ZONES.contains(located.zone()))
                .toList();
        if (copyEffect.castsAtMost() > 0 || copyEffect.castIfAble()) {
            offerChoiceAmongCopies(gameData, casterId, copyEffect, namedCards);
            return;
        }
        for (SubjectResolutionService.LocatedCard namedCard : namedCards.reversed()) {
            Card copy = createCopy(namedCard.card(), copyEffect);
            exileService.exileCard(gameData, casterId, copy);
            recordCreationZone(gameData, copy, namedCard, casterId);
            gameData.pendingMayAbilities.addFirst(new PendingMayAbility(
                    copy,
                    casterId,
                    List.of(copyEffect),
                    GameText.builder()
                            .text("Cast the copy of ")
                            .ref(FaceDownVisibility.ref(gameData, copy))
                            .text(copyEffect.alternativeManaCost() != null
                                    ? " by paying " + copyEffect.alternativeManaCost() + "?"
                                    : copyEffect.castCostReduction() > 0
                                    ? " for {" + copyEffect.castCostReduction() + "} less?" : "?")
                            .build(),
                    copy.getId(),
                    null,
                    entry.getSourcePermanentId()));
        }
    }

    /**
     * "You may cast up to N / any number of the copies": the copies of the named spell cards, parked in exile, are
     * offered in one choice that also orders the casts; the free-cast queue casts the chosen ones and the others
     * cease to exist (CR 707.10a). "Cast the copies if able": all of them are cast, the caster choosing only the order
     * when the copies have more than one name (CR 608.2g); copies of one name are cast straight away. A total mana
     * value limit is spent by the spells cast, each with its own mana value.
     */
    private void offerChoiceAmongCopies(GameData gameData, UUID casterId,
                                        CopyImprintedCardAndMayCastCopyEffect copyEffect,
                                        List<SubjectResolutionService.LocatedCard> namedCards) {
        List<Card> copies = new ArrayList<>();
        Set<String> names = new HashSet<>();
        for (SubjectResolutionService.LocatedCard namedCard : namedCards) {
            Card copy = createCopy(namedCard.card(), copyEffect);
            // The caster chooses which spell of the copy to cast (CR 712.8b, 716.3, 721.3).
            if (!exileFreeCastQueueSupport.offerFaces(gameData, copy,
                    CopyImprintedCardAndMayCastCopyEffectHandler::isSpell)) {
                continue;
            }
            exileService.exileCard(gameData, casterId, copy);
            recordCreationZone(gameData, copy, namedCard, casterId);
            copies.add(copy);
            names.add(copy.getName());
        }
        if (copies.isEmpty()) {
            return;
        }
        List<UUID> copyIds = copies.stream().map(Card::getId).toList();
        if (copyEffect.castIfAble()) {
            if (names.size() > 1) {
                interactionHandlerRegistry.begin(gameData,
                        new PendingInteraction.CardPick(casterId, copies, SelectionCount.exactly(copies.size()),
                                GameText.plain("Choose the order in which to cast the copies without paying their "
                                        + "mana costs."),
                                new CardChoiceContext.CastCopiesWithoutPaying(copyIds, null)));
            } else {
                exileFreeCastQueueSupport.queueCopiesForFreeCast(gameData, casterId, copyIds);
            }
            return;
        }
        int atMost = copyEffect.castsAtMost();
        Integer totalLimit = copyEffect.maxTotalManaValue();
        String spells = totalLimit != null
                ? "any number of spells with total mana value " + totalLimit + " or less from among the copies"
                : atMost == Integer.MAX_VALUE ? "any number of the copies"
                : "up to " + atMost + " of the copies";
        interactionHandlerRegistry.begin(gameData, PendingInteraction.CardPick.upTo(atMost, casterId, copies,
                GameText.plain("You may cast " + spells + " without paying their mana costs."),
                new CardChoiceContext.CastCopiesWithoutPaying(copyIds, totalLimit)));
    }

    /**
     * A fresh copy of {@code card}; "that copy costs {N} less to cast" is a reduction of the copy's own, taken off its
     * total cost wherever it is cast from (CR 601.2f).
     */
    private Card createCopy(Card card, CopyImprintedCardAndMayCastCopyEffect copyEffect) {
        Card copy = copySupport.createCardCopyToCast(card);
        if (copyEffect.castCostReduction() > 0) {
            copy.addStaticEffect(new ReduceOwnCastCostEffect(new Fixed(copyEffect.castCostReduction())));
        }
        return copy;
    }

    /**
     * The copy, parked in exile for its cast, is created in the zone its card is in, or was last in, and cast from there
     * (CR 707.12): a graveyard, exile, or its caster's own hand. A copy of a card in another player's hand (Reversal of Fortune) gets
     * no zone, so it reads as cast from elsewhere than its caster's hand.
     */
    private static void recordCreationZone(GameData gameData, Card copy, SubjectResolutionService.LocatedCard card,
                                           UUID casterId) {
        if (card.zone() != Zone.HAND || casterId.equals(card.ownerId())) {
            gameData.recordCopyCreationZone(copy.getId(), card.zone());
        }
    }

    /** An instant, a sorcery or a nonland permanent card: a land card is played, not cast. */
    private static boolean isSpell(Card card) {
        if (card.hasType(CardType.INSTANT) || card.hasType(CardType.SORCERY)) {
            return true;
        }
        return card.getType().isPermanentType() && !card.hasType(CardType.LAND);
    }
}
