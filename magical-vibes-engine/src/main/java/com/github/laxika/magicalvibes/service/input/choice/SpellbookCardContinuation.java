package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.MovedCard;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.DraftCardFromSpellbookEffect;
import com.github.laxika.magicalvibes.model.effect.DraftFromSpellbookEffect.DraftMode;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.MayCastFromHandWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.event.GameEventFact;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.CardRevealService;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.normalfx.DraftCardFromSpellbookEffectHandler;
import com.github.laxika.magicalvibes.service.exile.ExileService;
import com.github.laxika.magicalvibes.service.input.LibraryChoiceHandlerService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.ActionEvents;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Cards chosen from those a spellbook offers are drafted or conjured into a hand, exile or the battlefield. */
@Component
@RequiredArgsConstructor
public class SpellbookCardContinuation implements CardChoiceContinuation<CardChoiceContext> {

    private final GameLogService gameLogService;
    private final CardRevealService cardRevealService;
    private final ExileService exileService;
    private final BattlefieldEntryService battlefieldEntryService;
    private final GameQueryService gameQueryService;
    private final DraftCardFromSpellbookEffectHandler draftHandler;
    private final LibraryChoiceHandlerService libraryChoiceHandlerService;

    @Override
    public Set<Class<? extends CardChoiceContext>> contextTypes() {
        return Set.of(CardChoiceContext.PutSpellbookCardsIntoHand.class, CardChoiceContext.DraftSpellbookCard.class,
                CardChoiceContext.ExileSpellbookCard.class);
    }

    @Override
    public void validate(GameData gameData, Player player, CardChoiceContext context, List<Card> chosen) {
        if (context instanceof CardChoiceContext.ExileSpellbookCard exile
                && exile.asEnters() == CardChoiceContext.ExileSpellbookCard.AsEnters.NONE
                && gameData.pendingEffectResolutionEntry == null) {
            throw new IllegalStateException("No pending spellbook effect");
        }
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, CardChoiceContext context, List<Card> chosen) {
        switch (context) {
            case CardChoiceContext.PutSpellbookCardsIntoHand put when put.mode() == DraftMode.CONJURE_TO_HAND ->
                    putIntoHand(gameData, player, chosen, put.conjure());
            case CardChoiceContext.PutSpellbookCardsIntoHand put -> putChangedCopyIntoHand(
                    gameData, player, chosen.getFirst(), put);
            case CardChoiceContext.DraftSpellbookCard drafted -> {
                if (draft(gameData, player.getId(), chosen.getFirst(), drafted)) {
                    return Epilogue.NEXT_PROMPT;
                }
            }
            case CardChoiceContext.ExileSpellbookCard exile -> exile(gameData, player.getId(), chosen.getFirst(), exile);
            default -> throw new IllegalStateException("Not a choice of a spellbook card: " + context);
        }
        return Epilogue.FINISH;
    }

    private void putIntoHand(GameData gameData, Player player, List<Card> chosen, boolean conjure) {
        UUID playerId = player.getId();
        chosen.forEach(card -> gameData.addCardToHand(playerId, card));
        announceIntoHand(gameData, player, chosen.size(), conjure);
        StackEntry choosing = gameData.pendingEffectResolutionEntry;
        if (choosing != null) {
            // The conjure step's result (StepKind.CONJURE): "then put one of them onto the battlefield" reads it.
            List<UUID> chosenIds = chosen.stream().map(Card::getId).toList();
            choosing.recordStep(StepKind.CONJURE, StepOutcome.ofObjects(chosenIds, List.of(playerId),
                    chosenIds.stream().map(id -> new MovedCard(id, id, Zone.HAND, playerId)).toList()));
        }
    }

    /**
     * Cards chosen from a spellbook into a hand are hidden (CR 400.2): the line counts them, as the hand's size shows,
     * and names none.
     */
    private void announceIntoHand(GameData gameData, Player player, int count, boolean conjure) {
        gameLogService.append(gameData, GameLog.text(player.getUsername() + (conjure ? " conjures " : " drafts ")
                + cardsFromASpellbook(count) + " into their hand."));
        if (conjure) {
            ActionEvents.conjured(gameData, player.getId(), count);
        }
    }

    private static String cardsFromASpellbook(int count) {
        return (count == 1 ? "a card" : count + " cards") + " from a spellbook";
    }

    private void putChangedCopyIntoHand(GameData gameData, Player player, Card chosen,
                                        CardChoiceContext.PutSpellbookCardsIntoHand put) {
        boolean becomesEnchantment = put.mode() == DraftMode.PERPETUALLY_BECOMES_ENCHANTMENT;
        Card drafted = chosen.createRuntimeCopy();
        drafted.setOwnerId(player.getId());
        if (becomesEnchantment) {
            EnumSet<CardType> types = EnumSet.noneOf(CardType.class);
            types.addAll(drafted.getAdditionalTypes());
            types.add(CardType.ENCHANTMENT);
            drafted.setAdditionalTypes(Set.copyOf(types));
        }
        drafted.freeze();

        gameData.addCardToHand(player.getId(), drafted);
        if (becomesEnchantment) {
            gameLogService.append(gameData, GameLog.text(player.getUsername() + " drafts " + cardsFromASpellbook(1)
                    + " into their hand. It perpetually becomes an enchantment."));
            return;
        }
        gameData.pendingMayAbilities.addFirst(new PendingMayAbility(
                drafted,
                player.getId(),
                List.of(new MayCastFromHandWithoutPayingManaCostEffect(false)),
                GameText.builder()
                        .text("Cast ")
                        .ref(FaceDownVisibility.ref(gameData, drafted))
                        .text(" without paying its mana cost?")
                        .build()));
        announceIntoHand(gameData, player, 1, put.conjure());
    }

