package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.cards.CardCatalog;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.ConjureCardsEffect;
import com.github.laxika.magicalvibes.model.effect.ConjureDestination;
import com.github.laxika.magicalvibes.model.effect.DraftFromSpellbookEffect;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class DraftFromSpellbookEffectHandler implements NormalEffectHandlerBean {

    private final CardCatalog cardCatalog;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final PlayerInputService playerInputService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return DraftFromSpellbookEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        DraftFromSpellbookEffect draft = (DraftFromSpellbookEffect) effect;
        if (!draft.namedOptions().isEmpty()) {
            List<ChooseOneEffect.ChooseOneOption> options = gameData.random
                    .pickSome(draft.namedOptions(), draft.offeredCardCount()).stream()
                    .map(printing -> {
                        Card preview = cardCatalog.createCard(printing);
                        return new ChooseOneEffect.ChooseOneOption(preview.getName(), putChosen(draft, printing));
                    })
                    .toList();
            if (draft.mode() == DraftFromSpellbookEffect.DraftMode.CONJURE_TO_HAND) {
                // The options are named after the cards: the one drafted into a hand isn't logged (CR 400.2).
                playerInputService.beginSecretChooseModeChoice(
                        gameData, entry.getControllerId(), entry.getCard(), new ChooseOneEffect(options),
                        entry.getSourcePermanentId());
            } else {
                playerInputService.beginChooseModeChoice(
                        gameData, entry.getControllerId(), entry.getCard(), new ChooseOneEffect(options),
                        entry.getSourcePermanentId());
            }
            return;
        }

        List<Card> availableCards = draft.spellbook().stream()
                .map(reference -> cardCatalog.createCardIfImplemented(
                        reference.setCode(), reference.collectorNumber()))
                .filter(card -> card != null)
                .toList();
        if (availableCards.isEmpty()) {
            return;
        }

        List<Card> offeredCards = gameData.random.pickSome(availableCards, draft.offeredCardCount());
        interactionHandlerRegistry.begin(gameData, PendingInteraction.CardPick.one(
                entry.getTargetId() != null ? entry.getTargetId() : entry.getControllerId(),
                offeredCards,
                GameText.builder().text("Choose a card from ").ref(FaceDownVisibility.ref(gameData, entry))
                        .text("'s spellbook.").build(),
                new CardChoiceContext.PutSpellbookCardsIntoHand(draft.mode(), draft.conjure())));
    }

    /**
     * The step that puts the chosen named option into the controller's hand ({@link
     * DraftFromSpellbookEffect.DraftMode#CONJURE_TO_HAND}) or onto the battlefield, conjured or drafted as the draft
     * says.
     */
    private static ConjureCardsEffect putChosen(DraftFromSpellbookEffect draft,
                                                DraftFromSpellbookEffect.SpellbookCard printing) {
        ConjureDestination destination = draft.mode() == DraftFromSpellbookEffect.DraftMode.CONJURE_TO_HAND
                ? ConjureDestination.intoHand()
                : draft.entersTapped() ? ConjureDestination.ontoBattlefieldTapped() : ConjureDestination.ontoBattlefield();
        ConjureCardsEffect step = ConjureCardsEffect.named(printing.setCode(), printing.collectorNumber(), destination);
        if (draft.entryCounterType() != null) {
            step = step.withCounters(draft.entryCounterType(), draft.entryCounterCount());
        }
        return draft.conjure() ? step : step.drafted();
    }
}
