package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.PendingSphinxAmbassadorChoice;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardNameOnEnterEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseSubtypeForSourceEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.RevealCardsFromHandEffect;
import com.github.laxika.magicalvibes.model.effect.SphinxAmbassadorPutOnBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryBatchSupport;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.LegendRuleService;
import com.github.laxika.magicalvibes.service.effect.normalfx.DamageSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.LibraryRevealSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.PermanentControlSupport;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import com.github.laxika.magicalvibes.service.input.ChoiceHandlerService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.library.LibraryShuffleHelper;
import com.github.laxika.magicalvibes.service.trigger.pipeline.ActionEvents;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * A player names a card (CR 201.4): as a permanent enters (Pithing Needle, Null Chamber's two names), as an ability
 * resolves (Cursed Totem-style "choose a card name", Vexing Arcanix, Sphinx Ambassador, Liar's Pendulum's naming
 * step) or for a token's name. The name is typed, so the prompt's keys are only suggestions; {@link #validate} refuses
 * a name a static ability forbids (Glimpse, the Unthinkable) and a name the prompt's quality rules out (a nonbasic
 * land, a card type, a basic land card name, or a name not among the revealed or offered ones where only those
 * qualify). Liar's Pendulum's later guess shares the record but answers one of its listed keys.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CardNameContinuation implements ListChoiceContinuation<ChoiceContext> {

    private static final Set<String> BASIC_LAND_CARD_NAMES = Set.of(
            "Plains", "Island", "Swamp", "Mountain", "Forest", "Wastes",
            "Snow-Covered Plains", "Snow-Covered Island", "Snow-Covered Swamp",
            "Snow-Covered Mountain", "Snow-Covered Forest", "Snow-Covered Wastes");

    private final GameQueryService gameQueryService;
    private final PlayerInputService playerInputService;
    private final LibraryRevealSupport libraryRevealSupport;
    private final BattlefieldEntryBatchSupport battlefieldEntryBatchSupport;
    private final BattlefieldEntryService battlefieldEntryService;
    private final LegendRuleService legendRuleService;
    private final GameLogService gameLogService;
    private final PermanentControlSupport permanentControlSupport;
    private final GraveyardService graveyardService;
    private final DamageSupport damageSupport;

    @Override
    public Set<Class<? extends ChoiceContext>> contextTypes() {
        return Set.of(ChoiceContext.CardNameChoice.class, ChoiceContext.DualCardNameChoice.class,
                ChoiceContext.ChooseCardNameAtResolutionChoice.class,
                ChoiceContext.CreateTokenWithChosenNameChoice.class, ChoiceContext.LiarsPendulumChoice.class,
                ChoiceContext.SphinxAmbassadorNameChoice.class,
                ChoiceContext.TargetPlayerNameCardRevealTopChoice.class);
    }

    @Override
    public void validate(GameData gameData, Player player, ChoiceContext context, ListAnswer answer) {
        String name = answer.key();
        if (!context.acceptsUnlistedKey()) {
            return;
        }
        if (gameQueryService.isCardNameUnchoosable(gameData, name)) {
            throw new IllegalArgumentException("The name " + name + " can't be chosen");
        }
        if (!(context instanceof ChoiceContext.CreateTokenWithChosenNameChoice)
                && !isCardNameAllowed(gameData, answer.choice(), name)) {
            String qualifier = context instanceof ChoiceContext.CardNameChoice named
                    && named.nonbasicLandOnly() ? "nonbasic land " : "";
            throw new IllegalArgumentException("Invalid " + qualifier + "card name: " + name);
        }
        if (context instanceof ChoiceContext.DualCardNameChoice && BASIC_LAND_CARD_NAMES.contains(name)) {
            throw new IllegalArgumentException("Cannot choose a basic land card name: " + name);
        }
        if (context instanceof ChoiceContext.SphinxAmbassadorNameChoice
                && gameData.peekPendingInteraction(PendingSphinxAmbassadorChoice.class) == null) {
            throw new IllegalStateException("No pending Sphinx Ambassador choice");
        }
    }

    /**
     * Whether {@code name} answers a "choose a card name" prompt: a card's name without the prompt's excluded types
     * (CR 201.4, 201.4a). A prompt whose quality only its options express takes only one of them; any other also takes
     * a name of the catalog it didn't offer. A token's name is none unless a card has it.
     */
    private boolean isCardNameAllowed(GameData gameData, PendingInteraction.ColorChoice choice, String name) {
        List<CardType> excluded = List.of();
        boolean offeredOnly = false;
        switch (choice.context()) {
            case ChoiceContext.CardNameChoice named -> {
                excluded = named.excludedTypes();
                offeredOnly = named.revealedNamesOnly() || named.nonbasicLandOnly() || named.requiredType() != null
                        || named.card() != null && named.card().getStaticEffects().stream()
                        .anyMatch(effect -> effect instanceof ChooseCardNameOnEnterEffect enters
                                && enters.excludeBasicLandNames());
            }
            case ChoiceContext.ChooseCardNameAtResolutionChoice named -> {
                excluded = named.choice().excludedTypes();
                offeredOnly = named.choice().requiredType() != null || named.choice().notBasicLandName();
            }
            case ChoiceContext.DualCardNameChoice ignored -> offeredOnly = true;
            default -> {
            }
        }
        if (!excluded.isEmpty() && playerInputService.isNameExcludedByType(gameData, name, excluded)) {
            return false;
        }
        return choice.keys().contains(name)
                || !offeredOnly && libraryRevealSupport.isCatalogCardNameAllowed(name, excluded);
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, ChoiceContext context, ListAnswer answer) {
        String name = answer.key();
        return switch (context) {
            case ChoiceContext.CardNameChoice choice -> enterWithName(gameData, player, name, choice);
            case ChoiceContext.ChooseCardNameAtResolutionChoice choice ->
                    nameAtResolution(gameData, player, name, choice);
            case ChoiceContext.CreateTokenWithChosenNameChoice choice -> createNamedToken(gameData, player, name, choice);
            case ChoiceContext.DualCardNameChoice choice -> enterWithTwoNames(gameData, player, name, choice);
            case ChoiceContext.TargetPlayerNameCardRevealTopChoice choice ->
                    nameThenRevealTop(gameData, player, name, choice);
            case ChoiceContext.LiarsPendulumChoice choice -> liarsPendulum(gameData, player, name, choice);
            case ChoiceContext.SphinxAmbassadorNameChoice ignored -> sphinxAmbassador(gameData, name);
            default -> throw new IllegalStateException("Not a card name choice: " + context);
        };
    }

    private Epilogue enterWithName(GameData gameData, Player player, String cardName,
                                   ChoiceContext.CardNameChoice ctx) {
        Card card = ctx.card();
        UUID controllerId = ctx.controllerId();

        Permanent perm = ctx.preparedPermanent() == null ? new Permanent(card) : ctx.preparedPermanent();
        perm.setChosenName(cardName);
        if (ctx.attachedTo() != null) {
            perm.setAttachedTo(ctx.attachedTo());
        }
        if (battlefieldEntryBatchSupport.completeNativeChoice(gameData, perm)) {
            gameLogService.append(gameData, GameLog.playerChoosesForCard(player.getUsername(), cardName, card));
            return Epilogue.MAY_THEN_AUTO_PASS;
        }
        if (ctx.landPlayZone() != null) {
            battlefieldEntryService.putLandOntoBattlefield(gameData, controllerId, perm, ctx.landPlayZone());
        } else {
            battlefieldEntryService.putPermanentOntoBattlefield(gameData, controllerId, perm);
        }

        String playerName = gameData.playerIdToName.get(controllerId);
        Card enteredCard = perm.getCard();

        gameLogService.append(gameData,
                GameLog.playerChoosesForCard(player.getUsername(), cardName, enteredCard));
        gameLogService.append(gameData, GameLog.entersBattlefieldUnder(enteredCard, playerName));
        log.info("Game {} - {} resolves, enters battlefield for {}", gameData.id, enteredCard.getName(), playerName);
        log.info("Game {} - {} chooses card name \"{}\" for {}", gameData.id, player.getUsername(), cardName,
                card.getName());

        legendRuleService.checkLegendRule(gameData, controllerId);

        if (perm.getCard().hasType(CardType.LAND)) {
            battlefieldEntryService.processLandETBEffects(gameData, controllerId, perm.getCard());
            if (ctx.landPlayZone() != null) {
                ActionEvents.landPlayed(gameData, controllerId, perm.getCard(), ctx.landPlayZone());
            }
        } else {
            battlefieldEntryService.processCreatureETBEffects(
                    gameData, controllerId, perm.getCard(), ctx.attachedTo(), ctx.preparedPermanent() == null);
        }
        return gameData.interaction.isAwaitingInput() ? Epilogue.NONE : Epilogue.MAY_THEN_AUTO_PASS;
    }

    private Epilogue nameAtResolution(GameData gameData, Player player, String cardName,
                                      ChoiceContext.ChooseCardNameAtResolutionChoice ctx) {
        StackEntry resolving = gameData.pendingEffectResolutionEntry;
        // "As this becomes attached" chooses outside a resolution: nothing after it reads the name from an entry.
        if (resolving != null) {
            resolving.setChosenCardName(cardName);
            resolving.recordStep(StepKind.NAME, StepOutcome.ofOptionChoices(
                    List.of(StepOutcome.Choice.ofOption(player.getId(), cardName))));
        }
        if (ctx.sourcePermanentId() != null) {
            Permanent source = gameQueryService.findPermanentById(gameData, ctx.sourcePermanentId());
            if (source == null && resolving != null) {
                source = resolving.getSourcePermanentSnapshot();
            }
            if (source != null) {
                source.updateChoices(ChoiceHandlerService.resolvingGainLink(gameData, source),
                        choices -> choices.withName(cardName).withNameChosenAtResolution(cardName));
                if (resolving != null) {
                    resolving.setSourcePermanentSnapshot(new Permanent(source));
                }
            }
        }

        gameLogService.append(gameData,
                GameLog.playerChoosesForCard(player.getUsername(), cardName, ctx.sourceCard()));
        if (ctx.followUpSubtypeChoice() != null && ctx.sourcePermanentId() != null) {
            ChooseSubtypeForSourceEffect followUp = ctx.followUpSubtypeChoice();
            playerInputService.beginSubtypeChoiceForSource(gameData, ctx.controllerId(), ctx.sourcePermanentId(),
                    followUp.allowedSubtypes(), followUp.choicePrompt());
            return Epilogue.NONE;
        }
        return Epilogue.MAY_THEN_AUTO_PASS;
    }

    private Epilogue createNamedToken(GameData gameData, Player player, String tokenName,
                                      ChoiceContext.CreateTokenWithChosenNameChoice ctx) {
        List<UUID> createdIds = permanentControlSupport.applyCreateToken(
                gameData, ctx.controllerId(), ctx.tokenTemplate().withTokenName(tokenName),
                ctx.amount(), ctx.sourceCard().getSetCode(), ctx.power(), ctx.toughness());
        StackEntry pendingEntry = gameData.pendingEffectResolutionEntry;
        if (pendingEntry != null) {
            pendingEntry.getCreatedPermanentIds().addAll(createdIds);
        }

        gameLogService.append(gameData,
                GameLog.playerChoosesForCard(player.getUsername(), tokenName, ctx.sourceCard()));
        return Epilogue.MAY_THEN_AUTO_PASS;
    }

    /**
     * Null Chamber: the controller names a card, then their opponent names one, and only then does the enchantment
     * enter carrying both names (CR 614.1c). If the opponent has left the game there is nobody to make the second
     * choice, so the permanent enters with the one name.
     */
    private Epilogue enterWithTwoNames(GameData gameData, Player player, String cardName,
                                       ChoiceContext.DualCardNameChoice ctx) {
        Card card = ctx.card();
        gameLogService.append(gameData, GameLog.playerChoosesForCard(player.getUsername(), cardName, card));
        log.info("Game {} - {} chooses card name \"{}\" for {}", gameData.id, player.getUsername(), cardName,
                card.getName());

        UUID opponentId = gameQueryService.getOpponentId(gameData, ctx.controllerId());
        if (ctx.firstChosenName() == null && opponentId != null) {
            playerInputService.beginDualCardNameChoice(gameData,
                    new ChoiceContext.DualCardNameChoice(card, ctx.controllerId(), opponentId, cardName));
            return Epilogue.NONE;
        }

        UUID controllerId = ctx.controllerId();
        var batchRequest = gameData.pendingBattlefieldEntryRequests.get(card.getId());
        Permanent perm = batchRequest == null ? new Permanent(card) : batchRequest.permanent();
        perm.setChosenName(ctx.firstChosenName() == null ? cardName : ctx.firstChosenName());
        perm.setSecondChosenName(ctx.firstChosenName() == null ? null : cardName);
        if (battlefieldEntryBatchSupport.completeNativeChoice(gameData, perm)) {
            return Epilogue.MAY_THEN_AUTO_PASS;
        }
        battlefieldEntryService.putPermanentOntoBattlefield(gameData, controllerId, perm);

        String playerName = gameData.playerIdToName.get(controllerId);
        gameLogService.append(gameData, GameLog.entersBattlefieldUnder(perm.getCard(), playerName));
        log.info("Game {} - {} resolves, enters battlefield for {}", gameData.id, perm.getCard().getName(),
                playerName);

        legendRuleService.checkLegendRule(gameData, controllerId);
        battlefieldEntryService.processEntry(gameData, perm);
        return gameData.interaction.isAwaitingInput() ? Epilogue.NONE : Epilogue.MAY_THEN_AUTO_PASS;
    }

    private Epilogue nameThenRevealTop(GameData gameData, Player player, String cardName,
                                       ChoiceContext.TargetPlayerNameCardRevealTopChoice ctx) {
        UUID targetPlayerId = ctx.targetPlayerId();
        String targetName = gameData.playerIdToName.get(targetPlayerId);

        gameLogService.append(gameData, GameLog.text(player.getUsername() + " chooses \"" + cardName + "\"."));
        log.info("Game {} - {} chooses card name \"{}\" (name-card-reveal-top)",
                gameData.id, player.getUsername(), cardName);

        List<Card> deck = gameData.playerDecks.get(targetPlayerId);
        if (deck == null || deck.isEmpty()) {
            gameLogService.append(gameData, GameLog.text(targetName + "'s library is empty."));
            return Epilogue.MAY_THEN_AUTO_PASS;
        }

        Card topCard = deck.getFirst();
        gameLogService.append(gameData, GameLog.textCardText(targetName + " reveals ", topCard, "."));

        if (topCard.hasName(cardName)) {
            deck.removeFirst();
            gameData.addCardToHand(targetPlayerId, topCard);
            gameLogService.append(gameData, GameLog.textCardText(targetName + " puts ", topCard, " into their hand."));
            log.info("Game {} - {} named correctly, {} goes to hand", gameData.id, targetName, topCard.getName());
        } else {
            graveyardService.resolvePutTopCardsIntoGraveyard(gameData, targetPlayerId, 1);
            gameLogService.append(gameData,
                    GameLog.textCardText(targetName + " puts ", topCard, " into their graveyard."));
            dealRevealMissDamage(gameData, ctx, targetPlayerId);
            log.info("Game {} - {} named incorrectly, {} goes to graveyard", gameData.id, targetName,
                    topCard.getName());
        }
        return Epilogue.MAY_THEN_AUTO_PASS;
    }

    private void dealRevealMissDamage(GameData gameData, ChoiceContext.TargetPlayerNameCardRevealTopChoice ctx,
                                      UUID targetPlayerId) {
        if (ctx.damageOnMiss() <= 0) {
            return;
        }

        Permanent source = gameQueryService.findPermanentById(gameData, ctx.sourcePermanentId());
        Card sourceCard = source != null ? source.getCard() : ctx.sourceCard();
        if (sourceCard == null) {
            return;
        }

        StackEntry damageEntry = new StackEntry(
                StackEntryType.ACTIVATED_ABILITY,
                sourceCard,
                ctx.controllerId(),
                sourceCard.getName() + "'s ability",
                List.of(),
                targetPlayerId,
                ctx.sourcePermanentId());

        damageSupport.dealDamageToPlayer(gameData, damageEntry, targetPlayerId, ctx.damageOnMiss());
    }

    /**
     * Liar's Pendulum: the controller names a card, then the target opponent guesses whether that name is in the
     * controller's hand; the controller may then reveal their hand, drawing a card when the guess was wrong.
     */
    private Epilogue liarsPendulum(GameData gameData, Player player, String choice,
                                   ChoiceContext.LiarsPendulumChoice ctx) {
        if (ctx.chosenName() == null) {
            gameLogService.append(gameData, GameLog.text(
                    player.getUsername() + " chooses the card name \"" + choice + "\" for Liar's Pendulum."));
            playerInputService.beginLiarsPendulumGuessChoice(gameData,
                    new ChoiceContext.LiarsPendulumChoice(
                            ctx.controllerId(), ctx.targetPlayerId(), ctx.sourcePermanentId(), ctx.sourceCard(),
                            choice));
            return Epilogue.NONE;
        }

        List<Card> hand = gameData.playerHands.getOrDefault(ctx.controllerId(), List.of());
        boolean nameIsInHand = hand.stream().anyMatch(card -> card.hasName(ctx.chosenName()));
        boolean guessedNameIsInHand = "Yes".equals(choice);
        boolean guessedWrong = nameIsInHand != guessedNameIsInHand;

        gameLogService.append(gameData, GameLog.text(
                player.getUsername() + " guesses " + (guessedNameIsInHand ? "yes" : "no")
                        + " for whether the controller has a card named \"" + ctx.chosenName() + "\"."));

        List<CardEffect> revealEffects = guessedWrong
                ? List.of(RevealCardsFromHandEffect.hand(Subjects.you()), new DrawCardEffect())
                : List.of(RevealCardsFromHandEffect.hand(Subjects.you()));
        gameData.pendingMayAbilities.addFirst(new PendingMayAbility(
                ctx.sourceCard(),
                ctx.controllerId(),
                revealEffects,
                GameText.plain(guessedWrong ? "Reveal your hand and draw a card?" : "Reveal your hand?"),
                ctx.controllerId(),
                null,
                ctx.sourcePermanentId()));
        playerInputService.processNextMayAbility(gameData);
        return Epilogue.NONE;
    }

    private Epilogue sphinxAmbassador(GameData gameData, String cardName) {
        PendingSphinxAmbassadorChoice pending = gameData.peekPendingInteraction(PendingSphinxAmbassadorChoice.class);
        Card selectedCard = pending.selectedCard();
        UUID controllerId = pending.controllerId();
        UUID targetPlayerId = pending.targetPlayerId();

        String targetName = gameData.playerIdToName.get(targetPlayerId);

        gameLogService.append(gameData, GameLog.text(targetName + " chooses \"" + cardName + "\"."));
        log.info("Game {} - {} chooses card name \"{}\" for Sphinx Ambassador", gameData.id, targetName, cardName);

        if (selectedCard == null) {
            // No search took place (prevented or empty library): the name is still chosen and the library shuffled.
            gameLogService.append(gameData, GameLog.text(targetName + "'s library is shuffled."));
            LibraryShuffleHelper.shuffleLibrary(gameData, targetPlayerId);
            gameData.clearPendingInteractions(PendingSphinxAmbassadorChoice.class);
            return Epilogue.MAY_THEN_AUTO_PASS;
        }

        boolean isCreature = selectedCard.hasType(CardType.CREATURE);
        boolean nameDoesNotMatch = !selectedCard.hasName(cardName);
        boolean blockedByCage = gameQueryService.isCardBlockedFromEnteringFromZone(gameData, selectedCard,
                Zone.LIBRARY);

        if (isCreature && nameDoesNotMatch && !blockedByCage) {
            GameText prompt = GameText.builder().ref(FaceDownVisibility.ref(gameData, pending.sourceCard()))
                    .text(" — Put ").ref(FaceDownVisibility.ref(gameData, selectedCard))
                    .text(" onto the battlefield under your control?").build();
            gameData.pendingMayAbilities.addFirst(new PendingMayAbility(
                    pending.sourceCard(), controllerId,
                    List.of(new SphinxAmbassadorPutOnBattlefieldEffect()),
                    prompt
            ));
            playerInputService.processNextMayAbility(gameData);
            return Epilogue.NONE;
        }
        // The card stays in the library without being revealed (per ruling).
        gameLogService.append(gameData, GameLog.textCardText("The conditions for ", pending.sourceCard(),
                " are not met. " + targetName + "'s library is shuffled."));
        log.info("Game {} - Sphinx Ambassador: selected card does not match conditions (creature={}, nameMatch={})",
                gameData.id, isCreature, !nameDoesNotMatch);

        gameData.playerDecks.get(targetPlayerId).add(selectedCard);
        LibraryShuffleHelper.shuffleLibrary(gameData, targetPlayerId);
        gameData.clearPendingInteractions(PendingSphinxAmbassadorChoice.class);
        return Epilogue.MAY_THEN_AUTO_PASS;
    }
}
