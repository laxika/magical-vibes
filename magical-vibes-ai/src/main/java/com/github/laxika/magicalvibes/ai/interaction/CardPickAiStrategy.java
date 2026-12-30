package com.github.laxika.magicalvibes.ai.interaction;

import com.github.laxika.magicalvibes.model.effect.PutCardsFromGraveyardOnBottomOfLibraryCost;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.CardNames;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.effect.AttachAurasToSourceEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CollectEvidenceCost;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.ExileNonlandCardFromTargetHandOrGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.IntuitionEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardFromHandOnTopOfLibraryCost;
import com.github.laxika.magicalvibes.model.effect.ScrollRackEffect;
import com.github.laxika.magicalvibes.model.effect.TurtlesForeverEffect;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Chooses the first cards offered, or the most expensive ones where that card is the one the AI wants to play, to deny or
 * to be rid of, as many as may be chosen.
 */
class CardPickAiStrategy implements AiInteractionStrategy<PendingInteraction.CardPick> {

    @Override
    public Class<PendingInteraction.CardPick> handledType() {
        return PendingInteraction.CardPick.class;
    }

    @Override
    public void answer(PendingInteraction.CardPick interaction, AiInteractionContext ctx) throws Exception {
        if (!ctx.aiPlayerId().equals(interaction.decidingPlayerId())) {
            return;
        }
        List<UUID> chosen = wanted(ctx.gameData(), interaction).stream()
                .limit(wantedCount(interaction)).map(Card::getId).toList();
        ctx.gameActions().answerInteraction(new InteractionAnswer.CardsChosen(
                interaction.count().allows(chosen.size()) ? chosen : List.of()));
    }

    /** The cards the AI would choose, best first. */
    private static List<Card> wanted(GameData gameData, PendingInteraction.CardPick interaction) {
        List<Card> cards = ChosenCardUse.choosable(interaction);
        if (effect(interaction) instanceof AttachAurasToSourceEffect) {
            // Moving an Aura already on the battlefield is as likely to strip the AI's own board or import an
            // opponent's Pacifism as it is to gain anything.
            UUID playerId = interaction.playerId();
            return cards.stream().filter(card -> gameData.playerHands.getOrDefault(playerId, List.of()).contains(card)
                    || gameData.playerGraveyards.getOrDefault(playerId, List.of()).contains(card)).toList();
        }
        if (effect(interaction) instanceof IntuitionEffect search && search.differentNames()
                || effect(interaction) instanceof TurtlesForeverEffect) {
            return differentlyNamed(gameData, cards);
        }
        if (interaction.context() instanceof CardChoiceContext.ResolutionCostPayment payment
                && payment.cost() instanceof PutCardsFromGraveyardOnBottomOfLibraryCost bottom
                && bottom.fromSingleGraveyard()) {
            return inFullestGraveyard(gameData, cards);
        }
        if (exilesFromOwnGraveyardAsCost(interaction)) {
            return cards.stream().sorted(Comparator.comparingInt(gameData::manaValueOf)).toList();
        }
        return prefersExpensive(interaction)
                ? cards.stream()
                        .sorted(Comparator.comparingInt((Card card) -> gameData.manaValueOf(card)).reversed())
                        .toList()
                : cards;
    }

    /** Those of {@code cards} in the graveyard that has the most of them: a payment comes from one graveyard. */
    private static List<Card> inFullestGraveyard(GameData gameData, List<Card> cards) {
        return gameData.orderedPlayerIds.stream()
                .map(playerId -> gameData.playerGraveyards.getOrDefault(playerId, List.of()).stream()
                        .filter(cards::contains).toList())
                .max(Comparator.comparingInt(List::size)).orElse(cards);
    }

    /** The first cards that can be found together in a search for cards with different names. */
    private static List<Card> differentlyNamed(GameData gameData, List<Card> cards) {
        List<Card> found = new ArrayList<>();
        for (Card card : cards) {
            found.add(card);
            if (!CardNames.differentInSearch(found, inLibrary -> gameData.playerDecks.values().stream()
                    .anyMatch(library -> library.contains(inLibrary)))) {
                found.removeLast();
            }
        }
        return found;
    }

    private static boolean exilesFromOwnGraveyardAsCost(PendingInteraction.CardPick interaction) {
        CostEffect cost = switch (interaction.context()) {
            case CardChoiceContext.ActivationCost payment -> payment.cost();
            case CardChoiceContext.ResolutionCostPayment payment -> payment.cost();
            default -> null;
        };
        return cost instanceof CollectEvidenceCost
                || cost instanceof ExileCardsFromGraveyardCost exile && !exile.fromSingleGraveyard();
    }

    private static boolean prefersExpensive(PendingInteraction.CardPick interaction) {
        return switch (interaction.context()) {
            case CardChoiceContext.PutOnLibrary ignored -> true;
            case CardChoiceContext.ResolutionCostPayment payment ->
                    payment.cost() instanceof PutCardFromHandOnTopOfLibraryCost;
            case CardChoiceContext.ForEffect step -> step.effect() instanceof ScrollRackEffect
                    || step.effect() instanceof ExileNonlandCardFromTargetHandOrGraveyardEffect;
            default -> false;
        };
    }

    private static int wantedCount(PendingInteraction.CardPick interaction) {
        // Swapping the whole hand would reshuffle everything blind; one card keeps it a targeted upgrade.
        return effect(interaction) instanceof ScrollRackEffect ? 1 : interaction.count().max();
    }

    private static CardEffect effect(PendingInteraction.CardPick interaction) {
        return interaction.context() instanceof CardChoiceContext.ForEffect step ? step.effect() : null;
    }
}