    /** Whether the next draft of "draft a card ... twice", a part of the same step, was opened. */
    private boolean draft(GameData gameData, UUID playerId, Card chosen, CardChoiceContext.DraftSpellbookCard context) {
        DraftCardFromSpellbookEffect draft = context.draft();
        StackEntry drafting = gameData.pendingEffectResolutionEntry;
        StepOutcome drafted;
        if (draft.putChosenCardOntoBattlefield()) {
            Permanent permanent = new Permanent(chosen);
            battlefieldEntryService.putPermanentOntoBattlefield(gameData, playerId, permanent);
            // Every permanent's entry abilities, not only a creature's (an Equipment's, a Vehicle's).
            battlefieldEntryService.handleCreatureEnteredBattlefield(gameData, playerId, chosen, null, false);
            drafted = StepOutcome.ofObjects(List.of(permanent.getId()), List.of(playerId));
            if (draft.battlefieldSelectionFollowUp() != null
                    && gameData.playerBattlefields.getOrDefault(playerId, List.of()).contains(permanent)) {
                // "When an Equipment enters this way, attach it to target creature you control."
                libraryChoiceHandlerService.queueLibrarySelectionFollowUp(gameData,
                        draft.battlefieldSelectionFollowUp(), List.of(permanent.getId()));
            }
        } else if (draft.exileChosenCard()) {
            exileService.exileCard(gameData, playerId, chosen);
            gameData.grantExilePlayPermission(chosen.getId(), playerId, Duration.UNTIL_END_OF_TURN);
            drafted = draftedInto(chosen, Zone.EXILE, playerId);
        } else {
            gameData.addCardToHand(playerId, chosen);
            drafted = draftedInto(chosen, Zone.HAND, playerId);
        }
        if (drafting != null) {
            // The draft step's result, which DraftCardFromSpellbookEffectHandler began as nothing (StepKind.CONJURE).
            drafting.addToStep(StepKind.CONJURE, drafted);
        }
        if (draft.revealChosenCard()) {
            cardRevealService.revealToAllPlayers(gameData, playerId, GameEventFact.RevealZone.HAND, List.of(chosen));
        }
        if (!draft.chosenCardEffects().isEmpty() && drafting != null) {
            drafting.setChosenObjectCard(chosen);
            drafting.insertEffectsToResolve(gameData.pendingEffectResolutionIndex, draft.chosenCardEffects());
        }
        // A card drafted into a hand, or held, is hidden (CR 400.2): the draft was announced as "a card", and only a
        // card that goes public or is revealed is named.
        if (draft.putChosenCardOntoBattlefield() || draft.exileChosenCard() || draft.revealChosenCard()) {
            String destination = draft.putChosenCardOntoBattlefield() ? " onto the battlefield"
                    : draft.exileChosenCard() ? " into exile" : "";
            gameLogService.append(gameData, GameLog.builder()
                    .text(gameData.playerIdToName.get(playerId) + (draft.conjure() ? " conjures " : " drafts "))
                    .card(chosen).text(" from ").text(context.sourceName())
                    .text("'s spellbook" + destination + ".").build());
        }
        if (draft.conjure()) {
            ActionEvents.conjured(gameData, playerId, 1);
        }
        return context.draftsLeft() > 0 && draftHandler.offer(gameData, draft, playerId,
                drafting != null ? drafting.getControllerId() : playerId, context.sourceName(),
                context.draftsLeft() - 1);
    }

    private static StepOutcome draftedInto(Card card, Zone zone, UUID ownerId) {
        return StepOutcome.ofObjects(List.of(card.getId()), List.of(ownerId),
                List.of(new MovedCard(card.getId(), card.getId(), zone, ownerId)));
    }

    private void exile(GameData gameData, UUID playerId, Card chosen, CardChoiceContext.ExileSpellbookCard context) {
        gameData.addToExile(playerId, chosen, context.sourcePermanentId(), context.faceDown());
        if (context.asEnters() == CardChoiceContext.ExileSpellbookCard.AsEnters.NONE) {
            gameData.pendingEffectResolutionEntry.setTargetId(chosen.getId());
            gameData.rerunCurrentEffectAfterInteraction = false;
            return;
        }
        // "As this enters, draft ..." was made while the permanent entered, not by a resolving ability, so the
        // rest of its entry (landfall and the other entry abilities) carries on from here.
        Permanent entering = gameQueryService.findPermanentById(gameData, context.sourcePermanentId());
        if (entering != null && context.asEnters() == CardChoiceContext.ExileSpellbookCard.AsEnters.LAND) {
            battlefieldEntryService.processLandETBEffects(gameData, playerId, entering.getCard());
        } else if (entering != null) {
            battlefieldEntryService.processCreatureETBEffects(gameData, playerId, entering.getCard(), null, false);
        }
    }
}
