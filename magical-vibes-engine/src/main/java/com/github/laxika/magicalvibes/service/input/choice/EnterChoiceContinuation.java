package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaValueParity;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.PowerToughnessForm;
import com.github.laxika.magicalvibes.model.PrimalClayForm;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryBatchSupport;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.battlefield.ExileAndReturnTransformedService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.LegendRuleService;
import com.github.laxika.magicalvibes.service.battlefield.PreEntryChoiceSupport;
import com.github.laxika.magicalvibes.service.battlefield.SagaChapterService;
import com.github.laxika.magicalvibes.service.effect.turnup.TurnFaceUpCopyService;
import com.github.laxika.magicalvibes.service.input.ChoiceHandlerService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * A player makes a choice as a permanent enters (CR 614.1c) or, for a few, as its ability resolves: a card type
 * ("as this enters, choose a card type", a crafted permanent's shared type), a number, odd or even, a
 * Primal Clay shape, a power/toughness form, one or two basic land types, or the kind of counter it enters with. The
 * choice is recorded on the permanent (or on the entry still waiting to put it onto the battlefield), and the enter
 * abilities that read it run only once it is made.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class EnterChoiceContinuation implements ListChoiceContinuation<ChoiceContext> {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final PlayerInputService playerInputService;
    private final BattlefieldEntryService battlefieldEntryService;
    private final BattlefieldEntryBatchSupport battlefieldEntryBatchSupport;
    private final PreEntryChoiceSupport preEntryChoiceSupport;
    private final LegendRuleService legendRuleService;
    private final ExileAndReturnTransformedService exileAndReturnTransformedService;
    private final SagaChapterService sagaChapterService;
    private final TurnFaceUpCopyService turnFaceUpCopyService;

    @Override
    public Set<Class<? extends ChoiceContext>> contextTypes() {
        return Set.of(ChoiceContext.CardTypeOnEnterChoice.class, ChoiceContext.CraftedCardTypeOnEnterChoice.class,
                ChoiceContext.NumberChoice.class, ChoiceContext.ManaValueParityChoice.class,
                ChoiceContext.PrimalClayFormChoice.class, ChoiceContext.PowerToughnessFormChoice.class,
                ChoiceContext.BasicLandTypeChoice.class, ChoiceContext.AsEntersCounterTypeChoice.class);
    }

    @Override
    public void validate(GameData gameData, Player player, ChoiceContext context, ListAnswer answer) {
        String key = answer.key();
        switch (context) {
            case ChoiceContext.CardTypeOnEnterChoice choice -> {
                if (choice.excludedTypes().contains(CardType.valueOf(key))) {
                    throw new IllegalArgumentException("Card type is excluded from this choice: " + key);
                }
            }
            case ChoiceContext.CraftedCardTypeOnEnterChoice choice -> {
                if (!choice.allowedTypes().contains(CardType.valueOf(key))) {
                    throw new IllegalArgumentException("Card type is not shared by the craft materials: " + key);
                }
            }
            case ChoiceContext.NumberChoice ignored -> Integer.parseInt(key);
            case ChoiceContext.ManaValueParityChoice ignored -> ManaValueParity.valueOf(key);
            case ChoiceContext.PrimalClayFormChoice ignored -> PrimalClayForm.valueOf(key);
            case ChoiceContext.PowerToughnessFormChoice choice -> powerToughnessForm(choice, key);
            case ChoiceContext.BasicLandTypeChoice choice -> {
                List<CardSubtype> allowedTypes = choice.allowedTypes().isEmpty()
                        ? CardSubtype.basicLandTypes()
                        : choice.allowedTypes();
                if (!allowedTypes.contains(CardSubtype.valueOf(key))) {
                    throw new IllegalArgumentException("Chosen land type is not allowed: " + key);
                }
            }
            case ChoiceContext.AsEntersCounterTypeChoice choice -> counterType(choice, key);
            default -> throw new IllegalStateException("Not an as-enters choice: " + context);
        }
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, ChoiceContext context, ListAnswer answer) {
        String key = answer.key();
        return switch (context) {
            case ChoiceContext.CardTypeOnEnterChoice choice ->
                    enterWithCardType(gameData, player, CardType.valueOf(key), choice);
            case ChoiceContext.CraftedCardTypeOnEnterChoice choice ->
                    craftedCardType(gameData, player, CardType.valueOf(key), choice);
            case ChoiceContext.NumberChoice choice -> number(gameData, player, Integer.parseInt(key), choice);
            case ChoiceContext.ManaValueParityChoice choice -> manaValueParity(gameData, player, key, choice);
            case ChoiceContext.PrimalClayFormChoice choice ->
                    primalClayForm(gameData, player, PrimalClayForm.valueOf(key), choice);
            case ChoiceContext.PowerToughnessFormChoice choice ->
                    powerToughnessForm(gameData, player, powerToughnessForm(choice, key), choice);
            case ChoiceContext.BasicLandTypeChoice choice ->
                    basicLandType(gameData, player, CardSubtype.valueOf(key), choice);
            case ChoiceContext.AsEntersCounterTypeChoice choice ->
                    asEntersCounterType(gameData, player, key, choice);
            default -> throw new IllegalStateException("Not an as-enters choice: " + context);
        };
    }

    private static PowerToughnessForm powerToughnessForm(ChoiceContext.PowerToughnessFormChoice choice,
                                                         String label) {
        return choice.forms().stream()
                .filter(candidate -> candidate.label().equals(label))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Invalid power/toughness form: " + label));
    }

    private static CounterType counterType(ChoiceContext.AsEntersCounterTypeChoice choice, String label) {
        return choice.counterTypes().stream()
                .filter(type -> ChoiceContext.AsEntersCounterTypeChoice.label(type).equals(label))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Invalid counter type choice: " + label));
    }

    private Epilogue enterWithCardType(GameData gameData, Player player, CardType cardType,
                                       ChoiceContext.CardTypeOnEnterChoice ctx) {
        Permanent perm = ctx.preparedPermanent() == null ? new Permanent(ctx.card()) : ctx.preparedPermanent();
        perm.setChosenCardType(cardType);
        if (battlefieldEntryBatchSupport.completeNativeChoice(gameData, perm)) {
            // One of a batch put onto the battlefield: the batch places it with the others.
            gameLogService.append(gameData, GameLog.builder()
                    .text(player.getUsername() + " chooses " + cardType.getDisplayName().toLowerCase() + " for ")
                    .ref(FaceDownVisibility.ref(gameData, perm.getCard())).text(".").build());
            return Epilogue.MAY_THEN_AUTO_PASS;
        }
        battlefieldEntryService.putPermanentOntoBattlefield(gameData, ctx.controllerId(), perm);

        String playerName = gameData.playerIdToName.get(ctx.controllerId());
        Card enteredCard = perm.getCard();
        String chosenType = cardType.getDisplayName().toLowerCase();
        gameLogService.append(gameData,
                GameLog.builder().text(player.getUsername() + " chooses " + chosenType + " for ")
                        .ref(FaceDownVisibility.ref(gameData, enteredCard)).text(".").build());
        gameLogService.append(gameData, GameLog.entersBattlefieldUnder(enteredCard, playerName));
        log.info("Game {} - {} chooses card type {} for {}", gameData.id, player.getUsername(), cardType,
                ctx.card().getName());

        legendRuleService.checkLegendRule(gameData, ctx.controllerId());

        battlefieldEntryService.processCreatureETBEffects(
                gameData, ctx.controllerId(), perm.getCard(), null, true);
        return gameData.interaction.isAwaitingInput() ? Epilogue.NONE : Epilogue.MAY_THEN_AUTO_PASS;
    }

    private Epilogue craftedCardType(GameData gameData, Player player, CardType cardType,
                                     ChoiceContext.CraftedCardTypeOnEnterChoice ctx) {
        ctx.permanent().setChosenCardType(cardType);
        exileAndReturnTransformedService.completeCraftedTransformAfterCardTypeChoice(
                gameData, ctx.controllerId(), ctx.permanent());

        String chosenType = cardType.getDisplayName().toLowerCase();
        gameLogService.append(gameData,
                GameLog.builder().text(player.getUsername() + " chooses " + chosenType + " for ")
                        .ref(FaceDownVisibility.ref(gameData, ctx.permanent())).text(".").build());
        return gameData.interaction.isAwaitingInput() ? Epilogue.NONE : Epilogue.MAY_THEN_AUTO_PASS;
    }

    private Epilogue number(GameData gameData, Player player, int chosen, ChoiceContext.NumberChoice ctx) {
        Permanent perm = gameQueryService.findPermanentById(gameData, ctx.permanentId());
        if (perm != null) {
            perm.updateChoices(ChoiceHandlerService.resolvingGainLink(gameData, perm),
                    choices -> choices.withNumber(chosen));

            sagaChapterService.completeReadAheadIfPresent(gameData, perm);

            gameLogService.append(gameData, GameLog.textCardText(player.getUsername() + " chooses " + chosen
                    + " for ", perm.getCard(), "."));
            log.info("Game {} - {} chooses number {} for {}", gameData.id, player.getUsername(), chosen,
                    perm.getCard().getName());
        }
        if (perm != null && ctx.entry() != null) {
            continueEntry(gameData, player, ctx.entry());
            return Epilogue.SBA_MAY_THEN_AUTO_PASS;
        }
        // Resumes the paused upkeep may-ability resolution when present.
        return Epilogue.MAY_THEN_AUTO_PASS;
    }

    /** The choice is made: the permanent's enter abilities, and those that see it enter, are processed. */
    private void continueEntry(GameData gameData, Player player, ChoiceContext.EntryAfterChoice entry) {
        battlefieldEntryService.processCreatureETBEffects(gameData, player.getId(), entry.card(),
                entry.targetId(), entry.wasCastFromHand(), entry.etbMode(), entry.xValue(), entry.kicked(),
                entry.targetIds(), entry.repeatedAdditionalCosts(), entry.convokeCreatureIds());
    }

    private Epilogue manaValueParity(GameData gameData, Player player, String parityName,
                                     ChoiceContext.ManaValueParityChoice ctx) {
        ManaValueParity parity = ManaValueParity.valueOf(parityName);
        Permanent perm = ctx.permanentId() == null ? null
                : gameQueryService.findPermanentById(gameData, ctx.permanentId());
        if (perm != null) {
            perm.updateChoices(ChoiceHandlerService.resolvingGainLink(gameData, perm),
                    choices -> choices.withManaValueParity(parity));

            gameLogService.append(gameData, GameLog.textCardText(player.getUsername() + " chooses "
                    + parityName.toLowerCase() + " for ", perm.getCard(), "."));
            log.info("Game {} - {} chooses {} for {}", gameData.id, player.getUsername(), parityName.toLowerCase(),
                    perm.getCard().getName());
        } else {
            gameData.chosenSpellManaValueParity = parity;
            gameLogService.append(gameData,
                    GameLog.text(player.getUsername() + " chooses " + parityName.toLowerCase() + "."));
            log.info("Game {} - {} chooses {} for a spell or ability", gameData.id, player.getUsername(),
                    parityName.toLowerCase());
        }

        if (ctx.creatureCard() != null) {
            battlefieldEntryService.processCreatureETBEffects(gameData, player.getId(), ctx.creatureCard(),
                    ctx.targetId(), ctx.wasCastFromHand(), ctx.etbMode(), ctx.xValue(), ctx.kicked(),
                    ctx.targetIds(), ctx.repeatedAdditionalCosts(), ctx.convokeCreatureIds());
            return Epilogue.SBA_MAY_THEN_AUTO_PASS;
        }
        return Epilogue.MAY_THEN_AUTO_PASS;
    }

    private Epilogue primalClayForm(GameData gameData, Player player, PrimalClayForm form,
                                    ChoiceContext.PrimalClayFormChoice ctx) {
        Permanent perm = gameQueryService.findPermanentById(gameData, ctx.permanentId());
        if (perm != null) {
            // "As this creature enters, it becomes ...": an as-enters ability that sets power and toughness, so the
            // chosen shape is part of the permanent's copiable values (CR 707.2), applied in layer 1 (CR 613.1a). A
            // copy entering as a copy of it keeps the shape's keyword and Wall type and sets its P/T by its own choice.
            Card formCard = perm.getCard().createRuntimeCopy();
            formCard.setPower(form.power());
            formCard.setToughness(form.toughness());
            if (form.keyword() != null) {
                Set<Keyword> formKeywords = new LinkedHashSet<>(formCard.getKeywords());
                formKeywords.add(form.keyword());
                formCard.setKeywords(formKeywords);
            }
            if (form.subtype() != null && !formCard.getSubtypes().contains(form.subtype())) {
                List<CardSubtype> formSubtypes = new ArrayList<>(formCard.getSubtypes());
                formSubtypes.add(form.subtype());
                formCard.setSubtypes(formSubtypes);
            }
            perm.setCard(formCard);

            gameLogService.append(gameData, GameLog.textCardText(player.getUsername() + " chooses a "
                    + form.power() + "/" + form.toughness()
                    + (form.keyword() != null ? " " + form.keyword().name().toLowerCase() : "")
                    + " shape for ", perm.getCard(), "."));
            log.info("Game {} - {} chooses shape {} for {}", gameData.id, player.getUsername(), form,
                    perm.getCard().getName());

            // The shape is chosen while the creature enters, so its enter abilities (and "whenever a creature you
            // control enters" triggers that look at its power) run only once the shape is set.
            battlefieldEntryService.processCreatureETBEffects(gameData, player.getId(), perm.getCard(), null, false);
        }
        return Epilogue.MAY_THEN_AUTO_PASS;
    }

    private Epilogue powerToughnessForm(GameData gameData, Player player, PowerToughnessForm form,
                                        ChoiceContext.PowerToughnessFormChoice ctx) {
        Permanent perm = gameQueryService.findPermanentById(gameData, ctx.permanentId());
        if (perm != null) {
            Card formCard = perm.getCard().createRuntimeCopy();
            formCard.setPower(form.power());
            formCard.setToughness(form.toughness());
            Set<Keyword> formKeywords = new LinkedHashSet<>(formCard.getKeywords());
            formKeywords.addAll(form.keywords());
            formCard.setKeywords(formKeywords);
            perm.setCard(formCard);

            gameLogService.append(gameData, GameLog.textCardText(player.getUsername() + " chooses a "
                    + form.label() + " form for ", perm.getCard(), "."));
            log.info("Game {} - {} chooses {} for {}", gameData.id, player.getUsername(), form.label(),
                    perm.getCard().getName());
        }

        if (ctx.turnFaceUp() && perm != null) {
            turnFaceUpCopyService.finishTurnFaceUp(gameData, player.getId(), perm.getId());
            return Epilogue.MAY_THEN_AUTO_PASS_KEEPING_PASSES;
        }
        // The form is chosen as the creature enters, so its enter abilities and "whenever another creature enters"
        // triggers run only once the form is set (the as-enters path returned early).
        if (perm != null) {
            battlefieldEntryService.processCreatureETBEffects(gameData, player.getId(), perm.getCard(), null, false);
        }
        return Epilogue.MAY_THEN_AUTO_PASS;
    }

    private Epilogue basicLandType(GameData gameData, Player player, CardSubtype subtype,
                                   ChoiceContext.BasicLandTypeChoice ctx) {
        Permanent perm = gameQueryService.findPermanentById(gameData, ctx.permanentId());
        if (perm != null) {
            String gainLink = ChoiceHandlerService.resolvingGainLink(gameData, perm);
            perm.updateChoices(gainLink, choices -> ctx.isSecondChoice()
                    ? choices.withSecondSubtype(subtype) : choices.withSubtype(subtype));

            gameLogService.append(gameData, GameLog.textCardText(player.getUsername() + " chooses "
                    + subtype.getDisplayName() + " for ", perm.getCard(), "."));
            log.info("Game {} - {} chooses basic land type {} for {} (second={})",
                    gameData.id, player.getUsername(), subtype, perm.getCard().getName(), ctx.isSecondChoice());
        }

        if (!ctx.isSecondChoice() && ctx.chainSecondAfter()) {
            playerInputService.beginBasicLandTypeChoice(
                    gameData, player.getId(), ctx.permanentId(), true, false, ctx.allowedTypes(), ctx.entry());
            return Epilogue.PUBLISH_STATE;
        }

        if (perm != null && perm.getCard().hasType(CardType.LAND)) {
            battlefieldEntryService.processLandETBEffects(gameData, player.getId(), perm.getCard());
            if (gameData.interaction.isAwaitingInput()) {
                return Epilogue.PUBLISH_STATE;
            }
        } else if (perm != null && ctx.entry() != null) {
            continueEntry(gameData, player, ctx.entry());
            return Epilogue.SBA_MAY_THEN_AUTO_PASS;
        }
        return Epilogue.MAY_THEN_AUTO_PASS;
    }

    private Epilogue asEntersCounterType(GameData gameData, Player player, String choice,
                                         ChoiceContext.AsEntersCounterTypeChoice ctx) {
        CounterType counterType = counterType(ctx, choice);
        // Asked before it enters: the placement puts the chosen counters with its other entry counters.
        ctx.entryRequest().permanent().enterWithCounters(counterType, 1);
        gameLogService.append(gameData, GameLog.textCardText(
                player.getUsername() + " chooses a " + choice + " counter for ", ctx.card(), "."));

        if (ctx.choicesLeft() > 1) {
            List<CounterType> remainingCounterTypes = ctx.counterTypes();
            if (ctx.requireDifferentCounterTypes()) {
                remainingCounterTypes = remainingCounterTypes.stream()
                        .filter(type -> type != counterType)
                        .toList();
            }
            playerInputService.beginAsEntersCounterTypeChoice(gameData, ctx.next(remainingCounterTypes));
            return Epilogue.NONE;
        }
        preEntryChoiceSupport.resumeEntry(gameData, ctx.entryRequest());
        return Epilogue.NONE;
    }
}
