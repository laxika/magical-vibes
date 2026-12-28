package com.github.laxika.magicalvibes.service.input;

import com.github.laxika.magicalvibes.model.effect.CardSubject.TargetGraveyardCards.Together;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GraveyardTargetOperationState.SpellTargetChoice;
import com.github.laxika.magicalvibes.model.GraveyardTargetOperationState.TargetQuestion;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.service.spell.SpellCastingService;
import com.github.laxika.magicalvibes.service.target.GraveyardTargetGroups;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

/**
 * Asks the caster of a spell for the cards in graveyards it targets, one target group after the other, and makes the
 * stopped cast again once all are chosen (CR 601.2c).
 */
@Service
@RequiredArgsConstructor
public class SpellGraveyardTargetChoices {

    private final GraveyardTargetGroups graveyardTargetGroups;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final ObjectProvider<SpellCastingService> spellCastingServiceProvider;

    /**
     * Asks for the next group of {@code choice} that has a card to take, the groups before it that have none taking none;
     * the stopped cast is made again when no group is left.
     *
     * @throws IllegalStateException when a group is left fewer cards than it needs
     */
    public void askNext(GameData gameData, SpellTargetChoice choice) {
        while (choice.chosen().size() < choice.questions().size()) {
            TargetQuestion asked = choice.asked();
            List<List<UUID>> chosen = choice.chosen();
            List<Card> cards = !asked.group().other() ? asked.cards() : asked.cards().stream()
                    .filter(card -> chosen.stream().noneMatch(ids -> ids.contains(card.getId()))).toList();
            if (cards.size() < asked.min()) {
                throw new IllegalStateException("Not enough matching cards in graveyard (need " + asked.min()
                        + ", have " + cards.size() + ")");
            }
            int most = Math.min(asked.max(), cards.size());
            if (most > 0) {
                gameData.graveyardTargetOperation.spellTargets = choice;
                interactionHandlerRegistry.begin(gameData, new PendingInteraction.MultiGraveyardChoice(
                        choice.spell().controllerId(), cards, most,
                        graveyardTargetGroups.prompt(gameData, choice.spell(), asked), asked.min(), null,
                        asked.mostManaValue(), asked.group().maxTotalPower()));
                return;
            }
            choice = choice.choosing(List.of());
        }
        gameData.graveyardTargetOperation.spellTargets = null;
        spellCastingServiceProvider.getObject().completeCastAfterCostSacrificeAnswers(gameData, choice.cast().withRequest(
                choice.cast().request().toBuilder().graveyardTargets(choice.chosen()).build()));
    }

    /**
     * Answers the group being asked for with {@code cardIds}. Where it stands for several target words ("target artifact
     * card and target creature card"), naming a card twice is one choice of it, as those may share it (CR 115.3).
     *
     * @throws IllegalStateException when the group can't take them; it is still asked for then
     */
    public void answer(GameData gameData, List<UUID> cardIds) {
        SpellTargetChoice choice = gameData.graveyardTargetOperation.spellTargets;
        boolean severalTargetWords = switch (choice.asked().group().together()) {
            case Together.OneForEach ignored -> true;
            case Together.CoveringEach ignored -> true;
            case null, default -> false;
        };
        List<UUID> chosen = severalTargetWords ? cardIds.stream().distinct().toList() : cardIds;
        graveyardTargetGroups.refusal(gameData, choice.spell(), choice.asked(), choice.chosen(), chosen)
                .ifPresent(refusal -> {
                    throw new IllegalStateException(refusal.renderPublic());
                });
        gameData.interaction.clearAwaitingInput();
        askNext(gameData, choice.choosing(chosen));
    }
}
